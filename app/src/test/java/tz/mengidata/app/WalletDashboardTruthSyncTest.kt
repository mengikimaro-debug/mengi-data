package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BusinessHealthEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsReport
import tz.mengidata.app.data.accounting.LedgerFlowKind
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.PeriodFilter

class WalletDashboardTruthSyncTest {

    @Test
    fun walletDashboardAndZeroLossLedgerAgreeToTheExactShillingAcrossAllModulesAndPeriods() {
        val today = "2026-12-18"
        val lastMonth = "2026-11-15"

        val txns = listOf(
            // Last month operating income (500k M-Pesa)
            TransactionEntity(
                id = "inc_prev",
                type = "income",
                date = lastMonth,
                description = "Mauzo Novemba",
                category = "Mauzo ya bidhaa",
                amount = 500_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            // Today operating income: 300k invoice via Benki + 200k pending received via Taslimu
            TransactionEntity(
                id = "inc_inv",
                type = "income",
                date = today,
                description = "Malipo ya ankara INV-99",
                category = "Malipo ya ankara",
                amount = 300_000.0,
                method = "Benki",
                source = "invoice",
                linkedId = "inv_99"
            ),
            TransactionEntity(
                id = "inc_pend",
                type = "income",
                date = today,
                description = "Malipo ya mteja anayesubiri",
                category = "Mapato mengine",
                amount = 200_000.0,
                method = "Taslimu",
                source = "pending",
                linkedId = "pend_in_1"
            ),
            // Savings deposit (200k M-Pesa) & withdrawal (50k M-Pesa)
            TransactionEntity(
                id = "sav_dep",
                type = "expense",
                date = today,
                description = "Weka akiba ya dharura",
                category = "Akiba",
                amount = 200_000.0,
                method = "M-Pesa",
                source = "savings"
            ),
            TransactionEntity(
                id = "sav_wdr",
                type = "income",
                date = today,
                description = "Toa Akiba: Dharura",
                category = "Akiba",
                amount = 50_000.0,
                method = "M-Pesa",
                source = "savings"
            ),
            // Paired Depends allocation: 100k M-Pesa -> Depends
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
                description = "Depends reserve",
                category = AutoAccountingEngine.DEPENDS_CHANNEL,
                amount = 100_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "dep_out"
            ),
            // Edge-case keyword overlap: Depends spend mentioning "akiba", Network fee mentioning "akiba", Household bill mentioning "akiba"
            TransactionEntity(
                id = "dep_spend",
                type = "expense",
                date = today,
                description = "Depends chakula na akiba ya nauli",
                category = "Chakula",
                amount = 30_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.DEPENDS_SOURCE
            ),
            TransactionEntity(
                id = "fee_edge",
                type = "expense",
                date = today,
                description = "Makato ya kutuma akiba",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 4_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            ),
            TransactionEntity(
                id = "hh_edge",
                type = "expense",
                date = today,
                description = "Bili ya nyumbani akiba ya maji",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                amount = 60_000.0,
                method = "Taslimu",
                source = AutoAccountingEngine.HOUSEHOLD_SOURCE,
                linkedId = "bill_hh_paid"
            ),
            // Paid business bill (90k Benki) + Direct expense (50k Taslimu)
            TransactionEntity(
                id = "bill_biz",
                type = "expense",
                date = today,
                description = "LUKU ofisini",
                category = "Umeme & maji",
                amount = 90_000.0,
                method = "Benki",
                source = "bill",
                linkedId = "bill_biz_paid"
            ),
            TransactionEntity(
                id = "exp_direct",
                type = "expense",
                date = lastMonth,
                description = "Usafiri Novemba",
                category = "Usafiri",
                amount = 50_000.0,
                method = "Taslimu",
                source = "manual"
            ),
            // Balance sync adjustment (+25k Benki, -10k Taslimu => net +15k)
            TransactionEntity(
                id = "sync_in",
                type = "income",
                date = today,
                description = "Salio Halisi Benki",
                category = "Marekebisho ya Salio",
                amount = 25_000.0,
                method = "Benki",
                reference = "BAL-SYNC",
                source = AutoAccountingEngine.WALLET_SOURCE
            ),
            TransactionEntity(
                id = "sync_out",
                type = "expense",
                date = today,
                description = "Salio Halisi Taslimu",
                category = "Marekebisho ya Salio",
                amount = 10_000.0,
                method = "Taslimu",
                reference = "BAL-SYNC",
                source = AutoAccountingEngine.WALLET_SOURCE
            )
        )

        // Verify canonical classifier handles edge-case savings keywords cleanly without misclassifying!
        assertEquals(LedgerFlowKind.DEPENDS_SPEND_OUT, AutoAccountingEngine.classifyLedgerFlow(txns.first { it.id == "dep_spend" }))
        assertEquals(LedgerFlowKind.NETWORK_FEE_OUT, AutoAccountingEngine.classifyLedgerFlow(txns.first { it.id == "fee_edge" }))
        assertEquals(LedgerFlowKind.HOUSEHOLD_OUT, AutoAccountingEngine.classifyLedgerFlow(txns.first { it.id == "hh_edge" }))
        assertEquals(LedgerFlowKind.SAVINGS_DEPOSIT_OUT, AutoAccountingEngine.classifyLedgerFlow(txns.first { it.id == "sav_dep" }))
        assertEquals(LedgerFlowKind.SAVINGS_WITHDRAWAL_IN, AutoAccountingEngine.classifyLedgerFlow(txns.first { it.id == "sav_wdr" }))

        val goals = listOf(
            SavingsGoalEntity(id = "g1", title = "Dharura", targetAmount = 1_000_000.0, currentAmount = 150_000.0)
        )
        val bills = listOf(
            BillEntity(
                id = "bill_hh_paid",
                name = "Maji nyumbani",
                amount = 60_000.0,
                dueDate = today,
                paid = true,
                paidDate = today,
                linkedTxnId = "hh_edge",
                billScope = AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD
            ),
            BillEntity(
                id = "bill_biz_paid",
                name = "LUKU",
                amount = 90_000.0,
                dueDate = today,
                paid = true,
                paidDate = today,
                linkedTxnId = "bill_biz",
                billScope = AutoAccountingEngine.BILL_SCOPE_PERSONAL
            ),
            BillEntity(
                id = "bill_unpaid",
                name = "Kodi",
                amount = 120_000.0,
                dueDate = "2026-12-25",
                paid = false,
                billScope = AutoAccountingEngine.BILL_SCOPE_PERSONAL
            )
        )
        val invoices = listOf(
            InvoiceWithItems(
                invoice = InvoiceEntity(
                    id = "inv_99",
                    number = "INV-99",
                    customerName = "Bakari",
                    issueDate = today,
                    dueDate = "2026-12-30",
                    amountPaid = 300_000.0,
                    state = "issued",
                    linkedTxnId = "inc_inv"
                ),
                items = listOf(InvoiceItemEntity(id = 1L, invoiceId = "inv_99", description = "Kazi", qty = 1.0, price = 450_000.0))
            )
        )
        val pendings = listOf(
            PendingTransactionEntity(
                id = "pend_in_1",
                type = "income",
                description = "Malipo ya mteja",
                amount = 280_000.0,
                paidAmount = 200_000.0,
                expectedDate = today,
                linkedTxnId = "inc_pend"
            ),
            PendingTransactionEntity(
                id = "pend_out_1",
                type = "expense",
                description = "Deni la msambazaji",
                amount = 75_000.0,
                paidAmount = 0.0,
                expectedDate = today
            )
        )

        // 1. ALL-TIME Snapshot
        val walletAll = WalletEngine.computeSnapshot(
            transactions = txns,
            savingsGoals = goals,
            todayIso = today,
            bills = bills,
            invoices = invoices,
            pendingTransactions = pendings,
            period = PeriodFilter.ALL
        )
        val ledger = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = bills,
            invoices = invoices,
            savingsGoals = goals,
            savingsLogs = emptyList(),
            pendingTransactions = pendings
        )

        // Exact operating totals match 1:1 between Wallet and ZeroLossLedger!
        // Real In  = 500k + 300k + 200k = 1,000,000
        // Real Out = 30k (depends) + 4k (fee) + 60k (household) + 90k (bill) + 50k (direct) = 234,000
        assertEquals(1_000_000.0, walletAll.realMoneyIn, 0.001)
        assertEquals(ledger.operatingIncome, walletAll.realMoneyIn, 0.001)
        assertEquals(234_000.0, walletAll.realMoneyOut, 0.001)
        assertEquals(ledger.realMoneyOut, walletAll.realMoneyOut, 0.001)
        assertEquals(766_000.0, walletAll.realNetOperatingBalance, 0.001)
        assertEquals(ledger.realNetOperatingBalance, walletAll.realNetOperatingBalance, 0.001)

        // Savings totals match 1:1
        assertEquals(50_000.0, walletAll.savingsInflow, 0.001)
        assertEquals(200_000.0, walletAll.savingsOutflow, 0.001)
        assertEquals(150_000.0, walletAll.savingsNetReserved, 0.001)
        assertEquals(ledger.savingsWithdrawalsIn, walletAll.savingsInflow, 0.001)
        assertEquals(ledger.totalSavingsDeposited, walletAll.savingsOutflow, 0.001)

        // Exact audit identity: allCashIn - allCashOut == totalCashWithDepends == actualWalletCashTotal!
        // allCashIn  = 1,000k + 50k (sav wdr) + 25k (sync in) = 1,075,000
        // allCashOut = 234k + 200k (sav dep) + 10k (sync out) = 444,000
        // totalCashWithDepends = 1,075,000 - 444,000 = 631,000
        // dependsBalance = 100k - 30k = 70,000
        // totalBalance (Liquid Wallet) = 631,000 - 70,000 = 561,000
        assertEquals(1_075_000.0, walletAll.allCashIn, 0.001)
        assertEquals(444_000.0, walletAll.allCashOut, 0.001)
        assertEquals(631_000.0, walletAll.totalCashWithDepends, 0.001)
        assertEquals(ledger.actualWalletCashTotal, walletAll.totalCashWithDepends, 0.001)
        assertEquals(70_000.0, walletAll.dependsBalance, 0.001)
        assertEquals(561_000.0, walletAll.totalBalance, 0.001)
        assertEquals(walletAll.allCashIn - walletAll.allCashOut - walletAll.dependsBalance, walletAll.totalBalance, 0.001)

        // Every channel satisfies totalIn - totalOut == balance, and sum(channels.balance) == totalBalance!
        walletAll.channels.forEach { ch ->
            assertEquals(ch.totalIn - ch.totalOut, ch.balance, 0.001)
        }
        assertEquals(walletAll.totalBalance, walletAll.channels.sumOf { it.balance }, 0.001)

        // Full-system awareness: Wallet knows unpaid Bills, unpaid Invoices, and open Pending items!
        assertEquals(120_000.0, walletAll.unpaidBillsTotal, 0.001)
        assertEquals(1, walletAll.unpaidBillsCount)
        assertEquals(150_000.0, walletAll.invoiceReceivablesTotal, 0.001)
        assertEquals(1, walletAll.unpaidInvoicesCount)
        assertEquals(80_000.0, walletAll.pendingReceivablesTotal, 0.001)
        assertEquals(75_000.0, walletAll.pendingPayablesTotal, 0.001)
        assertEquals(2, walletAll.pendingOpenCount)
        assertEquals(0, walletAll.unsyncedRecordsCount)

        // 2. LAST_MONTHS Period Snapshot (2026-11) — Strictly independent! Nov only, zero Dec leakage!
        val savingsLogs = listOf(
            SavingsLogEntity(id = "sl_nov", savingsId = "g1", amount = 40_000.0, type = "deposit", date = lastMonth, note = "Akiba Nov"),
            SavingsLogEntity(id = "sl_dec", savingsId = "g1", amount = 110_000.0, type = "deposit", date = today, note = "Akiba Dec")
        )
        val walletNov = WalletEngine.computeSnapshot(
            transactions = txns,
            savingsGoals = goals,
            savingsLogs = savingsLogs,
            todayIso = today,
            bills = bills,
            invoices = invoices,
            pendingTransactions = pendings,
            period = PeriodFilter.LAST_MONTHS,
            pastMonthKey = "2026-11"
        )
        // Nov has only 500k in - 50k out = 450,000 balance (independent of Dec!)
        assertEquals(450_000.0, walletNov.totalBalance, 0.001)
        assertEquals(561_000.0, walletNov.allTimeTotalBalance, 0.001)
        assertEquals(450_000.0, walletNov.channels.sumOf { it.balance }, 0.001)
        assertEquals(500_000.0, walletNov.realMoneyIn, 0.001)
        assertEquals(50_000.0, walletNov.realMoneyOut, 0.001)
        assertEquals(500_000.0, walletNov.periodOperatingIncome, 0.001)
        assertEquals(50_000.0, walletNov.periodRealOut, 0.001)
        assertEquals(450_000.0, walletNov.periodRealNet, 0.001)
        assertEquals(40_000.0, walletNov.savingsVaultTotal, 0.001)
        // Dec's unpaid bill, invoice, and pending items MUST NOT leak into Nov!
        assertEquals(0.0, walletNov.unpaidBillsTotal, 0.001)
        assertEquals(0, walletNov.unpaidBillsCount)
        assertEquals(0.0, walletNov.invoiceReceivablesTotal, 0.001)
        assertEquals(0, walletNov.unpaidInvoicesCount)
        assertEquals(0.0, walletNov.pendingReceivablesTotal, 0.001)
        assertEquals(0.0, walletNov.pendingPayablesTotal, 0.001)
        assertEquals(0, walletNov.pendingOpenCount)

        // 3. MONTH Period Snapshot (2026-12) — Strictly independent! Dec only, zero Nov leakage!
        val walletDec = WalletEngine.computeSnapshot(
            transactions = txns,
            savingsGoals = goals,
            savingsLogs = savingsLogs,
            todayIso = today,
            bills = bills,
            invoices = invoices,
            pendingTransactions = pendings,
            period = PeriodFilter.MONTH
        )
        assertEquals(500_000.0, walletDec.realMoneyIn, 0.001)
        assertEquals(184_000.0, walletDec.realMoneyOut, 0.001)
        assertEquals(316_000.0, walletDec.realNetOperatingBalance, 0.001)
        assertEquals(111_000.0, walletDec.totalBalance, 0.001)
        assertEquals(70_000.0, walletDec.dependsBalance, 0.001)
        assertEquals(181_000.0, walletDec.totalCashWithDepends, 0.001)
        assertEquals(110_000.0, walletDec.savingsVaultTotal, 0.001)
        assertEquals(120_000.0, walletDec.unpaidBillsTotal, 0.001)
        assertEquals(150_000.0, walletDec.invoiceReceivablesTotal, 0.001)
        assertEquals(2, walletDec.pendingOpenCount)
        // Exact additive conservation across independent months: Nov + Dec == All-Time!
        assertEquals(walletAll.totalBalance, walletNov.totalBalance + walletDec.totalBalance, 0.001)
        assertEquals(walletAll.realMoneyIn, walletNov.realMoneyIn + walletDec.realMoneyIn, 0.001)
        assertEquals(walletAll.realMoneyOut, walletNov.realMoneyOut + walletDec.realMoneyOut, 0.001)

        // 4. BusinessHealthEngine strict month independence (Nov vs Dec)
        val healthNov = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = invoices,
            bills = bills,
            savingsGoals = goals,
            categoryAnalytics = CategoryAnalyticsReport(),
            pendingTransactions = pendings,
            todayIso = today,
            period = PeriodFilter.LAST_MONTHS,
            pastMonthKey = "2026-11"
        )
        val healthDec = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = invoices,
            bills = bills,
            savingsGoals = goals,
            categoryAnalytics = CategoryAnalyticsReport(),
            pendingTransactions = pendings,
            todayIso = today,
            period = PeriodFilter.MONTH
        )
        // Nov profit margin = (500k - 50k) / 500k = 90%; Dec profit margin = (550k - 384k) / 550k = 30.18%
        assertEquals(90.0, healthNov.profitMarginPct, 0.2)
        assertEquals(30.18, healthDec.profitMarginPct, 0.2)
        assertEquals(0, healthNov.overdueBillsCount)
        assertEquals(0, healthNov.overdueInvoicesCount)
        // Nov has no invoices/pendings -> collectionRatePct = 100%, Dec has (300k+200k)/(450k+280k) = 500k/730k -> 68.49%
        assertEquals(100.0, healthNov.collectionRatePct, 0.2)
        assertEquals(68.49, healthDec.collectionRatePct, 0.2)

        // 5. Ledger hero totals MUST agree 1:1 with WalletSnapshot & ZeroLossLedger across every period
        val ledgerHeroAll = WalletEngine.computeLedgerHeroTotals(txns)
        assertEquals(walletAll.allCashIn, ledgerHeroAll.allCashIn, 0.001)
        assertEquals(walletAll.allCashOut, ledgerHeroAll.allCashOut, 0.001)
        assertEquals(walletAll.dependsBalance, ledgerHeroAll.dependsBalance, 0.001)
        assertEquals(walletAll.totalCashWithDepends, ledgerHeroAll.totalCashWithDepends, 0.001)
        assertEquals(ledger.actualWalletCashTotal, ledgerHeroAll.totalCashWithDepends, 0.001)
        assertEquals(walletAll.totalBalance, ledgerHeroAll.walletBalance, 0.001)
        assertEquals(
            ledgerHeroAll.allCashIn - ledgerHeroAll.allCashOut - ledgerHeroAll.dependsBalance,
            ledgerHeroAll.walletBalance,
            0.001
        )

        val novTxns = txns.filter { it.date.startsWith("2026-11") }
        val ledgerHeroNov = WalletEngine.computeLedgerHeroTotals(novTxns)
        assertEquals(walletNov.allCashIn, ledgerHeroNov.allCashIn, 0.001)
        assertEquals(walletNov.allCashOut, ledgerHeroNov.allCashOut, 0.001)
        assertEquals(walletNov.totalBalance, ledgerHeroNov.walletBalance, 0.001)
        // Nov has zero Depends, so allCashIn - allCashOut == walletBalance EXACTLY!
        assertEquals(ledgerHeroNov.allCashIn - ledgerHeroNov.allCashOut, ledgerHeroNov.walletBalance, 0.001)

        val decTxns = txns.filter { it.date.startsWith("2026-12") }
        val ledgerHeroDec = WalletEngine.computeLedgerHeroTotals(decTxns)
        assertEquals(walletDec.allCashIn, ledgerHeroDec.allCashIn, 0.001)
        assertEquals(walletDec.allCashOut, ledgerHeroDec.allCashOut, 0.001)
        assertEquals(walletDec.totalBalance, ledgerHeroDec.walletBalance, 0.001)
        assertEquals(walletDec.totalCashWithDepends, ledgerHeroDec.totalCashWithDepends, 0.001)
    }
}
