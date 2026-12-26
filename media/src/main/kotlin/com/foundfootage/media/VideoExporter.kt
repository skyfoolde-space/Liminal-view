package com.foundfootage.media

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

object VideoExporter {
    /**
     * Render to a new, private temporary MP4. The foreground coordinator owns publication.
     * Cancel the calling coroutine to abort. Renderer and progress callbacks run on the same
     * worker throughout the blocking codec loop with no dispatcher hops while EGL is current.
     */
    suspend fun export(
        source: File,
        output: File,
        width: Int,
        height: Int,
        renderer: VideoRendererFactory,
        trimStartUs: Long = 0L,
        trimEndUs: Long? = null,
        mute: Boolean = false,
        onProgress: (Double) -> Unit = {},
    ): MediaInfo = withContext(Dispatchers.IO) {
        val checkActive = { ensureActive() }
        mediaOperation("The export could not be completed. Check free space and retry.") {
            checkActive()
            onProgress(0.0)
            val format = avcFormat(width, height)
            val movie = inspectVideo(source, isImport = false, checkActive)
            val info = movie.info
            val clip = ClipWindow(info.durationUs, trimStartUs, trimEndUs ?: info.durationUs)
            checkActive()
            newOutput(source, output) { file ->
                fun render(audio: AacPassthrough?): Long = Mp4Writer(file, clip.lengthUs, audio).use { writer ->
                    encodeVideo(format, writer, checkActive) { surface, drain ->
                        renderer.create(surface, info.width, info.height, info.rotationDegrees).use { graph ->
                            var percent = 0
                            val clock = PresentationClock(clip) { sourceUs, outputUs ->
                                checkActive()
                                if (outputUs < 0) {
                                    graph.preRoll(sourceUs)
                                } else {
                                    // Drain before each swap, including repeated frames during a VFR gap.
                                    drain()
                                    graph.renderToEncoder(sourceUs, outputUs)
                                    val current = (outputUs * 95 / clip.lengthUs).toInt()
                                    if (current > percent) {
                                        percent = current
                                        onProgress(percent / 100.0)
                                    }
                                }
                            }
                            decodeFrames(source, movie, clip, graph, clock, checkActive)
                            clock.frameCount
                        }
                    }
                }

                val sound = movie.audio?.takeUnless { mute }
                val (frames, proof) = if (sound != null) source.extract { input ->
                    val audio = AacPassthrough(input, sound, movie.timeline, clip, checkActive)
                    render(audio) to audio.proof
                } else render(null) to null

                checkActive()
                onProgress(0.95)
                val result = validateMovie(file, width, height, clip.lengthUs, frames, proof, checkActive)
                checkActive()
                onProgress(1.0)
                checkActive()
                result
            }
        }
    }
}
