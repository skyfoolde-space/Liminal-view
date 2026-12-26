package com.foundfootage.presets

import com.foundfootage.render_core.*
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import kotlin.random.Random

data class SavedPreset(val ref: Ref, val name: String, val selection: Selection)

/** One per app, rooted in private storage. Call from an IO dispatcher. */
class PresetStore(private val directory: File, private val catalog: CatalogImpl) {
    private val codec = PresetCodec()

    private fun path(ref: Ref): File {
        require(ref.version == 1 && ref.id.matches(Regex("custom_[a-f0-9]{32}")))
        return File(directory, ref.id + ".preset")
    }

    @Synchronized
    fun list(): List<SavedPreset> = directory.listFiles().orEmpty()
        .filter { it.extension == "preset" }
        .sortedByDescending { it.lastModified() }
        .mapNotNull { load(Ref(it.nameWithoutExtension)) }

    @Synchronized
    fun load(ref: Ref): SavedPreset? {
        val file = path(ref)
        if (!file.exists()) return null
        val data = file.readText()
        val preset = codec.decode(data.substringAfter('\n'), catalog)
        if (preset !is PresetImport.Accepted) return null
        return SavedPreset(ref, data.substringBefore('\n'), preset.selection)
    }

    @Synchronized
    fun export(ref: Ref): String {
        val saved = requireNotNull(load(ref))
        return codec.encode(saved.selection, catalog.resolve(saved.selection).recipe)
    }

    fun import(name: String, json: String): SavedPreset {
        val preset = codec.decode(json, catalog)
        require(preset is PresetImport.Accepted)
        return saveCustom(name, preset.selection)
    }

    fun duplicate(ref: Ref, name: String): SavedPreset {
        val selection = when {
            catalog.scene(ref) != null -> catalog.selectScene(ref, Random.nextLong())
            catalog.camera(ref) != null -> catalog.neutral(ref, Random.nextLong())
            else -> requireNotNull(load(ref)).selection
        }
        return saveCustom(name, selection)
    }

    @Synchronized
    fun saveCustom(name: String, selection: Selection): SavedPreset {
        val label = name.trim()
        require(label.length in 1..64 && label.none { it.isISOControl() })
        val json = codec.encode(selection, catalog.resolve(selection).recipe)
        val ref = Ref("custom_" + UUID.randomUUID().toString().replace("-", ""))
        check(directory.mkdirs() || directory.isDirectory)
        val temp = File.createTempFile("look", ".tmp", directory)
        try {
            temp.outputStream().use {
                it.write("$label\n$json".toByteArray())
                it.fd.sync()
            }
            Files.move(temp.toPath(), path(ref).toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            temp.delete()
        }
        return SavedPreset(ref, label, selection)
    }

    @Synchronized
    fun favorite(ref: Ref, enabled: Boolean) {
        require(catalog.scene(ref) != null || catalog.camera(ref) != null || path(ref).isFile)
        check(directory.mkdirs() || directory.isDirectory)
        val star = File(directory, ref.id + ".star")
        if (enabled) star.createNewFile() else Files.deleteIfExists(star.toPath())
    }

    @Synchronized
    fun favorites(): Set<Ref> = directory.listFiles().orEmpty()
        .filter { it.extension == "star" }
        .mapTo(mutableSetOf()) { Ref(it.nameWithoutExtension) }

    @Synchronized
    fun delete(ref: Ref) {
        val file = path(ref)
        favorite(ref, false)
        Files.deleteIfExists(file.toPath())
    }
}
