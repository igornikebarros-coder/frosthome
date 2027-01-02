package com.igor.frosthome.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.AppearanceStyle
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.MaterialFinish
import com.igor.frosthome.data.Settings
import com.igor.frosthome.widgets.WidgetController

private val AppleBlue = Color(0xFF007AFF)

/**
 * Folha inferior "Personalizar" estilo iOS — limpa e rápida:
 * Original, Escuro e Claro + acabamento Vidro (Liquid Glass) ou Sistema (sólido).
 */
@Composable
fun PersonalizeBottomSheet(
    settings: Settings,
    vm: LauncherViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        // Alça centralizada
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.34f))
        )
        Spacer(Modifier.height(10.dp))

        // Cabeçalho: Personalizar + botão azul ✓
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
                    .clickable(onClick = onClose),
            ) {
                Icon(Icons.Filled.Check, contentDescription = "Aplicar", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        // Linha 1: 3 cartões Squircle de estilo (Original, Escuro, Claro)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppearanceStyle.entries.forEach { style ->
                val selected = settings.appearanceStyle == style
                AppearanceStyleCard(
                    style = style,
                    selected = selected,
                    isGlass = settings.materialFinish == MaterialFinish.Glass,
                    onClick = { vm.updateSettings { it.copy(appearanceStyle = style) } },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Linha 2: Acabamento — Vidro (translúcido) ou Sistema (sólido)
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
                        .clickable { vm.updateSettings { it.copy(materialFinish = finish) } },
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
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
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
                }
                drawRect(Brush.verticalGradient(bg))

                val padX = size.width * 0.18f
                val padY = size.height * 0.17f
                val gapX = size.width * 0.12f
                val gapY = size.height * 0.14f
                val iconW = (size.width - padX * 2 - gapX) / 2f
                val iconH = (size.height - padY * 2 - gapY) / 2f
                val iconColors = when (style) {
                    AppearanceStyle.Original -> listOf(Color(0xFF34C759), Color(0xFF007AFF), Color(0xFFFF9500), Color(0xFFFF3B30))
                    AppearanceStyle.Dark -> listOf(Color(0xFF232733), Color(0xFF232733), Color(0xFF232733), Color(0xFF232733))
                    AppearanceStyle.Light -> listOf(Color(0xFFFDFEFF), Color(0xFFFDFEFF), Color(0xFFFDFEFF), Color(0xFFFDFEFF))
                }
                val glyphColors = when (style) {
                    AppearanceStyle.Original -> listOf(Color.White, Color.White, Color.White, Color.White)
                    AppearanceStyle.Dark -> listOf(Color(0xFF5AC8FA), Color(0xFF34C759), Color(0xFFFF9F0A), Color(0xFFFF453A))
                    AppearanceStyle.Light -> listOf(Color(0xFF007AFF), Color(0xFF34C759), Color(0xFFFF9500), Color(0xFFFF3B30))
                }
                val cr = CornerRadius(iconH * 0.34f, iconH * 0.34f)
                for (r in 0..1) for (c in 0..1) {
                    val idx = r * 2 + c
                    val x = padX + c * (iconW + gapX)
                    val y = padY + r * (iconH + gapY)
                    val tileAlpha = if (isGlass) 0.60f else 0.96f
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
                    drawCircle(
                        color = glyphColors[idx].copy(alpha = 0.94f),
                        radius = minOf(iconW, iconH) * 0.26f,
                        center = Offset(x + iconW / 2f, y + iconH / 2f),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            style.label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
        Spacer(Modifier.height(5.dp))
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
