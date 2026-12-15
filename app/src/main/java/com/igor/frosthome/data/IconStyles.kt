package com.igor.frosthome.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import java.io.File

/**
 * Opções de ícone para qualquer app:
 * - os ícones alternativos que o próprio app traz (apps que deixam trocar o ícone nas configurações deles);
 * - estilos gerados pelo Nimbus a partir do ícone original (vidro, cor, claro, escuro, preto e branco…),
 *   para os apps que não têm essa opção.
 * Tudo sai como um quadrado cheio; a launcher recorta no mesmo formato de todos os outros ícones.
 */
object IconStyles {
    class Choice(val label: String, val bitmap: Bitmap)

    private const val SIZE = 256

    /** Ícones alternativos que o app declara (activity-alias com outro ícone, mesmo desativados). */
    fun alternates(context: Context, app: AppInfo): List<Choice> = runCatching {
        val pm = context.packageManager
        val flags = PackageManager.GET_ACTIVITIES or PackageManager.MATCH_DISABLED_COMPONENTS
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            pm.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        else pm.getPackageInfo(app.packageName, flags)
        val res = pm.getResourcesForApplication(info.applicationInfo!!)
        val dpi = maxOf(context.resources.displayMetrics.densityDpi, android.util.DisplayMetrics.DENSITY_XXHIGH)
        val seen = HashSet<Int>()
        val out = mutableListOf<Choice>()
        (info.activities ?: emptyArray())
            .filter { it.targetActivity != null || it.name == app.component.className }
            .forEach { a ->
                val id = a.iconResource.takeIf { it != 0 } ?: return@forEach
                if (!seen.add(id)) return@forEach
                val d = runCatching { res.getDrawableForDensity(id, dpi, null) }.getOrNull() ?: return@forEach
                out += Choice("Do app ${out.size + 1}", squareIcon(d, SIZE) { dominant(d) })
            }
        if (out.size >= 2) out else emptyList()
    }.getOrDefault(emptyList())

    /** Estilos gerados pelo Nimbus. */
    fun styles(context: Context, app: AppInfo): List<Choice> = runCatching {
        val d = original(context, app)
        val full = if (d != null) squareIcon(d, SIZE) { dominant(d) } else app.icon.toAndroid()
        val color = if (d != null) dominant(d) else 0xFF5B8CFF.toInt()
        val vivid = saturate(color)
        // Desenho da frente (sem o fundo), quando existir
        val fg: Bitmap? = d?.let { foreground(it) }?.takeIf { coverage(it) < 0.78f }
        val mono: Bitmap? = d?.let { monochrome(it) } ?: fg
        val list = mutableListOf<Choice>()

        list += Choice("Vidro claro", glass(fg ?: inset(full, 0.66f), dark = false))
        list += Choice("Vidro escuro", glass(fg ?: inset(full, 0.66f), dark = true))
        if (mono != null) {
            list += Choice("Cor", gradient(vivid, ColorUtils.blendARGB(vivid, Color.BLACK, 0.35f), tint(mono, Color.WHITE)))
            list += Choice("Claro", gradient(Color.WHITE, 0xFFEEF1F6.toInt(), tint(mono, ColorUtils.blendARGB(vivid, Color.BLACK, 0.1f))))
            list += Choice("Escuro", gradient(0xFF1C2028.toInt(), 0xFF0E1014.toInt(), tint(mono, ColorUtils.blendARGB(vivid, Color.WHITE, 0.35f))))
            list += Choice("Pastel", gradient(ColorUtils.blendARGB(vivid, Color.WHITE, 0.72f), ColorUtils.blendARGB(vivid, Color.WHITE, 0.55f), tint(mono, ColorUtils.blendARGB(vivid, Color.BLACK, 0.25f))))
        } else {
            list += Choice("Pastel", gradient(ColorUtils.blendARGB(vivid, Color.WHITE, 0.72f), ColorUtils.blendARGB(vivid, Color.WHITE, 0.55f), inset(full, 0.66f)))
        }
        list += Choice("Preto e branco", filtered(full, ColorMatrix().apply { setSaturation(0f) }))
        list += Choice("Suave", filtered(full, ColorMatrix().apply { setSaturation(0.45f) }))
        list
    }.getOrDefault(emptyList())

    /** Salva a escolha como imagem do ícone. */
    fun save(context: Context, key: String, bmp: Bitmap): String? = runCatching {
        val dir = File(context.filesDir, "icons").apply { mkdirs() }
        val f = File(dir, key.hashCode().toUInt().toString(16) + "_" + System.currentTimeMillis() + ".png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        f.absolutePath
    }.getOrNull()

    // ---------------- auxiliares ----------------

    private fun original(context: Context, app: AppInfo): Drawable? = runCatching {
        val pm = context.packageManager
        val ai = pm.getActivityInfo(app.component, 0)
        val res = pm.getResourcesForApplication(ai.applicationInfo)
        val id = ai.iconResource.takeIf { it != 0 } ?: ai.applicationInfo.icon
        val dpi = maxOf(context.resources.displayMetrics.densityDpi, android.util.DisplayMetrics.DENSITY_XXHIGH)
        res.getDrawableForDensity(id, dpi, null)
    }.getOrNull()

    private fun androidx.compose.ui.graphics.ImageBitmap.toAndroid(): Bitmap =
        Bitmap.createScaledBitmap(
            this.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false), SIZE, SIZE, true,
        )

    private fun foreground(d: Drawable): Bitmap? {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        if (d is AdaptiveIconDrawable) {
            val f = d.foreground ?: return null
            val inset = SIZE / 4
            f.mutate().bounds = Rect(-inset, -inset, SIZE + inset, SIZE + inset)
            f.draw(c)
        } else {
            val s = (SIZE * 0.7f).toInt()
            val off = (SIZE - s) / 2f
            c.drawBitmap(d.toBitmap(s, s, Bitmap.Config.ARGB_8888), off, off, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return out
    }

    private fun monochrome(d: Drawable): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val m = (d as? AdaptiveIconDrawable)?.monochrome ?: return null
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val inset = SIZE / 4
        m.mutate().bounds = Rect(-inset, -inset, SIZE + inset, SIZE + inset)
        m.draw(Canvas(out))
        return out
    }

    /** Quanto do quadrado é opaco (desenho "cheio" não serve para silhueta). */
    private fun coverage(b: Bitmap): Float {
        val s = Bitmap.createScaledBitmap(b, 24, 24, true)
        var n = 0
        for (y in 0 until 24) for (x in 0 until 24) if ((s.getPixel(x, y) ushr 24) > 180) n++
        return n / 576f
    }

    private fun dominant(d: Drawable): Int {
        val b = d.toBitmap(16, 16, Bitmap.Config.ARGB_8888)
        var r = 0L; var g = 0L; var bl = 0L; var n = 0
        for (y in 0 until 16) for (x in 0 until 16) {
            val p = b.getPixel(x, y)
            if ((p ushr 24) < 160) continue
            val lum = (Color.red(p) + Color.green(p) + Color.blue(p)) / 3
            if (lum > 240 || lum < 15) continue
            r += Color.red(p); g += Color.green(p); bl += Color.blue(p); n++
        }
        if (n == 0) return 0xFF5B8CFF.toInt()
        return Color.rgb((r / n).toInt(), (g / n).toInt(), (bl / n).toInt())
    }

    private fun saturate(c: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(c, hsl)
        hsl[1] = (hsl[1] * 1.25f).coerceIn(0.35f, 0.9f)
        hsl[2] = hsl[2].coerceIn(0.35f, 0.6f)
        return ColorUtils.HSLToColor(hsl)
    }

    private fun tint(b: Bitmap, color: Int): Bitmap {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(b, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN) })
        return out
    }

    private fun inset(b: Bitmap, scale: Float): Bitmap {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val s = SIZE * scale
        val off = (SIZE - s) / 2f
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        // Cantos arredondados no ícone reduzido
        val r = RectF(off, off, off + s, off + s)
        c.drawRoundRect(r, s * 0.24f, s * 0.24f, p)
        p.xfermode = android.graphics.PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(b, null, r, p)
        return out
    }

    private fun gradient(top: Int, bottom: Int, front: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, SIZE.toFloat(), top, bottom, Shader.TileMode.CLAMP)
        })
        c.drawBitmap(front, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** Fundo translúcido (deixa o papel de parede aparecer) com brilho em cima e o desenho do app. */
    private fun glass(front: Bitmap, dark: Boolean): Bitmap {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val (t, b) = if (dark) 0x8C10141C.toInt() to 0x66080A10 else 0x8CFFFFFF.toInt() to 0x40FFFFFF
        c.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, SIZE.toFloat(), t, b, Shader.TileMode.CLAMP)
        })
        // Brilho na metade de cima
        c.drawRect(0f, 0f, SIZE.toFloat(), SIZE * 0.5f, Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, SIZE * 0.5f, 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        })
        // Sombra leve embaixo do desenho
        val shadow = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0x33000000, PorterDuff.Mode.SRC_IN) }
        c.drawBitmap(front, 0f, SIZE * 0.025f, shadow)
        c.drawBitmap(front, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun filtered(b: Bitmap, m: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(b, null, Rect(0, 0, SIZE, SIZE), Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(m) })
        return out
    }
}
