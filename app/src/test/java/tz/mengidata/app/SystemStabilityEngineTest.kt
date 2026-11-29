package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.currency.CurrencyExchangeService
import tz.mengidata.app.system.SystemStabilityEngine

class SystemStabilityEngineTest {

    @Test
    fun safeMoney_rejectsNanInfinityNegativeZeroAndOverflow() {
        assertEquals(0.0, SystemStabilityEngine.safeMoney(Double.NaN), 0.0)
        assertEquals(0.0, SystemStabilityEngine.safeMoney(Double.POSITIVE_INFINITY), 0.0)
        assertEquals(0.0, SystemStabilityEngine.safeMoney(Double.NEGATIVE_INFINITY), 0.0)
        assertEquals(0.0, SystemStabilityEngine.safeMoney(-5000.0), 0.0)
        assertEquals(0.0, SystemStabilityEngine.safeMoney(-0.0), 0.0)
        assertEquals(250.0, SystemStabilityEngine.safeMoney(Double.NaN, fallback = 250.0), 0.0)
        assertEquals(0.0, SystemStabilityEngine.safeMoney(Double.NaN, fallback = Double.NaN), 0.0)
        assertEquals(1_000_000_000_000_000.0, SystemStabilityEngine.safeMoney(9e18), 0.0)
        assertEquals(125_450.75, SystemStabilityEngine.safeMoney(125_450.75), 1e-6)
    }

    @Test
    fun safeFinite_preservesSignedNumbersAndRejectsCorruptValues() {
        assertEquals(0.0, SystemStabilityEngine.safeFinite(Double.NaN), 0.0)
        assertEquals(-42.5, SystemStabilityEngine.safeFinite(Double.POSITIVE_INFINITY, fallback = -42.5), 1e-6)
        assertEquals(-95_000.0, SystemStabilityEngine.safeFinite(-95_000.0), 1e-6)
        assertEquals(0.0, SystemStabilityEngine.safeFinite(-0.0), 0.0)
        assertEquals(1_000_000_000_000_000.0, SystemStabilityEngine.safeFinite(5e20), 0.0)
        assertEquals(-1_000_000_000_000_000.0, SystemStabilityEngine.safeFinite(-5e20), 0.0)
    }

    @Test
    fun safeQuantity_enforcesPositiveFiniteBounds() {
        assertEquals(1.0, SystemStabilityEngine.safeQuantity(0.0), 0.0)
        assertEquals(1.0, SystemStabilityEngine.safeQuantity(-3.0), 0.0)
        assertEquals(1.0, SystemStabilityEngine.safeQuantity(Double.NaN), 0.0)
        assertEquals(1.0, SystemStabilityEngine.safeQuantity(Double.POSITIVE_INFINITY), 0.0)
        assertEquals(2.5, SystemStabilityEngine.safeQuantity(0.0, fallback = 2.5), 1e-6)
        assertEquals(10_000_000.0, SystemStabilityEngine.safeQuantity(99_000_000.0), 0.0)
        assertEquals(4.25, SystemStabilityEngine.safeQuantity(4.25), 1e-6)
    }

    @Test
    fun safePercent_clampsToZeroThroughHundred() {
        assertEquals(0.0, SystemStabilityEngine.safePercent(-15.0), 0.0)
        assertEquals(100.0, SystemStabilityEngine.safePercent(145.0), 0.0)
        assertEquals(18.0, SystemStabilityEngine.safePercent(18.0), 1e-6)
        assertEquals(18.0, SystemStabilityEngine.safePercent(Double.NaN, fallback = 18.0), 1e-6)
        assertEquals(0.0, SystemStabilityEngine.safePercent(Double.POSITIVE_INFINITY), 0.0)
    }

    @Test
    fun safeJsonHelpers_handleNullJsonObjectGracefully() {
        assertEquals(0.0, SystemStabilityEngine.safeJsonMoney(null, "amount"), 0.0)
        assertEquals(500.0, SystemStabilityEngine.safeJsonMoney(null, "amount", fallback = 500.0), 0.0)
        assertEquals(1.0, SystemStabilityEngine.safeJsonQuantity(null, "qty"), 0.0)
        assertEquals(18.0, SystemStabilityEngine.safeJsonPercent(null, "vatRate", fallback = 18.0), 0.0)
    }

    @Test
    fun sanitizeIsoDate_normalizesTimestampsAndRejectsMalformedInput() {
        val fallback = "2026-11-29"
        assertEquals("2026-05-12", SystemStabilityEngine.sanitizeIsoDate("2026-05-12", fallback))
        assertEquals("2026-05-12", SystemStabilityEngine.sanitizeIsoDate("2026-05-12T10:30:00Z", fallback))
        assertEquals("2026-05-12", SystemStabilityEngine.sanitizeIsoDate("  2026-05-12 08:15  ", fallback))
        assertEquals(fallback, SystemStabilityEngine.sanitizeIsoDate("2026-13-01", fallback))
        assertEquals(fallback, SystemStabilityEngine.sanitizeIsoDate("2026-00-15", fallback))
        assertEquals(fallback, SystemStabilityEngine.sanitizeIsoDate("2026-05-32", fallback))
        assertEquals(fallback, SystemStabilityEngine.sanitizeIsoDate("not-a-date", fallback))
        assertEquals(fallback, SystemStabilityEngine.sanitizeIsoDate("", fallback))
        assertEquals(fallback, SystemStabilityEngine.sanitizeIsoDate(null, fallback))
    }

    @Test
    fun sanitizeOptionalIsoDate_returnsEmptyForBlankOrMalformedInput() {
        assertEquals("2026-11-20", SystemStabilityEngine.sanitizeOptionalIsoDate("2026-11-20T14:00:00"))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate(""))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate("   "))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate(null))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate("2026-99-99"))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate("invalid"))
    }

    @Test
    fun currencyExchangeService_rejectsCorruptRatesAndPreservesFiniteConversion() {
        assertNull(CurrencyExchangeService.parseRatesJson(""))
        assertNull(CurrencyExchangeService.parseRatesJson("{not-json"))
        assertNull(CurrencyExchangeService.parseRatesJson("""{"rates":{"USD":1.0,"TZS":-5}}"""))

        val corruptMap = mapOf(
            "USD" to Double.NaN,
            "TZS" to Double.POSITIVE_INFINITY,
            "EUR" to 0.0
        )
        val factor = CurrencyExchangeService.conversionFactor("TZS", "USD", corruptMap)
        assertTrue(factor.isFinite() && factor > 0.0)
    }
}
