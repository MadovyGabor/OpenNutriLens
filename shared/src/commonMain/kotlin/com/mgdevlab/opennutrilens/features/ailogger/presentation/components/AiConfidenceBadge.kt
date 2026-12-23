package com.mgdevlab.opennutrilens.features.ailogger.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_confidence_high
import com.mgdevlab.opennutrilens.resources.ai_logger_confidence_low
import com.mgdevlab.opennutrilens.resources.ai_logger_confidence_medium
import org.jetbrains.compose.resources.stringResource

/**
 * Color-independent confidence pill combining a semantic icon and localized label.
 */
@Composable
fun AiConfidenceBadge(
    confidence: AiConfidence,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors

    val (container, content, icon, label) = when (confidence) {
        AiConfidence.HIGH -> ConfidenceStyle(
            container = statusColors.successContainer,
            content = statusColors.onSuccessContainer,
            icon = Icons.Rounded.CheckCircle,
            label = stringResource(Res.string.ai_logger_confidence_high),
        )
        AiConfidence.MEDIUM -> ConfidenceStyle(
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            icon = Icons.Rounded.Info,
            label = stringResource(Res.string.ai_logger_confidence_medium),
        )
        AiConfidence.LOW -> ConfidenceStyle(
            container = statusColors.errorContainer,
            content = statusColors.onErrorContainer,
            icon = Icons.Rounded.WarningAmber,
            label = stringResource(Res.string.ai_logger_confidence_low),
        )
    }

    Surface(
        shape = CircleShape,
        color = container,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                maxLines = 1,
            )
        }
    }
}

private data class ConfidenceStyle(
    val container: androidx.compose.ui.graphics.Color,
    val content: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
)
