package com.igor.frosthome

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.igor.frosthome.system.GoogleFeed
import com.igor.frosthome.ui.FrostTheme
import com.igor.frosthome.ui.LauncherRoot
import com.igor.frosthome.widgets.WidgetController

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private lateinit var widgets: WidgetController
    private lateinit var feed: GoogleFeed

    private var pendingWidgetId = -1
    private var pendingWidgetInfo: AppWidgetProviderInfo? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (SafeMode.triggered && savedInstanceState == null) {
            android.widget.Toast.makeText(this, "O Nimbus travou seguidas vezes: os efeitos pesados foram desligados", android.widget.Toast.LENGTH_LONG).show()
        }
        // Ícones da barra de status sempre claros sobre o papel de parede
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        widgets = WidgetController(this)
        // Os widgets ficam sempre "ouvindo": se parassem ao apagar a tela, todos se redesenhariam
        // ao desbloquear (o tremido/branco na transição da tela de bloqueio)
        widgets.start()
        feed = GoogleFeed(this)
        useHighestRefreshRate()
        pendingWidgetId = savedInstanceState?.getInt(KEY_PENDING, -1) ?: -1
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            // Girar a tela: automática, sempre em pé ou sempre deitada
            androidx.compose.runtime.LaunchedEffect(state.settings.rotation) {
                requestedOrientation = when (state.settings.rotation) {
                    com.igor.frosthome.data.ScreenRotation.Auto -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_USER
                    com.igor.frosthome.data.ScreenRotation.Portrait -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
                    com.igor.frosthome.data.ScreenRotation.Landscape -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
                }
            }
            FrostTheme(state.settings) {
                LauncherRoot(
                    vm = vm,
                    widgets = widgets,
                    onAddWidget = ::beginAddWidget,
                    onReconfigureWidget = ::reconfigureWidget,
                    feed = feed,
                )
            }
        }
    }


    override fun onResume() {
        super.onResume()
        com.igor.frosthome.system.SystemActions.multiWindow = isInMultiWindowMode
        // Voltou para a launcher: religa os gestos se foram desligados por causa de um banco
        com.igor.frosthome.system.BankShield.restore(this)
        feed.resume()
        // Religa o serviço de notificações se o Android não religou depois da atualização
        com.igor.frosthome.system.NotificationHub.rebind(this)
    }

    override fun onPause() {
        super.onPause()
        feed.pause()
        vm.flush()
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        com.igor.frosthome.system.SystemActions.multiWindow = isInMultiWindowMode
    }

    override fun onStop() {
        super.onStop()
        vm.flush()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        feed.attach()
    }

    override fun onDetachedFromWindow() {
        feed.detach(isChangingConfigurations)
        super.onDetachedFromWindow()
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) widgets.stop()
        feed.disconnect()
        super.onDestroy()
    }

    /** Usa a maior taxa de atualização da tela (90/120 Hz) para tudo ficar mais fluido. */
    private fun useHighestRefreshRate() {
        runCatching {
            val d = (if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) this.display
            else @Suppress("DEPRECATION") windowManager.defaultDisplay) ?: return
            val cur = d.mode
            val best = d.supportedModes
                .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
                .maxByOrNull { it.refreshRate } ?: return
            window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home pressionado com a launcher já na frente
        if (intent.action == Intent.ACTION_MAIN) vm.onHomePressed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PENDING, pendingWidgetId)
    }

    // ---------- Widgets ----------

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun beginAddWidget(info: AppWidgetProviderInfo) {
        val id = runCatching { widgets.host.allocateAppWidgetId() }.getOrElse {
            toast("Não foi possível criar o widget"); return
        }
        pendingWidgetId = id
        pendingWidgetInfo = info
        val allowed = runCatching {
            widgets.manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)
        }.getOrDefault(false)
        if (allowed) {
            configureOrAdd(id, info)
        } else {
            // Pede a permissão de widgets ao usuário (diálogo do sistema, aparece uma vez)
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            runCatching {
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQ_BIND)
            }.onFailure {
                widgets.delete(id)
                toast("O aparelho não deixou adicionar este widget")
            }
        }
    }

    /** Coloca o widget na página atual (ou na próxima com espaço) e mostra onde ele foi parar. */
    private fun placeWidget(id: Int, info: AppWidgetProviderInfo?) {
        if (widgets.info(id) == null) {
            widgets.delete(id)
            toast("O widget não foi liberado pelo sistema. Tente de novo e toque em \"Permitir\".")
            return
        }
        val st = vm.state.value.settings
        val (w, h) = info?.let { widgets.defaultSpan(it, st.homeColumns, st.homeRows) } ?: (st.homeColumns to 2)
        vm.addWidget(id, w, h)
    }

    private fun reconfigureWidget(id: Int) {
        runCatching {
            widgets.host.startAppWidgetConfigureActivityForResult(this, id, 0, REQ_RECONFIG, null)
        }.onFailure {
            toast("Este widget não pode ser configurado")
        }
    }

    /** Configuração é opcional nos widgets novos (Samsung, Google…): nesses, adiciona direto. */
    private fun configIsOptional(info: AppWidgetProviderInfo?): Boolean =
        info != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0

    private fun configureOrAdd(id: Int, info: AppWidgetProviderInfo?) {
        if (info?.configure != null && !configIsOptional(info)) {
            runCatching {
                widgets.host.startAppWidgetConfigureActivityForResult(this, id, 0, REQ_CONFIG, null)
            }.onFailure { placeWidget(id, info) } // tela de configuração bloqueada: adiciona assim mesmo
        } else {
            placeWidget(id, info)
        }
    }

    @Deprecated("Usado para os fluxos de widget do sistema")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        // Alguns aparelhos devolvem o id errado/vazio: o id que nós pedimos é o confiável
        val id = if (pendingWidgetId != -1) pendingWidgetId
        else data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (id == -1) return
        val info = pendingWidgetInfo ?: widgets.info(id)
        when (requestCode) {
            REQ_BIND -> {
                // Alguns aparelhos devolvem "cancelado" mas liberam o widget mesmo assim
                if (resultCode == RESULT_OK || widgets.info(id) != null) configureOrAdd(id, info)
                else { widgets.delete(id); toast("Permissão para o widget negada") }
            }
            REQ_CONFIG -> {
                when {
                    resultCode == RESULT_OK -> placeWidget(id, info)
                    // Configuração cancelada: se o widget funciona sem ela, adiciona mesmo assim
                    info != null && (configIsOptional(info) || Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                        (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0) -> placeWidget(id, info)
                    else -> { widgets.delete(id); toast("Configuração do widget cancelada") }
                }
            }
            REQ_RECONFIG -> Unit // o widget se atualiza sozinho
        }
        if (requestCode != REQ_RECONFIG) { pendingWidgetId = -1; pendingWidgetInfo = null }
    }

    companion object {
        private const val REQ_BIND = 101
        private const val REQ_CONFIG = 102
        private const val REQ_RECONFIG = 103
        private const val KEY_PENDING = "pending_widget"
    }
}
