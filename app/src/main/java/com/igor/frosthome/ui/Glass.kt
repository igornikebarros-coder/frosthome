package com.igor.frosthome.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.ThemeColors
import com.igor.frosthome.data.UiStyle

/** Cores e estilo atuais da launcher (Glass ou Sólido, Material You ou cor fixa). */
@Immutable
data class Palette(
    val glass: Boolean,
    val accent: Color,
    val surface: Color,      // painéis sólidos
    val surfaceHigh: Color,  // painéis sólidos em destaque
)

val LocalPalette = staticCompositionLocalOf {
    Palette(true, Color(0xFF7FB2FF), Color(0xFF1B2233), Color(0xFF262F44))
}

object Glass {
    val Accent: Color
        @Composable @ReadOnlyComposable get() = LocalPalette.current.accent
    val TextShadow = Shadow(color = Color(0x66000000), blurRadius = 8f)
    val PanelShape = RoundedCornerShape(28.dp)
}

/** Esquema de cores Material 3: Material You (Android 12+) ou a cor escolhida. */
@Composable
fun frostColorScheme(colors: ThemeColors, dark: Boolean): ColorScheme {
    val context = LocalContext.current
    return remember(colors, dark) {
        if (colors == ThemeColors.MaterialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            val seed = Color(colors.argb)
            if (dark) darkColorScheme(
                primary = seed,
                secondary = seed,
                primaryContainer = lerp(seed, Color.Black, 0.6f),
                surface = lerp(seed, Color(0xFF101318), 0.92f),
                surfaceContainer = lerp(seed, Color(0xFF15181E), 0.88f),
                surfaceContainerHigh = lerp(seed, Color(0xFF1C2028), 0.85f),
                background = Color(0xFF101318),
            ) else lightColorScheme(
                primary = lerp(seed, Color.Black, 0.45f),
                secondary = lerp(seed, Color.Black, 0.45f),
                primaryContainer = lerp(seed, Color.White, 0.6f),
                surface = lerp(seed, Color.White, 0.95f),
                surfaceContainer = lerp(seed, Color.White, 0.9f),
                surfaceContainerHigh = lerp(seed, Color.White, 0.85f),
                background = Color(0xFFFBFCFF),
            )
        }
    }
}

/** Tema da launcher em si (sempre escuro por cima do papel de parede). */
@Composable
fun FrostTheme(settings: Settings, content: @Composable () -> Unit) {
    val scheme = frostColorScheme(settings.themeColors, dark = true)
    val palette = Palette(
        glass = settings.uiStyle == UiStyle.Glass,
        accent = scheme.primary,
        surface = scheme.surfaceContainer,
        surfaceHigh = scheme.surfaceContainerHigh,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPalette provides palette, content = content)
    }
}

/** Tema da tela de Ajustes: Material 3 normal, acompanha modo claro/escuro do sistema. */
@Composable
fun SettingsTheme(settings: Settings, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = frostColorScheme(settings.themeColors, isSystemInDarkTheme()), content = content)
}

/**
 * Painel no estilo atual.
 * Glass: camada branca translúcida em degradê + borda clara (o desfoque vem da janela, Android 12+).
 * Sólido: cor opaca do tema Material.
 */
fun Modifier.glass(
    shape: Shape = Glass.PanelShape,
    strength: Float = 1f,
    borderWidth: Dp = 1.dp,
): Modifier = composed {
    val p = LocalPalette.current
    if (p.glass) {
        clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f * strength), Color.White.copy(alpha = 0.10f * strength))
                )
            )
            .border(
                borderWidth,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.55f * strength), Color.White.copy(alpha = 0.12f * strength))
                ),
                shape,
            )
    } else {
        clip(shape).background(if (strength >= 1.3f) p.surfaceHigh else p.surface)
    }
}

/** Escurecimento extra só no modo Glass, para dar leitura sobre papéis de parede claros. */
fun Modifier.glassTint(color: Color): Modifier = composed {
    if (LocalPalette.current.glass) background(color) else this
}

val LabelStyle = TextStyle(color = Color.White, shadow = Glass.TextShadow)
