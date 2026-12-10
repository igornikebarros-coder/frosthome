package com.igor.frosthome.system

import android.app.WallpaperColors
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.igor.frosthome.data.LiveWallpaper
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.Store

/**
 * Papel de parede ANIMADO do Nimbus: a mesma paisagem do papel de parede vivo, mas com
 * nuvens passando, estrelas piscando, brilho do sol, água cintilando e chuva/neve caindo.
 * Só desenha enquanto está visível (não gasta bateria com a tela apagada ou dentro de apps).
 */
class NimbusWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = NimbusEngine()

    inner class NimbusEngine : Engine() {
        private val thread = HandlerThread("nimbus-wallpaper").apply { start() }
        private val handler = Handler(thread.looper)
        private var layers: LiveWallpaper.Layers? = null
        private var key = ""
        private var visible = false
        private var width = 0
        private var height = 0
        private var parallax = 0f
        private var settings: Settings = Settings()
        private var lastCheck = 0L
        private val start = SystemClock.elapsedRealtime()

        private val frame = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) handler.postDelayed(this, FRAME_MS)
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
            super.onSurfaceChanged(holder, format, w, h)
            width = w; height = h
            handler.post { rebuild(force = true); drawFrame() }
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            handler.removeCallbacks(frame)
            if (v) handler.post { checkScene(); frame.run() }
        }

        override fun onOffsetsChanged(xOffset: Float, yOffset: Float, xStep: Float, yStep: Float, xPx: Int, yPx: Int) {
            // Profundidade ao trocar de página na tela inicial
            parallax = (0.5f - xOffset) * width * 0.12f
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(frame)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            handler.removeCallbacksAndMessages(null)
            thread.quitSafely()
            super.onDestroy()
        }

        override fun onComputeColors(): WallpaperColors? {
            val l = layers ?: return null
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) runCatching {
                WallpaperColors.fromBitmap(LiveWallpaper.render(270, 585, LiveWallpaper.nowHour(), l.weather, l.scene, l.seed))
            }.getOrNull() else null
        }

        /** A cada minuto: a hora mudou de faixa, o tempo mudou ou os ajustes mudaram? */
        private fun checkScene() {
            val now = SystemClock.elapsedRealtime()
            if (now - lastCheck < 60_000 && layers != null) return
            lastCheck = now
            rebuild(force = false)
        }

        private fun rebuild(force: Boolean) {
            if (width <= 0 || height <= 0) return
            settings = runCatching { Store(applicationContext).load().settings }.getOrDefault(settings)
            val sky = LiveWallpaper.currentSky(applicationContext, settings)
            val bucket = (LiveWallpaper.nowHour() * 4).toInt()
            val k = "${settings.liveScene}|${settings.liveSeed}|$bucket|$sky|$width|$height"
            if (!force && k == key) return
            key = k
            layers = LiveWallpaper.build(width, height, bucket / 4f, sky, settings.liveScene, settings.liveSeed)
            // Avisa a launcher (vidro) e o sistema (cores do Material You) que a imagem mudou
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) runCatching { notifyColorsChanged() }
        }

        private fun drawFrame() {
            if (visible) checkScene()
            val l = layers ?: return
            val holder = surfaceHolder
            var c: Canvas? = null
            try {
                c = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) holder.lockHardwareCanvas() else holder.lockCanvas()
                if (c != null) {
                    val t = (SystemClock.elapsedRealtime() - start) / 1000f
                    LiveWallpaper.draw(c, l, t, parallax)
                }
            } catch (_: Throwable) {
            } finally {
                if (c != null) runCatching { holder.unlockCanvasAndPost(c) }
            }
        }
    }

    companion object {
        /** ~24 quadros por segundo: as animações são lentas, então fica fluido e leve. */
        private const val FRAME_MS = 42L
    }
}
