package com.foundfootage.app

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Color
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.Looper
import org.robolectric.Shadows.shadowOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.foundfootage.projects.ProjectState
import com.foundfootage.render_core.Aspect
import com.foundfootage.render_core.Tier
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implements
import org.robolectric.annotation.Implementation
import org.robolectric.shadows.ShadowContentResolver

// The Linux native graphics runtime cannot open Android file descriptors. Adapt
// this entry point only. The real PNG bytes still pass through the native decoder.
@Implements(ImageDecoder::class, callNativeMethodsByDefault = true)
class HostImageFile {
    companion object {
        @JvmStatic @Implementation
        fun createSource(file: File): ImageDecoder.Source =
            ImageDecoder.createSource(java.nio.ByteBuffer.wrap(file.readBytes()))
    }
}

/** The provider only exposes the test's own immutable file. Room and image decoding are real. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-420dpi", shadows = [HostImageFile::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private class LocalDocument(val file: File) : ContentProvider() {
        override fun onCreate() = true
        override fun getType(uri: Uri) = "image/png"
        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            check(mode == "r")
            return ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY)
        }
        override fun insert(uri: Uri, values: ContentValues?): Uri = error("Read only")
        override fun delete(uri: Uri, where: String?, args: Array<out String>?): Int = error("Read only")
        override fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<out String>?): Int =
            error("Read only")
        override fun query(uri: Uri, columns: Array<out String>?, where: String?, args: Array<out String>?,
                           order: String?): Cursor? = null
    }

    // IO completions return through Android's main Handler, outside the Compose frame clock.
    private fun awaitCallbacks(ready: () -> Boolean) {
        compose.waitUntil(12_000) {
            shadowOf(Looper.getMainLooper()).idle()
            ready()
        }
    }

    @Test fun importedPngSurvivesPickerLossEditingDeferredReopenAndPrivateDeletion() {
        val app = compose.activity.application
        val model = compose.runOnIdle { ViewModelProvider(compose.activity)[InstrumentModel::class.java] }
        awaitCallbacks { model.ready }
        val source = File(app.cacheDir,"fixture.png")
        val image = Bitmap.createBitmap(120,160,Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.rgb(122,146,188))
        source.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG,100,it)) }
        image.recycle()
        val digest = source.inputStream().use(::digestOf)
        val decoded = kotlinx.coroutines.runBlocking { com.foundfootage.media.MediaInspector.inspect(source) }
        assertEquals("image/png", decoded.mime)
        val authority = "com.foundfootage.fixture"
        val document = LocalDocument(source)
        document.attachInfo(app,ProviderInfo().apply { this.authority = authority })
        ShadowContentResolver.registerProviderInternal(authority,document)
        compose.runOnIdle { model.import(Uri.parse("content://$authority/chart")) }
        awaitCallbacks { !model.busy }
        val project = compose.runOnIdle {
            assertEquals(model.message,Page.STUDIO,model.page)
            checkNotNull(model.studio)
        }
        val original = checkNotNull(project.source)
        assertNotEquals(source,original)
        assertEquals(digest,original.inputStream().use(::digestOf))
        assertTrue(project.imported && project.retainSource)
        assertEquals(120,project.info?.width)
        assertEquals(160,project.info?.height)
        compose.onNodeWithText("Crop").performClick()
        compose.onNodeWithText("16:9").performClick()
        compose.onNodeWithText("SD").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Undo").performClick()
        compose.runOnIdle { assertEquals(Tier.HD,model.edit.tier) }
        compose.onNodeWithText("Redo").performClick()
        compose.onNodeWithText("Defer").performClick()
        awaitCallbacks {
            !model.busy && model.archive.value.firstOrNull { it.id == project.id }?.state == ProjectState.DEFERRED
        }
        compose.onNodeWithText("Archive").performClick()
        // Archive decodes frozen recipe names off the UI thread after the Room
        // row arrives. Wait for that specific row before operating the control.
        awaitCallbacks {
            model.page == Page.ARCHIVE &&
                compose.onAllNodesWithText("Hi8 Field Camera").fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithText("Hi8 Field Camera").performClick()
        awaitCallbacks { !model.busy }
        compose.runOnIdle {
            assertEquals(Page.STUDIO,model.page)
            assertEquals(Aspect.SIXTEEN_NINE,model.edit.selection.aspect)
            assertEquals(Tier.SD,model.edit.tier)
        }
        assertEquals(digest,original.inputStream().use(::digestOf))
        compose.onNodeWithText("Archive").performClick()
        awaitCallbacks { !model.busy }
        compose.onNodeWithContentDescription("Manage item").performClick()
        compose.onNodeWithText("Delete source").performClick()
        compose.onNodeWithText("Delete").performClick()
        awaitCallbacks { !model.busy }
        assertFalse(original.exists())
        assertEquals(digest,source.inputStream().use(::digestOf))
    }
}
