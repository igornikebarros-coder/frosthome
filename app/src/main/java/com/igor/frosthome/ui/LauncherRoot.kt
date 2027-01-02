package com.igor.frosthome.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement

import androidx.compose.runtime.DisposableEffect
import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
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
import com.igor.frosthome.data.LeftPage
import com.igor.frosthome.data.ReturnAnimation
import com.igor.frosthome.data.OpenAnimation
import com.igor.frosthome.data.OpenTint
import com.igor.frosthome.data.Parallax
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.TintSchedule
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.system.AppShortcut
import com.igor.frosthome.system.NotificationHub
import com.igor.frosthome.system.Shortcuts
import com.igor.frosthome.data.Actions
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
    data object HomeMenu : Sheet
    data class PickFolder(val appKeys: List<String>) : Sheet
    /** Opções de grade da tela inicial (com a tela visível atrás). */
    data object Grid : Sheet
    /** Escolher o segundo app de um par. */
    data class PairWith(val first: String) : Sheet
    /** O que o deslizar para cima no ícone faz. */
    data class IconGesture(val appKey: String) : Sheet
    /** Escolher o app que o gesto do ícone abre. */
    data class IconGestureApp(val appKey: String) : Sheet
    /** Lista de widgets. Com [stackTarget], o widget escolhido entra nessa pilha. */
    data class Widgets(val stackTarget: String? = null, val today: Boolean = false) : Sheet
    data object Hidden : Sheet
    data class TabEditor(val tab: DrawerTab?) : Sheet
    data class IconEditor(val appKey: String) : Sheet
    data class FocusPrompt(val appKey: String, val bounds: Rect) : Sheet
    /** Folha estilo iOS "Personalizar" (vidro/sistema, cores, Material You, conta-gotas). */
    data object Personalize : Sheet
    /** Editor de pilha de widgets (reordenar, adicionar, remover). */
    data class StackEditor(val stackId: String) : Sheet
}

/** Card pequeno colado ao ícone/widget. */
private sealed interface Popup {
    val bounds: Rect
    data class Item(val id: String, val where: Where, override val bounds: Rect, val folderId: String? = null) : Popup
    data class Widget(val item: HomeItem, override val bounds: Rect) : Popup
}

private class Ripple(val center: Offset, val startRadius: Float)
/** Animação "ícone vira janela": de onde o ícone estava até a tela inteira. */
private class Morph(val from: androidx.compose.ui.geometry.Rect, val icon: androidx.compose.ui.graphics.ImageBitmap, val color: Int)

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
    feed: com.igor.frosthome.system.GoogleFeed? = null,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val badges by NotificationHub.counts.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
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
    /** "Foto" desfocada da tela, mostrada atrás da pasta aberta (desfoca uma vez só, sem custo por quadro). */
    var folderSnapshot by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var capturing by remember { mutableStateOf(false) }
    var newFolder by remember { mutableStateOf<List<String>?>(null) }
    var selection by remember { mutableStateOf<Set<String>?>(null) }
    var query by remember { mutableStateOf("") }
    var resizingId by remember { mutableStateOf<String?>(null) }
    var resizeBackup by remember { mutableStateOf<HomeItem?>(null) }
    var livePersonalizeColor by remember { mutableStateOf<Color?>(null) }
    var eyedropperActive by remember { mutableStateOf(false) }
    fun startResize(id: String) {
        resizeBackup = state.home.firstOrNull { it.id == id }
        resizingId = id
    }
    fun cancelResize() {
        val b = resizeBackup
        if (b != null) vm.setHomeBounds(b.id, b.x, b.y, b.w, b.h, persist = true)
        resizeBackup = null
        resizingId = null
    }
    var showSettings by remember { mutableStateOf(false) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var ripple by remember { mutableStateOf<Ripple?>(null) }
    var morph by remember { mutableStateOf<Morph?>(null) }
    /** Último app aberto por um ícone (para a janela "voltar ao ícone"). */
    var lastLaunch by remember { mutableStateOf<Morph?>(null) }
    var lastLaunchAt by remember { mutableStateOf(0L) }
    /** Janela encolhendo até o ícone ao voltar para a tela inicial. */
    var shrink by remember { mutableStateOf<Morph?>(null) }
    /** Página Hoje em modo de edição. */
    var todayEditing by remember { mutableStateOf(false) }
    /** 0..1: desfoque da tela inicial durante a animação de abrir app. */
    val openBlur = remember { Animatable(0f) }
    var popup by remember { mutableStateOf<Popup?>(null) }
    var cameFromApp by remember { mutableStateOf(false) }
    /** Pilha de widgets → widget que está aparecendo. */
    val stackCurrent = remember { HashMap<String, Int>() }
    /** Pasta de onde um app está sendo arrastado para fora (fica invisível, mas viva, até soltar). */
    var folderDragFrom by remember { mutableStateOf<String?>(null) }
    /** A pasta de onde saiu o app fica invisível até fechar de vez (sem "piscar" ao soltar). */
    var folderGhost by remember { mutableStateOf(false) }
    /** Depois da digital, apps/pastas protegidos abrem sem pedir de novo por um tempinho. */
    var unlockedUntil by remember { mutableLongStateOf(0L) }
    /** Busca rápida (Spotlight) aberta. */
    var spotlight by remember { mutableStateOf(false) }
    /** Modo uma mão: a tela inicial desce para o polegar alcançar o topo. */
    var oneHand by remember { mutableStateOf(false) }
    val oneHandShift = animateFloatAsState(if (oneHand) 1f else 0f, spring(dampingRatio = 0.82f, stiffness = 380f), label = "oneHand")

    val s = state.settings
    val settings by rememberUpdatedState(s)
    val curState by rememberUpdatedState(state)
    val curResizing by rememberUpdatedState(resizingId)
    WallpaperAccentEffect(state.settings.accentFromWallpaper)
    val drawerOpen by remember { derivedStateOf { drawer.isOpen } }
    // Desfoque do sistema atrás da gaveta: no Vidro fosco e no estilo Desfoque
    val glass = s.uiStyle == UiStyle.Glass || s.uiStyle == UiStyle.Blur || s.uiStyle == UiStyle.Soft || s.dockStyle == DockStyle.Soft
    // Estes estilos precisam que a launcher desenhe o papel de parede (para refratar/desfocar)
    val liquid = s.uiStyle == UiStyle.Liquid || s.uiStyle == UiStyle.Blur || s.uiStyle == UiStyle.Soft ||
        s.dockStyle == DockStyle.Liquid || s.dockStyle == DockStyle.Blur || s.dockStyle == DockStyle.Soft
    // A launcher só desenha a própria cópia do papel de parede quando o efeito "Ao inclinar" precisa.
    // Nos outros casos o papel de parede é o do sistema: o desbloqueio fica igual ao de qualquer launcher.
    androidx.compose.runtime.SideEffect { Motion.bouncy = s.bouncy; Motion.feel = s.pressFeel }
    // Aparência dos contadores de notificação
    androidx.compose.runtime.SideEffect {
        BadgeLook.color = s.badgeColor
        BadgeLook.scale = s.badgeScale / 100f
        BadgeLook.left = s.badgeLeft
        BadgeLook.pulse = s.badgePulse
        BadgeLook.wiggle = s.notifWiggle
        com.igor.frosthome.system.BankShield.enabled = s.bankShield
        com.igor.frosthome.system.BankShield.extra = s.bankApps
    }
    // Com papel de parede animado de outro app, a launcher não desenha a cópia parada por cima dele
    val otherLive = remember(Backdrop.reloadToken.intValue) { WallpaperCapture.thirdPartyLive(context) }
    val ownBackdrop = liquid && !otherLive && (s.parallax == Parallax.Tilt || s.parallax == Parallax.Both)
    val backdropFade = remember { Animatable(1f) }
    val backdropFrost = when {
        s.uiStyle == UiStyle.Blur || (s.uiStyle != UiStyle.Liquid && s.uiStyle != UiStyle.Soft && s.dockStyle == DockStyle.Blur) -> 55 + s.blurDensity * 4 / 10
        s.uiStyle == UiStyle.Soft || (s.uiStyle != UiStyle.Liquid && s.dockStyle == DockStyle.Soft) -> 10 + s.softBlur * 3 / 10
        else -> s.liquidFrost
    }
    val homeEnter = remember { Animatable(1f) }
    /** 0 = tela inicial normal; sobe de 0 a 1 quando um app é aberto (efeitos Pulo / Subir / Surgir). */
    val openFx = remember { Animatable(1f) }

    // ---------- modo foco ----------
    // Só "acorda" a cada 30 s enquanto a launcher está visível
    val minuteTick = rememberTicker(30_000L)

    // Economia de bateria: liga com a economia do Android, bateria baixa ou sempre (ajuste)
    DisposableEffect(s.ecoMode) {
        fun refreshEco() { com.igor.frosthome.data.PowerSaver.active.value = com.igor.frosthome.data.PowerSaver.compute(context, s.ecoMode) }
        refreshEco()
        val rx = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context, i: android.content.Intent) = refreshEco()
        }
        val f = android.content.IntentFilter().apply {
            addAction(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(android.content.Intent.ACTION_BATTERY_LOW)
            addAction(android.content.Intent.ACTION_BATTERY_OKAY)
            addAction(android.content.Intent.ACTION_POWER_CONNECTED)
            addAction(android.content.Intent.ACTION_POWER_DISCONNECTED)
        }
        androidx.core.content.ContextCompat.registerReceiver(context, rx, f, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(rx) } }
    }
    val eco = com.igor.frosthome.data.PowerSaver.active.value
    // Rotina valendo agora (perfil por horário)
    val activeRoutine = remember(s.routines, minuteTick) {
        val c = java.util.Calendar.getInstance()
        val dow = c.get(java.util.Calendar.DAY_OF_WEEK)
        val min = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
        s.routines.firstOrNull { it.activeAt(dow, min) }
    }
    val focusActive = remember(s, minuteTick, activeRoutine) { focusNow(s) || activeRoutine?.focus == true }
    val grayFocus = focusActive && s.focusGray
    /** Dock da rotina (se ela tiver um) no lugar do dock normal. */
    val dockOverride = remember(activeRoutine, state.apps) {
        activeRoutine?.dock?.filter { it in state.apps }?.takeIf { it.isNotEmpty() }?.map(Ids::app)
    }
    /** Dock inteligente: apps que você costuma abrir nesta hora. */
    val smartDock = remember(s.smartDock, s.smartDockCount, minuteTick, state.dock, dockOverride, state.apps, state.hidden) {
        if (!s.smartDock) emptyList()
        else {
            val shown = (dockOverride ?: state.dock).toSet()
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val valid = { k: String -> k in state.apps && k !in state.hidden && Ids.app(k) !in shown }
            val list = vm.launchStats.forHour(hour, s.smartDockCount, valid).ifEmpty { vm.launchStats.top(s.smartDockCount, valid) }
            list.map(Ids::app)
        }
    }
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
    val env = remember(state.apps, state.folders, badges, s.badgeStyle, locked, s.privateApps, state.pairs, s.folderNames, s.folderIconScale, s.folderBg) {
        TileEnv(state.apps, state.folders, badges, s.badgeStyle, locked, s.privateApps, state.pairs, s.folderNames, s.folderIconScale / 100f, s.folderBg)
    }

    // ---------- páginas ----------
    val todayOffset = if (s.leftPage != LeftPage.None) 1 else 0
    val useFeed = s.leftPage == LeftPage.Google && feed != null
    val totalPages = state.pageCount + todayOffset
    // Com o feed do Google à esquerda a tela infinita fica desligada (o feed precisa ser a "borda")
    val pageMap = remember(s.infinitePages, totalPages, useFeed) { PageMap(s.infinitePages && totalPages > 1 && !useFeed, totalPages) }
    val curMap by rememberUpdatedState(pageMap)
    // Ligar/desligar a tela infinita recria o pager já na primeira página da tela inicial
    val pagerState = androidx.compose.runtime.key(pageMap.infinite) {
        rememberPagerState(initialPage = pageMap.start(todayOffset)) { curMap.count }
    }
    val lastReal = remember { intArrayOf(todayOffset) }
    LaunchedEffect(pagerState, pageMap) {
        // Página adicionada/removida no modo infinito: continua na mesma página real
        if (pageMap.infinite && pageMap.real(pagerState.currentPage) != lastReal[0].coerceIn(0, totalPages - 1)) {
            pagerState.scrollToPage(pageMap.start(lastReal[0].coerceIn(0, totalPages - 1)))
        }
        snapshotFlow { pagerState.currentPage }.collect {
            val r = curMap.real(it)
            lastReal[0] = r
            vm.currentPage = (r - todayOffset).coerceAtLeast(0)
        }
    }
    val curToday by rememberUpdatedState(todayOffset)
    fun homePage() = (curMap.real(pagerState.currentPage) - curToday).coerceAtLeast(0)
    // Saiu da página Hoje: sai do modo de edição dela
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { if (curToday != 1 || curMap.real(it) != 0) todayEditing = false }
    }

    fun goToReal(real: Int) = scope.launch { pagerState.animateScrollToPage(curMap.nearest(pagerState.currentPage, real)) }

    // Rotina começou: vai para a página dela e avisa
    var lastRoutine by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeRoutine?.id) {
        val rt = activeRoutine
        if (rt != null && rt.id != lastRoutine) {
            if (lastRoutine != null || rt.page >= 0) {
                Toast.makeText(context, "Rotina \"${rt.name}\" ativa", Toast.LENGTH_SHORT).show()
            }
            if (rt.page >= 0 && rt.page < state.pageCount) goToReal(curToday + rt.page)
        }
        lastRoutine = rt?.id
    }


    // ---------- feed do Google ----------
    LaunchedEffect(useFeed) {
        if (useFeed) feed?.connect() else feed?.disconnect()
    }
    LaunchedEffect(useFeed, pagerState) {
        val f = feed ?: return@LaunchedEffect
        if (!useFeed) return@LaunchedEffect
        // Quando o feed fecha (arrastando nele), volta para a 1ª página da tela inicial
        f.onClosed = { scope.launch { if (pagerState.currentPage == 0) pagerState.scrollToPage(1) } }
        // Arrastar da 1ª página para a esquerda puxa o feed junto com o dedo
        snapshotFlow { pagerState.currentPage + pagerState.currentPageOffsetFraction to pagerState.isScrollInProgress }
            .collect { (pos, moving) ->
                if (f.status != com.igor.frosthome.system.GoogleFeed.Status.Ready) return@collect
                if (pos < 1f) {
                    f.startScroll()
                    f.scroll(1f - pos)
                    if (!moving) f.endScroll()
                } else if (f.isScrolling) {
                    f.scroll(0f)
                    f.endScroll()
                }
            }
    }

    // ---------- ações ----------
    /** Pede a digital (se ainda não pediu há pouco) e então executa [block]. */
    fun withAuth(title: String, block: () -> Unit) {
        val act = context as? Activity
        if (System.currentTimeMillis() < unlockedUntil) { block(); return }
        if (act == null) { unlockedUntil = System.currentTimeMillis() + 60_000; block(); return }
        SystemActions.authenticate(act, title) {
            unlockedUntil = System.currentTimeMillis() + 60_000
            block()
        }
    }

    fun launchApp(app: AppInfo, bounds: Rect) {
        if (app.key in settings.privateApps && System.currentTimeMillis() >= unlockedUntil) {
            withAuth("Abrir ${app.label}") { launchApp(app, bounds) }
            return
        }
        oneHand = false
        vm.recordLaunch(app.key)
        cameFromApp = true
        lastLaunch = if (bounds.isEmpty) null else Morph(
            androidx.compose.ui.geometry.Rect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat()),
            app.icon, app.color,
        )
        lastLaunchAt = System.currentTimeMillis()
        popup = null
        val style = when (settings.openAnimation) {
            OpenAnimation.System, OpenAnimation.Pop, OpenAnimation.Slide -> 0
            OpenAnimation.Reveal -> 2
            OpenAnimation.Fade -> 4
            else -> 1
        }
        // Efeito da tela inicial enquanto o app abre (Pop encolhe, Slide sobe)
        if (settings.openAnimation == OpenAnimation.Pop || settings.openAnimation == OpenAnimation.Slide || settings.openAnimation == OpenAnimation.Fade) {
            scope.launch { openFx.snapTo(0f); openFx.animateTo(1f, tween((260 / settings.animSpeed.k).toInt().coerceAtLeast(120))) }
        }
        if (settings.openAnimation == OpenAnimation.Window && !bounds.isEmpty) {
            morph = Morph(
                androidx.compose.ui.geometry.Rect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat()),
                app.icon, app.color,
            )
            scope.launch {
                delay(200)
                SystemActions.launch(context, app, null, null, 3)
            }
            return
        }
        if (settings.openAnimation == OpenAnimation.Liquid && !bounds.isEmpty) {
            ripple = Ripple(Offset(bounds.exactCenterX(), bounds.exactCenterY()), bounds.width() / 2.5f)
        }
        SystemActions.launch(context, app, bounds.takeUnless { it.isEmpty }, view, style)
    }

    /**
     * Abre a pasta: antes tira uma "foto" da tela (PixelCopy, na GPU), desfoca uma vez
     * numa versão pequena e só então mostra a pasta. Assim a animação só mexe em transparência.
     */
    fun showFolder(fid: String, origin: Offset?, delayMs: Long = 0) {
        // Android 12+: desfoque nativo na GPU (RenderEffect) — abre na hora, sem atraso de PixelCopy nem piscar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || settings.folderBlur == 0) {
            if (delayMs > 0) {
                scope.launch {
                    delay(delayMs)
                    folderSnapshot = null; folderOrigin = origin; openFolder = fid
                }
            } else {
                folderSnapshot = null; folderOrigin = origin; openFolder = fid
            }
            return
        }
        val win = (context as? Activity)?.window
        val w = view.width
        val h = view.height
        if (win == null || w <= 0 || h <= 0 || capturing) {
            folderSnapshot = null; folderOrigin = origin; openFolder = fid
            return
        }
        capturing = true
        scope.launch {
            if (delayMs > 0) delay(delayMs)
            var done = false
            val finish: (androidx.compose.ui.graphics.ImageBitmap?) -> Unit = { img ->
                if (!done) {
                    done = true
                    capturing = false
                    folderSnapshot = img
                    folderOrigin = origin
                    openFolder = fid
                }
            }
            val small = android.graphics.Bitmap.createBitmap((w / 5).coerceAtLeast(1), (h / 5).coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            runCatching {
                android.view.PixelCopy.request(win, small, { result ->
                    if (result == android.view.PixelCopy.SUCCESS) {
                        scope.launch {
                            val radius = (2 + settings.folderBlur / 100f * 9f).roundToInt()
                            val blurred = withContext(Dispatchers.Default) { Backdrop.blurSnapshot(small, radius) }
                            finish(blurred.asImageBitmap())
                        }
                    } else finish(null)
                }, android.os.Handler(android.os.Looper.getMainLooper()))
            }.onFailure { finish(null) }
            // segurança: se a foto demorar, abre assim mesmo
            delay(140)
            finish(null)
        }
    }

    fun open(id: String, bounds: Rect) {
        if (Ids.isShortcut(id)) {
            if (!Shortcuts.startPinned(context, id, state.apps, bounds)) state.apps[Ids.shortcutApp(id)]?.let { launchApp(it, bounds) }
            return
        }
        if (Ids.isPair(id)) {
            val pr = state.pairs[Ids.raw(id)] ?: return
            val a = state.apps[pr.first]; val b = state.apps[pr.second]
            if (a != null && b != null) SystemActions.launchPair(context, a, b)
            return
        }
        if (Ids.isFolder(id)) {
            val f = state.folders[Ids.raw(id)]
            val origin = if (bounds.isEmpty) null else Offset(bounds.exactCenterX(), bounds.exactCenterY())
            if (f?.locked == true) withAuth("Abrir a pasta ${f.name}") { showFolder(f.id, origin) }
            else showFolder(Ids.raw(id), origin)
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
            code == "today" -> if (curToday == 1) goToReal(0)
            code == "settings" -> showSettings = true
            code == "focus" -> toggleFocus()
            code == "spotlight" -> spotlight = true
            code == "one_hand" -> oneHand = !oneHand
            code == "flashlight" -> Torch.toggle(context)
            code == "camera" -> runCatching {
                context.startActivity(Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            code == "assistant" -> runCatching {
                context.startActivity(Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { runCatching { context.startActivity(Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            code == "wallpaper_next" -> scope.launch { WallpaperRotator.next(context, force = true) }
        }
    }

    fun iconSwipe(id: String) {
        when {
            Ids.isFolder(id) -> if (settings.iconSwipeUp) state.folders[Ids.raw(id)]?.apps?.firstOrNull()?.let { k -> state.apps[k]?.let { launchApp(it, Rect()) } }
            Ids.isApp(id) -> {
                val g = settings.iconGestures[Ids.raw(id)]
                when {
                    g == null -> if (settings.iconSwipeUp) popup = Popup.Item(id, Where.Home, Rect())
                    g.startsWith("sc:") -> {
                        val (pkg, scId) = g.removePrefix("sc:").split("|", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
                        val app = state.apps[Ids.raw(id)]
                        scope.launch {
                            val sc = app?.let { withContext(Dispatchers.IO) { Shortcuts.forApp(context, it) } }
                                ?.firstOrNull { it.info.id == scId && it.info.`package` == pkg }
                            if (sc != null) Shortcuts.start(context, sc) else app?.let { launchApp(it, Rect()) }
                        }
                    }
                    else -> perform(g)
                }
            }
        }
    }

    fun closeAll() {
        sheet = null; openFolder = null; newFolder = null; selection = null; popup = null
        resizingId = null; showSettings = false; drag.clear(); folderDragFrom = null
        spotlight = false; oneHand = false
        drawer.close()
        if (curMap.real(pagerState.currentPage) != curToday) goToReal(curToday)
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
        if (src == DragSource.Folder) {
            // App tirado de dentro da pasta: sai da pasta e vai para onde foi solto
            val fid = folderDragFrom
            folderDragFrom = null
            openFolder = null
            if (fid == null || !Ids.isApp(it.id)) return
            val key = Ids.raw(it.id)
            val st = curState
            when {
                overDock -> if (it.id !in st.dock && st.dock.size < st.settings.dockMaxIcons) {
                    vm.removeFromFolder(fid, key); vm.addToDock(it.id)
                } else Toast.makeText(context, "O dock está cheio", Toast.LENGTH_SHORT).show()
                m != null -> if (m != Ids.folder(fid)) {
                    vm.removeFromFolder(fid, key)
                    vm.homeMerge(it.id, m)
                }
                t != null -> {
                    vm.removeFromFolder(fid, key)
                    vm.placeOnHome(it.id, t.page, t.x, t.y)
                }
            }
            return
        }
        when {
            overDock && Ids.isIcon(it.id) -> if (src != DragSource.Dock) vm.addToDock(it.id)
            m != null && (Ids.isWidget(it.id) || Ids.glassCode(it.id) != null) -> {
                if (!vm.stackWith(m, it.id)) Toast.makeText(context, "Não deu para juntar os widgets", Toast.LENGTH_SHORT).show()
            }
            m != null -> {
                val fid = vm.homeMerge(it.id, m)
                if (fid != null && Ids.isApp(m)) showFolder(fid, null)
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
    /** Arrastar um app para fora da pasta aberta: a pasta some e o app vai para a tela inicial/dock. */
    val folderDetach = remember {
        object : GridDetach {
            override fun shouldDetach(id: String, window: Offset) = true
            override fun onDetach(id: String, window: Offset, size: IntSize, grab: Offset) {
                folderDragFrom = openFolder
                folderGhost = true
                if (drawer.isOpen) { drawer.close(); query = "" }
                drag.start(HomeItem(id, homePage(), 0, 0), DragSource.Folder, window, grab, size)
            }
            override fun onMove(window: Offset) =
                drag.move(window, homePage(), curState.home, settings.homeColumns, settings.homeRows, edgePx)
            override fun onDrop(window: Offset) = curDrop()
        }
    }
    val dockDetach = remember { externalDetach(DragSource.Dock) }

    // ---------- efeitos ----------
    LaunchedEffect(Unit) { vm.homePressed.collect { closeAll() } }
    LaunchedEffect(openFolder) {
        if (openFolder == null) { delay(350); if (openFolder == null) folderSnapshot = null }
    }
    // Widget novo: mostra a página onde ele entrou
    LaunchedEffect(Unit) {
        vm.jumpToPage.collect { page ->
            drawer.close()
            if (homePage() != page) {
                goToReal(page + curToday)
                Toast.makeText(context, "Widget adicionado na página ${page + 1}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { drawer.isOpen }.distinctUntilChanged().collect { isOpen ->
            if (!isOpen) {
                query = ""; selection = null
                keyboard?.hide(); focusManager.clearFocus()
            }
        }
    }

    // Ícones de vidro que seguem o modo claro/escuro do sistema
    val sysDark = androidx.compose.foundation.isSystemInDarkTheme()
    LaunchedEffect(sysDark) { vm.onSystemDark(sysDark) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    // Papel de parede vivo: confere a cada minuto se a cena mudou (horário a cada 15 min ou o tempo lá fora)
    LaunchedEffect(s.liveWallpaper, s.liveScene, s.liveSeed, s.liveWeather, s.liveLock) {
        if (!s.liveWallpaper) return@LaunchedEffect
        while (true) {
            com.igor.frosthome.data.LiveWallpaper.update(context, s)
            // Com a launcher fechada (tela apagada, outro app) confere bem menos vezes
            val started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            delay(if (started) 60_000 else 5 * 60_000L)
        }
    }

    // Saiu da launcher (tela apagou, abriu app): apps protegidos voltam a pedir digital
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        unlockedUntil = 0L
        oneHand = false
        spotlight = false
        // Tela apagou: deixa TUDO no estado final já agora. Assim, ao desbloquear, o primeiro quadro
        // já é a tela inicial pronta — nada aparece "depois" (era isso que fazia a imagem saltar).
        if (!cameFromApp) {
            ripple = null
            popup = null
            scope.launch {
                openBlur.snapTo(0f)
                homeEnter.snapTo(1f)
                Backdrop.settle.snapTo(1f)
                backdropFade.snapTo(1f)
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        ripple = null
        morph = null
        scope.launch { openBlur.snapTo(0f) }
        popup = null
        // Ao desbloquear a tela não há animação: a tela inicial aparece na hora.
        // A "acomodada" dos ícones só acontece quando você volta de um app.
        if (cameFromApp) {
            cameFromApp = false
            // Voltar ao ícone: só se o app foi aberto há menos de 30 min (senão o ícone pode ter mudado de lugar)
            if (settings.returnAnimation == ReturnAnimation.ToIcon && System.currentTimeMillis() - lastLaunchAt < 30 * 60_000L) {
                shrink = lastLaunch
            }
            scope.launch {
                openFx.snapTo(1f)
                if (settings.returnAnimation == ReturnAnimation.None) homeEnter.snapTo(1f)
                else {
                    homeEnter.snapTo(0f)
                    // Com rebote: a tela "quica" de leve ao assentar (estilo HyperOS 4)
                    val k = settings.animSpeed.k
                    homeEnter.animateTo(1f, if (settings.bouncy) spring(dampingRatio = 0.55f, stiffness = 380f * k * k) else spring(dampingRatio = 0.82f, stiffness = 520f * k * k))
                }
            }
        } else {
            // Desbloqueio: sem nenhuma animação nem revelação atrasada do vidro/fundo
            scope.launch {
                homeEnter.snapTo(1f)
                Backdrop.settle.snapTo(1f)
                backdropFade.snapTo(1f)
            }
        }
    }

    // Liquid Glass: carrega o papel de parede para refratar
    val needsBackdrop = Backdrop.sharp == null
    val reloadToken = Backdrop.reloadToken.intValue
    LaunchedEffect(liquid, rootSize, backdropFrost, needsBackdrop, reloadToken, ownBackdrop) {
        if (liquid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Backdrop.load(context, rootSize.width, rootSize.height, backdropFrost, overscale = if (ownBackdrop) 1.06f else 1f)
            if (!ownBackdrop) Backdrop.setParallax(0f, 0f)
        }
    }
    // Print automático do papel de parede quando ele não pode ser lido (animado de outro app)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // Papel de parede automático e cópia semanal: conferidos ao voltar para a tela inicial
        if (settings.wallRotateHours > 0) scope.launch { WallpaperRotator.next(context, hours = settings.wallRotateHours) }
        if (settings.weeklyBackup) vm.weeklyBackupIfDue()
        if (false && liquid && WallpaperCapture.shouldAutoCapture(context)) scope.launch {
            delay(700) // deixa a animação de volta terminar
            WallpaperCapture.capture(context)
        }
    }
    LaunchedEffect(liquid, ownBackdrop) {
        if (liquid && ownBackdrop) snapshotFlow { drawer.progress + homeEnter.value + pagerState.currentPageOffsetFraction }.collect { Backdrop.bump() }
    }

    // Segurar um ícone da tela inicial: os ícones balançam (modo de edição, como no iOS) enquanto o menu está aberto
    val jiggleLevel = animateFloatAsState(
        if ((popup as? Popup.Item)?.where == Where.Home) 1f else 0f,
        animationSpec = tween(220), label = "jiggle",
    )

    // Popup de um ícone aberto (segurar): a tela inicial recua um pouco, como se os outros ícones saíssem
    val popupLevel = animateFloatAsState(
        if (popup != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f), label = "popupLvl",
    )

    // Cascata dos ícones (lida pela grade): saem ao abrir Ajustes/Menu da tela inicial, voltam em cascata ao fechar/soltar
    val introAnim = remember { Animatable(1f) }
    var introFallOn by remember { mutableStateOf(false) }
    var unlockJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var pendingUnlock by remember { mutableStateOf(false) }
    val unlockMs by rememberUpdatedState(s.unlockMs)
    val menuOpen = showSettings || sheet == Sheet.HomeMenu
    val curMenuOpen by rememberUpdatedState(menuOpen)

    fun playUnlockAnim() {
        if (curMenuOpen) return
        unlockJob?.cancel()
        unlockJob = scope.launch {
            try {
                introFallOn = true
                introAnim.snapTo(0f)
                kotlinx.coroutines.delay(UNLOCK_DELAY_MS)
                introAnim.animateTo(1f, tween(unlockMs.coerceIn(350, 1400), easing = FastOutSlowInEasing))
            } finally {
                introFallOn = false
                if (!curMenuOpen && introAnim.value < 0.999f) {
                    introAnim.snapTo(1f)
                }
            }
        }
    }

    LaunchedEffect(menuOpen) {
        if (menuOpen) {
            unlockJob?.cancel()
            introFallOn = false
            introAnim.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
        } else if (introAnim.value < 0.999f) {
            introFallOn = false
            // Breve pausa para o menu/Ajustes começar a sair e a cascata aparecer limpa na tela
            kotlinx.coroutines.delay(50L)
            introAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    // Desbloqueou o celular: escuta SCREEN_OFF e USER_PRESENT (com RECEIVER_EXPORTED no Android 14–16)
    // e também dispara no ON_RESUME caso o broadcast chegue antes da Activity retomar o foco
    DisposableEffect(Unit) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context?, i: android.content.Intent?) {
                when (i?.action) {
                    android.content.Intent.ACTION_SCREEN_OFF -> {
                        pendingUnlock = true
                        unlockJob?.cancel()
                    }
                    android.content.Intent.ACTION_USER_PRESENT -> {
                        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            pendingUnlock = false
                            playUnlockAnim()
                        } else {
                            pendingUnlock = true
                        }
                    }
                }
            }
        }
        val filter = android.content.IntentFilter().apply {
            addAction(android.content.Intent.ACTION_SCREEN_OFF)
            addAction(android.content.Intent.ACTION_USER_PRESENT)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED,
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (pendingUnlock) {
            val km = context.getSystemService(android.app.KeyguardManager::class.java)
            if (km == null || !km.isKeyguardLocked) {
                pendingUnlock = false
                playUnlockAnim()
            }
        }
    }

    // Menu da tela inicial: a tela encolhe e sobe enquanto a bandeja de baixo aparece
    val menuLevel = animateFloatAsState(
        if (sheet == Sheet.HomeMenu) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f), label = "menu",
    )

    // Desfoque do sistema (só no Vidro fosco)
    val overlayLevel = animateFloatAsState(
        if ((sheet != null && sheet != Sheet.Grid && sheet != Sheet.Personalize) || popup != null || (openFolder != null && folderDragFrom == null) || newFolder != null || spotlight) 1f else 0f,
        animationSpec = tween(280), label = "overlay",
    )
    // Desfoque dos apps (Android 12+): atrás da gaveta e atrás de uma pasta aberta
    val folderLevel = animateFloatAsState(
        if (openFolder?.let { it in state.folders } == true && folderDragFrom == null) 1f else 0f,
        animationSpec = tween(260), label = "folderBlur",
    )
    val drawerBlurPx = with(density) { (s.drawerBlur / 100f * 30f).dp.toPx() }
    val folderBlurPx = with(density) { (s.folderBlur / 100f * 30f).dp.toPx() }
    val openBlurPx = with(density) { (12f + s.openDensity / 100f * 28f).dp.toPx() }
    fun androidx.compose.ui.graphics.GraphicsLayerScope.blurBy(radius: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val q = (radius / 12f).roundToInt() * 12f // passos largos: recria o BlurEffect no máximo 2-3x na animação
        renderEffect = if (q >= 4f) androidx.compose.ui.graphics.BlurEffect(q, q, androidx.compose.ui.graphics.TileMode.Decal) else null
    }

    val window = (context as? Activity)?.window
    LaunchedEffect(window, glass, s.blur) {
        if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@LaunchedEffect
        if (!glass || !s.blur) { window.setBackgroundBlurRadius(0); return@LaunchedEffect }
        snapshotFlow {
            val lvl = max(drawer.progress, overlayLevel.value * 0.8f)
            when {
                lvl < 0.15f -> 0
                lvl < 0.70f -> 36
                else -> 64
            }
        }
            .distinctUntilChanged()
            .collect { window.setBackgroundBlurRadius(it) }
    }

    BackHandler(enabled = drawerOpen) { if (selection != null) selection = null else drawer.close() }
    BackHandler(enabled = resizingId != null) { cancelResize() }

    Box(
        Modifier
            .fillMaxSize()
            // Some por um instante enquanto o print do papel de parede é tirado
            .graphicsLayer {
                alpha = if (WallpaperCapture.hiding) 0f else 1f
                // Modo foco visual: a launcher fica em preto e branco (menos vontade de abrir app)
                renderEffect = if (grayFocus && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    android.graphics.RenderEffect.createColorFilterEffect(
                        android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix().apply { setSaturation(0f) })
                    ).asComposeRenderEffect()
                } else null
            }
            .onSizeChanged {
                rootSize = it
                drawer.heightPx = it.height.toFloat().coerceAtLeast(1f)
            }
    ) {
        if (ownBackdrop && Backdrop.available) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = backdropFade.value }.backdropWindow())
        }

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
                                    // Deslizar para os lados no dock (gesto próprio); fora do dock é a troca de página
                                    else if (abs(total.x) > slop && inDock && (settings.gesture(Gesture.DockLeft) != "none" || settings.gesture(Gesture.DockRight) != "none")) { mode = 3; c.consume() }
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
                                        // Modo uma mão: puxar para baixo perto do rodapé (dock)
                                        !drawer.isOpen && !draggingDrawer && dy > 0 && settings.oneHandSwipe && down.position.y > size.height * 0.72f ->
                                            if (!fired) { fired = true; oneHand = !oneHand }
                                        oneHand && !draggingDrawer && dy < 0 -> if (!fired) { fired = true; oneHand = false }
                                        !drawer.isOpen && !draggingDrawer && dy > 0 -> if (!fired) { fired = true; perform(settings.gesture(Gesture.SwipeDown)) }
                                        !fired -> { draggingDrawer = true; drawer.dragBy(dy) }
                                    }
                                }
                                2 -> {
                                    zoom *= ev.calculateZoom()
                                    pan += ev.calculatePan()
                                    ev.changes.forEach { it.consume() }
                                }
                                3 -> {
                                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    total += c.positionChange()
                                    c.consume()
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
                                    pan.x < -110.dp.toPx() -> Gesture.TwoLeft
                                    pan.x > 110.dp.toPx() -> Gesture.TwoRight
                                    else -> null
                                }
                                if (g != null) perform(settings.gesture(g))
                            }
                            3 -> when {
                                total.x < -70.dp.toPx() -> perform(settings.gesture(Gesture.DockLeft))
                                total.x > 70.dp.toPx() -> perform(settings.gesture(Gesture.DockRight))
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (!drag.active && curResizing == null && popup == null && openFolder == null && !drawer.isOpen && sheet == null) {
                                perform(settings.gesture(Gesture.DoubleTap))
                            }
                        },
                        // Na página Hoje, segurar entra no modo de edição dela (não no menu da tela inicial)
                        onLongPress = {
                            if (!drag.active && curResizing == null && popup == null && openFolder == null && !drawer.isOpen && sheet == null) {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                if (curToday == 1 && curMap.real(pagerState.currentPage) == 0) todayEditing = true
                                else sheet = Sheet.HomeMenu
                            }
                        },
                    )
                }
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = drawer.progress
                        val e = homeEnter.value
                        // Animação ao voltar de um app
                        val (enterScale, enterAlpha, enterY) = when (settings.returnAnimation) {
                            ReturnAnimation.Settle, ReturnAnimation.ToIcon -> Triple(1.06f - 0.06f * e, 0.6f + 0.4f * e, 0f)
                            ReturnAnimation.Zoom -> Triple(0.86f + 0.14f * e, 0.3f + 0.7f * e, 0f)
                            ReturnAnimation.Rise -> Triple(1f, 0.4f + 0.6f * e, (1f - e) * 70.dp.toPx())
                            ReturnAnimation.None -> Triple(1f, 1f, 0f)
                            ReturnAnimation.Fade -> Triple(1f, e, 0f)
                            ReturnAnimation.Drop -> Triple(1f, 0.7f + 0.3f * e, (e - 1f) * 80.dp.toPx())
                            ReturnAnimation.Blur -> Triple(1.02f - 0.02f * e, 0.5f + 0.5f * e, 0f)
                        }
                        // Abrir com Pulo / Subir / Surgir: a tela inicial encolhe, sobe ou some enquanto o app entra
                        val fx = openFx.value
                        val fxScale = if (settings.openAnimation == OpenAnimation.Pop) 1f - 0.08f * (1f - fx) else 1f
                        val fxY = if (settings.openAnimation == OpenAnimation.Slide) -(1f - fx) * 90.dp.toPx() else 0f
                        val fxAlpha = if (settings.openAnimation == OpenAnimation.Fade) 0.4f + 0.6f * fx else 1f
                        alpha = ((1f - p) * enterAlpha * fxAlpha * (if (folderSnapshot != null) 1f - folderLevel.value else 1f)).coerceIn(0f, 1f)
                        translationY = enterY + fxY + oneHandShift.value * size.height * 0.4f - menuLevel.value * size.height * 0.06f
                        val sc = (1f - 0.07f * p) * enterScale * fxScale * (1f - 0.2f * menuLevel.value) * (1f - 0.04f * popupLevel.value)
                        scaleX = sc; scaleY = sc
                        // Com a gaveta toda aberta a tela inicial nem é desenhada: sem desfoque à toa
                        // Entrar desfocado: a tela inicial clareia saindo do borrão ao voltar de um app
                        val backBlur = if (settings.returnAnimation == ReturnAnimation.Blur) (1f - e) * 14f else 0f
                        // Com uma folha ou popup aberto, a tela inicial desfoca por trás para o texto ficar legível
                        val overlayBlur = (if (sheet == Sheet.HomeMenu) 0f else overlayLevel.value) * 28.dp.toPx()
                        if (p < 0.999f || backBlur > 0.01f || overlayBlur > 0.01f) {
                            blurBy(max(max(max(p * drawerBlurPx, openBlur.value * openBlurPx), backBlur), overlayBlur))
                        } else {
                            renderEffect = null
                        }
                    }
            ) {
                // Sem foco (ex.: tirando print, painel de notificações): animações dos widgets pausadas
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalWidgetMotion provides (androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused && !eco),
                    LocalLivePersonalizeColor provides livePersonalizeColor,
                ) {
                HomeScreen(
                    state = state,
                    env = env,
                    vm = vm,
                    widgets = widgets,
                    drag = drag,
                    pagerState = pagerState,
                    pageMap = pageMap,
                    todayOffset = todayOffset,
                    ownBackdrop = ownBackdrop,
                    resizingId = resizingId,
                    onDoneResize = { resizeBackup = null; resizingId = null; vm.commit() },
                    onCancelResize = { cancelResize() },
                    onOpen = ::open,
                    onItemMenu = { id, inDock, b -> popup = Popup.Item(id, if (inDock) Where.Dock else Where.Home, b) },
                    onWidgetMenu = { item, b -> popup = Popup.Widget(item, b) },
                    onSearch = { perform("search") },
                    onDrop = { drop() },
                    onIconSwipeUp = if (s.iconSwipeUp || s.iconGestures.isNotEmpty()) { id -> iconSwipe(id) } else null,
                    dockDetach = dockDetach,
                    stackCurrent = stackCurrent,
                    gridGuides = sheet == Sheet.Grid,
                    dockOverride = dockOverride,
                    smartDock = smartDock,
                    enterProgress = homeEnter.asState(),
                    introProgress = introAnim.asState(),
                    jiggleLevel = jiggleLevel,
                    introFall = introFallOn,
                    today = {
                        if (s.leftPage == LeftPage.Google) GoogleFeedPage(feed, onSettings = { showSettings = true })
                        else TodayPage(
                            state, focusActive, onToggleFocus = { toggleFocus() }, onOpenApp = { launchApp(it, Rect()) },
                            widgets = widgets,
                            onAddWidget = { sheet = Sheet.Widgets(today = true) },
                            editing = todayEditing,
                            onEditingChange = { todayEditing = it },
                            onResize = { id, sz -> vm.setTodaySize(id, sz) },
                            onAddSection = { k -> vm.addTodayWidget(k) },
                            onRemoveWidget = { id ->
                                vm.checkpoint(when { id.startsWith("t:") -> "Seção removida"; id.startsWith("a:") -> "App removido"; else -> "Widget removido" }).forEach { widgets.delete(it) }
                                if (Ids.isWidget(id)) vm.deleteHostLater(Ids.widgetId(id))
                                vm.removeTodayWidget(id)
                            },
                            onMoveWidget = { id, d -> vm.moveTodayWidget(id, d) },
                            onUpdateSettings = { change -> vm.updateSettings(change) },
                        )
                    },
                )
                }
            }
        }

        // Modo uma mão: o espaço de cima mostra a hora e um toque volta ao normal
        if (oneHandShift.value > 0.01f) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.4f * oneHandShift.value)
                    .graphicsLayer { alpha = oneHandShift.value }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { oneHand = false },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 18.dp)) {
                    ClockWidget(s.clock24h, 120.dp)
                    Text("Toque aqui ou deslize para cima para voltar", style = LabelStyle, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        // ---------- Gaveta ----------
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawer.progress
                    when (settings.drawerOpenAnim) {
                        "zoom" -> {
                            // Zoom: a gaveta cresce do centro
                            val sc = 0.82f + 0.18f * p
                            scaleX = sc; scaleY = sc
                            alpha = if (p <= 0.001f) 0f else p
                        }
                        "dobra" -> {
                            // Dobra: a gaveta abre como uma folha girando na base
                            cameraDistance = 14f * this.density
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                            rotationX = (1f - p) * -70f
                            translationY = (1f - p) * size.height * 0.2f
                            alpha = if (p <= 0.001f) 0f else 1f
                        }
                        else -> {
                            // Subir: a gaveta sobe com desaceleração no fim, cresce um pouco
                            // do dock para o tamanho cheio e aparece já nos primeiros 40% do curso
                            val ease = 1f - (1f - p) * (1f - p) * (1f - p)
                            translationY = (1f - ease) * size.height
                            val sc = 0.94f + 0.06f * ease
                            scaleX = sc; scaleY = sc
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                            alpha = (p / 0.4f).coerceIn(0f, 1f)
                        }
                    }
                    // atrás de uma pasta aberta a "foto" desfocada cobre a gaveta
                    if (folderSnapshot != null) alpha *= 1f - folderLevel.value
                    // Popup ou pasta aberta na gaveta: a gaveta desfoca por trás na GPU, como na tela inicial
                    val drawerPopupBlur = if (popup != null) 28.dp.toPx() * p else 0f
                    val drawerFolderBlur = if (folderSnapshot == null) folderLevel.value * folderBlurPx * p else 0f
                    val dBlur = max(drawerPopupBlur, drawerFolderBlur)
                    if (dBlur > 0.5f) blurBy(dBlur) else renderEffect = null
                }
        ) {
            // Deitado: mais colunas na gaveta (a tela fica larga)
            val landDrawer = isLandscape()
            val drawerState = remember(state, landDrawer) {
                if (landDrawer) state.copy(settings = state.settings.copy(drawerColumns = state.settings.drawerColumns + 3)) else state
            }
            DrawerScreen(
                state = drawerState,
                introProgress = introAnim.asState(),
                introFall = introFallOn,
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
                onItemMenu = { id, b -> popup = Popup.Item(id, Where.Drawer, b) },
                onOpenSettings = { showSettings = true },
                onMergeToFolder = { dragged, target ->
                    val fid = vm.mergeInDrawer(dragged, target)
                    if (fid != null && Ids.isApp(target)) showFolder(fid, null)
                },
                onHiddenApps = { openHidden() },
                onEditTab = { tab -> sheet = Sheet.TabEditor(tab) },
                onToggleFocus = { toggleFocus() },
                homeDetach = drawerDetach,
            )
        }

        // ---------- Foto desfocada atrás da pasta ----------
        folderSnapshot?.let { img ->
            androidx.compose.foundation.Image(
                img, null,
                contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.Low,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = folderLevel.value },
            )
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = folderLevel.value }.background(Color.Black.copy(alpha = 0.28f)))

        // ---------- Spotlight ----------
        SpotlightOverlay(
            visible = spotlight,
            state = state,
            vm = vm,
            env = env,
            focusActive = focusActive,
            onOpen = ::open,
            onLong = { id, b -> spotlight = false; popup = Popup.Item(id, Where.Drawer, b) },
            onClose = { spotlight = false },
        )

        // ---------- Pasta aberta ----------
        val folder = openFolder?.let { state.folders[it] }
        val shownFolder = retain(folder)
        val mode = s.folderOpenMode
        val maxGrid = (screenHeightDp * (if (mode == FolderOpenMode.FullScreen) 72 else s.folderHeightPct) / 100).dp
        // Enquanto um app é arrastado para fora, a pasta fica invisível mas continua viva (o gesto é dela)
        LaunchedEffect(openFolder) { if (openFolder != null) folderGhost = false }
        val folderHidden by animateFloatAsState(if (folderGhost) 0f else 1f, tween(140), label = "folderOut")
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = folderHidden }) {
        FolderHost(
            visible = folder != null,
            mode = mode,
            origin = folderOrigin,
            rootSize = rootSize,
            widthPct = s.folderWidthPct,
            folderSize = s.folderSize,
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
                    onItemMenu = { id, b -> popup = Popup.Item(id, Where.Folder, b, shownFolder.id) },
                    onDissolve = { vm.checkpoint("Pasta desfeita").forEach { widgets.delete(it) }; vm.dissolveFolder(shownFolder.id); openFolder = null },
                    dragOut = folderDetach,
                )
            }
        }
        }

        // ---------- Bandeja do menu da tela inicial (estilo Samsung) ----------
        // A tela encolhe para cima e a bandeja aparece embaixo, sem sobrepor os ícones
        val homeActions = buildList {
            add(HomeMenuAction(Icons.Filled.Add, "Widgets") { sheet = Sheet.Widgets() })
            add(HomeMenuAction(Icons.Filled.Menu, "Grade") { sheet = Sheet.Grid })
            add(HomeMenuAction(Icons.Filled.Home, "Nova página") {
                vm.addPage(); sheet = null
                scope.launch { delay(120); goToReal(curState.pageCount - 1 + curToday) }
            })
            if (state.pageCount > 1 && pageMap.real(pagerState.currentPage) >= todayOffset) {
                add(HomeMenuAction(Icons.Filled.Delete, "Remover página", danger = true) {
                    vm.checkpoint("Página removida").forEach { widgets.delete(it) }
                    // Widgets da página só somem de vez quando o "Desfazer" acabar
                    state.home.filter { it.page == homePage() && Ids.isWidget(it.id) }.forEach { vm.deleteHostLater(Ids.widgetId(it.id)) }
                    vm.removePage(homePage()); sheet = null
                })
            }
            add(HomeMenuAction(Icons.Filled.Face, "Papel de parede") { sheet = null; SystemActions.pickWallpaper(context) })
            add(HomeMenuAction(Icons.Filled.Settings, "Ajustes") { sheet = null; showSettings = true })
        }
        BackHandler(sheet == Sheet.HomeMenu) { sheet = null }
        if (sheet == Sheet.HomeMenu) {
            // Toque na tela encolhida fecha a bandeja
            Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { sheet = null })
        }
        AnimatedVisibility(
            visible = sheet == Sheet.HomeMenu,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 480f)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(spring(stiffness = 900f)) { it } + fadeOut(tween(120)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
            ) {
                // Botão pílula "Editar tema" (estilo iOS — abre a folha Personalizar com prévia ao vivo)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .glass(RoundedCornerShape(50), strength = 1.3f)
                        .glassTint(Color(0xAA141A28))
                        .clickable { sheet = Sheet.Personalize }
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                ) {
                    Text("Editar tema", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .glass(RoundedCornerShape(28.dp), strength = 1.4f)
                        .glassTint(Color(0x9A101828))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(vertical = 12.dp)
                ) {
                    HomeMenuGrid(homeActions)
                }
            }
        }

        // ---------- Folha "Personalizar" estilo iOS (prévia ao vivo sem borrar a tela inicial) ----------
        BackHandler(sheet == Sheet.Personalize) {
            if (eyedropperActive) { eyedropperActive = false; livePersonalizeColor = null }
            else { livePersonalizeColor = null; sheet = null }
        }
        if (sheet == Sheet.Personalize && !eyedropperActive) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        livePersonalizeColor = null
                        sheet = null
                    }
            )
        }
        if (sheet == Sheet.Personalize && eyedropperActive) {
            EyedropperLoupeOverlay(
                initialColor = livePersonalizeColor ?: Color(com.igor.frosthome.data.resolveAppearanceTint(context, s)),
                onLiveSample = { livePersonalizeColor = it },
                onCommitColor = { argb, h, sat ->
                    livePersonalizeColor = null
                    vm.updateSettings {
                        it.copy(
                            appearanceStyle = com.igor.frosthome.data.AppearanceStyle.Tinted,
                            tintColorMode = com.igor.frosthome.data.TintColorMode.Eyedropper,
                            tintHue = h,
                            tintSaturation = sat,
                            tintCustomArgb = argb.toLong() and 0xFFFFFFFFL,
                        )
                    }
                },
                onCancel = { eyedropperActive = false; livePersonalizeColor = null },
            )
        }
        AnimatedVisibility(
            visible = sheet == Sheet.Personalize,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.82f, stiffness = 480f)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(spring(stiffness = 900f)) { it } + fadeOut(tween(120)),
        ) {
            PersonalizeBottomSheet(
                settings = s,
                vm = vm,
                eyedropperActive = eyedropperActive,
                onEyedropperChange = { eyedropperActive = it },
                onLiveColorChange = { livePersonalizeColor = it },
                onClose = { eyedropperActive = false; livePersonalizeColor = null; sheet = null },
            )
        }

        // ---------- Painéis inferiores ----------
        val shownSheet = retain(sheet)
        GlassSheet(visible = sheet != null && sheet != Sheet.HomeMenu && sheet != Sheet.Personalize, onDismiss = { sheet = null }) {
            when (val sh = shownSheet) {
                Sheet.HomeMenu, Sheet.Personalize -> Unit
                is Sheet.StackEditor -> {
                    val sIds = state.stacks[sh.stackId].orEmpty()
                    if (sIds.isEmpty()) {
                        LaunchedEffect(Unit) { sheet = null }
                    } else {
                        StackEditorSheetContent(
                            stackId = sh.stackId,
                            ids = sIds,
                            widgets = widgets,
                            onMove = { from, to -> vm.reorderStack(sh.stackId, from, to) },
                            onRemove = { wid ->
                                vm.checkpoint("Widget removido").forEach { widgets.delete(it) }
                                vm.deleteHostLater(wid)
                                vm.removeFromStack(sh.stackId, wid)
                                if (sIds.size <= 2) sheet = null
                            },
                            onAddAnother = { sheet = Sheet.Widgets(stackTarget = Ids.stack(sh.stackId)) },
                            onDone = { sheet = null },
                        )
                    }
                }
                Sheet.Grid -> GridSheetContent(s, vm)
                is Sheet.PairWith -> {
                    val first = state.apps[sh.first]
                    if (first != null) AppChooserContent("Par com ${first.label}: escolha o segundo app",
                        state.apps.values.filter { it.key != sh.first && it.key !in state.hidden }) { b ->
                        sheet = null
                        vm.createPair(first.key, b.key)
                        Toast.makeText(context, "Par criado: toque para abrir os dois em tela dividida", Toast.LENGTH_SHORT).show()
                    }
                }
                is Sheet.IconGesture -> state.apps[sh.appKey]?.let { app ->
                    IconGestureContent(app, state, onPick = { code -> vm.setIconGesture(app.key, code); sheet = null }) {
                        sheet = Sheet.IconGestureApp(app.key)
                    }
                }
                is Sheet.IconGestureApp -> AppChooserContent("Deslizar para cima abre…",
                    state.apps.values.filter { it.key != sh.appKey && it.key !in state.hidden }) { b ->
                    vm.setIconGesture(sh.appKey, "app:${b.key}"); sheet = null
                }
                is Sheet.PickFolder -> PickFolderContent(state) { fid ->
                    vm.addToFolder(fid, sh.appKeys); selection = null; sheet = null
                }
                is Sheet.Widgets -> {
                    // Duas abas: widgets do Nimbus e widgets dos outros apps (antes ficava tudo
                    // numa coluna só e a lista dos outros apps sumia lá embaixo)
                    var wtab by remember { mutableIntStateOf(0) }
                    SheetTitle(
                        when {
                            sh.today -> "Adicionar à página Hoje"
                            sh.stackTarget != null -> "Adicionar à pilha"
                            else -> "Adicionar widget"
                        }
                    )
                    Row(
                        Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Do Nimbus", "De outros apps").forEachIndexed { i, label ->
                            val sel = wtab == i
                            Text(
                                label, color = if (sel) Color.Black else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) Color.White else Color.White.copy(alpha = 0.14f))
                                    .clickable { wtab = i }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (wtab == 1) {
                        WidgetPickerContent(widgets, showTitle = false) { info -> vm.stackTarget = sh.stackTarget; vm.todayTarget = sh.today; sheet = null; onAddWidget(info) }
                    } else if (sh.today) {
                        NimbusWidgetGallery(
                            s.userName, s.clock24h, s.homeColumns,
                            only = GlassWidgetIds - Ids.GOOGLE_BAR,
                        ) { id, _, _ -> sheet = null; vm.addTodayWidget(id) }
                    } else if (sh.stackTarget == null) {
                        NimbusWidgetGallery(s.userName, s.clock24h, s.homeColumns) { id, w, h -> sheet = null; vm.addToHome(id, w, h) }
                    } else {
                        val target = sh.stackTarget
                        NimbusWidgetGallery(s.userName, s.clock24h, s.homeColumns, only = Ids.STACKABLE.toSet()) { id, _, _ ->
                            sheet = null
                            Ids.glassCode(id)?.let { vm.addToStack(target, it) }
                        }
                    }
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

        // ---------- Card pequeno do ícone / widget ----------
        val shownPopup = retain(popup)
        AnchoredPopup(
            visible = popup != null,
            anchor = shownPopup?.bounds ?: Rect(),
            onDismiss = { popup = null },
            overAnchor = shownPopup is Popup.Widget,
            width = if (shownPopup is Popup.Widget) 200.dp else 236.dp,
        ) {
            when (val pp = shownPopup) {
                is Popup.Item -> if (Ids.isPair(pp.id)) {
                    val pr = state.pairs[Ids.raw(pp.id)]
                    val a = pr?.let { state.apps[it.first] }
                    val b = pr?.let { state.apps[it.second] }
                    if (a != null && b != null) PairMenuContent(a, b,
                        onSwap = { popup = null; vm.swapPair(Ids.raw(pp.id)) },
                        onRemove = {
                            popup = null
                            if (pp.where == Where.Dock) vm.removeFromDock(pp.id) else vm.removeFromHome(pp.id)
                        },
                    ) else {
                        // Par sem os dois apps carregados: ao menos a remoção continua disponível
                        PopupRow(Icons.Filled.Delete, "Remover da tela inicial") {
                            popup = null
                            if (pp.where == Where.Dock) vm.removeFromDock(pp.id) else vm.removeFromHome(pp.id)
                        }
                    }
                } else ItemPopupContent(
                    pp, state, vm,
                    onPair = { key -> popup = null; sheet = Sheet.PairWith(key) },
                    onIconGesture = { key -> popup = null; sheet = Sheet.IconGesture(key) },
                    onResize = { rid -> popup = null; startResize(rid) },
                    onClose = { popup = null },
                    onOpenFolder = { showFolder(it, null, delayMs = 170) }, // espera o card fechar antes da "foto"
                    onNewFolder = { newFolder = it },
                    onPickFolder = { popup = null; sheet = Sheet.PickFolder(it) },
                    onSelect = { id -> selection = setOf(id) },
                    onEditIcon = { key -> popup = null; sheet = Sheet.IconEditor(key) },
                    onLaunch = { app -> launchApp(app, pp.bounds) },
                    onToggleProtect = { id ->
                        popup = null
                        if (Ids.isFolder(id)) {
                            val f = state.folders[Ids.raw(id)]
                            if (f != null) {
                                if (f.locked) withAuth("Destrancar ${f.name}") { vm.setFolderLocked(f.id, false) }
                                else vm.setFolderLocked(f.id, true)
                            }
                        } else {
                            val key = Ids.raw(id)
                            if (key in settings.privateApps) withAuth("Remover proteção") { vm.setAppPrivate(key, false) }
                            else vm.setAppPrivate(key, true)
                        }
                    },
                )
                is Popup.Widget -> {
                    val item = pp.item
                    val stackId = if (Ids.isStack(item.id)) Ids.raw(item.id) else null
                    val stackIds = stackId?.let { state.stacks[it] }.orEmpty()
                    val wid = when {
                        Ids.isWidget(item.id) -> Ids.widgetId(item.id)
                        stackId != null -> stackCurrent[stackId]?.takeIf { it in stackIds } ?: stackIds.firstOrNull() ?: -1
                        else -> -1
                    }
                    val label = remember(item.id, wid) {
                        val name = widgets.info(wid)?.let { runCatching { it.loadLabel(context.packageManager) }.getOrNull() }
                        when {
                            item.id == Ids.CLOCK -> "Relógio"
                            item.id == Ids.SEARCH -> "Busca"
                            item.id in GlassWidgetIds -> glassWidgetLabel(item.id)
                            stackId != null -> "Pilha · ${name ?: Ids.glassFromCode(wid)?.let { glassWidgetLabel(it) } ?: "widget"}"
                            else -> name ?: "Widget"
                        }
                    }
                    Text(
                        label, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    PopupRow(Icons.Filled.Edit, "Redimensionar") { startResize(item.id); popup = null }
                    if (wid >= 0 && widgets.canReconfigure(wid)) {
                        PopupRow(Icons.Filled.Settings, "Configurar") { popup = null; onReconfigureWidget(wid) }
                    }
                    if (Ids.isHostWidget(item.id) || Ids.glassCode(item.id) != null) {
                        // Atalhos diretos: junta outro widget desta mesma tela sem abrir a lista
                        val others = state.home.filter {
                            it.page == item.page && it.id != item.id && !Ids.isStack(it.id) &&
                                (Ids.isWidget(it.id) || it.id in GlassWidgetIds)
                        }
                        others.take(3).forEach { other ->
                            val oName = when {
                                other.id in GlassWidgetIds -> glassWidgetLabel(other.id)
                                else -> widgets.info(Ids.widgetId(other.id))
                                    ?.let { runCatching { it.loadLabel(context.packageManager).toString() }.getOrNull() } ?: "Widget"
                            }
                            PopupRow(Icons.Filled.Add, "Juntar com $oName") { popup = null; vm.stackWith(item.id, other.id) }
                        }
                        PopupRow(Icons.Filled.Add, "Empilhar outro widget") { popup = null; sheet = Sheet.Widgets(stackTarget = item.id) }
                    }
                    if (stackId != null) {
                        PopupRow(Icons.Filled.Menu, "Editar pilha") {
                            popup = null
                            sheet = Sheet.StackEditor(stackId)
                        }
                        if (wid != -1) PopupRow(Icons.Filled.Close, "Remover este widget", danger = true) {
                            popup = null
                            vm.checkpoint("Widget removido").forEach { widgets.delete(it) }
                            vm.deleteHostLater(wid)
                            vm.removeFromStack(stackId, wid)
                        }
                        PopupRow(Icons.Filled.Delete, "Remover a pilha", danger = true) {
                            popup = null
                            if (resizingId == item.id) resizingId = null
                            vm.checkpoint("Pilha removida").forEach { widgets.delete(it) }
                            vm.deleteStack(stackId).filter { it >= 0 }.forEach { vm.deleteHostLater(it) }
                        }
                    } else PopupRow(Icons.Filled.Delete, "Remover", danger = true) {
                        popup = null
                        if (resizingId == item.id) resizingId = null
                        vm.checkpoint("Widget removido").forEach { widgets.delete(it) }
                        if (wid >= 0) { vm.deleteHostLater(wid); vm.removeWidget(wid) } else vm.removeFromHome(item.id)
                    }
                }
                null -> Unit
            }
        }

        // Botão pílula "Editar tema" no rodapé ao segurar um ícone de app (vídeo 2)
        AnimatedVisibility(
            visible = popup is Popup.Item,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 2 },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .glass(RoundedCornerShape(50), strength = 1.35f)
                    .glassTint(Color(0xB8141A28))
                    .clickable {
                        popup = null
                        sheet = Sheet.Personalize
                    }
                    .padding(horizontal = 24.dp, vertical = 11.dp),
            ) {
                Text("Editar tema", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
            // Inclina conforme a velocidade do dedo, como se o ícone tivesse peso
            var tilt by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
            if (s.dragTilt) LaunchedEffect(dragging.id) {
                var last = drag.finger
                while (true) {
                    androidx.compose.runtime.withFrameNanos { }
                    val dx = drag.finger.x - last.x
                    last = drag.finger
                    val target = (dx * 0.9f).coerceIn(-16f, 16f)
                    tilt += (target - tilt) * 0.22f
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
                    .size(w, h)
                    .graphicsLayer { scaleX = 1.08f; scaleY = 1.08f; alpha = 0.95f; rotationZ = tilt },
            ) {
                val snap = drag.snapshot
                when {
                    Ids.isIcon(dragging.id) -> ItemTile(dragging.id, env, s.iconSizeDp.dp, s.showLabels)
                    snap != null -> Image(snap, null, Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(20.dp)))
                    else -> Box(Modifier.fillMaxSize().padding(6.dp).glass(RoundedCornerShape(20.dp), 1.3f))
                }
            }
        }

        // ---------- Desfoque líquido ao abrir app ----------
        // A tela inicial desfoca e um véu translúcido (claro ou escuro) cresce do ícone,
        // com borda suave — sem círculo sólido nem faixas.
        ripple?.let { r ->
            val anim = remember(r) { Animatable(0f) }
            LaunchedEffect(r) {
                launch { openBlur.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
                anim.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
                delay(450)
                if (ripple === r) {
                    ripple = null
                    openBlur.snapTo(0f)
                }
            }
            // Com o tom automático, o véu acompanha o vidro (claro de dia, escuro à noite)
            val veilLight = if (s.tintSchedule != TintSchedule.Manual) !LocalPalette.current.blurDark else s.openTint == OpenTint.Light
            val veil = if (veilLight) Color(0xFFF4F6FA) else Color(0xFF0A0D13)
            val a = 0.15f + 0.6f * (s.openDensity / 100f)
            Canvas(Modifier.fillMaxSize()) {
                val p = anim.value
                val maxR = hypot(size.width, size.height)
                val radius = (r.startRadius + (maxR - r.startRadius) * p).coerceAtLeast(1f)
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        0f to veil.copy(alpha = a),
                        0.7f to veil.copy(alpha = a * 0.9f),
                        1f to veil.copy(alpha = 0f),
                        center = r.center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = r.center,
                )
            }
        }

        // ---------- Desfazer (por alguns segundos depois de remover algo) ----------
        val undoLabel = vm.undoLabel
        val undoToken = vm.undoToken
        LaunchedEffect(undoToken) {
            if (vm.undoLabel == null) return@LaunchedEffect
            delay(5_000)
            vm.undoExpired().forEach { widgets.delete(it) }
        }
        // Tela dividida: lembrete de escolher o segundo app
        androidx.compose.animation.AnimatedVisibility(
            visible = com.igor.frosthome.system.SystemActions.multiWindow,
            enter = fadeIn() + androidx.compose.animation.slideInVertically { -it },
            exit = fadeOut() + androidx.compose.animation.slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp),
        ) {
            Text(
                "Tela dividida: toque no segundo app", color = Color.White, fontSize = 13.sp,
                modifier = Modifier.glass(RoundedCornerShape(50), strength = 1.2f).padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = undoLabel != null,
            enter = fadeIn() + androidx.compose.animation.slideInVertically { it / 2 },
            exit = fadeOut() + androidx.compose.animation.slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 120.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .glass(RoundedCornerShape(50), strength = 1.3f)
                    .glassTint(Color(0x9A101828))
                    .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            ) {
                Text(undoLabel ?: "", color = Color.White, fontSize = 14.sp)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Desfazer", color = Glass.Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { vm.undo() }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        // ---------- Primeira abertura ----------
        if (state.loaded && !s.onboarded && !showSettings) Onboarding(state, vm)

        // ---------- Janela volta ao ícone (ao sair do app) ----------
        shrink?.let { m ->
            val anim = remember(m) { Animatable(0f) }
            LaunchedEffect(m) {
                anim.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 380f))
                if (shrink === m) shrink = null
            }
            Canvas(Modifier.fillMaxSize()) {
                val p = anim.value.coerceIn(0f, 1.05f)
                fun lerp(a: Float, b: Float) = a + (b - a) * p
                val l = lerp(0f, m.from.left); val t = lerp(0f, m.from.top)
                val r = lerp(size.width, m.from.right); val b = lerp(size.height, m.from.bottom)
                val rad = lerp(34.dp.toPx(), m.from.width * 0.3f)
                // A cor do app some no fim, revelando o ícone de verdade embaixo
                val a = (1f - ((p - 0.65f) / 0.35f).coerceIn(0f, 1f))
                drawRoundRect(
                    Color(m.color).copy(alpha = a),
                    topLeft = Offset(l, t),
                    size = androidx.compose.ui.geometry.Size(r - l, b - t),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(rad),
                )
                val isz = (m.from.width * (1.5f - 0.5f * p)).coerceAtMost(minOf(r - l, b - t))
                val cx = (l + r) / 2f; val cy = (t + b) / 2f
                drawImage(
                    m.icon,
                    dstOffset = androidx.compose.ui.unit.IntOffset((cx - isz / 2).toInt(), (cy - isz / 2).toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(isz.toInt().coerceAtLeast(1), isz.toInt().coerceAtLeast(1)),
                    alpha = a,
                )
            }
        }

        // ---------- Ícone vira janela ----------
        morph?.let { m ->
            val anim = remember(m) { Animatable(0f) }
            LaunchedEffect(m) {
                anim.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
                delay(900)
                if (morph === m) morph = null
            }
            Canvas(Modifier.fillMaxSize()) {
                val p = anim.value
                fun lerp(a: Float, b: Float) = a + (b - a) * p
                val l = lerp(m.from.left, 0f); val t = lerp(m.from.top, 0f)
                val r = lerp(m.from.right, size.width); val b = lerp(m.from.bottom, size.height)
                val rad = lerp(m.from.width * 0.3f, 34.dp.toPx())
                drawRoundRect(
                    Color(m.color),
                    topLeft = Offset(l, t),
                    size = androidx.compose.ui.geometry.Size(r - l, b - t),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(rad),
                )
                // O ícone cresce um pouco no centro e some
                val isz = m.from.width * (1f + 0.5f * p)
                val cx = (l + r) / 2f; val cy = (t + b) / 2f
                drawImage(
                    m.icon,
                    dstOffset = androidx.compose.ui.unit.IntOffset((cx - isz / 2).toInt(), (cy - isz / 2).toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(isz.toInt().coerceAtLeast(1), isz.toInt().coerceAtLeast(1)),
                    alpha = (1f - p * 1.3f).coerceIn(0f, 1f),
                )
            }
        }

        // ---------- Ajustes (tela cheia, sem vidro) ----------
        AnimatedVisibility(
            visible = showSettings,
            enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 600f)) { it / 4 } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(160)),
        ) {
            SettingsScreen(state, vm, onClose = { showSettings = false }, onOpenPersonalize = { showSettings = false; sheet = Sheet.Personalize })
        }
    }
}

/** Card compacto do ícone: notificações, atalhos do app, ações rápidas e a lista de opções. */
private fun iconGestureLabel(code: String, state: LauncherState): String = when {
    code.startsWith("sc:") -> "atalho do app"
    else -> Actions.label(code, state.apps)
}

@Composable
private fun ItemPopupContent(
    pp: Popup.Item,
    state: LauncherState,
    vm: LauncherViewModel,
    onClose: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onNewFolder: (List<String>) -> Unit,
    onPickFolder: (List<String>) -> Unit,
    onSelect: (String) -> Unit,
    onEditIcon: (String) -> Unit,
    onLaunch: (AppInfo) -> Unit,
    onToggleProtect: (String) -> Unit,
    onPair: (String) -> Unit,
    onIconGesture: (String) -> Unit,
    onResize: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val id = pp.id
    val isFolder = Ids.isFolder(id)
    val app = if (isFolder) null else state.apps[Ids.raw(id)]
    val folder = if (isFolder) state.folders[Ids.raw(id)] else null
    if (app == null && folder == null) {
        // Atalhos fixados, widgets soltos e outros itens sem app: o menu nunca fica vazio
        Column(Modifier.padding(bottom = 4.dp)) {
            Text(
                Ids.raw(id).substringAfter(':').ifBlank { "Item" }.take(40), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            PopupRow(Icons.Filled.Delete, "Remover da tela inicial") {
                onClose()
                if (pp.where == Where.Dock) vm.removeFromDock(id) else vm.removeFromHome(id)
            }
        }
        return
    }
    val recent by NotificationHub.recent.collectAsStateWithLifecycle()
    val shortcuts by produceState<List<AppShortcut>>(emptyList(), app?.key) {
        value = if (app != null) withContext(Dispatchers.IO) { Shortcuts.forApp(context, app) } else emptyList()
    }
    fun act(block: () -> Unit) { block(); onClose() }

    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(
            app?.label ?: folder?.name ?: "", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        if (app != null) {
            // Ações rápidas em ícones
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                PopupIconButton(Icons.Filled.Favorite, "Ícone") { onEditIcon(app.key) }
                PopupIconButton(Icons.Filled.Info, "Info") { act { SystemActions.appInfo(context, app) } }
                PopupIconButton(Icons.Filled.Lock, "Ocultar") { act { vm.hideApps(listOf(app.key)) } }
                PopupIconButton(Icons.Filled.Delete, "Remover", danger = true) { act { SystemActions.uninstall(context, app) } }
            }

            // Prévia das notificações do app (apps protegidos não mostram)
            val isPrivate = app.key in state.settings.privateApps
            val mine = recent.filter { it.packageName == app.packageName && !isPrivate }
            if (mine.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp)) {
                    Text("Notificações · ${mine.size}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    if (mine.size > 1) Text(
                        "Limpar", color = Glass.Accent, fontSize = 12.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { mine.forEach { NotificationHub.dismiss(it) } }.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            mine.take(3).forEach { n ->
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                        .clickable { if (!NotificationHub.open(context, n)) onLaunch(app); onClose() }
                        .padding(start = 12.dp, top = 9.dp, bottom = 9.dp, end = 4.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(n.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            Text(
                                "  " + android.text.format.DateUtils.getRelativeTimeSpanString(n.time, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS),
                                color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, maxLines = 1,
                            )
                        }
                        if (n.text.isNotEmpty()) Text(n.text, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        "✕", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                        modifier = Modifier.clip(CircleShape).clickable { NotificationHub.dismiss(n) }.padding(8.dp),
                    )
                }
            }
            if (mine.size > 3) Text(
                "+${mine.size - 3} na barra de notificações", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 4.dp),
            )

            // Atalhos do app
            shortcuts.take(if (isPrivate) 0 else 4).forEach { sc ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { Shortcuts.start(context, sc, pp.bounds); onClose() }.padding(horizontal = 16.dp, vertical = 9.dp),
                ) {
                    if (sc.icon != null) Image(sc.icon, null, Modifier.size(20.dp)) else Spacer(Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(sc.label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    // Fixar o atalho na tela inicial como um ícone
                    val scId = Ids.shortcut(app.key, sc.info.id)
                    if (state.home.none { it.id == scId }) Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { Shortcuts.pinned[scId] = sc; vm.addToHome(scId); onClose() },
                    ) { Text("+", color = Color.White, fontSize = 16.sp) }
                }
            }
            Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.12f)))
        }

        // Proteger com digital (app ou pasta)
        val protectedNow = folder?.locked ?: (app != null && app.key in state.settings.privateApps)
        PopupRow(Icons.Filled.Lock, if (protectedNow) "Tirar proteção da digital" else if (folder != null) "Trancar com digital" else "Proteger com digital") {
            onToggleProtect(id)
        }

        if (app != null) {
            PopupRow(Icons.Filled.Face, "Mudar ícone") { onEditIcon(app.key) }
            PopupRow(Icons.Filled.Menu, "Abrir em tela dividida") { act { com.igor.frosthome.system.SystemActions.splitScreen(context, app) } }
            PopupRow(Icons.Filled.Add, "Criar par de apps (tela dividida)") { onPair(app.key) }
            val g = state.settings.iconGestures[app.key]
            PopupRow(
                Icons.Filled.KeyboardArrowUp,
                if (g == null) "Gesto: deslizar para cima" else "Gesto: " + iconGestureLabel(g, state),
            ) { onIconGesture(app.key) }
        }

        val onHome = state.home.any { it.id == id }
        val inDock = id in state.dock
        val dockFull = state.dock.size >= state.settings.dockMaxIcons
        when (pp.where) {
            Where.Drawer -> {
                if (folder != null) PopupRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
                if (!onHome) PopupRow(Icons.Filled.Home, "Adicionar à tela inicial") { act { vm.addToHome(id) } }
                if (!inDock && !dockFull) PopupRow(Icons.Filled.Star, "Adicionar ao dock") { act { vm.addToDock(id) } }
                if (app != null) {
                    PopupRow(Icons.Filled.Add, "Criar pasta") { act { onNewFolder(listOf(app.key)) } }
                    if (state.folders.isNotEmpty()) PopupRow(Icons.Filled.Create, "Mover para pasta") { onPickFolder(listOf(app.key)) }
                    PopupRow(Icons.Filled.Check, "Selecionar vários") { act { onSelect(id) } }
                }
                if (folder != null) PopupRow(Icons.Filled.ExitToApp, "Desfazer pasta", danger = true) { act { vm.checkpoint("Pasta desfeita"); vm.dissolveFolder(folder.id) } }
            }
            Where.Home -> {
                if (folder != null) PopupRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
                // Pasta grande (estilo HyperOS 4): os apps abrem direto dela
                val homeItem = if (folder != null) state.home.firstOrNull { it.id == id } else null
                if (homeItem != null) {
                    PopupRow(Icons.Filled.Edit, "Redimensionar") { onResize(id) }
                    Text(
                        "Tamanho da pasta", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp),
                    )
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(1 to 1, 2 to 2, 3 to 2, 4 to 2, 3 to 3).forEach { (w, h) ->
                            val sel = homeItem.w == w && homeItem.h == h
                            Text(
                                "$w×$h", color = if (sel) Color.Black else Color.White, fontSize = 13.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) Color.White else Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        // Tenta no lugar atual; se não couber, puxa para a esquerda/cima
                                        val ok = vm.setHomeBounds(id, homeItem.x, homeItem.y, w, h) ||
                                            vm.setHomeBounds(id, (homeItem.x - (w - 1)).coerceAtLeast(0), homeItem.y, w, h) ||
                                            vm.setHomeBounds(id, homeItem.x, (homeItem.y - (h - 1)).coerceAtLeast(0), w, h) ||
                                            vm.setHomeBounds(id, (homeItem.x - (w - 1)).coerceAtLeast(0), (homeItem.y - (h - 1)).coerceAtLeast(0), w, h)
                                        if (ok) onClose()
                                        else Toast.makeText(context, "Sem espaço livre para esse tamanho aqui", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                if (!dockFull && !inDock) PopupRow(Icons.Filled.Star, "Mover para o dock") { act { vm.addToDock(id) } }
                PopupRow(Icons.Filled.Close, "Tirar da tela inicial") { act { vm.checkpoint("Removido da tela inicial"); vm.removeFromHome(id) } }
            }
            Where.Dock -> {
                if (folder != null) PopupRow(Icons.Filled.Edit, "Abrir pasta") { act { onOpenFolder(folder.id) } }
                PopupRow(Icons.Filled.Home, "Mover para a tela inicial") { act { vm.dockToHome(id) } }
                PopupRow(Icons.Filled.Close, "Tirar do dock") { act { vm.removeFromDock(id) } }
            }
            Where.Folder -> {
                val fid = pp.folderId
                if (fid != null && app != null) PopupRow(Icons.Filled.ExitToApp, "Tirar da pasta") { act { vm.removeFromFolder(fid, app.key) } }
                if (!onHome) PopupRow(Icons.Filled.Home, "Adicionar à tela inicial") { act { vm.addToHome(id) } }
                if (!inDock && !dockFull) PopupRow(Icons.Filled.Star, "Adicionar ao dock") { act { vm.addToDock(id) } }
            }
        }
    }
}
