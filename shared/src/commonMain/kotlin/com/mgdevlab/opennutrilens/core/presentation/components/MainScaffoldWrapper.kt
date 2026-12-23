package com.mgdevlab.opennutrilens.core.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarSignal
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Mutable holder for the active bottom bar or floating action area height so [MainScaffoldWrapper]
 * offsets snackbars cleanly above bottom chrome.
 */
@Stable
class BottomBarHeight {
    var value: Dp by mutableStateOf(0.dp)
}

/** Provides the shared [BottomBarHeight] state across the composition tree. */
val LocalBottomBarHeight = compositionLocalOf { BottomBarHeight() }

/**
 * Updates [LocalBottomBarHeight] with [height] while this composable is in the tree, and resets it
 * to `0.dp` on disposal.
 */
@Composable
fun ProvideBottomBarHeight(height: Dp) {
    val bottomBarHeight = LocalBottomBarHeight.current
    LaunchedEffect(height) {
        bottomBarHeight.value = height
    }
    DisposableEffect(bottomBarHeight) {
        onDispose {
            bottomBarHeight.value = 0.dp
        }
    }
}

/**
 * Root scaffold wrapper hosting the global [SnackbarHost] and collecting [SnackbarController]
 * signals sequentially.
 */
@Composable
fun MainScaffoldWrapper(
    snackbarController: SnackbarController = koinInject(),
    content: @Composable () -> Unit,
) {
    val hostState = remember { SnackbarHostState() }
    val bottomBar = LocalBottomBarHeight.current

    LaunchedEffect(snackbarController) {
        var displayJob: Job? = null
        snackbarController.signals.collect { signal ->
            displayJob?.cancel()
            hostState.currentSnackbarData?.dismiss()
            when (signal) {
                is SnackbarSignal.Dismiss -> Unit
                is SnackbarSignal.Show -> {
                    val event = signal.event
                    displayJob = launch {
                        try {
                            val resolvedMessage = event.message.asStringSuspend()
                            val result = hostState.showSnackbar(
                                AppSnackbarVisuals(
                                    message = resolvedMessage,
                                    actionLabel = event.action?.name,
                                    withDismissAction = event.action == null,
                                    duration = SnackbarDuration.Short,
                                    kind = event.kind,
                                ),
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                event.action?.action?.invoke()
                            }
                        } finally {
                            snackbarController.onDismissed(event)
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = hostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = bottomBar.value),
                snackbar = { data -> AppSnackbar(data) },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            content()
        }
    }
}
