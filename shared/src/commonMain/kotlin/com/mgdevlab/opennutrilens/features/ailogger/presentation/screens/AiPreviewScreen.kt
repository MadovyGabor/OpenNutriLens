package com.mgdevlab.opennutrilens.features.ailogger.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.platform.SpeechInputError
import com.mgdevlab.opennutrilens.core.platform.rememberSpeechInputLauncher
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AddItemMode
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerIntent
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerMessage
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerState
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.AiConfidenceBadge
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.AiHiddenFatSection
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.AiIngredientRow
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.AiRefinementBar
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.MealPhotoImage
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.formatCompactNumber
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.parseDecimalInput
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.sanitizeDecimalInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotDropdown
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_add_confirm
import com.mgdevlab.opennutrilens.resources.ai_logger_add_hidden_fat_title
import com.mgdevlab.opennutrilens.resources.ai_logger_add_ingredient
import com.mgdevlab.opennutrilens.resources.ai_logger_add_item_title
import com.mgdevlab.opennutrilens.resources.ai_logger_back_to_search
import com.mgdevlab.opennutrilens.resources.ai_logger_ingredients_title
import com.mgdevlab.opennutrilens.resources.ai_logger_item_name_placeholder
import com.mgdevlab.opennutrilens.resources.ai_logger_manual_entry_cta
import com.mgdevlab.opennutrilens.resources.ai_logger_meal_name_placeholder
import com.mgdevlab.opennutrilens.resources.ai_logger_photo_section_title
import com.mgdevlab.opennutrilens.resources.ai_logger_preview_title
import com.mgdevlab.opennutrilens.resources.ai_logger_reanalyze_complex
import com.mgdevlab.opennutrilens.resources.ai_logger_reanalyze_complex_low_hint
import com.mgdevlab.opennutrilens.resources.ai_logger_save_as_template
import com.mgdevlab.opennutrilens.resources.ai_logger_save_meal
import com.mgdevlab.opennutrilens.resources.ai_logger_search_empty
import com.mgdevlab.opennutrilens.resources.ai_logger_search_food_placeholder
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Screen 2 — Mobbin-inspired AI Meal Breakdown combining a compact photo + confidence hero card,
 * Cal AI-inspired calories + 3 equal macro mini-cards with segmented bar, airy ingredient rows,
 * Search-first add sheet, hidden-fat section, and clearly labeled refinement bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPreviewScreen(
    state: AiLoggerState,
    onIntent: (AiLoggerIntent) -> Unit,
    onPlatformMessage: (AiLoggerMessage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)
    val draft = state.draft

    val speechLauncher = rememberSpeechInputLauncher(
        onResult = { transcript -> onIntent(AiLoggerIntent.AppendDictatedRefinement(transcript)) },
        onError = { error ->
            when (error) {
                SpeechInputError.NOT_AVAILABLE -> onPlatformMessage(AiLoggerMessage.SPEECH_UNAVAILABLE)
                SpeechInputError.NO_MATCH,
                SpeechInputError.FAILED,
                -> onPlatformMessage(AiLoggerMessage.SPEECH_NO_MATCH)
            }
        },
    )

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
                        text = stringResource(Res.string.ai_logger_preview_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    MealSlotDropdown(
                        selectedSlot = state.selectedSlot,
                        onSelectSlot = { onIntent(AiLoggerIntent.SelectSlot(it)) },
                        modifier = Modifier.padding(end = spacing.sm),
                    )
                },
            )
        },
        bottomBar = {
            if (draft != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    )
                    AiRefinementBar(
                        value = state.refinementInput,
                        isRefining = state.isRefining,
                        canSubmit = state.canSubmitRefinement,
                        isSpeechAvailable = speechLauncher.isAvailable,
                        onValueChange = { onIntent(AiLoggerIntent.UpdateRefinementInput(it)) },
                        onMicClick = { speechLauncher.launch(state.effectiveDictationLanguageTag) },
                        onSubmit = { onIntent(AiLoggerIntent.SubmitRefinement) },
                    )
                    NutriBottomActionBar {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = spacing.touchTargetMin)
                                .clickable(enabled = !state.isSaving) {
                                    onIntent(AiLoggerIntent.ToggleSaveAsTemplate)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Checkbox(
                                checked = state.saveAsTemplate,
                                onCheckedChange = { onIntent(AiLoggerIntent.ToggleSaveAsTemplate) },
                                enabled = !state.isSaving,
                            )
                            Text(
                                text = stringResource(Res.string.ai_logger_save_as_template),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        NutriPrimaryButton(
                            text = stringResource(Res.string.ai_logger_save_meal),
                            onClick = { onIntent(AiLoggerIntent.SaveMeal) },
                            enabled = state.canSave,
                            isLoading = state.isSaving,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        if (draft == null) {
            return@Scaffold
        }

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
            // 1. Compact Hero Card: square thumbnail + overlaid confidence + editable name + Complex escalation
            item(key = "hero") {
                NutriHeroCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        val photoPath = state.attachedPhotoPath
                        if (!photoPath.isNullOrBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(MaterialTheme.shapes.medium),
                                ) {
                                    MealPhotoImage(
                                        relativePath = photoPath,
                                        contentDescription = stringResource(Res.string.ai_logger_photo_section_title),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    AiConfidenceBadge(
                                        confidence = draft.confidence,
                                        compact = true,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(spacing.xs),
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                                ) {
                                    NutriTonalTextField(
                                        value = draft.mealName,
                                        onValueChange = { onIntent(AiLoggerIntent.UpdateMealName(it)) },
                                        placeholder = stringResource(Res.string.ai_logger_meal_name_placeholder),
                                        imeAction = ImeAction.Done,
                                    )
                                    if (!draft.assumptions.isNullOrBlank()) {
                                        Text(
                                            text = draft.assumptions,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                NutriTonalTextField(
                                    value = draft.mealName,
                                    onValueChange = { onIntent(AiLoggerIntent.UpdateMealName(it)) },
                                    placeholder = stringResource(Res.string.ai_logger_meal_name_placeholder),
                                    imeAction = ImeAction.Done,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                ) {
                                    AiConfidenceBadge(confidence = draft.confidence)
                                }
                                if (!draft.assumptions.isNullOrBlank()) {
                                    Text(
                                        text = draft.assumptions,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Re-analyze with Complex right below the hero when not already on Complex
                        if (state.showReanalyzeWithComplex) {
                            if (draft.confidence == AiConfidence.LOW) {
                                Surface(
                                    onClick = {
                                        if (!state.isReanalyzingWithComplex && !state.isRefining) {
                                            onIntent(AiLoggerIntent.ReanalyzeWithComplex)
                                        }
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    color = statusColors.errorContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = spacing.touchTargetMin),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    ) {
                                        if (state.isReanalyzingWithComplex) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = statusColors.onErrorContainer,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = statusColors.onErrorContainer,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.ai_logger_reanalyze_complex),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = statusColors.onErrorContainer,
                                            )
                                            Text(
                                                text = stringResource(Res.string.ai_logger_reanalyze_complex_low_hint),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColors.onErrorContainer,
                                                maxLines = 2,
                                            )
                                        }
                                    }
                                }
                            } else {
                                NutriSecondaryButton(
                                    text = stringResource(Res.string.ai_logger_reanalyze_complex),
                                    onClick = { onIntent(AiLoggerIntent.ReanalyzeWithComplex) },
                                    isLoading = state.isReanalyzingWithComplex,
                                    enabled = !state.isRefining,
                                    leadingIcon = Icons.Rounded.AutoAwesome,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            // 2. Cal AI + BitePal inspired Calories & 3 Macro Mini-Cards
            item(key = "macro_summary") {
                MacroBreakdownSummaryCard(
                    caloriesKcal = draft.totalCaloriesKcal,
                    proteinG = draft.totalProteinG,
                    carbsG = draft.totalCarbsG,
                    fatG = draft.totalFatG,
                    totalGrams = draft.totalGrams,
                    kcalUnit = kcalUnit,
                    gramsUnit = gramsUnit,
                )
            }

            // 3. Preview error banner (preserves draft)
            val previewError = state.previewError
            if (previewError != null) {
                item(key = "preview_error") {
                    AiErrorBanner(
                        error = previewError,
                        onRetry = {
                            if (state.refinementInput.isNotBlank()) {
                                onIntent(AiLoggerIntent.SubmitRefinement)
                            } else {
                                onIntent(AiLoggerIntent.ReanalyzeWithComplex)
                            }
                        },
                        onOpenSettings = { onIntent(AiLoggerIntent.OpenAiSettings) },
                    )
                }
            }

            // 4. Ingredients header + Search-first "+ Add" action
            item(key = "ingredients_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.ai_logger_ingredients_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    NutriTextAction(
                        text = stringResource(Res.string.ai_logger_add_ingredient),
                        onClick = { onIntent(AiLoggerIntent.OpenAddItem(isHiddenFat = false)) },
                        leadingIcon = Icons.Rounded.Add,
                    )
                }
            }

            items(
                items = draft.items,
                key = { "item_${it.id}" },
            ) { item ->
                AiIngredientRow(
                    item = item,
                    isExpanded = state.expandedItemId == item.id,
                    onToggleExpand = { onIntent(AiLoggerIntent.ToggleItemMacroOverrideExpanded(item.id)) },
                    onGramsChange = { raw -> onIntent(AiLoggerIntent.UpdateItemGrams(item.id, raw)) },
                    onManualMacrosChange = { kcal, p, c, f ->
                        onIntent(
                            AiLoggerIntent.UpdateItemManualMacros(
                                itemId = item.id,
                                calories = kcal,
                                protein = p,
                                carbs = c,
                                fat = f,
                            ),
                        )
                    },
                    onResetOverride = { onIntent(AiLoggerIntent.ResetItemMacroOverride(item.id)) },
                    onDelete = { onIntent(AiLoggerIntent.DeleteItem(item.id)) },
                )
            }

            // 5. Dedicated Hidden Fat / Cooking Oil section
            item(key = "hidden_fats") {
                AiHiddenFatSection(
                    hiddenFats = draft.hiddenFats,
                    onGramsChange = { id, raw -> onIntent(AiLoggerIntent.UpdateItemGrams(id, raw)) },
                    onDeleteItem = { id -> onIntent(AiLoggerIntent.DeleteItem(id)) },
                    onAddHiddenFat = { onIntent(AiLoggerIntent.OpenAddItem(isHiddenFat = true)) },
                )
            }
        }
    }

    // 6. Search-first Add Ingredient / Hidden Fat ModalBottomSheet (with Manual entry toggle)
    val addMode = state.addingItemMode
    if (addMode != null) {
        AddAiIngredientSheet(
            isHiddenFat = addMode == AddItemMode.HIDDEN_FAT,
            query = state.ingredientSearchQuery,
            results = state.ingredientSearchResults,
            showManualForm = state.isManualAddFormVisible,
            onQueryChange = { onIntent(AiLoggerIntent.UpdateIngredientSearchQuery(it)) },
            onSelectResult = { result ->
                onIntent(AiLoggerIntent.AddIngredientFromSearch(result, result.defaultGrams))
            },
            onShowManualForm = { onIntent(AiLoggerIntent.ShowManualAddForm) },
            onHideManualForm = { onIntent(AiLoggerIntent.HideManualAddForm) },
            onDismiss = { onIntent(AiLoggerIntent.DismissAddItem) },
            onConfirmManual = { name, grams, kcal, p, c, f ->
                onIntent(
                    AiLoggerIntent.ConfirmAddItem(
                        name = name,
                        grams = grams,
                        calories = kcal,
                        protein = p,
                        carbs = c,
                        fat = f,
                        isHiddenFat = addMode == AddItemMode.HIDDEN_FAT,
                    ),
                )
            },
        )
    }
}

@Composable
private fun MacroBreakdownSummaryCard(
    caloriesKcal: Double,
    proteinG: Double,
    carbsG: Double,
    fatG: Double,
    totalGrams: Double,
    kcalUnit: String,
    gramsUnit: String,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors

    val pKcal = (proteinG * 4.0).coerceAtLeast(0.0)
    val cKcal = (carbsG * 4.0).coerceAtLeast(0.0)
    val fKcal = (fatG * 9.0).coerceAtLeast(0.0)
    val macroSum = (pKcal + cKcal + fKcal).takeIf { it > 0.0 } ?: 1.0
    val pWeight = (pKcal / macroSum).toFloat().coerceAtLeast(0f)
    val cWeight = (cKcal / macroSum).toFloat().coerceAtLeast(0f)
    val fWeight = (fKcal / macroSum).toFloat().coerceAtLeast(0f)

    NutriSectionCard(
        contentPadding = PaddingValues(spacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = caloriesKcal.roundToInt().toString(),
                        style = MaterialTheme.typography.displaySmall
                            .copy(fontWeight = FontWeight.Bold)
                            .withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = kcalUnit,
                        style = MaterialTheme.typography.titleMedium,
                        color = macroColors.calories,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = "${totalGrams.roundToInt()} $gramsUnit",
                        style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
                    )
                }
            }

            // Slim segmented macro bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (pWeight > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(pWeight)
                            .fillMaxHeight()
                            .background(macroColors.protein),
                    )
                }
                if (cWeight > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(cWeight)
                            .fillMaxHeight()
                            .background(macroColors.carbs),
                    )
                }
                if (fWeight > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(fWeight)
                            .fillMaxHeight()
                            .background(macroColors.fat),
                    )
                }
            }

            // 3 equal-width macro mini-cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                MacroMiniStatCard(
                    label = stringResource(Res.string.macro_protein_title),
                    value = "${formatCompactNumber(proteinG)} $gramsUnit",
                    dotColor = macroColors.protein,
                    modifier = Modifier.weight(1f),
                )
                MacroMiniStatCard(
                    label = stringResource(Res.string.macro_carbs_title),
                    value = "${formatCompactNumber(carbsG)} $gramsUnit",
                    dotColor = macroColors.carbs,
                    modifier = Modifier.weight(1f),
                )
                MacroMiniStatCard(
                    label = stringResource(Res.string.macro_fat_title),
                    value = "${formatCompactNumber(fatG)} $gramsUnit",
                    dotColor = macroColors.fat,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MacroMiniStatCard(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(dotColor, CircleShape),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium
                    .copy(fontWeight = FontWeight.SemiBold)
                    .withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAiIngredientSheet(
    isHiddenFat: Boolean,
    query: String,
    results: List<FoodSearchResult>,
    showManualForm: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectResult: (FoodSearchResult) -> Unit,
    onShowManualForm: () -> Unit,
    onHideManualForm: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmManual: (name: String, grams: Double, kcal: Double?, p: Double, c: Double, f: Double) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    var name by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf(if (isHiddenFat) "10" else "100") }
    var proteinText by remember { mutableStateOf("0") }
    var carbsText by remember { mutableStateOf("0") }
    var fatText by remember { mutableStateOf(if (isHiddenFat) "10" else "0") }

    val parsedP = parseDecimalInput(proteinText) ?: 0.0
    val parsedC = parseDecimalInput(carbsText) ?: 0.0
    val parsedF = parseDecimalInput(fatText) ?: 0.0
    val autoKcal = MacroCalculator.autoCaloriesKcal(parsedP, parsedC, parsedF)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (isHiddenFat) {
                            Res.string.ai_logger_add_hidden_fat_title
                        } else {
                            Res.string.ai_logger_add_item_title
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                NutriTextAction(
                    text = stringResource(
                        if (showManualForm) {
                            Res.string.ai_logger_back_to_search
                        } else {
                            Res.string.ai_logger_manual_entry_cta
                        },
                    ),
                    onClick = if (showManualForm) onHideManualForm else onShowManualForm,
                    leadingIcon = if (showManualForm) Icons.Rounded.Search else Icons.Rounded.Edit,
                )
            }

            if (!showManualForm) {
                NutriTonalTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = stringResource(Res.string.ai_logger_search_food_placeholder),
                    imeAction = ImeAction.Search,
                )

                if (results.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Text(
                            text = stringResource(Res.string.ai_logger_search_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        NutriSecondaryButton(
                            text = stringResource(Res.string.ai_logger_manual_entry_cta),
                            onClick = onShowManualForm,
                            leadingIcon = Icons.Rounded.Edit,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        items(
                            items = results,
                            key = { it.id },
                        ) { item ->
                            val macros = item.macrosForGrams(item.defaultGrams)
                            Surface(
                                onClick = { onSelectResult(item) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = spacing.touchTargetMin),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${macros.grams.roundToInt()} $gramsUnit · ${macros.caloriesKcal.roundToInt()} $kcalUnit",
                                            style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(Res.string.ai_logger_add_confirm),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                NutriTonalTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = stringResource(Res.string.ai_logger_item_name_placeholder),
                    imeAction = ImeAction.Next,
                )
                NutriNumberField(
                    value = gramsText,
                    onValueChange = { gramsText = sanitizeDecimalInput(it) },
                    label = stringResource(Res.string.unit_grams),
                    unitSuffix = gramsUnit,
                    keyboardType = KeyboardType.Decimal,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    NutriNumberField(
                        value = proteinText,
                        onValueChange = { proteinText = sanitizeDecimalInput(it) },
                        label = stringResource(Res.string.macro_protein_title),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    NutriNumberField(
                        value = carbsText,
                        onValueChange = { carbsText = sanitizeDecimalInput(it) },
                        label = stringResource(Res.string.macro_carbs_title),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                }
                NutriNumberField(
                    value = fatText,
                    onValueChange = { fatText = sanitizeDecimalInput(it) },
                    label = stringResource(Res.string.macro_fat_title),
                    unitSuffix = gramsUnit,
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                )
                Text(
                    text = "${autoKcal.roundToInt()} $kcalUnit",
                    style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NutriPrimaryButton(
                    text = stringResource(Res.string.ai_logger_add_confirm),
                    onClick = {
                        val grams = parseDecimalInput(gramsText) ?: 0.0
                        onConfirmManual(name, grams, null, parsedP, parsedC, parsedF)
                    },
                    enabled = name.trim().isNotEmpty() && (parseDecimalInput(gramsText) ?: -1.0) >= 0.0,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
