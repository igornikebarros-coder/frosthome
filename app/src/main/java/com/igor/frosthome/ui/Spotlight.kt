package com.igor.frosthome.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.Ids
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.system.SystemActions
import kotlinx.coroutines.delay

/**
 * Spotlight: deslize para baixo na tela inicial → barra de busca em vidro no alto,
 * com o teclado já aberto. Mostra apps sugeridos e, ao digitar, apps, contatos, contas,
 * ajustes do sistema e a web.
 */
@Composable
fun SpotlightOverlay(
    visible: Boolean,
    state: LauncherState,
    vm: LauncherViewModel,
    env: TileEnv,
    focusActive: Boolean,
    onOpen: (String, Rect) -> Unit,
    onLong: (String, Rect) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val s = state.settings

    LaunchedEffect(visible) {
        if (visible) {
            query = ""
            delay(120)
            runCatching { focus.requestFocus() }
            keyboard?.show()
        } else keyboard?.hide()
    }
    if (visible) BackHandler { onClose() }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = 700f)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = 500f)) { -it / 6 },
        exit = fadeOut(spring(stiffness = 900f)) + slideOutVertically(spring(stiffness = 700f)) { -it / 8 },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    // toques dentro do painel não fecham
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
            ) {
                // Barra de busca
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .glass(RoundedCornerShape(50), strength = 1.3f)
                        .glassTint(Color(0x33101828))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Icon(Icons.Filled.Search, null, tint = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Buscar apps, contatos, contas, web…", color = Color.White.copy(alpha = 0.55f), fontSize = 17.sp)
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
                            cursorBrush = SolidColor(Glass.Accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                if (s.searchHistory) SearchHistory.add(context, query)
                                val first = state.apps.values
                                    .filter { it.key !in state.hidden && it.label.contains(query.trim(), ignoreCase = true) }
                                    .minByOrNull { if (it.label.startsWith(query.trim(), ignoreCase = true)) 0 else 1 }
                                if (first != null) onOpen(Ids.app(first.key), Rect()) else SystemActions.webSearch(context, query)
                                onClose()
                            }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Filled.Close, "Limpar", tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(start = 8.dp).size(22.dp).clip(RoundedCornerShape(50)).clickable { query = "" },
                        )
                    }
                }
                Spacer(Modifier.size(10.dp))
                // Resultados (ou sugestões)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .glass(RoundedCornerShape(26.dp), strength = 1.1f)
                        .glassTint(Color(0x2A101828))
                ) {
                    if (query.isBlank()) {
                        val sugg = remember(state.apps, state.hidden) {
                            vm.launchStats.top(s.drawerColumns.coerceAtMost(5)) { k -> k in state.apps && k !in state.hidden }.map(Ids::app)
                        }
                        Column(Modifier.padding(12.dp)) {
                            var hist by remember { mutableStateOf(if (s.searchHistory) SearchHistory.all(context) else emptyList()) }
                            if (hist.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("RECENTES", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp).weight(1f))
                                    Text(
                                        "Limpar", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
                                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { SearchHistory.clear(context); hist = emptyList() }.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    hist.forEach { h ->
                                        Text(
                                            h, color = Color.White, fontSize = 13.sp,
                                            modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.14f))
                                                .clickable { query = h }.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                            Text("SUGESTÕES", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
                            Row(Modifier.fillMaxWidth()) {
                                sugg.forEach { id ->
                                    Box(
                                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onOpen(id, Rect()); onClose() },
                                        contentAlignment = Alignment.Center,
                                    ) { ItemTile(id, env, s.iconSizeDp.dp, s.showLabels) }
                                }
                                repeat((s.drawerColumns.coerceAtMost(5) - sugg.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    } else {
                        SearchResults(
                            state, env, query, focusActive,
                            onTap = { id, r -> if (s.searchHistory) SearchHistory.add(context, query); onOpen(id, r); onClose() },
                            onLong = onLong,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                            onDone = { if (s.searchHistory) SearchHistory.add(context, query); onClose() },
                        )
                    }
                }
            }
        }
    }
}
