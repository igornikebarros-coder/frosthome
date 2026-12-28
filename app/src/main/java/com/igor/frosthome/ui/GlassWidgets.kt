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
import androidx.compose.foundation.border
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.heightIn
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
import com.igor.frosthome.data.Sky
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
    com.igor.frosthome.data.Ids.GREETING,
    com.igor.frosthome.data.Ids.YEAR,
    com.igor.frosthome.data.Ids.GREETING_SMALL,
    com.igor.frosthome.data.Ids.REMINDERS,
    com.igor.frosthome.data.Ids.GOOGLE_BAR,
    com.igor.frosthome.data.Ids.GREETING_CLEAR,
    com.igor.frosthome.data.Ids.GREETING_CLEAR_WIDE,
    com.igor.frosthome.data.Ids.WEATHER_HOURLY,
    com.igor.frosthome.data.Ids.WEATHER_WEEK,
    com.igor.frosthome.data.Ids.WEATHER_PILL,
    com.igor.frosthome.data.Ids.CHATS,
    com.igor.frosthome.data.Ids.WEATHER_DETAILS,
    com.igor.frosthome.data.Ids.ANALOG,
    com.igor.frosthome.data.Ids.MONTH,
    com.igor.frosthome.data.Ids.QUICK,
    com.igor.frosthome.data.Ids.CONTACTS,
    com.igor.frosthome.data.Ids.COUNTDOWN,
    com.igor.frosthome.data.Ids.PHOTOS,
    com.igor.frosthome.data.Ids.DEVICES,
    com.igor.frosthome.data.Ids.WEATHER_ANIM,
    com.igor.frosthome.data.Ids.WEATHER_ANIM_WIDE,
)

/** Arredondamento dos widgets (Ajustes → Tela inicial). O Compose limita ao tamanho, então
 *  um widget baixinho vira "pílula" e um grande mantém o canto: o formato segue o tamanho. */
val LocalWidgetCorner = androidx.compose.runtime.compositionLocalOf { 26.dp }

/** Desenha um widget do Nimbus pelo id (usado nas pilhas). */
@Composable
fun GlassWidgetById(id: String, userName: String) {
    val Ids = com.igor.frosthome.data.Ids
    when (id) {
        Ids.WEATHER -> WeatherGlassWidget()
        Ids.BATTERY -> BatteryGlassWidget()
        Ids.MUSIC -> MusicGlassWidget()
        Ids.AGENDA -> AgendaGlassWidget()
        Ids.GREETING -> GreetingWeatherWidget(userName)
        Ids.GREETING_SMALL -> GreetingWeatherWidget(userName, compact = true)
        Ids.REMINDERS -> RemindersGlassWidget()
        Ids.YEAR -> YearProgressWidget()
        Ids.GOOGLE_BAR -> GoogleGlassBar()
        Ids.GREETING_CLEAR -> GreetingClearWidget(userName, wide = false)
        Ids.GREETING_CLEAR_WIDE -> GreetingClearWidget(userName, wide = true)
        Ids.WEATHER_HOURLY -> WeatherHourlyWidget()
        Ids.WEATHER_WEEK -> WeatherWeekWidget()
        Ids.WEATHER_PILL -> WeatherPillWidget()
        Ids.CHATS -> ChatsGlassWidget()
        Ids.WEATHER_DETAILS -> WeatherDetailsWidget()
        Ids.ANALOG -> AnalogClockWidget()
        Ids.MONTH -> MonthWidget()
        Ids.QUICK -> QuickToggleWidget()
        Ids.CONTACTS -> ContactsWidget()
        Ids.COUNTDOWN -> CountdownWidget()
        Ids.PHOTOS -> PhotosWidget()
        Ids.DEVICES -> DevicesBatteryWidget()
        Ids.WEATHER_ANIM -> GreetingClearWidget(userName, wide = false, animated = true)
        Ids.WEATHER_ANIM_WIDE -> GreetingClearWidget(userName, wide = true, animated = true)
    }
}

fun glassWidgetLabel(id: String): String = when (id) {
    com.igor.frosthome.data.Ids.WEATHER -> "Clima"
    com.igor.frosthome.data.Ids.BATTERY -> "Bateria"
    com.igor.frosthome.data.Ids.MUSIC -> "Música"
    com.igor.frosthome.data.Ids.AGENDA -> "Agenda"
    com.igor.frosthome.data.Ids.GREETING, com.igor.frosthome.data.Ids.GREETING_SMALL -> "Saudação e clima"
    com.igor.frosthome.data.Ids.REMINDERS -> "Lembretes"
    com.igor.frosthome.data.Ids.YEAR -> "Progresso do ano"
    com.igor.frosthome.data.Ids.GOOGLE_BAR -> "Busca Google"
    com.igor.frosthome.data.Ids.GREETING_CLEAR, com.igor.frosthome.data.Ids.GREETING_CLEAR_WIDE -> "Saudação transparente"
    com.igor.frosthome.data.Ids.WEATHER_HOURLY -> "Clima por hora"
    com.igor.frosthome.data.Ids.WEATHER_WEEK -> "Próximos dias"
    com.igor.frosthome.data.Ids.WEATHER_PILL -> "Clima compacto"
    com.igor.frosthome.data.Ids.CHATS -> "Conversas"
    com.igor.frosthome.data.Ids.WEATHER_DETAILS -> "Detalhes do clima"
    com.igor.frosthome.data.Ids.ANALOG -> "Relógio analógico"
    com.igor.frosthome.data.Ids.MONTH -> "Calendário"
    com.igor.frosthome.data.Ids.QUICK -> "Atalhos rápidos"
    com.igor.frosthome.data.Ids.CONTACTS -> "Contatos favoritos"
    com.igor.frosthome.data.Ids.COUNTDOWN -> "Contagem regressiva"
    com.igor.frosthome.data.Ids.PHOTOS -> "Fotos"
    com.igor.frosthome.data.Ids.DEVICES -> "Bateria dos aparelhos"
    com.igor.frosthome.data.Ids.WEATHER_ANIM, com.igor.frosthome.data.Ids.WEATHER_ANIM_WIDE -> "Clima animado"
    else -> "Widget"
}

/** Cartão de vidro que envolve os widgets próprios do Nimbus. */
@Composable
internal fun GlassCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .glass(RoundedCornerShape(LocalWidgetCorner.current), strength = 1.1f)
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
    val tick = rememberTicker(15 * 60_000L)
    val w by produceState<Weather?>(null, tick) { value = withContext(Dispatchers.IO) { WeatherRepo.fetch(context) } }
    GlassCard(onClick = { SystemActions.openWeather(context) }) {
        val x = w
        if (x == null) {
            Text("Clima\nPermita a localização na página Hoje", color = Dim, fontSize = 13.sp)
        } else BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth > maxHeight * 1.4f
            if (wide) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                GlyphIcon(weatherGlyph(x.code, isNightNow()), 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${x.temp}°", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Light)
                    Text(x.description, color = Dim, fontSize = 13.sp, maxLines = 1)
                }
                Text("↑${x.max}°\n↓${x.min}°", color = Dim, fontSize = 13.sp)
            } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(x.description, color = Dim, fontSize = 13.sp, maxLines = 2, modifier = Modifier.weight(1f))
                    GlyphIcon(weatherGlyph(x.code, isNightNow()), 26.dp)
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
            Text(if (info.charging) "Carregando" else "Bateria", color = Dim, fontSize = 13.sp)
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
    val tick = rememberTicker(5 * 60_000L)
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
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val eco = com.igor.frosthome.data.PowerSaver.active.value
    LaunchedEffect(poke, eco) {
        // Só consulta enquanto a tela inicial está visível (e com menos frequência no modo economia)
        owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                now = withContext(Dispatchers.Default) { currentMedia(context) }
                delay(if (eco) 8000 else 3000)
            }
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
                    Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.15f)),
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

// ======================= Saudação + clima animado =======================

/**
 * Saudação ("Boa tarde, Igor") com o clima de agora e uma cena animada atrás:
 * sol com raios girando, lua e estrelas, nuvens passando, chuva, neve, raios ou neblina.
 */
@Composable
fun GreetingWeatherWidget(userName: String, compact: Boolean = false) {
    val context = LocalContext.current
    val minute = rememberTicker(60_000L)
    val hour = remember(minute) { com.igor.frosthome.data.LiveWallpaper.nowHour() }
    val tick = minute / 15
    val w by produceState<Weather?>(null, tick) { value = withContext(Dispatchers.IO) { WeatherRepo.fetch(context) } }
    val code = w?.code
    val sky = com.igor.frosthome.data.LiveWallpaper.skyFromCode(code)
    val night = hour < 5.5f || hour > 19.8f
    val (top, bot) = com.igor.frosthome.data.LiveWallpaper.skyFor(hour, sky)
    val greeting = when (hour.toInt()) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
    val name = userName.trim().substringBefore(" ")
    val shape = RoundedCornerShape(LocalWidgetCorner.current)
    Box(
        Modifier
            .fillMaxSize()
            .clip(shape)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(top), Color(bot))))
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            .clickable { SystemActions.openWeather(context) }
    ) {
        WeatherScene(sky, night, partly = code == 1 || code == 2, modifier = Modifier.fillMaxSize())
        if (compact) {
            // 2×2: saudação em duas linhas, temperatura grande embaixo
            Column(Modifier.fillMaxSize().padding(14.dp)) {
                Text("$greeting,", style = LabelStyle, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(name.ifEmpty { "você" }, style = LabelStyle, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.weight(1f))
                val x = w
                Text(if (x != null) "${x.temp}°" else "--°", style = LabelStyle, fontSize = 40.sp, fontWeight = FontWeight.Light)
                Text(x?.let { "${it.description} · ↑${it.max}° ↓${it.min}°" } ?: "Carregando…", style = LabelStyle, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            return@Box
        }
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(
                if (name.isEmpty()) greeting else "$greeting, $name",
                style = LabelStyle, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(w?.description ?: "Carregando o clima…", style = LabelStyle, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.weight(1f))
            val x = w
            if (x != null) Row(verticalAlignment = Alignment.Bottom) {
                Text("${x.temp}°", style = LabelStyle, fontSize = 46.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.width(10.dp))
                Text("↑${x.max}°  ↓${x.min}°", style = LabelStyle, fontSize = 14.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
        }
    }
}

/** Valor que vai de [from] a 1 em loop; parado em [still] quando as animações estão pausadas. */
@Composable
private fun loop(ms: Int, motion: Boolean, label: String, still: Float, from: Float = 0f, reverse: Boolean = false): Float {
    if (!motion) return still
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = label)
    val v by inf.animateFloat(
        from, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(ms, easing = androidx.compose.animation.core.LinearEasing),
            if (reverse) androidx.compose.animation.core.RepeatMode.Reverse else androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = label,
    )
    return v
}

/** Desenho animado do tempo (fica atrás do texto). */
@Composable
internal fun WeatherScene(sky: Sky, night: Boolean, partly: Boolean, modifier: Modifier) {
    val motion = LocalWidgetMotion.current
    val fast = loop(1400, motion, "fast", still = 0.3f)
    val slow = loop(24000, motion, "slow", still = 0.2f)
    val mid = loop(5000, motion, "mid", still = 0.1f)
    androidx.compose.foundation.Canvas(modifier) {
        val W = size.width; val H = size.height
        val m = minOf(W, H)
        val sunC = androidx.compose.ui.geometry.Offset(W * 0.8f, H * 0.3f)
        val showSun = !night && (sky == Sky.Clear || partly)
        val showMoon = night && (sky == Sky.Clear || sky == Sky.Clouds)

        // Estrelas piscando
        if (night && sky == Sky.Clear) {
            val r = kotlin.random.Random(3)
            repeat(26) { i ->
                val p = androidx.compose.ui.geometry.Offset(r.nextFloat() * W, r.nextFloat() * H * 0.7f)
                val a = 0.35f + 0.45f * ((kotlin.math.sin((mid + i * 0.37f) * 2 * Math.PI) + 1) / 2).toFloat()
                drawCircle(Color.White.copy(alpha = a), radius = m * 0.008f, center = p)
            }
        }
        // Sol com raios girando
        if (showSun) {
            val R = m * 0.13f
            drawCircle(
                androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x66FFE7A8), Color(0x00FFE7A8)), center = sunC, radius = R * 3.2f),
                radius = R * 3.2f, center = sunC,
            )
            rotate(slow * 360f, pivot = sunC) {
                repeat(12) { i ->
                    val ang = i * (2 * Math.PI / 12)
                    val c = kotlin.math.cos(ang).toFloat(); val sn = kotlin.math.sin(ang).toFloat()
                    drawLine(
                        Color(0x88FFF1C4),
                        start = sunC + androidx.compose.ui.geometry.Offset(c * R * 1.35f, sn * R * 1.35f),
                        end = sunC + androidx.compose.ui.geometry.Offset(c * R * 1.85f, sn * R * 1.85f),
                        strokeWidth = m * 0.012f, cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )
                }
            }
            drawCircle(Color(0xFFFFF3C9), radius = R, center = sunC)
        }
        // Lua
        if (showMoon) {
            val R = m * 0.1f
            drawCircle(
                androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x44C8D2FF), Color(0x00C8D2FF)), center = sunC, radius = R * 3f),
                radius = R * 3f, center = sunC,
            )
            val moon = androidx.compose.ui.graphics.Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(sunC, R))
            }
            val cut = androidx.compose.ui.graphics.Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(sunC + androidx.compose.ui.geometry.Offset(R * 0.45f, -R * 0.2f), R))
            }
            val crescent = androidx.compose.ui.graphics.Path().apply { op(moon, cut, androidx.compose.ui.graphics.PathOperation.Difference) }
            drawPath(crescent, Color(0xFFF0F2FF))
        }
        // Nuvens passando
        val clouds = when {
            sky == Sky.Clouds || sky == Sky.Rain || sky == Sky.Storm || sky == Sky.Snow -> 3
            partly -> 1
            sky == Sky.Fog -> 2
            else -> 0
        }
        val cloudCol = when (sky) {
            Sky.Rain, Sky.Storm -> Color(0xFFB8BECB)
            else -> if (night) Color(0xFF8A93B5) else Color.White
        }
        repeat(clouds) { i ->
            val speed = 1f + i * 0.35f
            // Passam pela metade direita (a saudação fica sempre legível)
            val x = W * 0.38f + ((slow * speed + i * 0.37f) % 1f) * W * 0.85f
            val y = H * (0.14f + i * 0.13f)
            val s = m * (0.15f - i * 0.02f)
            val a = 0.7f - i * 0.15f
            drawRoundRect(cloudCol.copy(alpha = a), topLeft = androidx.compose.ui.geometry.Offset(x - s * 1.6f, y), size = androidx.compose.ui.geometry.Size(s * 3.2f, s * 0.8f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.4f))
            drawCircle(cloudCol.copy(alpha = a), radius = s * 0.6f, center = androidx.compose.ui.geometry.Offset(x - s * 0.5f, y + s * 0.05f))
            drawCircle(cloudCol.copy(alpha = a), radius = s * 0.8f, center = androidx.compose.ui.geometry.Offset(x + s * 0.35f, y - s * 0.1f))
        }
        // Chuva
        if (sky == Sky.Rain || sky == Sky.Storm) {
            val r = kotlin.random.Random(9)
            repeat(46) {
                val x0 = r.nextFloat() * W
                val ph = r.nextFloat()
                val sp = 0.8f + r.nextFloat() * 0.6f
                val y = (((fast * sp + ph) % 1f) * 1.2f - 0.1f) * H
                val l = H * 0.08f
                drawLine(Color.White.copy(alpha = 0.45f), androidx.compose.ui.geometry.Offset(x0, y), androidx.compose.ui.geometry.Offset(x0 - l * 0.18f, y + l), strokeWidth = m * 0.008f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
        // Raio (tempestade): um clarão de vez em quando
        if (sky == Sky.Storm && mid in 0.62f..0.68f) {
            drawRect(Color.White.copy(alpha = 0.28f))
            val bolt = androidx.compose.ui.graphics.Path().apply {
                moveTo(W * 0.62f, H * 0.2f); lineTo(W * 0.55f, H * 0.5f); lineTo(W * 0.62f, H * 0.5f); lineTo(W * 0.54f, H * 0.85f)
            }
            drawPath(bolt, Color(0xFFFFF6C2), style = androidx.compose.ui.graphics.drawscope.Stroke(width = m * 0.02f))
        }
        // Neve
        if (sky == Sky.Snow) {
            val r = kotlin.random.Random(5)
            repeat(34) {
                val x0 = r.nextFloat() * W
                val ph = r.nextFloat()
                val y = ((mid * (0.5f + r.nextFloat() * 0.5f) + ph) % 1f) * H
                val sway = kotlin.math.sin((mid * 2 + ph) * 2 * Math.PI).toFloat() * m * 0.03f
                drawCircle(Color.White.copy(alpha = 0.85f), radius = m * (0.008f + r.nextFloat() * 0.01f), center = androidx.compose.ui.geometry.Offset(x0 + sway, y))
            }
        }
        // Neblina
        if (sky == Sky.Fog) {
            repeat(3) { i ->
                val x = (((slow * (1 + i * 0.5f)) % 1f) - 0.5f) * W
                drawRoundRect(
                    Color.White.copy(alpha = 0.18f),
                    topLeft = androidx.compose.ui.geometry.Offset(x, H * (0.45f + i * 0.15f)),
                    size = androidx.compose.ui.geometry.Size(W * 1.4f, H * 0.08f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(H * 0.04f),
                )
            }
        }
    }
}

// ======================= Progresso do ano =======================

/** Um ponto por dia do ano: os que já passaram acesos, hoje em destaque. */
@Composable
fun YearProgressWidget() {
    var now by remember { mutableStateOf(java.util.Calendar.getInstance()) }
    val t = rememberTicker(10 * 60_000L)
    LaunchedEffect(t) { now = java.util.Calendar.getInstance() }
    val accent = Glass.Accent
    val day = now.get(java.util.Calendar.DAY_OF_YEAR)
    val total = now.getActualMaximum(java.util.Calendar.DAY_OF_YEAR)
    val pct = day * 100 / total
    val year = now.get(java.util.Calendar.YEAR)
    val pulse = loop(1100, LocalWidgetMotion.current, "pulse", still = 0.8f, from = 0.4f, reverse = true)
    GlassCard {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("$year", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text("$pct%", color = Color.White, fontSize = 15.sp)
            }
            Text("faltam ${total - day} dias", color = Dim, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val W = size.width; val H = size.height
                // Escolhe colunas para os pontos ficarem o maior possível
                var bestCols = 20; var bestCell = 0f
                for (c in 8..40) {
                    val rows = (total + c - 1) / c
                    val cell = minOf(W / c, H / rows)
                    if (cell > bestCell) { bestCell = cell; bestCols = c }
                }
                val rows = (total + bestCols - 1) / bestCols
                val ox = (W - bestCell * bestCols) / 2f
                val oy = (H - bestCell * rows) / 2f
                val r = bestCell * 0.3f
                for (i in 0 until total) {
                    val cx = ox + (i % bestCols + 0.5f) * bestCell
                    val cy = oy + (i / bestCols + 0.5f) * bestCell
                    val c = androidx.compose.ui.geometry.Offset(cx, cy)
                    when {
                        i + 1 < day -> drawCircle(Color.White.copy(alpha = 0.92f), r, c)
                        i + 1 == day -> {
                            drawCircle(accent.copy(alpha = 0.35f * pulse), r * 2.2f, c)
                            drawCircle(accent, r * 1.2f, c)
                        }
                        else -> drawCircle(Color.White.copy(alpha = 0.28f), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.35f))
                    }
                }
            }
        }
    }
}

// ======================= Galeria com prévia =======================

/** Liga/desliga as animações dos widgets (desligadas quando a launcher não está em foco — ex.: tirando print). */
val LocalWidgetMotion = androidx.compose.runtime.compositionLocalOf { true }

private class GalleryItem(val id: String, val label: String, val w: Int, val h: Int, val wide: Boolean)

/**
 * Widgets do Nimbus com prévia ao vivo (o próprio widget em miniatura).
 * Tocar adiciona na tela inicial.
 */
@Composable
fun NimbusWidgetGallery(userName: String, is24h: Boolean, cols: Int, only: Set<String>? = null, onAdd: (String, Int, Int) -> Unit) {
    val Ids = com.igor.frosthome.data.Ids
    val gallery = listOf(
        GalleryItem(Ids.GOOGLE_BAR, "Busca Google em vidro", cols, 1, true),
        GalleryItem(Ids.GREETING, "Saudação e clima", cols, 2, true),
        GalleryItem(Ids.GREETING_SMALL, "Saudação e clima", 2, 2, false),
        GalleryItem(Ids.GREETING_CLEAR, "Saudação transparente", 2, 2, false),
        GalleryItem(Ids.GREETING_CLEAR_WIDE, "Saudação transparente", cols, 2, true),
        GalleryItem(Ids.WEATHER_ANIM, "Clima animado transparente", 2, 2, false),
        GalleryItem(Ids.WEATHER_ANIM_WIDE, "Clima animado transparente", cols, 2, true),
        GalleryItem(Ids.WEATHER_HOURLY, "Clima por hora", cols, 2, true),
        GalleryItem(Ids.WEATHER_WEEK, "Próximos dias", cols, 2, true),
        GalleryItem(Ids.WEATHER_DETAILS, "Detalhes do clima", 2, 2, false),
        GalleryItem(Ids.WEATHER_PILL, "Clima compacto", 2, 1, false),
        GalleryItem(Ids.CHATS, "Conversas", 2, 2, false),
        GalleryItem(Ids.ANALOG, "Relógio analógico", 2, 2, false),
        GalleryItem(Ids.MONTH, "Calendário", 2, 2, false),
        GalleryItem(Ids.QUICK, "Atalhos rápidos", cols, 1, true),
        GalleryItem(Ids.QUICK, "Atalhos rápidos", 2, 2, false),
        GalleryItem(Ids.CONTACTS, "Contatos favoritos", cols, 1, true),
        GalleryItem(Ids.CONTACTS, "Contatos favoritos", 2, 2, false),
        GalleryItem(Ids.COUNTDOWN, "Contagem regressiva", 2, 2, false),
        GalleryItem(Ids.PHOTOS, "Fotos", 2, 2, false),
        GalleryItem(Ids.PHOTOS, "Fotos", cols, 2, true),
        GalleryItem(Ids.DEVICES, "Bateria dos aparelhos", 2, 2, false),
        GalleryItem(Ids.YEAR, "Progresso do ano", 2, 2, false),
        GalleryItem(Ids.REMINDERS, "Lembretes", 2, 2, false),
        GalleryItem(Ids.WEATHER, "Clima", 2, 2, false),
        GalleryItem(Ids.MUSIC, "Música", cols.coerceAtMost(4), 2, true),
        GalleryItem(Ids.AGENDA, "Agenda", 2, 2, false),
        GalleryItem(Ids.BATTERY, "Bateria", 2, 2, false),
        GalleryItem(Ids.CLOCK, "Relógio", cols, 2, true),
        GalleryItem(Ids.SEARCH, "Barra de busca", cols, 1, true),
    ).filter { only == null || it.id in only }
    // Separados por tipo, cada tipo numa fileira
    fun cat(id: String) = when (id) {
        Ids.WEATHER, Ids.WEATHER_HOURLY, Ids.WEATHER_WEEK, Ids.WEATHER_DETAILS, Ids.WEATHER_PILL,
        Ids.WEATHER_ANIM, Ids.WEATHER_ANIM_WIDE -> "Clima"
        Ids.GREETING, Ids.GREETING_SMALL, Ids.GREETING_CLEAR, Ids.GREETING_CLEAR_WIDE -> "Saudação"
        Ids.CLOCK, Ids.ANALOG, Ids.MONTH, Ids.AGENDA, Ids.YEAR, Ids.COUNTDOWN -> "Relógio e datas"
        Ids.QUICK, Ids.BATTERY, Ids.DEVICES, Ids.REMINDERS, Ids.MUSIC -> "Ferramentas"
        Ids.CONTACTS, Ids.PHOTOS, Ids.CHATS -> "Pessoas e fotos"
        else -> "Busca"
    }
    val order = listOf("Clima", "Saudação", "Relógio e datas", "Ferramentas", "Pessoas e fotos", "Busca")
    val byCat = gallery.groupBy { cat(it.id) }
    val cats = order.filter { byCat.containsKey(it) }
    // Lista com rolagem e altura limitada: antes as fileiras eram espremidas e se sobrepunham
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
    items(cats.size) { ci ->
        val c = cats[ci]
        val list = byCat.getValue(c)
        Text(
            c.uppercase(), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 6.dp),
        )
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(list.size) { i ->
                val g = list[i]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(width = if (g.wide) 280.dp else 150.dp, height = if (g.h == 1) 70.dp else 150.dp)
                            .clip(RoundedCornerShape(26.dp))
                    ) {
                        when (g.id) {
                            Ids.CLOCK -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ClockWidget(is24h, 110.dp) }
                            Ids.SEARCH -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { SearchWidget() }
                            else -> GlassWidgetById(g.id, userName)
                        }
                        // Camada por cima: o toque adiciona (a prévia não reage)
                        Box(Modifier.matchParentSize().clickable { onAdd(g.id, g.w, g.h) })
                    }
                    Text(g.label, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    Text("${g.w}×${g.h}", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                }
            }
        }
    }
    }
    Spacer(Modifier.height(10.dp))
}

// ======================= Lembretes =======================

/**
 * Lembretes e tarefas direto na tela: tocar no círculo marca como feito, "+" adiciona,
 * tocar no × apaga. São os mesmos lembretes da página Hoje.
 */
@Composable
fun RemindersGlassWidget() {
    val context = LocalContext.current
    val store = remember { com.igor.frosthome.data.Reminders(context) }
    var list by remember { mutableStateOf(store.all()) }
    var adding by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    // Atualiza se mudou na página Hoje
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { list = store.all(); onPauseOrDispose { } }
    fun add() {
        val t = text.trim()
        if (t.isNotEmpty()) list = store.add(t)
        text = ""; adding = false
    }
    GlassCard {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Lembretes", color = Color(0xFFFFC94D), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                val pending = list.count { !it.done }
                if (pending > 0) Text("$pending", color = Dim, fontSize = 13.sp, modifier = Modifier.padding(end = 8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))
                        .clickable { if (adding) add() else adding = true },
                ) { Text(if (adding) "✓" else "+", color = Color.White, fontSize = 17.sp) }
            }
            if (adding) {
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                Box(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    if (text.isEmpty()) Text("Novo lembrete…", color = Dim, fontSize = 14.sp)
                    androidx.compose.foundation.text.BasicTextField(
                        value = text, onValueChange = { text = it }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { add() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            if (list.isEmpty() && !adding) {
                Text("Nada pendente. Toque em + para anotar.", color = Dim, fontSize = 13.sp)
            }
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(list.size, key = { list[it].id }) { i ->
                    val r = list[i]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).animateItem(),
                    ) {
                        val done by androidx.compose.animation.animateColorAsState(
                            if (r.done) Color(0xFFFFC94D) else Color.Transparent, label = "chk",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(22.dp).clip(CircleShape).background(done)
                                .border(2.dp, if (r.done) Color(0xFFFFC94D) else Color.White.copy(alpha = 0.6f), CircleShape)
                                .clickable { list = store.toggle(r.id) },
                        ) { if (r.done) Text("✓", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            r.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (r.done) Dim else Color.White,
                            textDecoration = if (r.done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                            modifier = Modifier.weight(1f),
                        )
                        if (r.done) Text(
                            "×", color = Dim, fontSize = 18.sp,
                            modifier = Modifier.clip(CircleShape).clickable { list = store.remove(r.id) }.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

// ======================= Busca do Google em vidro =======================

private const val GOOGLE_PKG = "com.google.android.googlequicksearchbox"

/**
 * Ações da barra do Google. O toque é tratado pela grade da tela inicial
 * (o mesmo caminho do relógio), que chama [GoogleBar.tap] com a posição do dedo.
 */
object GoogleBar {
    const val MAX_H = 60f   // dp
    const val PAD = 14f     // dp, margem interna
    const val GAP = 6f      // dp, entre os botões
    const val BTN = 0.62f   // fração da altura

    private fun tryStart(context: Context, i: Intent): Boolean {
        val intent = i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Só tenta se existe quem abra; assim cai no próximo em vez de "não fazer nada"
        if (intent.resolveActivity(context.packageManager) == null) return false
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun first(context: Context, vararg intents: Intent): Boolean = intents.any { tryStart(context, it) }

    fun search(context: Context) {
        val ok = first(
            context,
            Intent("android.search.action.GLOBAL_SEARCH").setPackage(GOOGLE_PKG).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK),
            Intent().setClassName(GOOGLE_PKG, "com.google.android.googlequicksearchbox.SearchActivity"),
            Intent(Intent.ACTION_WEB_SEARCH).setPackage(GOOGLE_PKG).putExtra(android.app.SearchManager.QUERY, ""),
        ) || (context.packageManager.getLaunchIntentForPackage(GOOGLE_PKG)?.let { tryStart(context, it) } ?: false)
        if (!ok) SystemActions.webSearch(context, "")
    }

    /** Reconhecimento de voz pela própria launcher (registrado pela barra na tela). */
    val voiceLaunchers = mutableListOf<() -> Boolean>()

    /** Pesquisa um texto no app Google (ou no navegador). */
    fun searchFor(context: Context, q: String) {
        val ok = first(
            context,
            Intent(Intent.ACTION_WEB_SEARCH).setPackage(GOOGLE_PKG).putExtra(android.app.SearchManager.QUERY, q),
        )
        if (!ok) SystemActions.webSearch(context, q)
    }

    fun voice(context: Context) {
        // 1º: a launcher ouve e manda o texto para o Google (funciona em qualquer versão do app Google)
        if (voiceLaunchers.lastOrNull()?.invoke() == true) return
        val ok = first(
            context,
            Intent().setClassName(GOOGLE_PKG, "com.google.android.googlequicksearchbox.VoiceSearchActivity"),
            Intent(android.speech.RecognizerIntent.ACTION_WEB_SEARCH).setPackage(GOOGLE_PKG),
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(android.speech.RecognizerIntent.ACTION_WEB_SEARCH),
        )
        if (!ok) search(context)
    }

    fun lens(context: Context) {
        val ok = first(
            context,
            Intent.makeMainActivity(ComponentName(GOOGLE_PKG, "com.google.android.apps.search.lens.LensExportedActivity"))
                .putExtra("LensHomescreenShortcut", true),
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("googleapp://lens")).setPackage(GOOGLE_PKG),
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("google://lens")).setPackage(GOOGLE_PKG),
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://lens.google.com")),
        )
        if (!ok) search(context)
    }

    /**
     * Decide o botão pela distância do dedo até a borda direita da barra.
     * [fromRight] e [barH] em pixels.
     */
    fun tap(context: Context, fromRight: Float, barH: Float, density: Float) {
        val btn = barH * BTN
        val pad = PAD * density
        val gap = GAP * density
        when {
            fromRight < pad + btn + gap / 2 -> lens(context)
            fromRight < pad + 2 * btn + gap * 1.5f -> voice(context)
            else -> search(context)
        }
    }
}

@Composable
fun GoogleGlassBar() {
    val context = LocalContext.current
    // Ícone do próprio app Google instalado (sem desenhar logo por conta própria)
    val gIcon = remember {
        runCatching {
            context.packageManager.getApplicationIcon(GOOGLE_PKG).let { d ->
                val b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                d.setBounds(0, 0, 96, 96); d.draw(android.graphics.Canvas(b)); b.asImageBitmap()
            }
        }.getOrNull()
    }
    // Microfone: abre o reconhecimento de voz do sistema e pesquisa o que foi falado
    val voice = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { r ->
        val q = r.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!q.isNullOrBlank()) GoogleBar.searchFor(context, q)
    }
    androidx.compose.runtime.DisposableEffect(voice) {
        val launch: () -> Boolean = {
            runCatching {
                voice.launch(
                    Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                        .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Fale para pesquisar")
                )
            }.isSuccess
        }
        GoogleBar.voiceLaunchers.add(launch)
        onDispose { GoogleBar.voiceLaunchers.remove(launch) }
    }
    val pill = RoundedCornerShape(50)
    // Encostada na base da célula, para ficar perto dos pontos de página
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        val h = minOf(maxHeight, GoogleBar.MAX_H.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(h)
                // Mesmo vidro dos outros widgets (sem contorno extra por cima, que escondia a refração)
                .glass(pill, strength = 1.1f)
                .glassTint(Color(0x22101828))
                .touchGlow()
                .padding(horizontal = GoogleBar.PAD.dp),
        ) {
            if (gIcon != null) Image(gIcon, "Google", Modifier.size(h * 0.5f).clip(CircleShape))
            else Text("G", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            Text("Pesquisar", style = LabelStyle, fontSize = 16.sp, modifier = Modifier.weight(1f))
            GlassRoundButton(h * GoogleBar.BTN) { MicGlyph() }
            Spacer(Modifier.width(GoogleBar.GAP.dp))
            GlassRoundButton(h * GoogleBar.BTN) { LensGlyph() }
        }
    }
}

@Composable
private fun GlassRoundButton(size: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
    ) { Box(Modifier.size(size * 0.55f)) { content() } }
}

/** Microfone desenhado (o pacote básico de ícones não tem). */
@Composable
private fun MicGlyph() {
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val stroke = w * 0.11f
        drawRoundRect(
            Color.White, topLeft = androidx.compose.ui.geometry.Offset(w * 0.34f, 0f),
            size = androidx.compose.ui.geometry.Size(w * 0.32f, h * 0.62f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.16f),
        )
        drawArc(
            Color.White, startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.22f),
            size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.56f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
        drawLine(Color.White, androidx.compose.ui.geometry.Offset(w / 2, h * 0.78f), androidx.compose.ui.geometry.Offset(w / 2, h), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** Lente desenhada: cantos de moldura + círculo no meio. */
@Composable
private fun LensGlyph() {
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val st = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.11f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val c = w * 0.3f
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, c); lineTo(0f, 0f); lineTo(c, 0f)
            moveTo(w - c, 0f); lineTo(w, 0f); lineTo(w, c)
            moveTo(0f, w - c); lineTo(0f, w); lineTo(c, w)
        }
        drawPath(p, Color.White, style = st)
        drawCircle(Color.White, radius = w * 0.18f, center = androidx.compose.ui.geometry.Offset(w / 2, w / 2))
        drawCircle(Color.White, radius = w * 0.08f, center = androidx.compose.ui.geometry.Offset(w * 0.85f, w * 0.85f))
    }
}
