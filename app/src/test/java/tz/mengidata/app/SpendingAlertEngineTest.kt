package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.SpendingAlertEngine
import tz.mengidata.app.data.accounting.SpendingAlertSeverity

class SpendingAlertEngineTest {

    @Test
    fun staysNormalWhenEmptyOrHealthySpendingRatio() {
        val empty = SpendingAlertEngine.evaluate(
            realOutflow = 0.0,
            operatingIncome = 0.0,
            walletBalance = 0.0
        )
        assertEquals(SpendingAlertSeverity.NORMAL, empty.severity)

        val healthy = SpendingAlertEngine.evaluate(
            realOutflow = 450_000.0,
            operatingIncome = 1_000_000.0,
            walletBalance = 550_000.0
        )
        assertEquals(SpendingAlertSeverity.NORMAL, healthy.severity)
        assertEquals(45, healthy.expenseRatioPct)
    }

    @Test
    fun shiftsToWarningWhenSpendingHitsSeventyPercent() {
        val elevated = SpendingAlertEngine.evaluate(
            realOutflow = 780_000.0,
            operatingIncome = 1_000_000.0,
            walletBalance = 220_000.0
        )
        assertEquals(SpendingAlertSeverity.WARNING, elevated.severity)
        assertEquals(78, elevated.expenseRatioPct)
        assertTrue(elevated.headlineSw.contains("TAHADHARI"))
    }

    @Test
    fun shiftsToCriticalWhenSpendingExceedsIncomeOrWalletNegativeOrZeroIncome() {
        val overspent = SpendingAlertEngine.evaluate(
            realOutflow = 1_150_000.0,
            operatingIncome = 1_000_000.0,
            walletBalance = -150_000.0
        )
        assertEquals(SpendingAlertSeverity.CRITICAL, overspent.severity)
        assertEquals(115, overspent.expenseRatioPct)
        assertTrue(overspent.headlineSw.contains("HATARI"))

        val zeroIncomeOutflow = SpendingAlertEngine.evaluate(
            realOutflow = 50_000.0,
            operatingIncome = 0.0,
            walletBalance = 0.0
        )
        assertEquals(SpendingAlertSeverity.CRITICAL, zeroIncomeOutflow.severity)
    }
}
