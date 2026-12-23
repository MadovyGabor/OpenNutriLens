package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.getPlatformInfo
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsNavigationRow
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsSegmentedSelector
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.language_en
import com.mgdevlab.opennutrilens.resources.language_hu
import com.mgdevlab.opennutrilens.resources.language_section_title
import com.mgdevlab.opennutrilens.resources.language_sk
import com.mgdevlab.opennutrilens.resources.language_system
import com.mgdevlab.opennutrilens.resources.macro_carbs_short
import com.mgdevlab.opennutrilens.resources.macro_fat_short
import com.mgdevlab.opennutrilens.resources.macro_protein_short
import com.mgdevlab.opennutrilens.resources.onboarding_activity_extra_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_light_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_moderate_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_sedentary_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_title
import com.mgdevlab.opennutrilens.resources.open_diagnostics
import com.mgdevlab.opennutrilens.resources.settings_ai_model_complex_title
import com.mgdevlab.opennutrilens.resources.settings_ai_model_fast_title
import com.mgdevlab.opennutrilens.resources.settings_ai_row_title
import com.mgdevlab.opennutrilens.resources.settings_ai_status_connected
import com.mgdevlab.opennutrilens.resources.settings_ai_status_not_set
import com.mgdevlab.opennutrilens.resources.settings_appearance_title
import com.mgdevlab.opennutrilens.resources.settings_goals_custom_badge
import com.mgdevlab.opennutrilens.resources.settings_goals_row_title
import com.mgdevlab.opennutrilens.resources.settings_profile_row_title
import com.mgdevlab.opennutrilens.resources.settings_section_ai
import com.mgdevlab.opennutrilens.resources.settings_section_appearance
import com.mgdevlab.opennutrilens.resources.settings_section_profile_goals
import com.mgdevlab.opennutrilens.resources.settings_section_system
import com.mgdevlab.opennutrilens.resources.settings_theme_dark
import com.mgdevlab.opennutrilens.resources.settings_theme_light
import com.mgdevlab.opennutrilens.resources.settings_theme_system
import com.mgdevlab.opennutrilens.resources.settings_title
import com.mgdevlab.opennutrilens.resources.settings_version_label
import kotlin.math.abs
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Koin-wired entry point for the main Settings tab inside `DashboardScreen`.
 */
@Composable
fun SettingsRouteScreen(
    themeMode: ThemeMode,
    currentLanguageTag: String?,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectLanguage: (String?) -> Unit,
    onOpenProfileSettings: () -> Unit,
    onOpenGoalsSettings: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.onIntent(SettingsIntent.RefreshKeyStatus)
    }

    SettingsScreen(
        state = state,
        themeMode = themeMode,
        currentLanguageTag = currentLanguageTag,
        onSelectThemeMode = onSelectThemeMode,
        onSelectLanguage = onSelectLanguage,
        onOpenProfileSettings = onOpenProfileSettings,
        onOpenGoalsSettings = onOpenGoalsSettings,
        onOpenAiSettings = onOpenAiSettings,
        onOpenDiagnostics = onOpenDiagnostics,
    )
}

/**
 * Stateless main Settings tab with grouped Lifesum-inspired summary rows, direct Theme (3-way)
 * and Language (4-way) selectors, and System diagnostics/version info.
 */
@Composable
fun SettingsScreen(
    state: SettingsState,
    themeMode: ThemeMode,
    currentLanguageTag: String?,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectLanguage: (String?) -> Unit,
    onOpenProfileSettings: () -> Unit,
    onOpenGoalsSettings: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val platformInfo = remember { getPlatformInfo() }

    val profileSubtitle = state.profile?.let { profile ->
        val activityLabel = activityLevelShortLabel(profile.activityLevel)
        "${formatOneDecimal(profile.weightKg)} kg · ${profile.heightCm.roundToInt()} cm · $activityLabel"
    }

    val pShort = stringResource(Res.string.macro_protein_short)
    val cShort = stringResource(Res.string.macro_carbs_short)
    val fShort = stringResource(Res.string.macro_fat_short)
    val goalsSubtitle = state.todayGoals?.let { goals ->
        "${goals.caloriesKcal} kcal · $pShort ${goals.proteinG}g · $cShort ${goals.carbsG}g · $fShort ${goals.fatG}g"
    }

    val aiTierLabel = when (state.aiModelTier) {
        AiModelTier.FAST -> stringResource(Res.string.settings_ai_model_fast_title)
        AiModelTier.COMPLEX -> stringResource(Res.string.settings_ai_model_complex_title)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.lg, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        Text(
            text = stringResource(Res.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        // Profile & Targets
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            NutriSectionHeader(title = stringResource(Res.string.settings_section_profile_goals))
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_profile_row_title),
                    subtitle = profileSubtitle,
                    icon = Icons.Rounded.Person,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenProfileSettings,
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(horizontal = spacing.lg),
                )
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_goals_row_title),
                    subtitle = goalsSubtitle,
                    badgeText = if (state.todayGoals?.isCustomOverride == true) {
                        stringResource(Res.string.settings_goals_custom_badge)
                    } else {
                        null
                    },
                    badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = Icons.Rounded.Flag,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenGoalsSettings,
                )
            }
        }

        // AI & BYOK
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            NutriSectionHeader(title = stringResource(Res.string.settings_section_ai))
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_ai_row_title),
                    subtitle = aiTierLabel,
                    badgeText = stringResource(
                        if (state.hasGeminiApiKey) {
                            Res.string.settings_ai_status_connected
                        } else {
                            Res.string.settings_ai_status_not_set
                        },
                    ),
                    badgeContainerColor = if (state.hasGeminiApiKey) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    badgeContentColor = if (state.hasGeminiApiKey) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    icon = Icons.Rounded.AutoAwesome,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onOpenAiSettings,
                )
            }
        }

        // Appearance & Language (directly on main screen)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            NutriSectionHeader(title = stringResource(Res.string.settings_section_appearance))
            NutriSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Text(
                            text = stringResource(Res.string.settings_appearance_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SettingsSegmentedSelector(
                            options = listOf(
                                ThemeMode.SYSTEM to stringResource(Res.string.settings_theme_system),
                                ThemeMode.LIGHT to stringResource(Res.string.settings_theme_light),
                                ThemeMode.DARK to stringResource(Res.string.settings_theme_dark),
                            ),
                            selectedOption = themeMode,
                            onSelect = onSelectThemeMode,
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Text(
                            text = stringResource(Res.string.language_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SettingsSegmentedSelector(
                            options = listOf(
                                null to stringResource(Res.string.language_system),
                                "en" to stringResource(Res.string.language_en),
                                "hu" to stringResource(Res.string.language_hu),
                                "sk" to stringResource(Res.string.language_sk),
                            ),
                            selectedOption = currentLanguageTag,
                            onSelect = onSelectLanguage,
                        )
                    }
                }
            }
        }

        // System
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            NutriSectionHeader(title = stringResource(Res.string.settings_section_system))
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.open_diagnostics),
                    icon = Icons.Rounded.BugReport,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onOpenDiagnostics,
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(horizontal = spacing.lg),
                )
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_version_label),
                    trailingText = "v${platformInfo.appVersion}",
                    icon = Icons.Rounded.Info,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    showChevron = false,
                )
            }
        }
    }
}

@Composable
private fun activityLevelShortLabel(level: ActivityLevel): String = when (level) {
    ActivityLevel.SEDENTARY -> stringResource(Res.string.onboarding_activity_sedentary_title)
    ActivityLevel.LIGHTLY_ACTIVE -> stringResource(Res.string.onboarding_activity_light_title)
    ActivityLevel.MODERATELY_ACTIVE -> stringResource(Res.string.onboarding_activity_moderate_title)
    ActivityLevel.VERY_ACTIVE -> stringResource(Res.string.onboarding_activity_very_title)
    ActivityLevel.EXTRA_ACTIVE -> stringResource(Res.string.onboarding_activity_extra_title)
}

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    val whole = tenths / 10
    val frac = abs(tenths % 10)
    return "$whole.$frac"
}
