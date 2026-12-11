package com.igor.frosthome.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Temas salvos pelo usuário (só o visual, no mesmo formato do "Exportar tema"). */
object SavedThemes {
    data class Theme(val name: String, val json: String, val time: Long)

    private const val PREFS = "saved_themes"

    private fun read(context: Context): JSONArray = runCatching {
        JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("list", "[]"))
    }.getOrDefault(JSONArray())

    fun list(context: Context): List<Theme> {
        val a = read(context)
        return (0 until a.length()).mapNotNull { i ->
            runCatching { a.getJSONObject(i).let { Theme(it.getString("name"), it.getString("json"), it.optLong("time")) } }.getOrNull()
        }
    }

    fun save(context: Context, name: String, json: String) {
        val keep = list(context).filter { it.name != name }
        val a = JSONArray()
        (keep + Theme(name, json, System.currentTimeMillis())).forEach {
            a.put(JSONObject().put("name", it.name).put("json", it.json).put("time", it.time))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("list", a.toString()).apply()
    }

    fun delete(context: Context, name: String) {
        val a = JSONArray()
        list(context).filter { it.name != name }.forEach {
            a.put(JSONObject().put("name", it.name).put("json", it.json).put("time", it.time))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("list", a.toString()).apply()
    }
}
