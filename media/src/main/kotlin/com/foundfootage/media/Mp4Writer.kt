package com.foundfootage.media

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.Closeable
import java.io.File
import java.nio.ByteBuffer

/** Copy compressed AAC directly. A second extractor keeps audio independent of video keyframe seeks. */
internal class AacPassthrough(
    private val input: MediaExtractor,
    track: Track,
    private val timeline: TrackTimeline,
    private val clip: ClipWindow,
    private val checkActive: () -> Unit,
) {
    val proof = AudioProof()
    private val packet = ByteBuffer.allocateDirect(AAC_BUFFER_SIZE)
    private val info = MediaCodec.BufferInfo()
    private val startUs = timeline.originUs + clip.startUs
    private var index = -1

    // Only copy the codec configuration, never container tags or creative date metadata.
    private val format = with(track.format) {
        val csd = getByteBuffer("csd-0") ?: throw MediaFailure("Missing AAC configuration. Try a different copy.")
        MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC,
            getInteger(MediaFormat.KEY_SAMPLE_RATE),
            getInteger(MediaFormat.KEY_CHANNEL_COUNT),
        ).apply { setByteBuffer("csd-0", csd.duplicate()) }
    }

    init {
        input.selectTrack(track.index)
        if (clip.startUs > 0) input.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        while (input.sampleTrackIndex >= 0 && input.sampleTime < startUs) {
            checkActive()
            input.advance()
        }
        if (input.sampleTrackIndex < 0 || input.sampleTime >= startUs + clip.lengthUs) {
            throw MediaFailure("This trim contains no complete audio packet. Adjust the trim or choose mute.")
        }
    }

    fun addTo(muxer: MediaMuxer) {
        index = muxer.addTrack(format)
    }

    fun copyThrough(muxer: MediaMuxer, outputUs: Long) {
        while (input.sampleTrackIndex >= 0) {
            checkActive()
            val pts = clip.audioTimeUs(input.sampleTime - timeline.originUs) ?: break
            if (pts > outputUs) break
            input.checkSample()
            val size = input.readInto(packet)
            proof.accept(pts, packet)
            info.set(0, size, pts, MediaCodec.BUFFER_FLAG_KEY_FRAME)
            muxer.writeSampleData(index, packet, info)
            input.advance()
        }
    }

    fun finish(muxer: MediaMuxer) {
        copyThrough(muxer, clip.lengthUs)
        val end = minOf(clip.endUs, timeline.audioEndUs) - clip.startUs
        if (proof.lastUs < 0 || proof.lastUs >= end) {
            throw MediaFailure("The sound track is incomplete. Adjust the trim or choose mute.")
        }
        muxer.endTrack(index, end)
    }
}

internal class Mp4Writer(
    file: File,
    private val lengthUs: Long,
    private val audio: AacPassthrough?,
) : Closeable {
    private val muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private val track = DeliveryTrack()
    private var videoIndex = -1
    private var firstPtsUs: Long? = null

    fun start(format: MediaFormat) {
        if (videoIndex >= 0 || format.getString(MediaFormat.KEY_MIME) != MediaFormat.MIMETYPE_VIDEO_AVC) {
            throw MediaFailure("The video encoder changed formats. Retry in SD.")
        }
        val color = format.readSdrColor(format.getInteger(MediaFormat.KEY_WIDTH), format.getInteger(MediaFormat.KEY_HEIGHT))
        if (color != deliveryColor) throw MediaFailure("The encoder cannot deliver limited range BT.709 video.")
        deliveryColor.applyTo(format)
        videoIndex = muxer.addTrack(format)
        audio?.addTo(muxer)
        muxer.start()
    }

    fun video(buffer: ByteBuffer, encoded: MediaCodec.BufferInfo) {
        if (videoIndex < 0) throw MediaFailure("The device did not supply a video format. Retry in SD.")
        val first = firstPtsUs ?: encoded.presentationTimeUs.also { firstPtsUs = it }
        val pts = tickUs(track.count)
        val key = encoded.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME
        track.accept(encoded.presentationTimeUs - first, key != 0)
        // Normalize a constant driver offset and sub-millisecond codec rounding only.
        encoded.set(encoded.offset, encoded.size, pts, key)
        muxer.writeSampleData(videoIndex, buffer, encoded)
        audio?.copyThrough(muxer, pts)
    }

    fun finish(expectedFrames: Long) {
        track.validate(expectedFrames, lengthUs, lengthUs)
        audio?.finish(muxer)
        muxer.endTrack(videoIndex, lengthUs)
        muxer.stop()
    }

    override fun close() = muxer.release()
}

// MP4 supports an empty EOS sample to give the last packet an explicit duration at the trim boundary.
private fun MediaMuxer.endTrack(index: Int, endUs: Long) {
    val eos = MediaCodec.BufferInfo().apply { set(0, 0, endUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM) }
    writeSampleData(index, ByteBuffer.allocateDirect(1), eos)
}
