package com.igor.frosthome.ui

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.graphics.Rect
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.DockStyle
import com.igor.frosthome.data.DoubleTapAction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.igor.frosthome.data.FolderOpenMode
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.SwipeDownAction
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.system.NotificationHub
import com.igor.frosthome.system.SystemActions
import com.igor.frosthome.widgets.WidgetController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

private enum class Where { Drawer, Home, Dock, Folder }

private sealed interface Sheet {
    data class ItemMenu(val id: String, val where: Where, val folderId: String? = null) : Sheet
    data class WidgetMenu(val widgetId: Int) : Sheet
    data object HomeMenu : Sheet
    data class PickFolder(val appKeys: List<String>) : Sheet
    data object Widgets : Sheet
}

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
    val scope = rememberCoroutineScope()
    val drawer = remember { DrawerController(scope) }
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
    var resizingWidget by remember { mutableStateOf<Int?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    val settings by rememberUpdatedState(state.settings)
    val drawerOpen by remember { derivedStateOf { drawer.isOpen } }
    val glass = state.settings.uiStyle == UiStyle.Glass
    val liquid = state.settings.uiStyle == UiStyle.Liquid || state.settings.dockStyle == DockStyle.Liquid
    val homeEnter = remember { Animatable(1f) }

    // Ao voltar para a tela inicial: os ícones "assentam" com uma mola rápida
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        scope.launch {
            homeEnter.snapTo(0f)
            homeEnter.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 420f))
        }
    }

    // Liquid Glass: carrega o papel de parede para poder refratar
    val needsBackdrop = Backdrop.sharp == null
    val reloadToken = Backdrop.reloadToken.intValue
    LaunchedEffect(liquid, rootSize, state.settings.liquidFrost, needsBackdrop, reloadToken) {
        if (liquid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Backdrop.load(context, rootSize.width, rootSize.height, state.settings.liquidFrost)
        }
    }
    LaunchedEffect(liquid) {
        if (liquid) snapshotFlow { drawer.progress + homeEnter.value }.collect { Backdrop.bump() }
    }

    // Só muda quando apps/pastas/contadores mudam → reordenar não redesenha todos os ícones
    val env = remember(state.apps, state.folders, badges, state.settings.badgeStyle) {
        TileEnv(state.apps, state.folders, badges, state.settings.badgeStyle)
    }

    fun open(id: String, bounds: Rect) {
        if (Ids.isFolder(id)) {
            folderOrigin = if (bounds.isEmpty) null else Offset(bounds.exactCenterX(), bounds.exactCenterY())
            openFolder = Ids.raw(id)
        } else {
            val app = state.apps[Ids.raw(id)] ?: return
            SystemActions.launch(context, app, bounds.takeUnless { it.isEmpty }, view)
            openFolder = null
        }
    }

    fun closeAll() {
        sheet = null; openFolder = null; newFolder = null; selection = null
        resizingWidget = null; showSettings = false
        drawer.close()
    }

    // Botão Home com a launcher aberta: fecha tudo
    LaunchedEffect(Unit) { vm.homePressed.collect { closeAll() } }

    // Gaveta fechou: limpa busca, seleção e teclado
    LaunchedEffect(Unit) {
        snapshotFlow { drawer.isOpen }.distinctUntilChanged().collect { isOpen ->
            if (!isOpen) {
                query = ""; selection = null
                keyboard?.hide(); focusManager.clearFocus()
            }
        }
    }

    // Desfoque real do papel de parede (Android 12+, só no estilo Glass)
    val overlayLevel = animateFloatAsState(
        if (sheet != null || openFolder != null || newFolder != null) 1f else 0f,
        animationSpec = tween(320), label = "overlay",
    )
    val window = (context as? Activity)?.window
    LaunchedEffect(window, glass, state.settings.blur) {
        if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@LaunchedEffect
        if (!glass || !state.settings.blur) {
            window.setBackgroundBlurRadius(0); return@LaunchedEffect
        }
        // Atualiza em passos pequenos: suave, sem sobrecarregar a janela a cada quadro
        snapshotFlow { ((max(drawer.progress, overlayLevel.value * 0.8f) * 72f) / 6f).roundToInt() * 6 }
            .distinctUntilChanged()
            .collect { window.setBackgroundBlurRadius(it) }
    }

    BackHandler(enabled = drawerOpen) {
        if (selection != null) selection = null else drawer.close()
    }
    BackHandler(enabled = resizingWidget != null) { resizingWidget = null }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged {
                rootSize = it
                drawer.heightPx = it.height.toFloat().coerceAtLeast(1f)
            }
    ) {
        // Liquid Glass: a launcher desenha o próprio papel de parede (para os painéis refratarem)
        if (liquid && Backdrop.available) {
            Box(Modifier.fillMaxSize().backdropWindow())
        }

        // Escurecimento suave atrás da gaveta / pastas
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
                    val tracker = VelocityTracker()
                    var swipeDownFired = false
                    detectVerticalDragGestures(
                        onDragStart = { tracker.resetTracking(); swipeDownFired = false },
                        onVerticalDrag = { change, dy ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            if (!drawer.isOpen && dy > 0) {
                                if (!swipeDownFired) {
                                    swipeDownFired = true
                                    when (settings.swipeDown) {
                                        SwipeDownAction.Notifications -> SystemActions.expandNotifications(context)
                                        SwipeDownAction.Search -> scope.launch {
                                            drawer.open(); delay(250); runCatching { searchFocus.requestFocus() }
                                        }
                                        SwipeDownAction.None -> Unit
                                    }
                                }
                            } else if (!swipeDownFired) {
                                drawer.dragBy(dy)
                            }
                            change.consume()
                        },
                        onDragEnd = { if (!swipeDownFired) drawer.settle(tracker.calculateVelocity().y) },
                        onDragCancel = { if (!swipeDownFired) drawer.settle(0f) },
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (settings.doubleTap == DoubleTapAction.Lock) SystemActions.lockScreen(context)
                        },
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
                    resizingWidget = resizingWidget,
                    onDoneResize = { resizingWidget = null },
                    onWidgetMenu = { id -> sheet = Sheet.WidgetMenu(id) },
                    onOpen = ::open,
                    onItemMenu = { id, inDock -> sheet = Sheet.ItemMenu(id, if (inDock) Where.Dock else Where.Home) },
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
                    // Pasta nova: abre na hora para dar nome
                    if (fid != null && Ids.isApp(target)) {
                        folderOrigin = null
                        openFolder = fid
                    }
                },
            )
        }

        // ---------- Pasta aberta ----------
        val folder = openFolder?.let { state.folders[it] }
        val shownFolder = retain(folder)
        val mode = state.settings.folderOpenMode
        val maxGrid = (screenHeightDp * (if (mode == FolderOpenMode.FullScreen) 72 else state.settings.folderHeightPct) / 100).dp
        FolderHost(
            visible = folder != null,
            mode = mode,
            origin = folderOrigin,
            rootSize = rootSize,
            widthPct = state.settings.folderWidthPct,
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
                    onDissolve = {
                        vm.dissolveFolder(shownFolder.id)
                        openFolder = null
                    },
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
                )
                is Sheet.WidgetMenu -> {
                    val id = sh.widgetId
                    val label = remember(id) {
                        widgets.info(id)?.let { runCatching { it.loadLabel(context.packageManager) }.getOrNull() } ?: "Widget"
                    }
                    SheetTitle(label)
                    ActionRow(Icons.Filled.Edit, "Redimensionar (largura e altura)") { resizingWidget = id; sheet = null }
                    if (widgets.canReconfigure(id)) {
                        ActionRow(Icons.Filled.Settings, "Configurar widget") { sheet = null; onReconfigureWidget(id) }
                    }
                    val idx = state.widgets.indexOfFirst { it.id == id }
                    if (idx > 0) ActionRow(Icons.Filled.KeyboardArrowUp, "Mover para cima") { vm.moveWidget(id, -1); sheet = null }
                    if (idx in 0 until state.widgets.lastIndex) {
                        ActionRow(Icons.Filled.KeyboardArrowDown, "Mover para baixo") { vm.moveWidget(id, 1); sheet = null }
                    }
                    ActionRow(Icons.Filled.Delete, "Remover widget", danger = true) {
                        sheet = null
                        if (resizingWidget == id) resizingWidget = null
                        widgets.delete(id)
                        vm.removeWidget(id)
                    }
                }
                Sheet.HomeMenu -> {
                    SheetTitle("Tela inicial")
                    ActionRow(Icons.Filled.Add, "Adicionar widget") { sheet = Sheet.Widgets }
                    if (state.widgets.isNotEmpty()) {
                        Text(
                            "Dica: segure um widget para redimensionar, configurar ou remover",
                            color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
                        )
                    }
                    ActionRow(Icons.Filled.Face, "Papel de parede") { sheet = null; SystemActions.pickWallpaper(context) }
                    ActionRow(Icons.Filled.Settings, "Ajustes da launcher") { sheet = null; showSettings = true }
                }
                is Sheet.PickFolder -> PickFolderContent(state) { fid ->
                    vm.addToFolder(fid, sh.appKeys)
                    selection = null
                    sheet = null
                }
                Sheet.Widgets -> WidgetPickerContent(widgets) { info ->
                    sheet = null
                    onAddWidget(info)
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
                        newFolder = null
                        selection = null
                    },
                    onCancel = { newFolder = null },
                )
            }
        }

        // ---------- Ajustes (tela cheia, sem vidro) ----------
        AnimatedVisibility(
            visible = showSettings,
            enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 500f)) { it / 4 } + fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180)),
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
) {
    val context = LocalContext.current
    val id = sh.id
    val isFolder = Ids.isFolder(id)
    val app = if (isFolder) null else state.apps[Ids.raw(id)]
    val folder = if (isFolder) state.folders[Ids.raw(id)] else null
    if (app == null && folder == null) return

    // Cabeçalho
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)) {
        if (app != null) Image(app.icon, null, Modifier.size(40.dp))
        if (folder != null) FolderIcon(folder, state.apps, 40.dp)
        Spacer(Modifier.width(14.dp))
        Text(app?.label ?: folder?.name ?: "", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }

    fun act(block: () -> Unit) { block(); onClose() }
    val inHome = id in state.home
    val inDock = id in state.dock
    val dockFull = state.dock.size >= state.settings.dockMaxIcons

    when (sh.where) {
        Where.Drawer -> {
            if (folder != null) ActionRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
            if (!inHome) ActionRow(Icons.Filled.Home, "Adicionar à tela inicial") { act { vm.addToHome(id) } }
            if (!inDock && !dockFull) ActionRow(Icons.Filled.Star, "Adicionar ao dock") { act { vm.addToDock(id) } }
            if (app != null) {
                ActionRow(Icons.Filled.Add, "Criar pasta com este app") { act { onNewFolder(listOf(app.key)) } }
                if (state.folders.isNotEmpty()) {
                    ActionRow(Icons.Filled.Create, "Mover para uma pasta") { onPickFolder(listOf(app.key)) }
                }
                ActionRow(Icons.Filled.Check, "Selecionar vários") { act { onSelect(id) } }
            }
            if (folder != null) ActionRow(Icons.Filled.ExitToApp, "Desfazer pasta", danger = true) { act { vm.dissolveFolder(folder.id) } }
        }
        Where.Home -> {
            if (folder != null) ActionRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
            ActionRow(Icons.Filled.Close, "Remover da tela inicial") { act { vm.removeFromHome(id) } }
            if (!dockFull) ActionRow(Icons.Filled.Star, "Mover para o dock") { act { vm.addToDock(id) } }
        }
        Where.Dock -> {
            if (folder != null) ActionRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
            ActionRow(Icons.Filled.Close, "Remover do dock") { act { vm.removeFromDock(id) } }
            ActionRow(Icons.Filled.Home, "Mover para a tela inicial") { act { vm.dockToHome(id) } }
        }
        Where.Folder -> {
            val fid = sh.folderId
            if (fid != null && app != null) {
                ActionRow(Icons.Filled.ExitToApp, "Tirar da pasta") { act { vm.removeFromFolder(fid, app.key) } }
            }
            if (!inHome) ActionRow(Icons.Filled.Home, "Adicionar à tela inicial") { act { vm.addToHome(id) } }
            if (!inDock && !dockFull) ActionRow(Icons.Filled.Star, "Adicionar ao dock") { act { vm.addToDock(id) } }
        }
    }
    if (app != null) {
        ActionRow(Icons.Filled.Info, "Informações do app") { act { SystemActions.appInfo(context, app) } }
        ActionRow(Icons.Filled.Delete, "Desinstalar", danger = true) { act { SystemActions.uninstall(context, app) } }
    }
}
