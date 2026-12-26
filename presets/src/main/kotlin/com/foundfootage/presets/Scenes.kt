package com.foundfootage.presets

import com.foundfootage.render_core.*

private fun grade(
    contrast: Double = 0.0,
    saturation: Double = 0.0,
    warmth: Double = 0.0,
    tint: Double = 0.0,
    lift: Double = 0.0,
    shadow: Double = 0.0,
    light: Double = 0.0,
) = effect("atmosphere_grade", "contrast" to contrast, "saturation" to saturation,
    "warmth" to warmth, "tint" to tint, "lift" to lift, "shadow" to shadow, "light" to light)

internal val grades = listOf(
    Atmosphere(Ref("neutral"), emptyList()),
    Atmosphere(Ref("liminal"), listOf(grade(-.18, -.37, -.09, -.2, .09, -.15, .07))),
    Atmosphere(Ref("nostalgia"), listOf(grade(-.11, .11, .32, .06, .23, .07, .17))),
    Atmosphere(Ref("dream"), listOf(grade(-.42, -.13, .18, .14, .3, -.16, .32))),
    Atmosphere(Ref("uncanny"), listOf(grade(.15, -.08, .03, .08, -.03, -.27, .02))),
    Atmosphere(Ref("dread"), listOf(grade(.32, -.24, -.2, .06, -.09, -.34, -.16))),
)

private fun wear(id: String, amount: Double): MediaCondition {
    val tape = listOf(effect("tape_jitter", amount), effect("tape_dropout", amount))
    return MediaCondition(Ref(id), mapOf(
        Domain.ANALOG to tape + effect("head_switch", amount),
        Domain.CCTV to tape,
        Domain.DIGITAL to listOf(effect("digital_block", amount), effect("frame_hold", amount)),
        Domain.FILM to listOf(effect("film_wear", amount)),
    ))
}

internal val wearLibrary = listOf(
    MediaCondition(Ref("pristine"), emptyMap()),
    wear("used", .24), wear("recovered", .55), wear("corrupted", .94),
)

private fun scene(id: String, camera: String, atmosphere: String, condition: String, strength: Double,
                  vararg adjustments: Pair<String, Double>) = SceneRecipe(
    Ref(id), Ref(camera), Ref(atmosphere), Ref(condition), strength,
    if (condition == "pristine") 0.0 else 1.0,
    listOf(effect("atmosphere_grade", *adjustments)),
)

internal val sceneLibrary = listOf(
    scene("lot_last_car", "hi8_field", "dread", "pristine", .67, "warmth" to .43, "lift" to .06),
    scene("lot_b2", "minidv_handheld", "liminal", "used", .75, "tint" to -.42, "shadow" to -.37),
    scene("lot_closing", "pocket_digital", "uncanny", "pristine", .77, "warmth" to -.35, "tint" to .31),
    scene("lot_watch", "cctv_analog", "uncanny", "used", .63, "saturation" to -.32, "contrast" to .31),
    scene("hotel_corridor", "minidv_handheld", "liminal", "pristine", .81, "warmth" to .42, "shadow" to -.29),
    scene("hotel_pool", "hi8_field", "liminal", "pristine", .68, "warmth" to -.35, "tint" to -.34, "lift" to .17),
    scene("hotel_play", "vhsc_family", "nostalgia", "used", .83, "contrast" to -.34, "saturation" to .16),
    scene("hotel_memory", "super8_color", "dream", "pristine", .72, "light" to .38, "warmth" to .28),
    scene("resort_1997", "vhsc_family", "nostalgia", "pristine", .72, "warmth" to .38, "saturation" to -.19),
    scene("resort_forgotten", "hi8_field", "liminal", "pristine", .79, "tint" to -.19, "lift" to .23),
    scene("resort_monsoon", "hi8_field", "uncanny", "used", .81, "contrast" to -.46, "tint" to -.29),
    scene("resort_last_day", "pocket_digital", "nostalgia", "pristine", .77, "shadow" to -.31, "tint" to .21),
    scene("forest_archive", "film16_documentary", "neutral", "pristine", .55, "light" to .05, "saturation" to -.08),
    scene("forest_lost", "hi8_field", "dread", "used", .73, "tint" to -.27, "contrast" to .26),
    scene("corridor_empty", "vhs_home", "liminal", "used", .84, "warmth" to .22, "tint" to -.37),
    scene("mall_dead", "vhs_home", "uncanny", "pristine", .64, "saturation" to -.27, "tint" to -.16),
)
