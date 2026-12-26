package com.foundfootage.app

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foundfootage.capture.*
import com.foundfootage.media.MediaFailure
import com.foundfootage.media.MediaInspector
import com.foundfootage.presets.*
import com.foundfootage.projects.*
import com.foundfootage.render_core.*
import java.io.ByteArrayOutputStream
import kotlin.random.Random
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal enum class Page { CAMERA, ARCHIVE, STUDIO }
internal enum class Operation { CAPTURE, IMPORT, OPEN, SAVE, EXPORT, REMOVE }

/** Main-thread UI state. Native camera and player lifetimes belong to the displayed surfaces. */
internal class InstrumentModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FoundFootage
    val catalog = app.catalog
    private val repo = app.repository
    private val codec = PresetCodec()
    private val preferences = app.getSharedPreferences("camera", Context.MODE_PRIVATE)
    val archive = repo.projects.catch { tell("Could not read the archive. Reopen the app.") }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    var page by mutableStateOf(Page.CAMERA)
        private set
    var studio by mutableStateOf<MediaProject?>(null)
        private set
    var operation by mutableStateOf<Operation?>(null)
        private set
    val busy get() = operation != null
    var message by mutableStateOf<String?>(null)
        private set
    var ready by mutableStateOf(false)
        private set
    var retain by mutableStateOf(preferences.getBoolean("retain", true))
        private set
    var microphone by mutableStateOf(preferences.getBoolean("mic", false))
        private set
    var saved by mutableStateOf(emptyList<SavedPreset>())
        private set
    var favorites by mutableStateOf(emptySet<Ref>())
        private set
    var compare by mutableStateOf(false)
    var editor: Editor by mutableStateOf(Editor(catalog.edit(catalog.neutral(Ref("hi8_field"), Random.nextLong()))))
        private set
    val edit: Edit get() = editor.edit
    private var cameraEditor = editor
    private var pending: Job? = null
    private var rendering: Job? = null
    private var stopRequested = false

    init {
        viewModelScope.launch {
            try {
                app.recovery.await()
                ready = true
                refreshPresets()
            } catch (failure: Exception) {
                tell("Could not open local storage. Check available space and restart.")
            }
        }
    }

    fun tell(text: String?) { message = text }
    fun retainSource(enabled: Boolean) {
        retain = enabled
        preferences.edit().putBoolean("retain", enabled).apply()
    }
    fun useMic(enabled: Boolean) {
        microphone = enabled
        preferences.edit().putBoolean("mic", enabled).apply()
    }

    fun select(group: String? = null, change: Selection.() -> Selection) {
        change(edit.editSelection(catalog, change), group)
    }

    fun change(next: Edit, group: String? = null) {
        if (busy) return
        setHistory(editor.change(next, group))
        if (group == null) catalog.resolve(next.selection).notices.firstOrNull()?.let(::tell)
    }
    fun undo() = setHistory(editor.undo())
    fun redo() = setHistory(editor.redo())
    fun finishGesture() { editor = editor.finish() }

    private fun setHistory(next: Editor) {
        if (busy || editor == next) return
        editor = next
        compare = false
        if (studio == null) cameraEditor = next else saveSoon()
    }

    private fun saveSoon(immediate: Boolean = false) {
        val project = studio ?: return
        val snapshot = edit
        pending?.cancel()
        pending = viewModelScope.launch {
            if (!immediate) delay(280)
            try {
                save(project.id, snapshot)
            } catch (canceled: CancellationException) { throw canceled }
            catch (_: Exception) { tell("Could not save changes. Check space before leaving Studio.") }
        }
    }

    private suspend fun save(id: String, snapshot: Edit) {
        val json = withContext(Dispatchers.Default) { codec.encodeEdit(snapshot) }
        // Returning to Archive must work while a previous public copy is being
        // reconciled. A retry with unchanged settings can reuse its original token.
        if (repo.get(id)?.recipeJson != json) repo.saveEdit(id, json)
    }

    private suspend fun flush() {
        pending?.cancelAndJoin()
        pending = null
        studio?.let { save(it.id, edit) }
    }

    private fun run(operation: Operation, failure: String, task: suspend () -> Unit) {
        if (busy) return
        this.operation = operation
        message = null
        val job = viewModelScope.launch {
            try {
                app.recovery.await()
                task()
            } catch (canceled: CancellationException) { throw canceled }
            catch (error: Exception) { tell(if (error is MediaFailure) error.message else failure) }
            finally { this@InstrumentModel.operation = null }
        }
        if (operation == Operation.EXPORT) rendering = job
    }

    fun navigate(target: Page) {
        if (busy || target == Page.STUDIO) return
        fun leave() {
            compare = false
            studio = null
            editor = cameraEditor
            page = target
        }
        if (studio == null) leave() else run(Operation.SAVE, "Could not save the edit. Check storage and retry.") {
            flush()
            leave()
        }
    }

    private fun show(project: MediaProject) {
        check(project.source != null && project.info != null)
        val updated = codec.decodeEdit(project.recipeJson, catalog)
        studio = project
        editor = Editor(updated)
        compare = false
        page = Page.STUDIO
    }

    fun open(project: MediaProject) = run(Operation.OPEN, "Cannot open this source. Check Archive for a saved copy.") {
        var item = checkNotNull(repo.get(project.id))
        if (item.state == ProjectState.RECOVERABLE) {
            val inspected = MediaInspector.inspect(checkNotNull(item.source), item.imported)
            check(inspected.isVideo == (item.kind == MediaKind.VIDEO))
            item = repo.complete(item.id, inspected.toProjectInfo())
        }
        show(item)
    }

    fun import(uri: Uri) = run(Operation.IMPORT, "Could not copy this item. Choose a readable local file.") {
        val selection = cameraEditor.edit.selection.let {
            if (it.overlay.kind == OverlayKind.CAPTURE_DATE) it.copy(overlay = Overlay()) else it
        }
        val snapshot = catalog.edit(selection).copy(tier = cameraEditor.edit.tier)
        show(importMedia(app, repo, uri, codec.encodeEdit(snapshot)))
    }

    /** Reserve before invoking CameraX. Finish in process scope so an activity teardown
     * cannot strand a verified file between its on-disk write and the Room transaction. */
    fun capture(camera: CameraXSource, audio: Boolean) {
        if (!ready || busy || page != Page.CAMERA || camera.state.value.phase != CapturePhase.READY) return
        val video = camera.state.value.mode == CaptureMode.VIDEO
        val kind = if (video) MediaKind.VIDEO else MediaKind.PHOTO
        val snapshot = edit
        val keep = retain
        compare = false
        operation = Operation.CAPTURE
        message = null
        app.main.launch {
            var reservation: CaptureTarget? = null
            try {
                val target = repo.begin(kind, codec.encodeEdit(snapshot), keep)
                reservation = target
                val finished = CompletableDeferred<CaptureResult>()
                camera.capture(target.file, video && audio) { finished.complete(it) }
                val result = finished.await()
                if (result is CaptureResult.Failure) throw MediaFailure(result.error.message)
                repo.finalizing(target.id)
                val inspected = MediaInspector.inspect(target.file, isImport = false)
                check(inspected.isVideo == video)
                val project = repo.complete(target.id, inspected.toProjectInfo())
                cameraEditor = Editor(snapshot.editSelection(catalog) { copy(seed = Random.nextLong()) })
                show(project)
                (result as CaptureResult.Success).reason?.message?.let(::tell)
            } catch (error: Exception) {
                reservation?.let { runCatching { repo.failCapture(it.id) } }
                tell((error as? MediaFailure)?.message ?: "Capture could not finish. Check the item in Archive.")
            } finally { operation = null }
        }
    }

    fun defer() {
        val project = studio ?: return
        run(Operation.SAVE, "Could not defer. Check local storage.") {
            flush()
            repo.defer(project.id)
            studio = null
            editor = cameraEditor
            compare = false
            page = Page.CAMERA
        }
    }

    fun export() {
        val project = studio ?: return
        stopRequested = false
        compare = false
        run(Operation.EXPORT, "Export failed. Your source is safe. Check storage and try SD.") {
            flush()
            yield()
            val uri = try {
                repo.render(project.id) { frozen, temp, checkpoint ->
                    renderDerivative(app, frozen, codec.decodeEdit(frozen.recipeJson, catalog), temp, checkpoint)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // A provider can fail after committing the public row. Look it up
                // before allowing another export or reporting a false failure.
                val recovered = reconcileExport(project)
                if (!recovered) throw failure
                tell("Saved to the gallery.")
                return@run
            }
            val current = checkNotNull(repo.get(project.id))
            reflectResult(current)
            tell(when {
                uri != null -> "Saved to the gallery."
                current.state == ProjectState.DEFERRED -> "Export paused. Restart it from Archive."
                else -> "Export canceled. Your source is safe."
            })
        }
    }

    private fun reflectResult(current: MediaProject) {
        if (studio?.id != current.id) return
        if (current.source == null) {
            studio = null
            editor = cameraEditor
            page = Page.ARCHIVE
        } else studio = current
    }

    private suspend fun reconcileExport(previous: MediaProject): Boolean {
        repo.recover()
        val current = checkNotNull(repo.get(previous.id))
        reflectResult(current)
        return current.state == ProjectState.READY && current.latestJobId != null &&
            current.latestJobId != previous.latestJobId
    }

    fun stopExport(defer: Boolean) {
        val project = studio ?: return
        if (operation != Operation.EXPORT || stopRequested) return
        stopRequested = true
        val job = rendering
        viewModelScope.launch {
            try {
                if (defer) repo.defer(project.id) else repo.cancel(project.id)
            } catch (_: Exception) {
                // The job may have completed or not acquired its reservation yet.
            }
            job?.cancelAndJoin()
            try {
                val saved = reconcileExport(project)
                tell(when {
                    saved -> "Saved to the gallery."
                    defer -> "Export deferred. Restart it from Archive."
                    else -> "Export canceled. Your source is safe."
                })
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { tell("Could not check the last export. Reopen Archive to verify it.") }
        }
    }

    fun background() {
        if (operation == Operation.EXPORT) stopExport(defer = true)
        else if (!busy && studio != null) saveSoon(immediate = true)
    }

    fun remove(project: MediaProject, target: String?) =
        run(Operation.REMOVE, "Could not remove this item. Reopen Archive to check it.") {
            when (target) {
                null -> repo.deleteProject(project.id)
                "source" -> repo.deleteSource(project.id)
                else -> {
                    check(target in project.derivatives)
                    app.contentResolver.let { resolver ->
                        withContext(Dispatchers.IO) { resolver.delete(Uri.parse(target), null, null) }
                    }
                    repo.forgetDerivative(project.id, target)
                }
            }
        }

    private suspend fun refreshPresets() {
        val (items, stars) = withContext(Dispatchers.IO) { app.presets.list() to app.presets.favorites() }
        saved = items
        favorites = stars
    }

    private fun libraryAction(action: PresetStore.() -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { app.presets.action() }
                refreshPresets()
            } catch (_: Exception) { tell("Could not update presets. Check the file, name and available space.") }
        }
    }

    fun favorite(ref: Ref) {
        val enable = ref !in favorites
        libraryAction { favorite(ref, enable) }
    }
    fun savePreset(name: String) {
        val selected = edit.selection
        libraryAction { saveCustom(name, selected) }
    }
    fun deletePreset(ref: Ref) = libraryAction { delete(ref) }

    fun exportPreset(uri: Uri) {
        val json = codec.encode(edit.selection, edit.recipe)
        libraryAction { checkNotNull(app.contentResolver.openOutputStream(uri, "wt")).use { it.write(json.toByteArray()) } }
    }

    fun importPreset(uri: Uri) = libraryAction {
        val bytes = ByteArrayOutputStream()
        checkNotNull(app.contentResolver.openInputStream(uri)).use {
            copyLimited(it, bytes, PresetCodec.MAX_BYTES.toLong(), { Long.MAX_VALUE })
        }
        import("Imported look", bytes.toString("UTF-8"))
    }
}
