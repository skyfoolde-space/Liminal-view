package com.foundfootage.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foundfootage.render_core.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun WorkPanel(model: InstrumentModel, panel: Panel, dismiss: () -> Unit) {
    val title = when (panel) {
        Panel.LOOKS -> "Looks"
        Panel.ADJUST -> "Adjust"
        Panel.FRAME -> "Framing"
        Panel.SETTINGS -> "Camera settings"
    }
    val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = Plate, contentColor = Ivory,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = null, scrimColor = Frame.copy(alpha = .14f)) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxOf(275.dp,height*.57f)).padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 5.dp),verticalAlignment = Alignment.CenterVertically) {
                Heading(title,Modifier.weight(1f))
                if (panel != Panel.SETTINGS) Tool(Glyph.COMPARE,"Clean preview",active = model.compare,
                    showLabel = false) { model.compare = !model.compare }
                Action("Done",onClick = dismiss)
            }
            HorizontalDivider(color = Rule)
            when (panel) {
                Panel.LOOKS -> Looks(model)
                Panel.ADJUST -> Adjustments(model)
                Panel.FRAME -> Framing(model)
                Panel.SETTINGS -> CameraSettings(model)
            }
        }
    }
}

@Composable private fun CameraSettings(model: InstrumentModel) {
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 14.dp)) {
        Toggle("Keep clean source",model.retain,
            "Retain original pixels and sound so you can change the camera later. Imports always use a private copy.") {
            if (it) model.retainSource(true) else confirm = true
        }
        Spacer(Modifier.height(14.dp))
        Delivery(model)
        HorizontalDivider(Modifier.padding(vertical = 13.dp), color = Rule)
        Note("Tap the viewfinder to focus. Hold to lock on supported cameras. Pinch to zoom. Flash and torch use visible light.")
        Spacer(Modifier.height(12.dp))
        Note("Record lawfully. Ask permission before filming people or private spaces. Captures stay local. Gallery exports are separate copies.")
        Spacer(Modifier.height(12.dp))
        Note("Engineering preview · All cameras are experimental. Pixel 10 capture, playback and color still need physical testing.", color = Amber)
        Spacer(Modifier.height(14.dp))
    }
    if (confirm) Confirm("Stop keeping originals?", "Future recordings will lose their clean source after a verified export. You can still defer or cancel before publication.",
        "Turn off", { confirm = false }) { model.retainSource(false); confirm = false }
}

@Composable internal fun Delivery(model: InstrumentModel) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Output shape", Modifier.weight(1f), color = Ivory)
        Choices(Aspect.entries.map { it.label },model.edit.selection.aspect.ordinal) { index ->
            model.select { copy(aspect = Aspect.entries[index]) }
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
        Text("Export size",Modifier.weight(1f),color = Ivory)
        Choices(listOf("HD","SD"),model.edit.tier.ordinal) { model.change(model.edit.copy(tier = Tier.entries[it])) }
    }
    val info = model.studio?.info
    val size = info?.let { model.edit.output(it) } ?: outputSize(model.edit.selection.aspect,model.edit.tier,false)
    Note("${size.width} × ${size.height} pixels" + if (info == null) " in landscape. Portrait swaps dimensions." else "")
    Note("Video uses SDR H.264 at 30 fps. Photos use JPEG.")
}

@Composable private fun Looks(model: InstrumentModel) {
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val catalog = model.catalog
    val selection = model.edit.selection
    val custom = model.saved.associateBy { it.ref }
    val refs = when (tab) {
        0 -> catalog.scenes.map { it.ref }
        1 -> catalog.cameras.map { it.ref }
        2 -> catalog.atmospheres.map { it.ref }
        3 -> catalog.conditions.map { it.ref }
        else -> (model.favorites + custom.keys).toList()
    }
    Choices(listOf("Scenes","Cameras","Atmosphere","Wear","Saved"),tab) { tab = it; query = "" }
    HorizontalDivider(color = Rule)
    key(tab) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            if (tab == 4) SavedActions(model)
            if (tab == 1) Note("Experimental · All start at 4:3. Changing equipment keeps the atmosphere and wear.",
                Modifier.padding(top = 10.dp))
            if (tab == 0 || tab == 1 || tab == 4 && refs.isNotEmpty()) {
                OutlinedTextField(query,{ query = it.take(80) }, Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    singleLine = true, placeholder = { Text("Search by name or character") }, shape = Corner)
            }
            var matches = 0
            for (ref in refs) {
                val scene = catalog.scene(ref)
                val camera = catalog.camera(ref)
                val look = custom[ref]
                val entry = entries[ref.id]
                val label = look?.name ?: entry?.label ?: continue
                val info = when {
                    look != null -> look.selection.camera.label + " · " + look.selection.atmosphere.label
                    scene != null -> scene.camera.label + " · " + entry?.detail
                    else -> entry?.detail.orEmpty()
                }
                if (!"$label $info".contains(query.trim(), ignoreCase = true)) continue
                matches++
                val picked = when {
                    look != null -> look.selection == selection
                    else -> ref in listOf(selection.scene,selection.camera,selection.atmosphere,selection.condition)
                }
                key(ref) {
                    var delete by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable {
                            model.select {
                                when {
                                    look != null -> look.selection
                                    scene != null -> catalog.selectScene(ref,seed).copy(aspect = aspect,overlay = overlay,audio = audio)
                                    camera != null -> catalog.switchCamera(this,ref)
                                    catalog.atmosphere(ref) != null -> copy(atmosphere = ref, atmosphereStrength = 1.0)
                                    else -> copy(condition = ref, conditionStrength = if (ref.id == "pristine") 0.0 else 1.0)
                                }
                            }
                        }.padding(vertical = 13.dp, horizontal = 3.dp)) {
                            Text(if (picked) "$label  ·  Selected" else label, color = if (picked) Amber else Ivory, fontSize = 17.sp)
                            Note(info)
                        }
                        if (camera != null || scene != null || look != null) {
                            val starred = ref in model.favorites
                            Tool(Glyph.STAR, (if (starred) "Unfavorite " else "Favorite ") + label,
                                active = starred,showLabel = false) { model.favorite(ref) }
                        }
                        if (look != null) Action("Delete",color = Red) { delete = true }
                    }
                    HorizontalDivider(color = Rule)
                    if (delete) Confirm("Delete this preset?", "Saved projects retain their original recipes.",
                        "Delete", { delete = false }) { model.deletePreset(ref); delete = false }
                }
            }
            if (matches == 0) Note(if (query.isBlank()) "Save your first look or star a scene or camera." else "No matching looks.",
                Modifier.padding(vertical = 20.dp))
        }
    }
}

@Composable private fun SavedActions(model: InstrumentModel) {
    val create = rememberLauncherForActivityResult(CreateDocument("application/json")) { it?.let(model::exportPreset) }
    val open = rememberLauncherForActivityResult(OpenDocument()) { it?.let(model::importPreset) }
    var name by remember { mutableStateOf("") }
    Column {
        Row(Modifier.fillMaxWidth().padding(top = 5.dp),verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(name,{ name = it.take(64) },Modifier.weight(1f),
                label = { Text("New preset name") },singleLine = true, shape = Corner)
            Action("Save look", enabled = name.isNotBlank()) { model.savePreset(name); name = "" }
        }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Action("Import preset") { open.launch(arrayOf("application/json","text/plain","application/octet-stream")) }
            Action("Export current look") { create.launch("Found-Footage-look.json") }
        }
    }
}
