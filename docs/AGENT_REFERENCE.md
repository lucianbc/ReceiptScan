# ReceiptScan — Agent & Developer Reference

> **Purpose:** Fast, accurate entry point for future coding agents and contributors working in `lucianbc/ReceiptScan`. Read this file first, then follow the deep-dive links only for the subsystem you are touching.

## 1. Repository Map

| Module / Directory | Stack & Versions | Role |
| --- | --- | --- |
| `app/` (`:app`) | Kotlin `1.5.31`, AGP `7.0.3`, Gradle `7.2`, `minSdk 23`, `compileSdk/targetSdk 30`, `applicationId "com.lucianbc.receiptapp"`, manifest package `com.lucianbc.receiptscan` | Production Android app: live OCR scanning, draft review, spending dashboard, receipt sharing, opt-in dataset collection, cloud export |
| `rxcameraview/` (`:rxcameraview`) | Java 8, `minSdk 23`, `compileSdk/targetSdk 30`, `cameraview:2.0.0-beta04` | Thin decorator (`RxPictureResult`) converting `PictureResult` to RxJava `Observable<Bitmap>` |
| `v2/` (`:v2`) | Kotlin `1.5.31`, Jetpack Compose `1.1.0-beta03`, `minSdk 26`, `compileSdk/targetSdk 31` | Standalone UI rewrite prototype using hardcoded dummy data; no Room, OCR, Firebase, or tests yet |
| `export-backend/` | Firebase Cloud Functions (CommonJS JS, `engines.node: "22"`), `firebase.json`, `firestore.rules`, `storage.rules`, `storage-lifecycle.json`, project `receiptscan-64590` | Firestore `/manifests/{manifestId}` `onCreate` trigger (`exportProcessor`) that zips staged receipts (JSON or CSV), signs download URLs, cleans up staging, and notifies via FCM HTTP v1 |
| `docs/` | Markdown reference (`*.md`) + archival 2019 Romanian BSc thesis (`main.tex`, `chapters/`, `code/`, `figures/`, `*.pdf`) | **Note:** Treat `*.tex` / `docs/code/` / `*.pdf` as historical thesis artifacts; treat `docs/*.md` as current ground truth |
| `.agents/` | `environment.json`, `setup.sh` | Idempotent cloud VM bootstrap script |

## 2. Environment & Canonical Commands

### Toolchain Nuances (Critical for Cloud VMs)
1. **Dual-JDK requirement:** Gradle `7.2` + AGP `7.0.3` + `kapt` **require JDK 11** (`JAVA_HOME=/usr/lib/jvm/java-11-openjdk-<arch>`). Android SDK `cmdline-tools/latest` (`sdkmanager`) **requires JDK 17+**, so invoke `sdkmanager` with `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-<arch>` (handled automatically by `.agents/setup.sh`).
2. **Legacy JCenter artifacts:** `:app` and `:rxcameraview` still depend on four legacy artifacts not published on Maven Central (`com.otaliastudios:cameraview:2.0.0-beta04`, `com.amitshekhar.android:debug-db:1.0.6`, `com.tbuonomo.andrui:viewpagerdotsindicator:2.1.2`, `com.savvi.datepicker:rangepicker:1.3.0`). `.agents/setup.sh` installs `~/.gradle/init.d/maven-mirror.gradle` to route Maven Central via Google's mirror (avoiding HTTP 429s) with a JCenter archive mirror fallback.
3. **Missing `app/google-services.json`:** `app/google-services.json` is gitignored. Without it, `:app:processDebugGoogleServices` fails. Exclude it for offline/CI builds and JVM tests via `-x :app:processDebugGoogleServices`.

### Build, Lint & Test Commands

```bash
# 1. Assemble all Android modules (without google-services.json)
./gradlew :rxcameraview:assembleDebug :v2:assembleDebug :app:assembleDebug \
  -x :app:processDebugGoogleServices --no-daemon

# 2. Run Android JVM unit tests (53 tests in :app)
./gradlew :app:testDebugUnitTest -x :app:processDebugGoogleServices --no-daemon

# 3. Run export-backend ESLint (--max-warnings=0) and Node unit tests (9 tests)
(cd export-backend/functions && npm run lint && npm test)

# 4. Check Spotless formatting (NOTE: legacy codebase has pre-existing formatting drift;
#    avoid bulk-reformatting unrelated files unless explicitly requested)
./gradlew spotlessCheck --no-daemon
```

## 3. Core Invariants & Guardrails for Future Agents

- **Never break `applicationId` vs manifest `package` separation:** `applicationId` is `com.lucianbc.receiptapp`, while Kotlin/manifest `package` is `com.lucianbc.receiptscan`. Always use `${applicationId}.fileprovider` in XML and `"${BuildConfig.APPLICATION_ID}.fileprovider"` in code (`ImagesDao.kt`).
- **Room queries & migrations:** `AppDatabase` is at **version 6** with `exportSchema = true` (`app/schemas/.../1..6.json`) and explicit migrations `MIGRATION_1_2`..`MIGRATION_5_6` (`fallbackToDestructiveMigration()` is intentionally disabled). Any schema change **must** bump version, add a `Migration`, and keep `@Transaction` on `@Relation` queries.
- **RxJava & Room live streams:** Never use `Flowable.zip` across multiple Room tables (use `Flowable.combineLatest(...).distinctUntilChanged()`). Never use `flatMap` on never-completing Room `Flowable`s when switching filters (use `switchMap`). Always provide an `onError` handler on every `.subscribe(...)`, and observe UI callbacks on `AndroidSchedulers.mainThread()`.
- **Fragment lifecycle:** Every `Fragment` must have a public no-arg constructor (use `parentFragmentManager.setFragmentResult` / `setFragmentResultListener`, not lambda constructor args). Always use `viewLifecycleOwner` for DataBinding and `LiveData.observe` inside Fragments, and use `childFragmentManager` for nested pagers.
- **Draft validation invariant:** Never flip `receipt.isDraft = 0` without passing `DraftValidator.validate(draft)` (non-blank `merchantName` and finite non-null `total`), and always await async Room completion before calling `Activity.finish()`.
- **Export security & privacy:**
  - Backend `exportProcessor` MUST validate `manifest.id` as a strict UUID before querying `${manifest.id}/` in Cloud Storage.
  - Never log FCM `notificationToken` or signed download URLs (`index.js` or `NotificationService.kt`).
  - Always validate download URLs with `ExportUrlValidator.isValidDownloadUrl` (`https://` + host) before storing or firing `ACTION_VIEW`.
  - Keep `export-backend/firestore.rules` and `export-backend/storage.rules` create-only with strict schema/size checks until Firebase Auth is integrated.

## 4. Deep-Dive Reference Index

| Document | Read When Working On |
| --- | --- |
| [`ARCHITECTURE.md`](ARCHITECTURE.md) | Package/layer layout, Dagger DI graph, Activities/Fragments/Services/Workers, RxJava/LiveData patterns, `:rxcameraview`, `:v2` Compose prototype |
| [`DATA_AND_CONTRACTS.md`](DATA_AND_CONTRACTS.md) | Room schema & migrations, internal storage/PreferencesDao, ML Kit OCR & heuristic extraction pipeline, Android ↔ Firebase/Cloud Functions/FCM contracts |
| [`VALIDATION_AND_KNOWN_ISSUES.md`](VALIDATION_AND_KNOWN_ISSUES.md) | Complete 32-finding independent validation ledger (`F-01`–`F-32`), what was fixed vs. deferred technical debt, and historical thesis drift |
