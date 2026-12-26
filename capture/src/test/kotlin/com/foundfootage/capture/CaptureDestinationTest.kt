package com.foundfootage.capture

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CaptureDestinationTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun exclusiveReservationRefusesOverwriteEvenForEmptyFile() {
        val root = temp.newFolder()
        val destination = File(root, "new/source.mp4")
        assertTrue(reserveDestination(root, destination))
        assertTrue(destination.isFile)
        assertFalse(reserveDestination(root, destination))
        destination.writeText("keep")
        assertFalse(reserveDestination(root, destination))
        assertEquals("keep", destination.readText())
    }

    @Test fun rejectsSiblingTraversalAndSymbolicLinksBeforeCreatingAnyFile() {
        val root = temp.newFolder("owned")
        val sibling = temp.newFolder("owned-backup")
        assertFalse(reserveDestination(root, File(sibling, "source.mp4")))
        assertFalse(reserveDestination(root, File(root, "../owned-backup/source.mp4")))
        Files.createSymbolicLink(File(root, "link").toPath(), sibling.toPath())
        assertFalse(reserveDestination(root, File(root, "link/source.mp4")))
        assertFalse(File(sibling, "source.mp4").exists())
    }

    @Test fun rejectsDirectoriesAndUnwritableParents() {
        val root = temp.newFolder()
        assertFalse(reserveDestination(root, root))
        File(root, "file").writeText("keep")
        assertFalse(reserveDestination(root, File(root, "file/source.jpg")))
        assertEquals("keep", File(root, "file").readText())
    }
}
