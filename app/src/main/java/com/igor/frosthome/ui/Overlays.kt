package com.igor.frosthome.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class Holder<T>(var value: T?)

/** Mantém o último valor não-nulo, para o conteúdo não sumir durante a animação de saída. */
@Composable
fun <T : Any> retain(value: T?): T? {
    val h = remember { Holder<T>(null) }
    if (value != null) h.value = value
    return value ?: h.value
}


@Composable
fun Scrim(visible: Boolean, onDismiss: () -> Unit, alpha: Float = 0.35f) {
    AnimatedVisibility(visible, enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = alpha))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
        )
    }
}

/** Painel de vidro que sobe de baixo. */
@Composable
fun BoxScope.GlassSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    rise: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) = CompositionLocalProvider(LocalOverlay provides true) {
    BackHandler(visible) { onDismiss() }
    Scrim(visible, onDismiss)
    AnimatedVisibility(
        visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        // "rise": cresce a partir da base com escala, sem o deslize longo; altura fixa desde o início
        enter = if (rise) {
            slideInVertically(spring(dampingRatio = 0.8f, stiffness = 520f)) { it / 4 } +
                scaleIn(spring(dampingRatio = 0.8f, stiffness = 520f), initialScale = 0.92f, transformOrigin = TransformOrigin(0.5f, 1f)) +
                fadeIn(tween(170))
        } else {
            slideInVertically(spring(dampingRatio = 0.85f, stiffness = 650f)) { it } + fadeIn(tween(150))
        },
        exit = slideOutVertically(spring(stiffness = 900f)) { it } + fadeOut(tween(150)),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(10.dp)
                .glass(RoundedCornerShape(LocalPalette.current.trayRadius), strength = 1.4f)
                .glassTint(Color(0x9A101828))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(vertical = 14.dp)
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.5f))
            )
            Spacer(Modifier.size(10.dp))
            content()
        }
    }
}

/** Painel de vidro centralizado que cresce a partir do centro (pastas, diálogos). */
@Composable
fun BoxScope.GlassDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) = CompositionLocalProvider(LocalOverlay provides true) {
    BackHandler(visible) { onDismiss() }
    Scrim(visible, onDismiss, alpha = 0.25f)
    AnimatedVisibility(
        visible,
        modifier = Modifier.align(Alignment.Center),
        enter = scaleIn(spring(dampingRatio = 0.72f, stiffness = 600f), initialScale = 0.7f) + fadeIn(tween(140)),
        exit = scaleOut(spring(stiffness = 900f), targetScale = 0.8f) + fadeOut(tween(120)),
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(34.dp), strength = 1.4f)
                .glassTint(Color(0x44101828))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(18.dp),
            content = content,
        )
    }
}

@Composable
fun ActionRow(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) Color(0xFFFF8A8A) else Color.White
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 13.dp),
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = color, fontSize = 16.sp)
    }
}

@Composable
fun SheetTitle(text: String) {
    Text(
        text,
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
    )
}

/**
 * Card pequeno que abre colado a um ícone/widget (como no iPhone/Pixel),
 * acima dele quando há espaço, senão abaixo. Cresce a partir do ponto tocado.
 */
@Composable
fun BoxScope.AnchoredPopup(
    visible: Boolean,
    anchor: android.graphics.Rect,
    onDismiss: () -> Unit,
    width: androidx.compose.ui.unit.Dp = 236.dp,
    /** true = abre por cima do próprio elemento (ex.: widget), centralizado nele. */
    overAnchor: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) = CompositionLocalProvider(LocalOverlay provides true) {
    BackHandler(visible) { onDismiss() }
    Scrim(visible, onDismiss, alpha = 0.18f)
    val anim = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(visible) {
        anim.animateTo(
            if (visible) 1f else 0f,
            if (visible) spring(dampingRatio = 0.72f, stiffness = 700f) else spring(dampingRatio = 1f, stiffness = 1200f),
        )
    }
    val shown = visible || anim.value > 0.01f
    if (!shown) return@CompositionLocalProvider
    val origin = remember { floatArrayOf(0.5f, 1f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.ui.layout.Layout(
        content = {
            Column(
                Modifier
                    .width(width)
                    .graphicsLayerCompat(anim, origin)
                    .glass(RoundedCornerShape(20.dp), strength = 1.5f)
                    .glassTint(Color(0xCC101828))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(vertical = 6.dp),
                content = content,
            )
        },
        modifier = Modifier.matchParentSize(),
    ) { measurables, constraints ->
        val margin = with(density) { 10.dp.roundToPx() }
        val gap = with(density) { 8.dp.roundToPx() }
        val p = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = (constraints.maxHeight * 0.7f).toInt()))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val a = if (anchor.isEmpty) android.graphics.Rect(constraints.maxWidth / 2, constraints.maxHeight / 2, constraints.maxWidth / 2, constraints.maxHeight / 2) else anchor
            val x = (a.centerX() - p.width / 2).coerceIn(margin, (constraints.maxWidth - p.width - margin).coerceAtLeast(margin))
            val maxY = (constraints.maxHeight - p.height - margin).coerceAtLeast(margin)
            val above = a.top - gap - p.height >= margin * 4
            val y = when {
                overAnchor -> (a.centerY() - p.height / 2).coerceIn(margin, maxY)
                above -> a.top - gap - p.height
                else -> (a.bottom + gap).coerceAtMost(maxY)
            }
            origin[0] = ((a.centerX() - x).toFloat() / p.width).coerceIn(0f, 1f)
            origin[1] = when {
                overAnchor -> ((a.centerY() - y).toFloat() / p.height).coerceIn(0f, 1f)
                above -> 1f
                else -> 0f
            }
            p.place(x, y)
        }
    }
}

private fun Modifier.graphicsLayerCompat(anim: androidx.compose.animation.core.Animatable<Float, *>, origin: FloatArray): Modifier =
    this.then(Modifier.graphicsLayer {
        val v = anim.value
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(origin[0], origin[1])
        val sc = 0.6f + 0.4f * v
        scaleX = sc; scaleY = sc
        alpha = v.coerceIn(0f, 1f)
    })

/** Linha compacta do card do ícone. */
@Composable
fun PopupRow(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) Color(0xFFFF8A8A) else Color.White
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = color, fontSize = 14.sp)
    }
}

/** Botão redondo pequeno (fila de ações rápidas no topo do card). */
@Composable
fun PopupIconButton(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) Color(0xFFFF8A8A) else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color.White.copy(alpha = 0.12f)),
        ) { Icon(icon, label, tint = color, modifier = Modifier.size(18.dp)) }
        Text(label, color = color.copy(alpha = 0.85f), fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
    }
}
