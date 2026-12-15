package com.igor.frosthome.system

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Conta Google: login (nome/foto), backup no Google Drive e e-mails não lidos do Gmail.
 *
 * Usa a autorização do Google Play Services (sem senha na launcher) + as APIs REST do Google.
 * Precisa de um "ID do cliente OAuth" do tipo Android no Google Cloud com o pacote
 * com.igor.frosthome e o SHA-1 da chave que assina o APK.
 */
object GoogleAccount {
    const val PROFILE = "https://www.googleapis.com/auth/userinfo.profile"
    const val EMAIL = "https://www.googleapis.com/auth/userinfo.email"
    /** Só os arquivos criados pela launcher (não vê o resto do seu Drive). */
    const val DRIVE = "https://www.googleapis.com/auth/drive.file"
    const val GMAIL = "https://www.googleapis.com/auth/gmail.readonly"

    val LOGIN = listOf(PROFILE, EMAIL)
    private const val BACKUP_NAME = "FrostHome-backup.json"

    sealed interface Outcome {
        data class Token(val token: String) : Outcome
        /** Precisa mostrar a tela do Google (escolher conta / permitir). */
        data class NeedsUi(val intent: PendingIntent) : Outcome
        data class Failed(val message: String) : Outcome
    }

    data class Profile(val name: String, val email: String, val photoUrl: String)
    data class Mail(val from: String, val subject: String)
    data class Inbox(val unread: Int, val latest: List<Mail>)

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
        addOnCanceledListener { c.cancel() }
    }

    private fun AuthorizationResult.toOutcome(): Outcome {
        val pi = pendingIntent
        if (hasResolution() && pi != null) return Outcome.NeedsUi(pi)
        val t = accessToken
        return if (t.isNullOrEmpty()) Outcome.Failed("O Google não devolveu acesso") else Outcome.Token(t)
    }

    /** Pede acesso. Se o usuário já permitiu antes, volta o token na hora, sem tela. */
    suspend fun authorize(context: Context, scopes: List<String>): Outcome = runCatching {
        val req = AuthorizationRequest.builder().setRequestedScopes(scopes.distinct().map { Scope(it) }).build()
        Identity.getAuthorizationClient(context).authorize(req).await().toOutcome()
    }.getOrElse { Outcome.Failed(explain(it)) }

    /** Token sem nunca mostrar tela (para o backup automático e a página Hoje). */
    suspend fun silentToken(context: Context, scopes: List<String>): String? =
        (authorize(context, scopes) as? Outcome.Token)?.token

    /** Resultado depois da tela do Google. */
    fun fromIntent(context: Context, data: Intent?): Outcome = runCatching {
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data).toOutcome()
    }.getOrElse { Outcome.Failed(explain(it)) }

    private fun explain(e: Throwable): String {
        val msg = e.message.orEmpty()
        val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode
        val text = when {
            code == 10 || "10:" in msg || "DEVELOPER_ERROR" in msg ->
                "Falta o ID do cliente OAuth Android no Google Cloud (pacote com.igor.frosthome + SHA-1 da chave)"
            code == 7 || "7:" in msg || "NETWORK" in msg -> "Sem internet"
            code == 16 || code == 12501 || "16:" in msg || "CANCELED" in msg -> "Cancelado (ou a tela do Google foi fechada)"
            code == 17 || "API_UNAVAILABLE" in msg -> "Google Play Services desatualizado: atualize na Play Store"
            else -> msg.ifBlank { "Erro desconhecido" }
        }
        // Guarda o erro completo para "Relatório de erros" / suporte
        lastError = "$text\n(código: ${code ?: "?"}) $msg"
        return text + (code?.let { " · código $it" } ?: "")
    }

    /** Último erro do login (aparece na página Conta Google). */
    var lastError: String? = null
        private set

    // ================= APIs =================

    private fun http(
        token: String,
        url: String,
        method: String = "GET",
        body: ByteArray? = null,
        contentType: String? = null,
    ): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.setRequestProperty("Authorization", "Bearer $token")
            if (method == "PATCH") {
                // HttpURLConnection não faz PATCH; o Google aceita este cabeçalho
                c.requestMethod = "POST"
                c.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            } else c.requestMethod = method
            if (body != null) {
                c.doOutput = true
                if (contentType != null) c.setRequestProperty("Content-Type", contentType)
                c.outputStream.use { it.write(body) }
            }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val why = runCatching { JSONObject(text).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                error("HTTP $code $why")
            }
            return text
        } finally {
            c.disconnect()
        }
    }

    suspend fun profile(token: String): Profile? = withContext(Dispatchers.IO) {
        runCatching {
            val o = JSONObject(http(token, "https://www.googleapis.com/oauth2/v3/userinfo"))
            Profile(o.optString("name"), o.optString("email"), o.optString("picture"))
        }.getOrNull()
    }

    fun photoFile(context: Context) = File(context.filesDir, "google_photo.png")

    /** Baixa e guarda a foto da conta (redonda é feito na tela). */
    suspend fun savePhoto(context: Context, url: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val big = if ("=s" in url) url.substringBeforeLast("=s") + "=s256-c" else url
            val bmp = URL(big).openStream().use { BitmapFactory.decodeStream(it) } ?: return@runCatching false
            photoFile(context).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            true
        }.getOrDefault(false)
    }

    fun loadPhoto(context: Context): Bitmap? =
        photoFile(context).takeIf { it.exists() }?.let { runCatching { BitmapFactory.decodeFile(it.absolutePath) }.getOrNull() }

    fun clear(context: Context) {
        photoFile(context).delete()
        context.getSharedPreferences("frosthome_google", Context.MODE_PRIVATE).edit().clear().apply()
    }

    /** Motivo do último erro do Drive, em português (null = sem erro). */
    @Volatile
    var lastDriveError: String? = null

    fun driveExplain(e: Throwable): String {
        val m = e.message.orEmpty()
        return when {
            e is java.net.UnknownHostException || e is java.net.SocketTimeoutException || e is java.net.ConnectException ->
                "Sem internet: tente de novo quando estiver conectado"
            "HTTP 401" in m -> "A permissão do Google expirou: toque em Entrar com Google de novo"
            "HTTP 403" in m && ("has not been used" in m || "disabled" in m || "not enabled" in m) ->
                "A API do Google Drive ainda não foi ativada no projeto do Google Cloud"
            "HTTP 403" in m -> "O Google negou o acesso ao Drive (permita o acesso ao Drive ao entrar)"
            "HTTP 5" in m -> "O Google Drive está instável agora: tente daqui a pouco"
            else -> "Erro no Google Drive: " + m.ifBlank { e.javaClass.simpleName }
        }
    }

    fun lastDriveBackup(context: Context): Long =
        context.getSharedPreferences("frosthome_google", Context.MODE_PRIVATE).getLong("drive_last", 0L)

    private fun findBackup(token: String): String? {
        val q = URLEncoder.encode("name='$BACKUP_NAME' and trashed=false", "UTF-8")
        val o = JSONObject(http(token, "https://www.googleapis.com/drive/v3/files?q=$q&spaces=drive&fields=files(id)&orderBy=modifiedTime%20desc"))
        val a = o.optJSONArray("files") ?: return null
        return if (a.length() > 0) a.getJSONObject(0).optString("id").ifEmpty { null } else null
    }

    /** Salva o backup no Google Drive (substitui o anterior). */
    suspend fun uploadBackup(context: Context, token: String, json: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val id = findBackup(token)
            val bytes = json.toByteArray()
            if (id != null) {
                http(token, "https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media", "PATCH", bytes, "application/json")
            } else {
                val boundary = "frosthome" + System.currentTimeMillis()
                val meta = JSONObject().put("name", BACKUP_NAME).put("mimeType", "application/json").toString()
                val body = buildString {
                    append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n")
                    append("--$boundary\r\nContent-Type: application/json\r\n\r\n")
                }.toByteArray() + bytes + "\r\n--$boundary--".toByteArray()
                http(token, "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart", "POST", body, "multipart/related; boundary=$boundary")
            }
            context.getSharedPreferences("frosthome_google", Context.MODE_PRIVATE).edit()
                .putLong("drive_last", System.currentTimeMillis()).apply()
            lastDriveError = null
            true
        }.getOrElse { lastDriveError = driveExplain(it); false }
    }

    /** Lê o backup do Google Drive. */
    suspend fun downloadBackup(token: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            lastDriveError = null
            val id = findBackup(token)
            if (id == null) {
                lastDriveError = "Nenhum backup no Drive desta conta (faça um backup primeiro)"
                return@runCatching null
            }
            http(token, "https://www.googleapis.com/drive/v3/files/$id?alt=media")
        }.getOrElse { lastDriveError = driveExplain(it); null }
    }

    /** Não lidos da Caixa de entrada + os 3 mais recentes. */
    suspend fun inbox(token: String): Inbox? = withContext(Dispatchers.IO) {
        runCatching {
            val base = "https://gmail.googleapis.com/gmail/v1/users/me"
            val unread = JSONObject(http(token, "$base/labels/INBOX")).optInt("messagesUnread", 0)
            val q = URLEncoder.encode("is:unread in:inbox", "UTF-8")
            val list = JSONObject(http(token, "$base/messages?q=$q&maxResults=3")).optJSONArray("messages")
            val mails = (0 until (list?.length() ?: 0)).mapNotNull { i ->
                val id = list!!.getJSONObject(i).optString("id")
                runCatching {
                    val m = JSONObject(http(token, "$base/messages/$id?format=metadata&metadataHeaders=Subject&metadataHeaders=From"))
                    val headers = m.optJSONObject("payload")?.optJSONArray("headers")
                    var from = ""; var subject = ""
                    for (h in 0 until (headers?.length() ?: 0)) {
                        val ho = headers!!.getJSONObject(h)
                        when (ho.optString("name")) {
                            "From" -> from = ho.optString("value").substringBefore("<").trim().trim('"').ifEmpty { ho.optString("value") }
                            "Subject" -> subject = ho.optString("value")
                        }
                    }
                    Mail(from, subject.ifBlank { "(sem assunto)" })
                }.getOrNull()
            }
            Inbox(unread, mails)
        }.getOrNull()
    }
}
