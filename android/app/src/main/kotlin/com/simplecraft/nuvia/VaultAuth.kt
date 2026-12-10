package com.simplecraft.nuvia

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal enum class SecurityDomain(val id: String) {
    PRIVATE_VAULT("vault"),
    APP_LOCK("app-lock");

    // Historical key label. Android Keystore isolates this alias by the app UID.
    val alias get() = "com.aylinlabs.nuvia.auth.$id.v1"
}

internal enum class VaultEntrance(val wire: String, val label: Int) {
    FOLDER("folder", R.string.vault_entrance_folder),
    HIDDEN("hidden", R.string.vault_entrance_hidden),
    BOTH("both", R.string.vault_entrance_both);
}

internal enum class VaultMethod(val label: Int, val digits: Int) {
    PIN6(R.string.credential_pin6, 6),
    PIN4(R.string.credential_pin4, 4),
    PATTERN(R.string.credential_pattern, 0);

    companion object {
        // Keep PIN6 in its original ordinal for existing encrypted credential records.
        val enrollmentMethods = listOf(PIN4, PATTERN)
    }

    fun accepts(secret: CharArray): Boolean {
        if (this != PATTERN) return secret.size == digits && secret.all { it in '0'..'9' }
        if (secret.size !in 4..9) return false
        val pattern = PatternDots()
        for (char in secret) {
            if (char !in '0'..'8') return false
            val before = pattern.size
            pattern.add(char - '0')
            if (pattern.size != before + 1) return false
        }
        return true
    }
}

internal class PatternDots {
    private val dots = IntArray(9)
    var size = 0
        private set

    operator fun get(index: Int) = dots[index]
    fun contains(dot: Int) = (0 until size).any { dots[it] == dot }

    fun add(dot: Int) {
        if (dot !in 0..8 || contains(dot)) return
        if (size > 0) {
            val from = dots[size - 1]
            val row = from / 3 + dot / 3
            val column = from % 3 + dot % 3
            if (row % 2 == 0 && column % 2 == 0) {
                val middle = row / 2 * 3 + column / 2
                if (!contains(middle)) dots[size++] = middle
            }
        }
        dots[size++] = dot
    }

    fun secret() = CharArray(size) { '0' + dots[it] }

    fun clear() {
        dots.fill(0)
        size = 0
    }
}

internal enum class VaultAutoLock(val label: Int, val millis: Long) {
    IMMEDIATE(R.string.vault_lock_now, 0),
    SECONDS_30(R.string.vault_lock_30_seconds, 30_000),
    MINUTE_1(R.string.vault_lock_one_minute, 60_000),
    MINUTES_5(R.string.vault_lock_five_minutes, 300_000);
}

internal data class VaultOptions(
    val entrance: VaultEntrance = VaultEntrance.FOLDER,
    val autoLock: VaultAutoLock = VaultAutoLock.IMMEDIATE,
    val hideTrail: Boolean = false,
    val protectScreens: Boolean = true
)

internal data class VaultClock(val boot: Int, val elapsed: Long)

internal data class VaultRetries(val failures: Int = 0, val boot: Int = 0, val until: Long = 0) {
    private fun delay(): Long = when (failures) {
        0, 1, 2 -> 0
        3 -> 5_000
        4 -> 15_000
        5 -> 30_000
        6 -> 60_000
        7 -> 120_000
        else -> 300_000
    }

    fun recordFailure(now: VaultClock): VaultRetries {
        val next = VaultRetries((failures + 1).coerceAtMost(MAX_FAILURES), now.boot)
        val wait = next.delay()
        return next.copy(until = if (wait == 0L) 0 else now.elapsed + wait)
    }

    fun current(now: VaultClock): VaultRetries {
        if (until == 0L) return this
        return when {
            boot != now.boot -> copy(boot = now.boot, until = now.elapsed + delay())
            now.elapsed >= until -> copy(until = 0)
            else -> this
        }
    }

    fun remaining(now: VaultClock) = (until - now.elapsed).coerceAtLeast(0)

    companion object { const val MAX_FAILURES = 20 }
}

/** In-memory authority for one domain. Epochs invalidate asynchronous results across lifecycle events. */
internal class VaultSession(private val domain: SecurityDomain = SecurityDomain.PRIVATE_VAULT) {
    internal class StorageAccess internal constructor(internal val issuer: VaultSession, internal val epoch: Long)

    @Synchronized
    fun storageAccess(expectedEpoch: Long = token()): StorageAccess {
        if (domain != SecurityDomain.PRIVATE_VAULT || !authorized(expectedEpoch)) throw VaultFailure(VaultFault.LOCKED)
        return StorageAccess(this, epoch)
    }

    /** Only short publication/copy steps hold the lifecycle monitor. Crypto and fsync run outside it. */
    @Synchronized
    fun <T> withStorageAccess(access: StorageAccess, action: () -> T): T {
        if (domain != SecurityDomain.PRIVATE_VAULT || access.issuer !== this || !authorized(access.epoch)) {
            throw VaultFailure(VaultFault.LOCKED)
        }
        return action()
    }

    private val readers = mutableSetOf<PrivateReader>()

    @Synchronized fun attach(reader: PrivateReader, access: StorageAccess) = withStorageAccess(access) {
        if (readers.size >= 8) {
            MemoryTelemetry.readerLimitReached()
            throw VaultFailure(VaultFault.BUSY)
        }
        readers.add(reader)
    }
    @Synchronized fun detach(reader: PrivateReader) { readers.remove(reader) }
    private fun invalidate() {
        epoch++
        val stale = readers.toList()
        readers.clear()
        stale.forEach { it.revoke() }
    }

    private var foreground = false
    private var unlocked = false
    private var deadline = 0L
    private var epoch = 0L

    @Synchronized
    fun resume(now: Long, deviceLocked: Boolean) {
        if (deviceLocked || (deadline != 0L && now >= deadline)) unlocked = false
        deadline = 0
        foreground = !deviceLocked
        invalidate()
    }

    @Synchronized
    fun pause() {
        foreground = false
        invalidate()
    }

    @Synchronized
    fun background(now: Long, policy: VaultAutoLock) {
        pause()
        if (!unlocked || policy == VaultAutoLock.IMMEDIATE) lock()
        else if (deadline == 0L) deadline = now + policy.millis
    }

    @Synchronized
    fun lock() {
        unlocked = false
        deadline = 0
        invalidate()
    }

    @Synchronized fun token() = epoch
    @Synchronized fun accepts(token: Long) = foreground && epoch == token
    @Synchronized fun authorized(token: Long) = unlocked && accepts(token)
    @Synchronized fun isUnlocked() = foreground && unlocked

    @Synchronized
    fun grant(token: Long): Boolean {
        val timing = VaultTiming.start()
        if (!accepts(token)) return false
        unlocked = true
        timing?.finish(VaultStage.SESSION_GRANT, domain)
        return true
    }
}

internal data class VaultCredential(val method: VaultMethod, val salt: ByteArray, val verifier: ByteArray)
internal data class VaultRecord(
    val credential: VaultCredential,
    val options: VaultOptions = VaultOptions(),
    val retries: VaultRetries = VaultRetries(),
    val enabled: Boolean = true,
    val biometric: ByteArray? = null,
    val recovery: ByteArray? = null
)

internal interface VaultRecords {
    fun read(): VaultRecord?
    fun write(record: VaultRecord)
}

internal class VaultDerivation(private val random: SecureRandom = SecureRandom()) {
    fun create(method: VaultMethod, secret: CharArray): VaultCredential {
        require(method.accepts(secret))
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        return VaultCredential(method, salt, derive(secret, salt))
    }

    fun matches(credential: VaultCredential, secret: CharArray): Boolean {
        if (!credential.method.accepts(secret)) return false
        val candidate = VaultTiming.measure(VaultStage.PBKDF2) { derive(secret, credential.salt) }
        return try {
            VaultTiming.measure(VaultStage.CREDENTIAL_COMPARE) { MessageDigest.isEqual(credential.verifier, candidate) }
        } finally {
            candidate.fill(0)
        }
    }

    private fun derive(secret: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret, salt, ITERATIONS, VERIFIER_BYTES * 8)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val SALT_BYTES = 16
        const val VERIFIER_BYTES = 32
        private const val ITERATIONS = 600_000
    }
}

internal data class VaultProfile(
    val method: VaultMethod? = null,
    val options: VaultOptions = VaultOptions(),
    val waitMillis: Long = 0,
    val enabled: Boolean = false,
    val biometrics: Boolean = false,
    val recovery: Boolean = false,
    val recoveryKeyInvalid: Boolean = false
)

internal enum class VaultOutcome { STATE, ACCEPTED, WRONG, WAIT, SAVED, RECOVERY_READY, LOCKED, UNAVAILABLE }
internal data class VaultReply(val outcome: VaultOutcome, val profile: VaultProfile, val challenge: BiometricChallenge? = null,
                               val backupAccess: VaultSession.StorageAccess? = null,
                               val recoveryGrant: RecoveryGrant? = null)

internal class RecoveryGrant internal constructor(internal val epoch: Long, internal val issuedAt: Long,
                                                  internal val salt: ByteArray)

/** The Android service serializes calls to an engine. It returns only public settings, never verifier data. */
internal class VaultEngine(
    private val records: VaultRecords,
    private val clock: () -> VaultClock,
    private val session: VaultSession,
    private val derive: VaultDerivation = VaultDerivation(),
    private val biometrics: BiometricKeys? = null
) {
    // The signed upgrade fixture uses this engine on both APK versions.
    constructor(records: VaultRecords, clock: () -> VaultClock, session: VaultSession,
                derive: VaultDerivation = VaultDerivation(), biometrics: BiometricKeys? = null,
                recoveryBiometrics: BiometricKeys) : this(records, clock, session, derive, biometrics) {
        this.recoveryBiometrics = recoveryBiometrics
    }

    private var recoveryBiometrics: BiometricKeys? = null
    private var verifiedToken: Long? = null
    private var freshAt = 0L
    private var pending: java.lang.ref.WeakReference<BiometricChallenge>? = null
    private var recoveryPrompt: java.lang.ref.WeakReference<BiometricChallenge>? = null
    private var recoveryStarted = 0L
    private var recoveryGrant: RecoveryGrant? = null
    private fun fresh(token: Long) = verifiedToken == token && clock().elapsed - freshAt in 0L..120_000L

    fun authorizeBackup(token: Long) = protected {
        val now = clock()
        val record = current(now)
        if (record == null || !record.enabled || record.retries.remaining(now) > 0 || !session.authorized(token))
            return@protected reply(VaultOutcome.LOCKED, record, now)
        val access = try { session.storageAccess(token) } catch (_: VaultFailure) { null }
        reply(if (access == null) VaultOutcome.LOCKED else VaultOutcome.ACCEPTED, record, now).copy(backupAccess = access)
    }

    fun beginBiometric(enroll: Boolean, token: Long): VaultReply = protected {
        val now = clock()
        val record = current(now)
        val state = reply(VaultOutcome.STATE, record, now)
        if (record == null || !session.accepts(token)) return@protected state
        val keys = biometrics ?: return@protected state
        pending = null
        cancelRecovery()
        if (!record.enabled || state.profile.waitMillis > 0) return@protected state
        if (enroll && (!fresh(token) || !session.authorized(token) || record.biometric != null)) return@protected state
        if (!enroll && record.biometric == null) return@protected state
        try {
            val challenge = VaultTiming.measure(VaultStage.BIOMETRIC_PREPARE) { keys.prepare(record, enroll, token) }
            pending = java.lang.ref.WeakReference(challenge)
            state.copy(challenge = challenge)
        } catch (_: Exception) { state }
    }

    fun finishBiometric(challenge: BiometricChallenge, cipher: javax.crypto.Cipher?, token: Long) = protected {
        val now = clock()
        val record = current(now)
        val expected = pending?.get()
        pending = null
        if (expected !== challenge || cipher !== challenge.cipher || token != challenge.epoch ||
            !session.accepts(token) || record == null || !record.enabled ||
            record.retries.remaining(now) > 0 ||
            (challenge.enroll && (!fresh(token) || !session.authorized(token)))) {
            return@protected reply(VaultOutcome.LOCKED, record, now)
        }
        val updated = try {
            VaultTiming.measure(VaultStage.BIOMETRIC_COMPLETE) {
                requireNotNull(biometrics).complete(record, challenge)
            }
        } catch (_: Exception) { return@protected reply(VaultOutcome.LOCKED, record, now) }
        if (!session.accepts(token)) return@protected reply(VaultOutcome.LOCKED, record, now)
        if (challenge.enroll) {
            verifiedToken = null
            records.write(updated)
        }
        reply(if (challenge.enroll) VaultOutcome.SAVED else VaultOutcome.ACCEPTED, updated, now)
    }

    private data class CombinedEnrollment(
        val token: Long,
        val original: VaultRecord,
        val staged: VaultRecord,
        val challenge: BiometricChallenge,
        val recoveryStep: Boolean,
    )

    private var combinedEnrollment: CombinedEnrollment? = null

    fun beginCombinedBiometrics(token: Long) = protected {
        pending = null
        cancelRecovery()
        val now = clock()
        val record = current(now)
        val state = reply(VaultOutcome.STATE, record, now)
        if (record == null || !record.enabled || !fresh(token) || !session.authorized(token) ||
            record.retries.remaining(now) > 0 || biometrics == null || recoveryBiometrics == null ||
            record.biometric != null && record.recovery != null) return@protected state
        val recoveryStep = record.biometric != null
        val keys = if (recoveryStep) requireNotNull(recoveryBiometrics) else biometrics
        val challenge = runCatching { keys.prepare(record, true, token) }.getOrNull()
            ?: return@protected state
        combinedEnrollment = CombinedEnrollment(token, record, record, challenge, recoveryStep)
        state.copy(challenge = challenge)
    }

    fun finishCombinedBiometrics(challenge: BiometricChallenge, cipher: javax.crypto.Cipher?, token: Long) = protected {
        val now = clock()
        val record = current(now)
        val enrollment = combinedEnrollment
        fun denied(): VaultReply {
            cancelCombinedBiometrics()
            return reply(VaultOutcome.LOCKED, record, now)
        }
        if (enrollment == null || enrollment.challenge !== challenge || cipher !== challenge.cipher ||
            enrollment.token != token || challenge.epoch != token || !session.authorized(token) || !fresh(token) ||
            record == null || !record.enabled || record.retries.remaining(now) > 0 ||
            !MessageDigest.isEqual(enrollment.original.credential.salt, record.credential.salt) ||
            !enrollment.original.biometric.contentEquals(record.biometric) ||
            !enrollment.original.recovery.contentEquals(record.recovery)) return@protected denied()
        val keys = if (enrollment.recoveryStep) recoveryBiometrics else biometrics
        val staged = runCatching { requireNotNull(keys).complete(enrollment.staged, challenge) }.getOrNull()
            ?: return@protected denied()
        if (!session.authorized(token)) return@protected denied()
        if (staged.recovery == null) {
            val next = runCatching { requireNotNull(recoveryBiometrics).prepare(staged, true, token) }.getOrNull()
                ?: return@protected denied()
            combinedEnrollment = enrollment.copy(staged = staged, challenge = next, recoveryStep = true)
            return@protected reply(VaultOutcome.STATE, record, now).copy(challenge = next)
        }
        // Publish both bindings in one record write. Existing bindings survive a cancelled prompt.
        combinedEnrollment = null
        verifiedToken = null
        val updated = record.copy(biometric = requireNotNull(staged.biometric), recovery = staged.recovery)
        records.write(updated)
        reply(VaultOutcome.SAVED, updated, now)
    }

    private fun cancelCombinedBiometrics() {
        val enrollment = combinedEnrollment ?: return
        combinedEnrollment = null
        if (enrollment.original.biometric == null) biometrics?.remove()
        if (enrollment.recoveryStep && enrollment.original.recovery == null) recoveryBiometrics?.remove()
    }

    fun cancelRecovery() {
        cancelCombinedBiometrics()
        recoveryPrompt = null
        recoveryGrant = null
    }

    fun beginRecovery(enroll: Boolean, token: Long) = protected {
        cancelRecovery()
        pending = null
        val now = clock()
        val record = current(now)
        val state = reply(VaultOutcome.STATE, record, now)
        val keys = recoveryBiometrics ?: return@protected state
        if (!session.accepts(token) || record == null || !record.enabled || record.retries.remaining(now) > 0 ||
            enroll != (record.recovery == null) ||
            (enroll && (!fresh(token) || !session.authorized(token)))) return@protected state
        val challenge = runCatching { keys.prepare(record, enroll, token) }.getOrNull() ?: return@protected state
        recoveryStarted = now.elapsed
        recoveryPrompt = java.lang.ref.WeakReference(challenge)
        state.copy(challenge = challenge)
    }

    fun finishRecovery(challenge: BiometricChallenge, cipher: javax.crypto.Cipher?, token: Long) = protected {
        val expected = recoveryPrompt?.get()
        recoveryPrompt = null
        val now = clock()
        val record = current(now)
        if (expected !== challenge || cipher !== challenge.cipher || token != challenge.epoch ||
            !session.accepts(token) || record == null || !record.enabled || record.retries.remaining(now) > 0 ||
            now.elapsed - recoveryStarted !in 0L..120_000L ||
            (challenge.enroll && (!fresh(token) || !session.authorized(token)))) {
            return@protected reply(VaultOutcome.LOCKED, record, now)
        }
        val authenticated = runCatching { requireNotNull(recoveryBiometrics).complete(record, challenge) }.getOrNull()
            ?: return@protected reply(VaultOutcome.LOCKED, record, now)
        if (!session.accepts(token)) return@protected reply(VaultOutcome.LOCKED, record, now)
        verifiedToken = null
        if (challenge.enroll) {
            records.write(authenticated)
            reply(VaultOutcome.SAVED, authenticated, now)
        } else {
            val grant = RecoveryGrant(token, now.elapsed, record.credential.salt.copyOf())
            recoveryGrant = grant
            reply(VaultOutcome.RECOVERY_READY, record, now).copy(recoveryGrant = grant)
        }
    }

    fun recoverCredential(grant: RecoveryGrant, method: VaultMethod, secret: CharArray, token: Long) = protected {
        val expected = recoveryGrant
        cancelRecovery()
        val now = clock()
        val record = current(now)
        fun allowed(): Boolean = expected === grant && token == grant.epoch && session.accepts(token) &&
            clock().elapsed - grant.issuedAt in 0L..120_000L && record?.enabled == true &&
            record.recovery != null && record.retries.remaining(clock()) == 0L &&
            MessageDigest.isEqual(grant.salt, record.credential.salt)
        if (!allowed() || record == null) return@protected reply(VaultOutcome.LOCKED, record, now)
        val credential = derive.create(method, secret)
        if (!allowed()) return@protected reply(VaultOutcome.LOCKED, record, clock())
        // AtomicFile is the commit point. The vault root and catalog are independent of this record.
        val replacement = record.copy(credential = credential, retries = VaultRetries(), biometric = null, recovery = null)
        records.write(replacement)
        verifiedToken = null
        biometrics?.remove()
        recoveryBiometrics?.remove()
        reply(VaultOutcome.SAVED, replacement, clock())
    }

    fun disableRecovery(token: Long) = protected {
        val now = clock()
        val record = current(now)
        if (record == null || !session.authorized(token) || !fresh(token) || record.retries.remaining(now) > 0)
            return@protected reply(VaultOutcome.LOCKED, record, now)
        cancelRecovery()
        verifiedToken = null
        val updated = record.copy(recovery = null)
        records.write(updated)
        recoveryBiometrics?.remove()
        reply(VaultOutcome.SAVED, updated, now)
    }

    fun disableBiometric(token: Long) = protected {
        val now = clock()
        val record = current(now)
        if (record == null || !session.authorized(token) || !fresh(token) || record.retries.remaining(now) > 0)
            return@protected reply(VaultOutcome.LOCKED, record, now)
        pending = null
        cancelRecovery()
        verifiedToken = null
        val updated = record.copy(biometric = null, recovery = null)
        records.write(updated)
        biometrics?.remove()
        recoveryBiometrics?.remove()
        reply(VaultOutcome.SAVED, updated, now)
    }

    fun status() = protected {
        val now = clock()
        reply(VaultOutcome.STATE, current(now), now)
    }

    fun verify(secret: CharArray, token: Long) = protected {
        val now = clock()
        val record = current(now)
        if (record == null || !session.accepts(token)) return@protected reply(VaultOutcome.LOCKED, record, now)
        if (record.retries.remaining(now) > 0) return@protected reply(VaultOutcome.WAIT, record, now)
        pending = null
        cancelRecovery()
        verifiedToken = null
        val matches = VaultTiming.measure(VaultStage.PIN_OR_PATTERN) { derive.matches(record.credential, secret) }
        val checkedAt = clock()
        val updated = record.copy(retries = if (matches) VaultRetries() else record.retries.recordFailure(checkedAt))
        // Incorrect attempts and a real retry reset remain durable, even after backgrounding.
        if (!matches || updated.retries != record.retries) {
            VaultTiming.measure(VaultStage.RETRY_WRITE) { records.write(updated) }
        }
        if (matches && session.accepts(token)) { verifiedToken = token; freshAt = checkedAt.elapsed }
        reply(if (matches) VaultOutcome.ACCEPTED else VaultOutcome.WRONG, updated, checkedAt)
    }

    fun setCredential(method: VaultMethod, secret: CharArray, token: Long) = protected {
        val now = clock()
        val previous = current(now)
        fun allowed() = if (previous == null) session.accepts(token)
            else session.authorized(token) && fresh(token) && previous.retries.remaining(clock()) == 0L
        if (!allowed()) return@protected reply(VaultOutcome.LOCKED, previous, now)
        pending = null
        cancelRecovery()
        val credential = derive.create(method, secret)
        if (!allowed()) return@protected reply(VaultOutcome.LOCKED, previous, now)
        verifiedToken = null
        val updated = VaultRecord(credential, previous?.options ?: VaultOptions(), enabled = previous?.enabled ?: true)
        records.write(updated)
        if (previous?.biometric != null) biometrics?.remove()
        if (previous?.recovery != null) recoveryBiometrics?.remove()
        reply(VaultOutcome.ACCEPTED, updated, now)
    }

    fun options(options: VaultOptions, token: Long) = protected {
        val now = clock()
        val record = current(now)
        if (record == null || !session.authorized(token) || !fresh(token) || record.retries.remaining(now) > 0)
            return@protected reply(VaultOutcome.LOCKED, record, now)
        verifiedToken = null
        val updated = record.copy(options = options)
        records.write(updated)
        reply(VaultOutcome.SAVED, updated, now)
    }

    fun appLockEnabled(enabled: Boolean, token: Long) = protected {
        val now = clock()
        val record = current(now)
        if (record == null || !session.authorized(token) || !fresh(token) || record.retries.remaining(now) > 0)
            return@protected reply(VaultOutcome.LOCKED, record, now)
        verifiedToken = null
        val updated = record.copy(enabled = enabled, biometric = record.biometric.takeIf { enabled },
            recovery = record.recovery.takeIf { enabled })
        pending = null
        records.write(updated)
        cancelRecovery()
        if (!enabled && record.biometric != null) biometrics?.remove()
        if (!enabled && record.recovery != null) recoveryBiometrics?.remove()
        reply(VaultOutcome.SAVED, updated, now)
    }

    private fun current(now: VaultClock): VaultRecord? {
        val original = VaultTiming.measure(VaultStage.CREDENTIAL_READ) { records.read() } ?: return null
        val retries = original.retries.current(now)
        if (retries == original.retries) return original
        return original.copy(retries = retries).also(records::write)
    }

    private fun reply(outcome: VaultOutcome, record: VaultRecord?, now: VaultClock) =
        VaultReply(outcome, VaultProfile(record?.credential?.method, record?.options ?: VaultOptions(),
            record?.retries?.remaining(now) ?: 0, record?.enabled == true, record?.biometric != null, record?.recovery != null,
            record?.recovery != null && outcome in recoveryStatusOutcomes &&
                recoveryBiometrics?.recoveryKeyInvalid(record) == true))

    private inline fun protected(block: () -> VaultReply): VaultReply = try {
        block()
    } catch (_: Exception) {
        session.lock()
        VaultReply(VaultOutcome.UNAVAILABLE, VaultProfile())
    }
}

private val recoveryStatusOutcomes = setOf(VaultOutcome.STATE, VaultOutcome.ACCEPTED, VaultOutcome.SAVED)
