package com.igor.frosthome.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.data.Forecast
import com.igor.frosthome.data.Weather
import com.igor.frosthome.data.WeatherRepo
import com.igor.frosthome.system.SystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Soft = Color.White.copy(alpha = 0.72f)
private val ptBR = Locale("pt", "BR")

@Composable
private fun rememberForecast(): Forecast? {
    val context = LocalContext.current
    val tick = rememberTicker(15 * 60_000L)
    val f by produceState<Forecast?>(null, tick) { value = withContext(Dispatchers.IO) { WeatherRepo.forecast(context) } }
    return f
}

@Composable
private fun NoWeather() {
    Text("Clima\nPermita a localização na página Hoje", color = Soft, fontSize = 13.sp)
}

// ======================= Saudação transparente =======================

/**
 * Saudação em vidro (sem o céu animado atrás): o ícone e o texto mudam conforme o tempo,
 * o fundo é o mesmo vidro dos outros widgets.
 */
@Composable
fun GreetingClearWidget(userName: String, wide: Boolean, animated: Boolean = false) {
    val context = LocalContext.current
    val minute = rememberTicker(60_000L)
    val hour = remember(minute) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val w by produceState<Weather?>(null, minute / 15) { value = withContext(Dispatchers.IO) { WeatherRepo.fetch(context) } }
    val greeting = when (hour) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
    val name = userName.trim().substringBefore(" ")
    GlassCard(onClick = { SystemActions.openWeather(context) }) {
        val x = w
        // Versão animada: sol, nuvens, chuva ou neve se mexendo por cima do vidro (sem o céu pintado)
        if (animated) {
            val code = x?.code
            WeatherScene(
                com.igor.frosthome.data.LiveWallpaper.skyFromCode(code),
                night = hour < 6 || hour >= 20,
                partly = code == 1 || code == 2,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (!wide) Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("$greeting,", style = LabelStyle, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    Text(name.ifEmpty { "você" }, style = LabelStyle, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (x != null && !animated) GlyphIcon(weatherGlyph(x.code, isNightNow()), 26.dp)
            }
            Spacer(Modifier.weight(1f))
            Text(if (x != null) "${x.temp}°" else "--°", style = LabelStyle, fontSize = 40.sp, fontWeight = FontWeight.Light)
            Text(x?.let { "${it.description} · ↑${it.max}° ↓${it.min}°" } ?: "Carregando…", color = Soft, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(if (name.isEmpty()) greeting else "$greeting, $name", style = LabelStyle, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(x?.description ?: "Carregando o clima…", color = Soft, fontSize = 14.sp)
                }
                if (x != null && !animated) GlyphIcon(weatherGlyph(x.code, isNightNow()), 34.dp)
            }
            Spacer(Modifier.weight(1f))
            if (x != null) Row(verticalAlignment = Alignment.Bottom) {
                Text("${x.temp}°", style = LabelStyle, fontSize = 46.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.width(10.dp))
                Text("↑${x.max}°  ↓${x.min}°", color = Soft, fontSize = 14.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
        }
    }
}

// ======================= Clima por hora =======================

@Composable
fun WeatherHourlyWidget() {
    val context = LocalContext.current
    val f = rememberForecast()
    GlassCard(onClick = { SystemActions.openWeather(context) }) {
        if (f == null) { NoWeather(); return@GlassCard }
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${f.temp}°", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(Weather(0, 0, 0, f.code, 0).description, color = Color.White, fontSize = 13.sp, maxLines = 1)
                    f.days.firstOrNull()?.let { Text("↑${it.max}°  ↓${it.min}°", color = Soft, fontSize = 12.sp) }
                }
                GlyphIcon(weatherGlyph(f.code, isNightNow()), 26.dp)
            }
            Spacer(Modifier.weight(1f))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val n = (maxWidth / 52.dp).toInt().coerceIn(4, 8)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    f.hours.drop(1).take(n).forEach { h ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${h.hour}h", color = Soft, fontSize = 11.sp)
                            GlyphIcon(weatherGlyph(h.code, h.hour < 6 || h.hour >= 19), 18.dp, Modifier.padding(vertical = 2.dp))
                            Text("${h.temp}°", color = Color.White, fontSize = 13.sp)
                            if (h.rain >= 20) Text("${h.rain}%", color = Color(0xFF8CC8FF), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// ======================= Próximos dias =======================

@Composable
fun WeatherWeekWidget() {
    val context = LocalContext.current
    val f = rememberForecast()
    GlassCard(onClick = { SystemActions.openWeather(context) }) {
        if (f == null) { NoWeather(); return@GlassCard }
        val inFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
        val outFmt = remember { SimpleDateFormat("EEE", ptBR) }
        val lo = f.days.minOfOrNull { it.min } ?: 0
        val hi = f.days.maxOfOrNull { it.max } ?: 1
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val rows = maxHeight > 150.dp
            if (!rows) {
                // 4×2: colunas com os dias
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    f.days.take(5).forEachIndexed { i, d ->
                        val label = if (i == 0) "Hoje" else runCatching { outFmt.format(inFmt.parse(d.date)!!).trimEnd('.').replaceFirstChar { it.uppercase() } }.getOrDefault("")
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label, color = Soft, fontSize = 12.sp)
                            GlyphIcon(weatherGlyph(d.code), 22.dp, Modifier.padding(vertical = 4.dp))
                            Text("${d.max}°", color = Color.White, fontSize = 14.sp)
                            Text("${d.min}°", color = Soft, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                // Mais alto: uma linha por dia com barra de temperatura
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                    f.days.take(7).forEachIndexed { i, d ->
                        val label = if (i == 0) "Hoje" else runCatching { outFmt.format(inFmt.parse(d.date)!!).trimEnd('.').replaceFirstChar { it.uppercase() } }.getOrDefault("")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.width(44.dp))
                            GlyphIcon(weatherGlyph(d.code), 16.dp, Modifier.width(28.dp))
                            Text("${d.min}°", color = Soft, fontSize = 12.sp, textAlign = TextAlign.End, modifier = Modifier.width(30.dp))
                            Canvas(Modifier.weight(1f).height(6.dp).padding(horizontal = 8.dp)) {
                                val span = (hi - lo).coerceAtLeast(1).toFloat()
                                val a = (d.min - lo) / span * size.width
                                val b = (d.max - lo) / span * size.width
                                drawLine(Color.White.copy(alpha = 0.18f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), size.height, StrokeCap.Round)
                                drawLine(Color(0xFFFFC56B), Offset(a, size.height / 2), Offset(b, size.height / 2), size.height, StrokeCap.Round)
                            }
                            Text("${d.max}°", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(30.dp))
                        }
                    }
                }
            }
        }
    }
}

// ======================= Clima em pílula =======================

@Composable
fun WeatherPillWidget() {
    val context = LocalContext.current
    val w by produceState<Weather?>(null, rememberTicker(15 * 60_000L)) { value = withContext(Dispatchers.IO) { WeatherRepo.fetch(context) } }
    GlassCard(onClick = { SystemActions.openWeather(context) }) {
        val x = w
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            GlyphIcon(weatherGlyph(x?.code, isNightNow()), 22.dp)
            Spacer(Modifier.width(8.dp))
            Text(if (x != null) "${x.temp}°" else "--°", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
            if (x != null) {
                Spacer(Modifier.width(8.dp))
                Text("↑${x.max}° ↓${x.min}°", color = Soft, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

// ======================= Detalhes do clima =======================

@Composable
fun WeatherDetailsWidget() {
    val context = LocalContext.current
    val f = rememberForecast()
    GlassCard(onClick = { SystemActions.openWeather(context) }) {
        if (f == null) { NoWeather(); return@GlassCard }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${f.temp}°", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light, modifier = Modifier.weight(1f))
                GlyphIcon(weatherGlyph(f.code, isNightNow()), 22.dp)
            }
            Detail("Sensação", "${f.feels}°")
            Detail("Umidade", "${f.humidity}%")
            Detail("Vento", "${f.wind} km/h")
            Detail("Chuva", "${f.days.firstOrNull()?.rain ?: 0}%")
            if (f.sunrise.isNotEmpty()) Detail("Sol", "${f.sunrise} · ${f.sunset}")
        }
    }
}

@Composable
private fun Detail(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = Soft, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 12.sp, maxLines = 1)
    }
}

// ======================= Relógio analógico =======================

@Composable
fun AnalogClockWidget() {
    val accent = Glass.Accent
    val context = LocalContext.current
    val motion = LocalWidgetMotion.current
    // Com animações pausadas (economia), atualiza por minuto e esconde o ponteiro dos segundos
    val tick = rememberTicker(if (motion) 1000L else 60_000L)
    val cal = remember(tick) { Calendar.getInstance() }
    GlassCard(onClick = { SystemActions.openAlarms(context) }) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = minOf(size.width, size.height) / 2
            for (i in 0 until 12) {
                val a = i / 12f * 2 * PI.toFloat() - PI.toFloat() / 2
                val major = i % 3 == 0
                val inner = r * if (major) 0.80f else 0.86f
                drawLine(
                    Color.White.copy(alpha = if (major) 0.9f else 0.45f),
                    Offset(c.x + cos(a) * inner, c.y + sin(a) * inner),
                    Offset(c.x + cos(a) * r * 0.94f, c.y + sin(a) * r * 0.94f),
                    if (major) 3.dp.toPx() else 1.5.dp.toPx(), StrokeCap.Round,
                )
            }
            fun hand(fraction: Float, len: Float, width: Float, color: Color) {
                val a = fraction * 2 * PI.toFloat() - PI.toFloat() / 2
                drawLine(color, c, Offset(c.x + cos(a) * r * len, c.y + sin(a) * r * len), width, StrokeCap.Round)
            }
            val h = cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f
            val m = cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f
            hand(h / 12f, 0.5f, 5.dp.toPx(), Color.White)
            hand(m / 60f, 0.72f, 3.5.dp.toPx(), Color.White)
            if (motion) hand(cal.get(Calendar.SECOND) / 60f, 0.8f, 1.5.dp.toPx(), accent)
            drawCircle(Color.White, 4.dp.toPx(), c)
        }
    }
}

// ======================= Calendário do mês =======================

@Composable
fun MonthWidget() {
    val context = LocalContext.current
    val day = rememberTicker(30 * 60_000L)
    val cal = remember(day) { Calendar.getInstance() }
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val first = remember(day) { (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) } }
    val offset = (first.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    GlassCard(onClick = { SystemActions.openCalendar(context) }) {
        Column(Modifier.fillMaxSize()) {
            Text(
                SimpleDateFormat("MMMM", ptBR).format(cal.time).replaceFirstChar { it.uppercase() },
                color = Color(0xFFFF7A6B), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            val cells = offset + days
            val weeks = (cells + 6) / 7
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
                Row(Modifier.fillMaxWidth()) {
                    listOf("D", "S", "T", "Q", "Q", "S", "S").forEach {
                        Text(it, color = Soft, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                for (wk in 0 until weeks) Row(Modifier.fillMaxWidth()) {
                    for (d in 0 until 7) {
                        val n = wk * 7 + d - offset + 1
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (n in 1..days) {
                                val isToday = n == today
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = if (isToday) Modifier.background(Color.White, CircleShape) else Modifier,
                                ) {
                                    Text(
                                        "$n", fontSize = 10.sp, textAlign = TextAlign.Center,
                                        color = if (isToday) Color.Black else Color.White,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 3.dp),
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
