package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSearchField
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.TemplatesScreenState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotDropdown
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.dashboard_meal_grams
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import com.mgdevlab.opennutrilens.resources.dashboard_meal_macros_compact
import com.mgdevlab.opennutrilens.resources.logger_composer_create_cta
import com.mgdevlab.opennutrilens.resources.logger_search_clear_cd
import com.mgdevlab.opennutrilens.resources.logger_templates_delete_cancel
import com.mgdevlab.opennutrilens.resources.logger_templates_delete_cd
import com.mgdevlab.opennutrilens.resources.logger_templates_delete_confirm
import com.mgdevlab.opennutrilens.resources.logger_templates_delete_message
import com.mgdevlab.opennutrilens.resources.logger_templates_delete_title
import com.mgdevlab.opennutrilens.resources.logger_templates_empty_subtitle
import com.mgdevlab.opennutrilens.resources.logger_templates_empty_title
import com.mgdevlab.opennutrilens.resources.logger_templates_ingredient_count
import com.mgdevlab.opennutrilens.resources.logger_templates_my_badge
import com.mgdevlab.opennutrilens.resources.logger_templates_search_placeholder
import com.mgdevlab.opennutrilens.resources.logger_templates_title
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen 100% offline My Templates screen searching ONLY user-created [SavedTemplate]s,
 * sharing the same [NutriSearchField], row rhythm, TopAppBar dropdown, and flat bottom bar
 * as the rest of the manual logging flow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
    selectedSlot: MealSlot,
    templatesState: TemplatesScreenState,
    onIntent: (MealLoggerIntent) -> Unit,
    onSelectTemplateForDetail: (SavedTemplate) -> Unit = {},
    onCreateTemplate: () -> Unit,
    onBack: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.logger_templates_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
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
                actions = {
                    MealSlotDropdown(
                        selectedSlot = selectedSlot,
                        onSelectSlot = { onIntent(MealLoggerIntent.SelectSlot(it)) },
                        modifier = Modifier.padding(end = spacing.sm),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            NutriBottomActionBar {
                NutriPrimaryButton(
                    text = stringResource(Res.string.logger_composer_create_cta),
                    onClick = onCreateTemplate,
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
                .imePadding(),
        ) {
            NutriSearchField(
                query = templatesState.query,
                placeholder = stringResource(Res.string.logger_templates_search_placeholder),
                clearContentDescription = stringResource(Res.string.logger_search_clear_cd),
                onQueryChange = { onIntent(MealLoggerIntent.UpdateTemplateQuery(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
            )

            if (templatesState.templates.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(Res.string.logger_templates_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(Res.string.logger_templates_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = spacing.xl),
                ) {
                    itemsIndexed(
                        items = templatesState.templates,
                        key = { _, item -> item.uuid },
                    ) { index, template ->
                        TemplateRow(
                            template = template,
                            onLogClick = {
                                if (template.portions.isNotEmpty()) {
                                    onSelectTemplateForDetail(template)
                                } else {
                                    onIntent(MealLoggerIntent.LogTemplate(template))
                                }
                            },
                            onDeleteClick = { onIntent(MealLoggerIntent.RequestDeleteTemplate(template)) },
                        )
                        if (index < templatesState.templates.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(start = 72.dp, end = spacing.lg),
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = templatesState.pendingDeleteTemplate
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { onIntent(MealLoggerIntent.CancelDeleteTemplate) },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text(text = stringResource(Res.string.logger_templates_delete_title)) },
            text = {
                Text(text = stringResource(Res.string.logger_templates_delete_message, pendingDelete.name))
            },
            confirmButton = {
                TextButton(onClick = { onIntent(MealLoggerIntent.ConfirmDeleteTemplate) }) {
                    Text(
                        text = stringResource(Res.string.logger_templates_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(MealLoggerIntent.CancelDeleteTemplate) }) {
                    Text(text = stringResource(Res.string.logger_templates_delete_cancel))
                }
            },
        )
    }
}

@Composable
private fun TemplateRow(
    template: SavedTemplate,
    onLogClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroSummary = stringResource(
        Res.string.dashboard_meal_macros_compact,
        template.totalProteinG.roundToInt(),
        template.totalCarbsG.roundToInt(),
        template.totalFatG.roundToInt(),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .clickable(onClick = onLogClick)
            .padding(start = spacing.lg, top = spacing.sm, bottom = spacing.sm, end = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = template.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(Res.string.logger_templates_my_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = spacing.xs, vertical = 2.dp),
                    )
                }
                if (template.items.size > 1) {
                    Text(
                        text = stringResource(
                            Res.string.logger_templates_ingredient_count,
                            template.items.size,
                        ),
                        style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            Text(
                text = macroSummary,
                style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(Res.string.dashboard_meal_kcal, template.totalCaloriesKcal.roundToInt()),
                style = MaterialTheme.typography.titleMedium.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (template.totalGrams > 0.0) {
                Text(
                    text = stringResource(Res.string.dashboard_meal_grams, template.totalGrams.roundToInt()),
                    style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        IconButton(
            onClick = onDeleteClick,
            modifier = Modifier.size(spacing.touchTargetMin),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(Res.string.logger_templates_delete_cd, template.name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
