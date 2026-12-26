package com.foundfootage.presets

import com.foundfootage.render_core.*
import org.junit.Assert.*
import org.junit.Test

class CameraCatalogTest {
    private val catalog = CatalogImpl()

    @Test fun exactProfileSetAndDomainRules() {
        val cadences = mapOf(
            "vhs_home" to 30000, "vhsc_family" to 30000, "hi8_field" to 30000, "minidv_handheld" to 30000,
            "pocket_digital" to 15, "super8_color" to 18, "film16_documentary" to 24, "cctv_analog" to 15,
        )
        assertEquals(cadences.keys, catalog.cameras.map { it.ref.id }.toSet())
        catalog.cameras.forEach { profile ->
            assertFalse(profile.calibrated)
            assertEquals(profile.ref.id, profile.dossierId)
            assertEquals(cadences.getValue(profile.ref.id), profile.fpsNumerator)
            assertEquals(if (profile.fpsNumerator == 30000) 1001 else 1, profile.fpsDenominator)
            assertEquals(Aspect.FOUR_THREE, profile.aspect)
            val nodes = catalog.resolve(catalog.neutral(profile.ref, 42)).recipe.nodes
            assertTrue(nodes.any { it.ref.id == "tone_response" })
            assertTrue(nodes.any { it.ref.id == "virtual_cadence" })
            assertTrue(nodes.any { it.ref.id == if (profile.domain == Domain.FILM) "film_grain" else "sensor_noise" })
            assertFalse(nodes.any { catalog.module(it.ref)!!.stage == Stage.MEDIUM })
            assertTrue(nodes.all { profile.domain in catalog.module(it.ref)!!.compatible })
        }
        assertEquals(8, catalog.cameras.map { it.nodes }.distinct().size)
    }

    @Test fun sharedVhsMediumDifferentFrontEnds() {
        fun node(id: String, module: String) =
            catalog.camera(Ref(id))!!.nodes.first { it.ref.id == module }
        assertEquals(node("vhs_home", "luma_chroma_bandwidth"), node("vhsc_family", "luma_chroma_bandwidth"))
        listOf("sensor_noise", "exposure_lag", "optics_softness").forEach {
            assertNotEquals(node("vhs_home", it), node("vhsc_family", it))
        }
    }

    @Test fun compatibleWearAndNoUnrequestedAudioOrGraphics() {
        for (camera in catalog.cameras) for (grade in catalog.atmospheres) for (condition in catalog.conditions) {
            val result = catalog.resolve(catalog.neutral(camera.ref, 4).copy(
                atmosphere = grade.ref, condition = condition.ref, conditionStrength = 1.0))
            assertTrue(result.notices.isEmpty())
            assertEquals(AudioMode.ORIGINAL, result.recipe.audio.mode)
            assertEquals(OverlayKind.NONE, result.recipe.overlay.kind)
            val damage = result.recipe.nodes.filter { catalog.module(it.ref)!!.stage == Stage.MEDIUM }
            assertEquals(condition.ref.id == "pristine", damage.isEmpty())
            assertTrue(damage.all { camera.domain in catalog.module(it.ref)!!.compatible })
        }
    }

    @Test fun sceneSelectionAndSwitching() {
        val expected = listOf("lot_last_car", "lot_b2", "lot_closing", "lot_watch", "hotel_corridor", "hotel_pool",
            "hotel_play", "hotel_memory", "resort_1997", "resort_forgotten", "resort_monsoon", "resort_last_day",
            "forest_archive", "forest_lost", "corridor_empty", "mall_dead")
        assertEquals(expected, catalog.scenes.map { it.ref.id })
        assertEquals(6, catalog.atmospheres.size)
        assertEquals(4, catalog.conditions.size)
        for (scene in catalog.scenes) {
            val selection = catalog.selectScene(scene.ref, 50)
            assertTrue(catalog.resolve(selection).notices.isEmpty())
            val switched = catalog.switchCamera(selection, Ref("super8_color"))
            assertEquals(scene.atmosphere, switched.atmosphere)
            assertEquals(scene.condition, switched.condition)
            assertEquals(50L, switched.seed)
            val clean = switched.copy(atmosphereStrength = 0.0, conditionStrength = 0.0)
            assertEquals(catalog.resolve(catalog.neutral(Ref("super8_color"), 50)).recipe, catalog.resolve(clean).recipe)
        }
    }
}
