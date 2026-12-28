package com.igor.frosthome.ui

import android.app.WallpaperManager
import android.app.WallpaperColors
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Cor de destaque do sistema; não captura nem lê pixels da tela. */
object WallpaperAccent {
    var color: Color? by mutableStateOf(null)
}

@Composable
fun WallpaperAccentEffect(enabled: Boolean) {
    val ctx = LocalContext.current
    DisposableEffect(ctx, enabled) {
        WallpaperAccent.color = null
        if (!enabled || Build.VERSION.SDK_INT < 27) {
            onDispose { WallpaperAccent.color = null }
        } else {
            val manager = WallpaperManager.getInstance(ctx)
            fun apply(colors: WallpaperColors?) {
                WallpaperAccent.color = colors?.primaryColor?.toArgb()?.let { argb ->
                    val hsv = FloatArray(3)
                    android.graphics.Color.colorToHSV(argb, hsv)
                    Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], 0.55f, 0.95f)))
                }
            }
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if (which and WallpaperManager.FLAG_SYSTEM != 0) apply(colors)
            }
            runCatching { apply(manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)) }
            val registered = runCatching { manager.addOnColorsChangedListener(listener, android.os.Handler(android.os.Looper.getMainLooper())) }.isSuccess
            onDispose {
                if (registered) runCatching { manager.removeOnColorsChangedListener(listener) }
                WallpaperAccent.color = null
            }
        }
    }
}
