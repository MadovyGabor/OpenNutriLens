package com.mgdevlab.opennutrilens.features.ailogger.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.platform.PhotoCaptureError
import com.mgdevlab.opennutrilens.core.platform.SpeechInputError
import com.mgdevlab.opennutrilens.core.platform.SquareCameraController
import com.mgdevlab.opennutrilens.core.platform.SquareCameraViewfinder
import com.mgdevlab.opennutrilens.core.platform.rememberPhotoInputLauncher
import com.mgdevlab.opennutrilens.core.platform.rememberSpeechInputLauncher
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiLoggerError
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerIntent
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerMessage
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerState
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.AiApiKeyRequiredView
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.MealPhotoImage
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_analyze_cta
import com.mgdevlab.opennutrilens.resources.ai_logger_analyzing
import com.mgdevlab.opennutrilens.resources.ai_logger_dictation_lang_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_error_empty_input
import com.mgdevlab.opennutrilens.resources.ai_logger_error_invalid_key
import com.mgdevlab.opennutrilens.resources.ai_logger_error_malformed
import com.mgdevlab.opennutrilens.resources.ai_logger_error_offline
import com.mgdevlab.opennutrilens.resources.ai_logger_error_rate_limited
import com.mgdevlab.opennutrilens.resources.ai_logger_error_server
import com.mgdevlab.opennutrilens.resources.ai_logger_error_timeout
import com.mgdevlab.opennutrilens.resources.ai_logger_flash_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_gallery_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_guide_center_plate
import com.mgdevlab.opennutrilens.resources.ai_logger_mic_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_open_settings
import com.mgdevlab.opennutrilens.resources.ai_logger_photo_section_title
import com.mgdevlab.opennutrilens.resources.ai_logger_pick_gallery
import com.mgdevlab.opennutrilens.resources.ai_logger_prompt_placeholder
import com.mgdevlab.opennutrilens.resources.ai_logger_remove_photo
import com.mgdevlab.opennutrilens.resources.ai_logger_retake
import com.mgdevlab.opennutrilens.resources.ai_logger_retry
import com.mgdevlab.opennutrilens.resources.ai_logger_shutter_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_label
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_1
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_10
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_2
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_3
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_4
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_5
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_6
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_7
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_8
import com.mgdevlab.opennutrilens.resources.ai_logger_tip_9
import com.mgdevlab.opennutrilens.resources.ai_logger_title
import kotlin.random.Random
import com.mgdevlab.opennutrilens.resources.back_label
import org.jetbrains.compose.resources.stringResource

/**
 * Screen 1 — Camera-first AI Meal Logger featuring an embedded `1:1` square live viewfinder
 * (with subtle plate framing guides), native gallery picker, flash toggle, compact 2-line
 * description + speech input bar, and sticky "Analyze with AI" action.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiLoggerScreen(
    state: AiLoggerState,
    onIntent: (AiLoggerIntent) -> Unit,
    onPlatformMessage: (AiLoggerMessage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    var cameraController by remember { mutableStateOf<SquareCameraController?>(null) }

    val handlePhotoError: (PhotoCaptureError) -> Unit = { error ->
        when (error) {
            PhotoCaptureError.CAMERA_UNAVAILABLE -> onPlatformMessage(AiLoggerMessage.CAMERA_UNAVAILABLE)
            PhotoCaptureError.CAPTURE_FAILED,
            PhotoCaptureError.PROCESSING_FAILED,
            -> onPlatformMessage(AiLoggerMessage.PHOTO_PROCESSING_FAILED)
        }
    }

    val photoLauncher = rememberPhotoInputLauncher(
        onPhotoReady = { relativePath -> onIntent(AiLoggerIntent.AttachPhoto(relativePath)) },
        onError = handlePhotoError,
    )

    val speechLauncher = rememberSpeechInputLauncher(
        onResult = { transcript -> onIntent(AiLoggerIntent.AppendDictatedPrompt(transcript)) },
        onError = { error ->
            when (error) {
                SpeechInputError.NOT_AVAILABLE -> onPlatformMessage(AiLoggerMessage.SPEECH_UNAVAILABLE)
                SpeechInputError.NO_MATCH,
                SpeechInputError.FAILED,
                -> onPlatformMessage(AiLoggerMessage.SPEECH_NO_MATCH)
            }
        },
    )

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
                        text = stringResource(Res.string.ai_logger_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
        bottomBar = {
            if (state.hasApiKey) {
                NutriBottomActionBar {
                    NutriPrimaryButton(
                        text = if (state.isAnalyzing) {
                            stringResource(Res.string.ai_logger_analyzing)
                        } else {
                            stringResource(Res.string.ai_logger_analyze_cta)
                        },
                        onClick = { onIntent(AiLoggerIntent.Analyze) },
                        enabled = state.canAnalyze,
                        isLoading = state.isAnalyzing,
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) { innerPadding ->
        if (!state.hasApiKey) {
            AiApiKeyRequiredView(
                onOpenSettings = { onIntent(AiLoggerIntent.OpenAiSettings) },
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            val photoPath = state.attachedPhotoPath
            val isCapturing = cameraController?.isCapturing == true
            val isCameraReady = cameraController?.isReady == true
            val hasFlash = cameraController?.hasFlash == true
            val isFlashOn = cameraController?.isFlashOn == true

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
            ) {
                val cameraSize = minOf(
                    maxWidth - (spacing.lg * 2),
                    maxHeight - 248.dp,
                    360.dp,
                ).coerceAtLeast(220.dp)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = spacing.lg, vertical = spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    // Responsive 1:1 square live camera viewfinder or attached photo preview
                    Box(
                        modifier = Modifier
                            .size(cameraSize)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                    if (photoPath == null) {
                        SquareCameraViewfinder(
                            onPhotoCaptured = { relativePath ->
                                onIntent(AiLoggerIntent.AttachPhoto(relativePath))
                            },
                            onError = handlePhotoError,
                            onGalleryClick = photoLauncher::launchGallery,
                            onControllerChanged = { controller -> cameraController = controller },
                            isEnabled = !state.isAnalyzing,
                            modifier = Modifier.fillMaxSize(),
                        )

                        if (isCameraReady) {
                            PlateFramingOverlay(modifier = Modifier.fillMaxSize())

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = spacing.md),
                            ) {
                                Text(
                                    text = stringResource(Res.string.ai_logger_guide_center_plate),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(
                                        horizontal = spacing.md,
                                        vertical = 6.dp,
                                    ),
                                )
                            }
                        }
                    } else {
                        MealPhotoImage(
                            relativePath = photoPath,
                            contentDescription = stringResource(Res.string.ai_logger_photo_section_title),
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Top-end remove button (48dp touch target)
                        IconButton(
                            onClick = { onIntent(AiLoggerIntent.RemovePhoto) },
                            enabled = !state.isAnalyzing,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(spacing.xs)
                                .size(spacing.touchTargetMin),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.56f),
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(Res.string.ai_logger_remove_photo),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Controls row below the 1:1 square — fixed height avoids layout jump on capture
                AnimatedContent(
                    targetState = photoPath == null,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "camera_controls_transition",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                ) { showingLiveCamera ->
                    if (showingLiveCamera) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = spacing.lg),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Left: Gallery picker
                            FilledTonalIconButton(
                                onClick = photoLauncher::launchGallery,
                                enabled = photoLauncher.isGalleryAvailable && !state.isAnalyzing && !isCapturing,
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier.size(52.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = stringResource(Res.string.ai_logger_gallery_cd),
                                    modifier = Modifier.size(24.dp),
                                )
                            }

                            // Center: Double-ring Terracotta Shutter
                            CameraShutterButton(
                                isCapturing = isCapturing,
                                enabled = isCameraReady && !isCapturing && !state.isAnalyzing,
                                contentDescription = stringResource(Res.string.ai_logger_shutter_cd),
                                onClick = { cameraController?.capture() },
                            )

                            // Right: Flash toggle (or balanced spacer so shutter stays dead center)
                            if (hasFlash && isCameraReady) {
                                FilledTonalIconButton(
                                    onClick = { cameraController?.toggleFlash() },
                                    enabled = !state.isAnalyzing && !isCapturing,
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
                                    modifier = Modifier.size(52.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isFlashOn) {
                                            Icons.Rounded.FlashOn
                                        } else {
                                            Icons.Rounded.FlashOff
                                        },
                                        contentDescription = stringResource(Res.string.ai_logger_flash_cd),
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(52.dp))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NutriSecondaryButton(
                                text = stringResource(Res.string.ai_logger_retake),
                                onClick = { onIntent(AiLoggerIntent.RemovePhoto) },
                                enabled = !state.isAnalyzing,
                                leadingIcon = Icons.Rounded.CameraAlt,
                                modifier = Modifier.weight(1f),
                            )
                            NutriSecondaryButton(
                                text = stringResource(Res.string.ai_logger_pick_gallery),
                                onClick = photoLauncher::launchGallery,
                                enabled = photoLauncher.isGalleryAvailable && !state.isAnalyzing,
                                leadingIcon = Icons.Rounded.PhotoLibrary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Compact description + vertically stacked Mic & dictation language pill
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp, max = 140.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = spacing.lg,
                                end = spacing.sm,
                                top = spacing.md,
                                bottom = spacing.sm,
                            ),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 2.dp),
                            contentAlignment = Alignment.TopStart,
                        ) {
                            if (state.promptText.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.ai_logger_prompt_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 3,
                                )
                            }
                            BasicTextField(
                                value = state.promptText,
                                onValueChange = { onIntent(AiLoggerIntent.UpdatePromptText(it)) },
                                enabled = !state.isAnalyzing,
                                minLines = 3,
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (speechLauncher.isAvailable) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                IconButton(
                                    onClick = {
                                        speechLauncher.launch(state.effectiveDictationLanguageTag)
                                    },
                                    enabled = !state.isAnalyzing,
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    modifier = Modifier.size(spacing.touchTargetMin),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = stringResource(Res.string.ai_logger_mic_cd),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                DictationLanguagePill(
                                    languageTag = state.effectiveDictationLanguageTag,
                                    enabled = !state.isAnalyzing,
                                    onSelectLanguage = { tag ->
                                        onIntent(AiLoggerIntent.SelectDictationLanguage(tag))
                                    },
                                )
                            }
                        }
                    }
                }

                // Error banner preserving photo & prompt text
                val error = state.inputError
                if (error != null) {
                    AiErrorBanner(
                        error = error,
                        onRetry = { onIntent(AiLoggerIntent.RetryAnalysis) },
                        onOpenSettings = { onIntent(AiLoggerIntent.OpenAiSettings) },
                    )
                }

                // Subtle rotating tip card filling the breathing room above Analyze with AI
                AiRotatingTipRow()
                }
            }
        }
    }
}

@Composable
private fun AiRotatingTipRow(
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val tips = remember {
        listOf(
            Res.string.ai_logger_tip_1,
            Res.string.ai_logger_tip_2,
            Res.string.ai_logger_tip_3,
            Res.string.ai_logger_tip_4,
            Res.string.ai_logger_tip_5,
            Res.string.ai_logger_tip_6,
            Res.string.ai_logger_tip_7,
            Res.string.ai_logger_tip_8,
            Res.string.ai_logger_tip_9,
            Res.string.ai_logger_tip_10,
        )
    }
    var tipIndex by remember { mutableIntStateOf(Random.nextInt(tips.size)) }

    Surface(
        onClick = { tipIndex = (tipIndex + 1) % tips.size },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(Res.string.ai_logger_tip_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(14.dp),
                )
            }
            AnimatedContent(
                targetState = tipIndex,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "ai_logger_tip_rotation",
                modifier = Modifier.fillMaxWidth(),
            ) { index ->
                Text(
                    text = stringResource(tips[index]),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DictationLanguagePill(
    languageTag: String,
    enabled: Boolean,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val normalized = languageTag.trim().lowercase()
    val displayCode = when {
        normalized.startsWith("hu") -> "HU"
        normalized.startsWith("sk") -> "SK"
        else -> "EN"
    }
    val options = remember { listOf("hu" to "HU", "en" to "EN", "sk" to "SK") }
    val langCd = stringResource(Res.string.ai_logger_dictation_lang_cd)

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            enabled = enabled,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .semantics {
                    contentDescription = "$langCd: $displayCode"
                }
                .heightIn(min = 36.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = displayCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (tag, label) ->
                val isSelected = tag == displayCode.lowercase()
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectLanguage(tag)
                    },
                )
            }
        }
    }
}

@Composable
private fun PlateFramingOverlay(modifier: Modifier = Modifier) {
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f) }

    Canvas(modifier = modifier) {
        val inset = size.minDimension * 0.08f
        val bracketLength = size.minDimension * 0.11f
        val cornerRadius = 18.dp.toPx()
        val strokeWidth = 3.dp.toPx()
        val bracketColor = Color.White.copy(alpha = 0.85f)

        val left = inset
        val top = inset
        val right = size.width - inset
        val bottom = size.height - inset

        val bracketStroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        val path = Path().apply {
            // Top-left
            moveTo(left, top + bracketLength)
            lineTo(left, top + cornerRadius)
            quadraticTo(left, top, left + cornerRadius, top)
            lineTo(left + bracketLength, top)

            // Top-right
            moveTo(right - bracketLength, top)
            lineTo(right - cornerRadius, top)
            quadraticTo(right, top, right, top + cornerRadius)
            lineTo(right, top + bracketLength)

            // Bottom-right
            moveTo(right, bottom - bracketLength)
            lineTo(right, bottom - cornerRadius)
            quadraticTo(right, bottom, right - cornerRadius, bottom)
            lineTo(right - bracketLength, bottom)

            // Bottom-left
            moveTo(left + bracketLength, bottom)
            lineTo(left + cornerRadius, bottom)
            quadraticTo(left, bottom, left, bottom - cornerRadius)
            lineTo(left, bottom - bracketLength)
        }
        drawPath(path = path, color = bracketColor, style = bracketStroke)

        // Faint dashed plate circle (~68% of square width)
        val circleDiameter = size.minDimension * 0.68f
        val circleTopLeft = Offset(
            x = (size.width - circleDiameter) / 2f,
            y = (size.height - circleDiameter) / 2f,
        )
        drawOval(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = circleTopLeft,
            size = Size(circleDiameter, circleDiameter),
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = dashEffect,
            ),
        )
    }
}

@Composable
private fun CameraShutterButton(
    isCapturing: Boolean,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "shutter_press_scale",
    )

    val outerColor = if (enabled || isCapturing) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val innerColor = if (enabled || isCapturing) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }

    Box(
        modifier = modifier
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
            border = BorderStroke(3.dp, outerColor),
            modifier = Modifier.fillMaxSize(),
        ) {}

        Surface(
            shape = CircleShape,
            color = innerColor,
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isCapturing) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AiErrorBanner(
    error: AiLoggerError,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors

    val message = when (error) {
        AiLoggerError.MissingApiKey,
        AiLoggerError.InvalidApiKey,
        -> stringResource(Res.string.ai_logger_error_invalid_key)
        AiLoggerError.RateLimited -> stringResource(Res.string.ai_logger_error_rate_limited)
        AiLoggerError.OfflineOrNetwork -> stringResource(Res.string.ai_logger_error_offline)
        AiLoggerError.Timeout -> stringResource(Res.string.ai_logger_error_timeout)
        AiLoggerError.MalformedResponse -> stringResource(Res.string.ai_logger_error_malformed)
        AiLoggerError.EmptyInput -> stringResource(Res.string.ai_logger_error_empty_input)
        is AiLoggerError.ServerError -> stringResource(Res.string.ai_logger_error_server, error.statusCode)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = statusColors.errorContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = statusColors.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColors.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                if (error == AiLoggerError.InvalidApiKey || error == AiLoggerError.MissingApiKey) {
                    NutriTextAction(
                        text = stringResource(Res.string.ai_logger_open_settings),
                        onClick = onOpenSettings,
                        leadingIcon = Icons.Rounded.Settings,
                        contentColor = statusColors.onErrorContainer,
                    )
                }
                NutriTextAction(
                    text = stringResource(Res.string.ai_logger_retry),
                    onClick = onRetry,
                    leadingIcon = Icons.Rounded.Refresh,
                    contentColor = statusColors.onErrorContainer,
                )
            }
        }
    }
}
