package com.mgdevlab.opennutrilens.core.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.app_name
import com.mgdevlab.opennutrilens.resources.dashboard_daily_targets_title
import com.mgdevlab.opennutrilens.resources.dashboard_goals_loading
import com.mgdevlab.opennutrilens.resources.dashboard_greeting_default
import com.mgdevlab.opennutrilens.resources.dashboard_greeting_named
import com.mgdevlab.opennutrilens.resources.dashboard_placeholder_subtitle
import com.mgdevlab.opennutrilens.resources.dashboard_toggle_theme
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.macro_water
import com.mgdevlab.opennutrilens.resources.onboarding_plan_card_badge_custom
import com.mgdevlab.opennutrilens.resources.onboarding_plan_card_badge_recommended
import com.mgdevlab.opennutrilens.resources.open_diagnostics
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import com.mgdevlab.opennutrilens.resources.unit_ml
import com.mgdevlab.opennutrilens.resources.value_with_unit
import kotlin.time.Clock
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * UI state for the temporary post-onboarding dashboard placeholder until Milestone 3 (`feat/dashboard`).
 */
data class DashboardPlaceholderState(
    val firstName: String? = null,
    val dailyGoals: DailyGoals? = null,
    val isLoading: Boolean = true,
)

/**
 * Lightweight ViewModel exposing the user's saved greeting name and active daily goals.
 */
class DashboardPlaceholderViewModel(
    profileRepository: ProfileRepository,
    clock: Clock = Clock.System,
    timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val today = clock.todayIn(timeZoneProvider())

    val state: StateFlow<DashboardPlaceholderState> = combine(
        profileRepository.observeProfile(),
        profileRepository.observeDailyGoal(today),
    ) { profile, goals ->
        DashboardPlaceholderState(
            firstName = profile?.firstName,
            dailyGoals = goals,
            isLoading = false,
        )
    }.catch {
        emit(DashboardPlaceholderState(isLoading = false))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardPlaceholderState(),
    )
}

/**
 * Koin-connected wrapper for [DashboardPlaceholderScreen].
 */
@Composable
fun DashboardPlaceholderRouteScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    viewModel: DashboardPlaceholderViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    DashboardPlaceholderScreen(
        state = state,
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
        onOpenDiagnostics = onOpenDiagnostics,
    )
}

/**
 * Temporary Dashboard placeholder displaying personalized greeting, saved daily macro goals, and
 * navigation to Platform Diagnostics until Milestone 3 replaces it with the full Dashboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardPlaceholderScreen(
    state: DashboardPlaceholderState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val kcalUnit = stringResource(Res.string.unit_kcal)
    val gramsUnit = stringResource(Res.string.unit_grams)
    val mlUnit = stringResource(Res.string.unit_ml)

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.size(spacing.touchTargetMin),
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = stringResource(Res.string.dashboard_toggle_theme),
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
                .padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                val greeting = state.firstName?.takeIf { it.isNotBlank() }?.let { name ->
                    stringResource(Res.string.dashboard_greeting_named, name)
                } ?: stringResource(Res.string.dashboard_greeting_default)

                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(Res.string.dashboard_placeholder_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val goals = state.dailyGoals
            NutriHeroCard(
                title = stringResource(Res.string.dashboard_daily_targets_title),
                subtitle = goals?.let {
                    stringResource(
                        if (it.isCustomOverride) {
                            Res.string.onboarding_plan_card_badge_custom
                        } else {
                            Res.string.onboarding_plan_card_badge_recommended
                        },
                    )
                },
            ) {
                if (goals != null) {
                    NutriMacroSummaryRow(
                        caloriesLabel = stringResource(Res.string.macro_kcal),
                        caloriesValue = stringResource(Res.string.value_with_unit, goals.caloriesKcal, kcalUnit),
                        proteinLabel = stringResource(Res.string.macro_protein),
                        proteinValue = stringResource(Res.string.value_with_unit, goals.proteinG, gramsUnit),
                        carbsLabel = stringResource(Res.string.macro_carbs),
                        carbsValue = stringResource(Res.string.value_with_unit, goals.carbsG, gramsUnit),
                        fatLabel = stringResource(Res.string.macro_fat),
                        fatValue = stringResource(Res.string.value_with_unit, goals.fatG, gramsUnit),
                        waterLabel = goals.waterGoalMl?.let { stringResource(Res.string.macro_water) },
                        waterValue = goals.waterGoalMl?.let {
                            stringResource(Res.string.value_with_unit, it, mlUnit)
                        },
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.dashboard_goals_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.size(spacing.xs))

            NutriPrimaryButton(
                text = stringResource(Res.string.open_diagnostics),
                onClick = onOpenDiagnostics,
                leadingIcon = Icons.Rounded.Settings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
