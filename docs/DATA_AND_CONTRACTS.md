# ReceiptScan — Data Layer, OCR Pipeline & Integration Contracts

## 1. Local Persistence (Room v6, Files & Preferences)

### Room Database (`receiptscan.db`, version `6`)
- Defined in `infrastructure/dao/AppDatabase.kt`, schemas exported under `app/schemas/com.lucianbc.receiptscan.infrastructure.dao.AppDatabase/{1..6}.json`.
- Singleton uses corrected double-checked locking (`synchronized(this)`) and registers contiguous migrations `MIGRATION_1_2` through `MIGRATION_5_6` (`AppDatabase.ALL_MIGRATIONS`):
  - `1 → 2`: Replaces `draft` table with `receipt` (`isLinked == 0` → `isDraft = 1`), rebuilds `ocrElement` and `productDraft` with `FOREIGN KEY(receiptId) REFERENCES receipt(id) ON DELETE CASCADE` and indices (`index_ocrElement_receiptId`, `index_productDraft_receiptId`), then drops `draft`.
  - `2 → 3`: No-op (identical schema).
  - `3 → 4`: Adds `receipt.category TEXT NOT NULL DEFAULT 'NotAssigned'` and creates `export` table.
  - `4 → 5`: Adds `export.creationTimestamp INTEGER NOT NULL DEFAULT 0`.
  - `5 → 6`: No-op (identical schema).

| Table | Entity | Key Columns & Types | Notes |
| --- | --- | --- | --- |
| `receipt` | `ReceiptEntity` | `id` (PK), `imagePath` (`TEXT`), `merchantName` (`TEXT?`), `date` (`INTEGER?` epoch sec), `total` (`REAL?`), `currency` (`TEXT?` ISO-4217), `category` (`TEXT`), `creationTimestamp` (`INTEGER`), `isDraft` (`INTEGER`: `1`=draft, `0`=validated) | `AppDao.validate` enforces non-null/non-blank `merchantName`, non-null `total`, `date`, `currency` |
| `productDraft` | `ProductEntity` | `id` (PK autogen), `name`, `price`, `receiptId` (FK → `receipt.id` CASCADE, indexed) | Stores line items for both drafts and validated receipts |
| `ocrElement` | `OcrElementEntity` | `id` (PK autogen), `text`, `top`, `left`, `bottom`, `right`, `receiptId` (FK → `receipt.id` CASCADE, indexed) | Inserted once at scan time; never modified during draft review |
| `export` | `ExportEntity` | `id` (PK UUID), `firstDate`, `lastDate`, `content`, `format`, `status`, `downloadLink`, `creationTimestamp` | Tracks cloud export lifecycle (`UPLOADING` → `WAITING_DOWNLOAD` → `COMPLETE`) |

- **TypeConverters (`Converters.kt`):**
  - `Date` ↔ `Long` **epoch seconds** (`date.time / 1000` / `value * 1000`).
  - `Currency` ↔ ISO-4217 `currencyCode` (`"RON"`, `"EUR"`, etc.).
  - `Category`, `Session.Content`, `Session.Format`, `Status` ↔ enum `.name`.
- **Export date range queries (`AppDao.kt` + `ExportRepositoryImpl.kt`):**
  - Annotated `@Transaction` (required for `@Relation`), filtered by `isDraft = 0`, and use half-open `[startOfDay(firstDate), startOfNextDay(lastDate))` epoch seconds so non-midnight timestamps on the end date are never truncated.

### Internal Image Storage & `FileProvider`
- `ImagesDao` saves JPEGs (`scan_<uuid>.JPEG`, quality `100`) to `Context.MODE_PRIVATE` internal storage (`filesDir`), checks `Bitmap.compress` return value, closes `FileInputStream` via `.use { }`, deletes files when drafts are discarded (`DraftsRepositoryImpl.delete`), and shares URIs via `FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)`.
- `file_sharing_paths.xml` currently grants `<files-path path="/" name="root" />`.

### `SharedPreferences` (`PreferencesDao.kt`)
| Key | Type / Default | Purpose |
| --- | --- | --- |
| `CATEGORY` | `Category.NotAssigned` | Default category for newly scanned receipts |
| `CURRENCY` | `RON` | Default currency for newly scanned receipts |
| `SEND_RECEIPT` | `false` (`@Volatile` cached) | User opt-in for anonymous receipt dataset collection (`CollectingOption.enabled`) |
| `APP_ID` | Generated UUID | Anonymous app installation identifier |
| `NOTIFICATION_TOKEN` | `String?` (`null` if missing/blank/`"None"`) | Cached FCM registration token for export completion push notifications |

## 2. OCR & Heuristic Extraction Pipeline

1. **Input acquisition (`ScannerActivity`, `ViewfinderFragment`, `ScannableFactory`):**
   - Live viewfinder frames (`CameraView` `FrameProcessor`) feed `ExtractUseCase.feedPreview()` (throttled to `5f` fps in `AppModule.kt`) and update `OcrOverlay.setImageSourceInfo(width, height, rotation)` for center-crop box mapping (`OcrOverlayTransform`).
   - Camera captures (`PictureResult`) and gallery imports (`RESULT_OK` + EXIF orientation rotation via `ExifInterface`) are wrapped in `ScannableFactory` with `.cache()` so bitmaps are decoded once.
2. **State machine (`ExtractUseCaseImpl`, `@Singleton`):**
   - States: `Idle` → `Processing` → `Idle` (or `Error(Throwable)`).
   - Synchronized via `stateLock` inside `Single.defer`: rejects concurrent calls while `Processing`, but allows recovery/re-entry from `Error`.
3. **Heuristic extraction (`Extractor` → `domain/extract/rules/`):**
   - `Extractor` materializes `OcrElements` to a `List` once (safe for single-use `Sequence`s).
   - `RawReceipt.create`: sorts boxes by vertical midpoint `mid`, merges boxes onto the same line when `crtBox.mid - lastBox.mid < 0.5f * (crtBox.height + lastBox.height) / 2`, and sorts every line (including the final flushed line) by `left`.
   - `extractMerchant`: skips lines `< 2` chars; concatenates the first two lines if both exceed `1.2 * averageLineHeight`, the second has `< 2` words, and vertical gap `< averageLineHeight`.
   - `extractDate` / `DateUtil`: matches 10 date formats with `(?<![\doO])...(?![\doO])` boundaries (and `(?:19|20)` prefix for `yyyyMMdd`), replaces OCR `[Oo]` → `0`, parses with per-call non-lenient `SimpleDateFormat`, and picks the valid date closest to `now` (falling back to `Date()`).
   - `ProductsAndTotalStrategy`: detects left-aligned keys and right-aligned prices within `10%` of receipt horizontal bounds, matches total keywords (`total|amount|summe`, case-insensitive), resets `lastKey` after each price match/discard, selects highest total, and keeps products positioned above the total.

## 3. Firebase & `export-backend/` Contracts

Firebase project ID: `receiptscan-64590` (`export-backend/.firebaserc`).

### Contract A: Cloud Export (`UploadUseCase` → Storage/Firestore → `exportProcessor` → FCM → `NotificationService`)

1. **Empty-range guard (client):** `UploadUseCase` queries Room receipts first; if empty, fails with `ExportException.Cause.EMPTY_RANGE` before creating any Room `export` row, Storage blob, or Firestore manifest.
2. **Storage staging upload:**
   - Path: `{manifestId}/receipt_{1..N}.json` (UTF-8 JSON serialized from clean DTOs: `merchantName`, `date`, `total`, `currency` ISO-4217 code, `category`, `products: [{name, price}]`, plus `imagePath` for `TextAndImage` — internal SQLite `id`/`receiptId` are stripped).
   - Images (when `TextAndImage`): `{manifestId}/{imagePath}`.
3. **Firestore trigger write:**
   - Collection `/manifests/{autoId}`:
     ```json
     {
       "id": "<uuid-v4>",
       "notificationToken": "<fcm-token-or-null>",
       "firstDate": "<Timestamp>",
       "lastDate": "<Timestamp>",
       "content": "TextOnly | TextAndImage",
       "format": "JSON | CSV"
     }
     ```
4. **Cloud Function (`export-backend/functions/index.js` — `exportProcessor`):**
   - Validates `manifest.id` against strict UUID regex (`UUID_REGEX`) and queries strictly `prefix: "${manifest.id}/"`.
   - Validates `manifest.format` (`JSON` or `CSV`; defaults to `JSON`, aborts on unknown formats).
   - Aborts early without opening `archiver` or GCS write streams if 0 staged files exist.
   - Streams files **sequentially** (max read concurrency = 1) into `downloads/<crypto.randomUUID()>.zip`; for `CSV` format, parses staged JSON receipts into `transactions.csv` & `products.csv` while keeping any sibling images.
   - Attaches `zip.on('error')` and `outputBucket.on('error')` handlers with `zip.abort()` / `outputBucket.destroy()` cleanup.
   - Computes fixed `+30 days` expiration (`now + 30 * 86400_000`) serialized as ISO-8601 (`expires`).
   - Best-effort deletes staging files (`${manifest.id}/`) and the processed `/manifests/{manifestId}` document.
   - Sends FCM HTTP v1 data message via `admin.messaging().send({ token, data: { url, expires, requestId } })` without logging `notificationToken` or `url`.
5. **Android FCM receipt (`NotificationService`):**
   - Parses `requestId` and validates `url` via `ExportUrlValidator.isValidDownloadUrl` (`https://` + non-blank host).
   - Synchronously executes `exportUseCase.markAsFinished` + completion notification (`blockingAwait(15s)`) using a notification ID distinct from `ExportService.FOREGROUND_NOTIFICATION_ID` (`1`).

### Contract B: Anonymous Opt-In Dataset Collection (`ReceiptSenderWorker`)
- Enqueued on draft validation (`ManageUseCase.moveToValid`) only when `CollectingOption.enabled == true`, using unique WorkManager job `collect_receipt_<id>` on `NetworkType.UNMETERED`.
- Re-checks `collectingOption.enabled` inside `doWork()` (respecting opt-out toggled before Wi-Fi runs).
- Uploads image **first** to Storage `collected/{imagePath}`, then writes deterministic Firestore document `/collected/{appId}_{imagePath}` with canonical ISO-4217 `currency` string (`"RON"`), `category` name, `product`, and `ocrElements`.
- Retries transient errors (`IOException`, `UNAVAILABLE`, recoverable `StorageException`) up to `MAX_RETRY_ATTEMPTS = 3`; permanently fails invalid/missing-file errors immediately.

### Contract C: Security Rules & Lifecycle (`export-backend/`)
- `export-backend/firestore.rules`: Default-deny all reads/updates/deletes/unknown collections; create-only on `/manifests/{manifestId}` (strict UUID `id`, enum checks, `firstDate <= lastDate`, rejects `"None"` token) and `/collected/{docId}` (strict map/bounds validation).
- `export-backend/storage.rules`: Denies all reads/updates/deletes and `/downloads/**`; create-only (`<= 15 MB`) on `/collected/scan_*.JPEG` and `/{uuid}/receipt_*.json` or `/{uuid}/scan_*.JPEG`.
- `export-backend/storage-lifecycle.json`: GCS lifecycle rule auto-deleting `downloads/` objects after 30 days (apply via `gsutil lifecycle set export-backend/storage-lifecycle.json gs://<bucket>`).
