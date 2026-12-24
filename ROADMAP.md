# OpenNutriLens — Product & Engineering Roadmap

> **Single Source of Truth:** Always read this file before starting work. Check off `[x]` items only after the corresponding feature is complete, verified, and tested.

---

## Project Vision & Core Purpose

**OpenNutriLens** (`com.mgdevlab.opennutrilens`, MGDevLab) is an open-source (MIT), zero-subscription, **BYOK (Bring Your Own Key)** calorie and macro tracker (*"Not Another Fitness App"*).

> **Core Purpose:** The fastest, ad-free, subscription-free macro & calorie log tailored for Central Europe, where your own AI key does the heavy lifting and your data stays 100% yours.

* **Zero Lock-in & Zero Subscription:** Users bring their own Gemini API key (stored locally with hardware-backed encryption) and keep full ownership of their nutrition history—no backend server, no paywalls, no data mining.
* **Honest AI Meal Breakdown & Hidden Fats:** Multimodal photo and voice logging breaks meals down into editable ingredient rows plus a separate hidden fat/oil row so users stay in control of portion and cooking-fat estimates.
* **Central European Focus (EN / HU / SK):** Full localization in English (default), Hungarian (`hu`), and Slovak (`sk`), paired with Open Food Facts v2 lookup and a self-learning AI nutrition-table photo fallback for local products.
* **10-Second Frictionless Logging:** Native speech-to-text (`RecognizerIntent` on Android), 1024px photo compression, and 1-tap offline meal templates.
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

### v1.0 — Must-Have MVP & Release

- [x] **0. Setup & Design System** (Branch: `feat/project-setup`)
  - [x] KMP dependencies (`libs.versions.toml`, `:shared`, `:androidApp`), package rename to `com.mgdevlab.opennutrilens`, `minSdk` 26 for Health Connect
  - [x] Navigation 3, Koin DI, and SQLDelight baseline setup
  - [x] CI workflow (`.github/workflows/ci.yml`)
  - [x] *Terracotta & Sage* Material 3 theme (`core/designsystem/`) with tabular figures (`tnum`) and EN/HU/SK baseline strings
  - [x] `core/platform/` `expect`/`actual` interfaces (`SecureKeyStore`, `SpeechRecognizerBridge`, `BarcodeScannerBridge`, `HealthConnectBridge`, `BackupFileBridge`)
  - [x] `AndroidManifest.xml` Auto Backup rules & Health Connect permissions/rationale setup

- [x] **1. Database & Domain Core** (Branch: `feat/database-schema`)
  - [x] SQLDelight `.sq` schema & queries (`user_profile`, `daily_goals`, `logged_meals` with `meal_slot` & stable UUID, `meal_items`, `saved_templates`, `cached_barcodes` with serving/package weights, `app_preferences`)
  - [x] Pure Kotlin `domain/` models and repository interfaces + unit tests (`sqlite-driver`)

- [x] **2. Onboarding** (Branch: `feat/onboarding`)
  - [x] 9-step single-decision-per-screen onboarding wizard (`onboarding_completed` flag): branded Welcome (`app_logo`), primary goal (`-20%` / `TDEE` / `+12%`), biological sex cards, 3-in-1 tactile snap-scrolling ruler/direct-type/stepper pickers (`TactileRulerPicker` for age, height, weight), activity level (`1.2×`..`1.9×`), animated plan summary (`AnimatedPlanSummaryCard` with Terracotta calorie ring, macro share bars & hydration pill), and optional BYOK Gemini API key setup with Google AI Studio launcher & expandable guide ("Skip for now")
  - [x] Navigation routing from `Onboarding` to `Dashboard`

- [x] **3. Dashboard — Daily Overview** (Branch: `feat/dashboard`)
  - [x] Replace `SetupHome` with production Dashboard (`domain/`, `data/`, `presentation/` MVI)
  - [x] `< Ma >` date switcher for reviewing past days and logging retroactively
  - [x] 4 macro progress bars (`KCAL` / `P` / `C` / `F`) with tabular figures (`tnum`)
  - [x] 4 fixed meal sections (*Breakfast / Lunch / Dinner / Snack*) with per-section subtotals, per-section `+` buttons, meal cards (source icon, name, grams, kcal), proportional gram editing (with manual macro override), and delete
  - [x] Floating `+` FAB (opens logger on AI tab) and Settings top bar action

- [x] **4. Manual Meal Log & 1-Tap Templates** (Branch: `feat/manual-meal-log`)
  - [x] Dedicated focused `BottomSheet` per logging mode from `DashboardSpeedDialFab` (`Search`, `Templates`, `Manual`, plus clean placeholders for `AI Photo & Voice` & `Barcode`) with time-based automatic `MealSlot` pre-selection and editable slot chips (no redundant inner tab bar; meal-section `+` opens `Search` for that slot)
  - [x] Dedicated `Search` sheet (searches all sources): filter chips (`All | History | Base Foods | Templates`), recent/frequent empty state, inline portion selector (`1 pc` / `100g` / custom g), and multi-add stay-open flow across built-in offline base food database (~120–150 Central European staples in EN/HU/SK), logged meal history, cached barcodes, and saved templates
  - [x] Clean `Manual` sheet (no search bar): fast single-item form with auto-kcal calculation + optional expandable multi-ingredient composite meal builder + "Save as Template" toggle
  - [x] Dedicated `Templates` sheet (100% offline, 0 API calls): searches **only user-created templates**, clearly badged as user-created templates, with 1-tap logging + save from `Manual` entry & `EditMealSheet`

- [x] **4b. Statistics & History** (Branch: `feat/statistics`)
  - [x] 3rd Bottom `NavigationBar` tab (*Stats* / *Statisztika*) between *Today* and *Settings*
  - [x] Weekly & monthly calorie, macro, and hydration trend charts (`tnum`) with date-range & calendar picker (`onboardingDate..today`)
  - [x] Day drill-down view showing full meal breakdown, ingredient rows, and daily goal adherence

- [x] **5. Settings** (Branch: `feat/settings`)
  - [x] Encrypted BYOK Gemini API key management (`SecureKeyStore`) + **"Test Key"** button
  - [x] 2-way model toggle (*Fast* vs. *Complex* with model IDs managed in code)
  - [x] Daily calorie & macro goal editor (plus profile/TDEE recalculation), language selector (EN / HU / SK), and light/dark theme toggle

- [x] **6. AI Logger — Photo & Speech** (Branch: `feat/ai-logger`)
  - [x] Photo capture / gallery picker with 1024px max-width JPEG (80%) compression
  - [x] Native `RecognizerIntent` microphone dictation button alongside text input
  - [x] Gemini API Structured Output (`kotlinx.serialization` JSON schema)
  - [x] Live editable AI Preview Card (editable ingredient rows + separate hidden fat/oil row + confidence badge + proportional gram scaling with manual macro override)

- [x] **7. Barcode Scanner & Self-Learning Label Reader** (Branch: `feat/barcode-scanner`)
  - [x] `GmsBarcodeScanner` integration via `BarcodeScannerBridge`
  - [x] Lookup order: local `cached_barcodes` SQLDelight table → Open Food Facts v2 API (plus online Open Food Facts text search with product images displayed below local results)
  - [x] Portion quick-chips on log: `100g` / `1 serving` / `Whole package` / custom grams
  - [x] Self-learning AI nutrition-label photo fallback that parses 100g values (plus serving/package weight when present) and caches the barcode locally

- [x] **8. Wear OS & Galaxy Watch Tile** (Branch: `feat/wear-os`)
  - [x] Lightweight `:wear` Compose for Wear OS app (2 pages: Water with circular arc, `+`/`−` undo & custom containers; Macro glance for eaten/remaining)
  - [x] Switchable theme mode (minimal OLED basic colors vs. full *Terracotta & Sage* app theme) + phone Settings for custom drink containers & Wear OS status
  - [x] Water-only Galaxy Watch Tile (single `+` button using last selected container; tap body to open detailed Water screen)
  - [x] Battery-optimized event-driven Wearable Data Layer sync with ACK/timeout, pending queue, manual sync trigger, and discreet out-of-date dot indicator (errors shown only inside app, never on Tile)

- [ ] **9. Bidirectional Health Connect Sync** (Branch: `feat/health-connect`)
  - [ ] Health Connect permission check & request flow in Settings
  - [ ] Write `NutritionRecord` on meal save
  - [ ] Bidirectional read (`readRecords`) with `clientRecordId` deduplication; external-app records shown as read-only with a source badge and included in daily totals

- [ ] **10. Backup Export & Import** (Branch: `feat/backup-export`)
  - [ ] 1-tap JSON Export & Import via `BackupFileBridge` (meals, templates, goals, cached barcodes) with **Merge (by UUID) vs. Full Overwrite** option
  - [ ] 1-tap CSV Export for spreadsheet analysis

- [ ] **11. QA, Bugfix & Localization Pass** (Branch: `feat/qa-localization`)
  - [ ] End-to-end emulator & physical device QA pass (offline states, invalid API key, empty days, edge-case inputs)
  - [ ] Bugfixes discovered during QA
  - [ ] Complete EN / HU / SK localization audit across all screens and AI system prompts

- [ ] **12. Legal, Privacy & EULA** (Branch: `feat/legal-privacy`)
  - [ ] `LICENSE` (MIT)
  - [ ] `PRIVACY_POLICY.md` (Play Store required: BYOK architecture, local-only storage, direct Google Gemini API & Health Connect usage)
  - [ ] `DISCLAIMER.md` / EULA & Health Disclaimer (not medical advice, ±15–20% AI estimation tolerance) + in-app link in Onboarding & Settings

- [ ] **13. Store & Marketing Assets + v1.0 Release** (Branch: `feat/release-assets`)
  - [ ] Finalize app icon (*Terracotta & Sage* lens/plate concept) & Play Store Feature Graphic (`1024×500`)
  - [ ] Store screenshots (Light & Dark mode, EN / HU / SK)
  - [ ] Production `README.md` (features, screenshots, BYOK setup guide, architecture)
  - [ ] Signed Release AAB / APK verification & ProGuard/R8 + `backup_rules.xml` check

---

### v1.1 — Post-Launch Polish & Companion

- [ ] **BYOK Cost & Reliability Enhancements** (Branch: `feat/v1-1-enhancements`)
  - [ ] Local monthly token & estimated cost counter (from `usageMetadata`)
  - [ ] Automatic model fallback when fast model returns `confidence: low`
  - [ ] Offline AI queue (save photo/text offline, analyze when back online)
  - [ ] Optional Open Food Facts community upload (`/cgi/product_jqm2.pl`)
  - [ ] Restaurant menu / receipt photo item & macro extraction

- [ ] **Nutri Index & Food Quality Score** (Branch: `feat/nutri-index`)
  - [ ] Per-food / per-meal quality score (Nutri Index) evaluating each logged item individually
  - [ ] Daily, weekly & monthly healthy-eating score statistics and trends integrated into Statistics
  - [ ] Configurable Nutri Index target goal (how consistently you want to stay at a chosen quality level) with adherence tracking
  - [ ] Breakdown factors (e.g., protein density, macro balance, processing/added sugar/saturated fat when available, fiber/micronutrient signals)

---

### v2.0 — Ecosystem Expansion

- [ ] **Multi-Provider AI & iOS** (Branch: `feat/multi-provider-ios`)
  - [ ] OpenRouter, Claude, OpenAI, and DeepSeek provider adapters
  - [ ] `iosMain` platform implementations (HealthKit, VisionKit, Apple Speech)
