package com.foundfootage.app

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import com.foundfootage.presets.Edit
import com.foundfootage.projects.MediaKind
import com.foundfootage.projects.MediaProject
import com.foundfootage.render_core.*
import com.foundfootage.render_gl.*
import java.io.Closeable
import java.util.concurrent.Executor

internal data class Playback(val us: Long = 0, val playing: Boolean = false, val prepared: Boolean = false)

/**
 * One consumer per view. CameraX and MediaPlayer both produce directly into the GPU.
 * The handler is also the sole owner of the EGL context and all playback callbacks.
 */
internal class Viewfinder(
    context: Context,
    private val project: MediaProject?,
    initial: Edit,
    private val progress: (Playback) -> Unit,
    private val failure: (String) -> Unit,
    private val lost: () -> Unit,
) : TextureView(context), TextureView.SurfaceTextureListener, Preview.SurfaceProvider, Closeable {
    private val thread = HandlerThread("Viewfinder").apply { start() }
    private val worker = Handler(thread.looper)
    private val executor = Executor { worker.post(it) }
    private val main = context.mainExecutor
    @Volatile private var closed = false

    // The following fields are confined to the rendering thread.
    private var target: Surface? = null
    private var renderer: FrameRenderer? = null
    private var pending: SurfaceRequest? = null
    private var ownedByCamera = 0
    private var stream: FrameStream? = null
    private var geometry: InputGeometry? = null
    private var startedAt = -1L
    private var latched = false
    private var us = 0L
    private var edit = initial
    private val date = project?.captureDate() ?: if (project == null) java.time.LocalDate.now().toString() else null
    private var look = Look(edit.recipe, edit.crop, date)
    private var player: MediaPlayer? = null
    private var prepared = false
    private var playing = false
    private var error = false
    private val length = project?.info?.durationUs ?: 0L
    private val start get() = edit.trim?.startUs ?: 0L
    private val end get() = edit.trim?.endUs ?: length

    init { surfaceTextureListener = this }

    private fun guarded(block: () -> Unit) {
        if (closed || error) return
        try { block() }
        catch (_: Exception) { report() }
    }

    private fun report() {
        if (closed || error) return
        error = true
        runCatching { player?.pause() }
        main.execute {
            if (!closed) failure(if (project != null)
                "Preview unavailable. Reopen this source or try a compatible copy."
                else "Viewfinder unavailable. Reopen the camera or try another lens.")
        }
    }

    private fun submit(block: () -> Unit) { if (!closed) worker.post { guarded(block) } }
    private fun status() {
        val value = Playback(us, playing, prepared)
        main.execute { if (!closed) progress(value) }
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) = submit {
        val surface = Surface(texture)
        target = surface
        val graph = FrameRenderer(context, Size(width,height), surface)
        renderer = graph
        when (project?.kind) {
            MediaKind.PHOTO -> {
                val bitmap = decodeStill(checkNotNull(project.source), 3072)
                try { graph.upload(bitmap) } finally { bitmap.recycle() }
                latched = true
                draw()
            }
            MediaKind.VIDEO -> openMovie(graph, project)
            null -> pending?.let { pending = null; provide(it, graph) }
        }
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = submit {
        if (width > 0 && height > 0) {
            renderer?.resize(Size(width,height))
            draw()
        }
    }
    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        val unexpected = !closed
        close()
        if (unexpected) main.execute(lost)
        return true
    }

    override fun onSurfaceRequested(request: SurfaceRequest) {
        if (closed || !worker.post {
                val graph = renderer
                when {
                    closed || error -> request.willNotProvideSurface()
                    graph == null -> {
                        pending?.willNotProvideSurface()
                        pending = request
                    }
                    else -> provide(request, graph)
                }
            }) request.willNotProvideSurface()
    }

    private fun provide(request: SurfaceRequest, graph: FrameRenderer) {
        val resolution = request.resolution
        val size = Size(resolution.width, resolution.height)
        try {
            val input = graph.stream()
            stream = input
            graph.resetHistory()
            startedAt = -1
            latched = false
            geometry = null
            input.texture.setDefaultBufferSize(size.width, size.height)
            request.setTransformationInfoListener(executor) { info ->
                guarded {
                    if (input !== stream) return@guarded
                    val rect = info.cropRect
                    val window = Crop(rect.left.toDouble()/size.width, rect.top.toDouble()/size.height,
                        rect.right.toDouble()/size.width, rect.bottom.toDouble()/size.height)
                    geometry = InputGeometry(size, info.rotationDegrees, window, info.hasCameraTransform())
                    draw()
                }
            }
            input.texture.setOnFrameAvailableListener({ texture ->
                guarded {
                    if (stream !== input) return@guarded
                    texture.updateTexImage()
                    val now = texture.timestamp / 1000
                    if (startedAt < 0 || now < startedAt) startedAt = now
                    us = now-startedAt
                    latched = true
                    draw()
                }
            }, worker)
            ownedByCamera++
            request.provideSurface(input.surface, executor) {
                if (stream === input) { stream = null; latched = false }
                request.clearTransformationInfoListener()
                input.close()
                ownedByCamera--
                if (closed) releaseIfIdle()
            }
        } catch (_: Exception) {
            request.willNotProvideSurface()
            report()
        }
    }

    private fun openMovie(graph: FrameRenderer, project: MediaProject) {
        val info = checkNotNull(project.info)
        // MediaPlayer sets the native window rotation, which is already in the ST matrix.
        geometry = InputGeometry(Size(info.width, info.height))
        val input = graph.stream()
        stream = input
        val movie = MediaPlayer()
        player = movie
        movie.setSurface(input.surface)
        movie.setDataSource(checkNotNull(project.source).path)
        movie.setOnErrorListener { _, _, _ -> report(); true }
        movie.setOnPreparedListener {
            guarded {
                prepared = true
                volume()
                move(start)
                status()
            }
        }
        movie.setOnCompletionListener { guarded { pause(); move(start) } }
        movie.setOnSeekCompleteListener { guarded { status() } }
        input.texture.setOnFrameAvailableListener({ texture ->
            guarded {
                texture.updateTexImage()
                if (playing) us = movie.currentPosition * 1000L
                latched = true
                if (us >= end && playing) { pause(); move(start) } else draw()
            }
        }, worker)
        movie.prepareAsync()
    }

    private fun volume() {
        val gain = if (edit.recipe.audio.mode == AudioMode.MUTE) 0f else 1f
        player?.setVolume(gain,gain)
    }

    private val poll = object : Runnable {
        override fun run() {
            guarded {
                if (!playing) return@guarded
                us = checkNotNull(player).currentPosition * 1000L
                if (us >= end) { pause(); move(start) }
                else { status(); worker.postDelayed(this, 80) }
            }
        }
    }

    private fun pause() {
        if (playing) player?.pause()
        playing = false
        worker.removeCallbacks(poll)
        status()
    }

    private fun move(time: Long) {
        if (!prepared) return
        us = time.coerceIn(start, maxOf(start, end - 1))
        renderer?.resetHistory()
        player?.seekTo(us/1000, MediaPlayer.SEEK_CLOSEST)
        status()
    }

    fun playPause() = submit {
        if (!prepared) return@submit
        if (playing) pause() else {
            if (us !in start until end) move(start)
            player?.start()
            playing = true
            worker.post(poll)
        }
    }
    fun scrub(time: Long) = submit { pause(); move(time) }
    fun pauseMovie() = submit { pause() }
    fun resetTime() = submit { startedAt = -1L; renderer?.resetHistory() }

    fun update(next: Edit, clean: Boolean) = submit {
        if (edit == next && clean == look.clean) return@submit
        val wasTrim = edit.trim
        edit = next
        look = Look(edit.recipe, edit.crop, date, clean)
        if (prepared) {
            volume()
            if (wasTrim != edit.trim) {
                pause()
                move(if (wasTrim?.startUs != edit.trim?.startUs) start else maxOf(start, end-33_334))
            }
        }
        draw()
    }

    private fun draw() {
        val graph = renderer ?: return
        if (!latched) return
        if (project?.kind == MediaKind.PHOTO) graph.drawStill(look)
        else graph.drawStream(stream ?: return, geometry ?: return, look, us)
    }

    override fun close() {
        if (closed) return
        closed = true
        worker.post {
            worker.removeCallbacks(poll)
            pending?.willNotProvideSurface()
            player?.release()
            if (project != null) stream?.close()
            releaseIfIdle()
        }
    }

    private fun releaseIfIdle() {
        if (ownedByCamera != 0) return
        renderer?.close()
        renderer = null
        target?.release()
        target = null
        thread.quitSafely()
    }
}
