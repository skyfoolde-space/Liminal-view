package com.foundfootage.media

import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

object MediaInspector {
    /** Inspect a local copy. Set isImport to false only for owned captures and derivatives. */
    suspend fun inspect(source: File, isImport: Boolean = true): MediaInfo = withContext(Dispatchers.IO) {
        mediaOperation("Unable to open this file. Try a JPEG, PNG or SDR H.264 MP4 copy.") {
            if (!source.isFile || source.length() == 0L) throw MediaFailure("This file is missing or empty.")
            val still = source.inputStream().buffered().use {
                val first = it.read()
                val second = it.read()
                (first == 0xff && second == 0xd8) || (first == 0x89 && second == 0x50)
            }
            ensureActive()
            if (still) inspectImage(source, isImport)
            else inspectVideo(source, isImport) { ensureActive() }.info
        }
    }
}

private fun inspectImage(source: File, isImport: Boolean): MediaInfo {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    source.inputStream().use { BitmapFactory.decodeStream(it, null, bounds) }
    val mime = bounds.outMimeType
    if (mime != "image/jpeg" && mime != "image/png") {
        throw MediaFailure("Unreadable photo. Try a JPEG or PNG copy.")
    }
    val color = bounds.outColorSpace
    val hdr = Build.VERSION.SDK_INT >= 34 && (
        color == ColorSpace.get(ColorSpace.Named.BT2020_HLG) ||
            color == ColorSpace.get(ColorSpace.Named.BT2020_PQ)
        )
    val basic = MediaFacts(mime, source.length(), bounds.outWidth, bounds.outHeight, isHdr = hdr)
    validateImport(basic, isImport = isImport)
    val exif = ExifInterface(source)
    // The strict decoder rejects incomplete pixel data, which a bounds-only probe can miss.
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(source)) { decoder, header, _ ->
        if (header.isAnimated) throw MediaFailure("Choose a still JPEG or PNG image.")
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        decoder.setTargetSampleSize((maxOf(bounds.outWidth, bounds.outHeight) / 128).coerceAtLeast(1))
    }.recycle()
    return validateImport(basic.copy(rotation = exif.rotationDegrees, mirrored = exif.isFlipped), isImport = isImport)
}

internal inline fun <T> File.extract(block: (MediaExtractor) -> T): T {
    val extractor = MediaExtractor()
    try {
        inputStream().use { extractor.setDataSource(it.fd) }
        return block(extractor)
    } finally {
        extractor.release()
    }
}

internal inline fun <T> File.retrieve(block: (MediaMetadataRetriever) -> T): T =
    MediaMetadataRetriever().use { retriever ->
        inputStream().use { retriever.setDataSource(it.fd) }
        block(retriever)
    }

internal inline fun <T> mediaOperation(message: String, operation: () -> T): T {
    try {
        return operation()
    } catch (error: CancellationException) {
        throw error
    } catch (error: MediaFailure) {
        throw error
    } catch (error: MediaCodec.CodecException) {
        throw MediaFailure("The device could not process this video. Close other camera apps or try SD.", error)
    } catch (error: IOException) {
        throw MediaFailure(message, error)
    } catch (error: RuntimeException) {
        throw MediaFailure(message, error)
    }
}
