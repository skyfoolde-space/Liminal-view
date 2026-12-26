package com.foundfootage.projects

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RecoveryTest {
    @get:Rule val folder = TemporaryFolder()
    private val store = MemoryDao()
    private val port = TestPublications()
    private fun reopen() = ProjectRepository(store, OwnedFiles(folder.root), port)

    @Test fun exclusiveWork() = runBlocking {
        val repo = reopen()
        val target = repo.photo()
        val capture = repo.begin(MediaKind.VIDEO, ORIGINAL)
        repo.finalizing(capture.id)
        rejects { repo.render(target.id, ::renderValid) }
        rejects { repo.begin(MediaKind.PHOTO, EDIT) }
        repo.failCapture(capture.id)

        val started = CompletableDeferred<Unit>()
        val resume = CompletableDeferred<Unit>()
        val work = async {
            repo.render(target.id) { project, temp, checkpoint ->
                assertEquals(ORIGINAL, project.recipeJson)
                assertEquals(target.file, project.source)
                assertFalse(temp.exists())
                assertNotEquals(target.file.parent, temp.parent)
                checkpoint(0.4f)
                started.complete(Unit)
                resume.await()
                renderValid(project, temp, checkpoint)
            }
        }
        started.await()
        assertEquals(0.4f, repo.get(target.id)!!.progress)
        rejects { repo.begin(MediaKind.PHOTO, EDIT) }
        rejects { repo.render(target.id, ::renderValid) }
        rejects { repo.deleteProject(target.id) }
        rejects { repo.saveEdit(target.id, EDIT) }
        repo.recover() // Activity recreation cannot release a live job.
        assertEquals(ProjectState.RENDERING, repo.get(target.id)!!.state)
        resume.complete(Unit)
        assertNotNull(work.await())
        assertEquals(ProjectState.READY, repo.get(target.id)!!.state)
    }

    @Test fun failedValidationKeepsSource() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        lateinit var rejected: File
        val failure = runCatching {
            repo.render(target.id) { _, temp, _ ->
                rejected = temp
                temp.writeText("incomplete")
            }
        }
        assertTrue(failure.isFailure)
        assertFalse(rejected.exists())
        assertTrue(port.items.isEmpty())
        assertEquals(ProjectState.FAILED, repo.get(target.id)!!.state)
        assertEquals("untouched source", target.file.readText())
        val retry = reopen()
        retry.recover()
        val uri = retry.render(target.id, ::renderValid)
        assertNotNull(uri)
        assertFalse(target.file.exists())
        assertEquals(listOf(uri), retry.get(target.id)!!.derivatives)
    }

    @Test fun deferSurvivesRestart() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        repo.saveEdit(target.id, EDIT)
        repo.defer(target.id)
        val other = repo.photo()
        assertNotEquals(other.id, target.id)
        val next = reopen()
        next.recover()
        assertEquals(ProjectState.DEFERRED, next.get(target.id)!!.state)
        assertEquals(EDIT, next.get(target.id)!!.recipeJson)
        assertTrue(target.file.exists())
        assertTrue(port.items.isEmpty())
        assertNotNull(next.render(target.id, ::renderValid))
    }

    @Test fun cancelBeforeCompletionDoesNotPublishOrReleaseCaptureEarly() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        val result = repo.render(target.id) { _, temp, checkpoint ->
            temp.writeText("validated")
            repo.cancel(target.id)
            rejects { repo.begin(MediaKind.VIDEO, EDIT) }
            checkpoint(0.6f)
            fail("Renderer must stop at the next checkpoint")
        }
        assertNull(result)
        assertEquals(ProjectState.CANCELED, repo.get(target.id)!!.state)
        assertTrue(port.items.isEmpty())
        assertEquals("untouched source", target.file.readText())
        assertNotNull(repo.render(target.id, ::renderValid))
    }

    @Test fun backgroundCancellationPersistsDeferred() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        val started = CompletableDeferred<Unit>()
        val job = launch {
            repo.render(target.id) { _, temp, _ ->
                temp.writeText("partial")
                started.complete(Unit)
                kotlinx.coroutines.awaitCancellation()
            }
        }
        started.await()
        job.cancelAndJoin()
        val next = reopen()
        next.recover()
        assertEquals(ProjectState.DEFERRED, next.get(target.id)!!.state)
        assertTrue(target.file.exists())
        assertTrue(port.items.isEmpty())
        assertNotNull(next.render(target.id, ::renderValid))
    }

    @Test fun cancelRace() = runBlocking {
        val repo = reopen()
        val target = repo.photo()
        port.afterPublic = { repo.cancel(target.id) }
        val uri = repo.render(target.id, ::renderValid)
        assertEquals(listOf(uri), repo.get(target.id)!!.derivatives)
        assertEquals(ProjectState.READY, repo.get(target.id)!!.state)
        assertEquals(1, port.items.size)
        assertTrue(target.file.exists())
    }

    @Test fun crashBeforeValidation() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        lateinit var leftover: File
        interrupt {
            repo.render(target.id) { _, temp, _ ->
                temp.writeText("partial")
                leftover = temp
                throw AbruptExit()
            }
        }
        val next = reopen()
        next.recover()
        assertEquals(ProjectState.DEFERRED, next.get(target.id)!!.state)
        assertEquals("untouched source", target.file.readText())
        assertFalse(leftover.exists())
        assertTrue(port.items.isEmpty())
        next.render(target.id) { project, temp, checkpoint ->
            assertNotEquals(leftover, temp)
            renderValid(project, temp, checkpoint)
        }
        assertEquals(1, port.items.size)
    }

    @Test fun crashAfterPublishBeforeDb() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        port.afterPublic = { throw AbruptExit() }
        interrupt { repo.render(target.id, ::renderValid) }
        assertTrue(target.file.exists())
        assertTrue(repo.get(target.id)!!.derivatives.isEmpty())
        val next = reopen()
        next.recover()
        next.recover()
        val recovered = next.get(target.id)!!
        assertEquals(ProjectState.READY, recovered.state)
        assertEquals(port.items.keys.single(), recovered.latestJobId)
        assertEquals(listOf(port.items.values.single()), recovered.derivatives)
        assertFalse(target.file.exists())
    }

    @Test fun crashAfterDbBeforeCleanup() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        store.afterReceipt = { throw AbruptExit() }
        interrupt { repo.render(target.id, ::renderValid) }
        assertEquals(listOf(port.items.values.single()), repo.get(target.id)!!.derivatives)
        assertTrue(target.file.exists())
        val next = reopen()
        port.lookupFails = true
        next.recover()
        assertTrue(target.file.exists())
        port.lookupFails = false
        next.recover()
        assertFalse(target.file.exists())
        assertEquals(listOf(port.items.values.single()), next.get(target.id)!!.derivatives)
    }

    @Test fun missingPublicationAfterDbKeepsLastCopy() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        store.afterReceipt = { throw AbruptExit() }
        interrupt { repo.render(target.id, ::renderValid) }
        port.items.clear()
        val next = reopen()
        next.recover()
        assertEquals("untouched source", target.file.readText())
        assertEquals(ProjectState.FAILED, next.get(target.id)!!.state)
        assertTrue(next.get(target.id)!!.derivatives.isEmpty())
    }

    @Test fun uncertainPublicationNeedsLookupBeforeRetry() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        port.afterPublic = { throw IOException("Connection interrupted") }
        port.lookupFails = true
        assertTrue(runCatching { repo.render(target.id, ::renderValid) }.isFailure)
        val next = reopen()
        next.recover()
        assertTrue(target.file.exists())
        assertTrue(runCatching { next.render(target.id, ::renderValid) }.isFailure)
        assertEquals(1, port.items.size)
        port.lookupFails = false
        val uri = next.render(target.id) { _, _, _ -> fail("Already published") }
        assertEquals(port.items.values.single(), uri)
        assertEquals(listOf(uri), next.get(target.id)!!.derivatives)
        assertFalse(target.file.exists())
    }

    @Test fun recoveredCaptureRequiresExplicitReinspection() = runBlocking {
        val target = reopen().begin(MediaKind.VIDEO, ORIGINAL, retainSource = false)
        target.file.writeText("interrupted camera")
        val next = reopen()
        next.recover()
        val file = next.get(target.id)!!
        assertEquals(ProjectState.RECOVERABLE, file.state)
        assertEquals(target.file, file.source)
        rejects { next.render(target.id, ::renderValid) }
        val valid = next.complete(target.id, MediaInfo(960, 720, 33_333))
        assertEquals(ProjectState.SOURCE_READY, valid.state)
        assertTrue(target.file.exists())
    }

    @Test fun externalSourceNeverDeleted() = runBlocking {
        val repo = reopen()
        val user = folder.newFile("outside.png").apply { writeText("user file") }
        val target = repo.begin(MediaKind.PHOTO, ORIGINAL, imported = true, retainSource = false)
        user.copyTo(target.file)
        repo.complete(target.id, PHOTO)
        assertNotNull(repo.render(target.id, ::renderValid))
        assertFalse(target.file.exists())
        assertEquals("user file", user.readText())
        repo.deleteProject(target.id)
        assertEquals("user file", user.readText())
        assertEquals(1, port.items.size)
    }

    @Test fun derivativesRetainFrozenRecipesAfterFurtherEdits() = runBlocking {
        val repo = reopen()
        val target = repo.photo()
        val first = repo.render(target.id, ::renderValid)!!
        repo.saveEdit(target.id, EDIT)
        val second = repo.render(target.id, ::renderValid)!!
        val next = reopen()
        next.recover()
        assertEquals(listOf(second, first), next.get(target.id)!!.derivatives)
        assertEquals(ORIGINAL, next.derivativeRecipe(target.id, first))
        assertEquals(EDIT, next.derivativeRecipe(target.id, second))
        next.forgetDerivative(target.id, second)
        assertEquals(listOf(first), next.get(target.id)!!.derivatives)
        assertEquals("untouched source", target.file.readText())
        next.deleteSource(target.id)
        assertEquals(listOf(first), next.get(target.id)!!.derivatives)
        assertNull(next.get(target.id)!!.source)
    }

    @Test fun runningDeferDoesNotReturnToCaptureUntilRelease() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        val uri = repo.render(target.id) { _, temp, _ ->
            temp.writeText("validated")
            repo.defer(target.id)
            rejects { repo.begin(MediaKind.PHOTO, ORIGINAL) }
        }
        assertNull(uri)
        val next = reopen()
        next.recover()
        assertEquals(ProjectState.DEFERRED, next.get(target.id)!!.state)
        assertTrue(port.items.isEmpty())
        assertTrue(target.file.exists())
        next.photo()
        assertEquals(ProjectState.DEFERRED, next.get(target.id)!!.state)
    }

    @Test fun invalidPublicationCannotTriggerCleanup() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        port.invalidUri = true
        assertTrue(runCatching { repo.render(target.id, ::renderValid) }.isFailure)
        assertTrue(target.file.exists())
        assertTrue(repo.get(target.id)!!.derivatives.isEmpty())
        assertEquals(ProjectState.FAILED, repo.get(target.id)!!.state)
    }

    @Test fun outputSymlinkNeverReachesPublisher() = runBlocking {
        val repo = reopen()
        val target = repo.photo(retain = false)
        assertTrue(runCatching {
            repo.render(target.id) { _, temp, _ -> Files.createSymbolicLink(temp.toPath(), target.file.toPath()) }
        }.isFailure)
        assertTrue(port.items.isEmpty())
        assertEquals("untouched source", target.file.readText())
        assertEquals(ProjectState.FAILED, repo.get(target.id)!!.state)
    }

    private suspend fun renderValid(project: MediaProject, temp: File, checkpoint: suspend (Float) -> Unit) {
        assertNotNull(project.source)
        temp.writeText("validated")
        checkpoint(1f)
    }

    private suspend fun interrupt(block: suspend () -> Unit) {
        assertTrue(runCatching { block() }.exceptionOrNull() is AbruptExit)
    }

    private class AbruptExit : Error()

    private class TestPublications : PublicationPort {
        val items = mutableMapOf<String, String>()
        var lookupFails = false
        var invalidUri = false
        var afterPublic: suspend () -> Unit = {}

        override suspend fun validate(project: MediaProject, temp: File) = temp.readText() == "validated"

        override suspend fun find(jobId: String, kind: MediaKind): String? {
            if (lookupFails) throw IOException("Media unavailable")
            return items[jobId]
        }

        override suspend fun publish(jobId: String, project: MediaProject, temp: File): String {
            assertEquals("validated", temp.readText())
            UUID.fromString(jobId)
            if (invalidUri) return "file:///not-an-output"
            assertTrue(project.source!!.exists())
            val uri = "content://media/images/${items.size + 1}"
            check(items.putIfAbsent(jobId, uri) == null)
            afterPublic()
            return uri
        }
    }
}
