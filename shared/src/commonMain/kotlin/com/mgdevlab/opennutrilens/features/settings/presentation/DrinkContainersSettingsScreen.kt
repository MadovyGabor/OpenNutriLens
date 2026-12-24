package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.resolveLocalizedName
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.drink_containers_add_button
import com.mgdevlab.opennutrilens.resources.drink_containers_add_title
import com.mgdevlab.opennutrilens.resources.drink_containers_amount_label
import com.mgdevlab.opennutrilens.resources.drink_containers_cancel
import com.mgdevlab.opennutrilens.resources.drink_containers_default_badge
import com.mgdevlab.opennutrilens.resources.drink_containers_delete_cd
import com.mgdevlab.opennutrilens.resources.drink_containers_edit_cd
import com.mgdevlab.opennutrilens.resources.drink_containers_edit_title
import com.mgdevlab.opennutrilens.resources.drink_containers_err_invalid
import com.mgdevlab.opennutrilens.resources.drink_containers_err_last
import com.mgdevlab.opennutrilens.resources.drink_containers_err_limit
import com.mgdevlab.opennutrilens.resources.drink_containers_err_save_failed
import com.mgdevlab.opennutrilens.resources.drink_containers_msg_deleted
import com.mgdevlab.opennutrilens.resources.drink_containers_msg_reset
import com.mgdevlab.opennutrilens.resources.drink_containers_msg_saved
import com.mgdevlab.opennutrilens.resources.drink_containers_name_hint
import com.mgdevlab.opennutrilens.resources.drink_containers_name_label
import com.mgdevlab.opennutrilens.resources.drink_containers_reset_defaults
import com.mgdevlab.opennutrilens.resources.drink_containers_save
import com.mgdevlab.opennutrilens.resources.drink_containers_screen_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DrinkContainersSettingsRouteScreen(
    onBack: () -> Unit,
    viewModel: DrinkContainersSettingsViewModel = koinViewModel(),
    snackbarController: SnackbarController = koinInject(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DrinkContainersSettingsEffect.ShowMessage -> {
                    snackbarController.showSnackbar(effect.message.toSnackbarEvent())
                }
            }
        }
    }

    DrinkContainersSettingsScreen(
        state = state,
        onBack = onBack,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrinkContainersSettingsScreen(
    state: DrinkContainersSettingsState,
    onBack: () -> Unit,
    onIntent: (DrinkContainersSettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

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
                        text = stringResource(Res.string.drink_containers_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    TextButton(onClick = { onIntent(DrinkContainersSettingsIntent.ResetToDefaults) }) {
                        Text(
                            text = stringResource(Res.string.drink_containers_reset_defaults),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                },
            )
        },
        bottomBar = {
            NutriBottomActionBar {
                NutriPrimaryButton(
                    text = stringResource(Res.string.drink_containers_add_button),
                    onClick = { onIntent(DrinkContainersSettingsIntent.OpenAddDialog) },
                    leadingIcon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            NutriSectionCard(contentPadding = PaddingValues(0.dp)) {
                state.containers.forEachIndexed { index, container ->
                    val isSelected = container.id == state.selectedContainerId
                    val displayName = container.resolveLocalizedName()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                role = Role.RadioButton,
                                onClick = { onIntent(DrinkContainersSettingsIntent.SelectDefault(container.id)) },
                            )
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (isSelected) {
                                    Text(
                                        text = stringResource(Res.string.drink_containers_default_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                            Text(
                                text = "${container.amountMl} ml",
                                style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        IconButton(
                            onClick = { onIntent(DrinkContainersSettingsIntent.OpenEditDialog(container)) },
                            modifier = Modifier.size(spacing.touchTargetMin),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(Res.string.drink_containers_edit_cd, displayName),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        IconButton(
                            onClick = { onIntent(DrinkContainersSettingsIntent.DeleteContainer(container.id)) },
                            enabled = state.canDelete,
                            modifier = Modifier.size(spacing.touchTargetMin),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(Res.string.drink_containers_delete_cd, displayName),
                                tint = if (state.canDelete) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                },
                            )
                        }
                    }
                    if (index < state.containers.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = spacing.lg),
                        )
                    }
                }
            }
        }
    }

    val draft = state.editorDraft
    if (draft != null) {
        AlertDialog(
            onDismissRequest = { onIntent(DrinkContainersSettingsIntent.DismissDialog) },
            title = {
                Text(
                    text = stringResource(
                        if (draft.editingContainer != null) {
                            Res.string.drink_containers_edit_title
                        } else {
                            Res.string.drink_containers_add_title
                        },
                    ),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    OutlinedTextField(
                        value = draft.nameInput,
                        onValueChange = { onIntent(DrinkContainersSettingsIntent.UpdateName(it)) },
                        label = { Text(text = stringResource(Res.string.drink_containers_name_label)) },
                        placeholder = {
                            Text(
                                text = draft.editingContainer?.resolveLocalizedName()
                                    ?: stringResource(Res.string.drink_containers_name_hint),
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    NutriNumberField(
                        value = draft.amountInput,
                        onValueChange = { onIntent(DrinkContainersSettingsIntent.UpdateAmount(it)) },
                        label = stringResource(Res.string.drink_containers_amount_label),
                        unitSuffix = "ml",
                        keyboardType = KeyboardType.Number,
                        errorMessage = draft.validationError?.let { stringResource(it.toStringRes()) },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onIntent(DrinkContainersSettingsIntent.SaveDraft) },
                    enabled = !draft.isSaving,
                ) {
                    Text(text = stringResource(Res.string.drink_containers_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(DrinkContainersSettingsIntent.DismissDialog) }) {
                    Text(text = stringResource(Res.string.drink_containers_cancel))
                }
            },
        )
    }
}

private fun DrinkContainerMessage.toStringRes() = when (this) {
    DrinkContainerMessage.SAVED -> Res.string.drink_containers_msg_saved
    DrinkContainerMessage.DELETED -> Res.string.drink_containers_msg_deleted
    DrinkContainerMessage.RESET -> Res.string.drink_containers_msg_reset
    DrinkContainerMessage.ERROR_INVALID_INPUT -> Res.string.drink_containers_err_invalid
    DrinkContainerMessage.ERROR_LAST_CONTAINER -> Res.string.drink_containers_err_last
    DrinkContainerMessage.ERROR_LIMIT_REACHED -> Res.string.drink_containers_err_limit
    DrinkContainerMessage.ERROR_SAVE_FAILED -> Res.string.drink_containers_err_save_failed
}

private fun DrinkContainerMessage.toSnackbarEvent(): SnackbarEvent = SnackbarEvent(
    message = UiText.StringRes(toStringRes()),
    kind = when (this) {
        DrinkContainerMessage.SAVED,
        DrinkContainerMessage.RESET,
        -> SnackbarKind.SUCCESS
        DrinkContainerMessage.DELETED -> SnackbarKind.INFO
        else -> SnackbarKind.ERROR
    },
)
