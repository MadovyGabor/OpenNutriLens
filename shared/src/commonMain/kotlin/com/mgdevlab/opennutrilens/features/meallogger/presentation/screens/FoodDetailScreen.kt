package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroStrip
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.DailyConsumedMacros
import com.mgdevlab.opennutrilens.features.meallogger.domain.DailyMacroTargets
import com.mgdevlab.opennutrilens.features.meallogger.domain.DetailPortionOption
import com.mgdevlab.opennutrilens.features.meallogger.domain.PortionOptionKind
import com.mgdevlab.opennutrilens.features.meallogger.presentation.FoodDetailState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.DailyIntakeImpactCard
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotDropdown
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.foodCategoryBadgeColors
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.foodCategoryOrSourceIcon
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.logger_detail_add_to_template_with_kcal_cta
import com.mgdevlab.opennutrilens.resources.logger_detail_add_with_kcal_cta
import com.mgdevlab.opennutrilens.resources.logger_detail_picker_title
import com.mgdevlab.opennutrilens.resources.logger_detail_portion_selector_cd
import com.mgdevlab.opennutrilens.resources.logger_detail_title
import com.mgdevlab.opennutrilens.resources.logger_portion_1g
import com.mgdevlab.opennutrilens.resources.logger_portion_1ml
import com.mgdevlab.opennutrilens.resources.logger_portion_bowl
import com.mgdevlab.opennutrilens.resources.logger_portion_cup
import com.mgdevlab.opennutrilens.resources.logger_portion_custom
import com.mgdevlab.opennutrilens.resources.logger_portion_glass
import com.mgdevlab.opennutrilens.resources.logger_portion_large
import com.mgdevlab.opennutrilens.resources.logger_portion_medium
import com.mgdevlab.opennutrilens.resources.logger_portion_package
import com.mgdevlab.opennutrilens.resources.logger_portion_piece
import com.mgdevlab.opennutrilens.resources.logger_portion_serving
import com.mgdevlab.opennutrilens.resources.logger_portion_serving_only
import com.mgdevlab.opennutrilens.resources.logger_portion_slice
import com.mgdevlab.opennutrilens.resources.logger_portion_small
import com.mgdevlab.opennutrilens.resources.logger_portion_tbsp
import com.mgdevlab.opennutrilens.resources.logger_portion_tsp
import com.mgdevlab.opennutrilens.resources.logger_search_invalid_grams
import com.mgdevlab.opennutrilens.resources.logger_unit_g
import com.mgdevlab.opennutrilens.resources.logger_unit_ml
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen Food Detail screen (step 2 of Search -> Food Detail) with right-aligned
 * [MealSlotDropdown], a unified 2-field portion dropdown matched in width, calm [NutriMacroStrip],
 * high-contrast [DailyIntakeImpactCard], and flat bottom action bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailScreen(
    selectedSlot: MealSlot,
    detailState: FoodDetailState,
    dailyConsumed: DailyConsumedMacros,
    dailyTargets: DailyMacroTargets,
    onIntent: (MealLoggerIntent) -> Unit,
    onBack: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val result = detailState.result
    val liveMacros = result?.let { detailState.liveMacros() ?: it.macrosForGrams(0.0) }
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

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
                actions = {
                    if (!detailState.isPickerMode) {
                        MealSlotDropdown(
                            selectedSlot = selectedSlot,
                            onSelectSlot = { onIntent(MealLoggerIntent.SelectSlot(it)) },
                            modifier = Modifier.padding(end = spacing.sm),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            if (result != null && liveMacros != null) {
                NutriBottomActionBar {
                    val kcal = liveMacros.caloriesKcal.roundToInt()
                    NutriPrimaryButton(
                        text = stringResource(
                            if (detailState.isPickerMode) {
                                Res.string.logger_detail_add_to_template_with_kcal_cta
                            } else {
                                Res.string.logger_detail_add_with_kcal_cta
                            },
                            kcal,
                        ),
                        onClick = { onIntent(MealLoggerIntent.ConfirmFoodDetail) },
                        isLoading = detailState.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) { innerPadding ->
        if (result == null || liveMacros == null) {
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

        val (badgeContainer, badgeTint) = foodCategoryBadgeColors(result)
        val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            // Card 1 — Food Header + Unified 2-Field Portion Row + Live Macro Strip
            NutriSectionCard(shape = MaterialTheme.shapes.large) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = badgeContainer,
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = foodCategoryOrSourceIcon(result),
                                    contentDescription = null,
                                    tint = badgeTint,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = result.title,
                                style = MaterialTheme.typography.headlineSmall,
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
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (detailState.isInvalidAmount) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                },
                            ),
                            modifier = Modifier
                                .width(92.dp)
                                .height(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BasicTextField(
                                    value = detailState.quantityInput,
                                    onValueChange = { onIntent(MealLoggerIntent.UpdateDetailQuantity(it)) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleLarge.withTabularFigures().copy(
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = spacing.sm),
                                )
                            }
                        }

                        PortionOptionDropdown(
                            selectedOption = detailState.selectedOption,
                            options = detailState.portionOptions,
                            onSelectOption = { onIntent(MealLoggerIntent.SelectDetailPortionOption(it.id)) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (detailState.isInvalidAmount) {
                        Text(
                            text = stringResource(Res.string.logger_search_invalid_grams),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    NutriMacroStrip(
                        caloriesValue = liveMacros.caloriesKcal.roundToInt().toString(),
                        caloriesUnit = kcalUnit,
                        proteinLabel = stringResource(Res.string.macro_protein_title),
                        proteinValue = "${formatOneDecimal(liveMacros.proteinG)} $gramsUnit",
                        carbsLabel = stringResource(Res.string.macro_carbs_title),
                        carbsValue = "${formatOneDecimal(liveMacros.carbsG)} $gramsUnit",
                        fatLabel = stringResource(Res.string.macro_fat_title),
                        fatValue = "${formatOneDecimal(liveMacros.fatG)} $gramsUnit",
                        trailingBadge = if (liveMacros.grams > 0.0) {
                            "${formatOneDecimal(liveMacros.grams)} $gramsUnit"
                        } else {
                            null
                        },
                    )
                }
            }

            // Card 2 — Daily Intake Impact (4 stacked 2-segment progress bars)
            DailyIntakeImpactCard(
                macros = liveMacros,
                dailyConsumed = dailyConsumed,
                dailyTargets = dailyTargets,
            )
        }
    }
}

@Composable
private fun PortionOptionDropdown(
    selectedOption: DetailPortionOption?,
    options: List<DetailPortionOption>,
    onSelectOption: (DetailPortionOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    var triggerWidthPx by remember { mutableIntStateOf(0) }
    val cd = stringResource(Res.string.logger_detail_portion_selector_cd)

    Box(
        modifier = modifier.onGloballyPositioned { coordinates ->
            triggerWidthPx = coordinates.size.width
        },
    ) {
        Surface(
            onClick = { expanded = true },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .semantics { contentDescription = cd },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedOption?.let { portionOptionLabel(it) }.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.medium,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = if (triggerWidthPx > 0) {
                Modifier.width(with(density) { triggerWidthPx.toDp() })
            } else {
                Modifier
            },
        ) {
            options.forEach { option ->
                val isSelected = option.id == selectedOption?.id
                DropdownMenuItem(
                    modifier = Modifier.background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                        } else {
                            Color.Transparent
                        },
                    ),
                    text = {
                        Text(
                            text = portionOptionLabel(option),
                            style = MaterialTheme.typography.bodyLarge.withTabularFigures(),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelectOption(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun portionOptionLabel(option: DetailPortionOption): String {
    if (option.gramsPerUnit <= 0.0) {
        return stringResource(Res.string.logger_portion_serving_only)
    }
    val amountText = formatOneDecimal(option.displayAmountInUnit ?: option.gramsPerUnit)
    val unitText = stringResource(
        if (option.isLiquidUnit) Res.string.logger_unit_ml else Res.string.logger_unit_g,
    )
    return when (option.kind) {
        PortionOptionKind.GRAM -> stringResource(Res.string.logger_portion_1g)
        PortionOptionKind.MILLILITER -> stringResource(Res.string.logger_portion_1ml)
        PortionOptionKind.PIECE -> stringResource(Res.string.logger_portion_piece, formatOneDecimal(option.gramsPerUnit))
        PortionOptionKind.SMALL -> stringResource(Res.string.logger_portion_small, amountText, unitText)
        PortionOptionKind.MEDIUM -> stringResource(Res.string.logger_portion_medium, amountText, unitText)
        PortionOptionKind.LARGE -> stringResource(Res.string.logger_portion_large, amountText, unitText)
        PortionOptionKind.SERVING -> stringResource(Res.string.logger_portion_serving, amountText, unitText)
        PortionOptionKind.SLICE -> stringResource(Res.string.logger_portion_slice, amountText, unitText)
        PortionOptionKind.BOWL -> stringResource(Res.string.logger_portion_bowl, amountText, unitText)
        PortionOptionKind.CUP -> stringResource(Res.string.logger_portion_cup, amountText, unitText)
        PortionOptionKind.GLASS -> stringResource(Res.string.logger_portion_glass, amountText, unitText)
        PortionOptionKind.TABLESPOON -> stringResource(Res.string.logger_portion_tbsp, amountText, unitText)
        PortionOptionKind.TEASPOON -> stringResource(Res.string.logger_portion_tsp, amountText, unitText)
        PortionOptionKind.PACKAGE -> stringResource(Res.string.logger_portion_package, amountText, unitText)
        PortionOptionKind.CUSTOM -> stringResource(
            Res.string.logger_portion_custom,
            option.customLabel.orEmpty(),
            amountText,
            unitText,
        )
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
