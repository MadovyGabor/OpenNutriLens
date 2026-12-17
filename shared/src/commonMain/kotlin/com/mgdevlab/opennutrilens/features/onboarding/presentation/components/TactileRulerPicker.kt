package com.mgdevlab.opennutrilens.features.onboarding.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.onboarding_picker_decrease
import com.mgdevlab.opennutrilens.resources.onboarding_picker_increase
import com.mgdevlab.opennutrilens.resources.onboarding_picker_tap_to_type
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource

private const val RULER_PRE_JUMP_THRESHOLD = 30
private const val RULER_PRE_JUMP_OFFSET = 15

private data class RulerScrollSnapshot(
    val centerIndex: Int,
    val isScrolling: Boolean,
    val isDragged: Boolean,
    val programmaticTarget: Int?,
)

/**
 * 3-in-1 hybrid numeric input pairing a horizontal snap-scrolling tick ruler with a tappable
 * direct-input readout box and 48dp `-` / `+` precision stepper buttons.
 */
@Composable
fun TactileRulerPicker(
    value: Double,
    onValueChange: (Double) -> Unit,
    minValue: Double,
    maxValue: Double,
    step: Double,
    unitLabel: String,
    allowDecimals: Boolean,
    majorLabelInterval: Double,
    mediumTickInterval: Double,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    val totalSteps = remember(minValue, maxValue, step) {
        ((maxValue - minValue) / step).roundToInt().coerceAtLeast(0)
    }

    fun normalizeValue(raw: Double): Double {
        val clamped = raw.coerceIn(minValue, maxValue)
        return if (allowDecimals) {
            (clamped * 10.0).roundToInt() / 10.0
        } else {
            clamped.roundToInt().toDouble()
        }
    }

    fun valueAtIndex(index: Int): Double {
        val clampedIndex = index.coerceIn(0, totalSteps)
        return normalizeValue(minValue + clampedIndex * step)
    }

    fun indexForValue(target: Double): Int =
        ((target.coerceIn(minValue, maxValue) - minValue) / step)
            .roundToInt()
            .coerceIn(0, totalSteps)

    val formattedValue = formatPickerValue(value, allowDecimals)

    var isEditing by remember { mutableStateOf(false) }
    var hasGainedFocus by remember { mutableStateOf(false) }
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = formattedValue,
                selection = TextRange(formattedValue.length),
            ),
        )
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(formattedValue, isEditing) {
        if (!isEditing) {
            textFieldValue = TextFieldValue(
                text = formattedValue,
                selection = TextRange(formattedValue.length),
            )
        }
    }

    fun parseDraftOrCurrent(): Double {
        val normalizedInput = textFieldValue.text.trim().replace(',', '.')
        val parsed = normalizedInput.toDoubleOrNull()?.takeIf { it.isFinite() }
        return if (parsed != null) normalizeValue(parsed) else value
    }

    fun commitDirectInput() {
        val committed = parseDraftOrCurrent()
        if (committed != value) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onValueChange(committed)
        }
        isEditing = false
        hasGainedFocus = false
    }

    val currentIsEditing by rememberUpdatedState(isEditing)
    val currentCommitDirectInput by rememberUpdatedState(::commitDirectInput)
    DisposableEffect(Unit) {
        onDispose {
            if (currentIsEditing) {
                currentCommitDirectInput()
            }
        }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) {
            hasGainedFocus = false
            textFieldValue = TextFieldValue(
                text = formattedValue,
                selection = TextRange(0, formattedValue.length),
            )
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterHorizontally),
        ) {
            val stepperBase = if (isEditing) parseDraftOrCurrent() else value
            val canDecrease = stepperBase > minValue + (step * 0.25)
            val canIncrease = stepperBase < maxValue - (step * 0.25)

            FilledTonalIconButton(
                onClick = {
                    val base = if (isEditing) parseDraftOrCurrent() else value
                    if (isEditing) {
                        isEditing = false
                        hasGainedFocus = false
                        focusManager.clearFocus()
                    }
                    val next = normalizeValue(base - step)
                    if (next != value) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange(next)
                    }
                },
                enabled = canDecrease,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(Res.string.onboarding_picker_decrease),
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isEditing) 2.dp else 1.dp,
                    color = if (isEditing) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !isEditing) { isEditing = true },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
                    ) {
                        val numberStyle = MaterialTheme.typography.headlineMedium
                            .copy(
                                fontSize = 40.sp,
                                lineHeight = 46.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            .withTabularFigures()

                        if (isEditing) {
                            BasicTextField(
                                value = textFieldValue,
                                onValueChange = { updated ->
                                    val filtered = filterNumericInput(updated.text, allowDecimals)
                                    textFieldValue = updated.copy(
                                        text = filtered,
                                        selection = TextRange(
                                            start = updated.selection.start.coerceIn(0, filtered.length),
                                            end = updated.selection.end.coerceIn(0, filtered.length),
                                        ),
                                    )
                                    val parsed = filtered
                                        .trim()
                                        .replace(',', '.')
                                        .toDoubleOrNull()
                                        ?.takeIf { it.isFinite() }
                                    if (parsed != null && parsed in minValue..maxValue) {
                                        val liveValue = normalizeValue(parsed)
                                        if (liveValue != value) {
                                            onValueChange(liveValue)
                                        }
                                    }
                                },
                                singleLine = true,
                                textStyle = numberStyle,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (allowDecimals) {
                                        KeyboardType.Decimal
                                    } else {
                                        KeyboardType.Number
                                    },
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        commitDirectInput()
                                        focusManager.clearFocus()
                                    },
                                ),
                                modifier = Modifier
                                    .width(128.dp)
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            hasGainedFocus = true
                                        } else if (hasGainedFocus && isEditing) {
                                            commitDirectInput()
                                        }
                                    },
                            )
                        } else {
                            Text(
                                text = formattedValue,
                                style = numberStyle,
                            )
                        }

                        Text(
                            text = unitLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = spacing.xs),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(Res.string.onboarding_picker_tap_to_type),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            FilledTonalIconButton(
                onClick = {
                    val base = if (isEditing) parseDraftOrCurrent() else value
                    if (isEditing) {
                        isEditing = false
                        hasGainedFocus = false
                        focusManager.clearFocus()
                    }
                    val next = normalizeValue(base + step)
                    if (next != value) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange(next)
                    }
                },
                enabled = canIncrease,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(Res.string.onboarding_picker_increase),
                )
            }
        }

        val initialIndex = remember { indexForValue(value) }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
        val snapFlingBehavior = rememberSnapFlingBehavior(
            lazyListState = listState,
            snapPosition = SnapPosition.Center,
        )
        val isDragged by listState.interactionSource.collectIsDraggedAsState()
        var activeProgrammaticTarget by remember { mutableStateOf<Int?>(null) }
        val currentValue by rememberUpdatedState(value)
        val currentOnValueChange by rememberUpdatedState(onValueChange)

        val centerIndex by remember {
            derivedStateOf {
                val layoutInfo = listState.layoutInfo
                val visibleItems = layoutInfo.visibleItemsInfo
                if (visibleItems.isEmpty()) {
                    initialIndex
                } else {
                    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                    visibleItems.minByOrNull { item ->
                        abs((item.offset + item.size / 2) - viewportCenter)
                    }?.index ?: initialIndex
                }
            }
        }

        LaunchedEffect(isDragged) {
            if (isDragged) {
                activeProgrammaticTarget = null
                if (isEditing) {
                    commitDirectInput()
                    focusManager.clearFocus()
                }
            }
        }

        LaunchedEffect(listState) {
            snapshotFlow {
                RulerScrollSnapshot(
                    centerIndex = centerIndex,
                    isScrolling = listState.isScrollInProgress,
                    isDragged = isDragged,
                    programmaticTarget = activeProgrammaticTarget,
                )
            }
                .distinctUntilChanged()
                .collect { snap ->
                    if (snap.programmaticTarget == null && (snap.isScrolling || snap.isDragged)) {
                        val updatedValue = valueAtIndex(snap.centerIndex)
                        if (updatedValue != currentValue) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnValueChange(updatedValue)
                        }
                    }
                }
        }

        val targetIndex = indexForValue(value)
        LaunchedEffect(targetIndex) {
            if (!isDragged && (!listState.isScrollInProgress || activeProgrammaticTarget != null)) {
                val needsMove = targetIndex != centerIndex ||
                    listState.firstVisibleItemIndex != targetIndex ||
                    listState.firstVisibleItemScrollOffset != 0
                if (needsMove) {
                    activeProgrammaticTarget = targetIndex
                    try {
                        if (abs(targetIndex - centerIndex) > RULER_PRE_JUMP_THRESHOLD) {
                            val preJump = if (targetIndex > centerIndex) {
                                targetIndex - RULER_PRE_JUMP_OFFSET
                            } else {
                                targetIndex + RULER_PRE_JUMP_OFFSET
                            }.coerceIn(0, totalSteps)
                            listState.scrollToItem(index = preJump, scrollOffset = 0)
                        }
                        listState.animateScrollToItem(index = targetIndex, scrollOffset = 0)
                        listState.scrollToItem(index = targetIndex, scrollOffset = 0)
                    } finally {
                        if (activeProgrammaticTarget == targetIndex) {
                            activeProgrammaticTarget = null
                        }
                    }
                }
            }
        }

        val majorTenths = remember(majorLabelInterval) {
            (majorLabelInterval * 10.0).roundToInt().coerceAtLeast(1)
        }
        val mediumTenths = remember(mediumTickInterval) {
            (mediumTickInterval * 10.0).roundToInt().coerceAtLeast(1)
        }
        val tickSlotWidth = 14.dp
        val rulerSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

        Surface(
            shape = MaterialTheme.shapes.large,
            color = rulerSurfaceColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val halfWidth = ((maxWidth - tickSlotWidth) / 2).coerceAtLeast(0.dp)

                LazyRow(
                    state = listState,
                    flingBehavior = snapFlingBehavior,
                    contentPadding = PaddingValues(horizontal = halfWidth),
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Top,
                ) {
                    items(count = totalSteps + 1) { index ->
                        val tickValue = valueAtIndex(index)
                        val tickTenths = (tickValue * 10.0).roundToInt()
                        val isMajor = tickTenths % majorTenths == 0
                        val isMedium = !isMajor && tickTenths % mediumTenths == 0
                        val isSelected = index == centerIndex

                        val tickHeight = when {
                            isMajor -> 42.dp
                            isMedium -> 28.dp
                            else -> 18.dp
                        }
                        val tickWidth = when {
                            isMajor -> 2.5.dp
                            isMedium -> 1.75.dp
                            else -> 1.25.dp
                        }
                        val tickColor = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isMajor -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Column(
                            modifier = Modifier
                                .width(tickSlotWidth)
                                .fillMaxHeight()
                                .padding(top = spacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(tickWidth)
                                    .height(tickHeight)
                                    .background(tickColor, CircleShape),
                            )

                            if (isMajor) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = spacing.sm)
                                        .wrapContentWidth(unbounded = true),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = formatTickLabel(tickTenths),
                                        style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle left & right edge fade matching the recessed ruler container.
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(spacing.xxl)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(rulerSurfaceColor, Color.Transparent),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(spacing.xxl)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, rulerSurfaceColor),
                            ),
                        ),
                )

                // Centered Terracotta needle indicator.
                Column(
                    modifier = Modifier.align(Alignment.TopCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = spacing.xs)
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(54.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                    )
                }
            }
        }
    }
}

private fun formatPickerValue(value: Double, allowDecimals: Boolean): String {
    if (!allowDecimals) {
        return value.roundToInt().toString()
    }
    val tenths = (value * 10.0).roundToInt()
    val whole = tenths / 10
    val frac = abs(tenths % 10)
    return "$whole.$frac"
}

private fun formatTickLabel(tickTenths: Int): String = if (tickTenths % 10 == 0) {
    (tickTenths / 10).toString()
} else {
    val whole = tickTenths / 10
    val frac = abs(tickTenths % 10)
    "$whole.$frac"
}

private fun filterNumericInput(raw: String, allowDecimals: Boolean): String {
    var hasSeparator = false
    val filtered = buildString {
        for (ch in raw) {
            when {
                ch.isDigit() -> append(ch)
                allowDecimals && (ch == '.' || ch == ',') && !hasSeparator -> {
                    append(ch)
                    hasSeparator = true
                }
            }
        }
    }
    return filtered.take(6)
}
