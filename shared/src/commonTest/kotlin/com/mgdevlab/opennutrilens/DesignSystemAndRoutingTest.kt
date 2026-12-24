package com.mgdevlab.opennutrilens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.AppLayout
import com.mgdevlab.opennutrilens.core.designsystem.AppMotion
import com.mgdevlab.opennutrilens.core.designsystem.AppSpacing
import com.mgdevlab.opennutrilens.core.designsystem.CharcoalBackground
import com.mgdevlab.opennutrilens.core.designsystem.CreamBackground
import com.mgdevlab.opennutrilens.core.designsystem.DarkOverlayColors
import com.mgdevlab.opennutrilens.core.designsystem.LightOverlayColors
import com.mgdevlab.opennutrilens.core.designsystem.MacroDisplayStyle
import com.mgdevlab.opennutrilens.core.designsystem.MacroValueStyle
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensShapes
import com.mgdevlab.opennutrilens.core.designsystem.RingReadoutStyle
import com.mgdevlab.opennutrilens.core.designsystem.SageSecondary
import com.mgdevlab.opennutrilens.core.designsystem.SectionHeaderStyle
import com.mgdevlab.opennutrilens.core.designsystem.TABULAR_FIGURES_FEATURE
import com.mgdevlab.opennutrilens.core.designsystem.TerracottaPrimary
import com.mgdevlab.opennutrilens.core.navigation.AppRoute
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class DesignSystemAndRoutingTest {

    @Test
    fun brandTokensMatchTerracottaAndSageSpec() {
        assertEquals(0xFFE76F51L, (TerracottaPrimary.value shr 32).toLong())
        assertEquals(0xFF2A9D8FL, (SageSecondary.value shr 32).toLong())
        assertEquals(0xFFFAF7F2L, (CreamBackground.value shr 32).toLong())
        assertEquals(0xFF141312L, (CharcoalBackground.value shr 32).toLong())
    }

    @Test
    fun macroTypographyUsesTabularFigures() {
        assertEquals(TABULAR_FIGURES_FEATURE, MacroDisplayStyle.fontFeatureSettings)
        assertEquals(TABULAR_FIGURES_FEATURE, MacroValueStyle.fontFeatureSettings)
    }

    @Test
    fun spacingAndShapesFollowDesignSystemSpec() {
        val spacing = AppSpacing()
        assertEquals(4.dp, spacing.xs)
        assertEquals(8.dp, spacing.sm)
        assertEquals(12.dp, spacing.md)
        assertEquals(16.dp, spacing.lg)
        assertEquals(20.dp, spacing.section)
        assertEquals(24.dp, spacing.xl)
        assertEquals(32.dp, spacing.xxl)
        assertEquals(48.dp, spacing.touchTargetMin)
        assertEquals(52.dp, spacing.buttonHeight)

        assertEquals(RoundedCornerShape(12.dp), OpenNutriLensShapes.small)
        assertEquals(RoundedCornerShape(16.dp), OpenNutriLensShapes.medium)
        assertEquals(RoundedCornerShape(24.dp), OpenNutriLensShapes.large)
        assertEquals(RoundedCornerShape(28.dp), OpenNutriLensShapes.extraLarge)
    }

    @Test
    fun layoutMotionOverlayAndExtendedTypeTokens() {
        val layout = AppLayout()
        assertEquals(48.dp, layout.touchTargetMin)
        assertEquals(52.dp, layout.buttonHeight)
        assertEquals(8.dp, layout.progressBarHeight)

        val motion = AppMotion.Default
        assertEquals(180, motion.shortMs)
        assertEquals(280, motion.mediumMs)
        assertEquals(550, motion.emphasisMs)
        assertEquals(1200, motion.ambientMs)

        val reduced = AppMotion.reduced()
        assertEquals(0, reduced.shortMs)
        assertEquals(0, reduced.effectiveDurationMs(280))
        assertEquals(0.dp, reduced.slideOffset)
        assertEquals(1.0f, reduced.pressScale)

        assertEquals(0xFF000000L, (LightOverlayColors.scrim.value shr 32).toLong())
        assertEquals(0xFFFFFFFFL, (LightOverlayColors.onScrim.value shr 32).toLong())
        assertEquals(0xFF000000L, (DarkOverlayColors.scrim.value shr 32).toLong())
        assertEquals(0xFFFFFFFFL, (DarkOverlayColors.onScrim.value shr 32).toLong())

        assertEquals(TABULAR_FIGURES_FEATURE, RingReadoutStyle.fontFeatureSettings)
        assertEquals(0.6f, SectionHeaderStyle.letterSpacing.value, 0.001f)
    }

    @Test
    fun appRouteSerializationRoundTrip() {
        val json = Json
        val onboardingEncoded = json.encodeToString(AppRoute.serializer(), AppRoute.Onboarding)
        val dashboardEncoded = json.encodeToString(AppRoute.serializer(), AppRoute.Dashboard)
        val diagEncoded = json.encodeToString(AppRoute.serializer(), AppRoute.Diagnostics)
        val profileSettingsEncoded = json.encodeToString(AppRoute.serializer(), AppRoute.ProfileSettings)
        val goalsSettingsEncoded = json.encodeToString(AppRoute.serializer(), AppRoute.GoalsSettings)
        val aiSettingsEncoded = json.encodeToString(AppRoute.serializer(), AppRoute.AiSettings)
        val barcodeFlow = AppRoute.BarcodeFlow(dateIso = "2026-06-17", slotName = "LUNCH", editBarcode = "5991234567890")
        val barcodeEncoded = json.encodeToString(AppRoute.serializer(), barcodeFlow)

        assertEquals(AppRoute.Onboarding, json.decodeFromString(AppRoute.serializer(), onboardingEncoded))
        assertEquals(AppRoute.Dashboard, json.decodeFromString(AppRoute.serializer(), dashboardEncoded))
        assertEquals(AppRoute.Diagnostics, json.decodeFromString(AppRoute.serializer(), diagEncoded))
        assertEquals(AppRoute.ProfileSettings, json.decodeFromString(AppRoute.serializer(), profileSettingsEncoded))
        assertEquals(AppRoute.GoalsSettings, json.decodeFromString(AppRoute.serializer(), goalsSettingsEncoded))
        assertEquals(AppRoute.AiSettings, json.decodeFromString(AppRoute.serializer(), aiSettingsEncoded))
        assertEquals(barcodeFlow, json.decodeFromString(AppRoute.serializer(), barcodeEncoded))
    }
}
