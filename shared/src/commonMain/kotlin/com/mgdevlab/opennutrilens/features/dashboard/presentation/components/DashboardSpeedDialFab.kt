package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_fab_close
import com.mgdevlab.opennutrilens.resources.dashboard_fab_open
import com.mgdevlab.opennutrilens.resources.dashboard_logger_ai
import com.mgdevlab.opennutrilens.resources.dashboard_logger_api_key_required_hint
import com.mgdevlab.opennutrilens.resources.dashboard_logger_barcode
import com.mgdevlab.opennutrilens.resources.dashboard_logger_manual
import com.mgdevlab.opennutrilens.resources.dashboard_logger_search
import com.mgdevlab.opennutrilens.resources.dashboard_logger_templates
import org.jetbrains.compose.resources.stringResource

/**
 * Rotating `+` -> `×` speed-dial FAB that fans out 5 labeled logging pills ordered from least-used
 * at the top to most-used closest to the thumb/FAB at the bottom:
 * Manual -> Templates -> Barcode -> Search -> AI Photo & Voice.
 */
@Composable
fun DashboardSpeedDialFab(
    isOpen: Boolean,
    hasGeminiApiKey: Boolean,
    onToggle: () -> Unit,
    onSelectMode: (LoggerEntryMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val iconRotation by animateFloatAsState(
        targetValue = if (isOpen) 45f else 0f,
        label = "speedDialFabRotation",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 3 }),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SpeedDialActionPill(
                    label = stringResource(Res.string.dashboard_logger_manual),
                    icon = Icons.Rounded.Edit,
                    emphasized = false,
                    onClick = { onSelectMode(LoggerEntryMode.MANUAL) },
                )
                SpeedDialActionPill(
                    label = stringResource(Res.string.dashboard_logger_templates),
                    icon = Icons.Rounded.Bookmarks,
                    emphasized = false,
                    onClick = { onSelectMode(LoggerEntryMode.TEMPLATES) },
                )
                SpeedDialActionPill(
                    label = stringResource(Res.string.dashboard_logger_barcode),
                    icon = Icons.Rounded.QrCodeScanner,
                    emphasized = false,
                    onClick = { onSelectMode(LoggerEntryMode.BARCODE) },
                )
                SpeedDialActionPill(
                    label = stringResource(Res.string.dashboard_logger_search),
                    icon = Icons.Rounded.Search,
                    emphasized = !hasGeminiApiKey,
                    onClick = { onSelectMode(LoggerEntryMode.SEARCH) },
                )
                SpeedDialActionPill(
                    label = stringResource(Res.string.dashboard_logger_ai),
                    icon = if (hasGeminiApiKey) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                    emphasized = hasGeminiApiKey,
                    muted = !hasGeminiApiKey,
                    subtitle = if (!hasGeminiApiKey) {
                        stringResource(Res.string.dashboard_logger_api_key_required_hint)
                    } else {
                        null
                    },
                    onClick = { onSelectMode(LoggerEntryMode.AI_PHOTO_VOICE) },
                )
            }
        }

        FloatingActionButton(
            onClick = onToggle,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(
                    if (isOpen) Res.string.dashboard_fab_close else Res.string.dashboard_fab_open,
                ),
                modifier = Modifier
                    .size(28.dp)
                    .rotate(iconRotation),
            )
        }
    }
}

@Composable
private fun SpeedDialActionPill(
    label: String,
    icon: ImageVector,
    emphasized: Boolean,
    muted: Boolean = false,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = when {
            muted -> MaterialTheme.colorScheme.surfaceContainer
            emphasized -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                muted -> MaterialTheme.colorScheme.outlineVariant
                emphasized -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        shadowElevation = if (muted) 1.dp else 3.dp,
        modifier = Modifier
            .defaultMinSize(minHeight = spacing.touchTargetMin)
            .alpha(if (muted) 0.75f else 1f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    muted -> MaterialTheme.colorScheme.onSurfaceVariant
                    emphasized -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.secondary
                },
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        muted -> MaterialTheme.colorScheme.onSurfaceVariant
                        emphasized -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
