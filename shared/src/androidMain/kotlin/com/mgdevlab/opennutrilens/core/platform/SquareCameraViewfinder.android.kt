package com.mgdevlab.opennutrilens.core.platform

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_camera_permission_desc
import com.mgdevlab.opennutrilens.resources.ai_logger_camera_permission_title
import com.mgdevlab.opennutrilens.resources.ai_logger_enable_camera
import com.mgdevlab.opennutrilens.resources.ai_logger_error_camera_unavailable
import com.mgdevlab.opennutrilens.resources.ai_logger_open_settings
import com.mgdevlab.opennutrilens.resources.ai_logger_photo_section_title
import com.mgdevlab.opennutrilens.resources.ai_logger_pick_gallery
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private const val CAMERAX_CACHE_DIR = "camera_captures"

private class AndroidSquareCameraController(
    private val onCaptureRequested: () -> Unit,
    private val onToggleFlashRequested: () -> Unit,
) : SquareCameraController {
    override var isReady: Boolean by mutableStateOf(false)
    override var isCapturing: Boolean by mutableStateOf(false)
    override var hasFlash: Boolean by mutableStateOf(false)
    override var isFlashOn: Boolean by mutableStateOf(false)

    override fun capture() = onCaptureRequested()
    override fun toggleFlash() = onToggleFlashRequested()
}

@Composable
actual fun SquareCameraViewfinder(
    onPhotoCaptured: (relativePath: String) -> Unit,
    onError: (PhotoCaptureError) -> Unit,
    onGalleryClick: () -> Unit,
    onControllerChanged: (SquareCameraController) -> Unit,
    modifier: Modifier,
    isEnabled: Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val currentOnPhotoCaptured by rememberUpdatedState(onPhotoCaptured)
    val currentOnError by rememberUpdatedState(onError)
    val currentOnControllerChanged by rememberUpdatedState(onControllerChanged)
    val currentIsEnabled by rememberUpdatedState(isEnabled)

    val cameraAvailable = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasRequestedPermission by rememberSaveable { mutableStateOf(false) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var cameraUnavailableError by remember { mutableStateOf(false) }

    var boundImageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val controller = remember(context) {
        lateinit var ref: AndroidSquareCameraController
        ref = AndroidSquareCameraController(
            onCaptureRequested = {
                val imageCapture = boundImageCapture ?: return@AndroidSquareCameraController
                if (!currentIsEnabled || !ref.isReady || ref.isCapturing) {
                    return@AndroidSquareCameraController
                }
                val tempFile = runCatching {
                    val cacheDir = File(context.cacheDir, CAMERAX_CACHE_DIR).apply { mkdirs() }
                    File(cacheDir, "camerax_${UUID.randomUUID()}.jpg")
                }.getOrNull()
                if (tempFile == null) {
                    currentOnError(PhotoCaptureError.CAPTURE_FAILED)
                    return@AndroidSquareCameraController
                }
                ref.isCapturing = true
                val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                imageCapture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            scope.launch {
                                val savedPath = withContext(Dispatchers.IO) {
                                    try {
                                        compressAndSaveSquareMealPhoto(
                                            context = context,
                                            openStream = { tempFile.inputStream() },
                                        )
                                    } finally {
                                        runCatching { tempFile.delete() }
                                    }
                                }
                                ref.isCapturing = false
                                if (savedPath != null) {
                                    currentOnPhotoCaptured(savedPath)
                                } else {
                                    currentOnError(PhotoCaptureError.PROCESSING_FAILED)
                                }
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            runCatching { tempFile.delete() }
                            ref.isCapturing = false
                            currentOnError(PhotoCaptureError.CAPTURE_FAILED)
                        }
                    },
                )
            },
            onToggleFlashRequested = {
                val camera = boundCamera ?: return@AndroidSquareCameraController
                if (!ref.hasFlash || !ref.isReady || ref.isCapturing) {
                    return@AndroidSquareCameraController
                }
                val nextFlash = !ref.isFlashOn
                ref.isFlashOn = nextFlash
                camera.cameraControl.enableTorch(nextFlash)
                boundImageCapture?.flashMode = ImageCapture.FLASH_MODE_OFF
            },
        )
        ref
    }

    LaunchedEffect(controller) {
        currentOnControllerChanged(controller)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        if (granted) {
            permanentlyDenied = false
            cameraUnavailableError = false
        } else {
            val activity = context.findActivity()
            permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        }
    }

    // Request camera permission once on first entry if camera hardware exists
    LaunchedEffect(cameraAvailable) {
        if (cameraAvailable && !hasPermission && !hasRequestedPermission) {
            hasRequestedPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Refresh permission state when returning from system App Settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                hasPermission = granted
                if (granted) {
                    permanentlyDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (cameraAvailable && hasPermission && !cameraUnavailableError) {
            val previewView = remember(context) {
                PreviewView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                }
            }
            val sessionId = remember { UUID.randomUUID().toString() }

            DisposableEffect(lifecycleOwner, previewView) {
                var disposed = false
                var cameraProvider: ProcessCameraProvider? = null
                var localUseCases: List<UseCase> = emptyList()
                val providerFuture = ProcessCameraProvider.getInstance(context)

                providerFuture.addListener(
                    {
                        if (disposed) return@addListener
                        runCatching {
                            val provider = providerFuture.get()
                            cameraProvider = provider

                            val resolutionSelector = ResolutionSelector.Builder()
                                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                                .build()

                            val preview = Preview.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .build()
                                .also { it.surfaceProvider = previewView.surfaceProvider }

                            val imageCapture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .setResolutionSelector(resolutionSelector)
                                .setFlashMode(
                                    if (controller.isFlashOn) {
                                        ImageCapture.FLASH_MODE_ON
                                    } else {
                                        ImageCapture.FLASH_MODE_OFF
                                    },
                                )
                                .build()

                            val selector = when {
                                provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> {
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                }
                                provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> {
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                }
                                else -> null
                            }

                            if (selector == null) {
                                cameraUnavailableError = true
                                controller.isReady = false
                                controller.hasFlash = false
                                return@runCatching
                            }

                            val camera = CameraXSessionGuard.bind(
                                provider = provider,
                                sessionId = sessionId,
                                lifecycleOwner = lifecycleOwner,
                                selector = selector,
                                preview,
                                imageCapture,
                            )
                            localUseCases = listOf(preview, imageCapture)
                            boundCamera = camera
                            boundImageCapture = imageCapture
                            controller.hasFlash = camera.cameraInfo.hasFlashUnit()
                            controller.isReady = true
                        }.onFailure {
                            cameraUnavailableError = true
                            controller.isReady = false
                            controller.hasFlash = false
                            currentOnError(PhotoCaptureError.CAMERA_UNAVAILABLE)
                        }
                    },
                    ContextCompat.getMainExecutor(context),
                )

                onDispose {
                    disposed = true
                    runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                    boundCamera = null
                    boundImageCapture = null
                    controller.isReady = false
                    controller.isCapturing = false
                    controller.isFlashOn = false
                    CameraXSessionGuard.unbind(cameraProvider, sessionId, localUseCases)
                    localUseCases = emptyList()
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val isUnavailable = !cameraAvailable || cameraUnavailableError
            CameraFallbackContent(
                isUnavailable = isUnavailable,
                permanentlyDenied = permanentlyDenied,
                onEnableCamera = {
                    if (permanentlyDenied) {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    } else {
                        hasRequestedPermission = true
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                onGalleryClick = onGalleryClick,
            )
        }
    }
}

@Composable
private fun CameraFallbackContent(
    isUnavailable: Boolean,
    permanentlyDenied: Boolean,
    onEnableCamera: () -> Unit,
    onGalleryClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.CenterVertically),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        Text(
            text = stringResource(
                if (isUnavailable) {
                    Res.string.ai_logger_photo_section_title
                } else {
                    Res.string.ai_logger_camera_permission_title
                },
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Text(
            text = stringResource(
                if (isUnavailable) {
                    Res.string.ai_logger_error_camera_unavailable
                } else {
                    Res.string.ai_logger_camera_permission_desc
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (!isUnavailable) {
            NutriPrimaryButton(
                text = stringResource(
                    if (permanentlyDenied) {
                        Res.string.ai_logger_open_settings
                    } else {
                        Res.string.ai_logger_enable_camera
                    },
                ),
                onClick = onEnableCamera,
                leadingIcon = Icons.Rounded.CameraAlt,
                modifier = Modifier.padding(top = spacing.xs),
            )
        }

        NutriTextAction(
            text = stringResource(Res.string.ai_logger_pick_gallery),
            onClick = onGalleryClick,
            leadingIcon = Icons.Rounded.PhotoLibrary,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
