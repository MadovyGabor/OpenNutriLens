package com.mgdevlab.opennutrilens.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.TimeText
import com.mgdevlab.opennutrilens.wear.ui.theme.OpenNutriLensWearTheme

@Composable
fun WearApp(viewModel: WearViewModel) {
    val uiState by viewModel.state.collectAsState()
    val display = uiState.display
    var waterScrollProgress by remember { mutableFloatStateOf(0f) }

    OpenNutriLensWearTheme(themeMode = display.watchThemeMode) {
        if (uiState.showContainerPicker) {
            ContainerPickerDialog(
                display = display,
                onSelectContainer = viewModel::onSelectContainer,
                onManualSync = viewModel::onManualSync,
                onDismiss = viewModel::onDismissContainerPicker,
            )
        } else {
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
            AppScaffold(
                timeText = {
                    val timeAlpha = if (pagerState.currentPage == 0) {
                        (1f - waterScrollProgress * 6f).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    TimeText(
                        modifier = Modifier.graphicsLayer { alpha = timeAlpha },
                    )
                },
            ) {
                HorizontalPagerScaffold(pagerState = pagerState) {
                    HorizontalPager(state = pagerState) { page ->
                        AnimatedPage(pageIndex = page, pagerState = pagerState) {
                            ScreenScaffold {
                                when (page) {
                                    0 -> WaterPage(
                                        display = display,
                                        onAddWater = viewModel::onAddWater,
                                        onSubtractWater = viewModel::onSubtractWater,
                                        onOpenPicker = viewModel::onOpenContainerPicker,
                                        onManualSync = viewModel::onManualSync,
                                        onDismissError = viewModel::onDismissError,
                                        onScrollProgressChanged = { progress ->
                                            waterScrollProgress = progress
                                        },
                                    )
                                    else -> MacrosGlancePage(
                                        display = display,
                                        onManualSync = viewModel::onManualSync,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
