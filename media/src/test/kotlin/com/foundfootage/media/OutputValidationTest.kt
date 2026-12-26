package com.foundfootage.media

import java.nio.ByteBuffer
import org.junit.Assert.assertThrows
import org.junit.Test

class OutputValidationTest {
    @Test fun allDeliveryCanvasesWorkAndNoOffRatioCanvasIsAccepted() {
        for ((long, short) in listOf(1920 to 1080, 1440 to 1080, 1280 to 720, 960 to 720)) {
            checkOutputSize(long, short)
            checkOutputSize(short, long)
        }
        assertThrows(MediaFailure::class.java) { checkOutputSize(1920, 1088) }
        assertThrows(MediaFailure::class.java) { checkOutputSize(1080, 1080) }
    }

    @Test fun droppedReorderedOrMissingFramesFailBeforePublication() {
        val track = DeliveryTrack()
        track.accept(0, key = true)
        track.accept(33_330, key = false)
        track.accept(66_666, key = false)
        track.validate(3, 100_000, 100_000)
        assertThrows(MediaFailure::class.java) { track.accept(133_333, key = false) }
        assertThrows(MediaFailure::class.java) { track.accept(66_666, key = false) }
        assertThrows(MediaFailure::class.java) { track.validate(4, 100_000, 100_000) }
        assertThrows(MediaFailure::class.java) { track.validate(3, 100_000, 200_000) }
        assertThrows(MediaFailure::class.java) { DeliveryTrack().accept(0, key = false) }
        assertThrows(MediaFailure::class.java) { DeliveryTrack().validate(0, 0, 0) }
    }

    @Test fun unchangedAacWithMuxRoundingPassesButLostCorruptOrShiftedSoundFails() {
        fun samples(first: Long = 12_000, byte: Byte = 55, omitLast: Boolean = false): AudioProof {
            val proof = AudioProof()
            proof.accept(first, ByteBuffer.wrap(byteArrayOf(byte)))
            if (!omitLast) proof.accept(first + 21_333, ByteBuffer.wrap(byteArrayOf(65, 75)))
            return proof
        }
        samples().verify(samples(12_010))
        assertThrows(MediaFailure::class.java) { samples().verify(samples(first = 110_000)) }
        assertThrows(MediaFailure::class.java) { samples().verify(samples(byte = 54)) }
        assertThrows(MediaFailure::class.java) { samples().verify(samples(omitLast = true)) }
        assertThrows(MediaFailure::class.java) { samples().verify(AudioProof()) }
        assertThrows(MediaFailure::class.java) { AudioProof().verify(AudioProof()) }
        assertThrows(MediaFailure::class.java) { samples().accept(30_000, ByteBuffer.wrap(byteArrayOf(1))) }
    }
}
