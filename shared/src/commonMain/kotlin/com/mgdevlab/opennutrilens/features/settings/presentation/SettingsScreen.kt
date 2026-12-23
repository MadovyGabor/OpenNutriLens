package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.getPlatformInfo
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsNavigationRow
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.date_picker_cancel
import com.mgdevlab.opennutrilens.resources.language_en
import com.mgdevlab.opennutrilens.resources.language_hu
import com.mgdevlab.opennutrilens.resources.language_section_title
import com.mgdevlab.opennutrilens.resources.language_sk
import com.mgdevlab.opennutrilens.resources.language_system
import com.mgdevlab.opennutrilens.resources.open_diagnostics
import com.mgdevlab.opennutrilens.resources.settings_ai_model_complex_title
import com.mgdevlab.opennutrilens.resources.settings_ai_model_fast_title
import com.mgdevlab.opennutrilens.resources.settings_ai_model_lite_title
import com.mgdevlab.opennutrilens.resources.settings_ai_row_title
import com.mgdevlab.opennutrilens.resources.settings_ai_status_connected
import com.mgdevlab.opennutrilens.resources.settings_ai_status_not_set
import com.mgdevlab.opennutrilens.resources.settings_appearance_title
import com.mgdevlab.opennutrilens.resources.settings_goals_custom_badge
import com.mgdevlab.opennutrilens.resources.settings_goals_row_subtitle
import com.mgdevlab.opennutrilens.resources.settings_goals_row_title
import com.mgdevlab.opennutrilens.resources.settings_language_dialog_title
import com.mgdevlab.opennutrilens.resources.settings_profile_row_subtitle
import com.mgdevlab.opennutrilens.resources.settings_profile_row_title
import com.mgdevlab.opennutrilens.resources.settings_section_ai
import com.mgdevlab.opennutrilens.resources.settings_section_appearance
import com.mgdevlab.opennutrilens.resources.settings_section_profile_goals
import com.mgdevlab.opennutrilens.resources.settings_section_system
import com.mgdevlab.opennutrilens.resources.settings_theme_dark
import com.mgdevlab.opennutrilens.resources.settings_theme_dialog_title
import com.mgdevlab.opennutrilens.resources.settings_theme_light
import com.mgdevlab.opennutrilens.resources.settings_theme_system
import com.mgdevlab.opennutrilens.resources.settings_title
import com.mgdevlab.opennutrilens.resources.settings_version_label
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
 * Stateless main Settings tab with clean single-line summary rows, compact Theme and Language
 * picker rows opening radio dialogs, and System diagnostics/version info.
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

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val aiTierLabel = when (state.aiModelTier) {
        AiModelTier.LITE -> stringResource(Res.string.settings_ai_model_lite_title)
        AiModelTier.FAST -> stringResource(Res.string.settings_ai_model_fast_title)
        AiModelTier.COMPLEX -> stringResource(Res.string.settings_ai_model_complex_title)
    }

    val themeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> stringResource(Res.string.settings_theme_system)
        ThemeMode.LIGHT -> stringResource(Res.string.settings_theme_light)
        ThemeMode.DARK -> stringResource(Res.string.settings_theme_dark)
    }

    val languageLabel = when (currentLanguageTag) {
        "en" -> stringResource(Res.string.language_en)
        "hu" -> stringResource(Res.string.language_hu)
        "sk" -> stringResource(Res.string.language_sk)
        else -> stringResource(Res.string.language_system)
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
                    subtitle = stringResource(Res.string.settings_profile_row_subtitle),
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
                    subtitle = stringResource(Res.string.settings_goals_row_subtitle),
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

        // Appearance & Language (compact picker rows)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            NutriSectionHeader(title = stringResource(Res.string.settings_section_appearance))
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_appearance_title),
                    trailingText = themeLabel,
                    icon = Icons.Rounded.DarkMode,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = { showThemeDialog = true },
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(horizontal = spacing.lg),
                )
                SettingsNavigationRow(
                    title = stringResource(Res.string.language_section_title),
                    trailingText = languageLabel,
                    icon = Icons.Rounded.Language,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { showLanguageDialog = true },
                )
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

    if (showThemeDialog) {
        SingleChoiceRadioDialog(
            title = stringResource(Res.string.settings_theme_dialog_title),
            options = listOf(
                ThemeMode.SYSTEM to stringResource(Res.string.settings_theme_system),
                ThemeMode.LIGHT to stringResource(Res.string.settings_theme_light),
                ThemeMode.DARK to stringResource(Res.string.settings_theme_dark),
            ),
            selectedOption = themeMode,
            onSelect = {
                onSelectThemeMode(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showLanguageDialog) {
        SingleChoiceRadioDialog(
            title = stringResource(Res.string.settings_language_dialog_title),
            options = listOf(
                null to stringResource(Res.string.language_system),
                "en" to stringResource(Res.string.language_en),
                "hu" to stringResource(Res.string.language_hu),
                "sk" to stringResource(Res.string.language_sk),
            ),
            selectedOption = currentLanguageTag,
            onSelect = {
                onSelectLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }
}

@Composable
private fun <T> SingleChoiceRadioDialog(
    title: String,
    options: List<Pair<T, String>>,
    selectedOption: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        RadioButton(
                            selected = value == selectedOption,
                            onClick = { onSelect(value) },
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.date_picker_cancel))
            }
        },
    )
}
