package com.foundfootage.projects

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.util.UUID

/** Paths are derived exclusively from internal IDs. No content URI or caller's path is deletable. */
internal class OwnedFiles(private val root: File) {
    fun newSource(id: String, kind: MediaKind): File = path("sources", id, kind).also {
        check(!Files.exists(it.toPath(), NOFOLLOW_LINKS))
    }

    fun source(id: String, kind: MediaKind): File? = try {
        path("sources", id, kind).takeIf { Files.isRegularFile(it.toPath(), NOFOLLOW_LINKS) && it.length() > 0 }
    } catch (_: IllegalArgumentException) {
        null
    }

    fun deleteSource(id: String, kind: MediaKind) {
        Files.deleteIfExists(path("sources", id, kind).toPath())
    }

    fun discardEmptySource(id: String, kind: MediaKind) {
        val file = path("sources", id, kind)
        if (Files.isRegularFile(file.toPath(), NOFOLLOW_LINKS) && Files.size(file.toPath()) == 0L) {
            Files.deleteIfExists(file.toPath())
        }
    }

    private fun path(directory: String, id: String, kind: MediaKind): File {
        require(UUID.fromString(id).toString() == id)
        val dir = File(root.absoluteFile, directory)
        require(dir.canonicalFile == dir)
        check(dir.isDirectory || dir.mkdirs() || dir.isDirectory)
        val suffix = if (kind == MediaKind.PHOTO) "jpg" else "mp4"
        val file = File(dir, "$id.$suffix")
        require(!Files.isSymbolicLink(file.toPath()))
        return file
    }
}
