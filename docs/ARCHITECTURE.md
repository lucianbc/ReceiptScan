# ReceiptScan — Architecture Reference

## 1. `:app` Layered Architecture

`:app` follows a 3-layer Clean Architecture + MVVM layout under `app/src/main/java/com/lucianbc/receiptscan/`:

```text
presentation/  ──►  domain/  ◄──  infrastructure/
      ▲                ▲                ▲
      └─────────────── di/ ─────────────┘
```

- **`domain/`**: Pure business models, repository interfaces, use cases, and extraction heuristics:
  - `domain/extract/`: `ExtractUseCase`, `ExtractUseCaseImpl` (`@Singleton`), `Extractor`, `Scannable`, `ExtractRepository`, `ReceiptDefaults`, and `rules/` (`RawReceipt`, `ExtractionRules`, `DateUtil`, `PruductsAndTotal.kt` → `ProductsAndTotalStrategy`).
  - `domain/drafts/`: `DraftsUseCase`, `DraftsUseCaseImpl`, `ManageUseCase`, `DraftValidator` / `DraftValidationException`, `DraftsRepository`, models.
  - `domain/receipts/`: `ReceiptsUseCase`, `ReceiptsUseCaseImpl`, `ManageReceiptUseCase`, `SourcesManager` (`ISourcesManager`), `ReceiptsRepository`, models.
  - `domain/export/`: `ExportUseCase`, `ExportRepository`, `ExportException`, `ExportUrlValidator`, `Model.kt` (`Session`, `Status`, `Export`, `FinishedNotification`, `Manifest`, `TextReceipt`, `ImageReceipt`).
  - `domain/collect/`: `CollectRepository`, `CollectingOption`, `ReceiptCollector`, `Model.kt`.
  - `domain/model/`: Shared primitives (`Category`, `ImagePath`).
- **`infrastructure/`**: Android/Firebase/Room implementations:
  - `infrastructure/dao/`: `AppDatabase` (Room v6), `AppDao`, `Converters`, `ImagesDao`, `PreferencesDao`.
  - `infrastructure/entities/`: `ReceiptEntity`, `ProductEntity`, `OcrElementEntity`, `ExportEntity`.
  - `infrastructure/repository/`: `ExtractRepositoryImpl`, `DraftsRepositoryImpl`, `ReceiptsRepositoryImpl`, `ExportRepositoryImpl`, `CollectRepositoryImpl`.
  - `infrastructure/services/`: `ExportService` (foreground upload service), `NotificationService` (`FirebaseMessagingService`).
  - `infrastructure/workers/`: `ReceiptSenderWorker` (`Worker` + `Runner` implementing `ReceiptCollector`), `ChildWorkerFactory`.
  - `infrastructure/ScannableFactory.kt`: Wraps `CameraView` `Frame`/`PictureResult` and gallery `Observable<Bitmap>` into `Scannable` using `FirebaseVisionTextRecognizer`.
- **`presentation/`**: Activities, Fragments, ViewModels, Adapters, custom views, DataBinding adapters:
  - `ReceiptScan.kt`: `DaggerApplication`; registers global `RxJavaPlugins.setErrorHandler`, initializes `WorkManager` with `DaggerAwareWorkerFactory`, creates the export notification channel, and fetches the initial FCM token if missing.
  - `presentation/home/`: `MainActivity`, `HomePagerAdapter` (4 tabs: `EXPORT`, `DRAFTS`, `RECEIPTS`, `SETTINGS`), `drafts/`, `receipts/`, `exports/` (note: `ExportUseCaseImpl` and `UploadUseCase` currently live under `presentation/home/exports/` — tracked in `VALIDATION_AND_KNOWN_ISSUES.md`), `settings/`.
  - `presentation/scanner/`: `ScannerActivity`, `ScannerViewModel`, `ViewfinderFragment`, `ViewfinderViewModel`, `OcrOverlay` (+ `OcrOverlayTransform`), `ProcessingFragment`, `ErrorFragment`, `CameraPermissionFragment`.
  - `presentation/draft/`: `DraftReviewActivity`, `DraftFragment`, `ReceiptImageFragment`, `DraftViewModel`, `ItemsAdapter`.
  - `presentation/receipt/`: `ReceiptActivity`, `ReceiptFragment`, `ReceiptViewModel`, `ShareOptionsSheet`, `ItemsAdapter`.
  - `presentation/components/`: `HorizontalCarousel`, `CenteringStrategies`, `StartSnapHelper`.
  - Shared pickers: `CategoryFragment`, `CurrencyFragment`, `CategoryDisplay.kt`, `Event.kt`.
- **`di/`**: Dagger `2.35.1` + Square `assisted-inject:0.8.1`:
  - `AppComponent` → `AppModule`, `ActivityModule`, `FragmentModule`, `ServiceModule`, `ViewModelModule`, `InterfaceBinds`, `AssistedModule`, `WorkerBinds` (`DaggerAwareWorkerFactory`).

## 2. Components, Navigation & Communication

| Component | Entry / Launch | ViewModel & State | Key Interactions |
| --- | --- | --- | --- |
| `MainActivity` (`exported=true`) | Launcher / notification tap (`PAGE` extra) | Hosts `HomePagerAdapter` (fresh fragments per `getItem`) | Listens to `EventBus` (`ThreadMode.MAIN`) for `Event.CurrencyTapped`, `Event.CategoryTapped`, `Event.ExportForm` to push overlay fragments with tag deduplication |
| `ScannerActivity` (`exported=false`) | `MainActivity` FAB | `ScannerViewModel` (`State`: `NoPermission`, `Allowed`, `Processing`, `Error`; consumable `scannedDraftId` LiveData) | Hosts `ViewfinderFragment` (`CameraView` + `OcrOverlay`), gallery picker (`RESULT_OK` + EXIF orientation), launches `DraftReviewActivity` on scan |
| `DraftReviewActivity` (`exported=false`) | `ScannerActivity` or `DraftsFragment` (`DRAFT_ID`, `CAN_DISCARD`) | `DraftViewModel` (idempotent `init`, `ActionEvent`: `Finished`/`ValidationFailed`/`Error`) | Hosts `DraftFragment`; opens `ReceiptImageFragment`, `CurrencyFragment`, `CategoryFragment`; receives picker results via `FragmentResult` API |
| `ReceiptActivity` (`exported=false`) | `ReceiptsFragment` list tap (`RECEIPT_ID`) | `ReceiptViewModel` (idempotent `init`, main-thread export callbacks) | Hosts `ReceiptFragment` and `ShareOptionsSheet` (`FileProvider`) |
| `ExportService` (`exported=false`) | Started from `ExportFragment` on `FormContainerFragment` result | Foreground notification ID `1` (`FLAG_IMMUTABLE`) | Tracks concurrent exports with `AtomicInteger` + `stopSelf(latestStartId)` in `doFinally`; handles Rx errors cleanly |
| `NotificationService` (`exported=false`) | FCM `MESSAGING_EVENT` | Synchronous `blockingAwait(15s)` in `onMessageReceived` | Validates `https://` URL, updates Room export to `COMPLETE`, posts notification with unique ID (`!= 1`) |
| `ReceiptSenderWorker` | Enqueued uniquely (`collect_receipt_<id>`) on `NetworkType.UNMETERED` | Assisted-injected `CollectingOption`, `CollectRepository`, Firebase | Re-checks `collectingOption.enabled` at runtime, uploads image before deterministic Firestore doc write, bounded classified retries (`MAX_RETRY_ATTEMPTS = 3`) |

### Fragment Result Contracts (`FragmentResult` API)
To ensure all fragments have public no-arg constructors and survive configuration changes:
- `CurrencyFragment`: `REQUEST_KEY = "CURRENCY_PICKER_RESULT"`, bundle key `RESULT_CURRENCY_CODE` (`String`, ISO-4217).
- `CategoryFragment`: `REQUEST_KEY = "CATEGORY_PICKER_RESULT"`, bundle key `RESULT_CATEGORY_NAME` (`String`, `Category.name`).
- `FormContainerFragment`: `REQUEST_KEY = "EXPORT_FORM_RESULT"`, bundle key `RESULT_SESSION` (`Parcelable` `Session`).

## 3. Reactive & Lifecycle Patterns

- **Room multi-table observation:** `DraftsRepositoryImpl.getDraft`, `ReceiptsRepositoryImpl.getReceipt`, and `ReceiptsRepositoryImpl.getAllSpendings` use `Flowable.combineLatest(...).distinctUntilChanged()` (never `Flowable.zip`, which stalls when static tables like `ocrElement` emit only once).
- **Filter cascading (`SourcesManager`):** Uses `switchMap` on `availableMonths`, `categories`, and `transactions` so switching currency/month/category cancels old Room `InvalidationTracker` observers; uses bounded `.replay(1)` and `.autoConnect(1, disposables::add)`, cleared from `ReceiptsViewModel.onCleared()`.
- **Short-lived managers:** `ManageUseCase` and `ManageReceiptUseCase` use `.replay(1).refCount()` so Room observers detach when downstream observers unsubscribe.
- **RecyclerView editing (`draft/ItemsAdapter`):** Registers a single `TextWatcher` pair in `Holder.init` guarded by `isBinding`, and clears `holder.productEntity = null` in `onViewRecycled`.
- **Carousels (`HorizontalCarousel`):** Registers one reusable `OnScrollListener`, guards `childCount > 0` and `spread > 0` against `NaN`, and guards `Centering.setPadding` against null first child.

## 4. Secondary Modules (`:rxcameraview` & `:v2`)

- **`:rxcameraview`**: Single class `com.otaliastudios.cameraview.RxPictureResult` wrapping `PictureResult` with `toBitmap(maxWidth, maxHeight): Observable<Bitmap>` via `CameraUtils.decodeBitmap`. Aligned to `compileSdkVersion 30` / `targetSdkVersion 30`.
- **`:v2`**: Early Jetpack Compose (`1.1.0-beta03`) rewrite prototype (`applicationId "com.lucianbc.receiptscan.v2"`, `minSdk 26`, `targetSdk 31`). Contains `MainActivity`, `Navigation.kt` (4 tabs: Home/Transactions, Drafts, Exports, Settings + Category/Currency/Receipt routes), Material theme files, and stub ViewModels (`HomeViewModelImpl`, etc.) backed by hardcoded dummy data. Not yet connected to Room, ML Kit, or Firebase.
