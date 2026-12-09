package com.igor.frosthome.ui

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.DoubleTapAction
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.SwipeDownAction
import com.igor.frosthome.system.SystemActions
import kotlin.math.roundToInt

@Composable
fun SettingsContent(state: LauncherState, vm: LauncherViewModel) {
    val context = LocalContext.current
    val s = state.settings
    SheetTitle("Ajustes")
    Column(
        Modifier
            .heightIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        Caption("Colunas na gaveta")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(4, 5, 6).forEach { n -> Chip("$n", s.drawerColumns == n) { vm.updateSettings { it.copy(drawerColumns = n) } } }
        }
        Spacer(Modifier.size(12.dp))
        Caption("Colunas na tela inicial")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(4, 5).forEach { n -> Chip("$n", s.homeColumns == n) { vm.updateSettings { it.copy(homeColumns = n) } } }
        }
        Spacer(Modifier.size(12.dp))
        Caption("Tamanho dos ícones: ${s.iconSizeDp}dp")
        Slider(
            value = s.iconSizeDp.toFloat(),
            onValueChange = { v -> vm.updateSettings { it.copy(iconSizeDp = v.roundToInt()) } },
            valueRange = 42f..68f,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Glass.Accent),
        )
        Toggle("Mostrar nomes dos apps", s.showLabels) { b -> vm.updateSettings { it.copy(showLabels = b) } }
        Toggle("Desfoque do papel de parede (Android 12+)", s.blur) { b -> vm.updateSettings { it.copy(blur = b) } }
        Toggle("Relógio 24 horas", s.clock24h) { b -> vm.updateSettings { it.copy(clock24h = b) } }

        Spacer(Modifier.size(12.dp))
        Caption("Formato padrão das novas pastas")
        val sample = remember(state.apps) {
            Folder("s", "", s.defaultFolderShape, s.defaultFolderStyle, state.apps.keys.take(4))
        }
        ShapePicker(s.defaultFolderShape, sample.copy(style = s.defaultFolderStyle), state.apps) { sh ->
            vm.updateSettings { it.copy(defaultFolderShape = sh) }
        }
        Spacer(Modifier.size(8.dp))
        StylePicker(s.defaultFolderStyle) { st -> vm.updateSettings { it.copy(defaultFolderStyle = st) } }

        Spacer(Modifier.size(16.dp))
        Caption("Toque duplo na tela inicial")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DoubleTapAction.entries.forEach { a -> Chip(a.label, s.doubleTap == a) { vm.updateSettings { it.copy(doubleTap = a) } } }
        }
        Spacer(Modifier.size(12.dp))
        Caption("Deslizar para baixo na tela inicial")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SwipeDownAction.entries.forEach { a -> Chip(a.label, s.swipeDown == a) { vm.updateSettings { it.copy(swipeDown = a) } } }
        }
        Spacer(Modifier.size(14.dp))
    }
    ActionRow(Icons.Filled.Home, "Definir como launcher padrão") { SystemActions.openHomeSettings(context) }
    ActionRow(Icons.Filled.Lock, "Ativar gestos (bloquear com toque duplo)") { SystemActions.openAccessibilitySettings(context) }
    ActionRow(Icons.Filled.Face, "Papel de parede") { SystemActions.pickWallpaper(context) }
    ActionRow(Icons.Filled.List, "Ordenar gaveta de A a Z") { vm.sortDrawerAlphabetically() }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(vertical = 6.dp),
    ) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = value, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Glass.Accent, checkedThumbColor = Color.White),
        )
    }
}

@Composable
fun WidgetPickerContent(providers: List<AppWidgetProviderInfo>, onPick: (AppWidgetProviderInfo) -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    val density = context.resources.displayMetrics.densityDpi
    val sorted = remember(providers) {
        providers.sortedBy { runCatching { it.loadLabel(pm) }.getOrNull()?.lowercase() ?: "" }
    }
    SheetTitle("Adicionar widget")
    if (sorted.isEmpty()) {
        Text("Nenhum widget disponível", color = Color.White, modifier = Modifier.padding(22.dp))
    }
    LazyColumn(Modifier.heightIn(max = 480.dp)) {
        items(sorted, key = { it.provider.flattenToString() + it.profile.hashCode() }) { info ->
            val icon = remember(info) {
                runCatching { info.loadIcon(context, density).toBitmap(96, 96).asImageBitmap() }.getOrNull()
            }
            val label = remember(info) { runCatching { info.loadLabel(pm) }.getOrNull() ?: info.provider.className }
            val app = remember(info) {
                runCatching { pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString() }
                    .getOrNull() ?: info.provider.packageName
            }
            val dm = context.resources.displayMetrics
            val cols = ((info.minWidth / dm.density + 30) / 70).toInt().coerceAtLeast(1)
            val rows = ((info.minHeight / dm.density + 30) / 70).toInt().coerceAtLeast(1)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { onPick(info) }.padding(horizontal = 22.dp, vertical = 10.dp),
            ) {
                if (icon != null) Image(icon, null, Modifier.size(40.dp)) else Spacer(Modifier.size(40.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(label, color = Color.White, fontSize = 15.sp)
                    Text("$app · ${cols}×$rows", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
        }
    }
}

