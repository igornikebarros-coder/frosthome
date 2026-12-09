package com.igor.frosthome.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap

/** Um app instalado. [key] = "pacote/atividade". */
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
    Stack("Pilha"),
}

data class Folder(
    val id: String,
    val name: String,
    val shape: FolderShape,
    val style: FolderStyle,
    val apps: List<String>, // chaves de apps
)

enum class DoubleTapAction(val label: String) { Lock("Bloquear tela"), None("Nada") }
enum class SwipeDownAction(val label: String) { Notifications("Notificações"), Search("Abrir busca"), None("Nada") }

data class Settings(
    val drawerColumns: Int = 4,
    val homeColumns: Int = 4,
    val iconSizeDp: Int = 54,
    val showLabels: Boolean = true,
    val blur: Boolean = true,
    val defaultFolderShape: FolderShape = FolderShape.Squircle,
    val defaultFolderStyle: FolderStyle = FolderStyle.Grid2,
    val doubleTap: DoubleTapAction = DoubleTapAction.Lock,
    val swipeDown: SwipeDownAction = SwipeDownAction.Notifications,
    val clock24h: Boolean = true,
)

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

data class LauncherState(
    val loaded: Boolean = false,
    val apps: Map<String, AppInfo> = emptyMap(),
    val drawer: List<String> = emptyList(),
    val folders: Map<String, Folder> = emptyMap(),
    val home: List<String> = emptyList(),
    val dock: List<String> = emptyList(),
    val widgets: List<Int> = emptyList(),
    val settings: Settings = Settings(),
)
