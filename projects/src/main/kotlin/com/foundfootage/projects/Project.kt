package com.foundfootage.projects

import java.io.File

enum class MediaKind { PHOTO, VIDEO }

enum class ProjectState {
    CAPTURING, SOURCE_FINALIZING, SOURCE_READY, DEFERRED, RENDERING, READY, FAILED, CANCELED,
    /** An interrupted write left bytes. Reinspect them before calling [ProjectRepository.complete]. */
    RECOVERABLE,
}

data class CaptureTarget(val id: String, val file: File)

data class MediaInfo(
    val width: Int,
    val height: Int,
    val durationUs: Long = 0,
    val hasAudio: Boolean = false,
    val rotationDegrees: Int = 0,
) {
    internal fun checkFor(kind: MediaKind) {
        require(width > 0 && height > 0)
        require(rotationDegrees in setOf(0, 90, 180, 270))
        when (kind) {
            MediaKind.PHOTO -> require(durationUs == 0L && !hasAudio)
            MediaKind.VIDEO -> require(durationUs > 0)
        }
    }
}

/**
 * The caller owns JSON validation and schema migration. Each string is the exact versioned,
 * resolved snapshot, including the requested geometry, trim and output settings.
 * [source] is read-only. It can also be an unvalidated candidate when [state] is RECOVERABLE.
 * [derivatives] is publication history, newest first. A user can delete an item externally.
 */
data class MediaProject(
    val id: String,
    val kind: MediaKind,
    val createdAt: Long,
    val imported: Boolean,
    val retainSource: Boolean,
    val recipeJson: String,
    val state: ProjectState,
    val source: File?,
    val info: MediaInfo?,
    val derivatives: List<String>,
    val latestJobId: String?,
    val progress: Float,
)

/** All operations run off the UI thread. Only a complete, readable publication may return a URI. */
interface PublicationPort {
    suspend fun validate(project: MediaProject, temp: File): Boolean

    /**
     * Look up this exact job, resolving any stale pending entry. Null means definitely absent.
     * Throw when status is uncertain so that the job's association survives for another check.
     */
    suspend fun find(jobId: String, kind: MediaKind): String?

    /** Associate [jobId] durably before exposing the item, and verify the public copy. */
    suspend fun publish(jobId: String, project: MediaProject, temp: File): String
}
