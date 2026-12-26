package com.foundfootage.projects

import java.io.IOException
import java.net.URI

private class PublicationUncertain(cause: Exception) : IOException("Cannot verify the previous export", cause)

/** Restart is explicit. Only receipt lookup, private cleanup and metadata reconciliation run here. */
internal suspend fun ProjectRepository.recoverInterrupted() = write {
    if (live != null) return@write
    for (listing in dao.all()) {
        val row = listing.row
        when {
            row.capturing -> abandon(row)
            row.job != null -> try {
                reconcile(listing)
            } catch (_: PublicationUncertain) {
                // The durable association remains attached. Other projects still need recovery.
            }
            row.sourceBytes > 0 && listing.project().source == null && row.state != ProjectState.READY ->
                dao.update(row.copy(state = ProjectState.FAILED))
        }
    }
}

internal suspend fun ProjectRepository.reconcile(listing: Listing): String? {
    val row = listing.row
    val job = checkNotNull(row.job)
    if (job.phase == Phase.RENDERING) {
        release(row, job.stop ?: ProjectState.DEFERRED)
        return null
    }

    // Never infer that a public item exists from a completed private file or a database flag.
    val uri = try {
        port.find(job.id, row.kind)?.also(::checkPublicUri)
    } catch (e: Exception) {
        dao.update(row.copy(state = ProjectState.FAILED))
        throw PublicationUncertain(e)
    }
    if (uri == null) {
        val missing = listing.history.singleOrNull { it.token == job.id }?.uri
        if (missing != null) {
            files.discardRender(job.id, row.kind)
            dao.forget(row.copy(state = ProjectState.FAILED, progress = 0f, job = null), missing)
        } else {
            release(row, job.stop ?: ProjectState.DEFERRED)
        }
        return null
    }

    if (job.phase == Phase.PUBLISHED) {
        check(listing.history.any { it.token == job.id && it.uri == uri })
        cleanup(row)
    } else {
        finish(row, uri)
    }
    return uri
}

internal suspend fun ProjectRepository.release(row: ProjectRow, state: ProjectState) {
    files.discardRender(checkNotNull(row.job).id, row.kind)
    dao.update(row.copy(state = state, progress = 0f, job = null))
}

internal suspend fun ProjectRepository.finish(row: ProjectRow, uri: String) {
    checkPublicUri(uri)
    val job = checkNotNull(row.job)
    check(job.phase == Phase.PUBLISHING)
    val receipt = Snapshot(projectId = row.id, token = job.id, uri = uri, recipeJson = row.recipeJson)
    val published = row.copy(state = ProjectState.READY, progress = 1f, job = job.copy(phase = Phase.PUBLISHED))
    dao.recordPublication(published, receipt)
    // Process death from this point until cleanup is harmless. Reconciliation verifies the
    // published copy and finds the existing receipt before attempting source deletion again.
    cleanup(published)
}

private suspend fun ProjectRepository.cleanup(row: ProjectRow) {
    files.discardRender(checkNotNull(row.job).id, row.kind)
    if (!row.retainSource) files.deleteSource(row.id, row.kind)
    dao.update(row.copy(
        state = ProjectState.READY,
        progress = 1f,
        sourceBytes = if (row.retainSource) row.sourceBytes else 0,
        job = null,
    ))
}

private fun checkPublicUri(value: String) {
    val uri = URI(value)
    check(uri.scheme == "content" && !uri.authority.isNullOrBlank() && !uri.path.isNullOrBlank())
}
