package com.foundfootage.render_gl

import android.content.res.AssetManager
import android.opengl.GLES30.*
import com.foundfootage.render_core.Domain
import com.foundfootage.render_core.Size

/** Source, optical response and field history use independent render targets. */
internal class Graph(assets: AssetManager) {
    private val sensor = Program(assets, "sensor")
    private val medium = Program(assets, "medium")
    private val present = Program(assets, "present")
    private val titles = Titles()
    private var clock = FrameClock()
    private var next = 0
    private lateinit var size: Size
    private lateinit var raw: Array<Target>
    private lateinit var response: Array<Target>
    private lateinit var playback: Target
    private var output = 0
    private var post: String? = null

    fun reset() { clock = FrameClock() }

    fun allocate(target: Size) {
        if (::size.isInitialized) {
            if (target == size) return
            raw.forEach { it.close() }
            response.forEach { it.close() }
            playback.close()
        }
        reset()
        raw = Array(2) { Target(target, mipmaps = true) }
        response = Array(2) { Target(target) }
        playback = Target(target)
        size = target
        glCheck("frame buffers")
    }

    fun render(plan: FramePlan, us: Long, date: String?, clean: Boolean, normalize: () -> Unit) {
        val step = clock.step(plan, us)
        if (!clean && step == Step.HOLD) return
        val i = next
        val previous = if (step == Step.RESET) i else 1-i
        val hasHistory = if (step == Step.RESET) 0f else 1f
        glViewport(0, 0, size.width, size.height)
        raw[i].bind()
        normalize()
        raw[i].generateMipmaps()
        if (clean) {
            output = raw[i].texture
            post = null
            reset()
            return
        }
        val film = plan.recipe.profile.domain == Domain.FILM
        val grain = if (film) "film_grain" else "sensor_noise"
        val stamp = title(plan.recipe.overlay, us, date)
        val pre = plan.recipe.overlay.beforeMedium
        post = stamp.takeUnless { pre }
        val noise = plan.noise(us)
        fun Program.begin() {
            use()
            pair("uSize", size.width.toFloat(), size.height.toFloat())
            quad("uTime", noise, plan.fixed, us / 1_000_000f, hasHistory)
        }
        fun a(id: String) = plan.amount(id)
        fun tone(param: String) = plan.amount("tone_response", param)
        fun grade(param: String) = plan.amount("atmosphere_grade", param)
        fun signal(param: String, default: Float = 0f) = plan.amount("luma_chroma_bandwidth", param, default)
        fun pixel(param: String, default: Float = 0f) = plan.amount("digital_sampling", param, default)
        response[i].bind()
        with(sensor) {
            begin()
            texture("uSource", raw[i].texture)
            texture("uLast", raw[previous].texture, 1)
            quad("uLens", a("optics_softness"), a("distortion"), a("vignette"), a("diffusion"))
            quad("uDetail", a("aberration"), a("edge_enhance"), a("halation"), a("film_weave"))
            quad("uGrain", a(grain), plan.amount(grain, "chroma"), plan.amount(grain, "width", 720f),
                if (film) 1f else 0f)
            quad("uCurve", tone("shoulder"), tone("clip"), tone("contrast"), tone("black"))
            quad("uColor", tone("saturation"), tone("warmth"), a("exposure_lag"), a("wb_drift"))
            quad("uGrade", grade("contrast"), grade("saturation"), grade("warmth"), grade("tint"))
            quad("uLight", grade("lift"), grade("shadow"), grade("light"), a("film_flicker"))
            draw()
        }
        playback.bind()
        with(medium) {
            begin()
            texture("uSource", response[i].texture)
            texture("uHistory", response[previous].texture, 1)
            quad("uSignal", signal("luma"), signal("chroma"), signal("width", 720f), a("chroma_delay"))
            quad("uDigital", pixel("amount"), pixel("quantize"), pixel("width", 720f), pixel("chroma"))
            pair("uField", a("field_motion"), hasHistory)
            quad("uTape", a("tape_jitter"), a("head_switch"), plan.event("tape_dropout", us), a("tape_dropout"))
            pair("uDamage", plan.event("film_wear", us), plan.event("digital_block", us))
            titles.supply(this, size, stamp.takeIf { pre })
            draw()
        }
        glCheck("image processing")
        next = 1-i
        output = playback.texture
    }

    fun display(target: Size, flip: Boolean) {
        glBindFramebuffer(GL_FRAMEBUFFER, 0)
        glViewport(0, 0, target.width, target.height)
        with(present) {
            use()
            texture("uSource", output)
            titles.supply(this, size, post)
            set("uFlip", if (flip) 1f else 0f)
            draw()
        }
        glCheck("presentation")
    }
}
