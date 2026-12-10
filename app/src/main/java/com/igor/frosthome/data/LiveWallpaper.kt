package com.igor.frosthome.data

import android.app.WallpaperManager
import android.content.ComponentName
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
 * Papel de parede vivo minimalista: céu, sol/lua, nuvens e paisagem em camadas,
 * com cores vivas que seguem o horário e o clima.
 *
 * Desenhado em camadas ([Layers]) para poder ser animado (nuvens passando, estrelas piscando,
 * brilho do sol, água cintilando, chuva/neve caindo) pelo serviço de papel de parede animado,
 * ou "congelado" num bitmap estático.
 */
object LiveWallpaper {

    // Cores do céu por hora (topo, horizonte) — mais vivas
    private val KEYS = arrayOf(
        0f to intArrayOf(0x070B2A, 0x2A2370),
        5f to intArrayOf(0x1B1A4A, 0x5A3E8C),
        6f to intArrayOf(0x3A4FB8, 0xFF9A6B),
        7.5f to intArrayOf(0x4C9BFF, 0xFFD39A),
        10f to intArrayOf(0x2F8BFF, 0x9FDBFF),
        15f to intArrayOf(0x2A7FF5, 0xA8E0FF),
        17.5f to intArrayOf(0x4A6BE0, 0xFFB36B),
        18.5f to intArrayOf(0x5A3BA8, 0xFF6F61),
        19.5f to intArrayOf(0x2B2470, 0xC2508A),
        21f to intArrayOf(0x0E1240, 0x3A2F7A),
        24f to intArrayOf(0x070B2A, 0x2A2370),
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
    fun mix(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        fun ch(sh: Int) = (((a shr sh) and 0xFF) + ((((b shr sh) and 0xFF) - ((a shr sh) and 0xFF)) * k)).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
    fun alpha(c: Int, a: Float) = (((a.coerceIn(0f, 1f) * 255).toInt()) shl 24) or (c and 0xFFFFFF)

    private fun skyColors(hour: Float): Pair<Int, Int> {
        for (i in 0 until KEYS.size - 1) {
            val h0 = KEYS[i].first; val h1 = KEYS[i + 1].first
            if (hour in h0..h1) {
                var t = (hour - h0) / (h1 - h0)
                t = t * t * (3 - 2 * t)
                return mix(KEYS[i].second[0], KEYS[i + 1].second[0], t) to mix(KEYS[i].second[1], KEYS[i + 1].second[1], t)
            }
        }
        return KEYS[0].second[0] to KEYS[0].second[1]
    }

    private fun weatherize(c: Int, w: Sky, night: Boolean): Int {
        val gray = if (night) 0x262A3A else 0x8E99AE
        val k = when (w) { Sky.Clear -> 0f; Sky.Clouds -> 0.25f; Sky.Rain -> 0.48f; Sky.Storm -> 0.62f; Sky.Fog -> 0.42f; Sky.Snow -> 0.35f }
        var r = mix(c, gray, k)
        if (w == Sky.Storm) r = mix(r, 0x000000, 0.25f)
        return r
    }

    /** Cores do céu (topo, horizonte) para a hora e o tempo — usado também no widget de saudação. */
    fun skyFor(hour: Float, sky: Sky): Pair<Int, Int> {
        val night = isNight(hour)
        val (t, b) = skyColors(hour)
        return weatherize(t, sky, night) to weatherize(b, sky, night)
    }

    fun isNight(hour: Float) = hour < 5.5f || hour > 19.8f

    /** Cores da paisagem (camada do fundo → da frente) por cena, de dia. */
    private fun sceneColors(scene: Scene): Pair<Int, Int> = when (scene) {
        Scene.Mountains -> 0x7C86E0 to 0x232C66
        Scene.Hills -> 0x7FD39B to 0x1B5A47
        Scene.Dunes -> 0xFFB878 to 0xA0473A
        Scene.Sea -> 0x2E86C8 to 0x0B2A52
    }

    // ---------------- camadas ----------------

    class Cloud(val bmp: Bitmap, val x: Float, val y: Float, val speed: Float)
    class Star(val x: Float, val y: Float, val r: Float, val phase: Float)

    class Layers(
        val w: Int, val h: Int,
        val sky: Bitmap,          // céu (gradiente)
        val land: Bitmap,         // paisagem (transparente em cima)
        val clouds: List<Cloud>,
        val stars: List<Star>,
        val sunX: Float, val sunY: Float, val sunR: Float, val sunCol: Int, val sunA: Float, val moon: Boolean,
        val horizon: Float,
        val weather: Sky,
        val scene: Scene,
        val seed: Int,
        val night: Boolean,
    )

    fun build(w: Int, h: Int, hour: Float, sky: Sky, scene: Scene, seed: Int): Layers {
        val W = w.toFloat(); val H = h.toFloat()
        val night = isNight(hour)
        val (top, bot) = skyFor(hour, sky)
        val horizon = H * 0.64f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Céu
        val skyBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(skyBmp).apply {
            p.shader = LinearGradient(0f, 0f, 0f, horizon, top, bot, Shader.TileMode.CLAMP)
            drawRect(0f, 0f, W, H, p)
            p.shader = null
        }

        // Estrelas
        val stars = if (night && (sky == Sky.Clear || sky == Sky.Clouds)) {
            val sr = Random(seed * 31 + 7)
            List(if (sky == Sky.Clear) 130 else 40) {
                Star(sr.nextFloat() * W, sr.nextFloat() * horizon * 0.82f, W / 540f * (if (sr.nextFloat() < 0.8f) 1f else 1.7f), sr.nextFloat() * 6.28f)
            }
        } else emptyList()

        // Sol ou lua
        val sunX: Float; val sunY: Float; val sunCol: Int; val sunA: Float; val sunR: Float
        if (!night) {
            val pr = (hour - 5.5f) / (19.8f - 5.5f)
            sunX = W * (0.15f + 0.7f * pr)
            sunY = horizon - sin(pr * PI).toFloat() * H * 0.42f + H * 0.017f
            val warm = 1f - sin(pr * PI).toFloat()
            sunCol = mix(0xFFF6D8, 0xFF9A55, warm.pow(1.4f))
            sunA = when (sky) { Sky.Clear -> 1f; Sky.Clouds -> 0.55f; else -> 0.22f }
            sunR = W * 0.075f
        } else {
            val hh = if (hour > 12) hour else hour + 24
            val pr = (hh - 19.8f) / (29.5f - 19.8f)
            sunX = W * (0.2f + 0.6f * pr)
            sunY = horizon - sin(pr * PI).toFloat() * H * 0.4f + H * 0.01f
            sunCol = 0xF2F4FF
            sunA = if (sky == Sky.Clear || sky == Sky.Clouds) 0.95f else 0.3f
            sunR = W * 0.055f
        }

        // Nuvens (cada uma num bitmap próprio, para andarem)
        val nClouds = when (sky) { Sky.Clear -> 2; Sky.Clouds -> 6; Sky.Rain, Sky.Storm -> 8; Sky.Fog -> 3; Sky.Snow -> 6 }
        var cloudCol = if (!night) mix(0xFFFFFF, bot, 0.12f) else mix(0x7A84B8, top, 0.35f)
        if (sky == Sky.Rain || sky == Sky.Storm) cloudCol = mix(cloudCol, 0x5A5F6E, 0.45f)
        val cloudA = when (sky) { Sky.Clear -> 0.55f; Sky.Clouds -> 0.78f; Sky.Rain -> 0.8f; Sky.Storm -> 0.85f; Sky.Fog -> 0.55f; Sky.Snow -> 0.75f }
        val cr = Random(seed * 17 + 3)
        val clouds = List(nClouds) {
            val s = W * (0.08f + cr.nextFloat() * 0.10f)
            val l1 = s * (3 + cr.nextFloat() * 3)
            val l2 = l1 * (0.45f + cr.nextFloat() * 0.3f)
            val off = (cr.nextFloat() - 0.5f) * l1 * 0.4f
            val bw = (l1 + s).toInt().coerceAtLeast(2); val bh = (s * 1.2f).toInt().coerceAtLeast(2)
            val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.saveLayerAlpha(0f, 0f, bw.toFloat(), bh.toFloat(), (cloudA * 255).toInt())
            val cp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cloudCol or (0xFF shl 24) }
            val cx = bw / 2f; val cy = s * 0.5f
            c.drawRoundRect(RectF(cx - l1 / 2, cy, cx + l1 / 2, cy + s * 0.55f), s * 0.27f, s * 0.27f, cp)
            c.drawRoundRect(RectF(cx + off - l2 / 2, cy - s * 0.42f, cx + off + l2 / 2, cy + s * 0.2f), s * 0.31f, s * 0.31f, cp)
            c.restore()
            Cloud(bmp, cr.nextFloat() * W * 1.2f - W * 0.1f, H * (0.06f + cr.nextFloat() * 0.42f) - s * 0.5f, W * (0.004f + cr.nextFloat() * 0.008f))
        }

        // Paisagem
        val land = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val lc = Canvas(land)
        val (farC, nearC) = sceneColors(scene)
        val nightDark = 0x0A0C1E
        fun layerColor(t: Float): Int {
            var c = mix(farC, nearC, t)
            c = mix(c, bot, 0.35f * (1 - t))                 // perspectiva: o fundo puxa a cor do céu
            if (night) c = mix(c, nightDark, 0.62f)
            else if (hour < 7.5f || hour > 17.5f) c = mix(c, mix(bot, 0x2A1E4A, 0.4f), 0.35f) // amanhecer/entardecer
            return weatherize(c, sky, night)
        }
        if (scene == Scene.Sea) {
            p.shader = LinearGradient(0f, horizon, 0f, H, layerColor(0.2f), layerColor(1f), Shader.TileMode.CLAMP)
            lc.drawRect(0f, horizon, W, H, p); p.shader = null
            val island = Path().apply {
                moveTo(0f, horizon + 1)
                for (i in 0..60) {
                    val x = W * i / 60f
                    val cx = W * 0.72f; val iw = W * 0.2f
                    lineTo(x, horizon - max(0f, 1f - ((x - cx) / iw).let { it * it }) * H * 0.035f)
                }
                lineTo(W, horizon + 1); close()
            }
            p.color = layerColor(0.55f)
            lc.drawPath(island, p)
        } else {
            val n = 4
            val lr = Random(seed * 13 + 5)
            for (layer in 0 until n) {
                val t = (layer + 1f) / n
                p.color = layerColor(t)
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
                lc.drawPath(path, p)
            }
        }
        return Layers(w, h, skyBmp, land, clouds, stars, sunX, sunY, sunR, sunCol, sunA, night, horizon, sky, scene, seed, night)
    }

    /**
     * Desenha um quadro. [t] = segundos desde o início (anima); [par] = deslocamento horizontal
     * em px pela troca de página (as camadas de trás andam menos: profundidade).
     */
    fun draw(c: Canvas, L: Layers, t: Float, par: Float = 0f) {
        val W = L.w.toFloat(); val H = L.h.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c.drawBitmap(L.sky, 0f, 0f, p)

        // Estrelas piscando
        for (s in L.stars) {
            val a = 0.35f + 0.55f * ((sin(t * 1.6f + s.phase) + 1f) / 2f)
            p.color = alpha(Color.WHITE, a)
            c.drawCircle(s.x + par * 0.1f, s.y, s.r, p)
        }
        // Estrela cadente de vez em quando (noite limpa)
        if (L.night && L.weather == Sky.Clear) {
            val cycle = 14f
            val k = (t % cycle) / 1.1f
            if (k < 1f) {
                val r = Random((t / cycle).toInt() + L.seed)
                val sx = W * (0.2f + r.nextFloat() * 0.6f); val sy = L.horizon * (0.1f + r.nextFloat() * 0.3f)
                val ex = sx + W * 0.25f * k; val ey = sy + W * 0.12f * k
                p.strokeWidth = W / 400f; p.strokeCap = Paint.Cap.ROUND
                p.shader = LinearGradient(ex - W * 0.08f, ey - W * 0.04f, ex, ey, alpha(Color.WHITE, 0f), alpha(Color.WHITE, 0.9f * (1 - k)), Shader.TileMode.CLAMP)
                c.drawLine(ex - W * 0.08f, ey - W * 0.04f, ex, ey, p)
                p.shader = null
            }
        }

        // Sol / lua com brilho "respirando"
        val breath = 1f + 0.06f * sin(t * 0.9f)
        val sx = L.sunX + par * 0.15f
        val glowR = L.sunR * (if (L.moon) 4f else 4.6f) * breath
        p.shader = RadialGradient(sx, L.sunY, glowR, alpha(L.sunCol, (if (L.moon) 0.25f else 0.5f) * L.sunA), alpha(L.sunCol, 0f), Shader.TileMode.CLAMP)
        c.drawCircle(sx, L.sunY, glowR, p); p.shader = null
        p.color = alpha(L.sunCol, L.sunA)
        if (L.moon) {
            val moon = Path().apply { addCircle(sx, L.sunY, L.sunR, Path.Direction.CW) }
            val cut = Path().apply { addCircle(sx + L.sunR * 0.45f, L.sunY - L.sunR * 0.2f, L.sunR, Path.Direction.CW) }
            moon.op(cut, Path.Op.DIFFERENCE)
            c.drawPath(moon, p)
        } else c.drawCircle(sx, L.sunY, L.sunR, p)

        // Nuvens passando devagar
        for (cl in L.clouds) {
            val span = W + cl.bmp.width
            var x = (cl.x + t * cl.speed * 60f + par * 0.25f) % span
            if (x < 0) x += span
            c.drawBitmap(cl.bmp, x - cl.bmp.width, cl.y, p)
        }

        // Paisagem (com profundidade ao trocar de página)
        c.drawBitmap(L.land, par * 0.5f, 0f, p)
        if (par != 0f) {
            // cobre a borda que sobra ao deslocar
            p.color = L.land.getPixel(if (par > 0) 0 else L.w - 1, L.h - 1)
            if (par > 0) c.drawRect(0f, L.horizon, par * 0.5f, H, p) else c.drawRect(W + par * 0.5f, L.horizon, W, H, p)
        }

        // Mar: reflexo do sol/lua cintilando
        if (L.scene == Scene.Sea) {
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = H / 600f
            val rr = Random(L.seed * 5 + 1)
            for (k in 0 until 34) {
                val y = L.horizon + 4 + k * k * (H / 4200f)
                if (y > H) break
                val half = (W / 60f + k * W / 220f) * (0.5f + rr.nextFloat() * 0.6f) / 2f
                val wob = sin(t * 2.2f + k * 0.9f) * W * 0.01f
                val shimmer = 0.6f + 0.4f * sin(t * 3f + k * 1.7f)
                p.color = alpha(L.sunCol, L.sunA * 0.45f * (1f - k / 34f) * shimmer)
                c.drawLine(sx - half + wob, y, sx + half + wob, y, p)
            }
        }

        // Chuva, neve e neblina em movimento
        val fx = Random(L.seed * 7 + 11)
        when (L.weather) {
            Sky.Rain, Sky.Storm -> {
                p.strokeWidth = W / 540f
                p.color = alpha(0xDCE6FF, 0.22f)
                repeat(150) {
                    val x0 = fx.nextFloat() * W; val ph = fx.nextFloat(); val sp = 0.7f + fx.nextFloat() * 0.6f
                    val y = ((ph + t * sp * 0.9f) % 1f) * H * 1.1f - H * 0.05f
                    val l = H * (0.012f + fx.nextFloat() * 0.014f)
                    c.drawLine(x0 - y * 0.08f % W, y, x0 - y * 0.08f % W - l * 0.25f, y + l, p)
                }
                if (L.weather == Sky.Storm && (t % 9f) in 4f..4.18f) {
                    p.color = alpha(Color.WHITE, 0.3f); c.drawRect(0f, 0f, W, H, p)
                }
            }
            Sky.Snow -> {
                p.color = alpha(Color.WHITE, 0.8f)
                repeat(200) {
                    val x0 = fx.nextFloat() * W; val ph = fx.nextFloat(); val sp = 0.06f + fx.nextFloat() * 0.08f
                    val y = ((ph + t * sp) % 1f) * H
                    val sway = sin(t * 0.8f + ph * 10f) * W * 0.015f
                    c.drawCircle(x0 + sway, y, W / 540f * (1 + fx.nextFloat() * 2.2f), p)
                }
            }
            Sky.Fog -> {
                for (i in 0 until 5) {
                    val y = L.horizon - H * 0.05f + i * H * 0.06f
                    val dx = sin(t * 0.15f + i) * W * 0.08f
                    p.shader = LinearGradient(0f, y - H * 0.03f, 0f, y + H * 0.08f,
                        intArrayOf(alpha(0xE6E8F0, 0f), alpha(0xE6E8F0, 0.22f), alpha(0xE6E8F0, 0f)), null, Shader.TileMode.CLAMP)
                    c.save(); c.translate(dx, 0f)
                    c.drawRect(-W * 0.2f, y - H * 0.03f, W * 1.2f, y + H * 0.08f, p)
                    c.restore()
                }
                p.shader = null
            }
            else -> Unit
        }
    }

    /** Quadro parado (papel de parede estático, prévia e fundo do vidro). */
    fun render(w: Int, h: Int, hour: Float, sky: Sky, scene: Scene, seed: Int): Bitmap {
        val L = build(w, h, hour, sky, scene, seed)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        draw(Canvas(bmp), L, 0f)
        return bmp
    }

    // ---------------- papel de parede do sistema ----------------

    private fun prefs(c: Context) = c.getSharedPreferences("nimbus_live", Context.MODE_PRIVATE)

    fun nowHour(): Float = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f }

    /** O papel de parede animado do Nimbus está aplicado? */
    fun animatedActive(context: Context): Boolean = runCatching {
        WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName
    }.getOrDefault(false)

    fun serviceComponent(context: Context) = ComponentName(context, com.igor.frosthome.system.NimbusWallpaperService::class.java)

    /** Tempo atual para o desenho (da previsão em cache). */
    fun currentSky(context: Context, s: Settings): Sky =
        if (s.liveWeather) skyFromCode(runCatching { WeatherRepo.fetch(context)?.code }.getOrNull()) else Sky.Clear

    fun screenSize(context: Context): Pair<Int, Int> {
        val dm = context.resources.displayMetrics
        var w = dm.widthPixels; var h = dm.heightPixels
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.getSystemService(android.view.WindowManager::class.java)?.maximumWindowMetrics?.bounds?.let { w = it.width(); h = it.height() }
        }
        return min(w, h) to max(w, h)
    }

    /**
     * Papel de parede ESTÁTICO: troca a imagem quando a cena muda (15 em 15 minutos ou o tempo).
     * Com o animado aplicado, não mexe (senão substituiria o animado).
     */
    suspend fun update(context: Context, s: Settings, force: Boolean = false): Boolean = withContext(Dispatchers.Default) {
        if (!s.liveWallpaper || animatedActive(context)) return@withContext false
        val hour = nowHour()
        val sky = currentSky(context, s)
        val bucket = (hour * 4).toInt()
        val key = "${s.liveScene.name}|${s.liveSeed}|$bucket|${sky.name}|${s.liveLock}|v2"
        if (!force && prefs(context).getString("key", null) == key) return@withContext false
        runCatching {
            val (w, h) = screenSize(context)
            val bmp = render(w, h, bucket / 4f, sky, s.liveScene, s.liveSeed)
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
