package com.igor.frosthome.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.igor.frosthome.data.Agenda
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.CalendarEvent
import com.igor.frosthome.system.GoogleAccount
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.Reminders
import com.igor.frosthome.data.ScreenTime
import com.igor.frosthome.data.Weather
import com.igor.frosthome.data.WeatherRepo
import com.igor.frosthome.data.granted
import com.igor.frosthome.system.NotificationHub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Página "Hoje", à esquerda da tela inicial. */
@Composable
fun TodayPage(
    state: LauncherState,
    focusActive: Boolean,
    onToggleFocus: () -> Unit,
    onOpenApp: (AppInfo) -> Unit,
) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val byPackage = remember(state.apps) { state.apps.values.associateBy { it.packageName } }
    val locale = remember { Locale("pt", "BR") }

    val weather by produceState<Weather?>(null, refresh) { value = withContext(Dispatchers.IO) { WeatherRepo.fetch(context) } }
    val events by produceState<List<CalendarEvent>>(emptyList(), refresh) { value = withContext(Dispatchers.IO) { Agenda.upcoming(context) } }
    val usage by produceState<Map<String, Long>>(emptyMap(), refresh) { value = withContext(Dispatchers.IO) { ScreenTime.today(context) } }
    val recent by NotificationHub.recent.collectAsState()
    val reminders = remember { Reminders(context) }
    var reminderList by remember { mutableStateOf(reminders.all()) }

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
    val name = state.settings.userName.trim()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(if (name.isEmpty()) greeting else "$greeting, $name", style = LabelStyle, fontSize = 30.sp, fontWeight = FontWeight.Light)
                Text(
                    SimpleDateFormat("EEEE, d 'de' MMMM", locale).format(Date()).replaceFirstChar { it.uppercase() },
                    style = LabelStyle, fontSize = 15.sp,
                )
            }
            // Foto da conta Google
            if (state.settings.googleEmail.isNotEmpty()) {
                GoogleAvatar(state.settings.googleName.ifBlank { state.settings.googleEmail }, 48.dp)
            }
        }

        // Gmail (com a conta Google conectada)
        if (state.settings.googleGmail && state.settings.googleEmail.isNotEmpty()) {
            val inbox by produceState<GoogleAccount.Inbox?>(null, refresh) {
                val token = GoogleAccount.silentToken(context, listOf(GoogleAccount.GMAIL))
                value = token?.let { GoogleAccount.inbox(it) }
            }
            TodayCard("Gmail") {
                val box = inbox
                val openGmail = {
                    val i = context.packageManager.getLaunchIntentForPackage("com.google.android.gm")
                    if (i != null) runCatching { context.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
                when {
                    box == null -> Text("Carregando… (precisa de internet)", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    box.unread == 0 -> Text("Nenhum e-mail não lido 🎉", color = Color.White, fontSize = 15.sp)
                    else -> Column(Modifier.fillMaxWidth().clickable { openGmail() }) {
                        Text("${box.unread} não lidos", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                        box.latest.forEach { m ->
                            Column(Modifier.padding(top = 8.dp)) {
                                Text(m.from, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(m.subject, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Clima
        TodayCard("Clima") {
            val w = weather
            when {
                !context.granted(Manifest.permission.ACCESS_COARSE_LOCATION) ->
                    CardButton("Permitir localização aproximada") { askPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                w == null -> Text("Carregando… (precisa de internet e localização recente)", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(w.emoji, fontSize = 40.sp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${w.temp}°", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                        Text(w.description, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    }
                    Text("↑${w.max}°  ↓${w.min}°", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
            }
        }

        // Agenda
        TodayCard("Agenda") {
            if (!context.granted(Manifest.permission.READ_CALENDAR)) {
                CardButton("Mostrar meus compromissos") { askPermission.launch(Manifest.permission.READ_CALENDAR) }
            } else if (events.isEmpty()) {
                Text("Nada nas próximas 48 horas 🎉", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
            } else {
                events.forEach { e ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { Agenda.open(context, e.id) }.padding(vertical = 6.dp),
                    ) {
                        Box(Modifier.size(width = 4.dp, height = 34.dp).clip(RoundedCornerShape(2.dp)).background(Color(e.color or (0xFF shl 24))))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(e.title, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(eventTime(e, locale), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Lembretes
        TodayCard("Lembretes") {
            var text by remember { mutableStateOf("") }
            reminderList.forEach { r ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (r.done) Glass.Accent else Color.White.copy(alpha = 0.15f))
                            .clickable { reminderList = reminders.toggle(r.id) },
                    ) { if (r.done) Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(14.dp)) }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        r.text, color = Color.White.copy(alpha = if (r.done) 0.5f else 1f), fontSize = 15.sp,
                        textDecoration = if (r.done) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.Filled.Close, "Remover", tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(28.dp).clip(CircleShape).clickable { reminderList = reminders.remove(r.id) }.padding(6.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.Filled.Add, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f)) {
                    if (text.isEmpty()) Text("Novo lembrete", color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
                    BasicTextField(
                        value = text, onValueChange = { text = it }, singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(Glass.Accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (text.isNotBlank()) { reminderList = reminders.add(text.trim()); text = "" }
                        }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Notificações recentes
        TodayCard("Notificações") {
            if (!NotificationHub.hasAccess(context)) {
                CardButton("Permitir acesso às notificações") { NotificationHub.openAccessSettings(context) }
            } else if (recent.isEmpty()) {
                Text("Tudo limpo por aqui", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
            } else {
                recent.take(6).forEach { n ->
                    val app = byPackage[n.packageName]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { if (!NotificationHub.open(context, n)) app?.let(onOpenApp) }
                            .padding(vertical = 6.dp),
                    ) {
                        if (app != null) Image(app.icon, null, Modifier.size(30.dp)) else Spacer(Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(n.title.ifEmpty { app?.label ?: "" }, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (n.text.isNotEmpty()) {
                                Text(n.text, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Icon(
                            Icons.Filled.Close, "Dispensar", tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(28.dp).clip(CircleShape).clickable { NotificationHub.dismiss(n) }.padding(6.dp),
                        )
                    }
                }
            }
        }

        // Tempo de tela
        TodayCard("Tempo de tela hoje") {
            if (!ScreenTime.hasAccess(context)) {
                CardButton("Permitir acesso ao uso") { ScreenTime.openSettings(context) }
            } else {
                val total = usage.values.sum()
                Text(ScreenTime.format(total), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light)
                usage.entries.sortedByDescending { it.value }.take(3).forEach { (pkg, ms) ->
                    val app = byPackage[pkg]
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        if (app != null) Image(app.icon, null, Modifier.size(24.dp)) else Spacer(Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(app?.label ?: pkg, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        Text(ScreenTime.format(ms), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                }
            }
        }

        // Modo foco
        TodayCard("Modo foco") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (focusActive) "Ativo — apps que distraem estão escondidos" else "Desligado",
                    color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, modifier = Modifier.weight(1f),
                )
                Switch(checked = focusActive, onCheckedChange = { onToggleFocus() })
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun eventTime(e: CalendarEvent, locale: Locale): String {
    val day = Calendar.getInstance().apply { timeInMillis = e.begin }.get(Calendar.DAY_OF_YEAR)
    val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val prefix = when (day - today) { 0 -> "Hoje"; 1 -> "Amanhã"; else -> SimpleDateFormat("EEE d", locale).format(Date(e.begin)) }
    if (e.allDay) return "$prefix · dia inteiro"
    val f = SimpleDateFormat("HH:mm", locale)
    return "$prefix · ${f.format(Date(e.begin))}–${f.format(Date(e.end))}"
}

@Composable
private fun TodayCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .glass(RoundedCornerShape(26.dp), strength = 1.1f)
            .glassTint(Color(0x22101828))
            .padding(16.dp),
    ) {
        Text(title.uppercase(), color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun CardButton(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = Color.White,
        fontSize = 14.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Glass.Accent.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}
