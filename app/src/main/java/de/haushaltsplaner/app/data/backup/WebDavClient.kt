package de.haushaltsplaner.app.data.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

data class RemoteBackupFile(
    val fileName: String,
    val href: String,
    val sizeBytes: Long?,
    val lastModified: String?
)

object WebDavPathHelper {
    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        require(trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)) {
            "Die URL muss mit https:// oder http:// beginnen."
        }
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    fun folderSegments(remoteFolder: String): List<String> =
        remoteFolder
            .trim()
            .trim('/')
            .split('/')
            .filter { it.isNotBlank() && it != "." && it != ".." }

    fun encodeSegment(segment: String): String =
        URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")

    fun buildTargetFolderUrl(serverUrl: String, remoteFolder: String): String {
        val base = normalizeBaseUrl(serverUrl)
        val segments = folderSegments(remoteFolder)
        if (segments.isEmpty()) return base
        return base + segments.joinToString("/") { encodeSegment(it) } + "/"
    }

    fun buildFileUrl(serverUrl: String, remoteFolder: String, fileName: String): String {
        return buildTargetFolderUrl(serverUrl, remoteFolder) + encodeSegment(fileName)
    }
}

object WebDavXmlParser {
    private val responseRegex = Regex(
        pattern = "<(?:[a-zA-Z0-9_-]+:)?response\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?response>",
        options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val hrefRegex = Regex(
        pattern = "<(?:[a-zA-Z0-9_-]+:)?href\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?href>",
        options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val lastModifiedRegex = Regex(
        pattern = "<(?:[a-zA-Z0-9_-]+:)?getlastmodified\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?getlastmodified>",
        options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val contentLengthRegex = Regex(
        pattern = "<(?:[a-zA-Z0-9_-]+:)?getcontentlength\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?getcontentlength>",
        options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    fun parsePropfindResponse(xml: String): List<RemoteBackupFile> {
        return responseRegex.findAll(xml)
            .mapNotNull { match ->
                val block = match.groupValues[1]
                val href = hrefRegex.find(block)?.groupValues?.get(1)?.trim() ?: return@mapNotNull null
                if (href.endsWith("/")) return@mapNotNull null
                val rawName = href.substringAfterLast('/')
                if (rawName.isBlank()) return@mapNotNull null
                val decodedName = runCatching {
                    URLDecoder.decode(rawName, Charsets.UTF_8.name())
                }.getOrDefault(rawName)
                if (!decodedName.endsWith(".json", ignoreCase = true)) return@mapNotNull null
                val lastMod = lastModifiedRegex.find(block)?.groupValues?.get(1)?.trim()?.ifBlank { null }
                val size = contentLengthRegex.find(block)?.groupValues?.get(1)?.trim()?.toLongOrNull()
                RemoteBackupFile(
                    fileName = decodedName,
                    href = href,
                    sizeBytes = size,
                    lastModified = lastMod
                )
            }
            .sortedByDescending { it.fileName }
            .toList()
    }
}

/**
 * Minimal WebDAV client (PROPFIND, MKCOL, PUT, GET) built on OkHttp for self-hosted cloud backup & restore.
 */
class WebDavClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val xmlMediaType = "application/xml; charset=utf-8".toMediaType()

    private val propfindBody = """
        <?xml version="1.0" encoding="utf-8"?>
        <d:propfind xmlns:d="DAV:">
          <d:prop>
            <d:getlastmodified/>
            <d:getcontentlength/>
            <d:resourcetype/>
          </d:prop>
        </d:propfind>
    """.trimIndent()

    private fun authHeader(config: WebDavConfig): String =
        Credentials.basic(config.username.trim(), config.password, Charsets.UTF_8)

    private fun statusErrorMessage(code: Int, serverUrl: String): String = when (code) {
        401 -> "Anmeldung fehlgeschlagen (401). Bitte Benutzername und Passwort bzw. App-Passwort/Token prüfen."
        403 -> "Zugriff verweigert (403). Bitte Schreibrechte für diesen WebDAV-Ordner prüfen."
        404 -> "WebDAV-Pfad nicht gefunden (404). Bitte URL prüfen: $serverUrl"
        405 -> "Methode nicht erlaubt (405). Bitte prüfen, ob die URL eine gültige WebDAV-URL ist."
        else -> "Server-Fehler ($code)."
    }

    private fun exceptionMessage(err: Throwable): String = when (err) {
        is IllegalArgumentException -> err.message ?: "Ungültige WebDAV-Konfiguration."
        is SSLException -> {
            val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
            if (detail != null) {
                "SSL/TLS-Fehler: $detail"
            } else {
                "SSL/TLS-Fehler. Bitte HTTPS-Zertifikat des Servers prüfen."
            }
        }
        is IOException -> "Verbindung fehlgeschlagen: ${err.message ?: "Server nicht erreichbar"}"
        else -> err.message ?: "Unbekannter Fehler."
    }

    suspend fun testConnection(config: WebDavConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = WebDavPathHelper.normalizeBaseUrl(config.serverUrl)
            val request = Request.Builder()
                .url(baseUrl)
                .header("Authorization", authHeader(config))
                .header("Depth", "0")
                .method("PROPFIND", propfindBody.toRequestBody(xmlMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful || response.code == 207) {
                    return@runCatching "Verbindung erfolgreich!"
                }
                if (response.code == 405) {
                    val optionsReq = Request.Builder()
                        .url(baseUrl)
                        .header("Authorization", authHeader(config))
                        .method("OPTIONS", null)
                        .build()
                    httpClient.newCall(optionsReq).execute().use { optResp ->
                        if (optResp.isSuccessful) {
                            return@runCatching "Verbindung erfolgreich!"
                        }
                        error(statusErrorMessage(optResp.code, baseUrl))
                    }
                }
                error(statusErrorMessage(response.code, baseUrl))
            }
        }.recoverCatching { err ->
            throw IllegalStateException(exceptionMessage(err), err)
        }
    }

    private fun ensureFolderBlocking(config: WebDavConfig) {
        var currentUrl = WebDavPathHelper.normalizeBaseUrl(config.serverUrl)
        val segments = WebDavPathHelper.folderSegments(config.remoteFolder)
        for (segment in segments) {
            currentUrl += WebDavPathHelper.encodeSegment(segment) + "/"
            val req = Request.Builder()
                .url(currentUrl)
                .header("Authorization", authHeader(config))
                .method("MKCOL", ByteArray(0).toRequestBody(null))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                // 201 = created; 301/405/409 typically indicate the collection already exists on WebDAV servers.
                if (resp.code !in listOf(200, 201, 204, 301, 405, 409)) {
                    error(statusErrorMessage(resp.code, currentUrl))
                }
            }
        }
    }

    suspend fun uploadBackup(
        config: WebDavConfig,
        fileName: String,
        jsonContent: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            ensureFolderBlocking(config)
            val fileUrl = WebDavPathHelper.buildFileUrl(config.serverUrl, config.remoteFolder, fileName)
            val req = Request.Builder()
                .url(fileUrl)
                .header("Authorization", authHeader(config))
                .put(jsonContent.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 201 && resp.code != 204) {
                    error(statusErrorMessage(resp.code, fileUrl))
                }
                "Gesichert als $fileName"
            }
        }.recoverCatching { err ->
            throw IllegalStateException(exceptionMessage(err), err)
        }
    }

    suspend fun listBackups(config: WebDavConfig): Result<List<RemoteBackupFile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val folderUrl = WebDavPathHelper.buildTargetFolderUrl(config.serverUrl, config.remoteFolder)
                val req = Request.Builder()
                    .url(folderUrl)
                    .header("Authorization", authHeader(config))
                    .header("Depth", "1")
                    .method("PROPFIND", propfindBody.toRequestBody(xmlMediaType))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.code == 404) {
                        return@runCatching emptyList()
                    }
                    if (!resp.isSuccessful && resp.code != 207) {
                        error(statusErrorMessage(resp.code, folderUrl))
                    }
                    val xml = resp.body?.string().orEmpty()
                    WebDavXmlParser.parsePropfindResponse(xml)
                }
            }.recoverCatching { err ->
                throw IllegalStateException(exceptionMessage(err), err)
            }
        }

    suspend fun downloadBackup(config: WebDavConfig, fileName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileUrl = WebDavPathHelper.buildFileUrl(config.serverUrl, config.remoteFolder, fileName)
                val req = Request.Builder()
                    .url(fileUrl)
                    .header("Authorization", authHeader(config))
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error(statusErrorMessage(resp.code, fileUrl))
                    }
                    resp.body?.string() ?: error("Leere Antwort vom Server.")
                }
            }.recoverCatching { err ->
                throw IllegalStateException(exceptionMessage(err), err)
            }
        }

    suspend fun deleteBackup(config: WebDavConfig, fileName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileUrl = WebDavPathHelper.buildFileUrl(config.serverUrl, config.remoteFolder, fileName)
                val req = Request.Builder()
                    .url(fileUrl)
                    .header("Authorization", authHeader(config))
                    .delete()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.code !in listOf(200, 202, 204, 404)) {
                        error(statusErrorMessage(resp.code, fileUrl))
                    }
                }
            }.recoverCatching { err ->
                throw IllegalStateException(exceptionMessage(err), err)
            }
        }
}
