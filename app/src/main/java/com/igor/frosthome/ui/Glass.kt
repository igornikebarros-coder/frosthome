package com.igor.frosthome.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object Glass {
    val Tint = Color(0xFFFFFFFF)
    val Accent = Color(0xFF7FB2FF)
    val TextShadow = Shadow(color = Color(0x66000000), blurRadius = 8f)
    val PanelShape = RoundedCornerShape(28.dp)
}

/**
 * Painel de "vidro fosco": camada branca translúcida em degradê + borda clara + brilho no topo.
 * O desfoque real do papel de parede vem da janela (Android 12+), ver MainActivity.
 */
fun Modifier.glass(
    shape: Shape = Glass.PanelShape,
    strength: Float = 1f,
    borderWidth: Dp = 1.dp,
): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.22f * strength),
                Color.White.copy(alpha = 0.10f * strength),
            )
        )
    )
    .border(
        borderWidth,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.55f * strength), Color.White.copy(alpha = 0.12f * strength))
        ),
        shape,
    )

@Composable
fun FrostTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Glass.Accent,
            surface = Color(0xCC1B2233),
            onSurface = Color.White,
            background = Color.Transparent,
        ),
        typography = Typography(),
        content = content,
    )
}

val LabelStyle = TextStyle(color = Color.White, shadow = Glass.TextShadow)
