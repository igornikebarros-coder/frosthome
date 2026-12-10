package com.igor.frosthome.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Backup automático numa pasta que o usuário escolheu (Storage Access Framework).
 * Mantém "FrostHome-backup.json" (o mais recente) e uma cópia por dia dos últimos 7 dias.
 */
object AutoBackup {
    const val LATEST = "FrostHome-backup.json"
    private const val DAILY_PREFIX = "FrostHome-backup-"
    private const val KEEP_DAYS = 7
    private const val MIME = "application/json"

    private fun prefs(c: Context) = c.getSharedPreferences("frosthome_backup", Context.MODE_PRIVATE)

    fun lastTime(c: Context): Long = prefs(c).getLong("last", 0L)

    /** Grava o backup. Retorna true se deu certo. */
    fun write(c: Context, treeUri: String, json: String): Boolean = runCatching {
        val tree = Uri.parse(treeUri)
        val bytes = json.toByteArray()
        writeFile(c, tree, LATEST, bytes)
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        writeFile(c, tree, "$DAILY_PREFIX$day.json", bytes)
        // Apaga as cópias diárias mais antigas
        children(c, tree)
            .filter { it.second.startsWith(DAILY_PREFIX) && it.second != LATEST }
            .sortedByDescending { it.second }
            .drop(KEEP_DAYS)
            .forEach { (id, _) ->
                runCatching { DocumentsContract.deleteDocument(c.contentResolver, DocumentsContract.buildDocumentUriUsingTree(tree, id)) }
            }
        prefs(c).edit().putLong("last", System.currentTimeMillis()).apply()
        true
    }.getOrDefault(false)

    /** Lê o backup mais recente da pasta. */
    fun readLatest(c: Context, treeUri: String): String? = runCatching {
        val tree = Uri.parse(treeUri)
        val id = children(c, tree).firstOrNull { it.second == LATEST }?.first ?: return null
        c.contentResolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, id))
            ?.bufferedReader()?.use { it.readText() }
    }.getOrNull()

    /** Nome legível da pasta escolhida. */
    fun folderName(c: Context, treeUri: String): String = runCatching {
        val tree = Uri.parse(treeUri)
        val doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        c.contentResolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull() ?: "Pasta escolhida"

    private fun writeFile(c: Context, tree: Uri, name: String, bytes: ByteArray) {
        val existing = children(c, tree).firstOrNull { it.second == name }?.first
        val uri = if (existing != null) DocumentsContract.buildDocumentUriUsingTree(tree, existing)
        else {
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            DocumentsContract.createDocument(c.contentResolver, parent, MIME, name) ?: error("não criou o arquivo")
        }
        c.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } ?: error("não abriu o arquivo")
    }

    /** (id, nome) dos arquivos da pasta. */
    private fun children(c: Context, tree: Uri): List<Pair<String, String>> {
        val list = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val out = mutableListOf<Pair<String, String>>()
        c.contentResolver.query(
            list,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { cur ->
            while (cur.moveToNext()) out += cur.getString(0) to (cur.getString(1) ?: "")
        }
        return out
    }
}
