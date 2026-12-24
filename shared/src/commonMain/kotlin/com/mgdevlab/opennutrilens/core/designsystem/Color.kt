package com.mgdevlab.opennutrilens.core.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val TerracottaPrimary = Color(0xFFE76F51)
val SageSecondary = Color(0xFF2A9D8F)
val CreamBackground = Color(0xFFFAF7F2)
val CharcoalBackground = Color(0xFF141312)

private val LightOnPrimary = Color(0xFFFFFFFF)
private val LightPrimaryContainer = Color(0xFFFFDBD1)
private val LightOnPrimaryContainer = Color(0xFF3B0900)

private val LightOnSecondary = Color(0xFFFFFFFF)
private val LightSecondaryContainer = Color(0xFFBCECE5)
private val LightOnSecondaryContainer = Color(0xFF00201C)

private val LightTertiary = Color(0xFFE9C46A)
private val LightOnTertiary = Color(0xFF261A00)
private val LightTertiaryContainer = Color(0xFFFFE08D)
private val LightOnTertiaryContainer = Color(0xFF221B00)

private val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
private val LightSurfaceContainerLow = Color(0xFFF5F1EB)
private val LightSurfaceContainer = Color(0xFFEFEAE3)
private val LightSurfaceContainerHigh = Color(0xFFE9E3DC)
private val LightSurfaceContainerHighest = Color(0xFFE3DDD5)
private val LightOnBackground = Color(0xFF1F1B18)
private val LightOnSurfaceVariant = Color(0xFF52443D)
private val LightOutline = Color(0xFF84746B)
private val LightOutlineVariant = Color(0xFFD7C3B8)
private val LightError = Color(0xFFBA1A1A)
private val LightOnError = Color(0xFFFFFFFF)

private val DarkPrimary = Color(0xFFFFB4A1)
private val DarkOnPrimary = Color(0xFF5F1503)
private val DarkPrimaryContainer = Color(0xFFE76F51)
private val DarkOnPrimaryContainer = Color(0xFFFFFFFF)

private val DarkSecondary = Color(0xFF6AD8C9)
private val DarkOnSecondary = Color(0xFF003731)
private val DarkSecondaryContainer = Color(0xFF1E6E64)
private val DarkOnSecondaryContainer = Color(0xFFBCECE5)

private val DarkTertiary = Color(0xFFE9C46A)
private val DarkOnTertiary = Color(0xFF3C2E00)
private val DarkTertiaryContainer = Color(0xFF564300)
private val DarkOnTertiaryContainer = Color(0xFFFFE08D)

private val DarkSurfaceContainerLowest = Color(0xFF0F0E0D)
private val DarkSurfaceContainerLow = Color(0xFF1C1A18)
private val DarkSurfaceContainer = Color(0xFF211F1D)
private val DarkSurfaceContainerHigh = Color(0xFF2B2926)
private val DarkSurfaceContainerHighest = Color(0xFF363330)
private val DarkOnBackground = Color(0xFFEDE6DF)
private val DarkOnSurfaceVariant = Color(0xFFD7C3B8)
private val DarkOutline = Color(0xFFA08D83)
private val DarkOutlineVariant = Color(0xFF52443D)
private val DarkError = Color(0xFFFFB4AB)
private val DarkOnError = Color(0xFF690005)

val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = SageSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = CreamBackground,
    onBackground = LightOnBackground,
    surface = CreamBackground,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceContainerHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
)

val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = CharcoalBackground,
    onBackground = DarkOnBackground,
    surface = CharcoalBackground,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceContainerHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
)

@Immutable
data class MacroColors(
    val calories: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
)

val LightMacroColors = MacroColors(
    calories = TerracottaPrimary,
    protein = SageSecondary,
    carbs = Color(0xFFE9C46A),
    fat = Color(0xFFF4A261),
)

val DarkMacroColors = MacroColors(
    calories = TerracottaPrimary,
    protein = Color(0xFF6AD8C9),
    carbs = Color(0xFFE9C46A),
    fat = Color(0xFFF4A261),
)

val LocalMacroColors = staticCompositionLocalOf { LightMacroColors }

@Immutable
data class StatusColors(
    val infoContainer: Color,
    val onInfoContainer: Color,
    val infoAccent: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val successAccent: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val errorAccent: Color,
)

val LightStatusColors = StatusColors(
    infoContainer = LightSurfaceContainerHighest,
    onInfoContainer = LightOnBackground,
    infoAccent = TerracottaPrimary,
    successContainer = LightSecondaryContainer,
    onSuccessContainer = LightOnSecondaryContainer,
    successAccent = SageSecondary,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    errorAccent = LightError,
)

val DarkStatusColors = StatusColors(
    infoContainer = DarkSurfaceContainerHigh,
    onInfoContainer = DarkOnBackground,
    infoAccent = DarkPrimary,
    successContainer = DarkSecondaryContainer,
    onSuccessContainer = DarkOnSecondaryContainer,
    successAccent = DarkSecondary,
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    errorAccent = DarkError,
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

@Immutable
data class OverlayColors(
    val scrim: Color,
    val onScrim: Color,
)

val LightOverlayColors = OverlayColors(
    scrim = Color(0xFF000000),
    onScrim = Color(0xFFFFFFFF),
)

val DarkOverlayColors = OverlayColors(
    scrim = Color(0xFF000000),
    onScrim = Color(0xFFFFFFFF),
)

val LocalOverlayColors = staticCompositionLocalOf { LightOverlayColors }
