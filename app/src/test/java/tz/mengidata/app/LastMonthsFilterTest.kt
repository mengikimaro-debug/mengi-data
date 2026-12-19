package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BusinessHealthEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.SavingsRecordEngine
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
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

    @Test
    fun allAccountingEngines_strictlyIsolateMoneyAmountsBetweenCurrentAndPreviousMonth() {
        val refIso = "2026-12-19"
        val txns = listOf(
            // November 2026 (completed past month): +400k in, -100k out => net +300k
            TransactionEntity(
                id = "nov_inc",
                type = "income",
                category = "Mauzo",
                description = "Nov sales",
                amount = 400_000.0,
                method = "M-Pesa",
                date = "2026-11-10"
            ),
            TransactionEntity(
                id = "nov_exp",
                type = "expense",
                category = "Usafiri",
                description = "Nov transport",
                amount = 100_000.0,
                method = "M-Pesa",
                date = "2026-11-18"
            ),
            // December 2026 (current month): +150k in, -25k out => net +125k
            TransactionEntity(
                id = "dec_inc",
                type = "income",
                category = "Mauzo",
                description = "Dec sales",
                amount = 150_000.0,
                method = "M-Pesa",
                date = refIso
            ),
            TransactionEntity(
                id = "dec_exp",
                type = "expense",
                category = "Chakula",
                description = "Dec food",
                amount = 25_000.0,
                method = "M-Pesa",
                date = "2026-12-19"
            )
        )
        val bills = listOf(
            BillEntity(
                id = "bill_nov",
                name = "Nov Rent",
                amount = 80_000.0,
                dueDate = "2026-11-25",
                paid = false
            ),
            BillEntity(
                id = "bill_dec_today",
                name = "Dec Urgent Bill",
                amount = 200_000.0,
                dueDate = refIso,
                paid = false
            )
        )
        val goals = listOf(
            SavingsGoalEntity(
                id = "g1",
                title = "Akiba",
                targetAmount = 500_000.0,
                currentAmount = 170_000.0 // 120k Nov + 50k Dec all-time
            )
        )
        val logs = listOf(
            SavingsLogEntity(id = "slog_ext_nov", savingsId = "g1", type = "deposit", amount = 120_000.0, date = "2026-11-20"),
            SavingsLogEntity(id = "slog_ext_dec", savingsId = "g1", type = "deposit", amount = 50_000.0, date = "2026-12-10")
        )

        // 1. WalletEngine strict isolation
        val decWallet = WalletEngine.computeSnapshot(
            transactions = txns,
            savingsGoals = goals,
            savingsLogs = logs,
            bills = bills,
            todayIso = refIso,
            period = PeriodFilter.MONTH
        )
        val novWallet = WalletEngine.computeSnapshot(
            transactions = txns,
            savingsGoals = goals,
            savingsLogs = logs,
            bills = bills,
            todayIso = refIso,
            period = PeriodFilter.LAST_MONTHS,
            pastMonthKey = "2026-11"
        )
        assertEquals(125_000.0, decWallet.totalBalance, 0.01)
        assertEquals(50_000.0, decWallet.savingsVaultTotal, 0.01)
        assertEquals(200_000.0, decWallet.unpaidBillsTotal, 0.01)

        assertEquals(300_000.0, novWallet.totalBalance, 0.01)
        assertEquals(120_000.0, novWallet.savingsVaultTotal, 0.01)
        assertEquals(80_000.0, novWallet.unpaidBillsTotal, 0.01)

        // 2. AutoAccountingEngine.computeZeroLossSummary strict isolation
        val decZeroLoss = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = bills,
            invoices = emptyList(),
            savingsGoals = goals,
            savingsLogs = logs,
            period = PeriodFilter.MONTH,
            referenceDateIso = refIso
        )
        val novZeroLoss = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = bills,
            invoices = emptyList(),
            savingsGoals = goals,
            savingsLogs = logs,
            period = PeriodFilter.LAST_MONTHS,
            pastMonthKey = "2026-11",
            referenceDateIso = refIso
        )
        assertEquals(150_000.0, decZeroLoss.operatingIncome, 0.01)
        assertEquals(25_000.0, decZeroLoss.realMoneyOut, 0.01)
        assertEquals(125_000.0, decZeroLoss.actualWalletCashTotal, 0.01)
        assertEquals(50_000.0, decZeroLoss.netSavingsBalance, 0.01)
        assertEquals(200_000.0, decZeroLoss.totalBillsUnpaid, 0.01)
        assertTrue(decZeroLoss.isTodayBillHigh)

        assertEquals(400_000.0, novZeroLoss.operatingIncome, 0.01)
        assertEquals(100_000.0, novZeroLoss.realMoneyOut, 0.01)
        assertEquals(300_000.0, novZeroLoss.actualWalletCashTotal, 0.01)
        assertEquals(120_000.0, novZeroLoss.netSavingsBalance, 0.01)
        assertEquals(80_000.0, novZeroLoss.totalBillsUnpaid, 0.01)
        assertFalse(novZeroLoss.isTodayBillHigh)
        assertEquals(0.0, novZeroLoss.todayMoneyIn, 0.01)

        // 3. BusinessHealthEngine strict isolation (savings & burn must NOT bleed across months)
        val decCat = CategoryAnalyticsEngine.analyze(txns, emptyList(), PeriodFilter.MONTH, "")
        val novCat = CategoryAnalyticsEngine.analyze(txns, emptyList(), PeriodFilter.LAST_MONTHS, "2026-11")
        val decHealth = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = emptyList(),
            bills = bills,
            savingsGoals = goals,
            categoryAnalytics = decCat,
            todayIso = refIso,
            period = PeriodFilter.MONTH,
            savingsLogs = logs
        )
        val novHealth = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = emptyList(),
            bills = bills,
            savingsGoals = goals,
            categoryAnalytics = novCat,
            todayIso = refIso,
            period = PeriodFilter.LAST_MONTHS,
            pastMonthKey = "2026-11",
            savingsLogs = logs
        )
        // Dec: netCash=125k + Dec savings=50k = 175k / Dec burn 25k = 7.0 months (NOT polluted by Nov's 120k savings or 100k burn!)
        assertEquals(7.0, decHealth.cashRunwayMonths, 0.05)
        // Nov: netCash=300k + Nov savings=120k = 420k / Nov burn 100k = 4.2 months
        assertEquals(4.2, novHealth.cashRunwayMonths, 0.05)
        // Single-month evaluations must NEVER reference previous-month totals for MoM deltas
        assertEquals(null, decHealth.incomeMoMDeltaPct)
        assertEquals(null, decHealth.expenseMoMDeltaPct)
        assertEquals(null, novHealth.incomeMoMDeltaPct)
        assertEquals(null, novHealth.expenseMoMDeltaPct)

        // Past-month wallet must NEVER mix today's stats
        assertEquals(0.0, novWallet.todayIn, 0.01)
        assertEquals(0.0, novWallet.todayOut, 0.01)

        // 4. SavingsRecordEngine strict isolation
        val decSavings = SavingsRecordEngine.summarizeVaultByPeriod(goals, logs, "this_month", "", refIso)
        val novSavings = SavingsRecordEngine.summarizeVaultByPeriod(goals, logs, "past_months", "2026-11", refIso)
        assertEquals(50_000.0, decSavings.selectedNet, 0.01)
        assertEquals(120_000.0, novSavings.selectedNet, 0.01)
    }

    @Test
    fun isDateInPeriod_week_clampsToCurrentMonthAndNeverLeaksPreviousMonth() {
        val refEarlyMonth = LocalDate.of(2026, 4, 3)

        // Previous month's dates within 7 days MUST be excluded
        assertFalse(FormatUtils.isDateInPeriod("2026-03-31", PeriodFilter.WEEK, null, refEarlyMonth))
        assertFalse(FormatUtils.isDateInPeriod("2026-03-29", PeriodFilter.WEEK, null, refEarlyMonth))

        // Current month's dates on or before reference MUST be included
        assertTrue(FormatUtils.isDateInPeriod("2026-04-01", PeriodFilter.WEEK, null, refEarlyMonth))
        assertTrue(FormatUtils.isDateInPeriod("2026-04-03", PeriodFilter.WEEK, null, refEarlyMonth))

        // Future dates MUST be excluded
        assertFalse(FormatUtils.isDateInPeriod("2026-04-05", PeriodFilter.WEEK, null, refEarlyMonth))
    }
}
