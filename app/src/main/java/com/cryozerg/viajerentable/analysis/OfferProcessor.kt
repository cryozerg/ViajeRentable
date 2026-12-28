package com.cryozerg.viajerentable.analysis

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.cryozerg.viajerentable.MainActivity
import com.cryozerg.viajerentable.domain.FareAnalyzer
import com.cryozerg.viajerentable.domain.TripParser
import com.cryozerg.viajerentable.overlay.OverlayController
import com.cryozerg.viajerentable.repository.AppRepository

object OfferProcessor {
    @Volatile private var lastSignature = ""
    @Volatile private var lastShownAt = 0L
    @Volatile private var lastRawHash = 0

    fun process(context: Context, text: String, source: String) {
        if (text.isBlank()) return
        val rawHash = text.hashCode()
        val now = SystemClock.elapsedRealtime()
        // Guard rápido: mismo texto en menos de 800 ms, saltar todo.
        if (rawHash == lastRawHash && now - lastShownAt < 800L) return

        val repository = AppRepository.get(context)
        val settings = repository.settings
        val parsed = TripParser.parse(text, settings)
        val distance = parsed.distanceKm ?: 0.0
        val minutes = parsed.minutes ?: 0.0
        val fare = parsed.fare ?: 0.0
        val isCompletionSignal = parsed.status == com.cryozerg.viajerentable.domain.TripStatus.ACCEPTED ||
            parsed.status == com.cryozerg.viajerentable.domain.TripStatus.COMPLETED
        // Para ofertas mostramos rápido apenas haya tarifa (aunque falte distancia).
        // Para señales de viaje aceptado/completado, basta la tarifa (o match pendiente).
        if (fare <= 0.0) {
            if (isCompletionSignal) {
                repository.autoAcceptLatestPending(parsed.paymentMethod, source, text.take(500))
            }
            return
        }

        val signature = "$distance|$minutes|$fare|${parsed.status}|${parsed.paymentMethod}"
        if (signature == lastSignature && now - lastShownAt < 1_200L) return
        lastSignature = signature
        lastRawHash = rawHash
        lastShownAt = now
        repository.recordNotification(source, text.take(500))

        val platformSettings = repository.platformSettings
        val analysis = FareAnalyzer.analyze(
            distanceKm = distance,
            minutes = minutes,
            fare = fare,
            vehicle = repository.vehicle,
            settings = settings,
            reportedPerKm = parsed.reportedPerKm,
            platform = platformSettings.activeRate(),
            platformName = platformSettings.activeLabel(),
        )

        when (parsed.status) {
            com.cryozerg.viajerentable.domain.TripStatus.CANCELED -> {
                return
            }
            com.cryozerg.viajerentable.domain.TripStatus.ACCEPTED,
            com.cryozerg.viajerentable.domain.TripStatus.COMPLETED -> {
                repository.latestOfferRecordId = 0L
                repository.recordOffer(analysis, source, text.take(500))
                repository.autoAcceptFromSignal(analysis, source, text.take(500), parsed.paymentMethod)
            }
            com.cryozerg.viajerentable.domain.TripStatus.OFFER -> {
                // Guardar en historial solo cuando la oferta tiene datos suficientes.
                if (distance > 0.0) {
                    repository.recordOffer(analysis, source, text.take(500))
                } else {
                    // Mostrar rápido (tarifa detectada) sin ensuciar historial.
                    repository.setLatestOfferPreview(analysis, source, text.take(500))
                }
            }
        }

        if (settings.overlayEnabled) {
            val today = repository.todaySummary()
            OverlayController.get(context).show(
                analysis = analysis,
                onOpen = {
                    val intent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    runCatching { context.startActivity(intent) }
                    OverlayController.get(context).hide()
                },
                onClose = { OverlayController.get(context).hide() },
                currency = platformSettings.currency,
                todayNet = today.netEarnings,
                todayTrips = today.tripCount,
            )
        }
    }
}
