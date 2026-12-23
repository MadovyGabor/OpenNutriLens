package com.mgdevlab.opennutrilens.features.statistics.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.MealPhotoImage
import com.mgdevlab.opennutrilens.features.dashboard.domain.MealSlotSection
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.mealSlotIcon
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.mealSlotTitle
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.statistics.domain.CalorieAdherenceStatus
import com.mgdevlab.opennutrilens.features.statistics.domain.DayDrillDownSnapshot
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.dashboard_meal_grams
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import com.mgdevlab.opennutrilens.resources.dashboard_meal_macros_compact
import com.mgdevlab.opennutrilens.resources.dashboard_meal_readonly_badge
import com.mgdevlab.opennutrilens.resources.dashboard_meal_source_health_connect
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.stats_adherence_on_target
import com.mgdevlab.opennutrilens.resources.stats_adherence_over
import com.mgdevlab.opennutrilens.resources.stats_adherence_under
import com.mgdevlab.opennutrilens.resources.stats_adherence_unlogged
import com.mgdevlab.opennutrilens.resources.stats_day_empty_subtitle
import com.mgdevlab.opennutrilens.resources.stats_day_empty_title
import com.mgdevlab.opennutrilens.resources.stats_day_hidden_fat_badge
import com.mgdevlab.opennutrilens.resources.stats_day_ingredients_label
import com.mgdevlab.opennutrilens.resources.stats_day_open_today
import com.mgdevlab.opennutrilens.resources.stats_hydration_progress
import com.mgdevlab.opennutrilens.resources.stats_macro_progress_g
import com.mgdevlab.opennutrilens.resources.stats_unit_kcal_short
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Koin-wired route entry for the read-only Statistics Day Drill-Down screen.
 */
@Composable
fun DayDrillDownRouteScreen(
    dateIso: String,
    onBack: () -> Unit,
    onOpenOnTodayTab: (LocalDate) -> Unit,
    viewModel: DayDrillDownViewModel = koinViewModel(
        key = "day_drill_down_$dateIso",
        parameters = { parametersOf(dateIso) },
    ),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DayDrillDownEffect.NavigateToTodayTab -> onOpenOnTodayTab(effect.date)
            }
        }
    }

    DayDrillDownScreen(
        state = state,
        onBack = onBack,
        onOpenOnTodayTab = { viewModel.onIntent(DayDrillDownIntent.OpenOnTodayTab) },
    )
}

/**
 * Stateless Day Drill-Down screen showing adherence status pill (±10%), macro progress bars,
 * hydration summary, full meal slot breakdown with ingredient rows, and a thumb-zone button to
 * jump straight to the editable Today tab on that date.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDrillDownScreen(
    state: DayDrillDownState,
    onBack: () -> Unit,
    onOpenOnTodayTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(spacing.touchTargetMin),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.back_label),
                        )
                    }
                },
                title = {
                    Text(
                        text = formatFullDate(state.date),
                        style = MaterialTheme.typography.titleLarge.withTabularFigures(),
                    )
                },
            )
        },
        bottomBar = {
            NutriBottomActionBar {
                NutriSecondaryButton(
                    text = stringResource(Res.string.stats_day_open_today),
                    onClick = onOpenOnTodayTab,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { innerPadding ->
        val snapshot = state.snapshot
        if (state.isLoading || snapshot == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val nonEmptySections = snapshot.sections.filter { it.meals.isNotEmpty() }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = spacing.lg,
                    end = spacing.lg,
                    top = spacing.sm,
                    bottom = spacing.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                item(key = "drilldown_hero") {
                    DayAdherenceHeroCard(snapshot = snapshot)
                }

                if (nonEmptySections.isEmpty()) {
                    item(key = "drilldown_empty") {
                        NutriSectionCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                Text(
                                    text = stringResource(Res.string.stats_day_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = stringResource(Res.string.stats_day_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = nonEmptySections,
                        key = { "drilldown_slot_${it.slot.name}" },
                    ) { section ->
                        DrillDownMealSectionCard(section = section)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayAdherenceHeroCard(snapshot: DayDrillDownSnapshot) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val summary = snapshot.summary

    NutriHeroCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = summary.calories.consumed.roundToInt().toString(),
                        style = MaterialTheme.typography.headlineMedium
                            .copy(fontWeight = FontWeight.Bold)
                            .withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "/ ${summary.calories.target.roundToInt()} ${stringResource(Res.string.stats_unit_kcal_short)}",
                        style = MaterialTheme.typography.titleSmall.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }

                AdherenceBadgePill(status = snapshot.adherence)
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                DrillDownMacroBar(
                    label = stringResource(Res.string.macro_protein_title),
                    consumed = summary.protein.consumed,
                    target = summary.protein.target,
                    color = macroColors.protein,
                )
                DrillDownMacroBar(
                    label = stringResource(Res.string.macro_carbs_title),
                    consumed = summary.carbs.consumed,
                    target = summary.carbs.target,
                    color = macroColors.carbs,
                )
                DrillDownMacroBar(
                    label = stringResource(Res.string.macro_fat_title),
                    consumed = summary.fat.consumed,
                    target = summary.fat.target,
                    color = macroColors.fat,
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(
                            Res.string.stats_hydration_progress,
                            summary.hydration.consumedMl,
                            summary.hydration.goalMl,
                        ),
                        style = MaterialTheme.typography.bodyMedium
                            .copy(fontWeight = FontWeight.Medium)
                            .withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdherenceBadgePill(status: CalorieAdherenceStatus) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors
    val macroColors = OpenNutriLensTheme.macroColors

    val (icon, label, tint, container) = when (status) {
        CalorieAdherenceStatus.ON_TARGET -> AdherenceStyle(
            icon = Icons.Rounded.CheckCircle,
            label = stringResource(Res.string.stats_adherence_on_target),
            tint = statusColors.successAccent,
            container = statusColors.successAccent.copy(alpha = 0.14f),
        )
        CalorieAdherenceStatus.UNDER_TARGET -> AdherenceStyle(
            icon = Icons.AutoMirrored.Rounded.TrendingDown,
            label = stringResource(Res.string.stats_adherence_under),
            tint = macroColors.calories,
            container = macroColors.calories.copy(alpha = 0.14f),
        )
        CalorieAdherenceStatus.OVER_TARGET -> AdherenceStyle(
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            label = stringResource(Res.string.stats_adherence_over),
            tint = statusColors.errorAccent,
            container = statusColors.errorAccent.copy(alpha = 0.14f),
        )
        CalorieAdherenceStatus.UNLOGGED -> AdherenceStyle(
            icon = Icons.Rounded.RemoveCircleOutline,
            label = stringResource(Res.string.stats_adherence_unlogged),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            container = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }

    Surface(
        shape = CircleShape,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
                maxLines = 1,
            )
        }
    }
}

private data class AdherenceStyle(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
    val tint: Color,
    val container: Color,
)

@Composable
private fun DrillDownMacroBar(
    label: String,
    consumed: Double,
    target: Double,
    color: Color,
) {
    val spacing = OpenNutriLensTheme.spacing
    val fraction = if (target > 0.0) (consumed / target).toFloat().coerceIn(0f, 1f) else 0f

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    Res.string.stats_macro_progress_g,
                    consumed.roundToInt(),
                    target.roundToInt(),
                ),
                style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun DrillDownMealSectionCard(section: MealSlotSection) {
    val spacing = OpenNutriLensTheme.spacing
    NutriSectionCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Icon(
                    imageVector = mealSlotIcon(section.slot),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = mealSlotTitle(section.slot),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.dashboard_meal_kcal, section.totalCaloriesKcal.roundToInt()),
                    style = MaterialTheme.typography.titleSmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            section.meals.forEachIndexed { index, meal ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                DrillDownMealBlock(meal = meal)
            }
        }
    }
}

@Composable
private fun DrillDownMealBlock(meal: LoggedMeal) {
    val spacing = OpenNutriLensTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        val photoUri = meal.photoUri
        if (!photoUri.isNullOrBlank()) {
            MealPhotoImage(
                relativePath = photoUri,
                contentDescription = meal.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = meal.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = spacing.sm),
            )
            Text(
                text = stringResource(Res.string.dashboard_meal_kcal, meal.totalCaloriesKcal.roundToInt()),
                style = MaterialTheme.typography.bodyLarge
                    .copy(fontWeight = FontWeight.SemiBold)
                    .withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (meal.totalGrams > 0.0) {
                Text(
                    text = stringResource(Res.string.dashboard_meal_grams, meal.totalGrams.roundToInt()),
                    style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Box(modifier = Modifier)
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
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        if (meal.items.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.xs)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f))
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(
                    text = stringResource(Res.string.stats_day_ingredients_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                meal.items.forEach { item ->
                    IngredientDetailRow(item = item)
                }
            }
        }
    }
}

@Composable
private fun IngredientDetailRow(item: MealItem) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.isHiddenFat) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = macroColors.fat.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = stringResource(Res.string.stats_day_hidden_fat_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = macroColors.fat,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }

        Text(
            text = "${item.grams.roundToInt()} g · ${item.caloriesKcal.roundToInt()} kcal",
            style = MaterialTheme.typography.labelSmall.withTabularFigures(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private fun formatFullDate(date: LocalDate): String {
    val month = date.month.number.toString().padStart(2, '0')
    val day = date.day.toString().padStart(2, '0')
    return "${date.year}.$month.$day."
}
