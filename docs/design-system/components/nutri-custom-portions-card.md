# NutriCustomPortionsCard

- **Source:** `core/designsystem/components/NutriCustomPortionsCard.kt`
- **Composables:** `NutriCustomPortionsCard`, `NutriAddCustomPortionDialog`
- **Purpose:** Shared custom portion preset chips, inline-editable rows (with optional Sage `AI` badge), and modal add-portion dialog.
- **Tokens Used:** `MaterialTheme.colorScheme` (`surfaceContainerLow`, `secondaryContainer`, `onSecondaryContainer`, `outlineVariant`, `error`), `MaterialTheme.shapes.medium` / `extraLarge` / `CircleShape`, `OpenNutriLensTheme.spacing` / `layout.touchTargetMin`, `withTabularFigures()`.
- **Accessibility & Motion:** Remove/add icon buttons enforce `48.dp` minimum touch targets; dialog uses `extraLarge` (`28.dp`) radius.
