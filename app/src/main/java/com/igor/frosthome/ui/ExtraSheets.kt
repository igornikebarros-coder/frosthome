package com.igor.frosthome.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.data.Actions
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.system.AppShortcut
import com.igor.frosthome.system.Shortcuts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lista de apps (em vidro) com busca, para escolher um. */
@Composable
fun AppChooserContent(title: String, apps: List<AppInfo>, onPick: (AppInfo) -> Unit) {
    var q by remember { mutableStateOf("") }
    SheetTitle(title)
    GlassField(q, { q = it }, "Buscar app", Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
    val list = remember(q, apps) {
        apps.filter { q.isBlank() || it.label.contains(q.trim(), ignoreCase = true) }.sortedBy { it.label.lowercase() }
    }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
        items(list, key = { it.key }) { app ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { onPick(app) }.padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Image(app.icon, null, Modifier.size(36.dp))
                Spacer(Modifier.width(14.dp))
                Text(app.label, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Escolhe o que acontece ao deslizar para cima no ícone de um app:
 * padrão (menu), um atalho do próprio app, uma ação da launcher ou abrir outro app.
 */
@Composable
fun IconGestureContent(app: AppInfo, state: LauncherState, onPick: (String?) -> Unit, onPickApp: () -> Unit) {
    val context = LocalContext.current
    val current = state.settings.iconGestures[app.key]
    val shortcuts by produceState<List<AppShortcut>>(emptyList(), app.key) {
        value = withContext(Dispatchers.IO) { Shortcuts.forApp(context, app) }
    }
    SheetTitle("Deslizar para cima em ${app.label}")
    Column(Modifier.heightIn(max = 520.dp)) {
        LazyColumn {
            item { ChoiceLine("Padrão (abre o menu do app)", current == null) { onPick(null) } }
            if (shortcuts.isNotEmpty()) {
                item { SectionHeader("Atalhos do app") }
                items(shortcuts, key = { "sc" + it.info.id }) { sc ->
                    val code = "sc:${sc.info.`package`}|${sc.info.id}"
                    ChoiceLine(sc.label, current == code) { onPick(code) }
                }
            }
            item { SectionHeader("Ações") }
            items(Actions.all.filter { it.first != "none" }, key = { it.first }) { (code, label) ->
                ChoiceLine(label, current == code) { onPick(code) }
            }
            item {
                val other = current?.takeIf { it.startsWith("app:") }?.let { state.apps[it.removePrefix("app:")] }
                ChoiceLine(if (other != null) "Abrir ${other.label}" else "Abrir outro app…", other != null) { onPickApp() }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text.uppercase(), color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun ChoiceLine(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (selected) Icon(Icons.Filled.Check, null, tint = Glass.Accent)
    }
}

/** Menu de um par de apps. */
@Composable
fun PairMenuContent(a: AppInfo, b: AppInfo, onSwap: () -> Unit, onRemove: () -> Unit) {
    Text(
        "${a.label} + ${b.label}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    )
    PopupRow(Icons.Filled.Refresh, "Inverter (${b.label} em cima)") { onSwap() }
    PopupRow(Icons.Filled.Close, "Remover par", danger = true) { onRemove() }
}
