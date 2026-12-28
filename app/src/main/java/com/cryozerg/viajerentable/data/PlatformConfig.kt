package com.cryozerg.viajerentable.data

import org.json.JSONObject

enum class RidePlatform(val id: String, val label: String) {
    UBER("UBER", "Uber"),
    DIDI("DIDI", "DiDi"),
    CABIFY("CABIFY", "Cabify"),
    INDRIVE("INDRIVE", "inDrive"),
    NINETY_NINE("99", "99"),
    BOLT("BOLT", "Bolt"),
    BEAT("BEAT", "Beat"),
    FREENOW("FREENOW", "FreeNow"),
    LYFT("LYFT", "Lyft"),
    OTHER("OTRA", "Otra"),
    ;

    companion object {
        fun byId(id: String): RidePlatform = entries.firstOrNull { it.id == id } ?: UBER
    }
}

data class PlatformRate(
    val platformId: String,
    val commissionPct: Double = 0.0,
    val discountPct: Double = 0.0,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "platformId" to platformId,
        "commissionPct" to commissionPct,
        "discountPct" to discountPct,
    )

    companion object {
        fun from(map: Map<String, Any?>): PlatformRate = PlatformRate(
            platformId = map["platformId"] as? String ?: RidePlatform.UBER.id,
            commissionPct = (map["commissionPct"] as? Number)?.toDouble() ?: 0.0,
            discountPct = (map["discountPct"] as? Number)?.toDouble() ?: 0.0,
        )
    }
}

data class CountryPreset(
    val code: String,
    val name: String,
    val currency: String,
    val defaultRates: List<PlatformRate>,
)

/** Precios orientativos editables: cada conductor debe confirmar los de su cuenta/ciudad. */
data class PlatformSettings(
    val countryCode: String = "",
    val countryName: String = "",
    val currency: String = "$",
    val selectedPlatformId: String = RidePlatform.UBER.id,
    val rates: List<PlatformRate> = emptyList(),
) {
    fun activeRate(): PlatformRate? = rates.firstOrNull { it.platformId == selectedPlatformId }
    fun activeLabel(): String = RidePlatform.byId(selectedPlatformId).label
    fun rateFor(platformId: String): PlatformRate? = rates.firstOrNull { it.platformId == platformId }

    fun withCountry(preset: CountryPreset): PlatformSettings = copy(
        countryCode = preset.code,
        countryName = preset.name,
        currency = preset.currency,
        rates = preset.defaultRates,
        selectedPlatformId = preset.defaultRates.firstOrNull()?.platformId ?: RidePlatform.UBER.id,
    )

    fun withRate(updated: PlatformRate): PlatformSettings = copy(
        rates = rates.map { if (it.platformId == updated.platformId) updated else it } +
            if (rates.any { it.platformId == updated.platformId }) emptyList() else listOf(updated),
    )

    fun toMap(): Map<String, Any> = mapOf(
        "countryCode" to countryCode,
        "countryName" to countryName,
        "currency" to currency,
        "selectedPlatformId" to selectedPlatformId,
        "rates" to rates.map { it.toMap() },
    )

    companion object {
        val COUNTRIES: List<CountryPreset> = listOf(
            CountryPreset("AR", "Argentina", "$", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 22.0, 0.0),
                PlatformRate("99", 15.0, 0.0),
                PlatformRate("CABIFY", 25.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("BEAT", 18.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("MX", "México", "$", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("BOLT", 20.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("CO", "Colombia", "$", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("BEAT", 15.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("CL", "Chile", "$", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("PE", "Perú", "S/", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("EC", "Ecuador", "$", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("UY", "Uruguay", "\$U", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("PY", "Paraguay", "₲", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("BO", "Bolivia", "Bs", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("BR", "Brasil", "R$", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("99", 15.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("ES", "España", "€", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("CABIFY", 25.0, 0.0),
                PlatformRate("BOLT", 20.0, 0.0),
                PlatformRate("FREENOW", 15.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("US", "Estados Unidos", "US$", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("LYFT", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
            CountryPreset("CUSTOM", "Otro país (personalizado)", "$", listOf(
                PlatformRate("UBER", 25.0, 0.0),
                PlatformRate("DIDI", 20.0, 0.0),
                PlatformRate("CABIFY", 20.0, 0.0),
                PlatformRate("INDRIVE", 0.0, 0.0),
                PlatformRate("OTRA", 0.0, 0.0),
            )),
        )

        fun byCode(code: String): CountryPreset = COUNTRIES.firstOrNull { it.code == code } ?: COUNTRIES.first()

        fun from(map: Map<String, Any?>): PlatformSettings {
            @Suppress("UNCHECKED_CAST")
            val rawRates = map["rates"] as? List<Map<String, Any?>> ?: emptyList()
            return PlatformSettings(
                countryCode = map["countryCode"] as? String ?: "",
                countryName = map["countryName"] as? String ?: "",
                currency = map["currency"] as? String ?: "$",
                selectedPlatformId = map["selectedPlatformId"] as? String ?: RidePlatform.UBER.id,
                rates = rawRates.map { PlatformRate.from(it) },
            )
        }

        fun fromJson(raw: String?): PlatformSettings = runCatching {
            val obj = JSONObject(raw.orEmpty())
            val ratesArray = obj.optJSONArray("rates")
            val parsedRates = (0 until (ratesArray?.length() ?: 0)).mapNotNull { index ->
                val rateObj = ratesArray?.optJSONObject(index) ?: return@mapNotNull null
                PlatformRate.from(rateObj.keys().asSequence().associateWith { rateObj.get(it) })
            }
            PlatformSettings(
                countryCode = obj.optString("countryCode", ""),
                countryName = obj.optString("countryName", ""),
                currency = obj.optString("currency", "$"),
                selectedPlatformId = obj.optString("selectedPlatformId", RidePlatform.UBER.id),
                rates = parsedRates,
            )
        }.getOrDefault(PlatformSettings())
    }
}
