package com.igor.frosthome.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.UserManager
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Guarda os ícones já desenhados em disco. Ao abrir a launcher (depois de reiniciar o celular
 * ou o Android fechar o app), eles aparecem na hora, em vez de esperar todos serem desenhados de novo.
 */
object IconCache {
    private fun dir(c: Context) = File(c.cacheDir, "icons")

    suspend fun save(context: Context, key: String, apps: Map<String, AppInfo>) = withContext(Dispatchers.IO) {
        runCatching {
            val d = dir(context).apply { mkdirs() }
            val um = context.getSystemService(UserManager::class.java)
            val arr = JSONArray()
            val keep = HashSet<String>()
            apps.values.forEach { a ->
                val file = "i" + a.key.hashCode().toUInt().toString(16) + ".png"
                keep += file
                val f = File(d, file)
                f.outputStream().use { a.icon.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
                arr.put(
                    JSONObject()
                        .put("k", a.key).put("l", a.label).put("p", a.packageName)
                        .put("c", a.component.flattenToString()).put("u", um.getSerialNumberForUser(a.user))
                        .put("col", a.color).put("cat", a.category).put("f", file)
                )
            }
            d.listFiles()?.forEach { if (it.name.endsWith(".png") && it.name !in keep) it.delete() }
            File(d, "index.json").writeText(JSONObject().put("key", key).put("apps", arr).toString())
        }
    }

    suspend fun load(context: Context, key: String): Map<String, AppInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val d = dir(context)
            val o = JSONObject(File(d, "index.json").readText())
            if (o.optString("key") != key) return@runCatching emptyMap<String, AppInfo>()
            val um = context.getSystemService(UserManager::class.java)
            val arr = o.getJSONArray("apps")
            coroutineScope {
                (0 until arr.length()).map { i ->
                    async {
                        runCatching {
                            val j = arr.getJSONObject(i)
                            val bmp = BitmapFactory.decodeFile(File(d, j.getString("f")).path) ?: return@runCatching null
                            val user = um.getUserForSerialNumber(j.getLong("u")) ?: return@runCatching null
                            AppInfo(
                                key = j.getString("k"),
                                label = j.getString("l"),
                                packageName = j.getString("p"),
                                component = ComponentName.unflattenFromString(j.getString("c")) ?: return@runCatching null,
                                user = user,
                                icon = bmp.asImageBitmap(),
                                color = j.getInt("col"),
                                category = j.optInt("cat", -1),
                            )
                        }.getOrNull()
                    }
                }.awaitAll().filterNotNull().associateBy { it.key }
            }
        }.getOrDefault(emptyMap())
    }
}
