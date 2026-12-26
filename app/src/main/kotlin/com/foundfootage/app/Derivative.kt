package com.foundfootage.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.os.Handler
import android.os.Looper
import com.foundfootage.media.MediaFailure
import com.foundfootage.media.VideoExporter
import com.foundfootage.media.VideoRenderer
import com.foundfootage.media.VideoRendererFactory
import com.foundfootage.presets.Edit
import com.foundfootage.projects.MediaKind
import com.foundfootage.projects.MediaProject
import com.foundfootage.render_core.AudioMode
import com.foundfootage.render_core.Size
import com.foundfootage.render_gl.FrameRenderer
import com.foundfootage.render_gl.InputGeometry
import com.foundfootage.render_gl.Look
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.runBlocking

internal fun decodeStill(file: File, maxEdge: Int): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, header, _ ->
        // ImageDecoder applies EXIF, including mirrored cases, before this bitmap reaches GL.
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        val w = header.size.width
        val h = header.size.height
        val ratio = maxEdge.toDouble() / maxOf(w,h)
        if (ratio < 1.0) decoder.setTargetSize((w*ratio).roundToInt().coerceAtLeast(1),
            (h*ratio).roundToInt().coerceAtLeast(1))
    }

internal fun MediaProject.captureDate(): String? = if (imported) null else
    Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate().toString()

/** Latch on the codec worker. The listener only signals, it never touches EGL. */
internal fun videoGraph(context: Context, size: Size, look: Look) =
    VideoRendererFactory { encoder, width, height, angle ->
        val coded = if (angle % 180 == 0) Size(width, height) else Size(height, width)
        val geometry = InputGeometry(coded, angle)
        val renderer = FrameRenderer(context, size, encoder, encoder = true)
        try {
            val input = renderer.stream()
            val arrived = Semaphore(0)
            input.texture.setOnFrameAvailableListener({ arrived.release() }, Handler(Looper.getMainLooper()))
            object : VideoRenderer {
                override val decoderSurface = input.surface
                override fun awaitFrame() {
                    if (!arrived.tryAcquire(5, TimeUnit.SECONDS)) {
                        throw MediaFailure("The video decoder stopped responding. Try SD or a shorter clip.")
                    }
                    input.texture.updateTexImage()
                }
                override fun preRoll(sourceTimeUs: Long) =
                    renderer.drawStream(input, geometry, look, sourceTimeUs, present = false)
                override fun renderToEncoder(sourceTimeUs: Long, outputTimeUs: Long) =
                    renderer.drawStream(input, geometry, look, sourceTimeUs, outputTimeUs)
                override fun close() {
                    try { input.close() } finally { renderer.close() }
                }
            }
        } catch (failure: Throwable) {
            renderer.close()
            throw failure
        }
    }

internal suspend fun renderDerivative(context: Context, project: MediaProject, edit: Edit, file: File,
                                      checkpoint: suspend (Float) -> Unit) {
    val source = checkNotNull(project.source)
    val info = checkNotNull(project.info)
    val size = edit.output(info)
    val look = Look(edit.recipe, edit.crop, project.captureDate())
    val video = project.kind == MediaKind.VIDEO
    val duration = edit.trim?.durationUs ?: info.durationUs
    val expected = if (video) (size.width.toLong()*size.height + 64_000) * (duration / 1_000_000 + 1)
        else 8_000_000L
    if (source.usableSpace < 2*expected + 64_000_000L)
        throw MediaFailure("Free space for the render and its verified copy. Try SD or a shorter trim.")
    checkpoint(.01f)
    if (video) {
        if (edit.recipe.audio.mode == AudioMode.CUSTOM) {
            throw MediaFailure("Choose original sound or mute for this export.")
        }
        VideoExporter.export(source, file, size.width, size.height, videoGraph(context, size, look),
            edit.trim?.startUs ?: 0L, edit.trim?.endUs, edit.recipe.audio.mode == AudioMode.MUTE) { progress ->
            // This callback is synchronous and rate-limited to each percent. EGL must
            // stay bound on the same thread while the repository writes progress.
            runBlocking { checkpoint(.02f + .94f * progress.toFloat()) }
        }
    } else {
        val bitmap = decodeStill(source, 3072)
        val result = try {
            FrameRenderer(context, size).use {
                it.upload(bitmap)
                it.drawStill(look)
                it.readStill()
            }
        } finally { bitmap.recycle() }
        try {
            checkpoint(.76f)
            check(file.createNewFile())
            file.outputStream().use { stream ->
                check(result.compress(Bitmap.CompressFormat.JPEG, 96, stream))
                stream.fd.sync()
            }
        } finally { result.recycle() }
    }
    checkpoint(.97f)
}
