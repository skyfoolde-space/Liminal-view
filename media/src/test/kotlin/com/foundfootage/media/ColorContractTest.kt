package com.foundfootage.media

import android.media.MediaFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ColorContractTest {
    @Test fun sdrPreservesTagsAndDefinesTheFallbackForUntaggedVideo() {
        val hd = sdrColor(1080, 1920)
        assertEquals(MediaFormat.COLOR_STANDARD_BT709, hd.standard)
        assertEquals(MediaFormat.COLOR_RANGE_LIMITED, hd.range)
        assertEquals(MediaFormat.COLOR_STANDARD_BT601_NTSC, sdrColor(640, 480).standard)
        assertEquals(MediaFormat.COLOR_STANDARD_BT601_PAL, sdrColor(720, 576).standard)
        val full = sdrColor(1920, 1080, MediaFormat.COLOR_STANDARD_BT601_NTSC,
            MediaFormat.COLOR_RANGE_FULL, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
        assertEquals(MediaFormat.COLOR_STANDARD_BT601_NTSC, full.standard)
        assertEquals(MediaFormat.COLOR_RANGE_FULL, full.range)
    }

    @Test fun pqHlgHdrMetadataAndUnknownSignalsCannotEnterTheSdrRenderer() {
        listOf(MediaFormat.COLOR_TRANSFER_ST2084, MediaFormat.COLOR_TRANSFER_HLG,
            MediaFormat.COLOR_TRANSFER_LINEAR, 99).forEach {
            assertThrows(MediaFailure::class.java) { sdrColor(720, 480, transfer = it) }
        }
        assertThrows(MediaFailure::class.java) { sdrColor(720, 480, hasHdrMetadata = true) }
        assertThrows(MediaFailure::class.java) { sdrColor(720, 480, range = 99) }
        assertThrows(MediaFailure::class.java) { sdrColor(720, 480, standard = 99) }
        assertThrows(MediaFailure::class.java) {
            sdrColor(720, 480, standard = MediaFormat.COLOR_STANDARD_BT2020)
        }
    }
}
