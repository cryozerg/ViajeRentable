package com.cryozerg.viajerentable.repository

import android.content.Context
import com.cryozerg.viajerentable.data.OfferRecord
import com.cryozerg.viajerentable.data.PlatformSettings
import com.cryozerg.viajerentable.domain.Analysis
import com.cryozerg.viajerentable.domain.FareAnalyzer
import com.cryozerg.viajerentable.domain.TripParser
import kotlinx.coroutines.flow.MutableSharedFlow
import java.util.Calendar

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
    @Volatile var latestOfferRecordId: Long = 0L
    @Volatile var lastOfferSource: String = ""
    @Volatile var lastOfferText: String = ""

    val offerHistory: List<OfferRecord> get() = prefs.offerHistory
    val totalEarnings: Double get() = prefs.offerHistory.filter { it.accepted }.sumOf { it.net }
    val acceptedCount: Int get() = prefs.offerHistory.count { it.accepted }

    var platformSettings: PlatformSettings
        get() = prefs.platformSettings
        set(value) { prefs.platformSettings = value }

    /** Viajes aceptados hoy ( medianoche local a ahora ), ordenados del más nuevo al más antiguo. */
    fun todayAccepted(): List<OfferRecord> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return prefs.offerHistory.filter { it.accepted && it.acceptedAt >= start }
    }

    fun todaySummary(): DaySummary {
        val records = todayAccepted()
        return DaySummary(
            tripCount = records.size,
            grossFare = records.sumOf { it.fare },
            withheldByApp = records.sumOf { it.platformWithheld },
            commission = records.sumOf { it.commission },
            discounts = records.sumOf { it.discount },
            payout = records.sumOf { it.payout },
            fuelCost = records.sumOf { it.fuelCost },
            tips = records.sumOf { it.tip },
            bonuses = records.sumOf { it.bonus },
            cashReceived = records.sumOf { it.cashReceived },
            cardReceived = records.sumOf { it.cardReceived },
            unknownReceived = records.filter { it.paymentMethod.isBlank() }.sumOf { it.grossReceived },
            netEarnings = records.sumOf { it.net },
            distanceKm = records.sumOf { it.distanceKm },
            minutes = records.sumOf { it.minutes },
        )
    }

    data class DaySummary(
        val tripCount: Int,
        val grossFare: Double,
        val withheldByApp: Double,
        val commission: Double,
        val discounts: Double,
        val payout: Double,
        val fuelCost: Double,
        val tips: Double,
        val bonuses: Double,
        val cashReceived: Double,
        val cardReceived: Double,
        val unknownReceived: Double,
        val netEarnings: Double,
        val distanceKm: Double,
        val minutes: Double,
    ) {
        val realPerKm: Double get() = if (distanceKm > 0.0) netEarnings / distanceKm else 0.0
        val realPerHour: Double get() = if (minutes > 0.0) netEarnings / (minutes / 60.0) else 0.0
    }

    /** Recalcula la última oferta detectada al cambiar de plataforma o de porcentajes, sin duplicar historial. */
    fun recomputeLatestOffer(): Analysis? {
        val text = lastOfferText
        if (text.isBlank()) return latestOfferValue
        val settings = prefs.settings
        val platformSettings = prefs.platformSettings
        val parsed = TripParser.parse(text, settings)
        val analysis = FareAnalyzer.analyze(
            distanceKm = parsed.distanceKm ?: 0.0,
            minutes = parsed.minutes ?: 0.0,
            fare = parsed.fare ?: 0.0,
            vehicle = prefs.vehicle,
            settings = settings,
            reportedPerKm = parsed.reportedPerKm,
            platform = platformSettings.activeRate(),
            platformName = platformSettings.activeLabel(),
        )
        latestOfferValue = analysis
        updates.tryEmit(Unit)
        return analysis
    }

    fun recordOffer(analysis: Analysis, source: String, rawText: String) {
        latestOfferValue = analysis
        lastOfferSource = source
        lastOfferText = rawText
        val now = System.currentTimeMillis()
        latestOfferRecordId = now
        addOfferRecord(
            OfferRecord(
                id = now, timestamp = now, source = source, rawText = rawText.take(500),
                distanceKm = analysis.distanceKm, minutes = analysis.minutes, fare = analysis.fare,
                fuelCost = analysis.fuelCost, net = analysis.net, netPerKm = analysis.netPerKm,
                netPerHour = analysis.netPerHour, verdict = analysis.verdict,
                platform = analysis.platformName,
                commission = analysis.platformCommission,
                discount = analysis.platformDiscount,
                payout = analysis.payout,
            )
        )
    }

    fun addOfferRecord(record: OfferRecord) {
        prefs.offerHistory = listOf(record) + prefs.offerHistory
        updates.tryEmit(Unit)
    }

    fun addAcceptedTrip(record: OfferRecord) {
        val accepted = record.copy(accepted = true, acceptedAt = System.currentTimeMillis())
        addOfferRecord(accepted)
    }

    /**
     * Marca automáticamente un viaje como aceptado/completado a partir de señales de accesibilidad.
     * Busca una oferta reciente compatible (misma tarifa aprox. dentro de 2 h) para no duplicar.
     */
    fun autoAcceptFromSignal(analysis: Analysis, source: String, rawText: String, paymentMethod: String) {
        val now = System.currentTimeMillis()
        val windowMs = 2L * 60L * 60L * 1000L
        val existing = prefs.offerHistory.firstOrNull { record ->
            !record.accepted &&
                now - record.timestamp <= windowMs &&
                faresMatch(record.fare, analysis.fare)
        }
        if (existing != null) {
            prefs.offerHistory = prefs.offerHistory.map { record ->
                if (record.id != existing.id) record else record.copy(
                    accepted = true,
                    acceptedAt = now,
                    source = if (source.isNotBlank()) source else record.source,
                    rawText = rawText.take(500),
                    paymentMethod = paymentMethod.ifBlank { record.paymentMethod },
                    platform = analysis.platformName.ifBlank { record.platform },
                    commission = if (analysis.platformCommission > 0.0) analysis.platformCommission else record.commission,
                    discount = if (analysis.platformDiscount > 0.0) analysis.platformDiscount else record.discount,
                    payout = if (analysis.payout > 0.0) analysis.payout else record.payout,
                    net = if (analysis.payout > 0.0) analysis.payout + record.tip + record.bonus - analysis.fuelCost else record.net,
                    fuelCost = if (analysis.fuelCost > 0.0) analysis.fuelCost else record.fuelCost,
                    fare = if (analysis.fare > 0.0) analysis.fare else record.fare,
                    distanceKm = if (analysis.distanceKm > 0.0) analysis.distanceKm else record.distanceKm,
                    minutes = if (analysis.minutes > 0.0) analysis.minutes else record.minutes,
                    netPerKm = if (analysis.netPerKm != 0.0) analysis.netPerKm else record.netPerKm,
                    netPerHour = if (analysis.netPerHour != 0.0) analysis.netPerHour else record.netPerHour,
                    verdict = analysis.verdict,
                )
            }
            updates.tryEmit(Unit)
            return
        }

        // Evitar duplicado si ya existe un viaje aceptado igual reciente
        val alreadyAccepted = prefs.offerHistory.any { record ->
            record.accepted && now - (record.acceptedAt.takeIf { it > 0 } ?: record.timestamp) <= windowMs &&
                faresMatch(record.fare, analysis.fare) && record.paymentMethod == paymentMethod.ifBlank { record.paymentMethod }
        }
        if (alreadyAccepted) return

        val record = OfferRecord(
            id = now,
            timestamp = now,
            source = source,
            rawText = rawText.take(500),
            distanceKm = analysis.distanceKm,
            minutes = analysis.minutes,
            fare = analysis.fare,
            fuelCost = analysis.fuelCost,
            net = analysis.net,
            netPerKm = analysis.netPerKm,
            netPerHour = analysis.netPerHour,
            verdict = analysis.verdict,
            accepted = true,
            platform = analysis.platformName,
            commission = analysis.platformCommission,
            discount = analysis.platformDiscount,
            payout = analysis.payout,
            paymentMethod = paymentMethod,
            acceptedAt = now,
        )
        addOfferRecord(record)
    }

    /**
     * Cuando llega una señal de "aceptado/en curso" sin tarifa legible, marca la oferta pendiente
     * más reciente (últimos 30 min) como aceptada automáticamente.
     */
    fun autoAcceptLatestPending(paymentMethod: String, source: String, rawText: String) {
        val now = System.currentTimeMillis()
        val windowMs = 30L * 60L * 1000L
        val pending = prefs.offerHistory.firstOrNull { !it.accepted && now - it.timestamp <= windowMs } ?: return
        prefs.offerHistory = prefs.offerHistory.map { record ->
            if (record.id != pending.id) record else record.copy(
                accepted = true,
                acceptedAt = now,
                paymentMethod = paymentMethod.ifBlank { record.paymentMethod },
                source = if (source.isNotBlank()) source else record.source,
                rawText = rawText.take(500),
            )
        }
        updates.tryEmit(Unit)
    }

    private fun faresMatch(a: Double, b: Double): Boolean {
        if (a <= 0.0 || b <= 0.0) return false
        val diff = kotlin.math.abs(a - b)
        return diff <= 1.0 || diff / maxOf(a, b) <= 0.05
    }

    fun acceptTrip(id: Long, paymentMethod: String, tip: Double = 0.0, bonus: Double = 0.0) {
        prefs.offerHistory = prefs.offerHistory.map { record ->
            if (record.id != id) record else {
                val payout = if (record.payout > 0.0) record.payout else record.fare
                record.copy(
                    accepted = true,
                    acceptedAt = System.currentTimeMillis(),
                    paymentMethod = paymentMethod,
                    tip = tip,
                    bonus = bonus,
                    payout = payout,
                    net = payout + tip + bonus - record.fuelCost,
                )
            }
        }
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

    /** Vista previa rápida (ej. solo tarifa) sin crear registro en historial. */
    fun setLatestOfferPreview(analysis: Analysis, source: String, rawText: String) {
        latestOfferValue = analysis
        lastOfferSource = source
        lastOfferText = rawText
        updates.tryEmit(Unit)
    }

    var vehicle: com.cryozerg.viajerentable.data.Vehicle
        get() = prefs.vehicle
        set(value) { prefs.vehicle = value }

    var settings: com.cryozerg.viajerentable.data.AppSettings
        get() = prefs.settings
        set(value) { prefs.settings = value }

    suspend fun loadProfile() { /* local-only */ }
    suspend fun saveVehicle(value: com.cryozerg.viajerentable.data.Vehicle) { prefs.vehicle = value }
    suspend fun saveSettings(value: com.cryozerg.viajerentable.data.AppSettings) { prefs.settings = value }

    companion object {
        @Volatile private var instance: AppRepository? = null
        fun get(context: Context): AppRepository = instance ?: synchronized(this) {
            instance ?: AppRepository(context.applicationContext).also { instance = it }
        }
    }
}
