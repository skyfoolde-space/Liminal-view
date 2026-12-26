package com.foundfootage.media

import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import kotlin.math.abs

internal fun checkOutputSize(width: Int, height: Int) {
    val long = maxOf(width, height)
    val supported = when (minOf(width, height)) {
        720 -> long == 960 || long == 1280
        1080 -> long == 1440 || long == 1920
        else -> false
    }
    if (!supported) throw MediaFailure("Choose an HD or SD export in 4:3 or 16:9.")
}

/** Verify every tick both leaving the encoder and coming back from the finalized MP4. */
internal class DeliveryTrack {
    var count = 0L
        private set

    fun accept(ptsUs: Long, key: Boolean) {
        val expected = tickUs(count)
        if (count == 0L && !key || ptsUs !in expected - 1_000..expected + 1_000) {
            throw MediaFailure("The encoder changed the video timing. Retry in SD.")
        }
        count++
    }

    fun validate(expectedFrames: Long, expectedDurationUs: Long, actualDurationUs: Long) {
        if (count == 0L || count != expectedFrames || actualDurationUs <= 0 ||
            abs(expectedDurationUs - actualDurationUs) > 34_334
        ) throw MediaFailure("The exported video is incomplete. Check storage and retry.")
    }
}

/** Bounded evidence of AAC passthrough, including packet count, timing and compressed bytes. */
internal class AudioProof {
    private val digest = MessageDigest.getInstance("SHA-256")
    private var firstUs = -1L
    var lastUs = -1L
        private set
    private var packets = 0L

    fun accept(ptsUs: Long, bytes: ByteBuffer) {
        if (ptsUs <= lastUs || !bytes.hasRemaining()) {
            throw MediaFailure("Audio timestamps are invalid. Try another copy or mute the clip.")
        }
        if (packets == 0L) firstUs = ptsUs
        lastUs = ptsUs
        packets++
        digest.update(bytes.duplicate())
    }

    fun verify(actual: AudioProof) {
        if (packets == 0L || packets != actual.packets || abs(firstUs - actual.firstUs) > 80_000 ||
            abs(lastUs - actual.lastUs) > 80_000 || !digest.digest().contentEquals(actual.digest.digest())
        ) throw MediaFailure("Audio verification failed. Retry the export or choose mute.")
    }
}

internal const val AAC_BUFFER_SIZE = 64 * 1024

internal fun validateMovie(
    file: File,
    width: Int,
    height: Int,
    lengthUs: Long,
    frames: Long,
    expectedAudio: AudioProof?,
    checkActive: () -> Unit,
): MediaInfo {
    val output = inspectVideo(file, isImport = false, checkActive)
    val info = output.info
    if (info.width != width || info.height != height || info.rotationDegrees != 0 ||
        info.hasAudio != (expectedAudio != null) || output.color != deliveryColor
    ) throw MediaFailure("The device changed the export format. Retry in SD.")
    val video = DeliveryTrack()
    val audio = AudioProof()
    file.extract { extractor ->
        val buffer = ByteBuffer.allocateDirect(AAC_BUFFER_SIZE)
        extractor.selectTrack(output.video.index)
        output.audio?.let { extractor.selectTrack(it.index) }
        do {
            checkActive()
            extractor.checkSample()
            if (extractor.sampleTrackIndex == output.video.index) {
                video.accept(extractor.sampleTime, extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0)
            } else {
                extractor.readInto(buffer)
                audio.accept(extractor.sampleTime, buffer)
            }
        } while (extractor.advance())
    }
    video.validate(frames, lengthUs, output.video.durationUs)
    expectedAudio?.verify(audio)
    // The probe already decoded the first keyframe. Also decode near the end after muxer stop.
    checkActive()
    file.retrieve {
        val last = it.getScaledFrameAtTime(tickUs(frames - 1), MediaMetadataRetriever.OPTION_CLOSEST, 160, 160)
            ?: throw MediaFailure("Cannot play the end of this export. Check storage and retry.")
        last.recycle()
    }
    return info
}
