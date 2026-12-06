package com.simplecraft.nuvia

import android.os.CancellationSignal
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject

internal fun cloudEncode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

internal class CloudHttpFailure(val status: Int) : IOException("Cloud request failed ($status)") {
    val retryable get() = status == 408 || status == 429 || status >= 500
}

internal object CloudUrls {
    fun host(uri: URI): String {
        val host = uri.host?.lowercase(Locale.ROOT) ?: throw IOException("Cloud host unavailable")
        if (uri.scheme != "https" || uri.port !in setOf(-1, 443) || uri.userInfo != null || uri.fragment != null)
            throw IOException("Unsafe cloud transport URL")
        return host
    }

    fun exact(uri: URI, expected: String): URI = uri.also {
        if (host(it) != expected) throw IOException("Unexpected cloud API host")
    }

    fun googleUpload(uri: URI): URI = exact(uri, "www.googleapis.com").also {
        if (!it.path.startsWith("/upload/drive/")) throw IOException("Unexpected Drive session endpoint")
    }

    fun microsoftFile(uri: URI): URI = uri.also {
        val host = host(it)
        if (listOf("1drv.com", "sharepoint.com", "onedrive.com", "storage.live.com").none { suffix ->
                host == suffix || host.endsWith(".$suffix")
            }) throw IOException("Unexpected OneDrive transfer host")
    }
}

/** Redirects are handled by callers. Authorization headers never follow redirects. */
internal class CloudHttp(private val cancel: CancellationSignal, private val timeout: Int = 20_000) {
    private val active = AtomicReference<HttpURLConnection?>()

    init { cancel.setOnCancelListener { active.getAndSet(null)?.disconnect() } }

    fun <T> call(
        url: URI, method: String, bearer: String? = null, headers: Map<String, String> = emptyMap(),
        body: ByteArray? = null, count: Int = body?.size ?: 0, receive: (Response) -> T,
    ): T {
        cancel.throwIfCanceled()
        CloudUrls.host(url)
        val connection = url.toURL().openConnection() as HttpURLConnection
        active.set(connection)
        try {
            cancel.throwIfCanceled()
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = timeout
            connection.readTimeout = timeout
            connection.requestMethod = method
            connection.setRequestProperty("Accept-Encoding", "identity")
            if (bearer != null) connection.setRequestProperty("Authorization", "Bearer $bearer")
            for ((header, value) in headers) connection.setRequestProperty(header, value)
            if (body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(count)
                connection.outputStream.use { it.write(body, 0, count) }
            }
            return receive(Response(connection, connection.responseCode))
        } finally {
            active.compareAndSet(connection, null)
            connection.disconnect()
        }
    }

    class Response(private val connection: HttpURLConnection, val code: Int) {
        fun header(name: String): String? = connection.getHeaderField(name)
        fun success(vararg accepted: Int) {
            if (code !in accepted) throw CloudHttpFailure(code)
        }
        fun <T> stream(read: (InputStream) -> T): T = connection.inputStream.use(read)
        fun json(): JSONObject = stream { input ->
            val output = ByteArrayOutputStream()
            val block = ByteArray(4096)
            while (true) {
                val count = input.read(block)
                if (count < 0) break
                if (output.size() + count > 512 * 1024) throw IOException("Cloud metadata exceeds limit")
                output.write(block, 0, count)
            }
            JSONObject(String(output.toByteArray(), Charsets.UTF_8))
        }
    }
}

internal class GoogleBackupDrive(private val token: String, private val http: CloudHttp) : CloudDrive {
    override fun list(kind: CloudArchiveKind): List<CloudObject> {
        val query = cloudEncode("trashed=false and appProperties has { key='nuviaBackup' and value='${kind.extension}' }")
        var next: String? = null
        val result = mutableListOf<CloudObject>()
        repeat(10) {
            val suffix = next?.let { "&pageToken=${cloudEncode(it)}" }.orEmpty()
            val data = api("/files?q=$query&fields=nextPageToken,files($FIELDS)&pageSize=50&orderBy=createdTime%20desc$suffix")
            val files = data.getJSONArray("files")
            for (i in 0 until files.length()) {
                val item = parse(files.getJSONObject(i))
                if (kind.acceptsName(item.name)) result.add(item)
            }
            next = data.optString("nextPageToken").takeIf(String::isNotBlank) ?: return result
        }
        return result
    }

    override fun file(id: String): CloudObject = parse(api("/files/${cloudEncode(id)}?fields=$FIELDS"))

    override fun start(kind: CloudArchiveKind, size: Long): URI {
        val metadata = JSONObject().put("name", kind.remoteName()).put("mimeType", "application/octet-stream")
            .put("appProperties", JSONObject().put("nuviaBackup", kind.extension))
        return http.call(URI("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id"),
            "POST", token, mapOf("Content-Type" to "application/json; charset=UTF-8",
                "X-Upload-Content-Type" to "application/octet-stream", "X-Upload-Content-Length" to size.toString()),
            metadata.toString().toByteArray()) { response ->
            response.success(200, 201)
            CloudUrls.googleUpload(URI(response.header("Location") ?: throw IOException("Missing Drive session")))
        }
    }

    override fun upload(session: URI, offset: Long, size: Long, bytes: ByteArray, count: Int): CloudUploadAck =
        send(session, "bytes $offset-${offset + count - 1}/$size", bytes, count)

    override fun status(session: URI, size: Long): CloudUploadAck = send(session, "bytes */$size", ByteArray(0), 0)

    override fun cancel(session: URI) = Unit // Drive expires incomplete sessions. No completed object is deleted.

    override fun <T> read(item: CloudObject, offset: Long, consume: (CloudDownload) -> T): T =
        http.call(URI("$BASE/files/${cloudEncode(item.id)}?alt=media"), "GET", token,
            if (offset == 0L) emptyMap() else mapOf("Range" to "bytes=$offset-")) { response ->
            response.success(200, 206)
            response.stream { consume(CloudDownload(it, response.code, response.header("Content-Range"))) }
        }

    private fun send(session: URI, range: String, bytes: ByteArray, n: Int) =
        http.call(CloudUrls.googleUpload(session), "PUT", token,
            mapOf("Content-Range" to range, "Content-Type" to "application/octet-stream"), bytes, n) { response ->
            when (response.code) {
                308 -> CloudUploadAck.Offset(CloudRanges.googleOffset(response.header("Range")))
                200, 201 -> CloudUploadAck.Done(response.json().getString("id"))
                else -> throw CloudHttpFailure(response.code)
            }
        }

    private fun api(path: String): JSONObject = http.call(URI(BASE + path), "GET", token) {
        it.success(200)
        it.json()
    }

    private fun parse(json: JSONObject): CloudObject = CloudObject(
        json.getString("id"), json.getString("name"), json.getLong("size"), json.getString("version"),
        json.optString("sha256Checksum").takeIf(String::isNotBlank),
    )

    private companion object {
        const val BASE = "https://www.googleapis.com/drive/v3"
        const val FIELDS = "id,name,size,version,sha256Checksum"
    }
}

internal class MicrosoftBackupDrive(private val token: String, private val http: CloudHttp) : CloudDrive {
    override fun list(kind: CloudArchiveKind): List<CloudObject> {
        var url = URI("$BASE/special/approot/children?%24select=$FIELDS&%24top=50")
        val files = mutableListOf<CloudObject>()
        repeat(10) {
            val data = api(url)
            val entries = data.getJSONArray("value")
            for (i in 0 until entries.length()) {
                val item = entries.getJSONObject(i)
                if (item.has("file") && kind.acceptsName(item.getString("name"))) files.add(parse(item))
            }
            val next = data.optString("@odata.nextLink").takeIf(String::isNotBlank) ?: return files
            url = CloudUrls.exact(URI(next), "graph.microsoft.com")
            if (!url.path.startsWith("/v1.0/me/drive/")) throw IOException("Unexpected OneDrive page endpoint")
        }
        return files
    }

    override fun file(id: String): CloudObject =
        parse(api(URI("$BASE/items/${cloudEncode(id)}?%24select=$FIELDS")))

    override fun start(kind: CloudArchiveKind, size: Long): URI {
        val name = kind.remoteName()
        val body = JSONObject().put("item", JSONObject().put("@microsoft.graph.conflictBehavior", "fail")
            .put("name", name))
        return http.call(URI("$BASE/special/approot:/${cloudEncode(name)}:/createUploadSession"),
            "POST", token, mapOf("Content-Type" to "application/json"), body.toString().toByteArray()) { response ->
            response.success(200, 201)
            CloudUrls.microsoftFile(URI(response.json().getString("uploadUrl")))
        }
    }

    override fun upload(session: URI, offset: Long, size: Long, bytes: ByteArray, count: Int): CloudUploadAck =
        http.call(CloudUrls.microsoftFile(session), "PUT", headers = mapOf(
            "Content-Type" to "application/octet-stream", "Content-Range" to "bytes $offset-${offset + count - 1}/$size"),
            body = bytes, count = count) { response ->
            when (response.code) {
                202 -> CloudUploadAck.Offset(next(response.json()))
                200, 201 -> CloudUploadAck.Done(response.json().getString("id"))
                else -> throw CloudHttpFailure(response.code)
            }
        }

    override fun status(session: URI, size: Long): CloudUploadAck =
        http.call(CloudUrls.microsoftFile(session), "GET") {
            it.success(200)
            CloudUploadAck.Offset(next(it.json()))
        }

    override fun cancel(session: URI) {
        CloudHttp(CancellationSignal(), timeout = 3_000).call(CloudUrls.microsoftFile(session), "DELETE") {}
    }

    override fun <T> read(item: CloudObject, offset: Long, consume: (CloudDownload) -> T): T {
        val url = URI("$BASE/items/${cloudEncode(item.id)}/content")
        val headers = if (offset > 0) mapOf("Range" to "bytes=$offset-") else emptyMap()
        val direct = http.call(url, "GET", token, headers) { response ->
            when (response.code) {
                302 -> CloudUrls.microsoftFile(URI(response.header("Location") ?: throw IOException("Missing download URL"))) to null
                200, 206 -> null to response.stream { consume(CloudDownload(it, response.code, response.header("Content-Range"))) }
                else -> throw CloudHttpFailure(response.code)
            }
        }
        val redirected = direct.first
        if (redirected == null) {
            @Suppress("UNCHECKED_CAST")
            return direct.second as T
        }
        return http.call(redirected, "GET", headers = headers) { response ->
            response.success(200, 206)
            response.stream { consume(CloudDownload(it, response.code, response.header("Content-Range"))) }
        }
    }

    private fun next(json: JSONObject): Long {
        val ranges = json.getJSONArray("nextExpectedRanges")
        if (ranges.length() != 1) throw IOException("Unexpected OneDrive upload ranges")
        return CloudRanges.microsoftOffset(ranges.getString(0))
    }

    private fun api(url: URI): JSONObject = http.call(CloudUrls.exact(url, "graph.microsoft.com"), "GET", token) {
        it.success(200)
        it.json()
    }

    private fun parse(item: JSONObject) =
        CloudObject(item.getString("id"), item.getString("name"), item.getLong("size"), item.getString("eTag"))

    private companion object {
        const val BASE = "https://graph.microsoft.com/v1.0/me/drive"
        const val FIELDS = "id,name,size,eTag,file"
    }
}
