package com.igor.frosthome.ui

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Animações de desbloqueio da tela inicial (estilo Orbit, Converge, Pulse, Glide e a queda do iOS). */
object UnlockAnim {
    const val FALL = "fall"
    const val ORBIT = "orbit"
    const val CONVERGE = "converge"
    const val PULSE = "pulse"
    const val GLIDE = "glide"

    val options: List<Pair<String, String>> = listOf(
        FALL to "Cair",
        ORBIT to "Órbita",
        CONVERGE to "Convergir",
        PULSE to "Pulso",
        GLIDE to "Deslizar",
    )

    fun label(key: String): String = options.firstOrNull { it.first == key }?.second ?: "Cair"
}

/** Deslocamento (px) e escala/alfa de um item durante o desbloqueio. */
class UnlockPose(val dx: Float, val dy: Float, val sc: Float, val alpha: Float)

/**
 * Pose de um item no desbloqueio.
 * [progress]: 0 = início da animação, 1 = posição final.
 * [gridOrder]: ordem do item na grade (0..1), que escalona a entrada.
 * [px], [py]: centro do item em px; [cx], [cy]: centro da tela; [sw], [sh]: tamanho da tela em px.
 */
fun unlockPose(
    mode: String,
    progress: Float,
    gridOrder: Float,
    px: Float,
    py: Float,
    cx: Float,
    cy: Float,
    sw: Float,
    sh: Float,
    density: Float,
): UnlockPose {
    val order = if (mode == UnlockAnim.PULSE) {
        // Onda que sai da região da digital, embaixo ao centro
        val ox = cx
        val oy = sh * 0.88f
        (hypot(px - ox, py - oy) / hypot(sw, sh)).coerceIn(0f, 1f)
    } else gridOrder
    val l = ((progress - order * 0.45f) / 0.55f).coerceIn(0f, 1f)
    val r = 1f - l
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val back = 1f + c3 * (l - 1f) * (l - 1f) * (l - 1f) + c1 * (l - 1f) * (l - 1f)
    val ease = 1f - (1f - l) * (1f - l) * (1f - l)

    return when (mode) {
        UnlockAnim.ORBIT -> {
            // Cada ícone começa numa órbita em volta do centro e gira até o lugar final
            val vx = px - cx
            val vy = py - cy
            val th = r * PI.toFloat() * 1.5f
            val k = 1f + r * 0.9f
            val c = cos(th)
            val s = sin(th)
            val nx = cx + (vx * c - vy * s) * k
            val ny = cy + (vx * s + vy * c) * k
            UnlockPose(nx - px, ny - py, 0.6f + 0.4f * back, l)
        }
        UnlockAnim.CONVERGE -> {
            // Os itens entram pelas bordas e se juntam no centro
            val k = 1f + r * 1.6f
            UnlockPose((px - cx) * (k - 1f), (py - cy) * (k - 1f), 0.75f + 0.25f * back, l)
        }
        UnlockAnim.PULSE -> {
            // Cada item aparece quando a onda passa, com um leve salto
            UnlockPose(0f, r * 24f * density, 0.8f + 0.2f * back, l)
        }
        UnlockAnim.GLIDE -> {
            // Entram em diagonal, de baixo à esquerda, e assentam
            UnlockPose(-r * sw * 0.35f, r * sh * 0.22f, 0.92f + 0.08f * ease, l)
        }
        else -> {
            // Queda de cima em cascata, como no iOS
            UnlockPose(0f, -r * 220f * density, 0.82f + 0.18f * back, l)
        }
    }
}

/** Atraso (ms) entre o broadcast de desbloqueio e o início da animação, até a tela de bloqueio sair. */
const val UNLOCK_DELAY_MS = 400L
