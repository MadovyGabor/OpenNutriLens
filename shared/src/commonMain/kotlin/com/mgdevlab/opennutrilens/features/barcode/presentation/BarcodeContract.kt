package com.mgdevlab.opennutrilens.features.barcode.presentation

import com.mgdevlab.opennutrilens.core.platform.PhotoCaptureError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeAiError
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.FrontPhotoExtraction
import com.mgdevlab.opennutrilens.features.barcode.domain.NutritionLabelExtraction
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsError
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import kotlinx.datetime.LocalDate

/** Active step inside `BarcodeFlowScreen`. */
enum class BarcodeFlowStep {
    SCANNING,
    SCANNER_ERROR,
    LOOKING_UP,
    LOOKUP_ERROR,
    NOT_FOUND,
    CAPTURE_FRONT,
    CAPTURE_BACK,
    ANALYZING_LABEL,
    REVIEW_EDIT,
}

/** Independent execution status of Step 1 (front) and Step 2 (nutrition table) AI jobs. */
enum class StepJobStatus {
    IDLE,
    RUNNING,
    SUCCEEDED,
    FAILED,
    SKIPPED,
    ;

    val isTerminal: Boolean
        get() = this == SUCCEEDED || this == FAILED || this == SKIPPED
}

/** Inline validation errors for `BarcodeProductEditorView`. */
enum class BarcodeProductValidationError {
    NAME_REQUIRED,
    INVALID_NUTRITION,
    INVALID_WEIGHTS,
}

/** Editable form state for reviewing AI-extracted, manually entered, or existing barcode products. */
data class BarcodeProductEditorState(
    val productName: String = "",
    val brand: String = "",
    val unit: ProductUnit = ProductUnit.G,
    val caloriesInput: String = "",
    val proteinInput: String = "",
    val carbsInput: String = "",
    val fatInput: String = "",
    val servingWeightInput: String = "",
    val packageWeightInput: String = "",
    val frontPhotoPath: String? = null,
    val remoteImageUrl: String? = null,
    val hasAiExtraction: Boolean = false,
    val isEditingExisting: Boolean = false,
    val existingCachedAtEpochMs: Long? = null,
    val validationError: BarcodeProductValidationError? = null,
    val isSaving: Boolean = false,
)

/** Immutable MVI state for [BarcodeViewModel]. */
data class BarcodeState(
    val step: BarcodeFlowStep = BarcodeFlowStep.SCANNING,
    val targetDate: LocalDate? = null,
    val selectedSlot: MealSlot = MealSlot.BREAKFAST,
    val languageTag: String = "en",
    val barcode: String = "",
    val manualBarcodeInput: String = "",
    val hasApiKey: Boolean = false,
    val isScannerAvailable: Boolean = true,
    val lookupError: OpenFoodFactsError? = null,
    val frontPhotoPath: String? = null,
    val backPhotoPath: String? = null,
    val frontStatus: StepJobStatus = StepJobStatus.IDLE,
    val backStatus: StepJobStatus = StepJobStatus.IDLE,
    val frontExtraction: FrontPhotoExtraction? = null,
    val nutritionExtraction: NutritionLabelExtraction? = null,
    val frontError: BarcodeAiError? = null,
    val backError: BarcodeAiError? = null,
    val editor: BarcodeProductEditorState = BarcodeProductEditorState(),
)

/** User intents handled by [BarcodeViewModel]. */
sealed interface BarcodeIntent {
    data class StartScanSession(
        val date: LocalDate,
        val slot: MealSlot,
        val languageTag: String,
    ) : BarcodeIntent

    data class StartEditExistingProduct(
        val product: CachedProduct,
        val date: LocalDate,
        val slot: MealSlot,
        val languageTag: String,
    ) : BarcodeIntent

    data class UpdateLanguageTag(val languageTag: String) : BarcodeIntent
    data object RefreshApiKeyStatus : BarcodeIntent
    data object RetryScan : BarcodeIntent
    data class UpdateManualBarcodeInput(val input: String) : BarcodeIntent
    data object SubmitManualBarcode : BarcodeIntent
    data object RetryLookup : BarcodeIntent

    // Not found actions
    data object StartAiLabelScan : BarcodeIntent
    data object StartManualProductEntry : BarcodeIntent
    data object OpenAiSettings : BarcodeIntent

    // 2-step AI capture & analysis
    data class OnFrontPhotoCaptured(val relativePath: String) : BarcodeIntent
    data class OnBackPhotoCaptured(val relativePath: String) : BarcodeIntent
    data object SkipBackPhoto : BarcodeIntent
    data object ContinueManuallyFromAnalyzing : BarcodeIntent
    data object RetryFailedAiSteps : BarcodeIntent

    // Editor
    data class UpdateEditorName(val value: String) : BarcodeIntent
    data class UpdateEditorBrand(val value: String) : BarcodeIntent
    data class SelectEditorUnit(val unit: ProductUnit) : BarcodeIntent
    data class UpdateEditorCalories(val value: String) : BarcodeIntent
    data class UpdateEditorProtein(val value: String) : BarcodeIntent
    data class UpdateEditorCarbs(val value: String) : BarcodeIntent
    data class UpdateEditorFat(val value: String) : BarcodeIntent
    data class UpdateEditorServingWeight(val value: String) : BarcodeIntent
    data class UpdateEditorPackageWeight(val value: String) : BarcodeIntent
    data class ReplaceFrontPhoto(val relativePath: String) : BarcodeIntent
    data object RemoveFrontPhoto : BarcodeIntent
    data object RescanWithAiFromEditor : BarcodeIntent
    data object SaveProduct : BarcodeIntent

    // Navigation & platform errors
    data object NavigateBack : BarcodeIntent
    data object DiscardSession : BarcodeIntent
    data class ReportPhotoCaptureError(val error: PhotoCaptureError) : BarcodeIntent
}

/** Transient snackbar message keys emitted by [BarcodeViewModel]. */
enum class BarcodeMessage {
    PRODUCT_SAVED,
    PRODUCT_UPDATED,
    SAVE_FAILED,
    CAMERA_UNAVAILABLE,
    PHOTO_PROCESSING_FAILED,
    SCANNER_UNAVAILABLE,
}

/** One-shot side effects emitted by [BarcodeViewModel]. */
sealed interface BarcodeEffect {
    data class OpenFoodDetail(
        val product: CachedProduct,
        val isEditingExisting: Boolean,
    ) : BarcodeEffect

    data object NavigateToAiSettings : BarcodeEffect
    data object PopBack : BarcodeEffect
    data class ShowMessage(
        val message: BarcodeMessage,
        val productName: String? = null,
    ) : BarcodeEffect
}
