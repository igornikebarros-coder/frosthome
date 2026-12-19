package com.igor.frosthome.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.system.GoogleFeed

/**
 * Página à esquerda quando o feed do Google está escolhido.
 * Conectado: fica vazia (o próprio feed do Google desliza por cima).
 * Sem conexão: explica o que falta.
 */
@Composable
fun GoogleFeedPage(feed: GoogleFeed?, onSettings: () -> Unit) {
    val status = feed?.status ?: GoogleFeed.Status.Off
    if (status == GoogleFeed.Status.Ready) {
        Box(Modifier.fillMaxSize())
        return
    }
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .glass(RoundedCornerShape(26.dp), strength = 1.3f)
                .glassTint(Color(0x33101828))
                .padding(22.dp)
        ) {
            Text("Feed do Google", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(status.label, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
            val prov = feed?.provider
            val info = listOfNotNull(
                prov?.let { "Provedor: $it" },
                feed?.detail?.takeIf { it.isNotBlank() },
                "Nimbus " + (if (com.igor.frosthome.BuildConfig.DEBUG) "feed (depurável)" else "normal (não depurável)"),
            ).joinToString("\n")
            Text(info, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                "O app Google só mostra o feed em launchers do sistema ou \"depuráveis\". Duas saídas:\n" +
                    "1) Instale o APK \"Nimbus-feed\" (vem junto em cada versão no GitHub: github.com/igornikebarros-coder/frosthome/releases) por cima deste.\n" +
                    "2) Ou instale um app ponte (AIDL Bridge: github.com/amirzaidi/AIDLBridge, ou HomeFeeder) — o Nimbus usa a ponte sozinho.\n" +
                    "Mantenha o app Google atualizado.",
                color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp,
            )
            Spacer(Modifier.height(10.dp))
            androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { feed?.retry() }, modifier = Modifier.glass(RoundedCornerShape(50))) {
                    Text("Tentar de novo", color = Color.White)
                }
                TextButton(onClick = onSettings, modifier = Modifier.glass(RoundedCornerShape(50))) {
                    Text("Abrir ajustes", color = Color.White)
                }
            }
        }
    }
}
