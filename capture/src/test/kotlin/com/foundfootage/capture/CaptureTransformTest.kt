package com.foundfootage.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CaptureTransformTest {
    private fun checkPoint(
        transform: CaptureTransform, x: Float, y: Float, viewAspect: Float,
        expectedX: Float, expectedY: Float,
    ) {
        val point = transform.focusPoint(x, y, viewAspect)!!
        assertEquals(expectedX, point.x, 0.00001f)
        assertEquals(expectedY, point.y, 0.00001f)
    }

    @Test fun landscapeUnmirroredCropAndRotation() {
        val landscape = CaptureTransform(1920, 1080, 0)
        checkPoint(landscape, 0f, 0.2f, 4f / 3, 0.125f, 0.2f)
        checkPoint(landscape.copy(rotation = 180), 0f, 0.2f, 4f / 3, 0.875f, 0.8f)
    }

    @Test fun portraitMapsIntoCameraBuffer() {
        val portrait = CaptureTransform(1920, 1080, 90)
        checkPoint(portrait, 0.2f, 0f, 3f / 4, 0.125f, 0.8f)
        checkPoint(portrait.copy(rotation = 270), 0.2f, 0f, 3f / 4, 0.875f, 0.2f)
    }

    @Test fun viewportOffsetAndCropAreBothInverted() {
        val transform = CaptureTransform(2000, 1600, 0, 200, 100, 1800, 1300)
        checkPoint(transform, 1f, 0f, 1f, 0.8f, 0.0625f)
        checkPoint(transform.copy(rotation = 90), 0f, 1f, 1f, 0.8f, 0.8125f)
    }

    @Test fun rejectInvalidTapAndUnreadyGeometry() {
        val transform = CaptureTransform(640, 480, 0)
        assertNull(transform.focusPoint(0.4f, -0.1f, 1f))
        assertNull(transform.focusPoint(Float.NaN, 0.1f, 1f))
        assertNull(transform.focusPoint(0.4f, 0.1f, Float.POSITIVE_INFINITY))
        assertNull(transform.focusPoint(0.4f, 0.1f, 0f))
        assertNull(transform.copy(rotation = 75).focusPoint(0.4f, 0.1f, 1f))
        assertNull(transform.copy(right = 800).focusPoint(0.4f, 0.1f, 1f))
    }
}
