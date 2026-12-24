# NutriInputs

- **Source:** `core/designsystem/components/NutriInputs.kt`
- **Composables:** `NutriSearchField`, `NutriTonalTextField`, `NutriInlineNumberPill`
- **Purpose:** Pill search input, single-line tonal text input, and compact right-aligned tabular numeric pills.
- **Tokens Used:** `MaterialTheme.colorScheme` (`surfaceContainerLow`, `surfaceContainer`, `outlineVariant`, `onSurface`, `onSurfaceVariant`, `error`), `MaterialTheme.shapes.medium` / `CircleShape`, `OpenNutriLensTheme.spacing`, `withTabularFigures()`.
- **Accessibility & Motion:** Inline numeric pills enforce `tnum` alignment and clear focus/error outlines.
