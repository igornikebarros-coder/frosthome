package com.igor.frosthome.ui

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.MAX_DOCK
import com.igor.frosthome.data.DoubleTapAction
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.SwipeDownAction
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
    data object HomeMenu : Sheet
    data class PickFolder(val appKeys: List<String>) : Sheet
    data object Widgets : Sheet
    data object Settings : Sheet
}

@Composable
fun LauncherRoot(
    vm: LauncherViewModel,
    widgets: WidgetController,
    onAddWidget: (AppWidgetProviderInfo) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawer = remember { DrawerController(scope) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val searchFocus = remember { FocusRequester() }

    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var openFolder by remember { mutableStateOf<String?>(null) }
    var newFolder by remember { mutableStateOf<List<String>?>(null) }
    var selection by remember { mutableStateOf<Set<String>?>(null) }
    var query by remember { mutableStateOf("") }
    var editingWidgets by remember { mutableStateOf(false) }

    val settings by rememberUpdatedState(state.settings)
    val drawerOpen by remember { derivedStateOf { drawer.isOpen } }

    fun open(id: String) {
        if (Ids.isFolder(id)) {
            openFolder = Ids.raw(id)
        } else {
            val app = state.apps[Ids.raw(id)] ?: return
            SystemActions.launch(context, app)
            openFolder = null
        }
    }

    fun closeAll() {
        sheet = null; openFolder = null; newFolder = null; selection = null; editingWidgets = false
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

    // Desfoque real do papel de parede (Android 12+), acompanhando o dedo
    val overlayLevel = animateFloatAsState(
        if (sheet != null || openFolder != null || newFolder != null) 1f else 0f,
        animationSpec = tween(320), label = "overlay",
    )
    val window = (context as? Activity)?.window
    LaunchedEffect(window, state.settings.blur) {
        if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@LaunchedEffect
        if (!state.settings.blur) {
            window.setBackgroundBlurRadius(0); return@LaunchedEffect
        }
        snapshotFlow { (max(drawer.progress, overlayLevel.value * 0.8f) * 80f).roundToInt() / 2 * 2 }
            .distinctUntilChanged()
            .collect { window.setBackgroundBlurRadius(it) }
    }

    BackHandler(enabled = drawerOpen) {
        if (selection != null) selection = null else drawer.close()
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { drawer.heightPx = it.height.toFloat().coerceAtLeast(1f) }
    ) {
        // Escurecimento suave atrás da gaveta / pastas
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = max(drawer.progress, overlayLevel.value * 0.6f) }
                .background(Color.Black.copy(alpha = 0.32f))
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
                        alpha = 1f - p
                        val sc = 1f - 0.07f * p
                        scaleX = sc; scaleY = sc
                    }
            ) {
                HomeScreen(
                    state = state,
                    vm = vm,
                    widgets = widgets,
                    editingWidgets = editingWidgets,
                    onDoneEditingWidgets = { editingWidgets = false },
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
                onOpenSettings = { sheet = Sheet.Settings },
            )
        }

        // ---------- Pasta aberta ----------
        val folder = openFolder?.let { state.folders[it] }
        val shownFolder = retain(folder)
        GlassDialog(visible = folder != null, onDismiss = { openFolder = null }) {
            if (shownFolder != null) {
                FolderContent(
                    folder = state.folders[shownFolder.id] ?: shownFolder,
                    state = state,
                    vm = vm,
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
                    onOpenFolder = { openFolder = it },
                    onNewFolder = { newFolder = it },
                    onPickFolder = { sheet = Sheet.PickFolder(it) },
                    onSelect = { id -> selection = setOf(id) },
                )
                Sheet.HomeMenu -> {
                    SheetTitle("Tela inicial")
                    ActionRow(Icons.Filled.Add, "Adicionar widget") { sheet = Sheet.Widgets }
                    if (state.widgets.isNotEmpty()) {
                        ActionRow(Icons.Filled.Edit, "Remover widgets") { editingWidgets = true; sheet = null }
                    }
                    ActionRow(Icons.Filled.Face, "Papel de parede") { sheet = null; SystemActions.pickWallpaper(context) }
                    ActionRow(Icons.Filled.Settings, "Ajustes da launcher") { sheet = Sheet.Settings }
                }
                is Sheet.PickFolder -> PickFolderContent(state) { fid ->
                    vm.addToFolder(fid, sh.appKeys)
                    selection = null
                    sheet = null
                }
                Sheet.Widgets -> WidgetPickerContent(remember { widgets.providers() }) { info ->
                    sheet = null
                    onAddWidget(info)
                }
                Sheet.Settings -> SettingsContent(state, vm)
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
    val dockFull = state.dock.size >= MAX_DOCK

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
