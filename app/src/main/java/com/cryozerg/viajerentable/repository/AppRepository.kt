package com.cryozerg.viajerentable.repository

import android.content.Context
import com.cryozerg.viajerentable.data.AppSettings
import com.cryozerg.viajerentable.data.OfferRecord
import com.cryozerg.viajerentable.data.Vehicle
import com.cryozerg.viajerentable.domain.Analysis
import kotlinx.coroutines.flow.MutableSharedFlow

class AppRepository private constructor(context: Context) {
    private val prefs = Prefs(context)

    var accessibilityDisclosureAccepted: Boolean
        get() = prefs.accessibilityDisclosureAccepted
        set(value) { prefs.accessibilityDisclosureAccepted = value }

    val updates = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val lastNotificationPackage: String get() = prefs.lastNotificationPackage
    val lastNotificationText: String get() = prefs.lastNotificationText
    val notificationCount: Int get() = prefs.notificationCount
    val ocrStatus: String get() = prefs.ocrStatus
    val lastOcrText: String get() = prefs.lastOcrText
    val ocrCount: Int get() = prefs.ocrCount
    @Volatile var listenerConnected: Boolean = false
    @Volatile var accessibilityConnected: Boolean = false
    @Volatile private var latestOfferValue: Analysis? = null
    val latestOffer: Analysis? get() = latestOfferValue
    @Volatile var lastOfferSource: String = ""
    @Volatile var lastOfferText: String = ""

    val offerHistory: List<OfferRecord> get() = prefs.offerHistory
    val totalEarnings: Double get() = prefs.offerHistory.filter { it.accepted }.sumOf { it.net }
    val acceptedCount: Int get() = prefs.offerHistory.count { it.accepted }

    fun recordOffer(analysis: Analysis, source: String, rawText: String) {
        latestOfferValue = analysis
        lastOfferSource = source
        lastOfferText = rawText
        val now = System.currentTimeMillis()
        addOfferRecord(
            OfferRecord(
                id = now, timestamp = now, source = source, rawText = rawText.take(500),
                distanceKm = analysis.distanceKm, minutes = analysis.minutes, fare = analysis.fare,
                fuelCost = analysis.fuelCost, net = analysis.net, netPerKm = analysis.netPerKm,
                netPerHour = analysis.netPerHour, verdict = analysis.verdict,
            )
        )
    }

    fun addOfferRecord(record: OfferRecord) {
        prefs.offerHistory = listOf(record) + prefs.offerHistory
        updates.tryEmit(Unit)
    }

    fun setOfferAccepted(id: Long, accepted: Boolean) {
        prefs.offerHistory = prefs.offerHistory.map { if (it.id == id) it.copy(accepted = accepted) else it }
        updates.tryEmit(Unit)
    }

    fun clearOfferHistory() {
        prefs.offerHistory = emptyList()
        updates.tryEmit(Unit)
    }

    fun recordOcr(status: String, text: String = "") {
        prefs.ocrStatus = status
        if (text.isNotBlank()) {
            prefs.lastOcrText = text
            prefs.ocrCount = prefs.ocrCount + 1
        }
        updates.tryEmit(Unit)
    }

    fun recordNotification(packageName: String, text: String) {
        prefs.lastNotificationPackage = packageName
        prefs.lastNotificationText = text
        prefs.notificationCount = prefs.notificationCount + 1
        updates.tryEmit(Unit)
    }

    var vehicle: Vehicle
        get() = prefs.vehicle
        set(value) { prefs.vehicle = value }

    var settings: AppSettings
        get() = prefs.settings
        set(value) { prefs.settings = value }

    suspend fun loadProfile() { /* local-only */ }
    suspend fun saveVehicle(value: Vehicle) { prefs.vehicle = value }
    suspend fun saveSettings(value: AppSettings) { prefs.settings = value }

    companion object {
        @Volatile private var instance: AppRepository? = null
        fun get(context: Context): AppRepository = instance ?: synchronized(this) {
            instance ?: AppRepository(context.applicationContext).also { instance = it }
        }
    }
}
