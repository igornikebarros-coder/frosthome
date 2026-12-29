package com.igor.frosthome.ui

import androidx.compose.foundation.background
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.border
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.unit.Dp
import com.igor.frosthome.data.FolderOpenMode
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.FolderShape
import com.igor.frosthome.data.FolderStyle
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState

/** Perfis prontos de tamanho do cartão ao abrir uma pasta. */
data class FolderSizeSpec(
    val key: String,
    val label: String,
    val widthPct: Int,
    val heightPct: Int,
    val cardPad: Dp,
    val cornerRadius: Dp,
    val titleSp: Int,
    val iconBtnDp: Dp,
    val tileDp: Dp,
    val gridSpacing: Dp,
    val headerGap: Dp,
)

val FolderSizePresets = listOf(
    FolderSizeSpec("compacta", "Compacta", 78, 44, 12.dp, 26.dp, 17, 30.dp, 42.dp, 10.dp, 6.dp),
    FolderSizeSpec("media", "Média", 84, 52, 14.dp, 30.dp, 19, 32.dp, 46.dp, 13.dp, 8.dp),
    FolderSizeSpec("grande", "Grande", 92, 62, 18.dp, 34.dp, 21, 34.dp, 50.dp, 16.dp, 10.dp),
)

fun folderSizeSpec(key: String): FolderSizeSpec =
    FolderSizePresets.firstOrNull { it.key == key } ?: FolderSizePresets[0]

/** Conteúdo da pasta aberta: nome editável, apps reordenáveis, formato e estilo. */
@Composable
fun ColumnScope.FolderContent(
    folder: Folder,
    state: LauncherState,
    env: TileEnv,
    vm: LauncherViewModel,
    maxGridHeight: Dp,
    onOpen: (String, Rect) -> Unit,
    onItemMenu: (String, Rect) -> Unit,
    onDissolve: () -> Unit,
    /** Arrastar um app para fora da pasta (para a tela inicial ou o dock). */
    dragOut: GridDetach? = null,
) {
    val st = state.settings
    val sz = folderSizeSpec(st.folderSize)
    val tileDp = if (st.folderColumns >= 5) minOf(sz.tileDp, 42.dp) else sz.tileDp
    // Ordem alfabética (desta pasta ou de todas): a ordem manual fica guardada para quando desligar
    val alpha = folder.alpha || st.folderAlphaAll
    val shownApps = remember(folder.apps, alpha, state.apps) {
        if (alpha) folder.apps.sortedBy { state.apps[it]?.label?.lowercase() ?: it } else folder.apps
    }
    // Área da grade na janela: arrastar para fora dela (com folga) tira o app da pasta
    val gridRect = remember { arrayOf(androidx.compose.ui.geometry.Rect.Zero) }
    val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.toPx() }
    val detach = remember(dragOut, margin) {
        dragOut?.let { out ->
            object : GridDetach {
                override fun shouldDetach(id: String, window: Offset): Boolean {
                    val g = gridRect[0]
                    return g.width > 0f && !g.inflate(margin).contains(window)
                }
                override fun onDetach(id: String, window: Offset, size: IntSize, grab: Offset) = out.onDetach(id, window, size, grab)
                override fun onMove(window: Offset) = out.onMove(window)
                override fun onDrop(window: Offset) = out.onDrop(window)
            }
        }
    }
    var name by remember(folder.id) { mutableStateOf(folder.name) }
    var showLook by remember(folder.id) { mutableStateOf(false) }
    var adding by remember(folder.id) { mutableStateOf(false) }
    var picked by remember(folder.id) { mutableStateOf(setOf<String>()) }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        BasicTextField(
            value = name,
            onValueChange = { v -> name = v; vm.updateFolder(folder.id) { it.copy(name = v) } },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = sz.titleSp.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(Glass.Accent),
            modifier = Modifier.weight(1f).padding(vertical = 2.dp),
        )
        // A–Z: liga/desliga a ordem alfabética desta pasta
        Text(
            "A–Z",
            color = if (alpha) Color.Black else Color.White.copy(alpha = 0.75f),
            fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (alpha) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.12f))
                .clickable(enabled = !st.folderAlphaAll) { vm.updateFolder(folder.id) { it.copy(alpha = !it.alpha) } }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
        Spacer(Modifier.width(3.dp))
        Icon(
            Icons.Filled.Add, "Adicionar apps", tint = Color.White.copy(alpha = if (adding) 1f else 0.75f),
            modifier = Modifier.size(sz.iconBtnDp).clip(RoundedCornerShape(50)).clickable { adding = !adding; picked = emptySet() }.padding(6.dp),
        )
        Icon(
            Icons.Filled.Edit, "Aparência", tint = Color.White.copy(alpha = if (showLook) 1f else 0.6f),
            modifier = Modifier.size(sz.iconBtnDp).clip(RoundedCornerShape(50)).clickable { showLook = !showLook }.padding(6.dp),
        )
    }
    Spacer(Modifier.height(sz.headerGap))

    if (adding) {
        // Só aparecem apps que ainda não estão em nenhuma pasta: ao adicionar, eles somem desta
        // lista (e da gaveta) e passam a ficar só na pasta.
        val inFolders = state.folders.values.flatMap { it.apps }.toSet()
        val candidates = state.apps.values.filter { it.key !in inFolders && it.key !in state.hidden }
        Text(
            "Escolha os apps para colocar em \"${folder.name}\"",
            color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp,
        )
        if (candidates.isEmpty()) {
            Text("Todos os apps já estão em alguma pasta.", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
        } else {
            AppChecklist(candidates, picked, onToggle = { k -> picked = if (k in picked) picked - k else picked + k }, maxHeight = maxGridHeight.value.toInt())
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { adding = false; picked = emptySet() }) { Text("Cancelar", color = Color.White.copy(alpha = 0.8f)) }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = { vm.addToFolder(folder.id, picked.toList()); picked = emptySet(); adding = false },
                enabled = picked.isNotEmpty(),
                modifier = Modifier.glass(RoundedCornerShape(50), strength = 1.5f),
            ) { Text(if (picked.isEmpty()) "Adicionar" else "Adicionar (${picked.size})", color = Color.White, fontWeight = FontWeight.SemiBold) }
        }
    } else if (st.folderLayout != "grade") FolderFan(
        ids = shownApps.map(Ids::app),
        layout = st.folderLayout,
        distancePct = st.folderDistancePct,
        speedPct = st.folderSpeedPct,
        tile = tileDp,
        maxHeight = maxGridHeight,
        env = env,
        onTap = onOpen,
        onLongPress = onItemMenu,
        rotatable = st.folderLayout == "circulo",
    ) else {
        val appIndex = remember(folder.id, shownApps) { shownApps.withIndex().associate { it.value to it.index } }
        ReorderableGrid(
        items = shownApps.map(Ids::app),
        columns = st.folderColumns,
        gridState = rememberLazyGridState(),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxGridHeight)
            .onGloballyPositioned { gridRect[0] = it.boundsInWindow() },
        verticalSpacing = sz.gridSpacing,
        // Em ordem alfabética não dá para reordenar (só arrastar para fora da pasta)
        onMove = { f, t -> if (!alpha) vm.moveInFolder(folder.id, f, t) },
        onDragFinished = vm::commit,
        onTap = onOpen,
        onLongPress = onItemMenu,
        detach = detach,
    ) { id, _, _ ->
        // Ao abrir, os apps entram em leque: um depois do outro, com mola
        val order = appIndex[Ids.raw(id)] ?: 0
        val pop = remember(folder.id, id, st.folderStagger) {
            androidx.compose.animation.core.Animatable(if (st.folderStagger) 0f else 1f)
        }
        LaunchedEffect(folder.id, id, st.folderStagger) {
            if (st.folderStagger && pop.value < 1f) {
                kotlinx.coroutines.delay(20L + order.coerceAtMost(15) * 18L)
                pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.65f, stiffness = 480f))
            }
        }
        Box(Modifier.graphicsLayer {
            val p = pop.value
            this.alpha = p.coerceIn(0f, 1f)
            val sc = 0.55f + 0.45f * p
            this.scaleX = sc; this.scaleY = sc
            this.translationY = (1f - p) * 24f
        }) {
            ItemTile(id, env, tileDp, showLabel = true, compact = st.folderSize == "compacta")
        }
    }
    }

    if (showLook && !adding) {
        Spacer(Modifier.height(14.dp))
        Caption("Formato")
        ShapePicker(folder.shape, folder, state.apps) { sh -> vm.updateFolder(folder.id) { it.copy(shape = sh) } }
        Spacer(Modifier.height(10.dp))
        Caption("Ícone da pasta")
        StylePicker(folder.style) { sty -> vm.updateFolder(folder.id) { it.copy(style = sty) } }
        Spacer(Modifier.height(10.dp))
        Caption("Abrir pastas como")
        ChipRow {
            FolderOpenMode.entries.forEach { m ->
                Chip(m.label, st.folderOpenMode == m) { vm.updateSettings { it.copy(folderOpenMode = m) } }
            }
        }
        Spacer(Modifier.height(8.dp))
        FolderOpenPreview(st.folderOpenMode) { i, m ->
            folder.apps.getOrNull(i)?.let { state.apps[it] }?.let { androidx.compose.foundation.Image(it.icon, null, m) }
        }
        Spacer(Modifier.height(10.dp))
        Caption("Colunas")
        ChipRow {
            listOf(1, 2, 3, 4, 5).forEach { n ->
                Chip(if (n == 1) "Lista" else "$n", st.folderColumns == n) { vm.updateSettings { it.copy(folderColumns = n) } }
            }
        }
        Spacer(Modifier.height(10.dp))
        Caption("Tamanho da pasta")
        ChipRow {
            FolderSizePresets.forEach { preset ->
                Chip(preset.label, st.folderSize == preset.key) {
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
        Spacer(Modifier.height(6.dp))
        Caption("Largura: ${st.folderWidthPct}%")
        Slider(
            value = st.folderWidthPct.toFloat(), valueRange = 60f..100f,
            onValueChange = { v -> vm.updateSettings { it.copy(folderWidthPct = v.roundToInt()) } },
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Glass.Accent),
        )
        Caption("Altura máxima: ${st.folderHeightPct}% da tela")
        Slider(
            value = st.folderHeightPct.toFloat(), valueRange = 30f..85f,
            onValueChange = { v -> vm.updateSettings { it.copy(folderHeightPct = v.roundToInt()) } },
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Glass.Accent),
        )
    }

    Spacer(Modifier.height(4.dp))
    Text(
        "Desfazer pasta",
        color = Color(0xFFFF9C9C).copy(alpha = 0.85f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onDissolve)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

/** Diálogo para criar pasta escolhendo nome, formato e estilo, com prévia ao vivo. */
@Composable
fun ColumnScope.NewFolderContent(
    appKeys: List<String>,
    state: LauncherState,
    onCreate: (String, FolderShape, FolderStyle) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember(appKeys) { mutableStateOf("") }
    var shape by remember(appKeys) { mutableStateOf(state.settings.defaultFolderShape) }
    var style by remember(appKeys) { mutableStateOf(state.settings.defaultFolderStyle) }
    val preview = Folder("preview", name.ifBlank { "Pasta" }, shape, style, appKeys)

    Text("Nova pasta", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    Text(
        "${appKeys.size} app${if (appKeys.size == 1) "" else "s"} — eles saem da lista da gaveta e passam a ficar só na pasta",
        color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp,
    )
    Spacer(Modifier.height(16.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        FolderIcon(preview, state.apps, 76.dp)
    }
    Spacer(Modifier.height(14.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(16.dp), strength = 1.2f)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (name.isEmpty()) Text("Nome da pasta", color = Color.White.copy(alpha = 0.55f), fontSize = 16.sp)
        BasicTextField(
            value = name, onValueChange = { name = it }, singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
            cursorBrush = SolidColor(Glass.Accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(Modifier.height(14.dp))
    Caption("Formato")
    ShapePicker(shape, preview, state.apps) { shape = it }
    Spacer(Modifier.height(10.dp))
    Caption("Ícone da pasta")
    StylePicker(style) { style = it }
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onCancel) { Text("Cancelar", color = Color.White.copy(alpha = 0.8f)) }
        Spacer(Modifier.width(8.dp))
        TextButton(
            onClick = { onCreate(name, shape, style) },
            modifier = Modifier.glass(RoundedCornerShape(50), strength = 1.5f),
        ) { Text("Criar", color = Color.White, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
fun ShapePicker(selected: FolderShape, sample: Folder, apps: Map<String, AppInfo>, onPick: (FolderShape) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
    ) {
        FolderShape.entries.forEach { sh ->
            val isSel = sh == selected
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .then(if (isSel) Modifier.border(1.5.dp, Glass.Accent, RoundedCornerShape(16.dp)) else Modifier)
                    .clickable { onPick(sh) }
                    .padding(6.dp),
            ) {
                FolderIcon(sample.copy(shape = sh), apps, 44.dp)
                Text(sh.label, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun StylePicker(selected: FolderStyle, onPick: (FolderStyle) -> Unit) {
    ChipRow {
        FolderStyle.entries.forEach { st ->
            Chip(st.label, st == selected) { onPick(st) }
        }
    }
}

@Composable
fun ChipRow(content: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    ) { content() }
}

@Composable
fun PickFolderContent(state: LauncherState, onPick: (String) -> Unit) {
    SheetTitle("Mover para a pasta")
    // Lista com rolagem: mostra todas as pastas
    androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 460.dp)) {
        items(state.folders.values.sortedBy { it.name.lowercase() }, key = { it.id }) { f ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { onPick(f.id) }.padding(horizontal = 22.dp, vertical = 8.dp),
            ) {
                FolderIcon(f, state.apps, 40.dp)
                Spacer(Modifier.width(14.dp))
                Text(f.name, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text("${f.apps.size}", color = Color.White.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        color = Color.White,
        fontSize = 13.sp,
        modifier = Modifier
            .then(
                if (selected) Modifier.glass(RoundedCornerShape(50), strength = 2f).border(1.5.dp, Glass.Accent, RoundedCornerShape(50))
                else Modifier.glass(RoundedCornerShape(50), strength = 0.7f)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
fun Caption(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
}

/** Animações de abertura de pasta (zoom, girar e cair de cima). p vai de 0 (fechada) a 1 (aberta). */
fun androidx.compose.ui.graphics.GraphicsLayerScope.applyFolderOpen(mode: FolderOpenMode, p: Float) {
    val q = p.coerceIn(0f, 1f)
    when (mode) {
        FolderOpenMode.Zoom -> {
            val sc = 0.55f + 0.45f * q
            scaleX = sc; scaleY = sc
            alpha = q
        }
        FolderOpenMode.Flip -> {
            rotationX = (1f - q) * 80f
            cameraDistance = 14f * density
            alpha = (q * 1.4f).coerceIn(0f, 1f)
        }
        FolderOpenMode.Drop -> {
            translationY = -(1f - q) * 260f * density
            alpha = (q * 1.5f).coerceIn(0f, 1f)
        }
        else -> Unit
    }
}

/** Prévia da animação escolhida: toque para ver de novo. Mostra uma pasta de exemplo com 4 ícones. */
@Composable
fun FolderOpenPreview(
    mode: FolderOpenMode,
    icon: @Composable (Int, Modifier) -> Unit = { _, m ->
        Box(m.clip(androidx.compose.foundation.shape.CircleShape).background(Color.White.copy(alpha = 0.35f)))
    },
) {
    val replayKey = remember { androidx.compose.runtime.mutableStateOf(0) }
    val p = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(mode, replayKey.value) {
        p.snapTo(0f)
        p.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 480f))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable { replayKey.value++ },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .graphicsLayer { applyFolderOpen(mode, p.value) }
                .clip(RoundedCornerShape(26.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            repeat(2) { row ->
                if (row > 0) Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(2) { c ->
                        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            icon(row * 2 + c, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

/** Mostra a pasta aberta no modo escolhido nos ajustes. */
@Composable
fun BoxScope.FolderHost(
    visible: Boolean,
    mode: FolderOpenMode,
    origin: Offset?,      // centro do ícone tocado, em coordenadas da janela
    rootSize: IntSize,
    widthPct: Int,
    folderSize: String = "compacta",
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) = CompositionLocalProvider(LocalOverlay provides true) {
    val sz = folderSizeSpec(folderSize)
    when (mode) {
        FolderOpenMode.Sheet -> GlassSheet(visible, onDismiss) {
            Column(Modifier.padding(horizontal = 16.dp), content = content)
        }

        FolderOpenMode.FullScreen -> {
            BackHandler(visible) { onDismiss() }
            Scrim(visible, onDismiss, alpha = 0.3f)
            AnimatedVisibility(
                visible,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn() + scaleIn(spring(dampingRatio = 0.8f, stiffness = 420f), initialScale = 0.9f),
                exit = fadeOut() + scaleOut(spring(stiffness = 700f), targetScale = 0.94f),
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(12.dp)
                        .glass(RoundedCornerShape(36.dp), strength = 1.4f)
                        .glassTint(Color(0x44101828))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(20.dp),
                    content = content,
                )
            }
        }

        FolderOpenMode.FromIcon, FolderOpenMode.Popup, FolderOpenMode.Zoom, FolderOpenMode.Flip, FolderOpenMode.Drop -> {
            val anim = remember { Animatable(0f) }
            LaunchedEffect(visible) {
                anim.animateTo(
                    if (visible) 1f else 0f,
                    if (visible) spring(dampingRatio = 0.82f, stiffness = 650f) else spring(dampingRatio = 1f, stiffness = 1100f),
                )
            }
            BackHandler(visible) { onDismiss() }
            Scrim(visible, onDismiss, alpha = 0.25f)
            val shown by remember { derivedStateOf { anim.value > 0.001f } }
            if (shown || visible) {
                val start = if (mode == FolderOpenMode.FromIcon && origin != null) origin else null
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .padding(12.dp)
                        .fillMaxWidth(widthPct / 100f)
                        .widthIn(max = 560.dp)
                        .graphicsLayer {
                            val p = anim.value
                            if (mode == FolderOpenMode.Zoom || mode == FolderOpenMode.Flip || mode == FolderOpenMode.Drop) {
                                applyFolderOpen(mode, p)
                                return@graphicsLayer
                            }
                            val s0 = if (start != null) 0.12f else 0.7f
                            val sc = s0 + (1f - s0) * p
                            // Efeito "gota": estica na horizontal e achata um pouco enquanto cresce, depois assenta
                            val wob = kotlin.math.sin(p.coerceIn(0f, 1f) * Math.PI).toFloat() * 0.07f
                            scaleX = sc * (1f + wob); scaleY = sc * (1f - wob)
                            alpha = (p * 1.6f).coerceIn(0f, 1f)
                            if (start != null) {
                                translationX = (start.x - rootSize.width / 2f) * (1f - p)
                                translationY = (start.y - rootSize.height / 2f) * (1f - p)
                            }
                        }
                        .glass(RoundedCornerShape(sz.cornerRadius), strength = 1.4f)
                        .glassTint(Color(0x44101828))
                        .touchGlow()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(sz.cardPad),
                    content = content,
                )
            }
        }
    }
}
