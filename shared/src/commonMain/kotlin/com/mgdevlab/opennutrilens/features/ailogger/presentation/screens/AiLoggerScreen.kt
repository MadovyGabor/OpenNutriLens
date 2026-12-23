package com.mgdevlab.opennutrilens.features.ailogger.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.platform.PhotoCaptureError
import com.mgdevlab.opennutrilens.core.platform.SpeechInputError
import com.mgdevlab.opennutrilens.core.platform.rememberPhotoInputLauncher
import com.mgdevlab.opennutrilens.core.platform.rememberSpeechInputLauncher
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiLoggerError
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerIntent
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerMessage
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerState
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.AiApiKeyRequiredView
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.MealPhotoImage
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotDropdown
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_analyze_cta
import com.mgdevlab.opennutrilens.resources.ai_logger_analyzing
import com.mgdevlab.opennutrilens.resources.ai_logger_error_empty_input
import com.mgdevlab.opennutrilens.resources.ai_logger_error_invalid_key
import com.mgdevlab.opennutrilens.resources.ai_logger_error_malformed
import com.mgdevlab.opennutrilens.resources.ai_logger_error_offline
import com.mgdevlab.opennutrilens.resources.ai_logger_error_rate_limited
import com.mgdevlab.opennutrilens.resources.ai_logger_error_server
import com.mgdevlab.opennutrilens.resources.ai_logger_error_timeout
import com.mgdevlab.opennutrilens.resources.ai_logger_mic_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_open_settings
import com.mgdevlab.opennutrilens.resources.ai_logger_photo_section_title
import com.mgdevlab.opennutrilens.resources.ai_logger_pick_gallery
import com.mgdevlab.opennutrilens.resources.ai_logger_prompt_label
import com.mgdevlab.opennutrilens.resources.ai_logger_prompt_placeholder
import com.mgdevlab.opennutrilens.resources.ai_logger_remove_photo
import com.mgdevlab.opennutrilens.resources.ai_logger_replace_photo
import com.mgdevlab.opennutrilens.resources.ai_logger_retry
import com.mgdevlab.opennutrilens.resources.ai_logger_take_photo
import com.mgdevlab.opennutrilens.resources.ai_logger_title
import com.mgdevlab.opennutrilens.resources.back_label
import org.jetbrains.compose.resources.stringResource

/**
 * Screen 1 — AI Logger input screen combining native camera/gallery capture, text & speech
 * dictation, and the BYOK API-key-required empty state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiLoggerScreen(
    state: AiLoggerState,
    onIntent: (AiLoggerIntent) -> Unit,
    onPlatformMessage: (AiLoggerMessage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    val photoLauncher = rememberPhotoInputLauncher(
        onPhotoReady = { relativePath -> onIntent(AiLoggerIntent.AttachPhoto(relativePath)) },
        onError = { error ->
            when (error) {
                PhotoCaptureError.CAMERA_UNAVAILABLE -> onPlatformMessage(AiLoggerMessage.CAMERA_UNAVAILABLE)
                PhotoCaptureError.CAPTURE_FAILED,
                PhotoCaptureError.PROCESSING_FAILED,
                -> onPlatformMessage(AiLoggerMessage.PHOTO_PROCESSING_FAILED)
            }
        },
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
                actions = {
                    if (state.hasApiKey) {
                        MealSlotDropdown(
                            selectedSlot = state.selectedSlot,
                            onSelectSlot = { onIntent(AiLoggerIntent.SelectSlot(it)) },
                            modifier = Modifier.padding(end = spacing.sm),
                        )
                    }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
            ) {
                // Primary photo capture / preview card
                NutriSectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Text(
                            text = stringResource(Res.string.ai_logger_photo_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        val photoPath = state.attachedPhotoPath
                        if (photoPath == null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                if (photoLauncher.isCameraAvailable) {
                                    NutriPrimaryButton(
                                        text = stringResource(Res.string.ai_logger_take_photo),
                                        onClick = photoLauncher::launchCamera,
                                        enabled = !state.isAnalyzing,
                                        leadingIcon = Icons.Rounded.CameraAlt,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                NutriSecondaryButton(
                                    text = stringResource(Res.string.ai_logger_pick_gallery),
                                    onClick = photoLauncher::launchGallery,
                                    enabled = photoLauncher.isGalleryAvailable && !state.isAnalyzing,
                                    leadingIcon = Icons.Rounded.PhotoLibrary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            MealPhotoImage(
                                relativePath = photoPath,
                                contentDescription = stringResource(Res.string.ai_logger_photo_section_title),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(208.dp)
                                    .clip(MaterialTheme.shapes.medium),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                NutriSecondaryButton(
                                    text = stringResource(Res.string.ai_logger_replace_photo),
                                    onClick = {
                                        if (photoLauncher.isCameraAvailable) {
                                            photoLauncher.launchCamera()
                                        } else {
                                            photoLauncher.launchGallery()
                                        }
                                    },
                                    enabled = !state.isAnalyzing,
                                    leadingIcon = Icons.Rounded.CameraAlt,
                                    modifier = Modifier.weight(1f),
                                )
                                NutriSecondaryButton(
                                    text = stringResource(Res.string.ai_logger_remove_photo),
                                    onClick = { onIntent(AiLoggerIntent.RemovePhoto) },
                                    enabled = !state.isAnalyzing,
                                    leadingIcon = Icons.Rounded.DeleteOutline,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Multi-line text & native speech input
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text(
                        text = stringResource(Res.string.ai_logger_prompt_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.lg,
                                    end = spacing.sm,
                                    top = spacing.sm,
                                    bottom = spacing.sm,
                                ),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 96.dp)
                                    .padding(vertical = spacing.xs),
                                contentAlignment = Alignment.TopStart,
                            ) {
                                if (state.promptText.isEmpty()) {
                                    Text(
                                        text = stringResource(Res.string.ai_logger_prompt_placeholder),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                                BasicTextField(
                                    value = state.promptText,
                                    onValueChange = { onIntent(AiLoggerIntent.UpdatePromptText(it)) },
                                    enabled = !state.isAnalyzing,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 96.dp),
                                )
                            }

                            if (speechLauncher.isAvailable) {
                                IconButton(
                                    onClick = { speechLauncher.launch(state.languageTag) },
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
