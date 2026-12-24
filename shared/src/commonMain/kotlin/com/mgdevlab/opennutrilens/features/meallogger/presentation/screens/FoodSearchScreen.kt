package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSearchField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.presentation.components.ProductThumbnail
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.OnlineSearchState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.SearchScreenState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.foodCategoryBadgeColors
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.foodCategoryOrSourceIcon
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.barcode_search_online_empty
import com.mgdevlab.opennutrilens.resources.barcode_search_online_error
import com.mgdevlab.opennutrilens.resources.barcode_search_online_loading
import com.mgdevlab.opennutrilens.resources.barcode_search_online_offline
import com.mgdevlab.opennutrilens.resources.barcode_search_online_section
import com.mgdevlab.opennutrilens.resources.barcode_try_again
import com.mgdevlab.opennutrilens.resources.dashboard_meal_grams
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import com.mgdevlab.opennutrilens.resources.dashboard_meal_macros_compact
import com.mgdevlab.opennutrilens.resources.logger_search_clear_cd
import com.mgdevlab.opennutrilens.resources.logger_search_empty_cta
import com.mgdevlab.opennutrilens.resources.logger_search_empty_message
import com.mgdevlab.opennutrilens.resources.logger_search_filter_all
import com.mgdevlab.opennutrilens.resources.logger_search_filter_base
import com.mgdevlab.opennutrilens.resources.logger_search_filter_history
import com.mgdevlab.opennutrilens.resources.logger_search_filter_templates
import com.mgdevlab.opennutrilens.resources.logger_search_per_100g_unit
import com.mgdevlab.opennutrilens.resources.logger_search_per_100ml_unit
import com.mgdevlab.opennutrilens.resources.logger_search_picker_title
import com.mgdevlab.opennutrilens.resources.logger_search_placeholder
import com.mgdevlab.opennutrilens.resources.logger_search_section_local
import com.mgdevlab.opennutrilens.resources.logger_search_section_popular
import com.mgdevlab.opennutrilens.resources.logger_search_section_recent
import com.mgdevlab.opennutrilens.resources.logger_templates_my_badge
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen offline Search screen (step 1 of 2-step Search -> Food Detail).
 * Features a clean TopAppBar search pill, 4 filter chips (`All | History | Base | Templates`),
 * sectioned `RECENT` + `POPULAR STAPLES` blank-query feed, and calm scannable rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodSearchScreen(
    searchState: SearchScreenState,
    onIntent: (MealLoggerIntent) -> Unit,
    onSelectFood: (FoodSearchResult) -> Unit,
    onSwitchToManual: () -> Unit,
    onBack: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val isBlankAllView = searchState.query.isBlank() && searchState.activeFilter == SearchFilter.ALL

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    NutriSearchField(
                        query = searchState.query,
                        placeholder = stringResource(
                            if (searchState.isPickerMode) {
                                Res.string.logger_search_picker_title
                            } else {
                                Res.string.logger_search_placeholder
                            },
                        ),
                        clearContentDescription = stringResource(Res.string.logger_search_clear_cd),
                        onQueryChange = { onIntent(MealLoggerIntent.UpdateSearchQuery(it)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = spacing.md),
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
                actions = {},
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
                .imePadding(),
        ) {
            SearchFilterPillRow(
                searchState = searchState,
                onSelectFilter = { onIntent(MealLoggerIntent.SelectSearchFilter(it)) },
                modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.xs),
            )

            if (searchState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (searchState.localResults.isEmpty() && searchState.onlineSearch is OnlineSearchState.Idle) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = spacing.lg, vertical = spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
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
                ) {
                    if (isBlankAllView) {
                        if (searchState.recentHistoryResults.isNotEmpty()) {
                            item(key = "header_recent") {
                                NutriSectionHeader(
                                    title = stringResource(Res.string.logger_search_section_recent),
                                    modifier = Modifier.padding(
                                        horizontal = spacing.lg,
                                        vertical = spacing.sm,
                                    ),
                                )
                            }
                            itemsIndexed(
                                items = searchState.recentHistoryResults,
                                key = { _, item -> "recent_${item.id}" },
                            ) { index, result ->
                                SearchResultRow(
                                    result = result,
                                    onClick = { onSelectFood(result) },
                                )
                                if (index < searchState.recentHistoryResults.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.padding(start = 72.dp, end = spacing.lg),
                                    )
                                }
                            }
                        }
                        if (searchState.popularBaseResults.isNotEmpty()) {
                            item(key = "header_popular") {
                                NutriSectionHeader(
                                    title = stringResource(Res.string.logger_search_section_popular),
                                    modifier = Modifier.padding(
                                        start = spacing.lg,
                                        end = spacing.lg,
                                        top = if (searchState.recentHistoryResults.isNotEmpty()) spacing.lg else spacing.sm,
                                        bottom = spacing.sm,
                                    ),
                                )
                            }
                            itemsIndexed(
                                items = searchState.popularBaseResults,
                                key = { _, item -> "popular_${item.id}" },
                            ) { index, result ->
                                SearchResultRow(
                                    result = result,
                                    onClick = { onSelectFood(result) },
                                )
                                if (index < searchState.popularBaseResults.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.padding(start = 72.dp, end = spacing.lg),
                                    )
                                }
                            }
                        }
                    } else {
                        if (searchState.localResults.isNotEmpty()) {
                            if (searchState.query.isNotBlank()) {
                                item(key = "header_local") {
                                    NutriSectionHeader(
                                        title = stringResource(Res.string.logger_search_section_local),
                                        modifier = Modifier.padding(
                                            horizontal = spacing.lg,
                                            vertical = spacing.sm,
                                        ),
                                    )
                                }
                            }
                            itemsIndexed(
                                items = searchState.localResults,
                                key = { _, item -> item.id },
                            ) { index, result ->
                                SearchResultRow(
                                    result = result,
                                    onClick = { onSelectFood(result) },
                                )
                                if (index < searchState.localResults.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.padding(start = 72.dp, end = spacing.lg),
                                    )
                                }
                            }
                        }
                    }

                    // Online Open Food Facts results appended below local results
                    val online = searchState.onlineSearch
                    if (online !is OnlineSearchState.Idle) {
                        item(key = "header_online") {
                            NutriSectionHeader(
                                title = stringResource(Res.string.barcode_search_online_section),
                                modifier = Modifier.padding(
                                    start = spacing.lg,
                                    end = spacing.lg,
                                    top = if (searchState.localResults.isNotEmpty()) spacing.lg else spacing.sm,
                                    bottom = spacing.sm,
                                ),
                            )
                        }
                        when (online) {
                            OnlineSearchState.Loading -> {
                                item(key = "online_loading") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 56.dp)
                                            .padding(horizontal = spacing.lg, vertical = spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                                    ) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringResource(Res.string.barcode_search_online_loading),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            is OnlineSearchState.Success -> {
                                itemsIndexed(
                                    items = online.results,
                                    key = { _, item -> "online_${item.id}" },
                                ) { index, result ->
                                    SearchResultRow(
                                        result = result,
                                        onClick = { onSelectFood(result) },
                                    )
                                    if (index < online.results.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            modifier = Modifier.padding(start = 72.dp, end = spacing.lg),
                                        )
                                    }
                                }
                            }
                            OnlineSearchState.Empty -> {
                                item(key = "online_empty") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                                        horizontalAlignment = if (searchState.localResults.isEmpty()) {
                                            Alignment.CenterHorizontally
                                        } else {
                                            Alignment.Start
                                        },
                                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (searchState.localResults.isEmpty()) {
                                                    Res.string.logger_search_empty_message
                                                } else {
                                                    Res.string.barcode_search_online_empty
                                                },
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (searchState.localResults.isEmpty() && !searchState.isPickerMode) {
                                            NutriSecondaryButton(
                                                text = stringResource(Res.string.logger_search_empty_cta),
                                                onClick = onSwitchToManual,
                                            )
                                        }
                                    }
                                }
                            }
                            is OnlineSearchState.Error -> {
                                item(key = "online_error") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 56.dp)
                                            .padding(horizontal = spacing.lg, vertical = spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringResource(
                                                if (online.isOffline) {
                                                    Res.string.barcode_search_online_offline
                                                } else {
                                                    Res.string.barcode_search_online_error
                                                },
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        NutriTextAction(
                                            text = stringResource(Res.string.barcode_try_again),
                                            onClick = { onIntent(MealLoggerIntent.RetryOnlineSearch) },
                                        )
                                    }
                                }
                            }
                            OnlineSearchState.Idle -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFilterPillRow(
    searchState: SearchScreenState,
    onSelectFilter: (SearchFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val filters = buildList {
        add(SearchFilter.ALL to stringResource(Res.string.logger_search_filter_all))
        add(SearchFilter.HISTORY to stringResource(Res.string.logger_search_filter_history))
        add(SearchFilter.BASE_FOODS to stringResource(Res.string.logger_search_filter_base))
        if (!searchState.isPickerMode) {
            add(SearchFilter.TEMPLATES to stringResource(Res.string.logger_search_filter_templates))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        filters.forEach { (filter, label) ->
            val isSelected = filter == searchState.activeFilter
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = spacing.touchTargetMin)
                    .clickable(onClick = { onSelectFilter(filter) }),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = if (isSelected) {
                        null
                    } else {
                        BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        )
                    },
                    modifier = Modifier.height(36.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = spacing.lg),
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
}

@Composable
private fun SearchResultRow(
    result: FoodSearchResult,
    onClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val isTemplate = result.source == FoodSearchSource.TEMPLATE
    val hasDirectTotals = result.directTotalCaloriesKcal != null
    val (badgeContainer, badgeTint) = foodCategoryBadgeColors(result)

    val trailingKcal: Int
    val trailingUnitLabel: String?
    val macroSummary: String

    when {
        isTemplate -> {
            val totalMacros = result.macrosForGrams(result.defaultGrams)
            trailingKcal = totalMacros.caloriesKcal.roundToInt()
            trailingUnitLabel = if (result.defaultGrams > 0.0) {
                stringResource(Res.string.dashboard_meal_grams, result.defaultGrams.roundToInt())
            } else {
                null
            }
            macroSummary = stringResource(
                Res.string.dashboard_meal_macros_compact,
                totalMacros.proteinG.roundToInt(),
                totalMacros.carbsG.roundToInt(),
                totalMacros.fatG.roundToInt(),
            )
        }
        hasDirectTotals -> {
            val totalMacros = result.macrosForGrams(result.defaultGrams)
            trailingKcal = totalMacros.caloriesKcal.roundToInt()
            trailingUnitLabel = null
            macroSummary = stringResource(
                Res.string.dashboard_meal_macros_compact,
                totalMacros.proteinG.roundToInt(),
                totalMacros.carbsG.roundToInt(),
                totalMacros.fatG.roundToInt(),
            )
        }
        else -> {
            trailingKcal = result.caloriesPer100g.roundToInt()
            trailingUnitLabel = stringResource(
                if (result.isLiquid) {
                    Res.string.logger_search_per_100ml_unit
                } else {
                    Res.string.logger_search_per_100g_unit
                },
            )
            macroSummary = stringResource(
                Res.string.dashboard_meal_macros_compact,
                result.proteinPer100g.roundToInt(),
                result.carbsPer100g.roundToInt(),
                result.fatPer100g.roundToInt(),
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        ProductThumbnail(
            localImagePath = result.localImagePath,
            remoteImageUrl = result.imageUrl,
            fallbackIcon = foodCategoryOrSourceIcon(result),
            fallbackContainerColor = badgeContainer,
            fallbackIconTint = badgeTint,
            shape = MaterialTheme.shapes.small,
            fallbackIconSize = 22.dp,
            modifier = Modifier.size(44.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (isTemplate) spacing.xs else 2.dp),
        ) {
            Text(
                text = result.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isTemplate) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(Res.string.logger_templates_my_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = spacing.xs, vertical = 2.dp),
                    )
                }
                Text(
                    text = macroSummary,
                    style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    if (!result.subtitle.isNullOrBlank()) {
                        Text(
                            text = result.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = macroSummary,
                        style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(Res.string.dashboard_meal_kcal, trailingKcal),
                style = MaterialTheme.typography.titleMedium.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (trailingUnitLabel != null) {
                Text(
                    text = trailingUnitLabel,
                    style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
