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
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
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
import androidx.compose.material.icons.rounded.Keyboard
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
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_camera_permission_desc
import com.mgdevlab.opennutrilens.resources.ai_logger_camera_permission_title
import com.mgdevlab.opennutrilens.resources.ai_logger_enable_camera
import com.mgdevlab.opennutrilens.resources.ai_logger_error_camera_unavailable
import com.mgdevlab.opennutrilens.resources.ai_logger_open_settings
import com.mgdevlab.opennutrilens.resources.barcode_scanner_manual_shortcut
import com.mgdevlab.opennutrilens.resources.barcode_title
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import org.jetbrains.compose.resources.stringResource

private class AndroidInAppBarcodeScannerController(
    private val onToggleFlashRequested: () -> Unit,
) : InAppBarcodeScannerController {
    override var isReady: Boolean by mutableStateOf(false)
    override var hasFlash: Boolean by mutableStateOf(false)
    override var isFlashOn: Boolean by mutableStateOf(false)

    override fun toggleFlash() = onToggleFlashRequested()
}

@OptIn(ExperimentalGetImage::class)
@Composable
actual fun InAppBarcodeScannerView(
    onBarcodeDetected: (String) -> Unit,
    onScannerError: () -> Unit,
    onManualEntryClick: () -> Unit,
    onControllerChanged: (InAppBarcodeScannerController) -> Unit,
    modifier: Modifier,
    isScanningEnabled: Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val currentOnBarcodeDetected by rememberUpdatedState(onBarcodeDetected)
    val currentOnScannerError by rememberUpdatedState(onScannerError)
    val currentOnControllerChanged by rememberUpdatedState(onControllerChanged)
    val currentIsScanningEnabled by rememberUpdatedState(isScanningEnabled)

    val hasDetectedOnce = remember { AtomicBoolean(false) }

    LaunchedEffect(isScanningEnabled) {
        if (isScanningEnabled) {
            hasDetectedOnce.set(false)
        }
    }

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

    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val controller = remember(context) {
        lateinit var ref: AndroidInAppBarcodeScannerController
        ref = AndroidInAppBarcodeScannerController(
            onToggleFlashRequested = {
                val camera = boundCamera ?: return@AndroidInAppBarcodeScannerController
                if (!ref.hasFlash || !ref.isReady) {
                    return@AndroidInAppBarcodeScannerController
                }
                val nextFlash = !ref.isFlashOn
                ref.isFlashOn = nextFlash
                camera.cameraControl.enableTorch(nextFlash)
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
            val activity = context.findScannerActivity()
            permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(cameraAvailable) {
        if (cameraAvailable && !hasPermission && !hasRequestedPermission) {
            hasRequestedPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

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
                val analysisExecutor = Executors.newSingleThreadExecutor()
                val scanner = BarcodeScanning.getClient(
                    BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(
                            Barcode.FORMAT_EAN_13,
                            Barcode.FORMAT_EAN_8,
                            Barcode.FORMAT_UPC_A,
                            Barcode.FORMAT_UPC_E,
                        )
                        .build(),
                )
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

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                if (disposed || !currentIsScanningEnabled || hasDetectedOnce.get()) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                val mediaImage = imageProxy.image
                                if (mediaImage == null) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                val inputImage = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees,
                                )
                                scanner.process(inputImage)
                                    .addOnSuccessListener { barcodes ->
                                        if (disposed || !currentIsScanningEnabled) return@addOnSuccessListener
                                        val code = barcodes.firstNotNullOfOrNull { barcode ->
                                            barcode.rawValue?.trim()?.ifEmpty { null }
                                        }
                                        if (code != null && hasDetectedOnce.compareAndSet(false, true)) {
                                            mainExecutor.execute {
                                                if (!disposed) {
                                                    runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                                                    controller.isFlashOn = false
                                                    currentOnBarcodeDetected(code)
                                                }
                                            }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            }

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
                                currentOnScannerError()
                                return@runCatching
                            }

                            val camera = CameraXSessionGuard.bind(
                                provider = provider,
                                sessionId = sessionId,
                                lifecycleOwner = lifecycleOwner,
                                selector = selector,
                                preview,
                                imageAnalysis,
                            )
                            localUseCases = listOf(preview, imageAnalysis)
                            boundCamera = camera
                            controller.hasFlash = camera.cameraInfo.hasFlashUnit()
                            controller.isReady = true
                        }.onFailure {
                            cameraUnavailableError = true
                            controller.isReady = false
                            controller.hasFlash = false
                            currentOnScannerError()
                        }
                    },
                    mainExecutor,
                )

                onDispose {
                    disposed = true
                    runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                    boundCamera = null
                    controller.isReady = false
                    controller.isFlashOn = false
                    CameraXSessionGuard.unbind(cameraProvider, sessionId, localUseCases)
                    localUseCases = emptyList()
                    runCatching { scanner.close() }
                    analysisExecutor.shutdown()
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val isUnavailable = !cameraAvailable || cameraUnavailableError
            ScannerCameraFallbackContent(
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
                onManualEntryClick = onManualEntryClick,
            )
        }
    }
}

@Composable
private fun ScannerCameraFallbackContent(
    isUnavailable: Boolean,
    permanentlyDenied: Boolean,
    onEnableCamera: () -> Unit,
    onManualEntryClick: () -> Unit,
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
                    Res.string.barcode_title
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
            text = stringResource(Res.string.barcode_scanner_manual_shortcut),
            onClick = onManualEntryClick,
            leadingIcon = Icons.Rounded.Keyboard,
        )
    }
}

private tailrec fun Context.findScannerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findScannerActivity()
    else -> null
}
