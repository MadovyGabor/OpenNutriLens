package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.dashboard.domain.MealSlotSection
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_meal_grams
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import com.mgdevlab.opennutrilens.resources.dashboard_meal_macros_compact
import com.mgdevlab.opennutrilens.resources.dashboard_meal_readonly_badge
import com.mgdevlab.opennutrilens.resources.dashboard_meal_source_health_connect
import com.mgdevlab.opennutrilens.resources.dashboard_slot_add_cd
import com.mgdevlab.opennutrilens.resources.dashboard_slot_empty
import com.mgdevlab.opennutrilens.resources.dashboard_slot_toggle_cd
import com.mgdevlab.opennutrilens.resources.meal_slot_breakfast
import com.mgdevlab.opennutrilens.resources.meal_slot_dinner
import com.mgdevlab.opennutrilens.resources.meal_slot_lunch
import com.mgdevlab.opennutrilens.resources.meal_slot_snack
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/**
 * Collapsible meal slot card (Breakfast, Lunch, Dinner, Snack) with per-section subtotal,
 * `+` quick-add button, and interactive meal rows.
 */
@Composable
fun MealSlotSectionCard(
    section: MealSlotSection,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onAddMeal: () -> Unit,
    onMealClick: (LoggedMeal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val slotTitle = mealSlotTitle(section.slot)
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "slotChevron_${section.slot}",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = spacing.touchTargetMin)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(Res.string.dashboard_slot_toggle_cd, slotTitle),
                        onClick = onToggleExpanded,
                    )
                    .padding(start = spacing.lg, end = spacing.xs, top = spacing.sm, bottom = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Icon(
                    imageVector = mealSlotIcon(section.slot),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = slotTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (section.meals.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                Res.string.dashboard_meal_kcal,
                                section.totalCaloriesKcal.roundToInt(),
                            ),
                            style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (section.meals.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.dashboard_meal_kcal, 0),
                        style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(Res.string.dashboard_slot_toggle_cd, slotTitle),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation),
                )

                IconButton(
                    onClick = onAddMeal,
                    modifier = Modifier.size(spacing.touchTargetMin),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(Res.string.dashboard_slot_add_cd, slotTitle),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    if (section.meals.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.dashboard_slot_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
                        )
                    } else {
                        section.meals.forEachIndexed { index, meal ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = spacing.lg),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                )
                            }
                            MealRowItem(
                                meal = meal,
                                onClick = { onMealClick(meal) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MealRowItem(
    meal: LoggedMeal,
    onClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val timeLabel = formatLoggedTime(meal.loggedAtEpochMs)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.touchTargetMin)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Icon(
                imageVector = mealSourceIcon(meal.source),
                contentDescription = null,
                tint = if (meal.isReadOnly) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
            )

            Text(
                text = meal.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Text(
                text = stringResource(Res.string.dashboard_meal_kcal, meal.totalCaloriesKcal.roundToInt()),
                style = MaterialTheme.typography.titleMedium.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (meal.totalGrams > 0.0) {
                    Text(
                        text = stringResource(Res.string.dashboard_meal_grams, meal.totalGrams.roundToInt()),
                        style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = stringResource(
                    Res.string.dashboard_meal_macros_compact,
                    meal.totalProteinG.roundToInt(),
                    meal.totalCarbsG.roundToInt(),
                    meal.totalFatG.roundToInt(),
                ),
                style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (meal.isReadOnly || meal.source == MealSource.HEALTH_CONNECT) {
            val sourceName = meal.externalSourceApp?.takeIf { it.isNotBlank() }
                ?: stringResource(Res.string.dashboard_meal_source_health_connect)
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = stringResource(Res.string.dashboard_meal_readonly_badge, sourceName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
fun mealSlotTitle(slot: MealSlot): String = when (slot) {
    MealSlot.BREAKFAST -> stringResource(Res.string.meal_slot_breakfast)
    MealSlot.LUNCH -> stringResource(Res.string.meal_slot_lunch)
    MealSlot.DINNER -> stringResource(Res.string.meal_slot_dinner)
    MealSlot.SNACK -> stringResource(Res.string.meal_slot_snack)
}

fun mealSlotIcon(slot: MealSlot): ImageVector = when (slot) {
    MealSlot.BREAKFAST -> Icons.Rounded.WbSunny
    MealSlot.LUNCH -> Icons.Rounded.Restaurant
    MealSlot.DINNER -> Icons.Rounded.DinnerDining
    MealSlot.SNACK -> Icons.Rounded.Cookie
}

private fun mealSourceIcon(source: MealSource): ImageVector = when (source) {
    MealSource.AI_PHOTO -> Icons.Rounded.PhotoCamera
    MealSource.AI_VOICE -> Icons.Rounded.Mic
    MealSource.BARCODE -> Icons.Rounded.QrCodeScanner
    MealSource.MANUAL -> Icons.Rounded.Edit
    MealSource.TEMPLATE -> Icons.Rounded.Bookmark
    MealSource.HEALTH_CONNECT -> Icons.Rounded.Favorite
}

private fun formatLoggedTime(epochMs: Long): String {
    val localDateTime = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val hour = localDateTime.hour.toString().padStart(2, '0')
    val minute = localDateTime.minute.toString().padStart(2, '0')
    return "$hour:$minute"
}
