package com.foundfootage.projects

import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private class StopRequested : CancellationException()

internal suspend fun ProjectRepository.requestStop(id: String, stop: ProjectState) = write {
    val row = requireListing(id).row
    when {
        // Leave the exclusive reservation in place until the renderer has released its resources.
        row.state == ProjectState.RENDERING -> {
            val job = checkNotNull(row.job)
            if (job.stop == null) dao.update(row.copy(job = job.copy(stop = stop)))
        }
        row.state == ProjectState.READY && stop == ProjectState.CANCELED -> Unit
        row.job == null && row.info != null && row.sourceBytes > 0 ->
            dao.update(row.copy(state = stop, progress = 0f))
        else -> error("No editable source or export pending")
    }
}

internal suspend fun ProjectRepository.runRender(
    id: String,
    renderTo: suspend (MediaProject, File, suspend (Float) -> Unit) -> Unit,
): String? = withContext(Dispatchers.IO) {
    val token = UUID.randomUUID().toString()
    var previous: String? = null
    lateinit var temp: File
    try {
        val project = write {
            check(live == null)
            val earlier = requireIdle(id)
            if (earlier.row.job != null) {
                previous = reconcile(earlier)
                if (previous != null) return@write null
            }
            val listing = requireIdle(id)
            val input = listing.project()
            check(input.source != null && input.info != null) { "Clean source is unavailable" }
            temp = files.newRender(token, input.kind)
            val row = listing.row.copy(state = ProjectState.RENDERING, progress = 0f, job = RenderJob(token))
            dao.claim(row)
            live = token
            listing.copy(row = row).project()
        } ?: return@withContext previous

        suspend fun checkpoint(fraction: Float) {
            currentCoroutineContext().ensureActive()
            require(fraction.isFinite())
            write {
                val row = running(id, token)
                val value = fraction.coerceIn(0f, 1f)
                // Limit database writes and invalidations on callbacks that arrive every frame.
                if (value - row.progress >= 0.01f && value < 1f) dao.update(row.copy(progress = value))
            }
        }

        // Neither encoding nor public file I/O holds the metadata mutex. Cancellation is cooperative.
        renderTo(project, temp, ::checkpoint)
        checkpoint(1f)
        val source = checkNotNull(project.source)
        files.checkRender(token, project.kind, source)
        check(port.validate(project, temp)) { "Incomplete export" }
        currentCoroutineContext().ensureActive()
        write {
            val row = running(id, token)
            files.checkRender(token, row.kind, source)
            // Persist this exact association before performing any externally visible action.
            dao.update(row.copy(job = RenderJob(token, Phase.PUBLISHING)))
        }
        val uri = port.publish(token, project, temp)
        withContext(NonCancellable) {
            write { finish(requireListing(id).row, uri) }
        }
        uri
    } catch (e: Exception) {
        withContext(NonCancellable) {
            write {
                val row = dao.get(id)?.row
                val job = row?.job
                if (row != null && job != null && job.id == token && job.phase != Phase.PUBLISHED) {
                    val failed = if (e is CancellationException) ProjectState.DEFERRED else ProjectState.FAILED
                    // Publishing may have completed even when the caller saw an exception.
                    if (job.phase == Phase.PUBLISHING) {
                        dao.update(row.copy(state = job.stop ?: failed, progress = 0f))
                    } else {
                        release(row, job.stop ?: failed)
                    }
                }
            }
        }
        if (e is StopRequested) null else throw e
    } finally {
        withContext(NonCancellable) { write { if (live == token) live = null } }
    }
}

private suspend fun ProjectRepository.running(id: String, token: String): ProjectRow {
    val row = requireListing(id).row
    val job = checkNotNull(row.job)
    check(row.state == ProjectState.RENDERING && job.id == token && job.phase == Phase.RENDERING)
    if (job.stop != null) throw StopRequested()
    return row
}
