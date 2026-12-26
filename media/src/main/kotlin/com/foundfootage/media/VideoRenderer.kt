package com.foundfootage.media

import android.view.Surface
import java.io.Closeable

/**
 * Created, called and closed on the same encoding worker. Source dimensions are upright.
 * Decoder auto-rotation is disabled. Apply its SurfaceTexture matrix and the clockwise source
 * rotation exactly once before the shared crop and effect graph. The encoder owns encoderSurface.
 */
fun interface VideoRendererFactory {
    fun create(
        encoderSurface: Surface,
        sourceWidth: Int,
        sourceHeight: Int,
        rotationDegrees: Int,
    ): VideoRenderer
}

interface VideoRenderer : Closeable {
    /** Owned by this renderer until close. */
    val decoderSurface: Surface

    /** Wait with a timeout and latch exactly one decoded frame using updateTexImage. */
    fun awaitFrame()

    /** Prime temporal state only. Never swap the encoder surface during pre-roll. */
    fun preRoll(sourceTimeUs: Long) {}

    /**
     * A latched frame may be sampled several times. Use the original clip timeline for effects.
     * Set EGL presentation time to outputTimeUs * 1000 and swap the encoder surface once.
     */
    fun renderToEncoder(sourceTimeUs: Long, outputTimeUs: Long)
}
