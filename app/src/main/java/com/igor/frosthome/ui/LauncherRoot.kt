package com.igor.frosthome.ui

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.graphics.Rect
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.DockStyle
import com.igor.frosthome.data.DrawerTab
import com.igor.frosthome.data.FolderOpenMode
import com.igor.frosthome.data.Gesture
import com.igor.frosthome.data.HomeItem
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.OpenAnimation
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.system.AppShortcut
import com.igor.frosthome.system.NotificationHub
import com.igor.frosthome.system.Shortcuts
import com.igor.frosthome.system.SystemActions
import com.igor.frosthome.widgets.WidgetController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private enum class Where { Drawer, Home, Dock, Folder }

private sealed interface Sheet {
    data class ItemMenu(val id: String, val where: Where, val folderId: String? = null) : Sheet
    data class WidgetMenu(val item: HomeItem) : Sheet
    data object HomeMenu : Sheet
    data class PickFolder(val appKeys: List<String>) : Sheet
    data object Widgets : Sheet
    data object Hidden : Sheet
    data class TabEditor(val tab: DrawerTab?) : Sheet
    data class IconEditor(val appKey: String) : Sheet
    data class FocusPrompt(val appKey: String, val bounds: Rect) : Sheet
}

private class Ripple(val center: Offset, val color: Color, val startRadius: Float)

/** O modo foco está valendo agora? */
private fun focusNow(s: Settings): Boolean {
    if (s.focusManual) return true
    if (!s.focusSchedule) return false
    val c = Calendar.getInstance()
    val day = c.get(Calendar.DAY_OF_WEEK) - 1
    if (s.focusDays and (1 shl day) == 0) return false
    val m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    return if (s.focusStart <= s.focusEnd) m in s.focusStart until s.focusEnd else (m >= s.focusStart || m < s.focusEnd)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherRoot(
    vm: LauncherViewModel,
    widgets: WidgetController,
    onAddWidget: (AppWidgetProviderInfo) -> Unit,
    onReconfigureWidget: (Int) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val badges by NotificationHub.counts.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val drawer = remember { DrawerController(scope) }
    val drag = remember { HomeDragState() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val searchFocus = remember { FocusRequester() }
    val screenHeightDp = LocalConfiguration.current.screenHeightDp

    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var openFolder by remember { mutableStateOf<String?>(null) }
    var folderOrigin by remember { mutableStateOf<Offset?>(null) }
    var newFolder by remember { mutableStateOf<List<String>?>(null) }
    var selection by remember { mutableStateOf<Set<String>?>(null) }
    var query by remember { mutableStateOf("") }
    var resizingId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var ripple by remember { mutableStateOf<Ripple?>(null) }

    val s = state.settings
    val settings by rememberUpdatedState(s)
    val curState by rememberUpdatedState(state)
    val curResizing by rememberUpdatedState(resizingId)
    val drawerOpen by remember { derivedStateOf { drawer.isOpen } }
    val glass = s.uiStyle == UiStyle.Glass
    val liquid = s.uiStyle == UiStyle.Liquid || s.dockStyle == DockStyle.Liquid
    val homeEnter = remember { Animatable(1f) }

    // ---------- modo foco ----------
    var minuteTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); minuteTick++ } }
    val focusActive = remember(s, minuteTick) { focusNow(s) }
    val allowUntil = remember { mutableStateMapOf<String, Long>() }
    val locked = remember(focusActive, s.focusApps, allowUntil.toMap(), minuteTick) {
        if (!focusActive) emptySet()
        else s.focusApps.filter { (allowUntil[it] ?: 0L) < System.currentTimeMillis() }.toSet()
    }
    fun toggleFocus() {
        if (focusActive) {
            vm.updateSettings { it.copy(focusManual = false, focusSchedule = false) }
            Toast.makeText(context, "Modo foco desligado", Toast.LENGTH_SHORT).show()
        } else {
            vm.updateSettings { it.copy(focusManual = true) }
            Toast.makeText(context, "Modo foco ligado", Toast.LENGTH_SHORT).show()
        }
    }

    // Só muda quando apps/pastas/contadores mudam → reordenar não redesenha todos os ícones
    val env = remember(state.apps, state.folders, badges, s.badgeStyle, locked) {
        TileEnv(state.apps, state.folders, badges, s.badgeStyle, locked)
    }

    // ---------- páginas ----------
    val todayOffset = if (s.todayPage) 1 else 0
    val pagerState = rememberPagerState(initialPage = todayOffset) { curState.pageCount + todayOffset }
    LaunchedEffect(pagerState, todayOffset) {
        snapshotFlow { pagerState.currentPage }.collect { vm.currentPage = (it - todayOffset).coerceAtLeast(0) }
    }
    val curToday by rememberUpdatedState(todayOffset)
    fun homePage() = (pagerState.currentPage - curToday).coerceAtLeast(0)

    // ---------- ações ----------
    fun launchApp(app: AppInfo, bounds: Rect) {
        vm.recordLaunch(app.key)
        if (settings.openAnimation == OpenAnimation.Liquid && !bounds.isEmpty) {
            ripple = Ripple(Offset(bounds.exactCenterX(), bounds.exactCenterY()), Color(app.color), bounds.width() / 2.5f)
        }
        SystemActions.launch(context, app, bounds.takeUnless { it.isEmpty }, view)
    }

    fun open(id: String, bounds: Rect) {
        if (Ids.isFolder(id)) {
            folderOrigin = if (bounds.isEmpty) null else Offset(bounds.exactCenterX(), bounds.exactCenterY())
            openFolder = Ids.raw(id)
            return
        }
        val app = state.apps[Ids.raw(id)] ?: return
        if (app.key in locked) {
            sheet = Sheet.FocusPrompt(app.key, bounds)
            return
        }
        launchApp(app, bounds)
        openFolder = null
    }

    fun openHidden() {
        val act = context as? Activity
        if (settings.protectHidden && act != null) SystemActions.authenticate(act, "Apps ocultos") { sheet = Sheet.Hidden }
        else sheet = Sheet.Hidden
    }

    fun perform(code: String) {
        when {
            code.startsWith("app:") -> state.apps[code.removePrefix("app:")]?.let { launchApp(it, Rect()) }
            code == "drawer" -> drawer.open()
            code == "search" -> scope.launch { drawer.open(); delay(250); runCatching { searchFocus.requestFocus() } }
            code == "notifications" -> SystemActions.expandNotifications(context)
            code == "quick_settings" -> SystemActions.quickSettings(context)
            code == "lock" -> SystemActions.lockScreen(context)
            code == "recents" -> SystemActions.recents(context)
            code == "screenshot" -> SystemActions.screenshot(context)
            code == "today" -> if (curToday == 1) scope.launch { pagerState.animateScrollToPage(0) }
            code == "settings" -> showSettings = true
            code == "focus" -> toggleFocus()
        }
    }

    fun iconSwipe(id: String) {
        when {
            Ids.isFolder(id) -> state.folders[Ids.raw(id)]?.apps?.firstOrNull()?.let { k -> state.apps[k]?.let { launchApp(it, Rect()) } }
            Ids.isApp(id) -> sheet = Sheet.ItemMenu(id, Where.Home)
        }
    }

    fun closeAll() {
        sheet = null; openFolder = null; newFolder = null; selection = null
        resizingId = null; showSettings = false; drag.clear()
        drawer.close()
        scope.launch { if (pagerState.currentPage != todayOffset) pagerState.animateScrollToPage(todayOffset) }
    }

    // ---------- arrastar e soltar ----------
    val edgePx = with(density) { 28.dp.toPx() }
    fun drop() {
        val it = drag.item ?: return
        val t = drag.target
        val m = drag.mergeTarget
        val overDock = drag.overDock
        val src = drag.source
        drag.clear()
        when {
            overDock && Ids.isIcon(it.id) -> if (src != DragSource.Dock) vm.addToDock(it.id)
            m != null -> {
                val fid = vm.homeMerge(it.id, m)
                if (fid != null && Ids.isApp(m)) { folderOrigin = null; openFolder = fid }
            }
            t != null -> vm.placeOnHome(it.id, t.page, t.x, t.y, it.w, it.h)
        }
    }
    val curDrop by rememberUpdatedState<() -> Unit>({ drop() })
    fun externalDetach(source: DragSource) = object : GridDetach {
        override fun shouldDetach(id: String, window: Offset) =
            if (source == DragSource.Dock) window.y < drag.dockArea.top - edgePx else true
        override fun onDetach(id: String, window: Offset, size: IntSize, grab: Offset) {
            if (source == DragSource.Drawer) { drawer.close(); query = "" }
            drag.start(HomeItem(id, homePage(), 0, 0), source, window, grab, size)
        }
        override fun onMove(window: Offset) =
            drag.move(window, homePage(), curState.home, settings.homeColumns, settings.homeRows, edgePx)
        override fun onDrop(window: Offset) = curDrop()
    }
    val drawerDetach = remember { externalDetach(DragSource.Drawer) }
    val dockDetach = remember { externalDetach(DragSource.Dock) }

    // ---------- efeitos ----------
    LaunchedEffect(Unit) { vm.homePressed.collect { closeAll() } }

    LaunchedEffect(Unit) {
        snapshotFlow { drawer.isOpen }.distinctUntilChanged().collect { isOpen ->
            if (!isOpen) {
                query = ""; selection = null
                keyboard?.hide(); focusManager.clearFocus()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        ripple = null
        scope.launch {
            homeEnter.snapTo(0f)
            homeEnter.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 420f))
        }
    }

    // Liquid Glass: carrega o papel de parede para refratar
    val needsBackdrop = Backdrop.sharp == null
    val reloadToken = Backdrop.reloadToken.intValue
    LaunchedEffect(liquid, rootSize, s.liquidFrost, needsBackdrop, reloadToken) {
        if (liquid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Backdrop.load(context, rootSize.width, rootSize.height, s.liquidFrost)
        }
    }
    LaunchedEffect(liquid) {
        if (liquid) snapshotFlow { drawer.progress + homeEnter.value + pagerState.currentPageOffsetFraction }.collect { Backdrop.bump() }
    }

    // Desfoque do sistema (só no Vidro fosco)
    val overlayLevel = animateFloatAsState(
        if (sheet != null || openFolder != null || newFolder != null) 1f else 0f,
        animationSpec = tween(280), label = "overlay",
    )
    val window = (context as? Activity)?.window
    LaunchedEffect(window, glass, s.blur) {
        if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@LaunchedEffect
        if (!glass || !s.blur) { window.setBackgroundBlurRadius(0); return@LaunchedEffect }
        snapshotFlow { ((max(drawer.progress, overlayLevel.value * 0.8f) * 72f) / 6f).roundToInt() * 6 }
            .distinctUntilChanged()
            .collect { window.setBackgroundBlurRadius(it) }
    }

    BackHandler(enabled = drawerOpen) { if (selection != null) selection = null else drawer.close() }
    BackHandler(enabled = resizingId != null) { resizingId = null }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged {
                rootSize = it
                drawer.heightPx = it.height.toFloat().coerceAtLeast(1f)
            }
    ) {
        if (liquid && Backdrop.available) Box(Modifier.fillMaxSize().backdropWindow())

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = max(drawer.progress, overlayLevel.value * 0.6f) }
                .background(Color.Black.copy(alpha = if (glass) 0.32f else 0.5f))
        )

        // ---------- Tela inicial + gestos ----------
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (drag.active || curResizing != null) return@awaitEachGesture
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        val inDock = drag.dockArea.contains(down.position)
                        val dockAction = settings.gesture(Gesture.DockUp)
                        var mode = 0 // 0 = indefinido, 1 = vertical com 1 dedo, 2 = dois dedos
                        var total = Offset.Zero
                        var zoom = 1f
                        var pan = Offset.Zero
                        var fired = false
                        var draggingDrawer = false
                        val slop = viewConfiguration.touchSlop
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.none { it.pressed } || drag.active) break
                            if (mode != 1 && ev.changes.count { it.pressed } >= 2) mode = 2
                            when (mode) {
                                0 -> {
                                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (c.isConsumed) return@awaitEachGesture
                                    total += c.positionChange()
                                    tracker.addPosition(c.uptimeMillis, c.position)
                                    if (abs(total.y) > slop && abs(total.y) > abs(total.x)) { mode = 1; c.consume() }
                                    else if (abs(total.x) > slop) return@awaitEachGesture
                                }
                                1 -> {
                                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (c.isConsumed) break
                                    val dy = c.positionChange().y
                                    total += c.positionChange()
                                    tracker.addPosition(c.uptimeMillis, c.position)
                                    c.consume()
                                    when {
                                        inDock && dockAction != "drawer" -> if (!fired && total.y < -60.dp.toPx()) { fired = true; perform(dockAction) }
                                        !drawer.isOpen && !draggingDrawer && dy > 0 -> if (!fired) { fired = true; perform(settings.gesture(Gesture.SwipeDown)) }
                                        !fired -> { draggingDrawer = true; drawer.dragBy(dy) }
                                    }
                                }
                                2 -> {
                                    zoom *= ev.calculateZoom()
                                    pan += ev.calculatePan()
                                    ev.changes.forEach { it.consume() }
                                }
                            }
                        }
                        when (mode) {
                            1 -> if (draggingDrawer) drawer.settle(tracker.calculateVelocity().y)
                            2 -> {
                                val g = when {
                                    zoom < 0.72f -> Gesture.PinchIn
                                    zoom > 1.35f -> Gesture.PinchOut
                                    pan.y < -110.dp.toPx() -> Gesture.TwoUp
                                    pan.y > 110.dp.toPx() -> Gesture.TwoDown
                                    else -> null
                                }
                                if (g != null) perform(settings.gesture(g))
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { perform(settings.gesture(Gesture.DoubleTap)) },
                        onLongPress = { sheet = Sheet.HomeMenu },
                    )
                }
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = drawer.progress
                        val e = homeEnter.value
                        alpha = (1f - p) * (0.5f + 0.5f * e)
                        val sc = (1f - 0.07f * p) * (1.05f - 0.05f * e)
                        scaleX = sc; scaleY = sc
                    }
            ) {
                HomeScreen(
                    state = state,
                    env = env,
                    vm = vm,
                    widgets = widgets,
                    drag = drag,
                    pagerState = pagerState,
                    todayOffset = todayOffset,
                    resizingId = resizingId,
                    onDoneResize = { resizingId = null; vm.commit() },
                    onOpen = ::open,
                    onItemMenu = { id, inDock -> sheet = Sheet.ItemMenu(id, if (inDock) Where.Dock else Where.Home) },
                    onWidgetMenu = { item -> sheet = Sheet.WidgetMenu(item) },
                    onSearch = { perform("search") },
                    onDrop = { drop() },
                    onIconSwipeUp = if (s.iconSwipeUp) { id -> iconSwipe(id) } else null,
                    dockDetach = dockDetach,
                    today = {
                        TodayPage(state, focusActive, onToggleFocus = { toggleFocus() }, onOpenApp = { launchApp(it, Rect()) })
                    },
                )
            }
        }

        // ---------- Gaveta ----------
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawer.progress
                    translationY = (1f - p) * size.height
                    alpha = if (p <= 0.001f) 0f else 1f
                }
        ) {
            DrawerScreen(
                state = state,
                env = env,
                vm = vm,
                drawer = drawer,
                query = query,
                onQuery = { query = it },
                focusRequester = searchFocus,
                selection = selection,
                focusActive = focusActive,
                onToggleSelect = { id ->
                    val cur = selection ?: emptySet()
                    selection = if (id in cur) cur - id else cur + id
                },
                onCancelSelection = { selection = null },
                onNewFolderFromSelection = {
                    val keys = selection.orEmpty().filter(Ids::isApp).map(Ids::raw)
                    if (keys.isNotEmpty()) newFolder = keys
                },
                onMoveSelectionToFolder = {
                    val keys = selection.orEmpty().filter(Ids::isApp).map(Ids::raw)
                    if (keys.isNotEmpty()) sheet = Sheet.PickFolder(keys)
                },
                onOpen = ::open,
                onItemMenu = { id -> sheet = Sheet.ItemMenu(id, Where.Drawer) },
                onOpenSettings = { showSettings = true },
                onMergeToFolder = { dragged, target ->
                    val fid = vm.mergeInDrawer(dragged, target)
                    if (fid != null && Ids.isApp(target)) { folderOrigin = null; openFolder = fid }
                },
                onHiddenApps = { openHidden() },
                onEditTab = { tab -> sheet = Sheet.TabEditor(tab) },
                onToggleFocus = { toggleFocus() },
                homeDetach = drawerDetach,
            )
        }

        // ---------- Pasta aberta ----------
        val folder = openFolder?.let { state.folders[it] }
        val shownFolder = retain(folder)
        val mode = s.folderOpenMode
        val maxGrid = (screenHeightDp * (if (mode == FolderOpenMode.FullScreen) 72 else s.folderHeightPct) / 100).dp
        FolderHost(
            visible = folder != null,
            mode = mode,
            origin = folderOrigin,
            rootSize = rootSize,
            widthPct = s.folderWidthPct,
            onDismiss = { openFolder = null },
        ) {
            if (shownFolder != null) {
                FolderContent(
                    folder = state.folders[shownFolder.id] ?: shownFolder,
                    state = state,
                    env = env,
                    vm = vm,
                    maxGridHeight = maxGrid,
                    onOpen = ::open,
                    onItemMenu = { id -> sheet = Sheet.ItemMenu(id, Where.Folder, shownFolder.id) },
                    onDissolve = { vm.dissolveFolder(shownFolder.id); openFolder = null },
                )
            }
        }

        // ---------- Painéis inferiores ----------
        val shownSheet = retain(sheet)
        GlassSheet(visible = sheet != null, onDismiss = { sheet = null }) {
            when (val sh = shownSheet) {
                is Sheet.ItemMenu -> ItemMenuContent(
                    sh, state, vm,
                    onClose = { sheet = null },
                    onOpenFolder = { folderOrigin = null; openFolder = it },
                    onNewFolder = { newFolder = it },
                    onPickFolder = { sheet = Sheet.PickFolder(it) },
                    onSelect = { id -> selection = setOf(id) },
                    onEditIcon = { key -> sheet = Sheet.IconEditor(key) },
                    onLaunch = { app -> sheet = null; launchApp(app, Rect()) },
                )
                is Sheet.WidgetMenu -> {
                    val item = sh.item
                    val wid = if (Ids.isWidget(item.id)) Ids.widgetId(item.id) else -1
                    val label = remember(item.id) {
                        when (item.id) {
                            Ids.CLOCK -> "Relógio"
                            Ids.SEARCH -> "Busca"
                            else -> widgets.info(wid)?.let { runCatching { it.loadLabel(context.packageManager) }.getOrNull() } ?: "Widget"
                        }
                    }
                    SheetTitle(label)
                    ActionRow(Icons.Filled.Edit, "Redimensionar") { resizingId = item.id; sheet = null }
                    if (wid >= 0 && widgets.canReconfigure(wid)) {
                        ActionRow(Icons.Filled.Settings, "Configurar widget") { sheet = null; onReconfigureWidget(wid) }
                    }
                    ActionRow(Icons.Filled.Delete, "Remover", danger = true) {
                        sheet = null
                        if (resizingId == item.id) resizingId = null
                        if (wid >= 0) { widgets.delete(wid); vm.removeWidget(wid) } else vm.removeFromHome(item.id)
                    }
                }
                Sheet.HomeMenu -> {
                    SheetTitle("Tela inicial")
                    ActionRow(Icons.Filled.Add, "Adicionar widget") { sheet = Sheet.Widgets }
                    ActionRow(Icons.Filled.Home, "Adicionar página") {
                        vm.addPage(); sheet = null
                        scope.launch { delay(120); pagerState.animateScrollToPage(curState.pageCount - 1 + todayOffset) }
                    }
                    if (state.pageCount > 1 && pagerState.currentPage >= todayOffset) {
                        ActionRow(Icons.Filled.Delete, "Remover esta página", danger = true) { vm.removePage(homePage()); sheet = null }
                    }
                    ActionRow(Icons.Filled.Face, "Papel de parede") { sheet = null; SystemActions.pickWallpaper(context) }
                    ActionRow(Icons.Filled.Settings, "Ajustes da launcher") { sheet = null; showSettings = true }
                }
                is Sheet.PickFolder -> PickFolderContent(state) { fid ->
                    vm.addToFolder(fid, sh.appKeys); selection = null; sheet = null
                }
                Sheet.Widgets -> {
                    ActionRow(Icons.Filled.Star, "Relógio da FrostHome") { sheet = null; vm.addToHome(Ids.CLOCK, s.homeColumns, 2) }
                    ActionRow(Icons.Filled.Search, "Barra de busca da FrostHome") { sheet = null; vm.addToHome(Ids.SEARCH, s.homeColumns, 1) }
                    WidgetPickerContent(widgets) { info -> sheet = null; onAddWidget(info) }
                }
                Sheet.Hidden -> HiddenAppsContent(state, vm, onLaunch = { launchApp(it, Rect()) }, onClose = { sheet = null })
                is Sheet.TabEditor -> TabEditorContent(sh.tab, state, vm, onDone = { sheet = null })
                is Sheet.IconEditor -> state.apps[sh.appKey]?.let { app -> IconEditorContent(app, state, vm, onDone = { sheet = null }) }
                is Sheet.FocusPrompt -> state.apps[sh.appKey]?.let { app ->
                    FocusPromptContent(
                        app,
                        onOpenAnyway = {
                            allowUntil[app.key] = System.currentTimeMillis() + 5 * 60_000
                            sheet = null
                            launchApp(app, sh.bounds)
                        },
                        onCancel = { sheet = null },
                    )
                }
                null -> Unit
            }
        }

        // ---------- Criar pasta ----------
        val shownNew = retain(newFolder)
        GlassDialog(visible = newFolder != null, onDismiss = { newFolder = null }) {
            if (shownNew != null) {
                NewFolderContent(
                    appKeys = shownNew,
                    state = state,
                    onCreate = { name, shape, style ->
                        vm.createFolder(shownNew, name, shape, style)
                        newFolder = null; selection = null
                    },
                    onCancel = { newFolder = null },
                )
            }
        }

        // ---------- Item sendo arrastado (por cima de tudo) ----------
        val dragging = drag.item
        if (dragging != null) {
            val pos = drag.finger - drag.grab
            val w = with(density) { drag.size.width.toDp() }
            val h = with(density) { drag.size.height.toDp() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
                    .size(w, h)
                    .graphicsLayer { scaleX = 1.08f; scaleY = 1.08f; alpha = 0.95f },
            ) {
                val snap = drag.snapshot
                when {
                    Ids.isIcon(dragging.id) -> ItemTile(dragging.id, env, s.iconSizeDp.dp, s.showLabels)
                    snap != null -> Image(snap, null, Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(22.dp)))
                    else -> Box(Modifier.fillMaxSize().padding(6.dp).glass(RoundedCornerShape(22.dp), 1.3f))
                }
            }
        }

        // ---------- Animação líquida ao abrir app ----------
        ripple?.let { r ->
            val anim = remember(r) { Animatable(0f) }
            LaunchedEffect(r) {
                anim.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                delay(300)
                if (ripple === r) ripple = null
            }
            Canvas(Modifier.fillMaxSize()) {
                val p = anim.value
                val maxR = hypot(size.width, size.height)
                val radius = r.startRadius + (maxR - r.startRadius) * p
                drawCircle(r.color.copy(alpha = 0.92f), radius, r.center)
                drawCircle(Color.White.copy(alpha = 0.35f * (1f - p)), radius, r.center, style = Stroke(width = 6.dp.toPx() * (1f - p) + 1f))
            }
        }

        // ---------- Ajustes (tela cheia, sem vidro) ----------
        AnimatedVisibility(
            visible = showSettings,
            enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 600f)) { it / 4 } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(160)),
        ) {
            SettingsScreen(state, vm, onClose = { showSettings = false })
        }
    }
}

@Composable
private fun ItemMenuContent(
    sh: Sheet.ItemMenu,
    state: LauncherState,
    vm: LauncherViewModel,
    onClose: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onNewFolder: (List<String>) -> Unit,
    onPickFolder: (List<String>) -> Unit,
    onSelect: (String) -> Unit,
    onEditIcon: (String) -> Unit,
    onLaunch: (AppInfo) -> Unit,
) {
    val context = LocalContext.current
    val id = sh.id
    val isFolder = Ids.isFolder(id)
    val app = if (isFolder) null else state.apps[Ids.raw(id)]
    val folder = if (isFolder) state.folders[Ids.raw(id)] else null
    if (app == null && folder == null) return
    val recent by NotificationHub.recent.collectAsStateWithLifecycle()
    val shortcuts by produceState<List<AppShortcut>>(emptyList(), app?.key) {
        value = if (app != null) withContext(Dispatchers.IO) { Shortcuts.forApp(context, app) } else emptyList()
    }

    // Cabeçalho
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)) {
        if (app != null) Image(app.icon, null, Modifier.size(40.dp))
        if (folder != null) FolderIcon(folder, state.apps, 40.dp)
        Spacer(Modifier.width(14.dp))
        Text(app?.label ?: folder?.name ?: "", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }

    fun act(block: () -> Unit) { block(); onClose() }

    // Prévia das notificações do app
    if (app != null) {
        val notes = recent.filter { it.packageName == app.packageName }.take(3)
        notes.forEach { n ->
            Column(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 3.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { if (!NotificationHub.open(context, n)) onLaunch(app); onClose() }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(n.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (n.text.isNotEmpty()) Text(n.text, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        // Atalhos do app (ex.: "Nova conversa")
        shortcuts.forEach { sc ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { Shortcuts.start(context, sc); onClose() }.padding(horizontal = 22.dp, vertical = 11.dp),
            ) {
                if (sc.icon != null) Image(sc.icon, null, Modifier.size(24.dp)) else Spacer(Modifier.size(24.dp))
                Spacer(Modifier.width(16.dp))
                Text(sc.label, color = Color.White, fontSize = 16.sp)
            }
        }
        if (notes.isNotEmpty() || shortcuts.isNotEmpty()) {
            Box(Modifier.padding(horizontal = 22.dp, vertical = 6.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.12f)))
        }
    }

    val onHome = state.home.any { it.id == id }
    val inDock = id in state.dock
    val dockFull = state.dock.size >= state.settings.dockMaxIcons

    when (sh.where) {
        Where.Drawer -> {
            if (folder != null) ActionRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
            if (!onHome) ActionRow(Icons.Filled.Home, "Adicionar à tela inicial") { act { vm.addToHome(id) } }
            if (!inDock && !dockFull) ActionRow(Icons.Filled.Star, "Adicionar ao dock") { act { vm.addToDock(id) } }
            if (app != null) {
                ActionRow(Icons.Filled.Add, "Criar pasta com este app") { act { onNewFolder(listOf(app.key)) } }
                if (state.folders.isNotEmpty()) ActionRow(Icons.Filled.Create, "Mover para uma pasta") { onPickFolder(listOf(app.key)) }
                ActionRow(Icons.Filled.Check, "Selecionar vários") { act { onSelect(id) } }
            }
            if (folder != null) ActionRow(Icons.Filled.ExitToApp, "Desfazer pasta", danger = true) { act { vm.dissolveFolder(folder.id) } }
        }
        Where.Home -> {
            if (folder != null) ActionRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
            ActionRow(Icons.Filled.Close, "Remover da tela inicial") { act { vm.removeFromHome(id) } }
            if (!dockFull && !inDock) ActionRow(Icons.Filled.Star, "Mover para o dock") { act { vm.addToDock(id) } }
        }
        Where.Dock -> {
            if (folder != null) ActionRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
            ActionRow(Icons.Filled.Close, "Remover do dock") { act { vm.removeFromDock(id) } }
            ActionRow(Icons.Filled.Home, "Mover para a tela inicial") { act { vm.dockToHome(id) } }
        }
        Where.Folder -> {
            val fid = sh.folderId
            if (fid != null && app != null) ActionRow(Icons.Filled.ExitToApp, "Tirar da pasta") { act { vm.removeFromFolder(fid, app.key) } }
            if (!onHome) ActionRow(Icons.Filled.Home, "Adicionar à tela inicial") { act { vm.addToHome(id) } }
            if (!inDock && !dockFull) ActionRow(Icons.Filled.Star, "Adicionar ao dock") { act { vm.addToDock(id) } }
        }
    }
    if (app != null) {
        ActionRow(Icons.Filled.Favorite, "Editar ícone e nome") { onEditIcon(app.key) }
        ActionRow(Icons.Filled.Lock, "Ocultar app") { act { vm.hideApps(listOf(app.key)) } }
        ActionRow(Icons.Filled.Info, "Informações do app") { act { SystemActions.appInfo(context, app) } }
        ActionRow(Icons.Filled.Delete, "Desinstalar", danger = true) { act { SystemActions.uninstall(context, app) } }
    }
}
