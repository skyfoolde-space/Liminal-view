package com.foundfootage.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foundfootage.projects.*
import com.foundfootage.render_core.AudioMode
import java.util.Locale

@Composable internal fun StudioScreen(model: InstrumentModel, open: (Panel) -> Unit) {
    val project = model.studio ?: return
    val info = project.info ?: return
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val items by model.archive.collectAsStateWithLifecycle()
    val live = items.find { it.id == project.id } ?: project
    if (model.operation == Operation.EXPORT) {
        ExportProgress(live, model)
        return
    }
    var generation by remember(project.id) { mutableIntStateOf(0) }
    var player by remember(project.id,generation) { mutableStateOf(Playback()) }
    var error by remember(project.id,generation) { mutableStateOf<String?>(null) }
    val view = remember(project.id,generation) {
        val version = generation
        Viewfinder(context,project,model.edit,{ player = it },{ error = it },{
            if (generation == version && error == null) generation++
        })
    }
    DisposableEffect(view,owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) view.pauseMovie() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); view.close() }
    }
    val target = model.edit.output(info)
    val interactive = !model.busy
    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Tool(Glyph.ARCHIVE,"Archive",enabled = interactive) { model.navigate(Page.ARCHIVE) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Heading("Studio")
                Label(if (model.compare) "Clean source" else "Experimental")
            }
            Tool(Glyph.COMPARE,"Compare",active = model.compare, enabled = interactive) { model.compare = !model.compare }
        }
    }
    val screen: @Composable BoxScope.() -> Unit = {
        if (error == null) {
            key(view) {
                AndroidView({ view }, Modifier.align(Alignment.Center).aspectRatio(target.aspect.toFloat())
                    .semantics { contentDescription = "Studio preview" }, update = { it.update(model.edit,model.compare) })
            }
        } else {
            Column(Modifier.align(Alignment.Center).padding(18.dp)) {
                Note(error.orEmpty())
                Action("Retry preview") { generation++ }
            }
        }
    }
    val controls: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            if (project.kind == MediaKind.VIDEO) PlaybackBar(model,view,player,info.durationUs)
            Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                    Text(model.edit.selection.label, color = Ivory,fontSize = 17.sp, maxLines = 1)
                    Label("${target.width} × ${target.height} · " + if (info.hasAudio)
                        if (model.edit.recipe.audio.mode == AudioMode.MUTE) "Muted" else "Original audio"
                        else if (project.kind == MediaKind.VIDEO) "Silent" else "JPEG")
                }
                Action("Undo",enabled = interactive && model.editor.canUndo,onClick = model::undo)
                Action("Redo",enabled = interactive && model.editor.canRedo,onClick = model::redo)
            }
            HorizontalDivider(color = Rule)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                Tool(Glyph.LOOKS,"Looks",enabled = interactive) { open(Panel.LOOKS) }
                Tool(Glyph.ADJUST,"Adjust",enabled = interactive) { open(Panel.ADJUST) }
                Action(if (project.kind == MediaKind.VIDEO) "Trim & crop" else "Crop",
                    enabled = interactive, color = Ivory) { view.pauseMovie(); open(Panel.FRAME) }
                Action(model.edit.tier.name, enabled = interactive) { open(Panel.FRAME) }
            }
            HorizontalDivider(color = Rule)
            if (!project.retainSource) Note("Export deletes the clean source after verification. Future editing will be lost.",
                Modifier.padding(top = 8.dp), Amber)
            var confirm by remember { mutableStateOf(false) }
            if (confirm) Confirm("Export and discard source?", "Only the verified gallery copy will remain. You will lose the ability to change the look.",
                "Export", { confirm = false }) { confirm = false; model.export() }
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Action("Defer", enabled = interactive, color = Silver, onClick = model::defer)
                live.derivatives.firstOrNull()?.let { uri ->
                    Action("Share last",enabled = interactive) { showPublic(context,model,live,uri,true) }
                }
                Primary("Export", enabled = interactive) {
                    if (project.retainSource) model.export() else confirm = true
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth <= maxHeight) {
            Column {
                header()
                Box(Modifier.weight(1f).fillMaxWidth().background(Frame), content = screen)
                controls()
            }
        } else {
            Row {
                Box(Modifier.weight(1f).fillMaxHeight().background(Frame), content = screen)
                Column(Modifier.width(minOf(370.dp,this@BoxWithConstraints.maxWidth*.48f)).verticalScroll(rememberScrollState())) {
                    header(); controls()
                }
            }
        }
    }
}

@Composable private fun PlaybackBar(model: InstrumentModel, view: Viewfinder, player: Playback, length: Long) {
    val start = model.edit.trim?.startUs ?: 0
    val end = model.edit.trim?.endUs ?: length
    var drag by remember { mutableStateOf<Float?>(null) }
    Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
        Action(if (player.playing) "Pause" else "Play",enabled = player.prepared,onClick = view::playPause)
        Slider(drag ?: ((player.us-start).toFloat()/(end-start)).coerceIn(0f,1f),
            onValueChange = { drag = it; view.scrub(start + ((end-start)*it).toLong()) },
            modifier = Modifier.weight(1f).semantics { contentDescription = "Source position" },
            enabled = player.prepared, onValueChangeFinished = { drag = null })
        Label(duration(player.us-start) + " · " + duration(end-start),Modifier.padding(start = 8.dp))
    }
}

@Composable private fun ExportProgress(project: MediaProject, model: InstrumentModel) {
    val percent = project.progress.coerceIn(0f,1f)
    Column(Modifier.fillMaxSize().padding(26.dp), verticalArrangement = Arrangement.Center) {
        Label("STUDIO",color = Amber)
        Spacer(Modifier.height(10.dp))
        Heading(if (percent >= .97f) "Checking gallery copy" else "Rendering from source")
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(progress = { percent }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Label(String.format(Locale.ROOT,"%d%%",(percent*100).toInt()))
        Spacer(Modifier.height(20.dp))
        Note("Keep this screen open. Leaving the app defers the export. You can restart it from Archive.")
        Row {
            Action("Defer export") { model.stopExport(true) }
            Action("Cancel",color = Silver) { model.stopExport(false) }
        }
    }
}
