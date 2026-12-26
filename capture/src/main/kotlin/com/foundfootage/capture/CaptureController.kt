package com.foundfootage.capture

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal const val SPACE_RESERVE = 64_000_000L

internal data class CaptureConditions(
    val camera: Boolean,
    val mic: Boolean,
    val hot: Boolean,
    val availableBytes: Long,
) {
    fun blocked(audio: Boolean, budget: Long): CaptureError? = when {
        !camera -> CaptureError.CAMERA_PERMISSION
        audio && !mic -> CaptureError.MIC_PERMISSION
        hot -> CaptureError.THERMAL
        availableBytes - SPACE_RESERVE < budget -> CaptureError.LOW_STORAGE
        else -> null
    }
}

internal class PendingCapture(
    val session: Long,
    val file: File,
    val mode: CaptureMode,
    val facing: Facing,
    val audio: Boolean,
    val deliver: (CaptureResult) -> Unit,
) {
    var stopVideo: (() -> Unit)? = null
    var reason: CaptureError? = null
}

/**
 * Single-thread state machine. A session belongs to a preview binding, while a capture
 * belongs to its destination and callback until completion, even after the binding dies.
 */
internal class CaptureController {
    private val changes = MutableStateFlow(CaptureState())
    val state = changes.asStateFlow()
    private var generation = 0L
    var active: PendingCapture? = null
        private set
    private val value get() = changes.value

    fun current(session: Long) = generation == session

    fun binding(mode: CaptureMode, facing: Facing, cameraAllowed: Boolean): Long? {
        if (active != null) return null
        generation++
        changes.value = CaptureState(
            mode, facing,
            phase = if (cameraAllowed) CapturePhase.BINDING else CapturePhase.ERROR,
            error = if (cameraAllowed) null else CaptureError.CAMERA_PERMISSION,
        )
        return generation.takeIf { cameraAllowed }
    }

    fun ready(session: Long, capabilities: CapabilityReport) {
        if (current(session) && value.phase == CapturePhase.BINDING) {
            changes.value = value.copy(phase = CapturePhase.READY, capabilities = capabilities, error = null)
        }
    }

    fun update(change: CaptureState.() -> CaptureState) {
        changes.value = value.change()
    }

    fun allowControl(supported: Boolean): Boolean {
        val allowed = supported && (value.phase == CapturePhase.READY || value.phase == CapturePhase.RECORDING)
        if (!allowed && value.phase != CapturePhase.ERROR) {
            changes.value = value.copy(error = CaptureError.CONTROL_UNAVAILABLE)
        }
        return allowed
    }

    fun begin(
        file: File,
        audio: Boolean,
        conditions: CaptureConditions,
        deliver: (CaptureResult) -> Unit,
    ): PendingCapture? {
        val withAudio = audio && value.mode == CaptureMode.VIDEO
        val failure = when {
            active != null -> CaptureError.BUSY
            value.phase != CapturePhase.READY -> value.error ?: CaptureError.CAMERA_UNAVAILABLE
            else -> conditions.blocked(withAudio, value.estimateBytes)
        }
        if (failure != null) {
            if (active == null) changes.value = value.copy(error = failure)
            deliver(CaptureResult.Failure(file, failure))
            return null
        }
        val request = PendingCapture(generation, file, value.mode, value.facing, withAudio, deliver)
        active = request
        changes.value = value.copy(
            phase = CapturePhase.STARTING, elapsedUs = 0, audio = withAudio,
            error = null, availableBytes = conditions.availableBytes,
        )
        return request
    }

    fun recording(request: PendingCapture, elapsedUs: Long) {
        if (active === request && current(request.session) && value.phase != CapturePhase.FINALIZING) {
            changes.value = value.copy(phase = CapturePhase.RECORDING, elapsedUs = maxOf(value.elapsedUs, elapsedUs))
        }
    }

    fun checkSafety(request: PendingCapture, conditions: CaptureConditions, bytesRecorded: Long) {
        if (active !== request || !current(request.session) || value.phase == CapturePhase.FINALIZING) return
        changes.value = value.copy(availableBytes = conditions.availableBytes)
        conditions.blocked(request.audio, bytesRecorded)?.let { stop(it) }
    }

    fun stop(reason: CaptureError? = null) {
        val request = active ?: return
        if (value.phase == CapturePhase.FINALIZING) return
        request.reason = reason
        changes.value = value.copy(phase = CapturePhase.FINALIZING, error = reason)
        request.stopVideo?.invoke()
    }

    fun detach(error: CaptureError? = null) {
        generation++
        stop(error ?: CaptureError.INTERRUPTED)
        changes.value = value.copy(
            phase = when {
                active != null -> CapturePhase.FINALIZING
                error != null -> CapturePhase.ERROR
                else -> CapturePhase.IDLE
            },
            torch = false, flash = false, locked = false, error = error,
        )
    }

    fun complete(request: PendingCapture, metadata: SourceMetadata?, failure: CaptureError? = null) {
        if (active !== request) return
        active = null
        request.stopVideo = null
        val result = when {
            failure != null -> CaptureResult.Failure(request.file, failure)
            metadata == null || (!request.audio && metadata.hasAudio) ->
                CaptureResult.Failure(request.file, CaptureError.INVALID_SOURCE)
            else -> CaptureResult.Success(
                request.file, metadata.durationUs, metadata.hasAudio,
                request.reason ?: if (request.audio && !metadata.hasAudio) CaptureError.AUDIO_INTERRUPTED else null,
                metadata.width, metadata.height, metadata.rotationDegrees,
            )
        }
        val attached = current(request.session)
        changes.value = value.copy(
            phase = when {
                attached -> CapturePhase.READY
                value.error != null -> CapturePhase.ERROR
                else -> CapturePhase.IDLE
            },
            error = if (!attached) value.error else when (result) {
                is CaptureResult.Failure -> result.error
                is CaptureResult.Success -> result.reason
            },
            audio = false,
            elapsedUs = 0,
        )
        request.deliver(result)
    }
}
