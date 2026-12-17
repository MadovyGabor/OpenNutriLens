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
import androidx.compose.runtime.remember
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
import com.mgdevlab.opennutrilens.core.platform.getPlatformInfo
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.components.AppLoadErrorScreen
import com.mgdevlab.opennutrilens.core.presentation.components.MainScaffoldWrapper
import com.mgdevlab.opennutrilens.core.presentation.locale.LocalAppLocale
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardRouteScreen
import com.mgdevlab.opennutrilens.features.onboarding.presentation.OnboardingRouteScreen
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.diag_barcode
import com.mgdevlab.opennutrilens.resources.diag_database
import com.mgdevlab.opennutrilens.resources.diag_health_connect
import com.mgdevlab.opennutrilens.resources.diag_platform
import com.mgdevlab.opennutrilens.resources.diag_speech
import com.mgdevlab.opennutrilens.resources.diagnostics_title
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
                                    isDarkTheme = useDarkTheme,
                                    currentLanguageTag = loadedState.languageTag,
                                    onToggleTheme = {
                                        appViewModel.setThemeMode(
                                            if (useDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK,
                                        )
                                    },
                                    onSelectLanguage = appViewModel::setLanguage,
                                    onOpenDiagnostics = {
                                        backStack.add(AppRoute.Diagnostics)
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
) {
    val spacing = OpenNutriLensTheme.spacing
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
