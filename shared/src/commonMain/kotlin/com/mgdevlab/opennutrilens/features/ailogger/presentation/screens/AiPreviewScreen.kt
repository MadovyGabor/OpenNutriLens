package com.mgdevlab.opennutrilens.features.ailogger.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroStrip
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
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
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotDropdown
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_add_confirm
import com.mgdevlab.opennutrilens.resources.ai_logger_add_hidden_fat_title
import com.mgdevlab.opennutrilens.resources.ai_logger_add_ingredient
import com.mgdevlab.opennutrilens.resources.ai_logger_add_item_title
import com.mgdevlab.opennutrilens.resources.ai_logger_assumptions_prefix
import com.mgdevlab.opennutrilens.resources.ai_logger_cancel
import com.mgdevlab.opennutrilens.resources.ai_logger_ingredients_title
import com.mgdevlab.opennutrilens.resources.ai_logger_item_name_placeholder
import com.mgdevlab.opennutrilens.resources.ai_logger_meal_name_placeholder
import com.mgdevlab.opennutrilens.resources.ai_logger_photo_section_title
import com.mgdevlab.opennutrilens.resources.ai_logger_preview_title
import com.mgdevlab.opennutrilens.resources.ai_logger_reanalyze_complex
import com.mgdevlab.opennutrilens.resources.ai_logger_reanalyze_complex_low_hint
import com.mgdevlab.opennutrilens.resources.ai_logger_save_as_template
import com.mgdevlab.opennutrilens.resources.ai_logger_save_meal
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Screen 2 — Live editable AI breakdown with BitePal-inspired hero summary, MacroFactor-inspired
 * collapsible ingredient rows, dedicated hidden-fat section, Alma-inspired refinement bar, and
 * conditional "Re-analyze with Complex" escalation.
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
                        onMicClick = { speechLauncher.launch(state.languageTag) },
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
            // 1. Hero card: optional photo banner + editable meal name + confidence badge + assumptions
            item(key = "hero") {
                NutriHeroCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        val photoPath = state.attachedPhotoPath
                        if (!photoPath.isNullOrBlank()) {
                            MealPhotoImage(
                                relativePath = photoPath,
                                contentDescription = stringResource(Res.string.ai_logger_photo_section_title),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(MaterialTheme.shapes.medium),
                            )
                        }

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
                                text = "${stringResource(Res.string.ai_logger_assumptions_prefix)} ${draft.assumptions}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 2. Live Macro Summary Strip
            item(key = "macro_summary") {
                NutriSectionCard {
                    NutriMacroStrip(
                        caloriesValue = draft.totalCaloriesKcal.roundToInt().toString(),
                        caloriesUnit = kcalUnit,
                        proteinLabel = stringResource(Res.string.macro_protein_title),
                        proteinValue = "${formatCompactNumber(draft.totalProteinG)} $gramsUnit",
                        carbsLabel = stringResource(Res.string.macro_carbs_title),
                        carbsValue = "${formatCompactNumber(draft.totalCarbsG)} $gramsUnit",
                        fatLabel = stringResource(Res.string.macro_fat_title),
                        fatValue = "${formatCompactNumber(draft.totalFatG)} $gramsUnit",
                        trailingBadge = "${draft.totalGrams.roundToInt()} $gramsUnit",
                    )
                }
            }

            // 3. Conditional "Re-analyze with Complex" button (hidden when already Complex)
            if (state.showReanalyzeWithComplex) {
                item(key = "reanalyze_complex") {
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
                                    .padding(spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                if (state.isReanalyzingWithComplex) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = statusColors.onErrorContainer,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = statusColors.onErrorContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.ai_logger_reanalyze_complex),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = statusColors.onErrorContainer,
                                    )
                                    Text(
                                        text = stringResource(Res.string.ai_logger_reanalyze_complex_low_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColors.onErrorContainer,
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

            // 4. Preview error banner (preserves draft)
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

            // 5. Ingredients header + rows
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

            // 6. Dedicated Hidden Fat / Cooking Oil section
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

    // 7. Inline Add Ingredient / Hidden Fat Dialog
    val addMode = state.addingItemMode
    if (addMode != null) {
        AddAiItemDialog(
            isHiddenFat = addMode == AddItemMode.HIDDEN_FAT,
            onDismiss = { onIntent(AiLoggerIntent.DismissAddItem) },
            onConfirm = { name, grams, kcal, p, c, f ->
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
private fun AddAiItemDialog(
    isHiddenFat: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, grams: Double, kcal: Double?, p: Double, c: Double, f: Double) -> Unit,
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (isHiddenFat) {
                        Res.string.ai_logger_add_hidden_fat_title
                    } else {
                        Res.string.ai_logger_add_item_title
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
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
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val grams = parseDecimalInput(gramsText) ?: 0.0
                    onConfirm(name, grams, null, parsedP, parsedC, parsedF)
                },
                enabled = name.trim().isNotEmpty() && (parseDecimalInput(gramsText) ?: -1.0) >= 0.0,
            ) {
                Text(text = stringResource(Res.string.ai_logger_add_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.ai_logger_cancel))
            }
        },
    )
}
