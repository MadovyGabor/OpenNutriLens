package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_meal_source_health_connect
import com.mgdevlab.opennutrilens.resources.hc_action_close
import com.mgdevlab.opennutrilens.resources.hc_action_open_hc
import com.mgdevlab.opennutrilens.resources.hc_readonly_info_body
import com.mgdevlab.opennutrilens.resources.hc_readonly_managed_by
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.macro_calories_title
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/**
 * Read-only details bottom sheet shown when tapping a Health Connect meal imported from
 * another app. Displays macros and source attribution without edit or delete controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadOnlyMealInfoSheet(
    meal: LoggedMeal,
    onOpenHealthConnect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sourceName = meal.externalSourceApp?.takeIf { it.isNotBlank() }
        ?: stringResource(Res.string.dashboard_meal_source_health_connect)
    val localDateTime = Instant.fromEpochMilliseconds(meal.loggedAtEpochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val timeLabel = "${localDateTime.hour.toString().padStart(2, '0')}:${localDateTime.minute.toString().padStart(2, '0')}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.section)
                .padding(bottom = spacing.section)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "${mealSlotTitle(meal.mealSlot)} · $timeLabel",
                    style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = meal.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(
                            text = stringResource(Res.string.hc_readonly_managed_by, sourceName),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = stringResource(Res.string.hc_readonly_info_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            NutriMacroSummaryRow(
                caloriesLabel = stringResource(Res.string.macro_calories_title),
                caloriesValue = "${meal.totalCaloriesKcal.roundToInt()} kcal",
                proteinLabel = stringResource(Res.string.macro_protein_title),
                proteinValue = "${meal.totalProteinG.roundToInt()} g",
                carbsLabel = stringResource(Res.string.macro_carbs_title),
                carbsValue = "${meal.totalCarbsG.roundToInt()} g",
                fatLabel = stringResource(Res.string.macro_fat_title),
                fatValue = "${meal.totalFatG.roundToInt()} g",
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                NutriSecondaryButton(
                    text = stringResource(Res.string.hc_action_open_hc),
                    onClick = onOpenHealthConnect,
                    modifier = Modifier.fillMaxWidth(),
                )
                NutriPrimaryButton(
                    text = stringResource(Res.string.hc_action_close),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
