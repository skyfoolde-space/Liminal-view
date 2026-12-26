package com.foundfootage.render_core

fun cadenceIndex(ptsUs: Long, numerator: Int, denominator: Int): Long {
    require(ptsUs >= 0 && numerator > 0 && denominator > 0)
    return Math.multiplyExact(ptsUs, numerator.toLong()) / (denominator * 1_000_000L)
}

fun preRollStart(trim: Trim, historyUs: Long): Long {
    require(historyUs >= 0)
    return (trim.startUs - historyUs).coerceAtLeast(0)
}

// SplitMix64 finalizer. A lookup is independent of the order in which frames were requested.
fun eventSeed(seed: Long, module: Ref, eventIndex: Long): Long {
    var bits = seed xor (module.id.hashCode().toLong() shl 32) xor module.version.toLong()
    bits += (eventIndex + 1) * -7046029254386353131L
    bits = (bits xor (bits ushr 30)) * -4658895280553007687L
    bits = (bits xor (bits ushr 27)) * -7723592293110705685L
    return bits xor (bits ushr 31)
}

data class Event(val startUs: Long, val endUs: Long, val strength: Double) {
    fun envelope(timeUs: Long): Double {
        if (timeUs !in startUs until endUs) return 0.0
        val fraction = (timeUs - startUs).toDouble() / (endUs - startUs)
        return strength * minOf(fraction * 8, 1.0, (1 - fraction) * 2.5)
    }
}

/** A single short burst in each cell. The cell always contains its entire event. */
fun eventAt(seed: Long, module: Ref, intervalUs: Long, timeUs: Long): Event {
    require(intervalUs in 10_000..3_600_000_000L && timeUs in 0..Long.MAX_VALUE - intervalUs)
    val index = timeUs / intervalUs
    val bits = eventSeed(seed, module, index)
    val duration = minOf(380_000L, intervalUs / 32 + ((bits ushr 32) and 65535) * intervalUs / 524288)
    val start = index * intervalUs + (bits ushr 1) % (intervalUs - duration)
    return Event(start, start + duration, .4 + .6 * (bits ushr 48) / 65535.0)
}

fun events(seed: Long, module: Ref, intervalUs: Long, fromUs: Long, toUs: Long): List<Event> {
    require(intervalUs > 0 && fromUs >= 0 && toUs > fromUs)
    require((toUs - fromUs) / intervalUs <= 100_000)
    return (fromUs / intervalUs..(toUs - 1) / intervalUs)
        .map { eventAt(seed, module, intervalUs, it * intervalUs) }
        .filter { it.startUs < toUs && it.endUs > fromUs }
}
