package com.mgdevlab.opennutrilens.features.meallogger.presentation.components

import androidx.compose.runtime.Composable
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ActiveLoggerSheet
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerState

/**
 * Stateless host rendering whichever single focused logging bottom sheet is active in [state].
 */
@Composable
fun MealLoggerSheetHost(
    state: MealLoggerState,
    onIntent: (MealLoggerIntent) -> Unit,
) {
    when (state.activeSheet) {
        ActiveLoggerSheet.SEARCH -> SearchMealSheet(
            selectedSlot = state.selectedSlot,
            searchState = state.search,
            onIntent = onIntent,
        )
        ActiveLoggerSheet.MANUAL -> ManualMealSheet(
            selectedSlot = state.selectedSlot,
            manualState = state.manual,
            onIntent = onIntent,
        )
        ActiveLoggerSheet.TEMPLATES -> TemplatesMealSheet(
            selectedSlot = state.selectedSlot,
            templatesState = state.templates,
            onIntent = onIntent,
        )
        ActiveLoggerSheet.COMING_SOON_AI -> ComingSoonLoggerSheet(
            isAiMode = true,
            onDismiss = { onIntent(MealLoggerIntent.Dismiss) },
        )
        ActiveLoggerSheet.COMING_SOON_BARCODE -> ComingSoonLoggerSheet(
            isAiMode = false,
            onDismiss = { onIntent(MealLoggerIntent.Dismiss) },
        )
        null -> Unit
    }
}
