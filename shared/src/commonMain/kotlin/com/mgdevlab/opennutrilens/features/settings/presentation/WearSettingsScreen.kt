package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSelectionCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.domain.preferences.WearThemeMode
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsNavigationRow
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncError
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncState
import com.mgdevlab.opennutrilens.features.wear.presentation.components.WearSyncStatusDot
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.settings_drink_containers_title
import com.mgdevlab.opennutrilens.resources.wear_settings_connected_generic
import com.mgdevlab.opennutrilens.resources.wear_settings_connected_named
import com.mgdevlab.opennutrilens.resources.wear_settings_enable_sync_subtitle
import com.mgdevlab.opennutrilens.resources.wear_settings_enable_sync_title
import com.mgdevlab.opennutrilens.resources.wear_settings_err_failed
import com.mgdevlab.opennutrilens.resources.wear_settings_err_timeout
import com.mgdevlab.opennutrilens.resources.wear_settings_err_unreachable
import com.mgdevlab.opennutrilens.resources.wear_settings_last_synced
import com.mgdevlab.opennutrilens.resources.wear_settings_never_synced
import com.mgdevlab.opennutrilens.resources.wear_settings_not_paired
import com.mgdevlab.opennutrilens.resources.wear_settings_not_supported
import com.mgdevlab.opennutrilens.resources.wear_settings_sync_now
import com.mgdevlab.opennutrilens.resources.wear_settings_sync_state_idle
import com.mgdevlab.opennutrilens.resources.wear_settings_sync_state_out_of_date
import com.mgdevlab.opennutrilens.resources.wear_settings_sync_state_synced
import com.mgdevlab.opennutrilens.resources.wear_settings_sync_state_syncing
import com.mgdevlab.opennutrilens.resources.wear_settings_theme_app_subtitle
import com.mgdevlab.opennutrilens.resources.wear_settings_theme_app_title
import com.mgdevlab.opennutrilens.resources.wear_settings_theme_oled_subtitle
import com.mgdevlab.opennutrilens.resources.wear_settings_theme_oled_title
import com.mgdevlab.opennutrilens.resources.wear_settings_theme_section
import com.mgdevlab.opennutrilens.resources.wear_settings_title
import com.mgdevlab.opennutrilens.resources.wear_settings_unreachable
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WearSettingsRouteScreen(
    onBack: () -> Unit,
    onOpenDrinkContainersSettings: () -> Unit,
    viewModel: WearSettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.onIntent(WearSettingsIntent.RefreshStatus)
    }

    WearSettingsScreen(
        state = state,
        onBack = onBack,
        onOpenDrinkContainersSettings = onOpenDrinkContainersSettings,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WearSettingsScreen(
    state: WearSettingsState,
    onBack: () -> Unit,
    onOpenDrinkContainersSettings: () -> Unit,
    onIntent: (WearSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors

    val connectionHeadline = when (state.nodeStatus.availability) {
        WearNodeAvailability.WATCH_CONNECTED -> {
            val name = state.nodeStatus.displayName
            if (!name.isNullOrBlank()) {
                stringResource(Res.string.wear_settings_connected_named, name)
            } else {
                stringResource(Res.string.wear_settings_connected_generic)
            }
        }
        WearNodeAvailability.WATCH_DISCONNECTED -> stringResource(Res.string.wear_settings_unreachable)
        WearNodeAvailability.NO_WATCH_PAIRED -> stringResource(Res.string.wear_settings_not_paired)
        WearNodeAvailability.NOT_SUPPORTED -> stringResource(Res.string.wear_settings_not_supported)
    }

    val syncBadgeText = when (state.syncState) {
        WearSyncState.SYNCED -> stringResource(Res.string.wear_settings_sync_state_synced)
        WearSyncState.SYNCING -> stringResource(Res.string.wear_settings_sync_state_syncing)
        WearSyncState.OUT_OF_DATE -> stringResource(Res.string.wear_settings_sync_state_out_of_date)
        WearSyncState.IDLE -> stringResource(Res.string.wear_settings_sync_state_idle)
    }

    val lastSyncedLabel = state.lastSyncedEpochMs?.let { epochMs ->
        val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
        val hh = dt.hour.toString().padStart(2, '0')
        val mm = dt.minute.toString().padStart(2, '0')
        stringResource(Res.string.wear_settings_last_synced, "${dt.date} $hh:$mm")
    } ?: stringResource(Res.string.wear_settings_never_synced)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(spacing.touchTargetMin),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.back_label),
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(Res.string.wear_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // Connection & Sync Card
            NutriHeroCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            modifier = Modifier.weight(1f),
                        ) {
                            WearSyncStatusDot(syncState = state.syncState, size = 10.dp)
                            Text(
                                text = connectionHeadline,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = syncBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                            )
                        }
                    }

                    Text(
                        text = lastSyncedLabel,
                        style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = spacing.md)) {
                            Text(
                                text = stringResource(Res.string.wear_settings_enable_sync_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.wear_settings_enable_sync_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.isSyncEnabled,
                            onCheckedChange = { onIntent(WearSettingsIntent.SetSyncEnabled(it)) },
                            enabled = state.isSupported,
                        )
                    }

                    NutriPrimaryButton(
                        text = stringResource(Res.string.wear_settings_sync_now),
                        onClick = { onIntent(WearSettingsIntent.SyncNow) },
                        enabled = state.isSupported && state.syncState != WearSyncState.SYNCING,
                        isLoading = state.syncState == WearSyncState.SYNCING,
                        leadingIcon = Icons.Rounded.Sync,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val error = state.lastError
                    if (error != null) {
                        val errorText = when (error) {
                            WearSyncError.WATCH_UNREACHABLE -> stringResource(Res.string.wear_settings_err_unreachable)
                            WearSyncError.SYNC_TIMEOUT -> stringResource(Res.string.wear_settings_err_timeout)
                            WearSyncError.SEND_FAILED,
                            WearSyncError.INVALID_PAYLOAD,
                            -> stringResource(Res.string.wear_settings_err_failed)
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = statusColors.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColors.onErrorContainer,
                                modifier = Modifier.padding(spacing.md),
                            )
                        }
                    }
                }
            }

            // Watch Theme Selector
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.wear_settings_theme_section))
                NutriSelectionCard(
                    title = stringResource(Res.string.wear_settings_theme_oled_title),
                    subtitle = stringResource(Res.string.wear_settings_theme_oled_subtitle),
                    leadingIcon = Icons.Rounded.Contrast,
                    selected = state.watchThemeMode == WearThemeMode.BASIC_OLED,
                    onClick = { onIntent(WearSettingsIntent.SelectThemeMode(WearThemeMode.BASIC_OLED)) },
                )
                NutriSelectionCard(
                    title = stringResource(Res.string.wear_settings_theme_app_title),
                    subtitle = stringResource(Res.string.wear_settings_theme_app_subtitle),
                    leadingIcon = Icons.Rounded.Palette,
                    selected = state.watchThemeMode == WearThemeMode.APP_THEME,
                    onClick = { onIntent(WearSettingsIntent.SelectThemeMode(WearThemeMode.APP_THEME)) },
                )
            }

            // Quick link to Drink Containers
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_drink_containers_title),
                    icon = Icons.Rounded.WaterDrop,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenDrinkContainersSettings,
                )
            }
        }
    }
}
