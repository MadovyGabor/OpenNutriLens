# OpenNutriLens Design System (*Terracotta & Sage*)

> **Single Source of Truth:** [`tokens.json`](./tokens.json) is the canonical token definition. Every token is mirrored 1:1 in Kotlin under `shared/src/commonMain/kotlin/com/mgdevlab/opennutrilens/core/designsystem/` and enforced automatically by `DesignTokensSyncTest` and `UiTokenGuardTest` under `./gradlew :shared:testAndroidHostTest`.

---

## 1. Brand Tone & Visual Identity

* **60–30–10 Color Rule:**
  * **60% Neutral Canvas:** Warm Cream (`background` / `surface` in Light Mode) or Deep Charcoal (Dark Mode).
  * **30% Structural Surfaces & Secondary Accents:** Tonal `surfaceContainer*` hierarchy, hairline `outlineVariant` borders, and **Sage** (`secondary` / `secondaryContainer`) for selections, hydration, and protein indicators.
  * **10% High-Emphasis Brand Action:** **Terracotta** (`primary`) reserved strictly for primary CTAs, active progress indicators, and calorie highlights.
* **Calm Editorial Minimalism:** Avoid nested bordered cards ("card-ception"). Group related inputs inside a single flat tonal surface with hairline dividers.
* **8dp Spatial Grid:** All margins, paddings, and vertical rhythm derive from `OpenNutriLensTheme.spacing`.

---

## 2. Contrast & Accessibility Rules

1. **WCAG Contrast Thresholds (verified by `DesignTokensSyncTest`):**
   * Primary reading pairs (`onBackground`/`background`, `onSurface`/`surfaceContainerLow`, `onSurfaceVariant`/`surfaceContainerLow`, `onPrimaryContainer`/`primaryContainer`, `onSecondaryContainer`/`secondaryContainer`, `onError`/`error`) enforce `≥ 4.5:1` in both Light and Dark modes.
   * Large/bold brand CTA pairs (`onPrimary`/`primary`, `onSecondary`/`secondary`) enforce `≥ 3.0:1` with `titleMedium` SemiBold (`16.sp`).
2. **Color-Independent State Indicators:**
   * Pair Sage selection fills with `layout.borderSelected` (`2.dp`) borders and check icons.
   * Pair macro color dots with text labels on high-contrast `surfaceContainer` surfaces.
   * Pair status banners and snackbars with semantic icons.
3. **Fitts's Law Touch Targets:**
   * Minimum interactive touch target: `layout.touchTargetMin` (`48.dp`).
   * Primary/secondary buttons and primary inputs: `layout.buttonHeight` / `layout.inputHeight` (`52.dp`).
4. **Tabular Figures (`tnum`):**
   * Every dynamic calorie, macro, gram, water, and counter value MUST apply `tnum` (`MacroDisplayStyle`, `MacroValueStyle`, `RingReadoutStyle`, `displayLarge`, `displayMedium`, or `.withTabularFigures()`).
5. **Reduced Motion (`OpenNutriLensTheme.motion`):**
   * Every animation reads duration, easing, slide offset, and press scale from `OpenNutriLensTheme.motion`.
   * When the OS requests reduced motion (`rememberIsReducedMotionEnabled()`), all durations collapse to `0ms`, `slideOffset` collapses to `0.dp`, `pressScale` becomes `1.0f`, `tactileSpring()` returns `snap()`, and infinite ambient pulses/scanlines remain static.

---

## 3. Token → Kotlin Code Mapping

| `tokens.json` Section | Kotlin File (`core/designsystem/`) | Compose Accessor |
| --- | --- | --- |
| `colors.brand`, `colors.light`, `colors.dark` | `Color.kt` | `MaterialTheme.colorScheme.*` |
| `colors.macro.*` | `Color.kt` | `OpenNutriLensTheme.macroColors.*` |
| `colors.status.*` | `Color.kt` | `OpenNutriLensTheme.statusColors.*` |
| `colors.overlay.*` | `Color.kt` | `OpenNutriLensTheme.overlayColors.*` |
| `typography.roles.*` | `Typography.kt` | `MaterialTheme.typography.*` |
| `typography.extended.*` | `Typography.kt` | `MacroDisplayStyle`, `MacroValueStyle`, `MacroLabelStyle`, `SectionHeaderStyle`, `RingReadoutStyle` |
| `spacing.*` | `Spacing.kt` | `OpenNutriLensTheme.spacing.*` |
| `radius.*` | `Shapes.kt` | `MaterialTheme.shapes.*` |
| `layout.*` | `Layout.kt` | `OpenNutriLensTheme.layout.*` |
| `motion.*` | `Motion.kt` | `OpenNutriLensTheme.motion.*` |
| Platform reduced motion | `core/platform/ReducedMotion.kt` | `rememberIsReducedMotionEnabled()` (default in `OpenNutriLensTheme`) |

---

## 4. Component Documentation Index

* [NutriButtons](./components/nutri-buttons.md)
* [NutriSurfaceCard](./components/nutri-surface-card.md)
* [NutriHeroCard](./components/nutri-hero-card.md)
* [NutriSelectionCard](./components/nutri-selection-card.md)
* [NutriSectionHeader](./components/nutri-section-header.md)
* [NutriInputs](./components/nutri-inputs.md)
* [NutriNumberField](./components/nutri-number-field.md)
* [NutriAmountUnitField](./components/nutri-amount-unit-field.md)
* [NutriMacroEditorCards](./components/nutri-macro-editor-cards.md)
* [NutriCustomPortionsCard](./components/nutri-custom-portions-card.md)
* [NutriMacroBadges](./components/nutri-macro-badges.md)
* [NutriMacroStrip](./components/nutri-macro-strip.md)
* [NutriStackedProgressBar](./components/nutri-stacked-progress-bar.md)
* [NutriStepHeader](./components/nutri-step-header.md)

---

## 5. Change Workflow

1. Edit `docs/design-system/tokens.json` first.
2. Update the corresponding Kotlin file(s) in `shared/src/commonMain/kotlin/com/mgdevlab/opennutrilens/core/designsystem/`.
3. Run `./gradlew :shared:testAndroidHostTest` to verify both `DesignTokensSyncTest` (1:1 parity + WCAG contrast + reducedMotion) and `UiTokenGuardTest` (zero hardcoded colors/shapes/fonts/durations in presentation and component code) pass.
