package com.mgdevlab.opennutrilens.core.platform

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_PHOTO_SIZE_PX = 1024
private const val JPEG_QUALITY = 80
private const val CAMERA_CACHE_DIR = "camera_captures"
private const val MEAL_PHOTOS_DIR = "meal_photos"

@Composable
actual fun rememberPhotoInputLauncher(
    onPhotoReady: (relativePath: String) -> Unit,
    onError: (PhotoCaptureError) -> Unit,
): PhotoInputLauncher {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPhotoReady by rememberUpdatedState(onPhotoReady)
    val currentOnError by rememberUpdatedState(onError)

    var pendingTempFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    val cameraAvailable = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val tempPath = pendingTempFilePath
        pendingTempFilePath = null
        if (tempPath == null) {
            if (success) currentOnError(PhotoCaptureError.CAPTURE_FAILED)
            return@rememberLauncherForActivityResult
        }
        val tempFile = File(tempPath)
        if (!success) {
            runCatching { tempFile.delete() }
            return@rememberLauncherForActivityResult
        }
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
            if (savedPath != null) {
                currentOnPhotoReady(savedPath)
            } else {
                currentOnError(PhotoCaptureError.PROCESSING_FAILED)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                compressAndSaveSquareMealPhoto(
                    context = context,
                    openStream = { context.contentResolver.openInputStream(uri) },
                )
            }
            if (savedPath != null) {
                currentOnPhotoReady(savedPath)
            } else {
                currentOnError(PhotoCaptureError.PROCESSING_FAILED)
            }
        }
    }

    return remember(cameraAvailable, takePictureLauncher, galleryLauncher, context) {
        object : PhotoInputLauncher {
            override val isCameraAvailable: Boolean = cameraAvailable
            override val isGalleryAvailable: Boolean = true

            override fun launchCamera() {
                if (!cameraAvailable) {
                    currentOnError(PhotoCaptureError.CAMERA_UNAVAILABLE)
                    return
                }
                val tempFile = runCatching {
                    val cacheDir = File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
                    File(cacheDir, "capture_${UUID.randomUUID()}.jpg")
                }.getOrNull()
                if (tempFile == null) {
                    currentOnError(PhotoCaptureError.CAPTURE_FAILED)
                    return
                }
                val uri = runCatching {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        tempFile,
                    )
                }.getOrNull()
                if (uri == null) {
                    runCatching { tempFile.delete() }
                    currentOnError(PhotoCaptureError.CAPTURE_FAILED)
                    return
                }
                pendingTempFilePath = tempFile.absolutePath
                runCatching {
                    takePictureLauncher.launch(uri)
                }.onFailure {
                    pendingTempFilePath = null
                    runCatching { tempFile.delete() }
                    currentOnError(PhotoCaptureError.CAMERA_UNAVAILABLE)
                }
            }

            override fun launchGallery() {
                runCatching {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }.onFailure {
                    currentOnError(PhotoCaptureError.CAPTURE_FAILED)
                }
            }
        }
    }
}

internal fun compressAndSaveSquareMealPhoto(
    context: Context,
    openStream: () -> InputStream?,
): String? {
    var sampledBitmap: Bitmap? = null
    var rotatedBitmap: Bitmap? = null
    var croppedBitmap: Bitmap? = null
    var scaledBitmap: Bitmap? = null
    return try {
        val orientation = openStream()?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val rawWidth = boundsOptions.outWidth
        val rawHeight = boundsOptions.outHeight
        if (rawWidth <= 0 || rawHeight <= 0) return null

        val effectiveMinDim = min(rawWidth, rawHeight)
        var sampleSize = 1
        while (effectiveMinDim / (sampleSize * 2) >= MAX_PHOTO_SIZE_PX) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        sampledBitmap = openStream()?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val matrix = exifOrientationToMatrix(orientation)
        rotatedBitmap = if (!matrix.isIdentity) {
            Bitmap.createBitmap(
                sampledBitmap,
                0,
                0,
                sampledBitmap.width,
                sampledBitmap.height,
                matrix,
                true,
            )
        } else {
            sampledBitmap
        }

        val squareSize = min(rotatedBitmap.width, rotatedBitmap.height)
        croppedBitmap = if (rotatedBitmap.width != rotatedBitmap.height) {
            val left = (rotatedBitmap.width - squareSize) / 2
            val top = (rotatedBitmap.height - squareSize) / 2
            Bitmap.createBitmap(rotatedBitmap, left, top, squareSize, squareSize)
        } else {
            rotatedBitmap
        }

        scaledBitmap = if (croppedBitmap.width > MAX_PHOTO_SIZE_PX) {
            Bitmap.createScaledBitmap(croppedBitmap, MAX_PHOTO_SIZE_PX, MAX_PHOTO_SIZE_PX, true)
        } else {
            croppedBitmap
        }

        val dir = File(context.filesDir, MEAL_PHOTOS_DIR).apply { mkdirs() }
        val fileName = "${UUID.randomUUID()}.jpg"
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { fos ->
            if (!scaledBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)) {
                return null
            }
        }
        "$MEAL_PHOTOS_DIR/$fileName"
    } catch (_: Throwable) {
        null
    } finally {
        if (scaledBitmap != null && scaledBitmap !== croppedBitmap && scaledBitmap !== rotatedBitmap && scaledBitmap !== sampledBitmap) {
            scaledBitmap.recycle()
        }
        if (croppedBitmap != null && croppedBitmap !== rotatedBitmap && croppedBitmap !== sampledBitmap) {
            croppedBitmap.recycle()
        }
        if (rotatedBitmap != null && rotatedBitmap !== sampledBitmap) {
            rotatedBitmap.recycle()
        }
        sampledBitmap?.recycle()
    }
}

private fun exifOrientationToMatrix(orientation: Int): Matrix = Matrix().apply {
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
            postRotate(180f)
            postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            postRotate(90f)
            postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            postRotate(-90f)
            postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
    }
}
