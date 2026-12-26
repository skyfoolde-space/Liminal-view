package com.foundfootage.projects

import java.nio.file.Files
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProjectStateTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun defaultRetain() = runBlocking {
        val repo = fixture()
        val target = repo.begin(MediaKind.VIDEO, ORIGINAL)
        assertFalse(target.file.exists())
        UUID.fromString(target.id)
        assertEquals(ProjectState.CAPTURING, repo.get(target.id)!!.state)
        target.file.writeText("camera bytes")
        repo.finalizing(target.id)
        assertEquals(ProjectState.SOURCE_FINALIZING, repo.get(target.id)!!.state)
        val info = MediaInfo(1920, 1080, 2_100_000, true, 90)
        val result = repo.complete(target.id, info)
        assertTrue(result.retainSource)
        assertEquals(ProjectState.SOURCE_READY, result.state)
        assertEquals(target.file, result.source)
        assertEquals(info, result.info)
        assertEquals(result, repo.projects.first().single())
    }

    @Test fun illegalTransition() = runBlocking {
        val repo = fixture()
        val target = repo.begin(MediaKind.PHOTO, ORIGINAL)
        rejects { repo.saveEdit(target.id, EDIT) }
        rejects { repo.complete(target.id, PHOTO) }
        target.file.writeText("bytes")
        rejects { repo.complete(target.id, MediaInfo(0, 1)) }
        rejects { repo.complete(target.id, MediaInfo(1, 1, 1, true)) }
        rejects { repo.complete(target.id, MediaInfo(1, 1, rotationDegrees = 45)) }
        repo.complete(target.id, PHOTO)
        rejects { repo.finalizing(target.id) }
        rejects { repo.complete(target.id, MediaInfo(11, 22)) }
        repo.failCapture(target.id) // A late callback must not replace the validated source.
        assertEquals(PHOTO, repo.get(target.id)!!.info)
        assertEquals(ProjectState.SOURCE_READY, repo.get(target.id)!!.state)
    }

    @Test fun sourceNeverDeletedOnFailure() = runBlocking {
        val repo = fixture()
        val broken = repo.begin(MediaKind.VIDEO, ORIGINAL, retainSource = false)
        broken.file.writeText("partial or complete")
        repo.failCapture(broken.id)
        val candidate = repo.get(broken.id)!!
        assertEquals(ProjectState.RECOVERABLE, candidate.state)
        assertNull(candidate.info)
        assertEquals("partial or complete", candidate.source!!.readText())
        val next = repo.begin(MediaKind.PHOTO, EDIT)
        next.file.createNewFile()
        repo.failCapture(next.id)
        assertFalse(next.file.exists())
        assertNull(repo.get(next.id)?.source)
        repo.complete(broken.id, MediaInfo(640, 480, 100_000))
        assertEquals(ORIGINAL, repo.get(broken.id)!!.recipeJson)
    }

    @Test fun unownedNeverDeleted() = runBlocking {
        val external = folder.newFile("import.png").apply { writeText("user original") }
        val repo = fixture()
        val copy = repo.begin(MediaKind.PHOTO, ORIGINAL, imported = true)
        external.copyTo(copy.file)
        repo.complete(copy.id, PHOTO)
        assertTrue(repo.get(copy.id)!!.imported)
        repo.deleteSource(copy.id)
        assertFalse(copy.file.exists())
        assertNull(repo.get(copy.id)!!.source)
        repo.deleteProject(copy.id)
        assertNull(repo.get(copy.id))
        assertEquals("user original", external.readText())
    }

    @Test fun editingKeepsCaptureSnapshotAndOriginalFile() = runBlocking {
        val repo = fixture()
        val target = repo.photo()
        fun hash() = MessageDigest.getInstance("SHA-256").digest(target.file.readBytes())
        val before = hash()
        repo.saveEdit(target.id, EDIT)
        rejects { repo.saveEdit(target.id, "   ") }
        assertEquals(EDIT, repo.get(target.id)!!.recipeJson)
        assertEquals(ORIGINAL, repo.initialRecipe(target.id))
        assertArrayEquals(before, hash())
    }

    @Test fun missingOrTruncatedSourceIsNeverAdvertisedAsAvailable() = runBlocking {
        val repo = fixture()
        val target = repo.photo()
        target.file.writeText("x")
        assertNull(repo.get(target.id)!!.source)
        target.file.delete()
        assertNull(repo.projects.first().single().source)
        rejects { repo.saveEdit(target.id, EDIT) }
    }

    @Test fun symlinkAndPathTraversalCannotEscapeOwnedDirectory() {
        val root = folder.newFolder("private")
        val files = OwnedFiles(root)
        val external = folder.newFile("outside").apply { writeText("keep me") }
        val id = UUID.randomUUID().toString()
        val path = files.newSource(id, MediaKind.PHOTO)
        Files.createSymbolicLink(path.toPath(), external.toPath())
        assertNull(files.source(id, MediaKind.PHOTO))
        assertThrows(IllegalArgumentException::class.java) { files.deleteSource("../outside", MediaKind.PHOTO) }
        assertThrows(IllegalArgumentException::class.java) { files.deleteSource(id, MediaKind.PHOTO) }
        Files.delete(path.toPath())
        val parent = path.parentFile!!
        assertTrue(parent.delete())
        Files.createSymbolicLink(parent.toPath(), external.parentFile!!.toPath())
        assertThrows(IllegalArgumentException::class.java) { files.newSource(id, MediaKind.PHOTO) }
        assertEquals("keep me", external.readText())
    }

    private fun fixture() = ProjectRepository(MemoryDao(), OwnedFiles(folder.newFolder()), NoPublications)
}
