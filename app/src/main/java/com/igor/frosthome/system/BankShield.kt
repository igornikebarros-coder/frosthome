package com.igor.frosthome.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast

/**
 * Proteção para apps de banco.
 *
 * Bancos (e apps do governo) se recusam a abrir quando encontram um serviço de acessibilidade ligado
 * de um app instalado fora da Play Store: é assim que golpes de "mão fantasma" controlam o celular.
 * O Nimbus usa acessibilidade só para gestos (bloquear a tela, tela dividida etc.), então, ao abrir
 * um banco, ele desliga a própria acessibilidade antes e religa quando você volta para a launcher.
 *
 * - Com a permissão liberada pelo computador (adb), desligar e religar é automático.
 * - Sem ela, o Nimbus só consegue se desligar; para religar, é pelos ajustes de Acessibilidade.
 */
object BankShield {
    @Volatile var enabled = true
    @Volatile var extra: Set<String> = emptySet()

    /** Começos de pacote de bancos, carteiras e apps do governo conhecidos. */
    private val PREFIXES = listOf(
        "com.itau", "br.com.itau", "br.com.bradesco", "com.bradesco", "br.com.bb.", "br.com.gabba.caixa", "br.gov.caixa",
        "com.nu.production", "br.com.intermedium", "com.santander", "br.com.santander", "com.c6bank", "br.com.c6bank",
        "com.picpay", "com.mercadopago", "br.com.uol.ps", "br.com.sicoob", "com.sicoob", "br.com.sicredi", "com.sicredi",
        "br.com.banrisul", "com.btg", "br.com.btg", "br.com.xp", "com.xp.", "br.com.neon", "br.com.bancopan", "com.bancopan",
        "br.com.original", "com.original", "br.com.safra", "com.safra", "br.com.daycoval", "br.com.bancobmg", "br.com.bmg",
        "br.com.mercantil", "br.com.bancodobrasil", "br.com.agibank", "br.com.will", "com.willbank", "br.com.ame",
        "br.com.recargapay", "com.paypal", "br.gov.", "br.com.serasa", "com.serasa", "br.com.stone", "br.com.cora",
        "br.com.nubank", "br.com.next", "br.com.digio", "br.com.bv", "br.com.sofisa", "br.com.inter", "br.com.caixa",
    )

    /** Palavras que costumam aparecer no pacote de apps financeiros. */
    private val WORDS = listOf("bank", "banco", "banking", "bancodigital", "carteira", "wallet", "pagamento", "pagbank", "pagseguro")

    fun isBank(pkg: String): Boolean {
        if (!enabled) return false
        val p = pkg.lowercase()
        if (p in extra) return true
        if (PREFIXES.any { p.startsWith(it.lowercase()) }) return true
        return p.split('.').any { seg -> WORDS.any { seg.contains(it) } }
    }

    private fun id(context: Context) = ComponentName(context, GestureService::class.java).flattenToString()

    /** Liberada pelo computador: `adb shell pm grant com.igor.frosthome android.permission.WRITE_SECURE_SETTINGS` */
    fun canAutoToggle(context: Context) =
        context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun prefs(context: Context) = context.getSharedPreferences("bank_shield", Context.MODE_PRIVATE)

    /** A acessibilidade do Nimbus está ligada nos ajustes? */
    fun serviceOn(context: Context): Boolean {
        val list = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = id(context)
        val short = me.replace(context.packageName + "/" + context.packageName, context.packageName + "/")
        return list.split(':').any { it.equals(me, true) || it.equals(short, true) }
    }

    /** Desligado por causa de um banco e ainda não religado (sem adb). */
    fun waitingManual(context: Context) = prefs(context).getBoolean("manual", false) && !serviceOn(context)

    /** Desliga a acessibilidade do Nimbus. Devolve true se estava ligada. */
    fun turnOff(context: Context): Boolean {
        val app = context.applicationContext
        if (GestureService.instance == null && !serviceOn(app)) return false
        if (canAutoToggle(app)) {
            runCatching {
                val cr = app.contentResolver
                val me = id(app)
                val short = me.replace(app.packageName + "/" + app.packageName, app.packageName + "/")
                val list = (Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: "")
                    .split(':').filter { it.isNotBlank() && !it.equals(me, true) && !it.equals(short, true) }
                Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, list.joinToString(":"))
                prefs(app).edit().putBoolean("auto", true).apply()
                return true
            }
        }
        // Sem a permissão: o serviço pode se desligar sozinho (religar é pelos ajustes)
        val svc = GestureService.instance ?: return false
        prefs(app).edit().putBoolean("manual", true).apply()
        svc.disableSelf()
        if (!prefs(app).getBoolean("told", false)) {
            prefs(app).edit().putBoolean("told", true).apply()
            Toast.makeText(app, "Nimbus desligou os gestos para o banco abrir. Veja Ajustes → Proteção para bancos.", Toast.LENGTH_LONG).show()
        }
        return true
    }

    /** Ao voltar para a launcher: religa se foi o Nimbus que desligou (só com a permissão do adb). */
    fun restore(context: Context) {
        val app = context.applicationContext
        val p = prefs(app)
        if (serviceOn(app)) { p.edit().putBoolean("manual", false).putBoolean("auto", false).apply(); return }
        if (!p.getBoolean("auto", false) && !p.getBoolean("manual", false)) return
        if (!canAutoToggle(app)) return
        runCatching {
            val cr = app.contentResolver
            val cur = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            val list = cur.split(':').filter { it.isNotBlank() } + id(app)
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, list.joinToString(":"))
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            p.edit().putBoolean("auto", false).putBoolean("manual", false).apply()
        }
    }
}
