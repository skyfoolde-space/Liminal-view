package com.foundfootage.media

internal const val DELIVERY_FPS = 30
private const val MICROS = 1_000_000L
private const val HISTORY_US = 500_000L

/** Track timestamps share this origin, including when the user mutes the audio. */
internal class TrackTimeline(
    videoFirstUs: Long,
    videoLengthUs: Long,
    audioFirstUs: Long? = null,
    audioLengthUs: Long = 0,
) {
    val originUs = minOf(videoFirstUs, audioFirstUs ?: videoFirstUs).coerceAtLeast(0)
    val durationUs: Long
    val audioEndUs: Long

    init {
        // Bound arithmetic before converting a presentation timestamp to EGL nanoseconds.
        val safe = 0L..Long.MAX_VALUE / 1000
        if (videoFirstUs !in safe || videoLengthUs !in safe || videoLengthUs == 0L ||
            audioLengthUs !in safe || (audioFirstUs != null && audioFirstUs !in -MICROS..safe.last)
        ) throw MediaFailure("Invalid track timing. Try a standard MP4 copy.")
        audioEndUs = if (audioFirstUs == null) 0 else audioFirstUs - originUs + audioLengthUs
        durationUs = maxOf(videoFirstUs - originUs + videoLengthUs, audioEndUs)
    }
}

internal class ClipWindow(durationUs: Long, val startUs: Long = 0, val endUs: Long = durationUs) {
    init {
        if (durationUs !in 1..Long.MAX_VALUE / 1000 || startUs !in 0 until endUs || endUs > durationUs) {
            throw MediaFailure("Choose a trim range within the clip.")
        }
    }

    val lengthUs = endUs - startUs
    val preRollStartUs = maxOf(0, startUs - HISTORY_US)

    // AAC passthrough retains whole packets. Never expose audio from before the chosen start.
    fun audioTimeUs(sourceUs: Long): Long? =
        if (sourceUs in startUs until endUs) sourceUs - startUs else null
}

/** Nearest integer microsecond for each tick. Never accumulate a rounded frame interval. */
internal fun tickUs(index: Long) = (index * MICROS + DELIVERY_FPS / 2) / DELIVERY_FPS

/**
 * The decoder has delivered the next timestamp but the SurfaceTexture still holds the
 * previous frame. Draw every intervening tick before latching the new frame. Exact matches
 * belong to the new frame. This works with VFR, 60 fps sources and sparse still sections.
 * Negative output times warm the renderer only. They are never submitted to the encoder.
 */
internal class PresentationClock(
    private val clip: ClipWindow,
    private val draw: (sourceUs: Long, outputUs: Long) -> Unit,
) {
    private var heldUs: Long? = null
    private var historyCount = 0L
    var frameCount = 0L
        private set

    fun beforeFrame(sourceUs: Long): Boolean {
        heldUs?.let {
            if (sourceUs < it) throw MediaFailure("Video frames arrived out of order. Try another copy.")
            drawUntil(minOf(clip.endUs, sourceUs))
            if (sourceUs >= clip.endUs) return false
        }
        heldUs = sourceUs
        return true
    }

    fun finish() {
        if (heldUs == null) throw MediaFailure("No video frames could be decoded. Try another copy.")
        drawUntil(clip.endUs)
    }

    private fun drawUntil(exclusiveUs: Long) {
        while (clip.preRollStartUs + tickUs(historyCount) < minOf(clip.startUs, exclusiveUs)) {
            val sourceUs = clip.preRollStartUs + tickUs(historyCount++)
            draw(sourceUs, sourceUs - clip.startUs)
        }
        while (clip.startUs + tickUs(frameCount) < exclusiveUs) {
            val outputUs = tickUs(frameCount++)
            draw(clip.startUs + outputUs, outputUs)
        }
    }
}
