package com.igor.frosthome.data

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lê os apps instalados e avisa quando algo é instalado/removido. */
class AppRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private var callback: LauncherApps.Callback? = null

    suspend fun loadApps(): Map<String, AppInfo> = withContext(Dispatchers.IO) {
        val iconPx = (context.resources.displayMetrics.density * 64).toInt()
        val result = LinkedHashMap<String, AppInfo>()
        val users: List<UserHandle> = runCatching { launcherApps.profiles }.getOrNull()
            ?: listOf(Process.myUserHandle())
        for (user in users) {
            val list = runCatching { launcherApps.getActivityList(null, user) }.getOrNull() ?: continue
            for (a in list) {
                if (a.applicationInfo.packageName == context.packageName) continue
                val cn = a.componentName
                val baseKey = "${cn.packageName}/${cn.className}"
                val key = if (user == Process.myUserHandle()) baseKey else "$baseKey@${user.hashCode()}"
                val icon = runCatching {
                    a.getBadgedIcon(0).toBitmap(iconPx, iconPx).asImageBitmap()
                }.getOrNull() ?: continue
                result[key] = AppInfo(
                    key = key,
                    label = a.label?.toString() ?: cn.packageName,
                    packageName = cn.packageName,
                    component = cn,
                    user = user,
                    icon = icon,
                )
            }
        }
        result
    }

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
