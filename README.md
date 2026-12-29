# ReceiptScan

**ReceiptScan** is an Android expense-tracking application that lets users scan paper receipts via camera or gallery import, extract merchant/date/line-item fields on-device, review and organize expenses, and export spending archives through Firebase Cloud Functions.

## Repository Layout

| Path | Description |
| --- | --- |
| `app/` | Primary Android application (`applicationId`: `com.lucianbc.receiptapp`, manifest package: `com.lucianbc.receiptscan`, Kotlin 1.5.31, AGP 7.0.3, Room v6, Dagger 2.35.1, RxJava 2, Firebase ML Vision / Firestore / Storage / FCM) |
| `rxcameraview/` | Android library decorator (`RxPictureResult`) exposing `CameraView` bitmap decoding as RxJava `Observable<Bitmap>` |
| `v2/` | Standalone Jetpack Compose (`1.1.0-beta03`) UI prototype with hardcoded preview data |
| `export-backend/` | Firebase Cloud Functions (`exportProcessor` Firestore trigger), `firestore.rules`, `storage.rules`, and `storage-lifecycle.json` for Firebase project `receiptscan-64590` |
| `docs/` | Developer & AI agent Markdown reference (`docs/AGENT_REFERENCE.md`) plus the archival 2019 Romanian BSc thesis (`main.tex`, `chapters/`, PDFs) |
| `.agents/` | Cloud agent environment configuration (`environment.json`, `setup.sh`) |

## Quick Start (Build & Test)

- **Prerequisites:** OpenJDK 11 (for Gradle 7.2 / AGP 7.0.3), Android SDK platforms 30 & 31 + build-tools 30.0.2 & 31.0.0, Node.js 22 (for `export-backend/functions`).
- **`google-services.json` note:** `app/google-services.json` is gitignored. Without it, pass `-x :app:processDebugGoogleServices` to Gradle tasks targeting `:app`.

```bash
# Android debug builds (all 3 modules)
./gradlew :rxcameraview:assembleDebug :v2:assembleDebug :app:assembleDebug -x :app:processDebugGoogleServices --no-daemon

# Android JVM unit tests
./gradlew :app:testDebugUnitTest -x :app:processDebugGoogleServices --no-daemon

# Export backend lint & unit tests
(cd export-backend/functions && npm run lint && npm test)
```

## Documentation

- Start with [`docs/AGENT_REFERENCE.md`](docs/AGENT_REFERENCE.md) for the complete architecture, build/test cheatsheet, data/Firebase contracts, and audit ledger.
- Deep dives:
  - [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)
  - [`docs/DATA_AND_CONTRACTS.md`](docs/DATA_AND_CONTRACTS.md)
  - [`docs/VALIDATION_AND_KNOWN_ISSUES.md`](docs/VALIDATION_AND_KNOWN_ISSUES.md)
