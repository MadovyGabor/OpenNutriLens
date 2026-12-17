package com.mgdevlab.opennutrilens.features.meallogger.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource
import com.mgdevlab.opennutrilens.features.meallogger.domain.PortionOption
import com.mgdevlab.opennutrilens.features.meallogger.domain.PortionUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ExpandedPortionDraft
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.SearchSheetState
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_meal_grams
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import com.mgdevlab.opennutrilens.resources.dashboard_meal_macros_compact
import com.mgdevlab.opennutrilens.resources.logger_close_cd
import com.mgdevlab.opennutrilens.resources.logger_search_add_cta
import com.mgdevlab.opennutrilens.resources.logger_search_added_banner
import com.mgdevlab.opennutrilens.resources.logger_search_clear_cd
import com.mgdevlab.opennutrilens.resources.logger_search_custom_grams_label
import com.mgdevlab.opennutrilens.resources.logger_search_empty_cta
import com.mgdevlab.opennutrilens.resources.logger_search_empty_message
import com.mgdevlab.opennutrilens.resources.logger_search_filter_all
import com.mgdevlab.opennutrilens.resources.logger_search_filter_base
import com.mgdevlab.opennutrilens.resources.logger_search_filter_history
import com.mgdevlab.opennutrilens.resources.logger_search_filter_templates
import com.mgdevlab.opennutrilens.resources.logger_search_invalid_grams
import com.mgdevlab.opennutrilens.resources.logger_search_placeholder
import com.mgdevlab.opennutrilens.resources.logger_search_portion_cup
import com.mgdevlab.opennutrilens.resources.logger_search_portion_package
import com.mgdevlab.opennutrilens.resources.logger_search_portion_piece
import com.mgdevlab.opennutrilens.resources.logger_search_portion_serving
import com.mgdevlab.opennutrilens.resources.logger_search_portion_slice
import com.mgdevlab.opennutrilens.resources.logger_search_portion_tbsp
import com.mgdevlab.opennutrilens.resources.logger_search_portion_tsp
import com.mgdevlab.opennutrilens.resources.logger_search_portion_with_grams
import com.mgdevlab.opennutrilens.resources.logger_search_section_local
import com.mgdevlab.opennutrilens.resources.logger_search_section_recent
import com.mgdevlab.opennutrilens.resources.logger_search_session_added
import com.mgdevlab.opennutrilens.resources.logger_search_title
import com.mgdevlab.opennutrilens.resources.logger_templates_my_badge
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Dedicated offline Search sheet searching across logged history, built-in Central European
 * base foods, cached barcodes, and user templates, with inline portion selection and a stay-open
 * multi-add flow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchMealSheet(
    selectedSlot: MealSlot,
    searchState: SearchSheetState,
    onIntent: (MealLoggerIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { onIntent(MealLoggerIntent.Dismiss) },
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = spacing.section),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(Res.string.logger_search_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (searchState.sessionAddedCount > 0) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = stringResource(
                                    Res.string.logger_search_session_added,
                                    searchState.sessionAddedCount,
                                ),
                                style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { onIntent(MealLoggerIntent.Dismiss) },
                    modifier = Modifier.size(spacing.touchTargetMin),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.logger_close_cd),
                    )
                }
            }

            // Meal slot chips
            MealSlotChipRow(
                selectedSlot = selectedSlot,
                onSelectSlot = { onIntent(MealLoggerIntent.SelectSlot(it)) },
            )

            // Search bar
            OutlinedTextField(
                value = searchState.query,
                onValueChange = { onIntent(MealLoggerIntent.UpdateSearchQuery(it)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                placeholder = { Text(text = stringResource(Res.string.logger_search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = if (searchState.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onIntent(MealLoggerIntent.UpdateSearchQuery("")) }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(Res.string.logger_search_clear_cd),
                            )
                        }
                    }
                } else {
                    null
                },
            )

            // Filter chips
            SearchFilterChipRow(
                activeFilter = searchState.activeFilter,
                onSelectFilter = { onIntent(MealLoggerIntent.SelectSearchFilter(it)) },
            )

            // Stay-open added banner
            AnimatedVisibility(
                visible = searchState.lastAddedName != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val addedName = searchState.lastAddedName ?: ""
                Surface(
                    onClick = { onIntent(MealLoggerIntent.ClearSearchAddedBanner) },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(Res.string.logger_search_added_banner, addedName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Results list
            if (searchState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (searchState.localResults.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Text(
                        text = stringResource(Res.string.logger_search_empty_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NutriSecondaryButton(
                        text = stringResource(Res.string.logger_search_empty_cta),
                        onClick = { onIntent(MealLoggerIntent.SwitchToManualFromSearch) },
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    item(key = "section_header") {
                        Text(
                            text = stringResource(
                                if (searchState.isShowingRecentEmptyState) {
                                    Res.string.logger_search_section_recent
                                } else {
                                    Res.string.logger_search_section_local
                                },
                            ).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = spacing.xs),
                        )
                    }

                    items(
                        items = searchState.localResults,
                        key = { it.id },
                    ) { result ->
                        val expandedDraft = searchState.expandedPortion?.takeIf { it.resultId == result.id }
                        SearchResultCard(
                            result = result,
                            expandedDraft = expandedDraft,
                            isAddingItem = searchState.isAddingItem,
                            onToggleExpand = { onIntent(MealLoggerIntent.ToggleSearchResultExpanded(result)) },
                            onSelectPortion = { onIntent(MealLoggerIntent.SelectPortionOption(it)) },
                            onUpdateGrams = { onIntent(MealLoggerIntent.UpdatePortionGrams(it)) },
                            onAddClick = { onIntent(MealLoggerIntent.AddExpandedSearchResult) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFilterChipRow(
    activeFilter: SearchFilter,
    onSelectFilter: (SearchFilter) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val filters = listOf(
        SearchFilter.ALL to stringResource(Res.string.logger_search_filter_all),
        SearchFilter.HISTORY to stringResource(Res.string.logger_search_filter_history),
        SearchFilter.BASE_FOODS to stringResource(Res.string.logger_search_filter_base),
        SearchFilter.TEMPLATES to stringResource(Res.string.logger_search_filter_templates),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        filters.forEach { (filter, label) ->
            val isSelected = filter == activeFilter
            Surface(
                onClick = { onSelectFilter(filter) },
                shape = MaterialTheme.shapes.small,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) {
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
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    result: FoodSearchResult,
    expandedDraft: ExpandedPortionDraft?,
    isAddingItem: Boolean,
    onToggleExpand: () -> Unit,
    onSelectPortion: (PortionOption) -> Unit,
    onUpdateGrams: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val isExpanded = expandedDraft != null
    val previewMacros = result.macrosForGrams(result.defaultGrams)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = spacing.touchTargetMin)
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Icon(
                    imageVector = searchSourceIcon(result.source),
                    contentDescription = null,
                    tint = if (result.source == FoodSearchSource.TEMPLATE) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = result.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        if (result.source == FoodSearchSource.TEMPLATE) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = stringResource(Res.string.logger_templates_my_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = spacing.xs, vertical = 2.dp),
                                )
                            }
                        } else if (!result.subtitle.isNullOrBlank()) {
                            Text(
                                text = result.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (result.defaultGrams > 0.0) {
                            Text(
                                text = stringResource(Res.string.dashboard_meal_grams, result.defaultGrams.roundToInt()),
                                style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(
                            Res.string.dashboard_meal_kcal,
                            previewMacros.caloriesKcal.roundToInt(),
                        ),
                        style = MaterialTheme.typography.titleMedium.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            Res.string.dashboard_meal_macros_compact,
                            previewMacros.proteinG.roundToInt(),
                            previewMacros.carbsG.roundToInt(),
                            previewMacros.fatG.roundToInt(),
                        ),
                        style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Inline Quick Portion Selector
            AnimatedVisibility(visible = isExpanded) {
                if (expandedDraft != null) {
                    val gramsUnit = stringResource(Res.string.unit_grams)
                    val kcalUnit = stringResource(Res.string.unit_kcal)
                    val parsedGrams = expandedDraft.gramsInput.trim().replace(',', '.').toDoubleOrNull()
                        ?.takeIf { it.isFinite() && it >= 0.0 }
                        ?: 0.0
                    val scaled = result.macrosForGrams(parsedGrams)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = spacing.lg, end = spacing.lg, bottom = spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        if (result.portionOptions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                result.portionOptions.forEach { option ->
                                    val selected = expandedDraft.selectedOptionId == option.id
                                    Surface(
                                        onClick = { onSelectPortion(option) },
                                        shape = MaterialTheme.shapes.small,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.secondary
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
                                                text = portionOptionLabel(option),
                                                style = MaterialTheme.typography.labelLarge.withTabularFigures(),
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

                        NutriNumberField(
                            value = expandedDraft.gramsInput,
                            onValueChange = onUpdateGrams,
                            label = stringResource(Res.string.logger_search_custom_grams_label),
                            unitSuffix = gramsUnit,
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                            errorMessage = if (expandedDraft.isInvalidGrams) {
                                stringResource(Res.string.logger_search_invalid_grams)
                            } else {
                                null
                            },
                        )

                        NutriMacroSummaryRow(
                            caloriesLabel = stringResource(Res.string.macro_kcal),
                            caloriesValue = "${scaled.caloriesKcal.roundToInt()} $kcalUnit",
                            proteinLabel = stringResource(Res.string.macro_protein),
                            proteinValue = "${formatOneDecimal(scaled.proteinG)} $gramsUnit",
                            carbsLabel = stringResource(Res.string.macro_carbs),
                            carbsValue = "${formatOneDecimal(scaled.carbsG)} $gramsUnit",
                            fatLabel = stringResource(Res.string.macro_fat),
                            fatValue = "${formatOneDecimal(scaled.fatG)} $gramsUnit",
                        )

                        Spacer(modifier = Modifier.height(spacing.xs))

                        NutriPrimaryButton(
                            text = stringResource(Res.string.logger_search_add_cta),
                            onClick = onAddClick,
                            isLoading = isAddingItem,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun portionOptionLabel(option: PortionOption): String {
    val gramsInt = option.grams.roundToInt()
    val unitLabel = when (option.unit) {
        PortionUnit.PIECE -> stringResource(Res.string.logger_search_portion_piece)
        PortionUnit.SLICE -> stringResource(Res.string.logger_search_portion_slice)
        PortionUnit.TABLESPOON -> stringResource(Res.string.logger_search_portion_tbsp)
        PortionUnit.TEASPOON -> stringResource(Res.string.logger_search_portion_tsp)
        PortionUnit.CUP -> stringResource(Res.string.logger_search_portion_cup)
        PortionUnit.SERVING -> stringResource(Res.string.logger_search_portion_serving)
        PortionUnit.PACKAGE -> stringResource(Res.string.logger_search_portion_package)
        null -> null
    }
    return if (unitLabel != null) {
        stringResource(Res.string.logger_search_portion_with_grams, unitLabel, gramsInt)
    } else {
        stringResource(Res.string.dashboard_meal_grams, gramsInt)
    }
}

private fun searchSourceIcon(source: FoodSearchSource): ImageVector = when (source) {
    FoodSearchSource.HISTORY -> Icons.Rounded.History
    FoodSearchSource.BASE_FOOD -> Icons.Rounded.RestaurantMenu
    FoodSearchSource.CACHED_BARCODE -> Icons.Rounded.QrCode2
    FoodSearchSource.TEMPLATE -> Icons.Rounded.Bookmark
}

private fun formatOneDecimal(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.roundToInt().toString()
    } else {
        rounded.toString()
    }
}
