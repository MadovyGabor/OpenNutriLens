package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.mgdevlab.opennutrilens.core.presentation.components.ProductThumbnail
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.presentation.components.BarcodeSourceBadge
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
import com.mgdevlab.opennutrilens.resources.barcode_fix_product_data
import com.mgdevlab.opennutrilens.resources.barcode_more_options_cd
import com.mgdevlab.opennutrilens.resources.barcode_quick_chip_100g
import com.mgdevlab.opennutrilens.resources.barcode_quick_chip_100ml
import com.mgdevlab.opennutrilens.resources.barcode_quick_chip_custom
import com.mgdevlab.opennutrilens.resources.barcode_quick_chip_package
import com.mgdevlab.opennutrilens.resources.barcode_quick_chip_serving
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
    onEditBarcodeProduct: (CachedProduct) -> Unit = {},
) {
    val spacing = OpenNutriLensTheme.spacing
    val result = detailState.result
    val liveMacros = result?.let { detailState.liveMacros() ?: it.macrosForGrams(0.0) }
    val gramsUnit = stringResource(Res.string.unit_grams)
    val mlUnit = stringResource(Res.string.logger_unit_ml)
    val kcalUnit = stringResource(Res.string.unit_kcal)
    var showEditMenu by remember { mutableStateOf(false) }
    val quantityFocusRequester = remember { FocusRequester() }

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
                    val cached = result.cachedProduct
                    if (cached != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = badgeContainer,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                ),
                            ) {
                                ProductThumbnail(
                                    localImagePath = result.localImagePath,
                                    remoteImageUrl = result.imageUrl,
                                    fallbackIcon = foodCategoryOrSourceIcon(result),
                                    fallbackContainerColor = badgeContainer,
                                    fallbackIconTint = badgeTint,
                                    shape = MaterialTheme.shapes.large,
                                    fallbackIconSize = 48.dp,
                                    modifier = Modifier.size(136.dp),
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = result.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { onEditBarcodeProduct(cached) },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = stringResource(Res.string.barcode_fix_product_data),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                if (!result.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = result.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BarcodeSourceBadge(
                                    source = cached.source,
                                    isUserOverride = cached.isUserOverride,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            ProductThumbnail(
                                localImagePath = result.localImagePath,
                                remoteImageUrl = result.imageUrl,
                                fallbackIcon = foodCategoryOrSourceIcon(result),
                                fallbackContainerColor = badgeContainer,
                                fallbackIconTint = badgeTint,
                                shape = MaterialTheme.shapes.medium,
                                fallbackIconSize = 26.dp,
                                modifier = Modifier.size(56.dp),
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                        .padding(horizontal = spacing.sm)
                                        .focusRequester(quantityFocusRequester),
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
                            if (result.isLiquid) {
                                val density = result.densityGPerMl.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                                "${formatOneDecimal(liveMacros.grams / density)} $mlUnit"
                            } else {
                                "${formatOneDecimal(liveMacros.grams)} $gramsUnit"
                            }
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

@Composable
private fun BarcodePortionQuickChips(
    isLiquid: Boolean,
    detailState: FoodDetailState,
    onSelectQuickPortion: (optionId: String, quantityInput: String) -> Unit,
    onSelectCustom: (exactOptionId: String) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val exactUnitOption = detailState.portionOptions.firstOrNull {
        if (isLiquid) it.kind == PortionOptionKind.MILLILITER else it.kind == PortionOptionKind.GRAM
    }
    val servingOption = detailState.portionOptions.firstOrNull { it.kind == PortionOptionKind.SERVING }
    val packageOption = detailState.portionOptions.firstOrNull { it.kind == PortionOptionKind.PACKAGE }
    val unitSuffix = stringResource(if (isLiquid) Res.string.logger_unit_ml else Res.string.logger_unit_g)

    data class QuickChip(
        val label: String,
        val isSelected: Boolean,
        val showEditIcon: Boolean = false,
        val onClick: () -> Unit,
    )

    val chips = buildList {
        if (exactUnitOption != null) {
            val is100Selected = detailState.selectedOptionId == exactUnitOption.id &&
                detailState.quantityInput.trim().replace(',', '.') == "100"
            add(
                QuickChip(
                    label = stringResource(
                        if (isLiquid) Res.string.barcode_quick_chip_100ml else Res.string.barcode_quick_chip_100g,
                    ),
                    isSelected = is100Selected,
                    onClick = { onSelectQuickPortion(exactUnitOption.id, "100") },
                ),
            )
        }
        if (servingOption != null) {
            val amount = formatOneDecimal(servingOption.displayAmountInUnit ?: servingOption.gramsPerUnit)
            val isSelected = detailState.selectedOptionId == servingOption.id &&
                detailState.quantityInput.trim().replace(',', '.') == "1"
            add(
                QuickChip(
                    label = "${stringResource(Res.string.barcode_quick_chip_serving)} ($amount $unitSuffix)",
                    isSelected = isSelected,
                    onClick = { onSelectQuickPortion(servingOption.id, "1") },
                ),
            )
        }
        if (packageOption != null) {
            val amount = formatOneDecimal(packageOption.displayAmountInUnit ?: packageOption.gramsPerUnit)
            val isSelected = detailState.selectedOptionId == packageOption.id &&
                detailState.quantityInput.trim().replace(',', '.') == "1"
            add(
                QuickChip(
                    label = "${stringResource(Res.string.barcode_quick_chip_package)} ($amount $unitSuffix)",
                    isSelected = isSelected,
                    onClick = { onSelectQuickPortion(packageOption.id, "1") },
                ),
            )
        }
        if (exactUnitOption != null) {
            val isCustomSelected = detailState.selectedOptionId == exactUnitOption.id &&
                detailState.quantityInput.trim().replace(',', '.') != "100"
            add(
                QuickChip(
                    label = stringResource(Res.string.barcode_quick_chip_custom),
                    isSelected = isCustomSelected,
                    showEditIcon = !isCustomSelected,
                    onClick = { onSelectCustom(exactUnitOption.id) },
                ),
            )
        }
    }

    if (chips.isEmpty()) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chips.forEach { chip ->
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = spacing.touchTargetMin)
                    .clickable(onClick = chip.onClick),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (chip.isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = if (chip.isSelected) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.md, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (chip.isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp),
                            )
                        } else if (chip.showEditIcon) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = chip.label,
                            style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                            color = if (chip.isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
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

private fun formatOneDecimal(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.roundToInt().toString()
    } else {
        rounded.toString()
    }
}
