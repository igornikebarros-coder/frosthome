package com.igor.frosthome

import android.app.Application
import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Guarda o último erro (travamento) da launcher para mostrar em Ajustes. */
class FrostApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        // Travou 2 vezes em menos de 1 minuto? Liga o modo seguro (efeitos pesados desligados)
        val prefs = getSharedPreferences("crash_guard", Context.MODE_PRIVATE)
        val times = prefs.getString("times", "")!!.split(',').mapNotNull { it.toLongOrNull() }
            .filter { System.currentTimeMillis() - it < 60_000L }
        SafeMode.triggered = times.size >= 2
        if (SafeMode.triggered) prefs.edit().remove("times").commit()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { CrashLog.save(this, thread, error) }
            runCatching {
                val now = (times + System.currentTimeMillis()).takeLast(5).joinToString(",")
                prefs.edit().putString("times", now).commit()
            }
            previous?.uncaughtException(thread, error)
        }
    }
}

/** Proteção contra travamentos seguidos: desliga os efeitos pesados uma vez e avisa. */
object SafeMode {
    @Volatile var triggered = false
}

object CrashLog {
    private fun file(context: Context) = File(context.filesDir, "ultimo_erro.txt")

    fun save(context: Context, thread: Thread, error: Throwable) {
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        val text = buildString {
            appendLine("Nimbus ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Data: ${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR")).format(Date())}")
            appendLine("Aparelho: ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Thread: ${thread.name}")
            appendLine()
            append(sw.toString().take(30_000))
        }
        file(context).writeText(text)
    }

    fun read(context: Context): String? = file(context).takeIf { it.exists() }?.readText()

    fun clear(context: Context) {
        file(context).delete()
    }
}
