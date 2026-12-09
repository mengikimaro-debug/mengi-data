package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.currency.CurrencyExchangeService
import tz.mengidata.app.system.DeviceHardwareSnapshot
import tz.mengidata.app.system.DevicePerformanceEngine
import tz.mengidata.app.system.DevicePerformanceTier
import tz.mengidata.app.system.OptimizationReport
import tz.mengidata.app.system.PerformanceModePreference
import tz.mengidata.app.system.SystemStabilityEngine

class SystemUpgradeVerificationTest {

    @Test
    fun calendarIsoDateValidation_enforcesLeapYearsAndExactMonthLengths() {
        // Valid leap day in 2024 & 2028
        assertEquals("2024-02-29", SystemStabilityEngine.sanitizeIsoDate("2024-02-29", "2026-01-01"))
        assertEquals("2028-02-29", SystemStabilityEngine.sanitizeOptionalIsoDate("2028-02-29"))

        // Invalid leap day in non-leap year 2026 -> rejected safely
        assertEquals("2026-01-01", SystemStabilityEngine.sanitizeIsoDate("2026-02-29", "2026-01-01"))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate("2026-02-29"))

        // Invalid 31st day in 30-day months (April, June, September, November)
        assertEquals("2026-01-01", SystemStabilityEngine.sanitizeIsoDate("2026-04-31", "2026-01-01"))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate("2026-06-31"))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate("2026-09-31"))
        assertEquals("", SystemStabilityEngine.sanitizeOptionalIsoDate("2026-11-31"))

        // Valid 31st day in 31-day months & timestamp extraction
        assertEquals("2026-12-31", SystemStabilityEngine.sanitizeIsoDate("2026-12-31T18:45:00Z", "2026-01-01"))
        assertTrue(SystemStabilityEngine.isLeapYear(2000))
        assertFalse(SystemStabilityEngine.isLeapYear(1900))
        assertTrue(SystemStabilityEngine.isLeapYear(2024))
        assertFalse(SystemStabilityEngine.isLeapYear(2026))
    }

    @Test
    fun systemHealthScoring_accuratelyReflectsHealthyAndDegradedStates() {
        val optimal = SystemStabilityEngine.computeSystemHealth(
            dbIntegrityOk = true,
            walModeActive = true,
            dbSizeKb = 256L,
            activeBackupLayers = 3,
            androidSystemBackupArmed = true,
            hasPreviousCrashReport = false,
            usedRamPercent = 0.45f
        )
        assertEquals(100, optimal.overallScore)
        assertTrue(optimal.dbIntegrityOk)
        assertTrue(optimal.memoryHealthy)

        val degraded = SystemStabilityEngine.computeSystemHealth(
            dbIntegrityOk = false,
            walModeActive = false,
            dbSizeKb = 512L,
            activeBackupLayers = 0,
            androidSystemBackupArmed = false,
            hasPreviousCrashReport = true,
            usedRamPercent = 0.94f
        )
        assertEquals(10, degraded.overallScore)
        assertFalse(degraded.dbIntegrityOk)
        assertFalse(degraded.memoryHealthy)
    }

    @Test
    fun currencyExchangeService_parsesBothStandardAndLowercaseCdnFeeds() {
        val standardJson = """
            {"result":"success","rates":{"USD":1.0,"TZS":2680.5,"EUR":0.91,"GBP":0.78,"AED":3.6725,"CNY":7.21}}
        """.trimIndent()
        val parsedStandard = CurrencyExchangeService.parseRatesJson(standardJson)
        assertNotNull(parsedStandard)
        assertEquals(2680.5, parsedStandard!!["TZS"] ?: 0.0, 0.001)
        assertEquals(0.91, parsedStandard["EUR"] ?: 0.0, 0.001)

        val cdnJson = """
            {"date":"2026-12-01","usd":{"usd":1,"tzs":2695.0,"eur":0.93,"gbp":0.80,"aed":3.6725,"cny":7.24}}
        """.trimIndent()
        val parsedCdn = CurrencyExchangeService.parseRatesJson(cdnJson)
        assertNotNull(parsedCdn)
        assertEquals(2695.0, parsedCdn!!["TZS"] ?: 0.0, 0.001)
        assertEquals(7.24, parsedCdn["CNY"] ?: 0.0, 0.001)
    }

    @Test
    fun performanceModePreferences_roundTripAndOverrideDeviceTierReliably() {
        assertEquals(PerformanceModePreference.AUTO, PerformanceModePreference.fromKey("auto"))
        assertEquals(PerformanceModePreference.ECO, PerformanceModePreference.fromKey("eco"))
        assertEquals(PerformanceModePreference.BALANCED, PerformanceModePreference.fromKey("balanced"))
        assertEquals(PerformanceModePreference.HIGH, PerformanceModePreference.fromKey("high"))
        assertEquals(PerformanceModePreference.AUTO, PerformanceModePreference.fromKey(null))
        assertEquals(PerformanceModePreference.AUTO, PerformanceModePreference.fromKey("unknown_key"))

        val hw = DeviceHardwareSnapshot(
            totalRamMb = 8192L,
            availableRamMb = 3200L,
            cpuCores = 8,
            refreshRateHz = 120,
            maxRefreshRateHz = 120
        )

        val eco = DevicePerformanceEngine.resolveProfile(hw, PerformanceModePreference.ECO)
        assertEquals(PerformanceModePreference.ECO, eco.selectedMode)
        assertEquals(DevicePerformanceTier.ECO, eco.resolvedTier)
        assertEquals(2048, eco.sqliteCacheKb)
        assertEquals(60, eco.targetRefreshRateHz)

        val balanced = DevicePerformanceEngine.resolveProfile(hw, PerformanceModePreference.BALANCED)
        assertEquals(PerformanceModePreference.BALANCED, balanced.selectedMode)
        assertEquals(DevicePerformanceTier.BALANCED, balanced.resolvedTier)
        assertEquals(6144, balanced.sqliteCacheKb)
        assertEquals(90, balanced.targetRefreshRateHz)

        val high = DevicePerformanceEngine.resolveProfile(hw, PerformanceModePreference.HIGH)
        assertEquals(PerformanceModePreference.HIGH, high.selectedMode)
        assertEquals(DevicePerformanceTier.HIGH, high.resolvedTier)
        assertEquals(16384, high.sqliteCacheKb)
        assertEquals(120, high.targetRefreshRateHz)
    }

    @Test
    fun optimizationReportAndMoneyGuards_preventCorruptionAndNaNLeakage() {
        assertEquals(0.0, SystemStabilityEngine.safeMoney(Double.NaN), 0.0)
        assertEquals(0.0, SystemStabilityEngine.safeMoney(Double.POSITIVE_INFINITY), 0.0)
        assertEquals(0.0, SystemStabilityEngine.safeMoney(-5000.0), 0.0)
        assertEquals(0.0, SystemStabilityEngine.safeMoney(-0.0), 0.0)
        assertEquals(1.0, SystemStabilityEngine.safeQuantity(0.0), 0.0)
        assertEquals(100.0, SystemStabilityEngine.safePercent(250.0), 0.0)

        val report = OptimizationReport(
            freedCacheBytes = 4096L,
            dbLatencyMs = 1.2,
            dbIntegrityOk = true,
            walCheckpointed = true,
            repairedRecordsCount = 2,
            backupSynced = true,
            resolvedTier = DevicePerformanceTier.HIGH
        )
        assertTrue(report.dbIntegrityOk)
        assertTrue(report.backupSynced)
        assertEquals(2, report.repairedRecordsCount)
        assertEquals(DevicePerformanceTier.HIGH, report.resolvedTier)
    }
}
