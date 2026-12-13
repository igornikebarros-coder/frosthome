package com.igor.frosthome.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ícones próprios do Nimbus (no lugar dos emojis): traço fino e arredondado, mesma espessura
 * em todos, desenhados em vetor — iguais em qualquer celular e combinando com o vidro.
 * Coordenadas numa grade de 24×24.
 */
enum class Glyph {
    Sun, Moon, PartlyDay, PartlyNight, Cloud, Rain, Drizzle, Storm, Snow, Fog, Thermometer,
    Flashlight, Internet, DoNotDisturb, Volume, Bluetooth, Brightness,
    Phone, Headphones, Watch, Keyboard,
    Alarm, Timer, Message, Route, Check, Search, Star,
}

/** Ícone do tempo pelo código do Open-Meteo. */
fun weatherGlyph(code: Int?, night: Boolean = false): Glyph = when (code) {
    null -> Glyph.Thermometer
    0 -> if (night) Glyph.Moon else Glyph.Sun
    1, 2 -> if (night) Glyph.PartlyNight else Glyph.PartlyDay
    3 -> Glyph.Cloud
    45, 48 -> Glyph.Fog
    in 51..57 -> Glyph.Drizzle
    in 61..67, in 80..82 -> Glyph.Rain
    in 71..77, 85, 86 -> Glyph.Snow
    in 95..99 -> Glyph.Storm
    else -> Glyph.Cloud
}

/** É de noite agora? (para lua no lugar do sol) */
fun isNightNow(): Boolean = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY).let { it < 6 || it >= 19 }

@Composable
fun GlyphIcon(glyph: Glyph, size: Dp, modifier: Modifier = Modifier, color: Color = Color.White, filled: Boolean = false) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val st = Stroke(width = 1.7f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = color) = drawLine(c, p(x1, y1), p(x2, y2), st.width, StrokeCap.Round)
        fun circle(cx: Float, cy: Float, r: Float, fill: Boolean = false) =
            if (fill) drawCircle(color, r * u, p(cx, cy)) else drawCircle(color, r * u, p(cx, cy), style = st)
        fun path(fill: Boolean = false, build: Path.() -> Unit) {
            val pa = Path().apply(build)
            if (fill) drawPath(pa, color) else drawPath(pa, color, style = st)
        }
        fun Path.m(x: Float, y: Float) = moveTo(x * u, y * u)
        fun Path.l(x: Float, y: Float) = lineTo(x * u, y * u)
        fun Path.q(cx: Float, cy: Float, x: Float, y: Float) = quadraticBezierTo(cx * u, cy * u, x * u, y * u)
        fun Path.c(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) = cubicTo(x1 * u, y1 * u, x2 * u, y2 * u, x * u, y * u)

        // Nuvem: base reta com três "bolhas" (dx/dy desloca, sc escala)
        fun cloud(dx: Float = 0f, dy: Float = 0f, sc: Float = 1f) = path {
            fun X(x: Float) = dx + 12f + (x - 12f) * sc
            fun Y(y: Float) = dy + 14f + (y - 14f) * sc
            m(X(7f), Y(18f)); l(X(17.5f), Y(18f))
            c(X(20f), Y(18f), X(21.5f), Y(16.2f), X(21f), Y(14.2f))
            c(X(20.6f), Y(12.4f), X(19f), Y(11.3f), X(17.2f), Y(11.5f))
            c(X(16.4f), Y(8.6f), X(13.6f), Y(7f), X(10.8f), Y(7.8f))
            c(X(8.6f), Y(8.4f), X(7.2f), Y(10.3f), X(7.1f), Y(12.4f))
            c(X(4.8f), Y(12.5f), X(3f), Y(14.3f), X(3.2f), Y(16.2f))
            c(X(3.4f), Y(17.3f), X(4.6f), Y(18f), X(7f), Y(18f))
        }
        fun sun(cx: Float, cy: Float, r: Float, rays: Boolean = true) {
            circle(cx, cy, r)
            if (rays) for (i in 0 until 8) {
                val a = i * PI.toFloat() / 4
                line(cx + cos(a) * (r + 2.2f), cy + sin(a) * (r + 2.2f), cx + cos(a) * (r + 3.8f), cy + sin(a) * (r + 3.8f))
            }
        }
        fun moon(cx: Float, cy: Float, r: Float) = path {
            // Crescente: arco externo e arco interno
            m(cx + r * 0.35f, cy - r)
            c(cx - r * 1.35f, cy - r * 0.9f, cx - r * 1.2f, cy + r * 1.3f, cx + r * 0.9f, cy + r * 0.6f)
            c(cx - r * 0.35f, cy + r * 0.4f, cx - r * 0.45f, cy - r * 0.6f, cx + r * 0.35f, cy - r)
        }
        fun drops(n: Int, short: Boolean) {
            val xs = listOf(8f, 12f, 16f).take(n)
            xs.forEach { x -> line(x, 20f, x - 1f, if (short) 21.6f else 23f) }
        }

        when (glyph) {
            Glyph.Sun -> sun(12f, 12f, 4.2f)
            Glyph.Moon -> moon(12f, 12f, 7f)
            Glyph.PartlyDay -> { sun(9f, 8.5f, 3f, rays = true); cloud(1.5f, 2f, 0.82f) }
            Glyph.PartlyNight -> { moon(8.5f, 8f, 4.5f); cloud(1.5f, 2f, 0.82f) }
            Glyph.Cloud -> cloud()
            Glyph.Rain -> { cloud(0f, -3f); drops(3, short = false) }
            Glyph.Drizzle -> { cloud(0f, -3f); drops(2, short = true) }
            Glyph.Storm -> {
                cloud(0f, -3f)
                path { m(12.5f, 15.5f); l(10f, 19.5f); l(13f, 19.5f); l(11f, 23f) }
            }
            Glyph.Snow -> {
                cloud(0f, -3f)
                listOf(8f, 12f, 16f).forEach { x -> circle(x, 20.5f, 0.9f, fill = true) }
            }
            Glyph.Fog -> {
                cloud(0f, -4f)
                line(4f, 18f, 20f, 18f); line(6f, 21f, 18f, 21f)
            }
            Glyph.Thermometer -> {
                path { m(10f, 14f); l(10f, 5f); c(10f, 2.5f, 14f, 2.5f, 14f, 5f); l(14f, 14f) }
                circle(12f, 17f, 3.6f)
                line(12f, 9f, 12f, 15f)
            }
            Glyph.Flashlight -> {
                path(fill = filled) { m(8f, 3f); l(16f, 3f); l(16f, 7f); l(14f, 10f); l(14f, 21f); l(10f, 21f); l(10f, 10f); l(8f, 7f); close() }
                line(8f, 7f, 16f, 7f)
                if (!filled) circle(12f, 14f, 0.8f, fill = true)
            }
            Glyph.Internet -> {
                // Sinal: quatro barras
                listOf(5f to 17f, 9f to 13.5f, 13f to 10f, 17f to 6f).forEachIndexed { i, (x, top) ->
                    drawRoundRect(color.copy(alpha = if (filled || i < 3) 1f else 0.45f), topLeft = p(x, top), size = Size(2.4f * u, (20f - top) * u), cornerRadius = CornerRadius(1.2f * u))
                }
            }
            Glyph.DoNotDisturb -> {
                circle(12f, 12f, 8.5f, fill = filled)
                line(8f, 12f, 16f, 12f, if (filled) Color(0xFF1A1F2B) else color)
            }
            Glyph.Volume -> {
                path(fill = filled) { m(4f, 9.5f); l(7.5f, 9.5f); l(12f, 5.5f); l(12f, 18.5f); l(7.5f, 14.5f); l(4f, 14.5f); close() }
                drawArc(color, -45f, 90f, false, topLeft = p(11f, 8f), size = Size(6f * u, 8f * u), style = st)
                drawArc(color, -50f, 100f, false, topLeft = p(11f, 4.5f), size = Size(10f * u, 15f * u), style = st)
            }
            Glyph.Bluetooth -> path { m(7f, 7.5f); l(16.5f, 16f); l(12f, 20.5f); l(12f, 3.5f); l(16.5f, 8f); l(7f, 16.5f) }
            Glyph.Brightness -> {
                circle(12f, 12f, 4f, fill = filled)
                for (i in 0 until 8) {
                    val a = i * PI.toFloat() / 4
                    line(12f + cos(a) * 6.5f, 12f + sin(a) * 6.5f, 12f + cos(a) * 8.5f, 12f + sin(a) * 8.5f)
                }
            }
            Glyph.Phone -> {
                drawRoundRect(color, topLeft = p(7f, 2.5f), size = Size(10f * u, 19f * u), cornerRadius = CornerRadius(2.5f * u), style = st)
                line(10.5f, 18.5f, 13.5f, 18.5f)
            }
            Glyph.Headphones -> {
                drawArc(color, 180f, 180f, false, topLeft = p(4f, 4f), size = Size(16f * u, 16f * u), style = st)
                drawRoundRect(color, topLeft = p(3.5f, 12.5f), size = Size(4f * u, 7f * u), cornerRadius = CornerRadius(1.6f * u))
                drawRoundRect(color, topLeft = p(16.5f, 12.5f), size = Size(4f * u, 7f * u), cornerRadius = CornerRadius(1.6f * u))
            }
            Glyph.Watch -> {
                drawRoundRect(color, topLeft = p(6.5f, 6f), size = Size(11f * u, 12f * u), cornerRadius = CornerRadius(3f * u), style = st)
                line(9f, 6f, 9.5f, 2.5f); line(15f, 6f, 14.5f, 2.5f)
                line(9f, 18f, 9.5f, 21.5f); line(15f, 18f, 14.5f, 21.5f)
                line(12f, 12f, 12f, 9.5f); line(12f, 12f, 14f, 13f)
            }
            Glyph.Keyboard -> {
                drawRoundRect(color, topLeft = p(2.5f, 6.5f), size = Size(19f * u, 11f * u), cornerRadius = CornerRadius(2.2f * u), style = st)
                listOf(6f, 9.5f, 13f, 16.5f).forEach { x -> circle(x + 0.5f, 10f, 0.7f, fill = true) }
                line(8f, 14f, 16f, 14f)
            }
            Glyph.Alarm -> {
                circle(12f, 13f, 7.5f)
                line(12f, 13f, 12f, 9f); line(12f, 13f, 15f, 15f)
                line(4f, 5.5f, 6.5f, 3.5f); line(20f, 5.5f, 17.5f, 3.5f)
            }
            Glyph.Timer -> {
                circle(12f, 13.5f, 7.5f)
                line(10f, 3f, 14f, 3f); line(12f, 3f, 12f, 6f)
                line(12f, 13.5f, 12f, 9.5f)
            }
            Glyph.Message -> path {
                m(4f, 6.5f); c(4f, 5f, 5f, 4f, 6.5f, 4f); l(17.5f, 4f); c(19f, 4f, 20f, 5f, 20f, 6.5f); l(20f, 14f)
                c(20f, 15.5f, 19f, 16.5f, 17.5f, 16.5f); l(10f, 16.5f); l(6f, 20f); l(6f, 16.5f)
                c(4.8f, 16.3f, 4f, 15.3f, 4f, 14f); close()
            }
            Glyph.Route -> {
                circle(6f, 18f, 2.2f); circle(18f, 6f, 2.2f)
                path { m(8.2f, 18f); l(14f, 18f); c(17f, 18f, 17f, 13f, 14f, 13f); l(10f, 13f); c(7f, 13f, 7f, 8f, 10f, 8f); l(15.8f, 8f) }
            }
            Glyph.Check -> path { m(5f, 12.5f); l(10f, 17.5f); l(19.5f, 7f) }
            Glyph.Search -> { circle(10.5f, 10.5f, 6f); line(15f, 15f, 20f, 20f) }
            Glyph.Star -> path(fill = filled) {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 9f else 4f
                    val a = -PI.toFloat() / 2 + i * PI.toFloat() / 5
                    if (i == 0) m(12f + cos(a) * r, 12.5f + sin(a) * r) else l(12f + cos(a) * r, 12.5f + sin(a) * r)
                }
                close()
            }
        }
    }
}

@Suppress("unused")
private fun DrawScope.unusedRect(r: Rect) = r
