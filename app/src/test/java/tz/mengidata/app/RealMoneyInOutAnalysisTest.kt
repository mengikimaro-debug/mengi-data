package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BillsComparisonEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.PeriodFilter

class RealMoneyInOutAnalysisTest {

    @Test
    fun savingsRoundTripTransfersAndBalanceSyncDoNotInflateRealMoneyInOrOut() {
        val today = "2026-12-17"
        val txns = listOf(
            // 1. Real income: 800,000 sales + 200,000 invoice
            TransactionEntity(
                id = "inc_sales",
                type = "income",
                date = today,
                description = "Mauzo dukani",
                category = "Mauzo ya bidhaa",
                amount = 800_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            TransactionEntity(
                id = "inc_inv",
                type = "income",
                date = today,
                description = "Malipo ya ankara INV-10",
                category = "Malipo ya ankara",
                amount = 200_000.0,
                method = "Benki",
                source = "invoice"
            ),
            // 2. Savings deposit (300k) and withdrawal back to wallet (100k) — internal reserve, NOT real income/expense
            TransactionEntity(
                id = "sav_dep",
                type = "expense",
                date = today,
                description = "Weka akiba ya dharura",
                category = "Akiba",
                amount = 300_000.0,
                method = "M-Pesa",
                source = "savings"
            ),
            TransactionEntity(
                id = "sav_wdr",
                type = "income",
                date = today,
                description = "Toa Akiba: Dharura",
                category = "Akiba",
                amount = 100_000.0,
                method = "M-Pesa",
                source = "savings"
            ),
            // 3. Real expenses: 150k direct, 80k bill, 70k household, 5k network fee, 25k depends spend
            TransactionEntity(
                id = "exp_direct",
                type = "expense",
                date = today,
                description = "Manunuzi ya stock",
                category = "Manunuzi ya stock",
                amount = 150_000.0,
                method = "Benki",
                source = "manual"
            ),
            TransactionEntity(
                id = "exp_bill",
                type = "expense",
                date = today,
                description = "Malipo ya LUKU",
                category = "Umeme & maji",
                amount = 80_000.0,
                method = "M-Pesa",
                source = "bill"
            ),
            TransactionEntity(
                id = "exp_home",
                type = "expense",
                date = today,
                description = "Pesa ya Nyumbani",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                amount = 70_000.0,
                method = "Taslimu",
                source = AutoAccountingEngine.HOUSEHOLD_SOURCE
            ),
            TransactionEntity(
                id = "exp_fee",
                type = "expense",
                date = today,
                description = "Makato ya M-Pesa",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 5_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            ),
            // 4. Internal transfer to Depends (50k) + real Depends spend (25k)
            TransactionEntity(
                id = "trf_dep_out",
                type = "expense",
                date = today,
                description = "Hamisha kwenda Depends",
                category = AutoAccountingEngine.DEPENDS_CHANNEL,
                amount = 50_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "trf_dep_in"
            ),
            TransactionEntity(
                id = "trf_dep_in",
                type = "income",
                date = today,
                description = "Depends reserve",
                category = AutoAccountingEngine.DEPENDS_CHANNEL,
                amount = 50_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "trf_dep_out"
            ),
            TransactionEntity(
                id = "exp_depends",
                type = "expense",
                date = today,
                description = "Chakula kazini",
                category = "Chakula",
                amount = 25_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.DEPENDS_SOURCE
            ),
            // 5. Opening balance adjustment (BAL-SYNC) +40k on Taslimu
            TransactionEntity(
                id = "sync_open",
                type = "income",
                date = today,
                description = "Salio la awali",
                category = "Marekebisho ya Salio",
                amount = 40_000.0,
                method = "Taslimu",
                reference = "BAL-SYNC-01",
                source = AutoAccountingEngine.WALLET_SOURCE
            )
        )
        val goals = listOf(
            SavingsGoalEntity(id = "g1", title = "Dharura", targetAmount = 1_000_000.0, currentAmount = 200_000.0)
        )

        // Expected real operating numbers:
        // Real In  = 800k + 200k = 1,000,000 (100k savings withdrawal & 40k BAL-SYNC excluded!)
        // Real Out = 150k (core) + 80k (bill) + 70k (household) + 5k (fee) + 25k (depends spend) = 330,000 (300k savings deposit & 50k transfer excluded!)
        // Real Net = 1,000,000 - 330,000 = 670,000

        val wallet = WalletEngine.computeSnapshot(txns, goals, todayIso = today)
        assertEquals(1_000_000.0, wallet.realMoneyIn, 0.001)
        assertEquals(330_000.0, wallet.realMoneyOut, 0.001)
        assertEquals(670_000.0, wallet.realNetOperatingBalance, 0.001)
        assertEquals(100_000.0, wallet.savingsInflow, 0.001)
        assertEquals(300_000.0, wallet.savingsOutflow, 0.001)
        assertEquals(150_000.0, wallet.coreExpensesOut, 0.001)
        assertEquals(80_000.0, wallet.billsOut, 0.001)
        assertEquals(70_000.0, wallet.householdOut, 0.001)
        assertEquals(5_000.0, wallet.totalNetworkFees, 0.001)
        assertEquals(25_000.0, wallet.dependsSpentOut, 0.001)
        assertEquals(40_000.0, wallet.balanceSyncNetAdjustment, 0.001)
        assertEquals(25_000.0, wallet.dependsBalance, 0.001)

        val ledger = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = goals,
            savingsLogs = emptyList(),
            pendingTransactions = emptyList()
        )
        assertEquals(1_000_000.0, ledger.operatingIncome, 0.001)
        assertEquals(100_000.0, ledger.savingsWithdrawalsIn, 0.001)
        assertEquals(330_000.0, ledger.realMoneyOut, 0.001)
        assertEquals(670_000.0, ledger.realNetOperatingBalance, 0.001)
        assertEquals(150_000.0, ledger.totalCoreExpenses, 0.001)
        assertEquals(5_000.0, ledger.totalNetworkFees, 0.001)
        assertEquals(25_000.0, ledger.totalDependsSpent, 0.001)
        assertEquals(80_000.0, ledger.totalBillsPaid, 0.001)
        assertEquals(70_000.0, ledger.totalHouseholdBills, 0.001)
        assertEquals(300_000.0, ledger.totalSavingsDeposited, 0.001)

        val analytics = CategoryAnalyticsEngine.analyze(
            transactions = txns,
            categories = CategoryAnalyticsEngine.defaultCategories(),
            period = PeriodFilter.ALL
        )
        assertEquals(1_000_000.0, analytics.realOperatingIncome, 0.001)
        assertEquals(100_000.0, analytics.savingsWithdrawalsIn, 0.001)
        assertEquals(330_000.0, analytics.realOperatingExpense, 0.001)
        assertEquals(670_000.0, analytics.realOperatingNet, 0.001)
        assertEquals(80_000.0, analytics.billsPaidTotal, 0.001)
        assertEquals(5_000.0, analytics.networkFeesTotal, 0.001)
        assertEquals(25_000.0, analytics.dependsSpentTotal, 0.001)
        assertEquals(150_000.0, analytics.corePersonalExpenseTotal, 0.001)
        // Real expense breakdown strictly excludes Akiba so category shares sum to 100% of real spending
        assertFalse(analytics.realExpenseBreakdown.any { it.categoryName.equals("Akiba", ignoreCase = true) })
        assertEquals(100.0, analytics.realExpenseBreakdown.sumOf { it.sharePercent.toDouble() }, 0.5)
    }

    @Test
    fun directWalletWithdrawalWithSystemWalletCoverSyncsAllBarsAndChannels() {
        val today = "2026-12-18"
        // Scenario:
        // - M-Pesa starts with 20,000 real income
        // - Taslimu starts with 80,000 real income
        //   => System Wallet = 100,000, Real In = 100,000, Real Out = 0
        // - User withdraws 50,000 directly out of M-Pesa with System Wallet coverage enabled:
        //   1. Automatic paired cover transfer moves 30,000 from Taslimu -> M-Pesa (WALLET_TRANSFER_SOURCE)
        //   2. Direct real withdrawal expense of 50,000 on M-Pesa (WALLET_SOURCE, type = "expense")
        val ref = "WDR-TEST01"
        val txns = listOf(
            TransactionEntity(
                id = "in_mpesa",
                type = "income",
                date = today,
                description = "Mapato M-Pesa",
                category = "Mauzo ya bidhaa",
                amount = 20_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            TransactionEntity(
                id = "in_cash",
                type = "income",
                date = today,
                description = "Mapato Taslimu",
                category = "Mauzo ya bidhaa",
                amount = 80_000.0,
                method = "Taslimu",
                source = "manual"
            ),
            TransactionEntity(
                id = "cov_out",
                type = "expense",
                date = today,
                description = "Jaliza kutoka Wallet ya Mfumo (Taslimu → M-Pesa)",
                party = "M-Pesa",
                category = "Uhamisho wa Wallet",
                amount = 30_000.0,
                method = "Taslimu",
                reference = ref,
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "cov_in"
            ),
            TransactionEntity(
                id = "cov_in",
                type = "income",
                date = today,
                description = "Jaliza kutoka Wallet ya Mfumo (Taslimu → M-Pesa)",
                party = "Taslimu",
                category = "Uhamisho wa Wallet",
                amount = 30_000.0,
                method = "M-Pesa",
                reference = ref,
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "cov_out"
            ),
            TransactionEntity(
                id = "wdr_mpesa",
                type = "expense",
                date = today,
                description = "Kutoa Pesa (M-Pesa)",
                category = "Matumizi mengine",
                amount = 50_000.0,
                method = "M-Pesa",
                reference = ref,
                source = AutoAccountingEngine.WALLET_SOURCE
            )
        )

        val wallet = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)
        assertEquals(100_000.0, wallet.realMoneyIn, 0.001)
        assertEquals(50_000.0, wallet.realMoneyOut, 0.001)
        assertEquals(50_000.0, wallet.realNetOperatingBalance, 0.001)
        assertEquals(50_000.0, wallet.totalBalance, 0.001)
        assertEquals(50_000.0, wallet.totalCashWithDepends, 0.001)
        assertEquals(50_000.0, wallet.outflowSources.first { it.sourceKey == "wallet" }.amount, 0.001)

        val mpesa = wallet.channels.first { it.channelKey == "M-Pesa" }
        val cash = wallet.channels.first { it.channelKey == "Taslimu" }
        assertEquals(0.0, mpesa.balance, 0.001)
        assertEquals(20_000.0, mpesa.realIn, 0.001)
        assertEquals(50_000.0, mpesa.realOut, 0.001)
        assertEquals(30_000.0, mpesa.transferIn, 0.001)
        assertEquals(0.0, mpesa.transferOut, 0.001)

        assertEquals(50_000.0, cash.balance, 0.001)
        assertEquals(80_000.0, cash.realIn, 0.001)
        assertEquals(0.0, cash.realOut, 0.001)
        assertEquals(0.0, cash.transferIn, 0.001)
        assertEquals(30_000.0, cash.transferOut, 0.001)

        // All system engines agree 1:1 on 100k In, 50k Out, 50k Net
        val ledger = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = emptyList()
        )
        assertEquals(100_000.0, ledger.operatingIncome, 0.001)
        assertEquals(50_000.0, ledger.realMoneyOut, 0.001)
        assertEquals(50_000.0, ledger.verifiedCashBalance, 0.001)

        val analytics = CategoryAnalyticsEngine.analyze(
            transactions = txns,
            categories = CategoryAnalyticsEngine.defaultCategories(),
            period = PeriodFilter.ALL
        )
        assertEquals(100_000.0, analytics.realOperatingIncome, 0.001)
        assertEquals(50_000.0, analytics.realOperatingExpense, 0.001)
        assertEquals(50_000.0, analytics.realOperatingNet, 0.001)
    }

    @Test
    fun billsComparisonDistinguishesPaidOutOfWalletVsUnpaid() {
        val today = "2026-12-18"
        val bills = listOf(
            BillEntity(
                id = "b_paid",
                name = "Umeme",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                amount = 40_000.0,
                dueDate = today,
                paid = true,
                paidDate = today,
                method = "M-Pesa",
                billScope = AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD
            ),
            BillEntity(
                id = "b_unpaid",
                name = "Kodi",
                category = "Kodi",
                amount = 60_000.0,
                dueDate = today,
                paid = false,
                method = "Benki",
                billScope = AutoAccountingEngine.BILL_SCOPE_PERSONAL
            )
        )
        val summary = BillsComparisonEngine.analyze(
            bills = bills,
            transactions = emptyList(),
            todayIso = today,
            monthKey = "2026-12"
        )
        assertEquals(100_000.0, summary.combinedTotal, 0.001)
        assertEquals(40_000.0, summary.paidTotal, 0.001)
        assertEquals(60_000.0, summary.unpaidTotal, 0.001)
        assertEquals(40_000.0, summary.householdPaidTotal, 0.001)
        assertEquals(0.0, summary.householdUnpaidTotal, 0.001)
        assertEquals(0.0, summary.personalPaidTotal, 0.001)
        assertEquals(60_000.0, summary.personalUnpaidTotal, 0.001)
    }
}
