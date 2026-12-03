package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import java.math.BigDecimal
import java.util.Locale

enum class FeeChannelType {
    MOBILE_MONEY,
    BANK,
    NONE
}

data class NetworkFeeProviderSummary(
    val channelKey: String,
    val channelType: FeeChannelType,
    val totalAmount: Double = 0.0,
    val count: Int = 0,
    val sharePercent: Double = 0.0
)

data class NetworkFeeSummary(
    val totalAllTime: Double = 0.0,
    val totalInPeriod: Double = 0.0,
    val mobileNetworksTotal: Double = 0.0,
    val mobileNetworksCount: Int = 0,
    val banksTotal: Double = 0.0,
    val banksCount: Int = 0,
    val otherFeesTotal: Double = 0.0,
    val otherFeesCount: Int = 0,
    val todayTotal: Double = 0.0,
    val thisMonthTotal: Double = 0.0,
    val totalCount: Int = 0,
    val providers: List<NetworkFeeProviderSummary> = emptyList(),
    val feeTransactions: List<TransactionEntity> = emptyList()
)

object NetworkFeeEngine {

    val mobileMoneyChannels: Set<String> = setOf(
        "M-Pesa",
        "Tigo Pesa",
        "Airtel Money",
        "HaloPesa",
        "AzamPesa",
        "T-Pesa",
        "Lipa Namba"
    )

    val bankChannels: Set<String> = setOf(
        "Benki",
        "CRDB / NMB",
        "Kadi"
    )

    val feeBearingChannels: List<String> = listOf(
        "M-Pesa",
        "Tigo Pesa",
        "Airtel Money",
        "HaloPesa",
        "AzamPesa",
        "T-Pesa",
        "Benki",
        "CRDB / NMB",
        "Kadi",
        "Lipa Namba"
    )

    fun classifyChannel(method: String): FeeChannelType {
        val normalized = FormatUtils.normalizePaymentMethod(method)
        return when {
            normalized in mobileMoneyChannels -> FeeChannelType.MOBILE_MONEY
            normalized in bankChannels -> FeeChannelType.BANK
            else -> FeeChannelType.NONE
        }
    }

    fun hasFeeByDefault(method: String): Boolean = classifyChannel(method) != FeeChannelType.NONE

    fun channelTypeLabel(type: FeeChannelType, language: AppLanguage): String = when (type) {
        FeeChannelType.MOBILE_MONEY -> tr(language, "Mtandao wa Simu", "Mobile Network")
        FeeChannelType.BANK -> tr(language, "Benki / Kadi", "Bank / Card")
        FeeChannelType.NONE -> tr(language, "Nyingine", "Other")
    }

    /**
     * Exact Tanzania Mobile Money & Bank fee lookup from official provider tariff schedules
     * (including operator service charge + statutory government levy where applicable).
     */
    fun estimateSuggestedFee(
        channel: String,
        amount: Double,
        currency: String = "TZS",
        operationType: FeeOperationType = FeeOperationType.CASH_OUT
    ): Double {
        return TanzaniaTariffSchedule.quote(
            channel = channel,
            amount = amount,
            operationType = operationType,
            currency = currency
        ).totalFee
    }

    fun computeSummary(
        transactions: List<TransactionEntity>,
        period: PeriodFilter = PeriodFilter.ALL,
        pastMonthKey: String = FormatUtils.previousMonthKey(),
        todayIso: String = FormatUtils.todayIso()
    ): NetworkFeeSummary {
        val currentMonthKey = FormatUtils.monthKey(todayIso)
        var allTimeDec = BigDecimal.ZERO
        var periodDec = BigDecimal.ZERO
        var mobileDec = BigDecimal.ZERO
        var mobileCount = 0
        var bankDec = BigDecimal.ZERO
        var bankCount = 0
        var otherDec = BigDecimal.ZERO
        var otherCount = 0
        var todayDec = BigDecimal.ZERO
        var monthDec = BigDecimal.ZERO

        val providerAmt = LinkedHashMap<String, BigDecimal>(12)
        val providerCount = HashMap<String, Int>(12)
        val periodFeeTxns = ArrayList<TransactionEntity>()

        for (t in transactions) {
            if (!AutoAccountingEngine.isNetworkFeeTransaction(t)) continue
            val amt = FinancialMathEngine.toSafeDecimal(t.amount)
            if (amt.signum() <= 0) continue

            allTimeDec = allTimeDec.add(amt)
            if (t.date == todayIso) {
                todayDec = todayDec.add(amt)
            }
            if (FormatUtils.monthKey(t.date) == currentMonthKey) {
                monthDec = monthDec.add(amt)
            }

            if (!FormatUtils.isDateInPeriod(t.date, period, pastMonthKey)) continue

            periodDec = periodDec.add(amt)
            periodFeeTxns.add(t)

            val ch = resolveFeeChannel(t)
            val chType = classifyChannel(ch)
            providerAmt[ch] = (providerAmt[ch] ?: BigDecimal.ZERO).add(amt)
            providerCount[ch] = (providerCount[ch] ?: 0) + 1

            when (chType) {
                FeeChannelType.MOBILE_MONEY -> {
                    mobileDec = mobileDec.add(amt)
                    mobileCount++
                }
                FeeChannelType.BANK -> {
                    bankDec = bankDec.add(amt)
                    bankCount++
                }
                FeeChannelType.NONE -> {
                    otherDec = otherDec.add(amt)
                    otherCount++
                }
            }
        }

        val periodTotal = FinancialMathEngine.roundNonNegativeMoney(periodDec)
        val providers = providerAmt.entries.map { (ch, dec) ->
            val amtVal = FinancialMathEngine.roundNonNegativeMoney(dec)
            val share = if (periodTotal > 0.005) (amtVal / periodTotal) * 100.0 else 0.0
            NetworkFeeProviderSummary(
                channelKey = ch,
                channelType = classifyChannel(ch),
                totalAmount = amtVal,
                count = providerCount[ch] ?: 0,
                sharePercent = share
            )
        }.sortedByDescending { it.totalAmount }

        val sortedTxns = periodFeeTxns.sortedWith(
            compareByDescending<TransactionEntity> { it.date }
                .thenByDescending { it.createdAt }
        )

        return NetworkFeeSummary(
            totalAllTime = FinancialMathEngine.roundNonNegativeMoney(allTimeDec),
            totalInPeriod = periodTotal,
            mobileNetworksTotal = FinancialMathEngine.roundNonNegativeMoney(mobileDec),
            mobileNetworksCount = mobileCount,
            banksTotal = FinancialMathEngine.roundNonNegativeMoney(bankDec),
            banksCount = bankCount,
            otherFeesTotal = FinancialMathEngine.roundNonNegativeMoney(otherDec),
            otherFeesCount = otherCount,
            todayTotal = FinancialMathEngine.roundNonNegativeMoney(todayDec),
            thisMonthTotal = FinancialMathEngine.roundNonNegativeMoney(monthDec),
            totalCount = sortedTxns.size,
            providers = providers,
            feeTransactions = sortedTxns
        )
    }

    private fun resolveFeeChannel(txn: TransactionEntity): String {
        val normMethod = FormatUtils.normalizePaymentMethod(txn.method)
        if (classifyChannel(normMethod) != FeeChannelType.NONE) return normMethod
        val text = "${txn.description} ${txn.party}".lowercase(Locale.ROOT)
        return when {
            text.contains("m-pesa") || text.contains("mpesa") -> "M-Pesa"
            text.contains("tigo") || text.contains("mixx") -> "Tigo Pesa"
            text.contains("airtel") -> "Airtel Money"
            text.contains("halo") -> "HaloPesa"
            text.contains("azam") -> "AzamPesa"
            text.contains("t-pesa") || text.contains("tpesa") -> "T-Pesa"
            text.contains("crdb") || text.contains("nmb") -> "CRDB / NMB"
            text.contains("benki") || text.contains("bank") -> "Benki"
            text.contains("kadi") || text.contains("card") -> "Kadi"
            else -> normMethod
        }
    }
}
