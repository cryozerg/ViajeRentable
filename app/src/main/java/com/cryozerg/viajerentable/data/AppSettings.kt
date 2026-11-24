package com.cryozerg.viajerentable.data

data class AppSettings(
    val baseProfitPerKm: Double = 0.0,
    val baseProfitPerHour: Double = 0.0,
    val distanceRegex: String = DEFAULT_DISTANCE_REGEX,
    val minutesRegex: String = DEFAULT_MINUTES_REGEX,
    val fareRegex: String = DEFAULT_FARE_REGEX,
    val overlayEnabled: Boolean = true,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "baseProfitPerKm" to baseProfitPerKm,
        "baseProfitPerHour" to baseProfitPerHour,
        "distanceRegex" to distanceRegex,
        "minutesRegex" to minutesRegex,
        "fareRegex" to fareRegex,
        "overlayEnabled" to overlayEnabled,
    )

    companion object {
        const val DEFAULT_DISTANCE_REGEX = """(\d+(?:[.,]\d+)?)\s*(?:km|kms|kil[oó]metros?)"""
        const val DEFAULT_MINUTES_REGEX = """(\d+)\s*(?:min|minutos?)"""
        const val DEFAULT_FARE_REGEX = """(?:\$|S/|€|USD)\s*([\d.,]+)"""

        fun from(map: Map<String, Any?>): AppSettings = AppSettings(
            baseProfitPerKm = (map["baseProfitPerKm"] as? Number)?.toDouble()
                ?: (map["targetNetPerKm"] as? Number)?.toDouble()
                ?: 0.0,
            baseProfitPerHour = (map["baseProfitPerHour"] as? Number)?.toDouble()
                ?: (map["minNetPerTrip"] as? Number)?.toDouble()
                ?: 0.0,
            distanceRegex = map["distanceRegex"] as? String ?: DEFAULT_DISTANCE_REGEX,
            minutesRegex = map["minutesRegex"] as? String ?: DEFAULT_MINUTES_REGEX,
            fareRegex = map["fareRegex"] as? String ?: DEFAULT_FARE_REGEX,
            overlayEnabled = map["overlayEnabled"] as? Boolean ?: true,
        )
    }
}
