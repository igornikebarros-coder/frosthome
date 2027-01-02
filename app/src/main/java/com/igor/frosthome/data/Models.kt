package com.igor.frosthome.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/** Um app instalado. [key] = "pacote/atividade". */
@Immutable
data class AppInfo(
    val key: String,
    val label: String,
    val packageName: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
    val color: Int,      // cor média do ícone (animação de abrir)
    val category: Int,   // ApplicationInfo.category (abas automáticas)
)

enum class FolderShape(val label: String) {
    Circle("Círculo"), Squircle("Squircle"), Square("Quadrado"), Teardrop("Gota"), Hexagon("Hexágono"), Flower("Flor"),
}

enum class FolderStyle(val label: String) {
    Grid2("Grade 2×2"), Grid3("Grade 3×3"), Stack("Leque"), Row("Linha"), Featured("Destaque"), Single("Só o 1º app"),
    Ring("Roda"), Bubbles("Bolhas"), Mosaic("Mosaico"),
}
/** Nome embaixo das pastas. */
enum class FolderNames(val label: String) { Follow("Igual aos apps"), Always("Sempre"), Never("Nunca") }
/** Fundo do ícone da pasta. */
enum class FolderBg(val label: String) { Glass("Vidro"), Tinted("Cor do 1º app"), None("Sem fundo") }

enum class FolderOpenMode(val label: String) {
    FromIcon("Expandir do ícone"), Popup("Janela central"), Sheet("Painel inferior"), FullScreen("Tela cheia"),
    Zoom("Zoom suave"), Flip("Girar na tela"), Drop("Cair de cima"),
}

enum class ThemeColors(val label: String, val argb: Long) {
    MaterialYou("Material You", 0xFF7FB2FF),
    Blue("Azul", 0xFF7FB2FF),
    Purple("Roxo", 0xFFC3A6FF),
    Green("Verde", 0xFF8EDB9E),
    Pink("Rosa", 0xFFFFA6C9),
    Orange("Laranja", 0xFFFFB77A),
}

/** Seções próprias da página Hoje (ficam na mesma lista dos widgets, na ordem que o usuário quiser). */
val TodaySections = linkedMapOf(
    "t:summary" to "Seu dia",
    "t:weather" to "Clima",
    "t:agenda" to "Agenda",
    "t:reminders" to "Lembretes",
    "t:notifications" to "Notificações",
    "t:usage" to "Tempo de tela",
    "t:focus" to "Modo foco",
    "t:gmail" to "Gmail",
    "t:news" to "Notícias",
)
val TodayDefaults = TodaySections.keys.toList()

/** Modo claro/escuro dos Ajustes, menus e janelas da launcher. */
enum class AppTheme(val label: String) { System("Igual ao sistema"), Light("Claro"), Dark("Escuro"), Amoled("Escuro AMOLED") }
enum class UiStyle(val label: String) { Glass("Vidro fosco"), Liquid("Liquid Glass"), Blur("Desfoque"), Soft("Vidro suave") }
enum class DockStyle(val label: String) { Glass("Vidro"), Liquid("Liquid Glass"), Blur("Desfoque"), Soft("Vidro suave"), Transparent("Transparente") }
enum class DockShape(val label: String) { Floating("Flutuante"), Pill("Pílula"), Bar("Barra inteira") }
enum class BadgeStyle(val label: String) { Number("Número"), Dot("Ponto"), Line("Traço"), Glow("Anel"), Off("Desligado") }
enum class BadgeColor(val label: String, val argb: Long) {
    Theme("Cor do tema", 0), Red("Vermelho", 0xFFFF453A), Orange("Laranja", 0xFFFF9F0A),
    Green("Verde", 0xFF30D158), Blue("Azul", 0xFF0A84FF), Glass("Vidro", 0x44FFFFFF),
}
enum class IconShape(val label: String) {
    System("Padrão do app"), Circle("Círculo"), Squircle("Squircle"), RoundedSquare("Quadrado arredondado"), Teardrop("Gota"),
}
/** Ícones de vidro estilo iOS 26: o desenho do app vira um "glifo" sobre um quadrado de vidro. */
enum class GlassIcons(val label: String) {
    Off("Desligado"),
    /** Cores do próprio app, com fundo de vidro, brilho e profundidade (como o iOS 26). */
    Glass("Vidro com as cores do app"),
    Clear("Vidro transparente"),
    Tinted("Vidro de uma cor"),
}
enum class IconTone(val label: String) { Auto("Seguir o sistema"), Light("Claro"), Dark("Escuro") }

/** Estilo visual da folha Personalizar (estilo iOS: ícones e widgets). */
enum class AppearanceStyle(val label: String) {
    Original("Original"),
    Dark("Escuro"),
    Light("Claro"),
    Tinted("Colorido"),
}

/** Modo de seleção de cor quando o estilo Colorido está ativo. */
enum class TintColorMode(val label: String) {
    MaterialYou("Material You"),
    Manual("Manual"),
    Eyedropper("Conta-gotas"),
}

/** Acabamento de material dos ícones e widgets. */
enum class MaterialFinish(val label: String) {
    Glass("Vidro"),
    System("Sistema"),
}

enum class PageTransition(val label: String) {
    Default("Padrão"), Cube("Cubo"), Carousel("Carrossel"), Depth("Profundidade"), Zoom("Zoom"), Flip("Virar"),
    Stack("Pilha"), Rotate("Rotação"), Accordion("Sanfona"), Tablet("Tablet"), Cards("Cartas"), Book("Folha de livro"),
}
enum class ScreenRotation(val label: String) { Auto("Automática"), Portrait("Sempre em pé"), Landscape("Sempre deitado") }
enum class Parallax(val label: String) { Off("Desligado"), Pages("Ao trocar de página"), Tilt("Ao inclinar"), Both("Os dois") }
enum class OpenAnimation(val label: String) {
    System("Padrão do sistema"), Scale("Crescer do ícone"), Reveal("Revelar do ícone"), Liquid("Desfoque líquido"),
    Window("Ícone vira janela"),
    Fade("Surgir suave"), Pop("Pulo do ícone"), Slide("Subir da base"),
}
/** Velocidade das animações de abrir e fechar (k > 1 é mais rápido). */
enum class AnimSpeed(val label: String, val k: Float) { Quick("Rápida", 1.6f), Normal("Normal", 1f), Relaxed("Suave", 0.7f) }
/** Cor do véu de desfoque ao abrir app. */
enum class OpenTint(val label: String) { Light("Claro"), Dark("Escuro")}
/** Como a tela inicial aparece ao voltar de um app. */
enum class ReturnAnimation(val label: String) {
    ToIcon("Voltar ao ícone"), Settle("Assentar"), Zoom("Aproximar"), Rise("Subir"), None("Nenhuma"),
    Fade("Surgir suave"), Drop("Cair do alto"), Blur("Entrar desfocado"),
}
/** O que fica à esquerda da primeira página. */
enum class LeftPage(val label: String) { Today("Página Hoje"), Google("Feed do Google"), None("Nada") }
/** Troca automática do tom do vidro (claro de dia, escuro à noite). */
enum class TintSchedule(val label: String) { Manual("Manual"), Time("Pelo horário"), System("Igual ao sistema") }
/** Transparência dos painéis de vidro. */
enum class GlassOpacity(val label: String, val factor: Float) { Low("Baixa", 1.7f), Medium("Média", 1f), High("Alta", 0.55f) }

/** Gestos configuráveis e a ação padrão de cada um. */
enum class Gesture(val label: String, val default: String) {
    SwipeDown("Deslizar para baixo", "spotlight"),
    DoubleTap("Toque duplo", "lock"),
    TwoUp("Dois dedos para cima", "drawer"),
    TwoDown("Dois dedos para baixo", "quick_settings"),
    PinchIn("Pinça (fechar os dedos)", "settings"),
    PinchOut("Pinça (abrir os dedos)", "none"),
    DockUp("Deslizar para cima no dock", "drawer"),
    DockLeft("Deslizar para a esquerda no dock", "none"),
    DockRight("Deslizar para a direita no dock", "none"),
    TwoLeft("Dois dedos para a esquerda", "none"),
    TwoRight("Dois dedos para a direita", "none"),
}

/** Ações que um gesto pode fazer. "app:<chave>" abre um app. */
object Actions {
    val all = listOf(
        "none" to "Nada",
        "drawer" to "Abrir gaveta",
        "search" to "Abrir busca",
        "spotlight" to "Spotlight (busca rápida)",
        "one_hand" to "Modo uma mão",
        "notifications" to "Notificações",
        "quick_settings" to "Configurações rápidas",
        "lock" to "Bloquear tela",
        "recents" to "Apps recentes",
        "screenshot" to "Captura de tela",
        "today" to "Página Hoje",
        "settings" to "Ajustes da launcher",
        "focus" to "Ligar/desligar modo foco",
        "flashlight" to "Lanterna",
        "camera" to "Abrir câmera",
        "assistant" to "Assistente",
        "wallpaper_next" to "Próximo papel de parede",
    )

    fun label(code: String, apps: Map<String, AppInfo>): String =
        if (code.startsWith("app:")) "Abrir ${apps[code.removePrefix("app:")]?.label ?: "app"}"
        else all.firstOrNull { it.first == code }?.second ?: "Nada"
}

/**
 * Rotina: num horário e dias da semana, a launcher muda sozinha.
 * [days] usa Calendar.DAY_OF_WEEK (1 = domingo … 7 = sábado). [page] = -1 não muda de página.
 */
@Immutable
data class Routine(
    val id: String,
    val name: String,
    val start: Int = 9 * 60,
    val end: Int = 18 * 60,
    val days: Set<Int> = setOf(2, 3, 4, 5, 6),
    val page: Int = -1,
    val dock: List<String> = emptyList(),
    val focus: Boolean = false,
    val enabled: Boolean = true,
) {
    fun activeAt(dayOfWeek: Int, minute: Int): Boolean {
        if (!enabled) return false
        return if (start <= end) dayOfWeek in days && minute in start until end
        else (dayOfWeek in days && minute >= start) || (((dayOfWeek + 5) % 7 + 1) in days && minute < end)
    }
}

/** Item na tela inicial, com posição livre na grade. */
@Immutable
data class HomeItem(val id: String, val page: Int, val x: Int, val y: Int, val w: Int = 1, val h: Int = 1)

@Immutable
data class Folder(
    val id: String,
    val name: String,
    val shape: FolderShape,
    val style: FolderStyle,
    val apps: List<String>,
    /** Pede digital para abrir. */
    val locked: Boolean = false,
    /** Apps em ordem alfabética (em vez da ordem que você arrumou). */
    val alpha: Boolean = false,
)

/** Aba personalizada na gaveta. */
@Immutable
data class DrawerTab(val id: String, val name: String, val apps: List<String>)

/** Nome/ícone personalizado de um app. */
@Immutable
data class IconOverride(
    val label: String? = null,
    val packName: String? = null,
    val drawable: String? = null,
    val image: String? = null,
) {
    val hasIcon get() = image != null || (packName != null && drawable != null)
    val isEmpty get() = label == null && !hasIcon
}

@Immutable
data class Settings(
    val uiStyle: UiStyle = UiStyle.Glass,
    val themeColors: ThemeColors = ThemeColors.MaterialYou,
    val blur: Boolean = true,
    val glassOpacity: GlassOpacity = GlassOpacity.Medium,
    val blurTint: OpenTint = OpenTint.Dark, // estilo Desfoque: véu claro ou escuro
    val blurDensity: Int = 55,              // estilo Desfoque: 0..100
    val tintSchedule: TintSchedule = TintSchedule.Manual,
    val dayStart: Int = 7 * 60,
    val nightStart: Int = 19 * 60,
    val drawerBlur: Int = 60, // 0..100: desfoque da tela inicial atrás da gaveta
    val folderBlur: Int = 70, // 0..100: desfoque de tudo atrás de uma pasta aberta
    // Grade
    val drawerColumns: Int = 4,
    val homeColumns: Int = 4,
    val homeRows: Int = 6,
    /** Margem da grade nas laterais da tela (dp). */
    val gridMargin: Int = 14,
    /** Espaço em volta de cada widget (dp). */
    val widgetGap: Int = 6,
    val iconSizeDp: Int = 54,
    val showLabels: Boolean = true,
    // Páginas
    val pageTransition: PageTransition = PageTransition.Default,
    val showPageDots: Boolean = true,
    val infinitePages: Boolean = false,
    val todayPage: Boolean = true,
    val leftPage: LeftPage = LeftPage.Today,
    val pageIconMotion: Boolean = true,
    val returnAnimation: ReturnAnimation = ReturnAnimation.Settle,
    val openTint: OpenTint = OpenTint.Dark,
    val openDensity: Int = 55, // 0..100: quão denso fica o desfoque ao abrir app
    val userName: String = "",
    val parallax: Parallax = Parallax.Pages,
    // Ícones
    val iconPack: String = "",
    /** Usa o ícone original de cada app, ignorando temas de ícones do sistema (Theme Park da Samsung etc.). */
    val originalIcons: Boolean = true,
    val iconShape: IconShape = IconShape.System,
    val themedIcons: Boolean = false,
    val glassIcons: GlassIcons = GlassIcons.Off,
    val glassIconTone: IconTone = IconTone.Auto,
    /** Cor do vidro dos ícones (ARGB). 0 = cor do Material You, 1 = cores originais do app. */
    val glassIconColor: Long = 1L,
    /** Quanto o vidro do ícone cobre o fundo (0..100). */
    val glassIconOpacity: Int = 55,
    val appTheme: AppTheme = AppTheme.System,
    val badgeStyle: BadgeStyle = BadgeStyle.Number,
    val badgeColor: BadgeColor = BadgeColor.Theme,
    val badgeScale: Int = 100,        // tamanho do contador (%)
    val badgeLeft: Boolean = false,   // canto esquerdo em vez do direito
    val rotation: ScreenRotation = ScreenRotation.Auto,
    val animSpeed: AnimSpeed = AnimSpeed.Normal,
    val bankShield: Boolean = true,      // desliga a acessibilidade ao abrir apps de banco
    val bankApps: Set<String> = emptySet(), // apps a mais tratados como banco
    val folderStagger: Boolean = true,   // apps da pasta entram em leque
    val dragTilt: Boolean = true,        // ícone arrastado inclina conforme a velocidade
    val notifWiggle: Boolean = true,     // ícone balança quando chega notificação
    val badgePulse: Boolean = false,  // pulsa devagar enquanto houver notificação
    val openAnimation: OpenAnimation = OpenAnimation.Liquid,
    val iconSwipeUp: Boolean = false,
    // Gaveta
    val autoTabs: Boolean = true,
    val showSuggestions: Boolean = true,
    /** Segurar e arrastar um app na gaveta leva para a tela inicial (senão, reorganiza a gaveta). */
    val drawerDragToHome: Boolean = true,
    val searchContacts: Boolean = false,
    val searchWeb: Boolean = true,
    val protectHidden: Boolean = true,
    /** Apps que pedem digital para abrir. */
    val privateApps: Set<String> = emptySet(),
    /** Widgets na página Hoje ("w:<id>" de outros apps ou ids dos widgets do Nimbus), em ordem. */
    val todayWidgets: List<String> = TodayDefaults,
    /** Tamanho de cada item da página Hoje: 1 = meia largura, 2 = largura toda, 3 = alto. */
    val todaySizes: Map<String, Int> = emptyMap(),
    // Backup automático (pasta escolhida pelo usuário, via SAF)
    val autoBackup: Boolean = false,
    val backupUri: String = "",
    // Conta Google
    val googleEmail: String = "",
    val googleName: String = "",
    val googleDrive: Boolean = false,
    val googleGmail: Boolean = false,
    // Papel de parede vivo (paisagem minimalista por horário e clima)
    val liveWallpaper: Boolean = false,
    val liveScene: Scene = Scene.Mountains,
    val liveSeed: Int = 7,
    val liveWeather: Boolean = true,
    val liveLock: Boolean = true,
    /** Modo uma mão: puxar para baixo perto do dock desce a tela. */
    val oneHandSwipe: Boolean = true,
    /** Widgets de outros apps mantêm a proporção (não esticam na vertical). */
    val widgetKeepRatio: Boolean = true,
    /** Arredondamento do fundo dos widgets (dp); o formato acompanha o tamanho do widget. */
    val widgetCorner: Int = 26,
    /** Fundo de vidro atrás dos widgets de outros apps (bom para KWGT e widgets transparentes). */
    val widgetBackdrop: Boolean = false,
    /** Reflexo de luz no Liquid Glass que anda conforme o celular inclina (estilo HyperOS 4). */
    val glassLight: Boolean = true,
    /** Já passou pela primeira abertura (apresentação). */
    val onboarded: Boolean = false,
    /** Sites de notícias da página Hoje (endereços de feed RSS). */
    val newsSources: List<String> = emptyList(),
    val showNews: Boolean = true,
    /** Papel de parede que troca sozinho: intervalo em horas (0 = desligado). */
    val wallRotateHours: Int = 0,
    /** Modo foco deixa a launcher em preto e branco. */
    val focusGray: Boolean = true,
    /** Cópia de segurança semanal (pasta e/ou Google Drive). */
    val weeklyBackup: Boolean = true,
    /** Spotlight guarda as últimas buscas. */
    val searchHistory: Boolean = true,
    /** Nomes embaixo dos apps na gaveta. */
    val drawerLabels: Boolean = true,
    /** Nome embaixo das pastas (tela inicial, gaveta e dock). */
    val folderNames: FolderNames = FolderNames.Follow,
    /** Tamanho do ícone da pasta em relação aos apps (%). */
    val folderIconScale: Int = 100,
    val folderBg: FolderBg = FolderBg.Glass,
    /** Animações com rebote (ícones, pastas, volta para a tela inicial). */
    val bouncy: Boolean = true,
    // Dock inteligente: sugere apps conforme a hora e o costume
    val smartDock: Boolean = false,
    val smartDockCount: Int = 1,
    /** Rotinas: perfis por horário (página, dock, modo foco). */
    val routines: List<Routine> = emptyList(),
    // Animações
    val cascadeIcons: Boolean = true,
    val unlockAnim: String = "fall",
    val unlockMs: Int = 760,
    val drawerWave: Boolean = true,
    val widget3d: Boolean = true,
    val touchGlow: Boolean = true,
    /** Economia de bateria do Nimbus. */
    val ecoMode: EcoMode = EcoMode.Auto,
    /** Todas as pastas em ordem alfabética. */
    val folderAlphaAll: Boolean = false,
    /** Gesto de deslizar para cima em cada app: chave do app → ação ("app:x", "sc:pacote|id" ou ação). */
    val iconGestures: Map<String, String> = emptyMap(),
    // Relógio
    val clock24h: Boolean = true,
    // Pastas
    val defaultFolderShape: FolderShape = FolderShape.Squircle,
    val defaultFolderStyle: FolderStyle = FolderStyle.Grid2,
    val folderOpenMode: FolderOpenMode = FolderOpenMode.FromIcon,
    val folderColumns: Int = 4,
    /** Tamanho do cartão ao abrir uma pasta: "compacta", "media" ou "grande". */
    val folderSize: String = "compacta",
    val folderWidthPct: Int = 78,
    val folderHeightPct: Int = 44,
    /** Tamanho das pastas na gaveta, em % do tamanho dos ícones. */
    val drawerFolderPct: Int = 100,
    // Liquid Glass (0..100)
    val liquidRefraction: Int = 60,
    val liquidFrost: Int = 35,
    /** Vidro suave: quanto o fundo fica desfocado (0..100) e a força do brilho da borda (0..100). */
    val softBlur: Int = 45,
    val softGlow: Int = 60,
    /** Vidro suave com contorno completo: borda uniforme em volta, sem degradê no preenchimento */
    val softRim: Boolean = false,
    /** Vidro sólido: painéis com cor fixa, sem desfoque nem refração */
    val glassSolid: Boolean = false,
    val glassSolidColor: Int = 0xFF1B2233.toInt(),
    val glassSolidAlpha: Int = 70,
    /** Sombra embaixo dos painéis (0..100) */
    val glassShadow: Int = 0,
    /** Intensidade do vidro no dock e nos menus (100 = normal) */
    val dockGlass: Int = 100,
    val popupGlass: Int = 100,
    /** Rótulos com sombra escura e moldura de vidro nos ícones de app */
    val labelOutline: Boolean = false,
    val iconFrame: Boolean = false,
    /** Raio dos cantos dos painéis e da bandeja (dp) */
    val trayRadius: Int = 30,
    /** Efeito ao tocar: "suave", "normal" ou "forte" */
    val pressFeel: String = "normal",
    /** Tamanho de ícone por página: "0=60;2=48" (página=dp); vazio = padrão */
    val pageIconDp: String = "",
    /** Layout dos apps ao abrir uma pasta: "grade", "circulo" ou "coluna" */
    val folderLayout: String = "grade",
    /** Cor de destaque tirada do papel de parede */
    val accentFromWallpaper: Boolean = false,
    /** Ícones com sombra e brilho (estilo 3D) */
    val icon3d: Boolean = false,
    /** Distância dos ícones do layout Círculo (%) */
    val folderDistancePct: Int = 100,
    /** Velocidade da abertura da pasta (%) */
    val folderSpeedPct: Int = 100,
    /** Gaveta: "lista" (grade de apps com abas) ou "pastas" (cada categoria vira uma pasta) */
    val drawerView: String = "lista",
    /** Animação ao abrir a gaveta: "subir", "zoom" ou "dobra" */
    val drawerOpenAnim: String = "subir",
    val liquidHighlight: Int = 70,
    val liquidTint: Int = 15,
    val liquidDispersion: Int = 25,
    val liquidTouch: Boolean = true,
    // Dock
    val dockEnabled: Boolean = true,
    val dockStyle: DockStyle = DockStyle.Glass,
    val dockShape: DockShape = DockShape.Floating,
    val dockMaxIcons: Int = 5,
    val dockCorner: Int = 30,
    val dockLabels: Boolean = false,
    val dockIconScale: Int = 100,
    val dockPadding: Int = 12, // altura (espaço em cima/embaixo dos ícones)
    val dockMargin: Int = 14,  // largura (distância das bordas da tela)
    val dockLift: Int = 0,     // posição: quanto a dock sobe a partir da base (dp)
    val dockAlign: Int = 0,    // -1 esquerda, 0 centro, 1 direita (quando a dock não ocupa a largura toda)
    // Gestos: nome do Gesture → código da ação
    val gestures: Map<String, String> = Gesture.entries.associate { it.name to it.default },
    // Modo foco
    val focusApps: Set<String> = emptySet(),
    val focusManual: Boolean = false,
    val focusSchedule: Boolean = false,
    val focusStart: Int = 22 * 60,
    val focusEnd: Int = 7 * 60,
    val focusDays: Int = 0b1111111, // bit 0 = domingo
    // Personalizar (v12 — estilo iOS + Material You livre)
    val appearanceStyle: AppearanceStyle = AppearanceStyle.Original,
    val tintColorMode: TintColorMode = TintColorMode.MaterialYou,
    val tintHue: Float = 215f,
    val tintSaturation: Float = 0.65f,
    val tintCustomArgb: Long = 0L,
    val materialFinish: MaterialFinish = MaterialFinish.System,
) {
    fun iconKey() = listOf(iconPack, originalIcons, iconShape, themedIcons, themeColors, glassIcons, glassIconTone, glassIconColor, glassIconOpacity, appearanceStyle, tintColorMode, tintHue.toInt(), (tintSaturation * 100).toInt(), tintCustomArgb, materialFinish)
    fun gesture(g: Gesture): String = gestures[g.name] ?: g.default

    /** É "noite" agora, para o tom automático do vidro? */
    fun isNightAt(minuteOfDay: Int): Boolean =
        if (dayStart <= nightStart) minuteOfDay !in dayStart until nightStart
        else minuteOfDay in nightStart until dayStart
}

/**
 * IDs de itens:
 *  "a:<app>"  "f:<pasta>"  "w:<widgetId>"  "s:<pilha>"  "c:clock" / "c:search" (widgets da FrostHome)
 */
object Ids {
    const val CLOCK = "c:clock"
    const val SEARCH = "c:search"
    fun app(key: String) = "a:$key"
    fun folder(id: String) = "f:$id"
    fun widget(id: Int) = "w:$id"
    fun stack(id: String) = "s:$id"
    fun pair(id: String) = "p:$id"
    fun isPair(id: String) = id.startsWith("p:")
    // Widgets próprios em vidro
    const val WEATHER = "c:weather"
    const val BATTERY = "c:battery"
    const val MUSIC = "c:music"
    const val AGENDA = "c:agenda"
    const val GREETING = "c:greeting"
    const val YEAR = "c:year"
    const val GREETING_SMALL = "c:greet2"
    const val REMINDERS = "c:remind"
    const val GOOGLE_BAR = "c:gbar"
    const val GREETING_CLEAR = "c:greet3"      // saudação transparente 2×2
    const val GREETING_CLEAR_WIDE = "c:greet4" // saudação transparente 4×2
    const val WEATHER_HOURLY = "c:whour"
    const val WEATHER_WEEK = "c:wweek"
    const val WEATHER_PILL = "c:wpill"
    const val CHATS = "c:chats"
    const val WEATHER_DETAILS = "c:wdet"
    const val ANALOG = "c:analog"
    const val MONTH = "c:month"
    const val QUICK = "c:quick"         // atalhos rápidos
    const val CONTACTS = "c:contacts"   // contatos favoritos
    const val COUNTDOWN = "c:count"     // contagem regressiva
    const val PHOTOS = "c:photos"       // fotos
    const val DEVICES = "c:devices"     // bateria dos aparelhos Bluetooth
    const val WEATHER_ANIM = "c:wanim"      // clima animado transparente 2×2
    const val WEATHER_ANIM_WIDE = "c:wanim2" // clima animado transparente 4×2
    fun isApp(id: String) = id.startsWith("a:")
    fun isFolder(id: String) = id.startsWith("f:")
    fun isWidget(id: String) = id.startsWith("w:")
    fun isStack(id: String) = id.startsWith("s:")
    /** Widget de verdade (sozinho ou numa pilha) — não vai para backup, é do aparelho. */
    fun isHostWidget(id: String) = isWidget(id) || isStack(id)
    fun isBuiltin(id: String) = id.startsWith("c:")
    fun isIcon(id: String) = isApp(id) || isFolder(id) || isPair(id) || isShortcut(id)

    /** Atalho de app fixado na tela inicial: "h:<chave do app>|<id do atalho>". */
    fun shortcut(appKey: String, shortcutId: String) = "h:$appKey|$shortcutId"
    fun isShortcut(id: String) = id.startsWith("h:")
    fun shortcutApp(id: String) = id.substring(2).substringBefore("|")
    fun shortcutId(id: String) = id.substring(2).substringAfter("|")
    fun raw(id: String) = id.substring(2)

    /** Widgets do Nimbus que podem entrar numa pilha. Na pilha eles viram um número negativo. */
    // (só adicionar no fim: a posição vira o número guardado na pilha)
    val STACKABLE = listOf(
        WEATHER, BATTERY, MUSIC, AGENDA, GREETING, GREETING_SMALL, REMINDERS, YEAR,
        GREETING_CLEAR, GREETING_CLEAR_WIDE, WEATHER_HOURLY, WEATHER_WEEK, WEATHER_DETAILS, ANALOG, MONTH,
        QUICK, CONTACTS, COUNTDOWN, PHOTOS, DEVICES, WEATHER_ANIM, WEATHER_ANIM_WIDE,
    )
    fun glassCode(id: String): Int? = STACKABLE.indexOf(id).takeIf { it >= 0 }?.let { -100 - it }
    fun glassFromCode(code: Int): String? = if (code <= -100) STACKABLE.getOrNull(-100 - code) else null
    /** Item da tela inicial para um membro de pilha (widget do sistema ou do Nimbus). */
    fun stackMemberItem(code: Int): String = glassFromCode(code) ?: widget(code)
    fun widgetId(id: String) = id.substring(2).toIntOrNull() ?: -1
}

@Immutable
data class LauncherState(
    val loaded: Boolean = false,
    val apps: Map<String, AppInfo> = emptyMap(),
    val drawer: List<String> = emptyList(),
    val folders: Map<String, Folder> = emptyMap(),
    val home: List<HomeItem> = emptyList(),
    val pageCount: Int = 1,
    val dock: List<String> = emptyList(),
    val settings: Settings = Settings(),
    val hidden: Set<String> = emptySet(),
    val tabs: List<DrawerTab> = emptyList(),
    val overrides: Map<String, IconOverride> = emptyMap(),
    /** Pilhas de widgets: id da pilha → ids dos widgets (na ordem). */
    val stacks: Map<String, List<Int>> = emptyMap(),
    /** Apps em pares (abrem em tela dividida): id → (app de cima, app de baixo). */
    val pairs: Map<String, Pair<String, String>> = emptyMap(),
)

private fun pageIconEntries(raw: String): Map<Int, Int> =
    raw.split(';').mapNotNull { e ->
        val p = e.substringBefore('=').toIntOrNull()
        val d = e.substringAfter('=', "").toIntOrNull()
        if (p != null && d != null && d > 0) p to d else null
    }.toMap()

/** Tamanho do ícone na página (índice real, 0 = primeira). */
fun Settings.iconDpFor(page: Int): Int = pageIconEntries(pageIconDp)[page] ?: iconSizeDp

/** Novo valor de pageIconDp com a página ajustada (0 = volta ao padrão). */
fun Settings.withPageIconDp(page: Int, dp: Int): String {
    val m = LinkedHashMap(pageIconEntries(pageIconDp))
    if (dp <= 0) m.remove(page) else m[page] = dp
    return m.entries.joinToString(";") { "${it.key}=${it.value}" }
}
