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
    val cashOutTotal: Double = 0.0,
    val cashOutCount: Int = 0,
    val sendTotal: Double = 0.0,
    val sendCount: Int = 0,
    val lipaNambaTotal: Double = 0.0,
    val lipaNambaCount: Int = 0,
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

    private val extraBankTokens = setOf(
        "nbc", "stanbic", "absa", "equity", "exim", "dtb", "kcb",
        "azania", "ncba", "pbz", "tcb", "tpb", "i&m", "stanchart",
        "standard chartered", "akiba", "accessbank", "barclays"
    )

    fun classifyChannel(method: String): FeeChannelType {
        val normalized = FormatUtils.normalizePaymentMethod(method)
        val lower = normalized.lowercase(Locale.ROOT)
        return when {
            normalized in mobileMoneyChannels -> FeeChannelType.MOBILE_MONEY
            normalized in bankChannels -> FeeChannelType.BANK
            extraBankTokens.any { lower.contains(it) } || lower.contains("bank") || lower.contains("benki") -> FeeChannelType.BANK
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

    private val feeExemptCategoryKeys: Set<String> = setOf(
        "mtandao & simu",
        "internet & simu",
        "internet & phone",
        "internet & mobile",
        "intaneti & simu",
        "data & airtime",
        "communication",
        "bando",
        "internet",
        "intaneti",
        "airtime",
        "vocha"
    )

    private val feeExemptBundleSignals: List<String> = listOf(
        "bando",
        "mabando",
        "kifurushi",
        "vifurushi",
        "internet bundle",
        "data bundle",
        "bando la internet",
        "bando la intaneti",
        "kununua bando",
        "nunua bando",
        "buy bundle",
        "airtime",
        "vocha",
        "salio la simu",
        "muda wa maongezi",
        "internet & phone",
        "mtandao & simu",
        "internet & simu",
        "intaneti & simu"
    )

    private val dataUnitRegex = Regex("\\b\\d+\\s?(gb|mb)\\b")

    /**
     * Returns true when a bill or expense is buying an internet/data bundle, airtime/voucher,
     * or uses the "Internet & Phone" ("Mtandao & simu" / "Internet & simu") category,
     * which carry ZERO (0 TZS) mobile-money or bank transaction fees in Tanzania.
     */
    fun isFeeExemptPurchase(
        category: String = "",
        description: String = "",
        party: String = ""
    ): Boolean {
        val normCat = category.trim().lowercase(Locale.ROOT)
        if (normCat.isNotEmpty()) {
            if (normCat in feeExemptCategoryKeys) return true
            if (
                (normCat.contains("internet") || normCat.contains("intaneti") || normCat.contains("mtandao")) &&
                (normCat.contains("simu") || normCat.contains("phone") || normCat.contains("mobile") || normCat.contains("bando"))
            ) {
                return true
            }
        }
        val combined = "$description $party".trim().lowercase(Locale.ROOT)
        if (combined.isEmpty()) return false
        if (feeExemptBundleSignals.any { combined.contains(it) }) return true
        if (dataUnitRegex.containsMatchIn(combined)) return true
        return false
    }

    /**
     * Resolves the automatic network/bank fee for any outgoing Wallet or Ledger transaction.
     * - Internet bundles, airtime, and "Internet & Phone" ("Mtandao & simu") bills carry ZERO fee (0 TZS).
     * - When [explicitFeeOverride] is null (default automatic mode), automatically computes the exact
     *   Tanzania tariff fee down to the single shilling for every fee-bearing channel.
     * - When [explicitFeeOverride] is provided (e.g. 0.0 for zero-fee promo waiver), respects it cleanly.
     */
    fun resolveAutomaticFee(
        channel: String,
        amount: Double,
        currency: String = "TZS",
        operationType: FeeOperationType = FeeOperationType.CASH_OUT,
        explicitFeeOverride: Double? = null,
        category: String = "",
        description: String = "",
        party: String = ""
    ): TariffQuote {
        val normChannel = FormatUtils.normalizePaymentMethod(channel)
        if (!amount.isFinite() || amount <= 0.005 || !hasFeeByDefault(normChannel)) {
            return TariffQuote(
                channelKey = normChannel,
                operationType = operationType,
                amount = FinancialMathEngine.safeMoney(amount),
                totalFee = 0.0,
                isAutoCalculated = true
            )
        }
        if (isFeeExemptPurchase(category = category, description = description, party = party)) {
            return TariffQuote(
                channelKey = normChannel,
                operationType = operationType,
                amount = FinancialMathEngine.safeMoney(amount),
                operatorFee = 0.0,
                governmentLevy = 0.0,
                totalFee = 0.0,
                isAutoCalculated = true
            )
        }
        if (explicitFeeOverride != null) {
            val safeOverride = FinancialMathEngine.safeMoney(explicitFeeOverride)
            return TariffQuote(
                channelKey = normChannel,
                operationType = operationType,
                amount = FinancialMathEngine.safeMoney(amount),
                operatorFee = safeOverride,
                governmentLevy = 0.0,
                totalFee = safeOverride,
                isAutoCalculated = false
            )
        }
        return TanzaniaTariffSchedule.quote(
            channel = normChannel,
            amount = amount,
            operationType = operationType,
            currency = currency
        )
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
        var cashOutDec = BigDecimal.ZERO
        var cashOutCount = 0
        var sendDec = BigDecimal.ZERO
        var sendCount = 0
        var lipaNambaDec = BigDecimal.ZERO
        var lipaNambaCount = 0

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

            when (
                TanzaniaTariffSchedule.detectOperationType(
                    channel = ch,
                    description = "${t.description} ${t.party} ${t.notes}"
                )
            ) {
                FeeOperationType.PAY_LIPA_NAMBA -> {
                    lipaNambaDec = lipaNambaDec.add(amt)
                    lipaNambaCount++
                }
                FeeOperationType.SEND_SAME_NETWORK,
                FeeOperationType.SEND_OTHER_NETWORK -> {
                    sendDec = sendDec.add(amt)
                    sendCount++
                }
                FeeOperationType.CASH_OUT -> {
                    cashOutDec = cashOutDec.add(amt)
                    cashOutCount++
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
            cashOutTotal = FinancialMathEngine.roundNonNegativeMoney(cashOutDec),
            cashOutCount = cashOutCount,
            sendTotal = FinancialMathEngine.roundNonNegativeMoney(sendDec),
            sendCount = sendCount,
            lipaNambaTotal = FinancialMathEngine.roundNonNegativeMoney(lipaNambaDec),
            lipaNambaCount = lipaNambaCount,
            providers = providers,
            feeTransactions = sortedTxns
        )
    }

    private fun resolveFeeChannel(txn: TransactionEntity): String {
        val normMethod = FormatUtils.normalizePaymentMethod(txn.method)
        if (normMethod in mobileMoneyChannels || normMethod in bankChannels) return normMethod
        if (classifyChannel(normMethod) == FeeChannelType.BANK) return "Benki"
        val text = "${txn.description} ${txn.party} ${txn.notes}".lowercase(Locale.ROOT)
        return when {
            text.contains("lipa namba") || text.contains("lipanamba") || text.contains("tanqr") -> "Lipa Namba"
            text.contains("m-pesa") || text.contains("mpesa") -> "M-Pesa"
            text.contains("tigo") || text.contains("mixx") || text.contains("yas") -> "Tigo Pesa"
            text.contains("airtel") -> "Airtel Money"
            text.contains("halo") -> "HaloPesa"
            text.contains("azam") -> "AzamPesa"
            text.contains("t-pesa") || text.contains("tpesa") -> "T-Pesa"
            text.contains("crdb") || text.contains("nmb") -> "CRDB / NMB"
            text.contains("benki") || text.contains("bank") || extraBankTokens.any { text.contains(it) } -> "Benki"
            text.contains("kadi") || text.contains("card") -> "Kadi"
            else -> normMethod
        }
    }
}
