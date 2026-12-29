package com.igor.frosthome.ui

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import android.Manifest
import android.content.pm.ApplicationInfo
import android.graphics.Rect
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.Calculator
import com.igor.frosthome.data.ContactResult
import com.igor.frosthome.data.Contacts
import com.igor.frosthome.data.DrawerTab
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.SettingsShortcuts
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.data.granted
import com.igor.frosthome.system.SystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer

private fun String.norm(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

/** Abas automáticas a partir da categoria que o próprio app declara. */
private val CATEGORY_NAMES = mapOf(
    ApplicationInfo.CATEGORY_SOCIAL to "Social",
    ApplicationInfo.CATEGORY_GAME to "Jogos",
    ApplicationInfo.CATEGORY_PRODUCTIVITY to "Produtividade",
    ApplicationInfo.CATEGORY_AUDIO to "Música",
    ApplicationInfo.CATEGORY_VIDEO to "Vídeo",
    ApplicationInfo.CATEGORY_IMAGE to "Fotos",
    ApplicationInfo.CATEGORY_NEWS to "Notícias",
    ApplicationInfo.CATEGORY_MAPS to "Mapas",
)

private sealed interface Tab {
    data object All : Tab
    data class Category(val id: Int, val name: String) : Tab
    data class Custom(val tab: DrawerTab) : Tab
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerScreen(
    state: LauncherState,
    env: TileEnv,
    vm: LauncherViewModel,
    drawer: DrawerController,
    query: String,
    onQuery: (String) -> Unit,
    focusRequester: FocusRequester,
    selection: Set<String>?,
    focusActive: Boolean,
    onToggleSelect: (String) -> Unit,
    onCancelSelection: () -> Unit,
    onNewFolderFromSelection: () -> Unit,
    onMoveSelectionToFolder: () -> Unit,
    onOpen: (String, Rect) -> Unit,
    onItemMenu: (String, Rect) -> Unit,
    onOpenSettings: () -> Unit,
    onMergeToFolder: (dragged: String, target: String) -> Unit,
    onHiddenApps: () -> Unit,
    onEditTab: (DrawerTab?) -> Unit,
    onToggleFocus: () -> Unit,
    homeDetach: GridDetach,
    /** Cascata de Ajustes e desbloqueio (mesmo progresso da tela inicial). */
    introProgress: androidx.compose.runtime.State<Float>? = null,
    introFall: Boolean = false,
) {
    val s = state.settings
    val context = LocalContext.current
    val density = LocalDensity.current
    val swPx = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val shPx = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val searching = query.isNotBlank()
    var tab by remember { mutableStateOf<Tab>(Tab.All) }
    var showAllDrawerApps by remember(s.drawerView) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var gridTop by remember { mutableStateOf(0f) }

    // Abas disponíveis
    val tabs = remember(state.apps, state.tabs, s.autoTabs, state.hidden) {
        val auto = if (s.autoTabs && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val counts = HashMap<Int, Int>()
            state.apps.values.forEach { a -> if (a.key !in state.hidden) counts[a.category] = (counts[a.category] ?: 0) + 1 }
            CATEGORY_NAMES.filter { (cat, _) -> (counts[cat] ?: 0) >= 2 }.map { (cat, n) -> Tab.Category(cat, n) }
        } else emptyList()
        listOf<Tab>(Tab.All) + state.tabs.map { Tab.Custom(it) } + auto
    }
    fun tabKey(t: Tab) = when (t) { Tab.All -> "all"; is Tab.Category -> "c${t.id}"; is Tab.Custom -> "t${t.tab.id}" }
    if (tabs.none { tabKey(it) == tabKey(tab) }) tab = Tab.All
    val tabItems = remember(tab, state.apps, state.hidden, state.tabs) {
        val t = tab
        when (t) {
            Tab.All -> emptyList()
            is Tab.Category -> state.apps.values.filter { it.category == t.id && it.key !in state.hidden }
                .sortedBy { it.label.lowercase() }.map { Ids.app(it.key) }
            is Tab.Custom -> (state.tabs.firstOrNull { it.id == t.tab.id }?.apps ?: emptyList())
                .filter { it in state.apps && it !in state.hidden }
                .sortedBy { state.apps[it]?.label?.lowercase() }.map(Ids::app)
        }
    }
    val drawerOpen by remember { derivedStateOf { drawer.isOpen } }
    val suggestions = remember(state.apps, state.hidden, drawerOpen, focusActive, s.drawerColumns) {
        if (!drawerOpen) emptyList()
        else vm.launchStats.top(s.drawerColumns) { k ->
            k in state.apps && k !in state.hidden && !(focusActive && k in s.focusApps)
        }.map(Ids::app)
    }

    // Arrastar da gaveta para a tela inicial: ao subir acima da grade
    var curReorder by remember { mutableStateOf(true) }
    var gridDragging by remember { mutableStateOf(false) }
    val detach = remember(homeDetach) {
        object : GridDetach {
            // Modo "levar à tela inicial": sai assim que o dedo começa a arrastar.
            // Modo "reorganizar": sai quando sobe até a área da busca/abas.
            // Na aba "Todos": arrastar dentro da grade reorganiza e cria pasta; subir até a faixa
            // "Solte aqui" (busca/abas) leva para a tela inicial. Nas outras abas, sai direto.
            override fun shouldDetach(id: String, window: Offset) = Ids.isIcon(id) &&
                (!curReorder || window.y < gridTop + with(density) { 24.dp.toPx() })
            override fun onDetach(id: String, window: Offset, size: IntSize, grab: Offset) = homeDetach.onDetach(id, window, size, grab)
            override fun onMove(window: Offset) = homeDetach.onMove(window)
            override fun onDrop(window: Offset) = homeDetach.onDrop(window)
        }
    }

    val kind = when (s.uiStyle) {
        UiStyle.Glass -> SurfaceKind.Frosted
        UiStyle.Liquid -> SurfaceKind.Liquid
        UiStyle.Blur -> SurfaceKind.Blur
        UiStyle.Soft -> SurfaceKind.Soft
    }

    CompositionLocalProvider(LocalPlainLabels provides true) {
    Column(
        Modifier
            .fillMaxSize()
            // Sem contorno nas laterais/topo: o painel vai de borda a borda
            .surface(kind, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), strength = 0.9f, borderWidth = 0.dp)
            .glassTint(Color(0x38101828))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Alça: arrastar para baixo fecha
        Box(
            Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(Unit) {
                    val tracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { tracker.resetTracking() },
                        onVerticalDrag = { change, dy ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            drawer.dragBy(dy)
                            change.consume()
                        },
                        onDragEnd = { drawer.settle(tracker.calculateVelocity().y) },
                        onDragCancel = { drawer.settle(0f) },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(width = 40.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.55f)))
        }

        // Busca + menu (vira a faixa "solte aqui" enquanto um app é arrastado)
        Box {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .glass(RoundedCornerShape(50), strength = 1.2f)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Icon(Icons.Filled.Search, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Buscar apps, contatos, web…", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(Glass.Accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            val first = searchApps(state, query, focusActive).firstOrNull()
                            if (first != null) onOpen(first, Rect()) else SystemActions.webSearch(context, query)
                        }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Close, "Limpar", tint = Color.White,
                        modifier = Modifier.size(22.dp).clip(CircleShape).clickable { onQuery("") },
                    )
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "Mais opções", tint = Color.White) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Ordenar de A a Z") }, leadingIcon = { Icon(Icons.Filled.List, null) },
                        onClick = { menuOpen = false; vm.sortDrawerAlphabetically() },
                    )
                    DropdownMenuItem(
                        text = { Text("Nova aba") }, leadingIcon = { Icon(Icons.Filled.Add, null) },
                        onClick = { menuOpen = false; onEditTab(null) },
                    )
                    DropdownMenuItem(
                        text = { Text("Apps ocultos") }, leadingIcon = { Icon(Icons.Filled.Lock, null) },
                        onClick = { menuOpen = false; onHiddenApps() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (focusActive) "Desligar modo foco" else "Ligar modo foco") },
                        leadingIcon = { Icon(Icons.Filled.Star, null) },
                        onClick = { menuOpen = false; onToggleFocus() },
                    )
                    DropdownMenuItem(
                        text = { Text("Ajustes") }, leadingIcon = { Icon(Icons.Filled.Settings, null) },
                        onClick = { menuOpen = false; onOpenSettings() },
                    )
                }
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            gridDragging && curReorder,
            enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.matchParentSize(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .glass(RoundedCornerShape(50), strength = 1.4f)
                    .border(1.5.dp, Glass.Accent, RoundedCornerShape(50)),
            ) { Text("Solte aqui para pôr na tela inicial", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
        }
        }

        // Abas
        AnimatedVisibility(!searching && tabs.size > 1, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) {
                items(tabs, key = { t -> tabKey(t) }) { t ->
                    val selected = tabKey(t) == tabKey(tab)
                    val bg by animateColorAsState(if (selected) Glass.Accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f), label = "tab")
                    val label = when (t) { Tab.All -> "Todos"; is Tab.Category -> t.name; is Tab.Custom -> t.tab.name }
                    Text(
                        label, color = Color.White, fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(bg)
                            .combinedClickable(
                                onClick = { tab = t; showAllDrawerApps = false },
                                onLongClick = { if (t is Tab.Custom) onEditTab(t.tab) },
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).clickable { onEditTab(null) },
                    ) { Icon(Icons.Filled.Add, "Nova aba", tint = Color.White, modifier = Modifier.size(18.dp)) }
                }
            }
        }

        // Seleção múltipla
        AnimatedVisibility(selection != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            val n = selection?.size ?: 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(20.dp), strength = 1.2f)
                    .padding(horizontal = 8.dp),
            ) {
                IconButton(onClick = onCancelSelection) { Icon(Icons.Filled.Close, "Cancelar", tint = Color.White) }
                Text("$n selecionado${if (n == 1) "" else "s"}", color = Color.White, modifier = Modifier.weight(1f))
                TextButton(onClick = onNewFolderFromSelection, enabled = n > 0) { Text("Pasta", color = Color.White) }
                TextButton(onClick = onMoveSelectionToFolder, enabled = n > 0 && state.folders.isNotEmpty()) {
                    Icon(Icons.Filled.Create, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mover", color = Color.White)
                }
            }
        }

        val onTap: (String, Rect) -> Unit = { id, bounds ->
            if (selection != null && Ids.isApp(id)) onToggleSelect(id) else onOpen(id, bounds)
        }
        val onLong: (String, Rect) -> Unit = { id, b ->
            if (selection != null) { if (Ids.isApp(id)) onToggleSelect(id) } else onItemMenu(id, b)
        }

        // Sugestões (mais usados/recentes)
        AnimatedVisibility(
            !searching && tabKey(tab) == "all" && s.showSuggestions && selection == null && suggestions.size >= 2,
            enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.padding(horizontal = 10.dp)) {
                Text("SUGESTÕES", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, letterSpacing = 1.sp, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp))
                Row(Modifier.fillMaxWidth()) {
                    suggestions.forEach { id ->
                        val rect = remember { arrayOf(Rect()) }
                        Box(
                            Modifier
                                .weight(1f)
                                .onGloballyPositioned { c -> c.boundsInWindow().let { rect[0] = Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) } }
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(onClick = { onTap(id, rect[0]) }, onLongClick = { onLong(id, rect[0]) })
                                .padding(vertical = 6.dp),
                        ) { ItemTile(id, env, drawerTileDp(s, id), s.drawerLabels) }
                    }
                    repeat((s.drawerColumns - suggestions.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                }
                Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.12f)))
            }
        }

        // Grade leve ao abrir: só usa camada Offscreen + degradê quando a gaveta já terminou de abrir
        val drawerSettled by remember { derivedStateOf { drawer.fullyOpen } }
        val gridModifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .onGloballyPositioned { gridTop = it.boundsInWindow().top }
            .graphicsLayer {
                compositingStrategy = if (drawerSettled) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                alpha = (drawer.progress * 1.6f).coerceIn(0f, 1f)
            }
            .then(
                if (drawerSettled) Modifier.drawWithContent {
                    drawContent()
                    val fade = 20.dp.toPx()
                    drawRect(
                        Brush.verticalGradient(0f to Color.Transparent, fade / size.height to Color.Black),
                        blendMode = BlendMode.DstIn,
                    )
                } else Modifier
            )
            .nestedScroll(drawer.nestedScroll)
            .padding(horizontal = 10.dp)

        if (!searching && s.drawerView == "pastas" && tabKey(tab) == "all" && selection == null && tabs.size > 1) {
            TextButton(onClick = { showAllDrawerApps = !showAllDrawerApps }) {
                Text(if (showAllDrawerApps) "Ver pastas" else "Ver todos os apps", color = Glass.Accent)
            }
        }
        if (searching) {
            SearchResults(state, env, query, focusActive, onTap, onLong, gridModifier)
        } else if (s.drawerView == "pastas" && tabKey(tab) != "all" && s.folderLayout != "grade") {
            androidx.compose.runtime.SideEffect { curReorder = false }
            BoxWithConstraints(gridModifier, contentAlignment = Alignment.TopCenter) {
                // Usa IDs completos da gaveta e mantém todos os apps acessíveis em telas menores.
                val requestedRadius = 54.dp * (2.4f * s.folderDistancePct / 100f)
                val availableRadius = ((minOf(maxWidth, maxHeight) - 160.dp) / 2f).coerceAtLeast(0.dp)
                val radius = minOf(requestedRadius, availableRadius)
                val capacity = (2 * Math.PI * radius.value / 80f).toInt()
                val useCircle = s.folderLayout == "circulo" && radius >= 54.dp && tabItems.size <= capacity
                FolderFan(
                    ids = tabItems,
                    layout = if (useCircle) "circulo" else "coluna",
                    distancePct = if (useCircle) (radius.value / (54f * 2.4f) * 100f).toInt().coerceAtLeast(1) else s.folderDistancePct,
                    speedPct = s.folderSpeedPct,
                    tile = 54.dp,
                    maxHeight = maxHeight,
                    env = env,
                    onTap = onTap,
                    onLongPress = onLong,
                    selected = selection,
                    rotatable = useCircle,
                )
            }
        } else if (s.drawerView == "pastas" && tabKey(tab) == "all" && selection == null && !showAllDrawerApps && tabs.size > 1) {
            val folderCardKeys = remember(tabs, state.apps, state.hidden, state.tabs) {
                val byCat = state.apps.values.filter { it.key !in state.hidden }.groupBy { it.category }
                tabs.associate { t ->
                    tabKey(t) to when (t) {
                        Tab.All -> emptyList()
                        is Tab.Category -> (byCat[t.id] ?: emptyList()).sortedBy { it.label.lowercase() }.take(4).map { it.key }
                        is Tab.Custom -> (state.tabs.firstOrNull { it.id == t.tab.id }?.apps ?: emptyList())
                            .filter { it in state.apps && it !in state.hidden }.take(4)
                    }
                }
            }
            DrawerFolderCards(
                tabs = tabs,
                env = env,
                modifier = gridModifier,
                keysOf = { t -> folderCardKeys[tabKey(t)] ?: emptyList() },
                onOpenTab = { t -> tab = t },
            )
        } else {
            val drawerGrid = rememberLazyGridState()
            val isAll = tabKey(tab) == "all"
            val reorderNow = selection == null && isAll
            androidx.compose.runtime.SideEffect { curReorder = reorderNow }
            val items = if (isAll) state.drawer else tabItems
            val indexOf = remember(items) { items.withIndex().associate { it.value to it.index } }
            val cols = s.drawerColumns
            ReorderableGrid(
                items = items,
                columns = cols,
                gridState = drawerGrid,
                reorderEnabled = selection == null && isAll,
                onDragActive = { gridDragging = it },
                modifier = gridModifier,
                verticalSpacing = 18.dp,
                onMove = vm::moveDrawer,
                onDragFinished = vm::commit,
                onTap = onTap,
                onLongPress = onLong,
                canMerge = if (isAll) { d, t -> Ids.isApp(d) && d != t } else null,
                onMerge = onMergeToFolder,
                highlightColor = Glass.Accent,
                detach = if (selection == null) detach else null,
            ) { id, _, _ ->
                Box(
                    Modifier
                        .padding(top = if ((indexOf[id] ?: 0) < cols) 10.dp else 0.dp)
                        .graphicsLayer {
                            // Entrada em cascata ao abrir (zero trabalho durante rolagem normal)
                            val dp = drawer.progress
                            if (dp < 0.999f) {
                                val itemIdx = indexOf[id] ?: 0
                                val idx = itemIdx - drawerGrid.firstVisibleItemIndex
                                val row = (idx / cols).coerceIn(0, 8)
                                val col = itemIdx % cols
                                // Onda na diagonal (linha + coluna) com um leve efeito de mola no fim
                                val d = if (s.drawerWave) row * 0.04f + col * 0.018f else row * 0.035f
                                val local = ((dp - d) / (1f - d)).coerceIn(0f, 1f)
                                val e = if (s.drawerWave) {
                                    val c1 = 1.70158f; val c3 = c1 + 1f; val t = local - 1f
                                    1f + c3 * t * t * t + c1 * t * t
                                } else 1f - (1f - local) * (1f - local) * (1f - local)
                                translationY = (1f - e) * (34f + row * 16f)
                                if (s.drawerWave) { val sc = 0.88f + 0.12f * e; scaleX = sc; scaleY = sc }
                                alpha = local
                            }
                            // Cascata de Ajustes/desbloqueio: cada ícone entra/sai no seu tempo; no desbloqueio cai de cima
                            val ie = introProgress?.value ?: 1f
                            if (ie < 1f) {
                                val io = (indexOf[id] ?: 0).toFloat() / (items.size.coerceAtLeast(1)).toFloat()
                                if (introFall) {
                                    val itemIdx = indexOf[id] ?: 0
                                    val uRow = (itemIdx / cols).coerceIn(0, 12)
                                    val uCol = itemIdx % cols
                                    val drows = ((items.size + cols - 1) / cols).coerceAtLeast(1)
                                    val p = unlockPose(
                                        s.unlockAnim, ie, io,
                                        swPx * (uCol + 0.5f) / cols, shPx * (uRow + 0.5f) / drows,
                                        swPx / 2f, shPx / 2f, swPx, shPx, density.density,
                                    )
                                    translationX += p.dx
                                    translationY += p.dy
                                    scaleX *= p.sc; scaleY *= p.sc
                                    alpha *= p.alpha
                                } else {
                                    val il = ((ie - io * 0.45f) / 0.55f).coerceIn(0f, 1f)
                                    val ieased = 1f - (1f - il) * (1f - il) * (1f - il)
                                    alpha *= il
                                    val isc = 0.85f + 0.15f * ieased
                                    scaleX *= isc; scaleY *= isc
                                }
                            }
                            // Tamanho das pastas na gaveta: escala a pasta inteira (mesmo com o ícone interno)
                            if (Ids.isFolder(id) && s.drawerFolderPct != 100) {
                                val fs = s.drawerFolderPct / 100f
                                scaleX *= fs; scaleY *= fs
                            }
                        }
                ) {
                    ItemTile(
                        id, env, drawerTileDp(s, id), s.drawerLabels,
                        selected = selection?.contains(id) == true,
                        selectionMode = selection != null,
                    )
                }
            }
        }
    }
    }
}

/** Tamanho do ícone na gaveta. O "Tamanho das pastas" é aplicado como escala na célula da pasta. */
private fun drawerTileDp(s: Settings, id: String): androidx.compose.ui.unit.Dp = s.iconSizeDp.dp

private fun searchApps(state: LauncherState, query: String, focusActive: Boolean): List<String> {
    if (query.isBlank()) return emptyList()
    val q = query.norm()
    return state.apps.values
        .filter { it.key !in state.hidden && !(focusActive && it.key in state.settings.focusApps) && it.label.norm().contains(q) }
        .sortedWith(compareBy({ !it.label.norm().startsWith(q) }, { it.label.lowercase() }))
        .map { Ids.app(it.key) }
}

/** Busca universal: apps, calculadora, contatos, ajustes do sistema e web. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SearchResults(
    state: LauncherState,
    env: TileEnv,
    query: String,
    focusActive: Boolean,
    onTap: (String, Rect) -> Unit,
    onLong: (String, Rect) -> Unit,
    modifier: Modifier,
    /** Depois de uma ação (alarme, ligação…): fecha a busca. */
    onDone: () -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val s = state.settings
    val apps = remember(query, state.apps, state.hidden, focusActive) { searchApps(state, query, focusActive) }
    val calc = remember(query) { if (Calculator.looksLikeMath(query)) Calculator.eval(query) else null }
    val settingsHits = remember(query) { SettingsShortcuts.search(query) }
    // Conversões ("10 km em milhas", "15% de 230") e moedas ("100 usd em brl")
    val conv = remember(query) { com.igor.frosthome.data.Converter.convert(query) }
    val fx by produceState<com.igor.frosthome.data.Converter.Result?>(null, query) {
        value = com.igor.frosthome.data.Converter.currencyQuery(query)?.let { (v, a, b) ->
            withContext(Dispatchers.IO) { com.igor.frosthome.data.Converter.currency(context, v, a, b) }
        }
    }
    // Ações ("ligar para…", "alarme 7h", "timer 10 min", "lanterna"…) e atalhos dos apps
    val actions by produceState(emptyList<SpotlightActions.Action>(), query) {
        value = withContext(Dispatchers.IO) { SpotlightActions.parse(context, query) }
    }
    val scHits by produceState(emptyList<Pair<com.igor.frosthome.data.AppInfo, com.igor.frosthome.system.AppShortcut>>(), query) {
        value = if (query.trim().length < 3) emptyList() else withContext(Dispatchers.IO) {
            ShortcutSearch.search(context, state, query.trim())
        }
    }
    var permTick by remember { mutableIntStateOf(0) }
    val askContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permTick++ }
    val contacts by produceState<List<ContactResult>>(emptyList(), query, permTick, s.searchContacts) {
        value = if (s.searchContacts) withContext(Dispatchers.IO) { Contacts.search(context, query) } else emptyList()
    }

    LazyColumn(modifier, contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)) {
        actions.forEach { a ->
            item {
                ResultCard(onClick = { a.run(context); onDone() }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(Glass.Accent.copy(alpha = 0.3f)),
                        ) { GlyphIcon(a.icon, 20.dp) }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(a.title, color = Color.White, fontSize = 15.sp)
                            a.subtitle?.let { Text(it, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
        if (scHits.isNotEmpty()) {
            item { SectionLabel("Atalhos") }
            scHits.forEach { (app, sc) ->
                item {
                    ResultCard(onClick = { com.igor.frosthome.system.Shortcuts.start(context, sc, null); onDone() }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp)) {
                                if (sc.icon != null) androidx.compose.foundation.Image(sc.icon, null, Modifier.size(32.dp))
                                androidx.compose.foundation.Image(app.icon, null, Modifier.size(16.dp).align(Alignment.BottomEnd))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(sc.label, color = Color.White, fontSize = 15.sp)
                                Text(app.label, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
        if (calc != null) {
            item {
                ResultCard(onClick = { clipboard.setText(AnnotatedString(Calculator.format(calc))) }) {
                    Column {
                        Text(query, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                        Text("= ${Calculator.format(calc)}", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light)
                        Text("Toque para copiar", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                    }
                }
            }
        }
        (conv ?: fx)?.let { c ->
            item {
                ResultCard(onClick = { clipboard.setText(AnnotatedString(c.to)) }) {
                    Column {
                        Text(c.from, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                        Text("= ${c.to}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
                        Text(if (c === fx) "Cotação da internet · toque para copiar" else "Toque para copiar", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                    }
                }
            }
        }
        if (apps.isNotEmpty()) {
            item { SectionLabel("Apps") }
            items(apps.chunked(s.drawerColumns), key = { it.first() }) { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    row.forEach { id ->
                        val rect = remember { arrayOf(Rect()) }
                        Box(
                            Modifier
                                .weight(1f)
                                .onGloballyPositioned { c -> c.boundsInWindow().let { rect[0] = Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) } }
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(onClick = { onTap(id, rect[0]) }, onLongClick = { onLong(id, rect[0]) })
                                .padding(vertical = 4.dp),
                        ) { ItemTile(id, env, drawerTileDp(s, id), s.drawerLabels) }
                    }
                    repeat(s.drawerColumns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (s.searchContacts) {
            if (!context.granted(Manifest.permission.READ_CONTACTS)) {
                item {
                    ResultCard(onClick = { askContacts.launch(Manifest.permission.READ_CONTACTS) }) {
                        ResultRow(Icons.Filled.Person, "Permitir buscar nos contatos", null)
                    }
                }
            } else if (contacts.isNotEmpty()) {
                item { SectionLabel("Contatos") }
                items(contacts, key = { "c${it.id}" }) { c ->
                    ResultCard(onClick = { Contacts.open(context, c.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { ResultRow(Icons.Filled.Person, c.name, c.phone) }
                            if (c.phone != null) {
                                IconButton(onClick = { Contacts.call(context, c.phone) }) { Icon(Icons.Filled.Call, "Ligar", tint = Color.White) }
                            }
                        }
                    }
                }
            }
        }
        if (settingsHits.isNotEmpty()) {
            item { SectionLabel("Ajustes do sistema") }
            items(settingsHits, key = { "s${it.action}" }) { st ->
                ResultCard(onClick = { SystemActions.openSettingsAction(context, st.action) }) {
                    ResultRow(Icons.Filled.Settings, st.label, null)
                }
            }
        }
        if (s.searchWeb) {
            item { SectionLabel("Internet") }
            item {
                ResultCard(onClick = { SystemActions.webSearch(context, query) }) {
                    ResultRow(Icons.Filled.Search, "Buscar \"$query\" na web", null)
                }
            }
            item {
                ResultCard(onClick = { SystemActions.playStoreSearch(context, query) }) {
                    ResultRow(Icons.Filled.ShoppingCart, "Buscar \"$query\" na Play Store", null)
                }
            }
        }
        if (apps.isEmpty() && calc == null && settingsHits.isEmpty() && !s.searchWeb) {
            item { Text("Nada encontrado", color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(24.dp)) }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp),
    )
}

@Composable
private fun ResultCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) { content() }
}

@Composable
private fun ResultRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(36.dp).clip(CircleShape).background(Glass.Accent.copy(alpha = 0.3f)),
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = Color.White, fontSize = 15.sp)
            if (subtitle != null) Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}


/** Gaveta em pastas: cada categoria (ou aba) vira um cartão com os primeiros ícones dentro. */
@Composable
private fun DrawerFolderCards(
    tabs: List<Tab>,
    env: TileEnv,
    modifier: Modifier,
    keysOf: (Tab) -> List<String>,
    onOpenTab: (Tab) -> Unit,
) {
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
    ) {
        gridItems(tabs.filter { it != Tab.All }, key = { t -> "f" + tabKeyOf(t) }) { t ->
            val keys = keysOf(t).take(4)
            val name = when (t) { Tab.All -> "Todos"; is Tab.Category -> t.name; is Tab.Custom -> t.tab.name }
            Column(
                Modifier.clickable { onOpenTab(t) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                        .padding(10.dp),
                ) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(2) { r ->
                            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(2) { c ->
                                    val app = keys.getOrNull(r * 2 + c)?.let { env.apps[it] }
                                    Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                        if (app != null) androidx.compose.foundation.Image(app.icon, null, Modifier.fillMaxSize())
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    name,
                    color = Color.White,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
                )
            }
        }
    }
}

private fun tabKeyOf(t: Tab): String = when (t) {
    Tab.All -> "all"
    is Tab.Category -> "c${t.id}"
    is Tab.Custom -> "t${t.tab.id}"
}
