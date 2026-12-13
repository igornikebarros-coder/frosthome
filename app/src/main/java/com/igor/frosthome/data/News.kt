package com.igor.frosthome.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

/** Uma notícia da página Hoje. */
data class NewsItem(val title: String, val link: String, val source: String, val time: Long, val image: String?)

/** Site de notícias (feed RSS). */
data class NewsSource(val name: String, val url: String)

/**
 * Notícias dos sites que o usuário escolhe (como o Discover do Google), lidas pelo feed RSS de
 * cada site. Guardadas por 30 minutos para não gastar internet/bateria.
 */
object News {
    val presets = listOf(
        NewsSource("g1", "https://g1.globo.com/rss/g1/"),
        NewsSource("g1 Tecnologia", "https://g1.globo.com/rss/g1/tecnologia/"),
        NewsSource("UOL", "https://rss.uol.com.br/feed/noticias.xml"),
        NewsSource("Folha", "https://feeds.folha.uol.com.br/emcimadahora/rss091.xml"),
        NewsSource("CNN Brasil", "https://www.cnnbrasil.com.br/feed/"),
        NewsSource("BBC Brasil", "https://feeds.bbci.co.uk/portuguese/rss.xml"),
        NewsSource("Tecnoblog", "https://tecnoblog.net/feed/"),
        NewsSource("Tecmundo", "https://rss.tecmundo.com.br/feed"),
        NewsSource("Olhar Digital", "https://olhardigital.com.br/feed/"),
        NewsSource("Canaltech", "https://feeds2.feedburner.com/canaltechbr"),
        NewsSource("ge", "https://ge.globo.com/rss/ge/"),
        NewsSource("The Verge", "https://www.theverge.com/rss/index.xml"),
        NewsSource("Android Authority", "https://www.androidauthority.com/feed/"),
    )

    /** Fontes padrão quando o usuário ainda não escolheu nenhuma. */
    val defaults = listOf("https://g1.globo.com/rss/g1/", "https://tecnoblog.net/feed/", "https://feeds.bbci.co.uk/portuguese/rss.xml")

    fun nameFor(url: String): String = presets.firstOrNull { it.url == url }?.name
        ?: runCatching { URL(url).host.removePrefix("www.").removePrefix("feeds.").removePrefix("rss.") }.getOrDefault(url)

    fun isWebLink(value: String): Boolean = secureUrl(value) != null

    private fun secureUrl(value: String): URL? = runCatching {
        URL(value).takeIf { it.protocol.equals("https", ignoreCase = true) && it.host.isNotBlank() && it.userInfo == null }
    }.getOrNull()

    private fun readWebBytes(raw: String, limit: Int): ByteArray? {
        var url = secureUrl(raw) ?: return null
        repeat(4) {
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Nimbus")
            }
            try {
                val status = conn.responseCode
                if (status in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location") ?: return null
                    url = secureUrl(URL(url, location).toExternalForm()) ?: return null
                } else {
                    if (status != 200 || conn.contentLengthLong > limit) return null
                    conn.inputStream.use { input ->
                        val bytes = ByteArrayOutputStream()
                        val chunk = ByteArray(8192)
                        while (true) {
                            val n = input.read(chunk)
                            if (n < 0) return bytes.toByteArray()
                            if (bytes.size() + n > limit) return null
                            bytes.write(chunk, 0, n)
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    private val images = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun load(context: Context, sources: List<String>, force: Boolean = false): List<NewsItem> {
        val urls = sources.ifEmpty { defaults }.filter(::isWebLink).distinct().take(15)
        val prefs = context.getSharedPreferences("news", Context.MODE_PRIVATE)
        val key = urls.joinToString("|")
        val cached = prefs.getString("items", null)?.takeIf { prefs.getString("key", "") == key }?.let { parseCache(it) }
        if (!force && cached != null && System.currentTimeMillis() - prefs.getLong("time", 0) < 30 * 60_000L) return cached
        val all = urls.flatMap { u -> runCatching { fetch(u) }.getOrDefault(emptyList()) }
        if (all.isEmpty()) return cached ?: emptyList()
        // Mistura as fontes: mais novas primeiro, no máximo 8 de cada site
        val list = all.groupBy { it.source }.values.flatMap { it.sortedByDescending { n -> n.time }.take(8) }
            .sortedByDescending { it.time }.take(30)
        prefs.edit().putString("items", toCache(list)).putString("key", key).putLong("time", System.currentTimeMillis()).apply()
        return list
    }

    private fun fetch(url: String): List<NewsItem> {
        val bytes = readWebBytes(url, 2 * 1024 * 1024) ?: return emptyList()
        val source = nameFor(url)
        bytes.inputStream().use { input ->
            val p = Xml.newPullParser()
            p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            p.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            p.setInput(input, null)
            val out = mutableListOf<NewsItem>()
            var inItem = false
            var title = ""; var link = ""; var date = ""; var image: String? = null
            var tag = ""
            while (p.next() != XmlPullParser.END_DOCUMENT) {
                when (p.eventType) {
                    XmlPullParser.START_TAG -> {
                        tag = p.name.lowercase()
                        if (tag == "item" || tag == "entry") { inItem = true; title = ""; link = ""; date = ""; image = null }
                        if (inItem) {
                            when (tag) {
                                // Atom: <link href="...">
                                "link" -> p.getAttributeValue(null, "href")?.let { if (link.isEmpty()) link = it }
                                "media:content", "media:thumbnail" -> p.getAttributeValue(null, "url")?.let { if (image == null) image = it }
                                "enclosure" -> if ((p.getAttributeValue(null, "type") ?: "image").startsWith("image")) {
                                    p.getAttributeValue(null, "url")?.let { if (image == null) image = it }
                                }
                            }
                        }
                    }
                    XmlPullParser.TEXT, XmlPullParser.CDSECT -> if (inItem) {
                        val t = p.text ?: ""
                        when (tag) {
                            "title" -> title += t
                            "link" -> if (t.isNotBlank()) link = t.trim()
                            "pubdate", "published", "updated", "dc:date" -> if (date.isEmpty()) date = t.trim()
                            "description", "content:encoded", "summary" -> if (image == null) {
                                Regex("""<img[^>]+src=["']([^"']+)["']""").find(t)?.let { image = it.groupValues[1] }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val n = p.name.lowercase()
                        if ((n == "item" || n == "entry") && inItem) {
                            inItem = false
                            val clean = android.text.Html.fromHtml(title.trim(), android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
                            if (clean.isNotEmpty() && isWebLink(link)) out += NewsItem(clean.take(300), link, source, parseDate(date), image?.takeIf(::isWebLink))
                        }
                        tag = ""
                    }
                }
                if (out.size >= 15) break
            }
            return out
        }
    }

    private val formats = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm:ss zzz", "EEE, d MMM yyyy HH:mm:ss Z",
        "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ss'Z'",
    )

    private fun parseDate(s: String): Long {
        if (s.isBlank()) return 0L
        for (f in formats) runCatching { return SimpleDateFormat(f, Locale.US).parse(s)!!.time }
        return 0L
    }

    /** Miniatura da notícia (baixada uma vez e guardada na memória). */
    fun image(url: String): Bitmap? {
        images.get(url)?.let { return it }
        return runCatching {
            val bytes = readWebBytes(url, 4 * 1024 * 1024) ?: return null
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
            var sample = 1
            if (o.outWidth <= 0 || o.outHeight <= 0) return null
            while (maxOf(o.outWidth, o.outHeight) / sample > 1400) sample *= 2
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()?.also { images.put(url, it) }
    }

    private fun toCache(list: List<NewsItem>): String = JSONArray().apply {
        list.forEach { put(JSONObject().put("t", it.title).put("l", it.link).put("s", it.source).put("d", it.time).put("i", it.image ?: "")) }
    }.toString()

    private fun parseCache(s: String): List<NewsItem>? = runCatching {
        val a = JSONArray(s)
        (0 until a.length()).map { i ->
            a.getJSONObject(i).let { NewsItem(it.getString("t"), it.getString("l"), it.getString("s"), it.getLong("d"), it.getString("i").ifEmpty { null }) }
        }
    }.getOrNull()
}
