package com.dedio.fretboardstudio.billing

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.edit

/** Dedicated preferences: never mixed with settings or chord presets. */
private const val PREFS_NAME = "fretboard_pro_prefs"
private const val KEY_LEGACY = "legacy_pro_granted"
private const val KEY_PURCHASED = "pro_purchased"
private const val KEY_PENDING = "pro_purchase_pending"
private const val KEY_TOKEN = "pro_purchase_token"
private const val KEY_ACKNOWLEDGED = "pro_acknowledged_tokens"

class SharedPreferencesEntitlementStorage(context: Context) : EntitlementStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): EntitlementSnapshot = try {
        EntitlementSnapshot(
            legacyGranted = prefs.getBoolean(KEY_LEGACY, false),
            purchased = prefs.getBoolean(KEY_PURCHASED, false),
            pending = prefs.getBoolean(KEY_PENDING, false),
            purchaseToken = prefs.getString(KEY_TOKEN, null),
            acknowledgedTokens = prefs.getStringSet(KEY_ACKNOWLEDGED, null) ?: emptySet(),
        )
    } catch (_: Exception) {
        EntitlementSnapshot()
    }

    override fun save(snapshot: EntitlementSnapshot) {
        try {
            prefs.edit {
                putBoolean(KEY_LEGACY, snapshot.legacyGranted)
                putBoolean(KEY_PURCHASED, snapshot.purchased)
                putBoolean(KEY_PENDING, snapshot.pending)
                putString(KEY_TOKEN, snapshot.purchaseToken)
                putStringSet(KEY_ACKNOWLEDGED, snapshot.acknowledgedTokens)
            }
        } catch (_: Exception) {
            // Cache failure must never crash the app: Play is queried again on resume.
        }
    }
}

class AndroidLegacyInstallProvider(context: Context) : LegacyInstallProvider {
    private val appContext = context.applicationContext

    override fun firstInstallTime(): Long? = try {
        val info = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        @Suppress("DEPRECATION")
        info.firstInstallTime
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: Exception) {
        null
    }
}
