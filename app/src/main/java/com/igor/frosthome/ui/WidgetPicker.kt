package com.igor.frosthome.ui

import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.max

private data class WidgetGroup(val appLabel: String, val appIcon: ImageBitmap?, val items: List<AppWidgetProviderInfo>)

/** Lista todos os widgets de todos os apps, agrupados por app, com prévia. */
@Composable
fun WidgetPickerContent(providers: List<AppWidgetProviderInfo>, onPick: (AppWidgetProviderInfo) -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    var query by remember { mutableStateOf("") }
    val groups = remember(providers) {
        providers.groupBy { it.provider.packageName }.map { (pkg, list) ->
            val ai = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            WidgetGroup(
                appLabel = ai?.let { pm.getApplicationLabel(it).toString() } ?: pkg,
                appIcon = ai?.let { runCatching { pm.getApplicationIcon(it).toBitmap(96, 96).asImageBitmap() }.getOrNull() },
                items = list,
            )
        }.sortedBy { it.appLabel.lowercase() }
    }
    val shown = remember(groups, query) {
        if (query.isBlank()) groups else groups.filter { it.appLabel.contains(query, ignoreCase = true) }
    }

    SheetTitle("Adicionar widget")
    Box(
        Modifier
            .padding(horizontal = 18.dp, vertical = 4.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(50), strength = 1.2f)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (query.isEmpty()) Text("Buscar app", color = Color.White.copy(alpha = 0.6f))
        BasicTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Glass.Accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (shown.isEmpty()) {
        Text("Nenhum widget encontrado", color = Color.White, modifier = Modifier.padding(22.dp))
    }
    LazyColumn(Modifier.heightIn(max = 520.dp)) {
        items(shown, key = { it.appLabel + it.items.size }) { g ->
            Column(Modifier.padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 22.dp)) {
                    g.appIcon?.let { Image(it, null, Modifier.size(26.dp)) }
                    Spacer(Modifier.width(10.dp))
                    Text(g.appLabel, color = Color.White, fontSize = 15.sp)
                    Text("  ${g.items.size}", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    g.items.forEach { info -> WidgetCard(info) { onPick(info) } }
                }
            }
        }
    }
}

@Composable
private fun WidgetCard(info: AppWidgetProviderInfo, onClick: () -> Unit) {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val preview = remember(info) {
        runCatching {
            val d = info.loadPreviewImage(context, dm.densityDpi) ?: info.loadIcon(context, dm.densityDpi)
            val w = d.intrinsicWidth.takeIf { it > 0 } ?: 200
            val h = d.intrinsicHeight.takeIf { it > 0 } ?: 200
            val scale = 360f / max(w, h)
            d.toBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1)).asImageBitmap()
        }.getOrNull()
    }
    val label = remember(info) { runCatching { info.loadLabel(context.packageManager) }.getOrNull() ?: "Widget" }
    val (cols, rows) = remember(info) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
            info.targetCellWidth to info.targetCellHeight
        } else {
            (((info.minWidth / dm.density) + 30) / 70).toInt().coerceAtLeast(1) to
                (((info.minHeight / dm.density) + 30) / 70).toInt().coerceAtLeast(1)
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .glass(RoundedCornerShape(20.dp), strength = 0.9f)
            .padding(10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 70.dp, max = 110.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.15f)),
        ) {
            if (preview != null) {
                Image(preview, null, contentScale = ContentScale.Fit, modifier = Modifier.widthIn(max = 130.dp).heightIn(max = 106.dp))
            }
        }
        Text(
            label, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text("${cols}×$rows", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}
