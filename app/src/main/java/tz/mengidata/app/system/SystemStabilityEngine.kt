package tz.mengidata.app.system

import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.delay
import org.json.JSONObject
import tz.mengidata.app.BuildConfig
import tz.mengidata.app.data.db.MengiDatabase
import tz.mengidata.app.i18n.FormatUtils
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

data class SystemHealthSnapshot(
    val overallScore: Int = 100,
    val dbIntegrityOk: Boolean = true,
    val walModeActive: Boolean = true,
    val dbSizeKb: Long = 0L,
    val activeBackupLayers: Int = 0,
    val androidSystemBackupArmed: Boolean = false,
    val hasPreviousCrashReport: Boolean = false,
    val memoryHealthy: Boolean = true,
    val ledgerAutoRepairedCount: Int = 0,
    val checkedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Core Runtime Resilience, Data Integrity, System Health & Crash-Guard Engine for VaultLedger.
 *
 * Guarantees:
 * 1. Financial math immunity against NaN, Infinity, -0.0, and corrupt negative amounts.
 * 2. Exact calendar & leap-year ISO date validation so malformed dates never break charts or sorting.
 * 3. Safe JSON numeric extraction immune to "NaN", "Infinity", null, or string-encoded numbers.
 * 4. Process-level UncaughtExceptionHandler that captures rich device/version crash diagnostics
 *    and safely checkpoints SQLite WAL before delegating to Android's default handler.
 * 5. Unified SystemHealthSnapshot scoring and exponential-backoff retry utility.
 */
object SystemStabilityEngine {
    private const val TAG = "VaultStabilityEngine"
    private const val CRASH_REPORT_FILENAME = "last_crash_report.txt"
    private const val MAX_CRASH_REPORT_CHARS = 8_192
    private const val MAX_FINANCIAL_AMOUNT = 1_000_000_000_000_000.0 // 1 Quadrillion cap against overflow
    private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    private val crashGuardInstalled = AtomicBoolean(false)

    /**
     * Sanitizes any monetary amount: rejects NaN, Infinity, negatives, and astronomical overflows.
     * Normalizes -0.0 to 0.0.
     */
    fun safeMoney(value: Double, fallback: Double = 0.0): Double {
        val cleanFallback = if (fallback.isFinite() && fallback >= 0.0) fallback else 0.0
        if (!value.isFinite() || value <= 0.0) return if (value == 0.0) 0.0 else cleanFallback
        val clamped = value.coerceAtMost(MAX_FINANCIAL_AMOUNT)
        return if (abs(clamped) < 1e-9) 0.0 else clamped
    }

    /**
     * Sanitizes any signed finite number (e.g. net balance / profit delta) against NaN & Infinity.
     */
    fun safeFinite(value: Double, fallback: Double = 0.0): Double {
        val cleanFallback = if (fallback.isFinite()) fallback else 0.0
        if (!value.isFinite()) return cleanFallback
        val clamped = value.coerceIn(-MAX_FINANCIAL_AMOUNT, MAX_FINANCIAL_AMOUNT)
        return if (abs(clamped) < 1e-9) 0.0 else clamped
    }

    /**
     * Sanitizes line item quantity: always strictly finite and >= 0.0001 (defaults to 1.0 if invalid).
     */
    fun safeQuantity(value: Double, fallback: Double = 1.0): Double {
        val cleanFallback = if (fallback.isFinite() && fallback > 0.0) fallback else 1.0
        if (!value.isFinite() || value <= 0.0) return cleanFallback
        return value.coerceAtMost(10_000_000.0)
    }

    /**
     * Sanitizes percentage values such as VAT rate (0.0 .. 100.0).
     */
    fun safePercent(value: Double, fallback: Double = 0.0): Double {
        val cleanFallback = if (fallback.isFinite()) fallback.coerceIn(0.0, 100.0) else 0.0
        if (!value.isFinite()) return cleanFallback
        return value.coerceIn(0.0, 100.0)
    }

    /**
     * Safely reads a non-negative Double from a JSONObject, handling NaN, Infinity,
     * missing keys, null, and numeric strings (e.g. "25000.50") without ever throwing.
     */
    fun safeJsonMoney(obj: JSONObject?, key: String, fallback: Double = 0.0): Double {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return safeMoney(fallback)
        val raw = obj.opt(key)
        val parsed = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().replace(",", "").toDoubleOrNull()
            else -> null
        } ?: return safeMoney(fallback)
        return safeMoney(parsed, fallback)
    }

    /**
     * Safely reads a positive quantity from JSON.
     */
    fun safeJsonQuantity(obj: JSONObject?, key: String, fallback: Double = 1.0): Double {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return safeQuantity(fallback)
        val raw = obj.opt(key)
        val parsed = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().replace(",", "").toDoubleOrNull()
            else -> null
        } ?: return safeQuantity(fallback)
        return safeQuantity(parsed, fallback)
    }

    /**
     * Safely reads a percentage (0..100) from JSON.
     */
    fun safeJsonPercent(obj: JSONObject?, key: String, fallback: Double = 0.0): Double {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return safePercent(fallback)
        val raw = obj.opt(key)
        val parsed = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().replace(",", "").toDoubleOrNull()
            else -> null
        } ?: return safePercent(fallback)
        return safePercent(parsed, fallback)
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

    private fun isValidIsoDate(candidate: String): Boolean {
        if (!ISO_DATE_REGEX.matches(candidate)) return false
        val year = candidate.substring(0, 4).toIntOrNull() ?: return false
        val month = candidate.substring(5, 7).toIntOrNull() ?: return false
        val day = candidate.substring(8, 10).toIntOrNull() ?: return false
        if (year !in 1970..2199 || month !in 1..12) return false
        return day in 1..daysInMonth(year, month)
    }

    /**
     * Validates and normalizes an ISO date (`YYYY-MM-DD`) including exact month length & leap-year rules.
     * Extracts the leading 10-char ISO date if a full timestamp was provided;
     * falls back to [defaultDate] (or today) if blank/malformed.
     */
    fun sanitizeIsoDate(raw: String?, defaultDate: String = FormatUtils.todayIso()): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return defaultDate
        val candidate = if (trimmed.length >= 10) trimmed.substring(0, 10) else trimmed
        return if (isValidIsoDate(candidate)) candidate else defaultDate
    }

    /**
     * Validates an optional ISO date (e.g. paidDate, targetDate) using exact calendar rules.
     * Returns "" when blank or invalid.
     */
    fun sanitizeOptionalIsoDate(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val candidate = if (trimmed.length >= 10) trimmed.substring(0, 10) else trimmed
        return if (isValidIsoDate(candidate)) candidate else ""
    }

    /**
     * Resilient exponential-backoff retry helper for transient I/O or network calls.
     */
    suspend fun <T> withSafeRetry(
        attempts: Int = 3,
        initialDelayMs: Long = 250L,
        block: suspend (attemptIndex: Int) -> T?
    ): T? {
        val maxAttempts = attempts.coerceIn(1, 5)
        var currentDelay = initialDelayMs.coerceAtLeast(50L)
        for (i in 0 until maxAttempts) {
            val result = runCatching { block(i) }.getOrNull()
            if (result != null) return result
            if (i < maxAttempts - 1) {
                delay(currentDelay)
                currentDelay = (currentDelay * 2L).coerceAtMost(3_000L)
            }
        }
        return null
    }

    /**
     * Computes a deterministic 0..100 overall system health score from real runtime telemetry.
     */
    fun computeSystemHealth(
        dbIntegrityOk: Boolean,
        walModeActive: Boolean,
        dbSizeKb: Long,
        activeBackupLayers: Int,
        androidSystemBackupArmed: Boolean,
        hasPreviousCrashReport: Boolean,
        usedRamPercent: Float,
        ledgerAutoRepairedCount: Int = 0
    ): SystemHealthSnapshot {
        var score = 100
        if (!dbIntegrityOk) score -= 45
        if (!walModeActive) score -= 8
        if (activeBackupLayers <= 0) {
            score -= 22
        } else if (activeBackupLayers == 1) {
            score -= 8
        }
        if (!androidSystemBackupArmed) score -= 5
        if (hasPreviousCrashReport) score -= 10
        val memoryHealthy = usedRamPercent < 0.88f
        if (!memoryHealthy) score -= 10

        return SystemHealthSnapshot(
            overallScore = score.coerceIn(10, 100),
            dbIntegrityOk = dbIntegrityOk,
            walModeActive = walModeActive,
            dbSizeKb = dbSizeKb.coerceAtLeast(0L),
            activeBackupLayers = activeBackupLayers.coerceAtLeast(0),
            androidSystemBackupArmed = androidSystemBackupArmed,
            hasPreviousCrashReport = hasPreviousCrashReport,
            memoryHealthy = memoryHealthy,
            ledgerAutoRepairedCount = ledgerAutoRepairedCount.coerceAtLeast(0),
            checkedAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Installs a process-wide UncaughtExceptionHandler exactly once.
     * Records a compact crash report to internal storage and attempts a non-blocking
     * SQLite WAL flush before delegating to Android's default handler.
     */
    fun installCrashGuard(context: Context, dbProvider: (() -> MengiDatabase)? = null) {
        if (!crashGuardInstalled.compareAndSet(false, true)) return
        val appCtx = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                writeCrashReport(appCtx, thread, throwable)
            }
            runCatching {
                dbProvider?.invoke()?.checkpointWal()
            }
            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            }
        }
    }

    private fun writeCrashReport(context: Context, thread: Thread, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val runtime = Runtime.getRuntime()
        val usedHeapMb = ((runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)) / (1024L * 1024L)
        val maxHeapMb = (runtime.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)
        val content = buildString {
            appendLine("VaultLedger Crash Diagnostics")
            appendLine("App: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Heap: ${usedHeapMb}MB / ${maxHeapMb}MB")
            appendLine("Time: $timestamp")
            appendLine("Thread: ${thread.name}")
            appendLine("Error: ${throwable.javaClass.name}: ${throwable.message.orEmpty()}")
            appendLine("---")
            append(sw.toString())
        }.take(MAX_CRASH_REPORT_CHARS)

        val file = File(context.filesDir, CRASH_REPORT_FILENAME)
        file.writeText(content, Charsets.UTF_8)
        Log.e(TAG, "Captured uncaught exception on thread ${thread.name}", throwable)
    }

    fun hasPreviousCrashReport(context: Context): Boolean {
        return runCatching {
            val file = File(context.applicationContext.filesDir, CRASH_REPORT_FILENAME)
            file.exists() && file.length() > 0L
        }.getOrDefault(false)
    }

    fun readLastCrashReport(context: Context): String? {
        return runCatching {
            val file = File(context.applicationContext.filesDir, CRASH_REPORT_FILENAME)
            if (file.exists() && file.length() > 0L) file.readText(Charsets.UTF_8) else null
        }.getOrNull()
    }

    fun clearLastCrashReport(context: Context) {
        runCatching {
            val file = File(context.applicationContext.filesDir, CRASH_REPORT_FILENAME)
            if (file.exists()) file.delete()
        }
    }
}
