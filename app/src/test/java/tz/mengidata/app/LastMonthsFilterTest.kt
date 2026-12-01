package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.pdf.FinancialStatementPdfGenerator
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import java.time.LocalDate

class LastMonthsFilterTest {

    @Test
    fun previousMonthKey_handlesNormalAndYearRollover() {
        assertEquals("2026-11", FormatUtils.previousMonthKey(LocalDate.of(2026, 12, 1)))
        assertEquals("2025-12", FormatUtils.previousMonthKey(LocalDate.of(2026, 1, 15)))
        assertEquals("2026-02", FormatUtils.previousMonthKey(LocalDate.of(2026, 3, 31)))
    }

    @Test
    fun completedPastMonthKeys_excludesCurrentAndFutureMonths_andIncludesOlderTransactions() {
        val ref = LocalDate.of(2026, 12, 1)
        val extraDates = listOf(
            "2026-12-01", // current ongoing month -> must be excluded
            "2027-01-05", // future -> must be excluded
            "2026-11-28", // last completed month
            "2024-06-14"  // older historical transaction -> must be included
        )

        val keys = FormatUtils.completedPastMonthKeys(
            extraIsoDates = extraDates,
            minMonths = 12,
            reference = ref
        )

        assertEquals("2026-11", keys.first())
        assertFalse(keys.contains("2026-12"))
        assertFalse(keys.contains("2027-01"))
        assertTrue(keys.contains("2024-06"))
        assertTrue(keys.size >= 13)
        assertEquals(keys.sortedDescending(), keys)
    }

    @Test
    fun resolvePastMonthKey_rejectsCurrentMonthAndMalformedKeys() {
        val ref = LocalDate.of(2026, 12, 5)
        assertEquals("2026-11", FormatUtils.resolvePastMonthKey(null, ref))
        assertEquals("2026-11", FormatUtils.resolvePastMonthKey("2026-12", ref))
        assertEquals("2026-11", FormatUtils.resolvePastMonthKey("2027-02", ref))
        assertEquals("2026-11", FormatUtils.resolvePastMonthKey("invalid", ref))
        assertEquals("2026-09", FormatUtils.resolvePastMonthKey("2026-09", ref))
    }

    @Test
    fun isDateInPeriod_lastMonths_matchesOnlySelectedCompletedMonth() {
        val ref = LocalDate.of(2026, 12, 1)

        // Default (null) resolves to most recently finished month: 2026-11
        assertTrue(FormatUtils.isDateInPeriod("2026-11-30", PeriodFilter.LAST_MONTHS, null, ref))
        assertFalse(FormatUtils.isDateInPeriod("2026-12-01", PeriodFilter.LAST_MONTHS, null, ref))
        assertFalse(FormatUtils.isDateInPeriod("2026-10-31", PeriodFilter.LAST_MONTHS, null, ref))

        // Explicit past month selection: 2026-10
        assertTrue(FormatUtils.isDateInPeriod("2026-10-15", PeriodFilter.LAST_MONTHS, "2026-10", ref))
        assertFalse(FormatUtils.isDateInPeriod("2026-11-01", PeriodFilter.LAST_MONTHS, "2026-10", ref))
        assertFalse(FormatUtils.isDateInPeriod("2026-12-01", PeriodFilter.LAST_MONTHS, "2026-10", ref))
    }

    @Test
    fun periodDisplayLabel_formatsCompletedPastMonthInSwAndEn() {
        val ref = LocalDate.of(2026, 12, 1)
        assertEquals("Okt 2026", FormatUtils.periodDisplayLabel(PeriodFilter.LAST_MONTHS, AppLanguage.SW, "2026-10", ref))
        assertEquals("Oct 2026", FormatUtils.periodDisplayLabel(PeriodFilter.LAST_MONTHS, AppLanguage.EN, "2026-10", ref))
        assertEquals("Nov 2026", FormatUtils.periodDisplayLabel(PeriodFilter.LAST_MONTHS, AppLanguage.SW, null, ref))
    }

    @Test
    fun analyticsAndStatementSnapshot_filterSelectedPastMonthAccurately() {
        val prevKey = FormatUtils.previousMonthKey()
        val olderKey = FormatUtils.monthKey(FormatUtils.addMonthsIso("${prevKey}-15", -1))
        val currentKey = FormatUtils.currentMonthKey()

        val txns = listOf(
            TransactionEntity(
                id = "t_curr",
                type = "income",
                category = "Mauzo",
                description = "Ongoing month sale",
                amount = 500_000.0,
                date = "$currentKey-01"
            ),
            TransactionEntity(
                id = "t_prev_inc",
                type = "income",
                category = "Mauzo",
                description = "Completed month sale",
                amount = 250_000.0,
                date = "$prevKey-10"
            ),
            TransactionEntity(
                id = "t_prev_exp",
                type = "expense",
                category = "Usafiri",
                description = "Completed month fuel",
                amount = 40_000.0,
                date = "$prevKey-20"
            ),
            TransactionEntity(
                id = "t_older_inc",
                type = "income",
                category = "Huduma",
                description = "Two months ago service",
                amount = 90_000.0,
                date = "$olderKey-12"
            )
        )

        val prevReport = CategoryAnalyticsEngine.analyze(
            transactions = txns,
            categories = emptyList(),
            period = PeriodFilter.LAST_MONTHS,
            selectedPastMonthKey = prevKey
        )
        assertEquals(250_000.0, prevReport.totalIncome, 0.01)
        assertEquals(40_000.0, prevReport.totalExpense, 0.01)
        assertEquals(2, prevReport.totalTransactionsAnalyzed)

        val olderSnapshot = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.LAST_MONTHS,
            selectedPastMonthKey = olderKey
        )
        assertEquals(90_000.0, olderSnapshot.incomeTotal, 0.01)
        assertEquals(0.0, olderSnapshot.personalExpenseTotal, 0.01)
        assertEquals(1, olderSnapshot.periodTransactions.size)
    }
}
