package com.mgdevlab.opennutrilens.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.mgdevlab.opennutrilens.wear.R
import com.mgdevlab.opennutrilens.wear.data.logic.WatchDisplayState
import com.mgdevlab.opennutrilens.wear.data.logic.WatchSyncError
import com.mgdevlab.opennutrilens.wear.ui.theme.LocalWearPalette

@Composable
fun ContainerPickerDialog(
    display: WatchDisplayState,
    onSelectContainer: (String) -> Unit,
    onManualSync: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalWearPalette.current

    ScalingLazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Text(
                text = stringResource(R.string.water_picker_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onBackground,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        items(items = display.containers, key = { it.id }) { container ->
            val isSelected = container.id == display.selectedContainer.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) palette.waterAccent else palette.surface)
                    .clickable { onSelectContainer(container.id) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = container.name,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) palette.onWaterAccent else palette.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${container.amountMl} ml",
                    fontSize = 12.sp,
                    color = if (isSelected) palette.onWaterAccent else palette.onSurfaceMuted,
                )
            }
        }

        item {
            Button(
                onClick = onManualSync,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.surfaceHigh,
                    contentColor = palette.onBackground,
                ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sync),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.sync_now),
                        fontSize = 12.sp,
                    )
                }
            }
        }

        if (display.lastError != WatchSyncError.NONE) {
            item {
                val errText = when (display.lastError) {
                    WatchSyncError.PHONE_UNREACHABLE -> stringResource(R.string.sync_err_unreachable)
                    WatchSyncError.SYNC_TIMEOUT -> stringResource(R.string.sync_err_timeout)
                    WatchSyncError.SEND_FAILED -> stringResource(R.string.sync_err_failed)
                    WatchSyncError.NONE -> ""
                }
                Text(
                    text = errText,
                    fontSize = 11.sp,
                    color = palette.onErrorContainer,
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable { onDismiss() }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.close_cd),
                    fontSize = 12.sp,
                    color = palette.onSurfaceMuted,
                )
            }
        }
    }
}
