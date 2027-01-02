package com.igor.frosthome.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.AppearanceStyle
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.MaterialFinish
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.TintColorMode
import com.igor.frosthome.data.hsvTintArgb
import com.igor.frosthome.data.resolveAppearanceTint
import com.igor.frosthome.widgets.WidgetController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Cor ao vivo enquanto o usuário arrasta os sliders ou o conta-gotas (evita lag de reconstruir ícones a cada px). */
val LocalLivePersonalizeColor = compositionLocalOf<Color?> { null }

private val AppleBlue = Color(0xFF007AFF)

/** Paleta Material You curada (além das cores padrão do sistema). */
private data class MaterialYouSwatch(val name: String, val argb: Int, val isWallpaper: Boolean = false)

private val ExtraMaterialYouPalettes = listOf(
    MaterialYouSwatch("Safira", 0xFF2979FF.toInt()),
    MaterialYouSwatch("Esmeralda", 0xFF00C853.toInt()),
    MaterialYouSwatch("Lavanda", 0xFF9C7CFF.toInt()),
    MaterialYouSwatch("Terracota", 0xFFE06C4A.toInt()),
    MaterialYouSwatch("Âmbar", 0xFFFFB300.toInt()),
    MaterialYouSwatch("Rosa Quartzo", 0xFFF06292.toInt()),
    MaterialYouSwatch("Ciano", 0xFF00BCD4.toInt()),
    MaterialYouSwatch("Menta", 0xFF26A69A.toInt()),
    MaterialYouSwatch("Grafite", 0xFF78909C.toInt()),
)

private fun wallpaperSwatches(context: Context): List<MaterialYouSwatch> {
    val out = ArrayList<MaterialYouSwatch>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        val wc = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()
        wc?.primaryColor?.toArgb()?.let { out += MaterialYouSwatch("Papel de parede", it, isWallpaper = true) }
        wc?.secondaryColor?.toArgb()?.let { c ->
            if (out.none { it.argb == c }) out += MaterialYouSwatch("Secundária", c, isWallpaper = true)
        }
        wc?.tertiaryColor?.toArgb()?.let { c ->
            if (out.none { it.argb == c }) out += MaterialYouSwatch("Terciária", c, isWallpaper = true)
        }
    }
    if (out.isEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { context.getColor(android.R.color.system_accent1_400) }.getOrNull()?.let {
            out += MaterialYouSwatch("Sistema", it, isWallpaper = true)
        }
    }
    return out + ExtraMaterialYouPalettes
}

private fun argbToHueSat(argb: Int): Pair<Float, Float> {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, hsv)
    return hsv[0] to hsv[1]
}

/**
 * Folha inferior "Personalizar" estilo iOS (vídeo 2) com Material You livre,
 * sliders de matiz/saturação, conta-gotas ao vivo e acabamento Vidro / Sistema.
 */
@Composable
fun PersonalizeBottomSheet(
    settings: Settings,
    vm: LauncherViewModel,
    eyedropperActive: Boolean,
    onEyedropperChange: (Boolean) -> Unit,
    onLiveColorChange: (Color?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val swatches = remember(context) { wallpaperSwatches(context) }

    var hue by remember(settings.tintHue) { mutableFloatStateOf(settings.tintHue) }
    var sat by remember(settings.tintSaturation) { mutableFloatStateOf(settings.tintSaturation) }
    val resolvedArgb = remember(settings, hue, sat) {
        if (settings.tintColorMode == TintColorMode.Manual) hsvTintArgb(hue, sat)
        else resolveAppearanceTint(context, settings)
    }
    val previewColor = Color(resolvedArgb)

    Column(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .glass(RoundedCornerShape(30.dp), strength = 1.45f)
            .glassTint(Color(0xC8141822))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Alça de arrasto centralizada
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.34f))
        )
        Spacer(Modifier.height(10.dp))

        // Cabeçalho: título centralizado + botão azul com check à direita
        Box(Modifier.fillMaxWidth()) {
            Text(
                "Personalizar",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AppleBlue)
                    .clickable {
                        onEyedropperChange(false)
                        onLiveColorChange(null)
                        onClose()
                    },
            ) {
                Icon(Icons.Filled.Check, contentDescription = "Aplicar", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        // Linha 1: 4 cartões Squircle de estilo (Original, Escuro, Claro, Colorido)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppearanceStyle.entries.forEach { style ->
                val selected = settings.appearanceStyle == style
                AppearanceStyleCard(
                    style = style,
                    selected = selected,
                    tintPreview = previewColor,
                    isGlass = settings.materialFinish == MaterialFinish.Glass,
                    onClick = {
                        onEyedropperChange(false)
                        onLiveColorChange(null)
                        vm.updateSettings { it.copy(appearanceStyle = style) }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Controles de cor expandidos quando "Colorido" está selecionado
        AnimatedVisibility(
            visible = settings.appearanceStyle == AppearanceStyle.Tinted,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                // Slider de Matiz (Arco-íris completo)
                RainbowHueSlider(
                    hue = hue,
                    onHueChange = { h ->
                        hue = h
                        onLiveColorChange(Color(hsvTintArgb(h, sat)))
                    },
                    onCommit = {
                        val argb = hsvTintArgb(hue, sat)
                        onLiveColorChange(null)
                        vm.updateSettings {
                            it.copy(
                                tintColorMode = TintColorMode.Manual,
                                tintHue = hue,
                                tintSaturation = sat,
                                tintCustomArgb = argb.toLong() and 0xFFFFFFFFL,
                            )
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))

                // Slider de Saturação / Luminosidade (branco puro → cor pura)
                SaturationSlider(
                    hue = hue,
                    saturation = sat,
                    onSaturationChange = { sVal ->
                        sat = sVal
                        onLiveColorChange(Color(hsvTintArgb(hue, sVal)))
                    },
                    onCommit = {
                        val argb = hsvTintArgb(hue, sat)
                        onLiveColorChange(null)
                        vm.updateSettings {
                            it.copy(
                                tintColorMode = TintColorMode.Manual,
                                tintHue = hue,
                                tintSaturation = sat,
                                tintCustomArgb = argb.toLong() and 0xFFFFFFFFL,
                            )
                        }
                    },
                )
                Spacer(Modifier.height(12.dp))

                // 3 botões circulares: Material You, Manual, Conta-gotas
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorModeCircleButton(
                        icon = Icons.Filled.Phone,
                        label = "Material You",
                        active = settings.tintColorMode == TintColorMode.MaterialYou && !eyedropperActive,
                        onClick = {
                            onEyedropperChange(false)
                            onLiveColorChange(null)
                            val firstWp = swatches.firstOrNull()
                            if (firstWp != null) {
                                val (h, sVal) = argbToHueSat(firstWp.argb)
                                hue = h; sat = sVal
                            }
                            vm.updateSettings {
                                it.copy(
                                    tintColorMode = TintColorMode.MaterialYou,
                                    tintCustomArgb = 0L,
                                    tintHue = hue,
                                    tintSaturation = sat,
                                )
                            }
                        },
                    )
                    ColorModeCircleButton(
                        icon = Icons.Filled.Settings,
                        label = "Manual",
                        active = settings.tintColorMode == TintColorMode.Manual && !eyedropperActive,
                        onClick = {
                            onEyedropperChange(false)
                            val argb = hsvTintArgb(hue, sat)
                            vm.updateSettings {
                                it.copy(
                                    tintColorMode = TintColorMode.Manual,
                                    tintHue = hue,
                                    tintSaturation = sat,
                                    tintCustomArgb = argb.toLong() and 0xFFFFFFFFL,
                                )
                            }
                        },
                    )
                    ColorModeCircleButton(
                        icon = Icons.Filled.Search,
                        label = "Conta-gotas",
                        active = eyedropperActive || settings.tintColorMode == TintColorMode.Eyedropper,
                        onClick = {
                            val next = !eyedropperActive
                            onEyedropperChange(next)
                            if (next) {
                                vm.updateSettings { it.copy(tintColorMode = TintColorMode.Eyedropper) }
                            }
                        },
                    )
                }

                // Paletas Material You (papel de parede + cores extras além do padrão do sistema)
                AnimatedVisibility(
                    visible = settings.tintColorMode == TintColorMode.MaterialYou && !eyedropperActive,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Text(
                            "Paletas Material You",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            swatches.forEachIndexed { idx, sw ->
                                val isSel = (settings.tintCustomArgb == 0L && idx == 0) ||
                                    (settings.tintCustomArgb != 0L && settings.tintCustomArgb.toInt() == sw.argb)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val (h, sVal) = argbToHueSat(sw.argb)
                                            hue = h; sat = sVal
                                            onLiveColorChange(null)
                                            vm.updateSettings {
                                                it.copy(
                                                    tintColorMode = TintColorMode.MaterialYou,
                                                    tintHue = h,
                                                    tintSaturation = sVal,
                                                    tintCustomArgb = if (idx == 0 && sw.isWallpaper) 0L else (sw.argb.toLong() and 0xFFFFFFFFL),
                                                )
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(sw.argb))
                                            .border(
                                                width = if (isSel) 2.5.dp else 1.dp,
                                                color = if (isSel) Color.White else Color.White.copy(alpha = 0.25f),
                                                shape = CircleShape,
                                            ),
                                    ) {
                                        if (isSel) {
                                            Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        sw.name,
                                        color = if (isSel) Color.White else Color.White.copy(alpha = 0.68f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Linha 2: Acabamento na base — Vidro (translúcido) ou Sistema (sólido)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.10f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MaterialFinish.entries.forEach { finish ->
                val sel = settings.materialFinish == finish
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) Color.White.copy(alpha = 0.24f) else Color.Transparent)
                        .border(
                            width = if (sel) 1.dp else 0.dp,
                            color = if (sel) Color.White.copy(alpha = 0.35f) else Color.Transparent,
                            shape = RoundedCornerShape(50),
                        )
                        .clickable {
                            vm.updateSettings { it.copy(materialFinish = finish) }
                        },
                ) {
                    Text(
                        finish.label,
                        color = if (sel) Color.White else Color.White.copy(alpha = 0.68f),
                        fontSize = 13.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceStyleCard(
    style: AppearanceStyle,
    selected: Boolean,
    tintPreview: Color,
    isGlass: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        // Mini prévia squircle com paisagem + 4 mini ícones
        Box(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) AppleBlue else Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(16.dp),
                ),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val bg = when (style) {
                    AppearanceStyle.Original -> listOf(Color(0xFF3E6BA8), Color(0xFF1F2B47))
                    AppearanceStyle.Dark -> listOf(Color(0xFF1B1F2A), Color(0xFF0E1017))
                    AppearanceStyle.Light -> listOf(Color(0xFFE7EEF8), Color(0xFFC5D5EC))
                    AppearanceStyle.Tinted -> listOf(tintPreview.copy(alpha = 0.72f), Color(0xFF151924))
                }
                drawRect(Brush.verticalGradient(bg))

                // 2x2 mini ícones dentro do cartão
                val padX = size.width * 0.17f
                val padY = size.height * 0.18f
                val gapX = size.width * 0.12f
                val gapY = size.height * 0.14f
                val iconW = (size.width - padX * 2 - gapX) / 2f
                val iconH = (size.height - padY * 2 - gapY) / 2f
                val iconColors = when (style) {
                    AppearanceStyle.Original -> listOf(Color(0xFF34C759), Color(0xFF007AFF), Color(0xFFFF9500), Color(0xFFFF3B30))
                    AppearanceStyle.Dark -> listOf(Color(0xFF232733), Color(0xFF232733), Color(0xFF232733), Color(0xFF232733))
                    AppearanceStyle.Light -> listOf(Color(0xFFFDFEFF), Color(0xFFFDFEFF), Color(0xFFFDFEFF), Color(0xFFFDFEFF))
                    AppearanceStyle.Tinted -> listOf(tintPreview, tintPreview, tintPreview, tintPreview)
                }
                val glyphColors = when (style) {
                    AppearanceStyle.Original -> listOf(Color.White, Color.White, Color.White, Color.White)
                    AppearanceStyle.Dark -> listOf(Color(0xFF5AC8FA), Color(0xFF34C759), Color(0xFFFF9F0A), Color(0xFFFF453A))
                    AppearanceStyle.Light -> listOf(Color(0xFF007AFF), Color(0xFF34C759), Color(0xFFFF9500), Color(0xFFFF3B30))
                    AppearanceStyle.Tinted -> listOf(Color.White, Color.White, Color.White, Color.White)
                }
                val cr = CornerRadius(iconH * 0.34f, iconH * 0.34f)
                for (r in 0..1) for (c in 0..1) {
                    val idx = r * 2 + c
                    val x = padX + c * (iconW + gapX)
                    val y = padY + r * (iconH + gapY)
                    val tileAlpha = if (isGlass) 0.56f else 0.96f
                    drawRoundRect(
                        color = iconColors[idx].copy(alpha = tileAlpha),
                        topLeft = Offset(x, y),
                        size = Size(iconW, iconH),
                        cornerRadius = cr,
                    )
                    if (isGlass) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.55f),
                            topLeft = Offset(x, y),
                            size = Size(iconW, iconH),
                            cornerRadius = cr,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                    // Ponto central simbolizando o glifo do app
                    drawCircle(
                        color = glyphColors[idx].copy(alpha = 0.92f),
                        radius = minOf(iconW, iconH) * 0.24f,
                        center = Offset(x + iconW / 2f, y + iconH / 2f),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            style.label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
        Spacer(Modifier.height(5.dp))
        // Indicador circular de seleção (rádio azul com check branco)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (selected) AppleBlue else Color.Transparent)
                .border(
                    width = if (selected) 0.dp else 1.5.dp,
                    color = if (selected) Color.Transparent else Color.White.copy(alpha = 0.35f),
                    shape = CircleShape,
                ),
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun RainbowHueSlider(
    hue: Float,
    onHueChange: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    val curChange by rememberUpdatedState(onHueChange)
    val curCommit by rememberUpdatedState(onCommit)
    var widthPx by remember { mutableIntStateOf(1) }
    val rainbow = remember {
        listOf(
            Color(0xFFFF3B30), Color(0xFFFFCC00), Color(0xFF34C759),
            Color(0xFF00C7BE), Color(0xFF007AFF), Color(0xFFAF52DE),
            Color(0xFFFF2D55), Color(0xFFFF3B30),
        )
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val frac = (pos.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    curChange(frac * 360f)
                    curCommit()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { curCommit() },
                    onDragCancel = { curCommit() },
                ) { change, _ ->
                    change.consume()
                    val frac = (change.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    curChange(frac * 360f)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(rainbow))
                .border(0.75.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
        )
        val density = LocalDensity.current
        val thumbSize = 24.dp
        val thumbPx = with(density) { thumbSize.toPx() }
        val frac = (hue / 360f).coerceIn(0f, 1f)
        val xPx = (frac * (widthPx - thumbPx)).coerceIn(0f, (widthPx - thumbPx).coerceAtLeast(0f))
        Box(
            Modifier
                .offset { IntOffset(xPx.roundToInt(), 0) }
                .size(thumbSize)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .padding(3.dp)
                .clip(CircleShape)
                .background(Color(hsvTintArgb(hue, 1f)))
        )
    }
}

@Composable
private fun SaturationSlider(
    hue: Float,
    saturation: Float,
    onSaturationChange: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    val curChange by rememberUpdatedState(onSaturationChange)
    val curCommit by rememberUpdatedState(onCommit)
    var widthPx by remember { mutableIntStateOf(1) }
    val fullHue = Color(hsvTintArgb(hue, 1f))

    Box(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val frac = (pos.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    curChange(frac)
                    curCommit()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { curCommit() },
                    onDragCancel = { curCommit() },
                ) { change, _ ->
                    change.consume()
                    val frac = (change.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    curChange(frac)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(Color.White, fullHue)))
                .border(0.75.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
        )
        val density = LocalDensity.current
        val thumbSize = 24.dp
        val thumbPx = with(density) { thumbSize.toPx() }
        val frac = saturation.coerceIn(0f, 1f)
        val xPx = (frac * (widthPx - thumbPx)).coerceIn(0f, (widthPx - thumbPx).coerceAtLeast(0f))
        Box(
            Modifier
                .offset { IntOffset(xPx.roundToInt(), 0) }
                .size(thumbSize)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .padding(3.dp)
                .clip(CircleShape)
                .background(Color(hsvTintArgb(hue, saturation)))
        )
    }
}

@Composable
private fun ColorModeCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (active) AppleBlue.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f))
                .border(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) AppleBlue else Color.White.copy(alpha = 0.22f),
                    shape = CircleShape,
                ),
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.68f),
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

/**
 * Conta-gotas ao vivo com lupa circular arrastável sobre a tela inicial.
 * Lê o papel de parede se permitido pelo Android; se bloqueado (Android 13+ sem permissão de mídia),
 * amostra de um campo tonal contínuo derivado das cores reais do WallpaperManager (sem travar nem falhar).
 */
@Composable
fun EyedropperLoupeOverlay(
    initialColor: Color,
    onLiveSample: (Color) -> Unit,
    onCommitColor: (Int, Float, Float) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var areaSize by remember { mutableStateOf(IntSize(1, 1)) }
    var loupePos by remember { mutableStateOf(Offset.Unspecified) }
    var sampledColor by remember { mutableStateOf(initialColor) }

    // Tenta carregar uma miniatura do papel de parede (falha silenciosa se Android bloquear SecurityException)
    var wpBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val wpFallbackColors = remember(context) {
        val list = ArrayList<Int>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val wc = runCatching {
                WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()
            wc?.primaryColor?.toArgb()?.let { list += it }
            wc?.secondaryColor?.toArgb()?.let { list += it }
            wc?.tertiaryColor?.toArgb()?.let { list += it }
        }
        if (list.isEmpty()) list += listOf(0xFF2979FF.toInt(), 0xFF9C7CFF.toInt(), 0xFF00C853.toInt())
        list
    }

    LaunchedEffect(context) {
        wpBitmap = withContext(Dispatchers.IO) {
            runCatching {
                val d = WallpaperManager.getInstance(context).drawable ?: return@runCatching null
                d.toBitmap(144, 256, Bitmap.Config.ARGB_8888)
            }.getOrNull()
        }
    }

    fun sampleAt(pos: Offset): Color {
        val w = areaSize.width.coerceAtLeast(1).toFloat()
        val h = areaSize.height.coerceAtLeast(1).toFloat()
        val fx = (pos.x / w).coerceIn(0f, 1f)
        val fy = (pos.y / h).coerceIn(0f, 1f)
        val bmp = wpBitmap
        if (bmp != null) {
            val px = (fx * (bmp.width - 1)).roundToInt().coerceIn(0, bmp.width - 1)
            val py = (fy * (bmp.height - 1)).roundToInt().coerceIn(0, bmp.height - 1)
            return Color(bmp.getPixel(px, py) or (0xFF shl 24))
        }
        // Fallback suave baseado nas cores reais do WallpaperManager + espectro horizontal
        val baseIdx = ((fy * wpFallbackColors.size).toInt()).coerceIn(0, wpFallbackColors.lastIndex)
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(wpFallbackColors[baseIdx], hsv)
        val shiftedHue = (hsv[0] + (fx - 0.5f) * 260f + 360f) % 360f
        val shiftedSat = (0.35f + (1f - fy) * 0.65f).coerceIn(0.2f, 1f)
        return Color(hsvTintArgb(shiftedHue, shiftedSat))
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                areaSize = sz
                if (loupePos == Offset.Unspecified && sz.width > 1 && sz.height > 1) {
                    loupePos = Offset(sz.width * 0.5f, sz.height * 0.32f)
                }
            }
            .pointerInput(wpBitmap, areaSize) {
                detectDragGestures(
                    onDragStart = { p ->
                        loupePos = p
                        val c = sampleAt(p)
                        sampledColor = c
                        onLiveSample(c)
                    },
                    onDragEnd = {
                        val argb = sampledColor.toArgb()
                        val (h, sVal) = argbToHueSat(argb)
                        onCommitColor(argb, h, sVal)
                    },
                ) { change, _ ->
                    change.consume()
                    val p = Offset(
                        change.position.x.coerceIn(0f, areaSize.width.toFloat()),
                        change.position.y.coerceIn(0f, areaSize.height.toFloat()),
                    )
                    loupePos = p
                    val c = sampleAt(p)
                    sampledColor = c
                    onLiveSample(c)
                }
            },
    ) {
        // Pílula de instrução no topo
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xCC181C26))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Box(
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(sampledColor)
                    .border(1.dp, Color.White, CircleShape)
            )
            Text("Arraste a lupa no papel de parede", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(AppleBlue)
                    .clickable {
                        val argb = sampledColor.toArgb()
                        val (h, sVal) = argbToHueSat(argb)
                        onCommitColor(argb, h, sVal)
                        onCancel()
                    },
            ) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }

        // Lupa circular ao vivo
        if (loupePos != Offset.Unspecified) {
            val loupeDp = 78.dp
            val loupePx = with(density) { loupeDp.toPx() }
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (loupePos.x - loupePx / 2f).roundToInt(),
                            (loupePos.y - loupePx / 2f).roundToInt(),
                        )
                    }
                    .size(loupeDp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .background(sampledColor.copy(alpha = 0.88f))
                    .border(5.dp, sampledColor, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                // Mira no centro da lupa
                Canvas(Modifier.size(24.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawCircle(Color.White, radius = 5.dp.toPx(), style = Stroke(width = 1.5.dp.toPx()))
                    drawLine(Color.White, Offset(cx - 10.dp.toPx(), cy), Offset(cx - 6.dp.toPx(), cy), 1.5.dp.toPx())
                    drawLine(Color.White, Offset(cx + 6.dp.toPx(), cy), Offset(cx + 10.dp.toPx(), cy), 1.5.dp.toPx())
                    drawLine(Color.White, Offset(cx, cy - 10.dp.toPx()), Offset(cx, cy - 6.dp.toPx()), 1.5.dp.toPx())
                    drawLine(Color.White, Offset(cx, cy + 6.dp.toPx()), Offset(cx, cy + 10.dp.toPx()), 1.5.dp.toPx())
                }
            }
        }
    }
}

/** Folha "Editar pilha" para reordenar, adicionar ou remover widgets de uma pilha. */
@Composable
fun StackEditorSheetContent(
    stackId: String,
    ids: List<Int>,
    widgets: WidgetController,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onAddAnother: () -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Editar pilha", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AppleBlue)
                    .clickable(onClick = onDone),
            ) {
                Icon(Icons.Filled.Check, "Concluir", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(12.dp))

        ids.forEachIndexed { idx, wid ->
            val name = remember(wid) {
                Ids.glassFromCode(wid)?.let { glassWidgetLabel(it) }
                    ?: widgets.info(wid)?.let { runCatching { it.loadLabel(context.packageManager).toString() }.getOrNull() }
                    ?: "Widget"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    "${idx + 1}. $name",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Subir",
                    tint = if (idx > 0) Color.White else Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(enabled = idx > 0) { onMove(idx, idx - 1) }
                        .padding(3.dp),
                )
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Descer",
                    tint = if (idx < ids.lastIndex) Color.White else Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(enabled = idx < ids.lastIndex) { onMove(idx, idx + 1) }
                        .padding(3.dp),
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Remover",
                    tint = Color(0xFFFF7B7B),
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onRemove(wid) }
                        .padding(4.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onAddAnother)
                .padding(vertical = 11.dp),
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Adicionar widget à pilha", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(6.dp))
    }
}
