# OpenNutriLens — Product & Engineering Roadmap

> **Single Source of Truth:** Always read this file before starting work. Check off `[x]` items only after the corresponding feature is complete, verified, and tested.

---

## Project Vision

**OpenNutriLens** (`com.mgdevlab.opennutrilens`, MGDevLab) is an open-source (MIT), zero-subscription, **BYOK (Bring Your Own Key)** calorie and macro tracker (*"Not Another Fitness App"*).

* **Zero Lock-in & Zero Subscription:** Users bring their own AI API key (stored locally with hardware-backed encryption) and keep full ownership of their nutrition history.
* **Central European Focus (EN / HU / SK):** Full localization in English (default), Hungarian (`hu`), and Slovak (`sk`), paired with Open Food Facts v2 lookup and a self-learning AI nutrition-table photo fallback for local products.
* **Honest AI Meal Breakdown:** Multimodal photo and voice logging breaks meals down into editable ingredient rows plus a separate hidden fat/oil row so users stay in control of portion and cooking-fat estimates.
* **Native Speech-to-Text:** Fast hands-free logging via native speech recognition (`RecognizerIntent` on Android).
* **3-Tier Data Safety:**
  1. **Bidirectional Health Connect `NutritionRecord` sync** with `clientRecordId` deduplication.
  2. **Android Auto Backup** (excluding encrypted API keys).
  3. **1-tap JSON / CSV Export & Import** for portable, human-readable backups.

---

## Tech Stack & Dependencies

* **UI & Shared Core:** Compose Multiplatform (Material 3 + Material Icons Extended) in `:shared`, thin `:androidApp` and `iosApp` entry points
* **Navigation:** Navigation 3 (`org.jetbrains.androidx.navigation3:navigation3-ui`)
* **Lifecycle & Architecture (MVI):** JetBrains Lifecycle ViewModel Compose (`androidx.lifecycle:lifecycle-viewmodel-compose`)
* **Dependency Injection:** Koin (`koin-core`, `koin-compose`, `koin-compose-viewmodel`, `koin-android`)
* **Local Persistence:** SQLDelight (`app.cash.sqldelight:runtime`, `coroutines-extensions`, `android-driver`, `native-driver`, `sqlite-driver` for tests)
* **Networking & Serialization:** Ktor Client (`core`, `okhttp`, `darwin`, `content-negotiation`, `serialization-kotlinx-json`) + `kotlinx.serialization`
* **Date & Time:** `org.jetbrains.kotlinx:kotlinx-datetime`
* **Images:** Coil 3 (`coil-compose`, `coil-network-ktor3`)
* **Android Platform Integrations:** `androidx.health.connect:connect-client`, `com.google.android.gms:play-services-code-scanner`, `androidx.security:security-crypto`
* **Testing:** `kotlin-test`, `kotlinx-coroutines-test`, `ktor-client-mock`, `app.cash.sqldelight:sqlite-driver`
* **Current Repository Baseline:** Gradle `9.9.3`, AGP `9.3.1`, Kotlin `2.5.0`, Compose Multiplatform `1.13.0` (`:shared`, `:androidApp`, `iosApp`)

---

## Feature-Based Roadmap

- [x] **Setup & Design System** (Branch: `feat/project-setup`)
  * KMP dependencies (`libs.versions.toml`, `:shared`, `:androidApp`), package rename to `com.mgdevlab.opennutrilens`, `minSdk` 26 for Health Connect
  * Navigation 3, Koin DI, and SQLDelight baseline setup
  * CI workflow (`.github/workflows/ci.yml`)
  * *Terracotta & Sage* Material 3 theme (`core/designsystem/`) with tabular figures (`tnum`) and EN/HU/SK baseline strings
  * `core/platform/` `expect`/`actual` interfaces (`SecureKeyStore`, `SpeechRecognizerBridge`, `BarcodeScannerBridge`, `HealthConnectBridge`, `BackupFileBridge`)
  * `AndroidManifest.xml` Auto Backup rules & Health Connect permissions/rationale setup

- [ ] **Dashboard & Offline Meal Log** (Branch: `feat/dashboard`)
  * SQLDelight database schema & queries (meals, meal items, daily goals, quick templates)
  * `dashboard` feature (`domain/`, `data/`, `presentation/` MVI)
  * `< Ma >` date switcher, 4 macro progress bars (`KCAL` / `P` / `C` / `F`) with tabular figures
  * Manual meal entry, edit/delete items, and 1-tap meal templates

- [ ] **BYOK AI Logger – Photo & Speech** (Branch: `feat/ai-logger`)
  * `settings` feature: encrypted API key storage, fast vs. complex model selector, API key test button, daily macro goals
  * `logger` BottomSheet: 1024px image compression, `RecognizerIntent` mic dictation, Gemini Structured Output
  * Live editable AI Preview Card (editable ingredients + separate hidden fat/oil row)

- [ ] **Barcode Scanner & Self-Learning Label Reader** (Branch: `feat/barcode-scanner`)
  * `GmsBarcodeScanner` integration behind `core/platform/`
  * Local `cached_barcodes` SQLDelight table for instant offline/repeat hits
  * Open Food Facts v2 API client
  * Self-learning AI nutrition-label photo fallback that parses labels and caches the barcode locally

- [ ] **Bidirectional Health Connect & Backup – v1.0 Release** (Branch: `feat/health-sync`)
  * Bidirectional Health Connect `NutritionRecord` sync with `clientRecordId` deduplication
  * 1-tap JSON / CSV Export & Import
  * Complete EN / HU / SK localization pass
  * Production `README.md` & `LICENSE` (MIT)

- [ ] **Wear OS & Galaxy Watch Tile – v1.1** (Branch: `feat/wear-os`)
  * `:wear` Compose for Wear OS app (voice dictation + quick templates)
  * Galaxy Watch swipeable macro summary Tile
  * Wearable Data Layer sync with phone app

- [ ] **Multi-Provider AI & iOS – v2.0** (Branch: `feat/multi-provider-ios`)
  * OpenRouter, Claude, OpenAI, and DeepSeek provider adapters
  * `iosMain` platform implementations (HealthKit, VisionKit, Apple Speech)
