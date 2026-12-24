package com.mgdevlab.opennutrilens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.navigation.AppRoute
import com.mgdevlab.opennutrilens.core.platform.BarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.SpeechRecognizerBridge
import com.mgdevlab.opennutrilens.core.platform.WearSyncBridge
import com.mgdevlab.opennutrilens.core.platform.getPlatformInfo
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.components.AppLoadErrorScreen
import com.mgdevlab.opennutrilens.core.presentation.components.MainScaffoldWrapper
import com.mgdevlab.opennutrilens.core.presentation.locale.LocalAppLocale
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerEffect
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerIntent
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerMessage
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerViewModel
import com.mgdevlab.opennutrilens.features.ailogger.presentation.screens.AiLoggerScreen
import com.mgdevlab.opennutrilens.features.ailogger.presentation.screens.AiPreviewScreen
import com.mgdevlab.opennutrilens.features.backup.presentation.BackupSettingsRouteScreen
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeEffect
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeIntent
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeMessage
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeViewModel
import com.mgdevlab.opennutrilens.features.barcode.presentation.screens.BarcodeFlowScreen
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardRouteScreen
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.healthconnect.presentation.HealthConnectRationaleDialog
import com.mgdevlab.opennutrilens.features.meallogger.domain.toFoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerEffect
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerMessage
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerViewModel
import com.mgdevlab.opennutrilens.features.meallogger.presentation.screens.FoodDetailScreen
import com.mgdevlab.opennutrilens.features.meallogger.presentation.screens.FoodSearchScreen
import com.mgdevlab.opennutrilens.features.meallogger.presentation.screens.ManualEntryScreen
import com.mgdevlab.opennutrilens.features.meallogger.presentation.screens.TemplateComposerScreen
import com.mgdevlab.opennutrilens.features.meallogger.presentation.screens.TemplatesScreen
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.onboarding.presentation.OnboardingRouteScreen
import com.mgdevlab.opennutrilens.features.settings.presentation.AiSettingsRouteScreen
import com.mgdevlab.opennutrilens.features.settings.presentation.DrinkContainersSettingsRouteScreen
import com.mgdevlab.opennutrilens.features.settings.presentation.GoalsSettingsRouteScreen
import com.mgdevlab.opennutrilens.features.settings.presentation.HealthConnectSettingsRouteScreen
import com.mgdevlab.opennutrilens.features.settings.presentation.ProfileSettingsRouteScreen
import com.mgdevlab.opennutrilens.features.settings.presentation.WearSettingsRouteScreen
import com.mgdevlab.opennutrilens.features.statistics.presentation.DayDrillDownRouteScreen
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_error_camera_unavailable
import com.mgdevlab.opennutrilens.resources.ai_logger_error_invalid_item
import com.mgdevlab.opennutrilens.resources.ai_logger_error_photo_processing
import com.mgdevlab.opennutrilens.resources.ai_logger_error_speech_no_match
import com.mgdevlab.opennutrilens.resources.ai_logger_error_speech_unavailable
import com.mgdevlab.opennutrilens.resources.ai_logger_msg_saved
import com.mgdevlab.opennutrilens.resources.ai_logger_msg_saved_with_template
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.barcode_msg_product_deleted
import com.mgdevlab.opennutrilens.resources.barcode_msg_product_saved
import com.mgdevlab.opennutrilens.resources.barcode_msg_product_updated
import com.mgdevlab.opennutrilens.resources.barcode_scanner_error_title
import com.mgdevlab.opennutrilens.resources.diag_barcode
import com.mgdevlab.opennutrilens.resources.diag_database
import com.mgdevlab.opennutrilens.resources.diag_health_connect
import com.mgdevlab.opennutrilens.resources.diag_platform
import com.mgdevlab.opennutrilens.resources.diag_speech
import com.mgdevlab.opennutrilens.resources.diag_wear_os
import com.mgdevlab.opennutrilens.resources.diagnostics_title
import com.mgdevlab.opennutrilens.resources.hc_msg_weight_updated
import com.mgdevlab.opennutrilens.resources.hc_msg_weight_updated_with_goals
import com.mgdevlab.opennutrilens.resources.logger_msg_delete_failed
import com.mgdevlab.opennutrilens.resources.logger_msg_meal_and_template_saved
import com.mgdevlab.opennutrilens.resources.logger_msg_meal_logged
import com.mgdevlab.opennutrilens.resources.logger_msg_meal_logged_with_kcal
import com.mgdevlab.opennutrilens.resources.logger_msg_save_failed
import com.mgdevlab.opennutrilens.resources.logger_msg_template_created
import com.mgdevlab.opennutrilens.resources.logger_msg_template_deleted
import com.mgdevlab.opennutrilens.resources.logger_msg_template_logged
import com.mgdevlab.opennutrilens.resources.status_available
import com.mgdevlab.opennutrilens.resources.status_not_installed
import com.mgdevlab.opennutrilens.resources.status_not_supported
import com.mgdevlab.opennutrilens.resources.status_ready
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private val AppNavSavedStateConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(AppRoute.Onboarding::class, AppRoute.Onboarding.serializer())
            subclass(AppRoute.Dashboard::class, AppRoute.Dashboard.serializer())
            subclass(AppRoute.Diagnostics::class, AppRoute.Diagnostics.serializer())
            subclass(AppRoute.FoodSearch::class, AppRoute.FoodSearch.serializer())
            subclass(AppRoute.FoodDetail::class, AppRoute.FoodDetail.serializer())
            subclass(AppRoute.ManualEntry::class, AppRoute.ManualEntry.serializer())
            subclass(AppRoute.Templates::class, AppRoute.Templates.serializer())
            subclass(AppRoute.TemplateComposer::class, AppRoute.TemplateComposer.serializer())
            subclass(AppRoute.BarcodeFlow::class, AppRoute.BarcodeFlow.serializer())
            subclass(AppRoute.AiLogger::class, AppRoute.AiLogger.serializer())
            subclass(AppRoute.AiPreview::class, AppRoute.AiPreview.serializer())
            subclass(AppRoute.StatsDayDetail::class, AppRoute.StatsDayDetail.serializer())
            subclass(AppRoute.ProfileSettings::class, AppRoute.ProfileSettings.serializer())
            subclass(AppRoute.GoalsSettings::class, AppRoute.GoalsSettings.serializer())
            subclass(AppRoute.AiSettings::class, AppRoute.AiSettings.serializer())
            subclass(AppRoute.DrinkContainersSettings::class, AppRoute.DrinkContainersSettings.serializer())
            subclass(AppRoute.WearSettings::class, AppRoute.WearSettings.serializer())
            subclass(AppRoute.HealthConnectSettings::class, AppRoute.HealthConnectSettings.serializer())
            subclass(AppRoute.BackupSettings::class, AppRoute.BackupSettings.serializer())
        }
    }
}

/**
 * Root Compose Multiplatform entrypoint for OpenNutriLens.
 */
@Composable
@Preview
fun App(
    appViewModel: AppViewModel = koinViewModel(),
    showHealthConnectRationale: Boolean = false,
    onDismissHealthConnectRationale: () -> Unit = {},
    openBackupSettingsRequested: Boolean = false,
    onConsumeOpenBackupSettings: () -> Unit = {},
) {
    val systemDark = isSystemInDarkTheme()
    val appState by appViewModel.state.collectAsState()
    val failed by appViewModel.failed.collectAsState()

    val useDarkTheme = when (appState?.themeMode ?: ThemeMode.SYSTEM) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    OpenNutriLensTheme(darkTheme = useDarkTheme) {
        MainScaffoldWrapper {
            val loadedState = appState
            if (loadedState == null) {
                if (failed) {
                    AppLoadErrorScreen(onRetry = appViewModel::retry)
                }
                return@MainScaffoldWrapper
            }

            LaunchedEffect(Unit) {
                appViewModel.onStartReady()
            }

            // Hoist the persistent Navigation 3 back stack above the locale key(...) block so iOS
            // tree rebuilds on language change preserve the active destination.
            val initialRoute = remember {
                if (loadedState.isOnboardingCompleted) {
                    AppRoute.Dashboard
                } else {
                    AppRoute.Onboarding
                }
            }
            val backStack = rememberNavBackStack(AppNavSavedStateConfig, initialRoute)
            var pendingTodayJumpDate by remember { mutableStateOf<LocalDate?>(null) }

            LaunchedEffect(openBackupSettingsRequested) {
                if (openBackupSettingsRequested) {
                    if (backStack.lastOrNull() != AppRoute.BackupSettings) {
                        backStack.add(AppRoute.BackupSettings)
                    }
                    onConsumeOpenBackupSettings()
                }
            }
            val mealLoggerViewModel: MealLoggerViewModel = koinViewModel()
            val loggerState by mealLoggerViewModel.state.collectAsState()
            val aiLoggerViewModel: AiLoggerViewModel = koinViewModel()
            val aiLoggerState by aiLoggerViewModel.state.collectAsState()
            val barcodeViewModel: BarcodeViewModel = koinViewModel()
            val barcodeState by barcodeViewModel.state.collectAsState()
            val snackbarController: SnackbarController = koinInject()
            val healthConnectSyncGateway: HealthConnectSyncGateway = koinInject()

            LaunchedEffect(healthConnectSyncGateway) {
                healthConnectSyncGateway.weightUpdateEvents.collect { event ->
                    val weightFormatted = ((event.weightKg * 10.0).roundToInt() / 10.0).toString()
                    snackbarController.showSnackbar(
                        SnackbarEvent(
                            message = if (event.goalsRecalculated) {
                                UiText.StringRes(
                                    Res.string.hc_msg_weight_updated_with_goals,
                                    arrayOf(weightFormatted),
                                )
                            } else {
                                UiText.StringRes(
                                    Res.string.hc_msg_weight_updated,
                                    arrayOf(weightFormatted),
                                )
                            },
                            kind = SnackbarKind.INFO,
                        ),
                    )
                }
            }

            LaunchedEffect(barcodeViewModel) {
                barcodeViewModel.effects.collect { effect ->
                    when (effect) {
                        is BarcodeEffect.OpenFoodDetail -> {
                            if (effect.isEditingExisting) {
                                mealLoggerViewModel.onIntent(
                                    MealLoggerIntent.RefreshFoodDetailProduct(effect.product),
                                )
                                if (backStack.lastOrNull() is AppRoute.BarcodeFlow && backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            } else {
                                val targetDate = loggerState.targetDate ?: barcodeState.targetDate
                                val slot = loggerState.selectedSlot
                                mealLoggerViewModel.onIntent(
                                    MealLoggerIntent.SelectFoodForDetail(
                                        result = effect.product.toFoodSearchResult(),
                                        pickerMode = false,
                                    ),
                                )
                                if (backStack.lastOrNull() is AppRoute.BarcodeFlow) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                                backStack.add(
                                    AppRoute.FoodDetail(
                                        dateIso = targetDate?.toString().orEmpty(),
                                        slotName = slot.name,
                                        pickerMode = false,
                                    ),
                                )
                            }
                        }
                        BarcodeEffect.ProductDeleted -> {
                            // Pop BarcodeFlow and the edited FoodDetail route so the user lands back safely.
                            if (backStack.size > 1 && backStack.lastOrNull() is AppRoute.BarcodeFlow) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                            if (backStack.size > 1 && backStack.lastOrNull() is AppRoute.FoodDetail) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        }
                        BarcodeEffect.NavigateToAiSettings -> {
                            backStack.add(AppRoute.AiSettings)
                        }
                        BarcodeEffect.PopBack -> {
                            if (backStack.size > 1) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        }
                        is BarcodeEffect.ShowMessage -> {
                            snackbarController.showSnackbar(effect.toSnackbarEvent())
                        }
                    }
                }
            }

            LaunchedEffect(aiLoggerViewModel) {
                aiLoggerViewModel.effects.collect { effect ->
                    when (effect) {
                        AiLoggerEffect.NavigateToPreview -> {
                            backStack.add(AppRoute.AiPreview)
                        }
                        AiLoggerEffect.NavigateToAiSettings -> {
                            backStack.add(AppRoute.AiSettings)
                        }
                        AiLoggerEffect.PopPreview -> {
                            if (backStack.lastOrNull() == AppRoute.AiPreview && backStack.size > 1) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        }
                        AiLoggerEffect.PopToDashboard -> {
                            while (backStack.size > 1 && backStack.lastOrNull() != AppRoute.Dashboard) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        }
                        is AiLoggerEffect.ShowMessage -> {
                            snackbarController.showSnackbar(effect.toSnackbarEvent())
                        }
                    }
                }
            }

            LaunchedEffect(mealLoggerViewModel) {
                mealLoggerViewModel.effects.collect { effect ->
                    when (effect) {
                        is MealLoggerEffect.ShowMessage -> {
                            snackbarController.showSnackbar(effect.toSnackbarEvent())
                        }
                        MealLoggerEffect.PopBack -> {
                            if (backStack.size > 1) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        }
                        MealLoggerEffect.PopToDashboard -> {
                            while (backStack.size > 1 && backStack.lastOrNull() != AppRoute.Dashboard) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        }
                        MealLoggerEffect.PopToTemplateComposer -> {
                            while (backStack.size > 1 && backStack.lastOrNull() !is AppRoute.TemplateComposer) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        }
                    }
                }
            }

            CompositionLocalProvider(LocalAppLocale provides loadedState.languageTag) {
                val effectiveLocale = loadedState.languageTag ?: LocalAppLocale.current
                LaunchedEffect(effectiveLocale) {
                    mealLoggerViewModel.onIntent(MealLoggerIntent.UpdateLanguageTag(effectiveLocale))
                    aiLoggerViewModel.onIntent(AiLoggerIntent.UpdateLanguageTag(effectiveLocale))
                    barcodeViewModel.onIntent(BarcodeIntent.UpdateLanguageTag(effectiveLocale))
                }
                key(if (LocalAppLocale.rebuildsTreeOnChange) loadedState.languageTag else null) {
                    NavDisplay(
                        backStack = backStack,
                        onBack = {
                            if (backStack.lastOrNull() is AppRoute.BarcodeFlow) {
                                barcodeViewModel.onIntent(BarcodeIntent.NavigateBack)
                            } else if (backStack.lastOrNull() == AppRoute.AiPreview && aiLoggerState.draft != null) {
                                aiLoggerViewModel.onIntent(AiLoggerIntent.RequestLeavePreview)
                            } else if (backStack.size > 1) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        },
                        entryProvider = entryProvider {
                            entry<AppRoute.Onboarding> {
                                OnboardingRouteScreen(
                                    onCompleted = {
                                        if (backStack.lastOrNull() != AppRoute.Dashboard) {
                                            backStack.add(AppRoute.Dashboard)
                                        }
                                        while (backStack.size > 1) {
                                            backStack.removeAt(0)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.Dashboard> {
                                DashboardRouteScreen(
                                    themeMode = loadedState.themeMode,
                                    currentLanguageTag = loadedState.languageTag,
                                    onSelectThemeMode = appViewModel::setThemeMode,
                                    onSelectLanguage = appViewModel::setLanguage,
                                    onOpenProfileSettings = {
                                        backStack.add(AppRoute.ProfileSettings)
                                    },
                                    onOpenGoalsSettings = {
                                        backStack.add(AppRoute.GoalsSettings)
                                    },
                                    onOpenAiSettings = {
                                        backStack.add(AppRoute.AiSettings)
                                    },
                                    onOpenDrinkContainersSettings = {
                                        backStack.add(AppRoute.DrinkContainersSettings)
                                    },
                                    onOpenWearSettings = {
                                        backStack.add(AppRoute.WearSettings)
                                    },
                                    onOpenHealthConnectSettings = {
                                        backStack.add(AppRoute.HealthConnectSettings)
                                    },
                                    onOpenBackupSettings = {
                                        backStack.add(AppRoute.BackupSettings)
                                    },
                                    onOpenDiagnostics = {
                                        backStack.add(AppRoute.Diagnostics)
                                    },
                                    onOpenDayDrillDown = { date ->
                                        backStack.add(AppRoute.StatsDayDetail(dateIso = date.toString()))
                                    },
                                    pendingTodayJumpDate = pendingTodayJumpDate,
                                    onConsumePendingTodayJump = { pendingTodayJumpDate = null },
                                    onOpenLogger = { mode, slot, date ->
                                        val resolvedSlot = slot ?: MealSlot.BREAKFAST
                                        mealLoggerViewModel.onIntent(
                                            MealLoggerIntent.StartSession(
                                                mode = mode,
                                                slot = resolvedSlot,
                                                date = date,
                                                languageTag = effectiveLocale,
                                            ),
                                        )
                                        val targetRoute = when (mode) {
                                            LoggerEntryMode.SEARCH -> AppRoute.FoodSearch(
                                                dateIso = date.toString(),
                                                slotName = resolvedSlot.name,
                                                pickerMode = false,
                                            )
                                            LoggerEntryMode.MANUAL -> AppRoute.ManualEntry(
                                                dateIso = date.toString(),
                                                slotName = resolvedSlot.name,
                                            )
                                            LoggerEntryMode.TEMPLATES -> AppRoute.Templates(
                                                dateIso = date.toString(),
                                                slotName = resolvedSlot.name,
                                            )
                                            LoggerEntryMode.AI_PHOTO_VOICE -> {
                                                aiLoggerViewModel.onIntent(
                                                    AiLoggerIntent.StartSession(
                                                        slot = resolvedSlot,
                                                        date = date,
                                                        languageTag = effectiveLocale,
                                                    ),
                                                )
                                                AppRoute.AiLogger(
                                                    dateIso = date.toString(),
                                                    slotName = resolvedSlot.name,
                                                )
                                            }
                                            LoggerEntryMode.BARCODE -> {
                                                barcodeViewModel.onIntent(
                                                    BarcodeIntent.StartScanSession(
                                                        date = date,
                                                        slot = resolvedSlot,
                                                        languageTag = effectiveLocale,
                                                    ),
                                                )
                                                AppRoute.BarcodeFlow(
                                                    dateIso = date.toString(),
                                                    slotName = resolvedSlot.name,
                                                )
                                            }
                                        }
                                        backStack.add(targetRoute)
                                    },
                                )
                            }
                            entry<AppRoute.FoodSearch> { route ->
                                FoodSearchScreen(
                                    searchState = loggerState.search,
                                    onIntent = mealLoggerViewModel::onIntent,
                                    onSelectFood = { result ->
                                        mealLoggerViewModel.onIntent(
                                            MealLoggerIntent.SelectFoodForDetail(
                                                result = result,
                                                pickerMode = route.pickerMode,
                                            ),
                                        )
                                        backStack.add(
                                            AppRoute.FoodDetail(
                                                dateIso = route.dateIso,
                                                slotName = route.slotName,
                                                pickerMode = route.pickerMode,
                                            ),
                                        )
                                    },
                                    onSwitchToManual = {
                                        val targetDate = loggerState.targetDate ?: return@FoodSearchScreen
                                        mealLoggerViewModel.onIntent(
                                            MealLoggerIntent.PrepareManualEntry(
                                                slot = loggerState.selectedSlot,
                                                date = targetDate,
                                                initialName = loggerState.search.query.trim(),
                                                preselectSaveAsTemplate = false,
                                            ),
                                        )
                                        backStack.add(
                                            AppRoute.ManualEntry(
                                                dateIso = route.dateIso,
                                                slotName = loggerState.selectedSlot.name,
                                            ),
                                        )
                                    },
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.FoodDetail> {
                                FoodDetailScreen(
                                    selectedSlot = loggerState.selectedSlot,
                                    detailState = loggerState.detail,
                                    dailyConsumed = loggerState.dailyConsumed,
                                    dailyTargets = loggerState.dailyTargets,
                                    onIntent = mealLoggerViewModel::onIntent,
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                    onEditBarcodeProduct = { cachedProduct ->
                                        val targetDate = loggerState.targetDate ?: return@FoodDetailScreen
                                        barcodeViewModel.onIntent(
                                            BarcodeIntent.StartEditExistingProduct(
                                                product = cachedProduct,
                                                date = targetDate,
                                                slot = loggerState.selectedSlot,
                                                languageTag = effectiveLocale,
                                            ),
                                        )
                                        backStack.add(
                                            AppRoute.BarcodeFlow(
                                                dateIso = targetDate.toString(),
                                                slotName = loggerState.selectedSlot.name,
                                                editBarcode = cachedProduct.barcode,
                                            ),
                                        )
                                    },
                                )
                            }
                            entry<AppRoute.ManualEntry> {
                                ManualEntryScreen(
                                    selectedSlot = loggerState.selectedSlot,
                                    manualState = loggerState.manual,
                                    onIntent = mealLoggerViewModel::onIntent,
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.Templates> {
                                TemplatesScreen(
                                    selectedSlot = loggerState.selectedSlot,
                                    templatesState = loggerState.templates,
                                    onIntent = mealLoggerViewModel::onIntent,
                                    onSelectTemplateForDetail = { template ->
                                        mealLoggerViewModel.onIntent(MealLoggerIntent.SelectTemplateForDetail(template))
                                        backStack.add(
                                            AppRoute.FoodDetail(
                                                dateIso = loggerState.targetDate?.toString().orEmpty(),
                                                slotName = loggerState.selectedSlot.name,
                                                pickerMode = false,
                                            ),
                                        )
                                    },
                                    onCreateTemplate = {
                                        mealLoggerViewModel.onIntent(
                                            MealLoggerIntent.StartTemplateComposer(loggerState.selectedSlot),
                                        )
                                        backStack.add(
                                            AppRoute.TemplateComposer(defaultSlotName = loggerState.selectedSlot.name),
                                        )
                                    },
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.TemplateComposer> {
                                TemplateComposerScreen(
                                    composerState = loggerState.templateComposer,
                                    onIntent = mealLoggerViewModel::onIntent,
                                    onPickFromSearch = {
                                        mealLoggerViewModel.onIntent(
                                            MealLoggerIntent.StartPickerSearch(effectiveLocale),
                                        )
                                        backStack.add(
                                            AppRoute.FoodSearch(
                                                dateIso = loggerState.targetDate?.toString().orEmpty(),
                                                slotName = loggerState.templateComposer.defaultSlot.name,
                                                pickerMode = true,
                                            ),
                                        )
                                    },
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.BarcodeFlow> {
                                BarcodeFlowScreen(
                                    state = barcodeState,
                                    onIntent = barcodeViewModel::onIntent,
                                )
                            }
                            entry<AppRoute.AiLogger> {
                                AiLoggerScreen(
                                    state = aiLoggerState,
                                    onIntent = aiLoggerViewModel::onIntent,
                                    onPlatformMessage = aiLoggerViewModel::emitMessage,
                                    onBack = {
                                        aiLoggerViewModel.onIntent(AiLoggerIntent.DiscardSession)
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.AiPreview> {
                                AiPreviewScreen(
                                    state = aiLoggerState,
                                    onIntent = aiLoggerViewModel::onIntent,
                                    onPlatformMessage = aiLoggerViewModel::emitMessage,
                                    onBack = {
                                        aiLoggerViewModel.onIntent(AiLoggerIntent.RequestLeavePreview)
                                    },
                                )
                            }
                            entry<AppRoute.StatsDayDetail> { route ->
                                DayDrillDownRouteScreen(
                                    dateIso = route.dateIso,
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                    onOpenOnTodayTab = { date ->
                                        pendingTodayJumpDate = date
                                        while (backStack.size > 1 && backStack.lastOrNull() != AppRoute.Dashboard) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.ProfileSettings> {
                                ProfileSettingsRouteScreen(
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.GoalsSettings> {
                                GoalsSettingsRouteScreen(
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.AiSettings> {
                                AiSettingsRouteScreen(
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.DrinkContainersSettings> {
                                DrinkContainersSettingsRouteScreen(
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.WearSettings> {
                                WearSettingsRouteScreen(
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                    onOpenDrinkContainersSettings = {
                                        backStack.add(AppRoute.DrinkContainersSettings)
                                    },
                                )
                            }
                            entry<AppRoute.HealthConnectSettings> {
                                HealthConnectSettingsRouteScreen(
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.BackupSettings> {
                                BackupSettingsRouteScreen(
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                            entry<AppRoute.Diagnostics> {
                                DiagnosticsScreen(
                                    onBack = {
                                        if (backStack.size > 1) {
                                            backStack.removeAt(backStack.lastIndex)
                                        }
                                    },
                                )
                            }
                        },
                    )
                }
            }

            if (showHealthConnectRationale) {
                HealthConnectRationaleDialog(onDismiss = onDismissHealthConnectRationale)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiagnosticsScreen(
    onBack: () -> Unit,
    healthConnectBridge: HealthConnectBridge = koinInject(),
    speechRecognizerBridge: SpeechRecognizerBridge = koinInject(),
    barcodeScannerBridge: BarcodeScannerBridge = koinInject(),
    wearSyncBridge: WearSyncBridge = koinInject(),
) {
    val spacing = OpenNutriLensTheme.spacing
    val platformInfo = remember { getPlatformInfo() }
    val hcStatus = remember { healthConnectBridge.getAvailability() }
    val speechReady = remember { speechRecognizerBridge.isAvailable() }
    val barcodeReady = remember { barcodeScannerBridge.isAvailable() }
    val wearSupported = remember { wearSyncBridge.isSupported() }

    Scaffold(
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
                        text = stringResource(Res.string.diagnostics_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            NutriHeroCard {
                DiagnosticRow(
                    label = stringResource(Res.string.diag_platform),
                    value = platformInfo.name,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs))
                DiagnosticRow(
                    label = stringResource(Res.string.diag_health_connect),
                    value = when (hcStatus) {
                        HealthConnectAvailability.AVAILABLE -> stringResource(Res.string.status_available)
                        HealthConnectAvailability.NOT_INSTALLED -> stringResource(Res.string.status_not_installed)
                        HealthConnectAvailability.NOT_SUPPORTED -> stringResource(Res.string.status_not_supported)
                    },
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs))
                DiagnosticRow(
                    label = stringResource(Res.string.diag_speech),
                    value = stringResource(
                        if (speechReady) Res.string.status_available else Res.string.status_not_supported,
                    ),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs))
                DiagnosticRow(
                    label = stringResource(Res.string.diag_barcode),
                    value = stringResource(
                        if (barcodeReady) Res.string.status_available else Res.string.status_not_supported,
                    ),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs))
                DiagnosticRow(
                    label = stringResource(Res.string.diag_wear_os),
                    value = stringResource(
                        if (wearSupported) Res.string.status_available else Res.string.status_not_supported,
                    ),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = spacing.xs))
                DiagnosticRow(
                    label = stringResource(Res.string.diag_database),
                    value = stringResource(Res.string.status_ready),
                )
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun MealLoggerEffect.ShowMessage.toSnackbarEvent(): SnackbarEvent = when (message) {
    MealLoggerMessage.MEAL_LOGGED -> SnackbarEvent(
        message = if (caloriesKcal != null) {
            UiText.StringRes(
                Res.string.logger_msg_meal_logged_with_kcal,
                arrayOf(mealName.orEmpty(), caloriesKcal),
            )
        } else {
            UiText.StringRes(Res.string.logger_msg_meal_logged, arrayOf(mealName.orEmpty()))
        },
        kind = SnackbarKind.SUCCESS,
    )
    MealLoggerMessage.MEAL_AND_TEMPLATE_SAVED -> SnackbarEvent(
        message = if (caloriesKcal != null) {
            UiText.StringRes(
                Res.string.logger_msg_meal_logged_with_kcal,
                arrayOf(mealName.orEmpty(), caloriesKcal),
            )
        } else {
            UiText.StringRes(Res.string.logger_msg_meal_and_template_saved, arrayOf(mealName.orEmpty()))
        },
        kind = SnackbarKind.SUCCESS,
    )
    MealLoggerMessage.TEMPLATE_LOGGED -> SnackbarEvent(
        message = if (caloriesKcal != null) {
            UiText.StringRes(
                Res.string.logger_msg_meal_logged_with_kcal,
                arrayOf(mealName.orEmpty(), caloriesKcal),
            )
        } else {
            UiText.StringRes(Res.string.logger_msg_template_logged, arrayOf(mealName.orEmpty()))
        },
        kind = SnackbarKind.SUCCESS,
    )
    MealLoggerMessage.TEMPLATE_CREATED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.logger_msg_template_created, arrayOf(mealName.orEmpty())),
        kind = SnackbarKind.SUCCESS,
    )
    MealLoggerMessage.TEMPLATE_DELETED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.logger_msg_template_deleted, arrayOf(mealName.orEmpty())),
        kind = SnackbarKind.INFO,
    )
    MealLoggerMessage.SAVE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.logger_msg_save_failed),
        kind = SnackbarKind.ERROR,
    )
    MealLoggerMessage.DELETE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.logger_msg_delete_failed),
        kind = SnackbarKind.ERROR,
    )
}

private fun AiLoggerEffect.ShowMessage.toSnackbarEvent(): SnackbarEvent = when (message) {
    AiLoggerMessage.MEAL_SAVED -> SnackbarEvent(
        message = UiText.StringRes(
            Res.string.ai_logger_msg_saved,
            arrayOf(mealName.orEmpty(), caloriesKcal ?: 0),
        ),
        kind = SnackbarKind.SUCCESS,
    )
    AiLoggerMessage.MEAL_SAVED_WITH_TEMPLATE -> SnackbarEvent(
        message = UiText.StringRes(
            Res.string.ai_logger_msg_saved_with_template,
            arrayOf(mealName.orEmpty()),
        ),
        kind = SnackbarKind.SUCCESS,
    )
    AiLoggerMessage.SAVE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.logger_msg_save_failed),
        kind = SnackbarKind.ERROR,
    )
    AiLoggerMessage.CAMERA_UNAVAILABLE -> SnackbarEvent(
        message = UiText.StringRes(Res.string.ai_logger_error_camera_unavailable),
        kind = SnackbarKind.ERROR,
    )
    AiLoggerMessage.PHOTO_PROCESSING_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.ai_logger_error_photo_processing),
        kind = SnackbarKind.ERROR,
    )
    AiLoggerMessage.SPEECH_UNAVAILABLE -> SnackbarEvent(
        message = UiText.StringRes(Res.string.ai_logger_error_speech_unavailable),
        kind = SnackbarKind.INFO,
    )
    AiLoggerMessage.SPEECH_NO_MATCH -> SnackbarEvent(
        message = UiText.StringRes(Res.string.ai_logger_error_speech_no_match),
        kind = SnackbarKind.INFO,
    )
    AiLoggerMessage.INVALID_ITEM_INPUT -> SnackbarEvent(
        message = UiText.StringRes(Res.string.ai_logger_error_invalid_item),
        kind = SnackbarKind.ERROR,
    )
}

private fun BarcodeEffect.ShowMessage.toSnackbarEvent(): SnackbarEvent = when (message) {
    BarcodeMessage.PRODUCT_SAVED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.barcode_msg_product_saved, arrayOf(productName.orEmpty())),
        kind = SnackbarKind.SUCCESS,
    )
    BarcodeMessage.PRODUCT_UPDATED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.barcode_msg_product_updated, arrayOf(productName.orEmpty())),
        kind = SnackbarKind.SUCCESS,
    )
    BarcodeMessage.PRODUCT_DELETED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.barcode_msg_product_deleted, arrayOf(productName.orEmpty())),
        kind = SnackbarKind.SUCCESS,
    )
    BarcodeMessage.DELETE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.logger_msg_save_failed),
        kind = SnackbarKind.ERROR,
    )
    BarcodeMessage.SAVE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.logger_msg_save_failed),
        kind = SnackbarKind.ERROR,
    )
    BarcodeMessage.CAMERA_UNAVAILABLE -> SnackbarEvent(
        message = UiText.StringRes(Res.string.ai_logger_error_camera_unavailable),
        kind = SnackbarKind.ERROR,
    )
    BarcodeMessage.PHOTO_PROCESSING_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.ai_logger_error_photo_processing),
        kind = SnackbarKind.ERROR,
    )
    BarcodeMessage.SCANNER_UNAVAILABLE -> SnackbarEvent(
        message = UiText.StringRes(Res.string.barcode_scanner_error_title),
        kind = SnackbarKind.ERROR,
    )
}
