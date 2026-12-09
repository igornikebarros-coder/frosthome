package com.igor.frosthome

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.igor.frosthome.data.AppRepository
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.FolderShape
import com.igor.frosthome.data.FolderStyle
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.Store
import com.igor.frosthome.data.WidgetEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

const val MAX_DOCK = 7

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppRepository(app)
    private val store = Store(app)

    private val _state = MutableStateFlow(LauncherState())
    val state: StateFlow<LauncherState> = _state.asStateFlow()

    /** Disparado quando o botão Home é pressionado com a launcher já aberta. */
    private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val homePressed = _homePressed.asSharedFlow()
    fun onHomePressed() { _homePressed.tryEmit(Unit) }

    private var firstRun = false

    init {
        val saved = store.load()
        firstRun = saved.firstRun
        _state.value = LauncherState(
            drawer = saved.drawer,
            folders = saved.folders,
            home = saved.home,
            dock = saved.dock,
            widgets = saved.widgets,
            settings = saved.settings,
        )
        refresh()
        repo.listen { refresh() }
    }

    override fun onCleared() {
        repo.stop()
    }

    private var loadJob: Job? = null

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val apps = repo.loadApps(_state.value.settings)
            mutate { reconcile(it.copy(apps = apps, loaded = true)) }
            if (firstRun) {
                firstRun = false
                seedDock()
            }
        }
    }

    // ---------- núcleo ----------

    private fun mutate(persist: Boolean = true, block: (LauncherState) -> LauncherState) {
        _state.update(block)
        if (persist && _state.value.loaded) store.save(_state.value)
    }

    /** Mantém tudo consistente: remove apps desinstalados, tira da gaveta apps que estão em pastas, adiciona apps novos. */
    private fun reconcile(s: LauncherState): LauncherState {
        if (s.apps.isEmpty()) return s
        val folders = s.folders.mapValues { (_, f) -> f.copy(apps = f.apps.filter { it in s.apps }.distinct()) }
            .filterValues { it.apps.isNotEmpty() }
        val inFolder = folders.values.flatMap { it.apps }.toSet()

        fun validTop(id: String) = when {
            Ids.isFolder(id) -> Ids.raw(id) in folders
            else -> Ids.raw(id).let { it in s.apps && it !in inFolder }
        }

        val kept = s.drawer.filter(::validTop).distinct()
        val present = kept.toSet()
        val newFolders = folders.keys.map(Ids::folder).filter { it !in present }
        val newApps = s.apps.values.sortedBy { it.label.lowercase() }
            .map { Ids.app(it.key) }
            .filter { it !in present && Ids.raw(it) !in inFolder }

        fun validPlaced(id: String) = when {
            Ids.isFolder(id) -> Ids.raw(id) in folders
            else -> Ids.raw(id) in s.apps
        }
        return s.copy(
            folders = folders,
            drawer = kept + newFolders + newApps,
            home = s.home.filter(::validPlaced).distinct(),
            dock = s.dock.filter(::validPlaced).distinct().take(s.settings.dockMaxIcons.coerceAtMost(MAX_DOCK)),
        )
    }

    private fun seedDock() {
        val wanted = listOf("dialer", "phone", "contacts", "messag", "mms", "chrome", "browser", "camera")
        val picks = mutableListOf<String>()
        val apps = _state.value.apps.values
        for (w in wanted) {
            val hit = apps.firstOrNull { w in it.packageName.lowercase() && Ids.app(it.key) !in picks }
            if (hit != null && picks.size < 4) picks += Ids.app(hit.key)
        }
        mutate { it.copy(dock = picks) }
    }

    // ---------- reordenar ----------

    fun moveDrawer(from: Int, to: Int) = mutate(persist = false) { it.copy(drawer = it.drawer.move(from, to)) }
    fun moveHome(from: Int, to: Int) = mutate(persist = false) { it.copy(home = it.home.move(from, to)) }
    fun moveDock(from: Int, to: Int) = mutate(persist = false) { it.copy(dock = it.dock.move(from, to)) }
    fun moveInFolder(folderId: String, from: Int, to: Int) = mutate(persist = false) { s ->
        val f = s.folders[folderId] ?: return@mutate s
        s.copy(folders = s.folders + (folderId to f.copy(apps = f.apps.move(from, to))))
    }
    fun commit() = mutate { it }

    fun sortDrawerAlphabetically() = mutate { s ->
        s.copy(drawer = s.drawer.sortedBy { label(s, it).lowercase() })
    }

    // ---------- tela inicial / dock ----------

    fun addToHome(id: String) = mutate { s -> if (id in s.home) s else s.copy(home = s.home + id) }
    fun removeFromHome(id: String) = mutate { s -> s.copy(home = s.home - id) }
    fun addToDock(id: String) = mutate { s ->
        if (id in s.dock || s.dock.size >= s.settings.dockMaxIcons) s else s.copy(dock = s.dock + id, home = s.home - id)
    }
    fun removeFromDock(id: String) = mutate { s -> s.copy(dock = s.dock - id) }
    fun dockToHome(id: String) = mutate { s -> s.copy(dock = s.dock - id, home = if (id in s.home) s.home else s.home + id) }

    // ---------- pastas ----------

    /** Cria uma pasta com os apps escolhidos. Ela ocupa o lugar do primeiro app na gaveta, e os apps saem da lista. */
    fun createFolder(
        appKeys: List<String>,
        name: String,
        shape: FolderShape? = null,
        style: FolderStyle? = null,
        anchor: String? = null,
    ): String {
        val id = UUID.randomUUID().toString().take(8)
        mutate { s ->
            val keys = appKeys.distinct()
            // Se o app já estava em outra pasta, sai dela
            val cleaned = s.folders.mapValues { (_, f) -> f.copy(apps = f.apps - keys.toSet()) }
            val folder = Folder(
                id = id,
                name = name.ifBlank { "Pasta" },
                shape = shape ?: s.settings.defaultFolderShape,
                style = style ?: s.settings.defaultFolderStyle,
                apps = keys,
            )
            val firstIndex = anchor?.let { s.drawer.indexOf(Ids.app(it)) }?.takeIf { it >= 0 }
                ?: s.drawer.indexOfFirst { Ids.isApp(it) && Ids.raw(it) in keys }
            val drawer = s.drawer.toMutableList()
            drawer.add(if (firstIndex >= 0) firstIndex else drawer.size, Ids.folder(id))
            reconcile(s.copy(folders = cleaned + (id to folder), drawer = drawer))
        }
        return id
    }

    /** App arrastado e solto em cima de outro item da gaveta → cria/usa pasta. Retorna o id da pasta. */
    fun mergeInDrawer(draggedId: String, targetId: String): String? {
        if (!Ids.isApp(draggedId) || draggedId == targetId) return null
        val dragged = Ids.raw(draggedId)
        return when {
            Ids.isFolder(targetId) -> Ids.raw(targetId).also { addToFolder(it, listOf(dragged)) }
            Ids.isApp(targetId) -> createFolder(listOf(Ids.raw(targetId), dragged), "Pasta", anchor = Ids.raw(targetId))
            else -> null
        }
    }

    fun addToFolder(folderId: String, appKeys: List<String>) = mutate { s ->
        val target = s.folders[folderId] ?: return@mutate s
        val keys = appKeys.toSet()
        val cleaned = s.folders.mapValues { (fid, f) ->
            if (fid == folderId) f.copy(apps = (f.apps + appKeys).distinct()) else f.copy(apps = f.apps - keys)
        }
        target.let { reconcile(s.copy(folders = cleaned)) }
    }

    /** Tira o app da pasta e devolve à gaveta logo depois da pasta. */
    fun removeFromFolder(folderId: String, appKey: String) = mutate { s ->
        val f = s.folders[folderId] ?: return@mutate s
        val folders = s.folders + (folderId to f.copy(apps = f.apps - appKey))
        val drawer = s.drawer.toMutableList()
        val at = drawer.indexOf(Ids.folder(folderId))
        drawer.add(if (at >= 0) at + 1 else drawer.size, Ids.app(appKey))
        reconcile(s.copy(folders = folders, drawer = drawer))
    }

    /** Desfaz a pasta: os apps voltam para a gaveta no lugar dela. */
    fun dissolveFolder(folderId: String) = mutate { s ->
        val f = s.folders[folderId] ?: return@mutate s
        val drawer = s.drawer.toMutableList()
        val at = drawer.indexOf(Ids.folder(folderId)).let { if (it < 0) drawer.size else it }
        drawer.removeAll { it == Ids.folder(folderId) }
        drawer.addAll(at.coerceAtMost(drawer.size), f.apps.map(Ids::app))
        reconcile(s.copy(folders = s.folders - folderId, drawer = drawer))
    }

    fun updateFolder(folderId: String, change: (Folder) -> Folder) = mutate { s ->
        val f = s.folders[folderId] ?: return@mutate s
        s.copy(folders = s.folders + (folderId to change(f)))
    }

    // ---------- widgets / ajustes ----------

    fun addWidget(id: Int) = mutate { s ->
        if (s.widgets.any { it.id == id }) s else s.copy(widgets = s.widgets + WidgetEntry(id))
    }
    fun removeWidget(id: Int) = mutate { s -> s.copy(widgets = s.widgets.filterNot { it.id == id }) }
    fun resizeWidget(id: Int, heightDp: Int, widthPct: Int, persist: Boolean) = mutate(persist) { s ->
        s.copy(widgets = s.widgets.map {
            if (it.id == id) it.copy(heightDp = heightDp, widthPct = widthPct.coerceIn(25, 100)) else it
        })
    }
    fun moveWidget(id: Int, delta: Int) = mutate { s ->
        val i = s.widgets.indexOfFirst { it.id == id }
        if (i < 0) s else s.copy(widgets = s.widgets.move(i, (i + delta).coerceIn(0, s.widgets.lastIndex)))
    }

    fun updateSettings(change: (Settings) -> Settings) {
        val before = _state.value.settings
        mutate { s -> reconcile(s.copy(settings = change(s.settings))) }
        if (before.iconKey() != _state.value.settings.iconKey()) refresh()
    }

    // ---------- util ----------

    fun label(s: LauncherState, id: String): String = when {
        Ids.isFolder(id) -> s.folders[Ids.raw(id)]?.name ?: ""
        else -> s.apps[Ids.raw(id)]?.label ?: ""
    }
}

fun <T> List<T>.move(from: Int, to: Int): List<T> {
    if (from == to || from !in indices || to !in indices) return this
    val m = toMutableList()
    val item = m.removeAt(from)
    m.add(to, item)
    return m
}
