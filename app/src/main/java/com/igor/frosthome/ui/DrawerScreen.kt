package com.igor.frosthome.ui

import android.graphics.Rect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState
import java.text.Normalizer

private fun String.norm(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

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
    onToggleSelect: (String) -> Unit,
    onCancelSelection: () -> Unit,
    onNewFolderFromSelection: () -> Unit,
    onMoveSelectionToFolder: () -> Unit,
    onOpen: (String, Rect) -> Unit,
    onItemMenu: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onMergeToFolder: (dragged: String, target: String) -> Unit,
) {
    val s = state.settings
    val searching = query.isNotBlank()

    val results = remember(query, state.apps) {
        if (query.isBlank()) emptyList()
        else {
            val q = query.norm()
            state.apps.values
                .filter { it.label.norm().contains(q) }
                .sortedWith(compareBy({ !it.label.norm().startsWith(q) }, { it.label.lowercase() }))
                .map { Ids.app(it.key) }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .glass(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp), strength = 0.9f)
            .glassTint(Color(0x38101828))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Alça: arrastar para baixo fecha
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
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
            Box(
                Modifier
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.55f))
            )
        }

        // Busca
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .glass(RoundedCornerShape(50), strength = 1.2f)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Filled.Search, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Buscar apps", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = onQuery,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(Glass.Accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { results.firstOrNull()?.let { onOpen(it, Rect()) } }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Close, "Limpar", tint = Color.White,
                        modifier = Modifier.size(20.dp).clip(RoundedCornerShape(50)).clickable { onQuery("") },
                    )
                }
            }
            IconButton(onClick = vm::sortDrawerAlphabetically) {
                Icon(Icons.Filled.List, "Ordenar A–Z", tint = Color.White)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, "Ajustes", tint = Color.White)
            }
        }

        // Barra de seleção múltipla
        AnimatedVisibility(
            selection != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            val n = selection?.size ?: 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(22.dp), strength = 1.2f)
                    .padding(horizontal = 8.dp),
            ) {
                IconButton(onClick = onCancelSelection) { Icon(Icons.Filled.Close, "Cancelar", tint = Color.White) }
                Text("$n selecionado${if (n == 1) "" else "s"}", color = Color.White, modifier = Modifier.weight(1f))
                TextButton(onClick = onNewFolderFromSelection, enabled = n > 0) {
                    Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pasta", color = Color.White)
                }
                TextButton(onClick = onMoveSelectionToFolder, enabled = n > 0 && state.folders.isNotEmpty()) {
                    Icon(Icons.Filled.Create, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mover", color = Color.White)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        val gridModifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .nestedScroll(drawer.nestedScroll)
            .padding(horizontal = 10.dp)
            .graphicsLayer { alpha = (drawer.progress * 1.4f).coerceIn(0f, 1f) }

        val drawerGrid = rememberLazyGridState()
        LaunchedEffect(drawerGrid) {
            snapshotFlow { drawerGrid.firstVisibleItemScrollOffset + drawerGrid.firstVisibleItemIndex * 100000 }
                .collect { Backdrop.bump() }
        }
        val indexOf = remember(state.drawer) { state.drawer.withIndex().associate { it.value to it.index } }
        val cols = s.drawerColumns
        // Entrada em cascata: cada linha chega um pouquinho depois da anterior
        val stagger: (Int) -> Modifier = { index ->
            Modifier.graphicsLayer {
                val row = ((index - drawerGrid.firstVisibleItemIndex) / cols).coerceIn(0, 8)
                val d = row * 0.055f
                val local = ((drawer.progress - d) / (1f - d)).coerceIn(0f, 1f)
                val e = 1f - (1f - local) * (1f - local) * (1f - local)
                translationY = (1f - e) * (36f + row * 18f)
                alpha = e
            }
        }

        val onTap: (String, Rect) -> Unit = { id, bounds ->
            if (selection != null && Ids.isApp(id)) onToggleSelect(id) else onOpen(id, bounds)
        }
        val onLong: (String) -> Unit = { id ->
            if (selection != null) { if (Ids.isApp(id)) onToggleSelect(id) } else onItemMenu(id)
        }

        if (!searching) {
            ReorderableGrid(
                items = state.drawer,
                columns = s.drawerColumns,
                gridState = drawerGrid,
                reorderEnabled = selection == null,
                modifier = gridModifier,
                verticalSpacing = 18.dp,
                onMove = vm::moveDrawer,
                onDragFinished = vm::commit,
                onTap = onTap,
                onLongPress = onLong,
                // Arraste um app e segure em cima de outro (ou de uma pasta) para juntar
                canMerge = { dragged, target -> Ids.isApp(dragged) && dragged != target },
                onMerge = onMergeToFolder,
                highlightColor = Glass.Accent,
            ) { id, _, _ ->
                Box(stagger(indexOf[id] ?: 0)) {
                    ItemTile(
                        id, env, s.iconSizeDp.dp, s.showLabels,
                        selected = selection?.contains(id) == true,
                        selectionMode = selection != null,
                    )
                }
            }
        } else {
            if (results.isEmpty()) {
                Text(
                    "Nenhum app encontrado",
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(24.dp).align(Alignment.CenterHorizontally),
                )
            }
            ReorderableGrid(
                items = results,
                columns = s.drawerColumns,
                gridState = rememberLazyGridState(),
                reorderEnabled = false,
                modifier = gridModifier,
                verticalSpacing = 18.dp,
                onMove = { _, _ -> },
                onDragFinished = {},
                onTap = onTap,
                onLongPress = onLong,
            ) { id, _, _ ->
                ItemTile(id, env, s.iconSizeDp.dp, s.showLabels)
            }
        }
    }
}
