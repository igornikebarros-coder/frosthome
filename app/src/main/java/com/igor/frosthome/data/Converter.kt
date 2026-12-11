package com.igor.frosthome.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer

/**
 * Conversões na busca: "10 km em milhas", "70 kg em lb", "30 c em f", "15% de 230",
 * "100 usd em brl" (cotação da internet, guardada por 12 h).
 */
object Converter {
    data class Result(val from: String, val to: String)

    private data class U(val group: String, val factor: Double, val label: String)

    private val units: Map<String, U> = buildMap {
        fun add(names: List<String>, u: U) = names.forEach { put(it, u) }
        // comprimento (metro)
        add(listOf("km", "quilometro", "quilometros"), U("len", 1000.0, "km"))
        add(listOf("m", "metro", "metros"), U("len", 1.0, "m"))
        add(listOf("cm", "centimetro", "centimetros"), U("len", 0.01, "cm"))
        add(listOf("mm", "milimetro", "milimetros"), U("len", 0.001, "mm"))
        add(listOf("mi", "milha", "milhas", "mile", "miles"), U("len", 1609.344, "mi"))
        add(listOf("ft", "pe", "pes", "feet", "foot"), U("len", 0.3048, "ft"))
        add(listOf("in", "pol", "polegada", "polegadas", "inch", "inches"), U("len", 0.0254, "pol"))
        add(listOf("yd", "jarda", "jardas"), U("len", 0.9144, "yd"))
        // massa (kg)
        add(listOf("kg", "quilo", "quilos"), U("mass", 1.0, "kg"))
        add(listOf("g", "grama", "gramas"), U("mass", 0.001, "g"))
        add(listOf("mg"), U("mass", 1e-6, "mg"))
        add(listOf("t", "tonelada", "toneladas"), U("mass", 1000.0, "t"))
        add(listOf("lb", "lbs", "libra", "libras"), U("mass", 0.45359237, "lb"))
        add(listOf("oz", "onca", "oncas"), U("mass", 0.028349523, "oz"))
        // volume (litro)
        add(listOf("l", "litro", "litros"), U("vol", 1.0, "L"))
        add(listOf("ml"), U("vol", 0.001, "mL"))
        add(listOf("gal", "galao", "galoes", "gallon"), U("vol", 3.785411784, "gal"))
        add(listOf("xicara", "xicaras", "cup", "cups"), U("vol", 0.24, "xícara"))
        // velocidade (m/s)
        add(listOf("km/h", "kmh", "kph"), U("spd", 1 / 3.6, "km/h"))
        add(listOf("mph"), U("spd", 0.44704, "mph"))
        add(listOf("m/s"), U("spd", 1.0, "m/s"))
        add(listOf("no", "nos", "knot", "knots"), U("spd", 0.514444, "nós"))
        // dados (byte)
        add(listOf("b", "byte", "bytes"), U("data", 1.0, "B"))
        add(listOf("kb"), U("data", 1024.0, "KB"))
        add(listOf("mb"), U("data", 1024.0 * 1024, "MB"))
        add(listOf("gb"), U("data", 1024.0 * 1024 * 1024, "GB"))
        add(listOf("tb"), U("data", 1024.0 * 1024 * 1024 * 1024, "TB"))
        // tempo (segundo)
        add(listOf("s", "seg", "segundo", "segundos"), U("time", 1.0, "s"))
        add(listOf("min", "minuto", "minutos"), U("time", 60.0, "min"))
        add(listOf("h", "hora", "horas"), U("time", 3600.0, "h"))
        add(listOf("dia", "dias", "d"), U("time", 86400.0, "dias"))
        add(listOf("semana", "semanas"), U("time", 604800.0, "semanas"))
        add(listOf("ano", "anos"), U("time", 31557600.0, "anos"))
        // temperatura (tratada à parte)
        add(listOf("c", "°c", "celsius"), U("temp", 0.0, "°C"))
        add(listOf("f", "°f", "fahrenheit"), U("temp", 1.0, "°F"))
        add(listOf("k", "kelvin"), U("temp", 2.0, "K"))
    }

    private val currencies = setOf(
        "usd", "brl", "eur", "gbp", "jpy", "ars", "clp", "cad", "aud", "chf", "cny", "mxn", "pyg", "uyu", "cop", "pen", "btc",
    )
    private val currencyAlias = mapOf(
        "dolar" to "usd", "dolares" to "usd", "real" to "brl", "reais" to "brl", "euro" to "eur", "euros" to "eur",
        "libra esterlina" to "gbp", "iene" to "jpy", "peso argentino" to "ars",
    )

    private fun norm(s: String) = Normalizer.normalize(s.lowercase().trim(), Normalizer.Form.NFD).replace("\\p{M}+".toRegex(), "")

    private val pattern = Regex("""^([\d.,]+)\s*([a-z°/]+(?: [a-z]+)?)\s+(?:em|para|pra|to|in|->|=)\s+([a-z°/]+(?: [a-z]+)?)$""")
    private val percent = Regex("""^([\d.,]+)\s*%\s*(?:de|of)\s*([\d.,]+)$""")

    private fun num(s: String): Double? {
        // "1.234,5" -> 1234.5 ; "1,5" -> 1.5 ; "1.5" -> 1.5
        val t = if (s.contains(',')) s.replace(".", "").replace(',', '.') else s
        return t.toDoubleOrNull()
    }

    private fun fmt(v: Double) = Calculator.format(Math.round(v * 10000.0) / 10000.0)

    /** Conversão que não precisa de internet (null se não for uma conversão). */
    fun convert(query: String): Result? {
        val q = norm(query)
        percent.matchEntire(q)?.let { m ->
            val p = num(m.groupValues[1]) ?: return null
            val n = num(m.groupValues[2]) ?: return null
            return Result(query.trim(), fmt(p / 100 * n))
        }
        val m = pattern.matchEntire(q) ?: return null
        val v = num(m.groupValues[1]) ?: return null
        val a = units[m.groupValues[2]] ?: return null
        val b = units[m.groupValues[3]] ?: return null
        if (a.group != b.group) return null
        val out = if (a.group == "temp") {
            val c = when (a.factor) { 0.0 -> v; 1.0 -> (v - 32) * 5 / 9; else -> v - 273.15 }
            when (b.factor) { 0.0 -> c; 1.0 -> c * 9 / 5 + 32; else -> c + 273.15 }
        } else v * a.factor / b.factor
        return Result("${fmt(v)} ${a.label}", "${fmt(out)} ${b.label}")
    }

    /** Moedas: devolve (valor, de, para) se a busca for de moeda. */
    fun currencyQuery(query: String): Triple<Double, String, String>? {
        val q = norm(query)
        val m = pattern.matchEntire(q) ?: return null
        val v = num(m.groupValues[1]) ?: return null
        fun code(x: String) = currencyAlias[x] ?: x.takeIf { it in currencies }
        val a = code(m.groupValues[2]) ?: return null
        val b = code(m.groupValues[3]) ?: return null
        return Triple(v, a, b)
    }

    /** Cotação (rede). Guarda por 12 horas. */
    fun currency(context: Context, value: Double, from: String, to: String): Result? = runCatching {
        val prefs = context.getSharedPreferences("fx", Context.MODE_PRIVATE)
        val cached = prefs.getString("rates", null)
        val fresh = System.currentTimeMillis() - prefs.getLong("time", 0) < 12 * 3600_000L
        val json = if (cached != null && fresh) cached else {
            val conn = (URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000; readTimeout = 5000
            }
            conn.inputStream.bufferedReader().use { it.readText() }.also {
                prefs.edit().putString("rates", it).putLong("time", System.currentTimeMillis()).apply()
            }
        }
        val rates = JSONObject(json).getJSONObject("rates")
        val ra = rates.getDouble(from.uppercase())
        val rb = rates.getDouble(to.uppercase())
        Result("${fmt(value)} ${from.uppercase()}", "${fmt(value / ra * rb)} ${to.uppercase()}")
    }.getOrNull()
}
