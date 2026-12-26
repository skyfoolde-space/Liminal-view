package com.foundfootage.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportValidatorTest {
    private val video = MediaFacts(
        mime = "video/avc", bytes = 2_147_483_648, width = 1920, height = 1080,
        durationUs = 600_000_000, maxFps = 60.0, rotation = 90, audioMime = "audio/mp4a-latm",
    )

    @Test fun boundaryImport() {
        val accepted = validateImport(video)
        assertTrue(accepted.isVideo)
        assertTrue(accepted.hasAudio)
        assertEquals("video/mp4", accepted.mime)
        assertEquals(1080, accepted.width)
        assertEquals(1920, accepted.height)
        val portrait = validateImport(video.copy(width = 1080, height = 1920, rotation = -90, audioMime = null))
        assertEquals(270, portrait.rotationDegrees)
        assertFalse(portrait.hasAudio)
        assertEquals(1920, portrait.width)
        listOf(
            video.copy(width = 1921), video.copy(height = 1081),
            video.copy(durationUs = 600_000_001), video.copy(maxFps = 60.1),
            video.copy(bytes = 2_147_483_649),
        ).forEach { rejected(it) }
    }

    @Test fun validLongCaptureIsNotSubjectToPickerLimits() {
        val large = video.copy(bytes = 4_300_000_000, durationUs = 3_600_000_000)
        rejected(large)
        assertEquals(3_600_000_000L, validateImport(large, isImport = false).durationUs)
        rejected(large.copy(isHdr = true), isImport = false)
    }

    @Test fun imageLimitUsesLongArithmeticAndPreservesExifOrientation() {
        for (mime in listOf("image/jpeg", "image/png")) {
            val image = MediaFacts(mime, 64_000, 6000, 4000, rotation = 270, mirrored = true)
            val info = validateImport(image)
            assertEquals(4000, info.width)
            assertEquals(6000, info.height)
            assertTrue(info.mirrored)
            assertFalse(info.isVideo)
            assertEquals(0L, info.durationUs)
            rejected(image.copy(height = 4001))
            rejected(image.copy(width = Int.MAX_VALUE, height = Int.MAX_VALUE))
        }
    }

    @Test fun invalidFactsFailWithActionableErrors() {
        listOf(
            video.copy(mime = "video/x-vnd.on2.vp9"), video.copy(audioMime = "audio/opus"),
            video.copy(codecSupported = false), video.copy(rotation = 45), video.copy(height = -1),
            video.copy(bytes = 0), video.copy(durationUs = 0), video.copy(maxFps = Double.NaN),
            video.copy(maxFps = -1.0), video.copy(isHdr = true), video.copy(mime = "image/gif"),
        ).forEach { rejected(it) }
        assertTrue(rejected(video.copy(isHdr = true)).message!!.contains("SDR"))
    }

    @Test fun hevcAnd4kRequireQualificationAndAreCappedAt30() {
        val optional = video.copy(mime = "video/hevc", width = 3840, height = 2160, maxFps = 30.0)
        rejected(optional)
        rejected(video.copy(mime = "video/hevc", maxFps = 30.0))
        rejected(optional.copy(mime = "video/avc"))
        assertEquals(2160, validateImport(optional, qualifiedHevc4k = true).width)
        rejected(optional.copy(maxFps = 31.0), qualified = true)
        rejected(optional.copy(width = 3841), qualified = true)
        rejected(optional.copy(isHdr = true), qualified = true)
        rejected(optional.copy(codecSupported = false), qualified = true)
    }

    @Test fun codedHeightIsReducedOnlyByAnExplicitValidCrop() {
        assertEquals(1080, visibleSize(1088, 0, 1079))
        assertEquals(1088, visibleSize(1088, null, null))
        assertEquals(1920, visibleSize(1928, 8, 1927))
        assertThrows(MediaFailure::class.java) { visibleSize(1088, 0, 1088) }
        assertThrows(MediaFailure::class.java) { visibleSize(1088, -1, 1080) }
        assertThrows(MediaFailure::class.java) { visibleSize(1088, 1080, 1) }
    }

    @Test fun variableFrameRateUsesPresentationTimesAndAllowsMillisecondQuantization() {
        val sixty = LongArray(121) { it * 1_000L / 60 * 1_000 }
        assertEquals(60.0, measuredFrameRate(sixty.reversedArray()), 0.01)
        assertEquals(60.0, measuredFrameRate(longArrayOf(0, 16_000, 33_000, 50_000, 66_000)), 0.01)
        assertEquals(60.0, measuredFrameRate(longArrayOf(0, 16_000, 33_000, 50_000, 66_000, 83_000, 99_995)), 0.01)
        val tooFast = LongArray(121) { it * 1_000_000L / 120 }
        assertTrue(measuredFrameRate(tooFast) > 60.0)
        val slowAndFast = longArrayOf(0, 120_000, 136_667, 153_333, 170_000, 186_667, 203_333)
        assertTrue(measuredFrameRate(slowAndFast) <= 60.0)
    }

    private fun rejected(facts: MediaFacts, isImport: Boolean = true, qualified: Boolean = false): MediaFailure {
        val failure = assertThrows(MediaFailure::class.java) { validateImport(facts, qualified, isImport) }
        assertTrue(!failure.message.isNullOrBlank())
        assertFalse(failure.message!!.contains('/'))
        return failure
    }
}
