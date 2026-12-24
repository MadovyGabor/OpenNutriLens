package com.mgdevlab.opennutrilens.features.barcode.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.mgdevlab.opennutrilens.resources.barcode_analyzing_title
import com.mgdevlab.opennutrilens.resources.barcode_continue_manually
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Dual-step checklist progress card shown while parallel Gemini Lite OCR calls finish.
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.lg, Alignment.CenterVertically),
    ) {
        NutriHeroCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(Res.string.barcode_analyzing_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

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
                modifier = Modifier.size(20.dp),
            )
            StepJobStatus.FAILED -> Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp),
            )
            else -> CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
