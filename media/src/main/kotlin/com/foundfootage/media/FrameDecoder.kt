package com.foundfootage.media

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import java.io.File

/** Keep synchronous codec polls short so cancellation also works between delivered frames. */
internal class CodecWatchdog {
    private var lastProgress = SystemClock.elapsedRealtime()

    fun poll(progress: Boolean) {
        if (progress) lastProgress = SystemClock.elapsedRealtime()
        else if (SystemClock.elapsedRealtime() - lastProgress >= 15_000L) {
            throw MediaFailure("Video processing stopped responding. Close other camera apps and retry.")
        }
    }
}

internal fun decodeFrames(
    source: File,
    movie: VideoSource,
    clip: ClipWindow,
    renderer: VideoRenderer,
    clock: PresentationClock,
    checkActive: () -> Unit,
) = source.extract { extractor ->
    extractor.selectTrack(movie.video.index)
    if (clip.preRollStartUs > 0) {
        extractor.seekTo(movie.timeline.originUs + clip.preRollStartUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
    }
    val decoder = MediaCodec.createByCodecName(movie.decoder)
    try {
        val format = MediaFormat(movie.video.format).apply {
            setInteger(MediaFormat.KEY_ROTATION, 0)
            // Supported since Android Q. The named constant arrived in API 31.
            setInteger("allow-frame-drop", 0)
            movie.color.applyTo(this)
        }
        decoder.configure(format, renderer.decoderSurface, null, 0)
        decoder.start()
        val info = MediaCodec.BufferInfo()
        val watchdog = CodecWatchdog()
        var inputEnded = false
        var latestInputUs = Long.MIN_VALUE
        var lastFrameUs = Long.MIN_VALUE
        while (true) {
            checkActive()
            val input = if (inputEnded) -1 else decoder.dequeueInputBuffer(0)
            if (input >= 0) {
                if (extractor.sampleTrackIndex < 0) {
                    decoder.queueInputBuffer(input, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    inputEnded = true
                } else {
                    extractor.checkSample()
                    val buffer = checkNotNull(decoder.getInputBuffer(input))
                    val size = extractor.readInto(buffer)
                    // Queue in decode order, with original PTS. Never cut input at the first
                    // PTS past the trim because later B-frames may be presented before it.
                    val pts = extractor.sampleTime - movie.timeline.originUs
                    latestInputUs = maxOf(latestInputUs, pts)
                    decoder.queueInputBuffer(input, 0, size, pts, 0)
                    extractor.advance()
                }
            }
            val index = decoder.dequeueOutputBuffer(info, if (input >= 0) 0 else 10_000)
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                decoder.outputFormat.readSdrColor(movie.info.width, movie.info.height)
            }
            if (index >= 0) {
                val hasFrame = info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0
                val render = hasFrame && clock.beforeFrame(info.presentationTimeUs)
                decoder.releaseOutputBuffer(index, render)
                if (hasFrame && !render) break
                if (render) {
                    renderer.awaitFrame()
                    lastFrameUs = info.presentationTimeUs
                }
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                    if (lastFrameUs != latestInputUs) {
                        throw MediaFailure("The last video frame could not be read. Try a different copy.")
                    }
                    break
                }
            }
            watchdog.poll(input >= 0 || index >= 0)
        }
        clock.finish()
    } finally {
        decoder.release()
    }
}

internal fun MediaExtractor.readInto(buffer: java.nio.ByteBuffer): Int {
    buffer.clear()
    val expected = sampleSize
    if (expected !in 1..buffer.capacity().toLong()) {
        throw MediaFailure("Unsupported media sample size. $COMPATIBLE_VIDEO")
    }
    val actual = readSampleData(buffer, 0)
    if (actual.toLong() != expected) throw MediaFailure("The media file is incomplete. Try another copy.")
    buffer.position(0)
    buffer.limit(actual)
    return actual
}
