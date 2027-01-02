package com.igor.frosthome.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.util.DisplayMetrics
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

data class IconPackInfo(val packageName: String, val label: String, val icon: ImageBitmap?)

/** Pacotes de ícones da Play Store (formato ADW / Nova / Apex / GO / Lawnchair). */
object IconPacks {
    private val ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "org.adw.launcher.icons.ACTION_PICK_ICON",
        "com.novalauncher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "com.anddoes.launcher.THEME",
        "com.gau.go.launcherex.theme",
        "com.fede.launcher.THEME_ICONPACK",
        "com.dlto.atom.launcher.THEME",
        "net.oneplus.launcher.icons.ACTION_PICK_ICON",
    )

    fun installed(context: Context): List<IconPackInfo> {
        val pm = context.packageManager
        val pkgs = LinkedHashSet<String>()
        for (a in ACTIONS) {
            runCatching {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(Intent(a), 0).forEach { pkgs += it.activityInfo.packageName }
            }
        }
        return pkgs.mapNotNull { p ->
            runCatching {
                val ai = pm.getApplicationInfo(p, 0)
                IconPackInfo(
                    p,
                    pm.getApplicationLabel(ai).toString(),
                    pm.getApplicationIcon(ai).toBitmap(96, 96).asImageBitmap(),
                )
            }.getOrNull()
        }.sortedBy { it.label.lowercase() }
    }
}

/** Lê o appfilter.xml de um pacote de ícones. */
class IconPack(context: Context, val packageName: String) {
    private val res: Resources = context.packageManager.getResourcesForApplication(packageName)
    private val byComponent = HashMap<String, String>()
    private val byPackage = HashMap<String, String>()
    private var backs: List<String> = emptyList()
    private var mask: String? = null
    private var upon: String? = null
    private var scale = 1f

    init {
        runCatching { parse() }
    }

    private fun parser(): XmlPullParser? {
        val id = res.getIdentifier("appfilter", "xml", packageName)
        if (id != 0) return res.getXml(id)
        return runCatching {
            XmlPullParserFactory.newInstance().newPullParser().apply {
                setInput(res.assets.open("appfilter.xml"), "utf-8")
            }
        }.getOrNull()
    }

    private fun parse() {
        val p = parser() ?: return
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "item" -> {
                        val comp = p.getAttributeValue(null, "component")
                        val dr = p.getAttributeValue(null, "drawable")
                        val cn = comp?.let(::parseComponent)
                        if (cn != null && !dr.isNullOrBlank()) {
                            byComponent.putIfAbsent("${cn.first}/${cn.second}", dr)
                            byPackage.putIfAbsent(cn.first, dr)
                        }
                    }
                    "iconback" -> backs = (0 until p.attributeCount)
                        .filter { p.getAttributeName(it).startsWith("img") }
                        .map { p.getAttributeValue(it) }
                    "iconmask" -> mask = p.getAttributeValue(null, "img1")
                    "iconupon" -> upon = p.getAttributeValue(null, "img1")
                    "scale" -> scale = p.getAttributeValue(null, "factor")?.toFloatOrNull() ?: 1f
                }
            }
            ev = p.next()
        }
    }

    private fun parseComponent(s: String): Pair<String, String>? {
        val inner = s.substringAfter("{", "").substringBefore("}", "")
        if (!inner.contains("/")) return null
        val pkg = inner.substringBefore("/")
        var cls = inner.substringAfter("/")
        if (cls.startsWith(".")) cls = pkg + cls
        return pkg to cls
    }

    /** Todos os ícones do pacote (para escolher um ícone manualmente). */
    fun allDrawables(): List<String> {
        val names = LinkedHashSet<String>()
        runCatching {
            val id = res.getIdentifier("drawable", "xml", packageName)
            val p: XmlPullParser? = if (id != 0) res.getXml(id) else runCatching {
                XmlPullParserFactory.newInstance().newPullParser().apply { setInput(res.assets.open("drawable.xml"), "utf-8") }
            }.getOrNull()
            if (p != null) {
                var ev = p.eventType
                while (ev != XmlPullParser.END_DOCUMENT) {
                    if (ev == XmlPullParser.START_TAG && p.name == "item") p.getAttributeValue(null, "drawable")?.let { names += it }
                    ev = p.next()
                }
            }
        }
        if (names.isEmpty()) names += byComponent.values
        return names.toList()
    }

    fun drawableByName(name: String): Drawable? = drawable(name)

    private fun drawable(name: String): Drawable? {
        val id = res.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        return runCatching { res.getDrawableForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, null) }.getOrNull()
    }

    fun iconFor(cn: ComponentName): Drawable? {
        val name = byComponent["${cn.packageName}/${cn.className}"] ?: byPackage[cn.packageName] ?: return null
        return drawable(name)
    }

    val hasMasking get() = backs.isNotEmpty() || mask != null || upon != null

    /**
     * Formato comum dos ícones do pacote (círculo, squircle, gota…), descoberto olhando vários
     * ícones dele: um ponto entra no formato se estiver "cheio" em quase todos. Serve para os apps
     * que o pacote não tem ficarem no mesmo formato. null se o pacote não tem formato fixo
     * (ícones soltos, de linha etc.).
     */
    fun shapeMask(size: Int): Bitmap? = runCatching {
        val names = (byComponent.values.asSequence() + byPackage.values.asSequence()).distinct().take(40).toList()
        val counts = IntArray(size * size)
        var used = 0
        val px = IntArray(size * size)
        for (n in names) {
            if (used >= 24) break
            val d = drawable(n) ?: continue
            val b = runCatching { d.toBitmap(size, size, Bitmap.Config.ARGB_8888) }.getOrNull() ?: continue
            b.getPixels(px, 0, size, 0, 0, size, size)
            for (i in px.indices) if ((px[i] ushr 24) > 160) counts[i]++
            used++
        }
        if (used < 6) return@runCatching null
        val need = (used * 0.7f).toInt()
        val out = IntArray(size * size) { if (counts[it] >= need) 0xFF000000.toInt() else 0 }
        val filled = out.count { it != 0 }
        // Formato de verdade cobre boa parte do quadrado (círculo ≈ 78%)
        if (filled < size * size * 0.45f) return@runCatching null
        val bmp = Bitmap.createBitmap(out, size, size, Bitmap.Config.ARGB_8888)
        // Suaviza a borda (o limiar deixa ela serrilhada)
        val soft = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(bmp, size / 2, size / 2, true), size, size, true)
        soft
    }.getOrNull()

    /** Para apps que o pacote não cobre: fundo + ícone original reduzido + máscara + brilho do pacote. */
    fun masked(original: Bitmap, size: Int, seed: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        backs.takeIf { it.isNotEmpty() }?.let { drawable(it[abs(seed) % it.size]) }?.let {
            it.setBounds(0, 0, size, size); it.draw(c)
        }
        val layer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val lc = Canvas(layer)
        val s = (size * scale).toInt().coerceIn(1, size)
        val off = (size - s) / 2
        lc.drawBitmap(original, null, Rect(off, off, off + s, off + s), Paint(Paint.FILTER_BITMAP_FLAG))
        mask?.let(::drawable)?.let { m ->
            val p = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
            lc.drawBitmap(m.toBitmap(size, size), 0f, 0f, p)
        }
        c.drawBitmap(layer, 0f, 0f, null)
        upon?.let(::drawable)?.let { it.setBounds(0, 0, size, size); it.draw(c) }
        return out
    }
}

/** Desenha o ícone final de cada app conforme os ajustes. */
class IconRenderer(private val context: Context, settings: Settings) {
    private val size = (context.resources.displayMetrics.density * 72).toInt()
    private val shape = settings.iconShape
    private val themed = settings.themedIcons
    private val pack: IconPack? = settings.iconPack.takeIf { it.isNotEmpty() }
        ?.let { runCatching { IconPack(context, it) }.getOrNull() }

    private val themeBg: Int
    private val themeFg: Int

    init {
        if (settings.themeColors == ThemeColors.MaterialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Cores Material You do sistema (vêm do papel de parede)
            themeBg = context.getColor(android.R.color.system_accent1_800)
            themeFg = context.getColor(android.R.color.system_accent1_100)
        } else {
            val a = settings.themeColors.argb.toInt()
            themeFg = ColorUtils.blendARGB(a, Color.WHITE, 0.55f)
            themeBg = ColorUtils.blendARGB(a, Color.BLACK, 0.72f)
        }
    }

    class Result(val image: ImageBitmap, val color: Int)

    // ---------- ícones de vidro & Personalizar (v12) ----------
    private val appStyle = settings.appearanceStyle
    private val matFinish = settings.materialFinish
    private val personalizeTint: Int = resolveAppearanceTint(context, settings)

    private val glassMode: GlassIcons = when {
        matFinish == MaterialFinish.Glass -> when (appStyle) {
            AppearanceStyle.Original, AppearanceStyle.Dark -> GlassIcons.Glass
            AppearanceStyle.Light -> GlassIcons.Clear
            AppearanceStyle.Tinted -> GlassIcons.Tinted
        }
        else -> GlassIcons.Off
    }
    private val glassDark: Boolean = when {
        appStyle == AppearanceStyle.Dark -> true
        appStyle == AppearanceStyle.Light -> false
        appStyle == AppearanceStyle.Tinted -> ColorUtils.calculateLuminance(personalizeTint) < 0.45
        else -> when (settings.glassIconTone) {
            IconTone.Auto -> (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            IconTone.Light -> false
            IconTone.Dark -> true
        }
    }
    private val glassTint: Int = if (appStyle == AppearanceStyle.Tinted) personalizeTint
        else if (settings.glassIconColor == 0L && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getColor(android.R.color.system_accent1_400)
        else if (settings.glassIconColor == 0L || settings.glassIconColor == 1L) 0xFF5B8CFF.toInt()
        else settings.glassIconColor.toInt()
    private val glassOpacity = settings.glassIconOpacity / 100f
    /** No modo "cores do app": mantém as cores originais do app em vidro; no modo Escuro usa fundo de vidro escuro. */
    private val keepOriginal = (appStyle == AppearanceStyle.Original && matFinish == MaterialFinish.Glass)
    private val chosenTint: Int? = when {
        appStyle == AppearanceStyle.Dark -> 0xFF141824.toInt()
        appStyle == AppearanceStyle.Tinted -> personalizeTint
        else -> null
    }

    private fun glassTintFor(st: Settings): Int =
        if (st.glassIconColor == 0L && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getColor(android.R.color.system_accent1_400)
        else if (st.glassIconColor == 0L) 0xFF5B8CFF.toInt() else st.glassIconColor.toInt()

    /**
     * Vidro com as cores do app (estilo iOS 26): o fundo do ícone vira vidro translúcido
     * (deixa o papel de parede aparecer), o desenho da frente fica colorido, com sombra
     * suave embaixo e brilho em cima, e uma borda de luz em volta.
     */
    private fun colorGlassIcon(packIcon: Drawable?, d: Drawable): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val s = size.toFloat()
        val path = shapePath(if (shape == IconShape.System) IconShape.Squircle else shape)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val adaptive = if (packIcon == null) d as? AdaptiveIconDrawable else null
        // Quanto o fundo deixa o papel de parede passar
        val bgAlpha = (0.42f + 0.5f * glassOpacity).coerceIn(0f, 1f)

        c.save()
        c.clipPath(path)
        // 1) Fundo de vidro
        val tint = chosenTint
        if (adaptive?.background != null && tint == null) {
            val bg = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            adaptive.background.mutate().let { it.bounds = layerBounds(); it.draw(Canvas(bg)) }
            // Clareia/escurece um pouco o fundo para parecer vidro, e deixa translúcido
            val shade = if (glassDark) 0x33000000 else 0x33FFFFFF
            Canvas(bg).drawColor(shade, PorterDuff.Mode.SRC_ATOP)
            p.alpha = (bgAlpha * 255).toInt()
            c.drawBitmap(bg, 0f, 0f, p)
            p.alpha = 255
        } else {
            val base = tint ?: if (glassDark) 0xFF1C1E26.toInt() else Color.WHITE
            p.shader = android.graphics.LinearGradient(
                0f, 0f, 0f, s,
                withAlpha(ColorUtils.blendARGB(base, Color.WHITE, 0.18f), bgAlpha),
                withAlpha(base, bgAlpha * 0.8f),
                android.graphics.Shader.TileMode.CLAMP,
            )
            c.drawRect(0f, 0f, s, s, p)
            p.shader = null
        }

        // 2) Desenho da frente (colorido) com sombra suave e brilho
        val fg = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val fc = Canvas(fg)
        when {
            adaptive?.foreground != null -> adaptive.foreground.mutate().let { it.bounds = layerBounds(); it.draw(fc) }
            else -> {
                val src = packIcon ?: d
                val gs = (s * 0.72f).toInt()
                val off = (s - gs) / 2f
                fc.drawBitmap(src.toBitmap(gs, gs), off, off, null)
            }
        }
        // Sombra (o desenho "flutua" sobre o vidro)
        runCatching {
            val blur = Paint().apply { maskFilter = android.graphics.BlurMaskFilter(s * 0.03f, android.graphics.BlurMaskFilter.Blur.NORMAL) }
            val offs = IntArray(2)
            val shadow = fg.extractAlpha(blur, offs)
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(Color.BLACK, if (glassDark) 0.38f else 0.22f) }
            c.drawBitmap(shadow, offs[0].toFloat(), offs[1] + s * 0.025f, sp)
        }
        // Brilho por cima do próprio desenho (só onde ele existe)
        fc.drawRect(0f, 0f, s, s, Paint().apply {
            shader = android.graphics.LinearGradient(0f, 0f, 0f, s, withAlpha(Color.WHITE, 0.28f), withAlpha(Color.WHITE, 0f), android.graphics.Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        })
        c.drawBitmap(fg, 0f, 0f, p)

        // 3) Reflexo do vidro no alto
        p.shader = android.graphics.RadialGradient(
            s * 0.4f, -s * 0.15f, s * 0.85f,
            withAlpha(Color.WHITE, if (glassDark) 0.2f else 0.3f), withAlpha(Color.WHITE, 0f),
            android.graphics.Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, s, s, p)
        // Leve escurecimento embaixo (volume)
        p.shader = android.graphics.LinearGradient(0f, s * 0.6f, 0f, s, withAlpha(Color.BLACK, 0f), withAlpha(Color.BLACK, 0.12f), android.graphics.Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null
        c.restore()

        // 4) Borda de luz
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.045f
        p.shader = android.graphics.LinearGradient(
            0f, 0f, s, s,
            intArrayOf(withAlpha(Color.WHITE, 0.9f), withAlpha(Color.WHITE, 0.15f), withAlpha(Color.WHITE, 0.5f)),
            floatArrayOf(0f, 0.6f, 1f), android.graphics.Shader.TileMode.CLAMP,
        )
        c.save(); c.clipPath(path); c.drawPath(path, p); c.restore()
        return out
    }

    /** Glifo claro (vidro escuro/colorido) ou escuro (vidro claro). */
    private val glyphLight get() = glassDark || glassMode == GlassIcons.Tinted

    private fun withAlpha(c: Int, a: Float) = (((a.coerceIn(0f, 1f) * 255).toInt()) shl 24) or (c and 0xFFFFFF)

    /** Desenho do app em tons de cinza, puxado para claro ou escuro (para apps sem ícone monocromático). */
    private fun glyphPaint(): Paint {
        val k = if (glyphLight) 0.6f else -0.7f
        val off = if (glyphLight) 102f else 200f
        val r = 0.299f * k; val g = 0.587f * k; val b = 0.114f * k
        val m = android.graphics.ColorMatrix(floatArrayOf(r, g, b, 0f, off, r, g, b, 0f, off, r, g, b, 0f, off, 0f, 0f, 0f, 1f, 0f))
        return Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.ColorMatrixColorFilter(m) }
    }

    private fun glassIcon(packIcon: Drawable?, d: Drawable): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val s = size.toFloat()
        val path = shapePath(if (shape == IconShape.System) IconShape.Squircle else shape)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1) Vidro: base translúcida (mais forte em cima)
        val tile = when {
            glassMode == GlassIcons.Tinted -> if (glassDark) ColorUtils.blendARGB(glassTint, Color.BLACK, 0.45f) else ColorUtils.blendARGB(glassTint, Color.WHITE, 0.12f)
            glassDark -> 0xFF1C1E26.toInt()
            else -> Color.WHITE
        }
        val baseA = when {
            glassMode == GlassIcons.Tinted -> 0.45f + 0.5f * glassOpacity
            glassDark -> 0.2f + 0.55f * glassOpacity
            else -> 0.3f + 0.6f * glassOpacity
        }
        p.shader = android.graphics.LinearGradient(0f, 0f, 0f, s, withAlpha(tile, baseA + 0.08f), withAlpha(tile, baseA - 0.1f), android.graphics.Shader.TileMode.CLAMP)
        c.drawPath(path, p)

        c.save()
        c.clipPath(path)
        // 2) Brilho no alto (luz batendo no vidro)
        p.shader = android.graphics.RadialGradient(
            s * 0.45f, -s * 0.1f, s * 0.8f,
            withAlpha(Color.WHITE, if (glassDark) 0.22f else 0.32f), withAlpha(Color.WHITE, 0f),
            android.graphics.Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        // 3) Glifo do app
        val gColor = if (glyphLight) Color.WHITE else 0xFF2A2E38.toInt()
        val adaptive = d as? AdaptiveIconDrawable
        val mono = if (packIcon == null && adaptive != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) adaptive.monochrome else null
        when {
            mono != null -> mono.mutate().let {
                it.colorFilter = PorterDuffColorFilter(withAlpha(gColor, 0.95f), PorterDuff.Mode.SRC_IN)
                it.bounds = layerBounds()
                it.draw(c)
            }
            packIcon == null && adaptive?.foreground != null -> {
                val tmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                adaptive.foreground.mutate().let { it.bounds = layerBounds(); it.draw(Canvas(tmp)) }
                c.drawBitmap(tmp, 0f, 0f, glyphPaint())
            }
            else -> {
                val src = packIcon ?: d
                val gs = (s * 0.64f).toInt()
                val off = (s - gs) / 2f
                c.drawBitmap(src.toBitmap(gs, gs), off, off, glyphPaint())
            }
        }
        c.restore()

        // 4) Borda de luz (mais clara no canto de cima)
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.045f
        p.shader = android.graphics.LinearGradient(
            0f, 0f, s, s,
            intArrayOf(withAlpha(Color.WHITE, 0.85f), withAlpha(Color.WHITE, 0.18f), withAlpha(Color.WHITE, 0.45f)),
            floatArrayOf(0f, 0.6f, 1f), android.graphics.Shader.TileMode.CLAMP,
        )
        c.save(); c.clipPath(path)
        c.drawPath(path, p)
        c.restore()
        return out
    }

    /** Ícone sólido no modo Escuro ou Claro (estilo Personalizar iOS — acabamento Sistema). */
    private fun solidToneIcon(packIcon: Drawable?, d: Drawable, dark: Boolean): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val s = size.toFloat()
        val path = shapePath(if (shape == IconShape.System) IconShape.Squircle else shape)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val bgTop = if (dark) 0xFF232733.toInt() else 0xFFFFFFFF.toInt()
        val bgBot = if (dark) 0xFF151821.toInt() else 0xFFE9EDF5.toInt()
        p.shader = android.graphics.LinearGradient(0f, 0f, 0f, s, bgTop, bgBot, android.graphics.Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        p.shader = null

        c.save()
        c.clipPath(path)
        val adaptive = d as? AdaptiveIconDrawable
        when {
            packIcon == null && adaptive?.foreground != null -> {
                adaptive.foreground.mutate().let { it.bounds = layerBounds(); it.draw(c) }
            }
            else -> {
                val src = packIcon ?: d
                val gs = (s * 0.68f).toInt()
                val off = (s - gs) / 2f
                c.drawBitmap(src.toBitmap(gs, gs), off, off, p)
            }
        }
        c.restore()

        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.025f
        p.color = if (dark) withAlpha(Color.WHITE, 0.14f) else withAlpha(Color.BLACK, 0.08f)
        c.drawPath(path, p)
        return out
    }

    /** Ícone sólido tingido (Colorido / Material You — acabamento Sistema). */
    private fun solidTintedIcon(packIcon: Drawable?, d: Drawable, tint: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val s = size.toFloat()
        val path = shapePath(if (shape == IconShape.System) IconShape.Squircle else shape)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val darkTile = ColorUtils.blendARGB(tint, 0xFF12151E.toInt(), 0.72f)
        val bgTop = ColorUtils.blendARGB(darkTile, tint, 0.18f)
        p.shader = android.graphics.LinearGradient(0f, 0f, 0f, s, bgTop, darkTile, android.graphics.Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        p.shader = null

        val fgColor = ColorUtils.blendARGB(tint, Color.WHITE, 0.42f)
        c.save()
        c.clipPath(path)
        val adaptive = d as? AdaptiveIconDrawable
        val mono = if (packIcon == null && adaptive != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) adaptive.monochrome else null
        when {
            mono != null -> mono.mutate().let {
                it.colorFilter = PorterDuffColorFilter(fgColor, PorterDuff.Mode.SRC_IN)
                it.bounds = layerBounds()
                it.draw(c)
            }
            packIcon == null && adaptive?.foreground != null -> {
                val tmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                adaptive.foreground.mutate().let { it.bounds = layerBounds(); it.draw(Canvas(tmp)) }
                val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = PorterDuffColorFilter(fgColor, PorterDuff.Mode.SRC_ATOP)
                }
                // Converte para luminância e tinge na cor escolhida
                val lum = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                Canvas(lum).drawBitmap(tmp, 0f, 0f, glyphPaint())
                c.drawBitmap(lum, 0f, 0f, tintPaint)
            }
            else -> {
                val src = packIcon ?: d
                val gs = (s * 0.64f).toInt()
                val off = (s - gs) / 2f
                val lum = Bitmap.createBitmap(gs, gs, Bitmap.Config.ARGB_8888)
                Canvas(lum).drawBitmap(src.toBitmap(gs, gs), 0f, 0f, glyphPaint())
                val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = PorterDuffColorFilter(fgColor, PorterDuff.Mode.SRC_ATOP)
                }
                c.drawBitmap(lum, off, off, tintPaint)
            }
        }
        c.restore()

        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.03f
        p.color = withAlpha(fgColor, 0.35f)
        c.drawPath(path, p)
        return out
    }

    private val otherPacks = HashMap<String, IconPack?>()

    fun render(cn: ComponentName, systemIcon: Drawable, user: UserHandle, override: IconOverride? = null): Result {
        val packIcon = pack?.iconFor(cn)
        val base: Bitmap = overrideBitmap(override)
            ?: when {
                glassMode == GlassIcons.Glass -> colorGlassIcon(packIcon, systemIcon)
                glassMode != GlassIcons.Off -> glassIcon(packIcon, systemIcon)
                appStyle == AppearanceStyle.Dark -> solidToneIcon(packIcon, systemIcon, dark = true)
                appStyle == AppearanceStyle.Light -> solidToneIcon(packIcon, systemIcon, dark = false)
                appStyle == AppearanceStyle.Tinted -> solidTintedIcon(packIcon, systemIcon, personalizeTint)
                else -> null
            }
            ?: packIcon?.toBitmap(size, size)
            ?: renderSystem(cn, systemIcon)
        val badged = if (user != Process.myUserHandle()) {
            context.packageManager.getUserBadgedIcon(BitmapDrawable(context.resources, base), user).toBitmap(size, size)
        } else base
        badged.prepareToDraw()
        val avg = Bitmap.createScaledBitmap(badged, 1, 1, true).getPixel(0, 0) or (0xFF shl 24)
        return Result(badged.asImageBitmap(), avg)
    }

    /** Ícone escolhido pelo usuário: imagem própria ou um ícone de algum pacote. */
    private fun overrideBitmap(o: IconOverride?): Bitmap? {
        if (o == null || !o.hasIcon) return null
        o.image?.let { path ->
            val bmp = runCatching { android.graphics.BitmapFactory.decodeFile(path) }.getOrNull() ?: return@let
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            // Imagem própria ou estilo gerado: recortada no mesmo formato de todos os ícones
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            c.drawPath(outline(shape), paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            c.drawBitmap(bmp, null, Rect(0, 0, size, size), paint)
            return out
        }
        val pkg = o.packName ?: return null
        val name = o.drawable ?: return null
        val p = synchronized(otherPacks) {
            otherPacks.getOrPut(pkg) { if (pkg == pack?.packageName) pack else runCatching { IconPack(context, pkg) }.getOrNull() }
        }
        return p?.drawableByName(name)?.toBitmap(size, size)
    }

    /** Formato dos ícones do pacote aplicado (para os apps que ele não tem). */
    private val packMask: Bitmap? by lazy { pack?.shapeMask(size) }

    /** Cor média só dos pontos visíveis do ícone (sem o transparente, que deixava tudo esbranquiçado). */
    private fun iconColor(d: Drawable): Int {
        val b = d.toBitmap(16, 16)
        var r = 0L; var g = 0L; var bl = 0L; var n = 0
        for (y in 0 until 16) for (x in 0 until 16) {
            val p = b.getPixel(x, y)
            if ((p ushr 24) < 160) continue
            // Ignora quase branco/quase preto para pegar a cor "de verdade" do app
            val lum = (Color.red(p) + Color.green(p) + Color.blue(p)) / 3
            if (lum > 240 || lum < 15) continue
            r += Color.red(p); g += Color.green(p); bl += Color.blue(p); n++
        }
        if (n == 0) return 0xFF2B3140.toInt()
        return Color.rgb((r / n).toInt(), (g / n).toInt(), (bl / n).toInt())
    }

    /** Fundo para ícone antigo (sem camadas): a cor do próprio app, um pouco mais escura. */
    private fun legacyBg(d: Drawable): Int = ColorUtils.blendARGB(iconColor(d), Color.BLACK, 0.12f)

    /** Ícone sem versão no pacote, recortado no formato dos ícones do pacote. */
    private fun inPackShape(d: Drawable, mask: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val adaptive = d as? AdaptiveIconDrawable
        if (adaptive != null) {
            // Camadas do ícone adaptável ocupando o quadrado todo
            adaptive.background?.mutate()?.let { it.bounds = layerBounds(); it.draw(c) }
            adaptive.foreground?.mutate()?.let { it.bounds = layerBounds(); it.draw(c) }
        } else {
            // Ícone antigo: fundo na cor do próprio app (nada de fundo branco) e o ícone no meio
            c.drawColor(legacyBg(d))
            val s = (size * 0.72f).toInt()
            val off = (size - s) / 2
            c.drawBitmap(d.toBitmap(s, s), off.toFloat(), off.toFloat(), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        c.drawBitmap(mask, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        return out
    }

    private fun renderSystem(cn: ComponentName, d: Drawable): Bitmap {
        // Com pacote aplicado, os apps que ele não tem ficam com o MESMO formato dos ícones do
        // pacote (descoberto olhando os ícones dele). O fundo/máscara do pacote fica só de reserva,
        // porque muitos usam fundo branco.
        if (pack != null) {
            packMask?.let { return inPackShape(d, it) }
            if (pack.hasMasking) return pack.masked(d.toBitmap(size, size), size, cn.hashCode())
            return if (d is AdaptiveIconDrawable) d.toBitmap(size, size) else legacyInShape(d)
        }
        val adaptive = d as? AdaptiveIconDrawable
        if (themed && adaptive != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val mono = adaptive.monochrome
            if (mono != null) return themedIcon(mono)
        }
        if (adaptive != null && shape != IconShape.System) return shapedAdaptive(adaptive)
        if (pack != null && pack.hasMasking) return pack.masked(d.toBitmap(size, size), size, cn.hashCode())
        if (adaptive != null) return d.toBitmap(size, size)
        // Ícone antigo (quadrado, sem camadas, como o do RG Digital): recorta no mesmo formato dos outros
        return legacyInShape(d)
    }

    private fun layerBounds(): Rect {
        val inset = size / 4
        return Rect(-inset, -inset, size + inset, size + inset)
    }

    private fun shapedAdaptive(d: AdaptiveIconDrawable): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.clipPath(shapePath(shape))
        val b = layerBounds()
        d.background?.mutate()?.let { it.bounds = b; it.draw(c) }
        d.foreground?.mutate()?.let { it.bounds = b; it.draw(c) }
        return out
    }

    private fun themedIcon(mono: Drawable): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val path = outline(shape)
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = themeBg })
        c.clipPath(path)
        mono.mutate().let {
            it.colorFilter = PorterDuffColorFilter(themeFg, PorterDuff.Mode.SRC_IN)
            it.bounds = layerBounds()
            it.draw(c)
        }
        return out
    }

    private fun legacyInShape(d: Drawable): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val square = squareIcon(d, size) { legacyBg(d) }
        // Recorte com borda suave: desenha o formato e "pinta" o ícone só dentro dele
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c.drawPath(outline(shape), paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(square, 0f, 0f, paint)
        return out
    }

    /** Formato que o sistema usa nos ícones (o mesmo dos ícones adaptáveis do celular). */
    private val systemPath: Path by lazy {
        runCatching {
            AdaptiveIconDrawable(android.graphics.drawable.ColorDrawable(Color.WHITE), android.graphics.drawable.ColorDrawable(0))
                .apply { setBounds(0, 0, size, size) }.iconMask.let { Path(it) }
        }.getOrElse { shapePath(IconShape.Squircle) }
    }

    /** Contorno de todos os ícones: o escolhido nos ajustes, ou o do sistema. */
    private fun outline(sh: IconShape): Path = if (sh == IconShape.System) systemPath else shapePath(sh)

    private fun shapePath(sh: IconShape): Path {
        val s = size.toFloat()
        val path = Path()
        when (sh) {
            IconShape.Circle, IconShape.System -> path.addCircle(s / 2, s / 2, s / 2, Path.Direction.CW)
            IconShape.RoundedSquare -> path.addRoundRect(RectF(0f, 0f, s, s), s * 0.22f, s * 0.22f, Path.Direction.CW)
            IconShape.Teardrop -> {
                val r = s / 2
                val small = s * 0.14f
                path.addRoundRect(
                    RectF(0f, 0f, s, s),
                    floatArrayOf(r, r, r, r, small, small, r, r),
                    Path.Direction.CW,
                )
            }
            IconShape.Squircle -> {
                val r = s / 2
                val n = 4.0
                for (i in 0..180) {
                    val t = 2 * Math.PI * i / 180
                    val ct = cos(t)
                    val st = sin(t)
                    val x = r + r * sign(ct) * abs(ct).pow(2 / n)
                    val y = r + r * sign(st) * abs(st).pow(2 / n)
                    if (i == 0) path.moveTo(x.toFloat(), y.toFloat()) else path.lineTo(x.toFloat(), y.toFloat())
                }
                path.close()
            }
        }
        return path
    }
}


/**
 * Ícone desenhado num quadrado cheio, pronto para ser recortado em qualquer formato.
 * - Adaptável: as duas camadas ocupando tudo.
 * - Antigo que já preenche o quadrado (ex.: RG Digital): usa inteiro.
 * - Antigo redondo/arredondado: fundo da cor da borda dele, ícone no tamanho todo.
 * - Antigo com desenho solto (logo com transparência): fundo da cor do app, desenho no meio.
 */
internal fun squareIcon(d: Drawable, size: Int, fallbackBg: () -> Int): Bitmap {
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    if (d is AdaptiveIconDrawable) {
        val inset = size / 4
        val b = Rect(-inset, -inset, size + inset, size + inset)
        d.background?.mutate()?.let { it.bounds = b; it.draw(c) }
        d.foreground?.mutate()?.let { it.bounds = b; it.draw(c) }
        return out
    }
    val full = d.toBitmap(size, size, Bitmap.Config.ARGB_8888)
    fun opaque(x: Int, y: Int) = (full.getPixel(x.coerceIn(0, size - 1), y.coerceIn(0, size - 1)) ushr 24) > 200
    val i = (size * 0.06f).toInt()
    val e = (size * 0.03f).toInt()
    val m = size / 2
    val corners = opaque(i, i) && opaque(size - 1 - i, i) && opaque(i, size - 1 - i) && opaque(size - 1 - i, size - 1 - i)
    val edges = opaque(e, m) && opaque(size - 1 - e, m) && opaque(m, e) && opaque(m, size - 1 - e)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    when {
        corners -> c.drawBitmap(full, 0f, 0f, paint)
        edges -> {
            // Redondo: o fundo pega a cor da borda dele e o ícone cresce um pouquinho para não ficar anel
            c.drawColor(full.getPixel(e + 2, m) or (0xFF shl 24))
            val g = (size * 0.03f)
            c.drawBitmap(full, null, RectF(-g, -g, size + g, size + g), paint)
        }
        else -> {
            c.drawColor(fallbackBg())
            val s = (size * 0.72f).toInt()
            val off = (size - s) / 2f
            c.drawBitmap(d.toBitmap(s, s, Bitmap.Config.ARGB_8888), off, off, paint)
        }
    }
    return out
}


/** Resolve a cor efetiva do modo Colorido (Material You do sistema/papel de parede, paleta extra, manual ou conta-gotas). */
fun resolveAppearanceTint(context: Context, settings: Settings): Int {
    if (settings.tintCustomArgb != 0L) return settings.tintCustomArgb.toInt()
    if (settings.tintColorMode == TintColorMode.MaterialYou) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val wc = runCatching {
                android.app.WallpaperManager.getInstance(context)
                    .getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()
            wc?.primaryColor?.toArgb()?.let { return it }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return runCatching { context.getColor(android.R.color.system_accent1_400) }.getOrDefault(0xFF4C8DFF.toInt())
        }
    }
    return hsvTintArgb(settings.tintHue, settings.tintSaturation)
}

/** Converte matiz (0..360) e saturação (0 = branco puro, 1 = cor pura) em ARGB. */
fun hsvTintArgb(hue: Float, saturation: Float): Int {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val v = (1f - 0.08f * s).coerceIn(0.85f, 1f)
    return Color.HSVToColor(floatArrayOf(h, s, v))
}
