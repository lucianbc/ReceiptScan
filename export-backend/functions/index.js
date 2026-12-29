const functions = require('firebase-functions');
const admin = require('firebase-admin');
const archiver = require('archiver');
const crypto = require('crypto');
const path = require('path');

admin.initializeApp();

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const SUPPORTED_FORMATS = new Set(['JSON', 'CSV']);
const DEFAULT_EXPIRY_DAYS = 30;
const MS_PER_DAY = 24 * 60 * 60 * 1000;

const isValidManifestId = id => typeof id === 'string' && UUID_REGEX.test(id);

const computeExpiration = (now, days) => {
    const base = now instanceof Date ? now : new Date();
    const ttlDays = typeof days === 'number' && days > 0 ? days : DEFAULT_EXPIRY_DAYS;
    return new Date(base.getTime() + ttlDays * MS_PER_DAY);
};

const escapeCsvField = value => {
    if (value === null || value === undefined) {
        return '';
    }
    const str = String(value);
    if (/[",\r\n]/.test(str)) {
        return `"${str.replace(/"/g, '""')}"`;
    }
    return str;
};

const convertReceiptsToCsv = receipts => {
    const transactionLines = ['index,merchantName,date,total,currency,category,imagePath'];
    const productLines = ['receiptIndex,name,price'];

    receipts.forEach((receipt, idx) => {
        const receiptIndex = idx + 1;
        transactionLines.push([
            receiptIndex,
            receipt.merchantName,
            receipt.date,
            receipt.total,
            receipt.currency,
            receipt.category,
            receipt.imagePath || ''
        ].map(escapeCsvField).join(','));

        const products = Array.isArray(receipt.products)
            ? receipt.products
            : (Array.isArray(receipt.productEntities) ? receipt.productEntities : []);

        products.forEach(product => {
            productLines.push([
                receiptIndex,
                product.name,
                product.price
            ].map(escapeCsvField).join(','));
        });
    });

    return {
        transactionsCsv: `${transactionLines.join('\n')}\n`,
        productsCsv: `${productLines.join('\n')}\n`
    };
};

const readStreamToString = reader => new Promise((resolve, reject) => {
    const chunks = [];
    reader.on('data', chunk => chunks.push(Buffer.from(chunk)));
    reader.on('error', err => reject(err));
    reader.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
});

const appendFileToZip = (bucket, zip, fileName) => new Promise((resolve, reject) => {
    const reader = bucket.file(fileName).createReadStream();
    let settled = false;
    const done = err => {
        if (settled) {
            return;
        }
        settled = true;
        if (err) {
            reader.destroy();
            reject(err);
        } else {
            resolve();
        }
    };

    reader.on('error', done);
    reader.on('end', () => done());
    zip.append(reader, { name: path.basename(fileName) });
});

const readAndCollectReceipt = (bucket, fileName, receipts) =>
    readStreamToString(bucket.file(fileName).createReadStream()).then(raw => {
        receipts.push(JSON.parse(raw));
        return null;
    });

const runSequentially = (items, task) =>
    items.reduce((chain, item) => chain.then(() => task(item)), Promise.resolve());

const buildZipArchive = (bucket, filenames, format, outputPath, createArchiver) => {
    const uploadOptions = {
        destination: outputPath,
        validation: 'md5',
        metadata: {
            contentType: 'application/zip'
        }
    };

    const zip = createArchiver('zip', { zlib: { level: 9 } });
    const outputBucket = bucket.file(outputPath).createWriteStream(uploadOptions);

    const cleanup = err => {
        try {
            zip.abort();
        } catch (abortErr) {
            // ignore secondary abort error
        }
        try {
            if (typeof outputBucket.destroy === 'function') {
                outputBucket.destroy(err);
            }
        } catch (destroyErr) {
            // ignore secondary destroy error
        }
    };

    const sendZipPromise = new Promise((resolve, reject) => {
        let settled = false;
        const fail = err => {
            if (settled) {
                return;
            }
            settled = true;
            cleanup(err);
            reject(err);
        };
        const succeed = () => {
            if (settled) {
                return;
            }
            settled = true;
            resolve(outputPath);
        };

        zip.on('error', fail);
        zip.on('warning', warn => {
            if (warn && warn.code !== 'ENOENT') {
                fail(warn);
            }
        });
        outputBucket.on('error', fail);
        outputBucket.on('finish', succeed);
    });

    // Attach catch handler early to prevent UnhandledPromiseRejection on async stream errors
    sendZipPromise.catch(() => {});

    zip.pipe(outputBucket);

    let populatePromise;
    if (format === 'CSV') {
        const jsonFiles = filenames.filter(f => f.toLowerCase().endsWith('.json'));
        const otherFiles = filenames.filter(f => !f.toLowerCase().endsWith('.json'));
        const receipts = [];

        populatePromise = runSequentially(jsonFiles, f => readAndCollectReceipt(bucket, f, receipts))
            .then(() => {
                const csv = convertReceiptsToCsv(receipts);
                zip.append(csv.transactionsCsv, { name: 'transactions.csv' });
                zip.append(csv.productsCsv, { name: 'products.csv' });
                return runSequentially(otherFiles, f => appendFileToZip(bucket, zip, f));
            });
    } else {
        // Stream sequentially to keep memory & socket concurrency bounded to 1
        populatePromise = runSequentially(filenames, f => appendFileToZip(bucket, zip, f));
    }

    const finalizePromise = populatePromise.then(() => {
        zip.finalize();
        return sendZipPromise;
    });

    return Promise.race([sendZipPromise, finalizePromise])
        .catch(err => {
            cleanup(err);
            throw err;
        });
};

const createExportHandler = deps => {
    const resolvedDeps = deps || {};
    const getBucket = resolvedDeps.getBucket || (() => admin.storage().bucket());
    const getMessaging = resolvedDeps.getMessaging || (() => admin.messaging());
    const generateUuid = resolvedDeps.generateUuid || (() => crypto.randomUUID());
    const createArchiver = resolvedDeps.createArchiver || archiver;
    const nowProvider = resolvedDeps.now || (() => new Date());
    const logger = resolvedDeps.logger || console;

    return event => {
        const manifest = event && typeof event.data === 'function' ? event.data() : null;
        if (!manifest || !isValidManifestId(manifest.id)) {
            logger.error('Invalid or missing manifest UUID; aborting export.');
            return Promise.resolve(null);
        }

        const format = manifest.format || 'JSON';
        if (!SUPPORTED_FORMATS.has(format)) {
            logger.error('Unsupported export format requested; aborting export.', {
                requestId: manifest.id,
                format
            });
            return Promise.resolve(null);
        }

        const rawToken = typeof manifest.notificationToken === 'string'
            ? manifest.notificationToken.trim()
            : '';
        const notificationToken = rawToken && rawToken !== 'None' ? rawToken : null;

        logger.log('Processing export manifest', {
            requestId: manifest.id,
            format,
            hasNotificationToken: Boolean(notificationToken)
        });

        const bucket = getBucket();
        const stagingPrefix = `${manifest.id}/`;
        const outputPath = `downloads/${generateUuid()}.zip`;

        const cleanupStaging = () => {
            const deleteFilesPromise = typeof bucket.deleteFiles === 'function'
                ? bucket.deleteFiles({ prefix: stagingPrefix }).catch(err => {
                    logger.error('Failed to delete staging export files', {
                        requestId: manifest.id,
                        message: err && err.message ? err.message : String(err)
                    });
                })
                : Promise.resolve();

            const deleteManifestPromise = event && event.ref && typeof event.ref.delete === 'function'
                ? event.ref.delete().catch(err => {
                    logger.error('Failed to delete processed manifest document', {
                        requestId: manifest.id,
                        message: err && err.message ? err.message : String(err)
                    });
                })
                : Promise.resolve();

            return Promise.all([deleteFilesPromise, deleteManifestPromise]);
        };

        const generateAccessLink = fileName => {
            const file = bucket.file(fileName);
            const expiration = computeExpiration(nowProvider(), DEFAULT_EXPIRY_DAYS);
            const urlOptions = {
                action: 'read',
                expires: expiration
            };
            return file.getSignedUrl(urlOptions).then(result => ({
                url: result[0],
                expires: expiration.toISOString(),
                requestId: manifest.id
            }));
        };

        const sendNotification = payload => {
            if (!payload || !notificationToken) {
                return Promise.resolve(payload);
            }
            const messaging = getMessaging();
            return messaging.send({
                token: notificationToken,
                data: payload
            }).then(() => {
                logger.log('Export notification sent', { requestId: payload.requestId });
                return payload;
            }).catch(err => {
                logger.error('Error sending export notification', {
                    requestId: payload.requestId,
                    message: err && err.message ? err.message : String(err)
                });
                return payload;
            });
        };

        const archiveFiles = filenames => {
            if (filenames.length === 0) {
                logger.log('No staged files found for manifest; skipping archive creation', {
                    requestId: manifest.id
                });
                return null;
            }
            return buildZipArchive(bucket, filenames, format, outputPath, createArchiver);
        };

        const createLinkIfArchived = writtenPath => {
            if (!writtenPath) {
                return null;
            }
            logger.log('Finished writing export archive', {
                requestId: manifest.id,
                outputPath: writtenPath
            });
            return generateAccessLink(writtenPath);
        };

        const cleanupAndReturn = payload => {
            if (payload) {
                logger.log('Generated signed download URL', {
                    requestId: payload.requestId,
                    expires: payload.expires
                });
            }
            return cleanupStaging().then(() => payload);
        };

        return bucket.getFiles({ prefix: stagingPrefix })
            .then(result => result[0].map(file => file.name).filter(name => name.startsWith(stagingPrefix)))
            .then(archiveFiles)
            .then(createLinkIfArchived)
            .then(cleanupAndReturn)
            .then(sendNotification)
            .catch(err => {
                logger.error('Export processing failed', {
                    requestId: manifest.id,
                    message: err && err.message ? err.message : String(err)
                });
                throw err;
            });
    };
};

exports.exportProcessor = functions
    .firestore.document('/manifests/{manifestId}')
    .onCreate(createExportHandler());

exports._internal = {
    UUID_REGEX,
    DEFAULT_EXPIRY_DAYS,
    isValidManifestId,
    computeExpiration,
    convertReceiptsToCsv,
    createExportHandler
};
