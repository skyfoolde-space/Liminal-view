package com.foundfootage.render_core

import org.junit.Assert.*
import org.junit.Test

class ResolverTest {
    private val sensor = Ref("sensor_noise", 1)
    private val film = Ref("film_grain", 1)
    private val profile = Ref("test_camera", 1)
    private val grade = Ref("test_grade", 1)
    private val wear = Ref("wear", 1)
    private val scene = Ref("street", 1)
    private fun noise(value: Double) = Node(sensor, mapOf("amount" to value))
    private val source = mutableListOf(noise(.1))
    private val catalog = object : Catalog {
        override fun camera(ref: Ref) = CameraProfile(profile, Domain.ANALOG, 30000, 1001,
            Aspect.FOUR_THREE, source, "test_camera", false).takeIf { ref == profile }
        override fun atmosphere(ref: Ref) = Atmosphere(grade, listOf(noise(.2))).takeIf { ref == grade }
        override fun condition(ref: Ref) = MediaCondition(wear, mapOf(Domain.ANALOG to listOf(noise(.3)))).takeIf { ref == wear }
        override fun scene(ref: Ref) = SceneRecipe(scene, profile, grade, wear, 1.0, 1.0, listOf(noise(.4))).takeIf { ref == scene }
        override fun module(ref: Ref) = moduleSpecs().find { it.ref == ref }
    }
    private val selection = Selection(profile, grade, wear, 1.0, 1.0, scene, listOf(noise(.5)), Aspect.FOUR_THREE, 7L)
    private fun resolution(s: Selection) = resolve(s, catalog, setOf(sensor, film))
    private fun value(s: Selection) = resolution(s).recipe.nodes.single().params["amount"]!!

    @Test fun precedenceAndZeroStrength() {
        assertEquals(.5, value(selection), 1e-9)
        val sceneOnly = selection.copy(overrides = emptyList())
        assertEquals(.4, value(sceneOnly), 1e-9)
        val worn = sceneOnly.copy(scene = null)
        assertEquals(.3, value(worn), 1e-9)
        val pristine = worn.copy(conditionStrength = 0.0)
        assertEquals(.2, value(pristine), 1e-9)
        assertEquals(.1, value(pristine.copy(atmosphereStrength = 0.0)), 1e-9)
    }

    @Test fun incompatibleNotice() {
        val result = resolution(selection.copy(overrides = listOf(Node(film, mapOf("amount" to .7)))))
        assertTrue(result.notices.isNotEmpty())
        assertFalse(result.recipe.nodes.any { it.ref == film && it.enabled })
    }

    @Test fun immutableEvenIfCallerChangesCollections() {
        val params = mutableMapOf("amount" to .7)
        val snapshot = resolution(selection.copy(overrides = listOf(Node(sensor, params)))).recipe
        params.clear()
        source.clear()
        assertEquals(.7, snapshot.nodes.single().params["amount"]!!, 0.0)
        assertEquals(.1, snapshot.profile.nodes.single().params["amount"]!!, 0.0)
    }

    @Test fun missingReferenceAndBadParametersRejected() {
        assertThrows(IllegalArgumentException::class.java) { resolution(selection.copy(camera = Ref("absent", 1))) }
        assertThrows(IllegalArgumentException::class.java) { resolution(selection.copy(overrides = listOf(noise(Double.NaN)))) }
        assertThrows(IllegalArgumentException::class.java) { resolution(selection.copy(overrides = listOf(noise(2.0)))) }
        assertThrows(IllegalArgumentException::class.java) { resolution(selection.copy(overrides = listOf(Node(sensor, mapOf("bad" to .1))))) }
    }
}
