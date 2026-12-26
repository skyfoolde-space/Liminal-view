package com.foundfootage.presets

import com.foundfootage.render_core.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PresetStoreTest {
    @get:Rule val temp = TemporaryFolder()

    private val catalog = CatalogImpl()
    private val selection = catalog.selectScene(Ref("resort_1997"), 44)

    @Test fun duplicateAndFavoriteSurviveRestart() {
        val store = PresetStore(temp.root, catalog)
        val custom = store.saveCustom("Warm pool", selection)
        store.favorite(custom.ref, true)
        val other = store.duplicate(custom.ref, "Take two")
        assertNotEquals(other.ref, custom.ref)
        val reopened = PresetStore(temp.root, catalog)
        assertEquals(setOf(custom.ref), reopened.favorites())
        assertEquals(selection, reopened.load(other.ref)?.selection)
        reopened.delete(custom.ref)
        assertTrue(reopened.favorites().isEmpty())
        assertNull(reopened.load(custom.ref))
        assertEquals("Take two", reopened.list().single().name)
    }

    @Test fun cannotReplaceOrDeleteBuiltIn() {
        val store = PresetStore(temp.root, catalog)
        val scene = Ref("resort_1997")
        val copy = store.duplicate(scene, "Outdoor")
        assertNotEquals(scene, copy.ref)
        assertThrows(IllegalArgumentException::class.java) { store.delete(scene) }
        assertEquals(selection, catalog.selectScene(scene, 44))
    }

    @Test fun invalidInputIsAtomic() {
        val store = PresetStore(temp.root, catalog)
        val prior = store.saveCustom("Prior", selection)
        val encoded = store.export(prior.ref)
        val corrupted = encoded.replace("vhsc_family", "missing")
        assertThrows(IllegalArgumentException::class.java) { store.import("Broken", corrupted) }
        assertEquals(listOf(prior), store.list())
        val imported = store.import("Round trip", encoded)
        assertEquals(encoded, store.export(imported.ref))
    }
}
