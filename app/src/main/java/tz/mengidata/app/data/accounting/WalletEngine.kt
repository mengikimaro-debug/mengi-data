package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import java.math.BigDecimal

/**
 * Per-channel wallet balance (e.g., Taslimu, M-Pesa, Tigo Pesa, Airtel Money, Benki)
 * computed with exact BigDecimal arithmetic across every inflow, outflow, and transfer.
 */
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
    val transferIn: Double = 0.0,
    val transferOut: Double = 0.0,
    val balanceSyncNet: Double = 0.0
)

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
 * Complete, zero-loss Master Wallet snapshot synchronized across the entire system.
 *
 * Invariants:
 * 1. sum(channels.balance) == totalBalance (real Wallet accounts, excluding Depends holding pocket)
 * 2. totalBalance + dependsBalance == totalCashWithDepends == (totalMoneyIn - totalMoneyOut)
 * 3. combinedNetWorth == totalCashWithDepends + savingsVaultTotal
 */
data class WalletSnapshot(
    val totalBalance: Double = 0.0,
    val totalMoneyIn: Double = 0.0,
    val totalMoneyOut: Double = 0.0,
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
    val coreExpensesOut: Double = 0.0,
    val billsOut: Double = 0.0,
    val householdOut: Double = 0.0,
    val dependsSpentOut: Double = 0.0,
    val balanceSyncNetAdjustment: Double = 0.0,
    val unpairedTransferDelta: Double = 0.0
)

object WalletEngine {

    val defaultCoreChannels: List<String> = listOf(
        "Taslimu",
        "M-Pesa",
        "Tigo Pesa",
        "Airtel Money",
        "Benki"
    )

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

    fun computeSnapshot(
        transactions: List<TransactionEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        todayIso: String = FormatUtils.todayIso()
    ): WalletSnapshot {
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
        var balanceSyncNetDec = BigDecimal.ZERO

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
        val channelTransferIn = HashMap<String, BigDecimal>(12)
        val channelTransferOut = HashMap<String, BigDecimal>(12)
        val channelSyncNet = HashMap<String, BigDecimal>(12)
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

        for (t in transactions) {
            val amtDec = FinancialMathEngine.toSafeDecimal(t.amount)
            if (amtDec.signum() <= 0) continue

            val ch = FormatUtils.normalizePaymentMethod(t.method)
            val isToday = t.date == todayIso
            val isTransfer = AutoAccountingEngine.isWalletTransfer(t)
            val isBalanceSync = AutoAccountingEngine.isWalletBalanceSync(t)
            val isDependsCh = AutoAccountingEngine.isDependsMethod(ch)

            if (isDependsCh) {
                dependsTxnCount++
                if (t.isIncome) {
                    dependsInDec = dependsInDec.add(amtDec)
                } else {
                    dependsOutDec = dependsOutDec.add(amtDec)
                    if (isTransfer) {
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
                    when {
                        isTransfer -> channelTransferIn[ch] = (channelTransferIn[ch] ?: BigDecimal.ZERO).add(amtDec)
                        isBalanceSync -> channelSyncNet[ch] = (channelSyncNet[ch] ?: BigDecimal.ZERO).add(amtDec)
                        else -> {
                            val isSavIn = t.source == "savings" || AutoAccountingEngine.isSavingsTransaction(t)
                            if (!isSavIn) {
                                channelRealIn[ch] = (channelRealIn[ch] ?: BigDecimal.ZERO).add(amtDec)
                            }
                        }
                    }
                } else {
                    channelOut[ch] = (channelOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                    if (isToday) {
                        channelTodayOut[ch] = (channelTodayOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    if (AutoAccountingEngine.isNetworkFeeTransaction(t)) {
                        channelFees[ch] = (channelFees[ch] ?: BigDecimal.ZERO).add(amtDec)
                    }
                    when {
                        isTransfer -> channelTransferOut[ch] = (channelTransferOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                        isBalanceSync -> channelSyncNet[ch] = (channelSyncNet[ch] ?: BigDecimal.ZERO).subtract(amtDec)
                        else -> {
                            val isSavOut = AutoAccountingEngine.isSavingsTransaction(t) &&
                                !AutoAccountingEngine.isHouseholdTransaction(t) &&
                                !AutoAccountingEngine.isNetworkFeeTransaction(t) &&
                                !AutoAccountingEngine.isDependsSpend(t)
                            if (!isSavOut) {
                                channelRealOut[ch] = (channelRealOut[ch] ?: BigDecimal.ZERO).add(amtDec)
                            }
                        }
                    }
                }
            }

            if (isTransfer || isBalanceSync) {
                if (isTransfer) {
                    if (t.isIncome) {
                        transferInDec = transferInDec.add(amtDec)
                    } else {
                        transferOutDec = transferOutDec.add(amtDec)
                        transferOutCount++
                    }
                } else {
                    balanceSyncNetDec = if (t.isIncome) {
                        balanceSyncNetDec.add(amtDec)
                    } else {
                        balanceSyncNetDec.subtract(amtDec)
                    }
                }
                continue
            }

            if (t.isIncome) {
                totalInDec = totalInDec.add(amtDec)
                if (isToday) todayInDec = todayInDec.add(amtDec)
                val isSavIn = t.source == "savings" || AutoAccountingEngine.isSavingsTransaction(t)
                if (!isSavIn) {
                    realInDec = realInDec.add(amtDec)
                    if (isToday) realTodayInDec = realTodayInDec.add(amtDec)
                }
                when {
                    t.source == "invoice" -> addInflowSource("invoice", amtDec)
                    t.source == "pending" -> addInflowSource("pending", amtDec)
                    isSavIn -> addInflowSource("savings", amtDec)
                    t.source == AutoAccountingEngine.WALLET_SOURCE -> addInflowSource("wallet", amtDec)
                    else -> addInflowSource("manual", amtDec)
                }
            } else {
                totalOutDec = totalOutDec.add(amtDec)
                if (isToday) todayOutDec = todayOutDec.add(amtDec)
                val isSavOut = AutoAccountingEngine.isSavingsTransaction(t) &&
                    !AutoAccountingEngine.isHouseholdTransaction(t) &&
                    !AutoAccountingEngine.isNetworkFeeTransaction(t) &&
                    !AutoAccountingEngine.isDependsSpend(t)
                if (!isSavOut) {
                    realOutDec = realOutDec.add(amtDec)
                    if (isToday) realTodayOutDec = realTodayOutDec.add(amtDec)
                }
                when {
                    AutoAccountingEngine.isNetworkFeeTransaction(t) -> addOutflowSource("network_fee", amtDec)
                    AutoAccountingEngine.isDependsSpend(t) -> addOutflowSource("depends", amtDec)
                    AutoAccountingEngine.isHouseholdTransaction(t) -> addOutflowSource("household", amtDec)
                    AutoAccountingEngine.isSavingsTransaction(t) -> addOutflowSource("savings", amtDec)
                    t.source == "bill" -> addOutflowSource("bill", amtDec)
                    t.source == "pending" -> addOutflowSource("pending", amtDec)
                    t.source == AutoAccountingEngine.WALLET_SOURCE -> addOutflowSource("wallet", amtDec)
                    else -> addOutflowSource("manual", amtDec)
                }
            }
        }

        val allChannelKeys = LinkedHashSet<String>().apply {
            addAll(defaultCoreChannels)
            addAll(channelIn.keys)
            addAll(channelOut.keys)
        }

        var liquidWalletBalanceDec = BigDecimal.ZERO
        val channels = allChannelKeys.map { key ->
            val inDec = channelIn[key] ?: BigDecimal.ZERO
            val outDec = channelOut[key] ?: BigDecimal.ZERO
            val balDec = inDec.subtract(outDec)
            liquidWalletBalanceDec = liquidWalletBalanceDec.add(balDec)
            WalletChannelBalance(
                channelKey = key,
                totalIn = FinancialMathEngine.roundNonNegativeMoney(inDec),
                totalOut = FinancialMathEngine.roundNonNegativeMoney(outDec),
                balance = FinancialMathEngine.roundMoney(balDec),
                todayIn = FinancialMathEngine.roundNonNegativeMoney(channelTodayIn[key] ?: BigDecimal.ZERO),
                todayOut = FinancialMathEngine.roundNonNegativeMoney(channelTodayOut[key] ?: BigDecimal.ZERO),
                transactionCount = channelCount[key] ?: 0,
                networkFeesPaid = FinancialMathEngine.roundNonNegativeMoney(channelFees[key] ?: BigDecimal.ZERO),
                realIn = FinancialMathEngine.roundNonNegativeMoney(channelRealIn[key] ?: BigDecimal.ZERO),
                realOut = FinancialMathEngine.roundNonNegativeMoney(channelRealOut[key] ?: BigDecimal.ZERO),
                transferIn = FinancialMathEngine.roundNonNegativeMoney(channelTransferIn[key] ?: BigDecimal.ZERO),
                transferOut = FinancialMathEngine.roundNonNegativeMoney(channelTransferOut[key] ?: BigDecimal.ZERO),
                balanceSyncNet = FinancialMathEngine.roundMoney(channelSyncNet[key] ?: BigDecimal.ZERO)
            )
        }.sortedWith(
            compareByDescending<WalletChannelBalance> { it.transactionCount > 0 }
                .thenByDescending { kotlin.math.abs(it.balance) }
                .thenBy { defaultCoreChannels.indexOf(it.channelKey).let { idx -> if (idx < 0) 999 else idx } }
        )

        val totalIn = FinancialMathEngine.roundNonNegativeMoney(totalInDec)
        val totalOut = FinancialMathEngine.roundNonNegativeMoney(totalOutDec)
        val operatingNetBalance = FinancialMathEngine.roundMoney(totalInDec.subtract(totalOutDec))
        val balanceSyncNetAdjustment = FinancialMathEngine.roundMoney(balanceSyncNetDec)
        val unpairedTransferDelta = FinancialMathEngine.roundMoney(transferInDec.subtract(transferOutDec))
        val liquidWalletBalance = FinancialMathEngine.roundMoney(liquidWalletBalanceDec)
        val dependsBalanceDec = dependsInDec.subtract(dependsOutDec)
        val dependsBalance = FinancialMathEngine.roundMoney(dependsBalanceDec)
        val totalCashWithDepends = FinancialMathEngine.roundMoney(liquidWalletBalanceDec.add(dependsBalanceDec))
        val todayIn = FinancialMathEngine.roundNonNegativeMoney(todayInDec)
        val todayOut = FinancialMathEngine.roundNonNegativeMoney(todayOutDec)
        val todayNet = FinancialMathEngine.roundMoney(todayInDec.subtract(todayOutDec))
        val savingsTotal = FinancialMathEngine.sumMoneyOf(savingsGoals) { it.currentAmount }
        val netWorth = FinancialMathEngine.addSigned(totalCashWithDepends, savingsTotal)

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
                amount = FinancialMathEngine.roundNonNegativeMoney(inflowAmt["savings"] ?: BigDecimal.ZERO),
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
                amount = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["savings"] ?: BigDecimal.ZERO),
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

        val sortedTxns = transactions.sortedWith(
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
            savingsInflow = FinancialMathEngine.roundNonNegativeMoney(inflowAmt["savings"] ?: BigDecimal.ZERO),
            savingsOutflow = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["savings"] ?: BigDecimal.ZERO),
            coreExpensesOut = FinancialMathEngine.roundNonNegativeMoney(
                (outflowAmt["manual"] ?: BigDecimal.ZERO)
                    .add(outflowAmt["pending"] ?: BigDecimal.ZERO)
                    .add(outflowAmt["wallet"] ?: BigDecimal.ZERO)
            ),
            billsOut = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["bill"] ?: BigDecimal.ZERO),
            householdOut = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["household"] ?: BigDecimal.ZERO),
            dependsSpentOut = FinancialMathEngine.roundNonNegativeMoney(outflowAmt["depends"] ?: BigDecimal.ZERO),
            balanceSyncNetAdjustment = balanceSyncNetAdjustment,
            unpairedTransferDelta = unpairedTransferDelta
        )
    }

    fun sourceBadgeLabel(txn: TransactionEntity, language: AppLanguage): String = when {
        AutoAccountingEngine.isNetworkFeeTransaction(txn) -> tr(language, "Makato", "Fee")
        AutoAccountingEngine.isDependsAllocation(txn) -> tr(language, "Depends (Subiri)", "Depends (Reserve)")
        AutoAccountingEngine.isDependsSpend(txn) -> tr(language, "Depends", "Depends")
        AutoAccountingEngine.isWalletTransfer(txn) -> tr(language, "Uhamisho", "Transfer")
        txn.source == AutoAccountingEngine.WALLET_SOURCE &&
            txn.category.equals("Marekebisho ya Salio", ignoreCase = true) ->
            tr(language, "Salio Halisi", "Balance Sync")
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
}
