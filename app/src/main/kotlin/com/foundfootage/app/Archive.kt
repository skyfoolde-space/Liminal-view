package com.foundfootage.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foundfootage.presets.PresetCodec
import com.foundfootage.projects.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun ArchiveScreen(model: InstrumentModel, pick: () -> Unit) {
    val items by model.archive.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Tool(Glyph.CAMERA, "Camera", enabled = !model.busy) { model.navigate(Page.CAMERA) }
            Heading("Archive",Modifier.weight(1f).padding(start = 15.dp))
            Action("Import media", enabled = !model.busy, onClick = pick)
        }
        HorizontalDivider(color = Rule)
        if (items.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(26.dp),
                verticalArrangement = Arrangement.Center,horizontalAlignment = Alignment.Start) {
                Label("LOCAL MEDIA", color = Amber)
                Spacer(Modifier.height(10.dp))
                Heading("Start with a source")
                Spacer(Modifier.height(10.dp))
                Note("Import a JPEG, PNG or SDR H.264 video, or return to the camera to record. Studio edits a private copy.")
                Spacer(Modifier.height(16.dp))
                Note("Photos up to 24 MP. Video up to 1080p, 60 fps, 10 minutes and 2 GiB. Use AAC sound or silent clips.")
                Spacer(Modifier.height(22.dp))
                Primary("Choose a file", enabled = !model.busy, onClick = pick)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp)) {
                item { Label("ON THIS DEVICE  ·  " + items.size, Modifier.padding(16.dp)) }
                items(items, key = { it.id }) { item -> ArchiveRow(item,model) }
                item { Note("Importing copies the selected media into private storage. Exports are separate gallery items.",
                    Modifier.padding(16.dp)) }
            }
        }
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm")
private fun MediaProject.status() = when (state) {
    ProjectState.CAPTURING -> "Recording"
    ProjectState.SOURCE_FINALIZING -> "Checking source"
    ProjectState.SOURCE_READY -> "Edit ready"
    ProjectState.DEFERRED -> "Deferred"
    ProjectState.RENDERING -> "Exporting"
    ProjectState.READY -> "Exported"
    ProjectState.CANCELED -> "Canceled"
    ProjectState.FAILED -> "Needs attention"
    ProjectState.RECOVERABLE -> "Interrupted"
}

@Composable private fun ArchiveRow(item: MediaProject, model: InstrumentModel) {
    val context = LocalContext.current
    val title by produceState(if (item.kind == MediaKind.PHOTO) "Photo" else "Video",item.recipeJson) {
        value = withContext(Dispatchers.Default) {
            runCatching { PresetCodec().decodeEdit(item.recipeJson,model.catalog).selection.label }
                .getOrDefault("Unknown look")
        }
    }
    var expanded by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<String?>(null) }
    val editable = item.source != null && (item.info != null || item.state == ProjectState.RECOVERABLE)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().clickable(enabled = !model.busy) {
            if (editable) model.open(item) else expanded = !expanded
        }.padding(vertical = 10.dp),verticalAlignment = Alignment.CenterVertically) {
            SourceThumbnail(item)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, color = Ivory, fontSize = 17.sp)
                Note(dateFormat.format(Instant.ofEpochMilli(item.createdAt).atZone(ZoneId.systemDefault())))
                val kind = if (item.kind == MediaKind.VIDEO) duration(item.info?.durationUs ?: 0) else "Photo"
                Label(kind + " · " + item.status(),color = Amber)
                Note(if (item.source == null) "No private source" else if (item.imported) "Imported copy" else "Clean source")
            }
            Tool(Glyph.OPTIONS, "Manage item",enabled = !model.busy,active = expanded, showLabel = false) {
                expanded = !expanded
            }
        }
        if (expanded) {
            if (editable) {
                Action(if (item.info == null) "Check interrupted source" else "Open Studio") { model.open(item) }
            }
            if (item.derivatives.isEmpty()) Note("No gallery export yet.")
            item.derivatives.forEachIndexed { index, uri ->
                Row(Modifier.horizontalScroll(rememberScrollState()),verticalAlignment = Alignment.CenterVertically) {
                    Label("Copy " + (item.derivatives.size-index))
                    Action("View") { showPublic(context,model,item,uri,false) }
                    Action("Share") { showPublic(context,model,item,uri,true) }
                    Action("Delete copy",color = Red) { remove = uri }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                if (item.source != null) Action("Delete source",color = Red) { remove = "source" }
                Action("Remove project",color = Red) { remove = "project" }
            }
        }
        HorizontalDivider(color = Rule)
    }
    remove?.let { target ->
        val (title, explanation) = when (target) {
            "source" -> "Delete private source?" to
                "This permanently removes the private original. You will lose clean editing. Gallery copies and the external import remain."
            "project" -> "Remove project?" to
                "This removes the private source, edits and project history. Gallery copies and external imports remain."
            else -> "Delete gallery copy?" to
                (if (item.source == null && item.derivatives.size == 1) "There is no private source. This may be the last copy."
                else "This removes just this exported file from the device gallery.")
        }
        Confirm(title, explanation, "Delete", { remove = null }) {
            model.remove(item, target.takeUnless { it == "project" })
            remove = null
        }
    }
}

internal fun showPublic(context: Context, model: InstrumentModel, item: MediaProject, uri: String, share: Boolean) {
    val mime = if (item.kind == MediaKind.PHOTO) "image/jpeg" else "video/mp4"
    val address = Uri.parse(uri)
    val intent = if (share) Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, address)
        else Intent(Intent.ACTION_VIEW).setDataAndType(address,mime)
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    runCatching { context.startActivity(if (share) Intent.createChooser(intent,"Share copy") else intent) }
        .onFailure { model.tell("This gallery item or a compatible app is unavailable.") }
}

@Composable private fun SourceThumbnail(item: MediaProject) {
    val context = LocalContext.current
    val thumbnail by produceState<Bitmap?>(null,item.source,item.derivatives.firstOrNull()) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = item.source
                when {
                    file == null -> item.derivatives.firstOrNull()?.let {
                        context.contentResolver.loadThumbnail(Uri.parse(it),Size(176,176),null)
                    }
                    item.info == null -> null
                    item.kind == MediaKind.PHOTO -> decodeStill(file,192)
                    else -> MediaMetadataRetriever().use { retriever ->
                        retriever.setDataSource(file.path)
                        retriever.getScaledFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,192,192)
                    }
                }
            }.getOrNull()
        }
    }
    Box(Modifier.size(76.dp,88.dp).background(Frame), contentAlignment = Alignment.Center) {
        val image = thumbnail
        if (image == null) Insignia(Glyph.ARCHIVE,Muted)
        else Image(image.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale = ContentScale.Crop)
    }
}
