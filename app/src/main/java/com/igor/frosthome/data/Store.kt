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
        val widgets: List<Int>,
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
            widgets = ints(prefs.getString("widgets", "[]")),
            settings = settings(prefs.getString("settings", "{}")),
            firstRun = firstRun,
        )
    }

    fun save(s: LauncherState) {
        prefs.edit()
            .putString("drawer", JSONArray(s.drawer).toString())
            .putString("home", JSONArray(s.home).toString())
            .putString("dock", JSONArray(s.dock).toString())
            .putString("widgets", JSONArray(s.widgets).toString())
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
                put("drawerColumns", st.drawerColumns)
                put("homeColumns", st.homeColumns)
                put("iconSizeDp", st.iconSizeDp)
                put("showLabels", st.showLabels)
                put("blur", st.blur)
                put("defaultFolderShape", st.defaultFolderShape.name)
                put("defaultFolderStyle", st.defaultFolderStyle.name)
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

    private fun ints(json: String?): List<Int> = runCatching {
        val a = JSONArray(json ?: "[]")
        List(a.length()) { a.getInt(it) }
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
            drawerColumns = o.optInt("drawerColumns", d.drawerColumns),
            homeColumns = o.optInt("homeColumns", d.homeColumns),
            iconSizeDp = o.optInt("iconSizeDp", d.iconSizeDp),
            showLabels = o.optBoolean("showLabels", d.showLabels),
            blur = o.optBoolean("blur", d.blur),
            defaultFolderShape = enumOr(o.optString("defaultFolderShape"), d.defaultFolderShape),
            defaultFolderStyle = enumOr(o.optString("defaultFolderStyle"), d.defaultFolderStyle),
            doubleTap = enumOr(o.optString("doubleTap"), d.doubleTap),
            swipeDown = enumOr(o.optString("swipeDown"), d.swipeDown),
            clock24h = o.optBoolean("clock24h", d.clock24h),
        )
    }.getOrDefault(Settings())

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
