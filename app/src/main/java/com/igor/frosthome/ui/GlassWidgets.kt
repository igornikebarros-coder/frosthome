package com.igor.frosthome.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.igor.frosthome.data.Agenda
import com.igor.frosthome.data.CalendarEvent
import com.igor.frosthome.data.Weather
import com.igor.frosthome.data.WeatherRepo
import com.igor.frosthome.system.NotificationCounter
import com.igor.frosthome.system.NotificationHub
import com.igor.frosthome.system.SystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Widgets próprios do Nimbus em vidro. */
val GlassWidgetIds = setOf(
    com.igor.frosthome.data.Ids.WEATHER,
    com.igor.frosthome.data.Ids.BATTERY,
    com.igor.frosthome.data.Ids.MUSIC,
    com.igor.frosthome.data.Ids.AGENDA,
)

/** Cartão de vidro que envolve os widgets próprios do Nimbus. */
@Composable
private fun GlassCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .glass(RoundedCornerShape(26.dp), strength = 1.1f)
            .glassTint(Color(0x22101828))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(14.dp)
    ) { content() }
}

private val Dim = Color.White.copy(alpha = 0.72f)

// ======================= Clima =======================

@Composable
fun WeatherGlassWidget() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(15 * 60_000L); tick++ } }
    val w by produceState<Weather?>(null, tick) { value = withContext(Dispatchers.IO) { WeatherRepo.fetch(context) } }
    GlassCard(onClick = { SystemActions.openWeather(context) }) {
        val x = w
        if (x == null) {
            Text("Clima\nPermita a localização na página Hoje", color = Dim, fontSize = 13.sp)
        } else BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth > maxHeight * 1.4f
            if (wide) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                Text(x.emoji, fontSize = 40.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${x.temp}°", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Light)
                    Text(x.description, color = Dim, fontSize = 13.sp, maxLines = 1)
                }
                Text("↑${x.max}°\n↓${x.min}°", color = Dim, fontSize = 13.sp)
            } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(x.description, color = Dim, fontSize = 13.sp, maxLines = 2, modifier = Modifier.weight(1f))
                    Text(x.emoji, fontSize = 26.sp)
                }
                Column {
                    Text("${x.temp}°", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light)
                    Text("↑${x.max}°  ↓${x.min}°", color = Dim, fontSize = 13.sp)
                }
            }
        }
    }
}

// ======================= Bateria =======================

private data class BatteryInfo(val level: Int, val charging: Boolean)

@Composable
fun BatteryGlassWidget() {
    val context = LocalContext.current
    var info by remember { mutableStateOf(readBattery(context)) }
    DisposableEffect(Unit) {
        val rx = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { info = parseBattery(i) }
        }
        ContextCompat.registerReceiver(context, rx, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(rx) } }
    }
    GlassCard(onClick = { SystemActions.openSettingsAction(context, Intent.ACTION_POWER_USAGE_SUMMARY) }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Text(if (info.charging) "Carregando ⚡" else "Bateria", color = Dim, fontSize = 13.sp)
            Column {
                Text("${info.level}%", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.height(6.dp))
                // Barra de nível
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f))) {
                    val col = when {
                        info.charging -> Color(0xFF6EE7A8)
                        info.level <= 15 -> Color(0xFFFF7A7A)
                        else -> Color.White
                    }
                    Box(Modifier.fillMaxWidth(info.level / 100f).fillMaxHeight().clip(RoundedCornerShape(50)).background(col))
                }
            }
        }
    }
}

private fun readBattery(c: Context): BatteryInfo =
    c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let(::parseBattery) ?: BatteryInfo(0, false)

private fun parseBattery(i: Intent): BatteryInfo {
    val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryInfo((level * 100 / scale).coerceIn(0, 100), charging)
}

// ======================= Agenda =======================

@Composable
fun AgendaGlassWidget() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(5 * 60_000L); tick++ } }
    val events by produceState<List<CalendarEvent>>(emptyList(), tick) { value = withContext(Dispatchers.IO) { Agenda.upcoming(context) } }
    val locale = remember { Locale("pt", "BR") }
    GlassCard(onClick = { SystemActions.openCalendar(context) }) {
        Column(Modifier.fillMaxSize()) {
            Text(
                SimpleDateFormat("EEE, d 'de' MMM", locale).format(Date()).replaceFirstChar { it.uppercase() },
                color = Color(0xFFFF8A8A), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            if (events.isEmpty()) {
                Text("Sem compromissos", color = Dim, fontSize = 14.sp)
            } else {
                val f = SimpleDateFormat("HH:mm", locale)
                events.take(3).forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                        Box(Modifier.width(3.dp).height(30.dp).clip(RoundedCornerShape(50)).background(Color(e.color or 0xFF000000.toInt())))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(e.title, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (e.allDay) "Dia inteiro" else f.format(Date(e.begin)), color = Dim, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// ======================= Música =======================

private data class NowPlaying(
    val title: String,
    val artist: String,
    val art: ImageBitmap?,
    val playing: Boolean,
    val controller: MediaController,
)

private fun currentMedia(context: Context): NowPlaying? = runCatching {
    val msm = context.getSystemService(MediaSessionManager::class.java) ?: return null
    val comp = ComponentName(context, NotificationCounter::class.java)
    val ctrls = msm.getActiveSessions(comp)
    val c = ctrls.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: ctrls.firstOrNull() ?: return null
    val md = c.metadata ?: return null
    val art: Bitmap? = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
    NowPlaying(
        title = md.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "",
        artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: "",
        art = art?.asImageBitmap(),
        playing = c.playbackState?.state == PlaybackState.STATE_PLAYING,
        controller = c,
    )
}.getOrNull()

@Composable
fun MusicGlassWidget() {
    val context = LocalContext.current
    var now by remember { mutableStateOf<NowPlaying?>(null) }
    var poke by remember { mutableIntStateOf(0) }
    LaunchedEffect(poke) {
        while (true) {
            now = withContext(Dispatchers.Default) { currentMedia(context) }
            delay(2000)
        }
    }
    val access = NotificationHub.hasAccess(context)
    GlassCard {
        val n = now
        when {
            !access -> Column(Modifier.fillMaxSize().clickable { NotificationHub.openAccessSettings(context) }) {
                Text("Música", color = Dim, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Text("Toque para permitir o acesso a notificações (mostra o que está tocando)", color = Color.White, fontSize = 13.sp)
            }
            n == null -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Text("Nada tocando", color = Dim, fontSize = 14.sp)
            }
            else -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (n.art != null) Image(n.art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Text("♪", color = Color.White, fontSize = 24.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(n.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(n.artist, color = Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        MediaButton("⏮") { n.controller.transportControls.skipToPrevious(); poke++ }
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f))
                                .clickable { if (n.playing) n.controller.transportControls.pause() else n.controller.transportControls.play(); poke++ },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (n.playing) Text("❚❚", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            else Icon(Icons.Filled.PlayArrow, "Tocar", tint = Color.Black)
                        }
                        MediaButton("⏭") { n.controller.transportControls.skipToNext(); poke++ }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaButton(symbol: String, onClick: () -> Unit) {
    Text(
        symbol, color = Color.White, fontSize = 18.sp,
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick).padding(6.dp),
    )
}
