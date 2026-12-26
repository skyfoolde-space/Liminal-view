package com.foundfootage.app

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns
import androidx.test.core.app.ApplicationProvider
import com.foundfootage.media.MediaFailure
import com.foundfootage.projects.*
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

/** Exercise the real publication port with a private test provider and physical file I/O.
 * No public item is created. The platform MediaStore still needs a connected test. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GalleryTest {
    private val app: FoundFootage get() = ApplicationProvider.getApplicationContext()
    private lateinit var provider: PrivateGallery
    private lateinit var gallery: Gallery
    private lateinit var source: File
    private val job = UUID.randomUUID().toString()
    private val item = MediaProject("fixture", MediaKind.PHOTO, 1234, false, true,"{}",ProjectState.RENDERING,
        null,MediaInfo(20,30),emptyList(),null,.9f)

    @Before fun install() {
        provider = PrivateGallery(File(app.cacheDir,"public.jpg"))
        provider.attachInfo(app,ProviderInfo().apply { authority = MediaStore.AUTHORITY })
        ShadowContentResolver.registerProviderInternal(MediaStore.AUTHORITY,provider)
        gallery = Gallery(app,app.catalog)
        source = File(app.cacheDir,"render.jpg").apply { writeBytes(ByteArray(250_000) { it.toByte() }) }
    }

    @Test fun publishRecoversTheExactReceiptAndRejectsLaterSubstitution() = runBlocking {
        val address = gallery.publish(job,item,source)
        assertFalse(provider.pending)
        assertEquals(1,provider.published)
        assertEquals(address,gallery.find(job,item.kind))
        assertEquals(1,provider.published)
        assertArrayEquals(source.readBytes(),provider.copy.readBytes())
        provider.copy.writeBytes(ByteArray(source.length().toInt()))
        assertThrows(MediaFailure::class.java) { runBlocking { gallery.find(job,item.kind) } }
        assertTrue(provider.copy.exists())
        Unit
    }

    @Test fun interruptedWriteStaysPrivateAndReconciliationDiscardsOnlyThePendingRow() = runBlocking {
        provider.truncate = true
        assertThrows(MediaFailure::class.java) { runBlocking { gallery.publish(job,item,source) } }
        assertTrue(provider.pending)
        assertEquals(0,provider.published)
        assertNull(gallery.find(job,item.kind))
        assertFalse(provider.copy.exists())
        assertTrue(source.exists())
    }

    private class PrivateGallery(val copy: File) : ContentProvider() {
        var pending = false
        var published = 0
        var truncate = false
        override fun onCreate() = true
        override fun getType(uri: Uri) = "image/jpeg"
        override fun insert(uri: Uri, values: ContentValues?): Uri {
            check(values?.getAsInteger(MediaColumns.IS_PENDING) == 1)
            pending = true
            return ContentUris.withAppendedId(uri,1)
        }

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            if (mode == "r" && truncate) copy.writeBytes(byteArrayOf(1,2,3))
            return ParcelFileDescriptor.open(copy,ParcelFileDescriptor.parseMode(mode))
        }

        override fun query(uri: Uri, columns: Array<out String>?, where: String?, args: Array<out String>?,
                           order: String?): MatrixCursor = MatrixCursor(columns!!).apply {
            if (copy.exists()) addRow(arrayOf(1, if (pending) 1 else 0, context!!.packageName))
        }

        override fun delete(uri: Uri, where: String?, args: Array<out String>?): Int {
            check(pending && where == MediaColumns.IS_PENDING + " = 1")
            return if (copy.delete()) 1 else 0
        }

        override fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<out String>?): Int {
            check(pending && values?.getAsInteger(MediaColumns.IS_PENDING) == 0)
            published++
            pending = false
            return 1
        }
    }
}
