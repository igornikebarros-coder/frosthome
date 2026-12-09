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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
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
    onLongPress: (String) -> Unit,
    itemContent: @Composable (id: String, pressed: Boolean, dragging: Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLong by rememberUpdatedState(onLongPress)
    val currentOnFinished by rememberUpdatedState(onDragFinished)
    val currentReorder by rememberUpdatedState(reorderEnabled)

    val drag = remember(gridState) { DragState(gridState, scope) { f, t -> currentOnMove(f, t) } }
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

                var cancelled = false
                var up: PointerInputChange? = null
                val releasedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    up = waitForUpOrCancellation()
                    if (up == null) cancelled = true
                    true
                }
                if (releasedEarly != null) {
                    pressedKey = null
                    if (!cancelled) {
                        val origin = coords[0]?.takeIf { it.isAttached }
                            ?.localToWindow(Offset(hit.offset.x.toFloat(), hit.offset.y.toFloat()))
                            ?: Offset.Zero
                        val bounds = android.graphics.Rect(
                            origin.x.toInt(), origin.y.toInt(),
                            (origin.x + hit.size.width).toInt(), (origin.y + hit.size.height).toInt(),
                        )
                        currentOnTap(key, bounds)
                    }
                    return@awaitEachGesture
                }

                // Pressionou e segurou
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val canDrag = currentReorder
                if (canDrag) drag.start(hit)
                var travelled = 0f
                var dragging = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume(); break
                    }
                    val delta = change.positionChange()
                    change.consume()
                    travelled += delta.getDistance()
                    if (canDrag) {
                        if (!dragging && travelled > viewConfiguration.touchSlop) {
                            dragging = true
                            pressedKey = null
                        }
                        if (dragging) drag.onDrag(delta)
                    }
                }
                pressedKey = null
                if (canDrag) drag.stop()
                if (dragging) currentOnFinished() else currentOnLong(key)
            }
        },
    ) {
        itemsIndexed(items, key = { _, id -> id }) { _, id ->
            val isDragging = drag.draggingKey == id
            val scale by animateFloatAsState(
                targetValue = when {
                    isDragging -> 1.12f
                    pressedKey == id -> 0.9f
                    else -> 1f
                },
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                label = "press",
            )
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
            Box(itemModifier) { itemContent(id, pressedKey == id, isDragging) }
        }
    }
}

class DragState(
    private val state: LazyGridState,
    private val scope: CoroutineScope,
    private val onMove: (Int, Int) -> Unit,
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set
    private var initialOffset by mutableStateOf(Offset.Zero)
    private var delta by mutableStateOf(Offset.Zero)
    val scrollChannel = Channel<Float>(Channel.CONFLATED)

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
        if (target != null) {
            if (item.index == state.firstVisibleItemIndex || target.index == state.firstVisibleItemIndex) {
                val i = state.firstVisibleItemIndex
                val o = state.firstVisibleItemScrollOffset
                scope.launch { state.scrollToItem(i, o) }
            }
            onMove(item.index, target.index)
        } else {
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
        }
    }

    fun stop() {
        draggingKey = null
        delta = Offset.Zero
    }
}

