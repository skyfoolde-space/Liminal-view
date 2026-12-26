package com.foundfootage.capture

import java.io.File

enum class Facing { REAR, FRONT }
enum class CaptureMode { VIDEO, PHOTO }
enum class CapturePhase { IDLE, BINDING, READY, STARTING, RECORDING, FINALIZING, ERROR }

enum class CaptureError(val message: String) {
    CAMERA_PERMISSION("Allow camera access to take photos or record video."),
    MIC_PERMISSION("Allow microphone access or choose silent video."),
    CAMERA_UNAVAILABLE("Camera unavailable. Try another lens or reopen the camera."),
    CAMERA_BUSY("Camera in use. Close other camera apps and try again."),
    UNSUPPORTED("This camera cannot provide this format. Try another lens or mode."),
    CONTROL_UNAVAILABLE("This control is unavailable in the current camera mode."),
    CONTROL_FAILED("The camera could not apply this setting. Try again."),
    FOCUS_FAILED("Focus did not settle. Try a brighter area with more detail."),
    BUSY("Wait for the current capture to finish."),
    LOW_STORAGE("Space is low. Free up storage before recording again."),
    THERMAL("The device is too warm. Let it cool before capturing again."),
    INTERRUPTED("Camera interrupted. Return to the camera to begin a new capture."),
    AUDIO_INTERRUPTED("Microphone interrupted. Check the sound before using this clip."),
    OUTPUT_UNAVAILABLE("Could not create a new source file. Check storage and try again."),
    FINALIZE_FAILED("Capture could not finish. Check storage and try again."),
    INVALID_SOURCE("Could not verify the source. Check storage and try again."),
    TIMEOUT("Camera did not respond. Reopen the camera and try again."),
}

data class Lens(val id: String, val facing: Facing, val focalLengthsMm: List<Float>)
data class StreamSize(val width: Int, val height: Int)

data class CapabilityReport(
    val rear: Boolean = false,
    val front: Boolean = false,
    val lenses: List<Lens> = emptyList(),
    val lensId: String? = null,
    val focus: Boolean = false,
    val meter: Boolean = false,
    val lock: Boolean = false,
    val flash: Boolean = false,
    val torch: Boolean = false,
    val audioAllowed: Boolean = false,
    val zoomRange: ClosedFloatingPointRange<Float> = 1f..1f,
    val exposureRange: IntRange = 0..0,
    val exposureStep: Float = 0f,
    val jpegSizes: List<StreamSize> = emptyList(),
    val videoSizes: List<StreamSize> = emptyList(),
    val frameRates: List<IntRange> = emptyList(),
    val whiteBalanceModes: List<Int> = emptyList(),
    val stabilizationModes: List<Int> = emptyList(),
    val negotiatedSize: StreamSize? = null,
)

data class CaptureState(
    val mode: CaptureMode = CaptureMode.VIDEO,
    val facing: Facing = Facing.REAR,
    val phase: CapturePhase = CapturePhase.IDLE,
    val capabilities: CapabilityReport = CapabilityReport(),
    val elapsedUs: Long = 0,
    val zoom: Float = 1f,
    val exposure: Int = 0,
    val torch: Boolean = false,
    val flash: Boolean = false,
    val locked: Boolean = false,
    val audio: Boolean = false,
    val availableBytes: Long = 0,
    val error: CaptureError? = null,
) {
    val busy get() = phase == CapturePhase.STARTING || phase == CapturePhase.RECORDING ||
        phase == CapturePhase.FINALIZING

    /** Budget for both a clean source and a derivative. Video estimate covers one minute. */
    val estimateBytes get() = if (mode == CaptureMode.VIDEO) 200_000_000L else 32_000_000L
}

sealed interface CaptureResult {
    val file: File

    /** A verified clean source only. A non-null reason describes an interrupted capture. */
    data class Success(
        override val file: File,
        val durationUs: Long,
        val hasAudio: Boolean,
        val reason: CaptureError?,
        val width: Int,
        val height: Int,
        val rotationDegrees: Int,
    ) : CaptureResult

    /** The path identifies the request. It need not exist and must never be auto-published. */
    data class Failure(override val file: File, val error: CaptureError) : CaptureResult
}

internal data class SourceMetadata(
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val durationUs: Long,
    val hasAudio: Boolean,
)
