package com.igor.frosthome.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager

/** Quando economizar bateria. */
enum class EcoMode(val label: String) {
    Off("Nunca"),
    Auto("Automático"),
    Always("Sempre"),
}

/**
 * Modo economia do Nimbus: com ele ligado, pausa as animações dos widgets, os efeitos que usam o
 * sensor de movimento e deixa o papel de parede animado parado.
 * No automático liga junto com a economia de energia do Android ou com a bateria em 20% ou menos.
 */
object PowerSaver {
    /** Estado atual (lido pela tela e pelo papel de parede animado). */
    val active = androidx.compose.runtime.mutableStateOf(false)

    fun compute(context: Context, mode: EcoMode): Boolean = when (mode) {
        EcoMode.Off -> false
        EcoMode.Always -> true
        EcoMode.Auto -> {
            val pm = context.getSystemService(PowerManager::class.java)
            val sysSaver = pm?.isPowerSaveMode == true
            val i = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
            val level = i?.let {
                val l = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val sc = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                l * 100 / sc
            } ?: 100
            val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            sysSaver || (level in 0..20 && !charging)
        }
    }
}
