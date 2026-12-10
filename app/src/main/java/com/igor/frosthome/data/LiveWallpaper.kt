package com.igor.frosthome.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Paisagem do papel de parede vivo. */
enum class Scene(val label: String) { Mountains("Montanhas"), Hills("Colinas"), Dunes("Dunas"), Sea("Mar") }

/** Tempo simplificado para o desenho. */
enum class Sky { Clear, Clouds, Rain, Storm, Fog, Snow }

/**
 * Papel de parede vivo minimalista: céu, sol/lua, nuvens e uma paisagem em camadas,
 * desenhados na hora conforme o horário e o clima, e aplicados como papel de parede do sistema
 * (assim o vidro da launcher e a tela de bloqueio combinam com ele).
 */
object LiveWallpaper {

    private val KEYS = arrayOf(
        floatArrayOf(0f) to intArrayOf(0x0B1026, 0x1B2550),
        floatArrayOf(5f) to intArrayOf(0x1A1F45, 0x3D3A6B),
        floatArrayOf(6f) to intArrayOf(0x3B4A8C, 0xF2A07B),
        floatArrayOf(7.5f) to intArrayOf(0x6FA8DC, 0xFFD6A5),
        floatArrayOf(10f) to intArrayOf(0x4F9BE8, 0xBFE3FF),
        floatArrayOf(15f) to intArrayOf(0x3F8EE0, 0xC8E6FF),
        floatArrayOf(17.5f) to intArrayOf(0x5C7FCB, 0xFFC48A),
        floatArrayOf(18.5f) to intArrayOf(0x4B3F86, 0xFF8C6B),
        floatArrayOf(19.5f) to intArrayOf(0x232657, 0x7A4A7E),
        floatArrayOf(21f) to intArrayOf(0x0E1433, 0x26305E),
        floatArrayOf(24f) to intArrayOf(0x0B1026, 0x1B2550),
    )

    fun skyFromCode(code: Int?): Sky = when (code) {
        null, 0, 1 -> Sky.Clear
        2, 3 -> Sky.Clouds
        45, 48 -> Sky.Fog
        in 51..67, in 80..82 -> Sky.Rain
        in 71..77, 85, 86 -> Sky.Snow
        in 95..99 -> Sky.Storm
        else -> Sky.Clear
    }

    // ---------------- cores ----------------
    private fun mix(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        fun ch(sh: Int) = (((a shr sh) and 0xFF) + ((((b shr sh) and 0xFF) - ((a shr sh) and 0xFF)) * k)).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
    private fun alpha(c: Int, a: Float) = (((a.coerceIn(0f, 1f) * 255).toInt()) shl 24) or (c and 0xFFFFFF)

    /** Cores do céu (topo, horizonte) para a hora e o tempo — usado também no widget de saudação. */
    fun skyFor(hour: Float, sky: Sky): Pair<Int, Int> {
        val night = hour < 5.5f || hour > 19.8f
        val (t, b) = skyColors(hour)
        return weatherize(t, sky, night) to weatherize(b, sky, night)
    }

    private fun skyColors(hour: Float): Pair<Int, Int> {
        for (i in 0 until KEYS.size - 1) {
            val h0 = KEYS[i].first[0]; val h1 = KEYS[i + 1].first[0]
            if (hour in h0..h1) {
                var t = (hour - h0) / (h1 - h0)
                t = t * t * (3 - 2 * t)
                return mix(KEYS[i].second[0], KEYS[i + 1].second[0], t) to mix(KEYS[i].second[1], KEYS[i + 1].second[1], t)
            }
        }
        return KEYS[0].second[0] to KEYS[0].second[1]
    }

    private fun weatherize(c: Int, w: Sky, night: Boolean): Int {
        val gray = if (night) 0x282C38 else 0x969EAA
        val k = when (w) { Sky.Clear -> 0f; Sky.Clouds -> 0.35f; Sky.Rain -> 0.55f; Sky.Storm -> 0.7f; Sky.Fog -> 0.45f; Sky.Snow -> 0.4f }
        var r = mix(c, gray, k)
        if (w == Sky.Storm) r = mix(r, 0x000000, 0.3f)
        return r
    }

    /** Desenha a paisagem. [hour] 0..24 (com fração). */
    fun render(w: Int, h: Int, hour: Float, sky: Sky, scene: Scene, seed: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rnd = Random(seed)
        val W = w.toFloat(); val H = h.toFloat()
        val night = hour < 5.5f || hour > 19.8f
        val (t0, b0) = skyColors(hour)
        val top = weatherize(t0, sky, night)
        val bot = weatherize(b0, sky, night)
        val horizon = H * 0.64f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Céu
        p.shader = LinearGradient(0f, 0f, 0f, horizon, top, bot, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W, H, p)
        p.shader = null
        fun skyAt(y: Float) = mix(top, bot, (y / horizon).coerceIn(0f, 1f))

        // Estrelas
        if (night && (sky == Sky.Clear || sky == Sky.Clouds)) {
            val n = if (sky == Sky.Clear) 110 else 35
            val sr = Random(seed * 31 + 7)
            repeat(n) {
                val x = sr.nextFloat() * W; val y = sr.nextFloat() * horizon * 0.8f
                val r = if (sr.nextFloat() < 0.8f) W / 540f else W / 340f
                p.color = alpha(Color.WHITE, 0.35f + sr.nextFloat() * 0.55f)
                c.drawCircle(x, y, r, p)
            }
        }

        // Sol ou lua
        val sunX: Float; val sunY: Float; val sunCol: Int; val sunA: Float
        if (!night) {
            val pr = (hour - 5.5f) / (19.8f - 5.5f)
            sunX = W * (0.15f + 0.7f * pr)
            sunY = horizon - sin(pr * PI).toFloat() * H * 0.42f + H * 0.017f
            val warm = 1f - sin(pr * PI).toFloat()
            sunCol = mix(0xFFFAEB, 0xFFAA6E, warm.pow(1.5f))
            sunA = when (sky) { Sky.Clear -> 1f; Sky.Clouds -> 0.47f; else -> 0.2f }
            val r = W * 0.075f
            p.shader = RadialGradient(sunX, sunY, r * 4.5f, alpha(sunCol, 0.45f * sunA), alpha(sunCol, 0f), Shader.TileMode.CLAMP)
            c.drawCircle(sunX, sunY, r * 4.5f, p); p.shader = null
            p.color = alpha(sunCol, sunA)
            c.drawCircle(sunX, sunY, r, p)
        } else {
            val hh = if (hour > 12) hour else hour + 24
            val pr = (hh - 19.8f) / (29.5f - 19.8f)
            sunX = W * (0.2f + 0.6f * pr)
            sunY = horizon - sin(pr * PI).toFloat() * H * 0.4f + H * 0.01f
            sunCol = 0xF0F2FF
            sunA = if (sky == Sky.Clear || sky == Sky.Clouds) 0.92f else 0.28f
            val r = W * 0.055f
            p.shader = RadialGradient(sunX, sunY, r * 4f, alpha(0xC8D2FF, 0.25f * sunA), alpha(0xC8D2FF, 0f), Shader.TileMode.CLAMP)
            c.drawCircle(sunX, sunY, r * 4f, p); p.shader = null
            // Lua crescente: círculo menos outro deslocado
            val moon = Path().apply { addCircle(sunX, sunY, r, Path.Direction.CW) }
            val cut = Path().apply { addCircle(sunX + r * 0.45f, sunY - r * 0.2f, r, Path.Direction.CW) }
            moon.op(cut, Path.Op.DIFFERENCE)
            p.color = alpha(sunCol, sunA)
            c.drawPath(moon, p)
        }

        // Nuvens (numa camada própria: as partes que se sobrepõem não ficam mais fortes)
        val nClouds = when (sky) { Sky.Clear -> 2; Sky.Clouds -> 6; Sky.Rain, Sky.Storm -> 8; Sky.Fog -> 3; Sky.Snow -> 6 }
        var cloudCol = if (!night) mix(0xFFFFFF, bot, 0.2f) else mix(0x7882AA, top, 0.4f)
        if (sky == Sky.Rain || sky == Sky.Storm) cloudCol = mix(cloudCol, 0x5A5F6E, 0.5f)
        val cloudA = when (sky) { Sky.Clear -> 0.45f; Sky.Clouds -> 0.7f; Sky.Rain -> 0.75f; Sky.Storm -> 0.8f; Sky.Fog -> 0.5f; Sky.Snow -> 0.7f }
        val cr = Random(seed * 17 + 3)
        c.saveLayerAlpha(0f, 0f, W, H, (cloudA * 255).toInt())
        p.color = cloudCol or (0xFF shl 24)
        repeat(nClouds) {
            val cx = cr.nextFloat() * W * 1.2f - W * 0.1f
            val cy = H * (0.06f + cr.nextFloat() * 0.42f)
            val s = W * (0.08f + cr.nextFloat() * 0.10f)
            val l1 = s * (3 + cr.nextFloat() * 3)
            c.drawRoundRect(RectF(cx - l1 / 2, cy, cx + l1 / 2, cy + s * 0.55f), s * 0.27f, s * 0.27f, p)
            val l2 = l1 * (0.45f + cr.nextFloat() * 0.3f)
            val off = (cr.nextFloat() - 0.5f) * l1 * 0.4f
            c.drawRoundRect(RectF(cx + off - l2 / 2, cy - s * 0.42f, cx + off + l2 / 2, cy + s * 0.2f), s * 0.31f, s * 0.31f, p)
        }
        c.restore()

        val dark = if (night) 0x0C0E1C else mix(top, 0x14182D, 0.75f)

        // Mar
        if (scene == Scene.Sea) {
            p.shader = LinearGradient(0f, horizon, 0f, H, mix(mix(bot, top, 0.4f), dark, 0.2f), mix(mix(bot, top, 0.4f), dark, 0.8f), Shader.TileMode.CLAMP)
            c.drawRect(0f, horizon, W, H, p); p.shader = null
            // Reflexo do sol/lua na água
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = H / 600f
            val rr = Random(seed * 5 + 1)
            for (k in 0 until 34) {
                val y = horizon + 4 + k * k * (H / 4200f)
                if (y > H) break
                val half = (W / 60f + k * W / 220f) * (0.5f + rr.nextFloat() * 0.6f) / 2f
                p.color = alpha(sunCol, sunA * 0.4f * (1f - k / 34f))
                c.drawLine(sunX - half, y, sunX + half, y, p)
            }
            // Ilha ao longe
            val island = Path().apply {
                moveTo(0f, horizon + 1)
                for (i in 0..60) {
                    val x = W * i / 60f
                    val cx = W * 0.72f; val iw = W * 0.2f
                    lineTo(x, horizon - max(0f, 1f - ((x - cx) / iw).let { it * it }) * H * 0.035f)
                }
                lineTo(W, horizon + 1); close()
            }
            p.color = mix(bot, dark, 0.45f)
            c.drawPath(island, p)
        } else {
            // Camadas da paisagem (as de trás mais claras: profundidade)
            val n = 4
            val lr = Random(seed * 13 + 5)
            for (layer in 0 until n) {
                val t = (layer + 1f) / n
                p.color = mix(bot, dark, 0.25f + 0.75f * t.pow(1.1f))
                val base = horizon + (H - horizon) * 0.12f * layer
                val steps = 90
                val path = Path().apply { moveTo(0f, H) }
                when (scene) {
                    Scene.Mountains -> {
                        val peaks = List(3 + layer) { lr.nextFloat() * W to (0.10f + lr.nextFloat() * 0.16f) * H * (1 - layer * 0.18f) }
                        for (i in 0..steps) {
                            val x = W * i / steps
                            var y = base
                            for ((px, ph) in peaks) y = min(y, base - ph * max(0f, 1 - abs(x - px) / (ph * 1.25f)))
                            path.lineTo(x, y)
                        }
                    }
                    Scene.Hills -> {
                        val ph = lr.nextFloat() * 6; val amp = H * (0.045f - layer * 0.006f); val f = 1.2f + layer * 0.6f
                        for (i in 0..steps) {
                            val x = W * i / steps
                            val u = x / W * PI.toFloat()
                            path.lineTo(x, base - amp * (1 + sin(u * f + ph) * 0.8f + 0.3f * sin(u * f * 2.3f + ph * 2)))
                        }
                    }
                    Scene.Dunes -> {
                        val ph = lr.nextFloat(); val amp = H * (0.05f - layer * 0.007f)
                        for (i in 0..steps) {
                            val x = W * i / steps
                            val u = ((x / W * (1.3f + layer * 0.5f) + ph) % 1f)
                            val s = sin(u * PI).toFloat().coerceAtLeast(0f).pow(if (u < 0.6f) 0.6f else 2.2f)
                            path.lineTo(x, base - amp * s)
                        }
                    }
                    Scene.Sea -> Unit
                }
                path.lineTo(W, H); path.close()
                c.drawPath(path, p)
            }
        }

        // Chuva, neve e neblina
        val fx = Random(seed * 7 + 11)
        when (sky) {
            Sky.Rain, Sky.Storm -> {
                p.strokeWidth = W / 540f
                p.color = alpha(0xDCE6FF, 0.18f)
                repeat(140) {
                    val x = fx.nextFloat() * W; val y = fx.nextFloat() * H; val l = H * (0.012f + fx.nextFloat() * 0.014f)
                    c.drawLine(x, y, x - l * 0.25f, y + l, p)
                }
            }
            Sky.Snow -> {
                p.color = alpha(Color.WHITE, 0.75f)
                repeat(220) { c.drawCircle(fx.nextFloat() * W, fx.nextFloat() * H, W / 540f * (1 + fx.nextFloat() * 2.2f), p) }
            }
            Sky.Fog -> {
                for (i in 0 until 6) {
                    val y = horizon - H * 0.05f + i * H * 0.06f
                    p.shader = LinearGradient(0f, y - H * 0.03f, 0f, y + H * 0.08f,
                        intArrayOf(alpha(0xE6E8F0, 0f), alpha(0xE6E8F0, 0.22f), alpha(0xE6E8F0, 0f)), null, Shader.TileMode.CLAMP)
                    c.drawRect(0f, y - H * 0.03f, W, y + H * 0.08f, p)
                }
                p.shader = null
            }
            else -> Unit
        }
        return bmp
    }

    // ---------------- aplicar como papel de parede ----------------

    private fun prefs(c: Context) = c.getSharedPreferences("nimbus_live", Context.MODE_PRIVATE)

    fun nowHour(): Float = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f }

    /**
     * Atualiza o papel de parede se a cena mudou (a cada 15 minutos ou quando o tempo muda).
     * Retorna true se trocou.
     */
    suspend fun update(context: Context, s: Settings, force: Boolean = false): Boolean = withContext(Dispatchers.Default) {
        if (!s.liveWallpaper) return@withContext false
        val hour = nowHour()
        val sky = if (s.liveWeather) skyFromCode(runCatching { WeatherRepo.fetch(context)?.code }.getOrNull()) else Sky.Clear
        val bucket = (hour * 4).toInt() // 15 em 15 minutos
        val key = "${s.liveScene.name}|${s.liveSeed}|$bucket|${sky.name}|${s.liveLock}"
        if (!force && prefs(context).getString("key", null) == key) return@withContext false
        runCatching {
            val dm = context.resources.displayMetrics
            var w = dm.widthPixels; var h = dm.heightPixels
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.getSystemService(android.view.WindowManager::class.java)?.maximumWindowMetrics?.bounds?.let { w = it.width(); h = it.height() }
            }
            val bmp = render(min(w, h), max(w, h), bucket / 4f, sky, s.liveScene, s.liveSeed)
            val wm = WallpaperManager.getInstance(context)
            val flags = WallpaperManager.FLAG_SYSTEM or (if (s.liveLock) WallpaperManager.FLAG_LOCK else 0)
            wm.setBitmap(bmp, null, true, flags)
            prefs(context).edit().putString("key", key).apply()
            true
        }.getOrDefault(false)
    }

    /** Prévia pequena para os ajustes. */
    fun preview(s: Settings, hour: Float = nowHour(), sky: Sky = Sky.Clear): Bitmap =
        render(270, 585, hour, sky, s.liveScene, s.liveSeed)
}
