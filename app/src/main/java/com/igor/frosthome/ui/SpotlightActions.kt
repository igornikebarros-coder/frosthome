package com.igor.frosthome.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import com.igor.frosthome.data.Contacts
import com.igor.frosthome.system.SystemActions
import java.text.Normalizer

/**
 * Ações que a busca entende em português:
 * "ligar para Ana", "mensagem para Ana", "alarme 7h30", "timer 10 min", "lanterna",
 * "rota para shopping", "lembrete comprar pão", "pesquisar receita de bolo".
 */
object SpotlightActions {
    class Action(val icon: Glyph, val title: String, val subtitle: String?, val run: (Context) -> Unit)

    private fun norm(s: String) = Normalizer.normalize(s.lowercase().trim(), Normalizer.Form.NFD).replace("\\p{M}+".toRegex(), "")

    private fun Context.go(i: Intent) = runCatching { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    private val alarm = Regex("""^(?:alarme|despertador|acordar)(?: as| às| para| pra)?\s*(\d{1,2})(?:[:h](\d{2})?)?\s*(?:h|horas)?$""")
    private val timer = Regex("""^(?:timer|temporizador|cronometro|contar)\s*(?:de\s*)?(\d+)\s*(s|seg|segundos?|min|minutos?|h|horas?)?$""")

    /** Pode demorar (procura contatos): chamar fora da thread principal. */
    fun parse(context: Context, query: String): List<Action> {
        val raw = query.trim()
        val q = norm(raw)
        if (q.length < 3) return emptyList()
        val out = mutableListOf<Action>()

        alarm.matchEntire(q)?.let { m ->
            val h = m.groupValues[1].toInt().coerceIn(0, 23)
            val min = m.groupValues[2].ifEmpty { "0" }.toInt().coerceIn(0, 59)
            val label = "%02d:%02d".format(h, min)
            out += Action(Glyph.Alarm, "Criar alarme para $label", "No app Relógio") { c ->
                c.go(Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, h).putExtra(AlarmClock.EXTRA_MINUTES, min).putExtra(AlarmClock.EXTRA_SKIP_UI, false))
            }
        }
        timer.matchEntire(q)?.let { m ->
            val n = m.groupValues[1].toInt()
            val unit = m.groupValues[2]
            val secs = when {
                unit.startsWith("s") -> n
                unit.startsWith("h") -> n * 3600
                else -> n * 60
            }.coerceIn(1, 86_399)
            val label = when {
                secs % 3600 == 0 -> "${secs / 3600} h"
                secs % 60 == 0 -> "${secs / 60} min"
                else -> "$secs s"
            }
            out += Action(Glyph.Timer, "Timer de $label", "Começa agora") { c ->
                c.go(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, secs).putExtra(AlarmClock.EXTRA_SKIP_UI, true))
            }
        }
        if (q == "lanterna" || q == "flash" || q.startsWith("ligar lanterna") || q.startsWith("desligar lanterna")) {
            out += Action(Glyph.Flashlight, if (Torch.on) "Desligar a lanterna" else "Ligar a lanterna", null) { c -> Torch.toggle(c) }
        }
        fun after(vararg prefixes: String): String? {
            for (p in prefixes) if (q.startsWith("$p ")) return raw.substring(p.length).trim().ifEmpty { null }
            return null
        }
        after("ligar para", "ligar pra", "ligar", "telefonar para", "chamar")?.let { who ->
            if (norm(who) != "lanterna") Contacts.search(context, who).filter { it.phone != null }.take(3).forEach { ct ->
                out += Action(Glyph.Phone, "Ligar para ${ct.name}", ct.phone) { c -> c.go(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${ct.phone}"))) }
            }
        }
        after("mensagem para", "mensagem pra", "whatsapp", "zap", "msg")?.let { who ->
            Contacts.search(context, who).filter { it.phone != null }.take(3).forEach { ct ->
                val digits = ct.phone!!.filter { it.isDigit() }.let { if (it.length in 10..11) "55$it" else it }
                out += Action(Glyph.Message, "Mensagem para ${ct.name}", "WhatsApp") { c ->
                    if (!c.go(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))) c.go(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${ct.phone}")))
                }
            }
        }
        after("rota para", "rota pra", "ir para", "ir pra", "como chegar", "navegar para")?.let { place ->
            out += Action(Glyph.Route, "Rota para $place", "Abre no mapa") { c ->
                c.go(Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(place))))
                    || c.go(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place))))
            }
        }
        after("lembrete", "lembrar de", "me lembrar de", "anotar")?.let { text ->
            out += Action(Glyph.Check, "Criar lembrete", text) { c -> com.igor.frosthome.data.Reminders(c).add(text) }
        }
        after("pesquisar", "buscar", "google")?.let { text ->
            out += Action(Glyph.Search, "Pesquisar \"$text\"", "Na web") { c -> SystemActions.webSearch(c, text) }
        }
        return out
    }
}

/** Últimas buscas do Spotlight. */
object SearchHistory {
    private const val PREFS = "spot_hist"

    fun all(context: Context): List<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("list", "")!!.split('\n').filter { it.isNotBlank() }

    fun add(context: Context, q: String) {
        val t = q.trim()
        if (t.length < 2) return
        val list = (listOf(t) + all(context).filterNot { it.equals(t, true) }).take(8)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("list", list.joinToString("\n")).apply()
    }

    fun clear(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("list").apply()
}

/**
 * Busca nos atalhos dos apps ("nova conversa", "escanear", "nova nota"…). Os atalhos dos apps
 * são lidos uma vez e guardados por 10 minutos (ler de todos a cada letra seria lento).
 */
object ShortcutSearch {
    @Volatile private var cache: List<Pair<com.igor.frosthome.data.AppInfo, com.igor.frosthome.system.AppShortcut>> = emptyList()
    @Volatile private var cachedAt = 0L

    private fun norm(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace("\\p{M}+".toRegex(), "")

    fun search(
        context: Context,
        state: com.igor.frosthome.data.LauncherState,
        query: String,
    ): List<Pair<com.igor.frosthome.data.AppInfo, com.igor.frosthome.system.AppShortcut>> {
        if (!com.igor.frosthome.system.Shortcuts.available(context)) return emptyList()
        if (System.currentTimeMillis() - cachedAt > 10 * 60_000L || cache.isEmpty()) {
            cache = state.apps.values.filter { it.key !in state.hidden }.flatMap { app ->
                runCatching { com.igor.frosthome.system.Shortcuts.forApp(context, app) }.getOrDefault(emptyList()).map { app to it }
            }
            cachedAt = System.currentTimeMillis()
        }
        val q = norm(query)
        return cache.filter { (app, sc) -> norm(sc.label).contains(q) || (q.length >= 4 && norm(app.label).startsWith(q)) }.take(5)
    }
}
