package com.cryozerg.viajerentable.domain

import com.cryozerg.viajerentable.data.AppSettings

data class ParsedTrip(
    val distanceKm: Double?,
    val minutes: Double?,
    val fare: Double?,
    val reportedPerKm: Double?,
    val raw: String,
) {
    val isComplete: Boolean get() = distanceKm != null && fare != null
}

object TripParser {
    private val legPattern = Regex(
        """(\d{1,3})\s*min\s*[^\d\n]{0,8}\(\s*(\d+(?:[.,]\d+)?)\s*km\s*\)""",
        RegexOption.IGNORE_CASE,
    )
    private val estimatedPerKmPattern = Regex("""\$\s*([\d.,]+)\s*/\s*km""", RegexOption.IGNORE_CASE)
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
        val fare = findNumber(listOf(settings.fareRegex), text, fare = true, chooseMax = true)
            ?: findNumber(builtInFare, text, fare = true, chooseMax = true)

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

        return ParsedTrip(
            distanceKm = distanceKm?.takeIf { it > 0.0 },
            minutes = minutes?.takeIf { it > 0.0 },
            fare = fare,
            reportedPerKm = reportedPerKm?.takeIf { it > 0.0 },
            raw = text,
        )
    }

    private fun findNumber(patterns: List<String>, text: String, fare: Boolean, chooseMax: Boolean): Double? {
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
        return if (chooseMax) values.maxOrNull() else values.firstOrNull()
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
}
