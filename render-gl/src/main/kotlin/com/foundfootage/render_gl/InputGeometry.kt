package com.foundfootage.render_gl

import com.foundfootage.render_core.Crop
import com.foundfootage.render_core.Size
import com.foundfootage.render_core.orientedCrop
import kotlin.math.roundToInt

/** Source window is in the producer's unrotated buffer, before user framing. */
data class InputGeometry(
    val size: Size,
    val rotation: Int = 0,
    val window: Crop = Crop.Full,
    val cameraTransform: Boolean = false,
) {
    init { require(rotation in setOf(0, 90, 180, 270)) }
    val display: Size
        get() {
            val w = (size.width * window.width).roundToInt().coerceAtLeast(1)
            val h = (size.height * window.height).roundToInt().coerceAtLeast(1)
            return if (rotation % 180 == 0) Size(w, h) else Size(h, w)
        }
}

internal fun FloatArray.at(x: Float, y: Float) =
    floatArrayOf(this[0] * x + this[3] * y + this[6], this[1] * x + this[4] * y + this[7])

/** Column-major transform from output GL UV to the texture's native GL UV. */
internal fun textureMap(input: InputGeometry, target: Size, crop: Crop, producer: FloatArray): FloatArray {
    val region = orientedCrop(input.display, crop, target)
    val rect = input.window
    // CameraX reports the required rotation. Remove the HAL's own orientation and mirror
    // while preserving its texel inset, so both lenses match the unmirrored clean stream.
    val a = producer[0] + producer[4]
    val b = producer[1] + producer[5]
    fun point(x: Int, y: Int): Pair<Float, Float> {
        val u = region.left + region.width * x
        val v = region.bottom - region.height * y
        val (px, py) = when (input.rotation) {
            90 -> v to 1.0 - u
            180 -> 1.0 - u to 1.0 - v
            270 -> 1.0 - v to u
            else -> u to v
        }
        val s = (rect.left + px * rect.width).toFloat()
        val t = (1 - rect.top - py * rect.height).toFloat()
        return if (input.cameraTransform) {
            producer[12] + minOf(a, 0f) + kotlin.math.abs(a) * s to
                producer[13] + maxOf(b, 0f) - kotlin.math.abs(b) * t
        } else {
            producer[12] + producer[0] * s + producer[4] * t to
                producer[13] + producer[1] * s + producer[5] * t
        }
    }
    val (x, y) = point(0, 0)
    val (sx, sy) = point(1, 0)
    val (tx, ty) = point(0, 1)
    return floatArrayOf(sx - x, sy - y, 0f, tx - x, ty - y, 0f, x, y, 1f)
}
