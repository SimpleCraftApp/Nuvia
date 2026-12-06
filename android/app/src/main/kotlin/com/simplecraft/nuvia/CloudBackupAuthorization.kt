package com.simplecraft.nuvia

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

internal class MicrosoftCloudAttempt private constructor(
    val redirect: URI, val client: String, val verifier: String, val state: String,
    val expires: Long,
) {
    val url: URI get() {
        val challenge = BASE64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))
        val params = mapOf(
            "client_id" to client, "response_type" to "code", "redirect_uri" to redirect.toString(),
            "response_mode" to "query", "scope" to SCOPE, "state" to state, "code_challenge" to challenge,
            "code_challenge_method" to "S256", "prompt" to "select_account",
        )
        return URI("$AUTHORITY/authorize?" + form(params))
    }

    fun response(returned: URI, now: Long): Result<String>? {
        if (now > expires || returned.scheme != redirect.scheme || returned.host != redirect.host ||
            returned.port != redirect.port || returned.path != redirect.path || returned.userInfo != null ||
            returned.fragment != null || returned.rawQuery == null || returned.rawQuery.length > 8192) return null
        val values = mutableMapOf<String, String>()
        for (part in returned.rawQuery.split('&')) {
            val kv = part.split('=', limit = 2)
            if (kv.size != 2 || values.put(decode(kv[0]), decode(kv[1])) != null) return null
        }
        val received = values["state"] ?: return null
        if (!MessageDigest.isEqual(state.toByteArray(), received.toByteArray())) return null
        if ("error" in values) return Result.failure(CloudAuthorizationDeclined())
        val code = values["code"]?.takeIf { it.isNotBlank() && it.length <= 4096 } ?: return null
        return Result.success(code)
    }

    fun exchange(code: String, http: CloudHttp): String {
        val data = form(mapOf("grant_type" to "authorization_code", "client_id" to client,
            "code" to code, "redirect_uri" to redirect.toString(), "code_verifier" to verifier, "scope" to SCOPE))
        return http.call(URI("$AUTHORITY/token"), "POST", headers = mapOf(
            "Content-Type" to "application/x-www-form-urlencoded"), body = data.toByteArray()) { reply ->
            reply.success(200)
            val json = reply.json()
            require(json.getString("token_type").equals("Bearer", true))
            require(json.optString("scope").split(' ').any { it.substringAfterLast('/').equals(SCOPE_NAME, true) })
            json.getString("access_token").also(::validateCloudToken)
        }
    }

    companion object {
        const val SCOPE_NAME = "Files.ReadWrite.AppFolder"
        private const val SCOPE = "https://graph.microsoft.com/$SCOPE_NAME"
        private const val AUTHORITY = "https://login.microsoftonline.com/common/oauth2/v2.0"
        private val BASE64 = Base64.getUrlEncoder().withoutPadding()
        private val random = SecureRandom()

        fun start(client: String, redirect: URI, now: Long): MicrosoftCloudAttempt {
            require(UUID.fromString(client).toString().equals(client, true))
            require(redirect.scheme == "msauth" && redirect.host == BuildConfig.APPLICATION_ID)
            fun generate() = BASE64.encodeToString(ByteArray(32).also(random::nextBytes))
            return MicrosoftCloudAttempt(redirect, client, generate(), generate(), now + 5 * 60_000)
        }

        private fun decode(text: String): String = URLDecoder.decode(text, "UTF-8")
        private fun form(values: Map<String, String>) =
            values.entries.joinToString("&") { (key, value) -> "$key=${cloudEncode(value)}" }
    }
}

internal class CloudAuthorizationDeclined : java.io.IOException()

internal fun validateCloudToken(value: String) {
    require(value.length in 16..8192 && value.all { it.code in 33..126 })
}

internal fun Activity.microsoftCloudRedirect(): URI {
    val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = requireNotNull(info.signingInfo).apkContentsSigners.single()
    val digest = MessageDigest.getInstance("SHA-1").digest(signer.toByteArray())
    val signature = Base64.getEncoder().encodeToString(digest)
    return URI("msauth://$packageName/${cloudEncode(signature)}")
}

/** This process-only mailbox owns no media, account information or refresh token. */
internal object MicrosoftCloudCallback {
    private var pending: MicrosoftCloudAttempt? = null
    private var ready: Result<String>? = null

    @Synchronized fun register(attempt: MicrosoftCloudAttempt) { pending = attempt; ready = null }

    @Synchronized fun accept(uri: URI, now: Long): Boolean {
        val attempt = pending ?: return false
        val result = runCatching { attempt.response(uri, now) }.getOrNull() ?: return false
        pending = null
        ready = result
        return true
    }

    @Synchronized fun take(): Result<String>? = ready.also { ready = null }
    @Synchronized fun clear() { pending = null; ready = null }
}

/** Exported only for Microsoft's browser redirect. An active, matching state is required. */
class CloudBackupRedirectActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val incoming = intent.dataString?.takeIf { intent.action == Intent.ACTION_VIEW && it.length <= 10_000 }
        val accepted = incoming != null && runCatching {
            MicrosoftCloudCallback.accept(URI(incoming), android.os.SystemClock.elapsedRealtime())
        }.getOrDefault(false)
        if (accepted) startActivity(Intent(this, CloudBackupActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}

/** A bounded UI handoff, never an authorization to run an operation. */
internal class CloudHandoff {
    private var deadline: Long? = null
    fun begin(now: Long) { deadline = now + 5 * 60_000L }
    fun clear() { deadline = null }
    fun active(now: Long): Boolean = deadline?.let { now < it } == true
    fun expired(now: Long): Boolean = deadline?.let { now >= it } == true
}
