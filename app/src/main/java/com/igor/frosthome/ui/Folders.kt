package com.igor.frosthome.ui

import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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

/** Conteúdo da pasta aberta: nome editável, apps reordenáveis, formato e estilo. */
@Composable
fun ColumnScope.FolderContent(
    folder: Folder,
    state: LauncherState,
    vm: LauncherViewModel,
    onOpen: (String) -> Unit,
    onItemMenu: (String) -> Unit,
    onDissolve: () -> Unit,
) {
    var name by remember(folder.id) { mutableStateOf(folder.name) }
    var showLook by remember(folder.id) { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        BasicTextField(
            value = name,
            onValueChange = { v -> name = v; vm.updateFolder(folder.id) { it.copy(name = v) } },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(Glass.Accent),
            modifier = Modifier.weight(1f).padding(vertical = 4.dp),
        )
        Icon(
            Icons.Filled.Edit, "Aparência", tint = Color.White.copy(alpha = if (showLook) 1f else 0.6f),
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(50)).clickable { showLook = !showLook }.padding(8.dp),
        )
    }
    Spacer(Modifier.height(10.dp))

    ReorderableGrid(
        items = folder.apps.map(Ids::app),
        columns = 4,
        gridState = rememberLazyGridState(),
        modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp),
        verticalSpacing = 16.dp,
        onMove = { f, t -> vm.moveInFolder(folder.id, f, t) },
        onDragFinished = vm::commit,
        onTap = onOpen,
        onLongPress = onItemMenu,
    ) { id, _, _ ->
        ItemTile(id, state, 52.dp, showLabel = true)
    }

    if (showLook) {
        Spacer(Modifier.height(14.dp))
        Caption("Formato")
        ShapePicker(folder.shape, folder, state.apps) { sh -> vm.updateFolder(folder.id) { it.copy(shape = sh) } }
        Spacer(Modifier.height(10.dp))
        Caption("Ícone da pasta")
        StylePicker(folder.style) { st -> vm.updateFolder(folder.id) { it.copy(style = st) } }
    }

    Spacer(Modifier.height(8.dp))
    TextButton(onClick = onDissolve, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text("Desfazer pasta", color = Color(0xFFFF9C9C))
    }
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
                    .clip(RoundedCornerShape(14.dp))
                    .then(if (isSel) Modifier.border(1.5.dp, Glass.Accent, RoundedCornerShape(14.dp)) else Modifier)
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FolderStyle.entries.forEach { st ->
            Chip(st.label, st == selected) { onPick(st) }
        }
    }
}

@Composable
fun PickFolderContent(state: LauncherState, onPick: (String) -> Unit) {
    SheetTitle("Mover para a pasta")
    Column(Modifier.heightIn(max = 420.dp)) {
        state.folders.values.sortedBy { it.name.lowercase() }.forEach { f ->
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
