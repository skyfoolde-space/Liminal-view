package com.foundfootage.media

import java.io.IOException

/** Width and height describe the upright image, after applying the source orientation. */
data class MediaInfo(
    val mime: String,
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val mirrored: Boolean,
    val durationUs: Long,
    val hasAudio: Boolean,
) {
    val isVideo: Boolean get() = mime == "video/mp4"
}

class MediaFailure(message: String, cause: Throwable? = null) : IOException(message, cause)

internal const val MAX_IMPORT_BYTES = 2_147_483_648L
internal const val MAX_IMPORT_US = 600_000_000L
internal const val COMPATIBLE_VIDEO = "Use a standard SDR H.264 MP4 with AAC audio or no sound."

/** Raw facts before display orientation. Video MIME here is the elementary stream codec. */
internal data class MediaFacts(
    val mime: String,
    val bytes: Long,
    val width: Int,
    val height: Int,
    val durationUs: Long = 0,
    val maxFps: Double = 0.0,
    val rotation: Int = 0,
    val mirrored: Boolean = false,
    val isHdr: Boolean = false,
    val codecSupported: Boolean = true,
    val audioMime: String? = null,
)

internal fun validateImport(
    facts: MediaFacts,
    qualifiedHevc4k: Boolean = false,
    isImport: Boolean = true,
): MediaInfo = with(facts) {
    if (bytes <= 0 || width <= 0 || height <= 0 || rotation % 90 != 0) {
        throw MediaFailure("This file is incomplete or has invalid dimensions. Try another copy.")
    }
    if (isHdr) throw MediaFailure("This color format is unsupported. Convert a copy to SDR.")
    val image = mime == "image/jpeg" || mime == "image/png"
    if (image) {
        if (isImport && width.toLong() * height > 24_000_000) {
            throw MediaFailure("Resize a JPEG or PNG copy to 24 megapixels or less.")
        }
    } else {
        if (mime != "video/avc" && !(mime == "video/hevc" && qualifiedHevc4k)) {
            throw MediaFailure("Unsupported video. $COMPATIBLE_VIDEO")
        }
        if (audioMime != null && audioMime != "audio/mp4a-latm") {
            throw MediaFailure("Unsupported sound. $COMPATIBLE_VIDEO")
        }
        if (durationUs !in 1..Long.MAX_VALUE / 1000 || !maxFps.isFinite() || maxFps < 0) {
            throw MediaFailure("Invalid video timing. $COMPATIBLE_VIDEO")
        }
        if (isImport && (bytes > MAX_IMPORT_BYTES || durationUs > MAX_IMPORT_US)) {
            throw MediaFailure("Trim a copy to 10 minutes and 2 GiB or less.")
        }
        val longEdge = maxOf(width, height)
        val shortEdge = minOf(width, height)
        if (longEdge > 1920 || shortEdge > 1080 || mime == "video/hevc") {
            if (!qualifiedHevc4k || longEdge > 3840 || shortEdge > 2160 || maxFps > 30.0) {
                throw MediaFailure("Convert a copy to 1080p or smaller. $COMPATIBLE_VIDEO")
            }
        } else if (isImport && maxFps > 60.0) {
            throw MediaFailure("Convert a copy to 60 frames per second or less.")
        }
    }
    if (!codecSupported) throw MediaFailure("This device cannot decode the file. $COMPATIBLE_VIDEO")
    val angle = Math.floorMod(rotation, 360)
    val swap = angle == 90 || angle == 270
    MediaInfo(
        mime = if (image) mime else "video/mp4",
        width = if (swap) height else width,
        height = if (swap) width else height,
        rotationDegrees = angle,
        mirrored = mirrored,
        durationUs = if (image) 0 else durationUs,
        hasAudio = !image && audioMime != null,
    )
}

/** MediaFormat crop endpoints are inclusive. An uncropped 1088 raster is not assumed to be HD. */
internal fun visibleSize(coded: Int, first: Int?, last: Int?): Int {
    val start = first ?: 0
    val end = last ?: (coded - 1)
    if (coded <= 0 || start !in 0..end || end >= coded) {
        throw MediaFailure("Invalid video crop. $COMPATIBLE_VIDEO")
    }
    return end - start + 1
}

/**
 * Presentation order can differ from demux order. Use six intervals to avoid overcounting a
 * single 16 ms interval in a 60 fps track with a millisecond timescale.
 */
internal fun measuredFrameRate(pts: LongArray): Double {
    if (pts.size < 2) return 0.0
    pts.sort()
    val intervals = minOf(6, pts.lastIndex)
    var smallestSpan = Long.MAX_VALUE
    for (i in intervals..pts.lastIndex) {
        smallestSpan = minOf(smallestSpan, pts[i] - pts[i - intervals])
    }
    if (smallestSpan <= 0) throw MediaFailure("Invalid video timestamps. $COMPATIBLE_VIDEO")
    val rate = intervals * 1_000_000.0 / smallestSpan
    // Two rounded endpoints can shorten the measured window by up to one millisecond.
    return if (rate > 60.0 && smallestSpan + 1_000L >= intervals * 1_000_000.0 / 60) 60.0 else rate
}
