package com.foundfootage.render_core

import org.junit.Assert.*
import org.junit.Test

class TimelineTest {
    @Test fun virtualCadenceUsesSourceTimestamps() {
        assertEquals(listOf(0L, 0L, 1L), listOf(0L, 33333L, 66667L).map { cadenceIndex(it, 15, 1) })
        assertEquals(1798L, cadenceIndex(60_000_000, 30000, 1001))
        assertEquals(17982L, cadenceIndex(600_000_000, 30000, 1001))
        assertEquals(0L, preRollStart(Trim(10000, 20000), 50000))
    }

    @Test fun overlappingQueriesReproduceEvents() {
        val module = Ref("tape_dropout", 1)
        val full = events(7, module, 1_000_000, 0, 5_000_000)
        assertEquals(5, full.size)
        assertEquals(full.filter { it.endUs > 910000 && it.startUs < 3200000 },
            events(7, module, 1_000_000, 910000, 3200000))
        assertNotEquals(full, events(8, module, 1_000_000, 0, 5_000_000))
        assertNotEquals(full, events(7, module.copy(version = 2), 1_000_000, 0, 5_000_000))
        assertTrue(full.zipWithNext().all { (a, b) -> a.endUs <= b.startUs })
    }
}
