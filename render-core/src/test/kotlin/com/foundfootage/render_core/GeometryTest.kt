package com.foundfootage.render_core

import org.junit.Assert.*
import org.junit.Test

class GeometryTest {
    @Test fun outputCanvases() {
        val wide = Aspect.SIXTEEN_NINE
        val standard = Aspect.FOUR_THREE
        for ((aspect, tier, size) in listOf(
            Triple(wide, Tier.HD, Size(1920, 1080)),
            Triple(standard, Tier.HD, Size(1440, 1080)),
            Triple(wide, Tier.SD, Size(1280, 720)),
            Triple(standard, Tier.SD, Size(960, 720)),
        )) {
            assertEquals(size, outputSize(aspect, tier, false))
            assertEquals(Size(size.height, size.width), outputSize(aspect, tier, true))
        }
    }

    @Test fun cropIsCenteredInOrientedCoordinates() {
        val wide = Size(1920, 1080)
        assertEquals(Crop(.125, 0.0, .875, 1.0), orientedCrop(wide, Crop.Full, Size(1440, 1080)))
        assertEquals(Crop(0.0, .125, 1.0, .875), orientedCrop(Size(1080, 1920), Crop.Full, Size(1080, 1440)))
        val selection = Crop(.4, .5, .9, 1.0)
        assertEquals(Crop(.4, .5, .9, 1.0), orientedCrop(wide, selection, wide))
    }

    @Test fun invalidRegionsCannotReachTheGpu() {
        assertThrows(IllegalArgumentException::class.java) { Crop(.5, .1, .4, .8) }
        assertThrows(IllegalArgumentException::class.java) { Crop(0.0, 0.0, 1.01, 1.0) }
        assertThrows(IllegalArgumentException::class.java) { Trim(42, 42) }
    }
}
