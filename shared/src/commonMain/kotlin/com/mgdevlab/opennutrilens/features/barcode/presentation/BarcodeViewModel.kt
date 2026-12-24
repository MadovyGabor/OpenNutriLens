package com.mgdevlab.opennutrilens.features.barcode.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.BarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.core.platform.PhotoCaptureError
import com.mgdevlab.opennutrilens.features.barcode.domain.AnalyzeBarcodeLabelUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCustomPortion
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeLookupOutcome
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.LookupBarcodeUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.MergeLabelExtractionsUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.SaveBarcodeProductUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.localizedServingLabel
import com.mgdevlab.opennutrilens.features.barcode.domain.localizedWholePackageLabel
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import kotlin.math.round
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI ViewModel orchestrating barcode scanning, cache-first Open Food Facts lookup,
 * parallel 2-step Gemini Lite label OCR, partial-failure retry, and product editing.
 */
class BarcodeViewModel(
    private val barcodeScannerBridge: BarcodeScannerBridge,
    private val lookupBarcodeUseCase: LookupBarcodeUseCase,
    private val analyzeBarcodeLabelUseCase: AnalyzeBarcodeLabelUseCase,
    private val mergeLabelExtractionsUseCase: MergeLabelExtractionsUseCase,
    private val saveBarcodeProductUseCase: SaveBarcodeProductUseCase,
    private val geminiKeyRepository: GeminiKeyRepository,
    private val mealPhotoStorage: MealPhotoStorage,
    private val barcodeCacheRepository: BarcodeCacheRepository? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(BarcodeState())
    val state: StateFlow<BarcodeState> = _state.asStateFlow()

    private val _effects = Channel<BarcodeEffect>(Channel.BUFFERED)
    val effects: Flow<BarcodeEffect> = _effects.receiveAsFlow()

    private var scanJob: Job? = null
    private var lookupJob: Job? = null
    private var frontJob: Job? = null
    private var backJob: Job? = null

    private var editingOriginalProduct: CachedProduct? = null
    private val sessionCreatedPhotoPaths = mutableSetOf<String>()
    private var nextCustomPortionSeq = 1

    init {
        refreshApiKeyStatus()
    }

    fun onIntent(intent: BarcodeIntent) {
        when (intent) {
            is BarcodeIntent.StartScanSession -> startScanSession(intent)
            is BarcodeIntent.StartEditExistingProduct -> startEditExistingProduct(intent)
            is BarcodeIntent.UpdateLanguageTag -> _state.update { it.copy(languageTag = intent.languageTag) }
            BarcodeIntent.RefreshApiKeyStatus -> refreshApiKeyStatus()
            BarcodeIntent.RetryScan -> startInAppScanner()
            is BarcodeIntent.OnBarcodeScanned -> onBarcodeScanned(intent.code)
            BarcodeIntent.LaunchExternalScanner -> launchExternalScanner()
            BarcodeIntent.ReportInAppScannerError -> _state.update {
                it.copy(step = BarcodeFlowStep.SCANNER_ERROR)
            }
            is BarcodeIntent.UpdateManualBarcodeInput -> _state.update {
                it.copy(manualBarcodeInput = intent.input.filter { ch -> ch.isDigit() || ch == '-' })
            }
            BarcodeIntent.SubmitManualBarcode -> submitManualBarcode()
            BarcodeIntent.RetryLookup -> {
                val code = _state.value.barcode
                if (code.isNotBlank()) lookupBarcode(code)
            }

            BarcodeIntent.StartAiLabelScan -> startAiLabelScan()
            BarcodeIntent.StartManualProductEntry -> startManualProductEntry()
            BarcodeIntent.OpenAiSettings -> _effects.trySend(BarcodeEffect.NavigateToAiSettings)

            is BarcodeIntent.OnFrontPhotoCaptured -> onFrontPhotoCaptured(intent.relativePath)
            is BarcodeIntent.OnBackPhotoCaptured -> onBackPhotoCaptured(intent.relativePath)
            BarcodeIntent.SkipBackPhoto -> skipBackPhoto()
            BarcodeIntent.ContinueManuallyFromAnalyzing -> continueManuallyFromAnalyzing()
            BarcodeIntent.RetryFailedAiSteps -> retryFailedAiSteps()

            is BarcodeIntent.UpdateEditorName -> updateEditor { copy(productName = intent.value, validationError = null) }
            is BarcodeIntent.UpdateEditorBrand -> updateEditor { copy(brand = intent.value, validationError = null) }
            is BarcodeIntent.SelectEditorUnit -> updateEditor { copy(unit = intent.unit, validationError = null) }
            is BarcodeIntent.UpdateEditorCalories -> updateEditor { copy(caloriesInput = sanitizeDecimalInput(intent.value), validationError = null) }
            is BarcodeIntent.UpdateEditorProtein -> updateEditor { copy(proteinInput = sanitizeDecimalInput(intent.value), validationError = null) }
            is BarcodeIntent.UpdateEditorCarbs -> updateEditor { copy(carbsInput = sanitizeDecimalInput(intent.value), validationError = null) }
            is BarcodeIntent.UpdateEditorFat -> updateEditor { copy(fatInput = sanitizeDecimalInput(intent.value), validationError = null) }
            is BarcodeIntent.UpdateEditorPackageWeight -> updateEditorPackageWeight(intent.value)
            is BarcodeIntent.AddCustomPortionPreset -> addCustomPortionPreset(intent.label, intent.presetKind)
            is BarcodeIntent.UpdateCustomPortionWeight -> updateCustomPortionWeight(intent.id, intent.input)
            is BarcodeIntent.RemoveCustomPortion -> removeCustomPortion(intent.id)
            BarcodeIntent.OpenCustomPortionDialog -> openCustomPortionDialog()
            BarcodeIntent.DismissCustomPortionDialog -> dismissCustomPortionDialog()
            is BarcodeIntent.UpdateCustomPortionDialogLabel -> updateCustomPortionDialogLabel(intent.label)
            is BarcodeIntent.UpdateCustomPortionDialogWeight -> updateCustomPortionDialogWeight(intent.input)
            BarcodeIntent.ConfirmCustomPortionDialog -> confirmCustomPortionDialog()
            BarcodeIntent.StartProductPhotoCapture -> _state.update {
                it.copy(step = BarcodeFlowStep.CAPTURE_PRODUCT_PHOTO)
            }
            is BarcodeIntent.OnProductPhotoCaptured -> onProductPhotoCaptured(intent.relativePath)
            is BarcodeIntent.ReplaceFrontPhoto -> replaceFrontPhoto(intent.relativePath)
            BarcodeIntent.RemoveFrontPhoto -> removeFrontPhoto()
            BarcodeIntent.RescanWithAiFromEditor -> startAiLabelScan()
            BarcodeIntent.SaveProduct -> saveProduct()
            BarcodeIntent.DeleteProduct -> deleteProduct()

            BarcodeIntent.NavigateBack -> navigateBack()
            BarcodeIntent.DiscardSession -> discardAndPop()
            is BarcodeIntent.ReportPhotoCaptureError -> reportPhotoError(intent.error)
        }
    }

    private fun refreshApiKeyStatus() {
        geminiKeyRepository.refreshKeyStatus()
        val hasKey = !geminiKeyRepository.getApiKey().isNullOrBlank()
        _state.update { it.copy(hasApiKey = hasKey) }
    }

    private fun startScanSession(intent: BarcodeIntent.StartScanSession) {
        cancelAllJobs()
        editingOriginalProduct = null
        cleanupSessionPhotos()
        refreshApiKeyStatus()
        _state.value = BarcodeState(
            step = BarcodeFlowStep.SCANNING,
            targetDate = intent.date,
            selectedSlot = intent.slot,
            languageTag = intent.languageTag,
            hasApiKey = _state.value.hasApiKey,
            isScannerAvailable = barcodeScannerBridge.isAvailable(),
        )
    }

    private fun startInAppScanner() {
        cancelAllJobs()
        _state.update {
            it.copy(
                step = BarcodeFlowStep.SCANNING,
                lookupError = null,
            )
        }
    }

    private fun onBarcodeScanned(rawCode: String) {
        if (_state.value.step != BarcodeFlowStep.SCANNING) return
        val normalized = rawCode.trim()
        if (normalized.isEmpty()) return
        lookupBarcode(normalized)
    }

    private fun startEditExistingProduct(intent: BarcodeIntent.StartEditExistingProduct) {
        cancelAllJobs()
        cleanupSessionPhotos()
        refreshApiKeyStatus()
        val product = intent.product
        editingOriginalProduct = product
        _state.value = BarcodeState(
            step = BarcodeFlowStep.REVIEW_EDIT,
            targetDate = intent.date,
            selectedSlot = intent.slot,
            languageTag = intent.languageTag,
            barcode = product.barcode,
            hasApiKey = _state.value.hasApiKey,
            isScannerAvailable = barcodeScannerBridge.isAvailable(),
            editor = BarcodeProductEditorState(
                productName = product.productName,
                brand = product.brand.orEmpty(),
                unit = product.unit,
                caloriesInput = formatNumberInput(product.caloriesPer100g),
                proteinInput = formatNumberInput(product.proteinPer100g),
                carbsInput = formatNumberInput(product.carbsPer100g),
                fatInput = formatNumberInput(product.fatPer100g),
                packageWeightInput = product.packageWeightG?.let(::formatNumberInput).orEmpty(),
                customPortions = buildInitialPortionDrafts(product, intent.languageTag),
                portionDialog = null,
                isWholePackagePortionDismissed = false,
                frontPhotoPath = product.localImagePath,
                remoteImageUrl = product.imageUrl,
                hasAiExtraction = product.source == BarcodeSource.AI_LABEL,
                isEditingExisting = true,
                existingCachedAtEpochMs = product.cachedAtEpochMs,
            ),
        )
    }

    private fun launchExternalScanner() {
        scanJob?.cancel()
        if (!barcodeScannerBridge.isAvailable()) {
            _state.update {
                it.copy(
                    step = BarcodeFlowStep.SCANNER_ERROR,
                    isScannerAvailable = false,
                )
            }
            _effects.trySend(BarcodeEffect.ShowMessage(BarcodeMessage.SCANNER_UNAVAILABLE))
            return
        }
        _state.update {
            it.copy(
                step = BarcodeFlowStep.SCANNING,
                isScannerAvailable = true,
                lookupError = null,
            )
        }
        scanJob = viewModelScope.launch {
            val result = barcodeScannerBridge.scanBarcode()
            result.fold(
                onSuccess = { scannedCode ->
                    val normalized = scannedCode?.trim()?.ifEmpty { null }
                    if (normalized == null) {
                        discardAndPop()
                    } else {
                        lookupBarcode(normalized)
                    }
                },
                onFailure = {
                    _state.update { it.copy(step = BarcodeFlowStep.SCANNER_ERROR) }
                },
            )
        }
    }

    private fun submitManualBarcode() {
        val code = _state.value.manualBarcodeInput.trim()
        if (code.isEmpty()) return
        lookupBarcode(code)
    }

    private fun lookupBarcode(code: String) {
        lookupJob?.cancel()
        val languageTag = _state.value.languageTag
        _state.update {
            it.copy(
                step = BarcodeFlowStep.LOOKING_UP,
                barcode = code,
                lookupError = null,
            )
        }
        lookupJob = viewModelScope.launch {
            when (val outcome = lookupBarcodeUseCase(code, languageTag)) {
                is BarcodeLookupOutcome.Found -> {
                    _effects.trySend(
                        BarcodeEffect.OpenFoodDetail(
                            product = outcome.product,
                            isEditingExisting = false,
                        ),
                    )
                }
                is BarcodeLookupOutcome.NotFound -> {
                    refreshApiKeyStatus()
                    _state.update {
                        it.copy(
                            step = BarcodeFlowStep.NOT_FOUND,
                            barcode = outcome.barcode,
                            lookupError = null,
                        )
                    }
                }
                is BarcodeLookupOutcome.NetworkError -> {
                    refreshApiKeyStatus()
                    _state.update {
                        it.copy(
                            step = BarcodeFlowStep.LOOKUP_ERROR,
                            barcode = outcome.barcode,
                            lookupError = outcome.error,
                        )
                    }
                }
            }
        }
    }

    private fun startAiLabelScan() {
        cancelAiJobs()
        _state.update {
            it.copy(
                step = BarcodeFlowStep.CAPTURE_FRONT,
                frontPhotoPath = null,
                backPhotoPath = null,
                frontStatus = StepJobStatus.IDLE,
                backStatus = StepJobStatus.IDLE,
                frontExtraction = null,
                nutritionExtraction = null,
                frontError = null,
                backError = null,
            )
        }
    }

    private fun startManualProductEntry() {
        cancelAiJobs()
        val existing = editingOriginalProduct
        _state.update { current ->
            current.copy(
                step = BarcodeFlowStep.REVIEW_EDIT,
                frontStatus = StepJobStatus.IDLE,
                backStatus = StepJobStatus.IDLE,
                frontError = null,
                backError = null,
                editor = BarcodeProductEditorState(
                    productName = existing?.productName.orEmpty(),
                    brand = existing?.brand.orEmpty(),
                    unit = existing?.unit ?: current.editor.unit,
                    caloriesInput = existing?.caloriesPer100g?.let(::formatNumberInput).orEmpty(),
                    proteinInput = existing?.proteinPer100g?.let(::formatNumberInput).orEmpty(),
                    carbsInput = existing?.carbsPer100g?.let(::formatNumberInput).orEmpty(),
                    fatInput = existing?.fatPer100g?.let(::formatNumberInput).orEmpty(),
                    packageWeightInput = existing?.packageWeightG?.let(::formatNumberInput).orEmpty(),
                    customPortions = buildInitialPortionDrafts(existing, current.languageTag),
                    portionDialog = null,
                    isWholePackagePortionDismissed = false,
                    frontPhotoPath = existing?.localImagePath,
                    remoteImageUrl = existing?.imageUrl,
                    hasAiExtraction = false,
                    isEditingExisting = existing != null,
                    existingCachedAtEpochMs = existing?.cachedAtEpochMs,
                ),
            )
        }
    }

    private fun onFrontPhotoCaptured(relativePath: String) {
        frontJob?.cancel()
        sessionCreatedPhotoPaths.add(relativePath)
        val languageTag = _state.value.languageTag
        _state.update {
            it.copy(
                step = BarcodeFlowStep.CAPTURE_BACK,
                frontPhotoPath = relativePath,
                frontStatus = StepJobStatus.RUNNING,
                frontExtraction = null,
                frontError = null,
            )
        }
        launchFrontAnalysisJob(relativePath, languageTag)
    }

    private fun launchFrontAnalysisJob(relativePath: String, languageTag: String) {
        frontJob?.cancel()
        frontJob = viewModelScope.launch {
            when (val result = analyzeBarcodeLabelUseCase.analyzeFrontPhoto(relativePath, languageTag)) {
                is OperationResult.Success -> {
                    _state.update {
                        it.copy(
                            frontStatus = StepJobStatus.SUCCEEDED,
                            frontExtraction = result.data,
                            frontError = null,
                        )
                    }
                }
                is OperationResult.Error -> {
                    _state.update {
                        it.copy(
                            frontStatus = StepJobStatus.FAILED,
                            frontExtraction = null,
                            frontError = result.error,
                        )
                    }
                }
            }
            checkParallelJobsSettled()
        }
    }

    private fun onBackPhotoCaptured(relativePath: String) {
        backJob?.cancel()
        sessionCreatedPhotoPaths.add(relativePath)
        val languageTag = _state.value.languageTag
        _state.update {
            it.copy(
                step = BarcodeFlowStep.ANALYZING_LABEL,
                backPhotoPath = relativePath,
                backStatus = StepJobStatus.RUNNING,
                nutritionExtraction = null,
                backError = null,
            )
        }
        launchBackAnalysisJob(relativePath, languageTag)
        checkParallelJobsSettled()
    }

    private fun launchBackAnalysisJob(relativePath: String, languageTag: String) {
        backJob?.cancel()
        backJob = viewModelScope.launch {
            when (val result = analyzeBarcodeLabelUseCase.analyzeNutritionLabel(relativePath, languageTag)) {
                is OperationResult.Success -> {
                    _state.update {
                        it.copy(
                            backStatus = StepJobStatus.SUCCEEDED,
                            nutritionExtraction = result.data,
                            backError = null,
                        )
                    }
                }
                is OperationResult.Error -> {
                    _state.update {
                        it.copy(
                            backStatus = StepJobStatus.FAILED,
                            nutritionExtraction = null,
                            backError = result.error,
                        )
                    }
                }
            }
            checkParallelJobsSettled()
        }
    }

    private fun skipBackPhoto() {
        backJob?.cancel()
        _state.update {
            it.copy(
                backStatus = StepJobStatus.SKIPPED,
                backError = null,
                nutritionExtraction = null,
            )
        }
        val current = _state.value
        if (current.frontStatus == StepJobStatus.RUNNING) {
            _state.update { it.copy(step = BarcodeFlowStep.ANALYZING_LABEL) }
        } else {
            transitionToMergedEditor()
        }
    }

    private fun continueManuallyFromAnalyzing() {
        cancelAiJobs()
        transitionToMergedEditor()
    }

    private fun checkParallelJobsSettled() {
        val current = _state.value
        if (current.step != BarcodeFlowStep.ANALYZING_LABEL) return
        if (current.frontStatus.isTerminal && current.backStatus.isTerminal) {
            transitionToMergedEditor()
        }
    }

    private fun transitionToMergedEditor() {
        val current = _state.value
        val existing = editingOriginalProduct
        val merged = mergeLabelExtractionsUseCase.merge(
            front = current.frontExtraction,
            nutrition = current.nutritionExtraction,
            existing = existing,
            languageTag = current.languageTag,
        )
        val hasAnyAiData = current.frontExtraction != null || current.nutritionExtraction != null
        _state.update {
            it.copy(
                step = BarcodeFlowStep.REVIEW_EDIT,
                editor = BarcodeProductEditorState(
                    productName = merged.productName,
                    brand = merged.brand,
                    unit = merged.unit,
                    caloriesInput = merged.caloriesPer100g?.let(::formatNumberInput).orEmpty(),
                    proteinInput = merged.proteinPer100g?.let(::formatNumberInput).orEmpty(),
                    carbsInput = merged.carbsPer100g?.let(::formatNumberInput).orEmpty(),
                    fatInput = merged.fatPer100g?.let(::formatNumberInput).orEmpty(),
                    packageWeightInput = merged.packageWeightG?.let(::formatNumberInput).orEmpty(),
                    customPortions = merged.customPortions.map { p ->
                        BarcodeCustomPortionDraft(
                            id = p.id,
                            label = p.label,
                            gramsInput = formatNumberInput(p.grams),
                            isAiSuggested = p.isAiSuggested,
                        )
                    },
                    portionDialog = null,
                    isWholePackagePortionDismissed = false,
                    frontPhotoPath = current.frontPhotoPath ?: existing?.localImagePath,
                    remoteImageUrl = existing?.imageUrl,
                    hasAiExtraction = hasAnyAiData,
                    isEditingExisting = existing != null,
                    existingCachedAtEpochMs = existing?.cachedAtEpochMs,
                ),
            )
        }
    }

    private fun retryFailedAiSteps() {
        val current = _state.value
        val retryFront = current.frontStatus == StepJobStatus.FAILED && !current.frontPhotoPath.isNullOrBlank()
        val retryBack = current.backStatus == StepJobStatus.FAILED && !current.backPhotoPath.isNullOrBlank()
        if (!retryFront && !retryBack) return

        _state.update {
            it.copy(
                step = BarcodeFlowStep.ANALYZING_LABEL,
                frontStatus = if (retryFront) StepJobStatus.RUNNING else it.frontStatus,
                frontError = if (retryFront) null else it.frontError,
                backStatus = if (retryBack) StepJobStatus.RUNNING else it.backStatus,
                backError = if (retryBack) null else it.backError,
            )
        }
        val languageTag = current.languageTag
        if (retryFront) {
            launchFrontAnalysisJob(current.frontPhotoPath!!, languageTag)
        }
        if (retryBack) {
            launchBackAnalysisJob(current.backPhotoPath!!, languageTag)
        }
    }

    private fun onProductPhotoCaptured(relativePath: String) {
        sessionCreatedPhotoPaths.add(relativePath)
        _state.update { current ->
            current.copy(
                step = BarcodeFlowStep.REVIEW_EDIT,
                frontPhotoPath = relativePath,
                editor = current.editor.copy(frontPhotoPath = relativePath),
            )
        }
    }

    private fun replaceFrontPhoto(relativePath: String) {
        sessionCreatedPhotoPaths.add(relativePath)
        _state.update { current ->
            current.copy(
                frontPhotoPath = relativePath,
                editor = current.editor.copy(frontPhotoPath = relativePath),
            )
        }
    }

    private fun removeFrontPhoto() {
        _state.update { current ->
            current.copy(
                editor = current.editor.copy(
                    frontPhotoPath = null,
                    remoteImageUrl = null,
                ),
            )
        }
    }

    private fun buildInitialPortionDrafts(
        product: CachedProduct?,
        languageTag: String,
    ): List<BarcodeCustomPortionDraft> {
        if (product == null) return emptyList()
        val result = product.customPortions.toMutableList()
        val pkg = product.packageWeightG?.takeIf { it.isFinite() && it > 0.0 }
        if (pkg != null) {
            val pkgTenths = (pkg * 10.0).roundToInt()
            val alreadyCovered = result.any {
                it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID ||
                    (it.grams * 10.0).roundToInt() == pkgTenths
            }
            if (!alreadyCovered) {
                result.add(
                    0,
                    BarcodeCustomPortion(
                        id = BarcodeCustomPortion.WHOLE_PACKAGE_ID,
                        label = localizedWholePackageLabel(languageTag),
                        grams = pkg,
                        isAiSuggested = false,
                    ),
                )
            }
        }
        val srv = product.servingWeightG?.takeIf { it.isFinite() && it > 0.0 }
        if (srv != null) {
            val srvTenths = (srv * 10.0).roundToInt()
            val alreadyCovered = result.any {
                it.id == BarcodeCustomPortion.SERVING_DEFAULT_ID ||
                    (it.grams * 10.0).roundToInt() == srvTenths
            }
            if (!alreadyCovered) {
                result.add(
                    BarcodeCustomPortion(
                        id = BarcodeCustomPortion.SERVING_DEFAULT_ID,
                        label = localizedServingLabel(languageTag),
                        grams = srv,
                        isAiSuggested = false,
                    ),
                )
            }
        }
        return result.map { p ->
            BarcodeCustomPortionDraft(
                id = p.id,
                label = p.label,
                gramsInput = formatNumberInput(p.grams),
                isAiSuggested = p.isAiSuggested,
            )
        }
    }

    private fun updateEditorPackageWeight(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        val languageTag = _state.value.languageTag
        updateEditor {
            val wholeIndex = customPortions.indexOfFirst { it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID }
            val nextPortions = when {
                sanitized.isBlank() -> {
                    if (wholeIndex >= 0) {
                        customPortions.filterNot { it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID }
                    } else {
                        customPortions
                    }
                }
                wholeIndex >= 0 -> {
                    customPortions.toMutableList().apply {
                        this[wholeIndex] = this[wholeIndex].copy(gramsInput = sanitized)
                    }
                }
                !isWholePackagePortionDismissed && (parseDecimal(sanitized) ?: 0.0) > 0.0 -> {
                    listOf(
                        BarcodeCustomPortionDraft(
                            id = BarcodeCustomPortion.WHOLE_PACKAGE_ID,
                            label = localizedWholePackageLabel(languageTag),
                            gramsInput = sanitized,
                            isAiSuggested = false,
                        ),
                    ) + customPortions
                }
                else -> customPortions
            }
            copy(
                packageWeightInput = sanitized,
                customPortions = nextPortions,
                validationError = null,
            )
        }
    }

    private fun addCustomPortionPreset(label: String, kind: BarcodePortionPresetKind) {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty()) return
        val barcode = _state.value.barcode
        updateEditor {
            val base = parseDecimal(packageWeightInput)?.takeIf { it > 0.0 } ?: 100.0
            val defaultWeight = when (kind) {
                BarcodePortionPresetKind.PIECE -> base
                BarcodePortionPresetKind.SMALL -> roundToNearest5(base * 0.7).coerceAtLeast(5.0)
                BarcodePortionPresetKind.LARGE -> roundToNearest5(base * 1.35).coerceAtLeast(10.0)
                BarcodePortionPresetKind.PACKAGE -> base
            }
            val formattedWeight = formatNumberInput(defaultWeight)
            if (
                kind == BarcodePortionPresetKind.PACKAGE &&
                customPortions.none { it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID }
            ) {
                val wholeRow = BarcodeCustomPortionDraft(
                    id = BarcodeCustomPortion.WHOLE_PACKAGE_ID,
                    label = cleanLabel,
                    gramsInput = formattedWeight,
                    isAiSuggested = false,
                )
                copy(
                    packageWeightInput = packageWeightInput.ifBlank { formattedWeight },
                    customPortions = listOf(wholeRow) + customPortions,
                    isWholePackagePortionDismissed = false,
                    validationError = null,
                )
            } else {
                val newPortion = BarcodeCustomPortionDraft(
                    id = "cp_${barcode}_${nextCustomPortionSeq++}",
                    label = cleanLabel,
                    gramsInput = formattedWeight,
                    isAiSuggested = false,
                )
                copy(
                    customPortions = customPortions + newPortion,
                    validationError = null,
                )
            }
        }
    }

    private fun updateCustomPortionWeight(id: String, raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        updateEditor {
            val nextPortions = customPortions.map { draft ->
                if (draft.id == id) draft.copy(gramsInput = sanitized) else draft
            }
            val nextPackageWeight = if (id == BarcodeCustomPortion.WHOLE_PACKAGE_ID) {
                sanitized
            } else {
                packageWeightInput
            }
            copy(
                packageWeightInput = nextPackageWeight,
                customPortions = nextPortions,
                validationError = null,
            )
        }
    }

    private fun removeCustomPortion(id: String) {
        updateEditor {
            copy(
                customPortions = customPortions.filterNot { it.id == id },
                isWholePackagePortionDismissed = isWholePackagePortionDismissed ||
                    id == BarcodeCustomPortion.WHOLE_PACKAGE_ID,
                validationError = null,
            )
        }
    }

    private fun openCustomPortionDialog() {
        updateEditor {
            copy(portionDialog = BarcodePortionDialogDraft())
        }
    }

    private fun dismissCustomPortionDialog() {
        updateEditor {
            copy(portionDialog = null)
        }
    }

    private fun updateCustomPortionDialogLabel(label: String) {
        updateEditor {
            val dialog = portionDialog ?: return@updateEditor this
            copy(portionDialog = dialog.copy(label = label, isLabelError = false))
        }
    }

    private fun updateCustomPortionDialogWeight(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        updateEditor {
            val dialog = portionDialog ?: return@updateEditor this
            copy(portionDialog = dialog.copy(gramsInput = sanitized, isWeightError = false))
        }
    }

    private fun confirmCustomPortionDialog() {
        val barcode = _state.value.barcode
        updateEditor {
            val dialog = portionDialog ?: return@updateEditor this
            val trimmedLabel = dialog.label.trim()
            val weight = parseDecimal(dialog.gramsInput)
            val labelError = trimmedLabel.isEmpty()
            val weightError = weight == null || weight <= 0.0
            if (labelError || weightError) {
                return@updateEditor copy(
                    portionDialog = dialog.copy(
                        isLabelError = labelError,
                        isWeightError = weightError,
                    ),
                )
            }
            val newPortion = BarcodeCustomPortionDraft(
                id = "cp_${barcode}_${nextCustomPortionSeq++}",
                label = trimmedLabel,
                gramsInput = formatNumberInput(weight!!),
                isAiSuggested = false,
            )
            copy(
                customPortions = customPortions + newPortion,
                portionDialog = null,
                validationError = null,
            )
        }
    }

    private fun roundToNearest5(value: Double): Double = round(value / 5.0) * 5.0

    private fun deleteProduct() {
        val repo = barcodeCacheRepository ?: return
        val snapshot = _state.value
        val barcode = snapshot.barcode.trim()
        if (barcode.isEmpty() || snapshot.editor.isDeleting || !snapshot.editor.isEditingExisting) return

        updateEditor { copy(isDeleting = true) }
        viewModelScope.launch {
            when (repo.deleteByBarcode(barcode)) {
                is OperationResult.Success -> {
                    cleanupSessionPhotos()
                    val deletedName = snapshot.editor.productName.ifBlank { barcode }
                    updateEditor { copy(isDeleting = false) }
                    _effects.trySend(
                        BarcodeEffect.ShowMessage(
                            message = BarcodeMessage.PRODUCT_DELETED,
                            productName = deletedName,
                        ),
                    )
                    _effects.trySend(BarcodeEffect.ProductDeleted)
                }
                is OperationResult.Error -> {
                    updateEditor { copy(isDeleting = false) }
                    _effects.trySend(BarcodeEffect.ShowMessage(BarcodeMessage.DELETE_FAILED))
                }
            }
        }
    }

    private fun saveProduct() {
        val snapshot = _state.value
        val editor = snapshot.editor
        if (editor.isSaving) return

        val trimmedName = editor.productName.trim()
        if (trimmedName.isEmpty()) {
            updateEditor { copy(validationError = BarcodeProductValidationError.NAME_REQUIRED) }
            return
        }

        val calories = parseDecimal(editor.caloriesInput)
        val protein = if (editor.proteinInput.isBlank()) 0.0 else parseDecimal(editor.proteinInput)
        val carbs = if (editor.carbsInput.isBlank()) 0.0 else parseDecimal(editor.carbsInput)
        val fat = if (editor.fatInput.isBlank()) 0.0 else parseDecimal(editor.fatInput)
        if (
            calories == null || calories < 0.0 ||
            protein == null || protein < 0.0 ||
            carbs == null || carbs < 0.0 ||
            fat == null || fat < 0.0
        ) {
            updateEditor { copy(validationError = BarcodeProductValidationError.INVALID_NUTRITION) }
            return
        }

        val packageWeight = if (editor.packageWeightInput.isBlank()) {
            null
        } else {
            val parsed = parseDecimal(editor.packageWeightInput)
            if (parsed == null || parsed <= 0.0) {
                updateEditor { copy(validationError = BarcodeProductValidationError.INVALID_WEIGHTS) }
                return
            }
            parsed
        }

        val validatedPortions = mutableListOf<BarcodeCustomPortion>()
        for (draft in editor.customPortions) {
            val cleanLabel = draft.label.trim()
            val grams = parseDecimal(draft.gramsInput)
            if (cleanLabel.isEmpty() || grams == null || grams <= 0.0) {
                updateEditor { copy(validationError = BarcodeProductValidationError.INVALID_CUSTOM_PORTIONS) }
                return
            }
            validatedPortions.add(
                BarcodeCustomPortion(
                    id = draft.id,
                    label = cleanLabel,
                    grams = grams,
                    isAiSuggested = draft.isAiSuggested,
                ),
            )
        }

        val servingWeight = validatedPortions
            .firstOrNull { it.id == BarcodeCustomPortion.SERVING_DEFAULT_ID }
            ?.grams

        val source = when {
            editor.hasAiExtraction -> BarcodeSource.AI_LABEL
            editingOriginalProduct != null -> editingOriginalProduct!!.source
            else -> BarcodeSource.MANUAL
        }

        val tempCleanup = sessionCreatedPhotoPaths.toMutableSet().apply {
            snapshot.backPhotoPath?.let { add(it) }
            editor.frontPhotoPath?.let { remove(it) }
        }

        updateEditor { copy(isSaving = true, validationError = null) }
        viewModelScope.launch {
            when (
                val saveResult = saveBarcodeProductUseCase(
                    barcode = snapshot.barcode,
                    productName = trimmedName,
                    brand = editor.brand,
                    unit = editor.unit,
                    caloriesPer100g = calories,
                    proteinPer100g = protein,
                    carbsPer100g = carbs,
                    fatPer100g = fat,
                    servingWeightG = servingWeight,
                    packageWeightG = packageWeight,
                    source = source,
                    imageUrl = editor.remoteImageUrl,
                    localImagePath = editor.frontPhotoPath,
                    existingCachedAtEpochMs = editor.existingCachedAtEpochMs,
                    customPortions = validatedPortions,
                    tempPathsToCleanup = tempCleanup,
                )
            ) {
                is OperationResult.Success -> {
                    sessionCreatedPhotoPaths.clear()
                    val savedProduct = saveResult.data
                    val isEditing = editor.isEditingExisting
                    updateEditor { copy(isSaving = false) }
                    _effects.trySend(
                        BarcodeEffect.ShowMessage(
                            message = if (isEditing) BarcodeMessage.PRODUCT_UPDATED else BarcodeMessage.PRODUCT_SAVED,
                            productName = savedProduct.productName,
                        ),
                    )
                    _effects.trySend(
                        BarcodeEffect.OpenFoodDetail(
                            product = savedProduct,
                            isEditingExisting = isEditing,
                        ),
                    )
                }
                is OperationResult.Error -> {
                    updateEditor { copy(isSaving = false) }
                    _effects.trySend(BarcodeEffect.ShowMessage(BarcodeMessage.SAVE_FAILED))
                }
            }
        }
    }

    private fun navigateBack() {
        val current = _state.value
        when (current.step) {
            BarcodeFlowStep.CAPTURE_BACK -> {
                backJob?.cancel()
                _state.update { it.copy(step = BarcodeFlowStep.CAPTURE_FRONT) }
            }
            BarcodeFlowStep.CAPTURE_FRONT -> {
                frontJob?.cancel()
                _state.update {
                    it.copy(
                        step = if (current.editor.isEditingExisting) {
                            BarcodeFlowStep.REVIEW_EDIT
                        } else {
                            BarcodeFlowStep.NOT_FOUND
                        },
                    )
                }
            }
            BarcodeFlowStep.CAPTURE_PRODUCT_PHOTO -> {
                _state.update { it.copy(step = BarcodeFlowStep.REVIEW_EDIT) }
            }
            BarcodeFlowStep.ANALYZING_LABEL -> {
                cancelAiJobs()
                _state.update { it.copy(step = BarcodeFlowStep.CAPTURE_BACK) }
            }
            BarcodeFlowStep.REVIEW_EDIT -> {
                if (current.editor.isEditingExisting) {
                    discardAndPop()
                } else {
                    _state.update { it.copy(step = BarcodeFlowStep.NOT_FOUND) }
                }
            }
            BarcodeFlowStep.SCANNING,
            BarcodeFlowStep.SCANNER_ERROR,
            BarcodeFlowStep.LOOKING_UP,
            BarcodeFlowStep.LOOKUP_ERROR,
            BarcodeFlowStep.NOT_FOUND,
            -> discardAndPop()
        }
    }

    private fun discardAndPop() {
        cancelAllJobs()
        cleanupSessionPhotos()
        editingOriginalProduct = null
        _effects.trySend(BarcodeEffect.PopBack)
    }

    private fun reportPhotoError(error: PhotoCaptureError) {
        val message = when (error) {
            PhotoCaptureError.CAMERA_UNAVAILABLE -> BarcodeMessage.CAMERA_UNAVAILABLE
            PhotoCaptureError.CAPTURE_FAILED,
            PhotoCaptureError.PROCESSING_FAILED,
            -> BarcodeMessage.PHOTO_PROCESSING_FAILED
        }
        _effects.trySend(BarcodeEffect.ShowMessage(message))
    }

    private fun updateEditor(transform: BarcodeProductEditorState.() -> BarcodeProductEditorState) {
        _state.update { current -> current.copy(editor = current.editor.transform()) }
    }

    private fun cancelAllJobs() {
        scanJob?.cancel()
        lookupJob?.cancel()
        cancelAiJobs()
    }

    private fun cancelAiJobs() {
        frontJob?.cancel()
        backJob?.cancel()
    }

    private fun cleanupSessionPhotos() {
        if (sessionCreatedPhotoPaths.isEmpty()) return
        val toDelete = sessionCreatedPhotoPaths.toList()
        sessionCreatedPhotoPaths.clear()
        viewModelScope.launch {
            toDelete.forEach { mealPhotoStorage.deleteIfExists(it) }
        }
    }

    private fun sanitizeDecimalInput(raw: String): String {
        val filtered = buildString {
            var hasSeparator = false
            for (ch in raw) {
                when {
                    ch.isDigit() -> append(ch)
                    (ch == '.' || ch == ',') && !hasSeparator -> {
                        append(ch)
                        hasSeparator = true
                    }
                }
            }
        }
        return filtered.take(8)
    }

    private fun parseDecimal(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    private fun formatNumberInput(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.roundToInt().toString()
        } else {
            rounded.toString()
        }
    }
}
