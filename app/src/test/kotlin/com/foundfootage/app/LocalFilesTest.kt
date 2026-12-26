package com.foundfootage.app

import com.foundfootage.media.MediaFailure
import com.foundfootage.presets.*
import com.foundfootage.projects.*
import com.foundfootage.render_core.*
import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test

class LocalFilesTest {
    @Test fun anUnknownSizeStreamIsBoundedWithoutModifyingTheOriginal() {
        val source = ByteArray(200_000) { it.toByte() }
        val output = ByteArrayOutputStream()
        assertThrows(MediaFailure::class.java) {
            copyLimited(source.inputStream(), output, 130_000, { Long.MAX_VALUE })
        }
        assertTrue(output.size() <= 130_000)
        assertEquals(200_000, source.size)
        assertThrows(MediaFailure::class.java) {
            copyLimited(source.inputStream(), output, Long.MAX_VALUE, { 10L })
        }
    }

    @Test fun receiptsMustDetectTruncationAndEqualLengthSubstitution() {
        val source = ByteArray(140_000) { (it % 127).toByte() }
        val destination = ByteArrayOutputStream()
        val receipt = copyLimited(source.inputStream(), destination, source.size.toLong(), { Long.MAX_VALUE })
        assertArrayEquals(source, destination.toByteArray())
        assertEquals(receipt, digestOf(destination.toByteArray().inputStream()))
        assertNotEquals(receipt, digestOf(source.dropLast(1).toByteArray().inputStream()))
        source[14000] = 16
        assertNotEquals(receipt, digestOf(source.inputStream()))
    }

    @Test fun exportContractUsesFrozenReframeAndAudioIntention() {
        val catalog = CatalogImpl()
        val edit = catalog.edit(catalog.neutral(Ref("hi8_field"), 2))
            .copy(trim = Trim(400_000, 2_400_000), tier = Tier.SD)
        val info = MediaInfo(1080,1920,3_500_000,true,90)
        assertEquals(Size(720,960), edit.output(info))
        assertTrue(edit.accepts(info, com.foundfootage.media.MediaInfo("video/mp4",720,960,0,false,2_001_000,true)))
        assertFalse(edit.accepts(info, com.foundfootage.media.MediaInfo("video/mp4",720,960,0,false,500_000,true)))
        assertFalse(edit.accepts(info, com.foundfootage.media.MediaInfo("video/mp4",720,960,0,false,2_000_000,false)))
        assertFalse(edit.accepts(info, com.foundfootage.media.MediaInfo("video/mp4",960,720,0,false,2_000_000,true)))
    }
}
