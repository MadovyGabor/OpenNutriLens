package com.mgdevlab.opennutrilens.features.backup.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.backup_auto_error_folder_missing
import com.mgdevlab.opennutrilens.resources.backup_auto_error_folder_not_selected
import com.mgdevlab.opennutrilens.resources.backup_auto_error_io
import com.mgdevlab.opennutrilens.resources.backup_auto_error_key_missing
import com.mgdevlab.opennutrilens.resources.backup_auto_error_permission_revoked
import com.mgdevlab.opennutrilens.resources.backup_auto_error_unknown
import com.mgdevlab.opennutrilens.resources.backup_dashboard_error_dismiss_cd
import com.mgdevlab.opennutrilens.resources.backup_dashboard_error_fix
import com.mgdevlab.opennutrilens.resources.backup_dashboard_error_title
import com.mgdevlab.opennutrilens.resources.backup_reminder_action_disable
import com.mgdevlab.opennutrilens.resources.backup_reminder_action_later
import com.mgdevlab.opennutrilens.resources.backup_reminder_action_setup
import com.mgdevlab.opennutrilens.resources.backup_reminder_message
import com.mgdevlab.opennutrilens.resources.backup_reminder_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun localizedBackupAutoError(error: BackupAutoError): String = when (error) {
    BackupAutoError.FOLDER_NOT_SELECTED -> stringResource(Res.string.backup_auto_error_folder_not_selected)
    BackupAutoError.FOLDER_PERMISSION_REVOKED -> stringResource(Res.string.backup_auto_error_permission_revoked)
    BackupAutoError.FOLDER_NOT_FOUND -> stringResource(Res.string.backup_auto_error_folder_missing)
    BackupAutoError.ENCRYPTION_KEY_MISSING -> stringResource(Res.string.backup_auto_error_key_missing)
    BackupAutoError.STORAGE_OR_IO_ERROR -> stringResource(Res.string.backup_auto_error_io)
    BackupAutoError.UNKNOWN -> stringResource(Res.string.backup_auto_error_unknown)
}

@Composable
fun DashboardBackupErrorBanner(
    error: BackupAutoError,
    onFixClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors

    NutriSectionCard(
        modifier = modifier,
        containerColor = statusColors.errorContainer,
        borderColor = statusColors.errorAccent.copy(alpha = 0.35f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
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
                    text = stringResource(Res.string.backup_dashboard_error_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = statusColors.onErrorContainer,
                )
                Text(
                    text = localizedBackupAutoError(error),
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColors.onErrorContainer.copy(alpha = 0.9f),
                )
                NutriTextAction(
                    text = stringResource(Res.string.backup_dashboard_error_fix),
                    onClick = onFixClick,
                    contentColor = statusColors.onErrorContainer,
                )
            }
            IconButton(
                onClick = onDismissClick,
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.backup_dashboard_error_dismiss_cd),
                    tint = statusColors.onErrorContainer,
                )
            }
        }
    }
}

@Composable
fun DashboardBackupReminderCard(
    onSetupClick: () -> Unit,
    onLaterClick: () -> Unit,
    onDisableClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    NutriSectionCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(spacing.xl),
                )
                Text(
                    text = stringResource(Res.string.backup_reminder_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(Res.string.backup_reminder_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                NutriTextAction(
                    text = stringResource(Res.string.backup_reminder_action_setup),
                    onClick = onSetupClick,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
                NutriTextAction(
                    text = stringResource(Res.string.backup_reminder_action_later),
                    onClick = onLaterClick,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NutriTextAction(
                    text = stringResource(Res.string.backup_reminder_action_disable),
                    onClick = onDisableClick,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
