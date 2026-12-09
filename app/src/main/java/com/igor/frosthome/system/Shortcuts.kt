package com.igor.frosthome.system

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.igor.frosthome.data.AppInfo

/** Atalho de app (ex.: "Nova conversa"), igual aos do Pixel/Samsung ao segurar o ícone. */
class AppShortcut(val info: ShortcutInfo, val label: String, val icon: ImageBitmap?)

object Shortcuts {
    /** Só funciona quando a FrostHome é a launcher padrão (regra do Android). */
    fun available(context: Context): Boolean =
        runCatching { context.getSystemService(LauncherApps::class.java).hasShortcutHostPermission() }.getOrDefault(false)

    fun forApp(context: Context, app: AppInfo): List<AppShortcut> {
        val la = context.getSystemService(LauncherApps::class.java)
        if (!available(context)) return emptyList()
        val q = LauncherApps.ShortcutQuery()
            .setPackage(app.packageName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        val list = runCatching { la.getShortcuts(q, app.user) }.getOrNull() ?: return emptyList()
        val dpi = context.resources.displayMetrics.densityDpi
        val px = (context.resources.displayMetrics.density * 32).toInt()
        return list
            .filter { it.isEnabled && (it.activity == null || it.activity == app.component) }
            .sortedWith(compareBy({ !it.isDynamic }, { it.rank }))
            .distinctBy { it.id }
            .take(5)
            .map { s ->
                AppShortcut(
                    info = s,
                    label = (s.shortLabel ?: s.longLabel ?: "").toString(),
                    icon = runCatching { la.getShortcutIconDrawable(s, dpi)?.toBitmap(px, px)?.asImageBitmap() }.getOrNull(),
                )
            }
    }

    fun start(context: Context, s: AppShortcut, bounds: Rect? = null) {
        runCatching { context.getSystemService(LauncherApps::class.java).startShortcut(s.info, bounds, null) }
    }
}
