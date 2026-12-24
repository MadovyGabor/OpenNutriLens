# NutriStackedProgressBar

- **Source:** `core/designsystem/components/NutriStackedProgressBar.kt`
- **Composables:** `NutriStackedProgressBar`
- **Purpose:** Proportional stacked progress bar for macro share visualization.
- **Tokens Used:** `OpenNutriLensTheme.macroColors`, `MaterialTheme.colorScheme.surfaceContainerHighest`, `OpenNutriLensTheme.layout.progressBarHeight`, `OpenNutriLensTheme.motion.emphasisTween()`.
- **Accessibility & Motion:** Animates segment proportions with `motion.emphasisTween()`, snapping immediately to target when `reducedMotion` is enabled.
