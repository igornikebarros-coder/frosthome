package com.igor.frosthome.data

/** Contas da grade livre da tela inicial. */
object HomeGrid {

    fun occupied(items: List<HomeItem>, page: Int, cols: Int, rows: Int, exclude: String? = null): Array<BooleanArray> {
        val grid = Array(rows) { BooleanArray(cols) }
        for (it in items) {
            if (it.page != page || it.id == exclude) continue
            for (yy in it.y until (it.y + it.h).coerceAtMost(rows)) {
                for (xx in it.x until (it.x + it.w).coerceAtMost(cols)) {
                    if (yy >= 0 && xx >= 0) grid[yy][xx] = true
                }
            }
        }
        return grid
    }

    fun fits(items: List<HomeItem>, page: Int, x: Int, y: Int, w: Int, h: Int, cols: Int, rows: Int, exclude: String? = null): Boolean {
        if (x < 0 || y < 0 || x + w > cols || y + h > rows) return false
        val occ = occupied(items, page, cols, rows, exclude)
        for (yy in y until y + h) for (xx in x until x + w) if (occ[yy][xx]) return false
        return true
    }

    /** Procura um espaço livre. Ícones preferem as linhas de baixo (perto do dedo). */
    fun findFree(items: List<HomeItem>, page: Int, w: Int, h: Int, cols: Int, rows: Int, preferBottom: Boolean = false): Pair<Int, Int>? {
        val ys = if (preferBottom) (rows - h downTo 0) else (0..rows - h)
        for (y in ys) for (x in 0..cols - w) {
            if (fits(items, page, x, y, w, h, cols, rows)) return x to y
        }
        return null
    }

    /** Espaço livre mais próximo de (tx, ty). */
    fun nearestFree(items: List<HomeItem>, page: Int, tx: Int, ty: Int, w: Int, h: Int, cols: Int, rows: Int, exclude: String? = null): Pair<Int, Int>? {
        var best: Pair<Int, Int>? = null
        var bestD = Int.MAX_VALUE
        for (y in 0..rows - h) for (x in 0..cols - w) {
            if (!fits(items, page, x, y, w, h, cols, rows, exclude)) continue
            val d = (x - tx) * (x - tx) + (y - ty) * (y - ty)
            if (d < bestD) { bestD = d; best = x to y }
        }
        return best
    }

    fun itemAt(items: List<HomeItem>, page: Int, x: Int, y: Int, exclude: String? = null): HomeItem? =
        items.firstOrNull { it.page == page && it.id != exclude && x >= it.x && x < it.x + it.w && y >= it.y && y < it.y + it.h }
}
