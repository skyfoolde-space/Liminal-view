package com.foundfootage.media

import android.graphics.Bitmap
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImportTimelineTest {
    @get:Rule val files = TemporaryFolder(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)

    @Test fun jpegOrientationAndPngAreDetectedFromTheData() = runBlocking {
        val jpeg = files.newFile("camera.tmp")
        val png = files.newFile("renamed.mp4")
        val chart = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        chart.eraseColor(Color.BLUE)
        jpeg.outputStream().use { check(chart.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        png.outputStream().use { check(chart.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        chart.recycle()
        ExifInterface(jpeg).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_TRANSVERSE.toString())
            saveAttributes()
        }
        val before = hash(jpeg)
        assertEquals(MediaInfo("image/jpeg", 80, 120, 90, true, 0, false), MediaInspector.inspect(jpeg))
        assertArrayEquals(before, hash(jpeg))
        assertEquals(MediaInfo("image/png", 120, 80, 0, false, 0, false), MediaInspector.inspect(png))
    }

    @Test fun unreadableFileFailsBeforeCreatingAnOutputFile() {
        val invalid = files.newFile("fake.mp4").apply { writeText("unrecognized") }
        val out = File(files.root, "never.mp4")
        assertThrows(MediaFailure::class.java) {
            runBlocking {
                VideoExporter.export(invalid, out, 960, 720, { _, _, _, _ -> error("Unexpected renderer") })
            }
        }
        assertEquals(false, out.exists())
        assertEquals("unrecognized", invalid.readText())
    }

    private fun hash(file: File): ByteArray = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
}
