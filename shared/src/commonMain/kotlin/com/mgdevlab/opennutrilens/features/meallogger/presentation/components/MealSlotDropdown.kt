package com.mgdevlab.opennutrilens.features.meallogger.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.mealSlotIcon
import com.mgdevlab.opennutrilens.features.dashboard.presentation.components.mealSlotTitle
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.logger_meal_slot_selector_cd
import org.jetbrains.compose.resources.stringResource

/**
 * Sleek compact `TopAppBar` dropdown selector for [MealSlot] preserving a `48.dp` touch target
 * around a slim `36.dp` tonal pill.
 */
@Composable
fun MealSlotDropdown(
    selectedSlot: MealSlot,
    onSelectSlot: (MealSlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    var expanded by remember { mutableStateOf(false) }
    val selectorCd = stringResource(Res.string.logger_meal_slot_selector_cd)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = spacing.touchTargetMin)
            .clickable(onClick = { expanded = true })
            .semantics { contentDescription = selectorCd },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            ),
            modifier = Modifier.defaultMinSize(minHeight = 36.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Icon(
                    imageVector = mealSlotIcon(selectedSlot),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = mealSlotTitle(selectedSlot),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.medium,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            ObserveDashboardUseCase.FIXED_SLOT_ORDER.forEach { slot ->
                val isSelected = slot == selectedSlot
                DropdownMenuItem(
                    modifier = Modifier.background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                        } else {
                            Color.Transparent
                        },
                    ),
                    text = {
                        Text(
                            text = mealSlotTitle(slot),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = mealSlotIcon(slot),
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelectSlot(slot)
                    },
                )
            }
        }
    }
}
