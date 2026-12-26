package com.foundfootage.render_core

enum class ColorContract { SDR_BT709_LIMITED, SDR_BT709_FULL, SRGB }

fun outputSize(aspect: Aspect, tier: Tier, portrait: Boolean): Size {
    val short = if (tier == Tier.HD) 1080 else 720
    val long = if (aspect == Aspect.FOUR_THREE) short * 4 / 3 else short * 16 / 9
    return if (portrait) Size(short, long) else Size(long, short)
}

/** Fit the output inside the selection without stretching or reaching outside retained pixels. */
fun orientedCrop(source: Size, crop: Crop, output: Size): Crop {
    val ratio = output.aspect / source.aspect
    val dx = ((crop.width - crop.height * ratio) / 2).coerceAtLeast(0.0)
    val dy = ((crop.height - crop.width / ratio) / 2).coerceAtLeast(0.0)
    return Crop(crop.left + dx, crop.top + dy, crop.right - dx, crop.bottom - dy)
}
