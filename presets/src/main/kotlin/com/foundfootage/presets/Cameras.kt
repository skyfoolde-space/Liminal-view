package com.foundfootage.presets

import com.foundfootage.render_core.*

internal fun effect(id: String, amount: Double) = Node(Ref(id), mapOf("amount" to amount))
internal fun effect(id: String, vararg params: Pair<String, Double>) = Node(Ref(id), mapOf(*params))

private fun optics(softness: Double, distortion: Double, vignette: Double, diffusion: Double, fringe: Double) =
    listOf(effect("optics_softness", softness), effect("distortion", distortion),
        effect("vignette", vignette), effect("diffusion", diffusion), effect("aberration", fringe))

private fun tone(shoulder: Double, clip: Double, contrast: Double, black: Double, saturation: Double, warmth: Double) =
    effect("tone_response", "shoulder" to shoulder, "clip" to clip, "contrast" to contrast,
        "black" to black, "saturation" to saturation, "warmth" to warmth)

private fun electronic(width: Double, luma: Double, chroma: Double, edge: Double, exposure: Double, balance: Double) =
    listOf(effect("sensor_noise", "width" to width, "amount" to luma, "chroma" to chroma),
        effect("edge_enhance", edge), effect("exposure_lag", exposure), effect("wb_drift", balance))

private fun analog(width: Double, lumaLoss: Double, chromaLoss: Double, delay: Double) =
    listOf(effect("luma_chroma_bandwidth", "width" to width, "luma" to lumaLoss, "chroma" to chromaLoss),
        effect("chroma_delay", delay))

private fun digital(width: Double, quantize: Double, chroma: Double) =
    effect("digital_sampling", "width" to width, "amount" to 1.0, "quantize" to quantize, "chroma" to chroma)

private fun film(width: Double, grain: Double, weave: Double, flicker: Double, halation: Double) =
    listOf(effect("film_grain", "width" to width, "amount" to grain), effect("film_weave", weave),
        effect("film_flicker", flicker), effect("halation", halation))

private fun camera(id: String, domain: Domain, fps: Int, response: List<Node>) = CameraProfile(
    Ref(id), domain, fps, if (fps == 30000) 1001 else 1, Aspect.FOUR_THREE,
    response + effect("virtual_cadence", 1.0), id, calibrated = false,
)

// Experimental artistic starting points, not measurements. VHS and VHS-C share a transport.
private val vhs = analog(640.0, .76, .92, .48)
internal val cameraLibrary = listOf(
    camera("vhs_home", Domain.ANALOG, 30000,
        optics(.32, .16, .28, .26, .17) + electronic(600.0, .23, .29, .11, .42, .26) +
            tone(.16, .31, -.07, .18, -.12, .28) + effect("field_motion", .57) + vhs),
    camera("vhsc_family", Domain.ANALOG, 30000,
        optics(.44, .35, .41, .34, .29) + electronic(540.0, .34, .39, .23, .78, .56) +
            tone(.12, .46, .07, .1, .16, .11) + effect("field_motion", .53) + vhs),
    camera("hi8_field", Domain.ANALOG, 30000,
        optics(.18, .17, .23, .38, .16) + electronic(768.0, .35, .33, .38, .57, .27) +
            tone(.14, .39, .16, -.09, .05, -.07) + effect("field_motion", .42) +
            analog(768.0, .32, .52, .21)),
    camera("minidv_handheld", Domain.DIGITAL, 30000,
        optics(.08, .13, .14, .12, .1) + electronic(720.0, .18, .17, .74, .29, .19) +
            tone(.07, .41, .21, -.1, .1, -.12) + effect("field_motion", .51) + digital(720.0, .22, .84)),
    camera("pocket_digital", Domain.DIGITAL, 15,
        optics(.26, .42, .46, .08, .31) + electronic(320.0, .49, .43, .48, .69, .44) +
            tone(.02, .73, .39, -.2, .22, .05) + digital(320.0, .71, .53)),
    camera("super8_color", Domain.FILM, 18,
        optics(.41, .22, .55, .46, .23) + film(660.0, .68, .53, .44, .62) +
            tone(.9, .03, .12, .22, .25, .39)),
    camera("film16_documentary", Domain.FILM, 24,
        optics(.12, .06, .26, .17, .08) + film(1260.0, .44, .17, .16, .32) +
            tone(.76, .04, .22, .02, -.11, .11)),
    camera("cctv_analog", Domain.CCTV, 15,
        optics(.52, .72, .48, .3, .13) + electronic(460.0, .4, .21, .52, .66, .16) +
            tone(.04, .64, .45, -.3, -.85, -.19) + analog(480.0, .69, .69, .17)),
)
