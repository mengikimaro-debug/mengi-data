package tz.mengidata.app.data.currency

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import tz.mengidata.app.BuildConfig
import tz.mengidata.app.i18n.FormatUtils
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs

data class ExchangeRateSnapshot(
    val ratesPerUsd: Map<String, Double>,
    val updatedAtMillis: Long,
    val isLive: Boolean
)

object CurrencyExchangeService {

    /**
     * Baseline market exchange rates relative to 1 USD.
     * Used only as an instant fallback when the device is 100% offline and no cached live rate exists yet.
     */
    val DEFAULT_RATES_PER_USD: Map<String, Double> = mapOf(
        "USD" to 1.0,
        "TZS" to 2650.0,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "AED" to 3.6725,
        "CNY" to 7.25
    )

    private val LIVE_ENDPOINTS = listOf(
        "https://open.er-api.com/v6/latest/USD",
        "https://api.exchangerate-api.com/v4/latest/USD",
        "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json"
    )

    private const val CONNECT_TIMEOUT_MS = 3_500
    private const val READ_TIMEOUT_MS = 4_000
    private const val MAX_RESPONSE_BYTES = 256 * 1024

    /**
     * Fetches real-time exchange rates relative to 1 USD from 3 independent public HTTPS market feeds.
     * Enforces strict HTTPS even after redirects and returns null if offline so caller falls back cleanly.
     */
    fun fetchLiveRatesPerUsd(): ExchangeRateSnapshot? {
        for (endpoint in LIVE_ENDPOINTS) {
            val parsed = runCatching {
                val url = URL(endpoint)
                if (!"https".equals(url.protocol, ignoreCase = true)) return@runCatching null
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "VaultLedger-Android/${BuildConfig.VERSION_NAME}")
                }
                try {
                    val code = conn.responseCode
                    if (!"https".equals(conn.url?.protocol, ignoreCase = true)) return@runCatching null
                    if (code !in 200..299) return@runCatching null
                    val body = readBoundedUtf8(conn.inputStream, MAX_RESPONSE_BYTES) ?: return@runCatching null
                    parseRatesJson(body)
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()

            if (parsed != null && parsed.size >= DEFAULT_RATES_PER_USD.size) {
                return ExchangeRateSnapshot(
                    ratesPerUsd = parsed,
                    updatedAtMillis = System.currentTimeMillis(),
                    isLive = true
                )
            }
        }
        return null
    }

    private fun readBoundedUtf8(stream: java.io.InputStream, maxBytes: Int): String? {
        val out = java.io.ByteArrayOutputStream()
        stream.use { input ->
            val buf = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                if (out.size() + read > maxBytes) return null
                out.write(buf, 0, read)
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /**
     * Parses a JSON object containing a `"rates"` map, `"usd"` lowercase CDN map, or flat currency map
     * into a validated map of all supported currencies per 1 USD.
     */
    fun parseRatesJson(json: String): Map<String, Double>? {
        if (json.isBlank()) return null
        return runCatching {
            val root = Json.parseToJsonElement(json).jsonObject
            val ratesObj = (root["rates"] as? JsonObject)
                ?: (root["usd"] as? JsonObject)
                ?: root
            val result = LinkedHashMap<String, Double>()
            for (code in DEFAULT_RATES_PER_USD.keys) {
                val rawPrimitive = ratesObj[code]
                    ?: ratesObj[code.lowercase(Locale.ROOT)]
                val value = rawPrimitive?.jsonPrimitive?.doubleOrNull
                if (value != null && value.isFinite() && value > 0.0) {
                    result[code] = value
                }
            }
            if (!result.containsKey("USD") && result.isNotEmpty()) {
                result["USD"] = 1.0
            }
            val allPresent = DEFAULT_RATES_PER_USD.keys.all { (result[it] ?: 0.0) > 0.0 }
            if (allPresent) result else null
        }.getOrNull()
    }

    fun serializeRatesJson(rates: Map<String, Double>): String {
        val entries = LinkedHashMap<String, JsonPrimitive>()
        for (code in DEFAULT_RATES_PER_USD.keys) {
            val value = rates[code]?.takeIf { it.isFinite() && it > 0.0 }
                ?: DEFAULT_RATES_PER_USD[code]
                ?: 1.0
            entries[code] = JsonPrimitive(value)
        }
        return JsonObject(entries).toString()
    }

    /**
     * Computes exact multiplicative factor to convert an amount in [fromCode] to [toCode].
     * Example: TZS -> USD with TZS=2650, USD=1.0 yields 1.0 / 2650.0.
     */
    fun conversionFactor(
        fromCode: String,
        toCode: String,
        ratesPerUsd: Map<String, Double>
    ): Double {
        val from = fromCode.trim().uppercase(Locale.ROOT).takeIf { it in DEFAULT_RATES_PER_USD } ?: "TZS"
        val to = toCode.trim().uppercase(Locale.ROOT).takeIf { it in DEFAULT_RATES_PER_USD } ?: "TZS"
        if (from == to) return 1.0
        val fromRate = ratesPerUsd[from]?.takeIf { it.isFinite() && it > 0.0 }
            ?: DEFAULT_RATES_PER_USD[from]
            ?: 1.0
        val toRate = ratesPerUsd[to]?.takeIf { it.isFinite() && it > 0.0 }
            ?: DEFAULT_RATES_PER_USD[to]
            ?: 1.0
        val factor = toRate / fromRate
        return if (factor.isFinite() && factor > 0.0) factor else 1.0
    }

    /**
     * Human-readable compact rate string using symbols (e.g. "1 $ ≈ 2,650 TSh" or "1 € ≈ 1.09 $").
     */
    fun formatRatePair(
        fromCode: String,
        toCode: String,
        ratesPerUsd: Map<String, Double>
    ): String {
        val fromOpt = FormatUtils.findCurrency(fromCode)
        val toOpt = FormatUtils.findCurrency(toCode)
        if (fromOpt.code == toOpt.code) return "1 ${fromOpt.symbol}"
        val factor = conversionFactor(fromOpt.code, toOpt.code, ratesPerUsd)
        return if (factor >= 1.0) {
            "1 ${fromOpt.symbol} ≈ ${formatRateNumber(factor)} ${toOpt.symbol}"
        } else {
            val inverse = 1.0 / factor
            "1 ${toOpt.symbol} ≈ ${formatRateNumber(inverse)} ${fromOpt.symbol}"
        }
    }

    private fun formatRateNumber(value: Double): String {
        return when {
            value >= 100.0 -> String.format(Locale.US, "%,.0f", value)
            abs(value - value.toLong()) < 0.005 -> String.format(Locale.US, "%,.0f", value)
            else -> String.format(Locale.US, "%,.2f", value)
        }
    }
}
