package com.igor.frosthome.data

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Lê os apps instalados (todos os perfis) e avisa quando algo é instalado/removido. */
class AppRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private var callback: LauncherApps.Callback? = null

    suspend fun loadApps(settings: Settings, overrides: Map<String, IconOverride>): Map<String, AppInfo> = withContext(Dispatchers.Default) {
        val renderer = IconRenderer(context, settings)
        val users: List<UserHandle> = runCatching { launcherApps.profiles }.getOrNull()
            ?: listOf(Process.myUserHandle())
        val activities = users.flatMap { user ->
            (runCatching { launcherApps.getActivityList(null, user) }.getOrNull() ?: emptyList()).map { it to user }
        }.filter { (a, _) -> a.applicationInfo.packageName != context.packageName }

        // Desenha os ícones em paralelo para carregar mais rápido
        coroutineScope {
            activities.chunked(12).map { chunk ->
                async {
                    chunk.mapNotNull { (a, user) ->
                        val cn = a.componentName
                        val baseKey = "${cn.packageName}/${cn.className}"
                        val key = if (user == Process.myUserHandle()) baseKey else "$baseKey@${user.hashCode()}"
                        val ov = overrides[key]
                        // Ícone original do app (direto do APK dele), sem o tema de ícones do sistema
                        val icon = runCatching {
                            val systemIcon = if (settings.originalIcons && user == Process.myUserHandle()) originalIcon(a) else null
                            renderer.render(cn, systemIcon ?: a.getIcon(0), user, ov)
                        }.getOrNull()
                            ?: return@mapNotNull null
                        AppInfo(
                            key = key,
                            label = ov?.label ?: a.label?.toString() ?: cn.packageName,
                            packageName = cn.packageName,
                            component = cn,
                            user = user,
                            icon = icon.image,
                            color = icon.color,
                            category = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) a.applicationInfo.category else -1,
                        )
                    }
                }
            }.awaitAll().flatten().associateBy { it.key }
        }
    }

    /**
     * Lê o ícone dos recursos do próprio app. Temas de ícones do sistema (como o Theme Park da
     * One UI) trocam o ícone que o sistema entrega para as launchers; lendo direto do app,
     * a launcher mostra o ícone de verdade. null se não conseguir (aí usa o do sistema).
     */
    private fun originalIcon(a: android.content.pm.LauncherActivityInfo): android.graphics.drawable.Drawable? = runCatching {
        val pm = context.packageManager
        val ai = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) a.activityInfo
        else pm.getActivityInfo(a.componentName, 0)
        val res = pm.getResourcesForApplication(a.applicationInfo)
        val id = ai.iconResource.takeIf { it != 0 } ?: a.applicationInfo.icon
        if (id == 0) return@runCatching null
        val dpi = context.resources.displayMetrics.densityDpi
        res.getDrawableForDensity(id, maxOf(dpi, android.util.DisplayMetrics.DENSITY_XXHIGH), null)
    }.getOrNull()

    fun listen(onChange: () -> Unit) {
        val cb = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackageAdded(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackageChanged(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackagesAvailable(p: Array<out String>?, u: UserHandle?, r: Boolean) = onChange()
            override fun onPackagesUnavailable(p: Array<out String>?, u: UserHandle?, r: Boolean) = onChange()
        }
        callback = cb
        launcherApps.registerCallback(cb, Handler(Looper.getMainLooper()))
    }

    fun stop() {
        callback?.let { launcherApps.unregisterCallback(it) }
        callback = null
    }
}
