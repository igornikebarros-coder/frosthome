package com.igor.frosthome.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Guarda o layout em SharedPreferences (JSON simples, sem dependências extras). */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("frosthome", Context.MODE_PRIVATE)

    data class Saved(
        val drawer: List<String>,
        val folders: Map<String, Folder>,
        val home: List<String>,
        val dock: List<String>,
        val widgets: List<WidgetEntry>,
        val settings: Settings,
        val firstRun: Boolean,
    )

    fun load(): Saved {
        val firstRun = !prefs.contains("drawer")
        return Saved(
            drawer = strings(prefs.getString("drawer", "[]")),
            folders = folders(prefs.getString("folders", "[]")),
            home = strings(prefs.getString("home", "[]")),
            dock = strings(prefs.getString("dock", "[]")),
            widgets = widgets(prefs.getString("widgets", "[]")),
            settings = settings(prefs.getString("settings", "{}")),
            firstRun = firstRun,
        )
    }

    fun save(s: LauncherState) {
        prefs.edit()
            .putString("drawer", JSONArray(s.drawer).toString())
            .putString("home", JSONArray(s.home).toString())
            .putString("dock", JSONArray(s.dock).toString())
            .putString("widgets", JSONArray().apply {
                s.widgets.forEach { w -> put(JSONObject().put("id", w.id).put("h", w.heightDp).put("w", w.widthPct)) }
            }.toString())
            .putString("folders", JSONArray().apply {
                s.folders.values.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("shape", f.shape.name)
                        put("style", f.style.name)
                        put("apps", JSONArray(f.apps))
                    })
                }
            }.toString())
            .putString("settings", JSONObject().apply {
                val st = s.settings
                put("uiStyle", st.uiStyle.name)
                put("drawerColumns", st.drawerColumns)
                put("homeColumns", st.homeColumns)
                put("iconSizeDp", st.iconSizeDp)
                put("showLabels", st.showLabels)
                put("blur", st.blur)
                put("iconPack", st.iconPack)
                put("iconShape", st.iconShape.name)
                put("themedIcons", st.themedIcons)
                put("badgeStyle", st.badgeStyle.name)
                put("showClock", st.showClock)
                put("defaultFolderShape", st.defaultFolderShape.name)
                put("defaultFolderStyle", st.defaultFolderStyle.name)
                put("folderOpenMode", st.folderOpenMode.name)
                put("folderColumns", st.folderColumns)
                put("folderWidthPct", st.folderWidthPct)
                put("folderHeightPct", st.folderHeightPct)
                put("themeColors", st.themeColors.name)
                put("liquidRefraction", st.liquidRefraction)
                put("liquidFrost", st.liquidFrost)
                put("liquidHighlight", st.liquidHighlight)
                put("liquidTint", st.liquidTint)
                put("liquidDispersion", st.liquidDispersion)
                put("dockMaxIcons", st.dockMaxIcons)
                put("dockCorner", st.dockCorner)
                put("dockIconScale", st.dockIconScale)
                put("dockEnabled", st.dockEnabled)
                put("dockLabels", st.dockLabels)
                put("dockStyle", st.dockStyle.name)
                put("dockShape", st.dockShape.name)
                put("doubleTap", st.doubleTap.name)
                put("swipeDown", st.swipeDown.name)
                put("clock24h", st.clock24h)
            }.toString())
            .apply()
    }

    private fun strings(json: String?): List<String> = runCatching {
        val a = JSONArray(json ?: "[]")
        List(a.length()) { a.getString(it) }
    }.getOrDefault(emptyList())

    /** Aceita o formato antigo (lista de números) e o novo (objetos com altura). */
    private fun widgets(json: String?): List<WidgetEntry> = runCatching {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).mapNotNull { i ->
            when (val v = a.get(i)) {
                is JSONObject -> WidgetEntry(v.getInt("id"), v.optInt("h", 0), v.optInt("w", 100).coerceIn(25, 100))
                is Number -> WidgetEntry(v.toInt(), 0)
                else -> null
            }
        }
    }.getOrDefault(emptyList())

    private fun folders(json: String?): Map<String, Folder> = runCatching {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Folder(
                id = o.getString("id"),
                name = o.optString("name", "Pasta"),
                shape = enumOr(o.optString("shape"), FolderShape.Squircle),
                style = enumOr(o.optString("style"), FolderStyle.Grid2),
                apps = strings(o.optJSONArray("apps")?.toString()),
            )
        }.associateBy { it.id }
    }.getOrDefault(emptyMap())

    private fun settings(json: String?): Settings = runCatching {
        val o = JSONObject(json ?: "{}")
        val d = Settings()
        Settings(
            uiStyle = enumOr(o.optString("uiStyle"), d.uiStyle),
            drawerColumns = o.optInt("drawerColumns", d.drawerColumns),
            homeColumns = o.optInt("homeColumns", d.homeColumns),
            iconSizeDp = o.optInt("iconSizeDp", d.iconSizeDp),
            showLabels = o.optBoolean("showLabels", d.showLabels),
            blur = o.optBoolean("blur", d.blur),
            iconPack = o.optString("iconPack", d.iconPack),
            iconShape = enumOr(o.optString("iconShape"), d.iconShape),
            themedIcons = o.optBoolean("themedIcons", d.themedIcons),
            badgeStyle = enumOr(o.optString("badgeStyle"), d.badgeStyle),
            showClock = o.optBoolean("showClock", d.showClock),
            defaultFolderShape = enumOr(o.optString("defaultFolderShape"), d.defaultFolderShape),
            defaultFolderStyle = enumOr(o.optString("defaultFolderStyle"), d.defaultFolderStyle),
            folderOpenMode = enumOr(o.optString("folderOpenMode"), d.folderOpenMode),
            folderColumns = o.optInt("folderColumns", d.folderColumns),
            folderWidthPct = o.optInt("folderWidthPct", d.folderWidthPct),
            folderHeightPct = o.optInt("folderHeightPct", d.folderHeightPct),
            themeColors = enumOr(o.optString("themeColors"), d.themeColors),
            liquidRefraction = o.optInt("liquidRefraction", d.liquidRefraction),
            liquidFrost = o.optInt("liquidFrost", d.liquidFrost),
            liquidHighlight = o.optInt("liquidHighlight", d.liquidHighlight),
            liquidTint = o.optInt("liquidTint", d.liquidTint),
            liquidDispersion = o.optInt("liquidDispersion", d.liquidDispersion),
            dockMaxIcons = o.optInt("dockMaxIcons", d.dockMaxIcons),
            dockCorner = o.optInt("dockCorner", d.dockCorner),
            dockIconScale = o.optInt("dockIconScale", d.dockIconScale),
            dockEnabled = o.optBoolean("dockEnabled", d.dockEnabled),
            dockLabels = o.optBoolean("dockLabels", d.dockLabels),
            dockStyle = enumOr(o.optString("dockStyle"), d.dockStyle),
            dockShape = enumOr(o.optString("dockShape"), d.dockShape),
            doubleTap = enumOr(o.optString("doubleTap"), d.doubleTap),
            swipeDown = enumOr(o.optString("swipeDown"), d.swipeDown),
            clock24h = o.optBoolean("clock24h", d.clock24h),
        )
    }.getOrDefault(Settings())

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
