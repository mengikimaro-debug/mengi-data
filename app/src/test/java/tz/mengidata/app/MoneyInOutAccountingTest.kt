package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.FinancialMathEngine
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.PeriodFilter

class MoneyInOutAccountingTest {

    @Test
    fun caseInsensitiveIncomeTypesCountAsMoneyInEverywhere() {
        val today = "2026-12-13"
        val txns = listOf(
            TransactionEntity(
                id = "t1",
                type = "Income",
                date = today,
                description = "Mauzo dukani",
                category = "Mauzo ya bidhaa",
                amount = 120_000.0,
                method = "Taslimu"
            ),
            TransactionEntity(
                id = "t2",
                type = " INCOME ",
                date = today,
                description = "Malipo ya huduma",
                category = "Huduma",
                amount = 80_000.0,
                method = "M-Pesa"
            ),
            TransactionEntity(
                id = "t3",
                type = "Expense",
                date = today,
                description = "Usafiri",
                category = "Usafiri",
                amount = 50_000.0,
                method = "Taslimu"
            )
        )

        assertTrue(txns[0].isIncome)
        assertTrue(txns[1].isIncome)
        assertFalse(txns[2].isIncome)

        val wallet = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)
        assertEquals(200_000.0, wallet.totalMoneyIn, 0.001)
        assertEquals(50_000.0, wallet.totalMoneyOut, 0.001)
        assertEquals(150_000.0, wallet.totalBalance, 0.001)
        assertEquals(150_000.0, wallet.operatingNetBalance, 0.001)

        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = emptyList()
        )
        assertEquals(200_000.0, summary.totalMoneyIn, 0.001)
        assertEquals(50_000.0, summary.totalMoneyOut, 0.001)
        assertEquals(150_000.0, summary.verifiedCashBalance, 0.001)

        val analytics = CategoryAnalyticsEngine.analyze(
            transactions = txns,
            categories = CategoryAnalyticsEngine.defaultCategories(),
            period = PeriodFilter.ALL
        )
        assertEquals(200_000.0, analytics.totalIncome, 0.001)
        assertEquals(50_000.0, analytics.totalExpense, 0.001)
        assertEquals(150_000.0, analytics.netResult, 0.001)
    }

    @Test
    fun clientDepositAndCementBagAreNotHijackedIntoSavings() {
        val clientDepositIncome = TransactionEntity(
            id = "inc_dep",
            type = "income",
            date = "2026-12-13",
            description = "Client deposit for website",
            category = "Malipo ya huduma",
            amount = 300_000.0,
            method = "CRDB",
            source = "manual"
        )
        val cementBagExpense = TransactionEntity(
            id = "exp_mfuko",
            type = "expense",
            date = "2026-12-13",
            description = "Mfuko wa saruji",
            category = "Vifaa na mali",
            amount = 22_000.0,
            method = "Taslimu",
            source = "manual"
        )
        val hospitalEmergencyExpense = TransactionEntity(
            id = "exp_dharura",
            type = "expense",
            date = "2026-12-13",
            description = "Dharura ya hospitali",
            category = "Matumizi mengine",
            amount = 45_000.0,
            method = "M-Pesa",
            source = "manual"
        )
        val genuineSavingsDeposit = TransactionEntity(
            id = "sav_in",
            type = "expense",
            date = "2026-12-13",
            description = "Weka akiba ya duka",
            category = "Akiba",
            amount = 100_000.0,
            method = "NMB",
            source = "savings"
        )
        val genuineSavingsWithdrawal = TransactionEntity(
            id = "sav_out",
            type = "income",
            date = "2026-12-13",
            description = "Toa Akiba: Mfuko wa dharura",
            category = "Akiba",
            amount = 40_000.0,
            method = "NMB",
            source = "savings"
        )

        assertFalse(AutoAccountingEngine.isSavingsTransaction(clientDepositIncome))
        assertEquals(AutoBucket.MONEY_IN, AutoAccountingEngine.classifyTransaction(clientDepositIncome))

        assertFalse(AutoAccountingEngine.isSavingsTransaction(cementBagExpense))
        assertEquals(AutoBucket.EXPENSE, AutoAccountingEngine.classifyTransaction(cementBagExpense))

        assertFalse(AutoAccountingEngine.isSavingsTransaction(hospitalEmergencyExpense))
        assertEquals(AutoBucket.EXPENSE, AutoAccountingEngine.classifyTransaction(hospitalEmergencyExpense))

        assertTrue(AutoAccountingEngine.isSavingsTransaction(genuineSavingsDeposit))
        assertTrue(AutoAccountingEngine.isSavingsTransaction(genuineSavingsWithdrawal))

        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = listOf(
                clientDepositIncome,
                cementBagExpense,
                hospitalEmergencyExpense,
                genuineSavingsDeposit,
                genuineSavingsWithdrawal
            ),
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = emptyList()
        )
        // Client deposit (300k) + genuine savings withdrawal (40k) = 340k Money In
        assertEquals(340_000.0, summary.totalMoneyIn, 0.001)
        // Cement (22k) + hospital (45k) + savings deposit (100k) = 167k Money Out
        assertEquals(167_000.0, summary.totalMoneyOut, 0.001)
        // Only genuine savings withdrawal (40k) counts as withdrawn from savings, NOT the 300k client deposit!
        assertEquals(100_000.0, summary.totalSavingsDeposited, 0.001)
        assertEquals(40_000.0, summary.savingsWithdrawalsIn, 0.001)
        assertEquals(300_000.0, summary.operatingIncome, 0.001)
        assertEquals(67_000.0, summary.totalDirectExpenses, 0.001)
    }

    @Test
    fun walletSnapshotReconciliationIdentityHoldsWithDependsTransfersAndBalanceSync() {
        val today = "2026-12-13"
        val txns = listOf(
            // Real money in: 500k
            TransactionEntity(
                id = "in1",
                type = "income",
                date = today,
                description = "Mauzo",
                amount = 500_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            // Real expense: 120k
            TransactionEntity(
                id = "out1",
                type = "expense",
                date = today,
                description = "Kodi",
                amount = 120_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            // Paired transfer to Depends: 100k M-Pesa -> Depends
            TransactionEntity(
                id = "dep_out",
                type = "expense",
                date = today,
                description = "Hamisha kwenda Depends",
                category = AutoAccountingEngine.DEPENDS_CHANNEL,
                amount = 100_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "dep_in"
            ),
            TransactionEntity(
                id = "dep_in",
                type = "income",
                date = today,
                description = "Imeingia Depends",
                category = AutoAccountingEngine.DEPENDS_CHANNEL,
                amount = 100_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "dep_out"
            ),
            // Real personal spend from Depends: 30k
            TransactionEntity(
                id = "dep_spend",
                type = "expense",
                date = today,
                description = "Chakula binafsi",
                amount = 30_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.DEPENDS_SOURCE
            ),
            // Balance sync adjustment: +25k opening balance on Taslimu
            TransactionEntity(
                id = "sync1",
                type = "income",
                date = today,
                description = "Salio la awali Taslimu",
                category = "Marekebisho ya Salio",
                amount = 25_000.0,
                method = "Taslimu",
                reference = "BAL-SYNC-123",
                source = "manual"
            )
        )

        val snap = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)

        // Operating flows exclude transfers and BAL-SYNC
        assertEquals(500_000.0, snap.totalMoneyIn, 0.001)
        assertEquals(150_000.0, snap.totalMoneyOut, 0.001) // 120k + 30k Depends spend
        assertEquals(350_000.0, snap.operatingNetBalance, 0.001)
        assertEquals(25_000.0, snap.balanceSyncNetAdjustment, 0.001)
        assertEquals(0.0, snap.unpairedTransferDelta, 0.001)

        // Liquid Wallet = M-Pesa (500 - 120 - 100 = 280k) + Taslimu (25k) = 305k
        assertEquals(305_000.0, snap.totalBalance, 0.001)
        // Depends = 100k - 30k = 70k
        assertEquals(70_000.0, snap.dependsBalance, 0.001)
        // Total Cash with Depends = 305k + 70k = 375k == operatingNetBalance (350k) + balanceSync (25k)
        assertEquals(375_000.0, snap.totalCashWithDepends, 0.001)
        assertEquals(
            snap.operatingNetBalance + snap.balanceSyncNetAdjustment + snap.unpairedTransferDelta,
            snap.totalCashWithDepends,
            0.001
        )
    }

    @Test
    fun zeroLossSummaryCountsUnsyncedPaidInvoicesAndPendingWithoutDoubleCountingSynced() {
        val syncedTxn = TransactionEntity(
            id = "txn_inv_synced",
            type = "income",
            date = "2026-12-13",
            description = "Ankara INV-01",
            amount = 100_000.0,
            method = "CRDB",
            source = "invoice",
            linkedId = "inv_synced"
        )
        val syncedInv = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_synced",
                number = "INV-01",
                customerName = "Juma",
                issueDate = "2026-12-10",
                dueDate = "2026-12-20",
                amountPaid = 100_000.0,
                state = "issued",
                linkedTxnId = "txn_inv_synced"
            ),
            items = listOf(InvoiceItemEntity(id = 1L, invoiceId = "inv_synced", description = "Huduma", qty = 1.0, price = 100_000.0))
        )
        val unsyncedInv = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_unsynced",
                number = "INV-02",
                customerName = "Amina",
                issueDate = "2026-12-11",
                dueDate = "2026-12-21",
                amountPaid = 75_000.0,
                state = "issued",
                linkedTxnId = null
            ),
            items = listOf(InvoiceItemEntity(id = 2L, invoiceId = "inv_unsynced", description = "Kazi", qty = 1.0, price = 100_000.0))
        )
        val unsyncedPendingExpense = PendingTransactionEntity(
            id = "pend_exp",
            type = "expense",
            description = "Malipo ya mzigo",
            amount = 60_000.0,
            paidAmount = 20_000.0,
            linkedTxnId = null
        )

        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = listOf(syncedTxn),
            bills = emptyList(),
            invoices = listOf(syncedInv, unsyncedInv),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = listOf(unsyncedPendingExpense)
        )

        // Ledger totalMoneyIn matches synced ledger transactions (100k) identically to WalletEngine,
        // while unsynced paid invoice + unsynced paid pending are flagged in missingSyncCount for reconciliation.
        assertEquals(100_000.0, summary.totalMoneyIn, 0.001)
        assertEquals(0.0, summary.totalMoneyOut, 0.001)
        assertEquals(100_000.0, summary.verifiedCashBalance, 0.001)
        assertEquals(2, summary.missingSyncCount)
    }

    @Test
    fun chronologicalRunningBalancesIgnoreTransfersAndBalanceSyncs() {
        val txns = listOf(
            TransactionEntity(id = "1", type = "income", date = "2026-12-01", description = "Mauzo", amount = 100_000.0, createdAt = "2026-12-01T08:00:00"),
            TransactionEntity(id = "2", type = "expense", date = "2026-12-02", description = "Hamisha", amount = 50_000.0, source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE, createdAt = "2026-12-02T08:00:00"),
            TransactionEntity(id = "3", type = "income", date = "2026-12-02", description = "Salio Halisi", amount = 30_000.0, reference = "BAL-SYNC-99", createdAt = "2026-12-02T09:00:00"),
            TransactionEntity(id = "4", type = "expense", date = "2026-12-03", description = "Kodi", amount = 40_000.0, createdAt = "2026-12-03T08:00:00")
        )

        val running = FinancialMathEngine.computeChronologicalRunningBalances(txns)
        assertEquals(100_000.0, running["1"]!!, 0.001)
        assertEquals(100_000.0, running["2"]!!, 0.001) // Transfer did not change running balance
        assertEquals(100_000.0, running["3"]!!, 0.001) // Balance sync did not distort operating running balance
        assertEquals(60_000.0, running["4"]!!, 0.001)
    }

    @Test
    fun parseCleanAmountHandlesCommasSpacesCurrencyAndInvalidInput() {
        assertEquals(50_000.0, FinancialMathEngine.parseCleanAmount("50,000"), 0.001)
        assertEquals(125_000.5, FinancialMathEngine.parseCleanAmount("125 000.50"), 0.001)
        assertEquals(10_500.0, FinancialMathEngine.parseCleanAmount("TZS 10,500"), 0.001)
        assertEquals(10.5, FinancialMathEngine.parseCleanAmount("10..5"), 0.001)
        assertEquals(0.0, FinancialMathEngine.parseCleanAmount(""), 0.001)
        assertEquals(0.0, FinancialMathEngine.parseCleanAmount("abc"), 0.001)
    }
}
