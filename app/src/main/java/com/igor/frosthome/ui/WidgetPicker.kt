package com.igor.frosthome.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import com.igor.frosthome.widgets.WidgetController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

private class WidgetItem(
    val info: AppWidgetProviderInfo,
    val key: String,
    val label: String,
    val cols: Int,
    val rows: Int,
)

private class WidgetGroup(
    val packageName: String,
    val appLabel: String,
    val appIcon: ImageBitmap?,
    val items: List<WidgetItem>,
)

/** Prévias já carregadas ficam em cache: reabrir a lista é instantâneo. */
private object PreviewCache {
    val cache = LruCache<String, ImageBitmap>(120)
}

private fun buildGroups(context: Context, widgets: WidgetController): List<WidgetGroup> {
    val pm = context.packageManager
    val dm = context.resources.displayMetrics
    return widgets.providers().groupBy { it.provider.packageName }.map { (pkg, list) ->
        val ai = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
        val items = list.map { info ->
            val (c, r) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
                info.targetCellWidth to info.targetCellHeight
            } else {
                (((info.minWidth / dm.density) + 30) / 70).toInt().coerceAtLeast(1) to
                    (((info.minHeight / dm.density) + 30) / 70).toInt().coerceAtLeast(1)
            }
            WidgetItem(
                info = info,
                key = info.provider.flattenToString() + "#" + info.profile.hashCode(),
                label = runCatching { info.loadLabel(pm) }.getOrNull() ?: info.provider.shortClassName,
                cols = c, rows = r,
            )
        }.sortedBy { it.label.lowercase() }
        WidgetGroup(
            packageName = pkg,
            appLabel = ai?.let { pm.getApplicationLabel(it).toString() } ?: pkg,
            appIcon = ai?.let { runCatching { pm.getApplicationIcon(it).toBitmap(72, 72).asImageBitmap() }.getOrNull() },
            items = items,
        )
    }.sortedBy { it.appLabel.lowercase() }
}

private fun loadPreview(context: Context, item: WidgetItem): ImageBitmap? {
    PreviewCache.cache.get(item.key)?.let { return it }
    val dpi = context.resources.displayMetrics.densityDpi
    return runCatching {
        val d = item.info.loadPreviewImage(context, dpi) ?: item.info.loadIcon(context, dpi)
        val w = d.intrinsicWidth.takeIf { it > 0 } ?: 160
        val h = d.intrinsicHeight.takeIf { it > 0 } ?: 160
        val scale = 260f / max(w, h)
        d.toBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
            .also { it.prepareToDraw() }
            .asImageBitmap()
    }.getOrNull()?.also { PreviewCache.cache.put(item.key, it) }
}

/** Todos os widgets de todos os apps, carregados em segundo plano (sem travar). */
@Composable
fun WidgetPickerContent(widgets: WidgetController, showTitle: Boolean = true, onPick: (AppWidgetProviderInfo) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val groups by produceState<List<WidgetGroup>?>(null) {
        value = withContext(Dispatchers.IO) { buildGroups(context, widgets) }
    }
    val shown = remember(groups, query) {
        val g = groups ?: emptyList()
        if (query.isBlank()) g
        else g.mapNotNull { grp ->
            if (grp.appLabel.contains(query, true)) grp
            else grp.items.filter { it.label.contains(query, true) }
                .takeIf { it.isNotEmpty() }
                ?.let { WidgetGroup(grp.packageName, grp.appLabel, grp.appIcon, it) }
        }
    }

    if (showTitle) SheetTitle("Adicionar widget")
    groups?.let { g ->
        Text(
            "${g.sumOf { it.items.size }} widgets de ${g.size} apps",
            color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 22.dp),
        )
    }
    Box(
        Modifier
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(50), strength = 1.2f)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (query.isEmpty()) Text("Buscar app ou widget", color = Color.White.copy(alpha = 0.6f))
        BasicTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Glass.Accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Crossfade(groups == null, animationSpec = tween(200), label = "widgets") { loading ->
        if (loading) {
            Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else if (shown.isEmpty()) {
            Text("Nenhum widget encontrado", color = Color.White, modifier = Modifier.padding(22.dp))
        } else {
            LazyColumn(Modifier.heightIn(max = 540.dp)) {
                items(shown, key = { it.packageName }) { g ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 22.dp)) {
                            g.appIcon?.let { Image(it, null, Modifier.size(24.dp)) }
                            Spacer(Modifier.width(10.dp))
                            Text(g.appLabel, color = Color.White, fontSize = 15.sp)
                            Text("  ${g.items.size}", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        ) {
                            items(g.items, key = { it.key }) { item -> WidgetCard(item) { onPick(item.info) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetCard(item: WidgetItem, onClick: () -> Unit) {
    val context = LocalContext.current
    val preview by produceState<ImageBitmap?>(PreviewCache.cache.get(item.key), item.key) {
        if (value == null) value = withContext(Dispatchers.IO) { loadPreview(context, item) }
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
                .height(96.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.15f)),
        ) {
            androidx.compose.animation.AnimatedVisibility(preview != null, enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f)) {
                preview?.let { Image(it, null, contentScale = ContentScale.Fit, modifier = Modifier.padding(4.dp)) }
            }
        }
        Text(
            item.label, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text("${item.cols}×${item.rows}", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}
