package com.igor.frosthome.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Controla a gaveta: 0 = fechada, 1 = aberta. Segue o dedo e termina com mola. */
class DrawerController(private val scope: CoroutineScope) {
    var progress by mutableFloatStateOf(0f)
        private set
    var heightPx = 2000f
    private var job: Job? = null

    val isOpen get() = progress > 0.001f
    val fullyOpen get() = progress > 0.999f

    fun dragBy(dyPx: Float) {
        job?.cancel()
        progress = (progress - dyPx / heightPx).coerceIn(0f, 1f)
    }

    fun settle(velocityY: Float) {
        val target = when {
            velocityY < -900f -> 1f
            velocityY > 900f -> 0f
            progress > 0.45f -> 1f
            else -> 0f
        }
        animateTo(target, -velocityY / heightPx)
    }

    fun open() = animateTo(1f)
    fun close() = animateTo(0f)

    private fun animateTo(target: Float, velocity: Float = 0f) {
        job?.cancel()
        job = scope.launch {
            animate(
                initialValue = progress,
                targetValue = target,
                initialVelocity = velocity,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            ) { v, _ -> progress = v.coerceIn(0f, 1f) }
        }
    }

    /** Puxar a lista para baixo quando ela já está no topo fecha a gaveta acompanhando o dedo. */
    val nestedScroll = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < 0 && progress < 1f && source == NestedScrollSource.UserInput) {
                dragBy(available.y)
                return Offset(0f, available.y)
            }
            return Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (available.y > 0 && source == NestedScrollSource.UserInput) {
                dragBy(available.y)
                return Offset(0f, available.y)
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (progress < 1f) {
                settle(available.y)
                return available
            }
            return Velocity.Zero
        }
    }
}
