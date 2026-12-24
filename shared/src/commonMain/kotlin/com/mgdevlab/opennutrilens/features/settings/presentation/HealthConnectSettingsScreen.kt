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
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectPermission
import com.mgdevlab.opennutrilens.core.platform.rememberHealthConnectPermissionLauncher
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ExternalRecordRemovalScope
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncError
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncState
import com.mgdevlab.opennutrilens.features.healthconnect.presentation.HealthConnectRationaleDialog
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsNavigationRow
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.hc_action_cancel
import com.mgdevlab.opennutrilens.resources.hc_action_delete_imported
import com.mgdevlab.opennutrilens.resources.hc_action_grant_permissions
import com.mgdevlab.opennutrilens.resources.hc_action_install
import com.mgdevlab.opennutrilens.resources.hc_action_keep_imported
import com.mgdevlab.opennutrilens.resources.hc_action_open_hc
import com.mgdevlab.opennutrilens.resources.hc_action_sync_now
import com.mgdevlab.opennutrilens.resources.hc_auto_recalc_subtitle
import com.mgdevlab.opennutrilens.resources.hc_auto_recalc_title
import com.mgdevlab.opennutrilens.resources.hc_banner_missing_permissions
import com.mgdevlab.opennutrilens.resources.hc_banner_not_installed
import com.mgdevlab.opennutrilens.resources.hc_banner_not_supported
import com.mgdevlab.opennutrilens.resources.hc_disable_all_body
import com.mgdevlab.opennutrilens.resources.hc_disable_all_title
import com.mgdevlab.opennutrilens.resources.hc_disable_hydration_body
import com.mgdevlab.opennutrilens.resources.hc_disable_hydration_title
import com.mgdevlab.opennutrilens.resources.hc_disable_nutrition_body
import com.mgdevlab.opennutrilens.resources.hc_disable_nutrition_title
import com.mgdevlab.opennutrilens.resources.hc_error_not_available
import com.mgdevlab.opennutrilens.resources.hc_error_permissions_missing
import com.mgdevlab.opennutrilens.resources.hc_error_read_failed
import com.mgdevlab.opennutrilens.resources.hc_error_write_failed
import com.mgdevlab.opennutrilens.resources.hc_last_synced
import com.mgdevlab.opennutrilens.resources.hc_manage_in_hc_subtitle
import com.mgdevlab.opennutrilens.resources.hc_manage_in_hc_title
import com.mgdevlab.opennutrilens.resources.hc_master_toggle_subtitle
import com.mgdevlab.opennutrilens.resources.hc_master_toggle_title
import com.mgdevlab.opennutrilens.resources.hc_msg_imported_deleted
import com.mgdevlab.opennutrilens.resources.hc_msg_permissions_not_granted
import com.mgdevlab.opennutrilens.resources.hc_msg_sync_complete
import com.mgdevlab.opennutrilens.resources.hc_msg_sync_failed
import com.mgdevlab.opennutrilens.resources.hc_never_synced
import com.mgdevlab.opennutrilens.resources.hc_permission_needed_hint
import com.mgdevlab.opennutrilens.resources.hc_privacy_info_subtitle
import com.mgdevlab.opennutrilens.resources.hc_privacy_info_title
import com.mgdevlab.opennutrilens.resources.hc_read_label
import com.mgdevlab.opennutrilens.resources.hc_section_automation
import com.mgdevlab.opennutrilens.resources.hc_section_data_types
import com.mgdevlab.opennutrilens.resources.hc_section_privacy
import com.mgdevlab.opennutrilens.resources.hc_status_connected
import com.mgdevlab.opennutrilens.resources.hc_status_not_installed
import com.mgdevlab.opennutrilens.resources.hc_status_not_supported
import com.mgdevlab.opennutrilens.resources.hc_status_off
import com.mgdevlab.opennutrilens.resources.hc_status_permissions_needed
import com.mgdevlab.opennutrilens.resources.hc_type_hydration
import com.mgdevlab.opennutrilens.resources.hc_type_nutrition
import com.mgdevlab.opennutrilens.resources.hc_type_weight
import com.mgdevlab.opennutrilens.resources.hc_write_label
import com.mgdevlab.opennutrilens.resources.settings_hc_title
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Koin-wired route entry point for the Health Connect settings sub-screen. */
@Composable
fun HealthConnectSettingsRouteScreen(
    onBack: () -> Unit,
    viewModel: HealthConnectSettingsViewModel = koinViewModel(),
    snackbarController: SnackbarController = koinInject(),
) {
    val state by viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberHealthConnectPermissionLauncher { granted ->
        viewModel.onIntent(HealthConnectSettingsIntent.OnPermissionsResult(granted))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onIntent(HealthConnectSettingsIntent.RefreshStatus)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HealthConnectSettingsEffect.LaunchPermissionRequest -> {
                    permissionLauncher.requestPermissions(effect.permissionStrings)
                }
                is HealthConnectSettingsEffect.ShowMessage -> {
                    snackbarController.showSnackbar(effect.toSnackbarEvent())
                }
            }
        }
    }

    HealthConnectSettingsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

/** Stateless Health Connect settings screen styled strictly with *Terracotta & Sage* tokens. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthConnectSettingsScreen(
    state: HealthConnectSettingsState,
    onIntent: (HealthConnectSettingsIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors

    val (statusLabel, statusBg, statusFg) = when {
        state.availability == HealthConnectAvailability.NOT_SUPPORTED -> Triple(
            stringResource(Res.string.hc_status_not_supported),
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.availability == HealthConnectAvailability.NOT_INSTALLED -> Triple(
            stringResource(Res.string.hc_status_not_installed),
            statusColors.errorContainer,
            statusColors.onErrorContainer,
        )
        !state.config.masterEnabled -> Triple(
            stringResource(Res.string.hc_status_off),
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.missingPermissions.isNotEmpty() -> Triple(
            stringResource(Res.string.hc_status_permissions_needed),
            statusColors.errorContainer,
            statusColors.onErrorContainer,
        )
        else -> Triple(
            stringResource(Res.string.hc_status_connected),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }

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
                        text = stringResource(Res.string.settings_hc_title),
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
            NutriHeroCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Text(
                                text = stringResource(Res.string.hc_master_toggle_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.hc_master_toggle_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.config.masterEnabled,
                            onCheckedChange = {
                                onIntent(HealthConnectSettingsIntent.ToggleMasterSync(it))
                            },
                            enabled = state.isAvailable,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = statusBg,
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                            )
                        }

                        val lastSyncText = state.lastSyncedEpochMs?.let { epochMs ->
                            stringResource(Res.string.hc_last_synced, formatSyncTimestamp(epochMs))
                        } ?: stringResource(Res.string.hc_never_synced)

                        Text(
                            text = lastSyncText,
                            style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    when (state.availability) {
                        HealthConnectAvailability.NOT_SUPPORTED -> {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(Res.string.hc_banner_not_supported),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(spacing.md),
                                )
                            }
                        }
                        HealthConnectAvailability.NOT_INSTALLED -> {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = statusColors.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(spacing.md),
                                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.hc_banner_not_installed),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColors.onErrorContainer,
                                    )
                                    NutriSecondaryButton(
                                        text = stringResource(Res.string.hc_action_install),
                                        onClick = {
                                            onIntent(HealthConnectSettingsIntent.OpenHealthConnectSettings)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                        HealthConnectAvailability.AVAILABLE -> {
                            if (state.config.masterEnabled && state.missingPermissions.isNotEmpty()) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = statusColors.errorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(spacing.md),
                                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.hc_banner_missing_permissions),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = statusColors.onErrorContainer,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        ) {
                                            NutriSecondaryButton(
                                                text = stringResource(Res.string.hc_action_grant_permissions),
                                                onClick = {
                                                    onIntent(HealthConnectSettingsIntent.RequestMissingPermissions)
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(
                                                onClick = {
                                                    onIntent(HealthConnectSettingsIntent.OpenHealthConnectSettings)
                                                },
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.hc_action_open_hc),
                                                    style = MaterialTheme.typography.labelLarge,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    state.lastError?.takeIf { state.isAvailable && state.config.masterEnabled }?.let { error ->
                        val errorText = when (error) {
                            HealthConnectSyncError.NOT_AVAILABLE ->
                                stringResource(Res.string.hc_error_not_available)
                            HealthConnectSyncError.PERMISSIONS_MISSING ->
                                stringResource(Res.string.hc_error_permissions_missing)
                            HealthConnectSyncError.READ_FAILED ->
                                stringResource(Res.string.hc_error_read_failed)
                            HealthConnectSyncError.WRITE_FAILED ->
                                stringResource(Res.string.hc_error_write_failed)
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = statusColors.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColors.onErrorContainer,
                                modifier = Modifier.padding(spacing.sm),
                            )
                        }
                    }

                    NutriPrimaryButton(
                        text = stringResource(Res.string.hc_action_sync_now),
                        onClick = { onIntent(HealthConnectSettingsIntent.SyncNow) },
                        isLoading = state.syncState == HealthConnectSyncState.SYNCING,
                        enabled = state.isAvailable &&
                            state.config.masterEnabled &&
                            state.hasAnyGrantedPermission,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Data Types
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.hc_section_data_types))
                NutriSectionCard(contentPadding = PaddingValues(spacing.lg)) {
                    val togglesEnabled = state.isAvailable && state.config.masterEnabled
                    DataTypeSyncRow(
                        icon = Icons.Rounded.Restaurant,
                        title = stringResource(Res.string.hc_type_nutrition),
                        readEnabled = state.config.nutritionRead,
                        writeEnabled = state.config.nutritionWrite,
                        readNeedsPermission = togglesEnabled &&
                            state.config.nutritionRead &&
                            !state.hasPermission(HealthConnectPermission.READ_NUTRITION),
                        writeNeedsPermission = togglesEnabled &&
                            state.config.nutritionWrite &&
                            !state.hasPermission(HealthConnectPermission.WRITE_NUTRITION),
                        controlsEnabled = togglesEnabled,
                        onReadChange = { onIntent(HealthConnectSettingsIntent.ToggleNutritionRead(it)) },
                        onWriteChange = { onIntent(HealthConnectSettingsIntent.ToggleNutritionWrite(it)) },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(vertical = spacing.md),
                    )
                    DataTypeSyncRow(
                        icon = Icons.Rounded.WaterDrop,
                        title = stringResource(Res.string.hc_type_hydration),
                        readEnabled = state.config.hydrationRead,
                        writeEnabled = state.config.hydrationWrite,
                        readNeedsPermission = togglesEnabled &&
                            state.config.hydrationRead &&
                            !state.hasPermission(HealthConnectPermission.READ_HYDRATION),
                        writeNeedsPermission = togglesEnabled &&
                            state.config.hydrationWrite &&
                            !state.hasPermission(HealthConnectPermission.WRITE_HYDRATION),
                        controlsEnabled = togglesEnabled,
                        onReadChange = { onIntent(HealthConnectSettingsIntent.ToggleHydrationRead(it)) },
                        onWriteChange = { onIntent(HealthConnectSettingsIntent.ToggleHydrationWrite(it)) },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(vertical = spacing.md),
                    )
                    DataTypeSyncRow(
                        icon = Icons.Rounded.MonitorWeight,
                        title = stringResource(Res.string.hc_type_weight),
                        readEnabled = state.config.weightRead,
                        writeEnabled = state.config.weightWrite,
                        readNeedsPermission = togglesEnabled &&
                            state.config.weightRead &&
                            !state.hasPermission(HealthConnectPermission.READ_WEIGHT),
                        writeNeedsPermission = togglesEnabled &&
                            state.config.weightWrite &&
                            !state.hasPermission(HealthConnectPermission.WRITE_WEIGHT),
                        controlsEnabled = togglesEnabled,
                        onReadChange = { onIntent(HealthConnectSettingsIntent.ToggleWeightRead(it)) },
                        onWriteChange = { onIntent(HealthConnectSettingsIntent.ToggleWeightWrite(it)) },
                    )
                }
            }

            // Weight Automation
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.hc_section_automation))
                NutriSectionCard(contentPadding = PaddingValues(spacing.lg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Text(
                                text = stringResource(Res.string.hc_auto_recalc_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.hc_auto_recalc_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.config.autoRecalcGoalsOnWeight,
                            onCheckedChange = {
                                onIntent(HealthConnectSettingsIntent.ToggleAutoRecalcGoals(it))
                            },
                            enabled = state.isAvailable &&
                                state.config.masterEnabled &&
                                state.config.weightRead,
                        )
                    }
                }
            }

            // System & Privacy Links
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.hc_section_privacy))
                NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsNavigationRow(
                        title = stringResource(Res.string.hc_manage_in_hc_title),
                        subtitle = stringResource(Res.string.hc_manage_in_hc_subtitle),
                        icon = Icons.Rounded.Settings,
                        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                        iconTint = MaterialTheme.colorScheme.secondary,
                        onClick = { onIntent(HealthConnectSettingsIntent.OpenHealthConnectSettings) },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = spacing.lg),
                    )
                    SettingsNavigationRow(
                        title = stringResource(Res.string.hc_privacy_info_title),
                        subtitle = stringResource(Res.string.hc_privacy_info_subtitle),
                        icon = Icons.Rounded.PrivacyTip,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { onIntent(HealthConnectSettingsIntent.ShowRationaleDialog) },
                    )
                }
            }
        }
    }

    val prompt = state.disableConfirmPrompt
    if (prompt != null) {
        DisableImportedDataDialog(
            prompt = prompt,
            onKeep = { onIntent(HealthConnectSettingsIntent.ConfirmDisableKeepData) },
            onDelete = { onIntent(HealthConnectSettingsIntent.ConfirmDisableDeleteData) },
            onDismiss = { onIntent(HealthConnectSettingsIntent.DismissDisableDialog) },
        )
    }

    if (state.showRationaleDialog) {
        HealthConnectRationaleDialog(
            onDismiss = { onIntent(HealthConnectSettingsIntent.DismissRationaleDialog) },
        )
    }
}

@Composable
private fun DataTypeSyncRow(
    icon: ImageVector,
    title: String,
    readEnabled: Boolean,
    writeEnabled: Boolean,
    readNeedsPermission: Boolean,
    writeNeedsPermission: Boolean,
    controlsEnabled: Boolean,
    onReadChange: (Boolean) -> Unit,
    onWriteChange: (Boolean) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.hc_read_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (readNeedsPermission) {
                    Text(
                        text = stringResource(Res.string.hc_permission_needed_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColors.onErrorContainer,
                    )
                }
            }
            Switch(
                checked = readEnabled,
                onCheckedChange = onReadChange,
                enabled = controlsEnabled,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.hc_write_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (writeNeedsPermission) {
                    Text(
                        text = stringResource(Res.string.hc_permission_needed_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColors.onErrorContainer,
                    )
                }
            }
            Switch(
                checked = writeEnabled,
                onCheckedChange = onWriteChange,
                enabled = controlsEnabled,
            )
        }
    }
}

@Composable
private fun DisableImportedDataDialog(
    prompt: DisableConfirmPrompt,
    onKeep: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (titleRes, bodyRes) = when (prompt.scope) {
        ExternalRecordRemovalScope.ALL_EXTERNAL ->
            Res.string.hc_disable_all_title to Res.string.hc_disable_all_body
        ExternalRecordRemovalScope.NUTRITION_ONLY ->
            Res.string.hc_disable_nutrition_title to Res.string.hc_disable_nutrition_body
        ExternalRecordRemovalScope.HYDRATION_ONLY ->
            Res.string.hc_disable_hydration_title to Res.string.hc_disable_hydration_body
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Text(
                text = stringResource(bodyRes, prompt.importedCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onKeep) {
                Text(
                    text = stringResource(Res.string.hc_action_keep_imported),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(OpenNutriLensTheme.spacing.xs)) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(Res.string.hc_action_cancel),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                TextButton(onClick = onDelete) {
                    Text(
                        text = stringResource(Res.string.hc_action_delete_imported),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
    )
}

private fun HealthConnectSettingsEffect.ShowMessage.toSnackbarEvent(): SnackbarEvent = when (message) {
    HealthConnectSettingsMessage.SYNC_COMPLETE -> SnackbarEvent(
        message = UiText.StringRes(Res.string.hc_msg_sync_complete),
        kind = SnackbarKind.SUCCESS,
    )
    HealthConnectSettingsMessage.PERMISSIONS_NOT_GRANTED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.hc_msg_permissions_not_granted),
        kind = SnackbarKind.ERROR,
    )
    HealthConnectSettingsMessage.IMPORTED_DATA_DELETED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.hc_msg_imported_deleted),
        kind = SnackbarKind.INFO,
    )
    HealthConnectSettingsMessage.SYNC_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.hc_msg_sync_failed),
        kind = SnackbarKind.ERROR,
    )
}

private fun formatSyncTimestamp(epochMs: Long): String {
    val ldt = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val month = ldt.monthNumber.toString().padStart(2, '0')
    val day = ldt.dayOfMonth.toString().padStart(2, '0')
    val hour = ldt.hour.toString().padStart(2, '0')
    val minute = ldt.minute.toString().padStart(2, '0')
    return "${ldt.year}-$month-$day $hour:$minute"
}
