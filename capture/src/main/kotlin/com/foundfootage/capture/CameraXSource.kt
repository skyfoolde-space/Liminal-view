package com.foundfootage.capture

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Surface
import androidx.annotation.MainThread
import androidx.camera.core.Camera
import androidx.camera.core.CameraState
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import java.io.File

/**
 * Lifecycle-bound, main-thread camera. The preview provider owns its surfaces until
 * CameraX releases each one. Capture results belong to their requests, not to the view.
 */
@MainThread
class CameraXSource(
    context: Context,
    private val owner: LifecycleOwner,
    private val surfaceProvider: Preview.SurfaceProvider,
) : AutoCloseable, DefaultLifecycleObserver {
    private data class Binding(val mode: CaptureMode, val facing: Facing, val rotation: Int, val lensId: String?)
    private class Session(
        val provider: ProcessCameraProvider,
        val camera: Camera,
        val streams: CameraStreams,
        val controls: CameraControls,
        val observer: Observer<CameraState>,
        val torchObserver: Observer<Int>,
    )

    private val app = context.applicationContext
    private val main = app.mainExecutor
    private val handler = Handler(Looper.getMainLooper())
    private val power = app.getSystemService(PowerManager::class.java)
    private val controller = CaptureController()
    private var binding: Binding? = null
    private var session: Session? = null
    private var closed = false
    private var resumePending = false
    private val resumed get() = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
    private val openTimeout = Runnable {
        if (state.value.phase == CapturePhase.BINDING) disconnect(CaptureError.TIMEOUT)
    }
    val state = controller.state

    init {
        owner.lifecycle.addObserver(this)
    }

    /** Use Surface.ROTATION_* values. Null lensId selects the first available camera on this side. */
    fun bind(mode: CaptureMode, facing: Facing, rotation: Int, lensId: String? = null) {
        if (closed || state.value.busy) return
        if (rotation !in Surface.ROTATION_0..Surface.ROTATION_270) {
            disconnect(CaptureError.UNSUPPORTED)
            return
        }
        binding = Binding(mode, facing, rotation, lensId)
        if (resumed) connect()
    }

    override fun onResume(owner: LifecycleOwner) {
        if (closed || binding == null) return
        if (state.value.busy) resumePending = true else connect()
    }

    override fun onPause(owner: LifecycleOwner) {
        resumePending = false
        disconnect()
    }

    override fun onDestroy(owner: LifecycleOwner) = close()

    private fun connect() {
        val settings = binding ?: return
        disconnect()
        val token = controller.binding(settings.mode, settings.facing, granted(Manifest.permission.CAMERA)) ?: return
        handler.postDelayed(openTimeout, 15_000)
        try {
            val provider = ProcessCameraProvider.getInstance(app)
            provider.addListener({
                if (!controller.current(token) || closed || !resumed) return@addListener
                try {
                    attach(token, provider.get(), binding ?: return@addListener)
                } catch (_: SecurityException) {
                    disconnect(CaptureError.CAMERA_PERMISSION)
                } catch (_: IllegalArgumentException) {
                    disconnect(CaptureError.UNSUPPORTED)
                } catch (_: Exception) {
                    disconnect(CaptureError.CAMERA_UNAVAILABLE)
                }
            }, main)
        } catch (_: RuntimeException) {
            disconnect(CaptureError.CAMERA_UNAVAILABLE)
        }
    }

    private fun attach(token: Long, provider: ProcessCameraProvider, settings: Binding) {
        val inventory = CameraInventory(provider)
        controller.update { copy(capabilities = inventory.available) }
        val info = inventory.select(settings.facing, settings.lensId)
            ?: return disconnect(CaptureError.CAMERA_UNAVAILABLE)
        val streams = CameraStreams(info, settings.mode, settings.rotation)
        streams.preview.setSurfaceProvider(main) { request ->
            if (controller.current(token) && resumed && !closed) {
                try {
                    surfaceProvider.onSurfaceRequested(request)
                } catch (_: RuntimeException) {
                    request.willNotProvideSurface()
                    disconnect(CaptureError.CAMERA_UNAVAILABLE)
                }
            } else request.willNotProvideSurface()
        }
        val camera = provider.bindToLifecycle(owner, info.cameraSelector, streams.preview, streams.output)
        val controls = CameraControls(camera, streams, controller, token, main)
        val observer = Observer<CameraState> { cameraState ->
            if (controller.current(token)) {
                val code = cameraState.error?.code
                when {
                    code == CameraState.ERROR_CAMERA_IN_USE || code == CameraState.ERROR_MAX_CAMERAS_IN_USE ||
                        cameraState.type == CameraState.Type.PENDING_OPEN -> disconnect(CaptureError.CAMERA_BUSY)
                    code == CameraState.ERROR_STREAM_CONFIG -> disconnect(CaptureError.UNSUPPORTED)
                    code != null -> disconnect(CaptureError.CAMERA_UNAVAILABLE)
                    cameraState.type == CameraState.Type.OPEN -> {
                        handler.removeCallbacks(openTimeout)
                        if (state.value.phase == CapturePhase.BINDING) {
                            try {
                                val report = inventory.report(camera.cameraInfo, streams, micAllowed())
                                controller.update {
                                    copy(
                                        availableBytes = app.filesDir.usableSpace,
                                        zoom = info.zoomState.value?.zoomRatio ?: 1f,
                                        exposure = info.exposureState.exposureCompensationIndex,
                                    )
                                }
                                controller.ready(token, report)
                            } catch (_: RuntimeException) {
                                disconnect(CaptureError.CAMERA_UNAVAILABLE)
                            }
                        }
                    }
                    state.value.phase != CapturePhase.BINDING -> disconnect(CaptureError.INTERRUPTED)
                }
            }
        }
        val torchObserver = Observer<Int> { torchState ->
            if (controller.current(token)) controller.update { copy(torch = torchState == TorchState.ON) }
        }
        session = Session(provider, camera, streams, controls, observer, torchObserver)
        camera.cameraInfo.torchState.observe(owner, torchObserver)
        camera.cameraInfo.cameraState.observe(owner, observer)
    }

    /** Rotation changes during a capture take effect only after its file has finalized. */
    fun setRotation(rotation: Int) {
        val settings = binding ?: return
        if (closed || rotation !in Surface.ROTATION_0..Surface.ROTATION_270) return
        binding = settings.copy(rotation = rotation)
        if (!state.value.busy) applyRotation()
    }

    private fun applyRotation() {
        val rotation = binding?.rotation ?: return
        try {
            session?.streams?.rotate(rotation)
        } catch (_: RuntimeException) {
            disconnect(CaptureError.UNSUPPORTED)
        }
    }

    /**
     * Supply a fresh path beneath filesDir. The callback runs exactly once on the main
     * thread, including refusals, camera disconnects and late native finalization.
     */
    fun capture(file: File, audio: Boolean, onResult: (CaptureResult) -> Unit) {
        val streams = session?.streams
        if (closed || !resumed || streams == null) {
            onResult(CaptureResult.Failure(file, state.value.error ?: CaptureError.CAMERA_UNAVAILABLE))
            return
        }
        val request = controller.begin(file, audio, conditions(), onResult) ?: return
        CaptureWriter(app, controller, streams, request, ::conditions) { metadata, failure ->
            if (failure == CaptureError.TIMEOUT || failure == CaptureError.FINALIZE_FAILED) {
                if (controller.current(request.session)) disconnect(failure)
            }
            val restore = resumePending && !closed && resumed
            resumePending = false
            val attached = controller.current(request.session)
            controller.complete(request, metadata, failure)
            if (closed || state.value.busy) return@CaptureWriter
            if (restore && state.value.phase == CapturePhase.IDLE) connect()
            else if (attached && controller.current(request.session)) applyRotation()
        }.start()
    }

    fun stop() = controller.stop()

    /** Tap coordinates are normalized in the unmirrored center-filled viewfinder. */
    fun focus(x: Float, y: Float, viewAspect: Float, lock: Boolean = false) {
        session?.controls?.focus(x, y, viewAspect, lock)
    }

    fun unlock() { session?.controls?.unlock() }
    fun zoom(ratio: Float) { session?.controls?.zoom(ratio) }
    fun exposure(index: Int) { session?.controls?.exposure(index) }
    fun torch(enabled: Boolean) { session?.controls?.torch(enabled) }
    fun flash(enabled: Boolean) { session?.controls?.flash(enabled) }

    private fun granted(permission: String) = app.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun micAllowed() = granted(Manifest.permission.RECORD_AUDIO) &&
        app.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)

    private fun conditions() = CaptureConditions(
        camera = granted(Manifest.permission.CAMERA),
        mic = micAllowed(),
        hot = (power?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE) >= PowerManager.THERMAL_STATUS_SEVERE,
        availableBytes = app.filesDir.usableSpace,
    )

    private fun disconnect(error: CaptureError? = null) {
        handler.removeCallbacks(openTimeout)
        controller.detach(error)
        val old = session ?: return
        session = null
        old.camera.cameraInfo.cameraState.removeObserver(old.observer)
        old.camera.cameraInfo.torchState.removeObserver(old.torchObserver)
        old.controls.release()
        old.streams.preview.setSurfaceProvider(null)
        old.provider.unbind(old.streams.preview, old.streams.output)
    }

    override fun close() {
        if (closed) return
        closed = true
        owner.lifecycle.removeObserver(this)
        binding = null
        resumePending = false
        disconnect()
    }
}
