# NutriMacroStrip

- **Source:** `core/designsystem/components/NutriMacroStrip.kt`
- **Composables:** `NutriMacroStrip`
- **Purpose:** Calm flat macro summary strip for live totals without nested cards.
- **Tokens Used:** `OpenNutriLensTheme.macroColors`, `MaterialTheme.colorScheme` (`onSurface`, `onSurfaceVariant`, `outlineVariant`), `MacroValueStyle`, `MacroLabelStyle`, `OpenNutriLensTheme.spacing`.
- **Accessibility & Motion:** Uses `tnum` on every live numeric readout so numbers never jitter while typing or scaling portions.
