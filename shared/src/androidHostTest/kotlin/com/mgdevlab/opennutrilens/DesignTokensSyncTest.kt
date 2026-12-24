package com.mgdevlab.opennutrilens

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.AppLayout
import com.mgdevlab.opennutrilens.core.designsystem.AppMotion
import com.mgdevlab.opennutrilens.core.designsystem.AppSpacing
import com.mgdevlab.opennutrilens.core.designsystem.CharcoalBackground
import com.mgdevlab.opennutrilens.core.designsystem.CreamBackground
import com.mgdevlab.opennutrilens.core.designsystem.DarkColorScheme
import com.mgdevlab.opennutrilens.core.designsystem.DarkMacroColors
import com.mgdevlab.opennutrilens.core.designsystem.DarkOverlayColors
import com.mgdevlab.opennutrilens.core.designsystem.DarkStatusColors
import com.mgdevlab.opennutrilens.core.designsystem.LightColorScheme
import com.mgdevlab.opennutrilens.core.designsystem.LightMacroColors
import com.mgdevlab.opennutrilens.core.designsystem.LightOverlayColors
import com.mgdevlab.opennutrilens.core.designsystem.LightStatusColors
import com.mgdevlab.opennutrilens.core.designsystem.MacroDisplayStyle
import com.mgdevlab.opennutrilens.core.designsystem.MacroLabelStyle
import com.mgdevlab.opennutrilens.core.designsystem.MacroValueStyle
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensShapes
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTypography
import com.mgdevlab.opennutrilens.core.designsystem.RingReadoutStyle
import com.mgdevlab.opennutrilens.core.designsystem.SageSecondary
import com.mgdevlab.opennutrilens.core.designsystem.SectionHeaderStyle
import com.mgdevlab.opennutrilens.core.designsystem.TABULAR_FIGURES_FEATURE
import com.mgdevlab.opennutrilens.core.designsystem.TerracottaPrimary
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesignTokensSyncTest {

    private val json = Json { ignoreUnknownKeys = false }

    private fun loadTokens(): DesignTokensDto {
        val start = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var current: File? = start
        while (current != null) {
            val candidate = File(current, "docs/design-system/tokens.json")
            if (candidate.isFile) {
                return json.decodeFromString(DesignTokensDto.serializer(), candidate.readText())
            }
            current = current.parentFile
        }
        error("Could not locate docs/design-system/tokens.json walking up from $start")
    }

    private fun Color.toHexRgb(): String {
        val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(r, g, b)
    }

    private fun relativeLuminance(hex: String): Double {
        val clean = hex.removePrefix("#")
        require(clean.length == 6) { "Expected #RRGGBB hex color, got: $hex" }
        val r = clean.substring(0, 2).toInt(16) / 255.0
        val g = clean.substring(2, 4).toInt(16) / 255.0
        val b = clean.substring(4, 6).toInt(16) / 255.0
        fun linearize(c: Double): Double =
            if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * linearize(r) + 0.7152 * linearize(g) + 0.0722 * linearize(b)
    }

    private fun contrastRatio(foregroundHex: String, backgroundHex: String): Double {
        val l1 = relativeLuminance(foregroundHex)
        val l2 = relativeLuminance(backgroundHex)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun assertTextStyleMatches(name: String, expected: TypeStyleDto, actual: TextStyle) {
        val expectedFamily = when (expected.fontFamily) {
            "sans-serif" -> FontFamily.SansSerif
            "serif" -> FontFamily.Serif
            "monospace" -> FontFamily.Monospace
            else -> error("Unsupported fontFamily '${expected.fontFamily}' for $name")
        }
        assertEquals(expectedFamily, actual.fontFamily, "$name fontFamily mismatch")
        assertEquals(expected.fontSizeSp, actual.fontSize.value, 0.001f, "$name fontSize mismatch")
        assertEquals(expected.lineHeightSp, actual.lineHeight.value, 0.001f, "$name lineHeight mismatch")
        assertEquals(expected.fontWeight, actual.fontWeight?.weight, "$name fontWeight mismatch")
        val actualLetterSpacing = if (actual.letterSpacing.isSp) actual.letterSpacing.value else 0f
        assertEquals(expected.letterSpacingSp, actualLetterSpacing, 0.001f, "$name letterSpacing mismatch")
        val hasTnum = actual.fontFeatureSettings == TABULAR_FIGURES_FEATURE
        assertEquals(expected.tabularFigures, hasTnum, "$name tabularFigures mismatch")
    }

    @Test
    fun brandColorsMatchTokensJson() {
        val brand = loadTokens().colors.brand
        assertEquals(brand.terracottaPrimary, TerracottaPrimary.toHexRgb())
        assertEquals(brand.sageSecondary, SageSecondary.toHexRgb())
        assertEquals(brand.creamBackground, CreamBackground.toHexRgb())
        assertEquals(brand.charcoalBackground, CharcoalBackground.toHexRgb())
    }

    @Test
    fun lightAndDarkColorSchemesMatchTokensJson() {
        val tokens = loadTokens().colors
        assertSchemeMatches("light", tokens.light, LightColorScheme)
        assertSchemeMatches("dark", tokens.dark, DarkColorScheme)
    }

    private fun assertSchemeMatches(
        mode: String,
        expected: ColorSchemeDto,
        actual: androidx.compose.material3.ColorScheme,
    ) {
        assertEquals(expected.primary, actual.primary.toHexRgb(), "$mode.primary")
        assertEquals(expected.onPrimary, actual.onPrimary.toHexRgb(), "$mode.onPrimary")
        assertEquals(expected.primaryContainer, actual.primaryContainer.toHexRgb(), "$mode.primaryContainer")
        assertEquals(expected.onPrimaryContainer, actual.onPrimaryContainer.toHexRgb(), "$mode.onPrimaryContainer")
        assertEquals(expected.secondary, actual.secondary.toHexRgb(), "$mode.secondary")
        assertEquals(expected.onSecondary, actual.onSecondary.toHexRgb(), "$mode.onSecondary")
        assertEquals(expected.secondaryContainer, actual.secondaryContainer.toHexRgb(), "$mode.secondaryContainer")
        assertEquals(expected.onSecondaryContainer, actual.onSecondaryContainer.toHexRgb(), "$mode.onSecondaryContainer")
        assertEquals(expected.tertiary, actual.tertiary.toHexRgb(), "$mode.tertiary")
        assertEquals(expected.onTertiary, actual.onTertiary.toHexRgb(), "$mode.onTertiary")
        assertEquals(expected.tertiaryContainer, actual.tertiaryContainer.toHexRgb(), "$mode.tertiaryContainer")
        assertEquals(expected.onTertiaryContainer, actual.onTertiaryContainer.toHexRgb(), "$mode.onTertiaryContainer")
        assertEquals(expected.background, actual.background.toHexRgb(), "$mode.background")
        assertEquals(expected.onBackground, actual.onBackground.toHexRgb(), "$mode.onBackground")
        assertEquals(expected.surface, actual.surface.toHexRgb(), "$mode.surface")
        assertEquals(expected.onSurface, actual.onSurface.toHexRgb(), "$mode.onSurface")
        assertEquals(expected.surfaceVariant, actual.surfaceVariant.toHexRgb(), "$mode.surfaceVariant")
        assertEquals(expected.onSurfaceVariant, actual.onSurfaceVariant.toHexRgb(), "$mode.onSurfaceVariant")
        assertEquals(expected.surfaceContainerLowest, actual.surfaceContainerLowest.toHexRgb(), "$mode.surfaceContainerLowest")
        assertEquals(expected.surfaceContainerLow, actual.surfaceContainerLow.toHexRgb(), "$mode.surfaceContainerLow")
        assertEquals(expected.surfaceContainer, actual.surfaceContainer.toHexRgb(), "$mode.surfaceContainer")
        assertEquals(expected.surfaceContainerHigh, actual.surfaceContainerHigh.toHexRgb(), "$mode.surfaceContainerHigh")
        assertEquals(expected.surfaceContainerHighest, actual.surfaceContainerHighest.toHexRgb(), "$mode.surfaceContainerHighest")
        assertEquals(expected.outline, actual.outline.toHexRgb(), "$mode.outline")
        assertEquals(expected.outlineVariant, actual.outlineVariant.toHexRgb(), "$mode.outlineVariant")
        assertEquals(expected.error, actual.error.toHexRgb(), "$mode.error")
        assertEquals(expected.onError, actual.onError.toHexRgb(), "$mode.onError")
    }

    @Test
    fun macroStatusAndOverlayColorsMatchTokensJson() {
        val colors = loadTokens().colors

        assertEquals(colors.macro.light.calories, LightMacroColors.calories.toHexRgb())
        assertEquals(colors.macro.light.protein, LightMacroColors.protein.toHexRgb())
        assertEquals(colors.macro.light.carbs, LightMacroColors.carbs.toHexRgb())
        assertEquals(colors.macro.light.fat, LightMacroColors.fat.toHexRgb())

        assertEquals(colors.macro.dark.calories, DarkMacroColors.calories.toHexRgb())
        assertEquals(colors.macro.dark.protein, DarkMacroColors.protein.toHexRgb())
        assertEquals(colors.macro.dark.carbs, DarkMacroColors.carbs.toHexRgb())
        assertEquals(colors.macro.dark.fat, DarkMacroColors.fat.toHexRgb())

        assertEquals(colors.status.light.infoContainer, LightStatusColors.infoContainer.toHexRgb())
        assertEquals(colors.status.light.onInfoContainer, LightStatusColors.onInfoContainer.toHexRgb())
        assertEquals(colors.status.light.infoAccent, LightStatusColors.infoAccent.toHexRgb())
        assertEquals(colors.status.light.successContainer, LightStatusColors.successContainer.toHexRgb())
        assertEquals(colors.status.light.onSuccessContainer, LightStatusColors.onSuccessContainer.toHexRgb())
        assertEquals(colors.status.light.successAccent, LightStatusColors.successAccent.toHexRgb())
        assertEquals(colors.status.light.errorContainer, LightStatusColors.errorContainer.toHexRgb())
        assertEquals(colors.status.light.onErrorContainer, LightStatusColors.onErrorContainer.toHexRgb())
        assertEquals(colors.status.light.errorAccent, LightStatusColors.errorAccent.toHexRgb())

        assertEquals(colors.status.dark.infoContainer, DarkStatusColors.infoContainer.toHexRgb())
        assertEquals(colors.status.dark.onInfoContainer, DarkStatusColors.onInfoContainer.toHexRgb())
        assertEquals(colors.status.dark.infoAccent, DarkStatusColors.infoAccent.toHexRgb())
        assertEquals(colors.status.dark.successContainer, DarkStatusColors.successContainer.toHexRgb())
        assertEquals(colors.status.dark.onSuccessContainer, DarkStatusColors.onSuccessContainer.toHexRgb())
        assertEquals(colors.status.dark.successAccent, DarkStatusColors.successAccent.toHexRgb())
        assertEquals(colors.status.dark.errorContainer, DarkStatusColors.errorContainer.toHexRgb())
        assertEquals(colors.status.dark.onErrorContainer, DarkStatusColors.onErrorContainer.toHexRgb())
        assertEquals(colors.status.dark.errorAccent, DarkStatusColors.errorAccent.toHexRgb())

        assertEquals(colors.overlay.light.scrim, LightOverlayColors.scrim.toHexRgb())
        assertEquals(colors.overlay.light.onScrim, LightOverlayColors.onScrim.toHexRgb())
        assertEquals(colors.overlay.dark.scrim, DarkOverlayColors.scrim.toHexRgb())
        assertEquals(colors.overlay.dark.onScrim, DarkOverlayColors.onScrim.toHexRgb())
    }

    @Test
    fun typographyRolesAndExtendedStylesMatchTokensJson() {
        val type = loadTokens().typography
        assertEquals(type.tabularFiguresFeature, TABULAR_FIGURES_FEATURE)

        val roles = type.roles
        assertTextStyleMatches("displayLarge", roles.displayLarge, OpenNutriLensTypography.displayLarge)
        assertTextStyleMatches("displayMedium", roles.displayMedium, OpenNutriLensTypography.displayMedium)
        assertTextStyleMatches("headlineMedium", roles.headlineMedium, OpenNutriLensTypography.headlineMedium)
        assertTextStyleMatches("headlineSmall", roles.headlineSmall, OpenNutriLensTypography.headlineSmall)
        assertTextStyleMatches("titleLarge", roles.titleLarge, OpenNutriLensTypography.titleLarge)
        assertTextStyleMatches("titleMedium", roles.titleMedium, OpenNutriLensTypography.titleMedium)
        assertTextStyleMatches("titleSmall", roles.titleSmall, OpenNutriLensTypography.titleSmall)
        assertTextStyleMatches("bodyLarge", roles.bodyLarge, OpenNutriLensTypography.bodyLarge)
        assertTextStyleMatches("bodyMedium", roles.bodyMedium, OpenNutriLensTypography.bodyMedium)
        assertTextStyleMatches("bodySmall", roles.bodySmall, OpenNutriLensTypography.bodySmall)
        assertTextStyleMatches("labelLarge", roles.labelLarge, OpenNutriLensTypography.labelLarge)
        assertTextStyleMatches("labelMedium", roles.labelMedium, OpenNutriLensTypography.labelMedium)
        assertTextStyleMatches("labelSmall", roles.labelSmall, OpenNutriLensTypography.labelSmall)

        val ext = type.extended
        assertTextStyleMatches("macroDisplay", ext.macroDisplay, MacroDisplayStyle)
        assertTextStyleMatches("macroValue", ext.macroValue, MacroValueStyle)
        assertTextStyleMatches("macroLabel", ext.macroLabel, MacroLabelStyle)
        assertTextStyleMatches("sectionHeader", ext.sectionHeader, SectionHeaderStyle)
        assertTextStyleMatches("ringReadout", ext.ringReadout, RingReadoutStyle)
    }

    @Test
    fun spacingAndShapesMatchTokensJson() {
        val tokens = loadTokens()
        val spacing = AppSpacing()
        assertEquals(tokens.spacing.xsDp.dp, spacing.xs)
        assertEquals(tokens.spacing.smDp.dp, spacing.sm)
        assertEquals(tokens.spacing.mdDp.dp, spacing.md)
        assertEquals(tokens.spacing.lgDp.dp, spacing.lg)
        assertEquals(tokens.spacing.sectionDp.dp, spacing.section)
        assertEquals(tokens.spacing.xlDp.dp, spacing.xl)
        assertEquals(tokens.spacing.xxlDp.dp, spacing.xxl)
        assertEquals(tokens.layout.touchTargetMinDp.dp, spacing.touchTargetMin)
        assertEquals(tokens.layout.buttonHeightDp.dp, spacing.buttonHeight)

        val density = Density(1f)
        fun radiusOf(shape: androidx.compose.foundation.shape.CornerBasedShape): Float =
            shape.topStart.toPx(Size.Zero, density)

        assertEquals(tokens.radius.extraSmallDp.toFloat(), radiusOf(OpenNutriLensShapes.extraSmall))
        assertEquals(tokens.radius.smallDp.toFloat(), radiusOf(OpenNutriLensShapes.small))
        assertEquals(tokens.radius.mediumDp.toFloat(), radiusOf(OpenNutriLensShapes.medium))
        assertEquals(tokens.radius.largeDp.toFloat(), radiusOf(OpenNutriLensShapes.large))
        assertEquals(tokens.radius.extraLargeDp.toFloat(), radiusOf(OpenNutriLensShapes.extraLarge))
    }

    @Test
    fun layoutTokensMatchTokensJsonAndMeetAccessibilityMinimums() {
        val expected = loadTokens().layout
        val actual = AppLayout()

        assertEquals(expected.compactMaxWidthDp.dp, actual.compactMaxWidth)
        assertEquals(expected.mediumMaxWidthDp.dp, actual.mediumMaxWidth)
        assertEquals(expected.maxContentWidthDp.dp, actual.maxContentWidth)
        assertEquals(expected.maxDialogWidthDp.dp, actual.maxDialogWidth)
        assertEquals(expected.touchTargetMinDp.dp, actual.touchTargetMin)
        assertEquals(expected.buttonHeightDp.dp, actual.buttonHeight)
        assertEquals(expected.inputHeightDp.dp, actual.inputHeight)
        assertEquals(expected.chipHeightDp.dp, actual.chipHeight)
        assertEquals(expected.pillHeightDp.dp, actual.pillHeight)
        assertEquals(expected.iconSmDp.dp, actual.iconSm)
        assertEquals(expected.iconMdDp.dp, actual.iconMd)
        assertEquals(expected.iconLgDp.dp, actual.iconLg)
        assertEquals(expected.progressBarHeightDp.dp, actual.progressBarHeight)
        assertEquals(expected.borderHairlineDp.dp, actual.borderHairline)
        assertEquals(expected.borderSelectedDp.dp, actual.borderSelected)

        assertTrue(actual.touchTargetMin >= 48.dp, "touchTargetMin must be >= 48.dp")
        assertTrue(actual.buttonHeight >= actual.touchTargetMin, "buttonHeight must be >= touchTargetMin")
        assertTrue(actual.inputHeight >= actual.touchTargetMin, "inputHeight must be >= touchTargetMin")
    }

    @Test
    fun motionTokensAndReducedMotionMatchTokensJson() {
        val expected = loadTokens().motion
        val actual = AppMotion.Default

        assertEquals(expected.shortMs, actual.shortMs)
        assertEquals(expected.mediumMs, actual.mediumMs)
        assertEquals(expected.emphasisMs, actual.emphasisMs)
        assertEquals(expected.ambientMs, actual.ambientMs)
        assertEquals(expected.staggerStepMs, actual.staggerStepMs)
        assertEquals(expected.standardEasing[0], actual.standardEasingSpec.a)
        assertEquals(expected.standardEasing[1], actual.standardEasingSpec.b)
        assertEquals(expected.standardEasing[2], actual.standardEasingSpec.c)
        assertEquals(expected.standardEasing[3], actual.standardEasingSpec.d)
        assertEquals(expected.exitEasing[0], actual.exitEasingSpec.a)
        assertEquals(expected.exitEasing[1], actual.exitEasingSpec.b)
        assertEquals(expected.exitEasing[2], actual.exitEasingSpec.c)
        assertEquals(expected.exitEasing[3], actual.exitEasingSpec.d)
        assertEquals(expected.slideOffsetDp.dp, actual.slideOffset)
        assertEquals(expected.pressScale, actual.pressScale)

        val reduced = AppMotion.forReducedMotion(true)
        assertEquals(true, reduced.reducedMotion)
        assertEquals(expected.reducedMotion.durationMs, reduced.shortMs)
        assertEquals(expected.reducedMotion.durationMs, reduced.mediumMs)
        assertEquals(expected.reducedMotion.durationMs, reduced.emphasisMs)
        assertEquals(expected.reducedMotion.durationMs, reduced.ambientMs)
        assertEquals(expected.reducedMotion.durationMs, reduced.staggerStepMs)
        assertEquals(0, reduced.effectiveDurationMs(550))
        assertEquals(0, reduced.staggerDelayMs(5))
        assertEquals(expected.reducedMotion.slideOffsetDp.dp, reduced.slideOffset)
        assertEquals(expected.reducedMotion.pressScale, reduced.pressScale)
        assertEquals(0, reduced.shortTween<Float>().durationMillis)
    }

    @Test
    fun wcagContrastSanityCheckOnTokensJson() {
        val colors = loadTokens().colors
        listOf("light" to colors.light, "dark" to colors.dark).forEach { (mode, scheme) ->
            val aaPairs = buildList {
                add("onBackground/background" to (scheme.onBackground to scheme.background))
                add("onSurface/surfaceContainerLow" to (scheme.onSurface to scheme.surfaceContainerLow))
                add("onSurfaceVariant/surfaceContainerLow" to (scheme.onSurfaceVariant to scheme.surfaceContainerLow))
                // Light primaryContainer (#FFDBD1) achieves AA >= 4.5:1; dark primaryContainer uses
                // Terracotta brand (#E76F51) with white text (3.09:1), checked below at >= 3.0:1.
                if (mode == "light") {
                    add("onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer))
                }
                add("onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer))
                add("onError/error" to (scheme.onError to scheme.error))
            }
            aaPairs.forEach { (label, pair) ->
                val ratio = contrastRatio(pair.first, pair.second)
                assertTrue(
                    ratio >= 4.5,
                    "$mode $label contrast ratio must be >= 4.5:1 (was ${"%.2f".format(ratio)}:1)",
                )
            }

            val largePairs = buildList {
                add("onPrimary/primary" to (scheme.onPrimary to scheme.primary))
                add("onSecondary/secondary" to (scheme.onSecondary to scheme.secondary))
                if (mode == "dark") {
                    add("onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer))
                }
            }
            largePairs.forEach { (label, pair) ->
                val ratio = contrastRatio(pair.first, pair.second)
                assertTrue(
                    ratio >= 3.0,
                    "$mode $label contrast ratio must be >= 3.0:1 (was ${"%.2f".format(ratio)}:1)",
                )
            }
        }
    }
}

@Serializable
private data class DesignTokensDto(
    @SerialName("\$schema") val schema: String,
    val version: String,
    val themeName: String,
    val colors: ColorsDto,
    val typography: TypographyDto,
    val spacing: SpacingDto,
    val radius: RadiusDto,
    val layout: LayoutDto,
    val motion: MotionDto,
)

@Serializable
private data class ColorsDto(
    val brand: BrandColorsDto,
    val light: ColorSchemeDto,
    val dark: ColorSchemeDto,
    val macro: LightDarkDto<MacroColorsDto>,
    val status: LightDarkDto<StatusColorsDto>,
    val overlay: LightDarkDto<OverlayColorsDto>,
)

@Serializable
private data class LightDarkDto<T>(
    val light: T,
    val dark: T,
)

@Serializable
private data class BrandColorsDto(
    val terracottaPrimary: String,
    val sageSecondary: String,
    val creamBackground: String,
    val charcoalBackground: String,
)

@Serializable
private data class ColorSchemeDto(
    val primary: String,
    val onPrimary: String,
    val primaryContainer: String,
    val onPrimaryContainer: String,
    val secondary: String,
    val onSecondary: String,
    val secondaryContainer: String,
    val onSecondaryContainer: String,
    val tertiary: String,
    val onTertiary: String,
    val tertiaryContainer: String,
    val onTertiaryContainer: String,
    val background: String,
    val onBackground: String,
    val surface: String,
    val onSurface: String,
    val surfaceVariant: String,
    val onSurfaceVariant: String,
    val surfaceContainerLowest: String,
    val surfaceContainerLow: String,
    val surfaceContainer: String,
    val surfaceContainerHigh: String,
    val surfaceContainerHighest: String,
    val outline: String,
    val outlineVariant: String,
    val error: String,
    val onError: String,
)

@Serializable
private data class MacroColorsDto(
    val calories: String,
    val protein: String,
    val carbs: String,
    val fat: String,
)

@Serializable
private data class StatusColorsDto(
    val infoContainer: String,
    val onInfoContainer: String,
    val infoAccent: String,
    val successContainer: String,
    val onSuccessContainer: String,
    val successAccent: String,
    val errorContainer: String,
    val onErrorContainer: String,
    val errorAccent: String,
)

@Serializable
private data class OverlayColorsDto(
    val scrim: String,
    val onScrim: String,
)

@Serializable
private data class TypographyDto(
    val tabularFiguresFeature: String,
    val roles: TypographyRolesDto,
    val extended: ExtendedTypographyDto,
)

@Serializable
private data class TypographyRolesDto(
    val displayLarge: TypeStyleDto,
    val displayMedium: TypeStyleDto,
    val headlineMedium: TypeStyleDto,
    val headlineSmall: TypeStyleDto,
    val titleLarge: TypeStyleDto,
    val titleMedium: TypeStyleDto,
    val titleSmall: TypeStyleDto,
    val bodyLarge: TypeStyleDto,
    val bodyMedium: TypeStyleDto,
    val bodySmall: TypeStyleDto,
    val labelLarge: TypeStyleDto,
    val labelMedium: TypeStyleDto,
    val labelSmall: TypeStyleDto,
)

@Serializable
private data class ExtendedTypographyDto(
    val macroDisplay: TypeStyleDto,
    val macroValue: TypeStyleDto,
    val macroLabel: TypeStyleDto,
    val sectionHeader: TypeStyleDto,
    val ringReadout: TypeStyleDto,
)

@Serializable
private data class TypeStyleDto(
    val fontFamily: String,
    val fontSizeSp: Float,
    val lineHeightSp: Float,
    val fontWeight: Int,
    val letterSpacingSp: Float,
    val tabularFigures: Boolean,
)

@Serializable
private data class SpacingDto(
    val xsDp: Int,
    val smDp: Int,
    val mdDp: Int,
    val lgDp: Int,
    val sectionDp: Int,
    val xlDp: Int,
    val xxlDp: Int,
)

@Serializable
private data class RadiusDto(
    val extraSmallDp: Int,
    val smallDp: Int,
    val mediumDp: Int,
    val largeDp: Int,
    val extraLargeDp: Int,
)

@Serializable
private data class LayoutDto(
    val compactMaxWidthDp: Int,
    val mediumMaxWidthDp: Int,
    val maxContentWidthDp: Int,
    val maxDialogWidthDp: Int,
    val touchTargetMinDp: Int,
    val buttonHeightDp: Int,
    val inputHeightDp: Int,
    val chipHeightDp: Int,
    val pillHeightDp: Int,
    val iconSmDp: Int,
    val iconMdDp: Int,
    val iconLgDp: Int,
    val progressBarHeightDp: Int,
    val borderHairlineDp: Int,
    val borderSelectedDp: Int,
)

@Serializable
private data class MotionDto(
    val shortMs: Int,
    val mediumMs: Int,
    val emphasisMs: Int,
    val ambientMs: Int,
    val staggerStepMs: Int,
    val standardEasing: List<Float>,
    val exitEasing: List<Float>,
    val slideOffsetDp: Int,
    val pressScale: Float,
    val reducedMotion: ReducedMotionDto,
)

@Serializable
private data class ReducedMotionDto(
    val durationMs: Int,
    val slideOffsetDp: Int,
    val pressScale: Float,
)
