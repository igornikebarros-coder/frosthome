package com.igor.frosthome.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.FolderStyle
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState

/** Desenha um item (app ou pasta) a partir do ID. */
@Composable
fun ItemTile(
    id: String,
    state: LauncherState,
    iconSize: Dp,
    showLabel: Boolean,
    selected: Boolean = false,
    selectionMode: Boolean = false,
) {
    if (Ids.isFolder(id)) {
        val folder = state.folders[Ids.raw(id)] ?: return
        FolderTile(folder, state.apps, iconSize, showLabel)
    } else {
        val app = state.apps[Ids.raw(id)] ?: return
        AppTile(app, iconSize, showLabel, selected, selectionMode)
    }
}

@Composable
fun AppTile(
    app: AppInfo,
    iconSize: Dp,
    showLabel: Boolean,
    selected: Boolean = false,
    selectionMode: Boolean = false,
) {
    val dim by animateFloatAsState(if (selectionMode && !selected) 0.55f else 1f, label = "dim")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = dim },
    ) {
        Box {
            Image(app.icon, contentDescription = app.label, modifier = Modifier.size(iconSize))
            if (selectionMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (selected) Glass.Accent else Color.Black.copy(alpha = 0.35f))
                        .border(1.5.dp, Color.White, CircleShape),
                ) {
                    if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        if (showLabel) Label(app.label)
    }
}

@Composable
fun FolderTile(folder: Folder, apps: Map<String, AppInfo>, iconSize: Dp, showLabel: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        FolderIcon(folder, apps, iconSize)
        if (showLabel) Label(folder.name)
    }
}

@Composable
fun FolderIcon(folder: Folder, apps: Map<String, AppInfo>, size: Dp) {
    val shape = folder.shape.toShape()
    val icons = folder.apps.mapNotNull { apps[it] }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size).glass(shape, strength = 1.3f),
    ) {
        when (folder.style) {
            FolderStyle.Grid2 -> MiniGrid(icons.take(4), 2, size)
            FolderStyle.Grid3 -> MiniGrid(icons.take(9), 3, size)
            FolderStyle.Stack -> MiniStack(icons.take(3), size)
        }
    }
}

@Composable
private fun MiniGrid(icons: List<AppInfo>, n: Int, size: Dp) {
    val gap = size * 0.05f
    val cell = (size * 0.68f - gap * (n - 1)) / n
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        for (r in 0 until n) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (c in 0 until n) {
                    val app = icons.getOrNull(r * n + c)
                    if (app != null) Image(app.icon, null, Modifier.size(cell))
                    else Spacer(Modifier.size(cell))
                }
            }
        }
    }
}

@Composable
private fun MiniStack(icons: List<AppInfo>, size: Dp) {
    val cell = size * 0.5f
    Box(contentAlignment = Alignment.Center) {
        icons.reversed().forEachIndexed { i, app ->
            val pos = icons.size - 1 - i // 0 = frente
            val angle = when (pos) { 0 -> 0f; 1 -> -14f; else -> 14f }
            val dx = when (pos) { 0 -> 0.dp; 1 -> -(size * 0.12f); else -> size * 0.12f }
            Image(
                app.icon, null,
                Modifier
                    .offset(x = dx, y = if (pos == 0) 0.dp else size * 0.03f)
                    .rotate(angle)
                    .size(cell),
            )
        }
    }
}

@Composable
fun Label(text: String) {
    Text(
        text,
        style = LabelStyle,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp).fillMaxWidth(),
    )
}
