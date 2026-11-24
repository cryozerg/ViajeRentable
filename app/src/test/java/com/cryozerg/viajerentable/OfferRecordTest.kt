package com.cryozerg.viajerentable

import com.cryozerg.viajerentable.data.OfferRecord
import com.cryozerg.viajerentable.data.Verdict
import com.cryozerg.viajerentable.data.toJsonArray
import com.cryozerg.viajerentable.data.toOfferRecords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfferRecordTest {
    @Test
    fun jsonRoundTripKeepsVerdictAndAcceptedState() {
        val record = OfferRecord(
            id = 1L,
            timestamp = 2L,
            source = "com.ubercab",
            rawText = "8 km, \$5000",
            fare = 5_000.0,
            net = 4_200.0,
            verdict = Verdict.GOOD,
            accepted = true,
        )

        val restored = listOf(record).toJsonArray().toOfferRecords()

        assertEquals(1, restored.size)
        assertEquals(Verdict.GOOD, restored[0].verdict)
        assertTrue(restored[0].accepted)
        assertEquals(5_000.0, restored[0].fare, 0.01)
    }
}
