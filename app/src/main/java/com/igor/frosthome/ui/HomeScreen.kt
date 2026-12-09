package com.igor.frosthome.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.system.SystemActions
import com.igor.frosthome.widgets.WidgetController
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: LauncherState,
    vm: LauncherViewModel,
    widgets: WidgetController,
    editingWidgets: Boolean,
    onDoneEditingWidgets: () -> Unit,
    onOpen: (String) -> Unit,
    onItemMenu: (id: String, inDock: Boolean) -> Unit,
) {
    val s = state.settings
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Clock(s.clock24h)

        state.widgets.forEach { id ->
            WidgetSlot(id, widgets, editingWidgets) {
                widgets.delete(id)
                vm.removeWidget(id)
            }
        }
        AnimatedVisibility(editingWidgets, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onDoneEditingWidgets, modifier = Modifier.glass(RoundedCornerShape(50))) {
                    Text("Concluir", color = Color.White)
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
            ItemTile(id, state, s.iconSizeDp.dp, s.showLabels)
        }

        Spacer(Modifier.height(12.dp))

        // Dock
        Box(
            Modifier
                .padding(horizontal = 14.dp)
                .padding(bottom = 10.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(30.dp))
                .padding(vertical = 12.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (state.dock.isEmpty()) {
                Text(
                    "Pressione um app na gaveta → \"Adicionar ao dock\"",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
                    modifier = Modifier.padding(8.dp),
                )
            } else {
                ReorderableGrid(
                    items = state.dock,
                    columns = state.dock.size.coerceAtLeast(1),
                    gridState = rememberLazyGridState(),
                    scrollEnabled = false,
                    modifier = Modifier.fillMaxWidth().height(s.iconSizeDp.dp + 6.dp),
                    onMove = vm::moveDock,
                    onDragFinished = vm::commit,
                    onTap = onOpen,
                    onLongPress = { onItemMenu(it, true) },
                ) { id, _, _ ->
                    ItemTile(id, state, s.iconSizeDp.dp, showLabel = false)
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
    val locale = Locale("pt", "BR")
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
private fun WidgetSlot(id: Int, widgets: WidgetController, editing: Boolean, onRemove: () -> Unit) {
    val info = remember(id) { widgets.info(id) } ?: return
    val density = LocalDensity.current
    val heightDp = with(density) { info.minHeight.toDp() }.coerceIn(70.dp, 300.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        AndroidView(
            factory = { ctx -> widgets.createView(ctx, id) ?: android.view.View(ctx) },
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp)
                .clip(RoundedCornerShape(24.dp)),
        )
        AnimatedVisibility(
            editing,
            modifier = Modifier.align(Alignment.TopEnd),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xDDE53935))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Close, "Remover widget", tint = Color.White) }
        }
    }
}
