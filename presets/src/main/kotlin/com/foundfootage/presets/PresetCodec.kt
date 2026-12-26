package com.foundfootage.presets

import com.foundfootage.render_core.*
import kotlinx.serialization.json.*

sealed interface PresetImport {
    data class Accepted(val selection: Selection, val snapshot: ResolvedRecipe) : PresetImport
    data class Rejected(val reason: String) : PresetImport
}

/**
 * Version 1 is a closed document. Validate the expanded snapshot against its versioned
 * definitions before accepting it. Old definitions must keep their version or be migrated.
 * There is no file, shader or URI resolution in this codec.
 */
class PresetCodec {
    fun encode(selection: Selection, snapshot: ResolvedRecipe): String =
        document(selection, snapshot).toString()

    fun decode(json: String, catalog: Catalog): PresetImport = try {
        readDocument(parseBounded(json), catalog)
    } catch (_: IllegalArgumentException) {
        PresetImport.Rejected("Unsupported or invalid preset. Check the file and version.")
    } catch (_: IllegalStateException) {
        PresetImport.Rejected("The preset is missing a required field.")
    }

    fun encodeEdit(edit: Edit): String = editDocument(edit).toString()

    fun decodeEdit(json: String, catalog: Catalog): Edit {
        val root = parseBounded(json)
        val preset = readDocument(root.required("preset").jsonObject, catalog)
        val trim = root["trim"]?.jsonArray?.let { Trim(it.first().jsonPrimitive.long, it.last().jsonPrimitive.long) }
        val crop = root.required("crop").jsonArray.map { it.jsonPrimitive.double }
        require(crop.size == 4)
        val edit = Edit(preset.selection, preset.snapshot, trim, Crop(crop[0], crop[1], crop[2], crop[3]),
            Tier.valueOf(root.string("tier")))
        require(root == editDocument(edit))
        return edit
    }

    private fun readDocument(root: JsonObject, catalog: Catalog): PresetImport.Accepted {
        require(root.required("schemaVersion").jsonPrimitive.int == 1)
        val settings = root.required("selection").jsonObject
        val graphics = settings.required("overlay").jsonObject
        val sound = settings.required("audio").jsonObject
        val overlay = Overlay(OverlayKind.valueOf(graphics.string("kind")), graphics["date"]?.jsonPrimitive?.content,
            graphics.required("beforeMedium").jsonPrimitive.boolean)
        val audio = AudioRecipe(
            AudioMode.valueOf(sound.string("mode")), sound.required("mono").jsonPrimitive.boolean,
            sound["lowHz"]?.jsonPrimitive?.double, sound["highHz"]?.jsonPrimitive?.double,
            sound.number("hiss"), sound.number("drive"), sound.number("dropout"),
        )
        val nodes = settings.required("overrides").jsonArray
        require(nodes.size <= moduleSpecs().size)
        val selection = Selection(
            camera = settings.ref("camera"), atmosphere = settings.ref("atmosphere"),
            condition = settings.ref("condition"), atmosphereStrength = settings.number("atmosphereStrength"),
            conditionStrength = settings.number("conditionStrength"), scene = settings["scene"]?.let { settings.ref("scene") },
            overrides = nodes.map { item ->
                val node = item.jsonObject
                Node(node.ref("module"), node.required("params").jsonObject.mapValues { it.value.jsonPrimitive.double },
                    node.required("enabled").jsonPrimitive.boolean)
            },
            aspect = Aspect.valueOf(settings.string("aspect")), seed = settings.required("seed").jsonPrimitive.long,
            overlay = overlay, audio = audio,
        )
        val resolved = resolve(selection, catalog, moduleSpecs().mapTo(mutableSetOf()) { it.ref }).recipe
        require(document(selection, resolved) == root) { "Unexpected fields or inconsistent recipe" }
        return PresetImport.Accepted(selection, resolved)
    }

    private fun editDocument(edit: Edit) = buildJsonObject {
        put("preset", document(edit.selection, edit.recipe))
        put("tier", edit.tier.name)
        edit.trim?.let { putJsonArray("trim") { add(it.startUs); add(it.endUs) } }
        with(edit.crop) { putJsonArray("crop") { add(left); add(top); add(right); add(bottom) } }
    }

    private fun document(s: Selection, recipe: ResolvedRecipe) = buildJsonObject {
        put("schemaVersion", recipe.schemaVersion)
        putJsonObject("selection") {
            put("camera", s.camera.json())
            put("atmosphere", s.atmosphere.json())
            put("condition", s.condition.json())
            s.scene?.let { put("scene", it.json()) }
            put("atmosphereStrength", s.atmosphereStrength)
            put("conditionStrength", s.conditionStrength)
            put("aspect", s.aspect.name)
            put("seed", s.seed)
            put("overrides", s.overrides.json())
            putJsonObject("overlay") {
                put("kind", s.overlay.kind.name)
                s.overlay.customDate?.let { put("date", it) }
                put("beforeMedium", s.overlay.beforeMedium)
            }
            with(s.audio) {
                putJsonObject("audio") {
                    put("mode", mode.name)
                    put("mono", mono)
                    lowHz?.let { put("lowHz", it) }
                    highHz?.let { put("highHz", it) }
                    put("hiss", hiss)
                    put("drive", drive)
                    put("dropout", dropout)
                }
            }
        }
        putJsonObject("snapshot") {
            put("domain", recipe.profile.domain.name)
            put("fpsNumerator", recipe.profile.fpsNumerator)
            put("fpsDenominator", recipe.profile.fpsDenominator)
            put("colorContract", recipe.colorContract.name)
            put("profileNodes", recipe.profile.nodes.json())
            put("nodes", recipe.nodes.json())
        }
    }

    private fun Ref.json() = buildJsonObject { put("id", id); put("version", version) }
    private fun List<Node>.json() = buildJsonArray {
        for (node in this@json) addJsonObject {
            put("module", node.ref.json())
            put("enabled", node.enabled)
            putJsonObject("params") { node.params.toSortedMap().forEach { (key, value) -> put(key, value) } }
        }
    }

    private fun JsonObject.required(key: String) = requireNotNull(this[key])
    private fun JsonObject.string(key: String) = required(key).jsonPrimitive.content
    private fun JsonObject.number(key: String) = required(key).jsonPrimitive.double
    private fun JsonObject.ref(key: String) = with(required(key).jsonObject) {
        Ref(string("id"), required("version").jsonPrimitive.int)
    }

    companion object {
        const val MAX_BYTES = 1 shl 20
    }
}

/** Cap nesting before parsing. A repeated object key would discard one field in a map. */
internal fun parseBounded(text: String): JsonObject {
    require(text.length <= PresetCodec.MAX_BYTES && text.toByteArray().size <= PresetCodec.MAX_BYTES)
    var depth = 0
    var fields = 0
    var quoted = false
    var escaped = false
    for (char in text) {
        when {
            escaped -> escaped = false
            quoted && char == '\\' -> escaped = true
            char == '"' -> quoted = !quoted
            quoted -> continue
            char == '{' || char == '[' -> require(++depth <= 16)
            char == '}' || char == ']' -> require(--depth >= 0)
            char == ':' -> fields++
        }
    }
    val root = Json.parseToJsonElement(text).jsonObject
    fun countFields(element: JsonElement): Int = when (element) {
        is JsonObject -> element.size + element.values.sumOf(::countFields)
        is JsonArray -> element.sumOf(::countFields)
        else -> 0
    }
    require(fields == countFields(root))
    return root
}
