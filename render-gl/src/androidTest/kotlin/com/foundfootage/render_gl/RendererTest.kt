package com.foundfootage.render_gl

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.foundfootage.render_core.*
import org.junit.Assert.*
import org.junit.Test

class RendererTest {
    private val recipe = ResolvedRecipe(
        1, CameraProfile(Ref("chart"), Domain.ANALOG, 30, 1, Aspect.FOUR_THREE, emptyList(), "chart", false),
        listOf(Node(Ref("sensor_noise"),mapOf("amount" to .85, "width" to 600.0))),
        1349, Aspect.FOUR_THREE, Overlay(), AudioRecipe(), ColorContract.SRGB,
    )

    @Test fun offscreenReadbackRetainsOrientationAndClearsHistoryBetweenEdits() {
        val input = Bitmap.createBitmap(320,240,Bitmap.Config.ARGB_8888)
        input.eraseColor(Color.DKGRAY)
        input.setPixel(3,6,Color.RED)
        input.setPixel(200,201,Color.BLUE)
        FrameRenderer(ApplicationProvider.getApplicationContext(), Size(320,240)).use { renderer ->
            renderer.upload(input)
            renderer.drawStill(Look(recipe))
            val first = renderer.readStill()
            renderer.drawStill(Look(recipe, clean = true))
            val clean = renderer.readStill()
            assertEquals(Color.RED, clean.getPixel(3,6))
            assertEquals(Color.BLUE, clean.getPixel(200,201))
            assertTrue(clean.sameAs(input))
            assertFalse(clean.sameAs(first))
            renderer.drawStill(Look(recipe))
            assertTrue(renderer.readStill().sameAs(first))
            renderer.drawStill(Look(recipe.copy(overlay = Overlay(OverlayKind.REC))))
            assertFalse(renderer.readStill().sameAs(first))
        }
    }
}
