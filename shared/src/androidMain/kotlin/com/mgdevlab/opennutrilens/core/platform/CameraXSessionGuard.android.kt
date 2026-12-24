package com.mgdevlab.opennutrilens.core.platform

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.LifecycleOwner

/**
 * Coordinates CameraX `UseCase` bindings across Compose transitions (`AnimatedContent`,
 * `NavDisplay`) so an exiting viewfinder never calls `unbindAll()` on an incoming camera session.
 *
 * All methods must be invoked on the main thread.
 */
internal object CameraXSessionGuard {
    private var activeSessionId: String? = null
    private var activeUseCases: List<UseCase> = emptyList()

    fun bind(
        provider: ProcessCameraProvider,
        sessionId: String,
        lifecycleOwner: LifecycleOwner,
        selector: CameraSelector,
        vararg useCases: UseCase,
    ): Camera {
        if (activeUseCases.isNotEmpty()) {
            runCatching {
                provider.unbind(*activeUseCases.toTypedArray())
            }
            activeUseCases = emptyList()
            activeSessionId = null
        }

        val camera = provider.bindToLifecycle(
            lifecycleOwner,
            selector,
            *useCases,
        )
        activeSessionId = sessionId
        activeUseCases = useCases.toList()
        return camera
    }

    fun unbind(
        provider: ProcessCameraProvider?,
        sessionId: String,
        useCases: List<UseCase>,
    ) {
        if (useCases.isNotEmpty()) {
            runCatching {
                provider?.unbind(*useCases.toTypedArray())
            }
        }
        if (activeSessionId == sessionId) {
            activeSessionId = null
            activeUseCases = emptyList()
        }
    }
}
