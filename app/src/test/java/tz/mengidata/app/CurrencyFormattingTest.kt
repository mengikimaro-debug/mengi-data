package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.currency.CurrencyExchangeService
import tz.mengidata.app.i18n.FormatUtils

class CurrencyFormattingTest {

    @Test
    fun supportedCurrenciesContainOnlyTanzanianShilling() {
        val codes = FormatUtils.supportedCurrencies.map { it.code }
        assertEquals(listOf("TZS"), codes)

        val intlCodes = FormatUtils.internationalCurrencies.map { it.code }
        assertTrue(intlCodes.isEmpty())

        val tzs = FormatUtils.findCurrency("TZS")
        assertFalse(tzs.isInternational)
        assertEquals("TSh (TZ)", tzs.symbol)
        assertEquals("TZS", FormatUtils.findCurrency("USD").code)
    }

    @Test
    fun normalizeCurrencyCodeAlwaysResolvesToTzs() {
        assertEquals("TZS", FormatUtils.normalizeCurrencyCode("TZS"))
        assertEquals("TZS", FormatUtils.normalizeCurrencyCode(" tzs "))
        assertEquals("TZS", FormatUtils.normalizeCurrencyCode(" usd "))
        assertEquals("TZS", FormatUtils.normalizeCurrencyCode("eur"))
        assertEquals("TZS", FormatUtils.normalizeCurrencyCode("GBP"))
        assertEquals("TZS", FormatUtils.normalizeCurrencyCode(""))
        assertEquals("TZS", FormatUtils.normalizeCurrencyCode("UNKNOWN"))
    }

    @Test
    fun formatMoneyPreservesWholeTzsCleanly() {
        assertEquals("TZS 50,000", FormatUtils.formatMoney(50000.0, "TZS"))
        assertEquals("-TZS 12,500", FormatUtils.formatMoney(-12500.0, "TZS"))
        assertEquals("TZS 0", FormatUtils.formatMoney(-0.0, "TZS"))
    }

    @Test
    fun formatCompactMoneyUsesTzsCleanly() {
        assertEquals("TZS 2.5M", FormatUtils.formatCompactMoney(2_500_000.0, "TZS"))
        assertEquals("TZS 25K", FormatUtils.formatCompactMoney(25_000.0, "TZS"))
        assertEquals("TZS 451", FormatUtils.formatCompactMoney(450.6, "TZS"))
    }

    @Test
    fun formatEditableAmountFormatsTzsWholeNumbers() {
        assertEquals("50000", FormatUtils.formatEditableAmount(50000.4, "TZS"))
        assertEquals("", FormatUtils.formatEditableAmount(0.0, "TZS"))
    }

    @Test
    fun conversionFactorIsAccurateAndReversibleAcrossLegacyRateMap() {
        val rates = mapOf(
            "USD" to 1.0,
            "TZS" to 2650.0,
            "EUR" to 0.92,
            "GBP" to 0.79,
            "AED" to 3.6725,
            "CNY" to 7.25
        )
        val initialTzs = 265_000.0
        val inUsd = initialTzs * CurrencyExchangeService.conversionFactor("TZS", "USD", rates)
        assertEquals(100.0, inUsd, 0.0001)

        val backToTzs = inUsd * CurrencyExchangeService.conversionFactor("USD", "TZS", rates)
        assertEquals(initialTzs, backToTzs, 0.0001)
    }

    @Test
    fun parseRatesJsonValidatesLiveMarketPayload() {
        val samplePayload = """
            {
              "result": "success",
              "base_code": "USD",
              "rates": {
                "USD": 1,
                "TZS": 2680.5,
                "EUR": 0.915,
                "GBP": 0.785,
                "AED": 3.6725,
                "CNY": 7.21
              }
            }
        """.trimIndent()
        val parsed = CurrencyExchangeService.parseRatesJson(samplePayload)
        assertNotNull(parsed)
        assertEquals(2680.5, parsed!!["TZS"]!!, 0.0001)

        assertNull(CurrencyExchangeService.parseRatesJson("{}"))
        assertNull(CurrencyExchangeService.parseRatesJson("not-json"))
    }

    @Test
    fun formatRatePairUsesTzsSymbolCleanly() {
        val rates = CurrencyExchangeService.DEFAULT_RATES_PER_USD
        assertEquals("1 TSh (TZ)", CurrencyExchangeService.formatRatePair("TZS", "TZS", rates))
    }
}
