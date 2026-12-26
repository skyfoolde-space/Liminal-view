package com.foundfootage.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foundfootage.render_core.*
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@Composable internal fun Adjustments(model: InstrumentModel) {
    var tab by remember { mutableIntStateOf(0) }
    val selection = model.edit.selection
    val film = model.edit.recipe.profile.domain == Domain.FILM
    Choices(listOf("Quick", "Optics", if (film) "Film" else "Sensor", "Color", "Motion", "Medium", "Graphics", "Sound"),tab) {
        tab = it
    }
    HorizontalDivider(color = Rule)
    key(tab) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 9.dp, bottom = 22.dp)) {
            if (selection.overrides.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label("MODIFIED", Modifier.weight(1f), Amber)
                    Action("Reset overrides") { model.select { copy(overrides = emptyList()) } }
                }
            }
            when (tab) {
                0 -> Quick(model,film)
                6 -> Graphics(model)
                7 -> Sound(model)
                else -> Advanced(model, tab)
            }
        }
    }
}

@Composable private fun Quick(model: InstrumentModel, film: Boolean) {
    val selection = model.edit.selection
    val ref = Ref(if (film) "film_grain" else "sensor_noise")
    val grain = model.edit.recipe.nodes.firstOrNull { it.ref == ref }
    if (grain != null) Parameter(model, grain, "amount", "Texture")
    Dial("Atmosphere · " + selection.atmosphere.label,selection.atmosphereStrength,finish = model::finishGesture) {
        model.select("atmosphere") { copy(atmosphereStrength = it) }
    }
    Note("Wear follows the recording medium.")
    val choices = model.catalog.conditions
    Choices(choices.map { it.ref.label },choices.indexOfFirst { it.ref == selection.condition }) { index ->
        model.select { copy(condition = choices[index].ref,conditionStrength = if (index == 0) 0.0 else 1.0) }
    }
    if (selection.condition.id != "pristine") {
        Dial("Deterioration",selection.conditionStrength, finish = model::finishGesture) {
            model.select("wear") { copy(conditionStrength = it) }
        }
        if (selection.condition.id == "corrupted")
            Note("Stronger damage can flicker. Choose Pristine to remove wear.",color = Amber)
    }
    Action("Restore camera defaults") {
        model.select { model.catalog.neutral(camera,seed).copy(aspect = aspect, overlay = overlay, audio = audio) }
    }
}

@Composable private fun Advanced(model: InstrumentModel, tab: Int) {
    val specs = remember { moduleSpecs().associateBy { it.ref } }
    val motion = setOf("virtual_cadence","field_motion","film_weave","film_flicker","exposure_lag","wb_drift")
    val nodes = model.edit.recipe.nodes.filter {
        val stage = specs.getValue(it.ref).stage
        when (tab) {
            1 -> stage == Stage.OPTICS
            2 -> stage == Stage.SENSOR && it.ref.id !in motion && it.ref.id != "tone_response"
            3 -> stage == Stage.GRADE || it.ref.id == "tone_response"
            4 -> it.ref.id in motion
            else -> stage in setOf(Stage.SAMPLE,Stage.MEDIUM) && it.ref.id !in motion
        }
    }
    if (tab == 3 && nodes.none { it.ref.id == "atmosphere_grade" })
        Note("Select an atmosphere to enable the independent creative grade.",Modifier.padding(bottom = 10.dp))
    if (tab == 5 && model.edit.selection.condition.id == "pristine")
        Note("Choose a wear level in Quick to show damage controls.",Modifier.padding(bottom = 10.dp))
    for (node in nodes) {
        Label(node.ref.label.uppercase(Locale.ROOT),color = Amber)
        if (node.ref.id == "virtual_cadence") {
            val camera = model.edit.recipe.profile
            val fps = camera.fpsNumerator.toDouble() / camera.fpsDenominator
            Toggle("Sample at camera cadence", (node.params["amount"] ?: 0.0) > .5,
                String.format(Locale.ROOT, "%.2f fps inside 30 fps delivery",fps)) { active ->
                model.select { overrideValue(node.ref,"amount", if (active) null else 0.0) }
            }
        } else {
            for (key in node.params.keys) Parameter(model,node,key,when(key) {
                "width" -> "Virtual samples"
                "wb" -> "White balance"
                "low" -> "Low end"
                else -> key.replaceFirstChar { it.uppercase() }
            })
        }
        HorizontalDivider(Modifier.padding(vertical = 9.dp),color = Rule)
    }
}

@Composable private fun Parameter(model: InstrumentModel,node: Node,key: String,label: String) {
    val ref = node.ref
    val spec = model.catalog.module(ref)!!.params.getValue(key)
    val value = node.params.getValue(key)
    val custom = model.edit.selection.overrides.any { it.ref == ref && key in it.params }
    val reset: (() -> Unit)? = if (custom) ({ model.select { overrideValue(ref,key,null) } }) else null
    Dial(label,value,spec.min..spec.max, if (key == "width") value.roundToInt().toString() else
        "${(100*value).roundToInt()}%",reset,model::finishGesture) {
        model.select(ref.id + key) { overrideValue(ref,key, if (key == "width") it.roundToInt().toDouble() else it) }
    }
}

@Composable private fun Graphics(model: InstrumentModel) {
    val overlay = model.edit.selection.overlay
    val allowed = model.studio?.imported != true
    val kinds = OverlayKind.entries.filter { allowed || it != OverlayKind.CAPTURE_DATE }
    var custom by remember { mutableStateOf(overlay.customDate ?: "1997-08-16") }
    Note("Optional burn-in · This changes the image, never the actual capture metadata.")
    Choices(kinds.map { when (it) {
        OverlayKind.NONE -> "Off"
        OverlayKind.REC -> "REC"
        OverlayKind.ELAPSED -> "Elapsed"
        OverlayKind.CAPTURE_DATE -> "Capture date"
        OverlayKind.CUSTOM_DATE -> "Fictional date"
    } }, kinds.indexOf(overlay.kind)) {
        val kind = kinds[it]
        val date = if (kind == OverlayKind.CUSTOM_DATE) custom.takeIf { text ->
            text.length == 10 && runCatching { LocalDate.parse(text) }.isSuccess
        } ?: "1997-08-16" else null
        model.select { copy(overlay = Overlay(kind,date,overlay.beforeMedium)) }
    }
    if (overlay.kind == OverlayKind.CUSTOM_DATE) {
        val valid = custom.length == 10 && runCatching { LocalDate.parse(custom) }.isSuccess
        OutlinedTextField(custom, { next ->
            custom = next.take(10)
            if (custom.length == 10 && runCatching { LocalDate.parse(custom) }.isSuccess)
                model.select("date") { copy(overlay = overlay.copy(customDate = custom)) }
        },Modifier.fillMaxWidth(),label = { Text("Year-month-day") },isError = !valid,singleLine = true,shape = Corner)
        if (!valid) Note("Enter a valid date such as 1997-08-16. The last valid value remains in use.",color = Amber)
    }
    if (overlay.kind != OverlayKind.NONE) {
        Toggle("Before medium damage",overlay.beforeMedium,"Turn off for a clean annotation after playback.") {
            model.select { copy(overlay = overlay.copy(beforeMedium = it)) }
        }
    }
}

@Composable internal fun Sound(model: InstrumentModel) {
    val muted = model.edit.recipe.audio.mode == AudioMode.MUTE
    if (model.studio != null && model.studio?.info?.hasAudio != true) {
        Note("This source has no audio track.")
    } else {
        Toggle("Mute exported sound", muted, "Original keeps the source AAC track. Microphone capture is a separate choice.") {
            model.select { copy(audio = AudioRecipe(if (it) AudioMode.MUTE else AudioMode.ORIGINAL)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun Framing(model: InstrumentModel) {
    val edit = model.edit
    val info = model.studio?.info ?: return
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
        if (info.durationUs > 0) {
            val length = info.durationUs
            val trim = edit.trim ?: Trim(0,length)
            val shortest = minOf(250_000L,length)
            Text("Trim source",color = Ivory,fontSize = 16.sp)
            Label(duration(trim.startUs)+" – "+duration(trim.endUs)+" · " +
                String.format(Locale.ROOT,"%.2f seconds",trim.durationUs/1_000_000.0),color = Amber)
            RangeSlider((trim.startUs.toFloat()/length)..(trim.endUs.toFloat()/length), { r ->
                val first = (r.start*length).toLong().coerceIn(0,length-shortest)
                val last = (r.endInclusive*length).toLong().coerceIn(first+shortest,length)
                model.change(edit.copy(trim = Trim(first,last)),"trim")
            },Modifier.fillMaxWidth().semantics { contentDescription = "Trim endpoints" },
                enabled = length > shortest,onValueChangeFinished = model::finishGesture)
            if (edit.trim != null) Action("Use full clip") { model.change(edit.copy(trim = null)) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp),color = Rule)
        }
        Delivery(model)
        Label("SOURCE  ·  ${info.width} × ${info.height}", Modifier.padding(vertical = 10.dp))
        val crop = edit.crop
        val zoom = 1.0/crop.width
        val x = if (crop.width >= 1.0) .5 else crop.left/(1-crop.width)
        val y = if (crop.height >= 1.0) .5 else crop.top/(1-crop.height)
        Dial("Crop scale", zoom,1.0..4.0, String.format(Locale.ROOT,"%.2f×",zoom),finish = model::finishGesture) {
            model.change(edit.copy(crop = framing(it,x,y)),"zoom")
        }
        if (zoom > 1.0001) {
            Dial("Horizontal position",x,finish = model::finishGesture) {
                model.change(edit.copy(crop = framing(zoom,it,y)),"panX")
            }
            Dial("Vertical position",y,finish = model::finishGesture) {
                model.change(edit.copy(crop = framing(zoom,x,it)),"panY")
            }
            Action("Reset crop") { model.change(edit.copy(crop = Crop.Full)) }
        }
        Note("Only retained source pixels are available. The output shape is fitted inside the selected area.")
        if (info.hasAudio) Sound(model)
    }
}
