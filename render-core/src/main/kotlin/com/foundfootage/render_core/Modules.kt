package com.foundfootage.render_core

// Values describe the virtual format, not camera sensor measurements.
// Softness, signal loss and wear use a unit interval. Raster widths are in virtual samples.
private val definitions = buildList {
    val all = Domain.entries.toSet()
    val electronic = all - Domain.FILM
    val analog = setOf(Domain.ANALOG, Domain.CCTV)
    val digital = setOf(Domain.DIGITAL)
    val film = setOf(Domain.FILM)
    val unit = ParamSpec(0.0, 1.0)
    val signed = ParamSpec(-1.0, 1.0)
    val raster = ParamSpec(120.0, 1920.0, 720.0)

    fun module(
        id: String,
        stage: Stage,
        domains: Set<Domain> = all,
        cost: Cost = Cost.LOW,
        history: Int = 0,
        params: Map<String, ParamSpec> = mapOf("amount" to unit),
    ) {
        add(ModuleSpec(Ref(id), stage, domains, params, cost, history))
    }

    module("optics_softness", Stage.OPTICS, cost = Cost.MEDIUM)
    module("distortion", Stage.OPTICS, params = mapOf("amount" to signed))
    module("vignette", Stage.OPTICS)
    module("diffusion", Stage.OPTICS, cost = Cost.HIGH)
    module("halation", Stage.OPTICS, film, Cost.HIGH)
    module("aberration", Stage.OPTICS, cost = Cost.MEDIUM)

    module("film_grain", Stage.SENSOR, film, Cost.MEDIUM, params = mapOf("amount" to unit, "width" to raster))
    module("film_weave", Stage.SENSOR, film)
    module("film_flicker", Stage.SENSOR, film)
    module("sensor_noise", Stage.SENSOR, electronic, Cost.MEDIUM,
        params = mapOf("amount" to unit, "chroma" to unit, "width" to raster))
    module("tone_response", Stage.SENSOR, params = mapOf(
        "shoulder" to unit, "clip" to unit, "contrast" to signed, "black" to signed,
        "saturation" to signed, "warmth" to signed,
    ))
    module("edge_enhance", Stage.SENSOR, electronic, Cost.MEDIUM)
    module("exposure_lag", Stage.SENSOR, electronic, history = 1)
    module("wb_drift", Stage.SENSOR, electronic, history = 1)
    module("atmosphere_grade", Stage.GRADE, params = mapOf(
        "contrast" to signed, "saturation" to signed, "warmth" to signed, "tint" to signed,
        "lift" to signed, "shadow" to signed, "light" to signed,
    ))

    module("virtual_cadence", Stage.SAMPLE, history = 1)
    module("field_motion", Stage.SAMPLE, setOf(Domain.ANALOG, Domain.DIGITAL), Cost.MEDIUM, 1)
    module("luma_chroma_bandwidth", Stage.SAMPLE, analog, Cost.HIGH,
        params = mapOf("luma" to unit, "chroma" to unit, "width" to raster))
    module("chroma_delay", Stage.SAMPLE, analog)
    module("digital_sampling", Stage.SAMPLE, digital, Cost.MEDIUM, params = mapOf(
        "width" to raster, "quantize" to unit, "chroma" to unit, "amount" to unit,
    ))

    module("film_wear", Stage.MEDIUM, film)
    module("tape_jitter", Stage.MEDIUM, analog)
    module("head_switch", Stage.MEDIUM, setOf(Domain.ANALOG))
    module("tape_dropout", Stage.MEDIUM, analog)
    module("digital_block", Stage.MEDIUM, digital, Cost.MEDIUM, 1)
    module("frame_hold", Stage.MEDIUM, digital, history = 1)
}

fun moduleSpecs(): List<ModuleSpec> = definitions
