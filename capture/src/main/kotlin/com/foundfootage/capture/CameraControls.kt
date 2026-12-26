package com.foundfootage.capture

import android.hardware.camera2.CaptureRequest
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor

/** CameraX cancels superseded controls. Ignore those callbacks as well as old sessions. */
@OptIn(ExperimentalCamera2Interop::class)
internal class CameraControls(
    private val camera: Camera,
    private val streams: CameraStreams,
    private val controller: CaptureController,
    private val session: Long,
    private val main: Executor,
) {
    private enum class Control { ZOOM, EXPOSURE, TORCH, FOCUS }
    private val requests = LongArray(Control.entries.size)
    private val state get() = controller.state.value
    private val hardware get() = camera.cameraControl
    private val capabilities get() = state.capabilities
    private var aeRequested = false

    fun zoom(ratio: Float) {
        val range = capabilities.zoomRange
        if (!controller.allowControl(range.start < range.endInclusive && ratio in range)) return
        submit(Control.ZOOM, { hardware.setZoomRatio(ratio) }) {
            controller.update { copy(zoom = ratio) }
        }
    }

    fun exposure(index: Int) {
        if (!controller.allowControl(capabilities.exposureStep > 0 && index in capabilities.exposureRange)) return
        submit(Control.EXPOSURE, { hardware.setExposureCompensationIndex(index) }) { applied ->
            controller.update { copy(exposure = applied) }
        }
    }

    fun torch(enabled: Boolean) {
        if (!controller.allowControl(capabilities.torch)) return
        submit(Control.TORCH, { hardware.enableTorch(enabled) }) {
            controller.update { copy(torch = enabled) }
        }
    }

    fun flash(enabled: Boolean) {
        val photo = streams.photo
        if (!controller.allowControl(capabilities.flash && photo != null) || photo == null) return
        try {
            photo.flashMode = if (enabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
            controller.update { copy(flash = enabled, error = null) }
        } catch (_: RuntimeException) {
            failed()
        }
    }

    fun focus(x: Float, y: Float, viewAspect: Float, lock: Boolean) {
        val supported = if (lock) capabilities.lock else capabilities.focus || capabilities.meter
        if (!controller.allowControl(supported)) return
        val info = streams.preview.resolutionInfo ?: return failed()
        val size = info.resolution
        val crop = info.cropRect
        val point = CaptureTransform(
            size.width, size.height, info.rotationDegrees, crop.left, crop.top, crop.right, crop.bottom,
        ).focusPoint(x, y, viewAspect) ?: return failed()
        val flags = (if (capabilities.focus) FocusMeteringAction.FLAG_AF else 0) or
            (if (capabilities.meter) FocusMeteringAction.FLAG_AE else 0)
        releaseExposure {
            submit(Control.FOCUS, {
                val factory = SurfaceOrientedMeteringPointFactory(1f, 1f, streams.preview)
                val action = FocusMeteringAction.Builder(factory.createPoint(point.x, point.y), flags)
                if (lock) action.disableAutoCancel()
                hardware.startFocusAndMetering(action.build())
            }) { result ->
                if (capabilities.focus && !result.isFocusSuccessful) {
                    if (lock) cancelFocus()
                    controller.update { copy(error = CaptureError.FOCUS_FAILED) }
                } else if (lock) {
                    lockExposure()
                }
            }
        }
    }

    private fun lockExposure() {
        aeRequested = true
        submit(Control.FOCUS, {
            val options = CaptureRequestOptions.Builder()
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, true)
                .build()
            Camera2CameraControl.from(hardware).setCaptureRequestOptions(options)
        }) {
            controller.update { copy(locked = true) }
        }
    }

    private fun releaseExposure(next: () -> Unit) {
        if (!aeRequested) return next()
        submit(Control.FOCUS, { Camera2CameraControl.from(hardware).clearCaptureRequestOptions() }) {
            aeRequested = false
            controller.update { copy(locked = false) }
            next()
        }
    }

    fun unlock() {
        if (!controller.allowControl(capabilities.lock)) return
        releaseExposure { submit(Control.FOCUS, { hardware.cancelFocusAndMetering() }) {} }
    }

    private fun cancelFocus() {
        try {
            hardware.cancelFocusAndMetering()
            if (aeRequested) Camera2CameraControl.from(hardware).clearCaptureRequestOptions()
        } catch (_: RuntimeException) {
            // A detached camera may already reject requests. Unbinding also clears its controls.
        }
        aeRequested = false
    }

    fun release() {
        if (aeRequested) cancelFocus()
    }

    private fun <T> submit(control: Control, operation: () -> ListenableFuture<T>, onApplied: (T) -> Unit) {
        val token = ++requests[control.ordinal]
        controller.update { copy(error = null) }
        try {
            val future = operation()
            future.addListener({
                if (!controller.current(session) || requests[control.ordinal] != token) return@addListener
                try {
                    onApplied(future.get())
                } catch (_: Exception) {
                    failed(control)
                }
            }, main)
        } catch (_: RuntimeException) {
            failed(control)
        }
    }

    private fun failed(control: Control? = null) {
        if (control == Control.FOCUS) cancelFocus()
        controller.update { copy(error = CaptureError.CONTROL_FAILED, locked = locked && control != Control.FOCUS) }
    }
}
