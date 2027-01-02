package com.igor.frosthome.ui

import androidx.compose.material.icons.materialPath
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.derivedStateOf
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.aspectRatio
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.DateRange
import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import com.igor.frosthome.data.withPageIconDp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.igor.frosthome.BuildConfig
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.Actions
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.BadgeStyle
import com.igor.frosthome.data.DockShape
import com.igor.frosthome.data.DockStyle
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.FolderOpenMode
import com.igor.frosthome.data.FolderStyle
import com.igor.frosthome.data.Gesture
import com.igor.frosthome.data.GlassOpacity
import com.igor.frosthome.data.IconPackInfo
import com.igor.frosthome.data.IconPacks
import com.igor.frosthome.data.IconShape
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.LeftPage
import com.igor.frosthome.data.ReturnAnimation
import com.igor.frosthome.data.OpenAnimation
import com.igor.frosthome.data.OpenTint
import com.igor.frosthome.data.TintSchedule
import com.igor.frosthome.data.PageTransition
import com.igor.frosthome.data.Parallax
import com.igor.frosthome.data.ScreenTime
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.ThemeColors
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.data.granted
import com.igor.frosthome.system.NotificationHub
import com.igor.frosthome.system.NotificationStats
import com.igor.frosthome.system.Shortcuts
import com.igor.frosthome.system.SystemActions
import com.igor.frosthome.system.GoogleAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class Page(val title: String) {
    Hub("Ajustes"),
    Appearance("Aparência"),
    Themes("Temas"),
    Wallpaper("Papel de parede"),
    Icons("Ícones"),
    IconPacks("Pacote de ícones"),
    Home("Tela inicial"),
    Widgets("Widgets"),
    Animations("Animações"),
    Drawer("Gaveta e busca"),
    Dock("Dock"),
    Folders("Pastas"),
    Gestures("Gestos"),
    Notifications("Notificações e uso"),
    Privacy("Privacidade e foco"),
    Backup("Backup"),
    Routines("Rotinas"),
    Google("Conta Google"),
    System("Sistema e permissões"),
}

/** Ajustes em tela cheia, Material 3 sólido, organizados por categoria. */
@Composable
fun SettingsScreen(state: LauncherState, vm: LauncherViewModel, onClose: () -> Unit, onOpenPersonalize: () -> Unit = {}) {
    var page by remember { mutableStateOf(Page.Hub) }
    // Posição da rolagem de cada página: ao voltar, a página continua onde você estava
    val pageLists = remember { mutableMapOf<Page, androidx.compose.foundation.lazy.LazyListState>() }
    /** Grupo para destacar ao abrir a página (vindo da busca). */
    var highlight by remember { mutableStateOf<String?>(null) }
    BackHandler {
        highlight = null
        page = when (page) {
            Page.Hub -> { onClose(); Page.Hub }
            Page.IconPacks -> Page.Icons
            else -> Page.Hub
        }
    }

    val view = LocalView.current
    val dark = state.settings.darkMode()
    DisposableEffect(dark) {
        val window = (view.context as? Activity)?.window
        val ctrl = window?.let { WindowCompat.getInsetsController(it, view) }
        ctrl?.isAppearanceLightStatusBars = !dark
        ctrl?.isAppearanceLightNavigationBars = !dark
        onDispose {
            ctrl?.isAppearanceLightStatusBars = false
            ctrl?.isAppearanceLightNavigationBars = false
        }
    }

    SettingsTheme(state.settings) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally(tween(260)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(260)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(160)))
                },
                label = "settings",
            ) { p ->
                val back = { highlight = null; page = if (p == Page.IconPacks) Page.Icons else Page.Hub }
                CompositionLocalProvider(LocalPageList provides pageLists.getOrPut(p) { androidx.compose.foundation.lazy.LazyListState() }) {
                val hl = highlight
                when (p) {
                    // Entrar numa página pelo início começa do topo; voltar dela mantém o Início onde estava
                    Page.Hub -> HubPage(state, vm, onBack = onClose, onOpen = { pg, g -> highlight = g; pageLists.remove(pg); page = pg })
                    Page.Appearance -> SubPage(p.title, back, hl) {
                        group("Personalizar ao vivo") {
                            ActionRow(
                                Icons.Filled.Settings,
                                "Editar tema (estilo iOS · Vidro e Material You)",
                                onClick = onOpenPersonalize,
                            )
                        }
                        appearance(state, vm)
                    }
                    Page.Themes -> SubPage(p.title, back, hl) { themes(state, vm) }
                    Page.Wallpaper -> SubPage(p.title, back, hl) { wallpaper(state, vm) }
                    Page.Widgets -> SubPage(p.title, back, hl) { widgetsPage(state, vm) }
                    Page.Animations -> SubPage(p.title, back, hl) { animations(state, vm) }
                    Page.Icons -> SubPage(p.title, back, hl) { icons(state, vm) { page = Page.IconPacks } }
                    Page.IconPacks -> IconPackPage(state, vm, back)
                    Page.Home -> SubPage(p.title, back, hl) { home(state, vm) }
                    Page.Drawer -> SubPage(p.title, back, hl) { drawer(state, vm) }
                    Page.Dock -> SubPage(p.title, back, hl) { dock(state, vm) }
                    Page.Folders -> SubPage(p.title, back, hl) { folders(state, vm) }
                    Page.Gestures -> SubPage(p.title, back, hl) { gestures(state, vm) }
                    Page.Notifications -> NotificationsPage(state, vm, back)
                    Page.Privacy -> SubPage(p.title, back, hl) { privacy(state, vm) }
                    Page.Backup -> SubPage(p.title, back, hl) { backup(state, vm) }
                    Page.Routines -> SubPage(p.title, back, hl) { routines(state, vm) }
                    Page.Google -> SubPage(p.title, back, hl) { google(state, vm) }
                    Page.System -> SubPage(p.title, back, hl) { system(state, vm) }
                }
                }
            }
        }
    }
}

// ===================== estrutura =====================

private class SectionScope(val highlight: String? = null) {
    val items = mutableListOf<@Composable () -> Unit>()
    val titles = mutableListOf<String?>()
    fun group(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
        val flash = title != null && title == highlight
        titles.add(title)
        items.add { Group(title, flash, content) }
    }
    fun custom(content: @Composable () -> Unit) { titles.add(null); items.add(content) }
    /** Conteúdo fixo no alto da página (não rola junto). Recebe se a lista já rolou. */
    var pinned: (@Composable (Boolean) -> Unit)? = null
}

/**
 * Página no estilo One UI: título grande no alto (fácil de alcançar com o polegar),
 * que encolhe para a barra de cima ao rolar.
 */
@Composable
private fun SubPage(title: String, onBack: () -> Unit, highlight: String? = null, build: SectionScope.() -> Unit) {
    val scope = SectionScope(highlight).apply(build)
    val intro = PageIntros[title]
    val listState = LocalPageList.current ?: rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemScrollOffset + listState.firstVisibleItemIndex * 100000 }.collect { Backdrop.bump() }
    }
    // Veio da busca: rola até o grupo
    LaunchedEffect(highlight) {
        val i = scope.titles.indexOf(highlight)
        if (highlight != null && i >= 0) {
            delay(280)
            listState.animateScrollToItem(i, scrollOffset = -40)
        }
    }
    CollapsingPage(title, onBack, listState, header = intro?.let { { IntroCard(it) } }, pinned = scope.pinned) {
        items(scope.items.size) { i -> scope.items[i]() }
    }
}

/**
 * Página dos ajustes: cabeçalho compacto (voltar + título + subtítulo) que fica fixo no alto
 * e ganha fundo quando a lista rola por baixo.
 */
@Composable
private fun CollapsingPage(
    title: String,
    onBack: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    subtitle: String? = null,
    header: (@Composable () -> Unit)? = null,
    pinned: (@Composable (Boolean) -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 } }
    val barBg by animateColorAsState(
        if (scrolled) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        tween(220), label = "bar",
    )
    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(barBg)
                .statusBarsPadding()
                .padding(start = 4.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Voltar") }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // Prévia fixa: fica sempre à vista enquanto você mexe nos ajustes de baixo
        if (pinned != null) Box(Modifier.fillMaxWidth().background(barBg)) { pinned(scrolled) }
        LazyColumn(Modifier.fillMaxSize().wrapContentWidth().widthIn(max = 720.dp).fillMaxWidth(), state = listState, contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)) {
            if (header != null) item { header() }
            content()
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Voltar") }
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp))
    }
}

@Composable
private fun Group(title: String?, flash: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    // Destaque rápido quando a busca trouxe você até aqui
    val glow = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(flash) {
        if (flash) {
            delay(500)
            repeat(2) {
                glow.animateTo(1f, tween(260)); glow.animateTo(0f, tween(420))
            }
        }
    }
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        if (title != null) {
            Text(
                title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 18.dp, top = 12.dp, bottom = 8.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(2.dp, accent.copy(alpha = glow.value * 0.8f), RoundedCornerShape(26.dp))
                .padding(vertical = 6.dp),
            content = content,
        )
    }
}

// ===================== página principal =====================

private data class Category(val page: Page, val icon: ImageVector, val color: Color, val subtitle: String, val value: String? = null)

/** Ícones desenhados (o pacote básico de ícones não tem grade, dock e pasta). */
private object NimbusIcons {
    val Grid: ImageVector = androidx.compose.material.icons.materialIcon("NimbusGrid") {
        materialPath {
            moveTo(3f, 3f); lineTo(10.5f, 3f); lineTo(10.5f, 10.5f); lineTo(3f, 10.5f); close()
            moveTo(13.5f, 3f); lineTo(21f, 3f); lineTo(21f, 10.5f); lineTo(13.5f, 10.5f); close()
            moveTo(3f, 13.5f); lineTo(10.5f, 13.5f); lineTo(10.5f, 21f); lineTo(3f, 21f); close()
            moveTo(17.25f, 12.5f); lineTo(21.5f, 17.25f); lineTo(17.25f, 22f); lineTo(13f, 17.25f); close()
        }
    }
    val Apps: ImageVector = androidx.compose.material.icons.materialIcon("NimbusApps") {
        materialPath {
            for (r in 0..2) for (c in 0..2) {
                val x = 4f + c * 6.5f; val y = 4f + r * 6.5f
                moveTo(x, y); lineTo(x + 3.5f, y); lineTo(x + 3.5f, y + 3.5f); lineTo(x, y + 3.5f); close()
            }
        }
    }
    val Dock: ImageVector = androidx.compose.material.icons.materialIcon("NimbusDock") {
        materialPath {
            moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 15f); lineTo(3f, 15f); close()
            moveTo(5f, 17f); lineTo(19f, 17f); lineTo(19f, 20f); lineTo(5f, 20f); close()
        }
    }
    val Folder: ImageVector = androidx.compose.material.icons.materialIcon("NimbusFolder") {
        materialPath {
            moveTo(3f, 5f); lineTo(10f, 5f); lineTo(12f, 7.5f); lineTo(21f, 7.5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
        }
    }
    val Cloud: ImageVector = androidx.compose.material.icons.materialIcon("NimbusCloud") {
        materialPath {
            moveTo(7f, 19f)
            curveTo(3.5f, 19f, 2.5f, 14.5f, 5.5f, 13.2f)
            curveTo(5.5f, 9.5f, 9.5f, 7.5f, 12.3f, 9.6f)
            curveTo(14f, 6.2f, 19.5f, 7f, 19.2f, 11.6f)
            curveTo(22.5f, 12.4f, 22f, 19f, 18f, 19f)
            close()
        }
    }
}

@Composable
private fun HubPage(state: LauncherState, vm: LauncherViewModel, onBack: () -> Unit, onOpen: (Page, String?) -> Unit) {
    val s = state.settings
    val context = LocalContext.current
    val packName = remember(s.iconPack) {
        if (s.iconPack.isEmpty()) "Padrão"
        else runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(s.iconPack, 0)).toString() }.getOrDefault("Pacote")
    }
    val activeGestures = Gesture.entries.count { s.gesture(it) != "none" }
    val widgetCount = state.home.count { it.id.startsWith("w:") || it.id.startsWith("c:") || it.id.startsWith("s:") } + s.todayWidgets.count { !it.startsWith("t:") && !it.startsWith("a:") }
    val sections = listOf(
        "Visual" to listOf(
            Category(Page.Appearance, Icons.Filled.Star, Color(0xFF5B7CFA), "Estilo do vidro, cores e tom por horário", s.uiStyle.label),
            Category(Page.Themes, Icons.Filled.Favorite, Color(0xFFE8559B), "Temas prontos e os que você salvar", null),
            Category(Page.Wallpaper, Icons.Filled.Place, Color(0xFF1FA2B8), "Paisagem viva, profundidade, fundo do vidro", if (s.liveWallpaper) "Paisagem viva" else null),
            Category(Page.Icons, NimbusIcons.Grid, Color(0xFFF2557A), "Pacote, formato, tamanho e nomes", "$packName • ${s.iconShape.label.substringBefore(" ")}"),
            Category(Page.Widgets, Icons.Filled.AddCircle, Color(0xFF3FB950), "Formato, fundo, espaço, 3D, KWGT", "$widgetCount em uso"),
            Category(Page.Animations, Icons.Filled.PlayArrow, Color(0xFFB86BFF), "Abrir e fechar apps, movimento, modo leve", s.openAnimation.label.substringBefore(" ")),
        ),
        "Telas" to listOf(
            Category(Page.Home, Icons.Filled.Home, Color(0xFF1DB386), "Grade, páginas, página Hoje, relógio", "Grade ${s.homeColumns}×${s.homeRows}"),
            Category(Page.Drawer, NimbusIcons.Apps, Color(0xFFFF8A2B), "Abas, sugestões, arrastar, busca", "${s.drawerColumns} colunas"),
            Category(Page.Dock, NimbusIcons.Dock, Color(0xFF2E9BF0), "Estilo, formato, altura e posição", "${state.dock.size} ícones"),
            Category(Page.Folders, NimbusIcons.Folder, Color(0xFF9B6BFF), "Como abrem, tamanho, ordem A–Z", "${s.folderColumns} colunas"),
        ),
        "Comportamento" to listOf(
            Category(Page.Gestures, Icons.Filled.ThumbUp, Color(0xFFF2B01E), "Toque duplo, deslizes, pinça, uma mão", "$activeGestures ativos"),
            Category(Page.Notifications, Icons.Filled.Notifications, Color(0xFFFF6150), "Contadores com prévia, estatísticas, uso", s.badgeStyle.label),
            Category(Page.Routines, Icons.Filled.DateRange, Color(0xFFE0712B), "A tela muda sozinha por horário", "${s.routines.count { it.enabled }} ativas"),
            Category(Page.Privacy, Icons.Filled.Lock, Color(0xFF14B3A6), "Apps ocultos, protegidos e modo foco", "${state.hidden.size} ocultos"),
        ),
        "Conta e sistema" to listOf(
            Category(Page.Google, Icons.Filled.AccountCircle, Color(0xFF4285F4), "Entrar, Drive, Gmail", if (s.googleEmail.isNotEmpty()) "Conectado" else null),
            Category(Page.Backup, NimbusIcons.Cloud, Color(0xFF6D7DF2), "Backup automático, exportar e importar", if (s.autoBackup || s.googleDrive) "Automático" else "Manual"),
            Category(Page.System, Icons.Filled.Build, Color(0xFF7D8696), "Bateria, launcher padrão, permissões, erros", "Economia: ${s.ecoMode.label.lowercase()}"),
        ),
    )
    val groups = sections.map { it.second }
    var query by remember { mutableStateOf("") }
    val results = remember(query) {
        val q = query.trim().norm()
        if (q.isEmpty()) emptyList()
        else {
            val words = q.split(" ").filter { it.isNotBlank() }
            (SettingsIndex + Page.entries.filter { it != Page.Hub }.map { SearchEntry(it.title, it, null) })
                .filter { e ->
                    val hay = (e.label + " " + e.page.title + " " + (e.group ?: "")).norm()
                    words.all { it in hay }
                }
                .sortedBy { if (it.label.norm().startsWith(q)) 0 else 1 }
                .take(30)
        }
    }
    val listState = LocalPageList.current ?: rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemScrollOffset + listState.firstVisibleItemIndex * 100000 }.collect { Backdrop.bump() }
    }
    CollapsingPage(
        title = "Ajustes",
        onBack = onBack,
        listState = listState,
        subtitle = "Nimbus ${BuildConfig.VERSION_NAME}",
        header = {
            Column(Modifier.padding(horizontal = 14.dp)) {
                PreviewCard(state, onBackup = { onOpen(Page.Backup, null) })
                Spacer(Modifier.height(14.dp))
                SearchPill(query, suggestions = listOf("Grade", "Gestos", "Ocultar apps")) { query = it }
                Spacer(Modifier.height(12.dp))
                AccountCard(s) { onOpen(Page.Google, null) }
            }
        },
    ) {
        if (query.isNotBlank()) {
            item {
                Group(if (results.isEmpty()) "Nada encontrado" else "${results.size} resultados") {
                    results.forEach { e ->
                        val cat = groups.flatten().firstOrNull { it.page == e.page }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(if (e.page == Page.IconPacks) Page.Icons else e.page, e.group) }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                        ) {
                            CategoryIcon(cat?.icon ?: Icons.Filled.Settings, cat?.color ?: Color(0xFF7D8696), 34.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    listOfNotNull(e.page.title, e.group?.takeIf { it != e.label }).joinToString(" › "),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item { QuickStyle(s, vm) }
            items(sections.size) { gi ->
                Group(sections[gi].first) { sections[gi].second.forEach { c -> CategoryRow(c) { onOpen(c.page, null) } } }
            }
        }
    }
}

/** Cartão do alto: miniatura da tela (papel de parede + dock) com Reiniciar e Backup. */
@Composable
private fun PreviewCard(state: LauncherState, onBackup: () -> Unit) {
    val context = LocalContext.current
    val s = state.settings
    val thumb by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, s.liveWallpaper, s.liveScene, s.liveSeed) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                if (s.liveWallpaper) com.igor.frosthome.data.LiveWallpaper.preview(s).asImageBitmap()
                else {
                    @Suppress("MissingPermission")
                    val d = android.app.WallpaperManager.getInstance(context).drawable
                    d?.let { it.toBitmap(240, 240 * it.intrinsicHeight.coerceAtLeast(1) / it.intrinsicWidth.coerceAtLeast(1)) }?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            Modifier
                .width(110.dp)
                .height(112.dp)
                .clip(RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF4B7BB5), Color(0xFF1B2F4F)))),
        ) {
            thumb?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            // Mini dock
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.3f))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                repeat(state.dock.size.coerceIn(1, 5)) {
                    Box(Modifier.size(11.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.9f)))
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Pré-visualização", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { restartLauncher(context) }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Reiniciar")
                }
                OutlinedButton(onClick = onBackup, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Icon(NimbusIcons.Cloud, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Backup")
                }
            }
        }
    }
}

/** Fecha e reabre a launcher (útil depois de mudar muita coisa). */
private fun restartLauncher(context: android.content.Context) {
    val home = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME)
        .setPackage(context.packageName).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
    val pi = android.app.PendingIntent.getActivity(context, 7, home, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_CANCEL_CURRENT)
    runCatching {
        context.getSystemService(android.app.AlarmManager::class.java)
            ?.set(android.app.AlarmManager.RTC, System.currentTimeMillis() + 300, pi)
    }
    (context as? android.app.Activity)?.finishAffinity()
    android.os.Process.killProcess(android.os.Process.myPid())
}

/** Estilo rápido: os três estilos com mini prévia + intensidade do vidro. */
@Composable
private fun QuickStyle(s: Settings, vm: LauncherViewModel) {
    Group("Estilo rápido") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            UiStyle.entries.forEach { u ->
                val sel = s.uiStyle == u
                val shape = RoundedCornerShape(16.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(shape)
                        .background(if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent)
                        .border(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, shape)
                        .clickable { vm.updateSettings { it.copy(uiStyle = u) } }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    // Mini amostra do estilo
                    Box(
                        Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(
                            when (u) {
                                UiStyle.Glass -> Brush.verticalGradient(listOf(Color(0xFF9AA3AE), Color(0xFF5E6670)))
                                UiStyle.Liquid -> Brush.linearGradient(listOf(Color(0xFF9FD3FF), Color(0xFF3D7BD9), Color(0xFFE6F3FF)))
                                UiStyle.Blur -> Brush.radialGradient(listOf(Color(0xFFB0B4BC), Color(0x00B0B4BC)))
                                UiStyle.Soft -> Brush.verticalGradient(listOf(Color(0xFFDDE6F2), Color(0xFF8795AA)))
                            }
                        )
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(u.label, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Text("Intensidade: ${s.blurDensity}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            var v by remember(s.blurDensity) { mutableStateOf(s.blurDensity.toFloat()) }
            Slider(
                value = v, onValueChange = { v = it }, valueRange = 0f..100f,
                onValueChangeFinished = { vm.updateSettings { it.copy(blurDensity = v.roundToInt()) } },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SearchPill(value: String, suggestions: List<String> = emptyList(), onChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(30.dp))
            .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = if (suggestions.isNotEmpty() && value.isEmpty()) 12.dp else 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                if (value.isEmpty()) Text("Buscar nos ajustes", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                androidx.compose.foundation.text.BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focus.clearFocus() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Close, "Limpar") }
        }
        if (suggestions.isNotEmpty() && value.isEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 38.dp)) {
                suggestions.forEach { sg ->
                    Text(
                        sg, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onChange(sg) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/** Cartão da conta: sincronizado (com OK verde), conectado ou entrar. */
@Composable
private fun AccountCard(s: Settings, onClick: () -> Unit) {
    val context = LocalContext.current
    val logged = s.googleEmail.isNotEmpty()
    val synced = logged && s.googleDrive
    val last = remember(synced) { if (synced) GoogleAccount.lastDriveBackup(context) else 0L }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box {
            if (logged) GoogleAvatar(s.googleName.ifBlank { s.googleEmail }, 52.dp)
            else CategoryIcon(Icons.Filled.AccountCircle, Color(0xFF4285F4), 52.dp)
            if (synced) Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape).background(Color(0xFF2E9E57))
                    .border(2.dp, MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            ) { Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                when { synced -> "Sincronizado com Google"; logged -> s.googleName.ifBlank { "Conta Google" }; else -> "Entrar com Google" },
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            )
            Text(
                when {
                    synced -> "Backup ativo" + if (last > 0) " • " + backupWhen(last) else ""
                    logged -> s.googleEmail
                    else -> "Backup no Drive, foto no Hoje e Gmail"
                },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (synced) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1F4D33)).padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(NimbusIcons.Cloud, null, tint = Color(0xFF6EE7A8), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("OK", color = Color(0xFF6EE7A8), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.width(8.dp))
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun backupWhen(t: Long): String {
    val day = java.util.Calendar.getInstance().apply { timeInMillis = t }.get(java.util.Calendar.DAY_OF_YEAR)
    val today = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
    val hm = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(t))
    return when (today - day) { 0 -> "Hoje às $hm"; 1 -> "Ontem às $hm"; else -> SimpleDateFormat("dd/MM", Locale("pt", "BR")).format(Date(t)) + " às $hm" }
}

/** Ícone colorido em "squircle", estilo One UI. */
@Composable
@Suppress("UNUSED_PARAMETER")
private fun CategoryIcon(icon: ImageVector, color: Color, size: androidx.compose.ui.unit.Dp) {
    // Um tom só (o do tema) em todas as categorias, como no Pixel — sem arco-íris
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(MaterialTheme.colorScheme.primaryContainer),
    ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(size * 0.55f)) }
}

@Composable
private fun CategoryRow(c: Category, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        CategoryIcon(c.icon, c.color, 46.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(c.page.title, style = MaterialTheme.typography.titleMedium)
            Text(c.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (c.value != null) {
            Text(
                c.value, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


// ===================== páginas novas =====================

private fun SectionScope.widgetsPage(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    custom { WidgetLookPreview(s) }
    group("Formato e fundo") {
        SliderRow("Arredondamento dos widgets", "${s.widgetCorner} dp", s.widgetCorner.toFloat(), 0f..48f) { v ->
            vm.updateSettings { it.copy(widgetCorner = v.roundToInt()) }
        }
        SwitchRow(
            "Fundo de vidro nos widgets de outros apps",
            "Bom para KWGT e widgets transparentes: o fundo acompanha o tamanho do widget",
            s.widgetBackdrop,
        ) { b -> vm.updateSettings { it.copy(widgetBackdrop = b) } }
    }
    group("Tamanho e espaço") {
        SliderRow("Espaço em volta dos widgets", "${s.widgetGap} dp", s.widgetGap.toFloat(), 0f..16f) { v ->
            vm.updateSettings { it.copy(widgetGap = v.roundToInt()) }
        }
        SwitchRow("Manter proporção dos widgets", "Desligado, o widget de outro app ocupa toda a altura que você der a ele", s.widgetKeepRatio) { b ->
            vm.updateSettings { it.copy(widgetKeepRatio = b) }
        }
    }
    group("Movimento") {
        SwitchRow("Widgets em 3D", "Os widgets giram de leve ao inclinar o celular", s.widget3d) { b ->
            vm.updateSettings { it.copy(widget3d = b) }
        }
    }
    group("Como usar") {
        Hint("Adicionar: segure um espaço vazio da tela inicial → Adicionar widget.")
        Hint("Empilhar: segure um widget → Empilhar outro widget. Deslize na pilha para trocar.")
        Hint("Página Hoje: role até o fim → + Adicionar widget.")
    }
}

/** Prévia de dois widgets com o arredondamento e o espaço escolhidos. */
@Composable
private fun WidgetLookPreview(s: Settings) {
    PreviewBackground(Modifier.height(150.dp)) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = (6 + s.widgetGap).dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy((s.widgetGap * 2).dp),
        ) {
            repeat(2) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(s.widgetCorner.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(s.widgetCorner.dp))
                        .padding(14.dp),
                ) {
                    Column {
                        Text(if (i == 0) "Nublado" else "2026", color = Color.White, fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        Text(if (i == 0) "21°" else "94%", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                    }
                }
            }
        }
    }
}

private fun SectionScope.animations(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Ao abrir um app") {
        ChoiceRow("Animação", null) {
            OpenAnimation.entries.forEach { o -> Chip(s.openAnimation == o, o.label) { vm.updateSettings { it.copy(openAnimation = o) } } }
        }
        if (s.openAnimation == OpenAnimation.Liquid) {
            ChoiceRow("Cor do desfoque ao abrir", null) {
                OpenTint.entries.forEach { t -> Chip(s.openTint == t, t.label) { vm.updateSettings { it.copy(openTint = t) } } }
            }
            SliderRow("Densidade do desfoque", "${s.openDensity}%", s.openDensity.toFloat(), 0f..100f) { v ->
                vm.updateSettings { it.copy(openDensity = v.roundToInt()) }
            }
        }
    }
    group("Ao voltar para a tela inicial") {
        ChoiceRow("Animação", "\"Voltar ao ícone\": a janela encolhe até o ícone do app que você abriu") {
            ReturnAnimation.entries.forEach { r -> Chip(s.returnAnimation == r, r.label) { vm.updateSettings { it.copy(returnAnimation = r) } } }
        }
        }
    group("Velocidade") {
        ChoiceRow("Velocidade das animações", "Vale para abrir e fechar apps. Rápida deixa a launcher mais ágil") {
            com.igor.frosthome.data.AnimSpeed.entries.forEach { k -> Chip(s.animSpeed == k, k.label) { vm.updateSettings { it.copy(animSpeed = k) } } }
        }
    }
    group("Movimento na tela") {
        SwitchRow("Rebote", "Ícones, pastas e a volta para a tela inicial quicam de leve (estilo HyperOS)", s.bouncy) { b ->
            vm.updateSettings { it.copy(bouncy = b) }
        }
        ChoiceRow("Efeito ao tocar", "Como o ícone reage ao toque: mais macio, normal ou mais forte") {
            listOf("suave" to "Suave", "normal" to "Normal", "forte" to "Forte").forEach { (k, label) ->
                Chip(s.pressFeel == k, label) { vm.updateSettings { it.copy(pressFeel = k) } }
            }
        }

        SwitchRow("Ícones entram em cascata", "Ao voltar de um app, cada ícone \"respira\" com um leve elástico", s.cascadeIcons) { b ->
            vm.updateSettings { it.copy(cascadeIcons = b) }
        }
        ChoiceRow("Animação de desbloqueio", "Como os ícones e widgets aparecem ao desbloquear o celular") {
            UnlockAnim.options.forEach { (k, label) -> Chip(s.unlockAnim == k, label) { vm.updateSettings { it.copy(unlockAnim = k) } } }
        }
        SliderRow("Duração do desbloqueio", "${s.unlockMs} ms", s.unlockMs.toFloat(), 400f..1400f) { v -> vm.updateSettings { it.copy(unlockMs = v.roundToInt()) } }
        SwitchRow("Gaveta em onda", "Os ícones sobem em onda com efeito de mola ao abrir a gaveta", s.drawerWave) { b ->
            vm.updateSettings { it.copy(drawerWave = b) }
        }
        SwitchRow("Brilho no toque", "Uma luz acompanha o dedo no dock e nas pastas", s.touchGlow) { b ->
            vm.updateSettings { it.copy(touchGlow = b) }
        }
        SwitchRow("Ícones em onda ao trocar de página", "Os ícones acompanham o dedo com um leve atraso", s.pageIconMotion) { b ->
            vm.updateSettings { it.copy(pageIconMotion = b) }
        }
        SwitchRow("Pastas abrem em leque", "Os apps da pasta aparecem um depois do outro, com mola", s.folderStagger) { b ->
            vm.updateSettings { it.copy(folderStagger = b) }
        }
        SwitchRow("Ícone com peso ao arrastar", "Inclina para o lado conforme a velocidade do dedo", s.dragTilt) { b ->
            vm.updateSettings { it.copy(dragTilt = b) }
        }
        SwitchRow("Ícone balança com notificação", "Dá uma balançada quando chega notificação nova", s.notifWiggle) { b ->
            vm.updateSettings { it.copy(notifWiggle = b) }
        }
    }
    group("Desempenho") {
        Hint("Desliga de uma vez os efeitos mais pesados. Dá para religar um por um acima.")
        NavRow("Modo leve", "Desliga cascata, onda, 3D, brilho, reação ao toque e dispersão de cor") {
            vm.updateSettings {
                it.copy(
                    cascadeIcons = false, drawerWave = false, widget3d = false, touchGlow = false, pageIconMotion = false,
                    liquidTouch = false, liquidDispersion = 0, badgePulse = false,
                    folderStagger = false, dragTilt = false, notifWiggle = false,
                )
            }
        }
        NavRow("Efeitos completos", "Liga de novo todas as animações e efeitos") {
            vm.updateSettings {
                it.copy(
                    cascadeIcons = true, drawerWave = true, widget3d = true, touchGlow = true, pageIconMotion = true,
                    folderStagger = true, dragTilt = true, notifWiggle = true,
                    liquidTouch = true, liquidDispersion = if (it.liquidDispersion == 0) 25 else it.liquidDispersion,
                )
            }
        }
    }
}

private fun SectionScope.themes(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Prontos") {
        Hint("Toque para aplicar. Muda só o visual: páginas, apps e pastas continuam iguais.")
        ThemePresets.forEach { t ->
            NavRow(t.name, t.description) { vm.updateSettings(t.apply) }
        }
    }
    group("Seus temas") {
        val context = LocalContext.current
        var tick by remember { mutableIntStateOf(0) }
        val saved = remember(tick) { com.igor.frosthome.data.SavedThemes.list(context) }
        var naming by remember { mutableStateOf(false) }
        NavRow("Salvar o visual atual como tema", "Estilo, cores, vidro, ícones, dock, contadores…") { naming = true }
        if (saved.isEmpty()) Hint("Nenhum tema salvo ainda.")
        saved.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(end = 8.dp)) {
                Box(Modifier.weight(1f)) {
                    NavRow(t.name, "Salvo em " + SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(t.time))) {
                        val ok = vm.import(t.json)
                        Toast.makeText(context, if (ok) "Tema \"${t.name}\" aplicado" else "Não foi possível aplicar", Toast.LENGTH_SHORT).show()
                    }
                }
                IconButton(onClick = { com.igor.frosthome.data.SavedThemes.delete(context, t.name); tick++ }) {
                    Icon(Icons.Filled.Delete, "Apagar tema")
                }
            }
        }
        if (naming) {
            var name by remember { mutableStateOf("Meu tema ${saved.size + 1}") }
            AlertDialog(
                onDismissRequest = { naming = false },
                title = { Text("Nome do tema") },
                text = { OutlinedTextField(name, { name = it }, singleLine = true) },
                confirmButton = {
                    TextButton(onClick = {
                        com.igor.frosthome.data.SavedThemes.save(context, name.ifBlank { "Tema" }, vm.export(full = false))
                        naming = false; tick++
                        Toast.makeText(context, "Tema salvo", Toast.LENGTH_SHORT).show()
                    }) { Text("Salvar") }
                },
                dismissButton = { TextButton(onClick = { naming = false }) { Text("Cancelar") } },
            )
        }
        Hint("Para mandar um tema para alguém: Backup → Exportar tema.")
    }
}

/** Temas prontos: só mexem no visual. */
private class ThemePreset(val name: String, val description: String, val apply: (Settings) -> Settings)

private val ThemePresets = listOf(
    ThemePreset("Cristal", "Liquid Glass limpo, com bastante refração") {
        it.copy(uiStyle = UiStyle.Liquid, dockStyle = DockStyle.Glass, liquidRefraction = 75, liquidFrost = 0, liquidHighlight = 85, liquidTint = 5, liquidDispersion = 35, glassOpacity = GlassOpacity.High)
    },
    ThemePreset("Gelo", "Liquid Glass levemente fosco, cantos bem redondos") {
        it.copy(uiStyle = UiStyle.Liquid, dockStyle = DockStyle.Glass, liquidRefraction = 60, liquidFrost = 45, liquidHighlight = 70, liquidTint = 12, liquidDispersion = 20, widgetCorner = 32, dockCorner = 36)
    },
    ThemePreset("Vidro fosco", "Painéis leitosos, clássico e leve na bateria") {
        it.copy(uiStyle = UiStyle.Glass, dockStyle = DockStyle.Glass, blurTint = OpenTint.Light, glassOpacity = GlassOpacity.Medium, blur = true)
    },
    ThemePreset("Noite", "Vidro escuro e discreto") {
        it.copy(uiStyle = UiStyle.Glass, dockStyle = DockStyle.Glass, blurTint = OpenTint.Dark, tintSchedule = TintSchedule.Manual, glassOpacity = GlassOpacity.Low, badgeColor = com.igor.frosthome.data.BadgeColor.Glass)
    },
    ThemePreset("Suave", "Vidro suave: fundo desfocado sem distorcer, borda com brilho") {
        it.copy(uiStyle = UiStyle.Soft, dockStyle = DockStyle.Glass, softBlur = 50, softGlow = 60)
    },
    ThemePreset("Desfoque", "Papel de parede desfocado atrás de tudo") {
        it.copy(uiStyle = UiStyle.Blur, dockStyle = DockStyle.Glass, blur = true)
    },
    ThemePreset("Minimalista", "Sem nomes na tela inicial, dock transparente, contador em ponto") {
        it.copy(showLabels = false, dockLabels = false, dockStyle = DockStyle.Transparent, badgeStyle = BadgeStyle.Dot, showPageDots = false)
    },
)

/** Três pastas de exemplo com o tamanho, o fundo e o jeito escolhidos. */
@Composable
private fun FolderLookPreview(state: LauncherState) {
    val s = state.settings
    val keys = state.apps.values.sortedBy { it.label }.map { it.key }
    val samples = listOf(
        Folder("p1", "Social", s.defaultFolderShape, s.defaultFolderStyle, keys.take(9)),
        Folder("p2", "Jogos", s.defaultFolderShape, s.defaultFolderStyle, keys.drop(9).take(9)),
        Folder("p3", "Fotos", s.defaultFolderShape, s.defaultFolderStyle, keys.drop(18).take(9)),
    )
    val env = TileEnv(state.apps, samples.associateBy { it.id }, emptyMap(), BadgeStyle.Off, folderNames = s.folderNames, folderScale = s.folderIconScale / 100f, folderBg = s.folderBg)
    PreviewBackground(Modifier.height(130.dp)) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            samples.forEach { f ->
                Box(Modifier.width(84.dp)) { ItemTile("f:" + f.id, env, 56.dp, showLabel = s.showLabels) }
            }
        }
    }
}

/** Escolha do modo (Claro, Escuro, AMOLED, sistema) com miniaturas, mais o Material You. */
@Composable
private fun ThemeModePicker(s: Settings, vm: LauncherViewModel) {
    Column {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            com.igor.frosthome.data.AppTheme.entries.forEach { m ->
                val sel = s.appTheme == m
                val (bg, card, text) = when (m) {
                    com.igor.frosthome.data.AppTheme.Light -> Triple(Color(0xFFF4F6FB), Color.White, Color(0xFF1A1C20))
                    com.igor.frosthome.data.AppTheme.Dark -> Triple(Color(0xFF15181E), Color(0xFF232833), Color(0xFFE6E8EE))
                    com.igor.frosthome.data.AppTheme.Amoled -> Triple(Color.Black, Color(0xFF121212), Color(0xFFE6E8EE))
                    com.igor.frosthome.data.AppTheme.System -> Triple(Color(0xFF8A8F99), Color(0xFFF4F6FB), Color(0xFF1A1C20))
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { vm.updateSettings { it.copy(appTheme = m) } }
                        .padding(4.dp),
                ) {
                    Box(
                        Modifier
                            .size(width = 74.dp, height = 104.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .background(
                                if (m == com.igor.frosthome.data.AppTheme.System)
                                    Brush.linearGradient(0.5f to Color(0xFFF4F6FB), 0.5f to Color(0xFF15181E))
                                else Brush.linearGradient(listOf(bg, bg))
                            )
                            .padding(8.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(text.copy(alpha = 0.8f)))
                            repeat(3) {
                                Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(5.dp)).background(card))
                            }
                            Box(Modifier.size(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(m.label.replace("Igual ao sistema", "Sistema"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        SwitchRow(
            "Material You",
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Cores tiradas do seu papel de parede" else "Precisa de Android 12+",
            s.themeColors == ThemeColors.MaterialYou,
            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        ) { b -> vm.updateSettings { it.copy(themeColors = if (b) ThemeColors.MaterialYou else ThemeColors.Blue) } }
        Hint("Vale para os Ajustes, menus e janelas. Os painéis de vidro da tela inicial têm o tom próprio (logo abaixo).")
    }
}

/** Rolagem guardada da página atual dos Ajustes. */
private val LocalPageList = androidx.compose.runtime.compositionLocalOf<androidx.compose.foundation.lazy.LazyListState?> { null }

/** Descrição no topo de cada página dos Ajustes. */
private class Intro(val icon: ImageVector, val color: Color, val text: String)

private val PageIntros = mapOf(
    "Aparência" to Intro(Icons.Filled.Star, Color(0xFF5B7CFA), "O estilo dos painéis (Vidro fosco, Liquid Glass ou Desfoque), as cores e o tom do vidro."),
    "Temas" to Intro(Icons.Filled.Favorite, Color(0xFFE8559B), "Troque todo o visual de uma vez com um tema pronto ou salve o seu para usar depois."),
    "Papel de parede" to Intro(Icons.Filled.Place, Color(0xFF1FA2B8), "Paisagem viva do Nimbus, profundidade ao inclinar e o fundo que o vidro usa."),
    "Ícones" to Intro(NimbusIcons.Grid, Color(0xFFF2557A), "Pacote, formato, tamanho e nomes dos ícones."),
    "Tela inicial" to Intro(Icons.Filled.Home, Color(0xFF1DB386), "Grade, páginas, o que fica à esquerda e o relógio."),
    "Widgets" to Intro(Icons.Filled.AddCircle, Color(0xFF3FB950), "Formato, fundo, espaço e movimento de todos os widgets, inclusive KWGT."),
    "Animações" to Intro(Icons.Filled.PlayArrow, Color(0xFFB86BFF), "Como os apps abrem e fecham, os movimentos da tela e o modo leve."),
    "Gaveta e busca" to Intro(NimbusIcons.Apps, Color(0xFFFF8A2B), "Colunas, abas, sugestões, arrastar para a tela inicial e o que a busca encontra."),
    "Dock" to Intro(NimbusIcons.Dock, Color(0xFF2E9BF0), "Estilo, formato, altura e posição da dock."),
    "Pastas" to Intro(NimbusIcons.Folder, Color(0xFF9B6BFF), "Como as pastas abrem, tamanho e ordem dos apps."),
    "Gestos" to Intro(Icons.Filled.ThumbUp, Color(0xFFF2B01E), "O que acontece com toque duplo, deslizes, pinça e dois dedos."),
    "Privacidade e foco" to Intro(Icons.Filled.Lock, Color(0xFF14B3A6), "Apps ocultos, apps com senha e o modo foco."),
    "Rotinas" to Intro(Icons.Filled.DateRange, Color(0xFFE0712B), "A tela inicial e a dock mudam sozinhas em cada horário."),
    "Conta Google" to Intro(Icons.Filled.AccountCircle, Color(0xFF4285F4), "Entre com o Google para foto, Drive e Gmail."),
    "Backup" to Intro(NimbusIcons.Cloud, Color(0xFF6D7DF2), "Backup automático, exportar e importar o layout."),
    "Sistema e permissões" to Intro(Icons.Filled.Build, Color(0xFF7D8696), "Bateria, launcher padrão, permissões e relatório de erros."),
)

@Composable
private fun IntroCard(i: Intro) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(14.dp),
    ) {
        CategoryIcon(i.icon, i.color, 40.dp)
        Spacer(Modifier.width(14.dp))
        Text(i.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ===================== categorias =====================


/** Opções que a busca dos Ajustes encontra: (nome, página, grupo onde está). */
private data class SearchEntry(val label: String, val page: Page, val group: String?)

private val SettingsIndex = listOf(
    SearchEntry("Pastas em ordem alfabética", Page.Folders, null),
    SearchEntry("Economia de bateria", Page.System, "Bateria"),
    SearchEntry("Rotinas (perfis por horário)", Page.Routines, "Suas rotinas"),
    SearchEntry("Dock inteligente", Page.Dock, "Dock"),
    SearchEntry("Ícones entram em cascata", Page.Animations, "Movimento na tela"),
    SearchEntry("Gaveta em onda", Page.Animations, "Movimento na tela"),
    SearchEntry("Widgets em 3D", Page.Widgets, "Movimento"),
    SearchEntry("Brilho no toque", Page.Animations, "Movimento na tela"),
    SearchEntry("Papel de parede vivo (paisagem por horário e clima)", Page.Wallpaper, "Papel de parede vivo"),
    SearchEntry("Nova paisagem", Page.Wallpaper, "Papel de parede vivo"),
    SearchEntry("Modo uma mão", Page.Gestures, "Mais gestos"),
    SearchEntry("Gesto por app (deslizar no ícone)", Page.Gestures, "Mais gestos"),
    SearchEntry("Apps em pares (tela dividida)", Page.Gestures, "Mais gestos"),
    SearchEntry("Spotlight (busca rápida)", Page.Gestures, "Na tela inicial"),
    SearchEntry("Estilo da interface", Page.Appearance, "Estilo"),
    SearchEntry("Modo claro / escuro / AMOLED", Page.Appearance, "Modo"),
    SearchEntry("Material You", Page.Appearance, "Modo"),
    SearchEntry("Trocar o tom automaticamente", Page.Appearance, "Estilo"),
    SearchEntry("Tom do vidro", Page.Appearance, "Estilo"),
    SearchEntry("Claro a partir de", Page.Appearance, "Estilo"),
    SearchEntry("Escuro a partir de", Page.Appearance, "Estilo"),
    SearchEntry("Intensidade do vidro", Page.Appearance, "Estilo"),
    SearchEntry("Desfoque do papel de parede", Page.Appearance, "Estilo"),
    SearchEntry("Transparência do vidro", Page.Appearance, "Estilo"),
    SearchEntry("Predefinições", Page.Appearance, "Liquid Glass"),
    SearchEntry("Refração", Page.Appearance, "Liquid Glass"),
    SearchEntry("Fosco", Page.Appearance, "Liquid Glass"),
    SearchEntry("Brilho da borda", Page.Appearance, "Liquid Glass"),
    SearchEntry("Escurecimento", Page.Appearance, "Liquid Glass"),
    SearchEntry("Dispersão de cor", Page.Appearance, "Liquid Glass"),
    SearchEntry("Reagir ao toque", Page.Appearance, "Liquid Glass"),
    SearchEntry("Efeito ao inclinar", Page.Wallpaper, "Profundidade do papel de parede"),
    SearchEntry("Pacote de ícones", Page.Icons, "Aparência dos ícones"),
    SearchEntry("Formato", Page.Icons, "Aparência dos ícones"),
    SearchEntry("Ícones temáticos (Material You)", Page.Icons, "Aparência dos ícones"),
    SearchEntry("Tamanho", Page.Icons, "Aparência dos ícones"),
    SearchEntry("Mostrar nomes (tela inicial, gaveta, dock)", Page.Icons, "Aparência dos ícones"),
    SearchEntry("Nome das pastas", Page.Icons, "Aparência dos ícones"),
    SearchEntry("Ignorar Theme Park / tema de ícones do sistema", Page.IconPacks, null),
    SearchEntry("Tamanho do ícone da pasta", Page.Folders, "Ícone da pasta"),
    SearchEntry("Fundo do ícone da pasta", Page.Folders, "Ícone da pasta"),
    SearchEntry("Animação ao abrir app", Page.Animations, "Ao abrir um app"),
    SearchEntry("Contador de notificações", Page.Notifications, null),
    SearchEntry("Cor do contador", Page.Notifications, null),
    SearchEntry("Pontos de notificação", Page.Notifications, null),
    SearchEntry("Deslizar para cima no ícone", Page.Icons, "Comportamento"),
    SearchEntry("Colunas", Page.Home, "Grade"),
    SearchEntry("Linhas", Page.Home, "Grade"),
    SearchEntry("Margem das laterais", Page.Home, "Grade"),
    SearchEntry("Espaço em volta dos widgets", Page.Widgets, "Tamanho e espaço"),
    SearchEntry("Transição", Page.Home, "Páginas"),
    SearchEntry("Indicador de páginas", Page.Home, "Páginas"),
    SearchEntry("Tela infinita", Page.Home, "Páginas"),
    SearchEntry("Adicionar página", Page.Home, "Páginas"),
    SearchEntry("Mostrar", Page.Home, "À esquerda da primeira página"),
    SearchEntry("Ícones em onda ao trocar de página", Page.Animations, "Movimento na tela"),
    SearchEntry("Ao abrir um app", Page.Animations, "Ao abrir um app"),
    SearchEntry("Cor do desfoque ao abrir", Page.Animations, "Ao abrir um app"),
    SearchEntry("Densidade do desfoque", Page.Animations, "Ao abrir um app"),
    SearchEntry("Ao voltar para a tela inicial", Page.Animations, "Ao voltar para a tela inicial"),
    SearchEntry("Voltar ao ícone (fechar app)", Page.Animations, "Ao voltar para a tela inicial"),
    SearchEntry("Modo leve / desempenho", Page.Animations, "Desempenho"),
    SearchEntry("Rebote nas animações", Page.Animations, "Movimento na tela"),
    SearchEntry("Papel de parede que troca sozinho", Page.Wallpaper, "Troca automática"),
    SearchEntry("Notícias na página Hoje", Page.Home, "Página Hoje"),
    SearchEntry("Buscas recentes", Page.Drawer, "Busca"),
    SearchEntry("Preto e branco no foco", Page.Privacy, "Foco visual"),
    SearchEntry("Cópia semanal", Page.Backup, "Cópia semanal"),
    SearchEntry("Apresentação (primeira abertura)", Page.System, "Apresentação"),
    SearchEntry("Luz no vidro (inclinação)", Page.Appearance, "Liquid Glass"),
    SearchEntry("Pasta grande na tela inicial", Page.Folders, null),
    SearchEntry("Temas prontos", Page.Themes, "Prontos"),
    SearchEntry("Salvar tema", Page.Themes, "Seus temas"),
    SearchEntry("Arredondamento dos widgets", Page.Widgets, "Formato e fundo"),
    SearchEntry("Fundo de vidro nos widgets (KWGT)", Page.Widgets, "Formato e fundo"),
    SearchEntry("Manter proporção dos widgets", Page.Widgets, "Tamanho e espaço"),
    SearchEntry("Capturar papel de parede", Page.Wallpaper, "Fundo para o vidro"),
    SearchEntry("Arrastar da gaveta para a tela inicial", Page.Drawer, "Layout"),
    SearchEntry("Posição da dock", Page.Dock, "Dock"),
    SearchEntry("24 horas", Page.Home, "Relógio"),
    SearchEntry("Colunas", Page.Drawer, "Layout"),
    SearchEntry("Abas automáticas", Page.Drawer, "Layout"),
    SearchEntry("Sugestões no topo", Page.Drawer, "Layout"),
    SearchEntry("Ordenar de A a Z", Page.Drawer, "Layout"),
    SearchEntry("Buscar nos contatos", Page.Drawer, "Busca universal"),
    SearchEntry("Buscar na web e Play Store", Page.Drawer, "Busca universal"),
    SearchEntry("Mostrar dock", Page.Dock, "Dock"),
    SearchEntry("Estilo", Page.Dock, "Dock"),
    SearchEntry("Formato", Page.Dock, "Dock"),
    SearchEntry("Máximo de apps", Page.Dock, "Dock"),
    SearchEntry("Altura do dock", Page.Dock, "Dock"),
    SearchEntry("Arredondamento", Page.Dock, "Dock"),
    SearchEntry("Tamanho dos ícones", Page.Dock, "Dock"),
    SearchEntry("Nomes dos apps", Page.Dock, "Dock"),
    SearchEntry("Abrir como", Page.Folders, "Ao abrir"),
    SearchEntry("Colunas", Page.Folders, "Ao abrir"),
    SearchEntry("Largura", Page.Folders, "Ao abrir"),
    SearchEntry("Altura máxima", Page.Folders, "Ao abrir"),
    SearchEntry("Ícones dentro da pasta", Page.Folders, "Novas pastas"),
    SearchEntry("Permissão de gestos (Acessibilidade)", Page.Gestures, "Permissão"),
    SearchEntry("Pedir digital para ver", Page.Privacy, "Apps ocultos"),
    SearchEntry("Escolher apps ocultos", Page.Privacy, "Apps ocultos"),
    SearchEntry("Pedir digital para abrir", Page.Privacy, "Apps protegidos"),
    SearchEntry("Ligado agora", Page.Privacy, "Modo foco"),
    SearchEntry("Apps que distraem", Page.Privacy, "Modo foco"),
    SearchEntry("Ligar automaticamente", Page.Privacy, "Modo foco"),
    SearchEntry("Começa", Page.Privacy, "Modo foco"),
    SearchEntry("Termina", Page.Privacy, "Modo foco"),
    SearchEntry("Dias", Page.Privacy, "Modo foco"),
    SearchEntry("Backup automático", Page.Backup, "Backup automático"),
    SearchEntry("Pasta do backup", Page.Backup, "Backup automático"),
    SearchEntry("Restaurar o último backup automático", Page.Backup, "Backup automático"),
    SearchEntry("Exportar tema", Page.Backup, "Exportar"),
    SearchEntry("Fazer backup completo", Page.Backup, "Exportar"),
    SearchEntry("Importar tema ou backup", Page.Backup, "Importar"),
    SearchEntry("Último erro", Page.System, "Relatório de erros"),
    SearchEntry("Definir como launcher padrão", Page.System, "Launcher"),
    SearchEntry("Papel de parede", Page.System, "Launcher"),
    SearchEntry("Atalhos dos apps", Page.System, "Permissões"),
    SearchEntry("Acesso a notificações", Page.System, "Permissões"),
    SearchEntry("Acesso ao uso", Page.System, "Permissões"),
    SearchEntry("Acessibilidade (gestos)", Page.System, "Permissões"),
    SearchEntry("Localização aproximada", Page.System, "Permissões"),
    SearchEntry("Calendário", Page.System, "Permissões"),
    SearchEntry("Contatos", Page.System, "Permissões"),
    SearchEntry("Ler papel de parede", Page.System, "Permissões"),
    SearchEntry("Entrar com Google", Page.Google, "Conta"),
    SearchEntry("Backup no Google Drive", Page.Google, "Google Drive"),
    SearchEntry("Restaurar do Google Drive", Page.Google, "Google Drive"),
    SearchEntry("Gmail na página Hoje", Page.Google, "Página Hoje"),
    SearchEntry("Sair da conta Google", Page.Google, "Conta"),
    SearchEntry("Contadores de notificações por app", Page.Notifications, null),
    SearchEntry("Tempo de tela por app", Page.Notifications, null),
    SearchEntry("Pilha de widgets (segure um widget → Empilhar)", Page.Home, null),
    SearchEntry("Pacotes de ícones instalados", Page.IconPacks, null),
)

/** Busca sem acento e sem diferenciar maiúsculas. */
private fun String.norm(): String =
    java.text.Normalizer.normalize(lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

private fun SectionScope.appearance(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    // Prévia do vidro fixa no topo, no estilo escolhido, atualizando ao vivo
    val kind = when (s.uiStyle) { UiStyle.Liquid -> SurfaceKind.Liquid; UiStyle.Blur -> SurfaceKind.Blur; UiStyle.Glass -> SurfaceKind.Frosted; UiStyle.Soft -> SurfaceKind.Soft }
    pinned = { compact -> LiquidPreview(kind, compact) }
    group("Modo") { ThemeModePicker(s, vm) }
    group("Estilo") {
        ChoiceRow("Estilo da interface", null) {
            UiStyle.entries.forEach { u -> Chip(s.uiStyle == u, u.label) { vm.updateSettings { it.copy(uiStyle = u) } } }
        }
        SwitchRow("Vidro sólido", "Painéis com cor fixa, sem desfoque nem refração", s.glassSolid) { b ->
            vm.updateSettings { it.copy(glassSolid = b) }
        }
        if (s.glassSolid) {
            ChoiceRow("Cor do vidro sólido", null) {
                listOf(0xFF1B2233L to "Grafite", 0xFF0B1220L to "Noite", 0xFFFFFFFFL to "Branco", 0xFF2A1B3DL to "Ameixa", 0xFF12302AL to "Floresta").forEach { (c, label) ->
                    Chip(s.glassSolidColor == c.toInt(), label) { vm.updateSettings { it.copy(glassSolidColor = c.toInt()) } }
                }
            }
            SliderRow("Opacidade do vidro sólido", "${s.glassSolidAlpha}%", s.glassSolidAlpha.toFloat(), 10f..100f) { v ->
                vm.updateSettings { it.copy(glassSolidAlpha = v.roundToInt()) }
            }
        }
        SliderRow("Sombra dos painéis", "${s.glassShadow}%", s.glassShadow.toFloat(), 0f..100f) { v ->
            vm.updateSettings { it.copy(glassShadow = v.roundToInt()) }
        }
        SliderRow("Intensidade no dock", "${s.dockGlass}%", s.dockGlass.toFloat(), 0f..150f) { v ->
            vm.updateSettings { it.copy(dockGlass = v.roundToInt()) }
        }
        SliderRow("Intensidade nos menus", "${s.popupGlass}%", s.popupGlass.toFloat(), 0f..150f) { v ->
            vm.updateSettings { it.copy(popupGlass = v.roundToInt()) }
        }
        SliderRow("Raio dos painéis e da bandeja", "${s.trayRadius} dp", s.trayRadius.toFloat(), 0f..40f) { v ->
            vm.updateSettings { it.copy(trayRadius = v.roundToInt()) }
        }
        SwitchRow("Rótulos com contorno", "Sombra escura atrás dos nomes dos apps, para ler em qualquer fundo", s.labelOutline) { b ->
            vm.updateSettings { it.copy(labelOutline = b) }
        }
        SwitchRow("Moldura nos ícones", "Cada ícone de app fica dentro de uma placa de vidro", s.iconFrame) { b ->
            vm.updateSettings { it.copy(iconFrame = b) }
        }
        SwitchRow("Ícones 3D", "Sombra e brilho na metade de cima de cada ícone", s.icon3d) { b ->
            vm.updateSettings { it.copy(icon3d = b) }
        }
        SwitchRow("Cor de destaque pelo papel de parede", "Os botões e destaques usam a cor dominante do fundo", s.accentFromWallpaper) { b ->
            vm.updateSettings { it.copy(accentFromWallpaper = b) }
        }
        ChoiceRow(
            "Cores",
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Material You usa as cores do seu papel de parede" else "Material You precisa de Android 12+",
        ) {
            ThemeColors.entries.forEach { c -> ColorSwatch(c, s.themeColors == c) { vm.updateSettings { it.copy(themeColors = c) } } }
        }
        // Tom e intensidade: valem para o Vidro fosco, o Desfoque e os painéis por cima dos apps
        ChoiceRow("Trocar o tom automaticamente", "Vidro claro de dia e escuro à noite") {
            TintSchedule.entries.forEach { t -> Chip(s.tintSchedule == t, t.label) { vm.updateSettings { it.copy(tintSchedule = t) } } }
        }
        when (s.tintSchedule) {
            TintSchedule.Manual -> ChoiceRow("Tom do vidro", "Claro deixa os painéis esbranquiçados; Escuro, escurecidos") {
                OpenTint.entries.forEach { t -> Chip(s.blurTint == t, t.label) { vm.updateSettings { it.copy(blurTint = t) } } }
            }
            TintSchedule.Time -> {
                val context = LocalContext.current
                NavRow("Claro a partir de", hhmm(s.dayStart)) {
                    TimePickerDialog(context, { _, h, m -> vm.updateSettings { it.copy(dayStart = h * 60 + m) } }, s.dayStart / 60, s.dayStart % 60, true).show()
                }
                NavRow("Escuro a partir de", hhmm(s.nightStart)) {
                    TimePickerDialog(context, { _, h, m -> vm.updateSettings { it.copy(nightStart = h * 60 + m) } }, s.nightStart / 60, s.nightStart % 60, true).show()
                }
            }
            TintSchedule.System -> Hint("Segue o modo escuro do aparelho (inclusive se ele liga sozinho ao anoitecer).")
        }
        SliderRow("Intensidade do vidro", "${s.blurDensity}%", s.blurDensity.toFloat(), 0f..100f) { v ->
            vm.updateSettings { it.copy(blurDensity = v.roundToInt()) }
        }
        if (s.uiStyle == UiStyle.Soft || s.dockStyle == DockStyle.Soft) {
            // Ajustes próprios do vidro suave (valem para tudo que estiver nele: dock, gaveta, pastas, Hoje)
            SliderRow("Desfoque do vidro suave", "${s.softBlur}%", s.softBlur.toFloat(), 0f..100f) { v ->
                vm.updateSettings { it.copy(softBlur = v.roundToInt()) }
            }
            SliderRow("Brilho da borda", "${s.softGlow}%", s.softGlow.toFloat(), 0f..100f) { v ->
                vm.updateSettings { it.copy(softGlow = v.roundToInt()) }
            }
            SwitchRow("Contorno completo", "Borda uniforme em todo o contorno, sem degradê", s.softRim) { b ->
                vm.updateSettings { it.copy(softRim = b) }
            }
        }
        if (s.uiStyle == UiStyle.Blur || s.dockStyle == DockStyle.Blur || s.uiStyle == UiStyle.Soft || s.dockStyle == DockStyle.Soft) BackdropStatus()
        SwitchRow("Desfoque do papel de parede", "Android 12+, nos estilos Vidro fosco e Desfoque", s.blur, enabled = s.uiStyle != UiStyle.Liquid) { b ->
            vm.updateSettings { it.copy(blur = b) }
        }
        SliderRow(
            "Desfoque atrás da gaveta",
            if (s.drawerBlur == 0) "Desligado" else "${s.drawerBlur}%",
            s.drawerBlur.toFloat(), 0f..100f,
        ) { v -> vm.updateSettings { it.copy(drawerBlur = v.roundToInt()) } }
        SliderRow(
            "Desfoque ao abrir pasta",
            if (s.folderBlur == 0) "Desligado" else "${s.folderBlur}%",
            s.folderBlur.toFloat(), 0f..100f,
        ) { v -> vm.updateSettings { it.copy(folderBlur = v.roundToInt()) } }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) Hint("O desfoque dos apps precisa de Android 12+. Neste aparelho a tela só escurece.")
        ChoiceRow("Transparência do vidro", "Alta = mais transparente; Baixa = mais leitoso") {
            GlassOpacity.entries.forEach { o -> Chip(s.glassOpacity == o, o.label) { vm.updateSettings { it.copy(glassOpacity = o) } } }
        }
    }
    if (s.uiStyle == UiStyle.Liquid || s.dockStyle == DockStyle.Liquid) {
        group("Liquid Glass") {
        SwitchRow("Luz no vidro", "Um reflexo de luz anda pelas bordas do vidro conforme você inclina o celular", s.glassLight) { b ->
            vm.updateSettings { it.copy(glassLight = b) }
        }
            BackdropStatus()
            ChoiceRow("Predefinições", null) {
                Chip(false, "Limpo") { vm.updateSettings { it.copy(liquidRefraction = 75, liquidFrost = 0, liquidHighlight = 85, liquidTint = 5, liquidDispersion = 35) } }
                Chip(false, "Equilibrado") { vm.updateSettings { it.copy(liquidRefraction = 60, liquidFrost = 35, liquidHighlight = 70, liquidTint = 15, liquidDispersion = 25) } }
                Chip(false, "Fosco") { vm.updateSettings { it.copy(liquidRefraction = 45, liquidFrost = 90, liquidHighlight = 60, liquidTint = 20, liquidDispersion = 10) } }
            }
            SliderRow("Refração", "${s.liquidRefraction}%", s.liquidRefraction.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidRefraction = v.roundToInt()) } }
            SliderRow("Fosco", if (s.liquidFrost == 0) "Vidro limpo" else "${s.liquidFrost}%", s.liquidFrost.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidFrost = v.roundToInt()) } }
            SliderRow("Brilho da borda", "${s.liquidHighlight}%", s.liquidHighlight.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidHighlight = v.roundToInt()) } }
            SliderRow("Escurecimento", "${s.liquidTint}%", s.liquidTint.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidTint = v.roundToInt()) } }
            SliderRow("Dispersão de cor", "${s.liquidDispersion}%", s.liquidDispersion.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidDispersion = v.roundToInt()) } }
            SwitchRow("Reagir ao toque", "O vidro afunda e balança onde você toca", s.liquidTouch) { b -> vm.updateSettings { it.copy(liquidTouch = b) } }
        }
    }
}

private fun SectionScope.wallpaper(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Troca automática") {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var count by remember { mutableIntStateOf(WallpaperRotator.photos(context).size) }
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { list ->
            if (list.isNotEmpty()) {
                WallpaperRotator.setPhotos(context, list)
                count = list.size
                if (s.wallRotateHours == 0) vm.updateSettings { it.copy(wallRotateHours = 24) }
                scope.launch { WallpaperRotator.next(context, force = true) }
            }
        }
        NavRow("Escolher fotos", if (count == 0) "Nenhuma foto escolhida" else "$count fotos") {
            pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        ChoiceRow("Trocar a cada", null) {
            listOf(0 to "Desligado", 1 to "1 h", 3 to "3 h", 6 to "6 h", 12 to "12 h", 24 to "1 dia").forEach { (h, l) ->
                Chip(s.wallRotateHours == h, l) { vm.updateSettings { it.copy(wallRotateHours = h) } }
            }
        }
        if (count > 0) NavRow("Trocar agora", null) { scope.launch { WallpaperRotator.next(context, force = true) } }
    }
    group("Fundo para o vidro") {
        BackdropStatus()
    }
    group("Papel de parede vivo") {
        SwitchRow("Paisagem que muda com o dia", "Céu, sol e lua seguem o horário; nuvens, chuva e neve seguem o clima", s.liveWallpaper) { b ->
            vm.updateSettings { it.copy(liveWallpaper = b) }
        }
        ChoiceRow("Paisagem", null) {
            com.igor.frosthome.data.Scene.entries.forEach { sc -> Chip(s.liveScene == sc, sc.label) { vm.updateSettings { it.copy(liveScene = sc) } } }
        }
        LivePreviews(s)
        if (s.liveWallpaper) {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var active by remember { mutableStateOf(com.igor.frosthome.data.LiveWallpaper.animatedActive(context)) }
            androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                active = com.igor.frosthome.data.LiveWallpaper.animatedActive(context)
            }
            NavRow(
                "Animado",
                if (active) "Ligado: nuvens passando, estrelas piscando, água cintilando, chuva caindo" else "Toque para aplicar a versão com animação",
            ) {
                if (!active) {
                    val i = android.content.Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                        .putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, com.igor.frosthome.data.LiveWallpaper.serviceComponent(context))
                    runCatching { context.startActivity(i) }.onFailure {
                        Toast.makeText(context, "Escolha \"Nimbus Paisagem\" nos papéis de parede animados", Toast.LENGTH_LONG).show()
                        runCatching { context.startActivity(android.content.Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
                    }
                } else {
                    // Volta para a imagem parada (gasta menos bateria)
                    scope.launch {
                        val st = s.copy()
                        runCatching { android.app.WallpaperManager.getInstance(context).clear() }
                        com.igor.frosthome.data.LiveWallpaper.update(context, st, force = true)
                        active = com.igor.frosthome.data.LiveWallpaper.animatedActive(context)
                        Toast.makeText(context, "Papel de parede parado aplicado", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        NavRow("Nova paisagem", "Sorteia outro desenho das montanhas, colinas, nuvens…") {
            vm.updateSettings { it.copy(liveSeed = (it.liveSeed * 31 + 17) % 100_000) }
        }
        SwitchRow("Seguir o clima", "Usa a previsão do tempo (precisa de localização aproximada)", s.liveWeather) { b ->
            vm.updateSettings { it.copy(liveWeather = b) }
        }
        SwitchRow("Também na tela de bloqueio", null, s.liveLock) { b -> vm.updateSettings { it.copy(liveLock = b) } }
        Hint("Fica salvo como papel de parede do sistema, então o vidro, os ícones temáticos e a tela de bloqueio combinam com ele.")
    }
    group("Profundidade do papel de parede") {
        ChoiceRow("Efeito", "Ao inclinar funciona no Liquid Glass (a launcher desenha o fundo)") {
            Parallax.entries.forEach { p -> Chip(s.parallax == p, p.label) { vm.updateSettings { it.copy(parallax = p) } } }
        }
    }
}

private fun SectionScope.icons(state: LauncherState, vm: LauncherViewModel, openPacks: () -> Unit) {
    val s = state.settings
    group("Aparência dos ícones") {
        val context = LocalContext.current
        val packLabel = remember(s.iconPack) {
            if (s.iconPack.isEmpty()) "Ícones do sistema"
            else runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(s.iconPack, 0)).toString() }.getOrDefault(s.iconPack)
        }
        NavRow("Pacote de ícones", packLabel, onClick = openPacks)
        ChoiceRow("Formato", "Aplica aos ícones adaptativos") {
            IconShape.entries.forEach { sh -> Chip(s.iconShape == sh, sh.label) { vm.updateSettings { it.copy(iconShape = sh) } } }
        }
        SwitchRow("Ícones temáticos (Material You)", "Android 13+, nos apps que suportam", s.themedIcons, enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { b ->
            vm.updateSettings { it.copy(themedIcons = b) }
        }
        SliderRow("Tamanho", "${s.iconSizeDp} dp", s.iconSizeDp.toFloat(), 42f..68f) { v -> vm.updateSettings { it.copy(iconSizeDp = v.roundToInt()) } }
        SwitchRow("Nomes na tela inicial", null, s.showLabels) { b -> vm.updateSettings { it.copy(showLabels = b) } }
        SwitchRow("Nomes na gaveta", null, s.drawerLabels) { b -> vm.updateSettings { it.copy(drawerLabels = b) } }
        SwitchRow("Nomes na dock", null, s.dockLabels) { b -> vm.updateSettings { it.copy(dockLabels = b) } }
        ChoiceRow("Nome das pastas", "\"Sempre\" mostra o nome da pasta mesmo onde os apps estão sem nome") {
            com.igor.frosthome.data.FolderNames.entries.forEach { f -> Chip(s.folderNames == f, f.label) { vm.updateSettings { it.copy(folderNames = f) } } }
        }
        Hint("Para trocar o nome ou o ícone de um app: segure o ícone → Editar ícone.")
    }
    group("Comportamento") {
        Hint("Contador de notificações (estilo, cor, tamanho e prévia): Ajustes → Notificações → Contadores.")
        SwitchRow("Deslizar para cima no ícone", "Mostra os atalhos do app; numa pasta, abre o 1º app", s.iconSwipeUp) { b ->
            vm.updateSettings { it.copy(iconSwipeUp = b) }
        }
    }
}

/** Cores do vidro dos ícones: Material You, cores prontas e um tom personalizado. */
@Composable
private fun GlassColorPicker(current: Long, allowOriginal: Boolean = false, onPick: (Long) -> Unit) {
    val presets = (if (allowOriginal) listOf(1L) else emptyList()) + listOf(
        0L, 0xFF5B8CFF, 0xFF9B7BFF, 0xFFFF6FA8, 0xFFFF6B6B, 0xFFFF9F45,
        0xFFF5C84C, 0xFF4CD58A, 0xFF3CC9D6, 0xFF8A92A6,
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Cor do vidro", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            presets.forEach { c ->
                val sel = current == c
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (c == 1L) Brush.linearGradient(listOf(Color(0xFFFF5F6D), Color(0xFFFFC371), Color(0xFF47C9A2), Color(0xFF4A7BFF)))
                            else if (c == 0L) Brush.sweepGradient(listOf(Color(0xFF7DB8FF), Color(0xFFB07CF2), Color(0xFFFF8FB1), Color(0xFFFFE27A), Color(0xFF7AF0C8), Color(0xFF7DB8FF)))
                            else androidx.compose.ui.graphics.SolidColor(Color(c.toInt()))
                        )
                        .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.3f), CircleShape)
                        .clickable { onPick(c) },
                ) {
                    if (c == 0L) Text("You", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    if (c == 1L) Text("Orig.", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        // Tom personalizado
        var hue by remember { mutableStateOf(0f) }
        Spacer(Modifier.height(10.dp))
        Text("Tom personalizado", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            Modifier.fillMaxWidth().height(10.dp).padding(top = 2.dp).clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 0.6f, 1f) }))
        )
        Slider(
            value = hue, onValueChange = { hue = it }, valueRange = 0f..359f,
            onValueChangeFinished = { onPick(Color.hsv(hue, 0.6f, 1f).toArgb().toLong() and 0xFFFFFFFFL) },
        )
    }
}

private fun SectionScope.home(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Girar a tela") {
        ChoiceRow("Orientação", "Deitado: os ícones se ajustam à altura, a gaveta ganha mais colunas e a dock fica mais baixa") {
            com.igor.frosthome.data.ScreenRotation.entries.forEach { r -> Chip(s.rotation == r, r.label) { vm.updateSettings { it.copy(rotation = r) } } }
        }
    }
    group("Tela dividida") {
        Hint("Segure um app e toque em \"Abrir em tela dividida\": ele vai para cima e a launcher aparece embaixo para você escolher o segundo app. Pares de apps abrem os dois de uma vez. Precisa do Nimbus ligado em Acessibilidade.")
    }
    group("Página Hoje") {
        SwitchRow("Notícias", "Dos sites que você escolher (toque em \"Sites\" na página Hoje)", s.showNews) { b -> vm.updateSettings { it.copy(showNews = b) } }
    }
    group("Grade") {
        ChoiceRow("Colunas", null) { (3..7).forEach { n -> Chip(s.homeColumns == n, "$n") { vm.updateSettings { it.copy(homeColumns = n) } } } }
        ChoiceRow("Linhas", null) { (4..9).forEach { n -> Chip(s.homeRows == n, "$n") { vm.updateSettings { it.copy(homeRows = n) } } } }
        SliderRow("Margem das laterais", "${s.gridMargin} dp", s.gridMargin.toFloat(), 0f..32f) { v ->
            vm.updateSettings { it.copy(gridMargin = v.roundToInt()) }
        }
        Hint("Segure e arraste ícones e widgets para qualquer lugar. Encoste na borda para mudar de página.")
    }
    group("Páginas") {
        ChoiceRow("Transição", null) {
            PageTransition.entries.forEach { t -> Chip(s.pageTransition == t, t.label) { vm.updateSettings { it.copy(pageTransition = t) } } }
        }
        for (pg in 0 until 5) {
            val cur = s.pageIconDp.split(';').firstOrNull { it.startsWith("$pg=") }?.substringAfter('=')?.toIntOrNull() ?: 0
            SliderRow("Ícones da página ${pg + 1}", if (cur == 0) "padrão" else "$cur dp", cur.toFloat(), 0f..90f) { v ->
                vm.updateSettings { it.copy(pageIconDp = it.withPageIconDp(pg, v.roundToInt())) }
            }
        }
        SwitchRow("Indicador de páginas", null, s.showPageDots) { b -> vm.updateSettings { it.copy(showPageDots = b) } }
        SwitchRow("Tela infinita", "Da última página volta direto para a primeira (e vice-versa)", s.infinitePages) { b ->
            vm.updateSettings { it.copy(infinitePages = b) }
        }
        NavRow("Adicionar página", "Agora: ${state.pageCount}") { vm.addPage() }
    }
    group("À esquerda da primeira página") {
        ChoiceRow("Mostrar", null) {
            LeftPage.entries.forEach { l -> Chip(s.leftPage == l, l.label) { vm.updateSettings { it.copy(leftPage = l) } } }
        }
        when (s.leftPage) {
            LeftPage.Today -> TextRow("Seu nome (para a saudação)", s.userName) { v -> vm.updateSettings { it.copy(userName = v) } }
            LeftPage.Google -> {
                val context = LocalContext.current
                val providers = remember { (context as? Activity)?.let { com.igor.frosthome.system.GoogleFeed(it).providers() } ?: emptyList() }
                val bridge = providers.firstOrNull { it != "com.google.android.googlequicksearchbox" }
                Hint(
                    when {
                        providers.isEmpty() -> "Nenhum provedor do feed encontrado. Instale/atualize o app Google."
                        bridge != null -> "Ponte encontrada ($bridge). Deslize para a direita na 1ª página para abrir o feed."
                        else -> "Só o app Google foi encontrado. O Google costuma liberar o feed apenas para launchers autorizadas; " +
                            "se não abrir, instale o APK \"Nimbus-feed\" (vem junto em cada versão no GitHub) por cima deste, ou um app ponte do feed (AIDL Bridge/HomeFeeder)."
                    }
                )
            }
            LeftPage.None -> Unit
        }
    }
    group("Relógio") {
        SwitchRow("24 horas", null, s.clock24h) { b -> vm.updateSettings { it.copy(clock24h = b) } }
    }
}

private fun SectionScope.drawer(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Busca") {
        val ctx = LocalContext.current
        SwitchRow("Guardar buscas recentes", "Aparecem no Spotlight antes de digitar", s.searchHistory) { b ->
            vm.updateSettings { it.copy(searchHistory = b) }
            if (!b) SearchHistory.clear(ctx)
        }
    }
    group("Layout") {
        ChoiceRow("Visualização", "Lista de apps com abas, ou uma pasta por categoria") {
            listOf("lista" to "Lista", "pastas" to "Pastas").forEach { (k, label) ->
                Chip(s.drawerView == k, label) { vm.updateSettings { it.copy(drawerView = k) } }
            }
        }
        ChoiceRow("Animação ao abrir", "Como a gaveta aparece ao deslizar para cima") {
            listOf("subir" to "Subir", "zoom" to "Zoom", "dobra" to "Dobra").forEach { (k, label) ->
                Chip(s.drawerOpenAnim == k, label) { vm.updateSettings { it.copy(drawerOpenAnim = k) } }
            }
        }
        ChoiceRow("Colunas", null) { listOf(4, 5, 6).forEach { n -> Chip(s.drawerColumns == n, "$n") { vm.updateSettings { it.copy(drawerColumns = n) } } } }
        SliderRow("Tamanho das pastas na gaveta", "${s.drawerFolderPct}%", s.drawerFolderPct.toFloat(), 60f..140f) { v -> vm.updateSettings { it.copy(drawerFolderPct = v.roundToInt()) } }
        SwitchRow("Abas automáticas", "Social, Jogos, Música… pela categoria do app", s.autoTabs) { b -> vm.updateSettings { it.copy(autoTabs = b) } }
        SwitchRow("Sugestões no topo", "Apps que você mais usa e abriu por último", s.showSuggestions) { b -> vm.updateSettings { it.copy(showSuggestions = b) } }
        Hint("Segure um app e arraste: dentro da gaveta ele muda de lugar; em cima de outro app vira pasta; até a faixa \"Solte aqui\" no topo vai para a tela inicial.")
        NavRow("Ordenar de A a Z", "Desfaz a ordem personalizada") { vm.sortDrawerAlphabetically() }
    }
    group("Busca universal") {
        SwitchRow("Buscar nos contatos", null, s.searchContacts) { b -> vm.updateSettings { it.copy(searchContacts = b) } }
        SwitchRow("Buscar na web e Play Store", null, s.searchWeb) { b -> vm.updateSettings { it.copy(searchWeb = b) } }
        Hint("A busca entende contas (25*4+10), medidas (10 km em milhas), moedas (100 usd em brl) e ações: \"ligar para Ana\", \"alarme 7h\", \"timer 10 min\", \"lanterna\", \"rota para…\", \"lembrete…\".")
    }
}

private fun SectionScope.dock(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    custom { DockPreview(state) }
    group("Dock") {
        SwitchRow("Mostrar dock", null, s.dockEnabled) { b -> vm.updateSettings { it.copy(dockEnabled = b) } }
        ChoiceRow("Estilo", null) { DockStyle.entries.forEach { d -> Chip(s.dockStyle == d, d.label) { vm.updateSettings { it.copy(dockStyle = d) } } } }
        if (s.dockStyle == DockStyle.Soft) {
            SliderRow("Desfoque do vidro suave", "${s.softBlur}%", s.softBlur.toFloat(), 0f..100f) { v ->
                vm.updateSettings { it.copy(softBlur = v.roundToInt()) }
            }
            SliderRow("Brilho da borda", "${s.softGlow}%", s.softGlow.toFloat(), 0f..100f) { v ->
                vm.updateSettings { it.copy(softGlow = v.roundToInt()) }
            }
            SwitchRow("Contorno completo", "Borda uniforme em todo o contorno, sem degradê", s.softRim) { b ->
                vm.updateSettings { it.copy(softRim = b) }
            }
        }
        ChoiceRow("Formato", null) { DockShape.entries.forEach { d -> Chip(s.dockShape == d, d.label) { vm.updateSettings { it.copy(dockShape = d) } } } }
        ChoiceRow("Máximo de apps", null) { (4..7).forEach { n -> Chip(s.dockMaxIcons == n, "$n") { vm.updateSettings { it.copy(dockMaxIcons = n) } } } }
        SwitchRow("Dock inteligente", "Mostra no fim do dock o app que você costuma abrir nesta hora (com ✦)", s.smartDock) { b ->
            vm.updateSettings { it.copy(smartDock = b) }
        }
        if (s.smartDock) ChoiceRow("Sugestões no dock", null) {
            (1..2).forEach { n -> Chip(s.smartDockCount == n, "$n") { vm.updateSettings { it.copy(smartDockCount = n) } } }
        }
        SliderRow("Altura do dock", "${s.dockPadding} dp", s.dockPadding.toFloat(), 0f..48f) { v -> vm.updateSettings { it.copy(dockPadding = v.roundToInt()) } }
        val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.coerceAtLeast(1)
        SliderRow(
            "Largura do dock",
            "${((screenW - 2 * s.dockMargin) * 100 / screenW)}%",
            (60 - s.dockMargin).toFloat(), 0f..60f,
        ) { v -> vm.updateSettings { it.copy(dockMargin = 60 - v.roundToInt()) } }
        SliderRow("Posição (distância da base)", "${s.dockLift} dp", s.dockLift.toFloat(), 0f..160f) { v -> vm.updateSettings { it.copy(dockLift = v.roundToInt()) } }
        if (s.dockShape == DockShape.Pill) ChoiceRow("Alinhamento", null) {
            listOf(-1 to "Esquerda", 0 to "Centro", 1 to "Direita").forEach { (v, l) ->
                Chip(s.dockAlign == v, l) { vm.updateSettings { it.copy(dockAlign = v) } }
            }
        }
        SliderRow("Arredondamento", "${s.dockCorner} dp", s.dockCorner.toFloat(), 0f..44f) { v -> vm.updateSettings { it.copy(dockCorner = v.roundToInt()) } }
        SliderRow("Tamanho dos ícones", "${s.dockIconScale}%", s.dockIconScale.toFloat(), 70f..130f) { v -> vm.updateSettings { it.copy(dockIconScale = v.roundToInt()) } }
        SwitchRow("Nomes dos apps", null, s.dockLabels) { b -> vm.updateSettings { it.copy(dockLabels = b) } }
    }
}

private fun SectionScope.folders(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Ícone da pasta") {
        FolderLookPreview(state)
        SliderRow("Tamanho", "${s.folderIconScale}%", s.folderIconScale.toFloat(), 70f..115f) { v ->
            vm.updateSettings { it.copy(folderIconScale = v.roundToInt()) }
        }
        ChoiceRow("Fundo", null) {
            com.igor.frosthome.data.FolderBg.entries.forEach { b -> Chip(s.folderBg == b, b.label) { vm.updateSettings { it.copy(folderBg = b) } } }
        }
        // Muda na hora em todas as pastas (e vale para as novas). Para uma pasta diferente das outras:
        // abra a pasta e troque o jeito só nela.
        ChoiceRow("Como mostrar os apps", "Muda em todas as pastas. Para mudar só uma, abra a pasta e troque lá.") {
            FolderStyle.entries.forEach { st ->
                Chip(s.defaultFolderStyle == st, st.label) {
                    vm.updateSettings { it.copy(defaultFolderStyle = st) }
                    state.folders.values.forEach { f -> vm.setFolderStyle(f.id, st) }
                }
            }
        }
        ChoiceRow("Nome embaixo", null) {
            com.igor.frosthome.data.FolderNames.entries.forEach { f -> Chip(s.folderNames == f, f.label) { vm.updateSettings { it.copy(folderNames = f) } } }
        }
    }
    group("Pasta grande") {
        Hint("Na tela inicial, segure uma pasta → Redimensionar e puxe as bordas, ou escolha um tamanho pronto (2×2, 3×2, 4×2, 3×3). Os apps abrem direto dela.")
    }
    group("Ao abrir") {
        SwitchRow("Ordem alfabética em todas as pastas", "Também dá para ligar em cada pasta: botão A–Z ao abrir a pasta", s.folderAlphaAll) { b ->
            vm.updateSettings { it.copy(folderAlphaAll = b) }
        }
        ChoiceRow("Abrir como", null) { FolderOpenMode.entries.forEach { m -> Chip(s.folderOpenMode == m, m.label) { vm.updateSettings { it.copy(folderOpenMode = m) } } } }
        FolderOpenPreview(s.folderOpenMode) { i, m ->
            state.apps.values.drop(i).firstOrNull()?.let { Image(it.icon, null, m) }
        }
        ChoiceRow("Layout da pasta", "Como os apps aparecem ao abrir a pasta") {
            listOf("grade" to "Grade", "circulo" to "Círculo", "coluna" to "Coluna").forEach { (k, label) ->
                Chip(s.folderLayout == k, label) { vm.updateSettings { it.copy(folderLayout = k) } }
            }
        }
        SliderRow("Distância dos ícones", "${s.folderDistancePct}%", s.folderDistancePct.toFloat(), 50f..150f) { v ->
            vm.updateSettings { it.copy(folderDistancePct = v.roundToInt()) }
        }
        SliderRow("Velocidade da abertura", "${s.folderSpeedPct}%", s.folderSpeedPct.toFloat(), 30f..200f) { v ->
            vm.updateSettings { it.copy(folderSpeedPct = v.roundToInt()) }
        }
        ChoiceRow("Tamanho da pasta", "Deixa a pasta aberta mais compacta e minimalista ou maior") {
            FolderSizePresets.forEach { preset ->
                Chip(s.folderSize == preset.key, preset.label) {
                    vm.updateSettings {
                        it.copy(
                            folderSize = preset.key,
                            folderWidthPct = preset.widthPct,
                            folderHeightPct = preset.heightPct,
                        )
                    }
                }
            }
        }
        ChoiceRow("Colunas", null) { listOf(1, 2, 3, 4, 5).forEach { n -> Chip(s.folderColumns == n, if (n == 1) "Lista" else "$n") { vm.updateSettings { it.copy(folderColumns = n) } } } }
        SliderRow("Largura", "${s.folderWidthPct}%", s.folderWidthPct.toFloat(), 60f..100f) { v -> vm.updateSettings { it.copy(folderWidthPct = v.roundToInt()) } }
        SliderRow("Altura máxima", "${s.folderHeightPct}% da tela", s.folderHeightPct.toFloat(), 30f..85f) { v -> vm.updateSettings { it.copy(folderHeightPct = v.roundToInt()) } }
    }
    group("Formato das pastas") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Formato", style = MaterialTheme.typography.bodyLarge)
            Text("Muda em todas as pastas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            val sample = remember(state.apps) { Folder("s", "", s.defaultFolderShape, s.defaultFolderStyle, state.apps.keys.take(9)) }
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF2A3245)).padding(8.dp)) {
                ShapePicker(s.defaultFolderShape, sample.copy(style = s.defaultFolderStyle), state.apps) { sh ->
                    vm.updateSettings { it.copy(defaultFolderShape = sh) }
                    state.folders.values.forEach { f -> vm.updateFolder(f.id) { it.copy(shape = sh) } }
                }
            }
        }
    }
}

/** Três prévias da paisagem: agora, fim de tarde e noite. */
@Composable
private fun LivePreviews(s: Settings) {
    val shots = listOf(
        "Agora" to com.igor.frosthome.data.LiveWallpaper.nowHour(),
        "Pôr do sol" to 18.4f,
        "Noite" to 22f,
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        shots.forEach { (label, hour) ->
            val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, s.liveScene, s.liveSeed, hour) {
                value = withContext(Dispatchers.Default) {
                    com.igor.frosthome.data.LiveWallpaper.preview(s, hour).asImageBitmap()
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth().aspectRatio(270f / 585f).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.2f))) {
                    bmp?.let { Image(it, label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
                Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

private fun SectionScope.routines(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Suas rotinas") {
        var editing by remember { mutableStateOf<com.igor.frosthome.data.Routine?>(null) }
        if (s.routines.isEmpty()) Hint("Ex.: \"Trabalho\" das 9h às 18h, de segunda a sexta: abre a página 2, troca o dock pelos apps do trabalho e liga o modo foco.")
        s.routines.forEach { r ->
            SwitchRow(r.name, "${hhmm(r.start)}–${hhmm(r.end)} · ${daysLabel(r.days)}" + (if (r.page >= 0) " · página ${r.page + 1}" else "") + (if (r.focus) " · foco" else ""), r.enabled) { b ->
                vm.updateSettings { st -> st.copy(routines = st.routines.map { if (it.id == r.id) it.copy(enabled = b) else it }) }
            }
            NavRow("Editar \"${r.name}\"", null) { editing = r }
        }
        NavRow("Nova rotina", "Escolha horário, dias, página, dock e modo foco") {
            editing = com.igor.frosthome.data.Routine(id = java.util.UUID.randomUUID().toString().take(8), name = "Rotina ${s.routines.size + 1}")
        }
        editing?.let { r ->
            RoutineDialog(r, state, onDismiss = { editing = null }, onDelete = {
                vm.updateSettings { st -> st.copy(routines = st.routines.filterNot { it.id == r.id }) }
                editing = null
            }) { nr ->
                vm.updateSettings { st ->
                    st.copy(routines = if (st.routines.any { it.id == nr.id }) st.routines.map { if (it.id == nr.id) nr else it } else st.routines + nr)
                }
                editing = null
            }
        }
    }
    group("Como funciona") {
        Hint("Enquanto a rotina vale, o modo foco e o dock dela ficam ativos. Quando ela começa, a launcher vai para a página escolhida. Fora do horário, tudo volta ao normal.")
    }
}

private fun daysLabel(d: Set<Int>): String {
    val names = listOf(1 to "Dom", 2 to "Seg", 3 to "Ter", 4 to "Qua", 5 to "Qui", 6 to "Sex", 7 to "Sáb")
    return when (d) {
        setOf(2, 3, 4, 5, 6) -> "Seg–Sex"
        setOf(1, 7) -> "Fim de semana"
        (1..7).toSet() -> "Todos os dias"
        else -> names.filter { it.first in d }.joinToString(", ") { it.second }.ifEmpty { "Nenhum dia" }
    }
}

@Composable
private fun RoutineDialog(
    initial: com.igor.frosthome.data.Routine,
    state: LauncherState,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (com.igor.frosthome.data.Routine) -> Unit,
) {
    val context = LocalContext.current
    var r by remember { mutableStateOf(initial) }
    var pickDock by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rotina") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = r.name, onValueChange = { r = r.copy(name = it) }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, h, m -> r = r.copy(start = h * 60 + m) }, r.start / 60, r.start % 60, true).show()
                    }) { Text("Início ${hhmm(r.start)}") }
                    OutlinedButton(onClick = {
                        TimePickerDialog(context, { _, h, m -> r = r.copy(end = h * 60 + m) }, r.end / 60, r.end % 60, true).show()
                    }) { Text("Fim ${hhmm(r.end)}") }
                }
                Spacer(Modifier.height(10.dp))
                Text("Dias", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1 to "D", 2 to "S", 3 to "T", 4 to "Q", 5 to "Q", 6 to "S", 7 to "S").forEach { (d, l) ->
                        FilterChip(selected = d in r.days, onClick = {
                            r = r.copy(days = if (d in r.days) r.days - d else r.days + d)
                        }, label = { Text(l) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Ir para a página", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = r.page < 0, onClick = { r = r.copy(page = -1) }, label = { Text("Não mudar") })
                    (0 until state.pageCount).forEach { p ->
                        FilterChip(selected = r.page == p, onClick = { r = r.copy(page = p) }, label = { Text("${p + 1}") })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Modo foco", modifier = Modifier.weight(1f))
                    Switch(checked = r.focus, onCheckedChange = { r = r.copy(focus = it) })
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { pickDock = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (r.dock.isEmpty()) "Dock desta rotina: o normal" else "Dock desta rotina: ${r.dock.size} apps")
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(r) }) { Text("Salvar") } },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
    if (pickDock) {
        AppPickerDialog("Apps do dock (até 5)", state.apps.values.toList(), r.dock.toSet(), onDismiss = { pickDock = false }) { set ->
            r = r.copy(dock = set.toList().take(5))
            pickDock = false
        }
    }
}

private fun SectionScope.gestures(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Na tela inicial") {
        var editing by remember { mutableStateOf<Gesture?>(null) }
        Gesture.entries.forEach { g ->
            NavRow(g.label, Actions.label(s.gesture(g), state.apps)) { editing = g }
        }
        editing?.let { g ->
            GestureDialog(g, s, state.apps, onDismiss = { editing = null }) { code ->
                vm.updateSettings { it.copy(gestures = it.gestures + (g.name to code)) }
                editing = null
            }
        }
    }
    group("Mais gestos") {
        SwitchRow("Modo uma mão", "Puxe para baixo perto do dock: a tela desce para o polegar alcançar o topo", s.oneHandSwipe) { b ->
            vm.updateSettings { it.copy(oneHandSwipe = b) }
        }
        SwitchRow("Deslizar para cima no ícone", "Abre o menu do app (ou o gesto escolhido para ele)", s.iconSwipeUp) { b ->
            vm.updateSettings { it.copy(iconSwipeUp = b) }
        }
        Hint("Gesto por app: segure um ícone → \"Gesto: deslizar para cima\" e escolha um atalho do app, uma ação ou outro app. Apps em pares: segure um ícone → \"Criar par de apps\".")
    }
    group("Permissão") {
        val context = LocalContext.current
        NavRow("Permissão de gestos (Acessibilidade)", "Necessária para bloquear, recentes e captura de tela") { SystemActions.openAccessibilitySettings(context) }
    }
}

private fun SectionScope.privacy(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Foco visual") {
        SwitchRow("Preto e branco durante o foco", "A tela inicial perde as cores enquanto o modo foco estiver ligado", s.focusGray) { b ->
            vm.updateSettings { it.copy(focusGray = b) }
        }
    }
    group("Apps ocultos") {
        var picking by remember { mutableStateOf(false) }
        SwitchRow("Pedir digital para ver", "Usa a digital, o rosto ou a senha do aparelho", s.protectHidden) { b -> vm.updateSettings { it.copy(protectHidden = b) } }
        NavRow("Escolher apps ocultos", "${state.hidden.size} ocultos") { picking = true }
        if (picking) {
            AppPickerDialog("Apps ocultos", state.apps.values.toList(), state.hidden, onDismiss = { picking = false }) { set ->
                vm.unhideApps(state.hidden - set)
                vm.hideApps(set - state.hidden)
                picking = false
            }
        }
    }
    group("Apps protegidos") {
        val context = LocalContext.current
        var picking by remember { mutableStateOf(false) }
        NavRow("Pedir digital para abrir", "${s.privateApps.size} apps protegidos") {
            val act = context as? Activity
            // Mexer na lista também pede a digital (senão qualquer um tira a proteção)
            if (s.privateApps.isNotEmpty() && act != null) SystemActions.authenticate(act, "Apps protegidos") { picking = true }
            else picking = true
        }
        Hint("Pastas também podem ser trancadas: segure a pasta → Trancar com digital. Pasta trancada não mostra os apps no ícone.")
        if (picking) {
            AppPickerDialog("Apps protegidos", state.apps.values.toList(), s.privateApps, onDismiss = { picking = false }) { set ->
                vm.updateSettings { it.copy(privateApps = set) }
                picking = false
            }
        }
    }
    group("Modo foco") {
        val context = LocalContext.current
        var picking by remember { mutableStateOf(false) }
        SwitchRow("Ligado agora", "Apps que distraem ficam apagados e pedem confirmação", s.focusManual) { b -> vm.updateSettings { it.copy(focusManual = b) } }
        NavRow("Apps que distraem", "${s.focusApps.size} escolhidos") { picking = true }
        SwitchRow("Ligar automaticamente", "Num horário fixo", s.focusSchedule) { b -> vm.updateSettings { it.copy(focusSchedule = b) } }
        if (s.focusSchedule) {
            NavRow("Começa", hhmm(s.focusStart)) {
                TimePickerDialog(context, { _, h, m -> vm.updateSettings { it.copy(focusStart = h * 60 + m) } }, s.focusStart / 60, s.focusStart % 60, true).show()
            }
            NavRow("Termina", hhmm(s.focusEnd)) {
                TimePickerDialog(context, { _, h, m -> vm.updateSettings { it.copy(focusEnd = h * 60 + m) } }, s.focusEnd / 60, s.focusEnd % 60, true).show()
            }
            ChoiceRow("Dias", null) {
                listOf("D", "S", "T", "Q", "Q", "S", "S").forEachIndexed { i, d ->
                    val on = s.focusDays and (1 shl i) != 0
                    Chip(on, d) { vm.updateSettings { it.copy(focusDays = it.focusDays xor (1 shl i)) } }
                }
            }
        }
        if (picking) {
            AppPickerDialog("Apps que distraem", state.apps.values.toList(), s.focusApps, onDismiss = { picking = false }) { set ->
                vm.updateSettings { it.copy(focusApps = set) }
                picking = false
            }
        }
    }
}

private fun hhmm(min: Int) = "%02d:%02d".format(min / 60, min % 60)

private fun SectionScope.backup(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Cópia semanal") {
        SwitchRow("Fazer uma cópia por semana", "Na pasta de backup e no Google Drive (o que estiver configurado)", s.weeklyBackup) { b ->
            vm.updateSettings { it.copy(weeklyBackup = b) }
        }
    }
    group("Backup automático") {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
                vm.updateSettings { it.copy(backupUri = uri.toString(), autoBackup = true) }
                scope.launch {
                    val ok = vm.backupNow()
                    Toast.makeText(context, if (ok) "Backup automático ligado" else "Não foi possível gravar nessa pasta", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val folderName = remember(s.backupUri) { if (s.backupUri.isEmpty()) null else com.igor.frosthome.data.AutoBackup.folderName(context, s.backupUri) }
        var last by remember { mutableStateOf(com.igor.frosthome.data.AutoBackup.lastTime(context)) }
        SwitchRow("Backup automático", "Salva o layout sozinho a cada mudança e uma cópia por dia (guarda 7 dias)", s.autoBackup) { b ->
            if (b && s.backupUri.isEmpty()) pickFolder.launch(null)
            else vm.updateSettings { it.copy(autoBackup = b) }
        }
        NavRow("Pasta do backup", folderName ?: "Escolher pasta (ex.: Documentos ou uma pasta sincronizada com o Drive)") { pickFolder.launch(null) }
        if (s.backupUri.isNotEmpty()) {
            NavRow(
                "Fazer backup agora",
                if (last > 0) "Último: " + SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR")).format(Date(last)) else "Ainda não foi feito",
            ) {
                scope.launch {
                    val ok = vm.backupNow()
                    last = com.igor.frosthome.data.AutoBackup.lastTime(context)
                    Toast.makeText(context, if (ok) "Backup salvo" else "Não foi possível salvar — escolha a pasta de novo", Toast.LENGTH_SHORT).show()
                }
            }
            NavRow("Restaurar o último backup automático", "Volta páginas, pastas, abas, dock e visual") {
                scope.launch {
                    val ok = vm.restoreAutoBackup()
                    Toast.makeText(context, if (ok) "Backup restaurado!" else "Nenhum backup encontrado na pasta", Toast.LENGTH_SHORT).show()
                }
            }
        }
        Hint("Os widgets não entram no backup (são ligados a este aparelho). Num celular novo, escolha a mesma pasta e toque em Restaurar.")
    }
    group("Exportar") {
        val context = LocalContext.current
        var pending by remember { mutableStateOf("") }
        val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                val ok = runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(pending.toByteArray()) } }.isSuccess
                Toast.makeText(context, if (ok) "Arquivo salvo" else "Não foi possível salvar", Toast.LENGTH_SHORT).show()
            }
        }
        val stamp = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        NavRow("Exportar tema", "Só o visual: estilo, cores, dock, ícones, pastas…") {
            pending = vm.export(full = false); create.launch("frosthome-tema-$stamp.json")
        }
        NavRow("Fazer backup completo", "Visual + páginas, pastas, abas, dock (widgets não entram)") {
            pending = vm.export(full = true); create.launch("frosthome-backup-$stamp.json")
        }
    }
    group("Importar") {
        val context = LocalContext.current
        val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                val ok = text != null && vm.import(text)
                Toast.makeText(context, if (ok) "Importado!" else "Arquivo inválido", Toast.LENGTH_SHORT).show()
            }
        }
        NavRow("Importar tema ou backup", "Arquivo .json do Nimbus") { open.launch(arrayOf("application/json", "text/plain", "*/*")) }
        Hint("Dica: mande o arquivo de tema para um amigo — ele importa e fica com a mesma cara.")
    }
}

private fun SectionScope.google(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    val logged = s.googleEmail.isNotEmpty()
    custom {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val connect = rememberGoogleConnect()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(20.dp),
        ) {
            if (logged) {
                GoogleAvatar(s.googleName.ifBlank { s.googleEmail }, 84.dp)
                Spacer(Modifier.height(12.dp))
                Text(s.googleName.ifBlank { "Conta Google" }, style = MaterialTheme.typography.titleLarge)
                Text(s.googleEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Icon(Icons.Filled.AccountCircle, null, tint = Color(0xFF4285F4), modifier = Modifier.size(72.dp))
                Spacer(Modifier.height(10.dp))
                Text("Entre com sua conta Google", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(
                    "Sua foto e nome na página Hoje, backup do layout no Google Drive e e-mails não lidos do Gmail. A launcher nunca vê sua senha.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
                )
                Button(onClick = { googleSignIn(context, vm, connect, scope) }) { Text("Entrar com Google") }
            }
        }
    }
    if (!logged) {
        GoogleAccount.lastError?.let { err ->
            group("Último erro do login") { Hint(err) }
        }
        group("Antes do primeiro login") {
            Hint(
                "O login já está configurado no Google Cloud (projeto nimbus-frosthome-igor, pacote com.igor.frosthome " +
                    "e o SHA-1 abaixo). Ao entrar, escolha sua conta e permita o acesso. A launcher só vê os arquivos que ela mesma cria no Drive."
            )
            val context = LocalContext.current
            NavRow("Copiar o SHA-1 da chave", "57:0D:91:50:18:C5:A3:08:1B:EA:AE:47:4C:5B:CF:7B:A7:DE:D9:9F") {
                val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                cm?.setPrimaryClip(android.content.ClipData.newPlainText("SHA-1", "57:0D:91:50:18:C5:A3:08:1B:EA:AE:47:4C:5B:CF:7B:A7:DE:D9:9F"))
                Toast.makeText(context, "SHA-1 copiado", Toast.LENGTH_SHORT).show()
            }
        }
        return
    }
    group("Google Drive") {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val connect = rememberGoogleConnect()
        var last by remember { mutableStateOf(GoogleAccount.lastDriveBackup(context)) }
        SwitchRow("Backup no Google Drive", "Salva o layout e o visual sozinho a cada mudança (só o arquivo da launcher)", s.googleDrive) { b ->
            if (b) connect(listOf(GoogleAccount.DRIVE)) {
                vm.updateSettings { st -> st.copy(googleDrive = true) }
                scope.launch {
                    val ok = vm.backupToDrive()
                    last = GoogleAccount.lastDriveBackup(context)
                    Toast.makeText(context, if (ok) "Backup salvo no Drive" else (GoogleAccount.lastDriveError ?: "Não foi possível salvar no Drive"), Toast.LENGTH_LONG).show()
                }
            } else vm.updateSettings { st -> st.copy(googleDrive = false) }
        }
        NavRow(
            "Fazer backup agora",
            if (last > 0) "Último: " + SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR")).format(Date(last)) else "Ainda não foi feito",
        ) {
            connect(listOf(GoogleAccount.DRIVE)) {
                scope.launch {
                    val ok = vm.backupToDrive()
                    last = GoogleAccount.lastDriveBackup(context)
                    Toast.makeText(context, if (ok) "Backup salvo no Drive" else (GoogleAccount.lastDriveError ?: "Não foi possível salvar no Drive"), Toast.LENGTH_LONG).show()
                }
            }
        }
        var askRestore by remember { mutableStateOf(false) }
        NavRow("Restaurar do Google Drive", "Volta páginas, pastas, abas, dock e visual (num celular novo também)") {
            askRestore = true
        }
        if (askRestore) {
            AlertDialog(
                onDismissRequest = { askRestore = false },
                title = { Text("Restaurar do Google Drive?") },
                text = {
                    Text(
                        "O layout e as configurações atuais serão trocados pelos do backup do Drive" +
                            (if (last > 0) " (de " + SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR")).format(Date(last)) + ")" else "") +
                            ". Os widgets não entram no backup."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        askRestore = false
                        connect(listOf(GoogleAccount.DRIVE)) {
                            scope.launch {
                                val ok = vm.restoreFromDrive()
                                Toast.makeText(
                                    context,
                                    if (ok) "Backup restaurado!" else (GoogleAccount.lastDriveError ?: "Nenhum backup no Drive desta conta"),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    }) { Text("Restaurar") }
                },
                dismissButton = { TextButton(onClick = { askRestore = false }) { Text("Cancelar") } },
            )
        }
    }
    group("Página Hoje") {
        val connect = rememberGoogleConnect()
        SwitchRow("Gmail na página Hoje", "Quantos e-mails não lidos e os mais recentes", s.googleGmail) { b ->
            if (b) connect(listOf(GoogleAccount.GMAIL)) { vm.updateSettings { st -> st.copy(googleGmail = true) } }
            else vm.updateSettings { st -> st.copy(googleGmail = false) }
        }
        Hint("A agenda do Google já aparece no cartão Agenda (vem do calendário do celular). A foto e o nome aparecem na saudação.")
    }
    group("Conta") {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val connect = rememberGoogleConnect()
        NavRow("Atualizar foto e nome", null) { googleSignIn(context, vm, connect, scope) }
        NavRow("Sair da conta Google", "A launcher esquece a conta neste aparelho") {
            GoogleAccount.clear(context)
            GooglePhotoVersion.value.intValue++
            vm.updateSettings { it.copy(googleEmail = "", googleName = "", googleDrive = false, googleGmail = false) }
        }
        Hint("Para tirar o acesso de vez: myaccount.google.com → Segurança → Apps de terceiros.")
    }
}

private fun SectionScope.system(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Apresentação") {
        NavRow("Ver a apresentação de novo", "Estilo, permissões e launcher padrão") { vm.updateSettings { it.copy(onboarded = false) } }
    }
    group("Bateria") {
        ChoiceRow("Modo economia", "Automático: liga com a economia de energia do Android ou com a bateria em 20% ou menos") {
            com.igor.frosthome.data.EcoMode.entries.forEach { m -> Chip(s.ecoMode == m, m.label) { vm.updateSettings { it.copy(ecoMode = m) } } }
        }
        val on = com.igor.frosthome.data.PowerSaver.active.value
        Hint(
            (if (on) "Economia LIGADA agora. " else "Economia desligada agora. ") +
                "Com ela: os widgets param de animar, os efeitos com sensor de movimento (widgets em 3D, paralaxe) desligam " +
                "e o papel de parede animado fica parado. Sempre: a launcher só atualiza widgets e relógio enquanto está na tela."
        )
        val context = LocalContext.current
        NavRow("Tirar o Nimbus da otimização de bateria", "Recomendado só se a launcher estiver sendo fechada pelo sistema") {
            runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        }
    }
    group("Relatório de erros") {
        val context = LocalContext.current
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        var report by remember { mutableStateOf(com.igor.frosthome.CrashLog.read(context)) }
        var showing by remember { mutableStateOf(false) }
        val r = report
        if (r == null) {
            Hint("Nenhum erro registrado. Se a launcher travar, o erro aparece aqui para você copiar e mandar.")
        } else {
            NavRow("Último erro", r.lineSequence().drop(1).firstOrNull() ?: "") { showing = true }
            Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(r))
                    Toast.makeText(context, "Erro copiado", Toast.LENGTH_SHORT).show()
                }) { Text("Copiar") }
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, r),
                                "Enviar erro",
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }) { Text("Compartilhar") }
                TextButton(onClick = { com.igor.frosthome.CrashLog.clear(context); report = null }) { Text("Apagar") }
            }
            if (showing) {
                AlertDialog(
                    onDismissRequest = { showing = false },
                    title = { Text("Último erro") },
                    text = {
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(
                                r, fontSize = 11.sp,
                                modifier = Modifier.heightIn(max = 420.dp).verticalScrollCompat(),
                            )
                        }
                    },
                    confirmButton = { TextButton(onClick = { showing = false }) { Text("Fechar") } },
                )
            }
        }
    }
    group("Launcher") {
        val context = LocalContext.current
        NavRow("Definir como launcher padrão", "Também libera os atalhos dos apps") { SystemActions.openHomeSettings(context) }
        NavRow("Papel de parede", null) { SystemActions.pickWallpaper(context) }
    }
    group("Proteção para bancos") {
        val context = LocalContext.current
        val s = state.settings
        var tick by remember { mutableIntStateOf(0) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
        var picking by remember { mutableStateOf(false) }
        SwitchRow(
            "Proteger apps de banco",
            "Bancos e apps do governo não abrem com a acessibilidade de um app instalado por APK ligada. O Nimbus desliga os gestos antes de abrir esses apps.",
            s.bankShield,
        ) { b -> vm.updateSettings { it.copy(bankShield = b) } }
        key(tick) {
            val auto = com.igor.frosthome.system.BankShield.canAutoToggle(context)
            val detected = remember(state.apps, s.bankApps) {
                state.apps.values.filter { com.igor.frosthome.system.BankShield.isBank(it.packageName) }.map { it.label }.sorted()
            }
            Hint(
                if (detected.isEmpty()) "Nenhum app de banco encontrado." else "Tratados como banco: " + detected.joinToString(", ")
            )
            NavRow("Adicionar outros apps", "Se algum banco ou app de pagamento ainda reclamar") { picking = true }
            if (auto) Hint("Religar automático: ativo. Os gestos voltam sozinhos quando você sai do banco.")
            else {
                Hint(
                    "Sem o religar automático, os gestos ficam desligados depois de abrir um banco até você ligar de novo em Acessibilidade. " +
                        "Para ficar automático, rode uma vez no computador, com o celular no cabo (depuração USB):\n\n" +
                        "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
                )
                NavRow("Copiar comando", null) {
                    val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("adb", "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"))
                    Toast.makeText(context, "Comando copiado", Toast.LENGTH_SHORT).show()
                }
                if (com.igor.frosthome.system.BankShield.waitingManual(context)) {
                    NavRow("Religar gestos", "Desligados para um banco abrir") { SystemActions.openAccessibilitySettings(context) }
                }
            }
        }
        if (picking) {
            AppPickerDialog("Tratar como banco", state.apps.values.toList(), state.apps.values.filter { it.packageName in s.bankApps }.map { it.key }.toSet(), onDismiss = { picking = false }) { set ->
                val pkgs = set.mapNotNull { k -> state.apps[k]?.packageName?.lowercase() }.toSet()
                vm.updateSettings { it.copy(bankApps = pkgs) }
                picking = false
            }
        }
    }
    group("Permissões") {
        val context = LocalContext.current
        var tick by remember { mutableIntStateOf(0) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
        key(tick) {
            PermRow("Atalhos dos apps", "Precisa ser a launcher padrão", Shortcuts.available(context)) { SystemActions.openHomeSettings(context) }
            PermRow("Acesso a notificações", "Contadores e prévias", NotificationHub.hasAccess(context)) { NotificationHub.openAccessSettings(context) }
            PermRow("Acesso ao uso", "Tempo de tela por app", ScreenTime.hasAccess(context)) { ScreenTime.openSettings(context) }
            PermRow("Acessibilidade (gestos)", "Bloquear a tela, recentes, tela dividida", com.igor.frosthome.system.GestureService.instance != null) { SystemActions.openAccessibilitySettings(context) }
            PermRow("Localização aproximada", "Clima na página Hoje", context.granted(Manifest.permission.ACCESS_COARSE_LOCATION)) { ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            PermRow("Calendário", "Agenda na página Hoje", context.granted(Manifest.permission.READ_CALENDAR)) { ask.launch(Manifest.permission.READ_CALENDAR) }
            PermRow("Contatos", "Busca universal", context.granted(Manifest.permission.READ_CONTACTS)) { ask.launch(Manifest.permission.READ_CONTACTS) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                PermRow("Ler papel de parede", "Liquid Glass refratar o fundo atual", Environment.isExternalStorageManager()) {
                    runCatching {
                        context.startActivity(
                            Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun key(k: Any, content: @Composable () -> Unit) = androidx.compose.runtime.key(k) { content() }

// ===================== páginas especiais =====================

@Composable
private fun IconPackPage(state: LauncherState, vm: LauncherViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val packs by produceState<List<IconPackInfo>?>(null) { value = withContext(Dispatchers.IO) { IconPacks.installed(context) } }
    val current = state.settings.iconPack
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { TopBar("Pacote de ícones", onBack) }
        item {
            Group(null) {
                PackRow(null, "Ícones do sistema", "Os ícones originais de cada app", current.isEmpty()) { vm.updateSettings { it.copy(iconPack = "") } }
                SwitchRow(
                    "Ignorar tema de ícones do sistema",
                    "Mostra o ícone original do app mesmo com um tema de ícones aplicado no celular (Theme Park da Samsung, temas da Xiaomi…)",
                    state.settings.originalIcons,
                ) { b -> vm.updateSettings { it.copy(originalIcons = b) } }
                val list = packs
                if (list == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp))
                else list.forEach { p ->
                    PackRow(p, p.label, p.packageName, current == p.packageName) { vm.updateSettings { it.copy(iconPack = p.packageName) } }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 28.dp, vertical = 12.dp)) {
                Text(
                    "Apps que o pacote não tem ficam no mesmo formato dos ícones dele, com a cor do próprio app. Voltar para \"Ícones do sistema\" tira tudo do pacote, inclusive ícones escolhidos um a um dele.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=icon pack&c=apps")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }) { Text("Procurar pacotes na Play Store") }
            }
        }
    }
}

@Composable
private fun PackRow(info: IconPackInfo?, title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        val icon = info?.icon
        if (icon != null) Image(icon, null, Modifier.size(42.dp))
        else Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
private fun NotificationsPage(state: LauncherState, vm: LauncherViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val statsStore = remember { NotificationStats(context) }
    val version by NotificationHub.statsVersion.collectAsState()
    val active by NotificationHub.counts.collectAsState()
    var resetTick by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val stats = remember(version, resetTick) { statsStore.all() }
    val usage by produceState<Map<String, Long>>(emptyMap(), tick) { value = withContext(Dispatchers.IO) { ScreenTime.today(context) } }
    val byPackage = remember(state.apps) { state.apps.values.associateBy { it.packageName } }
    // 0 = contadores, 1 = notificações, 2 = tempo de uso
    var tab by remember { mutableIntStateOf(0) }
    val showUsage = tab == 2

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { TopBar("Notificações e uso", onBack) }
        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Contadores") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Notificações") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("Tempo de uso") })
            }
        }
        if (tab == 0) {
            item { BadgeCustomizer(state, vm, active) }
        } else if (tab == 1) {
            item {
                val top = stats.maxByOrNull { it.today }
                SummaryCards(
                    listOf(
                        "Hoje" to "${stats.sumOf { it.today }}",
                        "Agora" to "${active.values.sum()}",
                        "Quem mais avisa" to (top?.takeIf { it.today > 0 }?.let { byPackage[it.packageName]?.label ?: it.packageName } ?: "—"),
                    )
                )
            }
            if (!NotificationHub.hasAccess(context)) {
                item { PermissionCard("Permita o acesso às notificações", "Para contar as notificações e mostrar os contadores.") { NotificationHub.openAccessSettings(context) } }
            }
            val max = (stats.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
            item {
                Group("${stats.sumOf { it.today }} hoje · ${stats.sumOf { it.total }} no total") {
                    if (stats.isEmpty()) Hint("Nenhuma notificação registrada ainda.")
                    stats.take(60).forEach { st ->
                        val app = byPackage[st.packageName]
                        UsageRow(app, st.packageName, st.total.toFloat() / max, "Hoje: ${st.today} · Total: ${st.total}", active[st.packageName]?.let { "$it agora" })
                    }
                    if (stats.isNotEmpty()) {
                        TextButton(onClick = { statsStore.reset(); resetTick++ }, modifier = Modifier.padding(start = 8.dp)) { Text("Zerar estatísticas") }
                    }
                }
            }
        } else {
            if (!ScreenTime.hasAccess(context)) {
                item { PermissionCard("Permita o acesso ao uso", "Para mostrar quanto tempo você passou em cada app hoje.") { ScreenTime.openSettings(context) } }
            }
            val max = (usage.values.maxOrNull() ?: 1L).coerceAtLeast(1L)
            item {
                val top = usage.maxByOrNull { it.value }
                SummaryCards(
                    listOf(
                        "Hoje" to ScreenTime.format(usage.values.sum()),
                        "Apps usados" to "${usage.size}",
                        "Mais usado" to (top?.let { byPackage[it.key]?.label ?: it.key } ?: "—"),
                    )
                )
            }
            item {
                Group("Hoje: ${ScreenTime.format(usage.values.sum())}") {
                    if (usage.isEmpty()) Hint("Sem dados ainda.")
                    usage.entries.sortedByDescending { it.value }.take(40).forEach { (pkg, ms) ->
                        UsageRow(byPackage[pkg], pkg, ms.toFloat() / max, ScreenTime.format(ms), null)
                    }
                }
            }
        }
    }
}

/** Três números em destaque no topo das abas. */
@Composable
private fun SummaryCards(items: List<Pair<String, String>>) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (label, value) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Personalização dos contadores com prévia ao vivo: ícones de verdade com o contador
 * do jeito que vai ficar, e cada estilo/cor mostrado como miniatura.
 */
@Composable
private fun BadgeCustomizer(state: LauncherState, vm: LauncherViewModel, active: Map<String, Int>) {
    val s = state.settings
    // Ícones reais: os da dock (ou os primeiros apps)
    val sample = remember(state.apps, state.dock) {
        (state.dock.mapNotNull { state.apps[it.removePrefix("a:")] } + state.apps.values.sortedBy { it.label })
            .distinctBy { it.key }.take(4)
    }
    val counts = listOf(3, 12, 1, 128)
    Column {
        // Prévia grande sobre o papel de parede
        PreviewBackground(Modifier.height(150.dp)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                sample.forEachIndexed { i, app ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.padding(8.dp)) {
                            Image(app.icon, null, Modifier.size(54.dp))
                            Badge(counts[i % counts.size], s.badgeStyle, Modifier.align(badgeAlign(s.badgeStyle)), 54.dp)
                        }
                        Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(70.dp), textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Group("Estilo") {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BadgeStyle.entries.forEach { b ->
                    val sel = s.badgeStyle == b
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(2.dp, if (sel) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(20.dp))
                            .clickable { vm.updateSettings { it.copy(badgeStyle = b) } }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.padding(6.dp)) {
                                val app = sample.firstOrNull()
                                if (app != null) Image(app.icon, null, Modifier.size(42.dp))
                                else Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color.Gray))
                                if (b == BadgeStyle.Off) Unit
                                else Badge(4, b, Modifier.align(badgeAlign(b)), 42.dp)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(b.label, style = MaterialTheme.typography.labelLarge, color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        if (s.badgeStyle != BadgeStyle.Off) {
            Group("Cor") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    com.igor.frosthome.data.BadgeColor.entries.forEach { c ->
                        val sel = s.badgeColor == c
                        val col = if (c == com.igor.frosthome.data.BadgeColor.Theme) Glass.Accent else Color(c.argb)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { vm.updateSettings { it.copy(badgeColor = c) } }) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .border(3.dp, if (sel) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                                    .padding(5.dp)
                                    .clip(CircleShape)
                                    .background(if (c == com.igor.frosthome.data.BadgeColor.Glass) Color(0xFF7F8A99) else col)
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(c.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Group("Ajustes") {
                SliderRow("Tamanho", "${s.badgeScale}%", s.badgeScale.toFloat(), 70f..150f) { v -> vm.updateSettings { it.copy(badgeScale = v.roundToInt()) } }
                if (s.badgeStyle == BadgeStyle.Number || s.badgeStyle == BadgeStyle.Dot) {
                    ChoiceRow("Posição", null) {
                        Chip(s.badgeLeft, "Esquerda") { vm.updateSettings { it.copy(badgeLeft = true) } }
                        Chip(!s.badgeLeft, "Direita") { vm.updateSettings { it.copy(badgeLeft = false) } }
                    }
                }
                SwitchRow("Pulsar com notificação", "O contador pulsa devagar enquanto houver notificação", s.badgePulse) { b ->
                    vm.updateSettings { it.copy(badgePulse = b) }
                }
            }
        }
        // Quem tem notificação agora
        val now = active.entries.filter { it.value > 0 }.sortedByDescending { it.value }
        if (now.isNotEmpty()) Group("Com notificação agora") {
            val byPkg = state.apps.values.associateBy { it.packageName }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                now.take(12).forEach { (pkg, n) ->
                    val app = byPkg[pkg] ?: return@forEach
                    Box(Modifier.padding(6.dp)) {
                        Image(app.icon, app.label, Modifier.size(44.dp))
                        Badge(n, s.badgeStyle, Modifier.align(badgeAlign(s.badgeStyle)), 44.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageRow(app: AppInfo?, pkg: String, fraction: Float, detail: String, badge: String?) {
    val context = LocalContext.current
    val label = app?.label ?: remember(pkg) {
        runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        if (app != null) Image(app.icon, null, Modifier.size(38.dp))
        else Box(Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (badge != null) {
                    Text(
                        badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun PermissionCard(title: String, text: String, onClick: () -> Unit) {
    Column(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(16.dp)
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(text, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onClick) { Text("Permitir") }
    }
}

// ===================== diálogos =====================

@Composable
private fun GestureDialog(g: Gesture, s: Settings, apps: Map<String, AppInfo>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var choosingApp by remember { mutableStateOf(false) }
    val current = s.gesture(g)
    if (choosingApp) {
        AppPickerDialog("Abrir qual app?", apps.values.toList(), emptySet(), single = true, onDismiss = { choosingApp = false }) { set ->
            set.firstOrNull()?.let { onPick("app:$it") }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(g.label) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(Actions.all) { (code, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(code) }.padding(vertical = 2.dp),
                    ) {
                        RadioButton(selected = current == code, onClick = { onPick(code) })
                        Text(label)
                    }
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { choosingApp = true }.padding(vertical = 2.dp),
                    ) {
                        RadioButton(selected = current.startsWith("app:"), onClick = { choosingApp = true })
                        Text(if (current.startsWith("app:")) Actions.label(current, apps) else "Abrir um app…")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

@Composable
private fun AppPickerDialog(
    title: String,
    apps: List<AppInfo>,
    initial: Set<String>,
    single: Boolean = false,
    onDismiss: () -> Unit,
    onDone: (Set<String>) -> Unit,
) {
    var selected by remember { mutableStateOf(initial) }
    var q by remember { mutableStateOf("") }
    val shown = remember(apps, q) { apps.filter { q.isBlank() || it.label.contains(q, true) }.sortedBy { it.label.lowercase() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(value = q, onValueChange = { q = it }, singleLine = true, label = { Text("Buscar") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(shown, key = { it.key }) { app ->
                        val on = app.key in selected
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (single) onDone(setOf(app.key))
                                    else selected = if (on) selected - app.key else selected + app.key
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Image(app.icon, null, Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (!single) Checkbox(checked = on, onCheckedChange = { selected = if (on) selected - app.key else selected + app.key })
                        }
                    }
                }
            }
        },
        confirmButton = { if (!single) TextButton(onClick = { onDone(selected) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ===================== componentes =====================

@Composable
private fun Chip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun Hint(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun NavRow(title: String, subtitle: String?, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) trailing() else Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PermRow(title: String, subtitle: String, granted: Boolean, onClick: () -> Unit) {
    NavRow(title, subtitle, trailing = {
        if (granted) Icon(Icons.Filled.Check, "Permitido", tint = MaterialTheme.colorScheme.primary)
        else Text("Permitir", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    }, onClick = onClick)
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onChange(!value) }
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        Column(Modifier.weight(1f)) {
            val alpha = if (enabled) 1f else 0.45f
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha))
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = value, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun TextRow(title: String, value: String, onChange: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; onChange(it) },
        label = { Text(title) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun ChoiceRow(title: String, subtitle: String?, chips: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp))
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        ) { chips() }
    }
}

@Composable
private fun SliderRow(title: String, value: String, current: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = current, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ColorSwatch(c: ThemeColors, selected: Boolean, onClick: () -> Unit) {
    val color = if (c == ThemeColors.MaterialYou) frostColorScheme(ThemeColors.MaterialYou, isSystemInDarkTheme()).primary else Color(c.argb)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(4.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color)
                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
        ) { if (selected) Icon(Icons.Filled.Check, null, tint = Color.Black) }
        Text(c.label, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun PreviewBackground(modifier: Modifier = Modifier, horizontalPadding: Int = 16, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .padding(horizontal = horizontalPadding.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .then(
                if (Backdrop.available) Modifier.backdropWindow()
                else Modifier.background(Brush.linearGradient(listOf(Color(0xFF3A6FF7), Color(0xFFB84FE0), Color(0xFFF7B733))))
            ),
        content = content,
    )
}

@Composable
private fun LiquidPreview(kind: SurfaceKind = SurfaceKind.Liquid, compact: Boolean = false) {
    // Encolhe um pouco ao rolar, para sobrar mais espaço para os ajustes
    val h by androidx.compose.animation.core.animateDpAsState(if (compact) 118.dp else 160.dp, tween(220), label = "ph")
    val sc by androidx.compose.animation.core.animateFloatAsState(if (compact) 0.78f else 1f, tween(220), label = "ps")
    PreviewBackground(Modifier.height(h)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.Center).graphicsLayer { scaleX = sc; scaleY = sc },
        ) {
            Box(Modifier.size(88.dp).surface(kind, CircleShape))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(width = 150.dp, height = 72.dp).surface(kind, RoundedCornerShape(26.dp)),
            ) { Text("Toque aqui", color = Color.White, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun BackdropStatus() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { Backdrop.setFromUri(context, uri) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (!Backdrop.available) Backdrop.requestReload() }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        val msg = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> "O Liquid Glass precisa de Android 13+. Aqui ele usa o vidro fosco."
            WallpaperCapture.thirdPartyLive(context) && WallpaperCapture.file(context).exists() ->
                "Papel de parede animado de outro app: o vidro usa um print dele. Capture de novo se mudar o visual."
            WallpaperCapture.thirdPartyLive(context) ->
                "Papel de parede animado de outro app: toque em \"Capturar papel de parede\" para o vidro poder desfocar e refratar."
            Backdrop.available -> "Papel de parede detectado: os painéis já estão usando o fundo (refração/desfoque)."
            else -> "Para refratar, escolha o papel de parede por aqui (ele também vira o do sistema) ou permita a leitura do atual."
        }
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Escolher papel de parede") }
                if (WallpaperCapture.supported) OutlinedButton(onClick = {
                    scope.launch {
                        when (WallpaperCapture.capture(context)) {
                            WallpaperCapture.Result.Ok -> Toast.makeText(context, "Papel de parede capturado", Toast.LENGTH_SHORT).show()
                            WallpaperCapture.Result.NeedService -> {
                                Toast.makeText(context, "Ative \"Nimbus gestos\" em Acessibilidade para capturar", Toast.LENGTH_LONG).show()
                                SystemActions.openAccessibilitySettings(context)
                            }
                            else -> Toast.makeText(context, "Não deu para capturar. Tente de novo.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { Text("Capturar papel de parede") }
                if (!Backdrop.available) {
                    OutlinedButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }) { Text("Ler o atual") }
                }
            }
        }
    }
}

@Composable
private fun DockPreview(state: LauncherState) {
    val s = state.settings
    val kind = when (s.dockStyle) {
        DockStyle.Glass -> SurfaceKind.Frosted
        DockStyle.Liquid -> SurfaceKind.Liquid
        DockStyle.Blur -> SurfaceKind.Blur
        DockStyle.Soft -> SurfaceKind.Soft
        DockStyle.Transparent -> SurfaceKind.None
    }
    val corner = (s.dockCorner * 0.75f).dp
    val shape = when (s.dockShape) {
        DockShape.Floating -> RoundedCornerShape(corner)
        DockShape.Pill -> RoundedCornerShape(50)
        DockShape.Bar -> RoundedCornerShape(topStart = corner, topEnd = corner)
    }
    val icons = (state.dock.mapNotNull { id -> state.apps[id.removePrefix("a:")] } + state.apps.values.take(7)).distinct().take(s.dockMaxIcons)
    val iconSize = (40f * s.dockIconScale / 100f).dp
    PreviewBackground(Modifier.height(130.dp)) {
        if (s.dockEnabled) {
            val mod = when (s.dockShape) {
                DockShape.Bar -> Modifier.fillMaxWidth()
                DockShape.Pill -> Modifier.padding(bottom = 12.dp)
                DockShape.Floating -> Modifier.padding(horizontal = (s.dockMargin * 0.8f).dp, vertical = 12.dp).fillMaxWidth()
            }
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(
                        if (s.dockShape != DockShape.Pill) Alignment.BottomCenter
                        else when (s.dockAlign) { -1 -> Alignment.BottomStart; 1 -> Alignment.BottomEnd; else -> Alignment.BottomCenter },
                    )
                    .padding(bottom = (s.dockLift * 0.35f).dp)
                    .padding(horizontal = if (s.dockShape == DockShape.Pill && s.dockAlign != 0) 10.dp else 0.dp)
                    .then(mod).surface(kind, shape).padding(horizontal = 12.dp, vertical = (s.dockPadding * 0.8f).dp),
            ) {
                icons.forEach { app ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Image(app.icon, null, Modifier.size(iconSize))
                        if (s.dockLabels) Text(app.label, color = Color.White, fontSize = 9.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Suppress("unused")
private val keepFace = Icons.Filled.Face
@Suppress("unused")
private val keepInfo = Icons.Filled.Info

@Composable
private fun Modifier.verticalScrollCompat(): Modifier = this.then(Modifier.verticalScroll(rememberScrollState()))
