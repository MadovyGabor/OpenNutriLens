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

## 2. Proportional Planning, 3-Role Workflow & Testing (Smart Velocity)

* **Default 3-Role Multi-Agent Workflow (for Major Features, unless user explicitly says otherwise):**
  All cross-agent communication happens **exclusively via files** (`.ai/handoff/`, `.ai/plans/`, and `.ai/outputs/`), without duplicating context that already lives in the repo or plan.
  1. **Role 1 — Coordinator & Brainstormer (Main Session):** Holds full project context, brainstorms UX/architecture with the user (`/grill-me`), never jumps straight into coding or detailed implementation plans while brainstorming, and orchestrates handoffs and reviews.
  2. **Role 2 — Planner Agent (`handoff-<ID>.md` → `.ai/plans/<feature-name>.md` + `report-<ID>.md`):** Receives brainstormed requirements from Role 1, inspects the codebase, writes a detailed file-by-file implementation plan into `.ai/plans/<feature-name>.md`, and writes a plan review + any open questions/edge cases into `.ai/handoff/report-<ID>.md` (does **not** write production code or run builds).
  3. **Role 3 — Implementer Agent (works directly from `.ai/plans/<feature-name>.md`):** Once `.ai/plans/<feature-name>.md` is approved, Role 3 does **not** need a duplicate `handoff-<ID>.md`—launch it directly against `.ai/plans/<feature-name>.md`. It implements the feature + unit tests, runs `./gradlew testDebugUnitTest :shared:testAndroidHostTest assembleDebug`, updates `ROADMAP.md` and `.ai/outputs/<feature-name>-verify.md`, and writes a concise completion/self-review report to `.ai/handoff/report-<feature-name>-impl.md`.
* **File-Based Clarification & Fix Loop (Delta-Only):**
  * Only create a follow-up `.ai/handoff/handoff-<NEW_ID>.md` when Role 2 or Role 3 needs **answers, review-driven changes, or bugfixes**—include only the delta/answers and reference the existing `report` and `.ai/plans/<feature-name>.md` (never repeat context the agent already has).
  * **Short Launch Prompts:**
    * **Planner (or any Clarification/Fix handoff):** `Execute task from .ai/handoff/handoff-<ID>.md`
    * **Implementer (directly from approved plan):** `Implement the approved plan from .ai/plans/<feature-name>.md`
    * **Return to Role 1 after Planner/Fix:** `Task <ID> completed. Read .ai/handoff/report-<ID>.md`
    * **Return to Role 1 after Implementation:** `Implementation completed. Read .ai/outputs/<feature-name>-verify.md and .ai/handoff/report-<feature-name>-impl.md`
  * When the user sends a completion prompt (or says an agent finished), Role 1 immediately reads the referenced report/verify file to review and decide whether anything else needs fixing.
* **Brainstorming Before Planning:** While discussing or brainstorming a feature with the user, **do NOT** create `.ai/plans/<feature-name>.md`, switch/create branches, or start coding—only discuss, propose options, and brainstorm until the user explicitly tells you to hand off or plan.
* **Major Features & Bugfixes:** Must follow the `.ai/plans/<feature-name>.md` plan (reviewed/approved before coding) and run `./gradlew testDebugUnitTest :shared:testAndroidHostTest assembleDebug` before finishing.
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

* **Design System Recipe (`docs/design-system/` & `.ai/DESIGN_SYSTEM.md`):** Follow the rules in `docs/design-system/README.md` (8dp spatial grid, 60–30–10 color rule, Fitts's Law `48.dp+` touch targets, Hick's Law progressive disclosure).
* **`tokens.json` Is the Sole Source of Truth:** Every design token change MUST start in `docs/design-system/tokens.json` (documented in `docs/design-system/README.md`), then update the mirroring Kotlin files under `core/designsystem/`. Parity and WCAG contrast thresholds are enforced automatically by `DesignTokensSyncTest`.
* **Strict Token-Only UI (`UiTokenGuardTest`):** Feature and core presentation screens MUST consume ONLY theme tokens (`MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes`, `OpenNutriLensTheme.spacing`, `macroColors`, `statusColors`, `overlayColors`, `layout`, `motion`). Never hardcode `Color(0x...)`, `Color.White`/`Color.Black`, raw `RoundedCornerShape(...)`, raw `.sp` font sizes/line heights, or raw `tween(...)` durations in presentation or component files.
* **Unified Motion & Reduced Motion:** Every animation MUST use `OpenNutriLensTheme.motion` helpers and collapse cleanly when `motion.reducedMotion` is `true`.
* **Reuse Shared Tokens & Components:** Always use `OpenNutriLensTheme.spacing`, `OpenNutriLensTheme.macroColors`, `OpenNutriLensTheme.statusColors`, `OpenNutriLensTheme.overlayColors`, `OpenNutriLensTheme.layout`, `OpenNutriLensTheme.motion`, `MaterialTheme.shapes`, and shared components in `core/designsystem/components/` (`NutriPrimaryButton`, `NutriSecondaryButton`, `NutriTextAction`, `NutriSelectionCard`, `NutriHeroCard`, `NutriMacroSummaryRow`, `NutriMacroPill`, `NutriStepHeader`, `NutriNumberField`) instead of inventing ad-hoc buttons, cards, padding, or corner radii.
* **Mandatory Cross-Feature Component Consistency:** When two or more screens share the same UI concept (e.g., macro editor rows, `g`/`ml` amount selector, custom portions manager, add-portion dialog, product thumbnail, source badge), **extract and reuse a single shared component** in `core/designsystem/components/` or `core/presentation/components/`. Never duplicate divergent visual layouts for the same task across features (e.g., `BarcodeProductEditorView` MUST visually match `ManualEntryScreen`'s *Kézi bevitel* components, typography, spacing, and corner radii).
* **Tabular Figures:** Apply tabular figures (`fontFeatureSettings = "tnum"`) to all calorie, macro, gram, water, and counter numbers.
* **Multi-Language Resources:** All user-facing strings must use multi-language resources (EN default, HU, SK)—no hardcoded UI strings.

---

## 6. Mandatory Handover & Verification Report (In Hungarian)

* Store all temporary notes and verification reports in `.ai/outputs/` and all agent handoff/report files (`handoff-<ID>.md`, `report-<ID>.md`) in `.ai/handoff/` (never pollute the repo root or `.antigravity/`).
* After finishing any feature or significant change, write a clear summary in **Hungarian** to `.ai/outputs/<feature-name>-verify.md` (and also summarize it in your final chat response) covering:
  1. **Mi és hogyan lett megvalósítva?** (Milyen fájlok/osztályok jöttek létre és hogyan működik az adatfolyam.)
  2. **Emulátoros ellenőrző lista:** (Lépésről lépésre mit nézzen meg a felhasználó az emulátoron, különös tekintettel a UI változásokra.)
  3. **Git státusz:** Aktuális feature branch neve, helyi commit állapota, és jelzés, hogy várja a felhasználó jóváhagyását a `git push`-hoz.
