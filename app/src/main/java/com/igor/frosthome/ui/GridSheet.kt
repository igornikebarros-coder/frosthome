package com.igor.frosthome.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.Settings
import kotlin.math.roundToInt

/** Grades prontas (colunas × linhas), como na One UI. */
private val GridPresets = listOf(4 to 5, 4 to 6, 5 to 5, 5 to 6, 5 to 7, 6 to 7)

/**
 * Opções de grade direto na tela inicial: a tela continua visível atrás,
 * com as células marcadas, e muda na hora.
 */
@Composable
fun GridSheetContent(s: Settings, vm: LauncherViewModel) {
    SheetTitle("Grade da tela inicial")
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 6.dp),
    ) {
        GridPresets.forEach { (c, r) ->
            GridPresetCard(c, r, s.homeColumns == c && s.homeRows == r) {
                vm.updateSettings { it.copy(homeColumns = c, homeRows = r) }
            }
        }
    }
    StepRow("Colunas", s.homeColumns, 3..7) { n -> vm.updateSettings { it.copy(homeColumns = n) } }
    StepRow("Linhas", s.homeRows, 4..9) { n -> vm.updateSettings { it.copy(homeRows = n) } }
    GlassSlider("Margem das laterais", "${s.gridMargin} dp", s.gridMargin.toFloat(), 0f..32f) { v ->
        vm.updateSettings { it.copy(gridMargin = v.roundToInt()) }
    }
    GlassSlider("Espaço em volta dos widgets", "${s.widgetGap} dp", s.widgetGap.toFloat(), 0f..16f) { v ->
        vm.updateSettings { it.copy(widgetGap = v.roundToInt()) }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { vm.updateSettings { it.copy(widgetKeepRatio = !it.widgetKeepRatio) } }
            .padding(horizontal = 22.dp, vertical = 8.dp),
    ) {
        Text("Manter proporção dos widgets", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
        androidx.compose.material3.Switch(checked = s.widgetKeepRatio, onCheckedChange = { b -> vm.updateSettings { it.copy(widgetKeepRatio = b) } })
    }
    Text(
        "Ícones e widgets que não couberem vão para o espaço livre mais próximo.",
        color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp,
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
    )
    Spacer(Modifier.height(6.dp))
}

/** Miniatura da grade (pontinhos) com o nome "4 × 6". */
@Composable
private fun GridPresetCard(cols: Int, rows: Int, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = if (selected) 0.22f else 0.08f))
            .border(if (selected) 2.dp else 1.dp, Color.White.copy(alpha = if (selected) 0.9f else 0.2f), shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.width(48.dp).aspectRatio(0.62f),
        ) {
            repeat(rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                    repeat(cols) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = if (selected) 0.85f else 0.5f))
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("$cols × $rows", color = Color.White, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** Linha com − valor + */
@Composable
private fun StepRow(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp),
    ) {
        Text(label, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
        StepButton("−", value > range.first) { onChange(value - 1) }
        Text("$value", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(40.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        StepButton("+", value < range.last) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = if (enabled) 0.16f else 0.05f))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(text, color = Color.White.copy(alpha = if (enabled) 1f else 0.3f), fontSize = 20.sp)
    }
}

@Composable
private fun GlassSlider(label: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(value, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        }
        Slider(
            value = v, onValueChange = onChange, valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Glass.Accent),
        )
    }
}
