package com.cryozerg.viajerentable

import com.cryozerg.viajerentable.data.AppSettings
import com.cryozerg.viajerentable.data.EngineType
import com.cryozerg.viajerentable.data.PlatformRate
import com.cryozerg.viajerentable.data.PlatformSettings
import com.cryozerg.viajerentable.data.RidePlatform
import com.cryozerg.viajerentable.data.Verdict
import com.cryozerg.viajerentable.data.Vehicle
import com.cryozerg.viajerentable.domain.FareAnalyzer
import com.cryozerg.viajerentable.domain.TripParser
import org.junit.Assert.assertEquals
import org.junit.Test

class FareAnalyzerTest {
    private val settings = AppSettings(
        baseProfitPerKm = 100.0,
        baseProfitPerHour = 1_000.0,
    )
    private val vehicle = Vehicle(kmPerLiter = 10.0)

    @Test
    fun profitableTripIsGood() {
        val result = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, vehicle, settings)

        assertEquals(1_600.0, result.fuelCost, 0.01)
        assertEquals(8_400.0, result.net, 0.01)
        assertEquals(Verdict.GOOD, result.verdict)
    }

    @Test
    fun slightlyBelowBaseIsFair() {
        val fairSettings = settings.copy(baseProfitPerKm = 1_200.0)
        val result = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, vehicle, fairSettings)

        assertEquals(1_000.0, result.reportedPerKm, 0.01)
        assertEquals(840.0, result.netPerKm, 0.01)
        assertEquals(Verdict.FAIR, result.verdict)
    }

    @Test
    fun farBelowBaseIsBad() {
        val strictSettings = settings.copy(baseProfitPerKm = 1_600.0)
        val result = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, vehicle, strictSettings)

        assertEquals(1_000.0, result.reportedPerKm, 0.01)
        assertEquals(Verdict.BAD, result.verdict)
    }

    @Test
    fun tripBelowBasePerHourIsBadWhenNoPerKmTarget() {
        val strictSettings = settings.copy(baseProfitPerKm = 0.0, baseProfitPerHour = 50_000.0)
        val result = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, vehicle, strictSettings)

        assertEquals(30_000.0, result.reportedPerHour, 0.01)
        assertEquals(Verdict.BAD, result.verdict)
    }

    @Test
    fun perKmTargetTakesPriorityOverPerHour() {
        val custom = settings.copy(baseProfitPerKm = 500.0, baseProfitPerHour = 50_000.0)
        val result = FareAnalyzer.analyze(10.0, 20.0, 5_570.0, vehicle, custom)

        assertEquals(557.0, result.reportedPerKm, 0.01)
        assertEquals(Verdict.GOOD, result.verdict)
    }

    @Test
    fun tripBelowCostIsBad() {
        val result = FareAnalyzer.analyze(10.0, 20.0, 100.0, vehicle, settings)

        assertEquals(-1_500.0, result.net, 0.01)
        assertEquals(Verdict.BAD, result.verdict)
    }

    @Test
    fun electricUsesDefaultKwhCost() {
        val electric = Vehicle(engineType = EngineType.ELECTRIC, kmPerKwh = 6.0)
        val result = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, electric, settings)

        assertEquals(300.0, result.fuelCost, 0.01)
        assertEquals(Verdict.GOOD, result.verdict)
    }

    @Test
    fun electricUsesConfiguredKwhCost() {
        val electric = Vehicle(engineType = EngineType.ELECTRIC, kmPerKwh = 6.0, costPerKwh = 250.0)
        val result = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, electric, settings)

        assertEquals(416.67, result.fuelCost, 0.01)
    }

    @Test
    fun gasolineUsesConfiguredFuelPrice() {
        val configured = vehicle.copy(fuelPricePerLiter = 2_000.0)
        val result = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, configured, settings)

        assertEquals(2_000.0, result.fuelCost, 0.01)
        assertEquals(8_000.0, result.net, 0.01)
    }

    @Test
    fun nonPositiveEnergyPriceFallsBackToDefault() {
        val electric = Vehicle(engineType = EngineType.ELECTRIC, kmPerKwh = 6.0, costPerKwh = 0.0)
        val result = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, electric, settings)

        assertEquals(300.0, result.fuelCost, 0.01)
    }

    @Test
    fun verdictUsesUberReportedPerKmInsteadOfNet() {
        val targetSettings = settings.copy(baseProfitPerKm = 350.0)
        val result = FareAnalyzer.analyze(
            distanceKm = 10.0,
            minutes = 20.0,
            fare = 3_270.0,
            vehicle = vehicle,
            settings = targetSettings,
            reportedPerKm = 327.0,
        )

        assertEquals(327.0, result.reportedPerKm, 0.01)
        assertEquals(167.0, result.netPerKm, 0.01)
        assertEquals(Verdict.FAIR, result.verdict)
    }

    @Test
    fun parserExtractsSpanishNotification() {
        val parsed = TripParser.parse(
            "Nuevo viaje: 8.5 km, 18 min. Tarifa \$ 4250",
            AppSettings(),
        )
        assertEquals(8.5, parsed.distanceKm ?: 0.0, 0.01)
        assertEquals(18.0, parsed.minutes ?: 0.0, 0.01)
        assertEquals(4250.0, parsed.fare ?: 0.0, 0.01)
    }

    @Test
    fun parserHandlesLatinAmericanThousands() {
        val parsed = TripParser.parse("Distancia 12 km - Pago \$ 12.500,50", AppSettings())
        assertEquals(12_500.5, parsed.fare ?: 0.0, 0.01)
    }

    @Test
    fun parserExtractsOfferTextFromScreen() {
        val screenText = """
            ${'$'}/km0 ${'$'}/h0
            0min - 0,0km - ${'$'}0
            ${'$'}2.307
            ${'$'}412/km est.
            4 min (1.7 km)
            9 min (3.9 km)
        """.trimIndent()
        val parsed = TripParser.parse(screenText, AppSettings())
        assertEquals(5.6, parsed.distanceKm ?: 0.0, 0.01)
        assertEquals(13.0, parsed.minutes ?: 0.0, 0.01)
        assertEquals(2_307.0, parsed.fare ?: 0.0, 0.01)
        assertEquals(412.0, parsed.reportedPerKm ?: 0.0, 0.01)
    }

    @Test
    fun parserSumsTripLegsInsteadOfTakingLongest() {
        val screenText = """
            ${'$'}/km0 ${'$'}/h0
            6min - 2,2km - ${'$'}1508
            ${'$'}1.508
            ${'$'}520/km est.
            2 min (0.7 km)
            6 min (2.2 km)
        """.trimIndent()
        val parsed = TripParser.parse(screenText, AppSettings())
        assertEquals(2.9, parsed.distanceKm ?: 0.0, 0.01)
        assertEquals(8.0, parsed.minutes ?: 0.0, 0.01)
        assertEquals(1_508.0, parsed.fare ?: 0.0, 0.01)
        assertEquals(520.0, parsed.reportedPerKm ?: 0.0, 0.01)
    }

    @Test
    fun vehicleMapRoundTripKeepsEnergyPrices() {
        val custom = vehicle.copy(costPerKwh = 210.0, fuelPricePerLiter = 1_900.0)

        val restored = Vehicle.from(custom.toMap())

        assertEquals(210.0, restored.costPerKwh, 0.01)
        assertEquals(1_900.0, restored.fuelPricePerLiter, 0.01)
    }

    @Test
    fun platformCommissionAndDiscountReduceRealVerdict() {
        val uber = PlatformRate(RidePlatform.UBER.id, commissionPct = 25.0, discountPct = 10.0)
        val strictSettings = settings.copy(baseProfitPerKm = 800.0)
        val noPlatform = FareAnalyzer.analyze(10.0, 20.0, 10_000.0, vehicle, strictSettings)
        val withPlatform = FareAnalyzer.analyze(
            distanceKm = 10.0,
            minutes = 20.0,
            fare = 10_000.0,
            vehicle = vehicle,
            settings = strictSettings,
            platform = uber,
            platformName = "Uber",
        )

        assertEquals(2_500.0, withPlatform.platformCommission, 0.01)
        assertEquals(1_000.0, withPlatform.platformDiscount, 0.01)
        assertEquals(6_500.0, withPlatform.payout, 0.01)
        assertEquals(4_900.0, withPlatform.net, 0.01)
        assertEquals(650.0, withPlatform.effectivePerKm, 0.01)
        assertEquals(Verdict.GOOD, noPlatform.verdict)
        assertEquals(Verdict.FAIR, withPlatform.verdict)
    }

    @Test
    fun countryPresetsAndPlatformSettingsRoundTrip() {
        val arg = PlatformSettings().withCountry(PlatformSettings.byCode("AR"))
        assertEquals("Argentina", arg.countryName)
        assertEquals("UBER", arg.selectedPlatformId)
        assertEquals(25.0, arg.activeRate()?.commissionPct ?: 0.0, 0.01)

        val updated = arg.copy(selectedPlatformId = "DIDI").withRate(PlatformRate("DIDI", 30.0, 5.0))
        val restored = PlatformSettings.fromJson(
            org.json.JSONObject(updated.toMap()).toString()
        )
        assertEquals("DIDI", restored.selectedPlatformId)
        assertEquals(30.0, restored.activeRate()?.commissionPct ?: 0.0, 0.01)
        assertEquals(5.0, restored.activeRate()?.discountPct ?: 0.0, 0.01)
    }

    @Test
    fun detectsAcceptedTripAndPaymentMethod() {
        val acceptedCash = TripParser.parse("Viaje en curso | Recoge al pasajero | 10 km 20 min | ${'$'}10000 | pago en efectivo", AppSettings())
        assertEquals(com.cryozerg.viajerentable.domain.TripStatus.ACCEPTED, acceptedCash.status)
        assertEquals("EFECTIVO", acceptedCash.paymentMethod)

        val completedCard = TripParser.parse("Viaje finalizado | Ganaste ${'$'}8500 | Tarjeta", AppSettings())
        assertEquals(com.cryozerg.viajerentable.domain.TripStatus.COMPLETED, completedCard.status)
        assertEquals("TARJETA", completedCard.paymentMethod)

        val offer = TripParser.parse("Oferta de viaje | 8 km 15 min | ${'$'}12000", AppSettings())
        assertEquals(com.cryozerg.viajerentable.domain.TripStatus.OFFER, offer.status)
        assertEquals("", offer.paymentMethod)
    }

    @Test
    fun acceptedTripBreakdownTracksCashAndCard() {
        val cash = com.cryozerg.viajerentable.data.OfferRecord(
            fare = 10_000.0,
            payout = 7_500.0,
            commission = 2_500.0,
            fuelCost = 1_600.0,
            tip = 500.0,
            paymentMethod = com.cryozerg.viajerentable.data.OfferRecord.PaymentMethod.CASH,
        )
        val card = cash.copy(paymentMethod = com.cryozerg.viajerentable.data.OfferRecord.PaymentMethod.CARD)

        assertEquals(2_500.0, cash.platformWithheld, 0.01)
        assertEquals(8_000.0, cash.grossReceived, 0.01)
        assertEquals(8_000.0, cash.cashReceived, 0.01)
        assertEquals(0.0, cash.cardReceived, 0.01)
        assertEquals(0.0, card.cashReceived, 0.01)
        assertEquals(8_000.0, card.cardReceived, 0.01)
    }
}
