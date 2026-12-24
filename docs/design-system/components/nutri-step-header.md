# NutriStepHeader

- **Source:** `core/designsystem/components/NutriStepHeader.kt`
- **Composables:** `NutriStepHeader`
- **Purpose:** Multi-step wizard header with optional back button, animated Terracotta progress bar, and `tnum` step counter.
- **Tokens Used:** `MaterialTheme.colorScheme` (`primary`, `surfaceContainerHighest`, `onSurfaceVariant`), `MaterialTheme.typography.labelMedium` + `.withTabularFigures()`, `OpenNutriLensTheme.spacing`, `OpenNutriLensTheme.layout.touchTargetMin`, `OpenNutriLensTheme.motion.mediumTween()`.
- **Accessibility & Motion:** Back button enforces `48.dp` minimum touch target; progress transition uses `motion.mediumTween()` and respects `reducedMotion`.
