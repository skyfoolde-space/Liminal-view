package com.foundfootage.capture

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.VideoRecordEvent
import androidx.camera.video.VideoRecordEvent.Finalize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

/** Lives through unbinding. Only this request's callback can consume its own file. */
internal class CaptureWriter(
    private val context: Context,
    private val controller: CaptureController,
    private val streams: CameraStreams,
    private val request: PendingCapture,
    private val conditions: () -> CaptureConditions,
    private val complete: (SourceMetadata?, CaptureError?) -> Unit,
) {
    private val main = context.mainExecutor
    private val io = Dispatchers.IO.asExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private val active get() = controller.active === request
    private val phase get() = controller.state.value.phase
    private var bytesRecorded = 0L
    private var validating = false
    private var lastProgress = SystemClock.elapsedRealtime()
    private val monitor = object : Runnable {
        override fun run() {
            if (!active) return
            if (SystemClock.elapsedRealtime() - lastProgress >= 30_000L) {
                controller.stop(CaptureError.TIMEOUT)
                finish(null, CaptureError.TIMEOUT)
                return
            }
            if (request.mode == CaptureMode.VIDEO && phase != CapturePhase.FINALIZING) {
                controller.checkSafety(request, conditions(), bytesRecorded)
            }
            if (active) handler.postDelayed(this, 1000)
        }
    }

    fun start() {
        handler.postDelayed(monitor, 1000)
        io.execute {
            val reserved = reserveDestination(context.filesDir, request.file)
            main.execute {
                if (!active) return@execute
                if (phase != CapturePhase.STARTING || !controller.current(request.session)) {
                    finish(null, request.reason ?: CaptureError.INTERRUPTED)
                    return@execute
                }
                if (!reserved) {
                    finish(null, CaptureError.OUTPUT_UNAVAILABLE)
                    return@execute
                }
                val check = conditions()
                val blocked = check.blocked(request.audio, controller.state.value.estimateBytes)
                if (blocked != null) {
                    finish(null, blocked)
                    return@execute
                }
                try {
                    when (request.mode) {
                        CaptureMode.PHOTO -> takePhoto()
                        CaptureMode.VIDEO -> startVideo(check.availableBytes)
                    }
                } catch (_: SecurityException) {
                    finish(null, if (request.audio) CaptureError.MIC_PERMISSION else CaptureError.CAMERA_PERMISSION)
                } catch (_: RuntimeException) {
                    finish(null, CaptureError.FINALIZE_FAILED)
                }
            }
        }
    }

    private fun takePhoto() {
        val options = ImageCapture.OutputFileOptions.Builder(request.file)
            .setMetadata(ImageCapture.Metadata().apply { isReversedHorizontal = false })
            .build()
        checkNotNull(streams.photo).takePicture(options, main, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) = validate(null)
            override fun onError(exception: ImageCaptureException) {
                val error = when (exception.imageCaptureError) {
                    ImageCapture.ERROR_FILE_IO -> CaptureError.OUTPUT_UNAVAILABLE
                    ImageCapture.ERROR_CAMERA_CLOSED -> CaptureError.INTERRUPTED
                    else -> CaptureError.FINALIZE_FAILED
                }
                finish(null, error)
            }
        })
    }

    private fun startVideo(availableBytes: Long) {
        val options = FileOutputOptions.Builder(request.file)
            .setFileSizeLimit((availableBytes - SPACE_RESERVE) / 2)
            .build()
        val pending = checkNotNull(streams.video).output.prepareRecording(context, options)
        if (request.audio) {
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                throw SecurityException()
            }
            pending.withAudioEnabled()
        }
        val recording = pending.start(main, ::onVideoEvent)
        request.stopVideo = {
            lastProgress = SystemClock.elapsedRealtime()
            try {
                recording.stop()
            } catch (_: RuntimeException) {
                // The owner releases the camera before returning a terminal error.
                main.execute { finish(null, CaptureError.FINALIZE_FAILED) }
            }
        }
    }

    private fun onVideoEvent(event: VideoRecordEvent) {
        if (!active || validating) return
        val stats = event.recordingStats
        if (event is Finalize) {
            request.stopVideo = null
            val audioError = if (request.audio && stats.audioStats.hasError()) CaptureError.AUDIO_INTERRUPTED else null
            when (event.error) {
                Finalize.ERROR_NONE -> validate(audioError)
                Finalize.ERROR_FILE_SIZE_LIMIT_REACHED, Finalize.ERROR_INSUFFICIENT_STORAGE ->
                    validate(CaptureError.LOW_STORAGE)
                Finalize.ERROR_SOURCE_INACTIVE -> validate(CaptureError.INTERRUPTED)
                Finalize.ERROR_INVALID_OUTPUT_OPTIONS -> finish(null, CaptureError.OUTPUT_UNAVAILABLE)
                else -> finish(null, CaptureError.FINALIZE_FAILED)
            }
        } else if (phase != CapturePhase.FINALIZING) {
            if (event is VideoRecordEvent.Start || stats.numBytesRecorded > bytesRecorded) {
                lastProgress = SystemClock.elapsedRealtime()
            }
            bytesRecorded = stats.numBytesRecorded
            controller.recording(request, stats.recordedDurationNanos / 1000)
            if (request.audio && stats.audioStats.hasError()) controller.stop(CaptureError.AUDIO_INTERRUPTED)
        }
    }

    private fun validate(reason: CaptureError?) {
        if (!active || validating) return
        validating = true
        lastProgress = SystemClock.elapsedRealtime()
        controller.stop(reason)
        if (request.reason == null) request.reason = reason
        io.execute {
            val metadata = readSource(request.file, request.mode)
            main.execute { finish(metadata, if (metadata == null) reason ?: CaptureError.INVALID_SOURCE else null) }
        }
    }

    private fun finish(metadata: SourceMetadata?, failure: CaptureError?) {
        if (!active) return
        handler.removeCallbacks(monitor)
        complete(metadata, failure)
    }
}
