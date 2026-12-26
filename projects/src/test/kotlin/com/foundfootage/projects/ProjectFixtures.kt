package com.foundfootage.projects

import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal const val ORIGINAL = """{"schemaVersion":1,"seed":42,"trimStartUs":0}"""
internal const val EDIT = """{"schemaVersion":1,"seed":7,"zoom":1.2}"""
internal val PHOTO = MediaInfo(1200, 900)

internal suspend fun rejects(block: suspend () -> Unit) {
    val error = runCatching { block() }.exceptionOrNull()
    check(error is IllegalStateException || error is IllegalArgumentException) { "Expected rejection, got $error" }
}

internal suspend fun ProjectRepository.photo(retain: Boolean = true): CaptureTarget {
    val target = begin(MediaKind.PHOTO, ORIGINAL, retain)
    target.file.writeText("untouched source")
    complete(target.id, PHOTO)
    return target
}

internal object NoPublications : PublicationPort {
    override suspend fun find(jobId: String, kind: MediaKind): String? = null
    override suspend fun validate(project: MediaProject, temp: File) = error("Unexpected validation")
    override suspend fun publish(jobId: String, project: MediaProject, temp: File): String = error("Unexpected publication")
}

/** Keeps immutable rows across repository restarts. SQL and real database reopen are device tested. */
internal class MemoryDao : ProjectDao() {
    var afterReceipt: () -> Unit = {}

    override suspend fun recordPublication(row: ProjectRow, receipt: Snapshot) {
        super.recordPublication(row, receipt)
        afterReceipt()
    }

    private val rows = mutableMapOf<String, ProjectRow>()
    private val snapshots = mutableListOf<Snapshot>()
    private val changed = MutableStateFlow(0)

    override suspend fun insert(row: ProjectRow) {
        check(rows.putIfAbsent(row.id, row) == null)
        changed.value++
    }

    override suspend fun update(row: ProjectRow) {
        check(rows.replace(row.id, row) != null)
        changed.value++
    }

    override suspend fun snapshot(value: Snapshot) {
        check(snapshots.none { it.token == value.token })
        snapshots += value.copy(sequence = (snapshots.lastOrNull()?.sequence ?: 0L) + 1)
        changed.value++
    }

    override suspend fun drop(id: String) {
        rows.remove(id)
        snapshots.removeAll { it.projectId == id }
        changed.value++
    }

    override suspend fun removeUri(id: String, uri: String) {
        snapshots.removeAll { it.projectId == id && it.uri == uri }
        changed.value++
    }

    override suspend fun recipe(id: String, uri: String?) =
        snapshots.singleOrNull { it.projectId == id && it.uri == uri }?.recipeJson

    override suspend fun get(id: String): Listing? = rows[id]?.let { row ->
        Listing(row, snapshots.filter { it.projectId == id }.map { Output(it.sequence, it.token, it.uri) })
    }

    override suspend fun all() = rows.values.sortedByDescending { it.createdAt }.map { get(it.id)!! }

    override fun observe(): Flow<List<Listing>> = changed.map { all() }

    override suspend fun busy() = rows.values.any {
        it.state in setOf(ProjectState.CAPTURING, ProjectState.SOURCE_FINALIZING, ProjectState.RENDERING)
    }
}
