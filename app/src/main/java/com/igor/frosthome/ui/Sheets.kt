package com.igor.frosthome.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.DrawerTab
import com.igor.frosthome.data.IconOverride
import com.igor.frosthome.data.IconPack
import com.igor.frosthome.data.IconPackInfo
import com.igor.frosthome.data.IconPacks
import com.igor.frosthome.data.LauncherState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ===================== peças comuns =====================

@Composable
fun GlassField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(16.dp), strength = 1.2f)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (value.isEmpty()) Text(hint, color = Color.White.copy(alpha = 0.55f), fontSize = 15.sp)
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Glass.Accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CheckRow(app: AppInfo, checked: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 8.dp),
    ) {
        Image(app.icon, null, Modifier.size(34.dp))
        Spacer(Modifier.width(14.dp))
        Text(app.label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) Glass.Accent else Color.White.copy(alpha = 0.12f)),
        ) { if (checked) Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp)) }
    }
}

/** Lista de apps com caixas de seleção e busca. */
@Composable
fun AppChecklist(apps: List<AppInfo>, selected: Set<String>, onToggle: (String) -> Unit, maxHeight: Int = 420) {
    var q by remember { mutableStateOf("") }
    val shown = remember(apps, q) {
        apps.filter { q.isBlank() || it.label.contains(q, true) }.sortedBy { it.label.lowercase() }
    }
    GlassField(q, { q = it }, "Buscar app", Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
    LazyColumn(Modifier.heightIn(max = maxHeight.dp)) {
        items(shown, key = { it.key }) { app -> CheckRow(app, app.key in selected) { onToggle(app.key) } }
    }
}

// ===================== Apps ocultos =====================

@Composable
fun HiddenAppsContent(state: LauncherState, vm: LauncherViewModel, onLaunch: (AppInfo) -> Unit, onClose: () -> Unit) {
    var picking by remember { mutableStateOf(false) }
    AnimatedContent(picking, label = "hidden") { pick ->
        Column {
            if (!pick) {
                SheetTitle("Apps ocultos")
                val hidden = state.hidden.mapNotNull { state.apps[it] }.sortedBy { it.label.lowercase() }
                if (hidden.isEmpty()) {
                    Text(
                        "Nenhum app oculto. Apps ocultos somem da gaveta, da busca e das sugestões.",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
                    )
                }
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(hidden, key = { it.key }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { onLaunch(app); onClose() }.padding(horizontal = 22.dp, vertical = 8.dp),
                        ) {
                            Image(app.icon, null, Modifier.size(38.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(app.label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { vm.unhideApps(listOf(app.key)) }) { Text("Mostrar", color = Glass.Accent) }
                        }
                    }
                }
                ActionRow(Icons.Filled.Lock, "Escolher apps para ocultar") { picking = true }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                    IconButton(onClick = { picking = false }) { Icon(Icons.Filled.ArrowBack, "Voltar", tint = Color.White) }
                    Text("Ocultar apps", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                AppChecklist(state.apps.values.toList(), state.hidden, onToggle = { key ->
                    if (key in state.hidden) vm.unhideApps(listOf(key)) else vm.hideApps(listOf(key))
                })
                TextButton(onClick = { picking = false }, modifier = Modifier.align(Alignment.End).padding(end = 12.dp)) {
                    Text("Concluir", color = Color.White)
                }
            }
        }
    }
}

// ===================== Abas =====================

@Composable
fun TabEditorContent(tab: DrawerTab?, state: LauncherState, vm: LauncherViewModel, onDone: () -> Unit) {
    var name by remember(tab) { mutableStateOf(tab?.name ?: "") }
    var apps by remember(tab) { mutableStateOf(tab?.apps?.toSet() ?: emptySet()) }
    SheetTitle(if (tab == null) "Nova aba" else "Editar aba")
    GlassField(name, { name = it }, "Nome da aba (ex.: Bancos, Trabalho)", Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
    Text(
        "${apps.size} apps", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
    )
    AppChecklist(
        state.apps.values.filter { it.key !in state.hidden }, apps,
        onToggle = { k -> apps = if (k in apps) apps - k else apps + k },
        maxHeight = 360,
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.End) {
        if (tab != null) {
            TextButton(onClick = { vm.deleteTab(tab.id); onDone() }) {
                Icon(Icons.Filled.Delete, null, tint = Color(0xFFFF9C9C), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Excluir", color = Color(0xFFFF9C9C))
            }
            Spacer(Modifier.weight(1f))
        }
        TextButton(
            onClick = { vm.saveTab(tab?.id, name, apps.toList()); onDone() },
            modifier = Modifier.glass(RoundedCornerShape(50), strength = 1.5f),
        ) { Text("Salvar", color = Color.White, fontWeight = FontWeight.SemiBold) }
    }
}

// ===================== Editar ícone =====================

private object PackIconCache {
    val cache = LruCache<String, ImageBitmap>(300)
}

@Composable
fun IconEditorContent(app: AppInfo, state: LauncherState, vm: LauncherViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val current = state.overrides[app.key] ?: IconOverride()
    var name by remember(app.key) { mutableStateOf(current.label ?: "") }
    var page by remember { mutableStateOf(0) } // 0 = principal, 1 = escolher pacote, 2 = ícones do pacote
    var pack by remember { mutableStateOf<IconPackInfo?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val path = withContext(Dispatchers.IO) { saveIconImage(context, app.key, uri) }
            if (path != null) {
                vm.setOverride(app.key, current.copy(label = name.ifBlank { null }, image = path, packName = null, drawable = null))
                onDone()
            }
        }
    }

    // Opções prontas: ícones que o próprio app traz + estilos gerados pelo Nimbus
    val options by produceState<Pair<List<com.igor.frosthome.data.IconStyles.Choice>, List<com.igor.frosthome.data.IconStyles.Choice>>?>(null, app.key) {
        value = withContext(Dispatchers.Default) {
            com.igor.frosthome.data.IconStyles.alternates(context, app) to com.igor.frosthome.data.IconStyles.styles(context, app)
        }
    }
    val applyChoice: (Bitmap) -> Unit = { bmp ->
        scope.launch {
            val path = withContext(Dispatchers.IO) { com.igor.frosthome.data.IconStyles.save(context, app.key, bmp) }
            if (path != null) {
                vm.setOverride(app.key, current.copy(label = name.ifBlank { null }, image = path, packName = null, drawable = null))
                onDone()
            }
        }
    }

    AnimatedContent(page, label = "iconEditor") { p ->
        Column {
            when (p) {
                0 -> {
                    SheetTitle("Editar ícone")
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                        Image(app.icon, null, Modifier.size(64.dp))
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            GlassField(name, { name = it }, app.label)
                        }
                    }
                    val opts = options
                    if (opts == null) {
                        Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp)) }
                    } else {
                        if (opts.first.isNotEmpty()) IconChoiceStrip("Do próprio app", opts.first, applyChoice)
                        if (opts.second.isNotEmpty()) IconChoiceStrip("Estilos do Nimbus", opts.second, applyChoice)
                    }
                    ActionRow(Icons.Filled.Check, "Salvar nome") {
                        vm.setOverride(app.key, current.copy(label = name.ifBlank { null }))
                        onDone()
                    }
                    ActionRow(Icons.Filled.Favorite, "Escolher de um pacote de ícones") { page = 1 }
                    ActionRow(Icons.Filled.Face, "Usar uma imagem da galeria") {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    if (!current.isEmpty) {
                        ActionRow(Icons.Filled.Refresh, "Restaurar original", danger = true) {
                            vm.setOverride(app.key, null)
                            onDone()
                        }
                    }
                }
                1 -> {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                        IconButton(onClick = { page = 0 }) { Icon(Icons.Filled.ArrowBack, "Voltar", tint = Color.White) }
                        Text("Escolha o pacote", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    val packs by produceState<List<IconPackInfo>?>(null) { value = withContext(Dispatchers.IO) { IconPacks.installed(context) } }
                    val list = packs
                    when {
                        list == null -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) }
                        list.isEmpty() -> Text(
                            "Nenhum pacote de ícones instalado. Instale um na Play Store.",
                            color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(22.dp),
                        )
                        else -> LazyColumn(Modifier.heightIn(max = 400.dp)) {
                            items(list, key = { it.packageName }) { pk ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clickable { pack = pk; page = 2 }.padding(horizontal = 22.dp, vertical = 10.dp),
                                ) {
                                    pk.icon?.let { Image(it, null, Modifier.size(38.dp)) }
                                    Spacer(Modifier.width(14.dp))
                                    Text(pk.label, color = Color.White, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }
                else -> {
                    val pk = pack
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                        IconButton(onClick = { page = 1 }) { Icon(Icons.Filled.ArrowBack, "Voltar", tint = Color.White) }
                        Text(pk?.label ?: "", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (pk != null) {
                        PackIconGrid(pk.packageName, app.label) { drawable ->
                            vm.setOverride(app.key, current.copy(label = name.ifBlank { null }, packName = pk.packageName, drawable = drawable, image = null))
                            onDone()
                        }
                    }
                }
            }
        }
    }
}

/** Fileira de opções de ícone com prévia; tocar aplica na hora. */
@Composable
private fun IconChoiceStrip(title: String, items: List<com.igor.frosthome.data.IconStyles.Choice>, onPick: (Bitmap) -> Unit) {
    Text(
        title.uppercase(), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp, modifier = Modifier.padding(start = 22.dp, top = 10.dp, bottom = 6.dp),
    )
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items.size) { i ->
            val c = items[i]
            val img = remember(c) { c.bitmap.asImageBitmap() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(68.dp).clip(RoundedCornerShape(16.dp)).clickable { onPick(c.bitmap) }.padding(vertical = 4.dp),
            ) {
                Image(img, c.label, Modifier.size(56.dp).clip(RoundedCornerShape(30)))
                Spacer(Modifier.height(4.dp))
                Text(c.label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PackIconGrid(packName: String, hint: String, onPick: (String) -> Unit) {
    val context = LocalContext.current
    var q by remember { mutableStateOf(hint.lowercase().filter { it.isLetterOrDigit() }) }
    val data by produceState<Pair<IconPack, List<String>>?>(null, packName) {
        value = withContext(Dispatchers.IO) {
            runCatching { IconPack(context, packName).let { it to it.allDrawables() } }.getOrNull()
        }
    }
    GlassField(q, { q = it }, "Buscar ícone", Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
    val d = data
    if (d == null) {
        Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) }
        return
    }
    val names = remember(d, q) {
        val n = q.lowercase().replace(" ", "_")
        if (n.isBlank()) d.second else d.second.filter { it.contains(n) }.ifEmpty { d.second }
    }
    LazyVerticalGrid(GridCells.Fixed(5), modifier = Modifier.heightIn(max = 420.dp).padding(horizontal = 12.dp)) {
        items(names, key = { it }) { name ->
            val img by produceState<ImageBitmap?>(PackIconCache.cache.get("$packName/$name"), name) {
                if (value == null) value = withContext(Dispatchers.IO) {
                    runCatching { d.first.drawableByName(name)?.toBitmap(128, 128)?.asImageBitmap() }.getOrNull()
                }?.also { PackIconCache.cache.put("$packName/$name", it) }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.aspectRatio(1f).padding(6.dp).clip(RoundedCornerShape(16.dp)).clickable { onPick(name) },
            ) { img?.let { Image(it, name, Modifier.size(48.dp)) } }
        }
    }
}

private fun saveIconImage(context: android.content.Context, key: String, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "icons").apply { mkdirs() }
    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
    val side = minOf(bmp.width, bmp.height)
    val square = Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
    val scaled = Bitmap.createScaledBitmap(square, 256, 256, true)
    val f = File(dir, key.hashCode().toUInt().toString(16) + "_" + System.currentTimeMillis() + ".png")
    f.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
    f.absolutePath
}.getOrNull()

// ===================== Modo foco =====================

@Composable
fun FocusPromptContent(app: AppInfo, onOpenAnyway: () -> Unit, onCancel: () -> Unit) {
    Column(Modifier.padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(app.icon, null, Modifier.size(44.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Modo foco ativo", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("${app.label} está na sua lista de distrações.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onCancel) { Text("Agora não", color = Color.White.copy(alpha = 0.8f)) }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onOpenAnyway, modifier = Modifier.glass(RoundedCornerShape(50), strength = 1.5f)) {
                Text("Abrir por 5 minutos", color = Color.White)
            }
        }
    }
}
