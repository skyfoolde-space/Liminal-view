package com.foundfootage.media

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.view.Surface

internal fun avcFormat(width: Int, height: Int): MediaFormat {
    checkOutputSize(width, height)
    return MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
        setInteger(MediaFormat.KEY_FRAME_RATE, DELIVERY_FPS)
        setInteger(MediaFormat.KEY_BIT_RATE, width * height * 8)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
        deliveryColor.applyTo(this)
    }
}

internal fun encodeVideo(
    format: MediaFormat,
    writer: Mp4Writer,
    checkActive: () -> Unit,
    produce: (surface: Surface, drain: () -> Unit) -> Long,
): Long {
    val name = MediaCodecList(MediaCodecList.REGULAR_CODECS).findEncoderForFormat(format)
        ?: throw MediaFailure("This device cannot encode that size. Choose another export size.")
    val encoder = MediaCodec.createByCodecName(name)
    try {
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = encoder.createInputSurface()
        try {
            encoder.start()
            val drain = EncoderDrain(encoder, writer, checkActive)
            val frames = produce(surface) { drain.read(finishing = false) }
            checkActive()
            encoder.signalEndOfInputStream()
            drain.read(finishing = true)
            checkActive()
            writer.finish(frames)
            return frames
        } finally {
            surface.release()
        }
    } finally {
        encoder.release()
    }
}

private class EncoderDrain(
    private val codec: MediaCodec,
    private val writer: Mp4Writer,
    private val checkActive: () -> Unit,
) {
    private val info = MediaCodec.BufferInfo()

    fun read(finishing: Boolean) {
        val watchdog = CodecWatchdog()
        while (true) {
            checkActive()
            val index = codec.dequeueOutputBuffer(info, if (finishing) 10_000 else 0)
            watchdog.poll(index >= 0)
            when {
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> writer.start(codec.outputFormat)
                index == MediaCodec.INFO_TRY_AGAIN_LATER && !finishing -> return
                index >= 0 -> {
                    val end = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    try {
                        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            writer.video(checkNotNull(codec.getOutputBuffer(index)), info)
                        }
                    } finally {
                        codec.releaseOutputBuffer(index, false)
                    }
                    if (end) {
                        if (!finishing) throw MediaFailure("The encoder ended early. Retry in SD.")
                        return
                    }
                }
            }
        }
    }
}
