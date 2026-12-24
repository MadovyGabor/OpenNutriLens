package com.mgdevlab.opennutrilens.features.wear.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncState
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_wear_sync_cd
import com.mgdevlab.opennutrilens.resources.dashboard_wear_sync_out_of_date
import com.mgdevlab.opennutrilens.resources.dashboard_wear_sync_synced
import com.mgdevlab.opennutrilens.resources.dashboard_wear_sync_syncing
import org.jetbrains.compose.resources.stringResource

/**
 * Discreet semantic dot indicating Wear OS sync status using only design-system color tokens.
 */
@Composable
fun WearSyncStatusDot(
    syncState: WearSyncState,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
) {
    val statusColors = OpenNutriLensTheme.statusColors
    val dotColor = when (syncState) {
        WearSyncState.SYNCED -> statusColors.successAccent
        WearSyncState.SYNCING -> MaterialTheme.colorScheme.tertiary
        WearSyncState.OUT_OF_DATE -> statusColors.errorAccent
        WearSyncState.IDLE -> MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(dotColor),
    )
}

/**
 * Compact Dashboard header indicator combining a subtle watch icon with [WearSyncStatusDot].
 * Shown only for users with Wear OS sync enabled or previously connected.
 */
@Composable
fun WearDashboardSyncIndicator(
    syncState: WearSyncState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusDescription = when (syncState) {
        WearSyncState.SYNCED -> stringResource(Res.string.dashboard_wear_sync_synced)
        WearSyncState.SYNCING -> stringResource(Res.string.dashboard_wear_sync_syncing)
        WearSyncState.OUT_OF_DATE -> stringResource(Res.string.dashboard_wear_sync_out_of_date)
        WearSyncState.IDLE -> stringResource(Res.string.dashboard_wear_sync_cd)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = spacing.touchTargetMin, minHeight = spacing.touchTargetMin)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = statusDescription },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                WearSyncStatusDot(syncState = syncState, size = 8.dp)
            }
        }
    }
}
