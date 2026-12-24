package com.mgdevlab.opennutrilens.features.backup.presentation.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.backup_key_export_warning_confirm
import com.mgdevlab.opennutrilens.resources.backup_key_export_warning_message
import com.mgdevlab.opennutrilens.resources.backup_key_export_warning_title
import com.mgdevlab.opennutrilens.resources.backup_key_regenerate_confirm
import com.mgdevlab.opennutrilens.resources.backup_key_regenerate_message
import com.mgdevlab.opennutrilens.resources.backup_key_regenerate_title
import com.mgdevlab.opennutrilens.resources.date_picker_cancel
import org.jetbrains.compose.resources.stringResource

@Composable
fun KeyExportWarningDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.backup_key_export_warning_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.backup_key_export_warning_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.backup_key_export_warning_confirm))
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
fun RegenerateKeyConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.backup_key_regenerate_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.backup_key_regenerate_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.backup_key_regenerate_confirm),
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
