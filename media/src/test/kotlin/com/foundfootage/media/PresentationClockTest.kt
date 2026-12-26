package com.foundfootage.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PresentationClockTest {
    @Test fun trimBetweenIrregularFramesHoldsPastPixelsAndNeverUsesAFutureFrame() {
        var held = -1L
        val frames = mutableListOf<Triple<Long, Long, Long>>()
        val clock = PresentationClock(ClipWindow(300_000, 25_000, 210_000)) { source, output ->
            if (output >= 0) frames += Triple(source, output, held)
        }
        listOf(0L, 40_000, 42_000, 100_000, 191_667, 250_000).forEach { pts ->
            if (clock.beforeFrame(pts)) held = pts
        }
        clock.finish()
        assertEquals(
            listOf(
                Triple(25_000L, 0L, 0L),
                Triple(58_333L, 33_333L, 42_000L),
                Triple(91_667L, 66_667L, 42_000L),
                Triple(125_000L, 100_000L, 100_000L),
                Triple(158_333L, 133_333L, 100_000L),
                Triple(191_667L, 166_667L, 191_667L),
            ),
            frames,
        )
        assertEquals(191_667L, held)
    }

    @Test fun warmupBoundedToHalfSecondAndResetAtClipStart() {
        fun warmup(start: Long): List<Long> {
            val seen = mutableListOf<Long>()
            val clock = PresentationClock(ClipWindow(2_000_000, start)) { source, output ->
                if (output < 0) seen += source
            }
            clock.beforeFrame(0)
            clock.finish()
            return seen
        }
        assertEquals(emptyList<Long>(), warmup(0))
        assertEquals(listOf(0L), warmup(10_000))
        val frames = warmup(1_000_000)
        assertEquals(15, frames.size)
        assertEquals(500_000L, frames.first())
        assertEquals(966_667L, frames.last())
    }

    @Test fun rationalClockHasNoCumulativeDriftAcrossTenMinutesAndNoExtraEndFrame() {
        var count = 0
        var last = -1L
        val clock = PresentationClock(ClipWindow(600_000_000)) { source, output ->
            assertEquals(source, output)
            if (count > 0) assertTrue(output - last in 33_333L..33_334L)
            if (count == 1_800) assertEquals(60_000_000L, output)
            last = output
            count++
        }
        clock.beforeFrame(0)
        clock.finish()
        assertEquals(18_000, count)
        assertEquals(599_966_667L, last)
    }

    @Test fun earlyVideoEndHoldsLastFrameAndLongClipsDoNotOverflowSignedInt() {
        val frames = mutableListOf<Long>()
        val clock = PresentationClock(ClipWindow(3_600_100_000, 3_600_000_000)) { source, output ->
            if (output >= 0) frames += source
        }
        clock.beforeFrame(3_599_980_000)
        clock.finish()
        assertEquals(listOf(3_600_000_000L, 3_600_033_333L, 3_600_066_667L), frames)
    }

    @Test fun invalidTrimAndBrokenDecoderTimestampsFailInsteadOfProducingAFile() {
        assertThrows(MediaFailure::class.java) { ClipWindow(10, -1) }
        assertThrows(MediaFailure::class.java) { ClipWindow(10, 10) }
        assertThrows(MediaFailure::class.java) { ClipWindow(10, 0, 11) }
        assertThrows(MediaFailure::class.java) { ClipWindow(Long.MAX_VALUE) }
        val clock = PresentationClock(ClipWindow(100_000)) { _, _ -> }
        assertThrows(MediaFailure::class.java) { clock.finish() }
        clock.beforeFrame(30_000)
        assertThrows(MediaFailure::class.java) { clock.beforeFrame(20_000) }
    }

    @Test fun audioKeepsItsOffsetAndPacketSpacingUsingTheSharedTrimOrigin() {
        val tracks = TrackTimeline(videoFirstUs = 4_800_000_000, videoLengthUs = 200_000,
            audioFirstUs = 4_800_012_000, audioLengthUs = 175_000)
        assertEquals(200_000L, tracks.durationUs)
        val clip = ClipWindow(tracks.durationUs, 30_000, 76_000)
        val audio = listOf(4_800_012_000L, 4_800_033_333, 4_800_054_667, 4_800_076_000)
        assertEquals(listOf(3_333L, 24_667L), audio.mapNotNull { clip.audioTimeUs(it - tracks.originUs) })
    }

    @Test fun earlyAudioAndLateAudioTailsRemainPartOfTheClip() {
        val tracks = TrackTimeline(210_000, 200_000, 200_000, 230_000)
        assertEquals(200_000L, tracks.originUs)
        assertEquals(230_000L, tracks.durationUs)
        val clock = PresentationClock(ClipWindow(tracks.durationUs)) { _, _ -> }
        assertTrue(clock.beforeFrame(10_000))
        clock.finish()
        assertEquals(7L, clock.frameCount)
        assertEquals(500_000L, TrackTimeline(7_200_000_000, 500_000).durationUs)
    }
}
