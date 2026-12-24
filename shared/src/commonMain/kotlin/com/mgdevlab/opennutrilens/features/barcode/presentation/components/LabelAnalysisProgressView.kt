package com.mgdevlab.opennutrilens.features.barcode.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.barcode.presentation.StepJobStatus
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_back_done
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_back_failed
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_back_running
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_front_done
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_front_failed
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_front_running
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_hint_1
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_hint_2
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_hint_3
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_title
import com.mgdevlab.opennutrilens.resources.barcode_continue_manually
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * Prominent, interactive progress screen shown while parallel Gemini Lite OCR calls finish.
 */
@Composable
fun LabelAnalysisProgressView(
    frontStatus: StepJobStatus,
    backStatus: StepJobStatus,
    extractedProductName: String?,
    extractedCaloriesKcal: Double?,
    onContinueManually: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val motion = OpenNutriLensTheme.motion
    val hints = listOf(
        stringResource(Res.string.barcode_analyzing_hint_1),
        stringResource(Res.string.barcode_analyzing_hint_2),
        stringResource(Res.string.barcode_analyzing_hint_3),
    )
    var hintIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2200L)
            hintIndex = (hintIndex + 1) % hints.size
        }
    }

    val iconScale = if (motion.reducedMotion) {
        1f
    } else {
        val pulseTransition = rememberInfiniteTransition(label = "barcode_analysis_pulse")
        val animated by pulseTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = motion.ambientTween(),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "barcode_analysis_icon_scale",
        )
        animated
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xl, Alignment.CenterVertically),
    ) {
        // Prominent centered animated ring + pulsing AI sparkle
        Box(
            modifier = Modifier.size(96.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                strokeWidth = 5.dp,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxSize(),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(30.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = stringResource(Res.string.barcode_analyzing_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            AnimatedContent(
                targetState = hints[hintIndex],
                transitionSpec = { fadeIn(motion.mediumTween()) togetherWith fadeOut(motion.exitTween()) },
                label = "barcode_analysis_hint",
            ) { hint ->
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        NutriHeroCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                ProgressStepRow(
                    status = frontStatus,
                    runningText = stringResource(Res.string.barcode_analyzing_front_running),
                    doneText = stringResource(Res.string.barcode_analyzing_front_done),
                    failedText = stringResource(Res.string.barcode_analyzing_front_failed),
                    detailText = extractedProductName?.takeIf { it.isNotBlank() },
                )

                if (backStatus != StepJobStatus.SKIPPED) {
                    ProgressStepRow(
                        status = backStatus,
                        runningText = stringResource(Res.string.barcode_analyzing_back_running),
                        doneText = stringResource(Res.string.barcode_analyzing_back_done),
                        failedText = stringResource(Res.string.barcode_analyzing_back_failed),
                        detailText = extractedCaloriesKcal?.let {
                            stringResource(Res.string.dashboard_meal_kcal, it.roundToInt())
                        },
                    )
                }
            }
        }

        NutriTextAction(
            text = stringResource(Res.string.barcode_continue_manually),
            onClick = onContinueManually,
        )
    }
}

@Composable
private fun ProgressStepRow(
    status: StepJobStatus,
    runningText: String,
    doneText: String,
    failedText: String,
    detailText: String?,
) {
    val spacing = OpenNutriLensTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        when (status) {
            StepJobStatus.SUCCEEDED -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp),
            )
            StepJobStatus.FAILED -> Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(22.dp),
            )
            else -> CircularProgressIndicator(
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = when (status) {
                    StepJobStatus.SUCCEEDED -> doneText
                    StepJobStatus.FAILED -> failedText
                    else -> runningText
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (status == StepJobStatus.SUCCEEDED && !detailText.isNullOrBlank()) {
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}
