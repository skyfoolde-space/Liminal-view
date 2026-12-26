package com.foundfootage.presets

import com.foundfootage.render_core.*

class CatalogImpl : Catalog {
    val cameras = cameraLibrary
    val atmospheres = grades
    val conditions = wearLibrary
    val scenes = sceneLibrary
    private val modules = moduleSpecs().associateBy { it.ref }

    override fun camera(ref: Ref) = cameras.find { it.ref == ref }
    override fun atmosphere(ref: Ref) = atmospheres.find { it.ref == ref }
    override fun condition(ref: Ref) = conditions.find { it.ref == ref }
    override fun scene(ref: Ref) = scenes.find { it.ref == ref }
    override fun module(ref: Ref) = modules[ref]

    fun neutral(camera: Ref, seed: Long) = Selection(camera, Ref("neutral"), Ref("pristine"),
        1.0, 0.0, null, emptyList(), requireNotNull(camera(camera)).aspect, seed)

    fun selectScene(ref: Ref, seed: Long): Selection {
        val scene = requireNotNull(scene(ref))
        return neutral(scene.camera, seed).copy(
            scene = ref, atmosphere = scene.atmosphere, condition = scene.condition,
            atmosphereStrength = scene.atmosphereStrength, conditionStrength = scene.conditionStrength,
        )
    }

    fun switchCamera(selection: Selection, ref: Ref): Selection {
        requireNotNull(camera(ref))
        return selection.copy(camera = ref)
    }

    fun resolve(selection: Selection) = resolve(selection, this, modules.keys)
}

/** Stored as a unit so a later render never depends on the UI's current selection. */
data class Edit(
    val selection: Selection,
    val recipe: ResolvedRecipe,
    val trim: Trim? = null,
    val crop: Crop = Crop.Full,
    val tier: Tier = Tier.HD,
) {
    init {
        require(selection.seed == recipe.seed && selection.camera == recipe.profile.ref)
        require(selection.aspect == recipe.aspect && selection.audio == recipe.audio && selection.overlay == recipe.overlay)
        require(crop.width >= .1 && crop.height >= .1)
    }
}

fun CatalogImpl.edit(selection: Selection) = Edit(selection, resolve(selection).recipe)
