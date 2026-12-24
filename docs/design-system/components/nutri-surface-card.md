# NutriSurfaceCard

- **Source:** `core/designsystem/components/NutriSurfaceCard.kt`
- **Composables:** `NutriSectionCard`, `NutriBottomActionBar`
- **Purpose:** Flat tonal section containers and sticky thumb-zone bottom action bars.
- **Tokens Used:** `MaterialTheme.colorScheme` (`surfaceContainerLow`, `outlineVariant`), `MaterialTheme.shapes.medium` / `large`, `OpenNutriLensTheme.spacing`, `OpenNutriLensTheme.layout.borderHairline`.
- **Accessibility & Motion:** Avoid nested bordered cards inside `NutriSectionCard`; keep primary actions in `NutriBottomActionBar` for comfortable thumb reach.
