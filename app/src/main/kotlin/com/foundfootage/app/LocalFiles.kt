package com.foundfootage.app

import android.content.Context
import android.net.Uri
import com.foundfootage.media.MediaFailure
import com.foundfootage.media.MediaInspector
import com.foundfootage.presets.Edit
import com.foundfootage.projects.*
import com.foundfootage.render_core.AudioMode
import com.foundfootage.render_core.Size
import com.foundfootage.render_core.outputSize
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlin.math.abs
import kotlinx.coroutines.*

internal const val IMPORT_LIMIT = 2_147_483_648L
private const val RESERVE = 64_000_000L

internal fun Edit.output(input: MediaInfo): Size =
    outputSize(recipe.aspect, tier, input.height > input.width)

internal fun Edit.accepts(input: MediaInfo, actual: com.foundfootage.media.MediaInfo): Boolean {
    val size = output(input)
    if (actual.width != size.width || actual.height != size.height || actual.rotationDegrees != 0 ||
        actual.mirrored) return false
    if (input.durationUs == 0L) return actual.mime == "image/jpeg"
    val audio = input.hasAudio && recipe.audio.mode != AudioMode.MUTE
    return actual.isVideo && audio == actual.hasAudio &&
        abs(actual.durationUs - (trim?.durationUs ?: input.durationUs)) <= 34_334
}

internal fun com.foundfootage.media.MediaInfo.toProjectInfo() =
    MediaInfo(width, height, durationUs, hasAudio, rotationDegrees)

/** Count bytes even for a provider with no reported size. A short write never gets published. */
internal fun copyLimited(
    input: InputStream,
    output: OutputStream?,
    maximum: Long,
    available: () -> Long,
    checkActive: () -> Unit = {},
): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = ByteArray(128 * 1024)
    var count = 0L
    var nextCheck = 0L
    while (true) {
        checkActive()
        val read = input.read(bytes)
        if (read < 0) break
        if (read == 0) throw MediaFailure("The file provider stopped responding.")
        if (read > maximum - count) throw MediaFailure("This file exceeds the size limit. Choose a smaller copy.")
        if (count >= nextCheck) {
            if (available() < RESERVE + read) throw MediaFailure("Free space on this device and try again.")
            nextCheck = count + 1_048_576
        }
        output?.write(bytes, 0, read)
        digest.update(bytes, 0, read)
        count += read
    }
    if (count == 0L) throw MediaFailure("This file is empty. Choose another copy.")
    return digest.digest().joinToString("") { "%02x".format(it) }
}

internal fun digestOf(input: InputStream) =
    copyLimited(input, null, Long.MAX_VALUE, { Long.MAX_VALUE })

/** Only a fully validated private copy is promoted to an editable source. */
internal suspend fun importMedia(context: Context, repository: ProjectRepository, uri: Uri,
                                 json: String): MediaProject = withContext(Dispatchers.IO) {
    require(uri.scheme == "content")
    val staging = File.createTempFile("pick-", ".part", context.cacheDir)
    try {
        val asset = context.contentResolver.openAssetFileDescriptor(uri, "r")
            ?: throw MediaFailure("This file is unavailable. Choose a local copy.")
        asset.use { handle ->
            val length = handle.length
            if (length > IMPORT_LIMIT) throw MediaFailure("Choose a file no larger than 2 GiB.")
            if (length > staging.usableSpace - RESERVE) throw MediaFailure("Free space for a private source copy.")
            handle.createInputStream().use { input ->
                staging.outputStream().use { output ->
                    copyLimited(input, output, IMPORT_LIMIT, { staging.usableSpace }) { ensureActive() }
                    output.fd.sync()
                }
            }
            if (length >= 0 && length != staging.length()) throw MediaFailure("The copy was incomplete. Try again.")
        }
        val info = MediaInspector.inspect(staging)
        val kind = if (info.isVideo) MediaKind.VIDEO else MediaKind.PHOTO
        val target = repository.begin(kind, json, retainSource = true, imported = true)
        try {
            repository.finalizing(target.id)
            Files.move(staging.toPath(), target.file.toPath(), StandardCopyOption.ATOMIC_MOVE)
            repository.complete(target.id, info.toProjectInfo())
        } catch (error: Throwable) {
            withContext(NonCancellable) { repository.failCapture(target.id) }
            throw error
        }
    } finally { staging.delete() }
}
