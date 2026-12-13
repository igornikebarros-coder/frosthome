package com.igor.frosthome.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.asImageBitmap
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
    widgets: com.igor.frosthome.widgets.WidgetController? = null,
    onAddWidget: () -> Unit = {},
    onRemoveWidget: (String) -> Unit = {},
    onMoveWidget: (String, Int) -> Unit = { _, _ -> },
    onUpdateSettings: ((com.igor.frosthome.data.Settings) -> com.igor.frosthome.data.Settings) -> Unit = {},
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

        // Widgets escolhidos (de outros apps ou do Nimbus), no mesmo estilo de vidro da interface
        // Resumo inteligente do dia (chuva, próximo compromisso, bateria…)
        SmartSummary(weather, events, recent.size)

        TodayWidgets(state, widgets, onAddWidget, onRemoveWidget, onMoveWidget)

        // Notícias dos sites escolhidos (como o Discover do Google)
        if (state.settings.showNews) NewsSection(state.settings.newsSources, refresh) { list -> onUpdateSettings { it.copy(newsSources = list) } }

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
                    box.unread == 0 -> Text("Nenhum e-mail não lido", color = Color.White, fontSize = 15.sp)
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
                    GlyphIcon(weatherGlyph(w.code, isNightNow()), 40.dp)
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
                Text("Nada nas próximas 48 horas", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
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


// ======================= Widgets na página Hoje =======================

/** Widgets do Nimbus que cabem dois por linha. */
private val TodaySmall = setOf(
    com.igor.frosthome.data.Ids.WEATHER, com.igor.frosthome.data.Ids.BATTERY, com.igor.frosthome.data.Ids.AGENDA,
    com.igor.frosthome.data.Ids.GREETING_SMALL, com.igor.frosthome.data.Ids.GREETING_CLEAR, com.igor.frosthome.data.Ids.YEAR,
    com.igor.frosthome.data.Ids.REMINDERS, com.igor.frosthome.data.Ids.WEATHER_DETAILS, com.igor.frosthome.data.Ids.ANALOG,
    com.igor.frosthome.data.Ids.MONTH, com.igor.frosthome.data.Ids.WEATHER_PILL,
    com.igor.frosthome.data.Ids.COUNTDOWN, com.igor.frosthome.data.Ids.DEVICES, com.igor.frosthome.data.Ids.WEATHER_ANIM,
)

@Composable
private fun TodayWidgets(
    state: LauncherState,
    widgets: com.igor.frosthome.widgets.WidgetController?,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onMove: (String, Int) -> Unit,
) {
    val s = state.settings
    val ids = s.todayWidgets
    var editing by remember { mutableStateOf(false) }
    val views = remember { HashMap<Int, android.view.View>() }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Agrupa: widgets pequenos do Nimbus lado a lado; os outros ocupam a largura toda
    val rows = remember(ids) {
        val out = mutableListOf<List<String>>()
        var pending: String? = null
        for (id in ids) {
            if (id in TodaySmall) {
                if (pending == null) pending = id else { out += listOf(pending, id); pending = null }
            } else {
                pending?.let { out += listOf(it); pending = null }
                out += listOf(id)
            }
        }
        pending?.let { out += listOf(it) }
        out
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalWidgetCorner provides s.widgetCorner.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { id -> androidx.compose.runtime.key(id) {
                        val small = id in TodaySmall
                        val pill = id == com.igor.frosthome.data.Ids.WEATHER_PILL
                        val hostH = remember(id) {
                            if (!com.igor.frosthome.data.Ids.isWidget(id)) 0.dp else {
                                val info = widgets?.info(com.igor.frosthome.data.Ids.widgetId(id))
                                val byCells = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && (info?.targetCellHeight ?: 0) > 0)
                                    info!!.targetCellHeight * 92f else 0f
                                val byMin = (info?.minHeight ?: 0) / density.density
                                maxOf(byCells, byMin, 110f).coerceAtMost(420f).dp
                            }
                        }
                        val h = when {
                            com.igor.frosthome.data.Ids.isWidget(id) -> hostH
                            pill -> 72.dp
                            small -> 0.dp // quadrado (aspectRatio)
                            else -> 170.dp
                        }
                        val shape = RoundedCornerShape(s.widgetCorner.dp)
                        Box(
                            Modifier
                                .weight(1f)
                                .let { if (small && !pill) it.aspectRatio(1f) else it.height(h) }
                                .let {
                                    if (com.igor.frosthome.data.Ids.isWidget(id) && s.widgetBackdrop)
                                        it.glass(shape, strength = 1.1f).glassTint(Color(0x22101828)).clip(shape)
                                    else it
                                }
                        ) {
                            if (com.igor.frosthome.data.Ids.isWidget(id)) {
                                if (widgets != null) WidgetCell(com.igor.frosthome.data.Ids.widgetId(id), widgets, views)
                            } else GlassWidgetById(id, s.userName)
                            if (editing) Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                            ) {
                                EditDot("↑") { onMove(id, -1) }
                                EditDot("↓") { onMove(id, 1) }
                                EditDot("✕") { onRemove(id) }
                            }
                        }
                    } }
                    // Linha com um só widget pequeno: completa o espaço
                    if (row.size == 1 && row[0] in TodaySmall) Spacer(Modifier.weight(1f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                GlassPill("+ Adicionar widget", onAdd)
                if (ids.isNotEmpty()) GlassPill(if (editing) "Concluir" else "Editar") { editing = !editing }
            }
        }
    }
}

@Composable
private fun EditDot(text: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
    ) { Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun GlassPill(text: String, onClick: () -> Unit) {
    Text(
        text, style = LabelStyle, fontSize = 14.sp,
        modifier = Modifier
            .glass(RoundedCornerShape(50), strength = 1.1f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}


// ======================= Resumo inteligente =======================

@Composable
private fun SmartSummary(weather: Weather?, events: List<CalendarEvent>, notifCount: Int) {
    val context = LocalContext.current
    val forecast by produceState<com.igor.frosthome.data.Forecast?>(null) {
        value = withContext(Dispatchers.IO) { WeatherRepo.forecast(context) }
    }
    val minute = rememberTicker(60_000L)
    val now = remember(minute) { System.currentTimeMillis() }
    val battery = remember(minute) {
        val i = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        val lvl = i?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val sc = i?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
        val plugged = (i?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        if (lvl < 0) null else (lvl * 100 / sc) to plugged
    }
    class Line(val glyph: Glyph, val text: String, val action: Pair<String, () -> Unit>? = null)
    val lines = buildList {
        // Chuva nas próximas 12 horas
        val rain = forecast?.hours?.take(12)?.firstOrNull { it.rain >= 50 }
        if (rain != null) add(Line(Glyph.Rain, "Chuva por volta das ${rain.hour}h (${rain.rain}%). Leve guarda-chuva."))
        else forecast?.days?.firstOrNull()?.let { d ->
            if (d.max >= 30) add(Line(Glyph.Sun, "Dia quente: máxima de ${d.max}°. Beba água."))
            else if (d.min <= 12) add(Line(Glyph.Thermometer, "Mínima de ${d.min}°. Leve um casaco."))
        }
        // Próximo compromisso
        val next = events.firstOrNull { !it.allDay && it.begin > now }
        if (next != null) {
            val mins = ((next.begin - now) / 60_000L).toInt()
            val whenTxt = when {
                mins < 1 -> "agora"
                mins < 60 -> "em $mins min"
                mins < 24 * 60 -> "às " + SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(next.begin))
                else -> "amanhã"
            }
            val act = if (next.location.isNotBlank() && mins < 6 * 60) "Rota" to {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(next.location)))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                Unit
            } else null
            add(Line(Glyph.Alarm, "${next.title} $whenTxt" + (if (next.location.isNotBlank()) " · ${next.location}" else ""), act))
        }
        val today = events.count { val c = Calendar.getInstance().apply { timeInMillis = it.begin }; c.get(Calendar.DAY_OF_YEAR) == Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
        if (today > 1) add(Line(Glyph.Check, "$today compromissos hoje"))
        battery?.let { (lvl, plugged) -> if (lvl <= 20 && !plugged) add(Line(Glyph.Phone, "Bateria em $lvl%. Carregue antes de sair.")) }
        if (notifCount >= 5) add(Line(Glyph.Message, "$notifCount notificações esperando"))
    }
    if (lines.isEmpty()) return
    TodayCard("Seu dia") {
        lines.forEach { l ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                GlyphIcon(l.glyph, 20.dp)
                Spacer(Modifier.width(12.dp))
                Text(l.text, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                l.action?.let { (label, run) ->
                    Text(
                        label, color = Glass.Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { run() }.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

// ======================= Notícias =======================

@Composable
private fun NewsSection(sources: List<String>, refresh: Int, onSources: (List<String>) -> Unit) {
    val context = LocalContext.current
    var force by remember { mutableIntStateOf(0) }
    val items by produceState<List<com.igor.frosthome.data.NewsItem>?>(null, sources, refresh, force) {
        value = withContext(Dispatchers.IO) { com.igor.frosthome.data.News.load(context, sources, force > 0) }
    }
    var choosing by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, top = 6.dp)) {
        Text("Notícias", style = LabelStyle, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(
            "Sites", color = Color.White, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).glass(RoundedCornerShape(50), strength = 1.0f, sampleBackdrop = false)
                .clickable { choosing = true }.padding(horizontal = 14.dp, vertical = 7.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "Atualizar", color = Color.White, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).glass(RoundedCornerShape(50), strength = 1.0f, sampleBackdrop = false)
                .clickable { force++ }.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
    val list = items
    when {
        list == null -> Text("Carregando notícias…", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(6.dp))
        list.isEmpty() -> Text("Sem notícias agora. Confira a internet ou escolha outros sites.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(6.dp))
        else -> {
            val shown = if (showAll) list else list.take(8)
            shown.forEachIndexed { i, n -> NewsCard(n, big = i == 0 || i % 5 == 0) }
            if (list.size > shown.size) Text(
                "Mostrar mais", color = Glass.Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).clickable { showAll = true }.padding(12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    if (choosing) NewsSourcesDialog(sources.ifEmpty { com.igor.frosthome.data.News.defaults }, onDone = { onSources(it); choosing = false }, onCancel = { choosing = false })
}

@Composable
private fun NewsCard(n: com.igor.frosthome.data.NewsItem, big: Boolean) {
    val context = LocalContext.current
    val img by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, n.image) {
        value = n.image?.let { u -> withContext(Dispatchers.IO) { com.igor.frosthome.data.News.image(u)?.asImageBitmap() } }
    }
    val ago = if (n.time > 0) android.text.format.DateUtils.getRelativeTimeSpanString(n.time, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString() else ""
    val open = {
        if (com.igor.frosthome.data.News.isWebLink(n.link)) runCatching {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(n.link)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Unit
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .glass(RoundedCornerShape(26.dp), strength = 1.1f)
            .glassTint(Color(0x22101828))
            .clickable { open() }
    ) {
        if (big && img != null) {
            androidx.compose.foundation.Image(
                img!!, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(180.dp),
            )
        }
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(n.title, color = Color.White, fontSize = if (big) 17.sp else 15.sp, fontWeight = FontWeight.Medium, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text(listOf(n.source, ago).filter { it.isNotEmpty() }.joinToString(" · "), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            if (!big && img != null) {
                Spacer(Modifier.width(12.dp))
                androidx.compose.foundation.Image(
                    img!!, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)),
                )
            }
        }
    }
}

@Composable
private fun NewsSourcesDialog(current: List<String>, onDone: (List<String>) -> Unit, onCancel: () -> Unit) {
    var picked by remember { mutableStateOf(current.toSet()) }
    var custom by remember { mutableStateOf("") }
    val extra = current.filter { u -> com.igor.frosthome.data.News.presets.none { it.url == u } }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Sites de notícias") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                (com.igor.frosthome.data.News.presets.map { it.name to it.url } + extra.map { com.igor.frosthome.data.News.nameFor(it) to it }).forEach { (name, url) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { picked = if (url in picked) picked - url else picked + url }.padding(vertical = 2.dp),
                    ) {
                        androidx.compose.material3.Checkbox(url in picked, { picked = if (url in picked) picked - url else picked + url })
                        Text(name)
                    }
                }
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    custom, { custom = it }, singleLine = true,
                    label = { Text("Outro site (endereço do feed RSS)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                val c = custom.trim().let { if (it.isNotEmpty() && !it.startsWith("http")) "https://$it" else it }
                onDone((picked + listOfNotNull(c.ifEmpty { null })).toList())
            }) { Text("Salvar") }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onCancel) { Text("Cancelar") } },
    )
}
