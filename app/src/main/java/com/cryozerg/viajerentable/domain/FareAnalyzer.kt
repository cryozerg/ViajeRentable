package com.cryozerg.viajerentable.domain

import com.cryozerg.viajerentable.data.AppSettings
import com.cryozerg.viajerentable.data.EngineType
import com.cryozerg.viajerentable.data.Verdict
import com.cryozerg.viajerentable.data.Vehicle
import kotlin.math.max

data class Analysis(
    val distanceKm: Double,
    val minutes: Double,
    val fare: Double,
    val fuelCost: Double,
    val net: Double,
    val netPerKm: Double,
    val netPerHour: Double,
    val operatingCostPerKm: Double,
    val reportedPerKm: Double,
    val reportedPerHour: Double,
    val targetPerKm: Double,
    val targetPerHour: Double,
    val verdict: Verdict,
    val missingData: List<String>,
)

object FareAnalyzer {
    private const val FAIR_RATIO = 0.65

    fun analyze(
        distanceKm: Double,
        minutes: Double,
        fare: Double,
        vehicle: Vehicle,
        settings: AppSettings,
        reportedPerKm: Double? = null,
    ): Analysis {
        val missing = mutableListOf<String>()
        if (distanceKm <= 0.0) missing.add("distancia")
        if (fare <= 0.0) missing.add("tarifa")

        val effectiveKm = max(0.0, distanceKm)
        val kwhCost = vehicle.costPerKwh.takeIf { it > 0.0 } ?: Vehicle.DEFAULT_COST_PER_KWH
        val fuelPrice = vehicle.fuelPricePerLiter.takeIf { it > 0.0 } ?: Vehicle.DEFAULT_FUEL_PRICE_PER_LITER
        val fuelCost = when (vehicle.engineType) {
            EngineType.ELECTRIC ->
                effectiveKm / max(0.1, vehicle.kmPerKwh) * kwhCost
            else ->
                effectiveKm / max(0.1, vehicle.kmPerLiter) * fuelPrice * vehicle.engineType.costFactor
        }
        val net = max(0.0, fare) - fuelCost
        val netPerKm = if (distanceKm > 0.0) net / distanceKm else 0.0
        val netPerHour = if (minutes > 0.0) net / (minutes / 60.0) else 0.0
        val operatingCostPerKm = if (distanceKm > 0.0) fuelCost / distanceKm else 0.0

        val appPerKm = reportedPerKm?.takeIf { it > 0.0 }
            ?: if (distanceKm > 0.0) max(0.0, fare) / distanceKm else 0.0
        val appPerHour = if (minutes > 0.0) max(0.0, fare) / (minutes / 60.0) else 0.0

        val ratioKm = if (settings.baseProfitPerKm > 0.0) appPerKm / settings.baseProfitPerKm else Double.MAX_VALUE
        val ratioHour = if (settings.baseProfitPerHour > 0.0 && minutes > 0.0) {
            appPerHour / settings.baseProfitPerHour
        } else {
            Double.MAX_VALUE
        }
        val primaryRatio = when {
            settings.baseProfitPerKm > 0.0 -> ratioKm
            settings.baseProfitPerHour > 0.0 && minutes > 0.0 -> ratioHour
            else -> Double.MAX_VALUE
        }
        val verdict = when {
            missing.isNotEmpty() -> Verdict.UNKNOWN
            primaryRatio < FAIR_RATIO -> Verdict.BAD
            primaryRatio < 1.0 -> Verdict.FAIR
            else -> Verdict.GOOD
        }

        return Analysis(
            distanceKm = distanceKm,
            minutes = minutes,
            fare = fare,
            fuelCost = fuelCost,
            net = net,
            netPerKm = netPerKm,
            netPerHour = netPerHour,
            operatingCostPerKm = operatingCostPerKm,
            reportedPerKm = appPerKm,
            reportedPerHour = appPerHour,
            targetPerKm = settings.baseProfitPerKm,
            targetPerHour = settings.baseProfitPerHour,
            verdict = verdict,
            missingData = missing,
        )
    }
}
