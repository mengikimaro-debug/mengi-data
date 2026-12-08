package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BillsComparisonEngine
import tz.mengidata.app.data.accounting.BusinessHealthEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.pdf.FinancialStatementPdfGenerator
import tz.mengidata.app.i18n.PeriodFilter

class AutoAccountingZeroPhantomTest {

    @Test
    fun emptySystemProducesStrictlyZeroAcrossAllAccountingEngines() {
        val today = "2026-12-08"

        val wallet = WalletEngine.computeSnapshot(emptyList(), emptyList(), todayIso = today)
        assertEquals(0.0, wallet.totalMoneyIn, 0.001)
        assertEquals(0.0, wallet.totalMoneyOut, 0.001)
        assertEquals(0.0, wallet.totalBalance, 0.001)
        assertEquals(0.0, wallet.dependsBalance, 0.001)
        assertEquals(0.0, wallet.combinedNetWorth, 0.001)

        val zeroLoss = AutoAccountingEngine.computeZeroLossSummary(
            transactions = emptyList(),
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = emptyList()
        )
        assertEquals(0.0, zeroLoss.totalMoneyIn, 0.001)
        assertEquals(0.0, zeroLoss.totalMoneyOut, 0.001)
        assertEquals(0.0, zeroLoss.verifiedCashBalance, 0.001)
        assertEquals(0.0, zeroLoss.netSavingsBalance, 0.001)
        assertEquals(0, zeroLoss.missingSyncCount)

        val categories = CategoryAnalyticsEngine.analyze(emptyList(), CategoryAnalyticsEngine.defaultCategories(), PeriodFilter.ALL)
        assertEquals(0.0, categories.totalIncome, 0.001)
        assertEquals(0.0, categories.totalExpense, 0.001)
        assertEquals(0.0, categories.netResult, 0.001)
        assertEquals(0, categories.totalTransactionsAnalyzed)

        val bills = BillsComparisonEngine.analyze(emptyList(), emptyList(), todayIso = today)
        assertEquals(0.0, bills.householdTotal, 0.001)
        assertEquals(0.0, bills.personalTotal, 0.001)
        assertEquals(0, bills.householdCount)
        assertEquals(0, bills.personalCount)

        val fees = NetworkFeeEngine.computeSummary(emptyList(), PeriodFilter.ALL, todayIso = today)
        assertEquals(0.0, fees.totalAllTime, 0.001)
        assertEquals(0.0, fees.totalInPeriod, 0.001)
        assertEquals(0, fees.totalCount)

        val health = BusinessHealthEngine.evaluate(
            transactions = emptyList(),
            invoices = emptyList(),
            bills = emptyList(),
            savingsGoals = emptyList(),
            categoryAnalytics = categories,
            todayIso = today
        )
        assertEquals(0, health.score)
        assertEquals(0.0, health.collectionRatePct, 0.001)
        assertEquals(0.0, health.profitMarginPct, 0.001)
        assertEquals(0.0, health.cashRunwayMonths, 0.001)

        val pdfSnap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = emptyList(),
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.ALL
        )
        assertEquals(0.0, pdfSnap.incomeTotal, 0.001)
        assertEquals(0.0, pdfSnap.totalOutflow, 0.001)
        assertEquals(0.0, pdfSnap.netBalance, 0.001)
    }

    @Test
    fun walletBalanceSyncAndInternalTransfersNeverFabricateIncomeExpensesOrBills() {
        val today = "2026-12-08"

        val realSale = TransactionEntity(
            id = "txn_real_sale",
            type = "income",
            date = today,
            description = "Mauzo halisi",
            category = "Mauzo ya bidhaa",
            amount = 500_000.0,
            method = "M-Pesa",
            source = "manual"
        )
        val realExpense = TransactionEntity(
            id = "txn_real_exp",
            type = "expense",
            date = today,
            description = "Usafiri kazini",
            category = "Usafiri",
            amount = 50_000.0,
            method = "M-Pesa",
            source = "manual"
        )
        // Internal transfer: 200k M-Pesa -> Tigo Pesa
        val trfOut = TransactionEntity(
            id = "txn_trf_out",
            type = "expense",
            date = today,
            description = "Hamisha: M-Pesa → Tigo Pesa",
            category = "Uhamisho wa Wallet",
            amount = 200_000.0,
            method = "M-Pesa",
            source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
            linkedId = "txn_trf_in"
        )
        val trfIn = TransactionEntity(
            id = "txn_trf_in",
            type = "income",
            date = today,
            description = "Hamisha: M-Pesa → Tigo Pesa",
            category = "Uhamisho wa Wallet",
            amount = 200_000.0,
            method = "Tigo Pesa",
            source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
            linkedId = "txn_trf_out"
        )
        // Balance calibration: user says actual M-Pesa balance is 100k (150k previously withdrawn)
        val balSyncOut = TransactionEntity(
            id = "txn_bal_sync_1",
            type = "expense",
            date = today,
            description = "Salio Halisi (M-Pesa) · Pesa zilizotolewa awali",
            party = "M-Pesa",
            category = "Marekebisho ya Salio",
            amount = 150_000.0,
            method = "M-Pesa",
            reference = "BAL-SYNC",
            source = AutoAccountingEngine.WALLET_SOURCE
        )

        assertTrue(AutoAccountingEngine.isWalletBalanceSync(balSyncOut))
        assertFalse(AutoAccountingEngine.isWalletBalanceSync(realSale))
        assertFalse(AutoAccountingEngine.isWalletBalanceSync(realExpense))

        val txns = listOf(realSale, realExpense, trfOut, trfIn, balSyncOut)

        // 1. Wallet channels reflect EXACT real money in M-Pesa (100k) and Tigo Pesa (200k),
        //    while operational Money In / Money Out strictly match real user transactions (500k in, 50k out)
        val wallet = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)
        assertEquals(100_000.0, wallet.channels.first { it.channelKey == "M-Pesa" }.balance, 0.01)
        assertEquals(200_000.0, wallet.channels.first { it.channelKey == "Tigo Pesa" }.balance, 0.01)
        assertEquals(300_000.0, wallet.totalBalance, 0.01)
        assertEquals(500_000.0, wallet.totalMoneyIn, 0.01)
        assertEquals(50_000.0, wallet.totalMoneyOut, 0.01)

        val zeroLoss = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList()
        )
        assertEquals(500_000.0, zeroLoss.totalMoneyIn, 0.01)
        assertEquals(50_000.0, zeroLoss.totalMoneyOut, 0.01)
        assertEquals(450_000.0, zeroLoss.verifiedCashBalance, 0.01)

        // 2. Category Analytics shows strictly 500k income and 50k expense (NOT 700k or 400k!)
        val catReport = CategoryAnalyticsEngine.analyze(txns, CategoryAnalyticsEngine.defaultCategories(), PeriodFilter.ALL)
        assertEquals(500_000.0, catReport.totalIncome, 0.01)
        assertEquals(50_000.0, catReport.totalExpense, 0.01)
        assertEquals(450_000.0, catReport.netResult, 0.01)
        assertEquals(2, catReport.totalTransactionsAnalyzed)

        // 3. Bills Comparison does NOT treat BAL-SYNC or transfer as a personal bill
        val billsReport = BillsComparisonEngine.analyze(emptyList(), txns, todayIso = today)
        assertEquals(50_000.0, billsReport.personalTotal, 0.01)
        assertEquals(1, billsReport.personalCount)
        assertEquals(0.0, billsReport.householdTotal, 0.01)

        // 4. Business Health computes exact 90% profit margin ((500k - 50k) / 500k), NOT distorted by transfers or BAL-SYNC
        val health = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = emptyList(),
            bills = emptyList(),
            savingsGoals = emptyList(),
            categoryAnalytics = catReport,
            todayIso = today
        )
        assertEquals(90.0, health.profitMarginPct, 0.01)
        // Net cash = 450k, monthly burn = 50k -> exact 9.0 months runway (NOT distorted by transfers or BAL-SYNC!)
        assertEquals(9.0, health.cashRunwayMonths, 0.01)

        // 5. Financial Statement PDF shows strictly 500k income and 50k outflow
        val pdfSnap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.ALL
        )
        assertEquals(500_000.0, pdfSnap.incomeTotal, 0.01)
        assertEquals(50_000.0, pdfSnap.totalOutflow, 0.01)
        assertEquals(450_000.0, pdfSnap.netBalance, 0.01)
    }

    @Test
    fun mixedMaterialAndLabourInvoiceNeverInflatesLedgerWithMaterialCosts() {
        val invWithItems = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_cctv",
                number = "MD-2026-099",
                customerName = "Baraka Tech",
                issueDate = "2026-12-08",
                state = "issued",
                amountPaid = 1_450_000.0,
                paidDate = "2026-12-08",
                linkedTxnId = "txn_inv_labour_99"
            ),
            items = listOf(
                InvoiceItemEntity(invoiceId = "inv_cctv", description = "CCTV NVR & Cameras", qty = 1.0, price = 1_200_000.0, position = 0),
                InvoiceItemEntity(invoiceId = "inv_cctv", description = "Labour Charge (Ufundi)", qty = 1.0, price = 250_000.0, position = 1)
            )
        )

        // Effective ledger income MUST strictly equal the 250k Labour Charge, never the 1.45M invoice gross total
        assertEquals(250_000.0, invWithItems.effectiveLedgerIncomePaid, 0.01)

        val labourTxn = TransactionEntity(
            id = "txn_inv_labour_99",
            type = "income",
            date = "2026-12-08",
            description = "Labour Charge · Ankara MD-2026-099",
            party = "Baraka Tech",
            category = "Malipo ya ankara",
            amount = 250_000.0,
            method = "Tigo Pesa",
            source = "invoice",
            linkedId = "inv_cctv"
        )
        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = listOf(labourTxn),
            bills = emptyList(),
            invoices = listOf(invWithItems),
            savingsGoals = emptyList(),
            savingsLogs = emptyList()
        )
        assertEquals(0, summary.missingSyncCount)
        assertEquals(250_000.0, summary.totalMoneyIn, 0.01)
    }

    @Test
    fun exactUserAddedTransactionsProduceIdenticalInOutRemainingAcrossAllEngines() {
        val today = "2026-12-08"
        val txns = listOf(
            TransactionEntity(
                id = "t_in_1",
                type = "income",
                date = today,
                description = "Malipo ya mteja",
                category = "Mauzo ya bidhaa",
                amount = 175_500.0,
                method = "M-Pesa",
                source = "manual"
            ),
            TransactionEntity(
                id = "t_out_personal",
                type = "expense",
                date = today,
                description = "Nauli na chakula",
                category = "Usafiri",
                amount = 32_250.0,
                method = "M-Pesa",
                source = "manual"
            ),
            TransactionEntity(
                id = "t_out_household",
                type = "expense",
                date = today,
                description = "Umeme nyumbani",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                amount = 41_000.0,
                method = "Tigo Pesa",
                source = AutoAccountingEngine.HOUSEHOLD_SOURCE
            ),
            TransactionEntity(
                id = "t_out_savings",
                type = "expense",
                date = today,
                description = "Akiba ya mwezi",
                category = "Akiba",
                amount = 25_000.0,
                method = "Benki",
                source = "savings"
            )
        )

        val expectedIn = 175_500.0
        val expectedOut = 98_250.0 // 32,250 + 41,000 + 25,000
        val expectedRemaining = 77_250.0 // 175,500 - 98,250

        val wallet = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)
        assertEquals(expectedIn, wallet.totalMoneyIn, 0.001)
        assertEquals(expectedOut, wallet.totalMoneyOut, 0.001)
        assertEquals(expectedRemaining, wallet.totalBalance, 0.001)

        val zeroLoss = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList()
        )
        assertEquals(expectedIn, zeroLoss.totalMoneyIn, 0.001)
        assertEquals(expectedOut, zeroLoss.totalMoneyOut, 0.001)
        assertEquals(expectedRemaining, zeroLoss.verifiedCashBalance, 0.001)

        val catReport = CategoryAnalyticsEngine.analyze(txns, CategoryAnalyticsEngine.defaultCategories(), PeriodFilter.ALL)
        assertEquals(expectedIn, catReport.totalIncome, 0.001)
        assertEquals(expectedOut, catReport.totalExpense, 0.001)
        assertEquals(expectedRemaining, catReport.netResult, 0.001)

        val pdfSnap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.ALL
        )
        assertEquals(expectedIn, pdfSnap.incomeTotal, 0.001)
        assertEquals(expectedOut, pdfSnap.totalOutflow, 0.001)
        assertEquals(expectedRemaining, pdfSnap.netBalance, 0.001)
    }
}
