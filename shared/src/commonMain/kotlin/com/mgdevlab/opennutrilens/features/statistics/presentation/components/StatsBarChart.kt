package com.mgdevlab.opennutrilens.features.statistics.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures

/**
 * Data point rendered by [StatsBarChart].
 */
data class StatsChartBar(
    val value: Float,
    val color: Color,
    val xLabel: String,
    val isLogged: Boolean,
    val isInactive: Boolean,
    val isTappable: Boolean,
    val showXLabel: Boolean,
)

/**
 * Shared Compose `Canvas` vertical bar chart with rounded bars, a dashed horizontal target line,
 * subtle baseline dots for unlogged days (Tonal pattern), and full-column tap hit targets.
 */
@Composable
fun StatsBarChart(
    bars: List<StatsChartBar>,
    targetValue: Float,
    targetLabel: String,
    onBarClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val targetLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val guideLineColor = outlineVariant.copy(alpha = 0.3f)

    if (bars.isEmpty()) return

    val maxBarValue = bars.maxOfOrNull { it.value } ?: 0f
    val yMax = maxOf(maxBarValue, targetValue, 1f) * 1.15f

    // Smooth entry/range-switch animation multiplier
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "stats_bar_progress",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        // Right-aligned target guide label (Bevel pattern)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = targetLabel,
                style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(bars) {
                        detectTapGestures { offset ->
                            val count = bars.size
                            if (count == 0 || size.width <= 0) return@detectTapGestures
                            val slotWidth = size.width.toFloat() / count.toFloat()
                            val index = (offset.x / slotWidth).toInt().coerceIn(0, count - 1)
                            if (bars[index].isTappable) {
                                onBarClick(index)
                            }
                        }
                    },
            ) {
                val count = bars.size
                val slotWidth = size.width / count.toFloat()
                val horizontalPadding = 6.dp.toPx()
                val topPadding = 8.dp.toPx()
                val bottomPadding = 6.dp.toPx()
                val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
                val baselineY = size.height - bottomPadding

                // Subtle horizontal baseline + mid gridline
                drawLine(
                    color = guideLineColor,
                    start = Offset(0f, baselineY),
                    end = Offset(size.width, baselineY),
                    strokeWidth = 1.dp.toPx(),
                )
                val midY = topPadding + chartHeight * 0.5f
                drawLine(
                    color = guideLineColor,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.dp.toPx(),
                )

                // Bars (rounded top & bottom) or unlogged baseline dot
                val widthFraction = if (count <= 7) 0.56f else 0.68f
                val maxBarWidth = if (count <= 7) 26.dp.toPx() else 10.dp.toPx()
                val barWidth = (slotWidth * widthFraction).coerceIn(3.dp.toPx(), maxBarWidth)
                val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                val minBarHeight = 6.dp.toPx()
                val dotRadius = if (count <= 7) 3.dp.toPx() else 1.75.dp.toPx()

                bars.forEachIndexed { index, bar ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    if (bar.isInactive) {
                        // Future or pre-min date: whisper-light tick so slot remains aligned
                        drawCircle(
                            color = outlineVariant.copy(alpha = 0.25f),
                            radius = dotRadius * 0.75f,
                            center = Offset(centerX, baselineY - dotRadius),
                        )
                    } else if (!bar.isLogged || bar.value <= 0f) {
                        drawCircle(
                            color = outlineVariant.copy(alpha = 0.7f),
                            radius = dotRadius,
                            center = Offset(centerX, baselineY - dotRadius),
                        )
                    } else {
                        val normalized = (bar.value / yMax).coerceIn(0f, 1f)
                        val barHeight = (chartHeight * normalized * progress).coerceAtLeast(minBarHeight)
                        drawRoundRect(
                            color = bar.color,
                            topLeft = Offset(
                                x = centerX - barWidth / 2f,
                                y = baselineY - barHeight,
                            ),
                            size = Size(width = barWidth, height = barHeight),
                            cornerRadius = cornerRadius,
                        )
                    }
                }

                // Dashed horizontal target line drawn cleanly on top of bars
                if (targetValue > 0f) {
                    val targetNormalized = (targetValue / yMax).coerceIn(0f, 1f)
                    val targetY = baselineY - chartHeight * targetNormalized
                    drawLine(
                        color = targetLineColor,
                        start = Offset(horizontalPadding * 0f, targetY),
                        end = Offset(size.width, targetY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    )
                }
            }
        }

        // X-axis labels row positioned cleanly at each bar's centerX so two-digit month ticks never clip
        val visibleTicks = bars.mapIndexedNotNull { index, bar ->
            if (bar.showXLabel) index to bar else null
        }
        Layout(
            modifier = Modifier.fillMaxWidth(),
            content = {
                visibleTicks.forEach { (_, bar) ->
                    Text(
                        text = bar.xLabel,
                        style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                        color = if (bar.isInactive) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            },
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(Constraints(maxWidth = constraints.maxWidth)) }
            val layoutHeight = placeables.maxOfOrNull { it.height } ?: 0
            val slotWidth = constraints.maxWidth.toFloat() / bars.size.toFloat()

            layout(constraints.maxWidth, layoutHeight) {
                placeables.forEachIndexed { i, placeable ->
                    val barIndex = visibleTicks[i].first
                    val centerX = slotWidth * barIndex + slotWidth / 2f
                    val rawX = (centerX - placeable.width / 2f).toInt()
                    val clampedX = rawX.coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0))
                    placeable.placeRelative(clampedX, 0)
                }
            }
        }
    }
}
