package com.mgdevlab.opennutrilens.features.backup.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSelectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportMode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportPreview
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportResult
import com.mgdevlab.opennutrilens.features.backup.domain.LocalDataCounts
import com.mgdevlab.opennutrilens.features.backup.presentation.DecryptDialogState
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsStatusPill
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.backup_decrypt_message
import com.mgdevlab.opennutrilens.resources.backup_decrypt_password_label
import com.mgdevlab.opennutrilens.resources.backup_decrypt_saved_key_failed
import com.mgdevlab.opennutrilens.resources.backup_decrypt_title
import com.mgdevlab.opennutrilens.resources.backup_decrypt_unlock
import com.mgdevlab.opennutrilens.resources.backup_decrypt_wrong_password
import com.mgdevlab.opennutrilens.resources.backup_format_encrypted
import com.mgdevlab.opennutrilens.resources.backup_format_plain
import com.mgdevlab.opennutrilens.resources.backup_hide_password_cd
import com.mgdevlab.opennutrilens.resources.backup_import_count_barcodes
import com.mgdevlab.opennutrilens.resources.backup_import_count_goals
import com.mgdevlab.opennutrilens.resources.backup_import_count_meals
import com.mgdevlab.opennutrilens.resources.backup_import_count_meals_external
import com.mgdevlab.opennutrilens.resources.backup_import_count_profile
import com.mgdevlab.opennutrilens.resources.backup_import_count_templates
import com.mgdevlab.opennutrilens.resources.backup_import_count_water
import com.mgdevlab.opennutrilens.resources.backup_import_mode_merge_desc
import com.mgdevlab.opennutrilens.resources.backup_import_mode_merge_title
import com.mgdevlab.opennutrilens.resources.backup_import_mode_overwrite_desc
import com.mgdevlab.opennutrilens.resources.backup_import_mode_overwrite_title
import com.mgdevlab.opennutrilens.resources.backup_import_preview_continue
import com.mgdevlab.opennutrilens.resources.backup_import_preview_merge_cta
import com.mgdevlab.opennutrilens.resources.backup_import_preview_meta
import com.mgdevlab.opennutrilens.resources.backup_import_preview_title
import com.mgdevlab.opennutrilens.resources.backup_import_restore_prefs_desc
import com.mgdevlab.opennutrilens.resources.backup_import_restore_prefs_title
import com.mgdevlab.opennutrilens.resources.backup_import_result_hc_wear_note
import com.mgdevlab.opennutrilens.resources.backup_import_result_ok
import com.mgdevlab.opennutrilens.resources.backup_import_result_summary
import com.mgdevlab.opennutrilens.resources.backup_import_result_title
import com.mgdevlab.opennutrilens.resources.backup_overwrite_confirm_cta
import com.mgdevlab.opennutrilens.resources.backup_overwrite_confirm_message
import com.mgdevlab.opennutrilens.resources.backup_overwrite_confirm_title
import com.mgdevlab.opennutrilens.resources.backup_show_password_cd
import com.mgdevlab.opennutrilens.resources.backup_yes
import com.mgdevlab.opennutrilens.resources.backup_no
import com.mgdevlab.opennutrilens.resources.date_picker_cancel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun BackupDecryptDialog(
    state: DecryptDialogState,
    onPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.backup_decrypt_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(OpenNutriLensTheme.spacing.sm)) {
                Text(
                    text = if (state.attemptedSavedKeyFailed) {
                        stringResource(Res.string.backup_decrypt_saved_key_failed)
                    } else {
                        stringResource(Res.string.backup_decrypt_message)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = state.passwordInput,
                    onValueChange = onPasswordChange,
                    label = { Text(stringResource(Res.string.backup_decrypt_password_label)) },
                    singleLine = true,
                    isError = state.wrongPasswordError,
                    supportingText = if (state.wrongPasswordError) {
                        { Text(stringResource(Res.string.backup_decrypt_wrong_password)) }
                    } else {
                        null
                    },
                    visualTransformation = if (state.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = onToggleVisibility) {
                            Icon(
                                imageVector = if (state.isPasswordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = stringResource(
                                    if (state.isPasswordVisible) {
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = state.passwordInput.isNotEmpty() && !state.isUnlocking,
            ) {
                Text(stringResource(Res.string.backup_decrypt_unlock))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.date_picker_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupImportPreviewSheet(
    preview: BackupImportPreview,
    selectedMode: BackupImportMode,
    restorePreferences: Boolean,
    isBusy: Boolean,
    onSelectMode: (BackupImportMode) -> Unit,
    onToggleRestorePreferences: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateLabel = formatBackupDateTime(preview.payload.exportedAtEpochMs)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.section, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.backup_import_preview_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SettingsStatusPill(
                    text = stringResource(
                        if (preview.isEncrypted) {
                            Res.string.backup_format_encrypted
                        } else {
                            Res.string.backup_format_plain
                        },
                    ),
                    containerColor = if (preview.isEncrypted) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (preview.isEncrypted) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Text(
                text = stringResource(
                    Res.string.backup_import_preview_meta,
                    dateLabel,
                    preview.payload.appVersion.ifBlank { "1.0" },
                ),
                style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            NutriSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    val mealsText = if (preview.externalMealsCount > 0) {
                        stringResource(
                            Res.string.backup_import_count_meals_external,
                            preview.mealsCount,
                            preview.externalMealsCount,
                        )
                    } else {
                        stringResource(Res.string.backup_import_count_meals, preview.mealsCount)
                    }
                    PreviewCountRow(mealsText)
                    PreviewCountRow(
                        stringResource(Res.string.backup_import_count_templates, preview.templatesCount),
                    )
                    PreviewCountRow(
                        stringResource(Res.string.backup_import_count_barcodes, preview.barcodesCount),
                    )
                    PreviewCountRow(
                        stringResource(Res.string.backup_import_count_water, preview.waterLogsCount),
                    )
                    PreviewCountRow(
                        stringResource(Res.string.backup_import_count_goals, preview.dailyGoalsCount),
                    )
                    PreviewCountRow(
                        stringResource(
                            Res.string.backup_import_count_profile,
                            stringResource(if (preview.hasProfile) Res.string.backup_yes else Res.string.backup_no),
                        ),
                    )
                }
            }

            NutriSelectionCard(
                title = stringResource(Res.string.backup_import_mode_merge_title),
                subtitle = stringResource(Res.string.backup_import_mode_merge_desc),
                selected = selectedMode == BackupImportMode.MERGE,
                onClick = { onSelectMode(BackupImportMode.MERGE) },
            )

            NutriSelectionCard(
                title = stringResource(Res.string.backup_import_mode_overwrite_title),
                subtitle = stringResource(Res.string.backup_import_mode_overwrite_desc),
                selected = selectedMode == BackupImportMode.FULL_OVERWRITE,
                onClick = { onSelectMode(BackupImportMode.FULL_OVERWRITE) },
            )

            if (selectedMode == BackupImportMode.MERGE && preview.payload.data.portablePreferences != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = spacing.touchTargetMin)
                        .padding(horizontal = spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Text(
                            text = stringResource(Res.string.backup_import_restore_prefs_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.backup_import_restore_prefs_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = restorePreferences,
                        onCheckedChange = onToggleRestorePreferences,
                    )
                }
            }

            NutriPrimaryButton(
                text = stringResource(
                    if (selectedMode == BackupImportMode.FULL_OVERWRITE) {
                        Res.string.backup_import_preview_continue
                    } else {
                        Res.string.backup_import_preview_merge_cta
                    },
                ),
                onClick = onConfirm,
                enabled = !isBusy,
                isLoading = isBusy,
                modifier = Modifier.fillMaxWidth(),
            )

            NutriTextAction(
                text = stringResource(Res.string.date_picker_cancel),
                onClick = onDismiss,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}

@Composable
private fun PreviewCountRow(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
fun BackupOverwriteConfirmDialog(
    localCounts: LocalDataCounts,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.backup_overwrite_confirm_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.error,
            )
        },
        text = {
            Text(
                text = stringResource(
                    Res.string.backup_overwrite_confirm_message,
                    localCounts.mealsCount.toInt(),
                    localCounts.templatesCount.toInt(),
                    localCounts.barcodesCount.toInt(),
                    localCounts.waterLogsCount.toInt(),
                    localCounts.dailyGoalsCount.toInt(),
                ),
                style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.backup_overwrite_confirm_cta),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.date_picker_cancel))
            }
        },
    )
}

@Composable
fun BackupImportResultDialog(
    result: BackupImportResult,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.backup_import_result_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(OpenNutriLensTheme.spacing.sm)) {
                Text(
                    text = stringResource(
                        Res.string.backup_import_result_summary,
                        result.mealsAdded,
                        result.mealsUpdated,
                        result.mealsSkipped,
                        result.templatesImported,
                        result.barcodesImported,
                        result.waterLogsImported,
                        result.goalsImported,
                    ),
                    style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                )
                if (result.hadHealthConnectOrWearPreferences) {
                    Text(
                        text = stringResource(Res.string.backup_import_result_hc_wear_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.backup_import_result_ok))
            }
        },
    )
}

internal fun formatBackupDateTime(epochMs: Long): String {
    if (epochMs <= 0L) return "—"
    val dt = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val y = dt.year.toString().padStart(4, '0')
    val m = (dt.month.ordinal + 1).toString().padStart(2, '0')
    val d = dt.day.toString().padStart(2, '0')
    val hh = dt.hour.toString().padStart(2, '0')
    val mm = dt.minute.toString().padStart(2, '0')
    return "$y-$m-$d $hh:$mm"
}
