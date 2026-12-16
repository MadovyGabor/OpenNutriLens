package com.mgdevlab.opennutrilens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.mgdevlab.opennutrilens.core.designsystem.MacroDisplayStyle
import com.mgdevlab.opennutrilens.core.designsystem.MacroValueStyle
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.navigation.AppRoute
import com.mgdevlab.opennutrilens.core.platform.BarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.SpeechRecognizerBridge
import com.mgdevlab.opennutrilens.core.platform.getPlatformInfo
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.components.AppLoadErrorScreen
import com.mgdevlab.opennutrilens.core.presentation.components.MainScaffoldWrapper
import com.mgdevlab.opennutrilens.core.presentation.locale.LocalAppLocale
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarAction
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.app_name
import com.mgdevlab.opennutrilens.resources.app_tagline
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.diag_barcode
import com.mgdevlab.opennutrilens.resources.diag_database
import com.mgdevlab.opennutrilens.resources.diag_health_connect
import com.mgdevlab.opennutrilens.resources.diag_platform
import com.mgdevlab.opennutrilens.resources.diag_speech
import com.mgdevlab.opennutrilens.resources.diagnostics_title
import com.mgdevlab.opennutrilens.resources.language_en
import com.mgdevlab.opennutrilens.resources.language_hu
import com.mgdevlab.opennutrilens.resources.language_section_title
import com.mgdevlab.opennutrilens.resources.language_sk
import com.mgdevlab.opennutrilens.resources.language_system
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_preview_title
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.open_diagnostics
import com.mgdevlab.opennutrilens.resources.setup_card_subtitle
import com.mgdevlab.opennutrilens.resources.setup_card_title
import com.mgdevlab.opennutrilens.resources.snackbar_error_btn
import com.mgdevlab.opennutrilens.resources.snackbar_error_msg
import com.mgdevlab.opennutrilens.resources.snackbar_info_btn
import com.mgdevlab.opennutrilens.resources.snackbar_info_msg
import com.mgdevlab.opennutrilens.resources.snackbar_section_title
import com.mgdevlab.opennutrilens.resources.snackbar_success_btn
import com.mgdevlab.opennutrilens.resources.snackbar_success_msg
import com.mgdevlab.opennutrilens.resources.snackbar_undo
import com.mgdevlab.opennutrilens.resources.status_available
import com.mgdevlab.opennutrilens.resources.status_not_installed
import com.mgdevlab.opennutrilens.resources.status_not_supported
import com.mgdevlab.opennutrilens.resources.status_ready
import com.mgdevlab.opennutrilens.resources.swatch_background
import com.mgdevlab.opennutrilens.resources.swatch_primary
import com.mgdevlab.opennutrilens.resources.swatch_secondary
import com.mgdevlab.opennutrilens.resources.toggle_dark_mode
import com.mgdevlab.opennutrilens.resources.toggle_light_mode
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private val AppNavSavedStateConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(AppRoute.SetupHome::class, AppRoute.SetupHome.serializer())
            subclass(AppRoute.Diagnostics::class, AppRoute.Diagnostics.serializer())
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
) {
    val systemDark = isSystemInDarkTheme()
    var darkThemeOverride by remember { mutableStateOf<Boolean?>(null) }
    val useDarkTheme = darkThemeOverride ?: systemDark

    val appState by appViewModel.state.collectAsState()
    val failed by appViewModel.failed.collectAsState()

    // Hoist the persistent Navigation 3 back stack above the locale key(...) block so iOS
    // tree rebuilds on language change preserve the active destination.
    val backStack = rememberNavBackStack(AppNavSavedStateConfig, AppRoute.SetupHome)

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

            CompositionLocalProvider(LocalAppLocale provides loadedState.languageTag) {
                key(if (LocalAppLocale.rebuildsTreeOnChange) loadedState.languageTag else null) {
                    NavDisplay(
                        backStack = backStack,
                        onBack = {
                            if (backStack.size > 1) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                        },
                        entryProvider = entryProvider {
                            entry<AppRoute.SetupHome> {
                                SetupHomeScreen(
                                    isDarkTheme = useDarkTheme,
                                    selectedLanguageTag = loadedState.languageTag,
                                    onToggleTheme = { darkThemeOverride = !useDarkTheme },
                                    onSelectLanguage = appViewModel::setLanguage,
                                    onOpenDiagnostics = { backStack.add(AppRoute.Diagnostics) },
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SetupHomeScreen(
    isDarkTheme: Boolean,
    selectedLanguageTag: String?,
    onToggleTheme: () -> Unit,
    onSelectLanguage: (String?) -> Unit,
    onOpenDiagnostics: () -> Unit,
    snackbarController: SnackbarController = koinInject(),
) {
    val macroColors = OpenNutriLensTheme.macroColors
    val undoLabel = stringResource(Res.string.snackbar_undo)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = stringResource(Res.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    FilledTonalButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(
                                if (isDarkTheme) Res.string.toggle_light_mode else Res.string.toggle_dark_mode,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.setup_card_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(Res.string.setup_card_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ThemeSwatch(
                            label = stringResource(Res.string.swatch_primary),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        ThemeSwatch(
                            label = stringResource(Res.string.swatch_secondary),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                        ThemeSwatch(
                            label = stringResource(Res.string.swatch_background),
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.macro_preview_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column {
                            Text(
                                text = stringResource(Res.string.macro_kcal),
                                style = MaterialTheme.typography.labelMedium,
                                color = macroColors.calories,
                            )
                            Text(
                                text = "1,850",
                                style = MacroDisplayStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        MacroStatItem(
                            label = stringResource(Res.string.macro_protein),
                            value = "140 g",
                            accent = macroColors.protein,
                        )
                        MacroStatItem(
                            label = stringResource(Res.string.macro_carbs),
                            value = "180 g",
                            accent = macroColors.carbs,
                        )
                        MacroStatItem(
                            label = stringResource(Res.string.macro_fat),
                            value = "60 g",
                            accent = macroColors.fat,
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.language_section_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val options = listOf(
                            null to stringResource(Res.string.language_system),
                            "en" to stringResource(Res.string.language_en),
                            "hu" to stringResource(Res.string.language_hu),
                            "sk" to stringResource(Res.string.language_sk),
                        )
                        options.forEach { (tag, label) ->
                            FilterChip(
                                selected = selectedLanguageTag == tag,
                                onClick = { onSelectLanguage(tag) },
                                label = { Text(text = label) },
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = stringResource(Res.string.snackbar_section_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                snackbarController.showSnackbar(
                                    SnackbarEvent(
                                        message = UiText.StringRes(Res.string.snackbar_info_msg),
                                        kind = SnackbarKind.INFO,
                                    ),
                                )
                            },
                        ) {
                            Text(text = stringResource(Res.string.snackbar_info_btn))
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                snackbarController.showSnackbar(
                                    SnackbarEvent(
                                        message = UiText.StringRes(Res.string.snackbar_success_msg),
                                        action = SnackbarAction(name = undoLabel) {},
                                        kind = SnackbarKind.SUCCESS,
                                    ),
                                )
                            },
                        ) {
                            Text(text = stringResource(Res.string.snackbar_success_btn))
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                snackbarController.showSnackbar(
                                    SnackbarEvent(
                                        message = UiText.StringRes(Res.string.snackbar_error_msg),
                                        kind = SnackbarKind.ERROR,
                                    ),
                                )
                            },
                        ) {
                            Text(text = stringResource(Res.string.snackbar_error_btn))
                        }
                    }
                }
            }

            Button(
                onClick = onOpenDiagnostics,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = stringResource(Res.string.open_diagnostics))
            }
        }
    }
}

@Composable
private fun ThemeSwatch(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MacroStatItem(
    label: String,
    value: String,
    accent: Color,
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
        )
        Text(
            text = value,
            style = MacroValueStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiagnosticsScreen(
    onBack: () -> Unit,
    healthConnectBridge: HealthConnectBridge = koinInject(),
    speechRecognizerBridge: SpeechRecognizerBridge = koinInject(),
    barcodeScannerBridge: BarcodeScannerBridge = koinInject(),
) {
    val platformInfo = remember { getPlatformInfo() }
    val hcStatus = remember { healthConnectBridge.getAvailability() }
    val speechReady = remember { speechRecognizerBridge.isAvailable() }
    val barcodeReady = remember { barcodeScannerBridge.isAvailable() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DiagnosticRow(
                        label = stringResource(Res.string.diag_platform),
                        value = platformInfo.name,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    DiagnosticRow(
                        label = stringResource(Res.string.diag_health_connect),
                        value = when (hcStatus) {
                            HealthConnectAvailability.AVAILABLE -> stringResource(Res.string.status_available)
                            HealthConnectAvailability.NOT_INSTALLED -> stringResource(Res.string.status_not_installed)
                            HealthConnectAvailability.NOT_SUPPORTED -> stringResource(Res.string.status_not_supported)
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    DiagnosticRow(
                        label = stringResource(Res.string.diag_speech),
                        value = stringResource(
                            if (speechReady) Res.string.status_available else Res.string.status_not_supported,
                        ),
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    DiagnosticRow(
                        label = stringResource(Res.string.diag_barcode),
                        value = stringResource(
                            if (barcodeReady) Res.string.status_available else Res.string.status_not_supported,
                        ),
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    DiagnosticRow(
                        label = stringResource(Res.string.diag_database),
                        value = stringResource(Res.string.status_ready),
                    )
                }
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
