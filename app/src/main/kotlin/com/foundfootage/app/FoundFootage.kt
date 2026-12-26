package com.foundfootage.app

import android.app.Application
import com.foundfootage.presets.CatalogImpl
import com.foundfootage.presets.PresetStore
import com.foundfootage.projects.ProjectRepository
import java.io.File
import kotlinx.coroutines.*

class FoundFootage : Application() {
    internal val catalog = CatalogImpl()
    internal val presets by lazy { PresetStore(File(filesDir, "looks"), catalog) }
    internal val repository by lazy { ProjectRepository.open(this, Gallery(this, catalog)) }
    internal val main = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    // Once per process. A late finalization must still land after activity destruction.
    internal val recovery by lazy { main.async(Dispatchers.IO) { repository.recover() } }
}
