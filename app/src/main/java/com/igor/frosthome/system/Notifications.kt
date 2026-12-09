package com.igor.frosthome.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Estado das notificações compartilhado entre o serviço e a interface. */
object NotificationHub {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    /** Notificações ativas por pacote (para os contadores nos ícones). */
    val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

    private val _statsVersion = MutableStateFlow(0)
    /** Muda sempre que as estatísticas são atualizadas. */
    val statsVersion: StateFlow<Int> = _statsVersion.asStateFlow()

    internal fun publish(counts: Map<String, Int>) { _counts.value = counts }
    internal fun statsChanged() { _statsVersion.value++ }

    fun hasAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun openAccessSettings(context: Context) {
        val cn = ComponentName(context, NotificationCounter::class.java)
        val detail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, cn.flattenToString())
        } else null
        val generic = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
        for (i in listOfNotNull(detail, generic)) {
            val ok = runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
            if (ok) return
        }
    }
}

/** Conta quantas notificações cada app enviou (hoje e no total). */
class NotificationStats(context: Context) {
    private val prefs = context.getSharedPreferences("notif_stats", Context.MODE_PRIVATE)

    data class Stat(val packageName: String, val today: Int, val total: Int)

    private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    @Synchronized
    fun record(pkg: String) {
        val total = JSONObject(prefs.getString("total", "{}") ?: "{}")
        val day = today()
        val todayMap = if (prefs.getString("day", "") == day) JSONObject(prefs.getString("today", "{}") ?: "{}") else JSONObject()
        total.put(pkg, total.optInt(pkg, 0) + 1)
        todayMap.put(pkg, todayMap.optInt(pkg, 0) + 1)
        prefs.edit()
            .putString("total", total.toString())
            .putString("today", todayMap.toString())
            .putString("day", day)
            .putLong("since", prefs.getLong("since", System.currentTimeMillis()))
            .apply()
    }

    fun all(): List<Stat> {
        val total = JSONObject(prefs.getString("total", "{}") ?: "{}")
        val todayMap = if (prefs.getString("day", "") == today()) JSONObject(prefs.getString("today", "{}") ?: "{}") else JSONObject()
        return total.keys().asSequence().map { k -> Stat(k, todayMap.optInt(k, 0), total.optInt(k, 0)) }
            .sortedByDescending { it.total }
            .toList()
    }

    fun since(): Long = prefs.getLong("since", 0L)

    fun reset() {
        prefs.edit().clear().apply()
    }
}

/** Serviço que o Android chama a cada notificação (precisa da permissão "Acesso a notificações"). */
class NotificationCounter : NotificationListenerService() {
    private val stats by lazy { NotificationStats(applicationContext) }
    private var activeKeys = emptySet<String>()

    override fun onListenerConnected() {
        recompute()
    }

    override fun onListenerDisconnected() {
        NotificationHub.publish(emptyMap())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (countable(sbn) && sbn.key !in activeKeys) {
            stats.record(sbn.packageName)
            NotificationHub.statsChanged()
        }
        recompute()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        recompute()
    }

    private fun countable(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification ?: return false
        if (sbn.isOngoing) return false
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return false
        return sbn.packageName != packageName
    }

    private fun recompute() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val counts = HashMap<String, Int>()
        val keys = HashSet<String>()
        for (sbn in active) {
            if (!countable(sbn)) continue
            keys += sbn.key
            val n = sbn.notification.number.coerceAtLeast(1)
            counts[sbn.packageName] = (counts[sbn.packageName] ?: 0) + n
        }
        activeKeys = keys
        NotificationHub.publish(counts)
    }
}
