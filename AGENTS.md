# AGENTS.md — OpenNutriLens Agent Constitution

This document defines the strict, non-negotiable engineering, architectural, and workflow rules for **OpenNutriLens**. Every AI coding agent and contributor must follow these rules without exception.

---

## 1. Feature-Based Branching & PR Workflow

* **Descriptive Feature Branches:** Every new feature or bugfix MUST be developed on a descriptive feature branch named after the feature (e.g., `feat/project-setup`, `feat/dashboard`, `feat/ai-logger`, `feat/barcode-scanner`, `fix/<bug-name>`). **Never** name branches after plan numbers.
* **Roadmap Traceability:** When preparing a PR description or handover summary, explicitly reference which milestone/section in `ROADMAP.md` was implemented.
* **Autonomous Local Commits Allowed ONLY per Completed Feature:** You may create clean, atomic local commits on the active feature branch **ONLY** once a feature (or approved bugfix) is complete and verified.
* **STRICT NO-PUSH RULE:** **NEVER run `git push` autonomously.** Wait until the user explicitly reviews/tests and commands you to push.
* **Mandatory Pre-Push & Pre-PR Confirmation:** Before running `git push`, creating or merging a PR (`gh pr create` / `gh pr merge`), or deleting a branch, **ALWAYS** show the user:
  1. Exactly which git/GitHub actions you are about to run (source/target branches, whether a branch will be deleted), and
  2. The exact proposed commit message(s) and PR title/description text,
  then explicitly ask if the text is good and if it can proceed — never execute without confirmation.
* **Clean History & Zero Secrets:** Never leave corrupted/WIP garbage commits, and **NEVER commit `.env` files, API keys, tokens, or secrets** anywhere in code, commits, or PR descriptions. Keep any test API keys strictly inside gitignored `.env` or `local.properties`.

---

## 2. Proportional Planning & Testing (Smart Velocity)

* **Major Features & Bugfixes:** Must start with a step-by-step plan in `.ai/plans/<feature-name>.md` (and wait for user approval before coding), followed by running `./gradlew testDebugUnitTest :shared:testAndroidHostTest assembleDebug` before finishing.
  * *Note on Gradle test tasks:* Under AGP 9.x `androidMultiplatformLibrary`, `:androidApp` exposes `testDebugUnitTest` and `assembleDebug`, while `:shared` exposes `:shared:testAndroidHostTest`. Run both test tasks together with `assembleDebug`.
* **Minor UI / Cosmetic Tweaks (e.g., changing button colors, padding, labels):** Do NOT require a full `.ai/plans/` document or full unit test suite run—implement directly, ensure the project compiles, and visually verify/describe the UI change so the user can check it on the emulator.
* **Immediate Bugfixes:** If a bug is discovered during testing, fix it immediately on the active branch (or a `fix/<name>` branch) and verify the fix.

---

## 3. Single Source of Truth (`ROADMAP.md`)

* Always read `ROADMAP.md` before starting work.
* Whenever a feature is completed and verified, check off `[x]` the corresponding items in `ROADMAP.md` and record the commit/feature status in `.ai/plans/<feature-name>.md`.

---

## 4. Architecture (KMP + Feature-based Clean + MVI)

* **Repository Module Layout:** This AGP 9.x Kotlin Multiplatform repository uses `:shared` (`shared/src/commonMain/kotlin/com/mgdevlab/opennutrilens/...`) as the shared Compose Multiplatform module (equivalent to `composeApp/` in single-module templates), paired with thin `:androidApp` and `iosApp` entry points.
* **Strict Feature Layering:** Split each feature under `shared/src/commonMain/kotlin/com/mgdevlab/opennutrilens/features/<feature>/` into:
  * `domain/`: Pure Kotlin ONLY (models, repository interfaces, UseCases). **Zero** Android (`android.*`), Compose (`androidx.compose.*`), or SQLDelight/Ktor implementation imports.
  * `data/`: Repository implementations, SQLDelight databases & queries, Ktor API clients, Health Connect mappers.
  * `presentation/`: Unidirectional MVI via `Contract.kt` (`State`, `Intent`, `Effect`), `ViewModel`, and stateless Compose UI (wired with Navigation 3 and Koin).
* **Platform Isolation:** Isolate platform APIs (Health Connect, `RecognizerIntent`, `GmsBarcodeScanner`, `EncryptedSharedPreferences`, file export/import) behind `expect`/`actual` interfaces in `shared/src/commonMain/kotlin/com/mgdevlab/opennutrilens/core/platform/`.

---

## 5. Design System (*Terracotta & Sage* – Material 3) & Localization

* **Design System Recipe (`.ai/DESIGN_SYSTEM.md`):** Follow the rules in `.ai/DESIGN_SYSTEM.md` (8dp spatial grid, 60–30–10 color rule, Fitts's Law `48.dp+` touch targets, Hick's Law progressive disclosure).
* **Reuse Shared Tokens & Components:** Always use `OpenNutriLensTheme.spacing`, `OpenNutriLensTheme.macroColors`, `OpenNutriLensTheme.statusColors`, `MaterialTheme.shapes`, and shared components in `core/designsystem/components/` (`NutriPrimaryButton`, `NutriSecondaryButton`, `NutriTextAction`, `NutriSelectionCard`, `NutriHeroCard`, `NutriMacroSummaryRow`, `NutriMacroPill`, `NutriStepHeader`, `NutriNumberField`) instead of inventing ad-hoc buttons, cards, padding, or corner radii.
* **Theme Tokens Only:** Use ONLY theme tokens from `core/designsystem/` (`#E76F51` Terracotta primary, `#2A9D8F` Sage secondary, `#FAF7F2` Cream light background, `#141312` Charcoal dark background). **Never** hardcode hex colors inside feature UI files.
* **Tabular Figures:** Apply tabular figures (`fontFeatureSettings = "tnum"`) to all calorie, macro, gram, water, and counter numbers.
* **Multi-Language Resources:** All user-facing strings must use multi-language resources (EN default, HU, SK)—no hardcoded UI strings.

---

## 6. Mandatory Handover & Verification Report (In Hungarian)

* Store all temporary notes and verification reports in `.ai/outputs/` and all agent handoff/report files (`handoff-<ID>.md`, `report-<ID>.md`) in `.ai/handoff/` (never pollute the repo root or `.antigravity/`).
* After finishing any feature or significant change, write a clear summary in **Hungarian** to `.ai/outputs/<feature-name>-verify.md` (and also summarize it in your final chat response) covering:
  1. **Mi és hogyan lett megvalósítva?** (Milyen fájlok/osztályok jöttek létre és hogyan működik az adatfolyam.)
  2. **Emulátoros ellenőrző lista:** (Lépésről lépésre mit nézzen meg a felhasználó az emulátoron, különös tekintettel a UI változásokra.)
  3. **Git státusz:** Aktuális feature branch neve, helyi commit állapota, és jelzés, hogy várja a felhasználó jóváhagyását a `git push`-hoz.
