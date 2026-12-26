package com.foundfootage.projects

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectPersistenceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "projects-test-${UUID.randomUUID()}.db"
    private val root = File(context.filesDir, name)

    private fun open() = ProjectRepository.open(context, port, name, root)

    private val port = TestPort()

    @Test fun databaseReopen() = runBlocking {
        val recipe = """{"schemaVersion":1,"seed":42}"""
        val edit = """{"schemaVersion":1,"seed":21,"crop":[0,0,0.5,1]}"""
        try {
            val id = open().use { repo ->
                val target = repo.begin(MediaKind.VIDEO, recipe, imported = true)
                target.file.writeText("persistence fixture")
                repo.finalizing(target.id)
                repo.complete(target.id, MediaInfo(1920, 1080, 3_000_000, true, 90))
                repo.saveEdit(target.id, edit)
                target.id
            }
            open().use { repo ->
                val row = withTimeout(5_000) { repo.projects.first().single() }
                assertEquals(id, row.id)
                assertEquals(recipe, repo.initialRecipe(id))
                assertEquals(edit, row.recipeJson)
                assertEquals(90, row.info!!.rotationDegrees)
                assertEquals(3_000_000, row.info.durationUs)
                assertTrue(row.info.hasAudio)
                assertTrue(row.imported)
                assertEquals("persistence fixture", row.source!!.readText())
                repo.deleteProject(id)
                assertNull(repo.get(id))
                assertNull(repo.initialRecipe(id))
            }
        } finally {
            context.deleteDatabase(name)
            root.deleteRecursively()
        }
    }
    @Test fun publicationSurvivesDatabaseReopen() = runBlocking {
        val json = """{"schemaVersion":1,"seed":13}"""
        try {
            val id = open().use { repo ->
                val target = repo.begin(MediaKind.PHOTO, json, retainSource = false)
                target.file.writeText("original")
                repo.complete(target.id, MediaInfo(640, 480))
                repo.defer(target.id)
                target.id
            }
            open().use { repo ->
                repo.recover()
                assertEquals(ProjectState.DEFERRED, repo.get(id)!!.state)
                repo.render(id) { _, file, checkpoint ->
                    file.writeText("complete")
                    checkpoint(1f)
                }
            }
            open().use { repo ->
                repo.recover()
                val item = repo.get(id)!!
                assertEquals(ProjectState.READY, item.state)
                assertEquals("content://media/images/123", item.derivatives.single())
                assertEquals(json, repo.derivativeRecipe(id, item.derivatives.single()))
                assertEquals(port.published, item.latestJobId)
                assertNull(item.source)
                repo.forgetDerivative(id, item.derivatives.single())
                assertTrue(repo.get(id)!!.derivatives.isEmpty())
            }
        } finally {
            context.deleteDatabase(name)
            root.deleteRecursively()
        }
    }

    @Test fun upgradeFromCaptureOnlySchemaPreservesProject() = runBlocking {
        val id = UUID.randomUUID().toString()
        val json = """{"schemaVersion":1,"seed":87}"""
        try {
            // Frozen schema v1. The migration must preserve a work-in-progress clean capture.
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                db.execSQL("""CREATE TABLE projects (id TEXT NOT NULL PRIMARY KEY, kind TEXT NOT NULL,
                    createdAt INTEGER NOT NULL, imported INTEGER NOT NULL, retainSource INTEGER NOT NULL,
                    recipeJson TEXT NOT NULL, state TEXT NOT NULL, sourceBytes INTEGER NOT NULL,
                    progress REAL NOT NULL, width INTEGER, height INTEGER, durationUs INTEGER,
                    hasAudio INTEGER, rotationDegrees INTEGER)""")
                db.execSQL("""CREATE TABLE snapshots (sequence INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    projectId TEXT NOT NULL, token TEXT NOT NULL, uri TEXT, recipeJson TEXT NOT NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE)""")
                db.execSQL("CREATE INDEX index_snapshots_projectId ON snapshots(projectId)")
                db.execSQL("CREATE UNIQUE INDEX index_snapshots_token ON snapshots(token)")
                db.execSQL("CREATE UNIQUE INDEX index_snapshots_uri ON snapshots(uri)")
                db.execSQL("""INSERT INTO projects VALUES (?, 'VIDEO', 1000, 0, 1, ?, 'SOURCE_FINALIZING',
                    0, 0.0, NULL, NULL, NULL, NULL, NULL)""", arrayOf(id, json))
                db.execSQL("INSERT INTO snapshots VALUES (1, ?, ?, NULL, ?)", arrayOf(id, id, json))
                db.version = 1
            }
            val source = OwnedFiles(root).newSource(id, MediaKind.VIDEO)
            source.writeText("survives update")
            open().use { repo ->
                repo.recover()
                assertEquals(ProjectState.RECOVERABLE, repo.get(id)!!.state)
                assertEquals(json, repo.initialRecipe(id))
                assertEquals("survives update", repo.get(id)!!.source!!.readText())
                repo.complete(id, MediaInfo(960, 720, 25_000))
                repo.defer(id)
                assertEquals(ProjectState.DEFERRED, repo.get(id)!!.state)
            }
        } finally {
            context.deleteDatabase(name)
            root.deleteRecursively()
        }
    }

    private class TestPort : PublicationPort {
        var published: String? = null
        override suspend fun find(jobId: String, kind: MediaKind): String? =
            "content://media/images/123".takeIf { jobId == published }

        override suspend fun validate(project: MediaProject, temp: File) = temp.readText() == "complete"

        override suspend fun publish(jobId: String, project: MediaProject, temp: File): String {
            check(published == null)
            published = jobId
            return "content://media/images/123"
        }
    }
}
