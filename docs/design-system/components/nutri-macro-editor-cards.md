# NutriMacroEditorCards

- **Source:** `core/designsystem/components/NutriMacroEditorCards.kt`
- **Composables:** `NutriMacroEditorCards`, `NutriCaloriesEditorRowCard`, `NutriMacrosEditorCard`
- **Purpose:** Shared nutrition-label macro editor layout (Calories row + stacked Protein/Carbs/Fat rows with dots and hairline dividers).
- **Tokens Used:** `OpenNutriLensTheme.macroColors`, `MaterialTheme.colorScheme` (`surfaceContainerLow`, `outlineVariant`, `error`), `MaterialTheme.shapes.medium`, `OpenNutriLensTheme.spacing`, `withTabularFigures()`.
- **Accessibility & Motion:** Pairs macro color dots with text labels; keeps shared visual consistency between `ManualEntryScreen` and `BarcodeProductEditorView`.
