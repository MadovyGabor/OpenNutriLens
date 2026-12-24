package com.mgdevlab.opennutrilens.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.logger_composer_manual_dialog_add
import com.mgdevlab.opennutrilens.resources.logger_detail_amount_label
import com.mgdevlab.opennutrilens.resources.logger_manual_custom_portions_hint
import com.mgdevlab.opennutrilens.resources.logger_manual_error_custom_portions
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_add_custom
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_dialog_title
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_name_placeholder
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_preset_large
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_preset_package
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_preset_piece
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_preset_small
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_remove_cd
import com.mgdevlab.opennutrilens.resources.logger_templates_delete_cancel
import com.mgdevlab.opennutrilens.resources.nutri_portion_ai_badge
import org.jetbrains.compose.resources.stringResource

/** Quick-add preset kinds rendered inside [NutriCustomPortionsCard]. */
enum class NutriPortionPresetKind {
    PIECE,
    SMALL,
    LARGE,
    PACKAGE,
}

/** Lightweight immutable row model for [NutriCustomPortionsCard]. */
@Immutable
data class NutriEditablePortionRow(
    val id: String,
    val label: String,
    val amountInput: String,
    val isAiSuggested: Boolean = false,
)

/**
 * Shared custom portions card with horizontal quick-preset chips, `+ Custom` Sage chip,
 * inline-editable tabular weight pills, optional subtle Sage `AI` badge, and `48.dp` delete buttons.
 */
@Composable
fun NutriCustomPortionsCard(
    portions: List<NutriEditablePortionRow>,
    unitSuffix: String,
    onAddPreset: (label: String, kind: NutriPortionPresetKind) -> Unit,
    onOpenAddDialog: () -> Unit,
    onAmountChange: (id: String, input: String) -> Unit,
    onRemove: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    hintText: String? = null,
    errorText: String? = null,
) {
    val spacing = OpenNutriLensTheme.spacing
    val resolvedHint = hintText ?: stringResource(Res.string.logger_manual_custom_portions_hint)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        NutriSectionCard(
            shape = MaterialTheme.shapes.medium,
            contentPadding = PaddingValues(
                horizontal = spacing.lg,
                vertical = spacing.md,
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = resolvedHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val pieceLabel = stringResource(Res.string.logger_manual_portion_preset_piece)
                val smallLabel = stringResource(Res.string.logger_manual_portion_preset_small)
                val largeLabel = stringResource(Res.string.logger_manual_portion_preset_large)
                val packageLabel = stringResource(Res.string.logger_manual_portion_preset_package)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        pieceLabel to NutriPortionPresetKind.PIECE,
                        smallLabel to NutriPortionPresetKind.SMALL,
                        largeLabel to NutriPortionPresetKind.LARGE,
                        packageLabel to NutriPortionPresetKind.PACKAGE,
                    ).forEach { (chipLabel, kind) ->
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = spacing.touchTargetMin)
                                .clickable { onAddPreset(chipLabel, kind) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                ),
                                modifier = Modifier.height(36.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = spacing.md),
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = spacing.touchTargetMin)
                            .clickable(onClick = onOpenAddDialog),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.height(36.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = spacing.md),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(Res.string.logger_manual_portion_add_custom),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                if (portions.isNotEmpty()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    portions.forEachIndexed { index, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                Text(
                                    text = row.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (row.isAiSuggested) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = stringResource(Res.string.nutri_portion_ai_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            NutriInlineNumberPill(
                                value = row.amountInput,
                                onValueChange = { value -> onAmountChange(row.id, value) },
                                unitSuffix = unitSuffix,
                                modifier = Modifier.width(96.dp),
                            )
                            IconButton(
                                onClick = { onRemove(row.id) },
                                modifier = Modifier.size(spacing.touchTargetMin),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(
                                        Res.string.logger_manual_portion_remove_cd,
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (index < portions.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            )
                        }
                    }
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = spacing.xs),
            )
        }
    }
}

/**
 * Shared tonal modal dialog for adding a named custom portion with tabular gram/ml input.
 */
@Composable
fun NutriAddCustomPortionDialog(
    label: String,
    amountInput: String,
    unitSuffix: String,
    isLabelError: Boolean,
    isWeightError: Boolean,
    onLabelChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(text = stringResource(Res.string.logger_manual_portion_dialog_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                NutriTonalTextField(
                    value = label,
                    onValueChange = onLabelChange,
                    placeholder = stringResource(Res.string.logger_manual_portion_name_placeholder),
                    isError = isLabelError,
                    errorText = stringResource(Res.string.logger_manual_error_custom_portions),
                    imeAction = ImeAction.Next,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.logger_detail_amount_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NutriInlineNumberPill(
                        value = amountInput,
                        onValueChange = onAmountChange,
                        unitSuffix = unitSuffix,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.width(120.dp),
                    )
                }
                if (isWeightError && !isLabelError) {
                    Text(
                        text = stringResource(Res.string.logger_manual_error_custom_portions),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(Res.string.logger_composer_manual_dialog_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.logger_templates_delete_cancel))
            }
        },
    )
}
