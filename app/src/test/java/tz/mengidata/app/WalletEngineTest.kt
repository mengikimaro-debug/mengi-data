package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.pdf.FinancialStatementPdfGenerator
import tz.mengidata.app.i18n.PeriodFilter

class WalletEngineTest {

    @Test
    fun computeSnapshot_tracksAllSystemInflowsAndOutflowsWithZeroLoss() {
        val today = "2026-12-02"
        val txns = listOf(
            // Manual Cash sale (uses legacy "Cash" label -> must unify into "Taslimu")
            TransactionEntity(
                id = "t1",
                type = "income",
                date = today,
                description = "Mauzo ya duka",
                category = "Mauzo ya bidhaa",
                amount = 200_000.0,
                method = "Cash",
                source = "manual"
            ),
            // Paid Invoice via Benki
            TransactionEntity(
                id = "t2",
                type = "income",
                date = today,
                description = "Malipo ya ankara MD-2026-001",
                category = "Malipo ya ankara",
                amount = 300_000.0,
                method = "Benki",
                source = "invoice"
            ),
            // Direct Wallet Deposit into M-Pesa
            TransactionEntity(
                id = "t3",
                type = "income",
                date = "2026-12-01",
                description = "Weka Wallet",
                category = "Mapato mengine",
                amount = 100_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.WALLET_SOURCE
            ),
            // Paid Bill from Benki
            TransactionEntity(
                id = "t4",
                type = "expense",
                date = today,
                description = "Malipo: Kodi",
                category = "Kodi ya pango",
                amount = 120_000.0,
                method = "Benki",
                source = "bill"
            ),
            // Household Bill from Taslimu
            TransactionEntity(
                id = "t5",
                type = "expense",
                date = today,
                description = "Pesa ya Nyumbani",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                amount = 50_000.0,
                method = "Taslimu",
                source = AutoAccountingEngine.HOUSEHOLD_SOURCE
            ),
            // Savings deposit out of M-Pesa
            TransactionEntity(
                id = "t6",
                type = "expense",
                date = today,
                description = "Akiba: Dharura",
                category = "Akiba",
                amount = 40_000.0,
                method = "M-Pesa",
                source = "savings"
            )
        )
        val goals = listOf(
            SavingsGoalEntity(id = "g1", title = "Dharura", targetAmount = 500_000.0, currentAmount = 40_000.0)
        )

        val snap = WalletEngine.computeSnapshot(txns, goals, todayIso = today)

        // Master wallet totals
        assertEquals(600_000.0, snap.totalMoneyIn, 0.01)
        assertEquals(210_000.0, snap.totalMoneyOut, 0.01)
        assertEquals(390_000.0, snap.totalBalance, 0.01)
        assertEquals(430_000.0, snap.combinedNetWorth, 0.01)

        // Today totals
        assertEquals(500_000.0, snap.todayIn, 0.01)
        assertEquals(210_000.0, snap.todayOut, 0.01)
        assertEquals(290_000.0, snap.todayNet, 0.01)

        // Per-channel balances (Cash + Taslimu unified!)
        val taslimu = snap.channels.first { it.channelKey == "Taslimu" }
        val benki = snap.channels.first { it.channelKey == "Benki" }
        val mpesa = snap.channels.first { it.channelKey == "M-Pesa" }

        assertEquals(150_000.0, taslimu.balance, 0.01) // 200k - 50k
        assertEquals(180_000.0, benki.balance, 0.01)   // 300k - 120k
        assertEquals(60_000.0, mpesa.balance, 0.01)    // 100k - 40k

        // Zero-loss invariant: sum of all wallet channel balances == total master wallet balance
        val sumOfChannels = snap.channels.sumOf { it.balance }
        assertEquals(snap.totalBalance, sumOfChannels, 0.01)

        // Zero-loss invariant: Master Wallet balance == AutoAccountingEngine verifiedCashBalance
        val ledgerSummary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = goals,
            savingsLogs = emptyList(),
            pendingTransactions = emptyList(),
            currency = "TZS"
        )
        assertEquals(ledgerSummary.verifiedCashBalance, snap.totalBalance, 0.01)
    }

    @Test
    fun internalWalletTransfer_movesChannelBalancesWithoutInflatingIncomeOrExpense() {
        val today = "2026-12-02"
        val txns = listOf(
            TransactionEntity(
                id = "t_in",
                type = "income",
                date = today,
                description = "Mauzo",
                category = "Mauzo ya bidhaa",
                amount = 250_000.0,
                method = "Benki",
                source = "manual"
            ),
            // Internal transfer: 100k from Benki -> M-Pesa
            TransactionEntity(
                id = "trf_out",
                type = "expense",
                date = today,
                description = "Hamisha: Benki → M-Pesa",
                category = "Uhamisho wa Wallet",
                amount = 100_000.0,
                method = "Benki",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "trf_in"
            ),
            TransactionEntity(
                id = "trf_in",
                type = "income",
                date = today,
                description = "Hamisha: Benki → M-Pesa",
                category = "Uhamisho wa Wallet",
                amount = 100_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "trf_out"
            )
        )

        val snap = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)

        // Operating totals are NOT inflated by the internal transfer
        assertEquals(250_000.0, snap.totalMoneyIn, 0.01)
        assertEquals(0.0, snap.totalMoneyOut, 0.01)
        assertEquals(250_000.0, snap.totalBalance, 0.01)
        assertEquals(1, snap.transferCount)
        assertEquals(100_000.0, snap.totalTransferVolume, 0.01)

        // Individual wallet channels accurately reflect the transfer
        val benki = snap.channels.first { it.channelKey == "Benki" }
        val mpesa = snap.channels.first { it.channelKey == "M-Pesa" }
        assertEquals(150_000.0, benki.balance, 0.01)
        assertEquals(100_000.0, mpesa.balance, 0.01)
        assertEquals(snap.totalBalance, snap.channels.sumOf { it.balance }, 0.01)

        // Category analytics & PDF snapshot also exclude internal transfers
        val analytics = CategoryAnalyticsEngine.analyze(txns, emptyList(), PeriodFilter.ALL)
        assertEquals(250_000.0, analytics.totalIncome, 0.01)
        assertEquals(0.0, analytics.totalExpense, 0.01)

        val pdfSnap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.ALL
        )
        assertEquals(250_000.0, pdfSnap.incomeTotal, 0.01)
        assertEquals(0.0, pdfSnap.totalOutflow, 0.01)
    }

    @Test
    fun dependsReserve_deductsPersonalExpensesWithoutTouchingWallet() {
        val today = "2026-12-02"
        val txns = listOf(
            // 1. Start with 100,000 in M-Pesa Wallet
            TransactionEntity(
                id = "t_in",
                type = "income",
                date = today,
                description = "Mauzo",
                category = "Mauzo ya bidhaa",
                amount = 100_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            // 2. Withdraw 30,000 from M-Pesa -> Depends (waiting for personal expenses)
            TransactionEntity(
                id = "dep_out",
                type = "expense",
                date = today,
                description = "Wallet → Depends (M-Pesa)",
                party = AutoAccountingEngine.DEPENDS_CHANNEL,
                category = "Depends (Matumizi Binafsi)",
                amount = 30_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "dep_in"
            ),
            TransactionEntity(
                id = "dep_in",
                type = "income",
                date = today,
                description = "Depends · Inasubiri Matumizi Binafsi",
                party = "M-Pesa",
                category = "Depends (Matumizi Binafsi)",
                amount = 30_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "dep_out"
            ),
            // 3. Make a personal expense of 12,000 -> deducted from Depends (NOT Wallet!)
            TransactionEntity(
                id = "dep_spend",
                type = "expense",
                date = today,
                description = "Chakula cha mchana",
                category = "Chakula",
                amount = 12_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.DEPENDS_SOURCE
            ),
            // 4. Pay a Household Bill of 20,000 directly from M-Pesa Wallet
            TransactionEntity(
                id = "hh_bill_txn",
                type = "expense",
                date = today,
                description = "Umeme wa Nyumbani",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                amount = 20_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.HOUSEHOLD_SOURCE
            )
        )

        val snap = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)

        // M-Pesa Wallet: 100k - 30k (to Depends) - 20k (Household Bill) = 50k (NOT touched by the 12k personal expense!)
        val mpesa = snap.channels.first { it.channelKey == "M-Pesa" }
        assertEquals(50_000.0, mpesa.balance, 0.01)
        assertEquals(50_000.0, snap.totalBalance, 0.01)

        // Depends balance: 30k - 12k = 18k remaining for personal expenses
        assertEquals(18_000.0, snap.dependsBalance, 0.01)
        assertEquals(30_000.0, snap.dependsTotalAdded, 0.01)
        assertEquals(12_000.0, snap.dependsTotalSpent, 0.01)
        assertEquals(18_000.0, WalletEngine.computeDependsBalance(txns), 0.01)

        // Operating Money Out = 12k (personal from Depends) + 20k (Household Bill) = 32k (30k move to Depends is NOT double-counted!)
        assertEquals(100_000.0, snap.totalMoneyIn, 0.01)
        assertEquals(32_000.0, snap.totalMoneyOut, 0.01)

        // Zero-loss invariant: Wallet (50k) + Depends (18k) == 68k == verifiedCashBalance (100k - 32k)
        assertEquals(68_000.0, snap.totalCashWithDepends, 0.01)
        val ledgerSummary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = emptyList(),
            currency = "TZS"
        )
        assertEquals(68_000.0, ledgerSummary.verifiedCashBalance, 0.01)
        assertEquals(12_000.0, ledgerSummary.totalDirectExpenses, 0.01)
        assertEquals(20_000.0, ledgerSummary.totalHouseholdBills, 0.01)

        // Outflow buckets show both Depends personal spend and Household Bill accurately
        val dependsOutflow = snap.outflowSources.first { it.sourceKey == "depends" }
        val householdOutflow = snap.outflowSources.first { it.sourceKey == "household" }
        assertEquals(12_000.0, dependsOutflow.amount, 0.01)
        assertEquals(20_000.0, householdOutflow.amount, 0.01)
    }

    @Test
    fun walletReconciliationAndInvoiceLabourDirectCredit_keepExactBalancesAndPassThroughHistory() {
        val today = "2026-12-07"
        val labourCreditTxn = TransactionEntity(
            id = "txn_inv_labour",
            type = "income",
            date = today,
            description = "Labour Charge · Ankara MD-2026-019",
            party = "Juma Hardware",
            category = "Malipo ya ankara",
            amount = 250_000.0,
            method = "Tigo Pesa",
            source = "invoice",
            linkedId = "inv_19"
        )
        val balanceSyncTxn = TransactionEntity(
            id = "txn_bal_sync",
            type = "expense",
            date = today,
            description = "Salio Halisi (M-Pesa) · Pesa zilizotolewa awali",
            party = "M-Pesa",
            category = "Marekebisho ya Salio",
            amount = 420_000.0,
            method = "M-Pesa",
            source = AutoAccountingEngine.WALLET_SOURCE
        )
        val txns = listOf(
            // 500k passed through M-Pesa historically
            TransactionEntity(
                id = "t_mpesa_pass",
                type = "income",
                date = "2026-12-01",
                description = "Malipo ya wateja",
                category = "Mauzo ya bidhaa",
                amount = 500_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            // User reconciled M-Pesa to exact 80,000 actual balance (420,000 previously withdrawn)
            balanceSyncTxn,
            // Paid Invoice Labour Charge routed directly into Tigo Pesa Wallet
            labourCreditTxn
        )

        val snap = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)
        val mpesa = snap.channels.first { it.channelKey == "M-Pesa" }
        val tigo = snap.channels.first { it.channelKey == "Tigo Pesa" }

        // M-Pesa shows exact real balance (80,000) while preserving historical 500,000 pass-through
        assertEquals(80_000.0, mpesa.balance, 0.01)
        assertEquals(500_000.0, mpesa.totalIn, 0.01)
        assertEquals(420_000.0, mpesa.totalOut, 0.01)

        // Tigo Pesa immediately receives the 250,000 Invoice Labour Charge directly
        assertEquals(250_000.0, tigo.balance, 0.01)
        assertEquals(330_000.0, snap.totalBalance, 0.01)

        // Source badges accurately identify both entries
        assertEquals("Labour · Ankara", WalletEngine.sourceBadgeLabel(labourCreditTxn, tz.mengidata.app.i18n.AppLanguage.SW))
        assertEquals("Salio Halisi", WalletEngine.sourceBadgeLabel(balanceSyncTxn, tz.mengidata.app.i18n.AppLanguage.SW))
    }

    @Test
    fun cashAndDigitalDomainSplit_tracksCashOnHandSeparateFromMobileAndBankOnCashOut() {
        val today = "2026-12-27"
        val txns = listOf(
            // Initial M-Pesa deposit: 200,000 (Mobile Money)
            TransactionEntity(
                id = "m1",
                type = "income",
                date = today,
                description = "Malipo M-Pesa",
                category = "Mauzo ya bidhaa",
                amount = 200_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            // Initial CRDB/Benki deposit: 300,000 (Bank)
            TransactionEntity(
                id = "b1",
                type = "income",
                date = today,
                description = "Malipo Benki",
                category = "Mauzo ya bidhaa",
                amount = 300_000.0,
                method = "Benki",
                source = "manual"
            ),
            // Initial physical Cash: 50,000 (Cash)
            TransactionEntity(
                id = "c1",
                type = "income",
                date = today,
                description = "Mauzo Cash",
                category = "Mauzo ya bidhaa",
                amount = 50_000.0,
                method = "Cash",
                source = "manual"
            ),
            // Cash Out 80,000 from M-Pesa -> Taslimu + Fee 2,000
            TransactionEntity(
                id = "cashout_out",
                type = "expense",
                date = today,
                description = "Toa Cash (M-Pesa → Taslimu)",
                party = "Taslimu",
                category = "Uhamisho wa Wallet",
                amount = 80_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "cashout_in"
            ),
            TransactionEntity(
                id = "cashout_in",
                type = "income",
                date = today,
                description = "Toa Cash (M-Pesa → Taslimu)",
                party = "M-Pesa",
                category = "Uhamisho wa Wallet",
                amount = 80_000.0,
                method = "Taslimu",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "cashout_out"
            ),
            TransactionEntity(
                id = "cashout_fee",
                type = "expense",
                date = today,
                description = "Ada ya Wakala (M-Pesa)",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 2_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            )
        )

        val snap = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = today)

        // Cash Mkononi: 50,000 + 80,000 = 130,000
        assertEquals(130_000.0, snap.cashBalance, 0.01)
        // Mobile Money (M-Pesa): 200,000 - 80,000 - 2,000 = 118,000
        assertEquals(118_000.0, snap.mobileMoneyBalance, 0.01)
        // Bank (Benki): 300,000
        assertEquals(300_000.0, snap.bankBalance, 0.01)
        // Total Digital Accounts (Simu & Benki): 118,000 + 300,000 = 418,000
        assertEquals(418_000.0, snap.digitalAccountsBalance, 0.01)
        // Exact domain invariants
        assertEquals(snap.digitalAccountsBalance, snap.mobileMoneyBalance + snap.bankBalance, 0.01)
        assertEquals(snap.totalBalance, snap.cashBalance + snap.digitalAccountsBalance, 0.01)
        assertEquals(548_000.0, snap.totalBalance, 0.01)
    }

    @Test
    fun oldRecordPartitioning_separatesPastEntriesWhileKeepingTodayAndUnpaidBillsVisible() {
        val today = "2026-12-27"
        val txns = listOf(
            TransactionEntity(id = "t_today", type = "income", date = today, description = "Leo", amount = 50_000.0),
            TransactionEntity(id = "t_yday", type = "expense", date = "2026-12-26", description = "Jana", amount = 20_000.0),
            TransactionEntity(id = "t_old", type = "expense", date = "2026-12-15", description = "Zamani", amount = 10_000.0)
        )
        val (recentTxns, oldTxns) = WalletEngine.splitRecentAndOldTransactions(txns, todayIso = today)
        assertEquals(listOf("t_today"), recentTxns.map { it.id })
        assertEquals(listOf("t_yday", "t_old"), oldTxns.map { it.id })

        val bills = listOf(
            tz.mengidata.app.data.db.BillEntity(
                id = "b_old_paid",
                name = "Maji Nov/Dec",
                amount = 30_000.0,
                dueDate = "2026-12-10",
                paid = true,
                paidDate = "2026-12-10",
                billScope = "household"
            ),
            tz.mengidata.app.data.db.BillEntity(
                id = "b_old_unpaid",
                name = "Umeme Bado",
                amount = 45_000.0,
                dueDate = "2026-12-10",
                paid = false,
                billScope = "household"
            ),
            tz.mengidata.app.data.db.BillEntity(
                id = "b_today_paid",
                name = "Gesi Leo",
                amount = 25_000.0,
                dueDate = today,
                paid = true,
                paidDate = today,
                billScope = "household"
            )
        )
        val comparison = tz.mengidata.app.data.accounting.BillsComparisonEngine.analyze(
            bills = bills,
            transactions = emptyList(),
            todayIso = today,
            monthKey = "2026-12"
        )
        val (recentBillGroups, oldBillGroups) = tz.mengidata.app.data.accounting.BillsComparisonEngine.partitionRecentAndOldGroups(
            groups = comparison.householdDailyGroups,
            todayIso = today
        )
        // Today paid bill & past UNPAID bill stay in recent; past PAID bill is minimized into old
        assertEquals(setOf("bill_b_today_paid", "bill_b_old_unpaid"), recentBillGroups.flatMap { it.entries }.map { it.stableKey }.toSet())
        assertEquals(setOf("bill_b_old_paid"), oldBillGroups.flatMap { it.entries }.map { it.stableKey }.toSet())

        // Searching automatically reveals old settled items too
        val (searchRecent, searchOld) = tz.mengidata.app.data.accounting.BillsComparisonEngine.partitionRecentAndOldGroups(
            groups = comparison.householdDailyGroups,
            todayIso = today,
            searchQuery = "Maji"
        )
        assertEquals(comparison.householdDailyGroups.size, searchRecent.size)
        assertEquals(0, searchOld.size)
    }
}

