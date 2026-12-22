package com.dedio.fretboardstudio.billing

import android.content.Context

/**
 * Manual wiring, same style as PresetRepository/SettingsRepository: no DI framework added.
 * Defaults are in-memory so previews and JVM tests never need Play Billing.
 */
object ProServices {
    private val testStorage = InMemoryEntitlementStorage()
    private val noLegacyInstall: LegacyInstallProvider = LegacyInstallProvider { null }

    var entitlement: EntitlementRepository = EntitlementRepository(testStorage, noLegacyInstall)
        private set

    var billing: BillingController = NoOpBillingController
        private set

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        entitlement = EntitlementRepository(
            storage = SharedPreferencesEntitlementStorage(context),
            legacyInstallProvider = AndroidLegacyInstallProvider(context),
        )
        val manager = BillingManager(context, entitlement)
        billing = manager
        // Cache first, then Play: no Pro flash for users who already own it.
        entitlement.initialize()
        manager.connect()
        initialized = true
    }

    fun onResume() {
        billing.refreshPurchases()
    }

    /** Test/preview hook: restores the harmless in-memory state. */
    fun resetForTests(
        storage: EntitlementStorage = InMemoryEntitlementStorage(),
        legacyInstallProvider: LegacyInstallProvider = noLegacyInstall,
        controller: BillingController = NoOpBillingController,
    ) {
        entitlement = EntitlementRepository(storage, legacyInstallProvider)
        billing = controller
        initialized = false
    }
}
