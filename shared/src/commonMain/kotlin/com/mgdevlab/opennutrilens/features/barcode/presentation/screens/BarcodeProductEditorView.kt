package com.mgdevlab.opennutrilens.features.barcode.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.platform.PhotoCaptureError
import com.mgdevlab.opennutrilens.core.platform.rememberPhotoInputLauncher
import com.mgdevlab.opennutrilens.core.presentation.components.ProductThumbnail
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeIntent
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeProductValidationError
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeState
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.barcode_editor_brand_placeholder
import com.mgdevlab.opennutrilens.resources.barcode_editor_err_name
import com.mgdevlab.opennutrilens.resources.barcode_editor_err_nutrition
import com.mgdevlab.opennutrilens.resources.barcode_editor_err_weights
import com.mgdevlab.opennutrilens.resources.barcode_editor_name_placeholder
import com.mgdevlab.opennutrilens.resources.barcode_editor_nutrition_per_100g
import com.mgdevlab.opennutrilens.resources.barcode_editor_nutrition_per_100ml
import com.mgdevlab.opennutrilens.resources.barcode_editor_package_label
import com.mgdevlab.opennutrilens.resources.barcode_editor_partial_back_failed
import com.mgdevlab.opennutrilens.resources.barcode_editor_partial_both_failed
import com.mgdevlab.opennutrilens.resources.barcode_editor_partial_front_failed
import com.mgdevlab.opennutrilens.resources.barcode_editor_photo_add
import com.mgdevlab.opennutrilens.resources.barcode_editor_photo_retake
import com.mgdevlab.opennutrilens.resources.barcode_editor_portions_section
import com.mgdevlab.opennutrilens.resources.barcode_editor_rescan_ai
import com.mgdevlab.opennutrilens.resources.barcode_editor_retry_ai
import com.mgdevlab.opennutrilens.resources.barcode_editor_save_changes
import com.mgdevlab.opennutrilens.resources.barcode_editor_save_continue
import com.mgdevlab.opennutrilens.resources.barcode_editor_serving_label
import com.mgdevlab.opennutrilens.resources.logger_unit_g
import com.mgdevlab.opennutrilens.resources.logger_unit_ml
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.unit_kcal
import org.jetbrains.compose.resources.stringResource

/**
 * Review / Edit / Fix product form used for AI Label extraction review, manual barcode entry,
 * and overriding existing cached barcode entries.
 */
@Composable
fun BarcodeProductEditorView(
    state: BarcodeState,
    onIntent: (BarcodeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val editor = state.editor
    val unitSuffix = stringResource(
        if (editor.unit == ProductUnit.ML) Res.string.logger_unit_ml else Res.string.logger_unit_g,
    )
    val gramsSuffix = stringResource(Res.string.logger_unit_g)
    val kcalSuffix = stringResource(Res.string.unit_kcal)

    val photoLauncher = rememberPhotoInputLauncher(
        onPhotoReady = { relativePath -> onIntent(BarcodeIntent.ReplaceFrontPhoto(relativePath)) },
        onError = { error: PhotoCaptureError -> onIntent(BarcodeIntent.ReportPhotoCaptureError(error)) },
    )

    val hasFrontFailure = state.frontError != null
    val hasBackFailure = state.backError != null
    val showPartialFailureBanner = hasFrontFailure || hasBackFailure

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NutriBottomActionBar {
                NutriPrimaryButton(
                    text = stringResource(
                        if (editor.isEditingExisting) {
                            Res.string.barcode_editor_save_changes
                        } else {
                            Res.string.barcode_editor_save_continue
                        },
                    ),
                    onClick = { onIntent(BarcodeIntent.SaveProduct) },
                    isLoading = editor.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            // 1. Conditional partial-failure banner with retry
            if (showPartialFailureBanner) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(
                                when {
                                    hasFrontFailure && hasBackFailure -> Res.string.barcode_editor_partial_both_failed
                                    hasFrontFailure -> Res.string.barcode_editor_partial_front_failed
                                    else -> Res.string.barcode_editor_partial_back_failed
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        NutriTextAction(
                            text = stringResource(Res.string.barcode_editor_retry_ai),
                            onClick = { onIntent(BarcodeIntent.RetryFailedAiSteps) },
                        )
                    }
                }
            }

            // 2. Product header & thumbnail card
            NutriSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        ProductThumbnail(
                            localImagePath = editor.frontPhotoPath,
                            remoteImageUrl = editor.remoteImageUrl,
                            fallbackIcon = Icons.Rounded.QrCode2,
                            fallbackContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            fallbackIconTint = MaterialTheme.colorScheme.secondary,
                            shape = MaterialTheme.shapes.medium,
                            fallbackIconSize = 28.dp,
                            modifier = Modifier.size(72.dp),
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Text(
                                text = state.barcode,
                                style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NutriTextAction(
                                    text = stringResource(
                                        if (editor.frontPhotoPath != null || editor.remoteImageUrl != null) {
                                            Res.string.barcode_editor_photo_retake
                                        } else {
                                            Res.string.barcode_editor_photo_add
                                        },
                                    ),
                                    onClick = photoLauncher::launchGallery,
                                    leadingIcon = Icons.Rounded.CameraAlt,
                                )
                                if (state.hasApiKey) {
                                    NutriTextAction(
                                        text = stringResource(Res.string.barcode_editor_rescan_ai),
                                        onClick = { onIntent(BarcodeIntent.RescanWithAiFromEditor) },
                                        leadingIcon = Icons.Rounded.AutoAwesome,
                                    )
                                }
                            }
                        }
                    }

                    NutriTonalTextField(
                        value = editor.productName,
                        onValueChange = { onIntent(BarcodeIntent.UpdateEditorName(it)) },
                        placeholder = stringResource(Res.string.barcode_editor_name_placeholder),
                        isError = editor.validationError == BarcodeProductValidationError.NAME_REQUIRED,
                    )

                    NutriTonalTextField(
                        value = editor.brand,
                        onValueChange = { onIntent(BarcodeIntent.UpdateEditorBrand(it)) },
                        placeholder = stringResource(Res.string.barcode_editor_brand_placeholder),
                    )
                }
            }

            // 3. Per-100g / Per-100ml nutrition card
            NutriSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(
                                if (editor.unit == ProductUnit.ML) {
                                    Res.string.barcode_editor_nutrition_per_100ml
                                } else {
                                    Res.string.barcode_editor_nutrition_per_100g
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        UnitTogglePills(
                            selectedUnit = editor.unit,
                            onSelectUnit = { onIntent(BarcodeIntent.SelectEditorUnit(it)) },
                        )
                    }

                    NutriNumberField(
                        value = editor.caloriesInput,
                        onValueChange = { onIntent(BarcodeIntent.UpdateEditorCalories(it)) },
                        label = kcalSuffix,
                        unitSuffix = kcalSuffix,
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                        errorMessage = if (editor.validationError == BarcodeProductValidationError.INVALID_NUTRITION) {
                            stringResource(Res.string.barcode_editor_err_nutrition)
                        } else {
                            null
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        NutriNumberField(
                            value = editor.proteinInput,
                            onValueChange = { onIntent(BarcodeIntent.UpdateEditorProtein(it)) },
                            label = stringResource(Res.string.macro_protein_title),
                            unitSuffix = gramsSuffix,
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.weight(1f),
                        )
                        NutriNumberField(
                            value = editor.carbsInput,
                            onValueChange = { onIntent(BarcodeIntent.UpdateEditorCarbs(it)) },
                            label = stringResource(Res.string.macro_carbs_title),
                            unitSuffix = gramsSuffix,
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.weight(1f),
                        )
                        NutriNumberField(
                            value = editor.fatInput,
                            onValueChange = { onIntent(BarcodeIntent.UpdateEditorFat(it)) },
                            label = stringResource(Res.string.macro_fat_title),
                            unitSuffix = gramsSuffix,
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (editor.validationError == BarcodeProductValidationError.NAME_REQUIRED) {
                        Text(
                            text = stringResource(Res.string.barcode_editor_err_name),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // 4. Optional serving & package weights card
            NutriSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Text(
                        text = stringResource(Res.string.barcode_editor_portions_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        NutriNumberField(
                            value = editor.servingWeightInput,
                            onValueChange = { onIntent(BarcodeIntent.UpdateEditorServingWeight(it)) },
                            label = stringResource(Res.string.barcode_editor_serving_label),
                            unitSuffix = unitSuffix,
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.weight(1f),
                        )
                        NutriNumberField(
                            value = editor.packageWeightInput,
                            onValueChange = { onIntent(BarcodeIntent.UpdateEditorPackageWeight(it)) },
                            label = stringResource(Res.string.barcode_editor_package_label),
                            unitSuffix = unitSuffix,
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (editor.validationError == BarcodeProductValidationError.INVALID_WEIGHTS) {
                        Text(
                            text = stringResource(Res.string.barcode_editor_err_weights),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitTogglePills(
    selectedUnit: ProductUnit,
    onSelectUnit: (ProductUnit) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val options = listOf(
        ProductUnit.G to stringResource(Res.string.logger_unit_g),
        ProductUnit.ML to stringResource(Res.string.logger_unit_ml),
    )

    Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
        options.forEach { (unit, label) ->
            val isSelected = unit == selectedUnit
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = spacing.touchTargetMin, minHeight = spacing.touchTargetMin)
                    .clickable { onSelectUnit(unit) },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
