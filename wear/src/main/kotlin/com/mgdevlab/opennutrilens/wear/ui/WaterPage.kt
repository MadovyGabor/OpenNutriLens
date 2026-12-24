package com.mgdevlab.opennutrilens.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.mgdevlab.opennutrilens.wear.R
import com.mgdevlab.opennutrilens.wear.data.logic.WatchDisplayState
import com.mgdevlab.opennutrilens.wear.data.logic.WatchSyncDotStatus
import com.mgdevlab.opennutrilens.wear.data.logic.WatchSyncError
import com.mgdevlab.opennutrilens.wear.ui.theme.LocalWearPalette
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun WaterPage(
    display: WatchDisplayState,
    onAddWater: () -> Unit,
    onSubtractWater: () -> Unit,
    onOpenPicker: () -> Unit,
    onManualSync: () -> Unit,
    onDismissError: () -> Unit,
    onScrollProgressChanged: (Float) -> Unit = {},
) {
    val palette = LocalWearPalette.current
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    val dotColor = when (display.syncDotStatus) {
        WatchSyncDotStatus.SYNCED -> palette.syncedDot
        WatchSyncDotStatus.SYNCING -> palette.syncingDot
        WatchSyncDotStatus.OUT_OF_DATE -> palette.outOfDateDot
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        val screenHeight = maxHeight
        val fadeDistancePx = with(density) { (screenHeight * 0.78f).toPx().coerceAtLeast(1f) }

        val computeScrollProgress: () -> Float = {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / fadeDistancePx).coerceIn(0f, 1f)
            }
        }

        // Notify AppScaffold TimeText smoothly on scroll without causing WaterPage recompositions
        LaunchedEffect(listState, fadeDistancePx) {
            snapshotFlow { computeScrollProgress() }
                .map { (it * 100f).toInt() / 100f }
                .distinctUntilChanged()
                .collect { onScrollProgressChanged(it) }
        }

        // Water-blue ambient gradient (fades smoothly from scroll 0 in GPU graphicsLayer)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = computeScrollProgress()
                    alpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
                }
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.heroGlowTop,
                        0.58f to palette.heroGlowTop.copy(alpha = 0.42f),
                        1.0f to palette.background,
                    ),
                ),
        )

        // Thick One UI Watch-style U-shaped bezel arc (fades smoothly in place from scroll 0, zero clipping)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = computeScrollProgress()
                    alpha = (1f - progress * 1.6f).coerceIn(0f, 1f)
                },
        ) {
            val strokePx = 18.dp.toPx()
            val inset = (strokePx / 2f) + 4.dp.toPx()
            val arcTopLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            val arcSize = androidx.compose.ui.geometry.Size(
                width = (size.width - inset * 2f).coerceAtLeast(0f),
                height = (size.height - inset * 2f).coerceAtLeast(0f),
            )
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
            val startAngle = 148f
            val totalSweep = 244f
            drawArc(
                color = palette.heroArcTrack,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = stroke,
            )
            if (display.waterFraction > 0f) {
                drawArc(
                    color = palette.heroArcFill,
                    startAngle = startAngle,
                    sweepAngle = totalSweep * display.waterFraction,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = stroke,
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Item 0: Full-height Hero with large number & icon-only - / + buttons
            item(key = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight)
                        .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_water_drop),
                            contentDescription = null,
                            tint = palette.onBackground,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${display.waterMl}",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onBackground,
                            lineHeight = 38.sp,
                        )
                        Text(
                            text = stringResource(R.string.water_ml_fmt, display.waterGoalMl),
                            fontSize = 12.sp,
                            color = palette.onSurfaceMuted,
                        )
                    }

                    // Side-by-side icon-only '-' and '+' buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (display.waterMl > 0) palette.pillFill else palette.surfaceHigh.copy(alpha = 0.45f),
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (display.waterMl > 0) palette.pillBorder else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable(enabled = display.waterMl > 0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSubtractWater()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_remove),
                                contentDescription = stringResource(R.string.water_remove_cd, display.selectedContainer.amountMl),
                                tint = if (display.waterMl > 0) palette.onBackground else palette.onSurfaceMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(palette.heroArcFill)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddWater()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = stringResource(R.string.water_add_cd, display.selectedContainer.amountMl),
                                tint = palette.onWaterAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    // Compact clickable label showing discreet sync dot + active container amount
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenPicker() }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = "${display.selectedContainer.name} · ${display.selectedContainer.amountMl} ml",
                            fontSize = 11.sp,
                            color = palette.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Optional brief in-app error pill (never shown on Tile)
            if (display.lastError != WatchSyncError.NONE) {
                item(key = "error") {
                    val errorRes = when (display.lastError) {
                        WatchSyncError.PHONE_UNREACHABLE -> R.string.sync_err_unreachable
                        WatchSyncError.SYNC_TIMEOUT -> R.string.sync_err_timeout
                        WatchSyncError.SEND_FAILED -> R.string.sync_err_failed
                        WatchSyncError.NONE -> R.string.sync_synced
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.errorContainer)
                            .clickable { onDismissError() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(errorRes),
                            fontSize = 12.sp,
                            color = palette.onErrorContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            item(key = "change_cup") {
                Spacer(modifier = Modifier.height(6.dp))
                WaterActionPill(
                    label = stringResource(R.string.water_change_cup),
                    background = palette.actionSurface,
                    contentColor = palette.onBackground,
                    leadingIconRes = R.drawable.ic_water_drop,
                    onClick = onOpenPicker,
                )
            }

            item(key = "sync_now") {
                Spacer(modifier = Modifier.height(8.dp))
                WaterActionPill(
                    label = if (display.syncDotStatus == WatchSyncDotStatus.SYNCING) {
                        stringResource(R.string.sync_syncing)
                    } else {
                        stringResource(R.string.sync_now)
                    },
                    background = palette.actionSurface,
                    contentColor = palette.onBackground,
                    leadingIconRes = R.drawable.ic_sync,
                    trailingDotColor = dotColor,
                    onClick = onManualSync,
                )
            }
        }
    }
}

@Composable
private fun WaterActionPill(
    label: String,
    background: Color,
    contentColor: Color,
    leadingIconRes: Int? = null,
    trailingDotColor: Color? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIconRes != null) {
            Icon(
                painter = painterResource(leadingIconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
        }
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingDotColor != null) {
            Spacer(modifier = Modifier.size(8.dp))
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(trailingDotColor),
            )
        }
    }
}
