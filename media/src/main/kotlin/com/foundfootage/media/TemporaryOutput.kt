package com.foundfootage.media

import java.io.File

/** The caller supplies a fresh app-private path. Only the file created here can be rolled back. */
internal inline fun <T> newOutput(source: File, output: File, writeAndValidate: (File) -> T): T {
    if (!source.isFile || source.canonicalFile == output.canonicalFile || !output.createNewFile()) {
        throw MediaFailure("Cannot start this export. Choose a fresh destination and retry.")
    }
    try {
        return writeAndValidate(output)
    } catch (error: Throwable) {
        if (!output.delete() && output.exists()) {
            error.addSuppressed(MediaFailure("Unable to discard the incomplete export."))
        }
        throw error
    }
}
