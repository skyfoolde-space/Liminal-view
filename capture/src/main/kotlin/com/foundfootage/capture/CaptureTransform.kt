package com.foundfootage.capture

internal data class FocusPoint(val x: Float, val y: Float)

/** CameraX buffer dimensions, clockwise rotation to the display and crop in buffer pixels. */
internal data class CaptureTransform(
    val width: Int,
    val height: Int,
    val rotation: Int,
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = width,
    val bottom: Int = height,
) {
    /** Invert an unmirrored, center-filled preview. Both spaces have a top-left origin. */
    fun focusPoint(x: Float, y: Float, viewAspect: Float): FocusPoint? {
        if (x !in 0f..1f || y !in 0f..1f || !viewAspect.isFinite() || viewAspect <= 0f ||
            left < 0 || top < 0 || right > width || bottom > height || left >= right || top >= bottom
        ) return null

        val cropWidth = (right - left).toFloat()
        val cropHeight = (bottom - top).toFloat()
        val aspect = if (rotation == 90 || rotation == 270) cropHeight / cropWidth else cropWidth / cropHeight
        val u = 0.5f + (x - 0.5f) * minOf(1f, viewAspect / aspect)
        val v = 0.5f + (y - 0.5f) * minOf(1f, aspect / viewAspect)
        val point = when (rotation) {
            0 -> FocusPoint(u, v)
            90 -> FocusPoint(v, 1f - u)
            180 -> FocusPoint(1f - u, 1f - v)
            270 -> FocusPoint(1f - v, u)
            else -> return null
        }
        return FocusPoint((left + point.x * cropWidth) / width, (top + point.y * cropHeight) / height)
    }
}
