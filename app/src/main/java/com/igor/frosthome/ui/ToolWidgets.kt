package com.igor.frosthome.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit

private val Dim = Color.White.copy(alpha = 0.7f)

private fun Context.has(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

private fun Context.go(i: Intent) = runCatching { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

// ======================= Atalhos rápidos =======================

internal object Torch {
    var on = false
    fun toggle(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            ?: return false
        on = !on
        cm.setTorchMode(id, on)
        true
    }.getOrDefault(false)
}

@Composable
fun QuickToggleWidget() {
    val context = LocalContext.current
    var torch by remember { mutableStateOf(Torch.on) }
    val nm = context.getSystemService(NotificationManager::class.java)
    var dnd by remember { mutableStateOf(nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        dnd = nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL
        torch = Torch.on
        onPauseOrDispose { }
    }
    data class Q(val glyph: Glyph, val label: String, val active: Boolean, val onClick: () -> Unit)
    val items = listOf(
        Q(Glyph.Flashlight, "Lanterna", torch) { if (Torch.toggle(context)) torch = Torch.on },
        Q(Glyph.Internet, "Internet", false) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) context.go(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
            else context.go(Intent(Settings.ACTION_WIFI_SETTINGS))
        },
        Q(Glyph.DoNotDisturb, "Não perturbe", dnd) {
            if (nm.isNotificationPolicyAccessGranted) {
                val next = if (dnd) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY
                nm.setInterruptionFilter(next)
                dnd = !dnd
            } else context.go(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        },
        Q(Glyph.Volume, "Volume", false) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) context.go(Intent(Settings.Panel.ACTION_VOLUME))
            else context.go(Intent(Settings.ACTION_SOUND_SETTINGS))
        },
        Q(Glyph.Bluetooth, "Bluetooth", false) { context.go(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
        Q(Glyph.Brightness, "Tela", false) { context.go(Intent(Settings.ACTION_DISPLAY_SETTINGS)) },
    )
    GlassCard {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val tall = maxHeight > 110.dp
            val cols = if (tall) (if (maxWidth > 250.dp) 3 else 2) else (maxWidth / 64.dp).toInt().coerceIn(3, 6)
            val shown = items.take(if (tall) cols * 2 else cols)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                shown.chunked(cols).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { q ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(if (q.active) Glass.Accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable(onClick = q.onClick),
                                ) { GlyphIcon(q.glyph, 22.dp, color = if (q.active) Color(0xFF0E1420) else Color.White, filled = q.active) }
                                if (tall) Text(q.label, color = Dim, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ======================= Contatos favoritos =======================

private data class Fav(val id: Long, val name: String, val photo: ImageBitmap?)

private fun loadFavorites(context: Context): List<Fav> {
    if (!context.has(Manifest.permission.READ_CONTACTS)) return emptyList()
    val out = mutableListOf<Fav>()
    runCatching {
        context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
            "${ContactsContract.Contacts.STARRED} = 1", null,
            "${ContactsContract.Contacts.DISPLAY_NAME} ASC",
        )?.use { c ->
            while (c.moveToNext() && out.size < 8) {
                val id = c.getLong(0)
                val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)
                val photo = runCatching {
                    ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, uri, false)?.use {
                        BitmapFactory.decodeStream(it)?.asImageBitmap()
                    }
                }.getOrNull()
                out += Fav(id, c.getString(1) ?: "", photo)
            }
        }
    }
    return out
}

@Composable
fun ContactsWidget() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val favs by produceState<List<Fav>?>(null, tick, rememberTicker(30 * 60_000L)) {
        value = withContext(Dispatchers.IO) { loadFavorites(context) }
    }
    val granted = context.has(Manifest.permission.READ_CONTACTS)
    GlassCard(onClick = if (!granted) ({ ask.launch(Manifest.permission.READ_CONTACTS) }) else null) {
        val list = favs
        when {
            !granted -> Text("Contatos favoritos\nToque para permitir", color = Dim, fontSize = 13.sp)
            list == null -> Unit
            list.isEmpty() -> Text("Marque contatos como favoritos no app Contatos para eles aparecerem aqui", color = Dim, fontSize = 12.sp)
            else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                val tall = maxHeight > 110.dp
                val cols = if (tall) 2.coerceAtLeast((maxWidth / 80.dp).toInt()) else (maxWidth / 70.dp).toInt().coerceAtLeast(2)
                val shown = list.take(if (tall) cols * 2 else cols)
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                    shown.chunked(cols).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { f ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        // Abre o contato: de lá dá para ligar, mandar mensagem ou abrir no WhatsApp
                                        context.go(Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, f.id)))
                                    },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.2f))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                    ) {
                                        if (f.photo != null) Image(f.photo, f.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        else Text(f.name.take(1).uppercase(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(
                                        f.name.substringBefore(" "), color = Color.White, fontSize = 11.sp, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp).width(64.dp), textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ======================= Contagem regressiva =======================

@Composable
fun CountdownWidget() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("countdown", Context.MODE_PRIVATE) }
    var title by remember { mutableStateOf(prefs.getString("title", "") ?: "") }
    var date by remember { mutableStateOf(prefs.getLong("date", 0L)) }
    var editing by remember { mutableStateOf(false) }
    val day = rememberTicker(30 * 60_000L)
    val days = remember(date, day) {
        if (date == 0L) null else {
            val today = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            TimeUnit.MILLISECONDS.toDays(date - today.timeInMillis + 3_600_000L)
        }
    }
    GlassCard(onClick = { editing = true }) {
        if (days == null) {
            Text("Contagem regressiva\nToque para escolher a data", color = Dim, fontSize = 13.sp)
        } else Column(Modifier.fillMaxSize()) {
            Text(title.ifBlank { "Evento" }, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            when {
                days > 0 -> {
                    Text("$days", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Light)
                    Text(if (days == 1L) "dia restante" else "dias restantes", color = Dim, fontSize = 12.sp)
                }
                days == 0L -> Text("É hoje", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                else -> {
                    Text("${-days}", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Light)
                    Text(if (days == -1L) "dia atrás" else "dias atrás", color = Dim, fontSize = 12.sp)
                }
            }
        }
    }
    if (editing) {
        var t by remember { mutableStateOf(title) }
        var d by remember { mutableStateOf(if (date == 0L) System.currentTimeMillis() + 7 * 86_400_000L else date) }
        val fmt = remember { java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("pt", "BR")) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Contagem regressiva") },
            text = {
                Column {
                    OutlinedTextField(t, { t = it }, label = { Text("Nome (ex.: Viagem, Aniversário)") }, singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = d }
                        DatePickerDialog(context, { _, y, m, dd ->
                            d = Calendar.getInstance().apply { set(y, m, dd, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }) { Text("Data: " + fmt.format(java.util.Date(d))) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    title = t; date = Calendar.getInstance().apply { timeInMillis = d; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                    prefs.edit().putString("title", title).putLong("date", date).apply()
                    editing = false
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancelar") } },
        )
    }
}

// ======================= Fotos =======================

@Composable
fun PhotosWidget() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("photos_widget", Context.MODE_PRIVATE) }
    var uris by remember { mutableStateOf(prefs.getString("uris", "")!!.split('\n').filter { it.isNotBlank() }) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { list ->
        if (list.isNotEmpty()) {
            list.forEach { u -> runCatching { context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
            uris = list.map { it.toString() }
            prefs.edit().putString("uris", uris.joinToString("\n")).apply()
        }
    }
    // Troca de foto a cada 30 minutos (ou ao tocar)
    val tick = rememberTicker(30 * 60_000L)
    var manual by remember { mutableIntStateOf(0) }
    val index = if (uris.isEmpty()) 0 else ((System.currentTimeMillis() / 1_800_000L).toInt() + manual).mod(uris.size)
    val current = uris.getOrNull(index)
    val photo by produceState<ImageBitmap?>(null, current, tick) {
        value = current?.let { u ->
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(u)
                    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
                    var sample = 1
                    while (maxOf(o.outWidth, o.outHeight) / sample > 1000) sample *= 2
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                    }?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    val pickPhotos = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    if (uris.isEmpty()) {
        GlassCard(onClick = pickPhotos) { Text("Fotos\nToque para escolher", color = Dim, fontSize = 13.sp) }
        return
    }
    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(LocalWidgetCorner.current))
            .background(Color.White.copy(alpha = 0.12f))
            .clickable { manual++ }
    ) {
        Crossfade(photo, label = "foto") { p ->
            if (p != null) Image(p, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        // Trocar o álbum
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(onClick = pickPhotos),
        ) { Text("＋", color = Color.White, fontSize = 15.sp) }
    }
}

// ======================= Bateria dos aparelhos =======================

private data class Dev(val name: String, val level: Int, val glyph: Glyph)

@Suppress("MissingPermission")
private fun connectedDevices(context: Context): List<Dev> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !context.has(Manifest.permission.BLUETOOTH_CONNECT)) return emptyList()
    val bm = context.getSystemService(BluetoothManager::class.java) ?: return emptyList()
    val adapter = bm.adapter ?: return emptyList()
    if (!adapter.isEnabled) return emptyList()
    return runCatching {
        adapter.bondedDevices.mapNotNull { d ->
            val connected = runCatching { d.javaClass.getMethod("isConnected").invoke(d) as Boolean }.getOrDefault(false)
            if (!connected) return@mapNotNull null
            val level = runCatching { d.javaClass.getMethod("getBatteryLevel").invoke(d) as Int }.getOrDefault(-1)
            val cls = d.bluetoothClass?.majorDeviceClass
            val glyph = when (cls) {
                android.bluetooth.BluetoothClass.Device.Major.AUDIO_VIDEO -> Glyph.Headphones
                android.bluetooth.BluetoothClass.Device.Major.WEARABLE -> Glyph.Watch
                android.bluetooth.BluetoothClass.Device.Major.PERIPHERAL -> Glyph.Keyboard
                else -> Glyph.Phone
            }
            Dev(d.name ?: "Aparelho", level, glyph)
        }
    }.getOrDefault(emptyList())
}

@Composable
fun DevicesBatteryWidget() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val needPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !context.has(Manifest.permission.BLUETOOTH_CONNECT)
    val minute = rememberTicker(60_000L)
    val devices by produceState(emptyList<Dev>(), tick, minute) { value = withContext(Dispatchers.IO) { connectedDevices(context) } }
    val phone = remember(minute) {
        (context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
    GlassCard(onClick = { if (needPerm) ask.launch(Manifest.permission.BLUETOOTH_CONNECT) else tick++ }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DeviceRow(Glyph.Phone, "Este celular", phone)
            when {
                needPerm -> Text("Toque para ver fones e relógio", color = Dim, fontSize = 11.sp)
                devices.isEmpty() -> Text("Nenhum aparelho Bluetooth conectado", color = Dim, fontSize = 11.sp)
                else -> devices.take(3).forEach { DeviceRow(it.glyph, it.name, it.level) }
            }
        }
    }
}

@Composable
private fun DeviceRow(glyph: Glyph, name: String, level: Int) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph, 16.dp)
            Spacer(Modifier.width(6.dp))
            Text(name, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(if (level >= 0) "$level%" else "—", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        if (level >= 0) Box(
            Modifier.padding(top = 3.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f))
        ) {
            Box(
                Modifier.fillMaxWidth(level / 100f).height(4.dp).clip(RoundedCornerShape(50))
                    .background(if (level <= 20) Color(0xFFFF6B5E) else Color(0xFF6BE38A))
            )
        }
    }
}
