# NutriButtons

- **Source:** `core/designsystem/components/NutriButtons.kt`
- **Composables:** `NutriPrimaryButton`, `NutriSecondaryButton`, `NutriTextAction`
- **Purpose:** Standardized high-, medium-, and low-emphasis buttons across screens and bottom sheets.
- **Tokens Used:** `MaterialTheme.colorScheme` (`primary`, `onPrimary`, `secondaryContainer`, `onSecondaryContainer`), `MaterialTheme.typography.titleMedium`, `MaterialTheme.shapes.medium`, `OpenNutriLensTheme.spacing` / `layout` (`buttonHeight = 52.dp`, `touchTargetMin = 48.dp`).
- **Accessibility & Motion:** Enforces `48.dp` minimum touch target and `52.dp` height for primary/secondary CTAs. Uses `isLoading` spinner state without shifting button bounds.
