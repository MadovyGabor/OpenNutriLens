package com.mgdevlab.opennutrilens.core.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind

/**
 * Custom [SnackbarVisuals] carrying [kind] for semantic styling in [AppSnackbar].
 */
class AppSnackbarVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
    val kind: SnackbarKind = SnackbarKind.INFO,
) : SnackbarVisuals

/**
 * Theme-styled global snackbar pairing *Terracotta & Sage* status colors with distinct leading
 * icons so state is never conveyed by color alone.
 */
@Composable
fun AppSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
) {
    val kind = (data.visuals as? AppSnackbarVisuals)?.kind ?: SnackbarKind.INFO
    val statusColors = OpenNutriLensTheme.statusColors

    val (containerColor, contentColor, accentColor, icon) = when (kind) {
        SnackbarKind.SUCCESS -> SnackbarStyle(
            containerColor = statusColors.successContainer,
            contentColor = statusColors.onSuccessContainer,
            accentColor = statusColors.successAccent,
            icon = Icons.Rounded.CheckCircle,
        )

        SnackbarKind.ERROR -> SnackbarStyle(
            containerColor = statusColors.errorContainer,
            contentColor = statusColors.onErrorContainer,
            accentColor = statusColors.errorAccent,
            icon = Icons.Rounded.Error,
        )

        SnackbarKind.INFO -> SnackbarStyle(
            containerColor = statusColors.infoContainer,
            contentColor = statusColors.onInfoContainer,
            accentColor = statusColors.infoAccent,
            icon = Icons.Rounded.Info,
        )
    }

    val spacing = OpenNutriLensTheme.spacing
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.lg, vertical = spacing.sm),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = kind.name,
                tint = accentColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            data.visuals.actionLabel?.let { actionLabel ->
                TextButton(onClick = { data.performAction() }) {
                    Text(
                        text = actionLabel,
                        color = accentColor,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

private data class SnackbarStyle(
    val containerColor: androidx.compose.ui.graphics.Color,
    val contentColor: androidx.compose.ui.graphics.Color,
    val accentColor: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)
