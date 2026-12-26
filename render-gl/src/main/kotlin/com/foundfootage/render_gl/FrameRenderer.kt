package com.foundfootage.render_gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext.GL_TEXTURE_EXTERNAL_OES
import android.opengl.GLES30.*
import android.opengl.GLUtils
import android.view.Surface
import com.foundfootage.render_core.Crop
import com.foundfootage.render_core.ResolvedRecipe
import com.foundfootage.render_core.Size
import java.io.Closeable
import java.nio.ByteBuffer
import kotlin.math.roundToInt

data class Look(
    val recipe: ResolvedRecipe,
    val crop: Crop = Crop.Full,
    val captureDate: String? = null,
    val clean: Boolean = false,
)

/** Keep alive until the camera or decoder has finished with its surface. */
class FrameStream internal constructor() : Closeable {
    internal val name = makeTexture(GL_TEXTURE_EXTERNAL_OES)
    val texture = SurfaceTexture(name)
    val surface = Surface(texture)
    override fun close() {
        texture.setOnFrameAvailableListener(null)
        surface.release()
        texture.release()
        glDeleteTextures(1, intArrayOf(name), 0)
    }
}

/**
 * One single-threaded EGL session, shared by all source types. A null window is an
 * offscreen still export. Only that path ever reads pixels back to the CPU.
 */
class FrameRenderer(
    context: Context,
    target: Size,
    private val window: Surface? = null,
    private val encoder: Boolean = false,
) : Closeable {
    private val egl = EglTarget(target, window, encoder)
    private val assets = context.assets
    private val graph: Graph
    private val bitmapProgram by lazy { Program(assets, "bitmap") }
    private val externalProgram by lazy { Program(assets, "external") }
    private val bitmapTexture by lazy { makeTexture() }
    private val matrix = FloatArray(16)
    private var targetSize = target
    private var input: InputGeometry? = null
    private var settings: Look? = null
    private lateinit var plan: FramePlan
    private var closed = false
    private var still: InputGeometry? = null

    init {
        try {
            glDisable(GL_DITHER)
            graph = Graph(assets)
            resize(target)
        } catch (failure: Throwable) {
            egl.close()
            throw failure
        }
    }

    fun resize(size: Size) {
        egl.checkThread()
        require(window != null && !encoder || size == targetSize)
        targetSize = size
        val scale = if (window != null && !encoder)
            minOf(1.0, 1280.0 / maxOf(size.width, size.height)) else 1.0
        graph.allocate(Size((size.width * scale).roundToInt().coerceAtLeast(1),
            (size.height * scale).roundToInt().coerceAtLeast(1)))
    }

    fun stream(): FrameStream {
        egl.checkThread()
        return FrameStream()
    }

    fun resetHistory() = graph.reset()

    fun upload(bitmap: Bitmap) {
        egl.checkThread()
        glBindTexture(GL_TEXTURE_2D, bitmapTexture)
        GLUtils.texImage2D(GL_TEXTURE_2D, 0, bitmap, 0)
        glCheck("photo upload")
        still = InputGeometry(Size(bitmap.width, bitmap.height))
        graph.reset()
    }

    fun drawStill(look: Look) {
        val source = checkNotNull(still)
        val flip = FloatArray(16).apply { this[0] = 1f; this[5] = -1f; this[13] = 1f }
        draw(source, look, 0, null, true) {
            with(bitmapProgram) {
                use()
                texture("uSource", bitmapTexture)
                transform(textureMap(source, targetSize, look.crop, flip))
                draw()
            }
        }
    }

    /** The caller latches exactly once with updateTexImage, then may reuse the frame. */
    fun drawStream(stream: FrameStream, geometry: InputGeometry, look: Look, sourceUs: Long,
                   outputUs: Long? = null, present: Boolean = true) {
        draw(geometry, look, sourceUs, outputUs, present) {
            stream.texture.getTransformMatrix(matrix)
            with(externalProgram) {
                use()
                texture("uSource", stream.name, target = GL_TEXTURE_EXTERNAL_OES)
                transform(textureMap(geometry, targetSize, look.crop, matrix))
                draw()
            }
        }
    }

    private fun draw(geometry: InputGeometry, look: Look, us: Long, outputUs: Long?, present: Boolean,
                     normalize: () -> Unit) {
        egl.checkThread()
        check(!closed)
        if (input != geometry || settings != look) {
            input = geometry
            settings = look
            plan = FramePlan(look.recipe)
            graph.reset()
        }
        graph.render(plan, us, look.captureDate, look.clean, normalize)
        if (present) {
            graph.display(targetSize, flip = window == null)
            if (window != null) {
                require(!encoder || outputUs != null)
                egl.present(outputUs)
            }
        }
    }

    fun readStill(): Bitmap {
        egl.checkThread()
        check(window == null)
        val (w, h) = targetSize
        val bytes = ByteBuffer.allocateDirect(w * h * 4)
        glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, bytes)
        glCheck("photo readback")
        bytes.rewind()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(bytes) }
    }

    override fun close() {
        if (!closed) {
            closed = true
            egl.close() // destroys every program, texture and framebuffer owned by this context
        }
    }
}
