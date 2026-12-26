package com.foundfootage.capture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureControllerTest {
    private val controller = CaptureController()
    private val state get() = controller.state.value
    private val results = mutableListOf<CaptureResult>()
    private val first = File("first.mp4")
    private val second = File("second.mp4")
    private val normal = CaptureConditions(camera = true, mic = true, hot = false, availableBytes = 500_000_000)
    private val video = SourceMetadata(1920, 1080, 90, 1_000_000, true)

    private fun open(mode: CaptureMode = CaptureMode.VIDEO, facing: Facing = Facing.REAR): Long {
        val token = controller.binding(mode, facing, true)!!
        controller.ready(token, CapabilityReport(audioAllowed = true, rear = true, front = true))
        return token
    }

    private fun begin(file: File = first, audio: Boolean = true, conditions: CaptureConditions = normal) =
        controller.begin(file, audio, conditions, results::add)

    @Test fun deniedCameraBlocks() {
        assertNull(controller.binding(CaptureMode.VIDEO, Facing.REAR, false))
        assertEquals(CapturePhase.ERROR, state.phase)
        assertEquals(CaptureError.CAMERA_PERMISSION, state.error)
        assertNull(begin(conditions = normal.copy(camera = false)))
        assertEquals(CaptureResult.Failure(first, CaptureError.CAMERA_PERMISSION), results.single())
    }

    @Test fun deniedMicAllowsSilent() {
        open()
        val noMic = normal.copy(mic = false)
        assertNull(begin(conditions = noMic))
        assertEquals(CaptureResult.Failure(first, CaptureError.MIC_PERMISSION), results.single())
        val request = begin(second, audio = false, conditions = noMic)!!
        assertFalse(request.audio)
        assertFalse(state.audio)
        assertEquals(CapturePhase.STARTING, state.phase)
        controller.complete(request, video.copy(hasAudio = false))
        assertFalse((results.last() as CaptureResult.Success).hasAudio)
    }

    @Test fun photosNeverOpenAMicrophone() {
        open(CaptureMode.PHOTO)
        val request = begin(audio = true, conditions = normal.copy(mic = false))!!
        assertFalse(request.audio)
        controller.complete(request, SourceMetadata(1920, 1440, 0, 0, false))
        assertEquals(CapturePhase.READY, state.phase)
    }

    @Test fun noTorchUnavailable() {
        open()
        assertFalse(controller.allowControl(state.capabilities.torch))
        assertFalse(state.torch)
        assertEquals(CaptureError.CONTROL_UNAVAILABLE, state.error)
        assertEquals(CapturePhase.READY, state.phase)
    }

    @Test fun duplicateStopIgnoredAndRestartBlockedUntilFinalized() {
        open()
        val request = begin()!!
        var stops = 0
        request.stopVideo = { stops++ }
        controller.recording(request, 123_000)
        assertEquals(CapturePhase.RECORDING, state.phase)
        controller.stop()
        controller.stop()
        controller.recording(request, 100_000)
        assertEquals(1, stops)
        assertEquals(123_000L, state.elapsedUs)
        assertEquals(CapturePhase.FINALIZING, state.phase)
        assertNull(begin(second))
        assertEquals(CaptureResult.Failure(second, CaptureError.BUSY), results.single())
        controller.complete(request, video)
        assertEquals(first, (results.last() as CaptureResult.Success).file)
        assertFalse(state.busy)
        assertEquals(second, begin(second)!!.file)
    }

    @Test fun freezeCameraSettingsOnStart() {
        open()
        val request = begin()!!
        assertNull(controller.binding(CaptureMode.PHOTO, Facing.FRONT, true))
        assertEquals(CaptureMode.VIDEO, request.mode)
        assertEquals(Facing.REAR, request.facing)
        assertEquals(Facing.REAR, state.facing)
        assertTrue(request.audio)
        assertTrue(state.busy)
    }

    @Test fun lowStorageBlocks() {
        open()
        assertNull(begin(conditions = normal.copy(availableBytes = 1)))
        assertEquals(CaptureError.LOW_STORAGE, state.error)
        assertEquals(CaptureResult.Failure(first, CaptureError.LOW_STORAGE), results.single())
        assertTrue(state.estimateBytes > 1)
        assertFalse(state.busy)
    }

    @Test fun heatBlocksAndResumesWhenCool() {
        open()
        assertNull(begin(conditions = normal.copy(hot = true)))
        assertEquals(CaptureError.THERMAL, state.error)
        assertFalse(state.busy)
        assertTrue(begin(second) != null)
        assertNull(state.error)
    }

    @Test fun pressureStopsWithRoomForDerivativeAndKeepsValidSource() {
        open()
        val request = begin()!!
        controller.recording(request, 1_000_000)
        controller.checkSafety(request, normal.copy(availableBytes = 100_000_000), 90_000_000)
        assertEquals(CapturePhase.FINALIZING, state.phase)
        controller.complete(request, video)
        val result = results.single() as CaptureResult.Success
        assertEquals(CaptureError.LOW_STORAGE, result.reason)
        assertEquals(first, result.file)
    }

    @Test fun backgroundStopsAndDeliversAfterDetach() {
        val token = open()
        val request = begin()!!
        var stops = 0
        request.stopVideo = { stops++ }
        controller.recording(request, 1_200_000)
        controller.detach()
        assertEquals(1, stops)
        assertFalse(controller.current(token))
        assertEquals(CapturePhase.FINALIZING, state.phase)
        controller.complete(request, video)
        assertEquals(CapturePhase.IDLE, state.phase)
        assertEquals(CaptureError.INTERRUPTED, (results.single() as CaptureResult.Success).reason)
    }

    @Test fun lateFinalizeIgnored() {
        val old = open()
        val request = begin()!!
        controller.detach()
        controller.complete(request, null, CaptureError.FINALIZE_FAILED)
        open(facing = Facing.FRONT)
        val next = begin(second)!!
        controller.recording(next, 120_000)
        controller.ready(old, CapabilityReport())
        controller.complete(request, video)
        controller.recording(request, 8_000_000)
        assertEquals(CapturePhase.RECORDING, state.phase)
        assertEquals(120_000L, state.elapsedUs)
        assertEquals(Facing.FRONT, state.facing)
        assertEquals(CaptureResult.Failure(first, CaptureError.FINALIZE_FAILED), results.single())
        controller.complete(next, video)
        assertEquals(second, (results.last() as CaptureResult.Success).file)
    }

    @Test fun missingMetadataNeverReportsSuccess() {
        open()
        controller.complete(begin()!!, null)
        assertEquals(CaptureResult.Failure(first, CaptureError.INVALID_SOURCE), results.single())
    }

    @Test fun missingRequestedAudioReportedAndUnexpectedAudioFails() {
        open()
        controller.complete(begin()!!, video.copy(hasAudio = false))
        assertEquals(CaptureError.AUDIO_INTERRUPTED, (results.single() as CaptureResult.Success).reason)
        controller.complete(begin(second, audio = false)!!, video)
        assertEquals(CaptureResult.Failure(second, CaptureError.INVALID_SOURCE), results.last())
    }

    @Test fun cameraErrorsContainReadableRecoveryWithoutDecorativeSlashes() {
        CaptureError.entries.forEach {
            assertTrue(it.message.isNotBlank())
            assertFalse(it.message.any { mark -> mark in "/\\∕⁄／" })
        }
    }
}
