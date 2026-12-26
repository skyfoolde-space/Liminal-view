package com.foundfootage.capture

import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import java.io.File
import java.io.RandomAccessFile

/** Probe only after the native finalization event, off the main thread. Never modify the source. */
internal fun readSource(file: File, mode: CaptureMode): SourceMetadata? = try {
    if (!file.isFile || file.length() == 0L) null else when (mode) {
        CaptureMode.PHOTO -> jpegInfo(file)
        CaptureMode.VIDEO -> videoInfo(file)
    }
} catch (_: Exception) {
    null
}

private fun jpegInfo(file: File): SourceMetadata? {
    // BitmapFactory can decode a truncated JPEG. Also require the complete end marker.
    RandomAccessFile(file, "r").use {
        if (it.length() < 4 || it.readUnsignedShort() != 0xffd8) return null
        it.seek(it.length() - 2)
        if (it.readUnsignedShort() != 0xffd9) return null
    }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, options)
    val width = options.outWidth
    val height = options.outHeight
    if (width <= 0 || height <= 0 || options.outMimeType != "image/jpeg") return null
    options.inJustDecodeBounds = false
    options.inSampleSize = maxOf(1, maxOf(width, height) / 128)
    val sample = BitmapFactory.decodeFile(file.path, options) ?: return null
    sample.recycle()
    val rotation = when (ExifInterface(file.path).getAttributeInt(
        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL,
    )) {
        ExifInterface.ORIENTATION_NORMAL -> 0
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> return null
    }
    return SourceMetadata(width, height, rotation, 0, false)
}

private fun videoInfo(file: File): SourceMetadata? {
    val extractor = MediaExtractor()
    val metadata = try {
        extractor.setDataSource(file.path)
        var video: MediaFormat? = null
        var hasAudio = false
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (!mime.startsWith("video/") && !mime.startsWith("audio/")) continue
            extractor.selectTrack(i)
            extractor.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            val readable = extractor.sampleTrackIndex == i && extractor.sampleSize > 0
            extractor.unselectTrack(i)
            if (!readable) return null
            if (mime.startsWith("video/")) video = format else hasAudio = true
        }
        video ?: return null
        val width = video.getInteger(MediaFormat.KEY_WIDTH)
        val height = video.getInteger(MediaFormat.KEY_HEIGHT)
        val duration = video.getLong(MediaFormat.KEY_DURATION)
        val rotation = video.getInteger(MediaFormat.KEY_ROTATION, 0)
        if (width <= 0 || height <= 0 || duration <= 0 || rotation !in setOf(0, 90, 180, 270)) return null
        SourceMetadata(width, height, rotation, duration, hasAudio)
    } finally {
        extractor.release()
    }
    val probe = MediaMetadataRetriever()
    try {
        probe.setDataSource(file.path)
        if (probe.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) != "video/mp4") return null
        val frame = probe.getScaledFrameAtTime(
            0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 64, 64,
        ) ?: return null
        frame.recycle()
    } finally {
        probe.release()
    }
    return metadata
}
