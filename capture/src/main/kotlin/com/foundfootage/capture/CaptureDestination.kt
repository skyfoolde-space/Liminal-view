package com.foundfootage.capture

import java.io.File
import java.io.IOException
import java.nio.file.Files

/** Reserve exclusively before giving CameraX a path it may truncate or replace. */
internal fun reserveDestination(filesDir: File, destination: File): Boolean {
    return try {
        val root = filesDir.toPath().toRealPath()
        val path = destination.toPath().toAbsolutePath()
        if (!path.startsWith(root) || path.normalize() != path || path == root) return false
        var parent = root
        for (segment in root.relativize(path.parent)) {
            parent = parent.resolve(segment)
            if (Files.isSymbolicLink(parent)) return false
            if (!Files.isDirectory(parent)) Files.createDirectory(parent)
        }
        Files.createFile(path)
        true
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
