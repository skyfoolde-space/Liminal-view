package com.foundfootage.projects

import android.content.Context
import androidx.room.Room
import java.io.Closeable
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Application-scoped repository. Capture clients finish writing before reporting success or error. */
class ProjectRepository internal constructor(
    internal val dao: ProjectDao,
    internal val files: OwnedFiles,
    internal val port: PublicationPort,
    private val closeDatabase: () -> Unit = {},
) : Closeable {
    private val lock = Mutex()
    // Process-local identity distinguishes a live producer from a previous process's stale row.
    internal var live: String? = null

    val projects: Flow<List<MediaProject>> = dao.observe().map { rows ->
        rows.map { it.project() }
    }.flowOn(Dispatchers.IO)

    suspend fun get(id: String): MediaProject? = withContext(Dispatchers.IO) { dao.get(id)?.project() }

    suspend fun initialRecipe(id: String): String? = dao.recipe(id, null)

    suspend fun derivativeRecipe(id: String, uri: String): String? = dao.recipe(id, uri)

    /** Reserve the identity and snapshot durably before handing the producer an unwritten path. */
    suspend fun begin(
        kind: MediaKind,
        recipeJson: String,
        retainSource: Boolean = true,
        imported: Boolean = false,
    ): CaptureTarget {
        checkRecipe(recipeJson)
        val id = UUID.randomUUID().toString()
        return try {
            write {
                val target = CaptureTarget(id, files.newSource(id, kind))
                dao.create(ProjectRow(id, kind, System.currentTimeMillis(), imported, retainSource, recipeJson))
                live = id
                target
            }
        } catch (e: CancellationException) {
            // Cancellation can arrive after creating the row but before delivering its handle.
            withContext(NonCancellable) { failCapture(id) }
            throw e
        }
    }

    suspend fun finalizing(id: String) = write {
        val row = requireListing(id).row
        check(row.state == ProjectState.CAPTURING)
        dao.update(row.copy(state = ProjectState.SOURCE_FINALIZING))
    }

    /** Call only after validating the media and closing its writer, including on explicit recovery. */
    suspend fun complete(id: String, info: MediaInfo): MediaProject = write {
        val listing = requireListing(id)
        val row = listing.row
        check(row.capturing || row.state == ProjectState.RECOVERABLE)
        info.checkFor(row.kind)
        val source = checkNotNull(files.source(id, row.kind)) { "Source is missing or empty" }
        val ready = row.copy(state = ProjectState.SOURCE_READY, info = info, sourceBytes = source.length())
        dao.update(ready)
        if (live == id) live = null
        listing.copy(row = ready).project()
    }

    suspend fun failCapture(id: String) = write {
        val row = dao.get(id)?.row ?: return@write
        if (row.capturing) abandon(row)
    }

    suspend fun saveEdit(id: String, recipeJson: String) = write {
        checkRecipe(recipeJson)
        val listing = requireIdle(id)
        check(listing.row.job == null) { "Check the previous export before editing" }
        check(listing.row.info != null && listing.project().source != null)
        if (recipeJson != listing.row.recipeJson) {
            dao.update(listing.row.copy(recipeJson = recipeJson, state = ProjectState.SOURCE_READY, progress = 0f))
        }
    }

    /** Call at startup. Reconciliation does not launch renders or start a camera. */
    suspend fun recover() = recoverInterrupted()

    /** A retry starts over with a fresh temporary file, unless an earlier publish already succeeded. */
    suspend fun render(
        id: String,
        renderTo: suspend (project: MediaProject, temp: File, checkpoint: suspend (Float) -> Unit) -> Unit,
    ): String? = runRender(id, renderTo)

    suspend fun cancel(id: String) = requestStop(id, ProjectState.CANCELED)

    suspend fun defer(id: String) = requestStop(id, ProjectState.DEFERRED)

    /** Call after the user deletes the exact public item. This operation only changes history. */
    suspend fun forgetDerivative(id: String, uri: String) = write {
        val listing = requireIdle(id)
        val row = listing.row
        check(row.job == null)
        val old = listing.project()
        if (uri !in old.derivatives) return@write
        val state = when {
            row.state != ProjectState.READY || old.derivatives.size > 1 -> row.state
            old.source != null -> ProjectState.SOURCE_READY
            else -> ProjectState.CANCELED
        }
        dao.forget(row.copy(state = state, progress = if (state == ProjectState.READY) 1f else 0f), uri)
    }

    /** Explicitly confirmed by the user. Public media and the user's original picker item stay intact. */
    suspend fun deleteSource(id: String) = write {
        val listing = requireIdle(id)
        files.deleteSource(id, listing.row.kind)
        val state = if (listing.history.any { it.uri != null }) ProjectState.READY else ProjectState.CANCELED
        dao.update(listing.row.copy(sourceBytes = 0, state = state))
    }

    /** Delete the private source and project metadata. Never delete any public copy here. */
    suspend fun deleteProject(id: String) = write {
        val listing = requireIdle(id)
        files.deleteSource(id, listing.row.kind)
        dao.drop(id)
    }

    internal suspend fun abandon(row: ProjectRow) {
        files.discardEmptySource(row.id, row.kind)
        val state = if (files.source(row.id, row.kind) != null) ProjectState.RECOVERABLE else ProjectState.FAILED
        dao.update(row.copy(state = state))
        if (live == row.id) live = null
    }

    internal val ProjectRow.capturing: Boolean
        get() = state == ProjectState.CAPTURING || state == ProjectState.SOURCE_FINALIZING

    internal fun Listing.project(): MediaProject {
        val source = when {
            row.state == ProjectState.RECOVERABLE -> files.source(row.id, row.kind)
            row.sourceBytes > 0 -> files.source(row.id, row.kind)?.takeIf { it.length() == row.sourceBytes }
            else -> null
        }
        val outputs = history.filter { it.uri != null }.sortedByDescending { it.sequence }
        return MediaProject(
            row.id, row.kind, row.createdAt, row.imported, row.retainSource, row.recipeJson, row.state,
            source, row.info, outputs.mapNotNull { it.uri }, outputs.firstOrNull()?.token, row.progress,
        )
    }

    internal suspend fun requireListing(id: String) = checkNotNull(dao.get(id)) { "Project is missing" }

    internal suspend fun requireIdle(id: String) = requireListing(id).also {
        check(!it.row.capturing && it.row.state != ProjectState.RENDERING) { "Project is busy" }
    }

    internal suspend fun <T> write(action: suspend () -> T): T = withContext(Dispatchers.IO) {
        lock.withLock { withContext(NonCancellable) { action() } }
    }

    private fun checkRecipe(json: String) {
        require(json.isNotBlank() && json.toByteArray().size <= 1024 * 1024)
    }

    override fun close() = closeDatabase()

    companion object {
        fun open(context: Context, port: PublicationPort): ProjectRepository =
            open(context, port, "projects.db", File(context.filesDir, "media"))

        internal fun open(context: Context, port: PublicationPort, name: String, root: File): ProjectRepository {
            val db = Room.databaseBuilder(context.applicationContext, ProjectDatabase::class.java, name).build()
            return ProjectRepository(db.projects(), OwnedFiles(root), port) { db.close() }
        }
    }
}
