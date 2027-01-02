package com.igor.frosthome

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.igor.frosthome.data.AppRepository
import com.igor.frosthome.data.IconCache
import com.igor.frosthome.data.DrawerTab
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.FolderShape
import com.igor.frosthome.data.FolderStyle
import com.igor.frosthome.data.HomeGrid
import com.igor.frosthome.data.HomeItem
import com.igor.frosthome.data.IconOverride
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LaunchStats
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.Store
import com.igor.frosthome.data.AutoBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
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
    val launchStats = LaunchStats(app)

    private val _state = MutableStateFlow(LauncherState())
    val state: StateFlow<LauncherState> = _state.asStateFlow()

    private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val homePressed = _homePressed.asSharedFlow()
    fun onHomePressed() { _homePressed.tryEmit(Unit) }

    /** Página da tela inicial visível agora (onde entram widgets novos). */
    var currentPage = 0

    private var firstRun = false
    private var loadJob: Job? = null

    init {
        val saved0 = store.load()
        // Modo seguro: depois de travamentos seguidos, volta para o visual mais leve
        val saved = if (SafeMode.triggered) saved0.copy(
            settings = saved0.settings.copy(
                uiStyle = com.igor.frosthome.data.UiStyle.Glass, widget3d = false, glassLight = false,
                liveWallpaper = false, pageIconMotion = false, cascadeIcons = false, drawerWave = false,
            )
        ) else saved0
        firstRun = saved.firstRun
        _state.value = LauncherState(
            drawer = saved.drawer,
            folders = saved.folders,
            home = saved.home,
            pageCount = saved.pageCount,
            dock = saved.dock,
            settings = saved.settings,
            hidden = saved.hidden,
            tabs = saved.tabs,
            overrides = saved.overrides,
            stacks = saved.stacks,
        )
        refresh()
        repo.listen { refresh() }
    }

    override fun onCleared() = repo.stop()

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val used = _state.value.settings
            val usedOv = _state.value.overrides
            // Abertura rápida: mostra na hora os ícones guardados da última vez enquanto desenha os atuais
            if (_state.value.apps.isEmpty()) {
                val cached = IconCache.load(getApplication<Application>(), used.iconKey().toString() + usedOv.hashCode())
                if (cached.isNotEmpty() && _state.value.apps.isEmpty()) _state.update { it.copy(apps = cached) }
            }
            val apps = repo.loadApps(used, usedOv)
            viewModelScope.launch { delay(1500); IconCache.save(getApplication<Application>(), used.iconKey().toString() + usedOv.hashCode(), apps) }
            val wasLoaded = _state.value.loaded
            mutate { reconcile(it.copy(apps = apps, loaded = true)) }
            // Se o pacote/formato mudou enquanto os ícones eram desenhados, desenha de novo com o atual
            if (_state.value.settings.iconKey() != used.iconKey() || _state.value.overrides != usedOv) { refresh(); return@launch }
            // Backup diário mesmo sem mudanças
            if (!wasLoaded && System.currentTimeMillis() - AutoBackup.lastTime(getApplication<Application>()) > 24 * 3600_000L) scheduleBackup(5_000)
            if (firstRun) {
                firstRun = false
                seed()
            }
        }
    }

    // ================= núcleo =================

    private fun mutate(persist: Boolean = true, block: (LauncherState) -> LauncherState) {
        _state.update(block)
        if (persist && _state.value.loaded) {
            scheduleSave()
            scheduleBackup()
        }
    }

    /**
     * Gravar tudo a cada mudança (ex.: cada passo de um slider) travava a tela: o JSON era montado na
     * linha principal. Agora junta as mudanças e grava fora dela, um instante depois.
     */
    private var saveJob: Job? = null
    @Volatile private var savePending = false
    private fun scheduleSave() {
        savePending = true
        saveJob?.cancel()
        saveJob = viewModelScope.launch(Dispatchers.Default) {
            delay(250)
            if (savePending) { savePending = false; store.save(_state.value) }
        }
    }

    /** Grava agora o que estiver pendente (ao sair da launcher). */
    fun flush() {
        if (!savePending) return
        savePending = false
        saveJob?.cancel()
        runCatching { store.save(_state.value) }
    }

    fun commit() = mutate { it }

    // ================= desfazer =================

    /** Como a tela estava antes da última remoção (para o "Desfazer"). */
    private var undoState: LauncherState? = null
    /** Widgets de outros apps que só são apagados de verdade quando o "Desfazer" some. */
    private val pendingHostDeletes = mutableListOf<Int>()
    var undoLabel by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    var undoToken by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    /** Guarda a tela antes de remover algo. Devolve os widgets pendentes da remoção anterior (já podem ser apagados). */
    fun checkpoint(label: String): List<Int> {
        val old = pendingHostDeletes.toList()
        pendingHostDeletes.clear()
        undoState = _state.value
        undoLabel = label
        undoToken++
        return old
    }

    /** O widget de outro app só é apagado quando não dá mais para desfazer. */
    fun deleteHostLater(id: Int) { if (id >= 0) pendingHostDeletes += id }

    fun undo() {
        val prev = undoState ?: return
        mutate { s ->
            reconcile(
                s.copy(
                    home = prev.home, dock = prev.dock, folders = prev.folders, stacks = prev.stacks,
                    pageCount = prev.pageCount, drawer = prev.drawer, pairs = prev.pairs,
                    settings = s.settings.copy(todayWidgets = prev.settings.todayWidgets),
                )
            )
        }
        pendingHostDeletes.clear()
        undoState = null
        undoLabel = null
    }

    /** O tempo de desfazer acabou: devolve os widgets que podem ser apagados de vez. */
    fun undoExpired(): List<Int> {
        val out = pendingHostDeletes.toList()
        pendingHostDeletes.clear()
        undoState = null
        undoLabel = null
        return out
    }

    /** Mantém tudo consistente depois de qualquer mudança. */
    private fun reconcile(s: LauncherState): LauncherState {
        if (s.apps.isEmpty()) return s
        val cols = s.settings.homeColumns
        val rows = s.settings.homeRows
        val visible = { key: String -> key in s.apps && key !in s.hidden }
        val stacksIn = s.stacks.filterValues { it.isNotEmpty() }

        val folders = s.folders.mapValues { (_, f) -> f.copy(apps = f.apps.filter(visible).distinct()) }
            .filterValues { it.apps.isNotEmpty() }
        val inFolder = folders.values.flatMap { it.apps }.toSet()

        fun validTop(id: String) = when {
            Ids.isFolder(id) -> Ids.raw(id) in folders
            Ids.isApp(id) -> Ids.raw(id).let { visible(it) && it !in inFolder }
            else -> false
        }
        val kept = s.drawer.filter(::validTop).distinct()
        val present = kept.toSet()
        val newFolders = folders.keys.map(Ids::folder).filter { it !in present }
        val newApps = s.apps.values.sortedBy { it.label.lowercase() }
            .map { Ids.app(it.key) }
            .filter { it !in present && Ids.raw(it) !in inFolder && Ids.raw(it) !in s.hidden }

        fun validPlaced(id: String) = when {
            Ids.isFolder(id) -> Ids.raw(id) in folders
            Ids.isApp(id) -> visible(Ids.raw(id))
            Ids.isStack(id) -> Ids.raw(id) in stacksIn
            Ids.isPair(id) -> s.pairs[Ids.raw(id)]?.let { (a, b) -> visible(a) && visible(b) } == true
            Ids.isShortcut(id) -> visible(Ids.shortcutApp(id))
            else -> true // widgets e widgets da FrostHome
        }

        // Garante que cada item cabe na grade (se a grade diminuir, reposiciona)
        var pages = s.pageCount
        val fixed = mutableListOf<HomeItem>()
        for (it in s.home.filter { validPlaced(it.id) }.distinctBy { it.id }.sortedBy { it.page }) {
            val w = it.w.coerceIn(1, cols)
            val h = it.h.coerceIn(1, rows)
            val page = it.page.coerceAtLeast(0)
            val placed = when {
                HomeGrid.fits(fixed, page, it.x, it.y, w, h, cols, rows) -> it.copy(page = page, w = w, h = h)
                else -> HomeGrid.nearestFree(fixed, page, it.x, it.y, w, h, cols, rows)?.let { p -> it.copy(page = page, x = p.first, y = p.second, w = w, h = h) }
                    ?: (0 until pages).firstNotNullOfOrNull { pg ->
                        HomeGrid.findFree(fixed, pg, w, h, cols, rows)?.let { p -> it.copy(page = pg, x = p.first, y = p.second, w = w, h = h) }
                    }
                    ?: it.copy(page = pages++, x = 0, y = 0, w = w, h = h)
            }
            fixed += placed
        }
        pages = maxOf(pages, (fixed.maxOfOrNull { it.page } ?: 0) + 1)

        return s.copy(
            folders = folders,
            drawer = kept + newFolders + newApps,
            home = fixed,
            pageCount = pages,
            dock = s.dock.filter { validPlaced(it) && Ids.isIcon(it) }.distinct()
                .take(s.settings.dockMaxIcons.coerceAtMost(MAX_DOCK)),
            tabs = s.tabs.map { t -> t.copy(apps = t.apps.filter { it in s.apps }) },
            stacks = stacksIn.filterKeys { k -> fixed.any { it.id == Ids.stack(k) } },
            pairs = s.pairs.filterKeys { k -> fixed.any { it.id == Ids.pair(k) } || Ids.pair(k) in s.dock },
        )
    }

    private fun seed() {
        val wanted = listOf("dialer", "phone", "contacts", "messag", "mms", "chrome", "browser", "camera")
        val picks = mutableListOf<String>()
        val apps = _state.value.apps.values
        for (w in wanted) {
            val hit = apps.firstOrNull { w in it.packageName.lowercase() && Ids.app(it.key) !in picks }
            if (hit != null && picks.size < 4) picks += Ids.app(hit.key)
        }
        mutate { s ->
            val cols = s.settings.homeColumns
            val home = if (s.home.none { it.id == Ids.SEARCH }) {
                val pos = HomeGrid.findFree(s.home, 0, cols, 1, cols, s.settings.homeRows)
                if (pos != null) s.home + HomeItem(Ids.SEARCH, 0, pos.first, pos.second, cols, 1) else s.home
            } else s.home
            s.copy(dock = picks, home = home)
        }
    }

    // ================= gaveta =================

    fun moveDrawer(from: Int, to: Int) = mutate(persist = false) { it.copy(drawer = it.drawer.move(from, to)) }
    fun sortDrawerAlphabetically() = mutate { s -> s.copy(drawer = s.drawer.sortedBy { label(s, it).lowercase() }) }

    fun mergeInDrawer(draggedId: String, targetId: String): String? {
        if (!Ids.isApp(draggedId) || draggedId == targetId) return null
        val dragged = Ids.raw(draggedId)
        return when {
            Ids.isFolder(targetId) -> Ids.raw(targetId).also { addToFolder(it, listOf(dragged)) }
            Ids.isApp(targetId) -> createFolder(listOf(Ids.raw(targetId), dragged), "Pasta", anchor = Ids.raw(targetId))
            else -> null
        }
    }

    // ================= tela inicial =================

    private fun grid() = _state.value.settings.let { it.homeColumns to it.homeRows }

    /** Coloca na primeira vaga (página atual primeiro). Cria página nova se precisar. */
    fun addToHome(id: String, w: Int = 1, h: Int = 1) = mutate { s ->
        if (s.home.any { it.id == id }) return@mutate s
        val (cols, rows) = s.settings.homeColumns to s.settings.homeRows
        val ww = w.coerceIn(1, cols)
        val hh = h.coerceIn(1, rows)
        val order = listOf(currentPage.coerceIn(0, s.pageCount - 1)) + (0 until s.pageCount).filter { it != currentPage }
        for (pg in order) {
            val pos = HomeGrid.findFree(s.home, pg, ww, hh, cols, rows, preferBottom = ww == 1 && hh == 1)
            if (pos != null) return@mutate s.copy(home = s.home + HomeItem(id, pg, pos.first, pos.second, ww, hh))
        }
        s.copy(home = s.home + HomeItem(id, s.pageCount, 0, 0, ww, hh), pageCount = s.pageCount + 1)
    }

    /** Solta um item numa célula específica (arrastar). Se a vaga estiver ocupada, usa a livre mais próxima. */
    fun placeOnHome(id: String, page: Int, x: Int, y: Int, w: Int = 1, h: Int = 1) = mutate { s ->
        val (cols, rows) = s.settings.homeColumns to s.settings.homeRows
        val existing = s.home.firstOrNull { it.id == id }
        val ww = (existing?.w ?: w).coerceIn(1, cols)
        val hh = (existing?.h ?: h).coerceIn(1, rows)
        val pages = maxOf(s.pageCount, page + 1)
        val pos = if (HomeGrid.fits(s.home, page, x, y, ww, hh, cols, rows, exclude = id)) x to y
        else HomeGrid.nearestFree(s.home, page, x, y, ww, hh, cols, rows, exclude = id) ?: return@mutate s
        val item = HomeItem(id, page, pos.first, pos.second, ww, hh)
        s.copy(home = s.home.filterNot { it.id == id } + item, dock = s.dock - id, pageCount = pages)
    }

    fun resizeHome(id: String, w: Int, h: Int, persist: Boolean = true): Boolean {
        val s = _state.value
        val (cols, rows) = grid()
        val it = s.home.firstOrNull { x -> x.id == id } ?: return false
        if (!HomeGrid.fits(s.home, it.page, it.x, it.y, w, h, cols, rows, exclude = id)) return false
        mutate(persist) { st -> st.copy(home = st.home.map { if (it.id == id) it.copy(w = w, h = h) else it }) }
        return true
    }

    /** Move e redimensiona ao mesmo tempo (alças de cima/esquerda do redimensionar). */
    fun setHomeBounds(id: String, x: Int, y: Int, w: Int, h: Int, persist: Boolean = true): Boolean {
        val s = _state.value
        val (cols, rows) = grid()
        val it = s.home.firstOrNull { i -> i.id == id } ?: return false
        if (x < 0 || y < 0 || w < 1 || h < 1) return false
        if (!HomeGrid.fits(s.home, it.page, x, y, w, h, cols, rows, exclude = id)) return false
        mutate(persist) { st -> st.copy(home = st.home.map { i -> if (i.id == id) i.copy(x = x, y = y, w = w, h = h) else i }) }
        return true
    }

    fun removeFromHome(id: String) = mutate { s -> s.copy(home = s.home.filterNot { it.id == id }) }

    /** App da tela inicial solto em cima de outro: vira pasta (ou entra na pasta). */
    fun homeMerge(draggedId: String, targetId: String): String? {
        if (!Ids.isApp(draggedId) || draggedId == targetId) return null
        val s = _state.value
        val target = s.home.firstOrNull { it.id == targetId } ?: return null
        val dragged = Ids.raw(draggedId)
        return when {
            Ids.isFolder(targetId) -> {
                val fid = Ids.raw(targetId)
                addToFolder(fid, listOf(dragged))
                mutate { st -> st.copy(home = st.home.filterNot { it.id == draggedId }, dock = st.dock - draggedId) }
                fid
            }
            Ids.isApp(targetId) -> {
                val fid = createFolder(listOf(Ids.raw(targetId), dragged), "Pasta", anchor = Ids.raw(targetId))
                mutate { st ->
                    st.copy(
                        home = st.home.filterNot { it.id == draggedId || it.id == targetId } +
                            HomeItem(Ids.folder(fid), target.page, target.x, target.y),
                        dock = st.dock - draggedId,
                    )
                }
                fid
            }
            else -> null
        }
    }

    fun addPage() = mutate { s -> s.copy(pageCount = s.pageCount + 1) }

    fun removePage(page: Int) = mutate { s ->
        if (s.pageCount <= 1) return@mutate s
        s.copy(
            home = s.home.filter { it.page != page }.map { if (it.page > page) it.copy(page = it.page - 1) else it },
            pageCount = s.pageCount - 1,
        )
    }

    private val _jumpToPage = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    /** Página (da tela inicial) para onde a interface deve ir — ex.: onde um widget novo foi colocado. */
    val jumpToPage = _jumpToPage.asSharedFlow()

    /** Se não for nulo, o próximo widget adicionado entra nesta pilha/widget (id da tela inicial). */
    var stackTarget: String? = null

    /** Se true, o próximo widget adicionado vai para a página Hoje. */
    var todayTarget = false

    fun addTodayWidget(id: String) = updateSettings { it.copy(todayWidgets = it.todayWidgets + id) }
    fun removeTodayWidget(id: String) = updateSettings { it.copy(todayWidgets = it.todayWidgets - id) }
    fun setTodaySize(id: String, size: Int) = updateSettings { it.copy(todaySizes = it.todaySizes + (id to size.coerceIn(1, 4))) }
    fun moveTodayWidget(id: String, delta: Int) = updateSettings { s ->
        val l = s.todayWidgets.toMutableList()
        val i = l.indexOf(id)
        val j = (i + delta).coerceIn(0, l.size - 1)
        if (i < 0 || i == j) s else { l.removeAt(i); l.add(j, id); s.copy(todayWidgets = l) }
    }

    fun addWidget(widgetId: Int, w: Int, h: Int) {
        if (todayTarget) {
            todayTarget = false; stackTarget = null
            addTodayWidget(Ids.widget(widgetId))
            return
        }
        val target = stackTarget
        stackTarget = null
        if (target != null && addToStack(target, widgetId)) return
        addToHome(Ids.widget(widgetId), w, h)
        _state.value.home.firstOrNull { it.id == Ids.widget(widgetId) }?.let { _jumpToPage.tryEmit(it.page) }
    }
    fun removeWidget(widgetId: Int) = removeFromHome(Ids.widget(widgetId))

    // ================= pilhas de widgets =================

    /** Junta um widget novo a um widget (vira pilha) ou a uma pilha existente. */
    fun addToStack(targetId: String, widgetId: Int): Boolean {
        val s = _state.value
        val item = s.home.firstOrNull { it.id == targetId } ?: return false
        when {
            Ids.isStack(targetId) -> {
                val sid = Ids.raw(targetId)
                mutate { st -> st.copy(stacks = st.stacks + (sid to (st.stacks[sid].orEmpty() + widgetId))) }
            }
            Ids.isWidget(targetId) || Ids.glassCode(targetId) != null -> {
                val sid = "k" + UUID.randomUUID().toString().take(7)
                val first = Ids.glassCode(targetId) ?: Ids.widgetId(targetId)
                mutate { st ->
                    st.copy(
                        stacks = st.stacks + (sid to listOf(first, widgetId)),
                        home = st.home.map { if (it.id == targetId) item.copy(id = Ids.stack(sid)) else it },
                    )
                }
            }
            else -> return false
        }
        return true
    }

    /**
     * Junta um widget que já está na tela [otherId] dentro de [targetId] (widget ou pilha).
     * O widget de origem sai da tela, mas o aparelho mantém o host: ele passa a viver na pilha.
     */
    fun stackWith(targetId: String, otherId: String): Boolean {
        if (targetId == otherId || Ids.isStack(otherId)) return false
        val other = _state.value.home.firstOrNull { it.id == otherId } ?: return false
        val wid = Ids.glassCode(otherId) ?: if (Ids.isWidget(otherId)) Ids.widgetId(otherId) else return false
        if (!addToStack(targetId, wid)) return false
        mutate { st -> st.copy(home = st.home.filterNot { it.id == other.id }) }
        return true
    }

    /** Tira um widget da pilha. Com um só sobrando, a pilha volta a ser um widget normal. */
    fun removeFromStack(stackId: String, widgetId: Int) = mutate { s ->
        val list = s.stacks[stackId].orEmpty() - widgetId
        val sid = Ids.stack(stackId)
        when (list.size) {
            0 -> s.copy(stacks = s.stacks - stackId, home = s.home.filterNot { it.id == sid })
            1 -> s.copy(
                stacks = s.stacks - stackId,
                home = s.home.map { if (it.id == sid) it.copy(id = Ids.stackMemberItem(list[0])) else it },
            )
            else -> s.copy(stacks = s.stacks + (stackId to list))
        }
    }

    /** Reordena os widgets dentro de uma pilha. */
    fun reorderStack(stackId: String, fromIndex: Int, toIndex: Int) = mutate { s ->
        val list = s.stacks[stackId]?.toMutableList() ?: return@mutate s
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return@mutate s
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        s.copy(stacks = s.stacks + (stackId to list))
    }

    /** Remove a pilha inteira; devolve os widgets para a launcher apagar do sistema. */
    fun deleteStack(stackId: String): List<Int> {
        val ids = _state.value.stacks[stackId].orEmpty()
        mutate { s -> s.copy(stacks = s.stacks - stackId, home = s.home.filterNot { it.id == Ids.stack(stackId) }) }
        return ids
    }

    // ================= apps em pares =================

    /** Cria um par (abre os dois em tela dividida) e coloca na tela inicial. */
    fun createPair(top: String, bottom: String) {
        val id = "q" + UUID.randomUUID().toString().take(7)
        _state.update { it.copy(pairs = it.pairs + (id to (top to bottom))) }
        addToHome(Ids.pair(id))
        _state.value.home.firstOrNull { it.id == Ids.pair(id) }?.let { _jumpToPage.tryEmit(it.page) }
    }

    fun swapPair(id: String) = mutate { s ->
        val p = s.pairs[id] ?: return@mutate s
        s.copy(pairs = s.pairs + (id to (p.second to p.first)))
    }

    // ================= gestos por ícone =================

    fun setIconGesture(appKey: String, action: String?) = updateSettings { st ->
        st.copy(iconGestures = if (action == null) st.iconGestures - appKey else st.iconGestures + (appKey to action))
    }

    // ================= privacidade =================

    fun setAppPrivate(appKey: String, isPrivate: Boolean) = updateSettings { st ->
        st.copy(privateApps = if (isPrivate) st.privateApps + appKey else st.privateApps - appKey)
    }

    fun setFolderLocked(folderId: String, locked: Boolean) = updateFolder(folderId) { it.copy(locked = locked) }
    fun setFolderStyle(folderId: String, style: FolderStyle) = updateFolder(folderId) { it.copy(style = style) }

    // ================= dock =================

    fun moveDock(from: Int, to: Int) = mutate(persist = false) { it.copy(dock = it.dock.move(from, to)) }
    fun addToDock(id: String) = mutate { s ->
        if (id in s.dock || s.dock.size >= s.settings.dockMaxIcons) s
        else s.copy(dock = s.dock + id, home = s.home.filterNot { it.id == id })
    }
    fun removeFromDock(id: String) = mutate { s -> s.copy(dock = s.dock - id) }
    fun dockToHome(id: String) {
        removeFromDock(id)
        addToHome(id)
    }

    // ================= pastas =================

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

    fun addToFolder(folderId: String, appKeys: List<String>) = mutate { s ->
        if (folderId !in s.folders) return@mutate s
        val keys = appKeys.toSet()
        val cleaned = s.folders.mapValues { (fid, f) ->
            if (fid == folderId) f.copy(apps = (f.apps + appKeys).distinct()) else f.copy(apps = f.apps - keys)
        }
        reconcile(s.copy(folders = cleaned))
    }

    fun moveInFolder(folderId: String, from: Int, to: Int) = mutate(persist = false) { s ->
        val f = s.folders[folderId] ?: return@mutate s
        s.copy(folders = s.folders + (folderId to f.copy(apps = f.apps.move(from, to))))
    }

    fun removeFromFolder(folderId: String, appKey: String) = mutate { s ->
        val f = s.folders[folderId] ?: return@mutate s
        val folders = s.folders + (folderId to f.copy(apps = f.apps - appKey))
        val drawer = s.drawer.toMutableList()
        val at = drawer.indexOf(Ids.folder(folderId))
        drawer.add(if (at >= 0) at + 1 else drawer.size, Ids.app(appKey))
        reconcile(s.copy(folders = folders, drawer = drawer))
    }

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

    // ================= ocultos / abas / ícones =================

    fun hideApps(keys: Collection<String>) = mutate { s ->
        val ids = keys.map(Ids::app).toSet()
        reconcile(s.copy(hidden = s.hidden + keys, home = s.home.filterNot { it.id in ids }, dock = s.dock - ids))
    }

    fun unhideApps(keys: Collection<String>) = mutate { s -> reconcile(s.copy(hidden = s.hidden - keys.toSet())) }

    fun saveTab(id: String?, name: String, apps: List<String>) = mutate { s ->
        val tab = DrawerTab(id ?: UUID.randomUUID().toString().take(8), name.ifBlank { "Aba" }, apps)
        s.copy(tabs = if (id != null && s.tabs.any { it.id == id }) s.tabs.map { if (it.id == id) tab else it } else s.tabs + tab)
    }

    fun deleteTab(id: String) = mutate { s -> s.copy(tabs = s.tabs.filterNot { it.id == id }) }

    fun setOverride(appKey: String, o: IconOverride?) {
        mutate { s ->
            s.copy(overrides = if (o == null || o.isEmpty) s.overrides - appKey else s.overrides + (appKey to o))
        }
        refresh()
    }

    // ================= ajustes / backup =================

    fun updateSettings(change: (Settings) -> Settings) {
        val before = _state.value.settings
        mutate { s ->
            val next = change(s.settings)
            // Trocou ou tirou o pacote: os ícones escolhidos um a um daquele pacote também saem
            // (senão eles "grudavam" mesmo voltando para os ícones do sistema). O nome editado fica.
            val ov = if (next.iconPack != before.iconPack && before.iconPack.isNotEmpty()) {
                s.overrides.mapValues { (_, o) -> if (o.packName == before.iconPack) o.copy(packName = null, drawable = null) else o }
                    .filterValues { !it.isEmpty }
            } else s.overrides
            reconcile(s.copy(settings = next, overrides = ov))
        }
        if (before.iconKey() != _state.value.settings.iconKey()) refresh()
    }

    fun export(full: Boolean): String = store.export(_state.value, full)

    /** O modo escuro do sistema mudou: ícones de vidro que seguem o sistema são redesenhados. */
    private var lastDark: Boolean? = null
    fun onSystemDark(dark: Boolean) {
        val before = lastDark
        lastDark = dark
        val st = _state.value.settings
        if (before != null && before != dark && st.glassIcons != com.igor.frosthome.data.GlassIcons.Off &&
            st.glassIconTone == com.igor.frosthome.data.IconTone.Auto
        ) refresh()
    }

    // ---------- backup automático ----------
    private var backupJob: Job? = null

    /** Grava o backup alguns segundos depois da última mudança (várias mudanças seguidas = 1 gravação). */
    private fun scheduleBackup(delayMs: Long = 20_000) {
        val st = _state.value.settings
        val local = st.autoBackup && st.backupUri.isNotEmpty()
        val drive = st.googleDrive && st.googleEmail.isNotEmpty()
        if (!local && !drive) return
        backupJob?.cancel()
        backupJob = viewModelScope.launch {
            delay(delayMs)
            if (local) backupNow()
            if (drive) backupToDrive()
        }
    }

    /** Cópia de segurança semanal (na pasta escolhida e/ou no Google Drive). */
    fun weeklyBackupIfDue() {
        val app = getApplication<Application>()
        val prefs = app.getSharedPreferences("weekly_backup", android.content.Context.MODE_PRIVATE)
        if (System.currentTimeMillis() - prefs.getLong("time", 0L) < 7 * 24 * 3600_000L) return
        val st = _state.value.settings
        if (!_state.value.loaded) return
        val local = st.backupUri.isNotEmpty()
        val drive = st.googleEmail.isNotEmpty()
        if (!local && !drive) return
        viewModelScope.launch {
            val ok = (local && backupNow()) or (drive && backupToDrive())
            if (ok) prefs.edit().putLong("time", System.currentTimeMillis()).apply()
        }
    }

    suspend fun backupNow(): Boolean {
        val st = _state.value
        val uri = st.settings.backupUri
        if (uri.isEmpty() || !st.loaded) return false
        val json = export(full = true)
        return withContext(Dispatchers.IO) { AutoBackup.write(getApplication<Application>(), uri, json) }
    }

    /** Envia o backup para o Google Drive (sem mostrar tela; precisa já ter permitido). */
    suspend fun backupToDrive(): Boolean {
        val st = _state.value
        if (!st.loaded) return false
        val app = getApplication<Application>()
        val token = com.igor.frosthome.system.GoogleAccount.silentToken(app, listOf(com.igor.frosthome.system.GoogleAccount.DRIVE))
        if (token == null) {
            com.igor.frosthome.system.GoogleAccount.lastDriveError = "Sem acesso ao Drive: toque em Entrar com Google e permita o Drive"
            return false
        }
        return com.igor.frosthome.system.GoogleAccount.uploadBackup(app, token, export(full = true))
    }

    /** Restaura o backup do Google Drive. */
    suspend fun restoreFromDrive(): Boolean {
        val app = getApplication<Application>()
        val token = com.igor.frosthome.system.GoogleAccount.silentToken(app, listOf(com.igor.frosthome.system.GoogleAccount.DRIVE))
        if (token == null) {
            com.igor.frosthome.system.GoogleAccount.lastDriveError = "Sem acesso ao Drive: toque em Entrar com Google e permita o Drive"
            return false
        }
        val json = com.igor.frosthome.system.GoogleAccount.downloadBackup(token) ?: return false
        val ok = runCatching { import(json) }.getOrDefault(false)
        if (!ok) com.igor.frosthome.system.GoogleAccount.lastDriveError = "O arquivo de backup do Drive não pôde ser lido"
        return ok
    }

    /** Restaura o último backup automático da pasta escolhida. */
    suspend fun restoreAutoBackup(): Boolean {
        val uri = _state.value.settings.backupUri
        if (uri.isEmpty()) return false
        val json = withContext(Dispatchers.IO) { AutoBackup.readLatest(getApplication<Application>(), uri) } ?: return false
        return import(json)
    }

    fun import(json: String): Boolean {
        val next = store.import(json, _state.value) ?: return false
        mutate { reconcile(next) }
        refresh()
        return true
    }

    fun recordLaunch(appKey: String) = launchStats.record(appKey)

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
