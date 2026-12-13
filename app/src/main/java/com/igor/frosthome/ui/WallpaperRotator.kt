package com.igor.frosthome.ui

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Papel de parede que troca sozinho: o usuário escolhe várias fotos e o Nimbus passa para a
 * próxima a cada X horas (conferido sempre que a tela inicial volta a aparecer, sem serviço
 * rodando em segundo plano, então não gasta bateria).
 */
object WallpaperRotator {
    private const val PREFS = "wall_rotate"

    fun photos(context: Context): List<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("uris", "")!!.split('\n').filter { it.isNotBlank() }

    fun setPhotos(context: Context, uris: List<Uri>) {
        uris.forEach { u -> runCatching { context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("uris", uris.joinToString("\n") { it.toString() })
            .putInt("index", -1).putLong("time", 0L).apply()
    }

    /** Troca para a próxima foto se já passou o intervalo (ou sempre, com [force]). */
    suspend fun next(context: Context, force: Boolean = false, hours: Int = 0): Boolean = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val list = photos(context)
        if (list.isEmpty()) return@withContext false
        if (!force) {
            if (hours <= 0) return@withContext false
            if (System.currentTimeMillis() - prefs.getLong("time", 0L) < hours * 3_600_000L) return@withContext false
        }
        val i = (prefs.getInt("index", -1) + 1).mod(list.size)
        val ok = runCatching {
            val uri = Uri.parse(list[i])
            val dm = context.resources.displayMetrics
            val target = maxOf(dm.widthPixels, dm.heightPixels)
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var sample = 1
            while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= target) sample *= 2
            val bmp: Bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching false
            WallpaperManager.getInstance(context).setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
            true
        }.getOrDefault(false)
        if (ok) {
            prefs.edit().putInt("index", i).putLong("time", System.currentTimeMillis()).apply()
            Backdrop.requestReload()
        }
        ok
    }
}
