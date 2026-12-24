# NutriNumberField

- **Source:** `core/designsystem/components/NutriNumberField.kt`
- **Composables:** `NutriNumberField`
- **Purpose:** Numeric text fields (`age`, `cm`, `kg`, `kcal`, `g`, `ml`) with unit suffix and inline error text.
- **Tokens Used:** `MaterialTheme.colorScheme` (`surfaceContainerLow`, `outlineVariant`, `error`), `MaterialTheme.typography.bodyLarge` + `.withTabularFigures()`, `MaterialTheme.typography.bodySmall`, `MaterialTheme.shapes.medium`, `OpenNutriLensTheme.spacing`.
- **Accessibility & Motion:** Always display unit suffixes and inline error messages directly beneath the field.
