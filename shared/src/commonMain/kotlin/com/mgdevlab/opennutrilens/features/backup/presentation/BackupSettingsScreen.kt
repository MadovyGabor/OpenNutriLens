package com.mgdevlab.opennutrilens.features.backup.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupKeyMode
import com.mgdevlab.opennutrilens.core.platform.createPlainTextClipEntry
import com.mgdevlab.opennutrilens.core.platform.rememberBackupDocumentLauncher
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportError
import com.mgdevlab.opennutrilens.features.backup.domain.PasswordValidationError
import com.mgdevlab.opennutrilens.features.backup.presentation.components.BackupDecryptDialog
import com.mgdevlab.opennutrilens.features.backup.presentation.components.BackupImportPreviewSheet
import com.mgdevlab.opennutrilens.features.backup.presentation.components.BackupImportResultDialog
import com.mgdevlab.opennutrilens.features.backup.presentation.components.BackupOverwriteConfirmDialog
import com.mgdevlab.opennutrilens.features.backup.presentation.components.KeyExportWarningDialog
import com.mgdevlab.opennutrilens.features.backup.presentation.components.RegenerateKeyConfirmDialog
import com.mgdevlab.opennutrilens.features.backup.presentation.components.formatBackupDateTime
import com.mgdevlab.opennutrilens.features.backup.presentation.components.localizedBackupAutoError
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsNavigationRow
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsOptionPickerSheet
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsPickerLeading
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsPickerOption
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsSegmentedSelector
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsStatusPill
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.backup_android_auto_subtitle
import com.mgdevlab.opennutrilens.resources.backup_android_auto_title
import com.mgdevlab.opennutrilens.resources.backup_auto_change_folder
import com.mgdevlab.opennutrilens.resources.backup_auto_choose_folder
import com.mgdevlab.opennutrilens.resources.backup_auto_error_banner_title
import com.mgdevlab.opennutrilens.resources.backup_auto_error_folder_missing
import com.mgdevlab.opennutrilens.resources.backup_auto_error_folder_not_selected
import com.mgdevlab.opennutrilens.resources.backup_auto_error_io
import com.mgdevlab.opennutrilens.resources.backup_auto_error_key_missing
import com.mgdevlab.opennutrilens.resources.backup_auto_error_permission_revoked
import com.mgdevlab.opennutrilens.resources.backup_auto_error_unknown
import com.mgdevlab.opennutrilens.resources.backup_auto_folder_selected_msg
import com.mgdevlab.opennutrilens.resources.backup_auto_folder_title
import com.mgdevlab.opennutrilens.resources.backup_auto_freq_daily
import com.mgdevlab.opennutrilens.resources.backup_auto_freq_off
import com.mgdevlab.opennutrilens.resources.backup_auto_freq_weekly
import com.mgdevlab.opennutrilens.resources.backup_auto_last_run
import com.mgdevlab.opennutrilens.resources.backup_auto_never_run
import com.mgdevlab.opennutrilens.resources.backup_auto_retention_note
import com.mgdevlab.opennutrilens.resources.backup_auto_retry
import com.mgdevlab.opennutrilens.resources.backup_auto_run_now
import com.mgdevlab.opennutrilens.resources.backup_auto_section_title
import com.mgdevlab.opennutrilens.resources.backup_auto_success_msg
import com.mgdevlab.opennutrilens.resources.backup_csv_export_cta
import com.mgdevlab.opennutrilens.resources.backup_csv_export_success
import com.mgdevlab.opennutrilens.resources.backup_custom_password_blank_error
import com.mgdevlab.opennutrilens.resources.backup_custom_password_label
import com.mgdevlab.opennutrilens.resources.backup_custom_password_min_length_error
import com.mgdevlab.opennutrilens.resources.backup_custom_password_save
import com.mgdevlab.opennutrilens.resources.backup_encryption_loss_warning
import com.mgdevlab.opennutrilens.resources.backup_encryption_section_title
import com.mgdevlab.opennutrilens.resources.backup_encryption_switch_subtitle
import com.mgdevlab.opennutrilens.resources.backup_encryption_switch_title
import com.mgdevlab.opennutrilens.resources.backup_export_cta
import com.mgdevlab.opennutrilens.resources.backup_export_failed
import com.mgdevlab.opennutrilens.resources.backup_export_success
import com.mgdevlab.opennutrilens.resources.backup_format_encrypted
import com.mgdevlab.opennutrilens.resources.backup_format_plain
import com.mgdevlab.opennutrilens.resources.backup_hide_password_cd
import com.mgdevlab.opennutrilens.resources.backup_import_cta
import com.mgdevlab.opennutrilens.resources.backup_import_error_corrupted
import com.mgdevlab.opennutrilens.resources.backup_import_error_invalid_format
import com.mgdevlab.opennutrilens.resources.backup_import_error_missing_entry
import com.mgdevlab.opennutrilens.resources.backup_import_error_read_failed
import com.mgdevlab.opennutrilens.resources.backup_import_error_too_large
import com.mgdevlab.opennutrilens.resources.backup_import_error_unsupported_platform
import com.mgdevlab.opennutrilens.resources.backup_import_error_unsupported_version
import com.mgdevlab.opennutrilens.resources.backup_import_error_wrong_password
import com.mgdevlab.opennutrilens.resources.backup_key_copied_msg
import com.mgdevlab.opennutrilens.resources.backup_key_copy
import com.mgdevlab.opennutrilens.resources.backup_key_missing_error
import com.mgdevlab.opennutrilens.resources.backup_key_mode_custom
import com.mgdevlab.opennutrilens.resources.backup_key_mode_generated
import com.mgdevlab.opennutrilens.resources.backup_key_regenerate
import com.mgdevlab.opennutrilens.resources.backup_key_regenerated_msg
import com.mgdevlab.opennutrilens.resources.backup_key_save_txt
import com.mgdevlab.opennutrilens.resources.backup_key_saved_txt_msg
import com.mgdevlab.opennutrilens.resources.backup_last_manual
import com.mgdevlab.opennutrilens.resources.backup_last_manual_never
import com.mgdevlab.opennutrilens.resources.backup_manual_section_title
import com.mgdevlab.opennutrilens.resources.backup_password_not_saved_auto_warning
import com.mgdevlab.opennutrilens.resources.backup_password_saved_msg
import com.mgdevlab.opennutrilens.resources.backup_remember_password_subtitle
import com.mgdevlab.opennutrilens.resources.backup_remember_password_title
import com.mgdevlab.opennutrilens.resources.backup_reminder_interval_days
import com.mgdevlab.opennutrilens.resources.backup_reminder_interval_off
import com.mgdevlab.opennutrilens.resources.backup_reminder_interval_title
import com.mgdevlab.opennutrilens.resources.backup_reminder_paused_note
import com.mgdevlab.opennutrilens.resources.backup_reminder_section_title
import com.mgdevlab.opennutrilens.resources.backup_screen_title
import com.mgdevlab.opennutrilens.resources.backup_share_failed
import com.mgdevlab.opennutrilens.resources.backup_share_last_export
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.backup_show_password_cd
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BackupSettingsRouteScreen(
    onBack: () -> Unit,
    viewModel: BackupSettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboard.current

    val launcher = rememberBackupDocumentLauncher(
        onCreateDocumentResult = { uri -> viewModel.onIntent(BackupSettingsIntent.CreateDocumentResult(uri)) },
        onOpenDocumentResult = { uri -> viewModel.onIntent(BackupSettingsIntent.OpenDocumentResult(uri)) },
        onFolderSelected = { uri, displayName ->
            viewModel.onIntent(BackupSettingsIntent.AutoBackupFolderSelected(uri, displayName))
        },
    )

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is BackupSettingsEffect.LaunchCreateDocument -> {
                    launcher.launchCreateDocument(effect.fileName, effect.mimeType)
                }
                BackupSettingsEffect.LaunchOpenDocument -> {
                    launcher.launchOpenDocument()
                }
                BackupSettingsEffect.LaunchSelectFolder -> {
                    launcher.launchSelectFolder()
                }
                is BackupSettingsEffect.ShareArtifact -> {
                    val shared = launcher.shareBytes(
                        fileName = effect.artifact.fileName,
                        mimeType = effect.artifact.mimeType,
                        bytes = effect.artifact.bytes,
                    )
                    if (!shared) {
                        snackbarHostState.showSnackbar(getString(Res.string.backup_share_failed))
                    }
                }
                is BackupSettingsEffect.CopyToClipboard -> {
                    val entry = createPlainTextClipEntry("recovery_key", effect.text)
                    if (entry != null) {
                        runCatching { clipboard.setClipEntry(entry) }
                    }
                }
                BackupSettingsEffect.RequestNotificationPermission -> {
                    launcher.requestNotificationPermissionIfNeeded()
                }
                is BackupSettingsEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(resolveFeedbackMessage(effect.message))
                }
                is BackupSettingsEffect.ShowImportError -> {
                    snackbarHostState.showSnackbar(resolveImportError(effect.error))
                }
                is BackupSettingsEffect.ShowAutoBackupError -> {
                    val message = when (effect.error) {
                        com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError.FOLDER_NOT_SELECTED ->
                            getString(Res.string.backup_auto_error_folder_not_selected)
                        com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError.FOLDER_PERMISSION_REVOKED ->
                            getString(Res.string.backup_auto_error_permission_revoked)
                        com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError.FOLDER_NOT_FOUND ->
                            getString(Res.string.backup_auto_error_folder_missing)
                        com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError.ENCRYPTION_KEY_MISSING ->
                            getString(Res.string.backup_auto_error_key_missing)
                        com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError.STORAGE_OR_IO_ERROR ->
                            getString(Res.string.backup_auto_error_io)
                        com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError.UNKNOWN ->
                            getString(Res.string.backup_auto_error_unknown)
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    BackupSettingsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSettingsScreen(
    state: BackupSettingsState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onIntent: (BackupSettingsIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors
    val motion = OpenNutriLensTheme.motion

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.backup_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.back_label),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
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
            // 1. Top Auto-Backup Error Banner
            if (state.lastAutoBackupError != null) {
                NutriSectionCard(
                    containerColor = statusColors.errorContainer,
                    borderColor = statusColors.errorAccent.copy(alpha = 0.35f),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = statusColors.onErrorContainer,
                                modifier = Modifier.size(spacing.xl),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                Text(
                                    text = stringResource(Res.string.backup_auto_error_banner_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = statusColors.onErrorContainer,
                                )
                                Text(
                                    text = localizedBackupAutoError(state.lastAutoBackupError),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColors.onErrorContainer.copy(alpha = 0.92f),
                                )
                                state.lastAutoBackupErrorEpochMs?.let { ts ->
                                    Text(
                                        text = formatBackupDateTime(ts),
                                        style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                                        color = statusColors.onErrorContainer.copy(alpha = 0.78f),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NutriSecondaryButton(
                                text = stringResource(Res.string.backup_auto_retry),
                                onClick = { onIntent(BackupSettingsIntent.RunAutoBackupNowClicked) },
                                enabled = !state.isAutoBackupRunning,
                                modifier = Modifier.weight(1f),
                            )
                            NutriTextAction(
                                text = stringResource(Res.string.backup_auto_change_folder),
                                onClick = { onIntent(BackupSettingsIntent.SelectAutoBackupFolderClicked) },
                                contentColor = statusColors.onErrorContainer,
                            )
                        }
                    }
                }
            }

            // 2. Manual Backup & Restore
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.backup_manual_section_title))
                NutriHeroCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SettingsStatusPill(
                                text = stringResource(
                                    if (state.encryptionEnabled) {
                                        Res.string.backup_format_encrypted
                                    } else {
                                        Res.string.backup_format_plain
                                    },
                                ),
                                containerColor = if (state.encryptionEnabled) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (state.encryptionEnabled) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = if (state.lastManualBackupEpochMs != null) {
                                    stringResource(
                                        Res.string.backup_last_manual,
                                        formatBackupDateTime(state.lastManualBackupEpochMs),
                                    )
                                } else {
                                    stringResource(Res.string.backup_last_manual_never)
                                },
                                style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        NutriPrimaryButton(
                            text = stringResource(Res.string.backup_export_cta),
                            onClick = { onIntent(BackupSettingsIntent.ExportBackupClicked) },
                            enabled = !state.isBusy,
                            isLoading = state.isBusy,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            NutriSecondaryButton(
                                text = stringResource(Res.string.backup_import_cta),
                                onClick = { onIntent(BackupSettingsIntent.ImportBackupClicked) },
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                            NutriSecondaryButton(
                                text = stringResource(Res.string.backup_csv_export_cta),
                                onClick = { onIntent(BackupSettingsIntent.ExportCsvClicked) },
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }

                        if (state.lastExportArtifact != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(spacing.lg),
                                )
                                NutriTextAction(
                                    text = stringResource(Res.string.backup_share_last_export),
                                    onClick = { onIntent(BackupSettingsIntent.ShareLastExportClicked) },
                                    contentColor = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Encryption & Recovery Key
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.backup_encryption_section_title))
                NutriSectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = spacing.touchTargetMin),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                Text(
                                    text = stringResource(Res.string.backup_encryption_switch_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(Res.string.backup_encryption_switch_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.encryptionEnabled,
                                onCheckedChange = { onIntent(BackupSettingsIntent.EncryptionToggled(it)) },
                            )
                        }

                        AnimatedVisibility(
                            visible = state.encryptionEnabled,
                            enter = if (motion.reducedMotion) {
                                fadeIn(motion.shortTween())
                            } else {
                                expandVertically(motion.mediumTween()) + fadeIn(motion.shortTween())
                            },
                            exit = if (motion.reducedMotion) {
                                fadeOut(motion.shortTween())
                            } else {
                                shrinkVertically(motion.mediumTween()) + fadeOut(motion.exitTween())
                            },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                                SettingsSegmentedSelector(
                                    options = listOf(
                                        BackupKeyMode.GENERATED to stringResource(Res.string.backup_key_mode_generated),
                                        BackupKeyMode.CUSTOM to stringResource(Res.string.backup_key_mode_custom),
                                    ),
                                    selectedOption = state.keyMode,
                                    onSelect = { onIntent(BackupSettingsIntent.KeyModeSelected(it)) },
                                )

                                if (state.keyMode == BackupKeyMode.GENERATED) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = spacing.md, vertical = spacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = if (state.isKeyRevealed) {
                                                    state.savedKey.orEmpty()
                                                } else {
                                                    "••••-••••-••••-••••-••••"
                                                },
                                                style = MaterialTheme.typography.bodyMedium
                                                    .copy(fontFamily = FontFamily.Monospace)
                                                    .withTabularFigures(),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(
                                                onClick = { onIntent(BackupSettingsIntent.ToggleKeyVisibility) },
                                                modifier = Modifier.size(spacing.touchTargetMin),
                                            ) {
                                                Icon(
                                                    imageVector = if (state.isKeyRevealed) {
                                                        Icons.Rounded.VisibilityOff
                                                    } else {
                                                        Icons.Rounded.Visibility
                                                    },
                                                    contentDescription = stringResource(
                                                        if (state.isKeyRevealed) {
                                                            Res.string.backup_hide_password_cd
                                                        } else {
                                                            Res.string.backup_show_password_cd
                                                        },
                                                    ),
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                    ) {
                                        IconTextAction(
                                            icon = Icons.Rounded.ContentCopy,
                                            label = stringResource(Res.string.backup_key_copy),
                                            onClick = { onIntent(BackupSettingsIntent.CopyKeyClicked) },
                                        )
                                        IconTextAction(
                                            icon = Icons.Rounded.SaveAlt,
                                            label = stringResource(Res.string.backup_key_save_txt),
                                            onClick = { onIntent(BackupSettingsIntent.RequestSaveKeyTxt) },
                                        )
                                        IconTextAction(
                                            icon = Icons.Rounded.Refresh,
                                            label = stringResource(Res.string.backup_key_regenerate),
                                            onClick = { onIntent(BackupSettingsIntent.RequestRegenerateKey) },
                                        )
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = state.customPasswordInput,
                                        onValueChange = { onIntent(BackupSettingsIntent.CustomPasswordChanged(it)) },
                                        label = { Text(stringResource(Res.string.backup_custom_password_label)) },
                                        singleLine = true,
                                        isError = state.customPasswordError != null,
                                        supportingText = state.customPasswordError?.let { err ->
                                            {
                                                Text(
                                                    stringResource(
                                                        when (err) {
                                                            PasswordValidationError.BLANK ->
                                                                Res.string.backup_custom_password_blank_error
                                                            PasswordValidationError.MIN_LENGTH_8 ->
                                                                Res.string.backup_custom_password_min_length_error
                                                        },
                                                    ),
                                                )
                                            }
                                        },
                                        visualTransformation = if (state.isCustomPasswordVisible) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onIntent(BackupSettingsIntent.ToggleCustomPasswordVisibility)
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = if (state.isCustomPasswordVisible) {
                                                        Icons.Rounded.VisibilityOff
                                                    } else {
                                                        Icons.Rounded.Visibility
                                                    },
                                                    contentDescription = stringResource(
                                                        if (state.isCustomPasswordVisible) {
                                                            Res.string.backup_hide_password_cd
                                                        } else {
                                                            Res.string.backup_show_password_cd
                                                        },
                                                    ),
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = spacing.touchTargetMin),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(Res.string.backup_remember_password_title),
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text(
                                                text = stringResource(Res.string.backup_remember_password_subtitle),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Switch(
                                            checked = state.rememberCustomPassword,
                                            onCheckedChange = {
                                                onIntent(BackupSettingsIntent.RememberCustomPasswordToggled(it))
                                            },
                                        )
                                    }

                                    NutriSecondaryButton(
                                        text = stringResource(Res.string.backup_custom_password_save),
                                        onClick = { onIntent(BackupSettingsIntent.SaveCustomPasswordClicked) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = statusColors.errorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.backup_encryption_loss_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColors.onErrorContainer,
                                        modifier = Modifier.padding(spacing.md),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Automatic Backup
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.backup_auto_section_title))
                NutriSectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        SettingsSegmentedSelector(
                            options = listOf(
                                AutoBackupFrequency.OFF to stringResource(Res.string.backup_auto_freq_off),
                                AutoBackupFrequency.DAILY to stringResource(Res.string.backup_auto_freq_daily),
                                AutoBackupFrequency.WEEKLY to stringResource(Res.string.backup_auto_freq_weekly),
                            ),
                            selectedOption = state.autoBackupFrequency,
                            onSelect = { onIntent(BackupSettingsIntent.AutoBackupFrequencySelected(it)) },
                        )

                        SettingsNavigationRow(
                            title = stringResource(Res.string.backup_auto_folder_title),
                            subtitle = state.autoBackupFolderDisplayName
                                ?: stringResource(Res.string.backup_auto_choose_folder),
                            icon = Icons.Rounded.FolderOpen,
                            onClick = { onIntent(BackupSettingsIntent.SelectAutoBackupFolderClicked) },
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            Text(
                                text = stringResource(Res.string.backup_auto_retention_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (state.lastAutoBackupEpochMs != null) {
                                    stringResource(
                                        Res.string.backup_auto_last_run,
                                        formatBackupDateTime(state.lastAutoBackupEpochMs),
                                    )
                                } else {
                                    stringResource(Res.string.backup_auto_never_run)
                                },
                                style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        NutriSecondaryButton(
                            text = stringResource(Res.string.backup_auto_run_now),
                            onClick = { onIntent(BackupSettingsIntent.RunAutoBackupNowClicked) },
                            enabled = state.autoBackupFolderUri != null && !state.isAutoBackupRunning,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 5. Backup Reminder
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.backup_reminder_section_title))
                NutriSectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        SettingsNavigationRow(
                            title = stringResource(Res.string.backup_reminder_interval_title),
                            subtitle = if (state.reminderIntervalDays <= 0) {
                                stringResource(Res.string.backup_reminder_interval_off)
                            } else {
                                stringResource(
                                    Res.string.backup_reminder_interval_days,
                                    state.reminderIntervalDays,
                                )
                            },
                            icon = Icons.Rounded.NotificationsNone,
                            onClick = { onIntent(BackupSettingsIntent.OpenReminderIntervalSheet) },
                        )
                        if (state.autoBackupFrequency != AutoBackupFrequency.OFF) {
                            Text(
                                text = stringResource(Res.string.backup_reminder_paused_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = spacing.lg),
                            )
                        }
                    }
                }
            }

            // 6. Android Auto Backup (read-only)
            NutriSectionCard {
                SettingsNavigationRow(
                    title = stringResource(Res.string.backup_android_auto_title),
                    subtitle = stringResource(Res.string.backup_android_auto_subtitle),
                    icon = Icons.Rounded.VerifiedUser,
                    showChevron = false,
                    onClick = null,
                )
            }

            Spacer(modifier = Modifier.height(spacing.xl))
        }
    }

    if (state.isKeyExportWarningOpen) {
        KeyExportWarningDialog(
            onConfirm = { onIntent(BackupSettingsIntent.ConfirmSaveKeyTxt) },
            onDismiss = { onIntent(BackupSettingsIntent.DismissKeyExportWarning) },
        )
    }

    if (state.isRegenerateKeyConfirmOpen) {
        RegenerateKeyConfirmDialog(
            onConfirm = { onIntent(BackupSettingsIntent.ConfirmRegenerateKey) },
            onDismiss = { onIntent(BackupSettingsIntent.DismissRegenerateKeyConfirm) },
        )
    }

    state.decryptDialog?.let { dialogState ->
        BackupDecryptDialog(
            state = dialogState,
            onPasswordChange = { onIntent(BackupSettingsIntent.DecryptPasswordChanged(it)) },
            onToggleVisibility = { onIntent(BackupSettingsIntent.ToggleDecryptPasswordVisibility) },
            onConfirm = { onIntent(BackupSettingsIntent.ConfirmDecryptUnlock) },
            onDismiss = { onIntent(BackupSettingsIntent.DismissDecryptDialog) },
        )
    }

    state.importPreview?.let { preview ->
        BackupImportPreviewSheet(
            preview = preview,
            selectedMode = state.selectedImportMode,
            restorePreferences = state.restorePreferencesOnImport,
            isBusy = state.isBusy,
            onSelectMode = { onIntent(BackupSettingsIntent.ImportModeSelected(it)) },
            onToggleRestorePreferences = { onIntent(BackupSettingsIntent.RestorePreferencesToggled(it)) },
            onConfirm = { onIntent(BackupSettingsIntent.ConfirmImportPreview) },
            onDismiss = { onIntent(BackupSettingsIntent.DismissImportPreview) },
        )
    }

    if (state.isOverwriteConfirmOpen && state.importPreview != null) {
        BackupOverwriteConfirmDialog(
            localCounts = state.importPreview.localCounts,
            onConfirm = { onIntent(BackupSettingsIntent.ConfirmOverwriteImport) },
            onDismiss = { onIntent(BackupSettingsIntent.DismissOverwriteConfirm) },
        )
    }

    state.importResult?.let { result ->
        BackupImportResultDialog(
            result = result,
            onDismiss = { onIntent(BackupSettingsIntent.DismissImportResult) },
        )
    }

    if (state.isReminderSheetOpen) {
        val options = listOf(0, 14, 30, 60, 90).map { days ->
            SettingsPickerOption(
                value = days,
                title = if (days == 0) {
                    stringResource(Res.string.backup_reminder_interval_off)
                } else {
                    stringResource(Res.string.backup_reminder_interval_days, days)
                },
                leading = SettingsPickerLeading.TagLeading(if (days == 0) "OFF" else "${days}d"),
            )
        }
        SettingsOptionPickerSheet(
            title = stringResource(Res.string.backup_reminder_interval_title),
            options = options,
            selectedOption = state.reminderIntervalDays,
            onSelect = { onIntent(BackupSettingsIntent.ReminderIntervalSelected(it)) },
            onDismiss = { onIntent(BackupSettingsIntent.DismissReminderIntervalSheet) },
        )
    }
}

@Composable
private fun IconTextAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.defaultMinSize(minHeight = spacing.touchTargetMin),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(spacing.lg),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private suspend fun resolveFeedbackMessage(message: BackupFeedbackMessage): String = when (message) {
    BackupFeedbackMessage.EXPORT_SUCCESS -> getString(Res.string.backup_export_success)
    BackupFeedbackMessage.CSV_EXPORT_SUCCESS -> getString(Res.string.backup_csv_export_success)
    BackupFeedbackMessage.KEY_SAVED_TXT -> getString(Res.string.backup_key_saved_txt_msg)
    BackupFeedbackMessage.KEY_COPIED -> getString(Res.string.backup_key_copied_msg)
    BackupFeedbackMessage.KEY_REGENERATED -> getString(Res.string.backup_key_regenerated_msg)
    BackupFeedbackMessage.PASSWORD_SAVED -> getString(Res.string.backup_password_saved_msg)
    BackupFeedbackMessage.PASSWORD_NOT_SAVED_AUTO_WARNING ->
        getString(Res.string.backup_password_not_saved_auto_warning)
    BackupFeedbackMessage.EXPORT_FAILED -> getString(Res.string.backup_export_failed)
    BackupFeedbackMessage.AUTO_BACKUP_SUCCESS -> getString(Res.string.backup_auto_success_msg)
    BackupFeedbackMessage.AUTO_BACKUP_FOLDER_SELECTED ->
        getString(Res.string.backup_auto_folder_selected_msg)
    BackupFeedbackMessage.SHARE_FAILED -> getString(Res.string.backup_share_failed)
    BackupFeedbackMessage.MISSING_KEY_FOR_EXPORT -> getString(Res.string.backup_key_missing_error)
}

private suspend fun resolveImportError(error: BackupImportError): String = when (error) {
    BackupImportError.InvalidFormat -> getString(Res.string.backup_import_error_invalid_format)
    is BackupImportError.UnsupportedSchemaVersion ->
        getString(Res.string.backup_import_error_unsupported_version, error.foundVersion)
    BackupImportError.FileTooLarge -> getString(Res.string.backup_import_error_too_large)
    BackupImportError.ReadFailed -> getString(Res.string.backup_import_error_read_failed)
    BackupImportError.WrongPassword -> getString(Res.string.backup_import_error_wrong_password)
    BackupImportError.CorruptedArchive -> getString(Res.string.backup_import_error_corrupted)
    BackupImportError.MissingBackupEntry -> getString(Res.string.backup_import_error_missing_entry)
    BackupImportError.UnsupportedPlatform -> getString(Res.string.backup_import_error_unsupported_platform)
}
