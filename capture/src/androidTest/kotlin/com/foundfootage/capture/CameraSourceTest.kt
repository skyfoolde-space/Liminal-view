package com.foundfootage.capture

import android.Manifest
import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.view.Surface
import android.widget.FrameLayout
import android.widget.TextView
import androidx.camera.view.PreviewView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Visible instrumented host. The library test APK has no application activity of its own. */
class CameraTestActivity : Activity(), LifecycleOwner {
    override val lifecycle = LifecycleRegistry(this)
    lateinit var preview: PreviewView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preview = PreviewView(this)
        setContentView(FrameLayout(this).apply {
            addView(preview)
            addView(TextView(context).apply {
                text = "Camera test · Photo and video capture in progress"
                setBackgroundColor(android.graphics.Color.BLACK)
                setTextColor(android.graphics.Color.WHITE)
            })
        })
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onStart() { super.onStart(); lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START) }
    override fun onResume() { super.onResume(); lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
    override fun onPause() { lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE); super.onPause() }
    override fun onStop() { lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_STOP); super.onStop() }
    override fun onDestroy() { lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY); super.onDestroy() }
}

@RunWith(AndroidJUnit4::class)
class CameraSourceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val folder = File(context.filesDir, "capture-test-" + UUID.randomUUID())
    private lateinit var camera: CameraXSource

    @Test fun verifiesJpegAndRejectsPartialSources() {
        val file = File.createTempFile("fixture", ".jpg", context.cacheDir)
        try {
            val image = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
            file.outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.JPEG, 95, it)) }
            image.recycle()
            val info = readSource(file, CaptureMode.PHOTO)!!
            assertEquals(320, info.width)
            assertEquals(240, info.height)
            assertNull(readSource(file, CaptureMode.VIDEO))
            RandomAccessFile(file, "rw").use { it.setLength(it.length() - 2) }
            assertNull(readSource(file, CaptureMode.PHOTO))
        } finally {
            file.delete()
        }
    }

    @Test fun cleanPhotoAndVideo() = withDevice(mic = true) {
        bind(CaptureMode.PHOTO)
        val photo = await(begin("still.jpg"))
        assertTrue(photo.width > 0 && photo.height > 0)
        assertFalse(photo.hasAudio)
        bind(CaptureMode.VIDEO)
        val pending = begin("clip.mp4", true)
        waitForDuration(60_000_000)
        instrumentation.runOnMainSync { camera.stop() }
        val video = await(pending)
        assertTrue(video.durationUs >= 59_000_000)
        assertTrue(video.hasAudio)
        assertTrue(photo.file.isFile && video.file.isFile)
        assertNull(video.reason)
    }

    @Test fun noMicStillCaptures() = withDevice {
        bind(CaptureMode.VIDEO)
        val pending = begin("silent.mp4")
        waitForDuration(2_000_000)
        instrumentation.runOnMainSync { camera.stop() }
        assertFalse(await(pending).hasAudio)
    }

    @Test fun supportedControlsAndExplicitRejections() = withDevice {
        bind(CaptureMode.VIDEO)
        val report = camera.state.value.capabilities
        assertTrue(report.lenses.any { it.id == report.lensId })
        assertTrue(report.negotiatedSize != null)
        instrumentation.runOnMainSync { camera.zoom(Float.NaN) }
        assertEquals(CaptureError.CONTROL_UNAVAILABLE, camera.state.value.error)
        if (report.zoomRange.endInclusive > 1f) {
            val ratio = minOf(2f, report.zoomRange.endInclusive)
            instrumentation.runOnMainSync { camera.zoom(ratio) }
            runBlocking { withTimeout(5_000) { camera.state.first { it.zoom == ratio } } }
        }
        if (report.exposureRange.last > 0) {
            instrumentation.runOnMainSync { camera.exposure(1) }
            runBlocking { withTimeout(5_000) { camera.state.first { it.exposure == 1 } } }
        }
        if (report.focus || report.meter) {
            instrumentation.runOnMainSync { camera.focus(0.5f, 0.5f, 3f / 4, report.lock) }
            if (report.lock) {
                runBlocking { withTimeout(10_000) { camera.state.first { it.locked || it.error != null } } }
                assertTrue(camera.state.value.error?.message, camera.state.value.locked)
                instrumentation.runOnMainSync { camera.unlock() }
                runBlocking { withTimeout(5_000) { camera.state.first { !it.locked } } }
            }
        }
        instrumentation.runOnMainSync { camera.flash(true) }
        assertFalse(camera.state.value.flash)
        assertEquals(CaptureError.CONTROL_UNAVAILABLE, camera.state.value.error)
    }

    @Test fun interruptionFinalizes() = withDevice { scenario ->
        bind(CaptureMode.VIDEO)
        val pending = begin("interrupted.mp4")
        waitForDuration(2_000_000)
        scenario.moveToState(Lifecycle.State.CREATED)
        val result = await(pending)
        assertEquals(CaptureError.INTERRUPTED, result.reason)
        assertEquals(CapturePhase.IDLE, camera.state.value.phase)
    }

    @Test fun lateFinalizeIgnored() = withDevice { scenario ->
        bind(CaptureMode.VIDEO)
        val pending = begin("first.mp4")
        waitForDuration(2_000_000)
        scenario.onActivity {
            camera.close()
            camera = CameraXSource(it, it, it.preview.surfaceProvider)
        }
        bind(CaptureMode.PHOTO)
        val photo = await(begin("next.jpg"))
        assertEquals(File(folder, "first.mp4"), await(pending).file)
        assertEquals(File(folder, "next.jpg"), photo.file)
        assertEquals(CaptureMode.PHOTO, camera.state.value.mode)
        assertEquals(CapturePhase.READY, camera.state.value.phase)
    }

    @Test fun rotateAndMirror() = withDevice {
        bind(CaptureMode.PHOTO)
        val directions = if (camera.state.value.capabilities.front) Facing.entries else listOf(Facing.REAR)
        for (facing in directions) {
            bind(CaptureMode.PHOTO, facing)
            val first = await(begin("upright-$facing.jpg"))
            instrumentation.runOnMainSync { camera.setRotation(Surface.ROTATION_90) }
            val next = await(begin("rotated-$facing.jpg"))
            val portrait = (first.width < first.height) xor (first.rotationDegrees % 180 != 0)
            val rotatedPortrait = (next.width < next.height) xor (next.rotationDegrees % 180 != 0)
            assertTrue(portrait != rotatedPortrait)
            // Mirrored EXIF orientations must be rejected by the unmirrored source validator.
            assertTrue(next.rotationDegrees in setOf(0, 90, 180, 270))
        }
    }

    private fun withDevice(mic: Boolean = false, block: (ActivityScenario<CameraTestActivity>) -> Unit) {
        // Running the generic regression suite must not unexpectedly record a room or its audio.
        assumeTrue(InstrumentationRegistry.getArguments().getString("captureFixture") == "authorized")
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.CAMERA)
        if (mic) instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.RECORD_AUDIO)
        ActivityScenario.launch(CameraTestActivity::class.java).use { scenario ->
            scenario.onActivity { camera = CameraXSource(it, it, it.preview.surfaceProvider) }
            try {
                block(scenario)
            } finally {
                instrumentation.runOnMainSync { camera.close() }
                if (!camera.state.value.busy) folder.deleteRecursively()
            }
        }
    }

    private fun bind(mode: CaptureMode, facing: Facing = Facing.REAR) {
        instrumentation.runOnMainSync { camera.bind(mode, facing, Surface.ROTATION_0) }
        val state = runBlocking { withTimeout(20_000) {
            camera.state.first { it.phase == CapturePhase.READY || it.phase == CapturePhase.ERROR }
        } }
        assertEquals(state.error?.message, CapturePhase.READY, state.phase)
    }

    private fun begin(name: String, audio: Boolean = false): CompletableDeferred<CaptureResult> {
        val pending = CompletableDeferred<CaptureResult>()
        instrumentation.runOnMainSync { camera.capture(File(folder, name), audio) { pending.complete(it) } }
        return pending
    }

    private fun waitForDuration(targetUs: Long) {
        val state = runBlocking { withTimeout(20_000 + targetUs / 1000) {
            camera.state.first { it.elapsedUs >= targetUs || !it.busy }
        } }
        assertEquals(state.error?.message, CapturePhase.RECORDING, state.phase)
    }

    private fun await(pending: CompletableDeferred<CaptureResult>): CaptureResult.Success {
        val result = runBlocking { withTimeout(40_000) { pending.await() } }
        assertTrue(result.toString(), result is CaptureResult.Success)
        return result as CaptureResult.Success
    }
}
