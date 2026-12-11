package com.igor.frosthome.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Grade com: toque = abrir, pressionar = menu, pressionar e arrastar = reordenar.
 * Os outros itens deslizam suavemente para abrir espaço (animateItem).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReorderableGrid(
    items: List<String>,
    columns: Int,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    reorderEnabled: Boolean = true,
    scrollEnabled: Boolean = true,
    verticalSpacing: Dp = 14.dp,
    onMove: (from: Int, to: Int) -> Unit,
    onDragFinished: () -> Unit,
    onTap: (id: String, bounds: android.graphics.Rect) -> Unit,
    onLongPress: (id: String, bounds: android.graphics.Rect) -> Unit,
    /** Se não for nulo, soltar um item no centro de outro chama [onMerge] (ex.: criar pasta). */
    canMerge: ((dragged: String, target: String) -> Boolean)? = null,
    onMerge: (dragged: String, target: String) -> Unit = { _, _ -> },
    highlightColor: Color = Color.White,
    /** Deslizar para cima num ícone (opcional). */
    onSwipeUp: ((String) -> Unit)? = null,
    /** Permite arrastar o item para fora da grade (da gaveta para a tela inicial). */
    detach: GridDetach? = null,
    /** Avisa quando um item começa/termina de ser arrastado. */
    onDragActive: ((Boolean) -> Unit)? = null,
    itemContent: @Composable (id: String, pressed: Boolean, dragging: Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLong by rememberUpdatedState(onLongPress)
    val currentOnFinished by rememberUpdatedState(onDragFinished)
    val currentReorder by rememberUpdatedState(reorderEnabled)
    val currentCanMerge by rememberUpdatedState(canMerge)
    val currentOnMerge by rememberUpdatedState(onMerge)
    val currentSwipe by rememberUpdatedState(onSwipeUp)
    val currentDetach by rememberUpdatedState(detach)
    val currentDragActive by rememberUpdatedState(onDragActive)

    val drag = remember(gridState) {
        DragState(
            state = gridState,
            scope = scope,
            canMerge = { a, b -> currentCanMerge?.invoke(a, b) == true },
            mergeEnabled = { currentCanMerge != null },
            onMergeReady = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
            onMove = { f, t -> currentOnMove(f, t) },
        )
    }
    var pressedKey by remember { mutableStateOf<Any?>(null) }
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }

    LaunchedEffect(drag) {
        for (diff in drag.scrollChannel) gridState.scrollBy(diff)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        userScrollEnabled = scrollEnabled,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        modifier = modifier
            .onGloballyPositioned { coords[0] = it }
            .pointerInput(drag) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val hit = drag.itemAt(down.position) ?: return@awaitEachGesture
                down.consume()
                val key = hit.key as String
                pressedKey = key

                // 0 = toque, 1 = cancelado (rolagem/outro gesto), 2 = deslizou para cima no ícone
                var outcome = 0
                val swipeThreshold = 34.dp.toPx()
                val releasedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null) { outcome = 1; break }
                        if (!ch.pressed) { outcome = 0; break }
                        val tot = ch.position - down.position
                        if (currentSwipe != null && tot.y < 0f && abs(tot.y) > abs(tot.x)) {
                            ch.consume()
                            if (-tot.y > swipeThreshold) { outcome = 2; break }
                        } else if (ch.isConsumed || tot.getDistance() > viewConfiguration.touchSlop) {
                            outcome = 1; break
                        }
                    }
                    true
                }
                if (releasedEarly != null) {
                    pressedKey = null
                    when (outcome) {
                        0 -> {
                            val origin = coords[0]?.takeIf { it.isAttached }
                                ?.localToWindow(Offset(hit.offset.x.toFloat(), hit.offset.y.toFloat()))
                                ?: Offset.Zero
                            val bounds = android.graphics.Rect(
                                origin.x.toInt(), origin.y.toInt(),
                                (origin.x + hit.size.width).toInt(), (origin.y + hit.size.height).toInt(),
                            )
                            currentOnTap(key, bounds)
                        }
                        2 -> {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentSwipe?.invoke(key)
                            // engole o resto do gesto
                            while (true) {
                                val e = awaitPointerEvent()
                                e.changes.forEach { it.consume() }
                                if (e.changes.none { it.pressed }) break
                            }
                        }
                    }
                    return@awaitEachGesture
                }

                // Pressionou e segurou
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val canDrag = currentReorder
                if (canDrag) drag.start(hit)
                var travelled = 0f
                var dragging = false
                var detached = false
                val grab = down.position - Offset(hit.offset.x.toFloat(), hit.offset.y.toFloat())
                var lastWindow = Offset.Zero
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume(); break
                    }
                    val delta = change.positionChange()
                    change.consume()
                    travelled += delta.getDistance()
                    val win = coords[0]?.takeIf { it.isAttached }?.localToWindow(change.position) ?: change.position
                    lastWindow = win
                    val det = currentDetach
                    if (detached) {
                        det?.onMove(win)
                        continue
                    }
                    if (!dragging && travelled > viewConfiguration.touchSlop) {
                        dragging = true
                        pressedKey = null
                        currentDragActive?.invoke(true)
                    }
                    if (dragging && det != null && det.shouldDetach(key, win)) {
                        // Saiu da gaveta: passa o item para a tela inicial
                        detached = true
                        if (canDrag) drag.stop()
                        det.onDetach(key, win, hit.size, grab)
                        continue
                    }
                    if (canDrag && dragging) drag.onDrag(delta)
                }
                pressedKey = null
                if (dragging) currentDragActive?.invoke(false)
                if (detached) {
                    currentDetach?.onDrop(lastWindow)
                    return@awaitEachGesture
                }
                val mergeTarget = if (canDrag) drag.stop() else null
                when {
                    dragging && mergeTarget != null -> currentOnMerge(key, mergeTarget)
                    dragging && canDrag -> currentOnFinished()
                    dragging -> Unit
                    else -> {
                        val o = coords[0]?.takeIf { it.isAttached }
                            ?.localToWindow(Offset(hit.offset.x.toFloat(), hit.offset.y.toFloat())) ?: Offset.Zero
                        currentOnLong(key, android.graphics.Rect(o.x.toInt(), o.y.toInt(), (o.x + hit.size.width).toInt(), (o.y + hit.size.height).toInt()))
                    }
                }
            }
        },
    ) {
        itemsIndexed(items, key = { _, id -> id }) { _, id ->
            val isDragging = drag.draggingKey == id
            val isMergeTarget = drag.mergeKey == id
            val mergeReady = drag.mergeReady
            val scale by animateFloatAsState(
                targetValue = when {
                    isDragging && mergeReady -> 0.82f
                    isDragging -> 1.12f
                    isMergeTarget && mergeReady -> 1.22f
                    isMergeTarget -> 1.1f
                    pressedKey == id -> 0.9f
                    else -> 1f
                },
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
                label = "press",
            )
            val ring = if (isMergeTarget) (if (mergeReady) 0.4f else 0.18f) else 0f
            val itemModifier = if (isDragging) {
                Modifier
                    .zIndex(1f)
                    .graphicsLayer {
                        translationX = drag.draggingOffset.x
                        translationY = drag.draggingOffset.y
                        scaleX = scale
                        scaleY = scale
                    }
            } else {
                Modifier
                    .animateItem()
                    .graphicsLayer { scaleX = scale; scaleY = scale }
            }
            Box(
                itemModifier.drawBehind {
                    if (ring > 0f) {
                        val r = size.minDimension * 0.32f
                        drawRoundRect(
                            color = highlightColor.copy(alpha = ring),
                            topLeft = Offset(size.width * 0.06f, -size.height * 0.04f),
                            size = Size(size.width * 0.88f, size.width * 0.88f),
                            cornerRadius = CornerRadius(r, r),
                        )
                    }
                }
            ) { itemContent(id, pressedKey == id, isDragging) }
        }
    }
}

/** Arrastar um item para fora da grade (coordenadas da janela). */
interface GridDetach {
    fun shouldDetach(id: String, window: Offset): Boolean
    fun onDetach(id: String, window: Offset, size: IntSize, grab: Offset)
    fun onMove(window: Offset)
    fun onDrop(window: Offset)
}

class DragState(
    private val state: LazyGridState,
    private val scope: CoroutineScope,
    private val canMerge: (String, String) -> Boolean,
    private val mergeEnabled: () -> Boolean,
    private val onMergeReady: () -> Unit,
    private val onMove: (Int, Int) -> Unit,
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set
    /** Item sob o centro do item arrastado (alvo para virar pasta). */
    var mergeKey by mutableStateOf<Any?>(null)
        private set
    /** Ficou parado tempo suficiente em cima: soltar agora junta os dois. */
    var mergeReady by mutableStateOf(false)
        private set

    private var initialOffset by mutableStateOf(Offset.Zero)
    private var delta by mutableStateOf(Offset.Zero)
    val scrollChannel = Channel<Float>(Channel.CONFLATED)

    private var hoverJob: Job? = null
    private var hoverKey: Any? = null
    private var hoverIsMerge = false

    private val current: LazyGridItemInfo?
        get() = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == draggingKey }

    val draggingOffset: Offset
        get() = current?.let { initialOffset + delta - it.offset.toOffset() } ?: Offset.Zero

    fun itemAt(pos: Offset): LazyGridItemInfo? = state.layoutInfo.visibleItemsInfo.firstOrNull {
        pos.x.toInt() in it.offset.x..(it.offset.x + it.size.width) &&
            pos.y.toInt() in it.offset.y..(it.offset.y + it.size.height)
    }

    fun start(item: LazyGridItemInfo) {
        draggingKey = item.key
        initialOffset = item.offset.toOffset()
        delta = Offset.Zero
        cancelHover()
    }

    fun onDrag(d: Offset) {
        delta += d
        val item = current ?: return
        val start = item.offset.toOffset() + draggingOffset
        val center = start + Offset(item.size.width / 2f, item.size.height / 2f)
        val target = state.layoutInfo.visibleItemsInfo.firstOrNull {
            it.key != item.key &&
                center.x.toInt() in it.offset.x..(it.offset.x + it.size.width) &&
                center.y.toInt() in it.offset.y..(it.offset.y + it.size.height)
        }

        if (target == null) {
            cancelHover()
            val top = start.y
            val bottom = start.y + item.size.height
            val vpStart = state.layoutInfo.viewportStartOffset
            val vpEnd = state.layoutInfo.viewportEndOffset
            val diff = when {
                bottom > vpEnd -> bottom - vpEnd
                top < vpStart -> top - vpStart
                else -> 0f
            }
            if (diff != 0f) scrollChannel.trySend(diff * 0.6f)
            return
        }

        val merging = mergeEnabled()
        val tCenter = target.offset.toOffset() + Offset(target.size.width / 2f, target.size.height / 2f)
        val inMergeZone = merging &&
            (center - tCenter).getDistance() < target.size.width * 0.32f &&
            canMerge(item.key as String, target.key as String)

        if (target.key == hoverKey && inMergeZone == hoverIsMerge) return // mesma intenção, já agendada
        cancelHover()
        hoverKey = target.key
        hoverIsMerge = inMergeZone
        if (inMergeZone) {
            mergeKey = target.key
            hoverJob = scope.launch {
                delay(260)
                mergeReady = true
                onMergeReady()
            }
        } else if (!merging) {
            reorderTo(target.key)
        } else {
            // Pequena espera para dar tempo de chegar ao centro de outro app (criar pasta)
            hoverJob = scope.launch {
                delay(110)
                reorderTo(target.key)
            }
        }
    }

    private fun reorderTo(targetKey: Any) {
        val info = state.layoutInfo.visibleItemsInfo
        val from = info.firstOrNull { it.key == draggingKey }?.index ?: return
        val to = info.firstOrNull { it.key == targetKey }?.index ?: return
        if (from == state.firstVisibleItemIndex || to == state.firstVisibleItemIndex) {
            val i = state.firstVisibleItemIndex
            val o = state.firstVisibleItemScrollOffset
            scope.launch { state.scrollToItem(i, o) }
        }
        onMove(from, to)
        hoverKey = null
    }

    private fun cancelHover() {
        hoverJob?.cancel()
        hoverJob = null
        hoverKey = null
        hoverIsMerge = false
        mergeKey = null
        mergeReady = false
    }

    /** Termina o arraste. Retorna o alvo se for para juntar em pasta. */
    fun stop(): String? {
        val result = if (mergeReady) mergeKey as? String else null
        cancelHover()
        draggingKey = null
        delta = Offset.Zero
        return result
    }
}
