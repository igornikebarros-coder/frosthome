package com.igor.frosthome.ui

import android.appwidget.AppWidgetHostView
import android.graphics.Rect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.rotate
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.DockShape
import com.igor.frosthome.data.DockStyle
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.WidgetEntry
import com.igor.frosthome.system.SystemActions
import com.igor.frosthome.widgets.WidgetController
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: LauncherState,
    env: TileEnv,
    vm: LauncherViewModel,
    widgets: WidgetController,
    resizingWidget: Int?,
    onDoneResize: () -> Unit,
    onWidgetMenu: (Int) -> Unit,
    onOpen: (String, Rect) -> Unit,
    onItemMenu: (id: String, inDock: Boolean) -> Unit,
) {
    val s = state.settings
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        if (s.showClock) Clock(s.clock24h) else Spacer(Modifier.height(24.dp))

        // Widgets: largura em % → dois ou mais podem ficar lado a lado
        var rowWidthPx by remember { mutableIntStateOf(0) }
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .onSizeChanged { rowWidthPx = it.width }
                .animateContentSize(spring(stiffness = 500f)),
            horizontalArrangement = Arrangement.Center,
        ) {
            state.widgets.forEach { entry ->
                key(entry.id) {
                    WidgetSlot(
                        entry = entry,
                        widgets = widgets,
                        rowWidthPx = rowWidthPx,
                        resizing = resizingWidget == entry.id,
                        onLongPress = { onWidgetMenu(entry.id) },
                        onResize = { h, w, done -> vm.resizeWidget(entry.id, h, w, persist = done) },
                        onDoneResize = onDoneResize,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Apps da tela inicial
        val rows = ((state.home.size + s.homeColumns - 1) / s.homeColumns).coerceAtLeast(1)
        val rowHeight = s.iconSizeDp.dp + (if (s.showLabels) 24.dp else 4.dp) + 14.dp
        ReorderableGrid(
            items = state.home,
            columns = s.homeColumns,
            gridState = rememberLazyGridState(),
            scrollEnabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight * rows)
                .padding(horizontal = 12.dp),
            onMove = vm::moveHome,
            onDragFinished = vm::commit,
            onTap = onOpen,
            onLongPress = { onItemMenu(it, false) },
        ) { id, _, _ ->
            ItemTile(id, env, s.iconSizeDp.dp, s.showLabels)
        }

        Spacer(Modifier.height(12.dp))

        // Dock
        if (s.dockEnabled) {
            Dock(state, env, vm, onOpen, onItemMenu)
        } else {
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun Dock(
    state: LauncherState,
    env: TileEnv,
    vm: LauncherViewModel,
    onOpen: (String, Rect) -> Unit,
    onItemMenu: (id: String, inDock: Boolean) -> Unit,
) {
    val s = state.settings
    val corner = s.dockCorner.dp
    val shape = when (s.dockShape) {
        DockShape.Floating -> RoundedCornerShape(corner)
        DockShape.Pill -> RoundedCornerShape(50)
        DockShape.Bar -> RoundedCornerShape(topStart = corner, topEnd = corner)
    }
    val kind = when (s.dockStyle) {
        DockStyle.Glass -> SurfaceKind.Frosted
        DockStyle.Liquid -> SurfaceKind.Liquid
        DockStyle.Solid -> SurfaceKind.Solid
        DockStyle.Transparent -> SurfaceKind.None
    }
    val iconSize = (s.iconSizeDp * s.dockIconScale / 100f).dp
    val cellH = iconSize + (if (s.dockLabels) 24.dp else 6.dp)
    val count = state.dock.size.coerceAtLeast(1)

    val outer = when (s.dockShape) {
        DockShape.Bar -> Modifier.fillMaxWidth()
        DockShape.Pill -> Modifier.navigationBarsPadding().padding(bottom = 12.dp)
        DockShape.Floating -> Modifier.navigationBarsPadding().padding(horizontal = 14.dp).padding(bottom = 10.dp).fillMaxWidth()
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            outer
                .animateContentSize(spring(stiffness = 600f))
                .surface(kind, shape)
                .then(if (s.dockShape == DockShape.Bar) Modifier.navigationBarsPadding() else Modifier)
                .padding(vertical = 12.dp, horizontal = if (s.dockShape == DockShape.Pill) 14.dp else 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (state.dock.isEmpty()) {
                Text(
                    "Pressione um app na gaveta → \"Adicionar ao dock\"",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
                    modifier = Modifier.padding(8.dp),
                )
            } else {
                val gridMod = if (s.dockShape == DockShape.Pill) {
                    Modifier.width((iconSize + 22.dp) * count).height(cellH)
                } else Modifier.fillMaxWidth().height(cellH)
                ReorderableGrid(
                    items = state.dock,
                    columns = count,
                    gridState = rememberLazyGridState(),
                    scrollEnabled = false,
                    modifier = gridMod,
                    onMove = vm::moveDock,
                    onDragFinished = vm::commit,
                    onTap = onOpen,
                    onLongPress = { onItemMenu(it, true) },
                ) { id, _, _ ->
                    ItemTile(id, env, iconSize, showLabel = s.dockLabels)
                }
            }
        }
    }
}

@Composable
private fun Clock(is24h: Boolean) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    val locale = remember { Locale("pt", "BR") }
    val time = SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", locale).format(now)
    val date = SimpleDateFormat("EEEE, d 'de' MMMM", locale).format(now)
        .replaceFirstChar { it.uppercase() }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 36.dp, bottom = 16.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { SystemActions.openAlarms(context) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(time, style = LabelStyle, fontSize = 76.sp, fontWeight = FontWeight.Thin, letterSpacing = (-2).sp)
        Text(
            date, style = LabelStyle, fontSize = 15.sp,
            modifier = Modifier
                .padding(top = 4.dp)
                .glass(RoundedCornerShape(50), strength = 0.8f)
                .padding(horizontal = 14.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun WidgetSlot(
    entry: WidgetEntry,
    widgets: WidgetController,
    rowWidthPx: Int,
    resizing: Boolean,
    onLongPress: () -> Unit,
    onResize: (heightDp: Int, widthPct: Int, done: Boolean) -> Unit,
    onDoneResize: () -> Unit,
) {
    val info = remember(entry.id) { widgets.info(entry.id) } ?: return
    val density = LocalDensity.current
    val defaultH = with(density) { info.minHeight.toDp() }.value.coerceIn(60f, 320f)
    var heightDp by remember(entry.id) { mutableFloatStateOf(if (entry.heightDp > 0) entry.heightDp.toFloat() else defaultH) }
    var widthPct by remember(entry.id) { mutableFloatStateOf(entry.widthPct.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(entry.heightDp, entry.widthPct) {
        if (!dragging) {
            if (entry.heightDp > 0) heightDp = entry.heightDp.toFloat()
            widthPct = entry.widthPct.toFloat()
        }
    }
    val currentLongPress by rememberUpdatedState(onLongPress)
    val viewRef = remember { arrayOfNulls<AppWidgetHostView>(1) }
    val accent = Glass.Accent

    val slotModifier = if (rowWidthPx > 0) {
        Modifier.width(with(density) { (rowWidthPx * widthPct / 100f).toDp() })
    } else Modifier.fillMaxWidth()

    Column(slotModifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            AndroidView(
                factory = { ctx ->
                    val v = widgets.createView(ctx, entry.id) { currentLongPress() }
                    viewRef[0] = v
                    v ?: android.view.View(ctx)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .onSizeChanged { sz ->
                        val v = viewRef[0] ?: return@onSizeChanged
                        widgets.applySize(v, (sz.width / density.density).toInt(), (sz.height / density.density).toInt())
                    },
            )
            if (resizing) {
                // Moldura + bloqueia toques no widget enquanto redimensiona
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .border(2.dp, accent, RoundedCornerShape(24.dp))
                        .pointerInput(Unit) { detectTapGestures { } }
                )
                // Alça no canto: arraste para mudar largura e altura
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 6.dp, y = 6.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .border(2.dp, Color.White, CircleShape)
                        .pointerInput(entry.id, rowWidthPx) {
                            detectDragGestures(
                                onDragStart = { dragging = true },
                                onDrag = { change, d ->
                                    change.consume()
                                    heightDp = (heightDp + d.y / density.density).coerceIn(48f, 640f)
                                    if (rowWidthPx > 0) {
                                        widthPct = (widthPct + d.x / rowWidthPx * 100f).coerceIn(25f, 100f)
                                    }
                                    onResize(heightDp.roundToInt(), widthPct.roundToInt(), false)
                                },
                                onDragEnd = {
                                    dragging = false
                                    widthPct = snapPct(widthPct)
                                    onResize(heightDp.roundToInt(), widthPct.roundToInt(), true)
                                },
                                onDragCancel = {
                                    dragging = false
                                    onResize(heightDp.roundToInt(), widthPct.roundToInt(), true)
                                },
                            )
                        },
                ) { Icon(Icons.Filled.KeyboardArrowDown, "Arrastar para redimensionar", tint = Color.Black, modifier = Modifier.rotate(-45f)) }
            }
        }
        AnimatedVisibility(resizing, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    "${widthPct.roundToInt()}% × ${heightDp.roundToInt()}dp",
                    style = LabelStyle, fontSize = 12.sp,
                    modifier = Modifier.padding(end = 10.dp),
                )
                TextButton(onClick = onDoneResize, modifier = Modifier.glass(RoundedCornerShape(50))) {
                    Text("Concluir", color = Color.White)
                }
            }
        }
    }
}

/** Gruda em 25/33/50/66/75/100% quando perto, senão arredonda de 5 em 5. */
private fun snapPct(v: Float): Float {
    val magnets = listOf(25f, 33.3f, 50f, 66.6f, 75f, 100f)
    magnets.firstOrNull { abs(it - v) < 4f }?.let { return it }
    return ((v / 5f).roundToInt() * 5f).coerceIn(25f, 100f)
}
