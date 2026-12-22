package com.dedio.fretboardstudio.billing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Placeholder cutoff for grandfathering.
 *
 * TODO(PRIMA DEL RILASCIO): sostituire con la data/ora esatta (epoch millis) della release
 * con paywall. Finché resta 0 nessun utente riceve il Pro legacy: scelta deliberatamente
 * sicura, perché un cutoff sbagliato darebbe o toglierebbe l'accesso a utenti reali.
 */
const val LEGACY_PRO_CUTOFF_EPOCH_MILLIS: Long = 0L

enum class ProAccess {
    UNKNOWN,
    FREE,
    PRO_PURCHASED,
    PRO_LEGACY,
    PURCHASE_PENDING,
}

enum class ProOrigin { NONE, PURCHASED, LEGACY }

data class ProStatus(
    val access: ProAccess = ProAccess.UNKNOWN,
    val origin: ProOrigin = ProOrigin.NONE,
) {
    val isPro: Boolean get() = access == ProAccess.PRO_PURCHASED || access == ProAccess.PRO_LEGACY
    val isLegacy: Boolean get() = access == ProAccess.PRO_LEGACY
    val isPending: Boolean get() = access == ProAccess.PURCHASE_PENDING
}

/** Local cache only: Play purchases remain the source of truth when connectivity is available. */
data class EntitlementSnapshot(
    val legacyGranted: Boolean = false,
    val purchased: Boolean = false,
    val pending: Boolean = false,
    val purchaseToken: String? = null,
    val acknowledgedTokens: Set<String> = emptySet(),
)

interface EntitlementStorage {
    fun load(): EntitlementSnapshot
    fun save(snapshot: EntitlementSnapshot)
}

/** Read-only hook so tests can simulate firstInstallTime (including failures). */
fun interface LegacyInstallProvider {
    fun firstInstallTime(): Long?
}

class InMemoryEntitlementStorage(
    initial: EntitlementSnapshot = EntitlementSnapshot(),
) : EntitlementStorage {
    private var snapshot: EntitlementSnapshot = initial
    var saveCount: Int = 0
        private set

    override fun load(): EntitlementSnapshot = snapshot

    override fun save(snapshot: EntitlementSnapshot) {
        this.snapshot = snapshot
        saveCount++
    }
}

/**
 * Holds the Pro entitlement state. No Android framework types here so unit tests can drive
 * purchases, refunds, pending states and grandfathering directly.
 */
class EntitlementRepository(
    private val storage: EntitlementStorage,
    private val legacyInstallProvider: LegacyInstallProvider,
) {
    private var snapshot: EntitlementSnapshot = storage.load()
    private var initialized = false
    private val mutableStatus = MutableStateFlow(ProStatus())
    val status: StateFlow<ProStatus> = mutableStatus.asStateFlow()

    val currentSnapshot: EntitlementSnapshot get() = snapshot

    init {
        // Publish the local cache immediately, before Play is contacted on startup.
        publish()
    }

    /** Call once on startup. Cached Pro is published immediately; legacy is evaluated here. */
    fun initialize() {
        if (!snapshot.legacyGranted) {
            val firstInstallTime = legacyInstallProvider.firstInstallTime()
            if (firstInstallTime != null && firstInstallTime < LEGACY_PRO_CUTOFF_EPOCH_MILLIS) {
                snapshot = snapshot.copy(legacyGranted = true)
                storage.save(snapshot)
            }
        }
        initialized = true
        publish()
    }

    fun markPurchased(token: String) {
        snapshot = snapshot.copy(purchased = true, pending = false, purchaseToken = token)
        persistAndPublish()
    }

    /** PENDING never unlocks Pro. A legacy/purchased user keeps the higher status. */
    fun markPending() {
        if (snapshot.legacyGranted || snapshot.purchased) return
        snapshot = snapshot.copy(pending = true)
        persistAndPublish()
    }

    /** Empty query result: refund, revocation or account change turns purchased Pro off. */
    fun clearPurchased() {
        if (snapshot.legacyGranted) return
        snapshot = snapshot.copy(purchased = false, pending = false, purchaseToken = null)
        persistAndPublish()
    }

    fun isAcknowledgementRecorded(token: String): Boolean = token in snapshot.acknowledgedTokens

    /** Returns true only the first time; the caller uses this to avoid acknowledging twice. */
    fun recordAcknowledgement(token: String): Boolean {
        if (isAcknowledgementRecorded(token)) return false
        snapshot = snapshot.copy(acknowledgedTokens = snapshot.acknowledgedTokens + token)
        persistAndPublish()
        return true
    }

    private fun persistAndPublish() {
        storage.save(snapshot)
        publish()
    }

    private fun publish() {
        val published = when {
            snapshot.legacyGranted -> ProStatus(ProAccess.PRO_LEGACY, ProOrigin.LEGACY)
            snapshot.purchased -> ProStatus(ProAccess.PRO_PURCHASED, ProOrigin.PURCHASED)
            snapshot.pending -> ProStatus(ProAccess.PURCHASE_PENDING, ProOrigin.NONE)
            initialized -> ProStatus(ProAccess.FREE, ProOrigin.NONE)
            else -> ProStatus(ProAccess.UNKNOWN, ProOrigin.NONE)
        }
        mutableStatus.value = published
    }
}
