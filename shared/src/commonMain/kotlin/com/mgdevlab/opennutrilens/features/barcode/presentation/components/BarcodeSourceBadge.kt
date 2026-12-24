package com.mgdevlab.opennutrilens.features.barcode.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.barcode_source_ai_label
import com.mgdevlab.opennutrilens.resources.barcode_source_custom
import com.mgdevlab.opennutrilens.resources.barcode_source_off
import org.jetbrains.compose.resources.stringResource

/**
 * Compact source badge displayed for barcode products (`OFF`, `AI Label`, or `Custom`).
 */
@Composable
fun BarcodeSourceBadge(
    source: BarcodeSource,
    isUserOverride: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val scheme = MaterialTheme.colorScheme

    val (containerColor, contentColor, icon, label) = when {
        source == BarcodeSource.AI_LABEL -> BadgeVisuals(
            container = scheme.secondaryContainer,
            content = scheme.onSecondaryContainer,
            icon = Icons.Rounded.AutoAwesome,
            label = stringResource(Res.string.barcode_source_ai_label),
        )
        isUserOverride || source == BarcodeSource.MANUAL -> BadgeVisuals(
            container = scheme.primaryContainer.copy(alpha = 0.7f),
            content = scheme.onPrimaryContainer,
            icon = Icons.Rounded.Edit,
            label = stringResource(Res.string.barcode_source_custom),
        )
        else -> BadgeVisuals(
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurfaceVariant,
            icon = Icons.Rounded.Public,
            label = stringResource(Res.string.barcode_source_off),
        )
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

private data class BadgeVisuals(
    val container: androidx.compose.ui.graphics.Color,
    val content: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
)
