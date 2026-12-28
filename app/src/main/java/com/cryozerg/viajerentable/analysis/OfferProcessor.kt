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
    private var lastSignature = ""
    private var lastShownAt = 0L

    fun process(context: Context, text: String, source: String) {
        if (text.isBlank()) return
        val repository = AppRepository.get(context)
        repository.recordNotification(source, text.take(500))
        val settings = repository.settings
        val parsed = TripParser.parse(text, settings)
        val distance = parsed.distanceKm ?: 0.0
        val minutes = parsed.minutes ?: 0.0
        val fare = parsed.fare ?: 0.0
        if (distance <= 0.0 || fare <= 0.0) return

        val signature = "${text.trim().hashCode()}|$distance|$minutes|$fare"
        val now = SystemClock.elapsedRealtime()
        if (signature == lastSignature && now - lastShownAt < 2_000L) return
        lastSignature = signature
        lastShownAt = now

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
        repository.recordOffer(analysis, source, text.take(500))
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
