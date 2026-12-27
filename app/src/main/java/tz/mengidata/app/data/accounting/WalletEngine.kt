package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.math.abs

/**
 * Per-channel wallet balance (e.g., Taslimu, M-Pesa, Tigo Pesa, Airtel Money, Benki)
 * computed with exact BigDecimal arithmetic across every inflow, outflow, savings movement,
 * transfer, and balance sync.
 *
 * Exact invariant: totalIn - totalOut == balance (always, to 0.00).
 */
enum class WalletChannelKind {
    CASH,
    MOBILE_MONEY,
    BANK
}

data class WalletChannelBalance(
    val channelKey: String,
    val totalIn: Double = 0.0,
    val totalOut: Double = 0.0,
    val balance: Double = 0.0,
    val todayIn: Double = 0.0,
    val todayOut: Double = 0.0,
    val transactionCount: Int = 0,
    val networkFeesPaid: Double = 0.0,
    val realIn: Double = 0.0,
    val realOut: Double = 0.0,
    val savingsIn: Double = 0.0,
    val savingsOut: Double = 0.0,
    val transferIn: Double = 0.0,
    val transferOut: Double = 0.0,
    val balanceSyncIn: Double = 0.0,
    val balanceSyncOut: Double = 0.0,
    val balanceSyncNet: Double = 0.0
) {
    val kind: WalletChannelKind
        get() = WalletEngine.channelKind(channelKey)

    val isCash: Boolean
        get() = kind == WalletChannelKind.CASH

    val isDigitalAccount: Boolean
        get() = !isCash
}

/**
 * Aggregated inflow or outflow tied to a specific system module
 * (Miamala, Ankara, Bili, Bili ya Nyumbani, Depends, Akiba, Inayosubiri, Wallet).
 */
data class WalletSourceFlow(
    val sourceKey: String,
    val labelSw: String,
    val labelEn: String,
    val amount: Double = 0.0,
    val count: Int = 0,
    val isInflow: Boolean = true
) {
    fun label(language: AppLanguage): String = if (language == AppLanguage.EN) labelEn else labelSw
}

/**
 * Complete, zero-loss Master Wallet snapshot synchronized 1:1 with Dashboard and every
 * system module (Transactions, Bills, Household Bills, Invoices, Pending, Savings, Depends,
 * Network Fees, Transfers, and Balance Syncs).
 *
 * Exact Mathematical Invariants:
 * 1. sum(channels.balance) == totalBalance (liquid Wallet accounts, excluding Depends holding pocket)
 * 2. totalBalance + dependsBalance == totalCashWithDepends
 * 3. totalCashWithDepends == operatingNetBalance + balanceSyncNetAdjustment + unpairedTransferDelta
 *    == (allCashIn - allCashOut + unpairedTransferDelta)
 * 4. combinedNetWorth == totalCashWithDepends + savingsVaultTotal
 * 5. Active-period totals (periodOperatingIncome, periodRealOut, periodRealNet, etc.) match
 *    DashboardMetrics 1:1 for the selected PeriodFilter.
 */
data class WalletSnapshot(
    val totalBalance: Double = 0.0,
    val totalMoneyIn: Double = 0.0,
    val totalMoneyOut: Double = 0.0,
    val allCashIn: Double = 0.0,
    val allCashOut: Double = 0.0,
    val todayIn: Double = 0.0,
    val todayOut: Double = 0.0,
    val todayNet: Double = 0.0,
    val dependsBalance: Double = 0.0,
    val dependsTotalAdded: Double = 0.0,
    val dependsTotalSpent: Double = 0.0,
    val dependsTotalReturned: Double = 0.0,
    val dependsTodaySpent: Double = 0.0,
    val dependsCount: Int = 0,
    val totalCashWithDepends: Double = 0.0,
    val savingsVaultTotal: Double = 0.0,
    val combinedNetWorth: Double = 0.0,
    val channels: List<WalletChannelBalance> = emptyList(),
    val inflowSources: List<WalletSourceFlow> = emptyList(),
    val outflowSources: List<WalletSourceFlow> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val dependsTransactions: List<TransactionEntity> = emptyList(),
    val totalNetworkFees: Double = 0.0,
    val totalTransferVolume: Double = 0.0,
    val transferCount: Int = 0,
    val activeChannelsCount: Int = 0,
    val operatingNetBalance: Double = 0.0,
    val realMoneyIn: Double = 0.0,
    val realMoneyOut: Double = 0.0,
    val realNetOperatingBalance: Double = 0.0,
    val realTodayIn: Double = 0.0,
    val realTodayOut: Double = 0.0,
    val savingsInflow: Double = 0.0,
    val savingsOutflow: Double = 0.0,
    val savingsNetReserved: Double = 0.0,
    val coreExpensesOut: Double = 0.0,
    val billsOut: Double = 0.0,
    val householdOut: Double = 0.0,
    val dependsSpentOut: Double = 0.0,
    val balanceSyncIn: Double = 0.0,
    val balanceSyncOut: Double = 0.0,
    val balanceSyncNetAdjustment: Double = 0.0,
    val unpairedTransferDelta: Double = 0.0,
    // Active-period synchronized figures (identical 1:1 to DashboardMetrics for the selected period)
    val activePeriod: PeriodFilter = PeriodFilter.ALL,
    val periodOperatingIncome: Double = 0.0,
    val periodSavingsIn: Double = 0.0,
    val periodTotalIn: Double = 0.0,
    val periodRealOut: Double = 0.0,
    val periodSavingsOut: Double = 0.0,
    val periodTotalOut: Double = 0.0,
    val periodRealNet: Double = 0.0,
    val periodNetAfterSavings: Double = 0.0,
    val periodDirectExpenses: Double = 0.0,
    val periodBillsPaid: Double = 0.0,
    val periodHouseholdOut: Double = 0.0,
    val periodNetworkFees: Double = 0.0,
    val periodDependsSpent: Double = 0.0,
    val periodBalanceSyncNet: Double = 0.0,
    val periodTransferCount: Int = 0,
    val periodTransferVolume: Double = 0.0,
    // Full-system awareness: unpaid obligations & open receivables across Bills, Invoices & Pending
    val unpaidBillsTotal: Double = 0.0,
    val unpaidBillsCount: Int = 0,
    val overdueBillsCount: Int = 0,
    val invoiceReceivablesTotal: Double = 0.0,
    val unpaidInvoicesCount: Int = 0,
    val pendingReceivablesTotal: Double = 0.0,
    val pendingPayablesTotal: Double = 0.0,
    val pendingOpenCount: Int = 0,
    val unsyncedRecordsCount: Int = 0,
    // Cumulative all-time reference balances (always computed across all months for reference)
    val allTimeTotalBalance: Double = 0.0,
    val allTimeCashWithDepends: Double = 0.0,
    // Physical Cash (Taslimu) vs Digital Accounts (Simu & Benki) exact domain split
    // Invariant: cashBalance + digitalAccountsBalance == totalBalance
    // Invariant: mobileMoneyBalance + bankBalance == digitalAccountsBalance
    val cashBalance: Double = 0.0,
    val cashIn: Double = 0.0,
    val cashOut: Double = 0.0,
    val cashTxnCount: Int = 0,
    val digitalAccountsBalance: Double = 0.0,
    val digitalIn: Double = 0.0,
    val digitalOut: Double = 0.0,
    val digitalTxnCount: Int = 0,
    val mobileMoneyBalance: Double = 0.0,
    val bankBalance: Double = 0.0
)

object WalletEngine {

    val defaultCoreChannels: List<String> = listOf(
        "Taslimu",
        "M-Pesa",
        "Tigo Pesa",
        "Airtel Money",
        "Benki"
    )

    private val bankChannelKeys: Set<String> = setOf(
        "Benki",
        "CRDB / NMB",
        "Kadi",
        "Hundi"
    )

    fun isCashChannel(channelKey: String): Boolean =
        FormatUtils.samePaymentMethod(channelKey, "Taslimu")

    fun isBankChannel(channelKey: String): Boolean {
        val norm = FormatUtils.normalizePaymentMethod(channelKey)
        return norm in bankChannelKeys
    }

    fun isMobileOrBankChannel(channelKey: String): Boolean {
        val norm = FormatUtils.normalizePaymentMethod(channelKey)
        return !AutoAccountingEngine.isDependsMethod(norm) && !isCashChannel(norm)
    }

    fun channelKind(channelKey: String): WalletChannelKind = when {
        isCashChannel(channelKey) -> WalletChannelKind.CASH
        isBankChannel(channelKey) -> WalletChannelKind.BANK
        else -> WalletChannelKind.MOBILE_MONEY
    }

    fun channelKindLabel(channelKey: String, language: AppLanguage): String = when (channelKind(channelKey)) {
        WalletChannelKind.CASH -> tr(language, "Cash Mkononi", "Physical Cash")
        WalletChannelKind.BANK -> tr(language, "Akaunti ya Benki", "Bank Account")
        WalletChannelKind.MOBILE_MONEY -> tr(language, "Akaunti ya Simu", "Mobile Account")
    }

    /**
     * Exact BigDecimal calculation of the live balance currently sitting in
     * "Depends (Inasubiri Matumizi Binafsi)".
     */
    fun computeDependsBalance(transactions: List<TransactionEntity>): Double {
        var inDec = BigDecimal.ZERO
        var outDec = BigDecimal.ZERO
        for (t in transactions) {
            if (!AutoAccountingEngine.isDependsMethod(t.method)) continue
            val amt = FinancialMathEngine.toSafeDecimal(t.amount)
            if (amt.signum() <= 0) continue
            if (t.isIncome) {
                inDec = inDec.add(amt)
            } else {
                outDec = outDec.add(amt)
            }
        }
        return FinancialMathEngine.roundMoney(inDec.subtract(outDec))
    }

    /**
     * Exact single-pass BigDecimal summary derived directly from a list of Ledger transactions.
     * Guarantees 1:1 mathematical equality between Ledger, Wallet, and Dashboard hero totals.
     *
     * Identities:
     * - allCashIn = realIn + savingsIn + balanceSyncIn
     * - allCashOut = realOut + savingsOut + balanceSyncOut
     * - totalCashWithDepends = allCashIn - allCashOut + unpairedTransferDelta
     * - walletBalance = totalCashWithDepends - dependsBalance (== sum(channels.balance))
     */
    data class LedgerHeroTotals(
        val realIn: Double = 0.0,
        val savingsIn: Double = 0.0,
        val balanceSyncIn: Double = 0.0,
        val allCashIn: Double = 0.0,
        val realOut: Double = 0.0,
        val savingsOut: Double = 0.0,
        val balanceSyncOut: Double = 0.0,
        val allCashOut: Double = 0.0,
        val transferVolume: Double = 0.0,
        val unpairedTransferDelta: Double = 0.0,
        val balanceSyncNet: Double = 0.0,
        val dependsBalance: Double = 0.0,
        val totalCashWithDepends: Double = 0.0,
        val walletBalance: Double = 0.0
    )

    fun computeLedgerHeroTotals(transactions: List<TransactionEntity>): LedgerHeroTotals {
        var realInDec = BigDecimal.ZERO
        var savingsInDec = BigDecimal.ZERO
        var syncInDec = BigDecimal.ZERO
        var realOutDec = BigDecimal.ZERO
        var savingsOutDec = BigDecimal.ZERO
        var syncOutDec = BigDecimal.ZERO
        var transferInDec = BigDecimal.ZERO
        var transferOutDec = BigDecimal.ZERO
        var dependsInDec = BigDecimal.ZERO
        var dependsOutDec = BigDecimal.ZERO

        for (t in transactions) {
            val amtDec = FinancialMathEngine.toSafeDecimal(t.amount)
            if (amtDec.signum() <= 0) continue

            if (AutoAccountingEngine.isDependsMethod(t.method)) {
                if (t.isIncome) dependsInDec = dependsInDec.add(amtDec)
                else dependsOutDec = dependsOutDec.add(amtDec)
            }

            when (AutoAccountingEngine.classifyLedgerFlow(t)) {
                LedgerFlowKind.WALLET_TRANSFER -> {
                    if (t.isIncome) transferInDec = transferInDec.add(amtDec)
                    else transferOutDec = transferOutDec.add(amtDec)
                }
                LedgerFlowKind.BALANCE_SYNC -> {
                    if (t.isIncome) syncInDec = syncInDec.add(amtDec)
                    else syncOutDec = syncOutDec.add(amtDec)
                }
                LedgerFlowKind.OPERATING_INCOME -> {
                    realInDec = realInDec.add(amtDec)
                }
                LedgerFlowKind.SAVINGS_WITHDRAWAL_IN -> {
                    savingsInDec = savingsInDec.add(amtDec)
                }
                LedgerFlowKind.SAVINGS_DEPOSIT_OUT -> {
                    savingsOutDec = savingsOutDec.add(amtDec)
                }
                LedgerFlowKind.HOUSEHOLD_OUT,
                LedgerFlowKind.NETWORK_FEE_OUT,
                LedgerFlowKind.DEPENDS_SPEND_OUT,
                LedgerFlowKind.BILL_OUT,
                LedgerFlowKind.DIRECT_EXPENSE_OUT -> {
                    realOutDec = realOutDec.add(amtDec)
                }
            }
        }

        val allCashInDec = realInDec.add(savingsInDec).add(syncInDec)
        val allCashOutDec = realOutDec.add(savingsOutDec).add(syncOutDec)
        val unpairedTransferDec = transferInDec.subtract(transferOutDec)
        val totalCashWithDependsDec = allCashInDec.subtract(allCashOutDec).add(unpairedTransferDec)
        val dependsBalanceDec = dependsInDec.subtract(dependsOutDec)
        val walletBalanceDec = totalCashWithDependsDec.subtract(dependsBalanceDec)

        return LedgerHeroTotals(
            realIn = FinancialMathEngine.roundNonNegativeMoney(realInDec),
            savingsIn = FinancialMathEngine.roundNonNegativeMoney(savingsInDec),
            balanceSyncIn = FinancialMathEngine.roundNonNegativeMoney(syncInDec),
            allCashIn = FinancialMathEngine.roundNonNegativeMoney(allCashInDec),
            realOut = FinancialMathEngine.roundNonNegativeMoney(realOutDec),
            savingsOut = FinancialMathEngine.roundNonNegativeMoney(savingsOutDec),
            balanceSyncOut = FinancialMathEngine.roundNonNegativeMoney(syncOutDec),
            allCashOut = FinancialMathEngine.roundNonNegativeMoney(allCashOutDec),
            transferVolume = FinancialMathEngine.roundNonNegativeMoney(transferOutDec),
            unpairedTransferDelta = FinancialMathEngine.roundMoney(unpairedTransferDec),
            balanceSyncNet = FinancialMathEngine.roundMoney(syncInDec.subtract(syncOutDec)),
            dependsBalance = FinancialMathEngine.roundMoney(dependsBalanceDec),
            totalCashWithDepends = FinancialMathEngine.roundMoney(totalCashWithDependsDec),
            walletBalance = FinancialMathEngine.roundMoney(walletBalanceDec)
        )
    }

    fun computeSnapshot(
        transactions: List<TransactionEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        todayIso: String = FormatUtils.todayIso(),
        bills: List<BillEntity> = emptyList(),
        invoices: List<InvoiceWithItems> = emptyList(),
        pendingTransactions: List<PendingTransactionEntity> = emptyList(),
        period: PeriodFilter = PeriodFilter.ALL,
        pastMonthKey: String = "",
        savingsLogs: List<SavingsLogEntity>? = null
    ): WalletSnapshot {
        val referenceDate = runCatching {
            LocalDate.parse(todayIso.trim().take(10))
        }.getOrElse { LocalDate.now() }
        val resolvedPastMonthKey = if (pastMonthKey.isBlank()) {
            FormatUtils.resolvePastMonthKey("", referenceDate)
        } else {
            FormatUtils.resolvePastMonthKey(pastMonthKey, referenceDate)
        }
        val isAllTime = period == PeriodFilter.ALL

        // Compute lightweight all-time liquid & total-cash reference before period isolation
        var allTimeLiquidDec = BigDecimal.ZERO
        var allTimeDependsDec = BigDecimal.ZERO
        for (t in transactions) {
            val amtDec = FinancialMathEngine.toSafeDecimal(t.amount)
            if (amtDec.signum() <= 0) continue
            val ch = FormatUtils.normalizePaymentMethod(t.method)
            if (AutoAccountingEngine.isDependsMethod(ch)) {
                allTimeDependsDec = if (t.isIncome) allTimeDependsDec.add(amtDec) else allTimeDependsDec.subtract(amtDec)
            } else {
                allTimeLiquidDec = if (t.isIncome) allTimeLiquidDec.add(amtDec) else allTimeLiquidDec.subtract(amtDec)
            }
        }
        val allTimeTotalBalanceVal = FinancialMathEngine.roundMoney(allTimeLiquidDec)
        val allTimeCashWithDependsVal = FinancialMathEngine.roundMoney(allTimeLiquidDec.add(allTimeDependsDec))

        // Strict independent month/period isolation across every ledger & module record
        val scopedTransactions = if (isAllTime) {
            transactions
        } else {
            transactions.filter { FormatUtils.isDateInPeriod(it.date, period, resolvedPastMonthKey, referenceDate) }
        }
        val scopedBills = if (isAllTime) {
            bills
        } else {
            bills.filter { b ->
                val rawDate = when {
                    b.paid && b.paidDate.isNotBlank() -> b.paidDate
                    b.dueDate.isNotBlank() -> b.dueDate
                    else -> b.createdAt
                }
                val billDate = BillsComparisonEngine.normalizeDayIso(rawDate, todayIso)
                FormatUtils.isDateInPeriod(billDate, period, resolvedPastMonthKey, referenceDate)
            }
        }
        val scopedInvoices = if (isAllTime) {
            invoices
        } else {
            invoices.filter { inv ->
                val invDate = inv.invoice.issueDate.ifBlank { inv.invoice.createdAt.take(10) }
                FormatUtils.isDateInPeriod(invDate, period, resolvedPastMonthKey, referenceDate)
            }
        }
        val scopedPending = if (isAllTime) {
            pendingTransactions
        } else {
            pendingTransactions.filter { p ->
                val pDate = p.expectedDate.ifBlank { p.createdAt.take(10) }
                FormatUtils.isDateInPeriod(pDate, period, resolvedPastMonthKey, referenceDate)
            }
        }

        // Scoped exact BigDecimal accumulators (100% independent for active period/month!)
        var totalInDec = BigDecimal.ZERO
        var totalOutDec = BigDecimal.ZERO
        var realInDec = BigDecimal.ZERO
        var realOutDec = BigDecimal.ZERO
        var todayInDec = BigDecimal.ZERO
        var todayOutDec = BigDecimal.ZERO
        var realTodayInDec = BigDecimal.ZERO
        var realTodayOutDec = BigDecimal.ZERO
        var transferOutDec = BigDecimal.ZERO
        var transferInDec = BigDecimal.ZERO
        var transferOutCount = 0
        var balanceSyncInDec = BigDecimal.ZERO
        var balanceSyncOutDec = BigDecimal.ZERO

        // Active-period exact BigDecimal accumulators (1:1 identical with DashboardMetrics)
        var periodOpInDec = BigDecimal.ZERO
        var periodSavInDec = BigDecimal.ZERO
        var periodDirectOutDec = BigDecimal.ZERO
        var periodBillsOutDec = BigDecimal.ZERO
        var periodHouseOutDec = BigDecimal.ZERO
        var periodFeesOutDec = BigDecimal.ZERO
        var periodDependsOutDec = BigDecimal.ZERO
        var periodSavOutDec = BigDecimal.ZERO
        var periodBalanceSyncNetDec = BigDecimal.ZERO
        var periodTransferCount = 0
        var periodTransferVolDec = BigDecimal.ZERO

        // Depends (waiting pocket for personal expenses) accumulators
        var dependsInDec = BigDecimal.ZERO
        var dependsOutDec = BigDecimal.ZERO
        var dependsSpentDec = BigDecimal.ZERO
        var dependsReturnedDec = BigDecimal.ZERO
        var dependsTodaySpentDec = BigDecimal.ZERO
        var dependsTxnCount = 0

        val channelIn = LinkedHashMap<String, BigDecimal>(12)
        val channelOut = LinkedHashMap<String, BigDecimal>(12)
        val channelRealIn = HashMap<String, BigDecimal>(12)
        val channelRealOut = HashMap<String, BigDecimal>(12)
        val channelSavIn = HashMap<String, BigDecimal>(12)
        val channelSavOut = HashMap<String, BigDecimal>(12)
        val channelTransferIn = HashMap<String, BigDecimal>(12)
        val channelTransferOut = HashMap<String, BigDecimal>(12)
        val channelSyncIn = HashMap<String, BigDecimal>(12)
        val channelSyncOut = HashMap<String, BigDecimal>(12)
        val channelTodayIn = HashMap<String, BigDecimal>(12)
        val channelTodayOut = HashMap<String, BigDecimal>(12)
        val channelCount = HashMap<String, Int>(12)
        val channelFees = HashMap<String, BigDecimal>(12)

        defaultCoreChannels.forEach { ch ->
            channelIn[ch] = BigDecimal.ZERO
            channelOut[ch] = BigDecimal.ZERO
        }

        // Source-bucket accumulators (system-wide money in & out)
        val inflowAmt = HashMap<String, BigDecimal>(8)
        val inflowCnt = HashMap<String, Int>(8)
        val outflowAmt = HashMap<String, BigDecimal>(10)
        val outflowCnt = HashMap<String, Int>(10)

        fun addInflowSource(key: String, amt: BigDecimal) {
            inflowAmt[key] = (inflowAmt[key] ?: BigDecimal.ZERO).add(amt)
            inflowCnt[key] = (inflowCnt[key] ?: 0) + 1
        }

        fun addOutflowSource(key: String, amt: BigDecimal) {
            outflowAmt[key] = (outflowAmt[key] ?: BigDecimal.ZERO).add(amt)
            outflowCnt[key] = (outflowCnt[key] ?: 0) + 1
        }

        val allTxnsById = HashMap<String, TransactionEntity>(transactions.size)
        for (t in transactions) {
            allTxnsById[t.id] = t
        }

        for (t in scopedTransactions) {
            val amtDec = FinancialMathEngine.toSafeDecimal(t.amount)
            if (amtDec.signum() <= 0) continue

            val ch = FormatUtils.normalizePaymentMethod(t.method)
            val isToday = period != PeriodFilter.LAST_MONTHS && t.date == todayIso
            val inPeriod = true
            val flowKind = AutoAccountingEngine.classifyLedgerFlow(t)
            val isDependsCh = AutoAccountingEngine.isDependsMethod(ch)

            // 1. Update per-channel (or Depends reserve) physical account balances
            if (isDependsCh) {
                dependsTxnCount++
                if (t.isIncome) {
                    dependsInDec = dependsInDec.add(amtDec)
                } else {
                    dependsOutDec = dependsOutDec.add(amtDec)
                    if (flowKind == LedgerFlowKind.WALLET_TRANSFER) {
                        dependsReturnedDec = dependsReturnedDec.add(amtDec)
                    } else {
                        dependsSpentDec = dependsSpentDec.add(amtDec)
                        if (isToday) {
                            dependsTodaySpentDec = dependsTodaySpentDec.add(amtDec)
                        }
                    }
                }
            } else {
                channelCount[ch] = (channelCount[ch] ?: 0) + 1
                if (t.isIncome) {
                    channelIn[ch] = (channelIn[ch] ?: BigDecimal.ZERO).add(amtDec)
                    if (isToday) {
                        channelTodayIn[ch] = (channelTodayIn[ch] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    when (flowKind) {
                        LedgerFlowKind.WALLET_TRANSFER -> {
                            channelTransferIn[ch] = (channelTransferIn[ch] ?: BigDecimal.ZERO).add(amtDec)
                        }
                        LedgerFlowKind.BALANCE_SYNC -> {
                            channelSyncIn[ch] = (channelSyncIn[ch] ?: BigDecimal.ZERO).add(amtDec)
                        }
                        LedgerFlowKind.SAVINGS_WITHDRAWAL_IN -> {
                            channelSavIn[ch] = (channelSavIn[ch] ?: BigDecimal.ZERO).add(amtDec)
                        }
                        else -> {
                            channelRealIn[ch] = (channelRealIn[ch] ?: BigDecimal.ZERO).add(amtDec)
                        }
                    }
                } else {
                    channelOut[ch] = (channelOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                    if (isToday) {
                        channelTodayOut[ch] = (channelTodayOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    if (flowKind == LedgerFlowKind.NETWORK_FEE_OUT) {
                        channelFees[ch] = (channelFees[ch] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    when (flowKind) {
                        LedgerFlowKind.WALLET_TRANSFER -> {
                            channelTransferOut[ch] = (channelTransferOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                        }
                        LedgerFlowKind.BALANCE_SYNC -> {
                            channelSyncOut[ch] = (channelSyncOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                        }
                        LedgerFlowKind.SAVINGS_DEPOSIT_OUT -> {
                            channelSavOut[ch] = (channelSavOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                        }
                        else -> {
                            channelRealOut[ch] = (channelRealOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                        }
                    }
                }
            }

            // 2. Update unified system-wide & active-period cashflow buckets using canonical LedgerFlowKind
            when (flowKind) {
                LedgerFlowKind.WALLET_TRANSFER -> {
                    if (t.isIncome) {
                        transferInDec = transferInDec.add(amtDec)
                    } else {
                        transferOutDec = transferOutDec.add(amtDec)
                        transferOutCount++
                        if (inPeriod) {
                            periodTransferCount++
                            periodTransferVolDec = periodTransferVolDec.add(amtDec)
                        }
                    }
                }
                LedgerFlowKind.BALANCE_SYNC -> {
                    if (t.isIncome) {
                        balanceSyncInDec = balanceSyncInDec.add(amtDec)
                        if (inPeriod) periodBalanceSyncNetDec = periodBalanceSyncNetDec.add(amtDec)
                    } else {
                        balanceSyncOutDec = balanceSyncOutDec.add(amtDec)
                        if (inPeriod) periodBalanceSyncNetDec = periodBalanceSyncNetDec.subtract(amtDec)
                    }
                }
                LedgerFlowKind.OPERATING_INCOME -> {
                    totalInDec = totalInDec.add(amtDec)
                    realInDec = realInDec.add(amtDec)
                    if (isToday) {
                        todayInDec = todayInDec.add(amtDec)
                        realTodayInDec = realTodayInDec.add(amtDec)
                    }
                    if (inPeriod) periodOpInDec = periodOpInDec.add(amtDec)
                    when (t.source) {
                        "invoice" -> addInflowSource("invoice", amtDec)
                        "pending" -> addInflowSource("pending", amtDec)
                        AutoAccountingEngine.WALLET_SOURCE -> addInflowSource("wallet", amtDec)
                        else -> addInflowSource("manual", amtDec)
                    }
                }
                LedgerFlowKind.SAVINGS_WITHDRAWAL_IN -> {
                    totalInDec = totalInDec.add(amtDec)
                    if (isToday) todayInDec = todayInDec.add(amtDec)
                    if (inPeriod) periodSavInDec = periodSavInDec.add(amtDec)
                    addInflowSource("savings", amtDec)
                }
                LedgerFlowKind.NETWORK_FEE_OUT -> {
                    totalOutDec = totalOutDec.add(amtDec)
                    realOutDec = realOutDec.add(amtDec)
                    if (isToday) {
                        todayOutDec = todayOutDec.add(amtDec)
                        realTodayOutDec = realTodayOutDec.add(amtDec)
                    }
                    if (inPeriod) periodFeesOutDec = periodFeesOutDec.add(amtDec)
                    addOutflowSource("network_fee", amtDec)
                }
                LedgerFlowKind.DEPENDS_SPEND_OUT -> {
                    totalOutDec = totalOutDec.add(amtDec)
                    realOutDec = realOutDec.add(amtDec)
                    if (isToday) {
                        todayOutDec = todayOutDec.add(amtDec)
                        realTodayOutDec = realTodayOutDec.add(amtDec)
                    }
                    if (inPeriod) periodDependsOutDec = periodDependsOutDec.add(amtDec)
                    addOutflowSource("depends", amtDec)
                }
                LedgerFlowKind.HOUSEHOLD_OUT -> {
                    totalOutDec = totalOutDec.add(amtDec)
                    realOutDec = realOutDec.add(amtDec)
                    if (isToday) {
                        todayOutDec = todayOutDec.add(amtDec)
                        realTodayOutDec = realTodayOutDec.add(amtDec)
                    }
                    if (inPeriod) periodHouseOutDec = periodHouseOutDec.add(amtDec)
                    addOutflowSource("household", amtDec)
                }
                LedgerFlowKind.SAVINGS_DEPOSIT_OUT -> {
                    totalOutDec = totalOutDec.add(amtDec)
                    if (isToday) todayOutDec = todayOutDec.add(amtDec)
                    if (inPeriod) periodSavOutDec = periodSavOutDec.add(amtDec)
                    addOutflowSource("savings", amtDec)
                }
                LedgerFlowKind.BILL_OUT -> {
                    totalOutDec = totalOutDec.add(amtDec)
                    realOutDec = realOutDec.add(amtDec)
                    if (isToday) {
                        todayOutDec = todayOutDec.add(amtDec)
                        realTodayOutDec = realTodayOutDec.add(amtDec)
                    }
                    if (inPeriod) periodBillsOutDec = periodBillsOutDec.add(amtDec)
                    addOutflowSource("bill", amtDec)
                }
                LedgerFlowKind.DIRECT_EXPENSE_OUT -> {
                    totalOutDec = totalOutDec.add(amtDec)
                    realOutDec = realOutDec.add(amtDec)
                    if (isToday) {
                        todayOutDec = todayOutDec.add(amtDec)
                        realTodayOutDec = realTodayOutDec.add(amtDec)
                    }
                    if (inPeriod) periodDirectOutDec = periodDirectOutDec.add(amtDec)
                    when (t.source) {
                        "pending" -> addOutflowSource("pending", amtDec)
                        AutoAccountingEngine.WALLET_SOURCE -> addOutflowSource("wallet", amtDec)
                        else -> addOutflowSource("manual", amtDec)
                    }
                }
            }
        }

        // 3. Period-independent system awareness: Bills, Invoices & Pending obligations/receivables + sync check
        var unpaidBillsDec = BigDecimal.ZERO
        var unpaidBillsCount = 0
        var overdueBillsCount = 0
        var unsyncedCount = 0
        for (b in scopedBills) {
            if (!b.paid) {
                unpaidBillsDec = unpaidBillsDec.add(FinancialMathEngine.toSafeDecimal(b.amount))
                unpaidBillsCount++
                if (b.isOverdue) overdueBillsCount++
            } else {
                val linked = b.linkedTxnId?.let { allTxnsById[it] }
                if (linked == null || abs(FinancialMathEngine.safeMoney(linked.amount) - FinancialMathEngine.safeMoney(b.amount)) > 0.005) {
                    unsyncedCount++
                }
            }
        }

        var invoiceReceivablesDec = BigDecimal.ZERO
        var unpaidInvoicesCount = 0
        for (inv in scopedInvoices) {
            if (!inv.isDraft) {
                val balDec = FinancialMathEngine.toSafeDecimal(inv.balance)
                if (balDec.signum() > 0) {
                    invoiceReceivablesDec = invoiceReceivablesDec.add(balDec)
                    unpaidInvoicesCount++
                }
                val expectedIncomePaid = FinancialMathEngine.safeMoney(inv.effectiveLedgerIncomePaid)
                if (expectedIncomePaid > 0.005) {
                    val linked = inv.invoice.linkedTxnId?.let { allTxnsById[it] }
                    if (linked == null || abs(FinancialMathEngine.safeMoney(linked.amount) - expectedIncomePaid) > 0.005) {
                        unsyncedCount++
                    }
                }
            }
        }

        var pendingRecDec = BigDecimal.ZERO
        var pendingPayDec = BigDecimal.ZERO
        var pendingOpenCount = 0
        for (p in scopedPending) {
            if (!p.isFullyPaid) {
                pendingOpenCount++
                val remDec = FinancialMathEngine.toSafeDecimal(p.remainingAmount)
                if (p.isIncome) {
                    pendingRecDec = pendingRecDec.add(remDec)
                } else {
                    pendingPayDec = pendingPayDec.add(remDec)
                }
            }
            val paid = p.effectivePaidAmount
            val linked = p.linkedTxnId?.let { allTxnsById[it] }
            if ((paid > 0.005 && (linked == null || abs(FinancialMathEngine.safeMoney(linked.amount) - paid) > 0.005 || linked.type != p.type)) ||
                (paid <= 0.005 && linked != null && linked.source == "pending")
            ) {
                unsyncedCount++
            }
        }

        val allChannelKeys = LinkedHashSet<String>().apply {
            addAll(defaultCoreChannels)
            addAll(channelIn.keys)
            addAll(channelOut.keys)
        }

        var liquidWalletBalanceDec = BigDecimal.ZERO
        var cashBalanceDec = BigDecimal.ZERO
        var cashInDec = BigDecimal.ZERO
        var cashOutDec = BigDecimal.ZERO
        var cashTxnCount = 0
        var digitalBalanceDec = BigDecimal.ZERO
        var digitalInDec = BigDecimal.ZERO
        var digitalOutDec = BigDecimal.ZERO
        var digitalTxnCount = 0
        var mobileMoneyBalanceDec = BigDecimal.ZERO
        var bankBalanceDec = BigDecimal.ZERO

        val channels = allChannelKeys.map { key ->
            val inDec = channelIn[key] ?: BigDecimal.ZERO
            val outDec = channelOut[key] ?: BigDecimal.ZERO
            val balDec = inDec.subtract(outDec)
            val syncInCh = channelSyncIn[key] ?: BigDecimal.ZERO
            val syncOutCh = channelSyncOut[key] ?: BigDecimal.ZERO
            val cnt = channelCount[key] ?: 0
            liquidWalletBalanceDec = liquidWalletBalanceDec.add(balDec)
            when (channelKind(key)) {
                WalletChannelKind.CASH -> {
                    cashBalanceDec = cashBalanceDec.add(balDec)
                    cashInDec = cashInDec.add(inDec)
                    cashOutDec = cashOutDec.add(outDec)
                    cashTxnCount += cnt
                }
                WalletChannelKind.BANK -> {
                    digitalBalanceDec = digitalBalanceDec.add(balDec)
                    digitalInDec = digitalInDec.add(inDec)
                    digitalOutDec = digitalOutDec.add(outDec)
                    digitalTxnCount += cnt
                    bankBalanceDec = bankBalanceDec.add(balDec)
                }
                WalletChannelKind.MOBILE_MONEY -> {
                    digitalBalanceDec = digitalBalanceDec.add(balDec)
                    digitalInDec = digitalInDec.add(inDec)
                    digitalOutDec = digitalOutDec.add(outDec)
                    digitalTxnCount += cnt
                    mobileMoneyBalanceDec = mobileMoneyBalanceDec.add(balDec)
                }
            }
            WalletChannelBalance(
                channelKey = key,
                totalIn = FinancialMathEngine.roundNonNegativeMoney(inDec),
                totalOut = FinancialMathEngine.roundNonNegativeMoney(outDec),
                balance = FinancialMathEngine.roundMoney(balDec),
                todayIn = FinancialMathEngine.roundNonNegativeMoney(channelTodayIn[key] ?: BigDecimal.ZERO),
                todayOut = FinancialMathEngine.roundNonNegativeMoney(channelTodayOut[key] ?: BigDecimal.ZERO),
                transactionCount = cnt,
                networkFeesPaid = FinancialMathEngine.roundNonNegativeMoney(channelFees[key] ?: BigDecimal.ZERO),
                realIn = FinancialMathEngine.roundNonNegativeMoney(channelRealIn[key] ?: BigDecimal.ZERO),
                realOut = FinancialMathEngine.roundNonNegativeMoney(channelRealOut[key] ?: BigDecimal.ZERO),
                savingsIn = FinancialMathEngine.roundNonNegativeMoney(channelSavIn[key] ?: BigDecimal.ZERO),
                savingsOut = FinancialMathEngine.roundNonNegativeMoney(channelSavOut[key] ?: BigDecimal.ZERO),
                transferIn = FinancialMathEngine.roundNonNegativeMoney(channelTransferIn[key] ?: BigDecimal.ZERO),
                transferOut = FinancialMathEngine.roundNonNegativeMoney(channelTransferOut[key] ?: BigDecimal.ZERO),
                balanceSyncIn = FinancialMathEngine.roundNonNegativeMoney(syncInCh),
                balanceSyncOut = FinancialMathEngine.roundNonNegativeMoney(syncOutCh),
                balanceSyncNet = FinancialMathEngine.roundMoney(syncInCh.subtract(syncOutCh))
            )
        }.sortedWith(
            compareByDescending<WalletChannelBalance> { it.transactionCount > 0 }
                .thenByDescending { abs(it.balance) }
                .thenBy { defaultCoreChannels.indexOf(it.channelKey).let { idx -> if (idx < 0) 999 else idx } }
        )

        val totalIn = FinancialMathEngine.roundNonNegativeMoney(totalInDec)
        val totalOut = FinancialMathEngine.roundNonNegativeMoney(totalOutDec)
        val balanceSyncIn = FinancialMathEngine.roundNonNegativeMoney(balanceSyncInDec)
        val balanceSyncOut = FinancialMathEngine.roundNonNegativeMoney(balanceSyncOutDec)
        val balanceSyncNetDec = balanceSyncInDec.subtract(balanceSyncOutDec)
        val balanceSyncNetAdjustment = FinancialMathEngine.roundMoney(balanceSyncNetDec)
        val allCashIn = FinancialMathEngine.roundNonNegativeMoney(totalInDec.add(balanceSyncInDec))
        val allCashOut = FinancialMathEngine.roundNonNegativeMoney(totalOutDec.add(balanceSyncOutDec))
        val operatingNetBalance = FinancialMathEngine.roundMoney(totalInDec.subtract(totalOutDec))
        val unpairedTransferDelta = FinancialMathEngine.roundMoney(transferInDec.subtract(transferOutDec))
        val liquidWalletBalance = FinancialMathEngine.roundMoney(liquidWalletBalanceDec)
        val dependsBalanceDec = dependsInDec.subtract(dependsOutDec)
        val dependsBalance = FinancialMathEngine.roundMoney(dependsBalanceDec)
        val totalCashWithDepends = FinancialMathEngine.roundMoney(liquidWalletBalanceDec.add(dependsBalanceDec))
        val todayIn = FinancialMathEngine.roundNonNegativeMoney(todayInDec)
        val todayOut = FinancialMathEngine.roundNonNegativeMoney(todayOutDec)
        val todayNet = FinancialMathEngine.roundMoney(todayInDec.subtract(todayOutDec))
        val savingsInflowVal = FinancialMathEngine.roundNonNegativeMoney(inflowAmt["savings"] ?: BigDecimal.ZERO)
        val savingsOutflowVal = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["savings"] ?: BigDecimal.ZERO)
        val savingsNetReservedVal = FinancialMathEngine.subtractMoney(savingsOutflowVal, savingsInflowVal)
        val savingsTotal = when {
            isAllTime -> FinancialMathEngine.sumMoneyOf(savingsGoals) { it.currentAmount }
            savingsLogs != null -> {
                val activeGoalIds = savingsGoals.mapTo(HashSet()) { it.id }
                val periodLogs = savingsLogs.filter { log ->
                    log.savingsId in activeGoalIds &&
                        FormatUtils.isDateInPeriod(log.date, period, resolvedPastMonthKey, referenceDate)
                }
                val dep = FinancialMathEngine.sumMoneyOf(periodLogs.filter { it.type != "withdraw" }) { it.amount }
                val wdr = FinancialMathEngine.sumMoneyOf(periodLogs.filter { it.type == "withdraw" }) { it.amount }
                FinancialMathEngine.subtractNonNegative(dep, wdr)
            }
            else -> FinancialMathEngine.subtractNonNegative(savingsOutflowVal, savingsInflowVal)
        }
        val netWorth = FinancialMathEngine.addSigned(totalCashWithDepends, savingsTotal)

        val periodOpIn = FinancialMathEngine.roundNonNegativeMoney(periodOpInDec)
        val periodSavIn = FinancialMathEngine.roundNonNegativeMoney(periodSavInDec)
        val periodTotalInVal = FinancialMathEngine.addMoney(periodOpIn, periodSavIn)
        val periodDirectVal = FinancialMathEngine.roundNonNegativeMoney(periodDirectOutDec)
        val periodBillsVal = FinancialMathEngine.roundNonNegativeMoney(periodBillsOutDec)
        val periodHouseVal = FinancialMathEngine.roundNonNegativeMoney(periodHouseOutDec)
        val periodFeesVal = FinancialMathEngine.roundNonNegativeMoney(periodFeesOutDec)
        val periodDependsVal = FinancialMathEngine.roundNonNegativeMoney(periodDependsOutDec)
        val periodSavOutVal = FinancialMathEngine.roundNonNegativeMoney(periodSavOutDec)
        val periodRealOutVal = FinancialMathEngine.addAllMoney(
            periodDirectVal,
            periodBillsVal,
            periodHouseVal,
            periodFeesVal,
            periodDependsVal
        )
        val periodTotalOutVal = FinancialMathEngine.addMoney(periodRealOutVal, periodSavOutVal)
        val periodRealNetVal = FinancialMathEngine.subtractMoney(periodOpIn, periodRealOutVal)
        val periodNetAfterSavingsVal = FinancialMathEngine.subtractMoney(periodTotalInVal, periodTotalOutVal)

        val inflowSources = listOf(
            WalletSourceFlow(
                sourceKey = "manual",
                labelSw = "Mapato / Mauzo",
                labelEn = "Sales & Income",
                amount = FinancialMathEngine.roundNonNegativeMoney(inflowAmt["manual"] ?: BigDecimal.ZERO),
                count = inflowCnt["manual"] ?: 0,
                isInflow = true
            ),
            WalletSourceFlow(
                sourceKey = "invoice",
                labelSw = "Malipo ya Ankara",
                labelEn = "Invoice Payments",
                amount = FinancialMathEngine.roundNonNegativeMoney(inflowAmt["invoice"] ?: BigDecimal.ZERO),
                count = inflowCnt["invoice"] ?: 0,
                isInflow = true
            ),
            WalletSourceFlow(
                sourceKey = "pending",
                labelSw = "Pesa Inayosubiri",
                labelEn = "Pending Received",
                amount = FinancialMathEngine.roundNonNegativeMoney(inflowAmt["pending"] ?: BigDecimal.ZERO),
                count = inflowCnt["pending"] ?: 0,
                isInflow = true
            ),
            WalletSourceFlow(
                sourceKey = "savings",
                labelSw = "Kutoa Akiba",
                labelEn = "Savings Withdrawals",
                amount = savingsInflowVal,
                count = inflowCnt["savings"] ?: 0,
                isInflow = true
            ),
            WalletSourceFlow(
                sourceKey = "wallet",
                labelSw = "Weka Wallet",
                labelEn = "Wallet Deposits",
                amount = FinancialMathEngine.roundNonNegativeMoney(inflowAmt["wallet"] ?: BigDecimal.ZERO),
                count = inflowCnt["wallet"] ?: 0,
                isInflow = true
            )
        )

        val outflowSources = listOf(
            WalletSourceFlow(
                sourceKey = "depends",
                labelSw = "Matumizi Binafsi (Depends)",
                labelEn = "Personal (Depends)",
                amount = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["depends"] ?: BigDecimal.ZERO),
                count = outflowCnt["depends"] ?: 0,
                isInflow = false
            ),
            WalletSourceFlow(
                sourceKey = "household",
                labelSw = "Bili ya Nyumbani",
                labelEn = "Household Bills",
                amount = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["household"] ?: BigDecimal.ZERO),
                count = outflowCnt["household"] ?: 0,
                isInflow = false
            ),
            WalletSourceFlow(
                sourceKey = "network_fee",
                labelSw = "Makato ya Mitandao & Benki",
                labelEn = "Network & Bank Fees",
                amount = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["network_fee"] ?: BigDecimal.ZERO),
                count = outflowCnt["network_fee"] ?: 0,
                isInflow = false
            ),
            WalletSourceFlow(
                sourceKey = "manual",
                labelSw = "Matumizi Yangu",
                labelEn = "My Expenses",
                amount = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["manual"] ?: BigDecimal.ZERO),
                count = outflowCnt["manual"] ?: 0,
                isInflow = false
            ),
            WalletSourceFlow(
                sourceKey = "bill",
                labelSw = "Bili Zangu",
                labelEn = "Bills Paid",
                amount = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["bill"] ?: BigDecimal.ZERO),
                count = outflowCnt["bill"] ?: 0,
                isInflow = false
            ),
            WalletSourceFlow(
                sourceKey = "savings",
                labelSw = "Kuweka Akiba",
                labelEn = "Savings Deposits",
                amount = savingsOutflowVal,
                count = outflowCnt["savings"] ?: 0,
                isInflow = false
            ),
            WalletSourceFlow(
                sourceKey = "pending",
                labelSw = "Malipo Inayosubiri",
                labelEn = "Pending Paid",
                amount = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["pending"] ?: BigDecimal.ZERO),
                count = outflowCnt["pending"] ?: 0,
                isInflow = false
            ),
            WalletSourceFlow(
                sourceKey = "wallet",
                labelSw = "Toa Wallet",
                labelEn = "Wallet Withdrawals",
                amount = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["wallet"] ?: BigDecimal.ZERO),
                count = outflowCnt["wallet"] ?: 0,
                isInflow = false
            )
        )

        val sortedTxns = scopedTransactions.sortedWith(
            compareByDescending<TransactionEntity> { it.date }
                .thenByDescending { it.createdAt }
        )
        val dependsTxns = sortedTxns.filter {
            AutoAccountingEngine.isDependsMethod(it.method) || AutoAccountingEngine.isDependsSpend(it)
        }

        return WalletSnapshot(
            totalBalance = liquidWalletBalance,
            totalMoneyIn = totalIn,
            totalMoneyOut = totalOut,
            allCashIn = allCashIn,
            allCashOut = allCashOut,
            todayIn = todayIn,
            todayOut = todayOut,
            todayNet = todayNet,
            dependsBalance = dependsBalance,
            dependsTotalAdded = FinancialMathEngine.roundNonNegativeMoney(dependsInDec),
            dependsTotalSpent = FinancialMathEngine.roundNonNegativeMoney(dependsSpentDec),
            dependsTotalReturned = FinancialMathEngine.roundNonNegativeMoney(dependsReturnedDec),
            dependsTodaySpent = FinancialMathEngine.roundNonNegativeMoney(dependsTodaySpentDec),
            dependsCount = dependsTxnCount,
            totalCashWithDepends = totalCashWithDepends,
            savingsVaultTotal = savingsTotal,
            combinedNetWorth = netWorth,
            channels = channels,
            inflowSources = inflowSources,
            outflowSources = outflowSources,
            transactions = sortedTxns,
            dependsTransactions = dependsTxns,
            totalNetworkFees = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["network_fee"] ?: BigDecimal.ZERO),
            totalTransferVolume = FinancialMathEngine.roundNonNegativeMoney(transferOutDec),
            transferCount = transferOutCount,
            activeChannelsCount = channels.count { it.transactionCount > 0 },
            operatingNetBalance = operatingNetBalance,
            realMoneyIn = FinancialMathEngine.roundNonNegativeMoney(realInDec),
            realMoneyOut = FinancialMathEngine.roundNonNegativeMoney(realOutDec),
            realNetOperatingBalance = FinancialMathEngine.roundMoney(realInDec.subtract(realOutDec)),
            realTodayIn = FinancialMathEngine.roundNonNegativeMoney(realTodayInDec),
            realTodayOut = FinancialMathEngine.roundNonNegativeMoney(realTodayOutDec),
            savingsInflow = savingsInflowVal,
            savingsOutflow = savingsOutflowVal,
            savingsNetReserved = savingsNetReservedVal,
            coreExpensesOut = FinancialMathEngine.roundNonNegativeMoney(
                (outflowAmt["manual"] ?: BigDecimal.ZERO)
                    .add(outflowAmt["pending"] ?: BigDecimal.ZERO)
                    .add(outflowAmt["wallet"] ?: BigDecimal.ZERO)
            ),
            billsOut = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["bill"] ?: BigDecimal.ZERO),
            householdOut = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["household"] ?: BigDecimal.ZERO),
            dependsSpentOut = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["depends"] ?: BigDecimal.ZERO),
            balanceSyncIn = balanceSyncIn,
            balanceSyncOut = balanceSyncOut,
            balanceSyncNetAdjustment = balanceSyncNetAdjustment,
            unpairedTransferDelta = unpairedTransferDelta,
            activePeriod = period,
            periodOperatingIncome = periodOpIn,
            periodSavingsIn = periodSavIn,
            periodTotalIn = periodTotalInVal,
            periodRealOut = periodRealOutVal,
            periodSavingsOut = periodSavOutVal,
            periodTotalOut = periodTotalOutVal,
            periodRealNet = periodRealNetVal,
            periodNetAfterSavings = periodNetAfterSavingsVal,
            periodDirectExpenses = periodDirectVal,
            periodBillsPaid = periodBillsVal,
            periodHouseholdOut = periodHouseVal,
            periodNetworkFees = periodFeesVal,
            periodDependsSpent = periodDependsVal,
            periodBalanceSyncNet = FinancialMathEngine.roundMoney(periodBalanceSyncNetDec),
            periodTransferCount = periodTransferCount,
            periodTransferVolume = FinancialMathEngine.roundNonNegativeMoney(periodTransferVolDec),
            unpaidBillsTotal = FinancialMathEngine.roundNonNegativeMoney(unpaidBillsDec),
            unpaidBillsCount = unpaidBillsCount,
            overdueBillsCount = overdueBillsCount,
            invoiceReceivablesTotal = FinancialMathEngine.roundNonNegativeMoney(invoiceReceivablesDec),
            unpaidInvoicesCount = unpaidInvoicesCount,
            pendingReceivablesTotal = FinancialMathEngine.roundNonNegativeMoney(pendingRecDec),
            pendingPayablesTotal = FinancialMathEngine.roundNonNegativeMoney(pendingPayDec),
            pendingOpenCount = pendingOpenCount,
            unsyncedRecordsCount = unsyncedCount,
            allTimeTotalBalance = allTimeTotalBalanceVal,
            allTimeCashWithDepends = allTimeCashWithDependsVal,
            cashBalance = FinancialMathEngine.roundMoney(cashBalanceDec),
            cashIn = FinancialMathEngine.roundNonNegativeMoney(cashInDec),
            cashOut = FinancialMathEngine.roundNonNegativeMoney(cashOutDec),
            cashTxnCount = cashTxnCount,
            digitalAccountsBalance = FinancialMathEngine.roundMoney(digitalBalanceDec),
            digitalIn = FinancialMathEngine.roundNonNegativeMoney(digitalInDec),
            digitalOut = FinancialMathEngine.roundNonNegativeMoney(digitalOutDec),
            digitalTxnCount = digitalTxnCount,
            mobileMoneyBalance = FinancialMathEngine.roundMoney(mobileMoneyBalanceDec),
            bankBalance = FinancialMathEngine.roundMoney(bankBalanceDec)
        )
    }

    fun sourceBadgeLabel(txn: TransactionEntity, language: AppLanguage): String = when {
        AutoAccountingEngine.isNetworkFeeTransaction(txn) -> tr(language, "Makato", "Fee")
        AutoAccountingEngine.isDependsAllocation(txn) -> tr(language, "Depends (Subiri)", "Depends (Reserve)")
        AutoAccountingEngine.isDependsSpend(txn) -> tr(language, "Depends", "Depends")
        AutoAccountingEngine.isWalletTransfer(txn) -> tr(language, "Uhamisho", "Transfer")
        AutoAccountingEngine.isWalletBalanceSync(txn) -> tr(language, "Salio Halisi", "Balance Sync")
        txn.source == AutoAccountingEngine.WALLET_SOURCE -> tr(language, "Wallet", "Wallet")
        txn.source == "invoice" && txn.description.contains("Labour", ignoreCase = true) ->
            tr(language, "Labour · Ankara", "Invoice Labour")
        txn.source == "invoice" -> tr(language, "Ankara", "Invoice")
        txn.source == "pending" -> tr(language, "Inayosubiri", "Pending")
        AutoAccountingEngine.isHouseholdTransaction(txn) -> tr(language, "Nyumbani", "Household")
        AutoAccountingEngine.isSavingsTransaction(txn) -> tr(language, "Akiba", "Savings")
        txn.source == "bill" -> tr(language, "Bili", "Bill")
        else -> tr(language, "Miamala", "Ledger")
    }

    fun isOldRecordDate(
        dateIso: String,
        todayIso: String = FormatUtils.todayIso()
    ): Boolean {
        val clean = dateIso.trim().take(10)
        if (clean.length < 10) return false
        return clean < todayIso
    }

    fun splitRecentAndOldTransactions(
        transactions: List<TransactionEntity>,
        todayIso: String = FormatUtils.todayIso()
    ): Pair<List<TransactionEntity>, List<TransactionEntity>> {
        if (transactions.isEmpty()) return emptyList<TransactionEntity>() to emptyList()
        val recent = ArrayList<TransactionEntity>()
        val old = ArrayList<TransactionEntity>()
        for (txn in transactions) {
            if (isOldRecordDate(txn.date, todayIso)) {
                old += txn
            } else {
                recent += txn
            }
        }
        return recent to old
    }
}
