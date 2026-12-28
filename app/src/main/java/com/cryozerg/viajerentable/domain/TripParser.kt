package com.cryozerg.viajerentable.domain

import com.cryozerg.viajerentable.data.AppSettings

data class ParsedTrip(
    val distanceKm: Double?,
    val minutes: Double?,
    val fare: Double?,
    val reportedPerKm: Double?,
    val raw: String,
    val status: TripStatus = TripStatus.OFFER,
    val paymentMethod: String = "",
) {
    val isComplete: Boolean get() = distanceKm != null && fare != null
}

enum class TripStatus { OFFER, ACCEPTED, COMPLETED, CANCELED }

object TripParser {
    private val legPattern = Regex(
        """(\d{1,3})\s*min\s*[^\d\n]{0,8}\(\s*(\d+(?:[.,]\d+)?)\s*km\s*\)""",
        RegexOption.IGNORE_CASE,
    )
    private val estimatedPerKmPattern = Regex("""\$\s*([\d.,]+)\s*/\s*km""", RegexOption.IGNORE_CASE)

    private val acceptedPatterns = listOf(
        "viaje aceptado", "solicitud aceptada", "has aceptado", "aceptaste",
        "en camino al pasajero", "dirigete al punto", "dirígete al punto", "recoge al pasajero",
        "pasajero a bordo", "iniciar viaje", "viaje en curso",
        "llegaste al punto de recogida", "llegaste al punto", "pickup", "picking up", "trip started", "start trip",
        "ride accepted", "on the way to pickup", "navigate to pickup", "arrived at pickup",
        "corrida aceita", "a caminho do passageiro", "embarque", "viagem em andamento",
    )
    private val completedPatterns = listOf(
        "viaje finalizado", "viaje completado", "finalizar viaje", "completar viaje",
        "tarifa final", "recibiste", "ganaste", "ganancia de este viaje",
        "trip completed", "completed trip", "ride completed", "you earned",
        "viagem finalizada", "viagem concluida", "viagem concluída", "você recebeu",
        "dejar pasajero", "drop off", "dropoff", "trip ended",
        "recibo del viaje", "detalles del viaje",
    )
    private val canceledPatterns = listOf(
        "cancelado", "cancelada", "canceled", "cancelled", "cancelamento",
        "pasajero canceló", "usuario canceló", "viaje cancelado",
    )
    private val cashPatterns = listOf(
        "efectivo", "cash", "dinero en efectivo", "pago en efectivo", "en efectivo",
        "dinheiro", "espèces",
    )
    private val cardPatterns = listOf(
        "tarjeta", "card", "crédito", "credito", "débito", "debito",
        "visa", "mastercard", "amex", "pago con tarjeta", "digital",
        "cartão", "cartao",
    )
    private val builtInDistance = listOf(
        AppSettings.DEFAULT_DISTANCE_REGEX,
        """(?:distancia|recorrido)\s*(?:total)?\s*:?\s*(\d+(?:[.,]\d+)?)""",
    )
    private val builtInMinutes = listOf(
        AppSettings.DEFAULT_MINUTES_REGEX,
        """(?:tiempo|duraci[oó]n)\s*(?:total)?\s*:?\s*(\d{1,3})""",
    )
    private val builtInFare = listOf(
        AppSettings.DEFAULT_FARE_REGEX,
        """(?:pago|tarifa|ganancia|total|precio|valor|importe)\s*(?:es)?\s*:?\s*${'$'}?\s*([\d.,]+)""",
        """([\d.,]+)\s*(?:pesos|soles|reales|bolivianos|guaran[ií]es)""",
    )

    fun parse(text: String, settings: AppSettings): ParsedTrip {
        val legs = legPattern.findAll(text).mapNotNull { match ->
            val minutes = match.groupValues.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null
            val distance = normalizeNumber(match.groupValues[2], fare = false) ?: return@mapNotNull null
            minutes.takeIf { it > 0.0 && distance > 0.0 }?.let { it to distance }
        }.toList()

        var distanceKm = if (legs.isNotEmpty()) {
            legs.sumOf { it.second }
        } else {
            findNumber(listOf(settings.distanceRegex), text, fare = false, chooseMax = true)
                ?: findNumber(builtInDistance, text, fare = false, chooseMax = true)
        }

        val minutes = if (legs.isNotEmpty()) {
            legs.sumOf { it.first }
        } else {
            findNumber(listOf(settings.minutesRegex), text, fare = false, chooseMax = true)
                ?: findNumber(builtInMinutes, text, fare = false, chooseMax = true)
        }

        val reportedPerKm = estimatedPerKmPattern.findAll(text).mapNotNull { match ->
            normalizeNumber(match.groupValues[1], fare = true)
        }.maxOrNull()

        val fareCandidates = collectNumbers(listOf(settings.fareRegex), text, fare = true) +
            collectNumbers(builtInFare, text, fare = true)
        val fare = pickBestFare(
            candidates = fareCandidates.distinct(),
            distanceKm = distanceKm,
            minutes = minutes,
            reportedPerKm = reportedPerKm,
        )

        val impliedByFare = if (fare != null && reportedPerKm != null && reportedPerKm > 0.0) {
            fare / reportedPerKm
        } else {
            null
        }
        if (impliedByFare != null && impliedByFare > 0.0) {
            val current = distanceKm ?: 0.0
            if (current <= 0.0 || impliedByFare in (current * 0.65)..(current * 1.35)) {
                distanceKm = impliedByFare
            }
        }

        val status = detectStatus(text)
        val paymentMethod = detectPaymentMethod(text)
        return ParsedTrip(
            distanceKm = distanceKm?.takeIf { it > 0.0 },
            minutes = minutes?.takeIf { it > 0.0 },
            fare = fare,
            reportedPerKm = reportedPerKm?.takeIf { it > 0.0 },
            raw = text,
            status = status,
            paymentMethod = paymentMethod,
        )
    }

    private fun findNumber(patterns: List<String>, text: String, fare: Boolean, chooseMax: Boolean): Double? {
        val values = collectNumbers(patterns, text, fare)
        return if (chooseMax) values.maxOrNull() else values.firstOrNull()
    }

    private fun collectNumbers(patterns: List<String>, text: String, fare: Boolean): List<Double> {
        val values = mutableListOf<Double>()
        for (pattern in patterns) {
            runCatching {
                Regex(pattern, RegexOption.IGNORE_CASE).findAll(text).forEach { match ->
                    match.groupValues.getOrNull(1)
                        ?.let { normalizeNumber(it, fare) }
                        ?.takeIf { it > 0.0 }
                        ?.let { values.add(it) }
                }
            }
        }
        return values
    }

    /**
     * Elige la tarifa más plausible. Evita tomar totales acumulados del día (max ciego).
     * Prioriza consistencia con $/km reportado * distancia, luego el valor más razonable.
     */
    private fun pickBestFare(
        candidates: List<Double>,
        distanceKm: Double?,
        minutes: Double?,
        reportedPerKm: Double?,
    ): Double? {
        if (candidates.isEmpty()) return null
        val plausible = candidates.filter { it in 50.0..500_000.0 } // rango amplio multi-moneda
        val pool = (plausible.ifEmpty { candidates }).distinct()

        val expected = if (distanceKm != null && distanceKm > 0.0 && reportedPerKm != null && reportedPerKm > 0.0) {
            distanceKm * reportedPerKm
        } else null

        if (expected != null && expected > 0.0) {
            // La tarifa real suele ser cercana a $/km * km (puede incluir promos/ajustes).
            return pool.minByOrNull { kotlin.math.abs(it - expected) / expected }
        }

        // Sin referencia $/km: preferir el menor valor plausible (oferta individual, no acumulado).
        // Pero descartar valores muy pequeños que suelen ser minutos/km sueltos.
        val minPlausible = pool.filter { it >= 500.0 }.minOrNull()
        return minPlausible ?: pool.minOrNull()
    }

    private fun normalizeNumber(raw: String, fare: Boolean): Double? {
        val clean = raw.trim().replace(Regex("\\s+"), "")
        if (clean.isBlank()) return null
        val normalized = when {
            clean.contains('.') && clean.contains(',') -> clean.replace(".", "").replace(',', '.')
            fare && clean.contains('.') && clean.substringAfter('.').length == 3 && clean.indexOf('.') <= 3 ->
                clean.replace(".", "")
            fare && clean.contains(',') && clean.substringAfter(',').length == 3 && clean.indexOf(',') <= 3 ->
                clean.replace(",", "")
            else -> clean.replace(',', '.')
        }
        return normalized.toDoubleOrNull()
    }

    internal fun detectStatus(text: String): TripStatus {
        val lower = text.lowercase()
        if (canceledPatterns.any { lower.contains(it) }) return TripStatus.CANCELED
        if (completedPatterns.any { lower.contains(it) }) return TripStatus.COMPLETED
        if (acceptedPatterns.any { lower.contains(it) }) return TripStatus.ACCEPTED
        return TripStatus.OFFER
    }

    internal fun detectPaymentMethod(text: String): String {
        val lower = text.lowercase()
        val cash = cashPatterns.any { lower.contains(it) }
        val card = cardPatterns.any { lower.contains(it) }
        return when {
            cash && !card -> "EFECTIVO"
            card && !cash -> "TARJETA"
            cash && card -> "" // ambiguo
            else -> ""
        }
    }
}
