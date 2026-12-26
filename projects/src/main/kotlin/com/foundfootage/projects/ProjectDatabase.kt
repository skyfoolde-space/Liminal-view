package com.foundfootage.projects

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
internal data class ProjectRow(
    @PrimaryKey val id: String,
    val kind: MediaKind,
    val createdAt: Long,
    val imported: Boolean,
    val retainSource: Boolean,
    val recipeJson: String,
    val state: ProjectState = ProjectState.CAPTURING,
    @Embedded val info: MediaInfo? = null,
    val sourceBytes: Long = 0,
    val progress: Float = 0f,
    @Embedded(prefix = "job_") val job: RenderJob? = null,
)

// The project is locked for editing while its current recipe is part of an unfinished job.
internal enum class Phase { RENDERING, PUBLISHING, PUBLISHED }

internal data class RenderJob(
    val id: String,
    val phase: Phase = Phase.RENDERING,
    val stop: ProjectState? = null,
)

/** One initial snapshot per project, plus one per verified publication. Never update prior recipes. */
@Entity(
    tableName = "snapshots",
    foreignKeys = [ForeignKey(
        entity = ProjectRow::class, parentColumns = ["id"], childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("projectId"), Index("token", unique = true), Index("uri", unique = true)],
)
internal data class Snapshot(
    @PrimaryKey(autoGenerate = true) val sequence: Long = 0,
    val projectId: String,
    val token: String,
    val uri: String?,
    val recipeJson: String,
)

internal data class Output(val sequence: Long, val token: String, val uri: String?)

internal data class Listing(
    @Embedded val row: ProjectRow,
    @Relation(
        parentColumn = "id", entityColumn = "projectId", entity = Snapshot::class,
        projection = ["sequence", "token", "uri"],
    )
    val history: List<Output>,
)

@Dao
internal abstract class ProjectDao {
    @Insert abstract suspend fun insert(row: ProjectRow)
    @Update abstract suspend fun update(row: ProjectRow)
    @Insert abstract suspend fun snapshot(value: Snapshot)

    @Transaction
    open suspend fun create(row: ProjectRow) {
        check(!busy()) { "Capture or export in progress" }
        insert(row)
        snapshot(Snapshot(projectId = row.id, token = row.id, uri = null, recipeJson = row.recipeJson))
    }

    @Transaction
    open suspend fun claim(row: ProjectRow) {
        check(!busy()) { "Capture or export in progress" }
        update(row)
    }

    @Transaction
    open suspend fun recordPublication(row: ProjectRow, receipt: Snapshot) {
        snapshot(receipt)
        update(row)
    }

    @Transaction
    open suspend fun forget(row: ProjectRow, uri: String) {
        removeUri(row.id, uri)
        update(row)
    }

    @Query("SELECT EXISTS(SELECT 1 FROM projects WHERE state IN ('CAPTURING','SOURCE_FINALIZING','RENDERING'))")
    abstract suspend fun busy(): Boolean

    @Query("DELETE FROM projects WHERE id = :id")
    abstract suspend fun drop(id: String)

    @Query("DELETE FROM snapshots WHERE projectId = :id AND uri = :uri")
    abstract suspend fun removeUri(id: String, uri: String)

    @Query("SELECT recipeJson FROM snapshots WHERE projectId = :id AND uri IS :uri")
    abstract suspend fun recipe(id: String, uri: String?): String?

    @Transaction
    @Query("SELECT * FROM projects WHERE id = :id")
    abstract suspend fun get(id: String): Listing?

    @Transaction
    @Query("SELECT * FROM projects ORDER BY createdAt DESC, rowid DESC")
    abstract suspend fun all(): List<Listing>

    @Transaction
    @Query("SELECT * FROM projects ORDER BY createdAt DESC, rowid DESC")
    abstract fun observe(): Flow<List<Listing>>
}

@Database(
    entities = [ProjectRow::class, Snapshot::class], version = 2, exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
internal abstract class ProjectDatabase : RoomDatabase() {
    abstract fun projects(): ProjectDao
}
