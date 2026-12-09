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
)

/** Formato do contorno da pasta. */
enum class FolderShape(val label: String) {
    Circle("Círculo"),
    Squircle("Squircle"),
    Square("Quadrado"),
    Teardrop("Gota"),
    Hexagon("Hexágono"),
    Flower("Flor"),
}

/** Como os apps aparecem dentro do ícone da pasta. */
enum class FolderStyle(val label: String) {
    Grid2("Grade 2×2"),
    Grid3("Grade 3×3"),
    Stack("Leque"),
    Row("Linha"),
    Featured("Destaque"),
    Single("Só o 1º app"),
}

/** Como a pasta abre. */
enum class FolderOpenMode(val label: String) {
    FromIcon("Expandir do ícone"),
    Popup("Janela central"),
    Sheet("Painel inferior"),
    FullScreen("Tela cheia"),
}

/** Origem das cores da interface e dos ícones temáticos. */
enum class ThemeColors(val label: String, val argb: Long) {
    MaterialYou("Material You", 0xFF7FB2FF),
    Blue("Azul", 0xFF7FB2FF),
    Purple("Roxo", 0xFFC3A6FF),
    Green("Verde", 0xFF8EDB9E),
    Pink("Rosa", 0xFFFFA6C9),
    Orange("Laranja", 0xFFFFB77A),
}

@Immutable
data class Folder(
    val id: String,
    val name: String,
    val shape: FolderShape,
    val style: FolderStyle,
    val apps: List<String>, // chaves de apps
)

/** Widget na tela inicial. heightDp = 0 → altura automática; widthPct = % da largura da tela. */
@Immutable
data class WidgetEntry(val id: Int, val heightDp: Int = 0, val widthPct: Int = 100)

enum class UiStyle(val label: String) { Glass("Vidro fosco"), Liquid("Liquid Glass"), Solid("Sólido") }
enum class DockStyle(val label: String) { Glass("Vidro"), Liquid("Liquid Glass"), Solid("Sólido"), Transparent("Transparente") }
enum class DockShape(val label: String) { Floating("Flutuante"), Pill("Pílula"), Bar("Barra inteira") }
enum class BadgeStyle(val label: String) { Number("Número"), Dot("Ponto"), Off("Desligado") }
enum class IconShape(val label: String) {
    System("Padrão do app"),
    Circle("Círculo"),
    Squircle("Squircle"),
    RoundedSquare("Quadrado arredondado"),
    Teardrop("Gota"),
}
enum class DoubleTapAction(val label: String) { Lock("Bloquear tela"), None("Nada") }
enum class SwipeDownAction(val label: String) { Notifications("Notificações"), Search("Abrir busca"), None("Nada") }

@Immutable
data class Settings(
    val uiStyle: UiStyle = UiStyle.Glass,
    val drawerColumns: Int = 4,
    val homeColumns: Int = 4,
    val iconSizeDp: Int = 54,
    val showLabels: Boolean = true,
    val blur: Boolean = true,
    val iconPack: String = "", // pacote do icon pack; vazio = ícones do sistema
    val iconShape: IconShape = IconShape.System,
    val themedIcons: Boolean = false,
    val badgeStyle: BadgeStyle = BadgeStyle.Number,
    val showClock: Boolean = true,
    val defaultFolderShape: FolderShape = FolderShape.Squircle,
    val defaultFolderStyle: FolderStyle = FolderStyle.Grid2,
    val folderOpenMode: FolderOpenMode = FolderOpenMode.FromIcon,
    val folderColumns: Int = 4,
    val folderWidthPct: Int = 90,
    val folderHeightPct: Int = 60,
    val themeColors: ThemeColors = ThemeColors.MaterialYou,
    // Liquid Glass (0..100)
    val liquidRefraction: Int = 60,
    val liquidFrost: Int = 35,
    val liquidHighlight: Int = 70,
    val liquidTint: Int = 15,
    val liquidDispersion: Int = 25,
    // Dock
    val dockEnabled: Boolean = true,
    val dockStyle: DockStyle = DockStyle.Glass,
    val dockShape: DockShape = DockShape.Floating,
    val dockMaxIcons: Int = 5,
    val dockCorner: Int = 30,
    val dockLabels: Boolean = false,
    val dockIconScale: Int = 100,
    val doubleTap: DoubleTapAction = DoubleTapAction.Lock,
    val swipeDown: SwipeDownAction = SwipeDownAction.Notifications,
    val clock24h: Boolean = true,
) {
    /** Muda o visual dos ícones → precisa recarregar. */
    fun iconKey() = listOf(iconPack, iconShape, themedIcons, themeColors)
}

/**
 * IDs de itens usados na gaveta, tela inicial e dock:
 *  "a:<chave do app>"  ou  "f:<id da pasta>"
 */
object Ids {
    fun app(key: String) = "a:$key"
    fun folder(id: String) = "f:$id"
    fun isApp(id: String) = id.startsWith("a:")
    fun isFolder(id: String) = id.startsWith("f:")
    fun raw(id: String) = id.substring(2)
}

@Immutable
data class LauncherState(
    val loaded: Boolean = false,
    val apps: Map<String, AppInfo> = emptyMap(),
    val drawer: List<String> = emptyList(),
    val folders: Map<String, Folder> = emptyMap(),
    val home: List<String> = emptyList(),
    val dock: List<String> = emptyList(),
    val widgets: List<WidgetEntry> = emptyList(),
    val settings: Settings = Settings(),
)
