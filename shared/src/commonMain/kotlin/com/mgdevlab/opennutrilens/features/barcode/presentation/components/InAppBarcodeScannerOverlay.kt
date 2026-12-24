package com.mgdevlab.opennutrilens.features.barcode.presentation.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.resources.barcode_manual_sheet_hint
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
import com.mgdevlab.opennutrilens.core.platform.InAppBarcodeScannerController
import com.mgdevlab.opennutrilens.core.platform.InAppBarcodeScannerView
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_flash_cd
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.barcode_lookup_cta
import com.mgdevlab.opennutrilens.resources.barcode_manual_code_placeholder
import com.mgdevlab.opennutrilens.resources.barcode_manual_sheet_title
import com.mgdevlab.opennutrilens.resources.barcode_scanner_hint
import com.mgdevlab.opennutrilens.resources.barcode_scanner_manual_shortcut
import com.mgdevlab.opennutrilens.resources.barcode_title
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen in-app barcode scanner with dark scrim cutout, framing brackets, animated scan beam,
 * torch toggle, non-overlapping hint pill, and manual barcode entry bottom sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppBarcodeScannerOverlay(
    manualBarcodeInput: String,
    onManualInputChange: (String) -> Unit,
    onSubmitManual: () -> Unit,
    onBarcodeDetected: (String) -> Unit,
    onScannerError: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val overlayColors = OpenNutriLensTheme.overlayColors
    val motion = OpenNutriLensTheme.motion
    var controller by remember { mutableStateOf<InAppBarcodeScannerController?>(null) }
    var showManualSheet by remember { mutableStateOf(false) }

    val isReady = controller?.isReady == true
    val hasFlash = controller?.hasFlash == true
    val isFlashOn = controller?.isFlashOn == true

    val scanBeamColor = MaterialTheme.colorScheme.primary
    val beamProgress = if (motion.reducedMotion) {
        0.5f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "barcode_scan_beam")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.12f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(
                animation = motion.ambientTween(linear = true),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "barcode_scan_beam_progress",
        )
        animated
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cutoutWidth = (maxWidth * 0.82f).coerceIn(220.dp, 360.dp)
        val cutoutHeight = 180.dp

        InAppBarcodeScannerView(
            onBarcodeDetected = onBarcodeDetected,
            onScannerError = onScannerError,
            onManualEntryClick = { showManualSheet = true },
            onControllerChanged = { controller = it },
            isScanningEnabled = !showManualSheet,
            modifier = Modifier.fillMaxSize(),
        )

        if (isReady) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frameWidth = cutoutWidth.toPx()
                val frameHeight = cutoutHeight.toPx()
                val left = (size.width - frameWidth) / 2f
                val top = (size.height - frameHeight) / 2f - 20.dp.toPx()
                val cornerRadiusPx = 20.dp.toPx()

                val cutoutPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(left, top, left + frameWidth, top + frameHeight),
                            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                        ),
                    )
                }

                // Dark translucent scrim outside the rounded-rect scan cutout
                clipPath(cutoutPath, clipOp = ClipOp.Difference) {
                    drawRect(color = overlayColors.scrim.copy(alpha = 0.52f))
                }

                // Crisp corner brackets
                val bracketLen = 32.dp.toPx()
                val strokeWidth = 3.5.dp.toPx()
                val right = left + frameWidth
                val bottom = top + frameHeight
                val bracketPath = Path().apply {
                    // Top-left
                    moveTo(left, top + bracketLen)
                    lineTo(left, top + cornerRadiusPx)
                    quadraticTo(left, top, left + cornerRadiusPx, top)
                    lineTo(left + bracketLen, top)

                    // Top-right
                    moveTo(right - bracketLen, top)
                    lineTo(right - cornerRadiusPx, top)
                    quadraticTo(right, top, right, top + cornerRadiusPx)
                    lineTo(right, top + bracketLen)

                    // Bottom-right
                    moveTo(right, bottom - bracketLen)
                    lineTo(right, bottom - cornerRadiusPx)
                    quadraticTo(right, bottom, right - cornerRadiusPx, bottom)
                    lineTo(right - bracketLen, bottom)

                    // Bottom-left
                    moveTo(left + bracketLen, bottom)
                    lineTo(left + cornerRadiusPx, bottom)
                    quadraticTo(left, bottom, left, bottom - cornerRadiusPx)
                    lineTo(left, bottom - bracketLen)
                }
                drawPath(
                    path = bracketPath,
                    color = overlayColors.onScrim.copy(alpha = 0.92f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Subtle animated horizontal scan beam inside cutout
                val beamY = top + frameHeight * beamProgress
                val beamInset = 18.dp.toPx()
                drawLine(
                    color = scanBeamColor.copy(alpha = 0.85f),
                    start = Offset(left + beamInset, beamY),
                    end = Offset(right - beamInset, beamY),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Hint pill positioned cleanly above the scan cutout with zero bracket overlap
            Surface(
                shape = CircleShape,
                color = overlayColors.scrim.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = cutoutHeight + 108.dp, start = spacing.lg, end = spacing.lg),
            ) {
                Text(
                    text = stringResource(Res.string.barcode_scanner_hint),
                    style = MaterialTheme.typography.labelLarge,
                    color = overlayColors.onScrim,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm),
                )
            }
        }

        // Edge-to-edge top bar with circular translucent Back + Title + Torch toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = spacing.md, vertical = spacing.sm)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = overlayColors.scrim.copy(alpha = 0.45f),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(spacing.touchTargetMin),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(Res.string.back_label),
                        tint = overlayColors.onScrim,
                    )
                }
            }

            Text(
                text = stringResource(Res.string.barcode_title),
                style = MaterialTheme.typography.titleMedium,
                color = if (isReady) overlayColors.onScrim else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = spacing.sm),
            )

            if (hasFlash && isReady) {
                Surface(
                    shape = CircleShape,
                    color = if (isFlashOn) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        overlayColors.scrim.copy(alpha = 0.45f)
                    },
                ) {
                    IconButton(
                        onClick = { controller?.toggleFlash() },
                        modifier = Modifier.size(spacing.touchTargetMin),
                    ) {
                        Icon(
                            imageVector = if (isFlashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(Res.string.ai_logger_flash_cd),
                            tint = overlayColors.onScrim,
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.size(spacing.touchTargetMin))
            }
        }

        // Bottom thumb-zone manual entry shortcut
        if (isReady) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.lg, vertical = spacing.xl)
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.Center,
            ) {
                FilledTonalButton(
                    onClick = { showManualSheet = true },
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.size(width = 248.dp, height = spacing.buttonHeight),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = spacing.sm)
                            .size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.barcode_scanner_manual_shortcut),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showManualSheet) {
        ModalBottomSheet(
            onDismissRequest = { showManualSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = spacing.lg)
                    .padding(bottom = spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.barcode_manual_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(Res.string.barcode_manual_sheet_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                val digitCount = manualBarcodeInput.count { it.isDigit() }
                OutlinedTextField(
                    value = manualBarcodeInput,
                    onValueChange = onManualInputChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.barcode_manual_code_placeholder),
                            style = MaterialTheme.typography.titleMedium.withTabularFigures(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    },
                    textStyle = MaterialTheme.typography.titleLarge.withTabularFigures().copy(
                        textAlign = TextAlign.Center,
                    ),
                    trailingIcon = if (manualBarcodeInput.isNotEmpty()) {
                        {
                            IconButton(onClick = { onManualInputChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        null
                    },
                    supportingText = if (digitCount > 0) {
                        {
                            Text(
                                text = "$digitCount",
                                style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Search,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                NutriPrimaryButton(
                    text = stringResource(Res.string.barcode_lookup_cta),
                    onClick = {
                        showManualSheet = false
                        onSubmitManual()
                    },
                    enabled = manualBarcodeInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
