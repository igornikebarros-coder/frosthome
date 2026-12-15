package com.igor.frosthome.widgets

import android.annotation.SuppressLint
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.abs

/** Hospeda widgets de qualquer app (de todos os perfis, incluindo trabalho). */
class WidgetController(private val context: Context) {
    val manager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val host: AppWidgetHost = FrostWidgetHost(context.applicationContext, HOST_ID)

    fun providers(): List<AppWidgetProviderInfo> {
        val profiles = runCatching { context.getSystemService(LauncherApps::class.java).profiles }.getOrNull()
            ?: listOf(Process.myUserHandle())
        val all = profiles.flatMap { user ->
            runCatching { manager.getInstalledProvidersForProfile(user) }.getOrNull() ?: emptyList()
        } + runCatching { manager.installedProviders }.getOrDefault(emptyList())
        // Remove repetidos (mesmo provedor no mesmo perfil)
        return all.distinctBy { it.provider.flattenToString() + "#" + it.profile.hashCode() }
    }

    fun info(id: Int): AppWidgetProviderInfo? = runCatching { manager.getAppWidgetInfo(id) }.getOrNull()

    fun createView(context: Context, id: Int, onLongPress: (() -> Unit)? = null): AppWidgetHostView? {
        val info = info(id) ?: return null
        return runCatching {
            host.createView(context, id, info).also { v -> (v as? FrostWidgetHostView)?.onLongPress = onLongPress }
        }.getOrNull()
    }

    /** Informa ao widget o tamanho real dele — sem isso muitos widgets ficam com layout errado. */
    /** Último tamanho enviado a cada widget: não reenvia o mesmo (cada envio faz o app redesenhar). */
    private val sentSize = HashMap<Int, Long>()

    fun applySize(view: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        if (widthDp <= 0 || heightDp <= 0) return
        val packed = (widthDp.toLong() shl 32) or heightDp.toLong()
        if (sentSize[view.appWidgetId] == packed) return
        sentSize[view.appWidgetId] = packed
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.updateAppWidgetSize(opts, listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
            } else {
                @Suppress("DEPRECATION")
                view.updateAppWidgetSize(opts, widthDp, heightDp, widthDp, heightDp)
            }
        }
    }

    fun canReconfigure(id: Int): Boolean = info(id)?.configure != null

    /** Tamanho inicial do widget em células da grade. */
    fun defaultSpan(info: AppWidgetProviderInfo, cols: Int, rows: Int): Pair<Int, Int> {
        val dm = context.resources.displayMetrics
        val (c, r) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
            info.targetCellWidth to info.targetCellHeight
        } else {
            (((info.minWidth / dm.density) + 30) / 74).toInt().coerceAtLeast(1) to
                (((info.minHeight / dm.density) + 30) / 74).toInt().coerceAtLeast(1)
        }
        return c.coerceIn(1, cols) to r.coerceIn(1, rows)
    }

    fun delete(id: Int) {
        runCatching { host.deleteAppWidgetId(id) }
    }

    fun start() = runCatching { host.startListening() }
    fun stop() = runCatching { host.stopListening() }

    companion object {
        const val HOST_ID = 2026
    }
}

class FrostWidgetHost(context: Context, id: Int) : AppWidgetHost(context, id) {
    override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        FrostWidgetHostView(context)
}

/** View de widget que detecta "pressionar e segurar" sem atrapalhar os botões do widget. */
class FrostWidgetHostView(context: Context) : AppWidgetHostView(context) {
    var onLongPress: (() -> Unit)? = null

    // Um widget de outro app com defeito não pode derrubar a launcher inteira
    override fun dispatchDraw(canvas: android.graphics.Canvas) {
        try { super.dispatchDraw(canvas) } catch (_: Throwable) { }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        try { super.onLayout(changed, left, top, right, bottom) } catch (_: Throwable) { }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        try { super.onMeasure(widthMeasureSpec, heightMeasureSpec) }
        catch (_: Throwable) { setMeasuredDimension(android.view.View.MeasureSpec.getSize(widthMeasureSpec), android.view.View.MeasureSpec.getSize(heightMeasureSpec)) }
    }
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var longPressed = false

    private val longPressRunnable = Runnable {
        if (onLongPress == null) return@Runnable
        if (parent != null && isAttachedToWindow) {
            longPressed = true
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onLongPress?.invoke()
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (longPressed) {
            if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) longPressed = false
            return true
        }
        track(ev)
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (longPressed) {
            if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) longPressed = false
            return true
        }
        track(ev)
        super.onTouchEvent(ev)
        return true
    }

    private fun track(ev: MotionEvent) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x; downY = ev.y
                removeCallbacks(longPressRunnable)
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE ->
                if (abs(ev.x - downX) > slop || abs(ev.y - downY) > slop) removeCallbacks(longPressRunnable)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(longPressRunnable)
        }
    }

    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        if (disallowIntercept) removeCallbacks(longPressRunnable)
        super.requestDisallowInterceptTouchEvent(disallowIntercept)
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        removeCallbacks(longPressRunnable)
    }
}
