package com.foundfootage.render_gl

import com.foundfootage.render_core.*
import org.junit.Assert.*
import org.junit.Test

class FramePlanTest {
    private val identity = FloatArray(16) { if (it % 5 == 0) 1f else 0f }
    private val screen = Size(1920, 1080)
    private val portrait = Size(1080, 1920)

    @Test fun clockwiseRotationsUseDisplayCropThenInverseRotation() {
        for ((angle, xy) in listOf(0 to (0f to 1f), 90 to (0f to 0f), 180 to (1f to 0f), 270 to (1f to 1f))) {
            val transform = textureMap(InputGeometry(screen, angle), if (angle % 180 == 0) screen else portrait, Crop.Full, identity)
            assertArrayEquals(floatArrayOf(xy.first, xy.second), transform.at(0f, 1f), .0001f)
        }
    }

    @Test fun cameraProducerRotationAndMirrorAreStrippedWithoutLosingInset() {
        val producer = identity.copyOf().apply {
            this[0] = 0f; this[4] = .96f; this[1] = -.98f; this[5] = 0f
            this[12] = .02f; this[13] = .99f
        }
        val map = textureMap(InputGeometry(screen, 90, cameraTransform = true), portrait, Crop.Full, producer)
        assertArrayEquals(floatArrayOf(.02f, .99f), map.at(0f, 1f), .0001f)
        assertArrayEquals(floatArrayOf(.98f, .01f), map.at(1f, 0f), .0001f)
    }

    @Test fun sourceWindowAndCreativeReframeRemainIndependent() {
        val input = InputGeometry(Size(2000, 1200), 0, Crop(.02, .05, .98, .95))
        val map = textureMap(input, Size(1440, 1080), Crop.Full, identity)
        assertArrayEquals(floatArrayOf(.14f, .95f), map.at(0f, 1f), .0001f)
        val close = textureMap(input, screen, Crop(.5, 0.0, 1.0, .5), identity)
        assertArrayEquals(floatArrayOf(.5f, .5f), close.at(0f, 0f), .0001f)
        assertArrayEquals(floatArrayOf(.98f, .95f), close.at(1f, 1f), .0001f)
    }

    private fun recipe(fps: Int, vararg nodes: Node): ResolvedRecipe = ResolvedRecipe(
        1, CameraProfile(Ref("test"), Domain.DIGITAL, fps, 1, Aspect.FOUR_THREE, emptyList(), "test", false),
        nodes.toList() + Node(Ref("virtual_cadence"), mapOf("amount" to 1.0)), 77, Aspect.FOUR_THREE,
        Overlay(), AudioRecipe(), ColorContract.SRGB,
    )

    @Test fun sampleClockHoldsBetweenTicksAndResetsOnSeek() {
        val clock = FrameClock()
        val plan = FramePlan(recipe(15))
        assertEquals(Step.RESET, clock.step(plan, 0))
        assertEquals(Step.HOLD, clock.step(plan, 33_333))
        assertEquals(Step.NEXT, clock.step(plan, 66_667))
        assertEquals(Step.RESET, clock.step(plan, 1_500_000))
        assertEquals(Step.RESET, clock.step(plan, 200_000))
        assertEquals(Step.RESET, clock.step(FramePlan(recipe(18)), 200_000))
    }

    @Test fun noiseAndEventTimeAreFunctionsOfRecipeAndSourceTime() {
        val nodes = arrayOf(Node(Ref("digital_block"), mapOf("amount" to .8)),
            Node(Ref("sensor_noise"), mapOf("amount" to .3, "width" to 480.0)),
            Node(Ref("tape_jitter"), mapOf("amount" to .8), enabled = false))
        val a = FramePlan(recipe(30, *nodes))
        val b = FramePlan(recipe(30, *nodes))
        assertEquals(0f, a.amount("tape_jitter"), 0f)
        assertEquals(480f, a.amount("sensor_noise", "width"), 0f)
        val burst = (0..500).map { it * 33333L }.first { a.event("digital_block", it) > 0 }
        assertEquals(a.event("digital_block", burst), b.event("digital_block", burst), 0f)
        assertEquals(a.noise(burst), b.noise(burst))
        assertNotEquals(a.noise(burst), b.noise(burst + 40_000))
        assertNotEquals(a.noise(burst), FramePlan(recipe(30, *nodes).copy(seed = 90)).noise(burst))
        assertEquals(0f, a.event("frame_hold", burst), 0f)
    }
}
