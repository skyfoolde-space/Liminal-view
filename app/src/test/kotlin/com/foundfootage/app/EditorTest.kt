package com.foundfootage.app

import com.foundfootage.presets.*
import com.foundfootage.render_core.*
import org.junit.Assert.*
import org.junit.Test

class EditorTest {
    val catalog = CatalogImpl()
    val original = catalog.edit(catalog.selectScene(Ref("hotel_pool"), 2))
        .copy(tier = Tier.SD, trim = Trim(1_000_000, 5_000_000), crop = framing(2.0,.3,.7))

    @Test fun gesturesUndoAtomicallyWithoutTouchingTheSourceOrTiming() {
        var history = Editor(original)
        repeat(20) {
            val changed = history.edit.editSelection(catalog) { copy(atmosphereStrength = it*.04) }
            history = history.change(changed, "intensity")
        }
        val previous = history.undo()
        assertEquals(original,previous.edit)
        assertFalse(previous.canUndo)
        assertEquals(history.edit,previous.redo().edit)
        val switched = previous.change(original.editSelection(catalog) { copy(camera = Ref("super8_color")) })
        assertFalse(switched.canRedo)
        assertEquals(original.trim, switched.edit.trim)
        assertEquals(original.crop, switched.edit.crop)
        assertEquals(original.selection.atmosphere, switched.edit.selection.atmosphere)
        assertEquals(Domain.FILM, switched.edit.recipe.profile.domain)
    }

    @Test fun resettingAnOverrideRestoresLowerLayerWhilePreservingOtherKeys() {
        val ref = Ref("tone_response")
        val updated = original.editSelection(catalog) {
            overrideValue(ref, "contrast", -.4).overrideValue(ref,"black",.7).overrideValue(ref,"black",null)
        }
        val tone = updated.recipe.nodes.single { it.ref == ref }
        assertEquals(-.4, tone.params["contrast"]!!, 0.0)
        assertEquals(original.recipe.nodes.single { it.ref == ref }.params["black"],tone.params["black"])
        val reset = updated.editSelection(catalog) { overrideValue(ref,"contrast",null) }
        assertEquals(original, reset)
    }

    @Test fun cropNeverRequestsPixelsOutsideTheCleanSource() {
        assertEquals(Crop.Full, framing(1.0, .1, .9))
        assertEquals(Crop(.5,0.0,1.0,.5), framing(2.0, 1.0, 0.0))
        assertEquals(Crop(0.0,.75,.25,1.0), framing(4.0, 0.0, 1.0))
    }
}
