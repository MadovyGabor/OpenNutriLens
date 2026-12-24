package com.mgdevlab.opennutrilens.features.meallogger.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.mgdevlab.opennutrilens.features.meallogger.domain.BaseFoodCategory
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource

/**
 * Shared icon mapping for [FoodSearchResult] used across both `FoodSearchScreen` and
 * `FoodDetailScreen` so category and source icons stay visually consistent.
 */
internal fun foodCategoryOrSourceIcon(result: FoodSearchResult): ImageVector {
    return when {
        result.source == FoodSearchSource.TEMPLATE -> Icons.Rounded.Bookmark
        result.source == FoodSearchSource.CACHED_BARCODE ||
            result.source == FoodSearchSource.ONLINE_OPEN_FOOD_FACTS -> Icons.Rounded.QrCode2
        result.source == FoodSearchSource.HISTORY && result.category == null -> Icons.Rounded.History
        else -> when {
            result.isLiquid && result.category == BaseFoodCategory.DAIRY_EGGS -> Icons.Rounded.LocalDrink
            result.isLiquid && result.category == BaseFoodCategory.FATS_NUTS_SEEDS -> Icons.Rounded.WaterDrop
            result.isLiquid -> Icons.Rounded.LocalCafe
            else -> when (result.category) {
                BaseFoodCategory.BAKERY_GRAINS -> Icons.Rounded.BakeryDining
                BaseFoodCategory.MEAT_POULTRY_FISH -> Icons.Rounded.SetMeal
                BaseFoodCategory.DAIRY_EGGS -> Icons.Rounded.Egg
                BaseFoodCategory.VEGETABLES_LEGUMES -> Icons.Rounded.Eco
                BaseFoodCategory.FRUITS -> Icons.Rounded.LocalFlorist
                BaseFoodCategory.FATS_NUTS_SEEDS -> Icons.Rounded.WaterDrop
                BaseFoodCategory.SWEETS_BEVERAGES_OTHER -> Icons.Rounded.Restaurant
                null -> Icons.Rounded.RestaurantMenu
            }
        }
    }
}

/**
 * Theme-token badge `(containerColor, iconTint)` pairing for [FoodSearchResult] icons so food
 * categories are scannable at a glance without hardcoded hex colors.
 */
@Composable
internal fun foodCategoryBadgeColors(result: FoodSearchResult): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when {
        result.source == FoodSearchSource.TEMPLATE -> scheme.secondaryContainer to scheme.secondary
        result.source == FoodSearchSource.HISTORY && result.category == null ->
            scheme.primaryContainer.copy(alpha = 0.55f) to scheme.primary
        result.source == FoodSearchSource.CACHED_BARCODE ||
            result.source == FoodSearchSource.ONLINE_OPEN_FOOD_FACTS -> scheme.surfaceContainerHigh to scheme.secondary
        else -> when (result.category) {
            BaseFoodCategory.BAKERY_GRAINS -> scheme.tertiaryContainer.copy(alpha = 0.55f) to scheme.onTertiaryContainer
            BaseFoodCategory.MEAT_POULTRY_FISH -> scheme.primaryContainer.copy(alpha = 0.45f) to scheme.primary
            BaseFoodCategory.DAIRY_EGGS -> scheme.secondaryContainer.copy(alpha = 0.5f) to scheme.onSecondaryContainer
            BaseFoodCategory.VEGETABLES_LEGUMES,
            BaseFoodCategory.FRUITS,
            -> scheme.secondaryContainer.copy(alpha = 0.65f) to scheme.secondary
            BaseFoodCategory.FATS_NUTS_SEEDS -> scheme.tertiaryContainer.copy(alpha = 0.45f) to scheme.onTertiaryContainer
            BaseFoodCategory.SWEETS_BEVERAGES_OTHER,
            null,
            -> scheme.surfaceContainerHigh to scheme.onSurfaceVariant
        }
    }
}
