package com.foundfootage.media

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** Device-only codec and muxer checks. No camera, licensed fixture, or EGL implementation needed. */
@RunWith(AndroidJUnit4::class)
class VideoContainerTest {
    @get:Rule val files = TemporaryFolder(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)

    @Test fun rotatedVfrClipKeepsTrimmedAacAndCanAlsoProduceASilentFile() {
        val source = files.newFile("private.tmp")
        val video = encodeTestTrack(video = true)
        createSource(source, video, encodeTestTrack(video = false))
        val before = source.readBytes()
        val movie = inspectVideo(source, isImport = true) {}
        assertEquals(90, movie.info.rotationDegrees)
        assertEquals(240, movie.info.width)
        assertEquals(320, movie.info.height)
        assertTrue(movie.info.hasAudio)
        val window = ClipWindow(movie.info.durationUs, 85_000, 585_000)
        for (mute in listOf(false, true)) {
            val output = files.newFile()
            source.extract { input ->
                val audio = if (mute) null else AacPassthrough(input, checkNotNull(movie.audio), movie.timeline, window) {}
                Mp4Writer(output, window.lengthUs, audio).use { writer ->
                    writer.start(MediaFormat(video.format))
                    video.samples.take(15).forEachIndexed { i, bytes ->
                        val timestamp = (i * 1_000_000L + 15) / 30
                        writer.video(ByteBuffer.wrap(bytes), packet(bytes.size, timestamp, video.flags[i]))
                    }
                    writer.finish(15)
                }
                val result = validateMovie(output, 320, 240, 500_000, 15, audio?.proof) {}
                assertEquals(!mute, result.hasAudio)
                assertTrue(result.durationUs in 466_666L..533_334L)
            }
        }
        val partial = File(files.root, "canceled.mp4")
        assertThrows(CancellationException::class.java) {
            runBlocking {
                VideoExporter.export(source, partial, 960, 720, { _, w, h, rotation ->
                    assertEquals(240, w)
                    assertEquals(320, h)
                    assertEquals(90, rotation)
                    throw CancellationException()
                })
            }
        }
        assertFalse(partial.exists())
        assertArrayEquals(before, source.readBytes())
    }

    private class Samples(val format: MediaFormat) {
        val samples = mutableListOf<ByteArray>()
        val flags = mutableListOf<Int>()
    }

    private fun packet(size: Int, time: Long, flags: Int) =
        MediaCodec.BufferInfo().apply { set(0, size, time, flags) }

    private fun createSource(file: File, video: Samples, audio: Samples) {
        val muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            muxer.setOrientationHint(90)
            val v = muxer.addTrack(video.format)
            val a = muxer.addTrack(audio.format)
            muxer.start()
            video.samples.forEachIndexed { i, bytes ->
                val pts = i * 40_000L + if (i % 2 == 1) 9_000 else 0
                muxer.writeSampleData(v, ByteBuffer.wrap(bytes), packet(bytes.size, pts, video.flags[i]))
            }
            audio.samples.forEachIndexed { i, bytes ->
                val pts = 25_000L + i * 1_024_000_000L / 48_000
                muxer.writeSampleData(a, ByteBuffer.wrap(bytes), packet(bytes.size, pts, 1))
            }
            muxer.stop()
        } finally {
            muxer.release()
        }
    }

    // Encode a small neutral gray raster and silent PCM locally. The fixture is never bundled.
    private fun encodeTestTrack(video: Boolean): Samples {
        val format = if (video) {
            MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, 320, 240).apply {
                setInteger(MediaFormat.KEY_FRAME_RATE, 30)
                setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
                setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
                setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
                setInteger(MediaFormat.KEY_BIT_RATE, 500_000)
            }
        } else {
            MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, 48_000, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
            }
        }
        val raw = if (video) ByteArray(320 * 240 * 3 / 2) { 128.toByte() } else ByteArray(2_048)
        val count = if (video) 20 else 32
        val codec = MediaCodec.createEncoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val deadline = SystemClock.elapsedRealtime() + 15_000
            val info = MediaCodec.BufferInfo()
            var fed = 0
            lateinit var track: Samples
            while (true) {
                check(SystemClock.elapsedRealtime() < deadline)
                val input = if (fed <= count) codec.dequeueInputBuffer(5_000) else -1
                if (input >= 0) {
                    val eos = fed == count
                    if (!eos) checkNotNull(codec.getInputBuffer(input)).put(raw)
                    val time = if (video) fed * 1_000_000L / 30 else fed * 1_024_000_000L / 48_000
                    codec.queueInputBuffer(input, 0, if (eos) 0 else raw.size, time,
                        if (eos) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
                    fed++
                }
                val index = codec.dequeueOutputBuffer(info, 5_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) track = Samples(codec.outputFormat)
                if (index < 0) continue
                if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                    val bytes = ByteArray(info.size)
                    checkNotNull(codec.getOutputBuffer(index)).get(bytes)
                    track.samples += bytes
                    track.flags += info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME
                }
                codec.releaseOutputBuffer(index, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return track
            }
        } finally {
            codec.release()
        }
    }
}
