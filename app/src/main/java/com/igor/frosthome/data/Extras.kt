package com.igor.frosthome.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings as AndroidSettings
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.UUID
import kotlin.math.max
import kotlin.math.pow

fun Context.granted(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

// ===================== Apps mais usados =====================

/** Conta quantas vezes e quando cada app foi aberto, para as sugestões da gaveta. */
class LaunchStats(context: Context) {
    private val prefs = context.getSharedPreferences("launch_stats", Context.MODE_PRIVATE)

    fun record(key: String) {
        val o = JSONObject(prefs.getString("s", "{}") ?: "{}")
        val e = o.optJSONObject(key) ?: JSONObject()
        e.put("c", e.optInt("c", 0) + 1).put("t", System.currentTimeMillis())
        // Histograma por hora do dia (dock inteligente)
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val hours = e.optJSONArray("h") ?: org.json.JSONArray().apply { repeat(24) { put(0) } }
        hours.put(h, hours.optInt(h, 0) + 1)
        e.put("h", hours)
        o.put(key, e)
        prefs.edit().putString("s", o.toString()).apply()
    }

    /** Apps mais usados nesta hora do dia (a hora atual pesa mais que as vizinhas). */
    fun forHour(hour: Int, n: Int, valid: (String) -> Boolean): List<String> {
        val o = JSONObject(prefs.getString("s", "{}") ?: "{}")
        return o.keys().asSequence().filter(valid).mapNotNull { k ->
            val hs = o.getJSONObject(k).optJSONArray("h") ?: return@mapNotNull null
            val score = hs.optInt(hour) * 2.0 + hs.optInt((hour + 23) % 24) + hs.optInt((hour + 1) % 24)
            if (score <= 0) null else k to score
        }.sortedByDescending { it.second }.take(n).map { it.first }.toList()
    }

    /** Pontua frequência e recência juntas. */
    fun top(n: Int, valid: (String) -> Boolean): List<String> {
        val o = JSONObject(prefs.getString("s", "{}") ?: "{}")
        val now = System.currentTimeMillis()
        return o.keys().asSequence().filter(valid).map { k ->
            val e = o.getJSONObject(k)
            val hours = (now - e.optLong("t", 0)) / 3_600_000.0
            k to e.optInt("c", 0) * 0.5.pow(hours / 72.0) + (if (hours < 2) 3.0 else 0.0)
        }.sortedByDescending { it.second }.take(n).map { it.first }.toList()
    }
}

// ===================== Tempo de uso =====================

object ScreenTime {
    fun hasAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openSettings(context: Context) {
        runCatching {
            context.startActivity(Intent(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Pacote → milissegundos em primeiro plano hoje. */
    fun today(context: Context): Map<String, Long> {
        if (!hasAccess(context)) return emptyMap()
        val usm = context.getSystemService(UsageStatsManager::class.java)
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return runCatching {
            usm.queryAndAggregateUsageStats(start, System.currentTimeMillis())
                .mapValues { it.value.totalTimeInForeground }
                .filter { it.value > 30_000 && it.key != context.packageName }
        }.getOrDefault(emptyMap())
    }

    fun format(ms: Long): String {
        val min = ms / 60_000
        return if (min >= 60) "${min / 60}h ${min % 60}min" else "${max(1, min.toInt())} min"
    }
}

// ===================== Busca universal =====================

/** Calculadora da busca: + - × ÷ ^ % e parênteses. */
object Calculator {
    fun looksLikeMath(q: String) = q.any { it.isDigit() } && q.any { it in "+-*/x×÷^%()" } && q.length <= 60

    fun eval(input: String): Double? = runCatching {
        val s = input.replace(" ", "").replace(",", ".").replace("x", "*").replace("×", "*").replace("÷", "/")
        val p = Parser(s)
        val v = p.expr()
        if (p.pos != s.length) null else v.takeIf { !it.isNaN() && !it.isInfinite() }
    }.getOrNull()

    fun format(v: Double): String =
        if (v == Math.floor(v) && kotlin.math.abs(v) < 1e15) v.toLong().toString()
        else "%.8f".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.').replace('.', ',')

    private class Parser(val s: String) {
        var pos = 0
        fun peek() = if (pos < s.length) s[pos] else '\u0000'
        fun expr(): Double {
            var v = term()
            while (peek() == '+' || peek() == '-') { val op = s[pos++]; val r = term(); v = if (op == '+') v + r else v - r }
            return v
        }
        fun term(): Double {
            var v = factor()
            while (peek() == '*' || peek() == '/' || peek() == '%') {
                val op = s[pos++]
                if (op == '%' && (peek() == '\u0000' || peek() == ')' || peek() in "+-*/")) { v /= 100; continue }
                val r = factor()
                v = when (op) { '*' -> v * r; '/' -> v / r; else -> v % r }
            }
            return v
        }
        fun factor(): Double {
            val b = unary()
            return if (peek() == '^') { pos++; b.pow(factor()) } else b
        }
        fun unary(): Double = when (peek()) {
            '-' -> { pos++; -unary() }
            '+' -> { pos++; unary() }
            else -> primary()
        }
        fun primary(): Double {
            if (peek() == '(') { pos++; val v = expr(); if (peek() == ')') pos++; return v }
            val start = pos
            while (peek().isDigit() || peek() == '.') pos++
            return s.substring(start, pos).toDouble()
        }
    }
}

data class SettingsShortcut(val label: String, val action: String, val keywords: String)

object SettingsShortcuts {
    val all = listOf(
        SettingsShortcut("Wi-Fi", AndroidSettings.ACTION_WIFI_SETTINGS, "wifi internet rede"),
        SettingsShortcut("Bluetooth", AndroidSettings.ACTION_BLUETOOTH_SETTINGS, "bluetooth fone"),
        SettingsShortcut("Dados móveis", AndroidSettings.ACTION_DATA_ROAMING_SETTINGS, "dados chip 4g 5g"),
        SettingsShortcut("Modo avião", AndroidSettings.ACTION_AIRPLANE_MODE_SETTINGS, "aviao avião"),
        SettingsShortcut("Tela", AndroidSettings.ACTION_DISPLAY_SETTINGS, "tela brilho display"),
        SettingsShortcut("Som e vibração", AndroidSettings.ACTION_SOUND_SETTINGS, "som volume toque vibração"),
        SettingsShortcut("Bateria", Intent.ACTION_POWER_USAGE_SUMMARY, "bateria energia"),
        SettingsShortcut("Armazenamento", AndroidSettings.ACTION_INTERNAL_STORAGE_SETTINGS, "armazenamento memoria espaço"),
        SettingsShortcut("Aplicativos", AndroidSettings.ACTION_APPLICATION_SETTINGS, "apps aplicativos"),
        SettingsShortcut("Notificações", "android.settings.ALL_APPS_NOTIFICATION_SETTINGS", "notificações notificacoes"),
        SettingsShortcut("Localização", AndroidSettings.ACTION_LOCATION_SOURCE_SETTINGS, "localização gps"),
        SettingsShortcut("Segurança", AndroidSettings.ACTION_SECURITY_SETTINGS, "segurança senha digital"),
        SettingsShortcut("Privacidade", AndroidSettings.ACTION_PRIVACY_SETTINGS, "privacidade"),
        SettingsShortcut("Acessibilidade", AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS, "acessibilidade"),
        SettingsShortcut("Data e hora", AndroidSettings.ACTION_DATE_SETTINGS, "data hora relogio"),
        SettingsShortcut("Idioma", AndroidSettings.ACTION_LOCALE_SETTINGS, "idioma lingua teclado"),
        SettingsShortcut("NFC", AndroidSettings.ACTION_NFC_SETTINGS, "nfc pagamento aproximação"),
        SettingsShortcut("Opções do desenvolvedor", AndroidSettings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "desenvolvedor dev"),
        SettingsShortcut("Sobre o telefone", AndroidSettings.ACTION_DEVICE_INFO_SETTINGS, "sobre telefone versão"),
        SettingsShortcut("Papel de parede", Intent.ACTION_SET_WALLPAPER, "papel parede wallpaper fundo"),
        SettingsShortcut("Launcher padrão", AndroidSettings.ACTION_HOME_SETTINGS, "launcher tela inicial padrão"),
    )

    fun search(q: String): List<SettingsShortcut> {
        val n = q.lowercase()
        return all.filter { it.label.lowercase().contains(n) || it.keywords.contains(n) }.take(4)
    }
}

data class ContactResult(val id: Long, val name: String, val phone: String?)

object Contacts {
    fun search(context: Context, q: String): List<ContactResult> {
        if (q.length < 2 || !context.granted(Manifest.permission.READ_CONTACTS)) return emptyList()
        val out = mutableListOf<ContactResult>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$q%"),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )?.use { c ->
                val seen = HashSet<Long>()
                while (c.moveToNext() && out.size < 5) {
                    val id = c.getLong(0)
                    if (seen.add(id)) out += ContactResult(id, c.getString(1) ?: "", c.getString(2))
                }
            }
        }
        return out
    }

    fun open(context: Context, id: Long) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun call(context: Context, phone: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

// ===================== Página Hoje =====================

data class Weather(val temp: Int, val max: Int, val min: Int, val code: Int, val time: Long) {
    val emoji get() = when (code) {
        0 -> "☀️"; 1, 2 -> "🌤️"; 3 -> "☁️"; 45, 48 -> "🌫️"
        in 51..67 -> "🌧️"; in 71..77 -> "❄️"; in 80..82 -> "🌦️"; in 95..99 -> "⛈️"; else -> "🌡️"
    }
    val description get() = when (code) {
        0 -> "Céu limpo"; 1 -> "Quase limpo"; 2 -> "Parcialmente nublado"; 3 -> "Nublado"; 45, 48 -> "Neblina"
        in 51..57 -> "Garoa"; in 61..67 -> "Chuva"; in 71..77 -> "Neve"; in 80..82 -> "Pancadas de chuva"
        in 95..99 -> "Tempestade"; else -> "—"
    }
}

object WeatherRepo {
    @SuppressLint("MissingPermission")
    fun lastLocation(context: Context): Pair<Double, Double>? {
        if (!context.granted(Manifest.permission.ACCESS_COARSE_LOCATION)) return null
        val lm = context.getSystemService(LocationManager::class.java)
        val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        return loc.latitude to loc.longitude
    }

    /** Previsão gratuita da Open-Meteo (sem chave). Guarda por 30 minutos. */
    fun fetch(context: Context): Weather? {
        val prefs = context.getSharedPreferences("today", Context.MODE_PRIVATE)
        val cached = prefs.getString("weather", null)?.let { runCatching { parse(JSONObject(it)) }.getOrNull() }
        if (cached != null && System.currentTimeMillis() - cached.time < 30 * 60_000) return cached
        val (lat, lon) = lastLocation(context) ?: return cached
        return runCatching {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 6000 }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val o = JSONObject(body)
            val cur = o.getJSONObject("current")
            val daily = o.getJSONObject("daily")
            val w = Weather(
                temp = cur.getDouble("temperature_2m").toInt(),
                max = daily.getJSONArray("temperature_2m_max").getDouble(0).toInt(),
                min = daily.getJSONArray("temperature_2m_min").getDouble(0).toInt(),
                code = cur.getInt("weather_code"),
                time = System.currentTimeMillis(),
            )
            prefs.edit().putString(
                "weather",
                JSONObject().put("temp", w.temp).put("max", w.max).put("min", w.min).put("code", w.code).put("time", w.time).toString(),
            ).apply()
            w
        }.getOrNull() ?: cached
    }

    private fun parse(o: JSONObject) = Weather(o.getInt("temp"), o.getInt("max"), o.getInt("min"), o.getInt("code"), o.getLong("time"))

    /** Previsão por hora (próximas 24 h) e por dia (7 dias). Guarda por 30 minutos. */
    fun forecast(context: Context): Forecast? {
        val prefs = context.getSharedPreferences("today", Context.MODE_PRIVATE)
        val cached = prefs.getString("forecast", null)?.let { runCatching { Forecast.fromJson(JSONObject(it)) }.getOrNull() }
        if (cached != null && System.currentTimeMillis() - cached.time < 30 * 60_000) return cached
        val (lat, lon) = lastLocation(context) ?: return cached
        return runCatching {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&hourly=temperature_2m,weather_code,precipitation_probability" +
                    "&daily=temperature_2m_max,temperature_2m_min,weather_code,precipitation_probability_max,sunrise,sunset" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code" +
                    "&timezone=auto&forecast_days=7"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 6000 }
            val o = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val cur = o.getJSONObject("current")
            val h = o.getJSONObject("hourly")
            val ht = h.getJSONArray("time"); val htemp = h.getJSONArray("temperature_2m"); val hcode = h.getJSONArray("weather_code")
            val hrain = h.optJSONArray("precipitation_probability")
            // Começa na hora atual (os horários vêm no fuso local)
            val nowKey = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH", java.util.Locale.US).format(java.util.Date())
            var start = 0
            for (i in 0 until ht.length()) if (ht.getString(i).startsWith(nowKey)) { start = i; break }
            val hours = (start until minOf(start + 24, ht.length())).map { i ->
                Forecast.Hour(ht.getString(i).substringAfter("T").take(2).toInt(), htemp.getDouble(i).roundToInt(), hcode.getInt(i), hrain?.optInt(i, 0) ?: 0)
            }
            val d = o.getJSONObject("daily")
            val dt = d.getJSONArray("time")
            val days = (0 until dt.length()).map { i ->
                Forecast.Day(
                    dt.getString(i), d.getJSONArray("temperature_2m_max").getDouble(i).roundToInt(),
                    d.getJSONArray("temperature_2m_min").getDouble(i).roundToInt(), d.getJSONArray("weather_code").getInt(i),
                    d.optJSONArray("precipitation_probability_max")?.optInt(i, 0) ?: 0,
                )
            }
            val f = Forecast(
                temp = cur.getDouble("temperature_2m").roundToInt(),
                feels = cur.optDouble("apparent_temperature", cur.getDouble("temperature_2m")).roundToInt(),
                humidity = cur.optInt("relative_humidity_2m", 0),
                wind = cur.optDouble("wind_speed_10m", 0.0).roundToInt(),
                code = cur.getInt("weather_code"),
                sunrise = d.optJSONArray("sunrise")?.optString(0)?.substringAfter("T") ?: "",
                sunset = d.optJSONArray("sunset")?.optString(0)?.substringAfter("T") ?: "",
                hours = hours, days = days, time = System.currentTimeMillis(),
            )
            prefs.edit().putString("forecast", f.toJson().toString()).apply()
            f
        }.getOrNull() ?: cached
    }
}

/** Previsão completa (widgets de clima por hora / semana / detalhes). */
data class Forecast(
    val temp: Int, val feels: Int, val humidity: Int, val wind: Int, val code: Int,
    val sunrise: String, val sunset: String,
    val hours: List<Hour>, val days: List<Day>, val time: Long,
) {
    data class Hour(val hour: Int, val temp: Int, val code: Int, val rain: Int)
    data class Day(val date: String, val max: Int, val min: Int, val code: Int, val rain: Int)

    fun toJson(): JSONObject = JSONObject()
        .put("temp", temp).put("feels", feels).put("hum", humidity).put("wind", wind).put("code", code)
        .put("sr", sunrise).put("ss", sunset).put("time", time)
        .put("hours", org.json.JSONArray().apply { hours.forEach { put(JSONObject().put("h", it.hour).put("t", it.temp).put("c", it.code).put("r", it.rain)) } })
        .put("days", org.json.JSONArray().apply { days.forEach { put(JSONObject().put("d", it.date).put("x", it.max).put("n", it.min).put("c", it.code).put("r", it.rain)) } })

    companion object {
        fun emoji(code: Int) = Weather(0, 0, 0, code, 0).emoji
        fun fromJson(o: JSONObject): Forecast {
            val ha = o.getJSONArray("hours"); val da = o.getJSONArray("days")
            return Forecast(
                o.getInt("temp"), o.getInt("feels"), o.getInt("hum"), o.getInt("wind"), o.getInt("code"),
                o.getString("sr"), o.getString("ss"),
                (0 until ha.length()).map { ha.getJSONObject(it).let { j -> Hour(j.getInt("h"), j.getInt("t"), j.getInt("c"), j.getInt("r")) } },
                (0 until da.length()).map { da.getJSONObject(it).let { j -> Day(j.getString("d"), j.getInt("x"), j.getInt("n"), j.getInt("c"), j.getInt("r")) } },
                o.getLong("time"),
            )
        }
    }
}

data class CalendarEvent(val id: Long, val title: String, val begin: Long, val end: Long, val allDay: Boolean, val color: Int, val location: String = "")

object Agenda {
    fun upcoming(context: Context): List<CalendarEvent> {
        if (!context.granted(Manifest.permission.READ_CALENDAR)) return emptyList()
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now - 3_600_000)
            ContentUris.appendId(it, now + 2 * 86_400_000L)
        }.build()
        val out = mutableListOf<CalendarEvent>()
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    CalendarContract.Instances.EVENT_ID,
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY,
                    CalendarContract.Instances.DISPLAY_COLOR,
                    CalendarContract.Instances.EVENT_LOCATION,
                ),
                null, null, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext() && out.size < 6) {
                    val end = c.getLong(3)
                    if (end < now) continue
                    out += CalendarEvent(c.getLong(0), c.getString(1) ?: "(sem título)", c.getLong(2), end, c.getInt(4) == 1, c.getInt(5), c.getString(6) ?: "")
                }
            }
        }
        return out
    }

    fun open(context: Context, id: Long) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

data class Reminder(val id: String, val text: String, val done: Boolean)

class Reminders(context: Context) {
    private val prefs = context.getSharedPreferences("today", Context.MODE_PRIVATE)

    fun all(): List<Reminder> = runCatching {
        val a = JSONArray(prefs.getString("reminders", "[]") ?: "[]")
        (0 until a.length()).map { i -> a.getJSONObject(i).let { Reminder(it.getString("id"), it.getString("t"), it.optBoolean("d")) } }
    }.getOrDefault(emptyList())

    private fun save(list: List<Reminder>) {
        prefs.edit().putString("reminders", JSONArray().apply {
            list.forEach { put(JSONObject().put("id", it.id).put("t", it.text).put("d", it.done)) }
        }.toString()).apply()
    }

    fun add(text: String): List<Reminder> = (all() + Reminder(UUID.randomUUID().toString(), text, false)).also(::save)
    fun toggle(id: String): List<Reminder> = all().map { if (it.id == id) it.copy(done = !it.done) else it }.also(::save)
    fun remove(id: String): List<Reminder> = all().filterNot { it.id == id }.also(::save)
}
