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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.core.platform.getPlatformInfo
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.resolveLocalizedName
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsNavigationRow
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsOptionPickerSheet
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsPickerLeading
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsPickerOption
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncState
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.language_en
import com.mgdevlab.opennutrilens.resources.language_hu
import com.mgdevlab.opennutrilens.resources.language_name_en
import com.mgdevlab.opennutrilens.resources.language_name_hu
import com.mgdevlab.opennutrilens.resources.language_name_sk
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
import com.mgdevlab.opennutrilens.resources.settings_language_system_subtitle
import com.mgdevlab.opennutrilens.resources.settings_language_tag_system
import com.mgdevlab.opennutrilens.resources.settings_profile_row_subtitle
import com.mgdevlab.opennutrilens.resources.settings_profile_row_title
import com.mgdevlab.opennutrilens.resources.settings_section_ai
import com.mgdevlab.opennutrilens.resources.settings_section_appearance
import com.mgdevlab.opennutrilens.resources.hc_last_synced
import com.mgdevlab.opennutrilens.resources.hc_status_connected
import com.mgdevlab.opennutrilens.resources.hc_status_not_installed
import com.mgdevlab.opennutrilens.resources.hc_status_not_supported
import com.mgdevlab.opennutrilens.resources.hc_status_off
import com.mgdevlab.opennutrilens.resources.hc_status_permissions_needed
import com.mgdevlab.opennutrilens.resources.settings_hc_title
import com.mgdevlab.opennutrilens.resources.settings_section_health_connect
import com.mgdevlab.opennutrilens.resources.settings_section_data_backup
import com.mgdevlab.opennutrilens.resources.settings_backup_title
import com.mgdevlab.opennutrilens.resources.settings_backup_subtitle_default
import com.mgdevlab.opennutrilens.resources.settings_backup_subtitle_error
import com.mgdevlab.opennutrilens.resources.settings_backup_badge_error
import com.mgdevlab.opennutrilens.resources.backup_auto_freq_daily
import com.mgdevlab.opennutrilens.resources.backup_auto_freq_weekly
import com.mgdevlab.opennutrilens.resources.backup_auto_last_run
import com.mgdevlab.opennutrilens.resources.backup_last_manual
import com.mgdevlab.opennutrilens.features.backup.presentation.components.formatBackupDateTime
import com.mgdevlab.opennutrilens.resources.settings_section_hydration_watch
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import com.mgdevlab.opennutrilens.resources.settings_section_profile_goals
import com.mgdevlab.opennutrilens.resources.settings_section_system
import com.mgdevlab.opennutrilens.resources.settings_drink_containers_subtitle
import com.mgdevlab.opennutrilens.resources.settings_drink_containers_title
import com.mgdevlab.opennutrilens.resources.settings_wear_status_connected
import com.mgdevlab.opennutrilens.resources.settings_wear_status_disconnected
import com.mgdevlab.opennutrilens.resources.settings_wear_status_not_paired
import com.mgdevlab.opennutrilens.resources.settings_wear_status_pending
import com.mgdevlab.opennutrilens.resources.settings_wear_title
import com.mgdevlab.opennutrilens.resources.settings_theme_dark
import com.mgdevlab.opennutrilens.resources.settings_theme_dark_subtitle
import com.mgdevlab.opennutrilens.resources.settings_theme_dialog_title
import com.mgdevlab.opennutrilens.resources.settings_theme_light
import com.mgdevlab.opennutrilens.resources.settings_theme_light_subtitle
import com.mgdevlab.opennutrilens.resources.settings_theme_system
import com.mgdevlab.opennutrilens.resources.settings_theme_system_subtitle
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
    onOpenDrinkContainersSettings: () -> Unit = {},
    onOpenWearSettings: () -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    onOpenBackupSettings: () -> Unit = {},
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
        onOpenDrinkContainersSettings = onOpenDrinkContainersSettings,
        onOpenWearSettings = onOpenWearSettings,
        onOpenHealthConnectSettings = onOpenHealthConnectSettings,
        onOpenBackupSettings = onOpenBackupSettings,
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
    onOpenDrinkContainersSettings: () -> Unit = {},
    onOpenWearSettings: () -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    onOpenBackupSettings: () -> Unit = {},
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
        "en" -> stringResource(Res.string.language_name_en)
        "hu" -> stringResource(Res.string.language_name_hu)
        "sk" -> stringResource(Res.string.language_name_sk)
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

        // Hydration & Watch
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            NutriSectionHeader(title = stringResource(Res.string.settings_section_hydration_watch))
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_drink_containers_title),
                    subtitle = stringResource(
                        Res.string.settings_drink_containers_subtitle,
                        state.activeDrinkContainer.resolveLocalizedName(),
                        state.activeDrinkContainer.amountMl,
                    ),
                    icon = Icons.Rounded.WaterDrop,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenDrinkContainersSettings,
                )
                if (state.isWearSupported) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = spacing.lg),
                    )
                    val wearBadge = when {
                        state.wearSyncState == WearSyncState.OUT_OF_DATE ->
                            stringResource(Res.string.settings_wear_status_pending)
                        state.wearNodeAvailability == WearNodeAvailability.WATCH_CONNECTED ->
                            stringResource(Res.string.settings_wear_status_connected)
                        state.wearNodeAvailability == WearNodeAvailability.WATCH_DISCONNECTED ->
                            stringResource(Res.string.settings_wear_status_disconnected)
                        else -> stringResource(Res.string.settings_wear_status_not_paired)
                    }
                    SettingsNavigationRow(
                        title = stringResource(Res.string.settings_wear_title),
                        badgeText = wearBadge,
                        badgeContainerColor = if (state.wearNodeAvailability == WearNodeAvailability.WATCH_CONNECTED) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        badgeContentColor = if (state.wearNodeAvailability == WearNodeAvailability.WATCH_CONNECTED) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        icon = Icons.Rounded.Watch,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onOpenWearSettings,
                    )
                }
            }
        }

        // Health Connect
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            NutriSectionHeader(title = stringResource(Res.string.settings_section_health_connect))
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                val hcSubtitle = when {
                    state.healthConnectAvailability == HealthConnectAvailability.NOT_SUPPORTED ->
                        stringResource(Res.string.hc_status_not_supported)
                    state.healthConnectAvailability == HealthConnectAvailability.NOT_INSTALLED ->
                        stringResource(Res.string.hc_status_not_installed)
                    !state.healthConnectEnabled ->
                        stringResource(Res.string.hc_status_off)
                    state.healthConnectPermissionsMissing ->
                        stringResource(Res.string.hc_status_permissions_needed)
                    state.healthConnectLastSyncedEpochMs != null -> {
                        val ldt = Instant.fromEpochMilliseconds(state.healthConnectLastSyncedEpochMs)
                            .toLocalDateTime(TimeZone.currentSystemDefault())
                        val month = ldt.monthNumber.toString().padStart(2, '0')
                        val day = ldt.dayOfMonth.toString().padStart(2, '0')
                        val hour = ldt.hour.toString().padStart(2, '0')
                        val minute = ldt.minute.toString().padStart(2, '0')
                        stringResource(Res.string.hc_last_synced, "${ldt.year}-$month-$day $hour:$minute")
                    }
                    else -> stringResource(Res.string.hc_status_connected)
                }
                val (hcBadge, hcBadgeBg, hcBadgeFg) = when {
                    state.healthConnectAvailability != HealthConnectAvailability.AVAILABLE ||
                        !state.healthConnectEnabled -> Triple(
                        stringResource(Res.string.hc_status_off),
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.healthConnectPermissionsMissing -> Triple(
                        stringResource(Res.string.hc_status_permissions_needed),
                        OpenNutriLensTheme.statusColors.errorContainer,
                        OpenNutriLensTheme.statusColors.onErrorContainer,
                    )
                    else -> Triple(
                        stringResource(Res.string.hc_status_connected),
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_hc_title),
                    subtitle = hcSubtitle,
                    badgeText = hcBadge,
                    badgeContainerColor = hcBadgeBg,
                    badgeContentColor = hcBadgeFg,
                    icon = Icons.Rounded.Favorite,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenHealthConnectSettings,
                )
            }
        }

        // Data & Backup
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            NutriSectionHeader(title = stringResource(Res.string.settings_section_data_backup))
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                val hasBackupError = state.backupAutoError != null
                val backupSubtitle = when {
                    hasBackupError -> stringResource(Res.string.settings_backup_subtitle_error)
                    state.backupAutoFrequency != AutoBackupFrequency.OFF && state.backupLastAutoEpochMs != null ->
                        stringResource(
                            Res.string.backup_auto_last_run,
                            formatBackupDateTime(state.backupLastAutoEpochMs),
                        )
                    state.backupLastManualEpochMs != null ->
                        stringResource(
                            Res.string.backup_last_manual,
                            formatBackupDateTime(state.backupLastManualEpochMs),
                        )
                    else -> stringResource(Res.string.settings_backup_subtitle_default)
                }
                val backupBadge: String? = when {
                    hasBackupError -> stringResource(Res.string.settings_backup_badge_error)
                    state.backupAutoFrequency == AutoBackupFrequency.DAILY ->
                        stringResource(Res.string.backup_auto_freq_daily)
                    state.backupAutoFrequency == AutoBackupFrequency.WEEKLY ->
                        stringResource(Res.string.backup_auto_freq_weekly)
                    else -> null
                }
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_backup_title),
                    subtitle = backupSubtitle,
                    badgeText = backupBadge,
                    badgeContainerColor = if (hasBackupError) {
                        OpenNutriLensTheme.statusColors.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    badgeContentColor = if (hasBackupError) {
                        OpenNutriLensTheme.statusColors.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    icon = Icons.Rounded.Backup,
                    iconContainerColor = if (hasBackupError) {
                        OpenNutriLensTheme.statusColors.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    },
                    iconTint = if (hasBackupError) {
                        OpenNutriLensTheme.statusColors.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    onClick = onOpenBackupSettings,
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
        SettingsOptionPickerSheet(
            title = stringResource(Res.string.settings_theme_dialog_title),
            options = listOf(
                SettingsPickerOption(
                    value = ThemeMode.SYSTEM,
                    title = stringResource(Res.string.settings_theme_system),
                    subtitle = stringResource(Res.string.settings_theme_system_subtitle),
                    leading = SettingsPickerLeading.IconLeading(Icons.Rounded.BrightnessAuto),
                ),
                SettingsPickerOption(
                    value = ThemeMode.LIGHT,
                    title = stringResource(Res.string.settings_theme_light),
                    subtitle = stringResource(Res.string.settings_theme_light_subtitle),
                    leading = SettingsPickerLeading.IconLeading(Icons.Rounded.LightMode),
                ),
                SettingsPickerOption(
                    value = ThemeMode.DARK,
                    title = stringResource(Res.string.settings_theme_dark),
                    subtitle = stringResource(Res.string.settings_theme_dark_subtitle),
                    leading = SettingsPickerLeading.IconLeading(Icons.Rounded.DarkMode),
                ),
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
        SettingsOptionPickerSheet(
            title = stringResource(Res.string.settings_language_dialog_title),
            options = listOf(
                SettingsPickerOption(
                    value = null,
                    title = stringResource(Res.string.language_system),
                    subtitle = stringResource(Res.string.settings_language_system_subtitle),
                    leading = SettingsPickerLeading.TagLeading(stringResource(Res.string.settings_language_tag_system)),
                ),
                SettingsPickerOption(
                    value = "en",
                    title = stringResource(Res.string.language_name_en),
                    leading = SettingsPickerLeading.TagLeading(stringResource(Res.string.language_en)),
                ),
                SettingsPickerOption(
                    value = "hu",
                    title = stringResource(Res.string.language_name_hu),
                    leading = SettingsPickerLeading.TagLeading(stringResource(Res.string.language_hu)),
                ),
                SettingsPickerOption(
                    value = "sk",
                    title = stringResource(Res.string.language_name_sk),
                    leading = SettingsPickerLeading.TagLeading(stringResource(Res.string.language_sk)),
                ),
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
