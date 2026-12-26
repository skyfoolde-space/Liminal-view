package com.foundfootage.capture

import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.media.MediaRecorder
import android.util.Range
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.ExperimentalMirrorMode
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.MirrorMode
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.UseCase
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import java.util.Collections

/** Only individually selectable CameraX cameras are lenses. A zoom ratio is not a lens ID. */
@OptIn(ExperimentalCamera2Interop::class)
internal class CameraInventory(provider: ProcessCameraProvider) {
    private val entries = provider.availableCameraInfos.mapNotNull { info ->
        val facing = when (info.lensFacing) {
            CameraSelector.LENS_FACING_FRONT -> Facing.FRONT
            CameraSelector.LENS_FACING_BACK -> Facing.REAR
            else -> return@mapNotNull null
        }
        val camera2 = Camera2CameraInfo.from(info)
        val focalLengths = camera2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
        Lens(camera2.cameraId, facing, Collections.unmodifiableList(focalLengths?.toList().orEmpty())) to info
    }
    val available = CapabilityReport(
        rear = entries.any { it.first.facing == Facing.REAR },
        front = entries.any { it.first.facing == Facing.FRONT },
        lenses = Collections.unmodifiableList(entries.map { it.first }),
    )

    fun select(facing: Facing, lensId: String?): CameraInfo? =
        entries.firstOrNull { (lens, _) -> lens.facing == facing && (lensId == null || lens.id == lensId) }?.second

    fun report(info: CameraInfo, streams: CameraStreams, micAllowed: Boolean): CapabilityReport {
        val camera2 = Camera2CameraInfo.from(info)
        val configuration = camera2.getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val exposure = info.exposureState
        val zoom = info.zoomState.value
        val point = SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(0.5f, 0.5f)
        fun supported(flag: Int) = info.isFocusMeteringSupported(FocusMeteringAction.Builder(point, flag).build())
        val focus = supported(FocusMeteringAction.FLAG_AF) &&
            camera2.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
                ?.contains(CameraCharacteristics.CONTROL_AF_MODE_AUTO) == true
        val meter = supported(FocusMeteringAction.FLAG_AE)
        fun streamSizes(sizes: Array<Size>?) = Collections.unmodifiableList(
            sizes?.map { StreamSize(it.width, it.height) }.orEmpty(),
        )
        return available.copy(
            lensId = camera2.cameraId,
            focus = focus,
            meter = meter,
            lock = focus && meter &&
                camera2.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true,
            torch = info.hasFlashUnit() && streams.video != null,
            flash = info.hasFlashUnit() && streams.photo != null,
            audioAllowed = micAllowed,
            zoomRange = zoom?.let { it.minZoomRatio..it.maxZoomRatio } ?: (1f..1f),
            exposureRange = exposure.exposureCompensationRange.let { it.lower..it.upper },
            exposureStep = exposure.exposureCompensationStep.toFloat(),
            jpegSizes = streamSizes(configuration?.getOutputSizes(ImageFormat.JPEG)),
            videoSizes = streamSizes(configuration?.getOutputSizes(MediaRecorder::class.java)),
            frameRates = Collections.unmodifiableList(info.supportedFrameRateRanges.map { it.lower..it.upper }),
            whiteBalanceModes = Collections.unmodifiableList(
                camera2.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)?.toList().orEmpty(),
            ),
            stabilizationModes = Collections.unmodifiableList(
                camera2.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                    ?.toList().orEmpty(),
            ),
            negotiatedSize = streams.resolution()?.let { StreamSize(it.width, it.height) },
        )
    }
}

/**
 * Bind preview plus exactly one clean output. No ViewPort, CameraEffect or creative crop
 * belongs on these streams. Both target the same aspect before the GL viewfinder crop.
 */
@OptIn(ExperimentalMirrorMode::class)
internal class CameraStreams(info: CameraInfo, mode: CaptureMode, rotation: Int) {
    private val still = mode == CaptureMode.PHOTO
    private val aspect = if (still) AspectRatio.RATIO_4_3 else AspectRatio.RATIO_16_9
    private fun selector(size: Size) = ResolutionSelector.Builder()
        .setAspectRatioStrategy(AspectRatioStrategy(aspect, AspectRatioStrategy.FALLBACK_RULE_NONE))
        .setResolutionStrategy(ResolutionStrategy(size, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
        .build()

    val preview: Preview = Preview.Builder()
        .setResolutionSelector(selector(if (still) Size(1440, 1080) else Size(1920, 1080)))
        .setTargetRotation(rotation)
        .setMirrorMode(MirrorMode.MIRROR_MODE_OFF)
        .setDynamicRange(DynamicRange.SDR)
        .build()
    val photo: ImageCapture? = if (still) ImageCapture.Builder()
        .setResolutionSelector(selector(Size(1920, 1440)))
        .setOutputFormat(ImageCapture.OUTPUT_FORMAT_JPEG)
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
        .setTargetRotation(rotation)
        .build() else null
    val video: VideoCapture<Recorder>? = if (still) null else {
        val supported = Recorder.getVideoCapabilities(info).getSupportedQualities(DynamicRange.SDR)
        val options = listOf(Quality.FHD, Quality.HD).filter { it in supported }
        require(options.isNotEmpty())
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.fromOrderedList(options))
            .setAspectRatio(aspect)
            .setTargetVideoEncodingBitRate(12_000_000)
            .build()
        VideoCapture.Builder(recorder)
            .setTargetRotation(rotation)
            .setDynamicRange(DynamicRange.SDR)
            .setMirrorMode(MirrorMode.MIRROR_MODE_OFF)
            .apply {
                val target = Range(30, 30)
                if (target in info.supportedFrameRateRanges) setTargetFrameRate(target)
            }.build()
    }
    val output: UseCase get() = photo ?: checkNotNull(video)

    fun rotate(rotation: Int) {
        preview.targetRotation = rotation
        photo?.targetRotation = rotation
        video?.targetRotation = rotation
    }

    fun resolution() = (photo?.resolutionInfo ?: video?.resolutionInfo)?.resolution
}
