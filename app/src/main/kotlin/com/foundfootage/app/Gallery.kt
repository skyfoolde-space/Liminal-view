package com.foundfootage.app

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns
import com.foundfootage.media.MediaFailure
import com.foundfootage.media.MediaInspector
import com.foundfootage.presets.CatalogImpl
import com.foundfootage.presets.PresetCodec
import com.foundfootage.projects.MediaKind
import com.foundfootage.projects.MediaProject
import com.foundfootage.projects.PublicationPort
import java.io.File
import java.io.IOException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** The repository invokes this port exclusively on its IO dispatcher. */
internal class Gallery(private val context: Context, private val catalog: CatalogImpl) : PublicationPort {
    private val resolver = context.contentResolver
    // Keep the job ID separate from the public item ID. Room tracks the former before insert.
    private val receipts = context.getSharedPreferences("export_receipts", Context.MODE_PRIVATE)

    override suspend fun validate(project: MediaProject, temp: File): Boolean {
        val edit = PresetCodec().decodeEdit(project.recipeJson, catalog)
        val actual = MediaInspector.inspect(temp, isImport = false)
        return edit.accepts(checkNotNull(project.info), actual)
    }

    private fun collection(kind: MediaKind): Uri = if (kind == MediaKind.VIDEO)
        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    else MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    private fun name(job: String, kind: MediaKind): String =
        "Found-$job." + if (kind == MediaKind.VIDEO) "mp4" else "jpg"

    private fun verify(uri: Uri, hash: String) {
        val actual = resolver.openInputStream(uri)?.use(::digestOf)
        if (actual != hash) throw MediaFailure("The public copy did not verify. The source is safe. Check storage.")
    }

    override suspend fun publish(jobId: String, project: MediaProject, temp: File): String {
        val video = project.kind == MediaKind.VIDEO
        val folder = if (video) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
        val values = ContentValues().apply {
            put(MediaColumns.DISPLAY_NAME, name(jobId, project.kind))
            put(MediaColumns.MIME_TYPE, if (video) "video/mp4" else "image/jpeg")
            put(MediaColumns.RELATIVE_PATH, "$folder/Found Footage")
            if (!project.imported) put(MediaColumns.DATE_TAKEN, project.createdAt)
            put(MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection(project.kind), values)
            ?: throw MediaFailure("Unable to create a gallery copy. Check storage.")
        val scope = currentCoroutineContext()
        // Persist the exact row before writing. A pending row is never accepted by recovery.
        check(receipts.edit().putString(jobId, uri.toString()).commit())
        val hash = temp.inputStream().use { input ->
            val output = resolver.openOutputStream(uri, "w") ?: throw IOException("Cannot open the gallery copy")
            output.use {
                copyLimited(input, output, temp.length(), { temp.usableSpace }) { scope.ensureActive() }
            }
        }
        verify(uri, hash)
        check(receipts.edit().putString(jobId + "_hash", hash).commit())
        scope.ensureActive()
        val visible = ContentValues().apply { put(MediaColumns.IS_PENDING, 0) }
        check(resolver.update(uri, visible, null, null) == 1)
        return find(jobId, project.kind) ?: throw MediaFailure("The gallery did not retain this export.")
    }

    /** A missing or changed receipt must never trigger automatic clean-source deletion. */
    @Suppress("DEPRECATION") // setIncludePending also works on Android 10
    override suspend fun find(jobId: String, kind: MediaKind): String? {
        val stored = receipts.getString(jobId, null)?.let(Uri::parse)
        val target = stored ?: collection(kind)
        val columns = arrayOf(MediaColumns._ID, MediaColumns.IS_PENDING, MediaColumns.OWNER_PACKAGE_NAME)
        val where = if (stored == null) MediaColumns.DISPLAY_NAME + " = ?" else null
        val arguments = if (stored == null) arrayOf(name(jobId, kind)) else null
        val cursor = resolver.query(MediaStore.setIncludePending(target), columns, where, arguments, null)
            ?: throw IOException("Cannot check the previous export")
        val (uri, pending) = cursor.use {
            if (!it.moveToFirst()) return null
            val current = ContentUris.withAppendedId(collection(kind), it.getLong(0))
            val pending = it.getInt(1) == 1
            check(it.getString(2) == context.packageName)
            check(!it.moveToNext() && (stored == null || stored == current))
            current to pending
        }
        if (pending) {
            // Only the unpublished row belonging to this interrupted job is disposable.
            check(resolver.delete(uri, MediaColumns.IS_PENDING + " = 1", null) == 1)
            return null
        }
        val hash = checkNotNull(receipts.getString(jobId + "_hash", null))
        verify(uri, hash)
        return uri.toString()
    }
}
