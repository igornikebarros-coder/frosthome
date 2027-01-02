package com.igor.frosthome.ui

import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import android.app.WallpaperManager
import android.appwidget.AppWidgetHostView
import android.content.Context
import android.graphics.Rect
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.zIndex
import com.igor.frosthome.data.AppearanceStyle
import com.igor.frosthome.data.MaterialFinish
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.drawToBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.DockShape
import com.igor.frosthome.data.DockStyle
import com.igor.frosthome.data.iconDpFor
import com.igor.frosthome.data.HomeGrid
import com.igor.frosthome.data.HomeItem
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.PageTransition
import com.igor.frosthome.data.Parallax
import com.igor.frosthome.system.SystemActions
import com.igor.frosthome.widgets.WidgetController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: LauncherState,
    env: TileEnv,
    vm: LauncherViewModel,
    widgets: WidgetController,
    drag: HomeDragState,
    pagerState: PagerState,
    pageMap: PageMap,
    todayOffset: Int,
    ownBackdrop: Boolean,
    resizingId: String?,
    onDoneResize: () -> Unit,
    onCancelResize: () -> Unit = onDoneResize,
    onOpen: (String, Rect) -> Unit,
    onItemMenu: (id: String, inDock: Boolean, bounds: Rect) -> Unit,
    onWidgetMenu: (HomeItem, Rect) -> Unit,
    onSearch: () -> Unit,
    onDrop: () -> Unit,
    onIconSwipeUp: ((String) -> Unit)?,
    dockDetach: GridDetach,
    /** Pilha → widget mostrado agora (para configurar/arrastar o certo). */
    stackCurrent: HashMap<String, Int>,
    /** Mostra as células (enquanto ajusta a grade). */
    gridGuides: Boolean = false,
    /** Dock da rotina ativa (no lugar do normal). */
    dockOverride: List<String>? = null,
    /** Sugestões do dock inteligente. */
    smartDock: List<String> = emptyList(),
    /** 0→1 quando volta de um app (ícones entram em cascata). */
    enterProgress: androidx.compose.runtime.State<Float>? = null,
    /** Balanço dos ícones (0 = parado, 1 = balançando) ao segurar um ícone. */
    jiggleLevel: androidx.compose.runtime.State<Float>? = null,
    /** Cascata dos ícones: 0 = escondidos, 1 = no lugar (abrir/fechar Ajustes e desbloqueio). */
    introProgress: androidx.compose.runtime.State<Float>? = null,
    /** No desbloqueio os ícones caem de cima. */
    introFall: Boolean = false,
    today: @Composable () -> Unit,
) {
    val s = state.settings
    val cols = s.homeColumns
    val rows = s.homeRows
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val widgetViews = remember { HashMap<Int, View>() }
    var pressedId by remember { mutableStateOf<String?>(null) }

    val items by rememberUpdatedState(state.home)
    val curCols by rememberUpdatedState(cols)
    val curRows by rememberUpdatedState(rows)
    // Margem da grade: a tela inteira desliza, mas ícones e widgets não encostam na borda
    val padH = s.gridMargin.dp
    val padTop = 8.dp
    val curPad by rememberUpdatedState(with(LocalDensity.current) { Offset(padH.toPx(), padTop.toPx()) })
    val outerTopLeft = remember { arrayOf(Offset.Zero) }
    val curToday by rememberUpdatedState(todayOffset)
    val curMap by rememberUpdatedState(pageMap)
    val curResizing by rememberUpdatedState(resizingId)
    val curSwipe by rememberUpdatedState(onIconSwipeUp)
    val curOpen by rememberUpdatedState(onOpen)
    val curMenu by rememberUpdatedState(onItemMenu)
    val curWidgetMenu by rememberUpdatedState(onWidgetMenu)
    val curDrop by rememberUpdatedState(onDrop)
    val curSearch by rememberUpdatedState(onSearch)
    val curGap by rememberUpdatedState(s.widgetGap)
    val curState by rememberUpdatedState(state)
    val curEnv by rememberUpdatedState(env)

    // Encostar o item arrastado na borda troca de página (e cria uma nova no fim)
    LaunchedEffect(drag.edge, drag.active) {
        while (drag.active && drag.edge != 0) {
            delay(520)
            if (!drag.active || drag.edge == 0) break
            val target = pagerState.currentPage + drag.edge
            if (!pageMap.infinite) {
                if (target < todayOffset) break
                if (target >= state.pageCount + todayOffset) vm.addPage()
            } else if (pageMap.real(target) < todayOffset) break // não solta item na página Hoje
            pagerState.animateScrollToPage(target)
            drag.move(drag.finger, pageMap.real(pagerState.currentPage) - todayOffset, items, cols, rows, with(density) { 28.dp.toPx() })
            delay(350)
        }
    }

    // Profundidade: papel de parede do sistema acompanha as páginas + fundo do Liquid Glass
    val tilt = remember { floatArrayOf(0f, 0f) }
    val homePages = state.pageCount
    LaunchedEffect(pagerState, homePages, s.parallax, todayOffset, ownBackdrop) {
        val wm = WallpaperManager.getInstance(context)
        snapshotFlow { pageMap.real(pagerState.currentPage) + pagerState.currentPageOffsetFraction }.collect { pos ->
            val homePos = (pos - todayOffset).coerceIn(0f, (homePages - 1).toFloat())
            val x = if (homePages > 1) homePos / (homePages - 1) else 0.5f
            val usePages = s.parallax == Parallax.Pages || s.parallax == Parallax.Both
            runCatching {
                wm.setWallpaperOffsetSteps(if (homePages > 1) 1f / (homePages - 1) else 1f, 1f)
                wm.setWallpaperOffsets(view.windowToken, if (usePages) x else 0.5f, 0.5f)
            }
            val w = view.width.toFloat()
            val pageShift = if (usePages) -(x - 0.5f) * w * 0.05f else 0f
            if (ownBackdrop) Backdrop.setParallax(pageShift + tilt[0], tilt[1]) else Backdrop.setParallax(0f, 0f)
        }
    }
    val eco = com.igor.frosthome.data.PowerSaver.active.value
    if (!eco && ownBackdrop && (s.parallax == Parallax.Tilt || s.parallax == Parallax.Both)) {
        TiltEffect { tx, ty ->
            val w = view.width.toFloat()
            tilt[0] = tx * w * 0.02f
            tilt[1] = ty * w * 0.02f
            val homePos = (pageMap.real(pagerState.currentPage) + pagerState.currentPageOffsetFraction - todayOffset).coerceIn(0f, (homePages - 1).toFloat())
            val x = if (homePages > 1) homePos / (homePages - 1) else 0.5f
            val usePages = s.parallax == Parallax.Both
            Backdrop.setParallax((if (usePages) -(x - 0.5f) * w * 0.05f else 0f) + tilt[0], tilt[1])
        }
    }

    // Paralaxe 3D dos widgets ao inclinar o celular
    // (desligada no modo economia: o sensor de movimento gasta bateria)
    // Inclinação: widgets em 3D e a luz que anda no Liquid Glass
    val needTilt = s.widget3d || (s.glassLight && s.uiStyle != com.igor.frosthome.data.UiStyle.Glass)
    if (needTilt && !eco) TiltEffect { tx, ty -> Tilt3D.value.value = Offset(tx, ty) }
    else LaunchedEffect(Unit) { Tilt3D.value.value = Offset.Zero }

    // Modo foco de redimensionamento (vídeo 1): escurece suavemente o fundo destacando só o widget ativo
    val focusAlpha by animateFloatAsState(
        targetValue = if (resizingId != null) 0.62f else 0f,
        animationSpec = tween(200),
        label = "focusResizeAlpha",
    )
    val resizingItem = remember(resizingId, state.home) { resizingId?.let { rid -> state.home.firstOrNull { it.id == rid } } }
    var liveResizeLabel by remember(resizingId) { mutableStateOf<String?>(null) }
    // Se o widget em redimensionamento está na 1ª fileira (y == 0), abre espaço limpo para a barra superior de 3 pílulas
    val topBarClearance by animateDpAsState(
        targetValue = if (resizingItem != null && resizingItem.y == 0) 54.dp else 0.dp,
        animationSpec = tween(200),
        label = "resizeTopClearance",
    )

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        // Faixa da barra de status (acompanha o escurecimento do modo foco sem emenda)
        Box(
            Modifier
                .fillMaxWidth()
                .background(if (focusAlpha > 0f) Color.Black.copy(alpha = focusAlpha) else Color.Transparent)
                .statusBarsPadding()
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned {
                    val b = it.boundsInWindow()
                    outerTopLeft[0] = b.topLeft
                    drag.area = androidx.compose.ui.geometry.Rect(b.left + curPad.x, b.top + curPad.y, b.right - curPad.x, b.bottom)
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (drag.active || pagerState.isScrollInProgress || curResizing != null) return@awaitEachGesture
                        val page = curMap.real(pagerState.currentPage) - curToday
                        if (page < 0) return@awaitEachGesture
                        val cw = (size.width - 2 * curPad.x) / curCols.toFloat()
                        val ch = (size.height - curPad.y) / curRows.toFloat()
                        val inGrid = down.position - curPad
                        if (inGrid.x < 0f || inGrid.y < 0f) return@awaitEachGesture
                        val item = HomeGrid.itemAt(items, page, (inGrid.x / cw).toInt(), (inGrid.y / ch).toInt())
                            ?: return@awaitEachGesture
                        val isIcon = Ids.isIcon(item.id)
                        // Consome sempre: assim o "segurar" da tela vazia (menu Tela inicial) não abre junto
                        // com o menu do widget. Os widgets já receberam o toque antes (passe Main é de dentro p/ fora).
                        down.consume()
                        pressedId = item.id

                        var outcome = 0
                        val th = 34.dp.toPx()
                        val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val c = ev.changes.firstOrNull { it.id == down.id }
                                if (c == null) { outcome = 1; break }
                                if (!c.pressed) { outcome = 0; break }
                                val tot = c.position - down.position
                                if (isIcon && curSwipe != null && tot.y < 0f && abs(tot.y) > abs(tot.x)) {
                                    c.consume()
                                    if (-tot.y > th) { outcome = 2; break }
                                } else if ((isIcon && c.isConsumed) || tot.getDistance() > viewConfiguration.touchSlop) {
                                    outcome = 1; break
                                }
                            }
                            true
                        }
                        if (early != null) {
                            pressedId = null
                            if (outcome == 0) {
                                val bigFolder = if (Ids.isFolder(item.id) && (item.w > 1 || item.h > 1)) curState.folders[Ids.raw(item.id)] else null
                                when {
                                    bigFolder != null -> {
                                        // Pasta grande: abre o app tocado direto; fora dos apps, abre a pasta
                                        val lay = LargeFolder.layout(item.w * cw, item.h * ch, 1.dp.toPx(), curGap.dp.toPx())
                                        val apps = LargeFolder.orderedApps(bigFolder, curEnv, curState.settings.folderAlphaAll)
                                        val lx = inGrid.x - item.x * cw
                                        val ly = inGrid.y - item.y * ch
                                        val key = LargeFolder.hit(bigFolder, apps, lay, lx, ly)
                                        val l = drag.area.left + item.x * cw
                                        val t = drag.area.top + item.y * ch
                                        if (key != null) {
                                            val col = ((lx - lay.left) / lay.cell).toInt(); val row = ((ly - lay.top) / lay.cell).toInt()
                                            val il = l + lay.left + col * lay.cell; val it2 = t + lay.top + row * lay.cell
                                            curOpen(Ids.app(key), Rect(il.toInt(), it2.toInt(), (il + lay.cell).toInt(), (it2 + lay.cell).toInt()))
                                        } else curOpen(item.id, Rect(l.toInt(), t.toInt(), (l + item.w * cw).toInt(), (t + item.h * ch).toInt()))
                                    }
                                    isIcon -> {
                                        val l = drag.area.left + item.x * cw
                                        val t = drag.area.top + item.y * ch
                                        curOpen(item.id, Rect(l.toInt(), t.toInt(), (l + cw).toInt(), (t + ch).toInt()))
                                    }
                                    item.id == Ids.CLOCK -> SystemActions.openAlarms(context)
                                    item.id == Ids.SEARCH -> curSearch()
                                    item.id == Ids.GOOGLE_BAR -> {
                                        val gap = curGap.dp.toPx()
                                        val right = (item.x + item.w) * cw - gap
                                        val cellH = item.h * ch - 2 * gap
                                        val barH = minOf(cellH, GoogleBar.MAX_H.dp.toPx())
                                        val barTop = (item.y + item.h) * ch - gap - barH
                                        if (inGrid.y >= barTop - 8.dp.toPx()) {
                                            GoogleBar.tap(context, right - inGrid.x, barH, 1.dp.toPx())
                                        }
                                    }
                                }
                            } else if (outcome == 2) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                curSwipe?.invoke(item.id)
                                while (true) {
                                    val e = awaitPointerEvent()
                                    e.changes.forEach { it.consume() }
                                    if (e.changes.none { it.pressed }) break
                                }
                            }
                            return@awaitEachGesture
                        }

                        // Segurou: menu, ou arrastar se mover
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val grab = inGrid - Offset(item.x * cw, item.y * ch)
                        var dragging = false
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!c.pressed) { c.consume(); break }
                            c.consume()
                            if (!dragging && (c.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                dragging = true
                                pressedId = null
                                val wid = when {
                                    Ids.isWidget(item.id) -> Ids.widgetId(item.id)
                                    Ids.isStack(item.id) -> stackCurrent[Ids.raw(item.id)] ?: state.stacks[Ids.raw(item.id)]?.firstOrNull() ?: -1
                                    else -> -1
                                }
                                val snap = if (wid >= 0) {
                                    runCatching { widgetViews[wid]?.drawToBitmap()?.asImageBitmap() }.getOrNull()
                                } else null
                                drag.start(
                                    item, DragSource.Home, outerTopLeft[0] + c.position, grab,
                                    IntSize((item.w * cw).toInt(), (item.h * ch).toInt()), snap,
                                )
                            }
                            if (dragging) {
                                drag.move(outerTopLeft[0] + c.position, curMap.real(pagerState.currentPage) - curToday, items, curCols, curRows, 28.dp.toPx())
                            }
                        }
                        pressedId = null
                        val l = drag.area.left + item.x * cw
                        val t = drag.area.top + item.y * ch
                        val r = Rect(l.toInt(), t.toInt(), (l + item.w * cw).toInt(), (t + item.h * ch).toInt())
                        when {
                            dragging -> curDrop()
                            isIcon -> curMenu(item.id, false, r)
                            else -> curWidgetMenu(item, r)
                        }
                    }
                }
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                // Encaixe mais macio e rápido ao soltar o dedo
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapAnimationSpec = spring(dampingRatio = 0.9f, stiffness = 620f),
                ),
                modifier = Modifier.fillMaxSize().padding(top = topBarClearance),
            ) { p ->
                val rp = pageMap.real(p)
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { applyTransition(s.pageTransition, pagerState, p) }
                ) {
                    if (todayOffset == 1 && rp == 0) {
                        today()
                    } else {
                        CellGrid(
                            pagerState = pagerState,
                            virtualPage = p,
                            page = rp - todayOffset,
                            state = state,
                            env = env,
                            vm = vm,
                            widgets = widgets,
                            widgetViews = widgetViews,
                            stackCurrent = stackCurrent,
                            gridGuides = gridGuides,
                            enterProgress = enterProgress,
                            introProgress = introProgress,
                            introFall = introFall,
                            jiggleLevel = jiggleLevel,
                            drag = drag,
                            pressedId = pressedId,
                            resizingId = resizingId,
                            focusAlpha = focusAlpha,
                            onLiveResizeLabel = { liveResizeLabel = it },
                        )
                    }
                }
            }
        }

        // Pontinhos e Dock também escurecem suavemente no modo foco (e não disparam toques)
        Box(
            Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    if (focusAlpha > 0f) drawRect(Color.Black.copy(alpha = focusAlpha))
                }
        ) {
            Column(Modifier.fillMaxWidth()) {
                if (s.showPageDots && state.pageCount + todayOffset > 1) {
                    PageDots(pagerState, pageMap, state.pageCount + todayOffset, todayOffset)
                }

                if (s.dockEnabled) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalDockGlass provides true) {
                        Dock(state, env, vm, drag, onOpen, onItemMenu, onIconSwipeUp, dockDetach, dockOverride, smartDock)
                    }
                } else {
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
            if (resizingId != null) {
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                )
            }
        }
    }

    // Barra superior com 3 pílulas do modo foco de redimensionamento (Cancelar · 4 × 3 · Concluído)
    androidx.compose.animation.AnimatedVisibility(
        visible = resizingId != null,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .zIndex(20f)
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        enter = fadeIn(tween(200)) + slideInVertically(tween(200)) { -it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 },
    ) {
        val sizeText = liveResizeLabel ?: resizingItem?.let { "${it.w} × ${it.h}" } ?: ""
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Esquerda: Cancelar
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xC4252933))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .clickable(onClick = onCancelResize)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text("Cancelar", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }

            // Centro: indicador dinâmico ao vivo (ex.: 4 × 3)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xC4252933))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(sizeText, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            // Direita: Concluído (azul vibrante #007AFF)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF007AFF))
                    .clickable(onClick = onDoneResize)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text("Concluído", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun androidx.compose.ui.graphics.GraphicsLayerScope.applyTransition(t: PageTransition, pager: PagerState, page: Int) {
    val off = ((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
    val a = off.absoluteValue
    when (t) {
        PageTransition.Default -> Unit
        PageTransition.Cube -> {
            cameraDistance = 12f * density
            transformOrigin = TransformOrigin(if (off < 0f) 0f else 1f, 0.5f)
            rotationY = -90f * off
        }
        PageTransition.Carousel -> {
            val sc = 1f - 0.14f * a
            scaleX = sc; scaleY = sc
            alpha = 1f - 0.45f * a
        }
        PageTransition.Depth -> if (off > 0f) {
            translationX = size.width * off
            val sc = 1f - 0.25f * off
            scaleX = sc; scaleY = sc
            alpha = 1f - off
        }
        PageTransition.Zoom -> {
            val sc = 1f - 0.22f * a
            scaleX = sc; scaleY = sc
            alpha = 1f - 0.6f * a
        }
        PageTransition.Flip -> {
            cameraDistance = 14f * density
            translationX = size.width * off
            rotationY = 180f * off
            alpha = if (a > 0.5f) 0f else 1f
        }
        PageTransition.Stack -> if (off > 0f) {
            // a página atual fica parada e encolhe; a próxima desliza por cima
            translationX = size.width * off
            val sc = 1f - 0.12f * off
            scaleX = sc; scaleY = sc
            alpha = 1f - 0.6f * off
        }
        PageTransition.Rotate -> {
            transformOrigin = TransformOrigin(0.5f, 1f)
            rotationZ = -22f * off
            alpha = 1f - 0.3f * a
        }
        PageTransition.Accordion -> {
            transformOrigin = TransformOrigin(if (off > 0f) 1f else 0f, 0.5f)
            scaleX = 1f - a
        }
        PageTransition.Cards -> {
            // Como cartas: a página que sai gira um pouco e desce para trás
            transformOrigin = TransformOrigin(0.5f, 1.2f)
            rotationZ = 10f * off
            val sc = 1f - 0.08f * a
            scaleX = sc; scaleY = sc
            translationY = size.height * 0.04f * a
            alpha = 1f - 0.35f * a
        }
        PageTransition.Book -> {
            // Folha de livro: a página gira em torno da lombada, a borda que encosta na próxima
            cameraDistance = 14f * density
            transformOrigin = TransformOrigin(if (off < 0f) 0f else 1f, 0.5f)
            rotationY = -110f * off
            alpha = 1f - 0.25f * a
        }
        PageTransition.Tablet -> {
            cameraDistance = 10f * density
            rotationY = -32f * off
            val sc = 1f - 0.1f * a
            scaleX = sc; scaleY = sc
        }
    }
}

/** Uma página da grade livre. */
@Composable
private fun CellGrid(
    pagerState: PagerState,
    virtualPage: Int,
    page: Int,
    state: LauncherState,
    env: TileEnv,
    vm: LauncherViewModel,
    widgets: WidgetController,
    widgetViews: HashMap<Int, View>,
    stackCurrent: HashMap<String, Int>,
    gridGuides: Boolean,
    enterProgress: androidx.compose.runtime.State<Float>?,
    introProgress: androidx.compose.runtime.State<Float>? = null,
    introFall: Boolean = false,
    jiggleLevel: androidx.compose.runtime.State<Float>? = null,
    drag: HomeDragState,
    pressedId: String?,
    resizingId: String?,
    focusAlpha: Float = 0f,
    onLiveResizeLabel: (String?) -> Unit = {},
) {
    val s = state.settings
    val cols = s.homeColumns
    val rows = s.homeRows
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val marginStart = s.gridMargin.dp
        val marginTop = 8.dp
        val density = LocalDensity.current
        val swPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
        val shPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
        // Fase do balanço (vai e volta de -1 a 1); só é lida na fase de desenho, sem recompor a grade
        val jiggleTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "jiggle")
        val jigglePhase by jiggleTransition.animateFloat(
            initialValue = -1f, targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(150, easing = androidx.compose.animation.core.LinearEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
            ),
            label = "jigglePhase",
        )
        val cw = (maxWidth - marginStart * 2) / cols
        val ch = (maxHeight - marginTop) / rows
        val pageW = constraints.maxWidth.toFloat()
        val motion = s.pageIconMotion
        // Deitado: as células ficam mais baixas, então o ícone diminui para caber (e o nome some se apertar)
        val land = isLandscape()
        val tileLabels = s.showLabels && (!land || ch >= 66.dp)
        val pageDp = s.iconDpFor(page)
        val tileIcon = if (land) minOf(pageDp.dp, ch - (if (tileLabels) 26.dp else 10.dp)).coerceAtLeast(30.dp) else pageDp.dp
        // Redimensionar ao vivo: o widget segue o dedo; a sombra mostra onde vai encaixar
        var live by remember { mutableStateOf<LiveResize?>(null) }

        // Células marcadas enquanto ajusta a grade
        val guides by animateFloatAsState(if (gridGuides) 1f else 0f, tween(220), label = "guides")
        if (guides > 0f) {
            for (gy in 0 until rows) for (gx in 0 until cols) {
                Box(
                    Modifier
                        .offset(marginStart + cw * gx, marginTop + ch * gy)
                        .size(cw, ch)
                        .padding(3.dp)
                        .graphicsLayer { alpha = guides }
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                )
            }
        }

        // Onde o item vai cair
        val t = drag.target
        if (t != null && t.page == page) {
            val tx by animateDpAsState(marginStart + cw * t.x, spring(stiffness = 900f), label = "tx")
            val ty by animateDpAsState(marginTop + ch * t.y, spring(stiffness = 900f), label = "ty")
            Box(
                Modifier
                    .offset(tx, ty)
                    .size(cw * t.w, ch * t.h)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            )
        }

        // Modo foco: escurece toda a página de ponta a ponta (zIndex 5f), deixando só o widget em foco (zIndex 10f) brilhando
        if (focusAlpha > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .zIndex(5f)
                    .background(Color.Black.copy(alpha = focusAlpha))
            )
        }

        androidx.compose.runtime.CompositionLocalProvider(LocalWidgetCorner provides s.widgetCorner.dp) {
        state.home.forEach { item ->
            if (item.page != page) return@forEach
            key(item.id) {
                val lvPos = live?.takeIf { it.id == item.id }
                // Posição: mola em pixels, aplicada só na fase de layout (não recompõe a tela a cada quadro)
                val x = springPx(with(density) { (marginStart + cw * item.x).toPx() }, lvPos?.let { with(density) { (marginStart + it.x).toPx() } }, 520f)
                val y = springPx(with(density) { (marginTop + ch * item.y).toPx() }, lvPos?.let { with(density) { (marginTop + it.y).toPx() } }, 520f)
                // Tamanho também anima: redimensionar pasta/widget desliza em vez de pular
                // Enquanto redimensiona, posição e tamanho seguem o dedo; ao soltar, assentam com mola
                val lv = live?.takeIf { it.id == item.id }
                val wA = springDp(cw * item.w, lv?.w, 420f)
                val hA = springDp(ch * item.h, lv?.h, 420f)
                val hidden = drag.item?.id == item.id
                val merge = drag.mergeTarget == item.id
                val scale by animateFloatAsState(
                    when { merge -> 1.18f; pressedId == item.id -> Motion.pressScale; else -> 1f },
                    Motion.pressSpring, label = "s",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .zIndex(if (resizingId == item.id) 10f else 0f)
                        .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                        .size(wA, hA)
                        .graphicsLayer {
                            alpha = if (hidden) 0f else 1f
                            var sc = scale
                            // Entrada em cascata ao voltar de um app: cada item "respira" com um leve elástico
                            val e = enterProgress?.value ?: 1f
                            if (s.cascadeIcons && e < 1f) {
                                val order = (item.y * cols + item.x) / (cols * rows).toFloat()
                                val local = ((e - order * 0.45f) / 0.55f).coerceIn(0f, 1f)
                                val eased = easeOutBack(local)
                                translationY += (1f - eased) * 26f * density.density
                                sc *= 0.78f + 0.22f * eased
                                alpha *= local
                            }
                            // Cascata de Ajustes/HomeMenu e desbloqueio: cada ícone entra/sai no seu tempo
                            val ie = introProgress?.value ?: 1f
                            if (ie < 1f) {
                                val iorder = (item.y * cols + item.x) / (cols * rows).toFloat()
                                if (introFall) {
                                    // Desbloqueio: sempre toca a animação escolhida nas Configurações (queda, órbita, convergir, pulso, deslizar)
                                    val p = unlockPose(
                                        s.unlockAnim, ie, iorder,
                                        x + with(density) { wA.toPx() } / 2f, y + with(density) { hA.toPx() } / 2f,
                                        swPx / 2f, shPx / 2f, swPx, shPx, density.density,
                                    )
                                    translationX += p.dx
                                    translationY += p.dy
                                    sc *= p.sc
                                    alpha *= p.alpha
                                } else {
                                    // Cascata ao abrir/soltar menu da tela inicial ou Ajustes: queda vertical + mola visível
                                    val ilocal = ((ie - iorder * 0.45f) / 0.55f).coerceIn(0f, 1f)
                                    val ieased = easeOutBack(ilocal)
                                    translationY += (1f - ieased) * 44f * density.density
                                    sc *= 0.74f + 0.26f * ieased
                                    alpha *= ilocal
                                }
                            }
                            // Segurar um ícone: balanço alternado entre vizinhos, como no modo de edição do iOS
                            val jl = jiggleLevel?.value ?: 0f
                            if (jl > 0.01f) rotationZ = jl * 2.2f * jigglePhase * (if ((item.x + item.y) % 2 == 0) 1f else -1f)
                            if (motion) {
                                // Onda: ícones de baixo "atrasam" um pouco ao trocar de página
                                val off = ((pagerState.currentPage - virtualPage) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                                if (off != 0f) {
                                    val lag = 0.10f + 0.30f * ((item.y + item.h / 2f) / rows)
                                    // Atraso máximo no meio da troca e zero quando a página para: antes, parado
                                    // numa página vizinha (ex.: Hoje), os ícones de baixo "vazavam" pela borda
                                    translationX += 2f * off * (1f - kotlin.math.abs(off)) * lag * pageW
                                    sc *= 1f - 0.08f * kotlin.math.abs(off)
                                }
                            }
                            scaleX = sc; scaleY = sc
                        },
                ) {
                    val isResizingThis = resizingId == item.id
                    @Composable
                    fun ResizeHandleOverlay() {
                        if (isResizingThis) {
                            ResizeFrame(
                                item, cw, ch, cols, rows, s.widgetCorner.dp,
                                fits = { cx, cy, cwi, chi -> HomeGrid.fits(state.home, item.page, cx, cy, cwi, chi, cols, rows, exclude = item.id) },
                                onLive = { lv ->
                                    live = lv
                                    onLiveResizeLabel(lv?.let { "${it.cw} × ${it.ch}" })
                                },
                                onCommit = { cx, cy, cwi, chi ->
                                    live = null
                                    onLiveResizeLabel("$cwi × $chi")
                                    vm.setHomeBounds(item.id, cx, cy, cwi, chi, persist = false)
                                },
                            )
                        }
                    }
                    // Altura ao vivo respeitando widgetKeepRatio mesmo durante o arrasto contínuo
                    val liveRows = (hA / ch).coerceAtLeast(0.5f)
                    when {
                        Ids.isFolder(item.id) && (item.w > 1 || item.h > 1) -> state.folders[Ids.raw(item.id)]?.let { f ->
                            Box(Modifier.fillMaxSize().tilt3d(s.widget3d)) {
                                LargeFolderTile(f, env, s.widgetGap, s.folderAlphaAll)
                                ResizeHandleOverlay()
                            }
                        }
                        Ids.isIcon(item.id) -> Box(contentAlignment = Alignment.Center) {
                            if (merge) {
                                Box(
                                    Modifier
                                        .size(s.iconSizeDp.dp + 18.dp)
                                        .clip(RoundedCornerShape(30))
                                        .background(Glass.Accent.copy(alpha = 0.35f))
                                )
                            }
                            ItemTile(item.id, env, tileIcon, tileLabels)
                        }
                        item.id == Ids.CLOCK -> Box(Modifier.fillMaxSize()) {
                            ClockWidget(s.clock24h, hA)
                            ResizeHandleOverlay()
                        }
                        item.id == Ids.SEARCH -> Box(Modifier.fillMaxSize()) {
                            SearchWidget()
                            ResizeHandleOverlay()
                        }
                        item.id in GlassWidgetIds -> {
                            val glassH = if (s.widgetKeepRatio && item.id != Ids.GOOGLE_BAR) minOf(hA, cw * 1.12f * liveRows) else hA
                            Box(
                                Modifier
                                    .tilt3d(s.widget3d)
                                    .fillMaxWidth()
                                    .height(glassH)
                                    .align(if (item.id == Ids.GOOGLE_BAR) Alignment.BottomCenter else Alignment.TopCenter)
                                    .padding(s.widgetGap.dp)
                            ) {
                                GlassWidgetById(item.id, s.userName)
                                // Alça ancorada diretamente ao contêiner real do widget (zero desalinhamento!)
                                ResizeHandleOverlay()
                            }
                        }
                        Ids.isHostWidget(item.id) -> {
                            val kustom = remember(item.id) {
                                Ids.isWidget(item.id) &&
                                    widgets.info(Ids.widgetId(item.id))?.provider?.packageName?.startsWith("org.kustom") == true
                            }
                            val natH = if (s.widgetKeepRatio && !kustom) minOf(hA, cw * 1.12f * liveRows) else hA
                            val shape = RoundedCornerShape(s.widgetCorner.dp)
                            Box(
                                Modifier
                                    .tilt3d(s.widget3d).fillMaxWidth().height(natH).align(Alignment.TopCenter).padding(s.widgetGap.dp)
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .let { mod ->
                                            when (s.materialFinish) {
                                                MaterialFinish.Glass -> when (s.appearanceStyle) {
                                                    AppearanceStyle.Original -> mod.glass(shape, strength = 1.1f).glassTint(Color(0x26101828)).clip(shape)
                                                    AppearanceStyle.Dark -> mod.glass(shape, strength = 1.15f).glassTint(Color(0x66121622)).clip(shape)
                                                    AppearanceStyle.Light -> mod.glass(shape, strength = 1.1f).glassTint(Color(0x52FFFFFF)).clip(shape)
                                                }
                                                MaterialFinish.System -> when (s.appearanceStyle) {
                                                    AppearanceStyle.Original -> if (s.widgetBackdrop) mod.glass(shape, strength = 1.1f).glassTint(Color(0x22101828)).clip(shape) else mod
                                                    AppearanceStyle.Dark -> mod.clip(shape).background(Color(0xE6161922)).border(0.75.dp, Color.White.copy(alpha = 0.12f), shape)
                                                    AppearanceStyle.Light -> mod.clip(shape).background(Color(0xEBF4F6FA)).border(0.75.dp, Color.Black.copy(alpha = 0.08f), shape)
                                                }
                                            }
                                        }
                                ) {
                                    if (Ids.isWidget(item.id)) WidgetCell(Ids.widgetId(item.id), widgets, widgetViews)
                                    else state.stacks[Ids.raw(item.id)]?.let { ids ->
                                        StackCell(Ids.raw(item.id), ids, widgets, widgetViews, stackCurrent, s.userName)
                                    }
                                }
                                // Alça ancorada diretamente ao contêiner real do widget (zero desalinhamento!)
                                ResizeHandleOverlay()
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/** Retângulo do redimensionamento ao vivo: em Dp (segue o dedo) e em células (onde vai encaixar). */
private data class LiveResize(
    val id: String,
    val x: Dp, val y: Dp, val w: Dp, val h: Dp,
    val cx: Int, val cy: Int, val cw: Int, val ch: Int,
    val fits: Boolean,
)

/** Dp com mola até o alvo; se houver um valor "ao vivo", segue ele na hora. */
/** Mola em pixels para a posição dos itens: ao soltar, assenta com um leve amortecimento; ao redimensionar, segue o dedo. */
@Composable
private fun springPx(target: Float, live: Float?, stiffness: Float): Float {
    val a = remember { androidx.compose.animation.core.Animatable(target) }
    LaunchedEffect(target, live) {
        if (live != null) a.snapTo(live) else a.animateTo(target, spring(dampingRatio = 0.82f, stiffness = stiffness))
    }
    return a.value
}

@Composable
private fun springDp(target: Dp, live: Dp?, stiffness: Float): Dp {
    val a = remember { androidx.compose.animation.core.Animatable(target, Dp.VectorConverter) }
    LaunchedEffect(target, live) {
        if (live != null) a.snapTo(live) else a.animateTo(target, spring(dampingRatio = 0.78f, stiffness = stiffness))
    }
    return a.value
}

/**
 * Ajuste de tamanho leve: só um contorno fino e duas setinhas nos cantos (↖ e ↘).
 * O widget acompanha o dedo livremente; uma sombra mostra em quais células ele vai encaixar
 * (fica vermelha se não couber) e, ao soltar, ele desliza com mola para o lugar.
 */
@Composable
private fun ResizeFrame(
    item: HomeItem, cw: Dp, ch: Dp, cols: Int, rows: Int, corner: Dp,
    fits: (Int, Int, Int, Int) -> Boolean,
    onLive: (LiveResize?) -> Unit,
    onCommit: (Int, Int, Int, Int) -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val curItem by rememberUpdatedState(item)
    val curFits by rememberUpdatedState(fits)
    val curLive by rememberUpdatedState(onLive)
    val curCommit by rememberUpdatedState(onCommit)

    // Vídeo 1: sem caixa de contorno e sem linhas de grade — apenas um arco branco espesso no canto inferior direito
    Box(Modifier.fillMaxSize()) {
        Box(
            contentAlignment = Alignment.BottomEnd,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(48.dp)
                .pointerInput(item.id) {
                    val cwPx = with(density) { cw.toPx() }
                    val chPx = with(density) { ch.toPx() }
                    var acc = Offset.Zero
                    var sx = 0; var sy = 0; var sw = 1; var sh = 1
                    var last: LiveResize? = null
                    fun finish() {
                        val l = last
                        last = null
                        if (l != null && l.fits) curCommit(l.cx, l.cy, l.cw, l.ch)
                        else { curLive(null); curCommit(sx, sy, sw, sh) }
                    }
                    detectDragGestures(
                        onDragStart = {
                            acc = Offset.Zero; sx = curItem.x; sy = curItem.y; sw = curItem.w; sh = curItem.h; last = null
                        },
                        onDragEnd = { finish() },
                        onDragCancel = { finish() },
                    ) { change, d ->
                        change.consume()
                        acc += d
                        val l = sx * cwPx
                        val t = sy * chPx
                        val r = ((sx + sw) * cwPx + acc.x).coerceIn(l + cwPx * 0.65f, cols * cwPx)
                        val b = ((sy + sh) * chPx + acc.y).coerceIn(t + chPx * 0.65f, rows * chPx)
                        val cr = (r / cwPx).roundToInt().coerceIn(sx + 1, cols)
                        val cb = (b / chPx).roundToInt().coerceIn(sy + 1, rows)
                        val next = LiveResize(
                            curItem.id,
                            with(density) { l.toDp() }, with(density) { t.toDp() },
                            with(density) { (r - l).toDp() }, with(density) { (b - t).toDp() },
                            sx, sy, cr - sx, cb - sy,
                            curFits(sx, sy, cr - sx, cb - sy),
                        )
                        val prev = last
                        if (prev == null || prev.cw != next.cw || prev.ch != next.ch) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        last = next
                        curLive(next)
                    }
                },
        ) {
            // Arco curvo branco sólido (4.5dp) abraçando exatamente o canto inferior direito arredondado do widget
            androidx.compose.foundation.Canvas(Modifier.size(34.dp).padding(2.dp)) {
                val strokePx = 4.5.dp.toPx()
                val arcRadius = (corner.toPx().coerceIn(14.dp.toPx(), 26.dp.toPx()))
                val diameter = arcRadius * 2f
                val topLeft = Offset(size.width - diameter - strokePx * 0.5f, size.height - diameter - strokePx * 0.5f)
                // Sombra suave para contraste sobre widgets claros
                drawArc(
                    color = Color.Black.copy(alpha = 0.35f),
                    startAngle = 4f,
                    sweepAngle = 82f,
                    useCenter = false,
                    topLeft = topLeft + Offset(0f, 1.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(diameter, diameter),
                    style = Stroke(width = strokePx + 2.dp.toPx(), cap = StrokeCap.Round),
                )
                // Arco branco sólido principal
                drawArc(
                    color = Color.White,
                    startAngle = 4f,
                    sweepAngle = 82f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = androidx.compose.ui.geometry.Size(diameter, diameter),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
internal fun WidgetCell(id: Int, widgets: WidgetController, views: HashMap<Int, View>) {
    val density = LocalDensity.current
    val ref = remember { arrayOfNulls<AppWidgetHostView>(1) }
    var pending by remember { mutableStateOf<androidx.compose.ui.unit.IntSize?>(null) }
    AndroidView(
        factory = { ctx ->
            val v = widgets.createView(ctx, id)
            // Sem espaçamento nem recorte forçados: o widget mantém o próprio formato e fundo
            // (inclusive transparente, como os da Samsung)
            v?.setPadding(0, 0, 0, 0)
            v?.clipToOutline = false
            v?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            ref[0] = v
            (v ?: View(ctx)).also { views[id] = it }
        },
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { pending = it },
    )
    // Avisa o app do novo tamanho só quando o tamanho para de mudar (durante a animação ficaria pesado)
    LaunchedEffect(pending) {
        val sz = pending ?: return@LaunchedEffect
        delay(180)
        val v = ref[0] ?: return@LaunchedEffect
        widgets.applySize(v, (sz.width / density.density).toInt(), (sz.height / density.density).toInt())
    }
}

@Composable
fun ClockWidget(is24h: Boolean, height: Dp) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    val locale = remember { Locale("pt", "BR") }
    val time = SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", locale).format(now)
    val date = SimpleDateFormat("EEEE, d 'de' MMMM", locale).format(now).replaceFirstChar { it.uppercase() }
    val big = (height.value * 0.42f).coerceIn(36f, 92f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(time, style = LabelStyle, fontSize = big.sp, fontWeight = FontWeight.Thin, letterSpacing = (-2).sp)
        Text(
            date, style = LabelStyle, fontSize = 15.sp,
            modifier = Modifier
                .padding(top = 2.dp)
                .glass(RoundedCornerShape(50), strength = 0.8f)
                .padding(horizontal = 14.dp, vertical = 5.dp),
        )
    }
}

@Composable
internal fun SearchWidget() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 10.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(50), strength = 1.1f)
            .padding(horizontal = 18.dp, vertical = 13.dp),
    ) {
        Icon(Icons.Filled.Search, null, tint = Color.White)
        Spacer(Modifier.width(12.dp))
        Text("Buscar apps, contatos, web…", color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageDots(pager: PagerState, map: PageMap, total: Int, todayOffset: Int) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        repeat(total) { i ->
            val selected = map.real(pager.currentPage) == i
            val w by animateDpAsState(if (selected) 18.dp else 6.dp, spring(stiffness = 600f), label = "dot")
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(width = w, height = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = if (selected) 0.95f else 0.45f))
                    .then(if (todayOffset == 1 && i == 0 && !selected) Modifier.border(1.dp, Color.White, CircleShape) else Modifier)
            )
        }
    }
}

@Composable
private fun Dock(
    state: LauncherState,
    env: TileEnv,
    vm: LauncherViewModel,
    drag: HomeDragState,
    onOpen: (String, Rect) -> Unit,
    onItemMenu: (id: String, inDock: Boolean, bounds: Rect) -> Unit,
    onSwipeUp: ((String) -> Unit)?,
    detach: GridDetach,
    dockOverride: List<String>?,
    smart: List<String>,
) {
    val s = state.settings
    val corner = s.dockCorner.dp
    val dockItems = dockOverride ?: state.dock
    val shape = when (s.dockShape) {
        DockShape.Floating -> RoundedCornerShape(corner)
        DockShape.Pill -> RoundedCornerShape(50)
        DockShape.Bar -> RoundedCornerShape(topStart = corner, topEnd = corner)
    }
    val kind = when (s.dockStyle) {
        // "Vidro" segue o estilo da interface: com Liquid Glass ligado, a dock refrata igual aos widgets
        DockStyle.Glass -> when (LocalPalette.current.style) {
            UiStyle.Liquid -> SurfaceKind.Liquid
            UiStyle.Blur -> SurfaceKind.Blur
            UiStyle.Glass -> SurfaceKind.Frosted
            UiStyle.Soft -> SurfaceKind.Soft
        }
        DockStyle.Liquid -> SurfaceKind.Liquid
        DockStyle.Blur -> SurfaceKind.Blur
        DockStyle.Soft -> SurfaceKind.Soft
        DockStyle.Transparent -> SurfaceKind.None
    }
    // Deitado: dock mais baixa (sem nomes, menos margem) e sem esticar de ponta a ponta
    val land = isLandscape()
    val dockLabels = s.dockLabels && !land
    val dockPad = if (land) minOf(s.dockPadding, 4) else s.dockPadding
    val iconSize = (s.iconSizeDp * s.dockIconScale / 100f * (if (land) 0.85f else 1f)).dp
    // Altura exata do ícone (+ nome): nada fica cortado nem desalinhado
    // Espaço em cima para o contador de notificações não ser cortado
    val cellH = iconSize + 12.dp + (if (dockLabels) 20.dp else 0.dp)
    val count = (dockItems.size + smart.size).coerceAtLeast(1)
    val highlight by animateFloatAsState(if (drag.overDock) 1.06f else 1f, spring(stiffness = 600f), label = "dockHi")

    val outer = when (s.dockShape) {
        DockShape.Bar -> Modifier.fillMaxWidth()
        DockShape.Pill -> Modifier.navigationBarsPadding().padding(bottom = 12.dp)
        DockShape.Floating -> Modifier.navigationBarsPadding().padding(horizontal = s.dockMargin.dp).padding(bottom = if (land) 4.dp else 10.dp)
            .then(if (land) Modifier.widthIn(max = 640.dp) else Modifier).fillMaxWidth()
    }
    // Posição: sobe a dock e (no formato pílula) encosta à esquerda/direita
    val dockAlignment = when (s.dockAlign) { -1 -> Alignment.CenterStart; 1 -> Alignment.CenterEnd; else -> Alignment.Center }
    Box(
        Modifier.fillMaxWidth().padding(bottom = s.dockLift.dp).padding(horizontal = if (s.dockAlign != 0) 12.dp else 0.dp),
        contentAlignment = dockAlignment,
    ) {
        Box(
            outer
                .onGloballyPositioned { drag.dockArea = it.boundsInWindow() }
                .graphicsLayer { scaleX = highlight; scaleY = highlight }
                .animateContentSize(spring(stiffness = 600f))
                .surface(kind, shape)
                .touchGlow(s.touchGlow)
                .then(if (s.dockShape == DockShape.Bar) Modifier.navigationBarsPadding() else Modifier)
                .padding(vertical = dockPad.dp, horizontal = if (s.dockShape == DockShape.Pill) 14.dp else 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (dockItems.isEmpty() && smart.isEmpty()) {
                Text(
                    "Arraste apps para cá",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
                    modifier = Modifier.padding(8.dp),
                )
            } else {
                val gridMod = if (s.dockShape == DockShape.Pill) {
                    Modifier.width((iconSize + 22.dp) * count).height(cellH)
                } else Modifier.fillMaxWidth().height(cellH)
                BoxWithConstraints(gridMod) {
                    // Muitos apps ou ícone grande: diminui o ícone para caber, em vez de cortar
                    val fit = minOf(iconSize, maxWidth / count - 16.dp).coerceAtLeast(28.dp)
                    Row(Modifier.fillMaxSize()) {
                        if (dockItems.isNotEmpty()) ReorderableGrid(
                            items = dockItems,
                            columns = dockItems.size,
                            gridState = rememberLazyGridState(),
                            scrollEnabled = false,
                            // Dock da rotina não é reordenável (é só uma troca temporária)
                            reorderEnabled = dockOverride == null,
                            modifier = Modifier.weight(dockItems.size.toFloat()).fillMaxHeight(),
                            onMove = vm::moveDock,
                            onDragFinished = vm::commit,
                            onTap = onOpen,
                            onLongPress = { id, b -> onItemMenu(id, true, b) },
                            onSwipeUp = onSwipeUp,
                            detach = detach,
                        ) { id, _, _ ->
                            Box(Modifier.fillMaxWidth().height(cellH), contentAlignment = Alignment.Center) {
                                ItemTile(id, env, fit, showLabel = dockLabels, compact = true)
                            }
                        }
                        // Sugestões do dock inteligente (com um brilho para diferenciar)
                        smart.forEach { id ->
                            key(id) {
                                val appear = remember { androidx.compose.animation.core.Animatable(0f) }
                                LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 300f)) }
                                val rect = remember { arrayOf(Rect()) }
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .onGloballyPositioned { c -> c.boundsInWindow().let { rect[0] = Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) } }
                                        .graphicsLayer { val a = appear.value; scaleX = 0.6f + 0.4f * a; scaleY = scaleX; alpha = a.coerceIn(0f, 1f) }
                                        .pointerInput(id) {
                                            detectTapGestures(
                                                onTap = { onOpen(id, rect[0]) },
                                                onLongPress = { onItemMenu(id, false, rect[0]) },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ItemTile(id, env, fit, showLabel = dockLabels, compact = true)
                                    Text(
                                        "✦", color = Color.White, fontSize = 11.sp,
                                        modifier = Modifier.align(Alignment.TopStart).padding(start = 4.dp)
                                            .clip(CircleShape).background(Glass.Accent.copy(alpha = 0.85f)).padding(horizontal = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pilha de widgets: vários widgets no mesmo espaço; desliza para cima/baixo para trocar.
 * O gesto é lido antes do widget (passe Initial), então funciona até em widgets que são botões.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StackCell(
    stackId: String,
    ids: List<Int>,
    widgets: WidgetController,
    views: HashMap<Int, View>,
    current: HashMap<String, Int>,
    userName: String,
) {
    val pager = rememberPagerState { ids.size }
    val scope = rememberCoroutineScope()
    val curIds by rememberUpdatedState(ids)
    LaunchedEffect(pager, ids) {
        snapshotFlow { pager.currentPage }.collect { p -> curIds.getOrNull(p)?.let { current[stackId] = it } }
    }
    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(ids.size) {
                if (ids.size < 2) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var total = Offset.Zero
                    var dragging = false
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) break
                        // Segurou e começou a arrastar o widget inteiro: não é com a pilha
                        if (!dragging && c.isConsumed) return@awaitEachGesture
                        val d = c.positionChange()
                        tracker.addPosition(c.uptimeMillis, c.position)
                        if (!dragging) {
                            total += d
                            val slop = viewConfiguration.touchSlop
                            if (abs(total.y) > slop && abs(total.y) > abs(total.x) * 1.2f) dragging = true
                            else if (abs(total.x) > slop) return@awaitEachGesture
                        }
                        if (dragging) {
                            c.consume()
                            pager.dispatchRawDelta(-d.y)
                        }
                    }
                    if (dragging) {
                        val v = tracker.calculateVelocity().y
                        val pos = pager.currentPage + pager.currentPageOffsetFraction
                        val target = when {
                            v < -500f -> kotlin.math.ceil(pos).toInt()
                            v > 500f -> kotlin.math.floor(pos).toInt()
                            else -> pos.roundToInt()
                        }.coerceIn(0, curIds.size - 1)
                        scope.launch { pager.animateScrollToPage(target, animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f)) }
                    }
                }
            }
    ) {
        VerticalPager(
            state = pager,
            userScrollEnabled = false,
            beyondViewportPageCount = 1,
            key = { p -> ids.getOrElse(p) { p } },
            modifier = Modifier.fillMaxSize(),
        ) { p ->
            val wid = ids.getOrNull(p)
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val off = ((pager.currentPage - p) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
                        val a = off.absoluteValue
                        // Física 3D Rolodex / cilindro (vídeo 2): rotação no eixo X + perspectiva + escala + fade
                        cameraDistance = 12f * density
                        rotationX = (off * 48f).coerceIn(-52f, 52f)
                        transformOrigin = TransformOrigin(0.5f, if (off > 0f) 0.25f else 0.75f)
                        translationY = -off * size.height * 0.06f
                        val sc = 1f - 0.12f * a
                        scaleX = sc
                        scaleY = sc
                        alpha = (1f - 0.80f * a).coerceIn(0.2f, 1f)
                    }
            ) {
                if (wid != null) {
                    val glassId = Ids.glassFromCode(wid)
                    if (glassId != null) GlassWidgetById(glassId, userName) else WidgetCell(wid, widgets, views)
                }
            }
        }
        if (ids.size > 1) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = 3.dp, vertical = 5.dp),
            ) {
                repeat(ids.size) { i ->
                    val sel = pager.currentPage == i
                    val dotSize by animateDpAsState(if (sel) 6.dp else 4.5.dp, spring(stiffness = 600f), label = "stackDot")
                    Box(
                        Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (sel) 0.98f else 0.42f))
                    )
                }
            }
        }
    }
}

/** Curva com um pequeno "passar do ponto" no fim (efeito elástico). */
private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f; val c3 = c1 + 1f
    val t = x - 1f
    return 1f + c3 * t * t * t + c1 * t * t
}

/** Inclinação atual do celular (-1..1), para a paralaxe 3D dos widgets. */
object Tilt3D {
    val value = androidx.compose.runtime.mutableStateOf(Offset.Zero)
}

/** Gira levemente em 3D conforme a inclinação do celular. */
fun Modifier.tilt3d(enabled: Boolean): Modifier = if (!enabled) this else this.graphicsLayer {
    val t = Tilt3D.value.value
    cameraDistance = 14f * density
    rotationY = t.x * 7f
    rotationX = -t.y * 7f
}

/** Lê a inclinação do celular (só enquanto a launcher está aberta). */
@Composable
private fun TiltEffect(onTilt: (Float, Float) -> Unit) {
    val context = LocalContext.current
    val cb by rememberUpdatedState(onTilt)
    LifecycleResumeEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val smooth = floatArrayOf(0f, 0f)
        val sent = floatArrayOf(9f, 9f)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val tx = (-e.values[0] / 9.81f).coerceIn(-1f, 1f)
                val ty = ((e.values[1] - 6.5f) / 9.81f).coerceIn(-1f, 1f)
                smooth[0] += (tx - smooth[0]) * 0.12f
                smooth[1] += (ty - smooth[1]) * 0.12f
                // Só redesenha os widgets quando a inclinação muda de verdade
                // (sem isso eles eram redesenhados ~50 vezes por segundo com o celular parado)
                if (kotlin.math.abs(smooth[0] - sent[0]) > 0.018f || kotlin.math.abs(smooth[1] - sent[1]) > 0.018f) {
                    sent[0] = smooth[0]; sent[1] = smooth[1]
                    cb(smooth[0], smooth[1])
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose { sm.unregisterListener(listener) }
    }
}
