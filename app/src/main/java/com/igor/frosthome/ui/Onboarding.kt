package com.igor.frosthome.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.AppTheme
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.ScreenTime
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.system.NotificationHub
import com.igor.frosthome.system.SystemActions

/**
 * Primeira abertura: boas-vindas, estilo, permissões e launcher padrão — em vez de jogar a
 * pessoa numa tela vazia. Aparece uma vez (e quem já usava o Nimbus não vê).
 */
@Composable
fun Onboarding(state: LauncherState, vm: LauncherViewModel) {
    var step by remember { mutableIntStateOf(0) }
    val finish = { vm.updateSettings { it.copy(onboarded = true) } }
    BackHandler(enabled = step > 0) { step-- }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            // Não deixa o toque passar para a tela inicial
            .clickable(enabled = true, onClick = {}, indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() })
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val fwd = targetState > initialState
                (slideInHorizontally(tween(320)) { if (fwd) it / 3 else -it / 3 } + fadeIn(tween(260)))
                    .togetherWith(slideOutHorizontally(tween(320)) { if (fwd) -it / 3 else it / 3 } + fadeOut(tween(180)))
            },
            label = "onboarding",
            modifier = Modifier.fillMaxSize(),
        ) { s ->
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    when (s) {
                        0 -> Welcome()
                        1 -> StyleStep(state, vm)
                        2 -> PermissionsStep()
                        else -> ReadyStep()
                    }
                }
                // Pontos + botões
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        repeat(4) { i ->
                            Box(
                                Modifier
                                    .size(width = if (i == s) 20.dp else 7.dp, height = 7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = if (i == s) 0.95f else 0.35f))
                            )
                        }
                    }
                    if (s < 3) Text(
                        "Pular", color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { finish() }.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                    Text(
                        if (s < 3) "Continuar" else "Começar", color = Color(0xFF0E1420), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .clickable { if (s < 3) step++ else finish() }
                            .padding(horizontal = 22.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Title(text: String, sub: String) {
    Text(text, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(top = 24.dp))
    Spacer(Modifier.height(8.dp))
    Text(sub, color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun Welcome() {
    Spacer(Modifier.height(60.dp))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(96.dp).glass(RoundedCornerShape(30.dp), strength = 1.4f),
    ) { GlyphIcon(Glyph.Cloud, 52.dp) }
    Title("Bem-vindo ao Nimbus", "Uma tela inicial de vidro, leve e do seu jeito. Em quatro passos fica tudo pronto.")
    listOf(
        Glyph.Star to "Vidro fosco, Liquid Glass ou Desfoque",
        Glyph.PartlyDay to "Widgets de clima, agenda, notícias e mais",
        Glyph.Search to "Busca que faz contas, conversões e ações",
        Glyph.Check to "Rotinas, foco e backup automático",
    ).forEach { (g, t) ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            GlyphIcon(g, 22.dp)
            Spacer(Modifier.width(14.dp))
            Text(t, color = Color.White, fontSize = 15.sp)
        }
    }
}

@Composable
private fun StyleStep(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    Title("Escolha o estilo", "Dá para mudar depois em Ajustes → Aparência.")
    listOf(
        UiStyle.Liquid to "Refração de verdade, como vidro líquido",
        UiStyle.Glass to "Vidro fosco leitoso, leve na bateria",
        UiStyle.Soft to "Vidro suave: fundo desfocado, sem distorcer, com brilho na borda",
        UiStyle.Blur to "O papel de parede desfocado atrás de tudo",
    ).forEach { (st, desc) ->
        val sel = s.uiStyle == st
        Column(
            Modifier
                .padding(vertical = 6.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(26.dp), strength = 1.2f)
                .border(if (sel) 2.dp else 0.dp, if (sel) Color.White else Color.Transparent, RoundedCornerShape(26.dp))
                .clickable { vm.updateSettings { it.copy(uiStyle = st) } }
                .padding(18.dp)
        ) {
            Text(st.label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(desc, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        }
    }
    Spacer(Modifier.height(16.dp))
    Text("Menus e Ajustes", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTheme.entries.forEach { m ->
            val sel = s.appTheme == m
            Text(
                m.label.replace("Igual ao sistema", "Sistema").replace("Escuro AMOLED", "AMOLED"),
                color = if (sel) Color(0xFF0E1420) else Color.White, fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (sel) Color.White else Color.White.copy(alpha = 0.14f))
                    .clickable { vm.updateSettings { it.copy(appTheme = m) } }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            )
        }
    }
}

@Composable
private fun PermissionsStep() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    fun has(p: String) = context.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    Title("Permissões", "Cada uma liga uma parte do Nimbus. Nenhuma é obrigatória.")
    androidx.compose.runtime.key(tick) {
    PermItem(Glyph.Message, "Notificações", "Contadores nos ícones e prévias", NotificationHub.hasAccess(context)) { NotificationHub.openAccessSettings(context) }
    PermItem(Glyph.PartlyDay, "Localização", "Clima da sua cidade", has(Manifest.permission.ACCESS_COARSE_LOCATION)) { ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
    PermItem(Glyph.Alarm, "Agenda", "Compromissos na página Hoje", has(Manifest.permission.READ_CALENDAR)) { ask.launch(Manifest.permission.READ_CALENDAR) }
    PermItem(Glyph.Phone, "Contatos", "Achar e ligar para contatos na busca", has(Manifest.permission.READ_CONTACTS)) { ask.launch(Manifest.permission.READ_CONTACTS) }
    PermItem(Glyph.Timer, "Uso dos apps", "Tempo de tela e sugestões melhores", ScreenTime.hasAccess(context)) { ScreenTime.openSettings(context) }
    }
}

@Composable
private fun PermItem(glyph: Glyph, title: String, sub: String, granted: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(vertical = 5.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(20.dp), strength = 1.1f)
            .clickable(enabled = !granted, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        GlyphIcon(glyph, 22.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(sub, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        }
        if (granted) Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            GlyphIcon(Glyph.Check, 16.dp, color = Color(0xFF0E1420))
        } else Text("Permitir", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ReadyStep() {
    val context = LocalContext.current
    Spacer(Modifier.height(40.dp))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(96.dp).glass(RoundedCornerShape(30.dp), strength = 1.4f),
    ) { GlyphIcon(Glyph.Check, 48.dp) }
    Title("Tudo pronto", "Para o botão de início abrir o Nimbus, deixe ele como launcher padrão.")
    Text(
        "Definir como launcher padrão", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(50), strength = 1.3f)
            .clickable { SystemActions.openHomeSettings(context) }
            .padding(16.dp),
    )
    Spacer(Modifier.height(20.dp))
    listOf(
        "Segure um espaço vazio para adicionar widgets",
        "Deslize para baixo para o Spotlight",
        "Deslize para a direita para a página Hoje",
        "Segure um ícone para atalhos e notificações",
    ).forEach {
        Text("•  $it", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))
    }
}
