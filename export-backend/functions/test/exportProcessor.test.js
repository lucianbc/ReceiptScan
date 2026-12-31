const test = require('node:test');
const assert = require('node:assert/strict');
const { EventEmitter } = require('events');
const { PassThrough, Readable, Writable } = require('stream');
const archiver = require('archiver');
const { _internal } = require('../index');

const VALID_UUID = '123e4567-e89b-12d3-a456-426614174000';
const SECOND_UUID = '987fcdeb-51a2-43d7-b890-123456789abc';

const createMockEvent = (manifest, onDelete) => ({
    data: () => manifest,
    ref: {
        delete: () => {
            if (onDelete) {
                return onDelete();
            }
            return Promise.resolve();
        }
    }
});

const createMockBucket = options => {
    const opts = options || {};
    const filesMap = opts.files || {};
    const stats = {
        getFilesCalls: [],
        createWriteStreamCalls: [],
        deleteFilesCalls: [],
        signedUrlCalls: [],
        activeReads: 0,
        maxConcurrentReads: 0,
        writtenChunks: []
    };

    const bucket = {
        getFiles: query => {
            stats.getFilesCalls.push(query);
            if (opts.getFilesError) {
                return Promise.reject(opts.getFilesError);
            }
            const prefix = query.prefix || '';
            const matching = Object.keys(filesMap)
                .filter(name => name.startsWith(prefix))
                .map(name => ({ name }));
            return Promise.resolve([matching]);
        },
        deleteFiles: query => {
            stats.deleteFilesCalls.push(query);
            if (opts.deleteFilesError) {
                return Promise.reject(opts.deleteFilesError);
            }
            return Promise.resolve();
        },
        file: fileName => ({
            createReadStream: () => {
                stats.activeReads += 1;
                if (stats.activeReads > stats.maxConcurrentReads) {
                    stats.maxConcurrentReads = stats.activeReads;
                }
                if (opts.readErrorOn === fileName) {
                    const errStream = new Readable({ read() {} });
                    process.nextTick(() => {
                        stats.activeReads -= 1;
                        errStream.emit('error', new Error(`read failed for ${fileName}`));
                    });
                    return errStream;
                }
                const payload = filesMap[fileName] || '';
                const stream = new PassThrough();
                stream.on('end', () => {
                    stats.activeReads -= 1;
                });
                process.nextTick(() => {
                    stream.end(Buffer.from(payload));
                });
                return stream;
            },
            createWriteStream: uploadOptions => {
                stats.createWriteStreamCalls.push({ fileName, uploadOptions });
                const ws = new Writable({
                    write(chunk, _enc, cb) {
                        stats.writtenChunks.push(Buffer.from(chunk));
                        cb();
                    }
                });
                return ws;
            },
            getSignedUrl: urlOptions => {
                stats.signedUrlCalls.push({ fileName, urlOptions });
                const signedUrl = opts.signedUrl ||
                    `https://storage.googleapis.com/bucket/${fileName}?Signature=SECRET_SIG_TOKEN`;
                return Promise.resolve([signedUrl]);
            }
        })
    };

    return { bucket, stats };
};

test('isValidManifestId accepts valid UUIDs and rejects traversal or reserved prefixes', () => {
    assert.equal(_internal.isValidManifestId(VALID_UUID), true);
    assert.equal(_internal.isValidManifestId(''), false);
    assert.equal(_internal.isValidManifestId(null), false);
    assert.equal(_internal.isValidManifestId('downloads'), false);
    assert.equal(_internal.isValidManifestId('collected'), false);
    assert.equal(_internal.isValidManifestId('../downloads'), false);
    assert.equal(_internal.isValidManifestId(`${VALID_UUID}/extra`), false);
});

test('computeExpiration avoids JS setMonth overflow and produces +30 days ISO-8601', () => {
    const jan31 = new Date('2025-01-31T12:00:00.000Z');
    const exp = _internal.computeExpiration(jan31, 30);
    assert.equal(exp.toISOString(), '2025-03-02T12:00:00.000Z');
});

test('rejects invalid manifest.id before touching Cloud Storage', () => {
    const { bucket, stats } = createMockBucket({
        files: { 'downloads/secret.zip': 'secret' }
    });
    const logs = [];
    const handler = _internal.createExportHandler({
        getBucket: () => bucket,
        getMessaging: () => {
            throw new Error('messaging should not be called');
        },
        logger: {
            log: (...a) => logs.push(a),
            error: (...a) => logs.push(a)
        }
    });

    return handler(createMockEvent({ id: '', notificationToken: 'tok' }))
        .then(res => {
            assert.equal(res, null);
            assert.equal(stats.getFilesCalls.length, 0);
            assert.equal(stats.createWriteStreamCalls.length, 0);
            return null;
        });
});

test('rejects unsupported manifest.format without writing ZIP or sending FCM', () => {
    const { bucket, stats } = createMockBucket({
        files: { [`${VALID_UUID}/receipt_1.json`]: '{}' }
    });
    const handler = _internal.createExportHandler({
        getBucket: () => bucket,
        getMessaging: () => {
            throw new Error('messaging should not be called');
        },
        logger: { log: () => {}, error: () => {} }
    });

    return handler(createMockEvent({ id: VALID_UUID, format: 'XML', notificationToken: 'tok' }))
        .then(res => {
            assert.equal(res, null);
            assert.equal(stats.getFilesCalls.length, 0);
            assert.equal(stats.createWriteStreamCalls.length, 0);
            return null;
        });
});

test('aborts cleanly on empty staging prefix without opening GCS write stream or sending FCM', () => {
    const { bucket, stats } = createMockBucket({ files: {} });
    let manifestDeleted = false;
    const handler = _internal.createExportHandler({
        getBucket: () => bucket,
        getMessaging: () => {
            throw new Error('messaging should not be called');
        },
        logger: { log: () => {}, error: () => {} }
    });

    return handler(createMockEvent(
        { id: VALID_UUID, format: 'JSON', notificationToken: 'tok' },
        () => {
            manifestDeleted = true;
            return Promise.resolve();
        }
    )).then(res => {
        assert.equal(res, null);
        assert.deepEqual(stats.getFilesCalls, [{ prefix: `${VALID_UUID}/` }]);
        assert.equal(stats.createWriteStreamCalls.length, 0);
        assert.equal(manifestDeleted, true);
        return null;
    });
});

test('streams files sequentially, uses FCM v1 send(), cleans up staging, and never logs secrets', () => {
    const files = {};
    for (let i = 1; i <= 5; i += 1) {
        files[`${VALID_UUID}/receipt_${i}.json`] = JSON.stringify({
            merchantName: `Shop ${i}`,
            total: i * 10
        });
    }
    const { bucket, stats } = createMockBucket({ files });
    const sentMessages = [];
    const logged = [];
    let manifestDeleted = false;

    const handler = _internal.createExportHandler({
        getBucket: () => bucket,
        getMessaging: () => ({
            send: msg => {
                sentMessages.push(msg);
                return Promise.resolve('msg-id-1');
            }
        }),
        generateUuid: () => SECOND_UUID,
        now: () => new Date('2025-01-31T12:00:00.000Z'),
        logger: {
            log: (...args) => logged.push(JSON.stringify(args)),
            error: (...args) => logged.push(JSON.stringify(args))
        }
    });

    const secretToken = 'SUPER_SECRET_FCM_TOKEN_999';
    return handler(createMockEvent(
        { id: VALID_UUID, format: 'JSON', notificationToken: secretToken },
        () => {
            manifestDeleted = true;
            return Promise.resolve();
        }
    )).then(payload => {
        assert.equal(stats.maxConcurrentReads, 1);
        assert.deepEqual(stats.getFilesCalls, [{ prefix: `${VALID_UUID}/` }]);
        assert.equal(stats.createWriteStreamCalls.length, 1);
        assert.equal(stats.createWriteStreamCalls[0].fileName, `downloads/${SECOND_UUID}.zip`);
        assert.ok(Buffer.concat(stats.writtenChunks).length > 22);
        assert.deepEqual(stats.deleteFilesCalls, [{ prefix: `${VALID_UUID}/` }]);
        assert.equal(manifestDeleted, true);

        assert.equal(sentMessages.length, 1);
        assert.equal(sentMessages[0].token, secretToken);
        assert.equal(sentMessages[0].data.requestId, VALID_UUID);
        assert.equal(sentMessages[0].data.expires, '2025-03-02T12:00:00.000Z');
        assert.equal(payload.requestId, VALID_UUID);

        const allLogs = logged.join('\n');
        assert.equal(allLogs.includes(secretToken), false);
        assert.equal(allLogs.includes('SECRET_SIG_TOKEN'), false);
        return null;
    });
});

test('supports CSV format by converting JSON receipts into transactions.csv and products.csv', () => {
    const csv = _internal.convertReceiptsToCsv([
        {
            merchantName: 'Cafe, "Central"',
            date: '2025-01-15',
            total: 15.5,
            currency: 'RON',
            category: 'Coffee',
            imagePath: 'scan_1.JPEG',
            products: [
                { name: 'Latte', price: 15.5 }
            ]
        }
    ]);
    assert.ok(csv.transactionsCsv.includes('"Cafe, ""Central"""'));
    assert.ok(csv.productsCsv.includes('1,Latte,15.5'));

    const files = {
        [`${VALID_UUID}/receipt_1.json`]: JSON.stringify({
            merchantName: 'Shop',
            date: '2025-01-15',
            total: 10,
            currency: 'RON',
            category: 'Grocery',
            products: [{ name: 'Bread', price: 10 }]
        })
    };
    const { bucket, stats } = createMockBucket({ files });
    const handler = _internal.createExportHandler({
        getBucket: () => bucket,
        getMessaging: () => ({ send: () => Promise.resolve('ok') }),
        generateUuid: () => SECOND_UUID,
        logger: { log: () => {}, error: () => {} }
    });

    return handler(createMockEvent({ id: VALID_UUID, format: 'CSV', notificationToken: 'None' }))
        .then(payload => {
            assert.equal(payload.requestId, VALID_UUID);
            const zipBuf = Buffer.concat(stats.writtenChunks);
            assert.ok(zipBuf.includes(Buffer.from('transactions.csv')));
            assert.ok(zipBuf.includes(Buffer.from('products.csv')));
            return null;
        });
});

test('handles archiver error event cleanly without uncaughtException and aborts/destroys streams', () => {
    const { bucket } = createMockBucket({
        files: { [`${VALID_UUID}/receipt_1.json`]: '{}' }
    });
    let aborted = false;

    const fakeArchiverFactory = () => {
        const fakeZip = new EventEmitter();
        fakeZip.pipe = () => fakeZip;
        fakeZip.append = () => {
            process.nextTick(() => {
                fakeZip.emit('error', new Error('simulated archiver failure'));
            });
        };
        fakeZip.finalize = () => {};
        fakeZip.abort = () => {
            aborted = true;
        };
        return fakeZip;
    };

    const handler = _internal.createExportHandler({
        getBucket: () => bucket,
        createArchiver: fakeArchiverFactory,
        getMessaging: () => {
            throw new Error('messaging should not be called');
        },
        logger: { log: () => {}, error: () => {} }
    });

    return assert.rejects(
        handler(createMockEvent({ id: VALID_UUID, format: 'JSON' })),
        /simulated archiver failure/
    ).then(() => {
        assert.equal(aborted, true);
        return null;
    });
});

test('real archiver rejects cleanly when GCS read stream errors', () => {
    const { bucket } = createMockBucket({
        files: { [`${VALID_UUID}/receipt_1.json`]: '{}' },
        readErrorOn: `${VALID_UUID}/receipt_1.json`
    });
    const handler = _internal.createExportHandler({
        getBucket: () => bucket,
        createArchiver: archiver,
        getMessaging: () => {
            throw new Error('messaging should not be called');
        },
        logger: { log: () => {}, error: () => {} }
    });

    return assert.rejects(
        handler(createMockEvent({ id: VALID_UUID, format: 'JSON' })),
        /read failed/
    );
});
