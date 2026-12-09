package com.igor.frosthome.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Brush
import com.igor.frosthome.data.DockShape
import com.igor.frosthome.data.DockStyle
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.igor.frosthome.BuildConfig
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.BadgeStyle
import com.igor.frosthome.data.DoubleTapAction
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.FolderOpenMode
import com.igor.frosthome.data.IconPackInfo
import com.igor.frosthome.data.IconPacks
import com.igor.frosthome.data.IconShape
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.SwipeDownAction
import com.igor.frosthome.data.ThemeColors
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.system.NotificationHub
import com.igor.frosthome.system.NotificationStats
import com.igor.frosthome.system.SystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class Page { Main, IconPacks, Notifications }

/** Tela cheia de ajustes, em Material 3 sólido (sem vidro). */
@Composable
fun SettingsScreen(state: LauncherState, vm: LauncherViewModel, onClose: () -> Unit) {
    var page by remember { mutableStateOf(Page.Main) }
    BackHandler { if (page != Page.Main) page = Page.Main else onClose() }

    // Ícones da barra de status escuros quando o tema dos ajustes é claro
    val view = LocalView.current
    val dark = isSystemInDarkTheme()
    DisposableEffect(dark) {
        val window = (view.context as? Activity)?.window
        val ctrl = window?.let { WindowCompat.getInsetsController(it, view) }
        ctrl?.isAppearanceLightStatusBars = !dark
        ctrl?.isAppearanceLightNavigationBars = !dark
        onDispose {
            ctrl?.isAppearanceLightStatusBars = false
            ctrl?.isAppearanceLightNavigationBars = false
        }
    }

    SettingsTheme(state.settings) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState != Page.Main
                    (slideInHorizontally(tween(280)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(280)))
                        .togetherWith(slideOutHorizontally(tween(280)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(200)))
                },
                label = "settings",
            ) { p ->
                when (p) {
                    Page.Main -> MainPage(state, vm, onBack = onClose, onOpen = { page = it })
                    Page.IconPacks -> IconPackPage(state, vm, onBack = { page = Page.Main })
                    Page.Notifications -> NotificationsPage(state, onBack = { page = Page.Main })
                }
            }
        }
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Voltar") }
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun MainPage(state: LauncherState, vm: LauncherViewModel, onBack: () -> Unit, onOpen: (Page) -> Unit) {
    val context = LocalContext.current
    val s = state.settings
    var access by remember { mutableStateOf(NotificationHub.hasAccess(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { access = NotificationHub.hasAccess(context) }
    val packLabel = remember(s.iconPack) {
        if (s.iconPack.isEmpty()) "Ícones do sistema"
        else runCatching {
            context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(s.iconPack, 0)).toString()
        }.getOrDefault(s.iconPack)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemScrollOffset + listState.firstVisibleItemIndex * 100000 }
            .collect { Backdrop.bump() }
    }
    LazyColumn(Modifier.fillMaxSize(), state = listState) {
        item { TopBar("Ajustes", onBack) }

        // ---------- Aparência ----------
        item { Section("Aparência") }
        item {
            ChoiceRow("Estilo da interface", "Vidro fosco é translúcido; Sólido usa as cores do tema") {
                UiStyle.entries.forEach { u ->
                    FilterChip(selected = s.uiStyle == u, onClick = { vm.updateSettings { it.copy(uiStyle = u) } }, label = { Text(u.label) })
                }
            }
        }
        item {
            ChoiceRow(
                "Cores",
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Material You usa as cores do seu papel de parede"
                else "Material You precisa de Android 12+ (usa azul aqui)",
            ) {
                ThemeColors.entries.forEach { c -> ColorSwatch(c, s.themeColors == c) { vm.updateSettings { it.copy(themeColors = c) } } }
            }
        }
        item {
            SwitchRow(
                "Desfoque do papel de parede", "Android 12+, só no estilo Vidro fosco",
                s.blur, enabled = s.uiStyle == UiStyle.Glass,
            ) { b -> vm.updateSettings { it.copy(blur = b) } }
        }

        // ---------- Liquid Glass ----------
        if (s.uiStyle == UiStyle.Liquid || s.dockStyle == DockStyle.Liquid) {
            item { Section("Liquid Glass") }
            item { LiquidPreview() }
            item { BackdropStatus() }
            item {
                ChoiceRow("Predefinições", null) {
                    FilterChip(selected = false, label = { Text("Limpo") }, onClick = {
                        vm.updateSettings { it.copy(liquidRefraction = 75, liquidFrost = 0, liquidHighlight = 85, liquidTint = 5, liquidDispersion = 35) }
                    })
                    FilterChip(selected = false, label = { Text("Equilibrado") }, onClick = {
                        vm.updateSettings { it.copy(liquidRefraction = 60, liquidFrost = 35, liquidHighlight = 70, liquidTint = 15, liquidDispersion = 25) }
                    })
                    FilterChip(selected = false, label = { Text("Fosco") }, onClick = {
                        vm.updateSettings { it.copy(liquidRefraction = 45, liquidFrost = 90, liquidHighlight = 60, liquidTint = 20, liquidDispersion = 10) }
                    })
                }
            }
            item {
                SliderRow("Refração", "${s.liquidRefraction}%", s.liquidRefraction.toFloat(), 0f..100f) { v ->
                    vm.updateSettings { it.copy(liquidRefraction = v.roundToInt()) }
                }
            }
            item {
                SliderRow("Fosco", if (s.liquidFrost == 0) "Vidro limpo" else "${s.liquidFrost}%", s.liquidFrost.toFloat(), 0f..100f) { v ->
                    vm.updateSettings { it.copy(liquidFrost = v.roundToInt()) }
                }
            }
            item {
                SliderRow("Brilho da borda", "${s.liquidHighlight}%", s.liquidHighlight.toFloat(), 0f..100f) { v ->
                    vm.updateSettings { it.copy(liquidHighlight = v.roundToInt()) }
                }
            }
            item {
                SliderRow("Escurecimento", "${s.liquidTint}%", s.liquidTint.toFloat(), 0f..100f) { v ->
                    vm.updateSettings { it.copy(liquidTint = v.roundToInt()) }
                }
            }
            item {
                SliderRow("Dispersão de cor (arco-íris na borda)", "${s.liquidDispersion}%", s.liquidDispersion.toFloat(), 0f..100f) { v ->
                    vm.updateSettings { it.copy(liquidDispersion = v.roundToInt()) }
                }
            }
        }

        // ---------- Dock ----------
        item { Section("Dock") }
        item { DockPreview(state) }
        item { SwitchRow("Mostrar dock", null, s.dockEnabled) { b -> vm.updateSettings { it.copy(dockEnabled = b) } } }
        item {
            ChoiceRow("Estilo do dock", null) {
                DockStyle.entries.forEach { d ->
                    FilterChip(selected = s.dockStyle == d, onClick = { vm.updateSettings { it.copy(dockStyle = d) } }, label = { Text(d.label) })
                }
            }
        }
        item {
            ChoiceRow("Formato do dock", null) {
                DockShape.entries.forEach { d ->
                    FilterChip(selected = s.dockShape == d, onClick = { vm.updateSettings { it.copy(dockShape = d) } }, label = { Text(d.label) })
                }
            }
        }
        item {
            ChoiceRow("Máximo de apps no dock", null) {
                (4..7).forEach { n ->
                    FilterChip(selected = s.dockMaxIcons == n, onClick = { vm.updateSettings { it.copy(dockMaxIcons = n) } }, label = { Text("$n") })
                }
            }
        }
        item {
            SliderRow("Arredondamento", "${s.dockCorner} dp", s.dockCorner.toFloat(), 0f..44f) { v ->
                vm.updateSettings { it.copy(dockCorner = v.roundToInt()) }
            }
        }
        item {
            SliderRow("Tamanho dos ícones do dock", "${s.dockIconScale}%", s.dockIconScale.toFloat(), 70f..130f) { v ->
                vm.updateSettings { it.copy(dockIconScale = v.roundToInt()) }
            }
        }
        item { SwitchRow("Nomes dos apps no dock", null, s.dockLabels) { b -> vm.updateSettings { it.copy(dockLabels = b) } } }

        // ---------- Ícones ----------
        item { Section("Ícones") }
        item { NavRow("Pacote de ícones", packLabel) { onOpen(Page.IconPacks) } }
        item {
            ChoiceRow("Formato dos ícones", "Aplica aos ícones adaptativos dos apps") {
                IconShape.entries.forEach { sh ->
                    FilterChip(selected = s.iconShape == sh, onClick = { vm.updateSettings { it.copy(iconShape = sh) } }, label = { Text(sh.label) })
                }
            }
        }
        item {
            SwitchRow(
                "Ícones temáticos (Material You)",
                "Android 13+: pinta os ícones com as cores do tema, nos apps que suportam",
                s.themedIcons, enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            ) { b -> vm.updateSettings { it.copy(themedIcons = b) } }
        }
        item {
            SliderRow("Tamanho dos ícones", "${s.iconSizeDp} dp", s.iconSizeDp.toFloat(), 42f..68f) { v ->
                vm.updateSettings { it.copy(iconSizeDp = v.roundToInt()) }
            }
        }
        item { SwitchRow("Mostrar nomes dos apps", null, s.showLabels) { b -> vm.updateSettings { it.copy(showLabels = b) } } }

        // ---------- Tela inicial e gaveta ----------
        item { Section("Tela inicial e gaveta") }
        item {
            ChoiceRow("Colunas na gaveta", null) {
                listOf(4, 5, 6).forEach { n ->
                    FilterChip(selected = s.drawerColumns == n, onClick = { vm.updateSettings { it.copy(drawerColumns = n) } }, label = { Text("$n") })
                }
            }
        }
        item {
            ChoiceRow("Colunas na tela inicial", null) {
                listOf(4, 5).forEach { n ->
                    FilterChip(selected = s.homeColumns == n, onClick = { vm.updateSettings { it.copy(homeColumns = n) } }, label = { Text("$n") })
                }
            }
        }
        item { SwitchRow("Mostrar relógio", null, s.showClock) { b -> vm.updateSettings { it.copy(showClock = b) } } }
        item { SwitchRow("Relógio 24 horas", null, s.clock24h) { b -> vm.updateSettings { it.copy(clock24h = b) } } }
        item { NavRow("Ordenar gaveta de A a Z", "Desfaz a ordem personalizada") { vm.sortDrawerAlphabetically() } }

        // ---------- Pastas ----------
        item { Section("Pastas") }
        item {
            ChoiceRow("Abrir pastas como", null) {
                FolderOpenMode.entries.forEach { m ->
                    FilterChip(selected = s.folderOpenMode == m, onClick = { vm.updateSettings { it.copy(folderOpenMode = m) } }, label = { Text(m.label) })
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Formato padrão das novas pastas", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                val sample = remember(state.apps) { Folder("s", "", s.defaultFolderShape, s.defaultFolderStyle, state.apps.keys.take(9)) }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF2A3245))
                        .padding(8.dp)
                ) {
                    ShapePicker(s.defaultFolderShape, sample.copy(style = s.defaultFolderStyle), state.apps) { sh ->
                        vm.updateSettings { it.copy(defaultFolderShape = sh) }
                    }
                }
            }
        }
        item {
            ChoiceRow("Ícones dentro da pasta", null) {
                com.igor.frosthome.data.FolderStyle.entries.forEach { st ->
                    FilterChip(selected = s.defaultFolderStyle == st, onClick = { vm.updateSettings { it.copy(defaultFolderStyle = st) } }, label = { Text(st.label) })
                }
            }
        }
        item {
            ChoiceRow("Colunas dentro da pasta", null) {
                listOf(3, 4, 5).forEach { n ->
                    FilterChip(selected = s.folderColumns == n, onClick = { vm.updateSettings { it.copy(folderColumns = n) } }, label = { Text("$n") })
                }
            }
        }
        item {
            SliderRow("Largura da pasta", "${s.folderWidthPct}%", s.folderWidthPct.toFloat(), 60f..100f) { v ->
                vm.updateSettings { it.copy(folderWidthPct = v.roundToInt()) }
            }
        }
        item {
            SliderRow("Altura máxima da pasta", "${s.folderHeightPct}% da tela", s.folderHeightPct.toFloat(), 30f..85f) { v ->
                vm.updateSettings { it.copy(folderHeightPct = v.roundToInt()) }
            }
        }

        // ---------- Notificações ----------
        item { Section("Notificações") }
        item {
            NavRow(
                "Acesso às notificações",
                if (access) "Ativo — contando notificações de cada app" else "Desativado — toque para permitir",
                trailing = { if (access) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary) },
            ) { NotificationHub.openAccessSettings(context) }
        }
        item {
            ChoiceRow("Contador nos ícones", null) {
                BadgeStyle.entries.forEach { b ->
                    FilterChip(selected = s.badgeStyle == b, onClick = { vm.updateSettings { it.copy(badgeStyle = b) } }, label = { Text(b.label) })
                }
            }
        }
        item { NavRow("Estatísticas por app", "Quantas notificações cada app enviou") { onOpen(Page.Notifications) } }

        // ---------- Gestos ----------
        item { Section("Gestos") }
        item {
            ChoiceRow("Toque duplo na tela inicial", null) {
                DoubleTapAction.entries.forEach { a ->
                    FilterChip(selected = s.doubleTap == a, onClick = { vm.updateSettings { it.copy(doubleTap = a) } }, label = { Text(a.label) })
                }
            }
        }
        item {
            ChoiceRow("Deslizar para baixo", null) {
                SwipeDownAction.entries.forEach { a ->
                    FilterChip(selected = s.swipeDown == a, onClick = { vm.updateSettings { it.copy(swipeDown = a) } }, label = { Text(a.label) })
                }
            }
        }
        item { NavRow("Permissão de gestos", "Necessária para bloquear a tela com toque duplo") { SystemActions.openAccessibilitySettings(context) } }

        // ---------- Sistema ----------
        item { Section("Sistema") }
        item { NavRow("Definir como launcher padrão", null) { SystemActions.openHomeSettings(context) } }
        item { NavRow("Papel de parede", null) { SystemActions.pickWallpaper(context) } }
        item {
            Text(
                "FrostHome ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp),
            )
        }
    }
}

@Composable
private fun IconPackPage(state: LauncherState, vm: LauncherViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var packs by remember { mutableStateOf<List<IconPackInfo>?>(null) }
    LaunchedEffect(Unit) { packs = withContext(Dispatchers.IO) { IconPacks.installed(context) } }
    val current = state.settings.iconPack

    Column(Modifier.fillMaxSize()) {
        TopBar("Pacote de ícones", onBack)
        LazyColumn(Modifier.weight(1f)) {
            item {
                PackRow(null, "Ícones do sistema", "Os ícones originais de cada app", current.isEmpty()) {
                    vm.updateSettings { it.copy(iconPack = "") }
                }
            }
            val list = packs
            if (list == null) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(20.dp)) }
            } else {
                items(list, key = { it.packageName }) { p ->
                    PackRow(p, p.label, p.packageName, current == p.packageName) {
                        vm.updateSettings { it.copy(iconPack = p.packageName) }
                    }
                }
                item {
                    Column(Modifier.padding(20.dp)) {
                        Text(
                            if (list.isEmpty()) "Nenhum pacote de ícones instalado."
                            else "Apps que o pacote não cobre recebem o fundo/máscara do próprio pacote, quando ele tiver.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=icon pack&c=apps"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }) { Text("Procurar pacotes na Play Store") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackRow(info: IconPackInfo?, title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        val icon = info?.icon
        if (icon != null) Image(icon, null, Modifier.size(44.dp))
        else Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
private fun NotificationsPage(state: LauncherState, onBack: () -> Unit) {
    val context = LocalContext.current
    val statsStore = remember { NotificationStats(context) }
    val version by NotificationHub.statsVersion.collectAsState()
    val active by NotificationHub.counts.collectAsState()
    var resetTick by remember { mutableIntStateOf(0) }
    val stats = remember(version, resetTick) { statsStore.all() }
    var access by remember { mutableStateOf(NotificationHub.hasAccess(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { access = NotificationHub.hasAccess(context) }
    val byPackage = remember(state.apps) { state.apps.values.associateBy { it.packageName } }
    val max = (stats.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)

    Column(Modifier.fillMaxSize()) {
        TopBar("Notificações por app", onBack)
        if (!access) {
            Column(
                Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(16.dp)
            ) {
                Text("Permita o acesso às notificações", fontWeight = FontWeight.SemiBold)
                Text("Assim a FrostHome consegue contar as notificações de cada app e mostrar os contadores nos ícones.")
                Spacer(Modifier.height(10.dp))
                Button(onClick = { NotificationHub.openAccessSettings(context) }) { Text("Permitir") }
            }
        }
        val since = statsStore.since()
        if (since > 0) {
            Text(
                "Contando desde ${SimpleDateFormat("d/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(since))} · " +
                    "${stats.sumOf { it.today }} hoje · ${stats.sumOf { it.total }} no total",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            if (stats.isEmpty()) {
                item {
                    Text(
                        "Nenhuma notificação registrada ainda.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
            items(stats, key = { it.packageName }) { st ->
                val app = byPackage[st.packageName]
                val label = app?.label ?: remember(st.packageName) {
                    runCatching {
                        context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(st.packageName, 0)).toString()
                    }.getOrDefault(st.packageName)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    if (app != null) Image(app.icon, null, Modifier.size(40.dp))
                    else Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            val now = active[st.packageName] ?: 0
                            if (now > 0) {
                                Text(
                                    "$now agora",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { st.total.toFloat() / max },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        )
                        Text(
                            "Hoje: ${st.today} · Total: ${st.total}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            if (stats.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { statsStore.reset(); resetTick++ },
                        modifier = Modifier.navigationBarsPadding().padding(20.dp),
                    ) { Text("Zerar estatísticas") }
                }
            }
        }
    }
}

// ---------- componentes ----------

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 4.dp),
    )
}

@Composable
private fun NavRow(title: String, subtitle: String?, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) trailing() else Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onChange(!value) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            val alpha = if (enabled) 1f else 0.45f
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha))
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = value, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun ChoiceRow(title: String, subtitle: String?, chips: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp))
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
        ) { chips() }
    }
}

@Composable
private fun SliderRow(title: String, value: String, current: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = current, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ColorSwatch(c: ThemeColors, selected: Boolean, onClick: () -> Unit) {
    val color = if (c == ThemeColors.MaterialYou) {
        frostColorScheme(ThemeColors.MaterialYou, isSystemInDarkTheme()).primary
    } else Color(c.argb)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(4.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color)
                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
        ) {
            if (selected) Icon(Icons.Filled.Check, null, tint = Color.Black)
        }
        Text(c.label, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun PreviewBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .then(
                if (Backdrop.available) Modifier.backdropWindow()
                else Modifier.background(
                    Brush.linearGradient(listOf(Color(0xFF3A6FF7), Color(0xFFB84FE0), Color(0xFFF7B733)))
                )
            ),
        content = content,
    )
}

@Composable
private fun LiquidPreview() {
    PreviewBackground(Modifier.height(170.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.Center),
        ) {
            Box(Modifier.size(88.dp).surface(SurfaceKind.Liquid, CircleShape))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(width = 150.dp, height = 72.dp).surface(SurfaceKind.Liquid, RoundedCornerShape(26.dp)),
            ) { Text("Liquid Glass", color = Color.White, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun BackdropStatus() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { Backdrop.setFromUri(context, uri) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (!Backdrop.available) Backdrop.requestReload() }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
        val msg = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ->
                "O Liquid Glass precisa de Android 13 ou mais novo. Neste aparelho ele usa o vidro fosco."
            Backdrop.available -> "Papel de parede detectado: os painéis estão refratando o fundo."
            else -> "Para refratar, a FrostHome precisa enxergar o papel de parede. Escolha o papel de parede por aqui " +
                "(ele também vira o papel de parede do sistema) ou permita a leitura do atual."
        }
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Escolher papel de parede") }
                if (!Backdrop.available) {
                    OutlinedButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}"),
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }) { Text("Ler o atual") }
                }
            }
        }
    }
}

@Composable
private fun DockPreview(state: LauncherState) {
    val s = state.settings
    val kind = when (s.dockStyle) {
        DockStyle.Glass -> SurfaceKind.Frosted
        DockStyle.Liquid -> SurfaceKind.Liquid
        DockStyle.Solid -> SurfaceKind.Solid
        DockStyle.Transparent -> SurfaceKind.None
    }
    val corner = (s.dockCorner * 0.75f).dp
    val shape = when (s.dockShape) {
        DockShape.Floating -> RoundedCornerShape(corner)
        DockShape.Pill -> RoundedCornerShape(50)
        DockShape.Bar -> RoundedCornerShape(topStart = corner, topEnd = corner)
    }
    val icons = (state.dock.mapNotNull { id -> state.apps[id.removePrefix("a:")] } +
        state.apps.values.take(7)).distinct().take(s.dockMaxIcons)
    val iconSize = (40f * s.dockIconScale / 100f).dp
    PreviewBackground(Modifier.height(130.dp)) {
        if (s.dockEnabled) {
            val mod = when (s.dockShape) {
                DockShape.Bar -> Modifier.fillMaxWidth()
                DockShape.Pill -> Modifier.padding(bottom = 12.dp)
                DockShape.Floating -> Modifier.padding(12.dp).fillMaxWidth()
            }
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(mod)
                    .surface(kind, shape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                icons.forEach { app ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Image(app.icon, null, Modifier.size(iconSize))
                        if (s.dockLabels) Text(app.label, color = Color.White, fontSize = 9.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}
