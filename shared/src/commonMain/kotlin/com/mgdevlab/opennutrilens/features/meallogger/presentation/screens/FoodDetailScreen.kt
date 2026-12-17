package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.BaseFoodCategory
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource
import com.mgdevlab.opennutrilens.features.meallogger.domain.MeasurementUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.SizePreset
import com.mgdevlab.opennutrilens.features.meallogger.domain.SizePresetKind
import com.mgdevlab.opennutrilens.features.meallogger.presentation.FoodDetailState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotChipRow
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.logger_detail_add_cta
import com.mgdevlab.opennutrilens.resources.logger_detail_add_to_template_cta
import com.mgdevlab.opennutrilens.resources.logger_detail_amount_label
import com.mgdevlab.opennutrilens.resources.logger_detail_decrease_qty_cd
import com.mgdevlab.opennutrilens.resources.logger_detail_increase_qty_cd
import com.mgdevlab.opennutrilens.resources.logger_detail_per_100g
import com.mgdevlab.opennutrilens.resources.logger_detail_per_100ml
import com.mgdevlab.opennutrilens.resources.logger_detail_picker_title
import com.mgdevlab.opennutrilens.resources.logger_detail_piece_total_format
import com.mgdevlab.opennutrilens.resources.logger_detail_presets_label
import com.mgdevlab.opennutrilens.resources.logger_detail_qty_label
import com.mgdevlab.opennutrilens.resources.logger_detail_title
import com.mgdevlab.opennutrilens.resources.logger_detail_unit_label
import com.mgdevlab.opennutrilens.resources.logger_detail_weight_per_piece_label
import com.mgdevlab.opennutrilens.resources.logger_preset_bowl
import com.mgdevlab.opennutrilens.resources.logger_preset_cup
import com.mgdevlab.opennutrilens.resources.logger_preset_glass
import com.mgdevlab.opennutrilens.resources.logger_preset_large
import com.mgdevlab.opennutrilens.resources.logger_preset_medium
import com.mgdevlab.opennutrilens.resources.logger_preset_package
import com.mgdevlab.opennutrilens.resources.logger_preset_serving
import com.mgdevlab.opennutrilens.resources.logger_preset_slice
import com.mgdevlab.opennutrilens.resources.logger_preset_small
import com.mgdevlab.opennutrilens.resources.logger_preset_tbsp
import com.mgdevlab.opennutrilens.resources.logger_preset_tsp
import com.mgdevlab.opennutrilens.resources.logger_preset_with_amount
import com.mgdevlab.opennutrilens.resources.logger_search_invalid_grams
import com.mgdevlab.opennutrilens.resources.logger_unit_g
import com.mgdevlab.opennutrilens.resources.logger_unit_l
import com.mgdevlab.opennutrilens.resources.logger_unit_ml
import com.mgdevlab.opennutrilens.resources.logger_unit_pc
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen Food Detail screen (step 2 of Search -> Food Detail) with flexible `g` / `pc` /
 * `ml` / `l` units, piece stepper + editable weight per piece, size presets, and live macro summary.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailScreen(
    selectedSlot: MealSlot,
    detailState: FoodDetailState,
    onIntent: (MealLoggerIntent) -> Unit,
    onBack: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val result = detailState.result

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (detailState.isPickerMode) {
                                Res.string.logger_detail_picker_title
                            } else {
                                Res.string.logger_detail_title
                            },
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            if (result != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                    ) {
                        NutriPrimaryButton(
                            text = stringResource(
                                if (detailState.isPickerMode) {
                                    Res.string.logger_detail_add_to_template_cta
                                } else {
                                    Res.string.logger_detail_add_cta
                                },
                            ),
                            onClick = { onIntent(MealLoggerIntent.ConfirmFoodDetail) },
                            isLoading = detailState.isSaving,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        if (result == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.logger_search_invalid_grams),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val gramsUnit = stringResource(Res.string.unit_grams)
        val kcalUnit = stringResource(Res.string.unit_kcal)
        val liveMacros = detailState.liveMacros() ?: result.macrosForGrams(0.0)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // 1. Header Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = foodDetailIcon(result),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Text(
                            text = result.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!result.subtitle.isNullOrBlank()) {
                            Text(
                                text = result.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (result.directTotalCaloriesKcal == null) {
                            Text(
                                text = stringResource(
                                    if (result.isLiquid) {
                                        Res.string.logger_detail_per_100ml
                                    } else {
                                        Res.string.logger_detail_per_100g
                                    },
                                    result.caloriesPer100g.roundToInt(),
                                ),
                                style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 2. Meal Slot chips (hidden in template picker mode)
            if (!detailState.isPickerMode) {
                MealSlotChipRow(
                    selectedSlot = selectedSlot,
                    onSelectSlot = { onIntent(MealLoggerIntent.SelectSlot(it)) },
                )
            }

            // 3. Unit Selector Row
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(
                    text = stringResource(Res.string.logger_detail_unit_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val availableUnits = if (result.isLiquid) {
                    listOf(
                        MeasurementUnit.MILLILITERS,
                        MeasurementUnit.LITERS,
                        MeasurementUnit.GRAMS,
                        MeasurementUnit.PIECE,
                    )
                } else {
                    listOf(
                        MeasurementUnit.GRAMS,
                        MeasurementUnit.PIECE,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    availableUnits.forEach { unit ->
                        val selected = detailState.selectedUnit == unit
                        Surface(
                            onClick = { onIntent(MealLoggerIntent.SelectDetailUnit(unit)) },
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier.defaultMinSize(minWidth = 72.dp, minHeight = spacing.touchTargetMin),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm),
                            ) {
                                Text(
                                    text = unitLabel(unit),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 4. Amount / Piece Controls
            if (detailState.selectedUnit == MeasurementUnit.PIECE) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        OutlinedIconButton(
                            onClick = { onIntent(MealLoggerIntent.StepDetailPieceQuantity(-1)) },
                            modifier = Modifier.size(spacing.touchTargetMin),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(Res.string.logger_detail_decrease_qty_cd),
                            )
                        }
                        NutriNumberField(
                            value = detailState.pieceQuantityInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateDetailPieceQuantity(it)) },
                            label = stringResource(Res.string.logger_detail_qty_label),
                            unitSuffix = stringResource(Res.string.logger_unit_pc),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedIconButton(
                            onClick = { onIntent(MealLoggerIntent.StepDetailPieceQuantity(1)) },
                            modifier = Modifier.size(spacing.touchTargetMin),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(Res.string.logger_detail_increase_qty_cd),
                            )
                        }
                    }

                    NutriNumberField(
                        value = detailState.gramsPerPieceInput,
                        onValueChange = { onIntent(MealLoggerIntent.UpdateDetailGramsPerPiece(it)) },
                        label = stringResource(Res.string.logger_detail_weight_per_piece_label),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                        errorMessage = if (detailState.isInvalidAmount) {
                            stringResource(Res.string.logger_search_invalid_grams)
                        } else {
                            null
                        },
                    )

                    val totalG = detailState.computedGrams()
                    if (totalG != null) {
                        Text(
                            text = stringResource(
                                Res.string.logger_detail_piece_total_format,
                                detailState.pieceQuantityInput.ifBlank { "0" },
                                detailState.gramsPerPieceInput.ifBlank { "0" },
                                formatOneDecimal(totalG),
                            ),
                            style = MaterialTheme.typography.titleMedium.withTabularFigures(),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            } else {
                NutriNumberField(
                    value = detailState.amountInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateDetailAmount(it)) },
                    label = stringResource(Res.string.logger_detail_amount_label),
                    unitSuffix = unitLabel(detailState.selectedUnit),
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                    errorMessage = if (detailState.isInvalidAmount) {
                        stringResource(Res.string.logger_search_invalid_grams)
                    } else {
                        null
                    },
                )
            }

            // 5. Quick Size / Portion Presets
            if (result.sizePresets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text(
                        text = stringResource(Res.string.logger_detail_presets_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        result.sizePresets.forEach { preset ->
                            val selected = detailState.selectedPresetId == preset.id
                            Surface(
                                onClick = { onIntent(MealLoggerIntent.SelectDetailSizePreset(preset)) },
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = spacing.touchTargetMin),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                                ) {
                                    Text(
                                        text = sizePresetLabel(preset),
                                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Live Macro Summary Card
            NutriHeroCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${formatOneDecimal(liveMacros.grams)} $gramsUnit",
                            style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    NutriMacroSummaryRow(
                        caloriesLabel = stringResource(Res.string.macro_kcal),
                        caloriesValue = "${liveMacros.caloriesKcal.roundToInt()} $kcalUnit",
                        proteinLabel = stringResource(Res.string.macro_protein),
                        proteinValue = "${formatOneDecimal(liveMacros.proteinG)} $gramsUnit",
                        carbsLabel = stringResource(Res.string.macro_carbs),
                        carbsValue = "${formatOneDecimal(liveMacros.carbsG)} $gramsUnit",
                        fatLabel = stringResource(Res.string.macro_fat),
                        fatValue = "${formatOneDecimal(liveMacros.fatG)} $gramsUnit",
                    )
                }
            }
        }
    }
}

@Composable
private fun unitLabel(unit: MeasurementUnit): String = when (unit) {
    MeasurementUnit.GRAMS -> stringResource(Res.string.logger_unit_g)
    MeasurementUnit.PIECE -> stringResource(Res.string.logger_unit_pc)
    MeasurementUnit.MILLILITERS -> stringResource(Res.string.logger_unit_ml)
    MeasurementUnit.LITERS -> stringResource(Res.string.logger_unit_l)
}

@Composable
private fun sizePresetLabel(preset: SizePreset): String {
    val amountText = formatOneDecimal(preset.displayAmount)
    val unitText = unitLabel(preset.displayUnit)
    val name = when (preset.kind) {
        SizePresetKind.SMALL -> stringResource(Res.string.logger_preset_small)
        SizePresetKind.MEDIUM -> stringResource(Res.string.logger_preset_medium)
        SizePresetKind.LARGE -> stringResource(Res.string.logger_preset_large)
        SizePresetKind.BOWL -> stringResource(Res.string.logger_preset_bowl)
        SizePresetKind.CUP -> stringResource(Res.string.logger_preset_cup)
        SizePresetKind.GLASS -> stringResource(Res.string.logger_preset_glass)
        SizePresetKind.TABLESPOON -> stringResource(Res.string.logger_preset_tbsp)
        SizePresetKind.TEASPOON -> stringResource(Res.string.logger_preset_tsp)
        SizePresetKind.SLICE -> stringResource(Res.string.logger_preset_slice)
        SizePresetKind.SERVING -> stringResource(Res.string.logger_preset_serving)
        SizePresetKind.PACKAGE -> stringResource(Res.string.logger_preset_package)
        SizePresetKind.HUNDRED_G,
        SizePresetKind.HUNDRED_ML,
        -> return "$amountText $unitText"
    }
    return stringResource(Res.string.logger_preset_with_amount, name, amountText, unitText)
}

private fun foodDetailIcon(result: FoodSearchResult): ImageVector {
    return when (result.source) {
        FoodSearchSource.TEMPLATE -> Icons.Rounded.Bookmark
        FoodSearchSource.CACHED_BARCODE -> Icons.Rounded.QrCode2
        FoodSearchSource.HISTORY -> Icons.Rounded.History
        FoodSearchSource.BASE_FOOD -> when (result.category) {
            BaseFoodCategory.BAKERY_GRAINS -> Icons.Rounded.BakeryDining
            BaseFoodCategory.MEAT_POULTRY_FISH -> Icons.Rounded.SetMeal
            BaseFoodCategory.DAIRY_EGGS -> Icons.Rounded.Egg
            BaseFoodCategory.VEGETABLES_LEGUMES -> Icons.Rounded.Eco
            BaseFoodCategory.FRUITS -> Icons.Rounded.LocalFlorist
            BaseFoodCategory.FATS_NUTS_SEEDS -> Icons.Rounded.WaterDrop
            BaseFoodCategory.SWEETS_BEVERAGES_OTHER -> if (result.isLiquid) {
                Icons.Rounded.LocalCafe
            } else {
                Icons.Rounded.Restaurant
            }
            null -> Icons.Rounded.RestaurantMenu
        }
    }
}

private fun formatOneDecimal(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.roundToInt().toString()
    } else {
        rounded.toString()
    }
}
