package com.mgdevlab.opennutrilens.features.barcode.presentation.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriStepHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.platform.PhotoCaptureError
import com.mgdevlab.opennutrilens.core.platform.SquareCameraController
import com.mgdevlab.opennutrilens.core.platform.SquareCameraViewfinder
import com.mgdevlab.opennutrilens.core.platform.rememberPhotoInputLauncher
import com.mgdevlab.opennutrilens.features.barcode.presentation.StepJobStatus
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_flash_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_gallery_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_shutter_cd
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.barcode_bg_front_done
import com.mgdevlab.opennutrilens.resources.barcode_bg_front_running
import com.mgdevlab.opennutrilens.resources.barcode_step1_guide
import com.mgdevlab.opennutrilens.resources.barcode_step1_subtitle
import com.mgdevlab.opennutrilens.resources.barcode_step1_title
import com.mgdevlab.opennutrilens.resources.barcode_step2_guide
import com.mgdevlab.opennutrilens.resources.barcode_step2_skip
import com.mgdevlab.opennutrilens.resources.barcode_step2_subtitle
import com.mgdevlab.opennutrilens.resources.barcode_step2_title
import com.mgdevlab.opennutrilens.resources.barcode_step_counter
import org.jetbrains.compose.resources.stringResource

/**
 * Shared 2-step camera capture UI for Step 1 (front packaging) and Step 2 (nutrition label).
 */
@Composable
fun LabelCaptureStepView(
    step: Int,
    frontJobStatus: StepJobStatus,
    identifiedProductName: String?,
    onPhotoCaptured: (String) -> Unit,
    onPhotoError: (PhotoCaptureError) -> Unit,
    onSkipStep: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    var cameraController by remember { mutableStateOf<SquareCameraController?>(null) }

    val photoLauncher = rememberPhotoInputLauncher(
        onPhotoReady = onPhotoCaptured,
        onError = onPhotoError,
    )

    val title = stringResource(
        if (step == 1) Res.string.barcode_step1_title else Res.string.barcode_step2_title,
    )
    val subtitle = stringResource(
        if (step == 1) Res.string.barcode_step1_subtitle else Res.string.barcode_step2_subtitle,
    )
    val guideText = stringResource(
        if (step == 1) Res.string.barcode_step1_guide else Res.string.barcode_step2_guide,
    )

    val isCapturing = cameraController?.isCapturing == true
    val isCameraReady = cameraController?.isReady == true
    val hasFlash = cameraController?.hasFlash == true
    val isFlashOn = cameraController?.isFlashOn == true

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spacing.lg, vertical = spacing.sm),
    ) {
        val reservedHeight = if (step == 2) 256.dp else 210.dp
        val cameraSize = minOf(
            maxWidth,
            maxHeight - reservedHeight,
            360.dp,
        ).coerceAtLeast(220.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            NutriStepHeader(
                currentStep = step,
                totalSteps = 2,
                stepCounterText = stringResource(Res.string.barcode_step_counter, step, 2),
                title = title,
                subtitle = subtitle,
                onBack = onBack,
                backContentDescription = stringResource(Res.string.back_label),
            )

            Box(
                modifier = Modifier
                    .size(cameraSize)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                SquareCameraViewfinder(
                    onPhotoCaptured = onPhotoCaptured,
                    onError = onPhotoError,
                    onGalleryClick = photoLauncher::launchGallery,
                    onControllerChanged = { cameraController = it },
                    isEnabled = !isCapturing,
                    modifier = Modifier.fillMaxSize(),
                )

                if (isCameraReady) {
                    LabelFramingBrackets(modifier = Modifier.fillMaxSize())

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.56f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = spacing.md),
                    ) {
                        Text(
                            text = guideText,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                        )
                    }
                }
            }

            if (step == 2 && (frontJobStatus == StepJobStatus.RUNNING || frontJobStatus == StepJobStatus.SUCCEEDED)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        if (frontJobStatus == StepJobStatus.RUNNING) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(Res.string.barcode_bg_front_running),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (!identifiedProductName.isNullOrBlank()) {
                                    stringResource(Res.string.barcode_bg_front_done, identifiedProductName)
                                } else {
                                    stringResource(Res.string.barcode_bg_front_done, "✓")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = photoLauncher::launchGallery,
                    enabled = photoLauncher.isGalleryAvailable && !isCapturing,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(Res.string.ai_logger_gallery_cd),
                        modifier = Modifier.size(26.dp),
                    )
                }

                LabelShutterButton(
                    isCapturing = isCapturing,
                    enabled = isCameraReady && !isCapturing,
                    contentDescription = stringResource(Res.string.ai_logger_shutter_cd),
                    onClick = { cameraController?.capture() },
                )

                if (hasFlash && isCameraReady) {
                    FilledTonalIconButton(
                        onClick = { cameraController?.toggleFlash() },
                        enabled = !isCapturing,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isFlashOn) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (isFlashOn) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(
                            imageVector = if (isFlashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(Res.string.ai_logger_flash_cd),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(56.dp))
                }
            }

            if (step == 2 && onSkipStep != null) {
                NutriTextAction(
                    text = stringResource(Res.string.barcode_step2_skip),
                    onClick = onSkipStep,
                )
            }
        }
    }
}

@Composable
private fun LabelFramingBrackets(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val inset = size.minDimension * 0.08f
        val bracketLength = size.minDimension * 0.12f
        val cornerRadius = 16.dp.toPx()
        val left = inset
        val top = inset
        val right = size.width - inset
        val bottom = size.height - inset

        val path = Path().apply {
            moveTo(left, top + bracketLength)
            lineTo(left, top + cornerRadius)
            quadraticTo(left, top, left + cornerRadius, top)
            lineTo(left + bracketLength, top)

            moveTo(right - bracketLength, top)
            lineTo(right - cornerRadius, top)
            quadraticTo(right, top, right, top + cornerRadius)
            lineTo(right, top + bracketLength)

            moveTo(right, bottom - bracketLength)
            lineTo(right, bottom - cornerRadius)
            quadraticTo(right, bottom, right - cornerRadius, bottom)
            lineTo(right - bracketLength, bottom)

            moveTo(left + bracketLength, bottom)
            lineTo(left + cornerRadius, bottom)
            quadraticTo(left, bottom, left, bottom - cornerRadius)
            lineTo(left, bottom - bracketLength)
        }
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.85f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun LabelShutterButton(
    isCapturing: Boolean,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "label_shutter_scale",
    )

    val ringColor = if (enabled || isCapturing) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Box(
        modifier = Modifier
            .size(68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(3.dp, ringColor),
            modifier = Modifier.fillMaxSize(),
        ) {}
        Surface(
            shape = CircleShape,
            color = if (enabled || isCapturing) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            modifier = Modifier.size(54.dp),
        ) {
            if (isCapturing) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
