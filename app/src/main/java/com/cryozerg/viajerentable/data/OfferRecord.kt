package com.cryozerg.viajerentable.data

import org.json.JSONObject

data class OfferRecord(
    val id: Long = System.currentTimeMillis(),
    val timestamp: Long = System.currentTimeMillis(),
    val source: String = "",
    val rawText: String = "",
    val distanceKm: Double = 0.0,
    val minutes: Double = 0.0,
    val fare: Double = 0.0,
    val fuelCost: Double = 0.0,
    val net: Double = 0.0,
    val netPerKm: Double = 0.0,
    val netPerHour: Double = 0.0,
    val verdict: Verdict = Verdict.UNKNOWN,
    val accepted: Boolean = false,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "timestamp" to timestamp,
        "source" to source,
        "rawText" to rawText,
        "distanceKm" to distanceKm,
        "minutes" to minutes,
        "fare" to fare,
        "fuelCost" to fuelCost,
        "net" to net,
        "netPerKm" to netPerKm,
        "netPerHour" to netPerHour,
        "verdict" to verdict.name,
        "accepted" to accepted,
    )

    companion object {
        fun from(map: Map<String, Any?>): OfferRecord = OfferRecord(
            id = (map["id"] as? Number)?.toLong() ?: 0L,
            timestamp = (map["timestamp"] as? Number)?.toLong() ?: 0L,
            source = map["source"] as? String ?: "",
            rawText = map["rawText"] as? String ?: "",
            distanceKm = (map["distanceKm"] as? Number)?.toDouble() ?: 0.0,
            minutes = (map["minutes"] as? Number)?.toDouble() ?: 0.0,
            fare = (map["fare"] as? Number)?.toDouble() ?: 0.0,
            fuelCost = (map["fuelCost"] as? Number)?.toDouble() ?: 0.0,
            net = (map["net"] as? Number)?.toDouble() ?: 0.0,
            netPerKm = (map["netPerKm"] as? Number)?.toDouble() ?: 0.0,
            netPerHour = (map["netPerHour"] as? Number)?.toDouble() ?: 0.0,
            verdict = runCatching { Verdict.valueOf(map["verdict"] as? String ?: "") }
                .getOrDefault(Verdict.UNKNOWN),
            accepted = map["accepted"] as? Boolean ?: false,
        )
    }
}

internal fun List<OfferRecord>.toJsonArray(): String {
    val array = org.json.JSONArray()
    forEach { array.put(JSONObject(it.toMap())) }
    return array.toString()
}

internal fun String.toOfferRecords(): List<OfferRecord> = runCatching {
    val array = org.json.JSONArray(this)
    (0 until array.length()).map { index ->
        val obj = array.getJSONObject(index)
        OfferRecord.from(obj.keys().asSequence().associateWith { obj.get(it) })
    }
}.getOrDefault(emptyList())
