package com.foundfootage.render_core

import java.util.Collections

interface Catalog {
    fun camera(ref: Ref): CameraProfile?
    fun atmosphere(ref: Ref): Atmosphere?
    fun condition(ref: Ref): MediaCondition?
    fun scene(ref: Ref): SceneRecipe?
    fun module(ref: Ref): ModuleSpec?
}

data class Resolution(val recipe: ResolvedRecipe, val notices: List<String>)

private fun List<Node>.snapshot(): List<Node> = Collections.unmodifiableList(map {
    it.copy(params = Collections.unmodifiableMap(LinkedHashMap(it.params)))
})

/**
 * Resolve on an edit, never per frame. Overlays update only supplied keys. An intensity
 * interpolates from the preceding layer, so zero never erases inherent equipment traits.
 */
fun resolve(selection: Selection, catalog: Catalog, available: Set<Ref>): Resolution {
    val profile = requireNotNull(catalog.camera(selection.camera)) { "Unknown camera version" }
    val grade = requireNotNull(catalog.atmosphere(selection.atmosphere)) { "Unknown atmosphere version" }
    val wear = requireNotNull(catalog.condition(selection.condition)) { "Unknown condition version" }
    val scene = selection.scene?.let { requireNotNull(catalog.scene(it)) { "Unknown scene version" } }
    val resolved = linkedMapOf<Ref, Node>()
    val notices = mutableSetOf<String>()

    fun layer(nodes: List<Node>, strength: Double = 1.0) {
        require(nodes.distinctBy { it.ref }.size == nodes.size) { "Duplicate module" }
        for (node in nodes) {
            val spec = requireNotNull(catalog.module(node.ref)) { "Unknown module version" }
            val previous = resolved[node.ref]
            val values = spec.params.mapValuesTo(linkedMapOf()) { (key, param) ->
                previous?.params?.get(key) ?: param.default
            }
            node.params.forEach { (key, target) ->
                val param = requireNotNull(spec.params[key]) { "Unknown parameter" }
                require(target in param.min..param.max) { "Parameter outside supported range" }
                val base = values.getValue(key)
                values[key] = if (strength == 1.0) target else base + (target - base) * strength
            }
            if (strength == 0.0) continue
            val label = node.ref.id.replace('_', ' ')
            if (profile.domain !in spec.compatible) {
                notices += "This camera cannot use $label."
                continue
            }
            if (node.ref !in available && node.enabled) {
                notices += "This device cannot render $label."
                continue
            }
            resolved[node.ref] = Node(node.ref, values, node.enabled)
        }
    }

    layer(profile.nodes)
    layer(grade.nodes, selection.atmosphereStrength)
    layer(wear.perDomain[profile.domain].orEmpty(), selection.conditionStrength)
    // Scene grading follows the scene dial, even when switching equipment.
    if (scene != null) {
        val (grading, equipment) = scene.overrides.partition { catalog.module(it.ref)?.stage == Stage.GRADE }
        layer(grading, selection.atmosphereStrength)
        layer(equipment)
    }
    layer(selection.overrides)
    val ordered = resolved.values.sortedBy { requireNotNull(catalog.module(it.ref)).stage }
    val recipe = ResolvedRecipe(
        schemaVersion = 1,
        profile = profile.copy(nodes = profile.nodes.snapshot()),
        nodes = ordered.snapshot(),
        seed = selection.seed,
        aspect = selection.aspect,
        overlay = selection.overlay,
        audio = selection.audio,
        colorContract = ColorContract.SRGB,
    )
    return Resolution(recipe, notices.toList())
}
