package com.foundfootage.app

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val model by lazy { ViewModelProvider(this)[InstrumentModel::class.java] }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            MaterialTheme(colorScheme = scheme) {
                val awake = model.operation in setOf(Operation.CAPTURE, Operation.EXPORT)
                DisposableEffect(awake) {
                    if (awake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                }
                // Keep framing and the underlying camera surface stable for this take only.
                val taking = model.operation == Operation.CAPTURE
                DisposableEffect(taking) {
                    val previous = requestedOrientation
                    if (taking) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
                    onDispose { if (taking) requestedOrientation = previous }
                }
                Instrument(model)
            }
        }
    }

    override fun onStop() {
        model.background()
        super.onStop()
    }
}

internal enum class Panel { LOOKS, ADJUST, SETTINGS, FRAME }

@Composable private fun Instrument(model: InstrumentModel) {
    val picker = rememberLauncherForActivityResult(OpenDocument()) { it?.let(model::import) }
    val pick = { picker.launch(arrayOf("image/jpeg", "image/png", "video/mp4")) }
    var panel by remember(model.page) { mutableStateOf<Panel?>(null) }
    var leave by remember { mutableStateOf(false) }
    val operation = model.operation
    BackHandler(model.page != Page.CAMERA || panel != null || model.busy) {
        when {
            panel != null -> panel = null
            operation == Operation.EXPORT -> leave = true
            model.busy -> Unit
            model.page == Page.STUDIO -> model.navigate(Page.ARCHIVE)
            else -> model.navigate(Page.CAMERA)
        }
    }
    Box(Modifier.fillMaxSize().instrumentBody().safeDrawingPadding()) {
        when (model.page) {
            Page.CAMERA -> CameraScreen(model, pick) { panel = it }
            Page.ARCHIVE -> ArchiveScreen(model, pick)
            Page.STUDIO -> StudioScreen(model) { panel = it }
        }
        if (operation == Operation.IMPORT || operation == Operation.OPEN || operation == Operation.REMOVE) {
            Box(Modifier.fillMaxSize().background(Frame.copy(alpha = .89f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(18.dp))
                    Text(when (operation) {
                        Operation.IMPORT -> "Copying and checking media"
                        Operation.OPEN -> "Opening source"
                        else -> "Updating Archive"
                    })
                }
            }
        }
        model.message?.let { text ->
            LaunchedEffect(text) { delay(6500); model.tell(null) }
            Snackbar(Modifier.align(Alignment.TopCenter).padding(12.dp), containerColor = Ivory,
                contentColor = Frame, action = { Action("Dismiss", color = Coal) { model.tell(null) } }) { Text(text) }
        }
        panel?.let { sheet -> WorkPanel(model, sheet) { panel = null } }
        if (leave && operation == Operation.EXPORT) {
            Confirm("Defer export?", "Your source and edits will stay in Archive. A later export starts at the beginning.",
                "Defer", { leave = false }) { leave = false; model.stopExport(true) }
        }
    }
}

@Composable internal fun Confirm(title: String, detail: String, action: String,
                                dismiss: () -> Unit, accept: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Heading(title) }, text = { Note(detail) },
        confirmButton = { Action(action, color = Red, onClick = accept) },
        dismissButton = { Action("Keep", color = Ivory, onClick = dismiss) }, shape = Corner)
}

@Composable internal fun Brand(modifier: Modifier = Modifier) {
    Column(modifier) {
        Heading("Found Footage")
        Label(androidx.compose.ui.res.stringResource(R.string.engineering_preview))
    }
}
