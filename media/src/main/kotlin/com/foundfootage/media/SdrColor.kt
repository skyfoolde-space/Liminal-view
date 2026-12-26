package com.foundfootage.media

import android.media.MediaFormat

/** The decoder converts this YUV signal to RGB for the external texture. */
internal data class SdrColor(val standard: Int, val range: Int) {
    fun applyTo(format: MediaFormat) {
        format.setInteger(MediaFormat.KEY_COLOR_STANDARD, standard)
        format.setInteger(MediaFormat.KEY_COLOR_RANGE, range)
        format.setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
    }
}

internal val deliveryColor = SdrColor(MediaFormat.COLOR_STANDARD_BT709, MediaFormat.COLOR_RANGE_LIMITED)

internal fun sdrColor(
    width: Int,
    height: Int,
    standard: Int = 0,
    range: Int = 0,
    transfer: Int = 0,
    hasHdrMetadata: Boolean = false,
): SdrColor {
    if (hasHdrMetadata || (transfer != 0 && transfer != MediaFormat.COLOR_TRANSFER_SDR_VIDEO)) {
        throw MediaFailure("Unsupported color transfer. Convert a copy to SDR video.")
    }
    // Zero denotes unspecified. Conventional untagged HD is BT.709, PAL and NTSC SD use BT.601.
    val matrix = when (standard) {
        MediaFormat.COLOR_STANDARD_BT601_NTSC,
        MediaFormat.COLOR_STANDARD_BT601_PAL,
        MediaFormat.COLOR_STANDARD_BT709 -> standard
        0 -> when {
            maxOf(width, height) >= 1280 || minOf(width, height) >= 720 -> MediaFormat.COLOR_STANDARD_BT709
            minOf(width, height) == 576 -> MediaFormat.COLOR_STANDARD_BT601_PAL
            else -> MediaFormat.COLOR_STANDARD_BT601_NTSC
        }
        else -> throw MediaFailure("Unsupported video color space. Convert a copy to SDR BT.709.")
    }
    val levels = when (range) {
        0, MediaFormat.COLOR_RANGE_LIMITED -> MediaFormat.COLOR_RANGE_LIMITED
        MediaFormat.COLOR_RANGE_FULL -> range
        else -> throw MediaFailure("Unsupported video range. Convert a copy to SDR BT.709.")
    }
    return SdrColor(matrix, levels)
}

internal fun MediaFormat.readSdrColor(width: Int, height: Int): SdrColor = sdrColor(
    width,
    height,
    getInteger(MediaFormat.KEY_COLOR_STANDARD, 0),
    getInteger(MediaFormat.KEY_COLOR_RANGE, 0),
    getInteger(MediaFormat.KEY_COLOR_TRANSFER, 0),
    containsKey(MediaFormat.KEY_HDR_STATIC_INFO) || containsKey(MediaFormat.KEY_HDR10_PLUS_INFO),
)
