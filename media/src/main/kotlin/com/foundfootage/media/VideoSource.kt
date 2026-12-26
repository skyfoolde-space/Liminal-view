package com.foundfootage.media

import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Build
import java.io.File

internal data class Track(val index: Int, val format: MediaFormat, val firstUs: Long) {
    val durationUs = format.getNumber(MediaFormat.KEY_DURATION, 0L).toLong()
}

internal data class VideoSource(
    val info: MediaInfo,
    val video: Track,
    val audio: Track?,
    val timeline: TrackTimeline,
    val color: SdrColor,
    val decoder: String,
)

internal fun inspectVideo(source: File, isImport: Boolean, checkActive: () -> Unit): VideoSource {
    checkActive()
    if (isImport && source.length() > MAX_IMPORT_BYTES) {
        throw MediaFailure("Choose a video no larger than 2 GiB.")
    }
    val tracks = source.extract { extractor ->
        (0 until extractor.trackCount).map { it to extractor.getTrackFormat(it) }
    }
    fun track(kind: String): Track? {
        val matches = tracks.filter { it.second.getString(MediaFormat.KEY_MIME)?.startsWith(kind) == true }
        if (matches.size > 1) throw MediaFailure("Choose a file with one video track and at most one audio track.")
        val (index, format) = matches.firstOrNull() ?: return null
        val first = source.extract {
            it.selectTrack(index)
            it.checkSample()
            it.sampleTime
        }
        return Track(index, format, first)
    }
    val video = track("video/") ?: throw MediaFailure("No video track found. $COMPATIBLE_VIDEO")
    val audio = track("audio/")
    val timeline = TrackTimeline(video.firstUs, video.durationUs, audio?.firstUs, audio?.durationUs ?: 0)
    val format = video.format
    val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
    if (mime != MediaFormat.MIMETYPE_VIDEO_AVC) throw MediaFailure("Unsupported video. $COMPATIBLE_VIDEO")
    val codedWidth = format.getInteger(MediaFormat.KEY_WIDTH)
    val codedHeight = format.getInteger(MediaFormat.KEY_HEIGHT)
    if (maxOf(codedWidth, codedHeight) > 1920 || minOf(codedWidth, codedHeight) > 1088) {
        throw MediaFailure("Convert a copy to 1080p or smaller. $COMPATIBLE_VIDEO")
    }
    // The public constants for crop keys arrived in API 33. Older codecs expose the same names.
    var width = visibleSize(codedWidth, format.intOrNull("crop-left"), format.intOrNull("crop-right"))
    var height = visibleSize(codedHeight, format.intOrNull("crop-top"), format.intOrNull("crop-bottom"))
    if (format.getInteger("sar-width", 1) != format.getInteger("sar-height", 1)) {
        throw MediaFailure("Convert a copy to square pixels to avoid stretching.")
    }
    val rotation = Math.floorMod(format.getInteger(MediaFormat.KEY_ROTATION, 0), 360)
    val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS)
    val decoder = codecs.findDecoderForFormat(format)
        ?: throw MediaFailure("This device cannot decode the video. $COMPATIBLE_VIDEO")
    if (audio != null && (audio.durationUs <= 0 || codecs.findDecoderForFormat(audio.format) == null)) {
        throw MediaFailure("This device cannot read the audio. $COMPATIBLE_VIDEO")
    }
    val color = source.retrieve { metadata ->
        if (metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) != "video/mp4") {
            throw MediaFailure("Unsupported container. $COMPATIBLE_VIDEO")
        }
        // On some versions the extractor omits color tags that the retriever exposes.
        val tagged = MediaFormat(format)
        if (Build.VERSION.SDK_INT >= 30) {
            fun supplement(key: String, id: Int) {
                val value = metadata.extractMetadata(id)?.toIntOrNull() ?: return
                if (tagged.getInteger(key, 0) == 0) tagged.setInteger(key, value)
            }
            supplement(MediaFormat.KEY_COLOR_TRANSFER, MediaMetadataRetriever.METADATA_KEY_COLOR_TRANSFER)
            supplement(MediaFormat.KEY_COLOR_STANDARD, MediaMetadataRetriever.METADATA_KEY_COLOR_STANDARD)
            supplement(MediaFormat.KEY_COLOR_RANGE, MediaMetadataRetriever.METADATA_KEY_COLOR_RANGE)
        }
        val sdr = tagged.readSdrColor(width, height)
        checkActive()
        val padded = minOf(width, height) > 1080
        val frame = if (padded) {
            // A coded 1088-line AVC frame may carry its visible crop only in the bitstream.
            metadata.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } else {
            metadata.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 160, 160)
        } ?: throw MediaFailure("No readable video frame found. $COMPATIBLE_VIDEO")
        if (padded && minOf(frame.width, frame.height) == 1080 &&
            maxOf(frame.width, frame.height) == maxOf(width, height)
        ) {
            if (width < height) width = 1080 else height = 1080
        }
        frame.recycle()
        sdr
    }
    val facts = MediaFacts(
        mime, source.length(), width, height, timeline.durationUs,
        format.getNumber(MediaFormat.KEY_FRAME_RATE, 0).toDouble(), rotation,
        audioMime = audio?.format?.getString(MediaFormat.KEY_MIME),
    )
    val info = validateImport(facts, isImport = isImport)
    if (isImport) {
        val measured = source.extract { it.measureVideo(video, timeline, checkActive) }
        validateImport(facts.copy(maxFps = measured))
    }
    return VideoSource(info, video, audio, timeline, color, decoder)
}

private fun MediaFormat.intOrNull(key: String): Int? = if (containsKey(key)) getInteger(key) else null

internal fun MediaExtractor.checkSample() {
    if (sampleTrackIndex < 0 || sampleSize <= 0 ||
        sampleFlags and (MediaExtractor.SAMPLE_FLAG_ENCRYPTED or MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0
    ) throw MediaFailure("Missing, protected or incomplete media sample. $COMPATIBLE_VIDEO")
}

private fun MediaExtractor.measureVideo(
    video: Track,
    timeline: TrackTimeline,
    checkActive: () -> Unit,
): Double {
    // Bounded by the import contract. Sort PTS after demux so B-frames aren't mistaken for a burst.
    val times = LongArray((MAX_IMPORT_US / 1_000_000 * 60).toInt())
    var count = 0
    selectTrack(video.index)
    do {
        checkActive()
        checkSample()
        val pts = sampleTime - timeline.originUs
        if (count == times.size || pts !in 0 until MAX_IMPORT_US) {
            throw MediaFailure("Choose up to 10 minutes of video at 60 frames per second or less.")
        }
        times[count++] = pts
    } while (advance())
    return measuredFrameRate(times.copyOf(count))
}
