package com.igor.frosthome.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Apps de uma pasta aberta, em layout Círculo (anel em volta do centro) ou Coluna (lista na borda).
 * Os ícones saem do centro com uma pequena defasagem entre eles.
 */
@Composable
fun FolderFan(
    ids: List<String>,
    layout: String,
    distancePct: Int,
    speedPct: Int,
    tile: Dp,
    maxHeight: Dp,
    env: TileEnv,
    onTap: (String, android.graphics.Rect) -> Unit,
    onLongPress: (String, android.graphics.Rect) -> Unit,
    /** Apps marcados (modo de seleção da gaveta) */
    selected: Set<String>? = null,
    /** Círculo girável: arrastar em volta do centro gira o anel até achar o app */
    rotatable: Boolean = false,
) {
    val n = ids.size
    if (n == 0) return
    val cell = tile + 26.dp // ícone + nome
    val radius = tile * (2.4f * distancePct / 100f)
    val circle = layout == "circulo"

    val progress = remember(ids) { Animatable(0f) }
    val speed = (speedPct / 100f).coerceIn(0.3f, 3f)
    LaunchedEffect(ids) {
        progress.snapTo(0f)
        progress.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 320f * speed))
    }
    val p = progress.value

    // Cada ícone entra um pouco depois do anterior
    fun local(i: Int): Float {
        val stagger = minOf(0.05f, 0.7f / (n - 1).coerceAtLeast(1))
        val span = (1f - (n - 1) * stagger).coerceAtLeast(0.2f)
        return ((p - i * stagger) / span).coerceIn(0f, 1f)
    }

    if (circle) {
        var spin by remember(ids) { mutableFloatStateOf(0f) } // graus acumulados do giro
        Box(
            Modifier
                .fillMaxWidth()
                .height(radius * 2f + cell * 2f)
                .then(
                    if (rotatable) Modifier.pointerInput(n) {
                        detectDragGestures { change, _ ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val a0 = atan2(change.previousPosition.y - cy, change.previousPosition.x - cx)
                            val a1 = atan2(change.position.y - cy, change.position.x - cx)
                            spin = (spin + Math.toDegrees((a1 - a0).toDouble()).toFloat()) % 360f
                        }
                    } else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            ids.forEachIndexed { i, id ->
                val l = local(i)
                val ang = -Math.PI / 2 + 2 * Math.PI * i / n + Math.toRadians(spin.toDouble())
                val dx = radius * (cos(ang).toFloat() * l)
                val dy = radius * (sin(ang).toFloat() * l)
                Box(
                    Modifier
                        .offset(x = dx, y = dy)
                        .graphicsLayer {
                            alpha = l
                            scaleX = 0.5f + 0.5f * l
                            scaleY = scaleX
                        },
                ) { FanItem(id, env, tile, cell, onTap, onLongPress, selected) }
            }
        }
    } else {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.End,
        ) {
            ids.forEachIndexed { i, id ->
                val l = local(i)
                Box(
                    Modifier
                        .padding(end = 8.dp, bottom = 10.dp)
                        .offset(x = 70.dp * (1f - l))
                        .graphicsLayer { alpha = l },
                ) { FanItem(id, env, tile, cell, onTap, onLongPress, selected) }
            }
        }
    }
}

@Composable
private fun FanItem(
    id: String,
    env: TileEnv,
    tile: Dp,
    cell: Dp,
    onTap: (String, android.graphics.Rect) -> Unit,
    onLongPress: (String, android.graphics.Rect) -> Unit,
    selected: Set<String>? = null,
) {
    var rect by remember { mutableStateOf(android.graphics.Rect()) }
    val currentTap by rememberUpdatedState(onTap)
    val currentLongPress by rememberUpdatedState(onLongPress)
    Box(
        Modifier
            .width(cell)
            .onGloballyPositioned { c ->
                val b = c.boundsInWindow()
                rect = android.graphics.Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt())
            }
            .pointerInput(id) {
                detectTapGestures(
                    onTap = { currentTap(id, rect) },
                    onLongPress = { currentLongPress(id, rect) },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        ItemTile(id, env, tile, showLabel = true, selected = selected?.contains(id) == true, selectionMode = selected != null)
    }
}
