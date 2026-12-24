package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.MacroValueStyle
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.dashboard.domain.HydrationSummary
import com.mgdevlab.opennutrilens.features.hydration.domain.DefaultDrinkContainerPreset
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_add_ml
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_external_included
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_external_included_generic
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_goal_reached
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_minus_ml
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_progress
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_title
import com.mgdevlab.opennutrilens.resources.drink_container_bottle
import com.mgdevlab.opennutrilens.resources.drink_container_glass
import com.mgdevlab.opennutrilens.resources.drink_container_large_bottle
import com.mgdevlab.opennutrilens.resources.drink_container_sip
import org.jetbrains.compose.resources.stringResource

/** Resolves a localized EN/HU/SK display label for built-in presets or returns the custom name. */
@Composable
fun DrinkContainer.resolveLocalizedName(): String {
    val preset = presetKey
    return if (usesLocalizedDefaultName && preset != null) {
        when (preset) {
            DefaultDrinkContainerPreset.SIP -> stringResource(Res.string.drink_container_sip)
            DefaultDrinkContainerPreset.GLASS -> stringResource(Res.string.drink_container_glass)
            DefaultDrinkContainerPreset.BOTTLE -> stringResource(Res.string.drink_container_bottle)
            DefaultDrinkContainerPreset.LARGE_BOTTLE -> stringResource(Res.string.drink_container_large_bottle)
        }
    } else {
        name
    }
}

/**
 * Sage-accented daily hydration card positioned below meal sections with animated progress bar,
 * selectable custom drink container quick-chips, and active-container `-` / `+` buttons.
 */
@Composable
fun HydrationCard(
    hydration: HydrationSummary,
    waterLogs: List<WaterLog> = emptyList(),
    containers: List<DrinkContainer> = DrinkContainer.DEFAULT_DRINK_CONTAINERS,
    selectedContainer: DrinkContainer = DrinkContainer.resolveSelected(containers, DefaultDrinkContainerPreset.GLASS.id),
    onSelectContainer: (String) -> Unit = {},
    onAddWater: (Int) -> Unit,
    onSubtractWater: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors
    val motion = OpenNutriLensTheme.motion

    val animatedFraction by animateFloatAsState(
        targetValue = hydration.clampedFraction,
        animationSpec = motion.emphasisTween(),
        label = "hydrationProgress",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.section),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(Res.string.dashboard_hydration_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    if (hydration.isGoalReached) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(Res.string.dashboard_hydration_goal_reached),
                            tint = statusColors.successAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(
                        Res.string.dashboard_hydration_progress,
                        hydration.consumedMl,
                        hydration.goalMl,
                    ),
                    style = MacroValueStyle,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }

            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )

            val externalWaterLogs = waterLogs.filter { it.isReadOnly }
            if (externalWaterLogs.isNotEmpty()) {
                val externalWaterMl = externalWaterLogs.sumOf { it.amountMl }
                val sourceLabels = externalWaterLogs
                    .mapNotNull { it.externalSourceApp?.takeIf(String::isNotBlank) }
                    .distinct()
                val attributionText = if (sourceLabels.size == 1) {
                    stringResource(
                        Res.string.dashboard_hydration_external_included,
                        externalWaterMl,
                        sourceLabels.first(),
                    )
                } else {
                    stringResource(
                        Res.string.dashboard_hydration_external_included_generic,
                        externalWaterMl,
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = attributionText,
                            style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                items(
                    items = containers,
                    key = { it.id },
                ) { container ->
                    val isSelected = container.id == selectedContainer.id
                    val displayName = container.resolveLocalizedName()
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectContainer(container.id) },
                        shape = MaterialTheme.shapes.small,
                        label = {
                            Text(
                                text = "$displayName · ${container.amountMl} ml",
                                style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                            selectedBorderColor = MaterialTheme.colorScheme.secondary,
                        ),
                        modifier = Modifier.heightIn(min = spacing.touchTargetMin),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onSubtractWater(selectedContainer.amountMl) },
                    enabled = hydration.canSubtract,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hydration.canSubtract) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs),
                    modifier = Modifier
                        .weight(0.42f)
                        .heightIn(min = spacing.touchTargetMin),
                ) {
                    Text(
                        text = stringResource(
                            Res.string.dashboard_hydration_minus_ml,
                            selectedContainer.amountMl,
                        ),
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                        color = if (hydration.canSubtract) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                    )
                }

                Button(
                    onClick = { onAddWater(selectedContainer.amountMl) },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs),
                    modifier = Modifier
                        .weight(0.58f)
                        .heightIn(min = spacing.touchTargetMin),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(
                            Res.string.dashboard_hydration_add_ml,
                            selectedContainer.amountMl,
                        ).removePrefix("+ "),
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                        modifier = Modifier.padding(start = spacing.xs),
                    )
                }
            }
        }
    }
}
