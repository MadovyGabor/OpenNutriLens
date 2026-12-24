package com.mgdevlab.opennutrilens.features.barcode.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeFlowStep
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeIntent
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeState
import com.mgdevlab.opennutrilens.features.barcode.presentation.components.InAppBarcodeScannerOverlay
import com.mgdevlab.opennutrilens.features.barcode.presentation.components.LabelAnalysisProgressView
import com.mgdevlab.opennutrilens.features.barcode.presentation.components.LabelCaptureStepView
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.barcode_editor_title_edit
import com.mgdevlab.opennutrilens.resources.barcode_editor_title_new
import com.mgdevlab.opennutrilens.resources.barcode_enter_manually_cta
import com.mgdevlab.opennutrilens.resources.barcode_looking_up
import com.mgdevlab.opennutrilens.resources.barcode_lookup_cta
import com.mgdevlab.opennutrilens.resources.barcode_lookup_error_offline
import com.mgdevlab.opennutrilens.resources.barcode_lookup_error_title
import com.mgdevlab.opennutrilens.resources.barcode_manual_code_placeholder
import com.mgdevlab.opennutrilens.resources.barcode_opening_scanner
import com.mgdevlab.opennutrilens.resources.barcode_scan_with_ai_cta
import com.mgdevlab.opennutrilens.resources.barcode_scanner_error_desc
import com.mgdevlab.opennutrilens.resources.barcode_scanner_error_title
import com.mgdevlab.opennutrilens.resources.barcode_scanner_use_google_fallback
import com.mgdevlab.opennutrilens.resources.barcode_title
import com.mgdevlab.opennutrilens.resources.barcode_try_again
import org.jetbrains.compose.resources.stringResource

/**
 * Host screen for `AppRoute.BarcodeFlow`, transitioning cleanly across scanning, lookup,
 * not-found, 2-step AI Lite label capture, analysis progress, and product editor steps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeFlowScreen(
    state: BarcodeState,
    onIntent: (BarcodeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onIntent(BarcodeIntent.RefreshApiKeyStatus)
    }

    val showTopBar = state.step != BarcodeFlowStep.SCANNING &&
        state.step != BarcodeFlowStep.CAPTURE_FRONT &&
        state.step != BarcodeFlowStep.CAPTURE_BACK &&
        state.step != BarcodeFlowStep.CAPTURE_PRODUCT_PHOTO

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { onIntent(BarcodeIntent.NavigateBack) },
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
                            text = when (state.step) {
                                BarcodeFlowStep.REVIEW_EDIT -> stringResource(
                                    if (state.editor.isEditingExisting) {
                                        Res.string.barcode_editor_title_edit
                                    } else {
                                        Res.string.barcode_editor_title_new
                                    },
                                )
                                else -> stringResource(Res.string.barcode_title)
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                )
            }
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = state.step,
            contentKey = { step ->
                when (step) {
                    BarcodeFlowStep.CAPTURE_FRONT,
                    BarcodeFlowStep.CAPTURE_BACK,
                    -> "LABEL_CAPTURE"
                    else -> step
                }
            },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "barcode_flow_step",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { step ->
            when (step) {
                BarcodeFlowStep.SCANNING -> InAppBarcodeScannerOverlay(
                    manualBarcodeInput = state.manualBarcodeInput,
                    onManualInputChange = { onIntent(BarcodeIntent.UpdateManualBarcodeInput(it)) },
                    onSubmitManual = { onIntent(BarcodeIntent.SubmitManualBarcode) },
                    onBarcodeDetected = { code -> onIntent(BarcodeIntent.OnBarcodeScanned(code)) },
                    onScannerError = { onIntent(BarcodeIntent.ReportInAppScannerError) },
                    onBack = { onIntent(BarcodeIntent.NavigateBack) },
                )

                BarcodeFlowStep.LOOKING_UP -> LookupStatusView(
                    label = stringResource(Res.string.barcode_looking_up),
                    barcode = state.barcode.takeIf { it.isNotBlank() },
                )

                BarcodeFlowStep.SCANNER_ERROR -> ScannerErrorView(
                    manualInput = state.manualBarcodeInput,
                    showGoogleFallback = state.isScannerAvailable,
                    onManualInputChange = { onIntent(BarcodeIntent.UpdateManualBarcodeInput(it)) },
                    onSubmitManual = { onIntent(BarcodeIntent.SubmitManualBarcode) },
                    onRetryScan = { onIntent(BarcodeIntent.RetryScan) },
                    onUseGoogleScanner = { onIntent(BarcodeIntent.LaunchExternalScanner) },
                    onBack = { onIntent(BarcodeIntent.NavigateBack) },
                )

                BarcodeFlowStep.LOOKUP_ERROR -> LookupErrorView(
                    barcode = state.barcode,
                    hasApiKey = state.hasApiKey,
                    onRetryLookup = { onIntent(BarcodeIntent.RetryLookup) },
                    onScanWithAi = { onIntent(BarcodeIntent.StartAiLabelScan) },
                    onEnterManually = { onIntent(BarcodeIntent.StartManualProductEntry) },
                )

                BarcodeFlowStep.NOT_FOUND -> BarcodeNotFoundView(
                    barcode = state.barcode,
                    hasApiKey = state.hasApiKey,
                    onScanWithAi = { onIntent(BarcodeIntent.StartAiLabelScan) },
                    onEnterManually = { onIntent(BarcodeIntent.StartManualProductEntry) },
                    onOpenSettings = { onIntent(BarcodeIntent.OpenAiSettings) },
                    onScanAnother = { onIntent(BarcodeIntent.RetryScan) },
                )

                BarcodeFlowStep.CAPTURE_FRONT,
                BarcodeFlowStep.CAPTURE_BACK,
                -> {
                    val isFrontStep = state.step == BarcodeFlowStep.CAPTURE_FRONT
                    LabelCaptureStepView(
                        step = if (isFrontStep) 1 else 2,
                        frontJobStatus = state.frontStatus,
                        identifiedProductName = state.frontExtraction?.productName,
                        onPhotoCaptured = { path ->
                            if (isFrontStep) {
                                onIntent(BarcodeIntent.OnFrontPhotoCaptured(path))
                            } else {
                                onIntent(BarcodeIntent.OnBackPhotoCaptured(path))
                            }
                        },
                        onPhotoError = { onIntent(BarcodeIntent.ReportPhotoCaptureError(it)) },
                        onSkipStep = if (isFrontStep) null else {
                            { onIntent(BarcodeIntent.SkipBackPhoto) }
                        },
                        onBack = { onIntent(BarcodeIntent.NavigateBack) },
                    )
                }

                BarcodeFlowStep.CAPTURE_PRODUCT_PHOTO -> LabelCaptureStepView(
                    step = 0,
                    frontJobStatus = state.frontStatus,
                    identifiedProductName = null,
                    onPhotoCaptured = { path -> onIntent(BarcodeIntent.OnProductPhotoCaptured(path)) },
                    onPhotoError = { onIntent(BarcodeIntent.ReportPhotoCaptureError(it)) },
                    onSkipStep = null,
                    onBack = { onIntent(BarcodeIntent.NavigateBack) },
                )

                BarcodeFlowStep.ANALYZING_LABEL -> LabelAnalysisProgressView(
                    frontStatus = state.frontStatus,
                    backStatus = state.backStatus,
                    extractedProductName = state.frontExtraction?.productName,
                    extractedCaloriesKcal = state.nutritionExtraction?.caloriesPer100g,
                    onContinueManually = { onIntent(BarcodeIntent.ContinueManuallyFromAnalyzing) },
                )

                BarcodeFlowStep.REVIEW_EDIT -> BarcodeProductEditorView(
                    state = state,
                    onIntent = onIntent,
                )
            }
        }
    }
}

@Composable
private fun LookupStatusView(
    label: String,
    barcode: String?,
) {
    val spacing = OpenNutriLensTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
    ) {
        NutriHeroCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!barcode.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = barcode,
                            style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerErrorView(
    manualInput: String,
    showGoogleFallback: Boolean,
    onManualInputChange: (String) -> Unit,
    onSubmitManual: () -> Unit,
    onRetryScan: () -> Unit,
    onUseGoogleScanner: () -> Unit,
    onBack: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Text(
            text = stringResource(Res.string.barcode_scanner_error_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.barcode_scanner_error_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        NutriTonalTextField(
            value = manualInput,
            onValueChange = onManualInputChange,
            placeholder = stringResource(Res.string.barcode_manual_code_placeholder),
        )
        NutriPrimaryButton(
            text = stringResource(Res.string.barcode_lookup_cta),
            onClick = onSubmitManual,
            enabled = manualInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        NutriSecondaryButton(
            text = stringResource(Res.string.barcode_try_again),
            onClick = onRetryScan,
            leadingIcon = Icons.Rounded.Refresh,
            modifier = Modifier.fillMaxWidth(),
        )
        if (showGoogleFallback) {
            NutriTextAction(
                text = stringResource(Res.string.barcode_scanner_use_google_fallback),
                onClick = onUseGoogleScanner,
                leadingIcon = Icons.Rounded.QrCodeScanner,
            )
        }
        NutriTextAction(
            text = stringResource(Res.string.back_label),
            onClick = onBack,
        )
    }
}

@Composable
private fun LookupErrorView(
    barcode: String,
    hasApiKey: Boolean,
    onRetryLookup: () -> Unit,
    onScanWithAi: () -> Unit,
    onEnterManually: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Text(
            text = stringResource(Res.string.barcode_lookup_error_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        if (barcode.isNotBlank()) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    text = barcode,
                    style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                )
            }
        }
        Text(
            text = stringResource(Res.string.barcode_lookup_error_offline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        NutriPrimaryButton(
            text = stringResource(Res.string.barcode_try_again),
            onClick = onRetryLookup,
            leadingIcon = Icons.Rounded.Refresh,
            modifier = Modifier.fillMaxWidth(),
        )
        if (hasApiKey) {
            NutriSecondaryButton(
                text = stringResource(Res.string.barcode_scan_with_ai_cta),
                onClick = onScanWithAi,
                leadingIcon = Icons.Rounded.AutoAwesome,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        NutriTextAction(
            text = stringResource(Res.string.barcode_enter_manually_cta),
            onClick = onEnterManually,
            leadingIcon = Icons.Rounded.Edit,
        )
    }
}
