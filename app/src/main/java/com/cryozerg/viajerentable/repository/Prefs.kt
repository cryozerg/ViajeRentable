package com.cryozerg.viajerentable.repository

import android.content.Context
import androidx.core.content.edit
import com.cryozerg.viajerentable.data.AppSettings
import com.cryozerg.viajerentable.data.OfferRecord
import com.cryozerg.viajerentable.data.PlatformSettings
import com.cryozerg.viajerentable.data.Vehicle
import com.cryozerg.viajerentable.data.toJsonArray
import com.cryozerg.viajerentable.data.toOfferRecords
import org.json.JSONObject

internal class Prefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("viaje_rentable", Context.MODE_PRIVATE)

    var vehicle: Vehicle
        get() = getObject("vehicle")?.let { Vehicle.from(it) } ?: Vehicle()
        set(value) = putObject("vehicle", value.toMap())

    var settings: AppSettings
        get() = getObject("settings")?.let { AppSettings.from(it) } ?: AppSettings()
        set(value) = putObject("settings", value.toMap())

    var platformSettings: PlatformSettings
        get() = PlatformSettings.fromJson(prefs.getString("platform_settings", null))
        set(value) = prefs.edit { putString("platform_settings", JSONObject(value.toMap()).toString()) }

    var offerHistory: List<OfferRecord>
        get() = prefs.getString("offer_history", null)?.toOfferRecords() ?: emptyList()
        set(value) = prefs.edit { putString("offer_history", value.take(HISTORY_LIMIT).toJsonArray()) }

    var accessibilityDisclosureAccepted: Boolean
        get() = prefs.getBoolean("accessibility_disclosure_accepted", false)
        set(value) = prefs.edit { putBoolean("accessibility_disclosure_accepted", value) }

    var lastNotificationPackage: String
        get() = prefs.getString("last_notification_package", "").orEmpty()
        set(value) = prefs.edit { putString("last_notification_package", value) }

    var lastNotificationText: String
        get() = prefs.getString("last_notification_text", "").orEmpty()
        set(value) = prefs.edit { putString("last_notification_text", value) }

    var notificationCount: Int
        get() = prefs.getInt("notification_count", 0)
        set(value) = prefs.edit { putInt("notification_count", value) }

    var ocrStatus: String
        get() = prefs.getString("ocr_status", "inactiva").orEmpty()
        set(value) = prefs.edit { putString("ocr_status", value) }

    var lastOcrText: String
        get() = prefs.getString("last_ocr_text", "").orEmpty()
        set(value) = prefs.edit { putString("last_ocr_text", value) }

    var ocrCount: Int
        get() = prefs.getInt("ocr_count", 0)
        set(value) = prefs.edit { putInt("ocr_count", value) }

    private fun getObject(key: String): Map<String, Any>? = prefs.getString(key, null)?.let { raw ->
        runCatching {
            val obj = JSONObject(raw)
            obj.keys().asSequence().associateWith { obj.get(it) }
        }.getOrNull()
    }

    private fun putObject(key: String, value: Map<String, Any>) {
        prefs.edit { putString(key, JSONObject(value).toString()) }
    }

    companion object {
        private const val HISTORY_LIMIT = 200
    }
}
