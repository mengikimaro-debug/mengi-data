package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BusinessHealthEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.PartyDirectoryEngine
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.pdf.FinancialStatementPdfGenerator
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter

class PendingAutoSyncTest {

    @Test
    fun incomePendingHalfPaymentAutoSyncsAcrossAllEngines() {
        val today = FormatUtils.todayIso()
        val pending = PendingTransactionEntity(
            id = "ptx_sale_1",
            type = "income",
            description = "Mauzo ya vifaa kwa Amina",
            details = "Amelipa nusu awamu ya kwanza",
            party = "Amina Juma",
            phoneNumber = "0712345678",
            location = "Kariakoo",
            category = "Mauzo ya bidhaa",
            amount = 200_000.0,
            paidAmount = 100_000.0,
            method = "M-Pesa",
            expectedDate = today,
            linkedTxnId = "txn_ptx_sale_1"
        )

        assertTrue(pending.isIncome)
        assertTrue(pending.isPartiallyPaid)
        assertFalse(pending.isFullyPaid)
        assertEquals(100_000.0, pending.effectivePaidAmount, 0.01)
        assertEquals(100_000.0, pending.remainingAmount, 0.01)
        assertEquals(0.5f, pending.paymentProgressRatio, 0.001f)

        val syncedTxn = AutoAccountingEngine.buildPendingSyncTransaction(
            pending = pending,
            txnId = "txn_ptx_sale_1",
            txnDate = today,
            currency = "TZS"
        )

        assertEquals("income", syncedTxn.type)
        assertEquals(100_000.0, syncedTxn.amount, 0.01)
        assertEquals("pending", syncedTxn.source)
        assertEquals("PARTIAL", syncedTxn.reference)
        assertEquals("ptx_sale_1", syncedTxn.linkedId)
        assertEquals("Mauzo ya bidhaa", syncedTxn.category)

        val txns = listOf(syncedTxn)
        val pendingList = listOf(pending)

        val zeroLoss = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = pendingList,
            currency = "TZS"
        )
        assertEquals(100_000.0, zeroLoss.totalMoneyIn, 0.01)
        assertEquals(100_000.0, zeroLoss.verifiedCashBalance, 0.01)
        assertEquals(100_000.0, zeroLoss.todayMoneyIn, 0.01)
        assertEquals(100_000.0, zeroLoss.pendingPaidSynced, 0.01)
        assertEquals(100_000.0, zeroLoss.pendingRemainingReceivable, 0.01)
        assertEquals(0.0, zeroLoss.pendingRemainingPayable, 0.01)
        assertEquals(0, zeroLoss.missingSyncCount)

        val analytics = CategoryAnalyticsEngine.analyze(
            transactions = txns,
            categories = CategoryAnalyticsEngine.defaultCategories(),
            period = PeriodFilter.ALL
        )
        assertEquals(100_000.0, analytics.totalIncome, 0.01)
        assertEquals(100_000.0, analytics.netResult, 0.01)

        val health = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = emptyList(),
            bills = emptyList(),
            savingsGoals = emptyList(),
            categoryAnalytics = analytics,
            todayIso = today
        )
        assertEquals(100.0, health.profitMarginPct, 0.1)

        val pdfSnap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.ALL
        )
        assertEquals(100_000.0, pdfSnap.incomeTotal, 0.01)
        assertEquals(100_000.0, pdfSnap.netBalance, 0.01)

        val directory = PartyDirectoryEngine.buildDirectory(txns, emptyList(), emptyList())
        assertTrue(directory.any { it.name == "Amina Juma" && it.totalReceived == 100_000.0 })
    }

    @Test
    fun incrementalPartialToFullAndCompletionProducesZeroDoubleCounting() {
        val today = FormatUtils.todayIso()
        val initial = PendingTransactionEntity(
            id = "ptx_inc_1",
            type = "income",
            description = "Huduma ya mtandao",
            party = "Juma Hamisi",
            category = "Huduma",
            amount = 150_000.0,
            paidAmount = 37_500.0,
            method = "Benki",
            expectedDate = today,
            linkedTxnId = "txn_ptx_inc_1"
        )
        val txn1 = AutoAccountingEngine.buildPendingSyncTransaction(
            pending = initial,
            txnId = "txn_ptx_inc_1",
            txnDate = today
        )
        assertEquals(37_500.0, txn1.amount, 0.01)

        // Add another 62,500 -> cumulative 100,000 (upserted under same txnId)
        val step2 = initial.copy(paidAmount = initial.effectivePaidAmount + 62_500.0)
        val txn2 = AutoAccountingEngine.buildPendingSyncTransaction(
            pending = step2,
            txnId = "txn_ptx_inc_1",
            txnDate = today
        )
        assertEquals(100_000.0, txn2.amount, 0.01)
        assertEquals("PARTIAL", txn2.reference)

        // Complete to Ledger -> promotes same txnId to 150,000 once
        val completedTxn = AutoAccountingEngine.buildPendingSyncTransaction(
            pending = step2,
            txnId = "txn_ptx_inc_1",
            txnDate = today,
            completedToLedger = true
        )
        assertEquals(150_000.0, completedTxn.amount, 0.01)
        assertEquals("manual", completedTxn.source)
        assertEquals(null, completedTxn.linkedId)

        val zeroLoss = AutoAccountingEngine.computeZeroLossSummary(
            transactions = listOf(completedTxn),
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = emptyList()
        )
        assertEquals(150_000.0, zeroLoss.totalMoneyIn, 0.01)
        assertEquals(150_000.0, zeroLoss.verifiedCashBalance, 0.01)
    }

    @Test
    fun partialExpenseAndHouseholdPendingSyncDeductProperlyAndTrackRemainingPayables() {
        val today = FormatUtils.todayIso()
        val stockPending = PendingTransactionEntity(
            id = "ptx_exp_1",
            type = "expense",
            description = "Manunuzi ya stock",
            party = "Soko Kuu",
            category = "Manunuzi / stock",
            amount = 120_000.0,
            paidAmount = 40_000.0,
            expectedDate = today,
            linkedTxnId = "txn_ptx_exp_1"
        )
        val householdPending = PendingTransactionEntity(
            id = "ptx_home_1",
            type = "expense",
            description = "Pesa ya nyumbani",
            party = "Familia",
            category = "Matumizi mengine",
            amount = 60_000.0,
            paidAmount = 30_000.0,
            expectedDate = today,
            linkedTxnId = "txn_ptx_home_1"
        )

        val syncedStock = AutoAccountingEngine.buildPendingSyncTransaction(stockPending, "txn_ptx_exp_1", today)
        val syncedHome = AutoAccountingEngine.buildPendingSyncTransaction(householdPending, "txn_ptx_home_1", today)

        assertEquals("expense", syncedStock.type)
        assertEquals("pending", syncedStock.source)
        assertEquals(40_000.0, syncedStock.amount, 0.01)

        assertEquals("expense", syncedHome.type)
        assertEquals(AutoAccountingEngine.HOUSEHOLD_SOURCE, syncedHome.source)
        assertEquals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, syncedHome.category)
        assertEquals(30_000.0, syncedHome.amount, 0.01)

        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = listOf(syncedStock, syncedHome),
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = listOf(stockPending, householdPending)
        )
        assertEquals(40_000.0, summary.totalDirectExpenses, 0.01)
        assertEquals(30_000.0, summary.totalHouseholdBills, 0.01)
        assertEquals(70_000.0, summary.totalMoneyOut, 0.01)
        assertEquals(70_000.0, summary.pendingPaidSynced, 0.01)
        assertEquals(110_000.0, summary.pendingRemainingPayable, 0.01)
        assertEquals(0, summary.missingSyncCount)
    }

    @Test
    fun missingPendingLinkIsDetectedAndInvalidAmountsSanitizeSafely() {
        val unsyncedPartial = PendingTransactionEntity(
            id = "ptx_broken",
            type = "income",
            description = "Malipo ya mteja",
            amount = 100_000.0,
            paidAmount = 50_000.0,
            linkedTxnId = null
        )
        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = emptyList(),
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = listOf(unsyncedPartial)
        )
        assertEquals(1, summary.missingSyncCount)

        val nanPending = PendingTransactionEntity(
            id = "ptx_nan",
            type = "income",
            description = "Safe clamp test",
            amount = 80_000.0,
            paidAmount = Double.NaN
        )
        assertEquals(0.0, nanPending.effectivePaidAmount, 0.001)
        assertEquals(80_000.0, nanPending.remainingAmount, 0.001)
        assertFalse(nanPending.isFullyPaid)

        val overPaid = nanPending.copy(paidAmount = 120_000.0)
        assertEquals(80_000.0, overPaid.effectivePaidAmount, 0.001)
        assertEquals(0.0, overPaid.remainingAmount, 0.001)
        assertTrue(overPaid.isFullyPaid)
        assertEquals(1.0f, overPaid.paymentProgressRatio, 0.001f)
    }
}
