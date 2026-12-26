package com.foundfootage.presets

import com.foundfootage.render_core.*
import org.junit.Assert.*
import org.junit.Test

class PresetCodecTest {
    private val catalog = CatalogImpl()
    private val codec = PresetCodec()
    private val selection = catalog.selectScene(Ref("lot_b2"), Long.MIN_VALUE + 5).copy(
        aspect = Aspect.SIXTEEN_NINE,
        overrides = listOf(Node(Ref("sensor_noise"), mapOf("amount" to .3))),
        audio = AudioRecipe(AudioMode.MUTE),
        overlay = Overlay(OverlayKind.CUSTOM_DATE, "1999-12-31", false),
    )
    private val recipe = catalog.resolve(selection).recipe
    private val encoded = codec.encode(selection, recipe)

    @Test fun fullSnapshotAndSeedRoundTrip() {
        assertEquals(PresetImport.Accepted(selection, recipe), codec.decode(encoded, catalog))
    }

    @Test fun rejectUnknownDataOrTamperedSnapshot() {
        listOf(
            encoded.replaceFirst("\"schemaVersion\":1", "\"schemaVersion\":2"),
            encoded.replaceFirst("minidv_handheld", "absent"),
            encoded.replaceFirst("sensor_noise", "custom_shader"),
            encoded.replaceFirst("\"amount\":0.3", "\"amount\":1.5"),
            encoded.replaceFirst("{", "{\"url\":\"https://example.com\","),
            encoded.replaceFirst("{", "{\"schemaVersion\":7,"),
            encoded.replaceFirst("lot_b2", "../file"),
            encoded.replaceFirst("30000", "15000"),
            " ".repeat(1024 * 1024) + encoded,
            "[".repeat(10000),
            "false",
        ).forEach {
            assertNotEquals(encoded, it)
            assertTrue(it.take(120), codec.decode(it, catalog) is PresetImport.Rejected)
        }
    }

    @Test fun documentsRoundTripIndependentlyOfCatalogState() {
        val edit = Edit(selection, recipe, Trim(2000, 900000), Crop(.25, .1, .85, .7), Tier.SD)
        assertEquals(edit, codec.decodeEdit(codec.encodeEdit(edit), catalog))
        val other = selection.copy(seed = 6)
        assertThrows(IllegalArgumentException::class.java) { Edit(other, recipe) }
    }
}
