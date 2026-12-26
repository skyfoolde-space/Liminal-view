package com.foundfootage.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.provider.Settings
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foundfootage.capture.*
import com.foundfootage.render_core.*
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private fun Context.granted(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

@Composable internal fun CameraScreen(model: InstrumentModel, pick: () -> Unit, open: (Panel) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var allowed by remember { mutableStateOf(context.granted(Manifest.permission.CAMERA)) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var mic by remember { mutableStateOf(context.granted(Manifest.permission.RECORD_AUDIO)) }
    val grant = rememberLauncherForActivityResult(RequestPermission()) { allowed = it; denied = !it }
    val sound = rememberLauncherForActivityResult(RequestPermission()) {
        mic = it
        model.useMic(it)
        if (!it) model.tell("Microphone unavailable. You can still record silent video.")
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                allowed = context.granted(Manifest.permission.CAMERA)
                mic = context.granted(Manifest.permission.RECORD_AUDIO)
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    var generation by remember { mutableIntStateOf(0) }
    var viewError by remember(generation) { mutableStateOf<String?>(null) }
    val view = remember(allowed, generation) {
        val version = generation
        if (allowed) Viewfinder(context, null, model.edit, {}, { viewError = it }, {
            if (generation == version && viewError == null) generation++
        }) else null
    }
    val camera = remember(view, owner) { view?.let { CameraXSource(context, owner, it) } }
    val state = camera?.state?.collectAsStateWithLifecycle()?.value ?: CaptureState()
    var mode by rememberSaveable { mutableStateOf(CaptureMode.VIDEO) }
    var facing by rememberSaveable { mutableStateOf(Facing.REAR) }
    var lens by rememberSaveable { mutableStateOf<String?>(null) }
    var meter by remember { mutableStateOf(false) }
    val audio = mic && model.microphone && mode == CaptureMode.VIDEO
    val capturing = model.operation == Operation.CAPTURE
    val locked = model.busy || state.busy
    val ready = state.phase == CapturePhase.READY && model.ready && viewError == null
    val caps = state.capabilities
    val changeSide = if (facing == Facing.REAR) caps.front else caps.rear

    DisposableEffect(camera, view) {
        val manager = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                view?.display?.let { if (it.displayId == displayId) camera?.setRotation(it.rotation) }
            }
        }
        manager?.registerDisplayListener(listener, null)
        onDispose {
            manager?.unregisterDisplayListener(listener)
            camera?.close()
            view?.close()
        }
    }
    LaunchedEffect(camera, mode, facing, lens) {
        if (camera != null) {
            @Suppress("DEPRECATION")
            val rotation = view?.display?.rotation ?: context.getSystemService(android.view.WindowManager::class.java)
                ?.defaultDisplay?.rotation ?: Surface.ROTATION_0
            camera.bind(mode, facing, rotation, lens)
        }
        meter = false
    }
    LaunchedEffect(state.phase) {
        if (state.phase == CapturePhase.RECORDING) view?.resetTime()
    }
    LaunchedEffect(state.error, state.phase) {
        if (state.phase != CapturePhase.ERROR) state.error?.message?.let(model::tell)
    }
    BackHandler(capturing) { camera?.stop() }

    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(start = 17.dp, end = 6.dp, top = 6.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (capturing) {
                Text(when (state.phase) {
                    CapturePhase.RECORDING -> "●  REC   " + duration(state.elapsedUs)
                    CapturePhase.STARTING -> "Starting"
                    else -> "Finalizing"
                }, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, color = Red, fontSize = 19.sp)
            } else Brand(Modifier.weight(1f))
            if (allowed && mode == CaptureMode.VIDEO && context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) {
                Action(if (audio) "Mic on" else "Mic off", enabled = !locked, color = if (audio) Amber else Silver) {
                    if (mic) model.useMic(!audio) else sound.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
            Tool(Glyph.OPTIONS,"Settings",enabled = !locked,showLabel = false) { open(Panel.SETTINGS) }
        }
    }
    val display: @Composable BoxScope.(Boolean) -> Unit = { portrait ->
        val target = outputSize(model.edit.selection.aspect, Tier.SD, portrait)
        val aspect = target.width.toFloat()/target.height
        when {
            !allowed -> PermissionView(denied, {
                if (denied) {
                    val settings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package",context.packageName,null))
                    runCatching { context.startActivity(settings) }.onFailure { grant.launch(Manifest.permission.CAMERA) }
                } else grant.launch(Manifest.permission.CAMERA)
            }, pick)
            view != null && camera != null -> {
                Box(Modifier.align(Alignment.Center).aspectRatio(aspect)) {
                    key(view) { CameraImage(view, camera, state, model) }
                    if (state.phase == CapturePhase.BINDING) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    if (state.locked) Action("Unlock focus", Modifier.align(Alignment.TopStart).background(Frame)) { camera.unlock() }
                    if (ready || state.phase == CapturePhase.RECORDING) {
                        HardwareBar(camera, state, meter, { meter = !meter },
                            Modifier.align(Alignment.BottomCenter), enabled = !locked || state.phase == CapturePhase.RECORDING)
                    }
                }
            }
        }
        // Preserve the surface through a recoverable camera error. Removing the view
        // would signal a lost surface and otherwise cause an automatic retry loop.
        if (allowed && (viewError != null || state.phase == CapturePhase.ERROR)) {
            Column(Modifier.fillMaxSize().background(Frame).verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Note(viewError ?: state.error?.message ?: "Camera unavailable.")
                Primary("Retry camera", Modifier.padding(top = 16.dp), !locked) { generation++ }
                Action("Import media", enabled = !locked, onClick = pick)
            }
        }
    }
    val controls: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable(enabled = !locked) { open(Panel.LOOKS) }.padding(vertical = 8.dp)) {
                    Text(model.edit.selection.label, color = Ivory, fontSize = 17.sp, maxLines = 1)
                    Label(if (model.compare) "Clean preview" else "Experimental", color = Amber)
                }
                if (allowed) Tool(Glyph.COMPARE,"Compare",enabled = !locked,active = model.compare,showLabel = false) {
                    model.compare = !model.compare
                }
                Action(model.edit.selection.aspect.label, enabled = !locked, color = Ivory) {
                    model.select { copy(aspect = if (aspect == Aspect.FOUR_THREE) Aspect.SIXTEEN_NINE else Aspect.FOUR_THREE) }
                }
            }
            HorizontalDivider(color = Rule)
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly) {
                Tool(Glyph.ARCHIVE,"Archive",Modifier.weight(1f),!locked) { model.navigate(Page.ARCHIVE) }
                Tool(Glyph.LOOKS,"Looks",Modifier.weight(1f),!locked) { open(Panel.LOOKS) }
                val running = state.phase == CapturePhase.RECORDING || state.phase == CapturePhase.STARTING
                Shutter(mode, running, running || ready && !locked) {
                    if (camera != null) {
                        if (running) camera.stop() else model.capture(camera, audio)
                    }
                }
                Tool(Glyph.ADJUST,"Adjust",Modifier.weight(1f),!locked) { open(Panel.ADJUST) }
                Tool(Glyph.FLIP,"Flip",Modifier.weight(1f),changeSide && !locked) {
                    lens = null
                    facing = if (facing == Facing.REAR) Facing.FRONT else Facing.REAR
                }
            }
            if (!locked) {
                Choices(listOf("Photo","Video"), if (mode == CaptureMode.PHOTO) 0 else 1) {
                    mode = if (it == 0) CaptureMode.PHOTO else CaptureMode.VIDEO
                }
            }
            if (caps.lenses.count { it.facing == facing } > 1 && !locked) {
                val options = caps.lenses.filter { it.facing == facing }
                Choices(options.map { "Lens " + it.id }, options.indexOfFirst { it.id == caps.lensId }) {
                    lens = options[it].id
                }
            }
            if (allowed) {
                val estimate = if (mode == CaptureMode.VIDEO) "≈200 MB per min" else "≈32 MB"
                Label((if (model.retain) "Keep source" else "Delete after export") + " · " + estimate,
                    Modifier.padding(bottom = 7.dp))
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val portrait = maxHeight >= maxWidth
        if (portrait) {
            Column {
                header()
                Box(Modifier.weight(1f).fillMaxWidth().background(Frame)) { display(true) }
                controls()
            }
        } else {
            Row {
                Box(Modifier.weight(1f).fillMaxHeight().background(Frame)) { display(false) }
                Column(Modifier.width(minOf(370.dp,this@BoxWithConstraints.maxWidth*.47f)).verticalScroll(rememberScrollState())) {
                    header(); controls()
                }
            }
        }
    }
}

@Composable private fun PermissionView(denied: Boolean, grant: () -> Unit, pick: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(14.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val l = 17.dp.toPx()
            for (x in listOf(0f,size.width)) for (y in listOf(0f,size.height)) {
                drawLine(Muted, Offset(x,y), Offset(if (x==0f) l else x-l,y), 1.dp.toPx())
                drawLine(Muted, Offset(x,y), Offset(x,if (y==0f) l else y-l), 1.dp.toPx())
            }
        }
        Column(Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Insignia(Glyph.LENS, Silver, Modifier.size(42.dp))
            Heading("Open the camera")
            Text("Allow camera access to record, or import a photo or video from this device.",
                Modifier.widthIn(max = 280.dp), color = Silver, textAlign = TextAlign.Center, fontSize = 15.sp, lineHeight = 21.sp)
            Primary(if (denied) "Open app settings" else "Allow camera", Modifier.padding(top = 5.dp), onClick = grant)
            Action("Import media", color = Ivory, onClick = pick)
        }
    }
}

@Composable private fun Shutter(mode: CaptureMode, recording: Boolean, enabled: Boolean, capture: () -> Unit) {
    val description = if (recording) "Stop recording" else if (mode == CaptureMode.VIDEO) "Record video" else "Take photo"
    val color = if (mode == CaptureMode.VIDEO) Red else Ivory
    Box(Modifier.size(74.dp).semantics { contentDescription = description }
        .clickable(enabled, role = Role.Button, onClick = capture),contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(68.dp)) {
            drawCircle(if (enabled) Ivory else Muted, radius = size.minDimension/2-2.dp.toPx(), style = Stroke(2.dp.toPx()))
        }
        Box(Modifier.size(if (recording) 30.dp else 52.dp).background(if (enabled) color else Rule,
            if (recording) Corner else CircleShape))
    }
}

@Composable private fun CameraImage(view: Viewfinder, camera: CameraXSource, state: CaptureState, model: InstrumentModel) {
    var mark by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(mark) { if (mark != null) { delay(1200); mark = null } }
    val caps = state.capabilities
    AndroidView({ view }, Modifier.fillMaxSize()
        .semantics { contentDescription = "Camera preview" }
        .pointerInput(camera,caps.focus,caps.meter,caps.lock) {
            detectTapGestures(
                onLongPress = { point ->
                    if (caps.lock) {
                        mark = point
                        camera.focus(point.x/size.width,point.y/size.height,size.width.toFloat()/size.height,true)
                    }
                },
                onTap = { point ->
                    if (caps.focus || caps.meter) {
                        mark = point
                        camera.focus(point.x/size.width,point.y/size.height,size.width.toFloat()/size.height)
                    }
                },
            )
        }.pointerInput(camera,caps.zoomRange) {
            detectTransformGestures { _, _, zoom, _ ->
                if (zoom != 1f && caps.zoomRange.start < caps.zoomRange.endInclusive)
                    camera.zoom((camera.state.value.zoom*zoom).coerceIn(caps.zoomRange))
            }
        }, update = { it.update(model.edit, model.compare) })
    mark?.let { point ->
        Canvas(Modifier.fillMaxSize()) { drawCircle(Amber,29.dp.toPx(),point,style = Stroke(1.5.dp.toPx())) }
    }
}

@Composable private fun HardwareBar(camera: CameraXSource, state: CaptureState, meter: Boolean,
                                    toggle: () -> Unit, modifier: Modifier, enabled: Boolean) {
    val caps = state.capabilities
    val light = caps.exposureRange.first < caps.exposureRange.last
    Row(modifier.background(Frame.copy(alpha = .78f)).horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically) {
        if (meter && light) {
            Action("Done", onClick = toggle)
            Slider(state.exposure.toFloat(), { camera.exposure(it.roundToInt()) },
                Modifier.width(155.dp).semantics { contentDescription = "Exposure compensation" },
                enabled = enabled, valueRange = caps.exposureRange.first.toFloat()..caps.exposureRange.last.toFloat())
            Label(String.format(Locale.ROOT,"%+.1f EV",state.exposure*caps.exposureStep),Modifier.padding(horizontal = 8.dp))
        } else {
            if (light) Action("EV", color = Ivory, onClick = toggle)
            if (caps.zoomRange.start < caps.zoomRange.endInclusive) {
                val options = (listOf(caps.zoomRange.start,1f,2f,5f)).distinct().filter { it in caps.zoomRange }
                options.forEach { ratio ->
                    val label = if (ratio == ratio.toInt().toFloat()) ratio.toInt().toString()
                        else String.format(Locale.ROOT,"%.1f",ratio)
                    Action(label+"×", enabled = enabled, color = if (kotlin.math.abs(state.zoom-ratio)<.05f) Amber else Ivory) {
                        camera.zoom(ratio)
                    }
                }
            }
            if (caps.torch) Action(if (state.torch) "Light on" else "Light", color = if (state.torch) Amber else Ivory) {
                camera.torch(!state.torch)
            }
            if (caps.flash) Action(if (state.flash) "Flash on" else "Flash", color = if (state.flash) Amber else Ivory) {
                camera.flash(!state.flash)
            }
        }
    }
}
