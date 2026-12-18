package com.igor.frosthome.system

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.igor.frosthome.data.AppInfo

object SystemActions {
    /** A launcher está numa metade da tela dividida: os apps abrem na outra metade. */
    var multiWindow by androidx.compose.runtime.mutableStateOf(false)

    /** Abre o app ao lado (na outra metade da tela dividida). */
    private fun launchAdjacent(context: Context, app: AppInfo): Boolean = runCatching {
        if (app.user != android.os.Process.myUserHandle()) return false
        context.startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        )
        true
    }.getOrDefault(false)

    private fun needAccessibility(context: Context) {
        Toast.makeText(context, "Para a tela dividida, ative o Nimbus em Acessibilidade", Toast.LENGTH_LONG).show()
        runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /**
     * Tela dividida a partir de um app: abre o app, divide a tela (ele fica em cima) e a launcher
     * aparece na outra metade para você escolher o segundo app.
     */
    fun splitScreen(context: Context, app: AppInfo) {
        if (GestureService.instance == null) { needAccessibility(context); return }
        if (multiWindow) { launchAdjacent(context, app); return }
        launch(context, app, style = 0)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (!global(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)) {
                Toast.makeText(context, "Este aparelho não deixou dividir a tela", Toast.LENGTH_SHORT).show()
            }
        }, 650)
    }

    /** Abre o app "crescendo" a partir do ícone tocado. */
    /** style: 0 = padrão do sistema, 1 = crescer do ícone, 2 = revelar do ícone. */
    fun launch(context: Context, app: AppInfo, bounds: Rect? = null, view: View? = null, style: Int = 1) {
        // App de banco: desliga a acessibilidade do Nimbus antes (senão o banco se recusa a abrir)
        if (BankShield.isBank(app.packageName) && BankShield.turnOff(context)) {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ launchNow(context, app, bounds, view, style) }, 350)
            return
        }
        launchNow(context, app, bounds, view, style)
    }

    private fun launchNow(context: Context, app: AppInfo, bounds: Rect?, view: View?, style: Int) {
        // Com a tela dividida, o app abre na outra metade (a launcher continua na dela)
        if (multiWindow && launchAdjacent(context, app)) return
        runCatching {
            val opts = if (style == 4) {
                // Surgir suave: o app aparece com transparência, sem movimento
                ActivityOptions.makeCustomAnimation(context, android.R.anim.fade_in, android.R.anim.fade_out).toBundle()
            } else if (style == 3) {
                // A launcher já fez a animação (ícone virando janela): o app só aparece suave
                ActivityOptions.makeCustomAnimation(context, android.R.anim.fade_in, android.R.anim.fade_out).toBundle()
            } else if (view != null && bounds != null && !bounds.isEmpty && style != 0) {
                if (style == 2) ActivityOptions.makeClipRevealAnimation(view, bounds.left, bounds.top, bounds.width(), bounds.height()).toBundle()
                else ActivityOptions.makeScaleUpAnimation(view, bounds.left, bounds.top, bounds.width(), bounds.height()).toBundle()
            } else null
            context.getSystemService(LauncherApps::class.java)
                .startMainActivity(app.component, app.user, bounds, opts)
        }.onFailure {
            Toast.makeText(context, "Não foi possível abrir ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Abre dois apps em tela dividida: o primeiro normal e o segundo "ao lado"
     * (FLAG_ACTIVITY_LAUNCH_ADJACENT). Em aparelhos que não aceitam, abre só o primeiro.
     */
    fun launchPair(context: Context, top: AppInfo, bottom: AppInfo) {
        // Com o serviço de acessibilidade: abre o primeiro, divide a tela e põe o segundo embaixo
        if (GestureService.instance != null && !multiWindow) {
            launch(context, top, style = 0)
            val h = android.os.Handler(android.os.Looper.getMainLooper())
            h.postDelayed({ global(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN) }, 650)
            h.postDelayed({ if (!launchAdjacent(context, bottom)) launch(context, bottom) }, 1500)
            return
        }
        launch(context, top)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            runCatching {
                val i = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = bottom.component
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                            Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                    )
                }
                context.startActivity(i)
            }.onFailure {
                Toast.makeText(context, "Este aparelho não abriu a tela dividida", Toast.LENGTH_SHORT).show()
            }
        }, 450)
    }

    fun appInfo(context: Context, app: AppInfo) {
        runCatching {
            context.getSystemService(LauncherApps::class.java)
                .startAppDetailsActivity(app.component, app.user, null, null)
        }
    }

    fun uninstall(context: Context, app: AppInfo) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    @SuppressLint("WrongConstant")
    fun expandNotifications(context: Context) {
        if (GestureService.instance?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS) == true) return
        runCatching {
            val sbm = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sbm)
        }
    }

    private fun global(action: Int): Boolean = GestureService.instance?.performGlobalAction(action) == true

    @SuppressLint("WrongConstant")
    fun quickSettings(context: Context) {
        if (global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)) return
        runCatching {
            val sbm = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandSettingsPanel").invoke(sbm)
        }
    }

    fun recents(context: Context) {
        if (!global(AccessibilityService.GLOBAL_ACTION_RECENTS)) needAccessibility(context, "abrir os recentes")
    }

    fun screenshot(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)) {
            needAccessibility(context, "tirar capturas de tela")
        }
    }

    private fun needAccessibility(context: Context, what: String) {
        Toast.makeText(context, "Ative \"Nimbus gestos\" em Acessibilidade para $what", Toast.LENGTH_LONG).show()
        openAccessibilitySettings(context)
    }

    /** Pede digital/rosto/senha do aparelho. Em Android 8 (sem BiometricPrompt) libera direto. */
    fun authenticate(activity: android.app.Activity, title: String, onSuccess: () -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) { onSuccess(); return }
        runCatching {
            val builder = android.hardware.biometrics.BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle("Confirme que é você")
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> builder.setAllowedAuthenticators(
                    android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> @Suppress("DEPRECATION") builder.setDeviceCredentialAllowed(true)
                else -> builder.setNegativeButton("Cancelar", activity.mainExecutor) { _, _ -> }
            }
            builder.build().authenticate(
                android.os.CancellationSignal(),
                activity.mainExecutor,
                object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }
                },
            )
        }.onFailure { onSuccess() }
    }

    fun webSearch(context: Context, q: String) {
        val ok = runCatching {
            context.startActivity(
                Intent(Intent.ACTION_WEB_SEARCH).putExtra(android.app.SearchManager.QUERY, q).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess
        if (!ok) start(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))
    }

    fun playStoreSearch(context: Context, q: String) =
        start(context, Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(q) + "&c=apps")))

    fun openSettingsAction(context: Context, action: String) = start(context, Intent(action))

    fun lockScreen(context: Context) {
        val service = GestureService.instance
        if (service != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            Toast.makeText(
                context,
                "Ative \"Nimbus gestos\" em Acessibilidade para bloquear com toque duplo",
                Toast.LENGTH_LONG
            ).show()
            openAccessibilitySettings(context)
        }
    }

    fun openAccessibilitySettings(context: Context) = start(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    fun openHomeSettings(context: Context) = start(context, Intent(Settings.ACTION_HOME_SETTINGS))
    fun openAlarms(context: Context) = start(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
    fun openCalendar(context: Context) = start(
        context,
        Intent(Intent.ACTION_VIEW, android.provider.CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()),
    )
    /** Abre um app de clima, se houver (Samsung, Google ou o navegador com a previsão). */
    fun openWeather(context: Context) {
        val pm = context.packageManager
        val pkg = listOf("com.sec.android.daemonapp", "com.google.android.apps.weather", "com.miui.weather2")
            .firstOrNull { pm.getLaunchIntentForPackage(it) != null }
        if (pkg != null) start(context, pm.getLaunchIntentForPackage(pkg)!!)
        else webSearch(context, "previsão do tempo")
    }
    fun pickWallpaper(context: Context) =
        start(context, Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Papel de parede"))

    fun start(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

/** Serviço de acessibilidade mínimo: só executa ações globais (bloquear, notificações). */
class GestureService : AccessibilityService() {
    companion object {
        @Volatile
        var instance: GestureService? = null
            private set
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Banco aberto por outro caminho (notificação, outro app): sai da frente na hora
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString() ?: return
            if (pkg != packageName && BankShield.isBank(pkg)) BankShield.turnOff(this)
        }
    }
    override fun onInterrupt() = Unit
}
