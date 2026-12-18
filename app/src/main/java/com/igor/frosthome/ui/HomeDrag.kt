package com.igor.frosthome.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import com.igor.frosthome.data.HomeGrid
import com.igor.frosthome.data.HomeItem
import com.igor.frosthome.data.Ids
import kotlin.math.roundToInt

/** De onde veio o item arrastado. */
enum class DragSource { Home, Drawer, Dock, Folder }

/**
 * Estado do arrastar-e-soltar da tela inicial (também recebe itens vindos da gaveta e do dock).
 * Tudo em coordenadas da janela.
 */
@Stable
class HomeDragState {
    var item by mutableStateOf<HomeItem?>(null)
        private set
    var source by mutableStateOf(DragSource.Home)
        private set
    var finger by mutableStateOf(Offset.Zero)
        private set
    var grab = Offset.Zero
        private set
    var size by mutableStateOf(IntSize.Zero)
        private set
    var snapshot: ImageBitmap? = null
        private set

    /** Onde o item vai cair (página/célula). */
    var target by mutableStateOf<HomeItem?>(null)
        private set
    /** Item embaixo do dedo que vira pasta se soltar. */
    var mergeTarget by mutableStateOf<String?>(null)
        private set
    /** -1 = encostado na esquerda, 1 = na direita (troca de página). */
    var edge by mutableStateOf(0)
        private set
    var overDock by mutableStateOf(false)
        private set

    /** Retângulo da grade de ícones na janela, e o do dock. */
    var area = Rect.Zero
    var dockArea = Rect.Zero

    val active get() = item != null

    fun start(item: HomeItem, source: DragSource, finger: Offset, grab: Offset, size: IntSize, snapshot: ImageBitmap? = null) {
        this.item = item
        this.source = source
        this.finger = finger
        this.grab = grab
        this.size = size
        this.snapshot = snapshot
        target = null; mergeTarget = null; edge = 0; overDock = false
    }

    fun move(finger: Offset, page: Int, items: List<HomeItem>, cols: Int, rows: Int, edgePx: Float) {
        val it = item ?: return
        this.finger = finger
        overDock = dockArea != Rect.Zero && dockArea.contains(finger) && Ids.isIcon(it.id)
        edge = when {
            finger.x < area.left + edgePx -> -1
            finger.x > area.right - edgePx -> 1
            else -> 0
        }
        if (area.width <= 0f || area.height <= 0f || overDock) { target = null; mergeTarget = null; return }
        val cw = area.width / cols
        val ch = area.height / rows
        // Célula sob o dedo (para juntar em pasta)
        val fx = ((finger.x - area.left) / cw).toInt()
        val fy = ((finger.y - area.top) / ch).toInt()
        val under = HomeGrid.itemAt(items, page, fx, fy, exclude = it.id)
        if (Ids.isApp(it.id) && under != null && (Ids.isApp(under.id) || Ids.isFolder(under.id))) {
            mergeTarget = under.id
            target = null
            return
        }
        // Widget arrastado sobre outro widget (ou pilha): junta numa pilha
        val draggedWidget = Ids.isWidget(it.id) || Ids.glassCode(it.id) != null
        val underWidget = under != null && (Ids.isWidget(under.id) || Ids.isStack(under.id) || Ids.glassCode(under.id) != null)
        if (draggedWidget && underWidget) {
            mergeTarget = under!!.id
            target = null
            return
        }
        mergeTarget = null
        // Canto superior esquerdo do item → célula mais próxima
        val topLeft = finger - grab
        val x = ((topLeft.x - area.left) / cw).roundToInt().coerceIn(0, (cols - it.w).coerceAtLeast(0))
        val y = ((topLeft.y - area.top) / ch).roundToInt().coerceIn(0, (rows - it.h).coerceAtLeast(0))
        target = HomeItem(it.id, page, x, y, it.w, it.h)
    }

    fun clear() {
        item = null; target = null; mergeTarget = null; edge = 0; overDock = false; snapshot = null
    }
}

/**
 * Tela infinita: o pager tem muitas páginas "virtuais" e cada uma aponta para uma página real
 * (da última volta para a primeira e vice-versa).
 */
@Stable
class PageMap(val infinite: Boolean, val total: Int) {
    val count get() = if (infinite) VIRTUAL else total
    fun real(v: Int): Int = if (infinite) Math.floorMod(v, total) else v
    fun start(real: Int): Int = if (infinite) VIRTUAL / 2 - Math.floorMod(VIRTUAL / 2, total) + real else real

    /** Página virtual mais próxima da atual que mostra a página real pedida. */
    fun nearest(current: Int, real: Int): Int {
        if (!infinite) return real
        var d = real - real(current)
        if (d > total / 2) d -= total
        if (d < -total / 2) d += total
        return current + d
    }

    companion object { const val VIRTUAL = 20000 }
}
