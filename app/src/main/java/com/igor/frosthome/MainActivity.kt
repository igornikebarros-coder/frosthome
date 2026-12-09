package com.igor.frosthome

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.igor.frosthome.ui.FrostTheme
import com.igor.frosthome.ui.LauncherRoot
import com.igor.frosthome.widgets.WidgetController

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private lateinit var widgets: WidgetController

    private var pendingWidgetId = -1
    private var pendingWidgetInfo: AppWidgetProviderInfo? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ícones da barra de status sempre claros sobre o papel de parede
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        widgets = WidgetController(this)
        pendingWidgetId = savedInstanceState?.getInt(KEY_PENDING, -1) ?: -1
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            FrostTheme(state.settings) {
                LauncherRoot(
                    vm = vm,
                    widgets = widgets,
                    onAddWidget = ::beginAddWidget,
                    onReconfigureWidget = ::reconfigureWidget,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgets.start()
    }

    override fun onStop() {
        super.onStop()
        widgets.stop()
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

    private fun beginAddWidget(info: AppWidgetProviderInfo) {
        val id = widgets.host.allocateAppWidgetId()
        pendingWidgetId = id
        pendingWidgetInfo = info
        val allowed = runCatching {
            widgets.manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)
        }.getOrDefault(false)
        if (allowed) {
            configureOrAdd(id, info)
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            runCatching {
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQ_BIND)
            }.onFailure {
                widgets.delete(id)
                Toast.makeText(this, "Não foi possível adicionar o widget", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Coloca o widget na página atual, com o tamanho inicial que ele pede (em células). */
    private fun placeWidget(id: Int, info: AppWidgetProviderInfo?) {
        val st = vm.state.value.settings
        val (w, h) = info?.let { widgets.defaultSpan(it, st.homeColumns, st.homeRows) } ?: (st.homeColumns to 2)
        vm.addWidget(id, w, h)
    }

    private fun reconfigureWidget(id: Int) {
        runCatching {
            widgets.host.startAppWidgetConfigureActivityForResult(this, id, 0, REQ_RECONFIG, null)
        }.onFailure {
            Toast.makeText(this, "Este widget não pode ser configurado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun configureOrAdd(id: Int, info: AppWidgetProviderInfo?) {
        val configurable = info?.configure != null
        if (configurable) {
            runCatching {
                widgets.host.startAppWidgetConfigureActivityForResult(this, id, 0, REQ_CONFIG, null)
            }.onFailure { placeWidget(id, info) }
        } else {
            placeWidget(id, info)
        }
    }

    @Deprecated("Usado para os fluxos de widget do sistema")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
        if (id == -1) return
        when (requestCode) {
            REQ_BIND -> {
                if (resultCode == RESULT_OK) configureOrAdd(id, pendingWidgetInfo ?: widgets.info(id))
                else widgets.delete(id)
            }
            REQ_CONFIG -> {
                if (resultCode == RESULT_OK) placeWidget(id, pendingWidgetInfo ?: widgets.info(id)) else widgets.delete(id)
            }
            REQ_RECONFIG -> Unit // o widget se atualiza sozinho
        }
    }

    companion object {
        private const val REQ_BIND = 101
        private const val REQ_CONFIG = 102
        private const val REQ_RECONFIG = 103
        private const val KEY_PENDING = "pending_widget"
    }
}
