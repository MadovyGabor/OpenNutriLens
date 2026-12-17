package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.SearchScreenState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotChipRow
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.dashboard_meal_grams
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import com.mgdevlab.opennutrilens.resources.dashboard_meal_macros_compact
import com.mgdevlab.opennutrilens.resources.logger_search_added_banner
import com.mgdevlab.opennutrilens.resources.logger_search_clear_cd
import com.mgdevlab.opennutrilens.resources.logger_search_empty_cta
import com.mgdevlab.opennutrilens.resources.logger_search_empty_message
import com.mgdevlab.opennutrilens.resources.logger_search_filter_all
import com.mgdevlab.opennutrilens.resources.logger_search_filter_base
import com.mgdevlab.opennutrilens.resources.logger_search_filter_history
import com.mgdevlab.opennutrilens.resources.logger_search_filter_templates
import com.mgdevlab.opennutrilens.resources.logger_search_picker_title
import com.mgdevlab.opennutrilens.resources.logger_search_placeholder
import com.mgdevlab.opennutrilens.resources.logger_search_section_local
import com.mgdevlab.opennutrilens.resources.logger_search_section_popular
import com.mgdevlab.opennutrilens.resources.logger_search_section_recent
import com.mgdevlab.opennutrilens.resources.logger_search_session_added
import com.mgdevlab.opennutrilens.resources.logger_search_title
import com.mgdevlab.opennutrilens.resources.logger_templates_my_badge
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen offline Search screen (step 1 of 2-step Search -> Food Detail).
 * Supports both normal meal logging and `pickerMode` for `TemplateComposerScreen`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodSearchScreen(
    selectedSlot: MealSlot,
    searchState: SearchScreenState,
    onIntent: (MealLoggerIntent) -> Unit,
    onSelectFood: (FoodSearchResult) -> Unit,
    onSwitchToManual: () -> Unit,
    onBack: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Text(
                            text = stringResource(
                                if (searchState.isPickerMode) {
                                    Res.string.logger_search_picker_title
                                } else {
                                    Res.string.logger_search_title
                                },
                            ),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (!searchState.isPickerMode && searchState.sessionAddedCount > 0) {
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
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            if (!searchState.isPickerMode) {
                MealSlotChipRow(
                    selectedSlot = selectedSlot,
                    onSelectSlot = { onIntent(MealLoggerIntent.SelectSlot(it)) },
                )
            }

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

            SearchFilterChipRow(
                searchState = searchState,
                onSelectFilter = { onIntent(MealLoggerIntent.SelectSearchFilter(it)) },
            )

            AnimatedVisibility(
                visible = !searchState.isPickerMode && searchState.lastAddedName != null,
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
                    if (!searchState.isPickerMode) {
                        NutriSecondaryButton(
                            text = stringResource(Res.string.logger_search_empty_cta),
                            onClick = onSwitchToManual,
                        )
                    }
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
                        val headerRes = when {
                            searchState.isShowingRecentEmptyState -> Res.string.logger_search_section_recent
                            searchState.isShowingPopularFallback -> Res.string.logger_search_section_popular
                            else -> Res.string.logger_search_section_local
                        }
                        Text(
                            text = stringResource(headerRes).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = spacing.xs),
                        )
                    }

                    items(
                        items = searchState.localResults,
                        key = { it.id },
                    ) { result ->
                        SearchResultRowCard(
                            result = result,
                            onClick = { onSelectFood(result) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFilterChipRow(
    searchState: SearchScreenState,
    onSelectFilter: (SearchFilter) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val isQueryBlank = searchState.query.isBlank()
    val filters = buildList {
        add(SearchFilter.ALL to stringResource(Res.string.logger_search_filter_all))
        if (searchState.hasHistory || !isQueryBlank) {
            add(SearchFilter.HISTORY to stringResource(Res.string.logger_search_filter_history))
        }
        add(SearchFilter.BASE_FOODS to stringResource(Res.string.logger_search_filter_base))
        if (!searchState.isPickerMode && (searchState.hasTemplates || !isQueryBlank)) {
            add(SearchFilter.TEMPLATES to stringResource(Res.string.logger_search_filter_templates))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        filters.forEach { (filter, label) ->
            val isSelected = filter == searchState.activeFilter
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
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRowCard(
    result: FoodSearchResult,
    onClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val previewMacros = result.macrosForGrams(result.defaultGrams)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.touchTargetMin)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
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

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun searchSourceIcon(source: FoodSearchSource): ImageVector = when (source) {
    FoodSearchSource.HISTORY -> Icons.Rounded.History
    FoodSearchSource.BASE_FOOD -> Icons.Rounded.RestaurantMenu
    FoodSearchSource.CACHED_BARCODE -> Icons.Rounded.QrCode2
    FoodSearchSource.TEMPLATE -> Icons.Rounded.Bookmark
}
