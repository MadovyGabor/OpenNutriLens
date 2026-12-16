package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.designsystem.CharcoalBackground
import com.mgdevlab.opennutrilens.core.designsystem.CreamBackground
import com.mgdevlab.opennutrilens.core.designsystem.MacroDisplayStyle
import com.mgdevlab.opennutrilens.core.designsystem.MacroValueStyle
import com.mgdevlab.opennutrilens.core.designsystem.SageSecondary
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
    fun appRouteSerializationRoundTrip() {
        val json = Json
        val homeEncoded = json.encodeToString(AppRoute.serializer(), AppRoute.SetupHome)
        val diagEncoded = json.encodeToString(AppRoute.serializer(), AppRoute.Diagnostics)

        assertEquals(AppRoute.SetupHome, json.decodeFromString(AppRoute.serializer(), homeEncoded))
        assertEquals(AppRoute.Diagnostics, json.decodeFromString(AppRoute.serializer(), diagEncoded))
    }
}
