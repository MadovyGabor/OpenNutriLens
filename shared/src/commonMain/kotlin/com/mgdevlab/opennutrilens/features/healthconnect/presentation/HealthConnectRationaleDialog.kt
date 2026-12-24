package com.mgdevlab.opennutrilens.features.healthconnect.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.hc_action_close
import com.mgdevlab.opennutrilens.resources.hc_rationale_hydration_body
import com.mgdevlab.opennutrilens.resources.hc_rationale_hydration_title
import com.mgdevlab.opennutrilens.resources.hc_rationale_intro
import com.mgdevlab.opennutrilens.resources.hc_rationale_nutrition_body
import com.mgdevlab.opennutrilens.resources.hc_rationale_nutrition_title
import com.mgdevlab.opennutrilens.resources.hc_rationale_privacy_note
import com.mgdevlab.opennutrilens.resources.hc_rationale_title
import com.mgdevlab.opennutrilens.resources.hc_rationale_weight_body
import com.mgdevlab.opennutrilens.resources.hc_rationale_weight_title
import org.jetbrains.compose.resources.stringResource

/**
 * Shared Health Connect permissions rationale dialog used for both Android system
 * rationale intents (`ACTION_SHOW_PERMISSIONS_RATIONALE` / `VIEW_PERMISSION_USAGE`)
 * and the in-app "Privacy & permissions info" row.
 */
@Composable
fun HealthConnectRationaleDialog(
    onDismiss: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(Res.string.hc_rationale_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Text(
                    text = stringResource(Res.string.hc_rationale_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                RationaleBullet(
                    icon = Icons.Rounded.Restaurant,
                    title = stringResource(Res.string.hc_rationale_nutrition_title),
                    body = stringResource(Res.string.hc_rationale_nutrition_body),
                )
                RationaleBullet(
                    icon = Icons.Rounded.WaterDrop,
                    title = stringResource(Res.string.hc_rationale_hydration_title),
                    body = stringResource(Res.string.hc_rationale_hydration_body),
                )
                RationaleBullet(
                    icon = Icons.Rounded.MonitorWeight,
                    title = stringResource(Res.string.hc_rationale_weight_title),
                    body = stringResource(Res.string.hc_rationale_weight_body),
                )

                Text(
                    text = stringResource(Res.string.hc_rationale_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.hc_action_close),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
    )
}

@Composable
private fun RationaleBullet(
    icon: ImageVector,
    title: String,
    body: String,
) {
    val spacing = OpenNutriLensTheme.spacing
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
