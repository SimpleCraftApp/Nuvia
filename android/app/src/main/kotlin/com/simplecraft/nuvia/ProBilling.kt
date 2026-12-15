package com.simplecraft.nuvia

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.lang.ref.WeakReference
import java.security.KeyStore
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

internal interface ProCheckoutGateway : ProGateway {
    fun launch(expectedPrice: String, activity: () -> Activity?, callback: (ProResult) -> Unit)
}

internal object NuviaPro {
    @Volatile private var instance: ProBilling? = null

    fun billing(context: Context): ProBilling {
        val app = context.applicationContext
        return instance ?: synchronized(this) {
            instance ?: ProBilling(app).also { instance = it }
        }
    }

    fun owned(): Boolean = instance?.state?.owned == true
}

internal class ProBilling(private val app: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val executor = ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy = true }
    private val key = ProReceiptVerifier.publicKey(BuildConfig.PLAY_BILLING_KEY)
    private val configured = BuildConfig.PLAY_BILLING_ENABLED && key != null
    @Volatile var state = ProState(ProPhase.Unavailable, false, null, configured)
        private set
    private val listeners = mutableSetOf<(ProState) -> Unit>()
    private var watching = false
    private var foreground = false
    private var returnFromCheckout = false
    private var paymentGeneration = 0
    private val gateway: ProCheckoutGateway = createProGateway(app, main, { executor.execute(it) }, ::onPurchaseUpdate)

    private fun onPurchaseUpdate(result: ProResult, records: List<ProRecord>) {
        paymentGeneration++
        entitlement.paymentUpdate(result, records)
    }
    private val entitlement: ProEntitlement = ProEntitlement(
        ProFileEvidence(app), ProReceiptVerifier(app.packageName, key), gateway, configured,
        ::validatedNetwork, SystemClock::elapsedRealtime,
        { delay, action -> executor.schedule({ action() }, delay, TimeUnit.MILLISECONDS) },
    ) { next ->
        val previous = state
        state = next
        if (previous.owned && !next.owned) {
            GalleryPreferences.clearSupporterAccent(app)
            LauncherIcons.reconcile(app)
        }
        if (previous != next) main.post { listeners.toList().forEach { it(state) } }
    }

    init {
        executor.execute {
            entitlement.load()
            LauncherIcons.reconcile(app)
        }
    }

    fun add(listener: (ProState) -> Unit) { listeners.add(listener) }
    fun remove(listener: (ProState) -> Unit) { listeners.remove(listener) }

    fun open() = executor.execute {
        if (!watching) {
            watching = true
            if (foreground && state.phase == ProPhase.Unavailable) entitlement.refresh()
        } else entitlement.refresh()
    }

    fun foreground(value: Boolean) = executor.execute {
        foreground = value
        if (!value && state.phase == ProPhase.Purchasing) returnFromCheckout = true
        if (configured) entitlement.foreground(value)
        if (value && returnFromCheckout) {
            returnFromCheckout = false
            val generation = paymentGeneration
            executor.schedule({
                if (generation == paymentGeneration && state.phase == ProPhase.Purchasing) {
                    entitlement.paymentUpdate(ProResult.Canceled, emptyList())
                    entitlement.refresh()
                }
            }, 1500L, TimeUnit.MILLISECONDS)
        }
    }

    fun restore() = executor.execute { if (foreground) entitlement.refresh(restore = true) }

    fun purchase(owner: MainActivity, expectedPrice: String?) {
        val weakOwner = WeakReference(owner)
        executor.execute {
            if (expectedPrice == null || state.price != expectedPrice || !entitlement.beginPayment()) return@execute
            paymentGeneration++
            gateway.launch(expectedPrice, { weakOwner.get()?.takeIf { it.canLaunchProCheckout() } }) { result ->
                if (result != ProResult.Ok) entitlement.paymentUpdate(result, emptyList())
            }
        }
    }

    private fun validatedNetwork(): Boolean {
        val manager = app.getSystemService(ConnectivityManager::class.java) ?: return false
        return manager.getNetworkCapabilities(manager.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }
}

private class ProFileEvidence(context: Context) : ProEvidence {
    private val file = AtomicFile(File(context.noBackupFilesDir, "nuvia-pro-receipt-v1"))
    private val alias = "nuvia-pro-evidence-v1"

    override fun read(): ProReceipt? = runCatching {
        val data = file.openRead().use { stream ->
            val bytes = ByteArray(32769)
            var count = 0
            while (count < bytes.size) {
                val read = stream.read(bytes, count, bytes.size - count)
                if (read < 0) break
                count += read
            }
            require(count <= 32768)
            JSONObject(String(bytes, 0, count, Charsets.UTF_8))
        }
        val bytes = Base64.getDecoder().decode(data.getString("evidence"))
        val tag = Base64.getDecoder().decode(data.getString("mac"))
        if (!MessageDigest.isEqual(tag, mac(bytes, create = false))) return null
        val evidence = JSONObject(bytes.toString(Charsets.UTF_8))
        ProReceipt(evidence.getString("json"), evidence.getString("signature"))
    }.getOrNull()

    override fun save(receipt: ProReceipt): Boolean = runCatching {
        val bytes = JSONObject().put("json", receipt.json).put("signature", receipt.signature)
            .toString().toByteArray(Charsets.UTF_8)
        val data = JSONObject().put("evidence", Base64.getEncoder().encodeToString(bytes))
            .put("mac", Base64.getEncoder().encodeToString(mac(bytes, create = true)))
            .toString().toByteArray(Charsets.UTF_8)
        val stream = file.startWrite()
        try {
            stream.write(data)
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
        // AtomicFile.finishWrite does not report every filesystem failure.
        read() == receipt
    }.getOrDefault(false)

    override fun clear(): Boolean = runCatching {
        file.delete()
        !file.baseFile.exists()
    }.getOrDefault(false)

    private fun mac(bytes: ByteArray, create: Boolean): ByteArray {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = store.getKey(alias, null) as? SecretKey ?: run {
            check(create)
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore").apply {
                init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
                    .setDigests(KeyProperties.DIGEST_SHA256).build())
            }.generateKey()
        }
        return Mac.getInstance("HmacSHA256").apply { init(key) }.doFinal(bytes)
    }
}
