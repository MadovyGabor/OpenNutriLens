package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSelectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyTestResult
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelInfo
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelsFetchResult
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsStatusPill
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.date_picker_cancel
import com.mgdevlab.opennutrilens.resources.onboarding_api_guide_step1
import com.mgdevlab.opennutrilens.resources.onboarding_api_guide_step2
import com.mgdevlab.opennutrilens.resources.onboarding_api_guide_step3
import com.mgdevlab.opennutrilens.resources.onboarding_api_guide_title
import com.mgdevlab.opennutrilens.resources.onboarding_api_key_label
import com.mgdevlab.opennutrilens.resources.onboarding_api_key_placeholder
import com.mgdevlab.opennutrilens.resources.onboarding_api_key_toggle_visibility
import com.mgdevlab.opennutrilens.resources.onboarding_open_ai_studio
import com.mgdevlab.opennutrilens.resources.settings_ai_advanced_subtitle
import com.mgdevlab.opennutrilens.resources.settings_ai_advanced_title
import com.mgdevlab.opennutrilens.resources.settings_ai_complex_model_label
import com.mgdevlab.opennutrilens.resources.settings_ai_fast_model_label
import com.mgdevlab.opennutrilens.resources.settings_ai_fetch_models
import com.mgdevlab.opennutrilens.resources.settings_ai_fetching_models
import com.mgdevlab.opennutrilens.resources.settings_ai_free_tier_note
import com.mgdevlab.opennutrilens.resources.settings_ai_key_removed
import com.mgdevlab.opennutrilens.resources.settings_ai_key_saved
import com.mgdevlab.opennutrilens.resources.settings_ai_key_section
import com.mgdevlab.opennutrilens.resources.settings_ai_lite_model_label
import com.mgdevlab.opennutrilens.resources.settings_ai_model_complex_badge
import com.mgdevlab.opennutrilens.resources.settings_ai_model_complex_subtitle
import com.mgdevlab.opennutrilens.resources.settings_ai_model_complex_title
import com.mgdevlab.opennutrilens.resources.settings_ai_model_default_badge
import com.mgdevlab.opennutrilens.resources.settings_ai_model_fast_badge
import com.mgdevlab.opennutrilens.resources.settings_ai_model_fast_subtitle
import com.mgdevlab.opennutrilens.resources.settings_ai_model_fast_title
import com.mgdevlab.opennutrilens.resources.settings_ai_model_lite_badge
import com.mgdevlab.opennutrilens.resources.settings_ai_model_lite_subtitle
import com.mgdevlab.opennutrilens.resources.settings_ai_model_lite_title
import com.mgdevlab.opennutrilens.resources.settings_ai_model_section
import com.mgdevlab.opennutrilens.resources.settings_ai_model_updated
import com.mgdevlab.opennutrilens.resources.settings_ai_models_empty
import com.mgdevlab.opennutrilens.resources.settings_ai_models_reset_msg
import com.mgdevlab.opennutrilens.resources.settings_ai_picker_complex_title
import com.mgdevlab.opennutrilens.resources.settings_ai_picker_fast_title
import com.mgdevlab.opennutrilens.resources.settings_ai_picker_lite_title
import com.mgdevlab.opennutrilens.resources.settings_ai_remove_confirm
import com.mgdevlab.opennutrilens.resources.settings_ai_remove_dialog_body
import com.mgdevlab.opennutrilens.resources.settings_ai_remove_dialog_title
import com.mgdevlab.opennutrilens.resources.settings_ai_remove_key
import com.mgdevlab.opennutrilens.resources.settings_ai_reset_models
import com.mgdevlab.opennutrilens.resources.settings_ai_save_key
import com.mgdevlab.opennutrilens.resources.settings_ai_status_connected
import com.mgdevlab.opennutrilens.resources.settings_ai_status_not_set
import com.mgdevlab.opennutrilens.resources.settings_ai_test_blank
import com.mgdevlab.opennutrilens.resources.settings_ai_test_invalid
import com.mgdevlab.opennutrilens.resources.settings_ai_test_key
import com.mgdevlab.opennutrilens.resources.settings_ai_test_network_error
import com.mgdevlab.opennutrilens.resources.settings_ai_test_rate_limited
import com.mgdevlab.opennutrilens.resources.settings_ai_test_server_error
import com.mgdevlab.opennutrilens.resources.settings_ai_test_valid
import com.mgdevlab.opennutrilens.resources.settings_ai_testing
import com.mgdevlab.opennutrilens.resources.settings_ai_title
import com.mgdevlab.opennutrilens.resources.settings_error_save_failed
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private const val AI_STUDIO_URL = "https://aistudio.google.com/apikey"

/**
 * Koin-wired entry point for the AI & API Key (BYOK) Settings sub-screen.
 */
@Composable
fun AiSettingsRouteScreen(
    onBack: () -> Unit,
    viewModel: AiSettingsViewModel = koinViewModel(),
    snackbarController: SnackbarController = koinInject(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AiSettingsEffect.ShowMessage -> {
                    snackbarController.showSnackbar(effect.toSnackbarEvent())
                }
            }
        }
    }

    AiSettingsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

/**
 * Stateless AI & API Key screen featuring encrypted Gemini key management, lightweight zero-token
 * "Test Key" verification, expandable Google AI Studio guide, 2-way model tier toggle, and an
 * expandable Advanced dynamic model picker for power users.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(
    state: AiSettingsState,
    onIntent: (AiSettingsIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val uriHandler = LocalUriHandler.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
                        text = stringResource(Res.string.settings_ai_title),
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // Gemini API key card
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.settings_ai_key_section))
                NutriSectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.onboarding_api_key_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            SettingsStatusPill(
                                text = stringResource(
                                    if (state.hasSavedKey) {
                                        Res.string.settings_ai_status_connected
                                    } else {
                                        Res.string.settings_ai_status_not_set
                                    },
                                ),
                                containerColor = if (state.hasSavedKey) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                contentColor = if (state.hasSavedKey) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        OutlinedTextField(
                            value = state.apiKeyInput,
                            onValueChange = { onIntent(AiSettingsIntent.UpdateApiKey(it)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            textStyle = MaterialTheme.typography.bodyLarge.withTabularFigures(),
                            placeholder = {
                                Text(text = stringResource(Res.string.onboarding_api_key_placeholder))
                            },
                            visualTransformation = if (state.isKeyVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { onIntent(AiSettingsIntent.ToggleKeyVisibility) },
                                    modifier = Modifier.size(spacing.touchTargetMin),
                                ) {
                                    Icon(
                                        imageVector = if (state.isKeyVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = stringResource(
                                            Res.string.onboarding_api_key_toggle_visibility,
                                        ),
                                    )
                                }
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            NutriSecondaryButton(
                                text = stringResource(
                                    if (state.testState is KeyTestUiState.Testing) {
                                        Res.string.settings_ai_testing
                                    } else {
                                        Res.string.settings_ai_test_key
                                    },
                                ),
                                onClick = { onIntent(AiSettingsIntent.TestKey) },
                                isLoading = state.testState is KeyTestUiState.Testing,
                                modifier = Modifier.weight(1f),
                            )
                            NutriPrimaryButton(
                                text = stringResource(Res.string.settings_ai_save_key),
                                onClick = { onIntent(AiSettingsIntent.SaveKey) },
                                enabled = !state.isSaving,
                                isLoading = state.isSaving,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        AnimatedVisibility(visible = state.testState is KeyTestUiState.Completed) {
                            val completed = state.testState as? KeyTestUiState.Completed
                            if (completed != null) {
                                KeyTestResultBanner(result = completed.result)
                            }
                        }

                        if (state.hasSavedKey) {
                            NutriTextAction(
                                text = stringResource(Res.string.settings_ai_remove_key),
                                onClick = { onIntent(AiSettingsIntent.RequestRemoveKey) },
                                contentColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }
                }
            }

            // Google AI Studio launcher + expandable 3-step guide
            NutriSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    NutriSecondaryButton(
                        text = stringResource(Res.string.onboarding_open_ai_studio),
                        leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = { runCatching { uriHandler.openUri(AI_STUDIO_URL) } },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onIntent(AiSettingsIntent.ToggleGuide) }
                            .padding(vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.onboarding_api_guide_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = if (state.isGuideExpanded) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = state.isGuideExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            modifier = Modifier.padding(top = spacing.xs),
                        ) {
                            Text(
                                text = stringResource(Res.string.onboarding_api_guide_step1),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(Res.string.onboarding_api_guide_step2),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(Res.string.onboarding_api_guide_step3),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 3-way AI Model selector (Lite vs. Fast vs. Complex)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.settings_ai_model_section))
                NutriSelectionCard(
                    title = stringResource(Res.string.settings_ai_model_lite_title),
                    subtitle = stringResource(Res.string.settings_ai_model_lite_subtitle),
                    badge = stringResource(Res.string.settings_ai_model_lite_badge),
                    leadingIcon = Icons.Rounded.DocumentScanner,
                    selected = state.selectedModelTier == AiModelTier.LITE,
                    onClick = { onIntent(AiSettingsIntent.SelectModelTier(AiModelTier.LITE)) },
                )
                NutriSelectionCard(
                    title = stringResource(Res.string.settings_ai_model_fast_title),
                    subtitle = stringResource(Res.string.settings_ai_model_fast_subtitle),
                    badge = stringResource(Res.string.settings_ai_model_fast_badge),
                    leadingIcon = Icons.Rounded.Bolt,
                    selected = state.selectedModelTier == AiModelTier.FAST,
                    onClick = { onIntent(AiSettingsIntent.SelectModelTier(AiModelTier.FAST)) },
                )
                NutriSelectionCard(
                    title = stringResource(Res.string.settings_ai_model_complex_title),
                    subtitle = stringResource(Res.string.settings_ai_model_complex_subtitle),
                    badge = stringResource(Res.string.settings_ai_model_complex_badge),
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    selected = state.selectedModelTier == AiModelTier.COMPLEX,
                    onClick = { onIntent(AiSettingsIntent.SelectModelTier(AiModelTier.COMPLEX)) },
                )
            }

            // Expandable Advanced dynamic model picker
            val loadedModels = (state.modelsFetchState as? ModelsFetchUiState.Loaded)?.models.orEmpty()
            val canPickModel = loadedModels.isNotEmpty()

            NutriSectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onIntent(AiSettingsIntent.ToggleAdvanced) }
                            .padding(vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.settings_ai_advanced_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.settings_ai_advanced_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = if (state.isAdvancedExpanded) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = state.isAdvancedExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(spacing.md),
                            modifier = Modifier.padding(top = spacing.xs),
                        ) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )

                            ModelOverrideRow(
                                label = stringResource(Res.string.settings_ai_lite_model_label),
                                modelId = state.effectiveLiteModelId,
                                isDefault = state.liteModelIdOverride.isNullOrBlank(),
                                clickable = canPickModel,
                                onClick = {
                                    onIntent(AiSettingsIntent.OpenModelPicker(ModelPickerTarget.LITE))
                                },
                            )

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            )

                            ModelOverrideRow(
                                label = stringResource(Res.string.settings_ai_fast_model_label),
                                modelId = state.effectiveFastModelId,
                                isDefault = state.fastModelIdOverride.isNullOrBlank(),
                                clickable = canPickModel,
                                onClick = {
                                    onIntent(AiSettingsIntent.OpenModelPicker(ModelPickerTarget.FAST))
                                },
                            )

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            )

                            ModelOverrideRow(
                                label = stringResource(Res.string.settings_ai_complex_model_label),
                                modelId = state.effectiveComplexModelId,
                                isDefault = state.complexModelIdOverride.isNullOrBlank(),
                                clickable = canPickModel,
                                onClick = {
                                    onIntent(AiSettingsIntent.OpenModelPicker(ModelPickerTarget.COMPLEX))
                                },
                            )

                            NutriSecondaryButton(
                                text = stringResource(
                                    if (state.modelsFetchState is ModelsFetchUiState.Loading) {
                                        Res.string.settings_ai_fetching_models
                                    } else {
                                        Res.string.settings_ai_fetch_models
                                    },
                                ),
                                onClick = { onIntent(AiSettingsIntent.FetchAvailableModels) },
                                isLoading = state.modelsFetchState is ModelsFetchUiState.Loading,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            when (val fetchState = state.modelsFetchState) {
                                is ModelsFetchUiState.Error -> {
                                    ModelsFetchErrorBanner(result = fetchState.result)
                                }
                                is ModelsFetchUiState.Loaded -> {
                                    if (fetchState.models.isEmpty()) {
                                        Text(
                                            text = stringResource(Res.string.settings_ai_models_empty),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                ModelsFetchUiState.Idle,
                                ModelsFetchUiState.Loading,
                                -> Unit
                            }

                            Text(
                                text = stringResource(Res.string.settings_ai_free_tier_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (state.hasAnyModelOverride) {
                                NutriTextAction(
                                    text = stringResource(Res.string.settings_ai_reset_models),
                                    onClick = { onIntent(AiSettingsIntent.ResetModelOverrides) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pickerTarget = state.activeModelPickerTarget
    if (pickerTarget != null) {
        val models = (state.modelsFetchState as? ModelsFetchUiState.Loaded)?.models.orEmpty()
        val activeModelId = when (pickerTarget) {
            ModelPickerTarget.LITE -> state.effectiveLiteModelId
            ModelPickerTarget.FAST -> state.effectiveFastModelId
            ModelPickerTarget.COMPLEX -> state.effectiveComplexModelId
        }
        ModelPickerDialog(
            title = stringResource(
                when (pickerTarget) {
                    ModelPickerTarget.LITE -> Res.string.settings_ai_picker_lite_title
                    ModelPickerTarget.FAST -> Res.string.settings_ai_picker_fast_title
                    ModelPickerTarget.COMPLEX -> Res.string.settings_ai_picker_complex_title
                },
            ),
            models = models,
            selectedModelId = activeModelId,
            onSelect = { modelId ->
                onIntent(AiSettingsIntent.SelectModelOverride(pickerTarget, modelId))
            },
            onDismiss = { onIntent(AiSettingsIntent.DismissModelPicker) },
        )
    }

    if (state.showRemoveConfirmation) {
        AlertDialog(
            onDismissRequest = { onIntent(AiSettingsIntent.DismissRemoveKey) },
            title = {
                Text(text = stringResource(Res.string.settings_ai_remove_dialog_title))
            },
            text = {
                Text(text = stringResource(Res.string.settings_ai_remove_dialog_body))
            },
            confirmButton = {
                TextButton(
                    onClick = { onIntent(AiSettingsIntent.ConfirmRemoveKey) },
                ) {
                    Text(
                        text = stringResource(Res.string.settings_ai_remove_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onIntent(AiSettingsIntent.DismissRemoveKey) },
                ) {
                    Text(text = stringResource(Res.string.date_picker_cancel))
                }
            },
        )
    }
}

@Composable
private fun ModelOverrideRow(
    label: String,
    modelId: String,
    isDefault: Boolean,
    clickable: Boolean,
    onClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val rowModifier = if (clickable) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = spacing.xs)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.xs)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (isDefault) {
                    SettingsStatusPill(
                        text = stringResource(Res.string.settings_ai_model_default_badge),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = modelId,
                style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (clickable) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ModelPickerDialog(
    title: String,
    models: List<GeminiModelInfo>,
    selectedModelId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                items(models, key = { it.id }) { model ->
                    val isSelected = model.id == selectedModelId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(model.id) }
                            .padding(vertical = spacing.sm, horizontal = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = model.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = model.id,
                                style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.date_picker_cancel))
            }
        },
    )
}

@Composable
private fun ModelsFetchErrorBanner(result: GeminiModelsFetchResult) {
    val spacing = OpenNutriLensTheme.spacing
    val message = when (result) {
        GeminiModelsFetchResult.BlankKey -> stringResource(Res.string.settings_ai_test_blank)
        GeminiModelsFetchResult.InvalidKey -> stringResource(Res.string.settings_ai_test_invalid)
        GeminiModelsFetchResult.RateLimited -> stringResource(Res.string.settings_ai_test_rate_limited)
        is GeminiModelsFetchResult.ServerError -> stringResource(
            Res.string.settings_ai_test_server_error,
            result.statusCode,
        )
        GeminiModelsFetchResult.NetworkError -> stringResource(Res.string.settings_ai_test_network_error)
        is GeminiModelsFetchResult.Success -> return
    }

    NutriSectionCard(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        borderColor = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.2f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun KeyTestResultBanner(result: GeminiKeyTestResult) {
    val spacing = OpenNutriLensTheme.spacing
    val isSuccess = result is GeminiKeyTestResult.Valid
    val containerColor = if (isSuccess) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (isSuccess) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    val message = when (result) {
        GeminiKeyTestResult.Valid -> stringResource(Res.string.settings_ai_test_valid)
        GeminiKeyTestResult.BlankKey -> stringResource(Res.string.settings_ai_test_blank)
        GeminiKeyTestResult.InvalidKey -> stringResource(Res.string.settings_ai_test_invalid)
        GeminiKeyTestResult.RateLimited -> stringResource(Res.string.settings_ai_test_rate_limited)
        is GeminiKeyTestResult.ServerError -> stringResource(
            Res.string.settings_ai_test_server_error,
            result.statusCode,
        )
        GeminiKeyTestResult.NetworkError -> stringResource(Res.string.settings_ai_test_network_error)
    }

    NutriSectionCard(
        containerColor = containerColor,
        borderColor = contentColor.copy(alpha = 0.2f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Icon(
                imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
            )
        }
    }
}

private fun AiSettingsEffect.ShowMessage.toSnackbarEvent(): SnackbarEvent = when (message) {
    AiSettingsMessage.KEY_SAVED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.settings_ai_key_saved),
        kind = SnackbarKind.SUCCESS,
    )
    AiSettingsMessage.KEY_REMOVED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.settings_ai_key_removed),
        kind = SnackbarKind.INFO,
    )
    AiSettingsMessage.KEY_SAVE_FAILED,
    AiSettingsMessage.KEY_REMOVE_FAILED,
    AiSettingsMessage.MODEL_UPDATE_FAILED,
    -> SnackbarEvent(
        message = UiText.StringRes(Res.string.settings_error_save_failed),
        kind = SnackbarKind.ERROR,
    )
    AiSettingsMessage.KEY_BLANK -> SnackbarEvent(
        message = UiText.StringRes(Res.string.settings_ai_test_blank),
        kind = SnackbarKind.ERROR,
    )
    AiSettingsMessage.MODEL_UPDATED -> SnackbarEvent(
        message = UiText.StringRes(Res.string.settings_ai_model_updated),
        kind = SnackbarKind.SUCCESS,
    )
    AiSettingsMessage.MODEL_OVERRIDES_RESET -> SnackbarEvent(
        message = UiText.StringRes(Res.string.settings_ai_models_reset_msg),
        kind = SnackbarKind.INFO,
    )
}
