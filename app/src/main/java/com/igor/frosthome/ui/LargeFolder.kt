package com.igor.frosthome.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.data.Folder
import kotlin.math.max
import kotlin.math.min

/**
 * Pasta grande na tela inicial (estilo HyperOS 4): ocupa 2×2, 3×3, 4×2… e mostra os apps
 * para abrir direto, sem entrar na pasta. Se não couberem todos, o último espaço vira uma
 * miniatura com o resto, que abre a pasta.
 */
object LargeFolder {
    class Layout(val cols: Int, val rows: Int, val left: Float, val top: Float, val cell: Float)

    /** Mesma conta para desenhar e para saber onde o dedo tocou (tudo em pixels). */
    fun layout(w: Float, h: Float, density: Float, gapPx: Float): Layout {
        val inset = gapPx + 12f * density
        val title = 22f * density
        val iw = (w - 2 * inset).coerceAtLeast(1f)
        val ih = (h - 2 * inset - title).coerceAtLeast(1f)
        val target = 66f * density
        val cols = max(2, (iw / target).toInt())
        val rows = max(1, (ih / target).toInt())
        val cell = min(iw / cols, ih / rows)
        val left = inset + (iw - cell * cols) / 2f
        val top = inset + title + (ih - cell * rows) / 2f
        return Layout(cols, rows, left, top, cell)
    }

    /** O que o toque em (x, y) abre: a chave de um app, ou null = abrir a pasta. */
    fun hit(folder: Folder, apps: List<String>, l: Layout, x: Float, y: Float): String? {
        val col = ((x - l.left) / l.cell).toInt()
        val row = ((y - l.top) / l.cell).toInt()
        if (x < l.left || y < l.top || col !in 0 until l.cols || row !in 0 until l.rows) return null
        val idx = row * l.cols + col
        val slots = l.cols * l.rows
        val overflow = apps.size > slots
        if (overflow && idx == slots - 1) return null
        return apps.getOrNull(idx)
    }

    fun orderedApps(folder: Folder, env: TileEnv, alphaAll: Boolean): List<String> {
        val list = folder.apps.filter { env.apps.containsKey(it) }
        return if (folder.alpha || alphaAll) list.sortedBy { env.apps[it]?.label?.lowercase() } else list
    }
}

@Composable
fun LargeFolderTile(folder: Folder, env: TileEnv, gapDp: Int, alphaAll: Boolean) {
    val density = LocalDensity.current
    val apps = LargeFolder.orderedApps(folder, env, alphaAll)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val l = LargeFolder.layout(wPx, hPx, density.density, with(density) { gapDp.dp.toPx() })
        val slots = l.cols * l.rows
        val overflow = apps.size > slots
        val shown = if (overflow) apps.take(slots - 1) else apps.take(slots)
        val iconPx = l.cell * 0.74f
        Box(
            Modifier
                .fillMaxSize()
                .padding(gapDp.dp)
                .glass(RoundedCornerShape(LocalWidgetCorner.current), strength = 1.1f)
                .glassTint(Color(0x22101828))
        )
        Text(
            folder.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = gapDp.dp + 16.dp, top = gapDp.dp + 11.dp, end = gapDp.dp + 16.dp),
        )
        shown.forEachIndexed { i, key ->
            val app = env.apps[key] ?: return@forEachIndexed
            val cx = l.left + (i % l.cols) * l.cell + (l.cell - iconPx) / 2f
            val cy = l.top + (i / l.cols) * l.cell + (l.cell - iconPx) / 2f
            Box(
                Modifier
                    .offset(with(density) { cx.toDp() }, with(density) { cy.toDp() })
                    .size(with(density) { iconPx.toDp() })
            ) {
                Image(app.icon, app.label, Modifier.fillMaxSize())
                Badge(env.badgeForApp(app), env.badgeStyle, Modifier.align(badgeAlign(env.badgeStyle)), with(density) { iconPx.toDp() })
            }
        }
        if (overflow) {
            // Miniatura com os apps que sobraram
            val i = slots - 1
            val cx = l.left + (i % l.cols) * l.cell + (l.cell - iconPx) / 2f
            val cy = l.top + (i / l.cols) * l.cell + (l.cell - iconPx) / 2f
            val rest = apps.drop(slots - 1)
            Box(
                Modifier
                    .offset(with(density) { cx.toDp() }, with(density) { cy.toDp() })
                    .size(with(density) { iconPx.toDp() })
                    .glass(RoundedCornerShape(28), strength = 0.9f, sampleBackdrop = false)
            ) {
                val mini = iconPx * 0.36f
                rest.take(4).forEachIndexed { j, k ->
                    env.apps[k]?.let { a ->
                        Image(
                            a.icon, null,
                            Modifier
                                .offset(
                                    with(density) { (iconPx * 0.12f + (j % 2) * (mini + iconPx * 0.04f)).toDp() },
                                    with(density) { (iconPx * 0.12f + (j / 2) * (mini + iconPx * 0.04f)).toDp() },
                                )
                                .size(with(density) { mini.toDp() })
                        )
                    }
                }
                if (rest.size > 4) Text(
                    "+${rest.size - 3}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                )
            }
        }
    }
}
