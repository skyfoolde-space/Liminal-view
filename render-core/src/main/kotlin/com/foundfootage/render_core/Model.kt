package com.foundfootage.render_core

private val identifier = Regex("[a-z][a-z0-9_]{0,63}")

data class Ref(val id: String, val version: Int = 1) {
    init {
        require(id.matches(identifier) && version > 0) { "Invalid identifier or version" }
    }
}

enum class Domain { ANALOG, DIGITAL, FILM, CCTV }
enum class Stage { NORMALIZE, OPTICS, SENSOR, GRADE, SAMPLE, GRAPHICS_PRE, MEDIUM, GRAPHICS_POST, PRESENT }
enum class Aspect { FOUR_THREE, SIXTEEN_NINE }
enum class Tier { HD, SD }

data class Size(val width: Int, val height: Int) {
    init {
        require(width > 0 && height > 0)
    }

    val portrait get() = height > width
    val aspect get() = width.toDouble() / height
}

/** Normalized, with the origin at the top left of the oriented source. */
data class Crop(val left: Double, val top: Double, val right: Double, val bottom: Double) {
    init {
        require(left >= 0 && top >= 0 && right <= 1 && bottom <= 1 && right > left && bottom > top)
    }

    val width get() = right - left
    val height get() = bottom - top

    companion object {
        val Full = Crop(0.0, 0.0, 1.0, 1.0)
    }
}

/** Start inclusive and end exclusive on the original clip's timeline. */
data class Trim(val startUs: Long, val endUs: Long) {
    init {
        require(startUs >= 0 && endUs > startUs)
    }

    val durationUs get() = endUs - startUs
}
