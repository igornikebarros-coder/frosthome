package com.igor.frosthome.ui

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.igor.frosthome.BuildConfig
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.data.Actions
import com.igor.frosthome.data.AppInfo
import com.igor.frosthome.data.BadgeStyle
import com.igor.frosthome.data.DockShape
import com.igor.frosthome.data.DockStyle
import com.igor.frosthome.data.Folder
import com.igor.frosthome.data.FolderOpenMode
import com.igor.frosthome.data.FolderStyle
import com.igor.frosthome.data.Gesture
import com.igor.frosthome.data.GlassOpacity
import com.igor.frosthome.data.IconPackInfo
import com.igor.frosthome.data.IconPacks
import com.igor.frosthome.data.IconShape
import com.igor.frosthome.data.LauncherState
import com.igor.frosthome.data.LeftPage
import com.igor.frosthome.data.ReturnAnimation
import com.igor.frosthome.data.OpenAnimation
import com.igor.frosthome.data.OpenTint
import com.igor.frosthome.data.TintSchedule
import com.igor.frosthome.data.PageTransition
import com.igor.frosthome.data.Parallax
import com.igor.frosthome.data.ScreenTime
import com.igor.frosthome.data.Settings
import com.igor.frosthome.data.ThemeColors
import com.igor.frosthome.data.UiStyle
import com.igor.frosthome.data.granted
import com.igor.frosthome.system.NotificationHub
import com.igor.frosthome.system.NotificationStats
import com.igor.frosthome.system.Shortcuts
import com.igor.frosthome.system.SystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class Page(val title: String) {
    Hub("Ajustes"),
    Appearance("Aparência"),
    Icons("Ícones"),
    IconPacks("Pacote de ícones"),
    Home("Tela inicial"),
    Drawer("Gaveta de apps"),
    Dock("Dock"),
    Folders("Pastas"),
    Gestures("Gestos"),
    Notifications("Notificações e uso"),
    Privacy("Privacidade e foco"),
    Backup("Backup e temas"),
    System("Sistema e permissões"),
}

/** Ajustes em tela cheia, Material 3 sólido, organizados por categoria. */
@Composable
fun SettingsScreen(state: LauncherState, vm: LauncherViewModel, onClose: () -> Unit) {
    var page by remember { mutableStateOf(Page.Hub) }
    BackHandler {
        page = when (page) {
            Page.Hub -> { onClose(); Page.Hub }
            Page.IconPacks -> Page.Icons
            else -> Page.Hub
        }
    }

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
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally(tween(260)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(260)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(160)))
                },
                label = "settings",
            ) { p ->
                val back = { page = if (p == Page.IconPacks) Page.Icons else Page.Hub }
                when (p) {
                    Page.Hub -> HubPage(state, vm, onBack = onClose, onOpen = { page = it })
                    Page.Appearance -> SubPage(p.title, back) { appearance(state, vm) }
                    Page.Icons -> SubPage(p.title, back) { icons(state, vm) { page = Page.IconPacks } }
                    Page.IconPacks -> IconPackPage(state, vm, back)
                    Page.Home -> SubPage(p.title, back) { home(state, vm) }
                    Page.Drawer -> SubPage(p.title, back) { drawer(state, vm) }
                    Page.Dock -> SubPage(p.title, back) { dock(state, vm) }
                    Page.Folders -> SubPage(p.title, back) { folders(state, vm) }
                    Page.Gestures -> SubPage(p.title, back) { gestures(state, vm) }
                    Page.Notifications -> NotificationsPage(state, back)
                    Page.Privacy -> SubPage(p.title, back) { privacy(state, vm) }
                    Page.Backup -> SubPage(p.title, back) { backup(state, vm) }
                    Page.System -> SubPage(p.title, back) { system() }
                }
            }
        }
    }
}

// ===================== estrutura =====================

private class SectionScope {
    val items = mutableListOf<@Composable () -> Unit>()
    fun group(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
        items.add { Group(title, content) }
    }
    fun custom(content: @Composable () -> Unit) { items.add(content) }
}

@Composable
private fun SubPage(title: String, onBack: () -> Unit, build: SectionScope.() -> Unit) {
    val scope = SectionScope().apply(build)
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemScrollOffset + listState.firstVisibleItemIndex * 100000 }.collect { Backdrop.bump() }
    }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 32.dp)) {
        item { TopBar(title, onBack) }
        items(scope.items.size) { i -> scope.items[i]() }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Voltar") }
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp))
    }
}

@Composable
private fun Group(title: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        if (title != null) {
            Text(
                title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 6.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(vertical = 6.dp),
            content = content,
        )
    }
}

// ===================== página principal =====================

private data class Category(val page: Page, val icon: ImageVector, val color: Color, val subtitle: String)

@Composable
private fun HubPage(state: LauncherState, vm: LauncherViewModel, onBack: () -> Unit, onOpen: (Page) -> Unit) {
    val s = state.settings
    val groups = listOf(
        listOf(
            Category(Page.Appearance, Icons.Filled.Star, Color(0xFF7FA7FF), "Estilo, cores, Liquid Glass, profundidade"),
            Category(Page.Icons, Icons.Filled.Favorite, Color(0xFFFF8FB1), "Pacotes, formato, temáticos, animação"),
        ),
        listOf(
            Category(Page.Home, Icons.Filled.Home, Color(0xFF6FD3A5), "Páginas, grade, transições, página Hoje"),
            Category(Page.Drawer, Icons.Filled.Menu, Color(0xFFFFB86B), "Abas, sugestões, busca universal"),
            Category(Page.Dock, Icons.Filled.KeyboardArrowUp, Color(0xFF9FD0FF), "Estilo, formato e tamanho"),
            Category(Page.Folders, Icons.Filled.Create, Color(0xFFC6A6FF), "Formato, como abrem, tamanho"),
        ),
        listOf(
            Category(Page.Gestures, Icons.Filled.ThumbUp, Color(0xFFFFD36B), "Dois dedos, pinça, toque duplo"),
            Category(Page.Notifications, Icons.Filled.Notifications, Color(0xFFFF9C8A), "Contadores, estatísticas, tempo de uso"),
            Category(Page.Privacy, Icons.Filled.Lock, Color(0xFF8FE3D9), "Apps ocultos e modo foco"),
        ),
        listOf(
            Category(Page.Backup, Icons.Filled.Share, Color(0xFFB4C7FF), "Exportar e importar temas e layout"),
            Category(Page.System, Icons.Filled.Build, Color(0xFFBFC6D4), "Launcher padrão, permissões e erros"),
        ),
    )
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemScrollOffset + listState.firstVisibleItemIndex * 100000 }.collect { Backdrop.bump() }
    }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Fechar") }
                Text("Ajustes", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
                Text(
                    "FrostHome ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, bottom = 12.dp),
                )
            }
        }
        // Cartão de destaque: prévia + troca rápida de estilo
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                PreviewBackground(Modifier.height(180.dp), horizontalPadding = 0) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(width = 190.dp, height = 70.dp).glass(RoundedCornerShape(26.dp), strength = 1.2f),
                        ) { Text(s.uiStyle.label, color = Color.White, fontWeight = FontWeight.SemiBold) }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.glass(RoundedCornerShape(24.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            state.dock.take(4).mapNotNull { state.apps[it.removePrefix("a:")] }.ifEmpty { state.apps.values.take(4) }.forEach {
                                Image(it.icon, null, Modifier.size(36.dp))
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 10.dp),
                ) {
                    UiStyle.entries.forEach { u ->
                        FilterChip(selected = s.uiStyle == u, onClick = { vm.updateSettings { it.copy(uiStyle = u) } }, label = { Text(u.label) })
                    }
                }
            }
        }
        items(groups.size) { gi ->
            Group(null) {
                groups[gi].forEach { c -> CategoryRow(c) { onOpen(c.page) } }
            }
        }
    }
}

@Composable
private fun CategoryRow(c: Category, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(42.dp).clip(CircleShape).background(c.color.copy(alpha = 0.22f)),
        ) { Icon(c.icon, null, tint = c.color, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(c.page.title, style = MaterialTheme.typography.titleMedium)
            Text(c.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ===================== categorias =====================

private fun SectionScope.appearance(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Estilo") {
        ChoiceRow("Estilo da interface", null) {
            UiStyle.entries.forEach { u -> Chip(s.uiStyle == u, u.label) { vm.updateSettings { it.copy(uiStyle = u) } } }
        }
        ChoiceRow(
            "Cores",
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Material You usa as cores do seu papel de parede" else "Material You precisa de Android 12+",
        ) {
            ThemeColors.entries.forEach { c -> ColorSwatch(c, s.themeColors == c) { vm.updateSettings { it.copy(themeColors = c) } } }
        }
        // Tom e intensidade: valem para o Vidro fosco, o Desfoque e os painéis por cima dos apps
        ChoiceRow("Trocar o tom automaticamente", "Vidro claro de dia e escuro à noite") {
            TintSchedule.entries.forEach { t -> Chip(s.tintSchedule == t, t.label) { vm.updateSettings { it.copy(tintSchedule = t) } } }
        }
        when (s.tintSchedule) {
            TintSchedule.Manual -> ChoiceRow("Tom do vidro", "Claro deixa os painéis esbranquiçados; Escuro, escurecidos") {
                OpenTint.entries.forEach { t -> Chip(s.blurTint == t, t.label) { vm.updateSettings { it.copy(blurTint = t) } } }
            }
            TintSchedule.Time -> {
                val context = LocalContext.current
                NavRow("Claro a partir de", hhmm(s.dayStart)) {
                    TimePickerDialog(context, { _, h, m -> vm.updateSettings { it.copy(dayStart = h * 60 + m) } }, s.dayStart / 60, s.dayStart % 60, true).show()
                }
                NavRow("Escuro a partir de", hhmm(s.nightStart)) {
                    TimePickerDialog(context, { _, h, m -> vm.updateSettings { it.copy(nightStart = h * 60 + m) } }, s.nightStart / 60, s.nightStart % 60, true).show()
                }
                Hint("O véu ao abrir apps também acompanha o horário.")
            }
            TintSchedule.System -> Hint("Segue o modo escuro do aparelho (inclusive se ele liga sozinho ao anoitecer).")
        }
        SliderRow("Intensidade do vidro", "${s.blurDensity}%", s.blurDensity.toFloat(), 0f..100f) { v ->
            vm.updateSettings { it.copy(blurDensity = v.roundToInt()) }
        }
        if (s.uiStyle == UiStyle.Blur || s.dockStyle == DockStyle.Blur) BackdropStatus()
        SwitchRow("Desfoque do papel de parede", "Android 12+, nos estilos Vidro fosco e Desfoque", s.blur, enabled = s.uiStyle != UiStyle.Liquid) { b ->
            vm.updateSettings { it.copy(blur = b) }
        }
        SliderRow(
            "Desfoque atrás da gaveta",
            if (s.drawerBlur == 0) "Desligado" else "${s.drawerBlur}%",
            s.drawerBlur.toFloat(), 0f..100f,
        ) { v -> vm.updateSettings { it.copy(drawerBlur = v.roundToInt()) } }
        SliderRow(
            "Desfoque ao abrir pasta",
            if (s.folderBlur == 0) "Desligado" else "${s.folderBlur}%",
            s.folderBlur.toFloat(), 0f..100f,
        ) { v -> vm.updateSettings { it.copy(folderBlur = v.roundToInt()) } }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) Hint("O desfoque dos apps precisa de Android 12+. Neste aparelho a tela só escurece.")
        ChoiceRow("Transparência do vidro", "Alta = mais transparente; Baixa = mais leitoso") {
            GlassOpacity.entries.forEach { o -> Chip(s.glassOpacity == o, o.label) { vm.updateSettings { it.copy(glassOpacity = o) } } }
        }
    }
    if (s.uiStyle == UiStyle.Liquid || s.dockStyle == DockStyle.Liquid) {
        custom { LiquidPreview() }
        group("Liquid Glass") {
            BackdropStatus()
            ChoiceRow("Predefinições", null) {
                Chip(false, "Limpo") { vm.updateSettings { it.copy(liquidRefraction = 75, liquidFrost = 0, liquidHighlight = 85, liquidTint = 5, liquidDispersion = 35) } }
                Chip(false, "Equilibrado") { vm.updateSettings { it.copy(liquidRefraction = 60, liquidFrost = 35, liquidHighlight = 70, liquidTint = 15, liquidDispersion = 25) } }
                Chip(false, "Fosco") { vm.updateSettings { it.copy(liquidRefraction = 45, liquidFrost = 90, liquidHighlight = 60, liquidTint = 20, liquidDispersion = 10) } }
            }
            SliderRow("Refração", "${s.liquidRefraction}%", s.liquidRefraction.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidRefraction = v.roundToInt()) } }
            SliderRow("Fosco", if (s.liquidFrost == 0) "Vidro limpo" else "${s.liquidFrost}%", s.liquidFrost.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidFrost = v.roundToInt()) } }
            SliderRow("Brilho da borda", "${s.liquidHighlight}%", s.liquidHighlight.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidHighlight = v.roundToInt()) } }
            SliderRow("Escurecimento", "${s.liquidTint}%", s.liquidTint.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidTint = v.roundToInt()) } }
            SliderRow("Dispersão de cor", "${s.liquidDispersion}%", s.liquidDispersion.toFloat(), 0f..100f) { v -> vm.updateSettings { it.copy(liquidDispersion = v.roundToInt()) } }
            SwitchRow("Reagir ao toque", "O vidro afunda e balança onde você toca", s.liquidTouch) { b -> vm.updateSettings { it.copy(liquidTouch = b) } }
        }
    }
    group("Profundidade do papel de parede") {
        ChoiceRow("Efeito", "Ao inclinar funciona no Liquid Glass (a launcher desenha o fundo)") {
            Parallax.entries.forEach { p -> Chip(s.parallax == p, p.label) { vm.updateSettings { it.copy(parallax = p) } } }
        }
    }
}

private fun SectionScope.icons(state: LauncherState, vm: LauncherViewModel, openPacks: () -> Unit) {
    val s = state.settings
    group("Aparência dos ícones") {
        val context = LocalContext.current
        val packLabel = remember(s.iconPack) {
            if (s.iconPack.isEmpty()) "Ícones do sistema"
            else runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(s.iconPack, 0)).toString() }.getOrDefault(s.iconPack)
        }
        NavRow("Pacote de ícones", packLabel, onClick = openPacks)
        ChoiceRow("Formato", "Aplica aos ícones adaptativos") {
            IconShape.entries.forEach { sh -> Chip(s.iconShape == sh, sh.label) { vm.updateSettings { it.copy(iconShape = sh) } } }
        }
        SwitchRow("Ícones temáticos (Material You)", "Android 13+, nos apps que suportam", s.themedIcons, enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { b ->
            vm.updateSettings { it.copy(themedIcons = b) }
        }
        SliderRow("Tamanho", "${s.iconSizeDp} dp", s.iconSizeDp.toFloat(), 42f..68f) { v -> vm.updateSettings { it.copy(iconSizeDp = v.roundToInt()) } }
        SwitchRow("Mostrar nomes", null, s.showLabels) { b -> vm.updateSettings { it.copy(showLabels = b) } }
        Hint("Para trocar o nome ou o ícone de um app: segure o ícone → Editar ícone.")
    }
    group("Comportamento") {
        ChoiceRow("Animação ao abrir app", null) {
            OpenAnimation.entries.forEach { o -> Chip(s.openAnimation == o, o.label) { vm.updateSettings { it.copy(openAnimation = o) } } }
        }
        ChoiceRow("Contador de notificações", null) {
            BadgeStyle.entries.forEach { b -> Chip(s.badgeStyle == b, b.label) { vm.updateSettings { it.copy(badgeStyle = b) } } }
        }
        SwitchRow("Deslizar para cima no ícone", "Mostra os atalhos do app; numa pasta, abre o 1º app", s.iconSwipeUp) { b ->
            vm.updateSettings { it.copy(iconSwipeUp = b) }
        }
    }
}

private fun SectionScope.home(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Grade") {
        ChoiceRow("Colunas", null) { listOf(4, 5, 6).forEach { n -> Chip(s.homeColumns == n, "$n") { vm.updateSettings { it.copy(homeColumns = n) } } } }
        ChoiceRow("Linhas", null) { listOf(5, 6, 7, 8).forEach { n -> Chip(s.homeRows == n, "$n") { vm.updateSettings { it.copy(homeRows = n) } } } }
        SliderRow("Margem das laterais", "${s.gridMargin} dp", s.gridMargin.toFloat(), 0f..32f) { v ->
            vm.updateSettings { it.copy(gridMargin = v.roundToInt()) }
        }
        SliderRow("Espaço em volta dos widgets", "${s.widgetGap} dp", s.widgetGap.toFloat(), 0f..16f) { v ->
            vm.updateSettings { it.copy(widgetGap = v.roundToInt()) }
        }
        Hint("Segure e arraste ícones e widgets para qualquer lugar. Encoste na borda para mudar de página.")
    }
    group("Páginas") {
        ChoiceRow("Transição", null) {
            PageTransition.entries.forEach { t -> Chip(s.pageTransition == t, t.label) { vm.updateSettings { it.copy(pageTransition = t) } } }
        }
        SwitchRow("Indicador de páginas", null, s.showPageDots) { b -> vm.updateSettings { it.copy(showPageDots = b) } }
        SwitchRow("Tela infinita", "Da última página volta direto para a primeira (e vice-versa)", s.infinitePages) { b ->
            vm.updateSettings { it.copy(infinitePages = b) }
        }
        NavRow("Adicionar página", "Agora: ${state.pageCount}") { vm.addPage() }
    }
    group("À esquerda da primeira página") {
        ChoiceRow("Mostrar", null) {
            LeftPage.entries.forEach { l -> Chip(s.leftPage == l, l.label) { vm.updateSettings { it.copy(leftPage = l) } } }
        }
        when (s.leftPage) {
            LeftPage.Today -> TextRow("Seu nome (para a saudação)", s.userName) { v -> vm.updateSettings { it.copy(userName = v) } }
            LeftPage.Google -> {
                val context = LocalContext.current
                val providers = remember { (context as? Activity)?.let { com.igor.frosthome.system.GoogleFeed(it).providers() } ?: emptyList() }
                val bridge = providers.firstOrNull { it != "com.google.android.googlequicksearchbox" }
                Hint(
                    when {
                        providers.isEmpty() -> "Nenhum provedor do feed encontrado. Instale/atualize o app Google."
                        bridge != null -> "Ponte encontrada ($bridge). Deslize para a direita na 1ª página para abrir o feed."
                        else -> "Só o app Google foi encontrado. O Google costuma liberar o feed apenas para launchers autorizadas; " +
                            "se não abrir, instale um app ponte do feed (bridge), como os usados pela Lawnchair."
                    }
                )
                Hint("Com o feed ativo, a tela infinita fica desligada.")
            }
            LeftPage.None -> Unit
        }
    }
    group("Animações") {
        SwitchRow("Ícones em onda ao trocar de página", "Os ícones acompanham o dedo com um leve atraso", s.pageIconMotion) { b ->
            vm.updateSettings { it.copy(pageIconMotion = b) }
        }
        ChoiceRow("Ao abrir um app", null) {
            OpenAnimation.entries.forEach { o -> Chip(s.openAnimation == o, o.label) { vm.updateSettings { it.copy(openAnimation = o) } } }
        }
        if (s.openAnimation == OpenAnimation.Liquid) {
            ChoiceRow("Cor do desfoque ao abrir", null) {
                OpenTint.entries.forEach { t -> Chip(s.openTint == t, t.label) { vm.updateSettings { it.copy(openTint = t) } } }
            }
            SliderRow("Densidade do desfoque", "${s.openDensity}%", s.openDensity.toFloat(), 0f..100f) { v ->
                vm.updateSettings { it.copy(openDensity = v.roundToInt()) }
            }
        }
        ChoiceRow("Ao voltar para a tela inicial", null) {
            ReturnAnimation.entries.forEach { r -> Chip(s.returnAnimation == r, r.label) { vm.updateSettings { it.copy(returnAnimation = r) } } }
        }
    }
    group("Relógio") {
        SwitchRow("24 horas", null, s.clock24h) { b -> vm.updateSettings { it.copy(clock24h = b) } }
    }
}

private fun SectionScope.drawer(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Layout") {
        ChoiceRow("Colunas", null) { listOf(4, 5, 6).forEach { n -> Chip(s.drawerColumns == n, "$n") { vm.updateSettings { it.copy(drawerColumns = n) } } } }
        SwitchRow("Abas automáticas", "Social, Jogos, Música… pela categoria do app", s.autoTabs) { b -> vm.updateSettings { it.copy(autoTabs = b) } }
        SwitchRow("Sugestões no topo", "Apps que você mais usa e abriu por último", s.showSuggestions) { b -> vm.updateSettings { it.copy(showSuggestions = b) } }
        NavRow("Ordenar de A a Z", "Desfaz a ordem personalizada") { vm.sortDrawerAlphabetically() }
        Hint("Para criar pasta: arraste um app e segure em cima de outro. Para levar à tela inicial: arraste para cima da grade.")
    }
    group("Busca universal") {
        SwitchRow("Buscar nos contatos", null, s.searchContacts) { b -> vm.updateSettings { it.copy(searchContacts = b) } }
        SwitchRow("Buscar na web e Play Store", null, s.searchWeb) { b -> vm.updateSettings { it.copy(searchWeb = b) } }
        Hint("A busca também faz contas (ex.: 25*4+10) e encontra ajustes do sistema (Wi-Fi, bateria…).")
    }
}

private fun SectionScope.dock(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    custom { DockPreview(state) }
    group("Dock") {
        SwitchRow("Mostrar dock", null, s.dockEnabled) { b -> vm.updateSettings { it.copy(dockEnabled = b) } }
        ChoiceRow("Estilo", null) { DockStyle.entries.forEach { d -> Chip(s.dockStyle == d, d.label) { vm.updateSettings { it.copy(dockStyle = d) } } } }
        ChoiceRow("Formato", null) { DockShape.entries.forEach { d -> Chip(s.dockShape == d, d.label) { vm.updateSettings { it.copy(dockShape = d) } } } }
        ChoiceRow("Máximo de apps", null) { (4..7).forEach { n -> Chip(s.dockMaxIcons == n, "$n") { vm.updateSettings { it.copy(dockMaxIcons = n) } } } }
        SliderRow("Altura do dock", "${s.dockPadding} dp", s.dockPadding.toFloat(), 2f..32f) { v -> vm.updateSettings { it.copy(dockPadding = v.roundToInt()) } }
        val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.coerceAtLeast(1)
        SliderRow(
            "Largura do dock",
            "${((screenW - 2 * s.dockMargin) * 100 / screenW)}%",
            (60 - s.dockMargin).toFloat(), 0f..60f,
        ) { v -> vm.updateSettings { it.copy(dockMargin = 60 - v.roundToInt()) } }
        SliderRow("Arredondamento", "${s.dockCorner} dp", s.dockCorner.toFloat(), 0f..44f) { v -> vm.updateSettings { it.copy(dockCorner = v.roundToInt()) } }
        SliderRow("Tamanho dos ícones", "${s.dockIconScale}%", s.dockIconScale.toFloat(), 70f..130f) { v -> vm.updateSettings { it.copy(dockIconScale = v.roundToInt()) } }
        SwitchRow("Nomes dos apps", null, s.dockLabels) { b -> vm.updateSettings { it.copy(dockLabels = b) } }
    }
}

private fun SectionScope.folders(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Ao abrir") {
        ChoiceRow("Abrir como", null) { FolderOpenMode.entries.forEach { m -> Chip(s.folderOpenMode == m, m.label) { vm.updateSettings { it.copy(folderOpenMode = m) } } } }
        ChoiceRow("Colunas", null) { listOf(3, 4, 5).forEach { n -> Chip(s.folderColumns == n, "$n") { vm.updateSettings { it.copy(folderColumns = n) } } } }
        SliderRow("Largura", "${s.folderWidthPct}%", s.folderWidthPct.toFloat(), 60f..100f) { v -> vm.updateSettings { it.copy(folderWidthPct = v.roundToInt()) } }
        SliderRow("Altura máxima", "${s.folderHeightPct}% da tela", s.folderHeightPct.toFloat(), 30f..85f) { v -> vm.updateSettings { it.copy(folderHeightPct = v.roundToInt()) } }
    }
    group("Novas pastas") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Formato", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            val sample = remember(state.apps) { Folder("s", "", s.defaultFolderShape, s.defaultFolderStyle, state.apps.keys.take(9)) }
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF2A3245)).padding(8.dp)) {
                ShapePicker(s.defaultFolderShape, sample.copy(style = s.defaultFolderStyle), state.apps) { sh -> vm.updateSettings { it.copy(defaultFolderShape = sh) } }
            }
        }
        ChoiceRow("Ícones dentro da pasta", null) { FolderStyle.entries.forEach { st -> Chip(s.defaultFolderStyle == st, st.label) { vm.updateSettings { it.copy(defaultFolderStyle = st) } } } }
    }
}

private fun SectionScope.gestures(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Na tela inicial") {
        var editing by remember { mutableStateOf<Gesture?>(null) }
        Gesture.entries.forEach { g ->
            NavRow(g.label, Actions.label(s.gesture(g), state.apps)) { editing = g }
        }
        editing?.let { g ->
            GestureDialog(g, s, state.apps, onDismiss = { editing = null }) { code ->
                vm.updateSettings { it.copy(gestures = it.gestures + (g.name to code)) }
                editing = null
            }
        }
    }
    group("Permissão") {
        val context = LocalContext.current
        NavRow("Permissão de gestos (Acessibilidade)", "Necessária para bloquear, recentes e captura de tela") { SystemActions.openAccessibilitySettings(context) }
    }
}

private fun SectionScope.privacy(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Apps ocultos") {
        var picking by remember { mutableStateOf(false) }
        SwitchRow("Pedir digital para ver", "Usa a digital, o rosto ou a senha do aparelho", s.protectHidden) { b -> vm.updateSettings { it.copy(protectHidden = b) } }
        NavRow("Escolher apps ocultos", "${state.hidden.size} ocultos") { picking = true }
        if (picking) {
            AppPickerDialog("Apps ocultos", state.apps.values.toList(), state.hidden, onDismiss = { picking = false }) { set ->
                vm.unhideApps(state.hidden - set)
                vm.hideApps(set - state.hidden)
                picking = false
            }
        }
    }
    group("Apps protegidos") {
        val context = LocalContext.current
        var picking by remember { mutableStateOf(false) }
        NavRow("Pedir digital para abrir", "${s.privateApps.size} apps protegidos") {
            val act = context as? Activity
            // Mexer na lista também pede a digital (senão qualquer um tira a proteção)
            if (s.privateApps.isNotEmpty() && act != null) SystemActions.authenticate(act, "Apps protegidos") { picking = true }
            else picking = true
        }
        Hint("Pastas também podem ser trancadas: segure a pasta → Trancar com digital. Pasta trancada não mostra os apps no ícone.")
        if (picking) {
            AppPickerDialog("Apps protegidos", state.apps.values.toList(), s.privateApps, onDismiss = { picking = false }) { set ->
                vm.updateSettings { it.copy(privateApps = set) }
                picking = false
            }
        }
    }
    group("Modo foco") {
        val context = LocalContext.current
        var picking by remember { mutableStateOf(false) }
        SwitchRow("Ligado agora", "Apps que distraem ficam apagados e pedem confirmação", s.focusManual) { b -> vm.updateSettings { it.copy(focusManual = b) } }
        NavRow("Apps que distraem", "${s.focusApps.size} escolhidos") { picking = true }
        SwitchRow("Ligar automaticamente", "Num horário fixo", s.focusSchedule) { b -> vm.updateSettings { it.copy(focusSchedule = b) } }
        if (s.focusSchedule) {
            NavRow("Começa", hhmm(s.focusStart)) {
                TimePickerDialog(context, { _, h, m -> vm.updateSettings { it.copy(focusStart = h * 60 + m) } }, s.focusStart / 60, s.focusStart % 60, true).show()
            }
            NavRow("Termina", hhmm(s.focusEnd)) {
                TimePickerDialog(context, { _, h, m -> vm.updateSettings { it.copy(focusEnd = h * 60 + m) } }, s.focusEnd / 60, s.focusEnd % 60, true).show()
            }
            ChoiceRow("Dias", null) {
                listOf("D", "S", "T", "Q", "Q", "S", "S").forEachIndexed { i, d ->
                    val on = s.focusDays and (1 shl i) != 0
                    Chip(on, d) { vm.updateSettings { it.copy(focusDays = it.focusDays xor (1 shl i)) } }
                }
            }
        }
        if (picking) {
            AppPickerDialog("Apps que distraem", state.apps.values.toList(), s.focusApps, onDismiss = { picking = false }) { set ->
                vm.updateSettings { it.copy(focusApps = set) }
                picking = false
            }
        }
    }
}

private fun hhmm(min: Int) = "%02d:%02d".format(min / 60, min % 60)

private fun SectionScope.backup(state: LauncherState, vm: LauncherViewModel) {
    val s = state.settings
    group("Backup automático") {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
                vm.updateSettings { it.copy(backupUri = uri.toString(), autoBackup = true) }
                scope.launch {
                    val ok = vm.backupNow()
                    Toast.makeText(context, if (ok) "Backup automático ligado" else "Não foi possível gravar nessa pasta", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val folderName = remember(s.backupUri) { if (s.backupUri.isEmpty()) null else com.igor.frosthome.data.AutoBackup.folderName(context, s.backupUri) }
        var last by remember { mutableStateOf(com.igor.frosthome.data.AutoBackup.lastTime(context)) }
        SwitchRow("Backup automático", "Salva o layout sozinho a cada mudança e uma cópia por dia (guarda 7 dias)", s.autoBackup) { b ->
            if (b && s.backupUri.isEmpty()) pickFolder.launch(null)
            else vm.updateSettings { it.copy(autoBackup = b) }
        }
        NavRow("Pasta do backup", folderName ?: "Escolher pasta (ex.: Documentos ou uma pasta sincronizada com o Drive)") { pickFolder.launch(null) }
        if (s.backupUri.isNotEmpty()) {
            NavRow(
                "Fazer backup agora",
                if (last > 0) "Último: " + SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR")).format(Date(last)) else "Ainda não foi feito",
            ) {
                scope.launch {
                    val ok = vm.backupNow()
                    last = com.igor.frosthome.data.AutoBackup.lastTime(context)
                    Toast.makeText(context, if (ok) "Backup salvo" else "Não foi possível salvar — escolha a pasta de novo", Toast.LENGTH_SHORT).show()
                }
            }
            NavRow("Restaurar o último backup automático", "Volta páginas, pastas, abas, dock e visual") {
                scope.launch {
                    val ok = vm.restoreAutoBackup()
                    Toast.makeText(context, if (ok) "Backup restaurado!" else "Nenhum backup encontrado na pasta", Toast.LENGTH_SHORT).show()
                }
            }
        }
        Hint("Os widgets não entram no backup (são ligados a este aparelho). Num celular novo, escolha a mesma pasta e toque em Restaurar.")
    }
    group("Exportar") {
        val context = LocalContext.current
        var pending by remember { mutableStateOf("") }
        val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                val ok = runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(pending.toByteArray()) } }.isSuccess
                Toast.makeText(context, if (ok) "Arquivo salvo" else "Não foi possível salvar", Toast.LENGTH_SHORT).show()
            }
        }
        val stamp = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        NavRow("Exportar tema", "Só o visual: estilo, cores, dock, ícones, pastas…") {
            pending = vm.export(full = false); create.launch("frosthome-tema-$stamp.json")
        }
        NavRow("Fazer backup completo", "Visual + páginas, pastas, abas, dock (widgets não entram)") {
            pending = vm.export(full = true); create.launch("frosthome-backup-$stamp.json")
        }
    }
    group("Importar") {
        val context = LocalContext.current
        val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                val ok = text != null && vm.import(text)
                Toast.makeText(context, if (ok) "Importado!" else "Arquivo inválido", Toast.LENGTH_SHORT).show()
            }
        }
        NavRow("Importar tema ou backup", "Arquivo .json da FrostHome") { open.launch(arrayOf("application/json", "text/plain", "*/*")) }
        Hint("Dica: mande o arquivo de tema para um amigo — ele importa e fica com a mesma cara.")
    }
}

private fun SectionScope.system() {
    group("Relatório de erros") {
        val context = LocalContext.current
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        var report by remember { mutableStateOf(com.igor.frosthome.CrashLog.read(context)) }
        var showing by remember { mutableStateOf(false) }
        val r = report
        if (r == null) {
            Hint("Nenhum erro registrado. Se a launcher travar, o erro aparece aqui para você copiar e mandar.")
        } else {
            NavRow("Último erro", r.lineSequence().drop(1).firstOrNull() ?: "") { showing = true }
            Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(r))
                    Toast.makeText(context, "Erro copiado", Toast.LENGTH_SHORT).show()
                }) { Text("Copiar") }
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, r),
                                "Enviar erro",
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }) { Text("Compartilhar") }
                TextButton(onClick = { com.igor.frosthome.CrashLog.clear(context); report = null }) { Text("Apagar") }
            }
            if (showing) {
                AlertDialog(
                    onDismissRequest = { showing = false },
                    title = { Text("Último erro") },
                    text = {
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(
                                r, fontSize = 11.sp,
                                modifier = Modifier.heightIn(max = 420.dp).verticalScrollCompat(),
                            )
                        }
                    },
                    confirmButton = { TextButton(onClick = { showing = false }) { Text("Fechar") } },
                )
            }
        }
    }
    group("Launcher") {
        val context = LocalContext.current
        NavRow("Definir como launcher padrão", "Também libera os atalhos dos apps") { SystemActions.openHomeSettings(context) }
        NavRow("Papel de parede", null) { SystemActions.pickWallpaper(context) }
    }
    group("Permissões") {
        val context = LocalContext.current
        var tick by remember { mutableIntStateOf(0) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
        key(tick) {
            PermRow("Atalhos dos apps", "Precisa ser a launcher padrão", Shortcuts.available(context)) { SystemActions.openHomeSettings(context) }
            PermRow("Acesso a notificações", "Contadores e prévias", NotificationHub.hasAccess(context)) { NotificationHub.openAccessSettings(context) }
            PermRow("Acesso ao uso", "Tempo de tela por app", ScreenTime.hasAccess(context)) { ScreenTime.openSettings(context) }
            PermRow("Acessibilidade (gestos)", "Bloquear, recentes, captura", com.igor.frosthome.system.GestureService.instance != null) { SystemActions.openAccessibilitySettings(context) }
            PermRow("Localização aproximada", "Clima na página Hoje", context.granted(Manifest.permission.ACCESS_COARSE_LOCATION)) { ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            PermRow("Calendário", "Agenda na página Hoje", context.granted(Manifest.permission.READ_CALENDAR)) { ask.launch(Manifest.permission.READ_CALENDAR) }
            PermRow("Contatos", "Busca universal", context.granted(Manifest.permission.READ_CONTACTS)) { ask.launch(Manifest.permission.READ_CONTACTS) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                PermRow("Ler papel de parede", "Liquid Glass refratar o fundo atual", Environment.isExternalStorageManager()) {
                    runCatching {
                        context.startActivity(
                            Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun key(k: Any, content: @Composable () -> Unit) = androidx.compose.runtime.key(k) { content() }

// ===================== páginas especiais =====================

@Composable
private fun IconPackPage(state: LauncherState, vm: LauncherViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val packs by produceState<List<IconPackInfo>?>(null) { value = withContext(Dispatchers.IO) { IconPacks.installed(context) } }
    val current = state.settings.iconPack
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { TopBar("Pacote de ícones", onBack) }
        item {
            Group(null) {
                PackRow(null, "Ícones do sistema", "Os ícones originais de cada app", current.isEmpty()) { vm.updateSettings { it.copy(iconPack = "") } }
                val list = packs
                if (list == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp))
                else list.forEach { p ->
                    PackRow(p, p.label, p.packageName, current == p.packageName) { vm.updateSettings { it.copy(iconPack = p.packageName) } }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 28.dp, vertical = 12.dp)) {
                Text(
                    "Apps que o pacote não cobre recebem o fundo/máscara do próprio pacote, quando ele tiver.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=icon pack&c=apps")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }) { Text("Procurar pacotes na Play Store") }
            }
        }
    }
}

@Composable
private fun PackRow(info: IconPackInfo?, title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        val icon = info?.icon
        if (icon != null) Image(icon, null, Modifier.size(42.dp))
        else Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer))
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
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val stats = remember(version, resetTick) { statsStore.all() }
    val usage by produceState<Map<String, Long>>(emptyMap(), tick) { value = withContext(Dispatchers.IO) { ScreenTime.today(context) } }
    val byPackage = remember(state.apps) { state.apps.values.associateBy { it.packageName } }
    var showUsage by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { TopBar("Notificações e uso", onBack) }
        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showUsage, onClick = { showUsage = false }, label = { Text("Notificações") })
                FilterChip(selected = showUsage, onClick = { showUsage = true }, label = { Text("Tempo de uso") })
            }
        }
        if (!showUsage) {
            if (!NotificationHub.hasAccess(context)) {
                item { PermissionCard("Permita o acesso às notificações", "Para contar as notificações e mostrar os contadores.") { NotificationHub.openAccessSettings(context) } }
            }
            val max = (stats.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
            item {
                Group("${stats.sumOf { it.today }} hoje · ${stats.sumOf { it.total }} no total") {
                    if (stats.isEmpty()) Hint("Nenhuma notificação registrada ainda.")
                    stats.take(60).forEach { st ->
                        val app = byPackage[st.packageName]
                        UsageRow(app, st.packageName, st.total.toFloat() / max, "Hoje: ${st.today} · Total: ${st.total}", active[st.packageName]?.let { "$it agora" })
                    }
                    if (stats.isNotEmpty()) {
                        TextButton(onClick = { statsStore.reset(); resetTick++ }, modifier = Modifier.padding(start = 8.dp)) { Text("Zerar estatísticas") }
                    }
                }
            }
        } else {
            if (!ScreenTime.hasAccess(context)) {
                item { PermissionCard("Permita o acesso ao uso", "Para mostrar quanto tempo você passou em cada app hoje.") { ScreenTime.openSettings(context) } }
            }
            val max = (usage.values.maxOrNull() ?: 1L).coerceAtLeast(1L)
            item {
                Group("Hoje: ${ScreenTime.format(usage.values.sum())}") {
                    if (usage.isEmpty()) Hint("Sem dados ainda.")
                    usage.entries.sortedByDescending { it.value }.take(40).forEach { (pkg, ms) ->
                        UsageRow(byPackage[pkg], pkg, ms.toFloat() / max, ScreenTime.format(ms), null)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageRow(app: AppInfo?, pkg: String, fraction: Float, detail: String, badge: String?) {
    val context = LocalContext.current
    val label = app?.label ?: remember(pkg) {
        runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        if (app != null) Image(app.icon, null, Modifier.size(38.dp))
        else Box(Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (badge != null) {
                    Text(
                        badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun PermissionCard(title: String, text: String, onClick: () -> Unit) {
    Column(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(16.dp)
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(text, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onClick) { Text("Permitir") }
    }
}

// ===================== diálogos =====================

@Composable
private fun GestureDialog(g: Gesture, s: Settings, apps: Map<String, AppInfo>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var choosingApp by remember { mutableStateOf(false) }
    val current = s.gesture(g)
    if (choosingApp) {
        AppPickerDialog("Abrir qual app?", apps.values.toList(), emptySet(), single = true, onDismiss = { choosingApp = false }) { set ->
            set.firstOrNull()?.let { onPick("app:$it") }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(g.label) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(Actions.all) { (code, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(code) }.padding(vertical = 2.dp),
                    ) {
                        RadioButton(selected = current == code, onClick = { onPick(code) })
                        Text(label)
                    }
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { choosingApp = true }.padding(vertical = 2.dp),
                    ) {
                        RadioButton(selected = current.startsWith("app:"), onClick = { choosingApp = true })
                        Text(if (current.startsWith("app:")) Actions.label(current, apps) else "Abrir um app…")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

@Composable
private fun AppPickerDialog(
    title: String,
    apps: List<AppInfo>,
    initial: Set<String>,
    single: Boolean = false,
    onDismiss: () -> Unit,
    onDone: (Set<String>) -> Unit,
) {
    var selected by remember { mutableStateOf(initial) }
    var q by remember { mutableStateOf("") }
    val shown = remember(apps, q) { apps.filter { q.isBlank() || it.label.contains(q, true) }.sortedBy { it.label.lowercase() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(value = q, onValueChange = { q = it }, singleLine = true, label = { Text("Buscar") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(shown, key = { it.key }) { app ->
                        val on = app.key in selected
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (single) onDone(setOf(app.key))
                                    else selected = if (on) selected - app.key else selected + app.key
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Image(app.icon, null, Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (!single) Checkbox(checked = on, onCheckedChange = { selected = if (on) selected - app.key else selected + app.key })
                        }
                    }
                }
            }
        },
        confirmButton = { if (!single) TextButton(onClick = { onDone(selected) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ===================== componentes =====================

@Composable
private fun Chip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun Hint(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun NavRow(title: String, subtitle: String?, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) trailing() else Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PermRow(title: String, subtitle: String, granted: Boolean, onClick: () -> Unit) {
    NavRow(title, subtitle, trailing = {
        if (granted) Icon(Icons.Filled.Check, "Permitido", tint = MaterialTheme.colorScheme.primary)
        else Text("Permitir", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    }, onClick = onClick)
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onChange(!value) }
            .padding(horizontal = 16.dp, vertical = 11.dp),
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
private fun TextRow(title: String, value: String, onChange: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; onChange(it) },
        label = { Text(title) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun ChoiceRow(title: String, subtitle: String?, chips: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp))
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        ) { chips() }
    }
}

@Composable
private fun SliderRow(title: String, value: String, current: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = current, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ColorSwatch(c: ThemeColors, selected: Boolean, onClick: () -> Unit) {
    val color = if (c == ThemeColors.MaterialYou) frostColorScheme(ThemeColors.MaterialYou, isSystemInDarkTheme()).primary else Color(c.argb)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(4.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color)
                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
        ) { if (selected) Icon(Icons.Filled.Check, null, tint = Color.Black) }
        Text(c.label, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun PreviewBackground(modifier: Modifier = Modifier, horizontalPadding: Int = 16, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .padding(horizontal = horizontalPadding.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .then(
                if (Backdrop.available) Modifier.backdropWindow()
                else Modifier.background(Brush.linearGradient(listOf(Color(0xFF3A6FF7), Color(0xFFB84FE0), Color(0xFFF7B733))))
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
            ) { Text("Toque aqui", color = Color.White, fontWeight = FontWeight.SemiBold) }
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
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        val msg = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> "O Liquid Glass precisa de Android 13+. Aqui ele usa o vidro fosco."
            Backdrop.available -> "Papel de parede detectado: os painéis já estão usando o fundo (refração/desfoque)."
            else -> "Para refratar, escolha o papel de parede por aqui (ele também vira o do sistema) ou permita a leitura do atual."
        }
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Escolher papel de parede") }
                if (!Backdrop.available) {
                    OutlinedButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
        DockStyle.Blur -> SurfaceKind.Blur
        DockStyle.Transparent -> SurfaceKind.None
    }
    val corner = (s.dockCorner * 0.75f).dp
    val shape = when (s.dockShape) {
        DockShape.Floating -> RoundedCornerShape(corner)
        DockShape.Pill -> RoundedCornerShape(50)
        DockShape.Bar -> RoundedCornerShape(topStart = corner, topEnd = corner)
    }
    val icons = (state.dock.mapNotNull { id -> state.apps[id.removePrefix("a:")] } + state.apps.values.take(7)).distinct().take(s.dockMaxIcons)
    val iconSize = (40f * s.dockIconScale / 100f).dp
    PreviewBackground(Modifier.height(130.dp)) {
        if (s.dockEnabled) {
            val mod = when (s.dockShape) {
                DockShape.Bar -> Modifier.fillMaxWidth()
                DockShape.Pill -> Modifier.padding(bottom = 12.dp)
                DockShape.Floating -> Modifier.padding(horizontal = (s.dockMargin * 0.8f).dp, vertical = 12.dp).fillMaxWidth()
            }
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.BottomCenter).then(mod).surface(kind, shape).padding(horizontal = 12.dp, vertical = (s.dockPadding * 0.8f).dp),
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

@Suppress("unused")
private val keepFace = Icons.Filled.Face
@Suppress("unused")
private val keepInfo = Icons.Filled.Info

@Composable
private fun Modifier.verticalScrollCompat(): Modifier = this.then(Modifier.verticalScroll(rememberScrollState()))
