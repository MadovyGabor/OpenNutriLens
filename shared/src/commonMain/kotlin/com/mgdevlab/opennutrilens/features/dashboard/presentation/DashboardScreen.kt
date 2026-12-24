package com.mgdevlab.opennutrilens.features.dashboard.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.presentation.components.ProvideBottomBarHeight
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.DailyMacroHeroCard
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.DashboardSpeedDialFab
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.EditMealSheet
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.HydrationCard
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.MealSlotSectionCard
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.ReadOnlyMealInfoSheet
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.WeekDayStrip
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.settings.presentation.SettingsRouteScreen
import com.mgdevlab.opennutrilens.features.statistics.presentation.StatsRouteScreen
import com.mgdevlab.opennutrilens.features.wear.presentation.components.WearDashboardSyncIndicator
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_msg_ai_api_key_required
import com.mgdevlab.opennutrilens.resources.dashboard_msg_meal_delete_failed
import com.mgdevlab.opennutrilens.resources.dashboard_msg_meal_deleted
import com.mgdevlab.opennutrilens.resources.dashboard_msg_meal_readonly
import com.mgdevlab.opennutrilens.resources.dashboard_msg_meal_save_failed
import com.mgdevlab.opennutrilens.resources.dashboard_msg_meal_updated
import com.mgdevlab.opennutrilens.resources.dashboard_msg_template_save_failed
import com.mgdevlab.opennutrilens.resources.dashboard_msg_template_saved
import com.mgdevlab.opennutrilens.resources.dashboard_msg_water_added
import com.mgdevlab.opennutrilens.resources.dashboard_msg_water_failed
import com.mgdevlab.opennutrilens.resources.dashboard_msg_water_removed
import com.mgdevlab.opennutrilens.features.backup.presentation.components.DashboardBackupErrorBanner
import com.mgdevlab.opennutrilens.features.backup.presentation.components.DashboardBackupReminderCard
import com.mgdevlab.opennutrilens.resources.dashboard_section_hydration
import com.mgdevlab.opennutrilens.resources.dashboard_section_meals
import com.mgdevlab.opennutrilens.resources.dashboard_section_overview
import com.mgdevlab.opennutrilens.resources.nav_settings
import com.mgdevlab.opennutrilens.resources.nav_stats
import com.mgdevlab.opennutrilens.resources.nav_today
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Koin-wired entry screen for the Dashboard route, bridging [DashboardViewModel] effects to
 * [SnackbarController] and logger/settings callbacks.
 */
@Composable
fun DashboardRouteScreen(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    currentLanguageTag: String? = null,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onSelectLanguage: (String?) -> Unit = {},
    onOpenProfileSettings: () -> Unit = {},
    onOpenGoalsSettings: () -> Unit = {},
    onOpenAiSettings: () -> Unit = {},
    onOpenDrinkContainersSettings: () -> Unit = {},
    onOpenWearSettings: () -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    onOpenBackupSettings: () -> Unit = {},
    onOpenDiagnostics: () -> Unit,
    onOpenLogger: (LoggerEntryMode, MealSlot?, LocalDate) -> Unit = { _, _, _ -> },
    onOpenDayDrillDown: (LocalDate) -> Unit = {},
    pendingTodayJumpDate: LocalDate? = null,
    onConsumePendingTodayJump: () -> Unit = {},
    viewModel: DashboardViewModel = koinViewModel(),
    snackbarController: SnackbarController = koinInject(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(pendingTodayJumpDate) {
        if (pendingTodayJumpDate != null) {
            viewModel.onIntent(DashboardIntent.JumpToDateOnToday(pendingTodayJumpDate))
            onConsumePendingTodayJump()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DashboardEffect.OpenLogger -> {
                    onOpenLogger(effect.mode, effect.slot, effect.date)
                }
                is DashboardEffect.ShowMessage -> {
                    snackbarController.showSnackbar(effect.toSnackbarEvent())
                }
            }
        }
    }

    DashboardScreen(
        state = state,
        themeMode = themeMode,
        currentLanguageTag = currentLanguageTag,
        onIntent = viewModel::onIntent,
        onSelectThemeMode = onSelectThemeMode,
        onSelectLanguage = onSelectLanguage,
        onOpenProfileSettings = onOpenProfileSettings,
        onOpenGoalsSettings = onOpenGoalsSettings,
        onOpenAiSettings = onOpenAiSettings,
        onOpenDrinkContainersSettings = onOpenDrinkContainersSettings,
        onOpenWearSettings = onOpenWearSettings,
        onOpenHealthConnectSettings = onOpenHealthConnectSettings,
        onOpenBackupSettings = onOpenBackupSettings,
        onOpenDiagnostics = onOpenDiagnostics,
        onOpenDayDrillDown = onOpenDayDrillDown,
    )
}

/**
 * Stateless Dashboard screen hosting the 3-tab `NavigationBar` (Today / Stats / Settings), 7-day strip,
 * horizontal day `HorizontalPager`, hero calorie ring & macros, collapsible meal sections,
 * hydration card, rotating speed-dial FAB, and `EditMealSheet`.
 */
@Composable
fun DashboardScreen(
    state: DashboardState,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    currentLanguageTag: String? = null,
    onIntent: (DashboardIntent) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onSelectLanguage: (String?) -> Unit = {},
    onOpenProfileSettings: () -> Unit = {},
    onOpenGoalsSettings: () -> Unit = {},
    onOpenAiSettings: () -> Unit = {},
    onOpenDrinkContainersSettings: () -> Unit = {},
    onOpenWearSettings: () -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    onOpenBackupSettings: () -> Unit = {},
    onOpenDiagnostics: () -> Unit,
    onOpenDayDrillDown: (LocalDate) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    ProvideBottomBarHeight(80.dp)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            DashboardBottomNavigationBar(
                selectedTab = state.selectedTab,
                onSelectTab = { onIntent(DashboardIntent.SelectTab(it)) },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (state.selectedTab) {
                DashboardTab.TODAY -> {
                    TodayDashboardContent(
                        state = state,
                        onIntent = onIntent,
                        onOpenWearSettings = onOpenWearSettings,
                        onOpenBackupSettings = onOpenBackupSettings,
                    )

                    // Dimmed scrim when speed-dial is open
                    AnimatedVisibility(
                        visible = state.isSpeedDialOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onIntent(DashboardIntent.DismissSpeedDial) },
                                ),
                        )
                    }

                    // Bottom-right rotating speed-dial FAB
                    DashboardSpeedDialFab(
                        isOpen = state.isSpeedDialOpen,
                        hasGeminiApiKey = state.hasGeminiApiKey,
                        onToggle = { onIntent(DashboardIntent.ToggleSpeedDial) },
                        onSelectMode = { mode ->
                            onIntent(DashboardIntent.OpenLogger(mode = mode, slot = null))
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(spacing.lg),
                    )
                }

                DashboardTab.STATS -> {
                    StatsRouteScreen(
                        onOpenDayDrillDown = onOpenDayDrillDown,
                    )
                }

                DashboardTab.SETTINGS -> {
                    SettingsRouteScreen(
                        themeMode = themeMode,
                        currentLanguageTag = currentLanguageTag,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectLanguage = onSelectLanguage,
                        onOpenProfileSettings = onOpenProfileSettings,
                        onOpenGoalsSettings = onOpenGoalsSettings,
                        onOpenAiSettings = onOpenAiSettings,
                        onOpenDrinkContainersSettings = onOpenDrinkContainersSettings,
                        onOpenWearSettings = onOpenWearSettings,
                        onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                        onOpenBackupSettings = onOpenBackupSettings,
                        onOpenDiagnostics = onOpenDiagnostics,
                    )
                }
            }
        }
    }

    val editingDraft = state.editingMeal
    if (editingDraft != null) {
        EditMealSheet(
            draft = editingDraft,
            onDismiss = { onIntent(DashboardIntent.DismissEditMeal) },
            onUpdateGrams = { onIntent(DashboardIntent.UpdateEditGrams(it)) },
            onToggleManualOverride = { onIntent(DashboardIntent.ToggleManualMacroOverride) },
            onUpdateCalories = { onIntent(DashboardIntent.UpdateEditCalories(it)) },
            onUpdateProtein = { onIntent(DashboardIntent.UpdateEditProtein(it)) },
            onUpdateCarbs = { onIntent(DashboardIntent.UpdateEditCarbs(it)) },
            onUpdateFat = { onIntent(DashboardIntent.UpdateEditFat(it)) },
            onSelectSlot = { onIntent(DashboardIntent.UpdateEditSlot(it)) },
            onSave = { onIntent(DashboardIntent.SaveEditedMeal) },
            onSaveAsTemplate = { onIntent(DashboardIntent.SaveEditedMealAsTemplate) },
            onDelete = { onIntent(DashboardIntent.DeleteEditedMeal) },
        )
    }

    val readOnlyMeal = state.inspectingReadOnlyMeal
    if (readOnlyMeal != null) {
        ReadOnlyMealInfoSheet(
            meal = readOnlyMeal,
            onOpenHealthConnect = {
                onIntent(DashboardIntent.DismissReadOnlyMealInfo)
                onOpenHealthConnectSettings()
            },
            onDismiss = { onIntent(DashboardIntent.DismissReadOnlyMealInfo) },
        )
    }
}

@Composable
private fun TodayDashboardContent(
    state: DashboardState,
    onIntent: (DashboardIntent) -> Unit,
    onOpenWearSettings: () -> Unit,
    onOpenBackupSettings: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val totalDays = (state.minDate.daysUntil(state.today)).coerceAtLeast(0) + 1
    val latestSelectedDate by rememberUpdatedState(state.selectedDate)
    val latestOnIntent by rememberUpdatedState(onIntent)

    Box(modifier = Modifier.fillMaxSize()) {
        // Keying by (minDate, today) keeps page indices cleanly bounded to minDate..today
        // without stale-page jumps when minDate resolves asynchronously.
        key(state.minDate, state.today) {
            val targetPage = pageIndexForDate(
                minDate = state.minDate,
                today = state.today,
                date = state.selectedDate,
            )
            val pagerState = rememberPagerState(
                initialPage = targetPage,
                pageCount = { totalDays },
            )

            // Sync state.selectedDate -> pager (only when not currently dragging)
            LaunchedEffect(targetPage) {
                if (pagerState.settledPage != targetPage && !pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage(targetPage)
                }
            }

            // Sync user horizontal swipe -> ViewModel selectedDate using fresh latestSelectedDate
            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage }
                    .distinctUntilChanged()
                    .collect { page ->
                        val date = dateForPageIndex(
                            minDate = state.minDate,
                            today = state.today,
                            page = page,
                        )
                        if (date != latestSelectedDate) {
                            latestOnIntent(DashboardIntent.SelectDate(date))
                        }
                    }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val pageDate = dateForPageIndex(
                    minDate = state.minDate,
                    today = state.today,
                    page = page,
                )
                val snapshot = state.snapshot?.takeIf { it.date == pageDate }

                if (snapshot == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        item(key = "week_day_strip") {
                            WeekDayStrip(
                                today = state.today,
                                minDate = state.minDate,
                                selectedDate = state.selectedDate,
                                weekDays = state.weekDays,
                                canGoPreviousDay = state.canGoPreviousDay,
                                canGoNextDay = state.canGoNextDay,
                                onPreviousDay = { onIntent(DashboardIntent.PreviousDay) },
                                onNextDay = { onIntent(DashboardIntent.NextDay) },
                                onJumpToToday = { onIntent(DashboardIntent.JumpToToday) },
                                onSelectDate = { onIntent(DashboardIntent.SelectDate(it)) },
                            )
                        }
                        val autoBackupError = state.backupBanner.autoBackupError
                        if (autoBackupError != null) {
                            item(key = "backup_error_banner") {
                                DashboardBackupErrorBanner(
                                    error = autoBackupError,
                                    onFixClick = onOpenBackupSettings,
                                    onDismissClick = { onIntent(DashboardIntent.DismissBackupErrorBanner) },
                                    modifier = Modifier.padding(horizontal = spacing.lg),
                                )
                            }
                        }
                        item(key = "section_overview_${snapshot.date}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.lg),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DashboardSectionLabel(
                                    text = stringResource(Res.string.dashboard_section_overview),
                                )
                                if (state.wearSyncIndicator.isVisible) {
                                    WearDashboardSyncIndicator(
                                        syncState = state.wearSyncIndicator.syncState,
                                        onClick = onOpenWearSettings,
                                    )
                                }
                            }
                        }

                        item(key = "hero_${snapshot.date}") {
                            DailyMacroHeroCard(
                                summary = snapshot.summary,
                                modifier = Modifier.padding(horizontal = spacing.lg),
                            )
                        }

                        item(key = "section_meals_${snapshot.date}") {
                            DashboardSectionLabel(
                                text = stringResource(Res.string.dashboard_section_meals),
                                modifier = Modifier.padding(
                                    start = spacing.lg,
                                    end = spacing.lg,
                                    top = spacing.xs,
                                ),
                            )
                        }

                        items(
                            items = snapshot.sections,
                            key = { section -> "slot_${snapshot.date}_${section.slot.name}" },
                        ) { section ->
                            MealSlotSectionCard(
                                section = section,
                                isExpanded = state.isSlotExpanded(section.slot),
                                onToggleExpanded = {
                                    onIntent(DashboardIntent.ToggleSlotExpanded(section.slot))
                                },
                                onAddMealClick = {
                                    onIntent(
                                        DashboardIntent.OpenLogger(
                                            mode = LoggerEntryMode.SEARCH,
                                            slot = section.slot,
                                        ),
                                    )
                                },
                                onMealClick = { meal ->
                                    onIntent(DashboardIntent.OpenEditMeal(meal))
                                },
                                modifier = Modifier.padding(horizontal = spacing.lg),
                            )
                        }

                        item(key = "section_hydration_${snapshot.date}") {
                            DashboardSectionLabel(
                                text = stringResource(Res.string.dashboard_section_hydration),
                                modifier = Modifier.padding(
                                    start = spacing.lg,
                                    end = spacing.lg,
                                    top = spacing.xs,
                                ),
                            )
                        }

                        item(key = "hydration_${snapshot.date}") {
                            HydrationCard(
                                hydration = snapshot.summary.hydration,
                                waterLogs = snapshot.waterLogs,
                                containers = state.drinkContainers,
                                selectedContainer = state.selectedDrinkContainer,
                                onSelectContainer = { containerId ->
                                    onIntent(DashboardIntent.SelectDrinkContainer(containerId))
                                },
                                onAddWater = { amountMl -> onIntent(DashboardIntent.AddWater(amountMl)) },
                                onSubtractWater = { amountMl ->
                                    onIntent(DashboardIntent.SubtractWater(amountMl))
                                },
                                modifier = Modifier.padding(horizontal = spacing.lg),
                            )
                        }

                        if (state.backupBanner.showBackupReminder) {
                            item(key = "backup_reminder_card") {
                                DashboardBackupReminderCard(
                                    onSetupClick = onOpenBackupSettings,
                                    onLaterClick = { onIntent(DashboardIntent.SnoozeBackupReminder) },
                                    onDisableClick = { onIntent(DashboardIntent.DisableBackupReminder) },
                                    modifier = Modifier.padding(horizontal = spacing.lg),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = OpenNutriLensTheme.spacing.xs),
    )
}

@Composable
private fun DashboardBottomNavigationBar(
    selectedTab: DashboardTab,
    onSelectTab: (DashboardTab) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        val itemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        NavigationBarItem(
            selected = selectedTab == DashboardTab.TODAY,
            onClick = { onSelectTab(DashboardTab.TODAY) },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = null,
                )
            },
            label = {
                Text(
                    text = stringResource(Res.string.nav_today),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = itemColors,
        )

        NavigationBarItem(
            selected = selectedTab == DashboardTab.STATS,
            onClick = { onSelectTab(DashboardTab.STATS) },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                )
            },
            label = {
                Text(
                    text = stringResource(Res.string.nav_stats),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = itemColors,
        )

        NavigationBarItem(
            selected = selectedTab == DashboardTab.SETTINGS,
            onClick = { onSelectTab(DashboardTab.SETTINGS) },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                )
            },
            label = {
                Text(
                    text = stringResource(Res.string.nav_settings),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = itemColors,
        )
    }
}

internal fun pageIndexForDate(
    minDate: LocalDate,
    today: LocalDate,
    date: LocalDate,
): Int {
    val maxIndex = minDate.daysUntil(today).coerceAtLeast(0)
    return minDate.daysUntil(date).coerceIn(0, maxIndex)
}

internal fun dateForPageIndex(
    minDate: LocalDate,
    today: LocalDate,
    page: Int,
): LocalDate {
    val maxIndex = minDate.daysUntil(today).coerceAtLeast(0)
    val clampedPage = page.coerceIn(0, maxIndex)
    return minDate.plus(clampedPage, DateTimeUnit.DAY).coerceAtMost(today)
}

private fun DashboardEffect.ShowMessage.toSnackbarEvent(): SnackbarEvent = when (message) {
    DashboardMessage.WATER_ADDED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_water_added, arrayOf(amountMl ?: 0)),
        kind = SnackbarKind.SUCCESS,
    )
    DashboardMessage.WATER_REMOVED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_water_removed, arrayOf(amountMl ?: 0)),
        kind = SnackbarKind.INFO,
    )
    DashboardMessage.WATER_UPDATE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_water_failed),
        kind = SnackbarKind.ERROR,
    )
    DashboardMessage.MEAL_UPDATED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_meal_updated),
        kind = SnackbarKind.SUCCESS,
    )
    DashboardMessage.MEAL_DELETED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_meal_deleted),
        kind = SnackbarKind.INFO,
    )
    DashboardMessage.MEAL_SAVE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_meal_save_failed),
        kind = SnackbarKind.ERROR,
    )
    DashboardMessage.MEAL_DELETE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_meal_delete_failed),
        kind = SnackbarKind.ERROR,
    )
    DashboardMessage.READ_ONLY_MEAL -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_meal_readonly),
        kind = SnackbarKind.INFO,
    )
    DashboardMessage.AI_API_KEY_REQUIRED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_ai_api_key_required),
        kind = SnackbarKind.INFO,
    )
    DashboardMessage.TEMPLATE_SAVED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_template_saved),
        kind = SnackbarKind.SUCCESS,
    )
    DashboardMessage.TEMPLATE_SAVE_FAILED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.dashboard_msg_template_save_failed),
        kind = SnackbarKind.ERROR,
    )
}
