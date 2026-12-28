package com.igor.frosthome.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.system.NotificationHub

/** Apps de mensagem: as notificações deles aparecem primeiro no widget de conversas. */
private val ChatPackages = listOf(
    "whatsapp", "telegram", "messenger", "instagram", "signal", "discord",
    "messages", "mms", "skype", "teams", "slack", "gmail",
)

private fun isChat(pkg: String) = ChatPackages.any { pkg.contains(it, ignoreCase = true) }

/** Widget "Conversas": as últimas mensagens recebidas. Toque abre a notificação. */
@Composable
fun ChatsGlassWidget() {
    val ctx = LocalContext.current
    val items by NotificationHub.history.collectAsState()
    val access = NotificationHub.hasAccess(ctx)
    val chats = remember(items, access) { if (access) items.filter { isChat(it.packageName) }.take(4) else emptyList() }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Conversas", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (chats.isEmpty()) {
            Text(if (access) "Nenhuma mensagem recente" else "Ative o acesso às notificações", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        chats.forEach { n ->
            Column(Modifier.fillMaxWidth().clickable(enabled = n.intent != null) { NotificationHub.open(ctx, n) }) {
                Text(
                    n.title.ifBlank { n.packageName.substringAfterLast('.') },
                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    n.text, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
