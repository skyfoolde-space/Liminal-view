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

    @Test fun databaseReopen() = runBlocking {
        val recipe = """{"schemaVersion":1,"seed":42}"""
        val edit = """{"schemaVersion":1,"seed":21,"crop":[0,0,0.5,1]}"""
        val port = object : PublicationPort {
            override suspend fun find(jobId: String, kind: MediaKind): String? = null
            override suspend fun validate(project: MediaProject, temp: File) = error("No output expected")
            override suspend fun publish(jobId: String, project: MediaProject, temp: File): String =
                error("No output expected")
        }
        fun open() = ProjectRepository.open(context, port, name, root)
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
}
