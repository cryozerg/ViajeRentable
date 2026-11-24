package com.cryozerg.viajerentable.data

enum class EngineType(val label: String, val costFactor: Double) {
    GASOLINE("Gasolina", 1.0),
    DIESEL("Diésel", 0.9),
    HYBRID("Híbrido", 0.6),
    ELECTRIC("Eléctrico", 0.0);

    companion object {
        fun from(value: String): EngineType = entries.firstOrNull { it.name == value } ?: GASOLINE
    }
}

data class Vehicle(
    val brand: String = "",
    val model: String = "",
    val year: String = "",
    val engineType: EngineType = EngineType.GASOLINE,
    val octane: String = "",
    val kmPerLiter: Double = 10.0,
    val kmPerKwh: Double = 5.0,
    val costPerKwh: Double = DEFAULT_COST_PER_KWH,
    val fuelPricePerLiter: Double = DEFAULT_FUEL_PRICE_PER_LITER,
) {
    val displayName: String
        get() = listOf(brand, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Mi vehículo" }

    fun toMap(): Map<String, Any> = mapOf(
        "brand" to brand,
        "model" to model,
        "year" to year,
        "engineType" to engineType.name,
        "octane" to octane,
        "kmPerLiter" to kmPerLiter,
        "kmPerKwh" to kmPerKwh,
        "costPerKwh" to costPerKwh,
        "fuelPricePerLiter" to fuelPricePerLiter,
    )

    companion object {
        const val DEFAULT_FUEL_PRICE_PER_LITER = 1600.0
        const val DEFAULT_COST_PER_KWH = 180.0

        fun from(map: Map<String, Any?>): Vehicle = Vehicle(
            brand = map["brand"] as? String ?: "",
            model = map["model"] as? String ?: "",
            year = map["year"] as? String ?: "",
            engineType = EngineType.from(map["engineType"] as? String ?: ""),
            octane = map["octane"] as? String ?: "",
            kmPerLiter = (map["kmPerLiter"] as? Number)?.toDouble() ?: 10.0,
            kmPerKwh = (map["kmPerKwh"] as? Number)?.toDouble() ?: 5.0,
            costPerKwh = (map["costPerKwh"] as? Number)?.toDouble() ?: DEFAULT_COST_PER_KWH,
            fuelPricePerLiter = (map["fuelPricePerLiter"] as? Number)?.toDouble() ?: DEFAULT_FUEL_PRICE_PER_LITER,
        )
    }
}
