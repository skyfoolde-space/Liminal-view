package com.foundfootage.render_gl

import com.foundfootage.render_core.*

/** Compile once per edit. Disabled stages have a neutral contribution. */
internal class FramePlan(val recipe: ResolvedRecipe) {
    private val enabled = recipe.nodes.filter { it.enabled }.associateBy { it.ref.id }
    private val cadence = amount("virtual_cadence") > .5f
    private val random = Ref("sensor_noise")
    val fixed = unit(eventSeed(recipe.seed, random, -1))

    fun amount(id: String, key: String = "amount", fallback: Float = 0f) =
        enabled[id]?.params?.get(key)?.toFloat() ?: fallback

    fun tick(us: Long) = if (cadence) with(recipe.profile) {
        cadenceIndex(us, fpsNumerator, fpsDenominator)
    } else us

    fun noise(us: Long) = unit(eventSeed(recipe.seed, random, tick(us)))
    private fun unit(value: Long) = (value ushr 40).toFloat() / 16777216f

    fun event(id: String, us: Long): Float {
        val node = enabled[id] ?: return 0f
        val strength = amount(id)
        if (strength == 0f) return 0f
        val base = if (id == "frame_hold") 6_000_000 else 2_300_000
        val interval = (base / (.22 + strength * .78)).toLong()
        return strength * eventAt(recipe.seed, node.ref, interval, us).envelope(us).toFloat()
    }
}

internal enum class Step { RESET, HOLD, NEXT }

/** Never feed history across a seek, edit or different source. */
internal class FrameClock {
    private var lastPlan: FramePlan? = null
    private var lastUs = -1L
    private var lastTick = -1L

    fun step(plan: FramePlan, us: Long): Step {
        val tick = plan.tick(us)
        val step = when {
            plan !== lastPlan || us < lastUs || us - lastUs > 250_000 -> Step.RESET
            lastTick == tick || plan.event("frame_hold", us) > .15f -> Step.HOLD
            else -> Step.NEXT
        }
        lastPlan = plan
        lastUs = us
        if (step != Step.HOLD) lastTick = tick
        return step
    }
}
