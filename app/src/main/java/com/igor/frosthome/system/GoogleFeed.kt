package com.igor.frosthome.system

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.os.Process
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Cliente do "feed do Google" (Discover) usando o mesmo protocolo das launchers
 * (com.google.android.libraries.launcherclient). O feed é uma janela do próprio app Google
 * que desliza por cima da launcher; a launcher só informa o quanto o dedo arrastou.
 *
 * O Google só aceita launchers autorizadas. Por isso, se houver um app "ponte" (bridge)
 * instalado, ele é usado primeiro.
 */
class GoogleFeed(private val activity: Activity) {

    enum class Status(val label: String) {
        Off("Desligado"),
        Connecting("Conectando…"),
        Ready("Conectado"),
        Blocked("O Google não liberou o feed para esta launcher"),
        Missing("Nenhum provedor do feed encontrado"),
    }

    var status by mutableStateOf(Status.Off)
        private set
    var provider by mutableStateOf<String?>(null)
        private set
    /** 0 = feed fechado, 1 = feed aberto (informado pelo próprio feed). */
    var progress by mutableFloatStateOf(0f)
        private set

    /** Chamado quando o feed termina de fechar (para a launcher voltar à 1ª página). */
    var onClosed: () -> Unit = {}

    private val main = Handler(Looper.getMainLooper())
    private var overlay: IBinder? = null
    private var bound = false
    private var scrolling = false
    val isScrolling get() = scrolling

    private val callback = object : Binder() {
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            when (code) {
                INTERFACE_TRANSACTION -> { reply?.writeString(CALLBACK); return true }
                1 -> { // overlayScrollChanged(float)
                    data.enforceInterface(CALLBACK)
                    val p = data.readFloat()
                    main.post {
                        progress = p
                        if (p <= 0.01f && !scrolling) onClosed()
                    }
                    return true
                }
                2 -> { // overlayStatusChanged(int)
                    data.enforceInterface(CALLBACK)
                    val s = data.readInt()
                    main.post { status = if (s and 1 != 0) Status.Ready else Status.Blocked }
                    return true
                }
            }
            return super.onTransact(code, data, reply, flags)
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            overlay = service
            detail = "Serviço conectado (${name?.packageName})"
            attach()
            // Se o feed não responder em alguns segundos, provavelmente o Google recusou
            main.postDelayed({
                if (status == Status.Connecting) {
                    status = Status.Blocked
                    detail = "Conectou em ${name?.packageName}, mas o feed não respondeu"
                }
            }, 5000)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            overlay = null
            status = Status.Connecting
        }
    }

    private fun intent(pkg: String?): Intent {
        val uri = Uri.parse("app://${activity.packageName}:${Process.myUid()}").buildUpon()
            .appendQueryParameter("v", "7")
            .appendQueryParameter("cv", "9")
            .build()
        return Intent(ACTION).setData(uri).also { if (pkg != null) it.setPackage(pkg) }
    }

    /** Apps que oferecem o feed. Pontes (bridges) primeiro, app Google por último. */
    fun providers(): List<String> = runCatching {
        @Suppress("DEPRECATION")
        activity.packageManager.queryIntentServices(intent(null), 0)
            .map { it.serviceInfo.packageName }
            .distinct()
            .sortedBy { if (it == GOOGLE) 1 else 0 }
    }.getOrDefault(emptyList())

    fun connect() {
        if (bound) return
        val pkg = providers().firstOrNull()
        provider = pkg
        if (pkg == null) { status = Status.Missing; return }
        status = Status.Connecting
        bound = runCatching {
            activity.bindService(intent(pkg), connection, Context.BIND_AUTO_CREATE or Context.BIND_IMPORTANT)
        }.getOrDefault(false)
        if (!bound) { status = Status.Blocked; detail = "Não foi possível conectar em $pkg" }
    }

    fun disconnect() {
        if (bound) {
            detach(false)
            runCatching { activity.unbindService(connection) }
        }
        bound = false
        overlay = null
        status = Status.Off
        provider = null
    }

    /** Último passo que deu errado (aparece na página do feed para ajudar a descobrir o problema). */
    var detail by mutableStateOf("")
        private set

    /**
     * Entrega a janela da launcher ao feed (precisa do token da janela).
     * As versões atuais do app Google usam o "windowAttached2" (com um Bundle); as antigas,
     * o "windowAttached". Manda o novo primeiro e, se não houver resposta, tenta o antigo.
     */
    fun attach() {
        val attrs = activity.window?.attributes
        if (attrs?.token == null) { detail = "Janela ainda sem token"; return }
        if (overlay == null) return
        val bundle = android.os.Bundle().apply {
            putParcelable("layout_params", attrs)
            putParcelable("configuration", activity.resources.configuration)
            putInt("client_options", OPTIONS)
        }
        call(14) {
            writeInt(1)
            bundle.writeToParcel(this, 0)
            writeStrongBinder(callback)
        }
        setState(resumed = true)
        detail = "Pedido enviado (v2)"
        main.postDelayed({
            if (status == Status.Connecting && overlay != null) {
                call(4) {
                    writeInt(1)
                    attrs.writeToParcel(this, 0)
                    writeStrongBinder(callback)
                    writeInt(OPTIONS)
                }
                call(8) {}
                detail = "Pedido enviado (v1)"
            }
        }, 1500)
    }

    /** Estado da launcher para o feed: 1 = iniciada, 2 = em primeiro plano. */
    private fun setState(resumed: Boolean) = call(16) { writeInt(if (resumed) 3 else 1) }

    /** Desconecta e conecta de novo (botão "Tentar de novo"). */
    fun retry() {
        disconnect()
        main.postDelayed({ connect() }, 300)
    }

    fun detach(changingConfig: Boolean) = call(5) { writeInt(if (changingConfig) 1 else 0) }

    fun startScroll() { if (!scrolling) { scrolling = true; call(1) {} } }
    fun scroll(p: Float) = call(2) { writeFloat(p.coerceIn(0f, 1f)) }
    fun endScroll() { if (scrolling) { scrolling = false; call(3) {} } }
    fun open() = call(9) { writeInt(1) }
    fun close() = call(6) { writeInt(1) }
    fun resume() { call(8) {}; setState(resumed = true) }
    fun pause() { call(7) {}; setState(resumed = false) }

    private inline fun call(code: Int, write: Parcel.() -> Unit) {
        val b = overlay ?: return
        val data = Parcel.obtain()
        try {
            data.writeInterfaceToken(OVERLAY)
            data.write()
            b.transact(code, data, null, IBinder.FLAG_ONEWAY)
        } catch (_: Exception) {
        } finally {
            data.recycle()
        }
    }

    companion object {
        private const val ACTION = "com.android.launcher3.WINDOW_OVERLAY"
        private const val OVERLAY = "com.google.android.libraries.launcherclient.ILauncherOverlay"
        private const val CALLBACK = "com.google.android.libraries.launcherclient.ILauncherOverlayCallback"
        private const val GOOGLE = "com.google.android.googlequicksearchbox"
        private const val OPTIONS = 1 // rolagem habilitada
    }
}
