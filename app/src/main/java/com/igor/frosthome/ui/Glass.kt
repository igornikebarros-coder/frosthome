package com.igor.frosthome.ui

import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.isSpecified
import kotlinx.coroutines.launch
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.ThemeColors
import com.igor.frosthome.data.UiStyle

/** Cores e estilo atuais da launcher (Glass, Liquid Glass ou Sólido; Material You ou cor fixa). */
@Immutable
data class Palette(
    val style: UiStyle,
    val accent: Color,
    val surface: Color,      // painéis sólidos
    val surfaceHigh: Color,  // painéis sólidos em destaque
    val liquid: LiquidParams,
    val liquidTouch: Boolean = true,
    /** Estilo Desfoque: véu escuro (true) ou claro, e densidade 0..1. */
    val blurDark: Boolean = true,
    val blurDensity: Float = 0.55f,
    /** Multiplicador de opacidade do vidro (Baixa/Média/Alta transparência). */
    val glassAlpha: Float = 1f,
    /** Vidro suave: desfoque do fundo (0..1) e força do brilho da borda (0..1). */
    val softBlur: Float = 0.45f,
    val softGlow: Float = 0.6f,
    val softRim: Boolean = false,
    val solid: Boolean = false,
    val solidColor: Color = Color(0xFF1B2233),
    val solidAlpha: Float = 0.7f,
    val shadow: Float = 0f,
    val dockGlass: Float = 1f,
    val popupGlass: Float = 1f,
    val labelOutline: Boolean = false,
    val iconFrame: Boolean = false,
    val icon3d: Boolean = false,
    val trayRadius: Dp = 30.dp,
) {
    /** Painéis coloridos ficam translúcidos nos estilos de vidro (fosco e suave). */
    val glass get() = style == UiStyle.Glass || style == UiStyle.Soft
}

val LocalPalette = staticCompositionLocalOf {
    Palette(UiStyle.Glass, Color(0xFF7FB2FF), Color(0xFF1B2233), Color(0xFF262F44), LiquidParams(0.6f, 0.35f, 0.7f, 0.1f, 0.25f))
}

/** Tipo de superfície de um painel. */
enum class SurfaceKind { Frosted, Liquid, Blur, Soft, None }

object Glass {
    val Accent: Color
        @Composable @ReadOnlyComposable get() = LocalPalette.current.accent
    val TextShadow = Shadow(color = Color(0x66000000), blurRadius = 8f)
    val PanelShape = RoundedCornerShape(26.dp)
}

/** O modo escolhido (Claro, Escuro, AMOLED ou igual ao sistema) está escuro agora? */
/** Celular deitado (ou tablet na horizontal). */
@Composable
fun isLandscape(): Boolean =
    androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

@Composable
fun Settings.darkMode(): Boolean = when (appTheme) {
    com.igor.frosthome.data.AppTheme.System -> isSystemInDarkTheme()
    com.igor.frosthome.data.AppTheme.Light -> false
    else -> true
}

/** Preto puro nas superfícies (telas AMOLED: pixel apagado, gasta menos bateria). */
private fun ColorScheme.amoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF060606),
    surfaceContainer = Color(0xFF0B0B0B),
    surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF1C1C1C),
    surfaceBright = Color(0xFF242424),
    surfaceVariant = Color(0xFF1A1A1A),
)

/** Esquema de cores Material 3: Material You (Android 12+) ou a cor escolhida. */
@Composable
fun frostColorScheme(colors: ThemeColors, dark: Boolean, amoled: Boolean = false): ColorScheme {
    val context = LocalContext.current
    return remember(colors, dark, amoled) { frostScheme(context, colors, dark).let { if (dark && amoled) it.amoled() else it } }
}

private fun frostScheme(context: android.content.Context, colors: ThemeColors, dark: Boolean): ColorScheme {
    return run {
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
    // Menus, janelas e folhas da launcher seguem o modo escolhido
    val modeDark = settings.darkMode()
    val scheme = frostColorScheme(settings.themeColors, dark = modeDark, amoled = settings.appTheme == com.igor.frosthome.data.AppTheme.Amoled)
    // O vidro da launcher (texto branco por cima do papel de parede) usa sempre as cores escuras
    val glassScheme = frostColorScheme(settings.themeColors, dark = true)
    // Tom do vidro: manual, pelo horário (claro de dia, escuro à noite) ou igual ao modo do sistema
    val systemDark = isSystemInDarkTheme()
    val tick = if (settings.tintSchedule == com.igor.frosthome.data.TintSchedule.Time) rememberTicker(30_000L) else 0
    val minute = remember(tick) { nowMinute() }
    val dark = when (settings.tintSchedule) {
        com.igor.frosthome.data.TintSchedule.Manual -> settings.blurTint == com.igor.frosthome.data.OpenTint.Dark
        com.igor.frosthome.data.TintSchedule.System -> if (settings.appTheme == com.igor.frosthome.data.AppTheme.System) systemDark else modeDark
        com.igor.frosthome.data.TintSchedule.Time -> settings.isNightAt(minute)
    }
    val palette = Palette(
        style = settings.uiStyle,
        accent = if (settings.accentFromWallpaper) (WallpaperAccent.color ?: glassScheme.primary) else glassScheme.primary,
        surface = glassScheme.surfaceContainer,
        surfaceHigh = glassScheme.surfaceContainerHigh,
        liquid = settings.liquidParams(),
        liquidTouch = settings.liquidTouch,
        glassAlpha = settings.glassOpacity.factor,
        blurDark = dark,
        blurDensity = settings.blurDensity / 100f,
        softBlur = settings.softBlur / 100f,
        softGlow = settings.softGlow / 100f,
        softRim = settings.softRim,
        solid = settings.glassSolid,
        solidColor = Color(settings.glassSolidColor),
        solidAlpha = settings.glassSolidAlpha / 100f,
        shadow = settings.glassShadow / 100f,
        dockGlass = settings.dockGlass / 100f,
        popupGlass = settings.popupGlass / 100f,
        labelOutline = settings.labelOutline,
        iconFrame = settings.iconFrame,
        icon3d = settings.icon3d,
        trayRadius = settings.trayRadius.dp,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPalette provides palette, content = content)
    }
}

private fun nowMinute(): Int = java.util.Calendar.getInstance().let {
    it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE)
}

/** Tema da tela de Ajustes: Material 3 normal, acompanha modo claro/escuro do sistema. */
@Composable
fun SettingsTheme(settings: Settings, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = frostColorScheme(
            settings.themeColors, settings.darkMode(),
            amoled = settings.appTheme == com.igor.frosthome.data.AppTheme.Amoled,
        ),
        content = content,
    )
}

fun Settings.liquidParams() = LiquidParams(
    refraction = liquidRefraction / 100f,
    frost = liquidFrost / 100f,
    highlight = liquidHighlight / 100f,
    tint = liquidTint / 100f * 0.6f,
    dispersion = liquidDispersion / 100f,
    light = if (glassLight) 1f else 0f,
)

/** Rebote nas animações (Ajustes → Animações). */
object Motion {
    var bouncy by androidx.compose.runtime.mutableStateOf(true)
    /** Mola do "aperto" dos ícones: com rebote volta quicando, sem rebote volta macio. */
    /** Efeito ao tocar: "suave", "normal" ou "forte" (Ajustes → Movimento na tela). */
    var feel by androidx.compose.runtime.mutableStateOf("normal")
    val pressSpring get() = when (feel) {
        "suave" -> androidx.compose.animation.core.spring<Float>(dampingRatio = 0.85f, stiffness = 300f)
        "forte" -> androidx.compose.animation.core.spring<Float>(dampingRatio = 0.3f, stiffness = 700f)
        else -> androidx.compose.animation.core.spring<Float>(
            dampingRatio = if (bouncy) 0.38f else 0.6f, stiffness = if (bouncy) 520f else 600f,
        )
    }
    val pressScale get() = when (feel) {
        "suave" -> 0.93f
        "forte" -> 0.8f
        else -> if (bouncy) 0.86f else 0.9f
    }
}

/** Painel no estilo atual da interface. */
/**
 * true dentro de painéis que ficam por cima do conteúdo (pastas, menus, cards, listas de widgets).
 * Ali o vidro NÃO refrata o papel de parede (atrás deles estão apps, não o wallpaper):
 * usa vidro translúcido normal, que mostra o que está de fato atrás.
 */
val LocalOverlay = staticCompositionLocalOf { false }

/** Painel no estilo atual da interface. */
@Composable
fun Modifier.glass(
    shape: Shape = Glass.PanelShape,
    strength: Float = 1f,
    borderWidth: Dp = 1.dp,
    sampleBackdrop: Boolean = true,
): Modifier {
    val sample = sampleBackdrop && !LocalOverlay.current
    val kind = when (LocalPalette.current.style) {
        UiStyle.Glass -> SurfaceKind.Frosted
        UiStyle.Liquid -> if (!sample) SurfaceKind.Frosted else SurfaceKind.Liquid
        UiStyle.Blur -> SurfaceKind.Blur
        UiStyle.Soft -> SurfaceKind.Soft
    }
    return surface(kind, shape, strength, borderWidth, sampleBackdrop = sample)
}

/** true onde os nomes dos apps ficam sobre um painel (gaveta, pastas): sem sombra = rolagem mais leve. */
val LocalPlainLabels = staticCompositionLocalOf { false }

/** Painel num estilo específico (usado, por exemplo, no dock). */
@Composable
fun Modifier.surface(
    kind: SurfaceKind,
    shape: Shape = Glass.PanelShape,
    strength: Float = 1f,
    borderWidth: Dp = 1.dp,
    sampleBackdrop: Boolean = true,
): Modifier {
    // Sombra embaixo do painel (Ajustes → Aparência → Sombra dos painéis)
    val sh = LocalPalette.current.shadow
    val sm = if (sh > 0f) Modifier.shadow(elevation = (sh * 16f).dp, shape = shape, clip = false) else Modifier
    return sm.then(surfaceCore(kind, shape, strength, borderWidth, sampleBackdrop))
}

/** true dentro da dock: a intensidade do vidro na dock é ajustada à parte. */
val LocalDockGlass = staticCompositionLocalOf { false }

@Composable
private fun Modifier.surfaceCore(
    kind: SurfaceKind,
    shape: Shape,
    strength: Float,
    borderWidth: Dp,
    sampleBackdrop: Boolean,
): Modifier {
    val p0 = LocalPalette.current
    val mul = if (LocalDockGlass.current) p0.dockGlass else if (LocalOverlay.current) p0.popupGlass else 1f
    val p = p0.copy(glassAlpha = p0.glassAlpha * mul)
    if (p.solid && kind != SurfaceKind.None) {
        // Vidro sólido: cor fixa e translúcida, sem desfoque
        val fill = clip(shape).background(p.solidColor.copy(alpha = (p.solidAlpha * mul).coerceIn(0f, 1f)))
        return if (borderWidth.value <= 0f) fill
        else fill.border(borderWidth, SolidColor(Color.White.copy(alpha = 0.22f)), shape)
    }
    val canSample = sampleBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && Backdrop.available
    return when (kind) {
        SurfaceKind.Liquid ->
            if (canSample) {
                // Sem contorno (ex.: gaveta de tela cheia): sem brilho na borda e refração suave
                if (borderWidth.value <= 0f) clip(shape).liquidGlass(shape, p.liquid.copy(highlight = 0f, refraction = p.liquid.refraction * 0.25f))
                else clip(shape).liquidGlass(shape, p.liquid, touch = p.liquidTouch)
                    // Transparência baixa = vidro mais "leitoso"
                    .then(if (p.glassAlpha > 1f) Modifier.background(Color.White.copy(alpha = 0.10f * (p.glassAlpha - 1f))) else Modifier)
            } else frosted(shape, strength * p.glassAlpha, borderWidth, p.blurDark, p.blurDensity)
        SurfaceKind.Frosted -> frosted(shape, strength * p.glassAlpha, borderWidth, p.blurDark, p.blurDensity)
        SurfaceKind.Blur -> if (!canSample) {
            // Sem leitura do fundo, um véu puro ficava "chapado": usa o fosco como base
            frosted(shape, strength * p.glassAlpha, borderWidth, p.blurDark, p.blurDensity)
        } else {
            // Desfoque: o fundo bem desfocado (sem distorcer), com um véu transparente e leve.
            // O véu é mais leve no topo e um pouco mais forte embaixo, e a borda tem um brilho fino.
            val dens = p.blurDensity.coerceIn(0f, 1f)
            val boost = if (strength >= 1.3f) 1.1f else 1f
            val alpha = p.glassAlpha.coerceIn(0.6f, 1.4f)
            val maxA = if (p.blurDark) 0.36f else 0.24f // bem transparente: o texto continua legível
            val a = ((0.03f + 0.16f * dens) * boost * alpha).coerceIn(0f, maxA)
            val veil = if (p.blurDark) Color(0xFF06080C) else Color(0xFFFFFFFF)
            val base = clip(shape).liquidGlass(shape, LiquidParams(refraction = 0f, frost = 1f, highlight = 0f, tint = 0f, dispersion = 0f))
            val filled = base.background(
                Brush.verticalGradient(
                    listOf(veil.copy(alpha = (a * 0.7f).coerceAtMost(maxA)), veil.copy(alpha = (a * 1.2f).coerceAtMost(maxA)))
                )
            )
            if (borderWidth.value <= 0f) filled
            else filled.border(
                borderWidth,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (p.blurDark) 0.28f else 0.55f), Color.White.copy(alpha = 0.03f))
                ),
                shape,
            )
        }
        SurfaceKind.Soft -> softGlass(shape, strength, borderWidth, p, canSample)
        SurfaceKind.None -> this
    }
}

/**
 * Vidro suave: um meio-termo entre o fosco e o líquido. O fundo fica desfocado sem distorcer
 * (sem refração), com um véu leve que escurece/clareia pouco e uma borda que brilha de cima
 * para baixo. Bem mais leve que o Liquid Glass; ideal para deixar a tela calma.
 */
@Composable
private fun Modifier.softGlass(shape: Shape, strength: Float, borderWidth: Dp, p: Palette, sample: Boolean): Modifier {
    val s = strength.coerceIn(0f, 1.6f) * p.glassAlpha.coerceIn(0.6f, 1.4f)
    val blur = p.softBlur.coerceIn(0f, 1f)
    val glow = p.softGlow.coerceIn(0f, 1f)
    val base = if (sample) {
        clip(shape).liquidGlass(shape, LiquidParams(refraction = 0f, frost = 0.2f + 0.5f * blur, highlight = 0f, tint = 0f, dispersion = 0f))
    } else {
        // Sem o fundo do sistema: fosco suave no lugar
        return frosted(shape, strength * 0.8f, borderWidth, p.blurDark, 0.3f + 0.4f * blur)
    }
    val ink = if (p.blurDark) Color.Black else Color.White
    if (p.softRim) {
        // Contorno completo: preenchimento liso e borda uniforme em todo o perímetro
        val flat = base.background(ink.copy(alpha = ((0.07f + 0.08f * glow) * s).coerceAtMost(0.35f)))
        if (borderWidth.value <= 0f) return flat
        return flat.border(borderWidth, SolidColor(Color.White.copy(alpha = (0.35f + 0.5f * glow).coerceAtMost(0.9f))), shape)
    }
    val top = ink.copy(alpha = ((0.08f + 0.12f * glow) * s).coerceAtMost(0.45f))
    val bottom = ink.copy(alpha = ((0.03f + 0.05f * glow) * s).coerceAtMost(0.3f))
    val filled = base.background(Brush.verticalGradient(listOf(top, bottom)))
    if (borderWidth.value <= 0f) return filled
    return filled.border(
        borderWidth,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (0.2f + 0.45f * glow).coerceAtMost(0.9f)),
                Color.White.copy(alpha = 0.03f),
            )
        ),
        shape,
    )
}

/** Vidro fosco: tom claro (branco) ou escuro (preto), com intensidade ajustável. */
private fun Modifier.frosted(shape: Shape, strengthIn: Float, borderWidth: Dp, dark: Boolean, density: Float): Modifier {
    // limita para nenhuma cor passar de 100% de opacidade
    val strength = strengthIn.coerceIn(0f, 1.8f)
    val d = density.coerceIn(0f, 1f)
    val top: Color
    val bottom: Color
    if (dark) {
        top = Color.Black.copy(alpha = ((0.14f + 0.5f * d) * strength).coerceAtMost(0.92f))
        bottom = Color.Black.copy(alpha = ((0.22f + 0.5f * d) * strength).coerceAtMost(0.95f))
    } else {
        top = Color.White.copy(alpha = ((0.08f + 0.26f * d) * strength).coerceAtMost(0.9f))
        bottom = Color.White.copy(alpha = ((0.03f + 0.13f * d) * strength).coerceAtMost(0.9f))
    }
    val base = this.clip(shape).background(Brush.verticalGradient(listOf(top, bottom)))
    // borderWidth 0 = sem contorno (atenção: 0.dp no Compose desenharia uma linha fina)
    val rim = if (dark) 0.6f else 1f
    return if (borderWidth.value <= 0f) base else base.border(
        borderWidth,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (0.55f * strength * rim).coerceAtMost(1f)),
                Color.White.copy(alpha = (0.12f * strength * rim).coerceAtMost(1f)),
            )
        ),
        shape,
    )
}

/** Escurecimento extra só no modo Glass, para dar leitura sobre papéis de parede claros. */
@Composable
fun Modifier.glassTint(color: Color): Modifier =
    LocalPalette.current.let { p ->
        if (p.glass) this.background(color.copy(alpha = (color.alpha * p.glassAlpha).coerceIn(0f, 1f))) else this
    }

val LabelStyle = TextStyle(color = Color.White, shadow = Glass.TextShadow)
val PlainLabelStyle = TextStyle(color = Color.White)


/**
 * Brilho que acompanha o dedo (luz batendo no vidro): só observa o toque, não atrapalha cliques.
 */
fun Modifier.touchGlow(enabled: Boolean = true): Modifier = if (!enabled) this else composed {
    val pos = remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Unspecified) }
    val glow = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                pos.value = down.position
                scope.launch { glow.animateTo(1f, androidx.compose.animation.core.tween(120)) }
                while (true) {
                    val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    pos.value = c.position
                    if (!c.pressed) break
                }
                scope.launch { glow.animateTo(0f, androidx.compose.animation.core.tween(420)) }
            }
        }
        .drawWithContent {
            drawContent()
            val g = glow.value
            val p = pos.value
            if (g > 0.01f && p.isSpecified) {
                val r = size.minDimension * 0.9f
                drawCircle(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.22f * g), Color.White.copy(alpha = 0f)), center = p, radius = r,
                    ),
                    radius = r, center = p,
                )
            }
        }
}

/**
 * Contador que avança a cada [periodMs] SÓ enquanto a launcher está visível
 * (com a tela apagada ou dentro de um app, não acorda o processo à toa).
 */
@Composable
fun rememberTicker(periodMs: Long): Int {
    var tick by remember { mutableIntStateOf(0) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(owner, periodMs) {
        owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                tick++
                kotlinx.coroutines.delay(periodMs)
            }
        }
    }
    return tick
}
