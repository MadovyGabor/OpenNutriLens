package com.mgdevlab.opennutrilens.features.barcode.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriAddCustomPortionDialog
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriAmountUnit
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriAmountUnitField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriCustomPortionsCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriEditablePortionRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroEditorCards
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPortionPresetKind
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.platform.PhotoCaptureError
import com.mgdevlab.opennutrilens.core.platform.rememberPhotoInputLauncher
import com.mgdevlab.opennutrilens.core.presentation.components.ProductThumbnail
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeIntent
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodePortionPresetKind
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeProductValidationError
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeState
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.barcode_delete_cancel
import com.mgdevlab.opennutrilens.resources.barcode_delete_confirm
import com.mgdevlab.opennutrilens.resources.barcode_delete_dialog_desc
import com.mgdevlab.opennutrilens.resources.barcode_delete_dialog_title
import com.mgdevlab.opennutrilens.resources.barcode_delete_product_cta
import com.mgdevlab.opennutrilens.resources.barcode_editor_brand_placeholder
import com.mgdevlab.opennutrilens.resources.barcode_editor_err_name
import com.mgdevlab.opennutrilens.resources.barcode_editor_err_nutrition
import com.mgdevlab.opennutrilens.resources.barcode_editor_err_package_weight
import com.mgdevlab.opennutrilens.resources.barcode_editor_name_placeholder
import com.mgdevlab.opennutrilens.resources.barcode_editor_partial_back_failed
import com.mgdevlab.opennutrilens.resources.barcode_editor_partial_both_failed
import com.mgdevlab.opennutrilens.resources.barcode_editor_partial_front_failed
import com.mgdevlab.opennutrilens.resources.barcode_editor_per_100g_short
import com.mgdevlab.opennutrilens.resources.barcode_editor_per_100ml_short
import com.mgdevlab.opennutrilens.resources.barcode_editor_photo_add
import com.mgdevlab.opennutrilens.resources.barcode_editor_photo_retake
import com.mgdevlab.opennutrilens.resources.barcode_editor_rescan_ai
import com.mgdevlab.opennutrilens.resources.barcode_editor_retry_ai
import com.mgdevlab.opennutrilens.resources.barcode_editor_save_changes
import com.mgdevlab.opennutrilens.resources.barcode_editor_save_continue
import com.mgdevlab.opennutrilens.resources.barcode_editor_whole_package_section
import com.mgdevlab.opennutrilens.resources.barcode_photo_choose_gallery
import com.mgdevlab.opennutrilens.resources.barcode_photo_chooser_title
import com.mgdevlab.opennutrilens.resources.barcode_photo_remove
import com.mgdevlab.opennutrilens.resources.barcode_photo_take_camera
import com.mgdevlab.opennutrilens.resources.logger_manual_custom_portions_label
import com.mgdevlab.opennutrilens.resources.logger_manual_error_custom_portions
import com.mgdevlab.opennutrilens.resources.logger_unit_g
import com.mgdevlab.opennutrilens.resources.logger_unit_ml
import org.jetbrains.compose.resources.stringResource

/**
 * Review / Edit / Fix product form unified with *Manual Entry* using shared
 * *Terracotta & Sage* components ([NutriAmountUnitField], [NutriMacroEditorCards],
 * [NutriCustomPortionsCard], and [NutriAddCustomPortionDialog]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeProductEditorView(
    state: BarcodeState,
    onIntent: (BarcodeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val editor = state.editor
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val unitSuffix = stringResource(
        if (editor.unit == ProductUnit.ML) Res.string.logger_unit_ml else Res.string.logger_unit_g,
    )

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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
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
            NutriSectionCard(
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    val hasPhoto = editor.frontPhotoPath != null || editor.remoteImageUrl != null
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        ),
                        onClick = { showPhotoSourceSheet = true },
                    ) {
                        ProductThumbnail(
                            localImagePath = editor.frontPhotoPath,
                            remoteImageUrl = editor.remoteImageUrl,
                            fallbackIcon = Icons.Rounded.QrCode2,
                            fallbackContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            fallbackIconTint = MaterialTheme.colorScheme.secondary,
                            shape = MaterialTheme.shapes.large,
                            fallbackIconSize = 44.dp,
                            modifier = Modifier.size(128.dp),
                        )
                    }

                    if (state.barcode.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = state.barcode,
                                    style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = { showPhotoSourceSheet = true },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = spacing.sm, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = spacing.touchTargetMin),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(18.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (hasPhoto) {
                                        Res.string.barcode_editor_photo_retake
                                    } else {
                                        Res.string.barcode_editor_photo_add
                                    },
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (state.hasApiKey) {
                            FilledTonalButton(
                                onClick = { onIntent(BarcodeIntent.RescanWithAiFromEditor) },
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                                contentPadding = PaddingValues(horizontal = spacing.sm, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = spacing.touchTargetMin),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .size(18.dp),
                                )
                                Text(
                                    text = stringResource(Res.string.barcode_editor_rescan_ai),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    NutriTonalTextField(
                        value = editor.productName,
                        onValueChange = { onIntent(BarcodeIntent.UpdateEditorName(it)) },
                        placeholder = stringResource(Res.string.barcode_editor_name_placeholder),
                        isError = editor.validationError == BarcodeProductValidationError.NAME_REQUIRED,
                        errorText = stringResource(Res.string.barcode_editor_err_name),
                        imeAction = ImeAction.Next,
                    )

                    NutriTonalTextField(
                        value = editor.brand,
                        onValueChange = { onIntent(BarcodeIntent.UpdateEditorBrand(it)) },
                        placeholder = stringResource(Res.string.barcode_editor_brand_placeholder),
                        imeAction = ImeAction.Next,
                    )
                }
            }

            // 3. Whole package weight + g | ml segmented capsule
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                NutriSectionHeader(title = stringResource(Res.string.barcode_editor_whole_package_section))
                NutriAmountUnitField(
                    value = editor.packageWeightInput,
                    onValueChange = { onIntent(BarcodeIntent.UpdateEditorPackageWeight(it)) },
                    selectedUnit = if (editor.unit == ProductUnit.ML) {
                        NutriAmountUnit.MILLILITERS
                    } else {
                        NutriAmountUnit.GRAMS
                    },
                    onSelectUnit = { unit ->
                        onIntent(
                            BarcodeIntent.SelectEditorUnit(
                                if (unit == NutriAmountUnit.MILLILITERS) ProductUnit.ML else ProductUnit.G,
                            ),
                        )
                    },
                    placeholder = "—",
                    isError = editor.validationError == BarcodeProductValidationError.INVALID_WEIGHTS,
                    errorText = stringResource(Res.string.barcode_editor_err_package_weight),
                    imeAction = ImeAction.Next,
                )
            }

            // 4. Calories + Macros (per 100g / 100ml)
            NutriMacroEditorCards(
                caloriesInput = editor.caloriesInput,
                proteinInput = editor.proteinInput,
                carbsInput = editor.carbsInput,
                fatInput = editor.fatInput,
                onCaloriesChange = { onIntent(BarcodeIntent.UpdateEditorCalories(it)) },
                onProteinChange = { onIntent(BarcodeIntent.UpdateEditorProtein(it)) },
                onCarbsChange = { onIntent(BarcodeIntent.UpdateEditorCarbs(it)) },
                onFatChange = { onIntent(BarcodeIntent.UpdateEditorFat(it)) },
                caloriesHeaderTrailingText = stringResource(
                    if (editor.unit == ProductUnit.ML) {
                        Res.string.barcode_editor_per_100ml_short
                    } else {
                        Res.string.barcode_editor_per_100g_short
                    },
                ),
                caloriesBadgeText = null,
                fatImeAction = ImeAction.Done,
                errorText = if (editor.validationError == BarcodeProductValidationError.INVALID_NUTRITION) {
                    stringResource(Res.string.barcode_editor_err_nutrition)
                } else {
                    null
                },
            )

            // 5. Custom portions (auto-populated whole package & AI suggestions with inline edit)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                NutriSectionHeader(title = stringResource(Res.string.logger_manual_custom_portions_label))
                NutriCustomPortionsCard(
                    portions = editor.customPortions.map { draft ->
                        NutriEditablePortionRow(
                            id = draft.id,
                            label = draft.label,
                            amountInput = draft.gramsInput,
                            isAiSuggested = draft.isAiSuggested,
                        )
                    },
                    unitSuffix = unitSuffix,
                    onAddPreset = { label, kind ->
                        onIntent(
                            BarcodeIntent.AddCustomPortionPreset(
                                label = label,
                                presetKind = kind.toBarcodePresetKind(),
                            ),
                        )
                    },
                    onOpenAddDialog = { onIntent(BarcodeIntent.OpenCustomPortionDialog) },
                    onAmountChange = { id, input ->
                        onIntent(BarcodeIntent.UpdateCustomPortionWeight(id = id, input = input))
                    },
                    onRemove = { id -> onIntent(BarcodeIntent.RemoveCustomPortion(id)) },
                    errorText = if (editor.validationError == BarcodeProductValidationError.INVALID_CUSTOM_PORTIONS) {
                        stringResource(Res.string.logger_manual_error_custom_portions)
                    } else {
                        null
                    },
                )
            }

            // 6. Conditional delete action for existing cached products
            if (editor.isEditingExisting) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.xs, bottom = spacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !editor.isDeleting && !editor.isSaving,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = stringResource(Res.string.barcode_delete_product_cta),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text(text = stringResource(Res.string.barcode_delete_dialog_title)) },
            text = { Text(text = stringResource(Res.string.barcode_delete_dialog_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onIntent(BarcodeIntent.DeleteProduct)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(Res.string.barcode_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(text = stringResource(Res.string.barcode_delete_cancel))
                }
            },
        )
    }

    editor.portionDialog?.let { dialog ->
        NutriAddCustomPortionDialog(
            label = dialog.label,
            amountInput = dialog.gramsInput,
            unitSuffix = unitSuffix,
            isLabelError = dialog.isLabelError,
            isWeightError = dialog.isWeightError,
            onLabelChange = { onIntent(BarcodeIntent.UpdateCustomPortionDialogLabel(it)) },
            onAmountChange = { onIntent(BarcodeIntent.UpdateCustomPortionDialogWeight(it)) },
            onConfirm = { onIntent(BarcodeIntent.ConfirmCustomPortionDialog) },
            onDismiss = { onIntent(BarcodeIntent.DismissCustomPortionDialog) },
        )
    }

    if (showPhotoSourceSheet) {
        val hasPhoto = editor.frontPhotoPath != null || editor.remoteImageUrl != null
        ModalBottomSheet(
            onDismissRequest = { showPhotoSourceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg)
                    .padding(bottom = spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(
                    text = stringResource(Res.string.barcode_photo_chooser_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = spacing.xs),
                )

                PhotoSourceOptionRow(
                    icon = Icons.Rounded.CameraAlt,
                    label = stringResource(Res.string.barcode_photo_take_camera),
                    tint = MaterialTheme.colorScheme.onSurface,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = {
                        showPhotoSourceSheet = false
                        onIntent(BarcodeIntent.StartProductPhotoCapture)
                    },
                )

                PhotoSourceOptionRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = stringResource(Res.string.barcode_photo_choose_gallery),
                    tint = MaterialTheme.colorScheme.onSurface,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = {
                        showPhotoSourceSheet = false
                        photoLauncher.launchGallery()
                    },
                )

                if (hasPhoto) {
                    PhotoSourceOptionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(Res.string.barcode_photo_remove),
                        tint = MaterialTheme.colorScheme.error,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        onClick = {
                            showPhotoSourceSheet = false
                            onIntent(BarcodeIntent.RemoveFrontPhoto)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoSourceOptionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun NutriPortionPresetKind.toBarcodePresetKind(): BarcodePortionPresetKind = when (this) {
    NutriPortionPresetKind.PIECE -> BarcodePortionPresetKind.PIECE
    NutriPortionPresetKind.SMALL -> BarcodePortionPresetKind.SMALL
    NutriPortionPresetKind.LARGE -> BarcodePortionPresetKind.LARGE
    NutriPortionPresetKind.PACKAGE -> BarcodePortionPresetKind.PACKAGE
}
