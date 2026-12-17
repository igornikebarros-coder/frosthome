package com.igor.frosthome.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.igor.frosthome.system.GestureService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * "Print" do papel de parede: a launcher some por um instante, o serviço de acessibilidade
 * tira um print da tela (só o papel de parede aparece) e essa imagem vira o fundo que o vidro
 * desfoca e refrata. Serve para papéis de parede animados de outros apps (KLWP etc.) e para
 * quando a leitura do papel de parede do sistema não é permitida.
 */
object WallpaperCapture {
    private const val FILE = "captured_wallpaper.jpg"
    private const val PREFS = "wall_capture"

    /** true enquanto o print é tirado: a interface inteira fica invisível. */
    var hiding by mutableStateOf(false)
        private set

    @Volatile private var busy = false

    enum class Result { Ok, NeedService, Unsupported, Failed }

    fun file(context: Context) = File(context.filesDir, FILE)

    // Print da tela desligado: bancos bloqueiam apps com acessibilidade que tira print
    val supported get() = false

    /** Papel de parede animado de outro app (não dá para ler a imagem dele). */
    fun thirdPartyLive(context: Context): Boolean = runCatching {
        val info = WallpaperManager.getInstance(context).wallpaperInfo
        info != null && info.packageName != context.packageName
    }.getOrDefault(false)

    private fun systemReadable(context: Context): Boolean =
        runCatching { WallpaperManager.getInstance(context).drawable != null }.getOrDefault(false)

    private fun wallpaperKey(context: Context): String = runCatching {
        val wm = WallpaperManager.getInstance(context)
        val comp = wm.wallpaperInfo?.component?.flattenToString() ?: "static"
        val id = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) else 0
        "$comp#$id"
    }.getOrDefault("?")

    /** O vidro deve usar o print em vez do papel de parede do sistema? */
    fun shouldUse(context: Context): Boolean =
        file(context).exists() && (thirdPartyLive(context) || !systemReadable(context))

    fun load(context: Context, maxSide: Int): Bitmap? = runCatching {
        val f = file(context)
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, o)
        var sample = 1
        while (maxOf(o.outWidth, o.outHeight) / sample > maxSide * 2) sample *= 2
        BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    /** Tirar um print sozinho (sem pedir)? Só quando precisa e o papel de parede mudou desde o último. */
    fun shouldAutoCapture(context: Context): Boolean {
        if (!supported || GestureService.instance == null) return false
        if (!thirdPartyLive(context) && systemReadable(context)) return false
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("key", null)
        return !file(context).exists() || last != wallpaperKey(context)
    }

    suspend fun capture(context: Context): Result {
        if (!supported) return Result.Unsupported
        val service = GestureService.instance ?: return Result.NeedService
        if (busy) return Result.Failed
        busy = true
        try {
            hiding = true
            delay(380) // espera a interface sumir da tela
            val shot = service.captureScreen()
            hiding = false
            shot ?: return Result.Failed
            withContext(Dispatchers.IO) {
                val clean = coverBars(context, shot)
                file(context).outputStream().use { clean.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("key", wallpaperKey(context)).apply()
            }
            Backdrop.requestReload()
            return Result.Ok
        } finally {
            hiding = false
            busy = false
        }
    }

    /** Barra de status e de navegação aparecem no print: cobre com a faixa logo ao lado. */
    private fun coverBars(context: Context, src: Bitmap): Bitmap {
        val res = context.resources
        fun dim(name: String): Int {
            val id = res.getIdentifier(name, "dimen", "android")
            return if (id > 0) res.getDimensionPixelSize(id) else 0
        }
        val top = dim("status_bar_height").coerceIn(0, src.height / 6)
        val bottom = dim("navigation_bar_height").coerceIn(0, src.height / 6)
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        if (top > 0) c.drawBitmap(src, Rect(0, top, src.width, top * 2), Rect(0, 0, src.width, top), null)
        if (bottom > 0) {
            val h = src.height
            c.drawBitmap(src, Rect(0, h - bottom * 2, src.width, h - bottom), Rect(0, h - bottom, src.width, h), null)
        }
        return out
    }
}

/** Print da tela inteira pelo serviço de acessibilidade (Android 11+). */
suspend fun GestureService.captureScreen(): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
    return suspendCancellableCoroutine { cont ->
        runCatching {
            takeScreenshot(
                android.view.Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : android.accessibilityservice.AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(result: android.accessibilityservice.AccessibilityService.ScreenshotResult) {
                        val hw = Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace)
                        val sw = hw?.copy(Bitmap.Config.ARGB_8888, false)
                        result.hardwareBuffer.close()
                        if (cont.isActive) cont.resume(sw)
                    }

                    override fun onFailure(errorCode: Int) {
                        if (cont.isActive) cont.resume(null)
                    }
                },
            )
        }.onFailure { if (cont.isActive) cont.resume(null) }
    }
}
