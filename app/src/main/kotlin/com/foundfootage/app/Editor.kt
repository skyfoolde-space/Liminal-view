package com.foundfootage.app

import com.foundfootage.presets.CatalogImpl
import com.foundfootage.presets.Edit
import com.foundfootage.render_core.*

/** History only holds recipes. No bitmaps, files or player objects belong to an edit. */
internal data class Editor(
    val edit: Edit,
    private val past: List<Edit> = emptyList(),
    private val future: List<Edit> = emptyList(),
    private val gesture: String? = null,
) {
    val canUndo get() = past.isNotEmpty()
    val canRedo get() = future.isNotEmpty()

    fun change(next: Edit, group: String? = null): Editor {
        if (next == edit) return this
        val stack = if (group != null && group == gesture) past else (past + edit).takeLast(64)
        return Editor(next, stack, emptyList(), group)
    }

    fun finish() = copy(gesture = null)
    fun undo() = if (canUndo) Editor(past.last(), past.dropLast(1), future + edit) else this
    fun redo() = if (canRedo) Editor(future.last(), past + edit, future.dropLast(1)) else this
}

internal fun Edit.editSelection(catalog: CatalogImpl, change: Selection.() -> Selection): Edit {
    val updated = selection.change()
    return copy(selection = updated, recipe = catalog.resolve(updated).recipe)
}

internal fun Selection.overrideValue(ref: Ref, key: String, value: Double?): Selection {
    val previous = overrides.find { it.ref == ref }?.params.orEmpty()
    val values = if (value == null) previous - key else previous + (key to value)
    val nodes = overrides.filterNot { it.ref == ref }
    return copy(overrides = if (values.isEmpty()) nodes else nodes + Node(ref, values))
}

/** Pan through the retained raster, then fit the creative aspect within this window. */
internal fun framing(zoom: Double, horizontal: Double, vertical: Double): Crop {
    val span = 1.0 / zoom.coerceIn(1.0,4.0)
    val x = horizontal.coerceIn(0.0,1.0)*(1-span)
    val y = vertical.coerceIn(0.0,1.0)*(1-span)
    return Crop(x, y, minOf(1.0, x+span), minOf(1.0, y+span))
}
