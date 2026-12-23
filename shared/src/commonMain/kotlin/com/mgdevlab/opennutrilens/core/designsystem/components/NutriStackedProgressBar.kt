package com.mgdevlab.opennutrilens.core.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Animated 2-segment horizontal progress bar displaying already-consumed intake (muted segment)
 * followed by a newly added portion (vivid segment).
 */
@Composable
fun NutriStackedProgressBar(
    consumedFraction: Float,
    totalFraction: Float,
    baseColor: Color,
    addedColor: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    height: Dp = 8.dp,
) {
    val animatedConsumed by animateFloatAsState(
        targetValue = consumedFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "stacked_bar_consumed",
    )
    val animatedTotal by animateFloatAsState(
        targetValue = totalFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "stacked_bar_total",
    )

    val consumedColor = baseColor.copy(alpha = 0.32f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape),
    ) {
        drawRect(color = trackColor)
        val consumedWidth = size.width * animatedConsumed
        val totalWidth = size.width * animatedTotal
        if (consumedWidth > 0f) {
            drawRect(
                color = consumedColor,
                topLeft = Offset.Zero,
                size = Size(consumedWidth, size.height),
            )
        }
        if (totalWidth > consumedWidth) {
            drawRect(
                color = addedColor,
                topLeft = Offset(consumedWidth, 0f),
                size = Size(totalWidth - consumedWidth, size.height),
            )
        }
    }
}
