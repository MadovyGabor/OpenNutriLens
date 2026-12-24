package com.mgdevlab.opennutrilens.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.mgdevlab.opennutrilens.wear.R
import com.mgdevlab.opennutrilens.wear.data.logic.WatchDisplayState
import com.mgdevlab.opennutrilens.wear.data.logic.WatchSyncDotStatus
import com.mgdevlab.opennutrilens.wear.ui.theme.LocalWearPalette

@Composable
fun MacrosGlancePage(
    display: WatchDisplayState,
    onManualSync: () -> Unit,
) {
    val palette = LocalWearPalette.current
    val dotColor = when (display.syncDotStatus) {
        WatchSyncDotStatus.SYNCED -> palette.syncedDot
        WatchSyncDotStatus.SYNCING -> palette.syncingDot
        WatchSyncDotStatus.OUT_OF_DATE -> palette.outOfDateDot
    }

    ScalingLazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Hero Calories card mirroring the phone Dashboard
        item(key = "kcal_hero") {
            val diff = display.kcalGoal - display.kcalConsumed
            val progress = (display.kcalConsumed.toFloat() / display.kcalGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val deltaLabel = if (diff >= 0) {
                stringResource(R.string.macro_left_fmt, diff)
            } else {
                stringResource(R.string.macro_over_fmt, -diff)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.macro_kcal),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.kcalAccent,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${display.kcalConsumed}",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onBackground,
                        lineHeight = 32.sp,
                    )
                    Text(
                        text = "/ ${display.kcalGoal}",
                        fontSize = 13.sp,
                        color = palette.onSurfaceMuted,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                ThickProgressBar(
                    progress = progress,
                    accent = palette.kcalAccent,
                    track = palette.surfaceHigh,
                    height = 11.dp,
                )
                Text(
                    text = deltaLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceMuted,
                )
            }
        }

        // Bold, high-contrast Macro Cards with exact OpenNutriLens colors & thicker bars
        item(key = "protein") {
            MacroCardRow(
                label = stringResource(R.string.macro_protein),
                consumed = display.proteinG,
                goal = display.proteinGoalG,
                unit = "g",
                accent = palette.proteinAccent,
                surface = palette.surface,
                track = palette.surfaceHigh,
                textColor = palette.onBackground,
                mutedColor = palette.onSurfaceMuted,
            )
        }

        item(key = "carbs") {
            MacroCardRow(
                label = stringResource(R.string.macro_carbs),
                consumed = display.carbsG,
                goal = display.carbsGoalG,
                unit = "g",
                accent = palette.carbsAccent,
                surface = palette.surface,
                track = palette.surfaceHigh,
                textColor = palette.onBackground,
                mutedColor = palette.onSurfaceMuted,
            )
        }

        item(key = "fat") {
            MacroCardRow(
                label = stringResource(R.string.macro_fat),
                consumed = display.fatG,
                goal = display.fatGoalG,
                unit = "g",
                accent = palette.fatAccent,
                surface = palette.surface,
                track = palette.surfaceHigh,
                textColor = palette.onBackground,
                mutedColor = palette.onSurfaceMuted,
            )
        }

        item(key = "sync_footer") {
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onManualSync,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.actionSurface,
                    contentColor = palette.onBackground,
                ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_sync),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.sync_now),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroCardRow(
    label: String,
    consumed: Int,
    goal: Int,
    unit: String,
    accent: Color,
    surface: Color,
    track: Color,
    textColor: Color,
    mutedColor: Color,
) {
    val diff = goal - consumed
    val progress = (consumed.toFloat() / goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val deltaLabel = if (diff >= 0) {
        stringResource(R.string.macro_left_fmt, diff)
    } else {
        stringResource(R.string.macro_over_fmt, -diff)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(surface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                )
            }
            Text(
                text = deltaLabel,
                fontSize = 12.sp,
                color = mutedColor,
            )
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "$consumed",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                lineHeight = 24.sp,
            )
            Text(
                text = "/ $goal $unit",
                fontSize = 13.sp,
                color = mutedColor,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }

        ThickProgressBar(
            progress = progress,
            accent = accent,
            track = track,
            height = 10.dp,
        )
    }
}

@Composable
private fun ThickProgressBar(
    progress: Float,
    accent: Color,
    track: Color,
    height: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(track),
    ) {
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceAtLeast(0.06f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(height / 2))
                    .background(accent),
            )
        }
    }
}
