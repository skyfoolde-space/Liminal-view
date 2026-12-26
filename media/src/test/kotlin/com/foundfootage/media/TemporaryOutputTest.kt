package com.foundfootage.media

import java.io.File
import java.io.IOException
import java.util.concurrent.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TemporaryOutputTest {
    @get:Rule val files = TemporaryFolder()

    @Test fun refusesExistingPathsIncludingTheSource() {
        val source = files.newFile().apply { writeText("original") }
        val existing = files.newFile().apply { writeText("prior render") }
        listOf(source, File(files.root, "./${source.name}"), existing).forEach { destination ->
            assertThrows(MediaFailure::class.java) {
                newOutput(source, destination) { it.writeText("clobber") }
            }
        }
        assertEquals("original", source.readText())
        assertEquals("prior render", existing.readText())
    }

    @Test fun failureAndCancellationDiscardOnlyTheNewPartialAndPermitRetry() {
        val source = files.newFile().apply { writeText("original") }
        val destination = File(files.root, "render.mp4")
        listOf(IOException(), CancellationException()).forEach { error ->
            assertThrows(error.javaClass) {
                newOutput(source, destination) {
                    it.writeText("incomplete")
                    throw error
                }
            }
            assertFalse(destination.exists())
            assertEquals("original", source.readText())
        }
        newOutput(source, destination) { it.writeText("complete") }
        assertEquals("complete", destination.readText())
        assertEquals("original", source.readText())
    }
}
