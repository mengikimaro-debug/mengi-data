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
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class HealthGrade {
    EXCELLENT,
    GOOD,
    CAUTION,
    CRITICAL;

    fun label(language: AppLanguage): String = when (this) {
        EXCELLENT -> tr(language, "Imara Sana", "Excellent")
        GOOD -> tr(language, "Nzuri", "Healthy")
        CAUTION -> tr(language, "Angalizo", "Watch Closely")
        CRITICAL -> tr(language, "Hatua Haraka", "Needs Action")
    }
}

enum class InsightSeverity {
    POSITIVE,
    INFO,
    WARNING,
    ACTION
}

data class BusinessInsight(
    val id: String,
    val titleSw: String,
    val titleEn: String,
    val detailSw: String,
    val detailEn: String,
    val severity: InsightSeverity
) {
    fun title(language: AppLanguage): String = tr(language, titleSw, titleEn)
    fun detail(language: AppLanguage): String = tr(language, detailSw, detailEn)
}

enum class SpendConsumerKind {
    CATEGORY,
    PAYEE,
    FLOW_BUCKET
}

data class SpendConsumerItem(
    val id: String,
    val labelSw: String,
    val labelEn: String,
    val subtitleSw: String,
    val subtitleEn: String,
    val amount: Double,
    val sharePct: Float,
    val txnCount: Int,
    val flowTagSw: String,
    val flowTagEn: String,
    val isOverBudget: Boolean = false,
    val momDeltaPct: Double? = null,
    val kind: SpendConsumerKind = SpendConsumerKind.CATEGORY
) {
    fun label(language: AppLanguage): String = tr(language, labelSw, labelEn)
    fun subtitle(language: AppLanguage): String = tr(language, subtitleSw, subtitleEn)
    fun flowTag(language: AppLanguage): String = tr(language, flowTagSw, flowTagEn)
}

enum class MoneyLeakType {
    NETWORK_FEES,
    UNCATEGORIZED_OR_BLIND,
    MICRO_DRIPS,
    BUDGET_OVERRUN,
    HIGH_BURN_DEFICIT,
    PERSONAL_HOUSEHOLD_DRAIN,
    OVERDUE_OBLIGATIONS
}

data class MoneyLeakAlert(
    val id: String,
    val leakType: MoneyLeakType,
    val titleSw: String,
    val titleEn: String,
    val whySw: String,
    val whyEn: String,
    val impactAmount: Double,
    val shareOfOutflowPct: Float,
    val occurrenceCount: Int,
    val severity: InsightSeverity
) {
    fun title(language: AppLanguage): String = tr(language, titleSw, titleEn)
    fun why(language: AppLanguage): String = tr(language, whySw, whyEn)
}

enum class BusinessDataDomain {
    INCOME_GROWTH,
    SPENDING_LEAKS,
    WALLET_LIQUIDITY,
    RECEIVABLES_DEBTS,
    BILLS_HOUSEHOLD,
    SAVINGS_PROTECTION;

    fun label(language: AppLanguage): String = when (this) {
        INCOME_GROWTH -> tr(language, "Mapato & Ankara", "Income & Invoices")
        SPENDING_LEAKS -> tr(language, "Matumizi & Uvujaji", "Spend & Leaks")
        WALLET_LIQUIDITY -> tr(language, "Wallet & Akaunti", "Wallet & Accounts")
        RECEIVABLES_DEBTS -> tr(language, "Madai & Madeni", "Receivables & Debts")
        BILLS_HOUSEHOLD -> tr(language, "Bili & Nyumbani", "Bills & Household")
        SAVINGS_PROTECTION -> tr(language, "Akiba & Ulinzi", "Savings & Security")
    }
}

data class DataModuleAudit(
    val domain: BusinessDataDomain,
    val titleSw: String,
    val titleEn: String,
    val headlineValue: String,
    val statusLabelSw: String,
    val statusLabelEn: String,
    val findingSw: String,
    val findingEn: String,
    val adviceSw: String,
    val adviceEn: String,
    val severity: InsightSeverity,
    val targetRoute: String = "",
    val issueTagSw: String = "",
    val issueTagEn: String = "",
    val cutTargetTagSw: String = "",
    val cutTargetTagEn: String = "",
    val advicePointsSw: List<String> = emptyList(),
    val advicePointsEn: List<String> = emptyList()
) {
    fun title(language: AppLanguage): String = tr(language, titleSw, titleEn)
    fun statusLabel(language: AppLanguage): String = tr(language, statusLabelSw, statusLabelEn)
    fun finding(language: AppLanguage): String = tr(language, findingSw, findingEn)
    fun advice(language: AppLanguage): String = tr(language, adviceSw, adviceEn)
    fun issueTag(language: AppLanguage): String = tr(language, issueTagSw, issueTagEn)
    fun cutTargetTag(language: AppLanguage): String = tr(language, cutTargetTagSw, cutTargetTagEn)
    fun advicePoints(language: AppLanguage): List<String> =
        if (language == AppLanguage.SW) advicePointsSw else advicePointsEn
}

data class HealthActionDirective(
    val id: String,
    val priority: Int,
    val titleSw: String,
    val titleEn: String,
    val actionStepSw: String,
    val actionStepEn: String,
    val estimatedSavingsMonthly: Double = 0.0,
    val targetRoute: String = "",
    val severity: InsightSeverity = InsightSeverity.ACTION,
    val domain: BusinessDataDomain = BusinessDataDomain.SPENDING_LEAKS,
    val impactKind: String = "save", // "save" | "collect" | "protect"
    val issueTagSw: String = "",
    val issueTagEn: String = "",
    val cutTargetTagSw: String = "",
    val cutTargetTagEn: String = "",
    val bulletPointsSw: List<String> = emptyList(),
    val bulletPointsEn: List<String> = emptyList()
) {
    fun title(language: AppLanguage): String = tr(language, titleSw, titleEn)
    fun actionStep(language: AppLanguage): String = tr(language, actionStepSw, actionStepEn)
    fun issueTag(language: AppLanguage): String = tr(language, issueTagSw, issueTagEn)
    fun cutTargetTag(language: AppLanguage): String = tr(language, cutTargetTagSw, cutTargetTagEn)
    fun bulletPoints(language: AppLanguage): List<String> =
        if (language == AppLanguage.SW) bulletPointsSw else bulletPointsEn
}

data class SpendDiagnosticsSummary(
    val totalOutflow: Double = 0.0,
    val totalOperatingIncome: Double = 0.0,
    val burnRatioPct: Double = 0.0,
    val estimatedLeakTotal: Double = 0.0,
    val potentialRecoverableAmount: Double = 0.0,
    val topCategoryNameSw: String = "",
    val topCategoryNameEn: String = "",
    val topCategoryAmount: Double = 0.0,
    val topCategorySharePct: Float = 0f,
    val topPayeeName: String = "",
    val topPayeeAmount: Double = 0.0,
    val topCategories: List<SpendConsumerItem> = emptyList(),
    val topPayees: List<SpendConsumerItem> = emptyList(),
    val flowBuckets: List<SpendConsumerItem> = emptyList(),
    val leaks: List<MoneyLeakAlert> = emptyList(),
    val actionPlan: List<HealthActionDirective> = emptyList(),
    val totalRecordsAnalyzed: Int = 0,
    val moduleAudits: List<DataModuleAudit> = emptyList(),
    val topIncomeSources: List<SpendConsumerItem> = emptyList(),
    val walletBalanceTotal: Double = 0.0,
    val pendingAlertsCount: Int = 0,
    val draftInvoicesCount: Int = 0,
    val draftInvoicesTotal: Double = 0.0,
    val openReceivablesTotal: Double = 0.0,
    val savingsTotalSaved: Double = 0.0,
    val savingsNetPeriod: Double = 0.0,
    val channelBalancesSummarySw: String = "",
    val channelBalancesSummaryEn: String = "",
    val currency: String = "TZS"
) {
    val hasData: Boolean
        get() = totalOutflow > 0.005 ||
            totalOperatingIncome > 0.005 ||
            moduleAudits.isNotEmpty() ||
            leaks.isNotEmpty() ||
            actionPlan.isNotEmpty()

    fun topCategoryLabel(language: AppLanguage): String =
        tr(language, topCategoryNameSw, topCategoryNameEn)
}

data class BusinessHealthReport(
    val score: Int = 0,
    val grade: HealthGrade = HealthGrade.CRITICAL,
    val profitMarginPct: Double = 0.0,
    val incomeMoMDeltaPct: Double? = null,
    val expenseMoMDeltaPct: Double? = null,
    val collectionRatePct: Double = 0.0,
    val cashRunwayMonths: Double = 0.0,
    val overdueBillsCount: Int = 0,
    val overdueInvoicesCount: Int = 0,
    val budgetAlertsCount: Int = 0,
    val insights: List<BusinessInsight> = emptyList(),
    val diagnostics: SpendDiagnosticsSummary = SpendDiagnosticsSummary()
)

enum class PartyRole {
    HOUSEHOLD,
    OWNER_BILLS,
    SAVINGS,
    CUSTOMER,
    VENDOR,
    BOTH;

    fun label(language: AppLanguage): String = when (this) {
        HOUSEHOLD -> tr(language, "Bili ya Nyumbani", "Household Bill")
        OWNER_BILLS -> tr(language, "Bili Zangu", "My Bills")
        SAVINGS -> tr(language, "Akiba", "Savings")
        CUSTOMER -> tr(language, "Mteja", "Customer")
        VENDOR -> tr(language, "Msambazaji", "Vendor")
        BOTH -> tr(language, "Mteja na Mdau", "Customer & Vendor")
    }
}

data class PartySummary(
    val name: String,
    val role: PartyRole,
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val totalReceived: Double = 0.0,
    val totalPaidOut: Double = 0.0,
    val savingsTotal: Double = 0.0,
    val unpaidReceivables: Double = 0.0,
    val unpaidBills: Double = 0.0,
    val invoiceCount: Int = 0,
    val billCount: Int = 0,
    val savingsCount: Int = 0,
    val transactionCount: Int = 0,
    val pendingCount: Int = 0,
    val modules: Set<String> = emptySet(),
    val lastActivityDate: String = ""
) {
    val netFlow: Double get() = totalReceived - totalPaidOut
    val totalRecordCount: Int get() = transactionCount + invoiceCount + billCount + savingsCount + pendingCount

    fun modulesLabel(language: AppLanguage): String {
        val ordered = listOf("transaction", "pending", "bill", "savings", "invoice").filter { it in modules }
        return ordered.joinToString(" · ") { mod ->
            when (mod) {
                "transaction" -> tr(language, "Miamala", "Transactions")
                "pending" -> tr(language, "Inayosubiri", "Pending")
                "bill" -> tr(language, "Bili", "Bills")
                "savings" -> tr(language, "Akiba", "Savings")
                "invoice" -> tr(language, "Ankara", "Invoices")
                else -> mod
            }
        }
    }
}

object BusinessHealthEngine {

    fun evaluate(
        transactions: List<TransactionEntity>,
        invoices: List<InvoiceWithItems>,
        bills: List<BillEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        categoryAnalytics: CategoryAnalyticsReport,
        currency: String = "TZS",
        todayIso: String = FormatUtils.todayIso(),
        pendingTransactions: List<PendingTransactionEntity> = emptyList(),
        period: PeriodFilter = PeriodFilter.ALL,
        pastMonthKey: String = "",
        savingsLogs: List<tz.mengidata.app.data.db.SavingsLogEntity>? = null,
        walletSnapshot: WalletSnapshot = WalletSnapshot(),
        detectedAccounts: DetectedAccountsSummary = DetectedAccountsSummary(),
        pendingAlertsCount: Int = 0,
        networkFeeSummary: NetworkFeeSummary = NetworkFeeSummary(),
        deletedRecordsCount: Int = 0,
        autoPhoneBackupEnabled: Boolean = true,
        pinOrBiometricEnabled: Boolean = false
    ): BusinessHealthReport {
        val referenceDate = runCatching { LocalDate.parse(todayIso.trim().take(10)) }.getOrElse { LocalDate.now() }
        val resolvedPastMonthKey = FormatUtils.resolvePastMonthKey(pastMonthKey, referenceDate)
        val isAllTime = period == PeriodFilter.ALL

        val activeMonthKey = if (period == PeriodFilter.LAST_MONTHS) {
            resolvedPastMonthKey
        } else {
            FormatUtils.monthKey(todayIso)
        }
        val prevMonthKey = FormatUtils.monthKey(FormatUtils.addMonthsIso("${activeMonthKey}-01", -1))

        // Exclude internal wallet transfers and balance calibrations so transfers/reconciliations never fabricate revenue or expense
        val allOperationalTxns = transactions.filter {
            !AutoAccountingEngine.isWalletTransfer(it) && !AutoAccountingEngine.isWalletBalanceSync(it)
        }
        val operationalTxns = if (isAllTime) {
            allOperationalTxns
        } else {
            allOperationalTxns.filter { FormatUtils.isDateInPeriod(it.date, period, resolvedPastMonthKey, referenceDate) }
        }
        val scopedInvoices = if (isAllTime) {
            invoices
        } else {
            invoices.filter { inv ->
                val invDate = inv.invoice.issueDate.ifBlank { inv.invoice.createdAt.take(10) }
                FormatUtils.isDateInPeriod(invDate, period, resolvedPastMonthKey, referenceDate)
            }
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
        val scopedPending = if (isAllTime) {
            pendingTransactions
        } else {
            pendingTransactions.filter { p ->
                val pDate = p.expectedDate.ifBlank { p.createdAt.take(10) }
                FormatUtils.isDateInPeriod(pDate, period, resolvedPastMonthKey, referenceDate)
            }
        }

        val issuedInvoicesCheck = scopedInvoices.filter { !it.isDraft }
        if (operationalTxns.isEmpty() && issuedInvoicesCheck.isEmpty() && scopedBills.isEmpty() && scopedPending.isEmpty() && (isAllTime && savingsGoals.isEmpty() || !isAllTime)) {
            return BusinessHealthReport(
                score = 0,
                grade = HealthGrade.CRITICAL,
                profitMarginPct = 0.0,
                incomeMoMDeltaPct = null,
                expenseMoMDeltaPct = null,
                collectionRatePct = 0.0,
                cashRunwayMonths = 0.0,
                overdueBillsCount = 0,
                overdueInvoicesCount = 0,
                budgetAlertsCount = 0,
                insights = listOf(
                    BusinessInsight(
                        id = "empty_ledger",
                        titleSw = "Hakuna miamala",
                        titleEn = "No entries yet",
                        detailSw = "Ongeza muamala kuanza hesabu.",
                        detailEn = "Add an entry to calculate health.",
                        severity = InsightSeverity.INFO
                    )
                )
            )
        }
        val totalIncome = FinancialMathEngine.sumMoneyOf(operationalTxns.filter { it.isIncome }) { it.amount }
        val totalExpense = FinancialMathEngine.sumMoneyOf(operationalTxns.filter { !it.isIncome }) { it.amount }
        val netCash = FinancialMathEngine.subtractMoney(totalIncome, totalExpense)

        val curIncome: Double
        val curExpense: Double
        val incomeMoM: Double?
        val expenseMoM: Double?
        if (isAllTime) {
            val currentMonthTxns = allOperationalTxns.filter { FormatUtils.monthKey(it.date) == activeMonthKey }
            val prevMonthTxns = allOperationalTxns.filter { FormatUtils.monthKey(it.date) == prevMonthKey }
            curIncome = FinancialMathEngine.sumMoneyOf(currentMonthTxns.filter { it.isIncome }) { it.amount }
            val prevIncome = FinancialMathEngine.sumMoneyOf(prevMonthTxns.filter { it.isIncome }) { it.amount }
            curExpense = FinancialMathEngine.sumMoneyOf(currentMonthTxns.filter { !it.isIncome }) { it.amount }
            val prevExpense = FinancialMathEngine.sumMoneyOf(prevMonthTxns.filter { !it.isIncome }) { it.amount }
            incomeMoM = if (prevIncome > 0.0) {
                FinancialMathEngine.percentageOf(FinancialMathEngine.subtractMoney(curIncome, prevIncome), prevIncome)
            } else null
            expenseMoM = if (prevExpense > 0.0) {
                FinancialMathEngine.percentageOf(FinancialMathEngine.subtractMoney(curExpense, prevExpense), prevExpense)
            } else null
        } else {
            curIncome = totalIncome
            curExpense = totalExpense
            incomeMoM = null
            expenseMoM = null
        }

        val profitMarginPct = if (totalIncome > 0.0) {
            FinancialMathEngine.percentageOf(netCash, totalIncome)
        } else if (totalExpense > 0.0) {
            -100.0
        } else {
            0.0
        }

        // Invoice & Pending Incoming collection rate (scoped to active independent period)
        val issuedInvoices = scopedInvoices.filter { !it.isDraft }
        val totalInvoiced = FinancialMathEngine.sumMoneyOf(issuedInvoices) { it.total }
        val totalCollected = FinancialMathEngine.sumMoneyOf(issuedInvoices) { it.invoice.amountPaid }

        val pendingIncoming = scopedPending.filter { it.isIncome }
        val pendingIncomingTotal = FinancialMathEngine.sumMoneyOf(pendingIncoming) { it.amount }
        val pendingIncomingReceived = FinancialMathEngine.sumMoneyOf(pendingIncoming) { it.effectivePaidAmount }
        val pendingIncomingRemaining = FinancialMathEngine.sumMoneyOf(pendingIncoming.filter { !it.isFullyPaid }) { it.remainingAmount }
        val overduePendingIn = pendingIncoming.filter { it.isOverdue }

        val pendingOutgoing = scopedPending.filter { !it.isIncome }
        val pendingOutgoingRemaining = FinancialMathEngine.sumMoneyOf(pendingOutgoing.filter { !it.isFullyPaid }) { it.remainingAmount }
        val pendingOutgoingPaid = FinancialMathEngine.sumMoneyOf(pendingOutgoing) { it.effectivePaidAmount }
        val overduePendingOut = pendingOutgoing.filter { it.isOverdue }

        val expectedCollectionsTotal = FinancialMathEngine.addMoney(totalInvoiced, pendingIncomingTotal)
        val collectedTotal = FinancialMathEngine.addMoney(totalCollected, pendingIncomingReceived)
        val collectionRatePct = if (expectedCollectionsTotal > 0.0) {
            FinancialMathEngine.percentageOf(collectedTotal, expectedCollectionsTotal, clamp0To100 = true)
        } else {
            100.0
        }
        val overdueInvoices = issuedInvoices.filter { it.isOverdue }

        // Bills punctuality (scoped to active independent period)
        val unpaidBills = scopedBills.filter { !it.paid }
        val overdueBills = unpaidBills.filter { it.isOverdue }

        // Savings progress (strictly scoped to active period when not viewing ALL)
        val totalSaved = if (isAllTime) {
            FinancialMathEngine.sumMoneyOf(savingsGoals) { it.currentAmount }
        } else if (savingsLogs != null) {
            val activeGoalIds = savingsGoals.mapTo(HashSet()) { it.id }
            val periodLogs = savingsLogs.filter { log ->
                (activeGoalIds.isEmpty() || log.savingsId in activeGoalIds) &&
                    FormatUtils.isDateInPeriod(log.date, period, resolvedPastMonthKey, referenceDate)
            }
            val dep = FinancialMathEngine.sumMoneyOf(periodLogs.filter { it.type != "withdraw" }) { it.amount }
            val wdr = FinancialMathEngine.sumMoneyOf(periodLogs.filter { it.type == "withdraw" }) { it.amount }
            FinancialMathEngine.subtractNonNegative(dep, wdr)
        } else {
            val dep = FinancialMathEngine.sumMoneyOf(
                operationalTxns.filter { AutoAccountingEngine.classifyLedgerFlow(it) == LedgerFlowKind.SAVINGS_DEPOSIT_OUT }
            ) { it.amount }
            val wdr = FinancialMathEngine.sumMoneyOf(
                operationalTxns.filter { AutoAccountingEngine.classifyLedgerFlow(it) == LedgerFlowKind.SAVINGS_WITHDRAWAL_IN }
            ) { it.amount }
            FinancialMathEngine.subtractNonNegative(dep, wdr)
        }
        val totalSavingsTarget = FinancialMathEngine.sumMoneyOf(savingsGoals) { it.targetAmount }
        val savingsProgressRatio = if (totalSavingsTarget > 0.0) {
            FinancialMathEngine.ratioOf(totalSaved, totalSavingsTarget).toDouble()
        } else {
            0.5
        }

        // Cash runway in months (strictly independent per period when not ALL)
        val monthlyBurn = if (isAllTime) {
            val last3MonthKeys = (-2..0).map { FormatUtils.monthKey(FormatUtils.addMonthsIso(todayIso, it)) }.toSet()
            val recent3MonthExpense = FinancialMathEngine.sumMoneyOf(
                operationalTxns.filter { !it.isIncome && FormatUtils.monthKey(it.date) in last3MonthKeys }
            ) { it.amount }
            max(FinancialMathEngine.divideMoney(recent3MonthExpense, 3.0), curExpense)
        } else {
            totalExpense
        }
        val availableLiquidBuffer = FinancialMathEngine.addMoney(max(netCash, 0.0), totalSaved)
        val runwayMonths = if (monthlyBurn > 0.0) {
            FinancialMathEngine.divideMoney(availableLiquidBuffer, monthlyBurn).coerceIn(0.0, 36.0)
        } else {
            0.0
        }

        // Category budget overages
        val overBudgetCategories = categoryAnalytics.expenseBreakdown.filter { it.isOverBudget }

        // Weighted 0–100 Health Score:
        // 1. Profit margin (up to 35 pts)
        val marginPts = when {
            totalIncome <= 0.0 && totalExpense <= 0.0 -> 24.0
            profitMarginPct >= 30.0 -> 35.0
            profitMarginPct >= 15.0 -> 28.0 + ((profitMarginPct - 15.0) / 15.0) * 7.0
            profitMarginPct >= 0.0 -> 15.0 + (profitMarginPct / 15.0) * 13.0
            else -> max(0.0, 15.0 + profitMarginPct * 0.25)
        }
        // 2. Receivables collection efficiency (up to 20 pts)
        val collectionPts = (collectionRatePct / 100.0) * 20.0 - min((overdueInvoices.size + overduePendingIn.size) * 3.0, 10.0)
        // 3. Bill punctuality (up to 20 pts)
        val billPts = max(0.0, 20.0 - (overdueBills.size + overduePendingOut.size) * 6.0)
        // 4. Savings & runway resilience (up to 15 pts)
        val resiliencePts = min(runwayMonths / 3.0, 1.0) * 10.0 + savingsProgressRatio * 5.0
        // 5. Budget discipline (up to 10 pts)
        val budgetPts = max(0.0, 10.0 - overBudgetCategories.size * 4.0)

        val rawScore = FinancialMathEngine.safeSigned(
            marginPts + max(0.0, collectionPts) + billPts + resiliencePts + budgetPts
        )
        val finalScore = rawScore.roundToInt().coerceIn(0, 100)

        val grade = when {
            finalScore >= 80 -> HealthGrade.EXCELLENT
            finalScore >= 62 -> HealthGrade.GOOD
            finalScore >= 42 -> HealthGrade.CAUTION
            else -> HealthGrade.CRITICAL
        }

        // Actionable Business Insights (prioritized, max 4)
        val insights = mutableListOf<BusinessInsight>()

        if (overdueBills.isNotEmpty()) {
            val sum = FinancialMathEngine.sumMoneyOf(overdueBills) { it.amount }
            insights += BusinessInsight(
                id = "overdue_bills",
                titleSw = "Bili ${overdueBills.size} zimechelewa kulipwa",
                titleEn = "${overdueBills.size} overdue bill(s) need payment",
                detailSw = "Jumla ${FormatUtils.formatCompactMoney(sum, currency)}.",
                detailEn = "Total ${FormatUtils.formatCompactMoney(sum, currency)}.",
                severity = InsightSeverity.ACTION
            )
        }

        if (pendingIncomingRemaining > 0.005 || pendingIncomingReceived > 0.005) {
            val openInCount = pendingIncoming.count { !it.isFullyPaid }
            insights += BusinessInsight(
                id = "pending_incoming_tracker",
                titleSw = if (openInCount > 0) {
                    "Pesa inayosubiri kuingia ($openInCount)"
                } else {
                    "Pesa zote zinazosubiri kuingia zimepokelewa"
                },
                titleEn = if (openInCount > 0) {
                    "Pending incoming receipts ($openInCount)"
                } else {
                    "All pending incoming funds received"
                },
                detailSw = "Imepokelewa ${FormatUtils.formatCompactMoney(pendingIncomingReceived, currency)} · Bado ${FormatUtils.formatCompactMoney(pendingIncomingRemaining, currency)}",
                detailEn = "Received ${FormatUtils.formatCompactMoney(pendingIncomingReceived, currency)} · Left ${FormatUtils.formatCompactMoney(pendingIncomingRemaining, currency)}",
                severity = if (overduePendingIn.isNotEmpty()) InsightSeverity.WARNING else InsightSeverity.INFO
            )
        }

        if (pendingOutgoingRemaining > 0.005) {
            val openOutCount = pendingOutgoing.count { !it.isFullyPaid }
            insights += BusinessInsight(
                id = "pending_outgoing_tracker",
                titleSw = "Malipo yanayosubiri kutoka ($openOutCount)",
                titleEn = "Pending outgoing payments ($openOutCount)",
                detailSw = "Imelipwa ${FormatUtils.formatCompactMoney(pendingOutgoingPaid, currency)} · Bado ${FormatUtils.formatCompactMoney(pendingOutgoingRemaining, currency)}",
                detailEn = "Paid ${FormatUtils.formatCompactMoney(pendingOutgoingPaid, currency)} · Left ${FormatUtils.formatCompactMoney(pendingOutgoingRemaining, currency)}",
                severity = if (overduePendingOut.isNotEmpty()) InsightSeverity.ACTION else InsightSeverity.WARNING
            )
        }

        val openInvoiceReceivables = FinancialMathEngine.sumMoneyOf(issuedInvoices) { it.balance }
        if (openInvoiceReceivables > 0.005) {
            val dueCount = issuedInvoices.count { !it.isPaid }
            insights += BusinessInsight(
                id = "receivables_followup",
                titleSw = "Fuatilia madai ya ankara ($dueCount)",
                titleEn = "Follow up on $dueCount unpaid invoice(s)",
                detailSw = "Madai: ${FormatUtils.formatCompactMoney(openInvoiceReceivables, currency)}",
                detailEn = "Due: ${FormatUtils.formatCompactMoney(openInvoiceReceivables, currency)}",
                severity = if (overdueInvoices.isNotEmpty()) InsightSeverity.WARNING else InsightSeverity.INFO
            )
        }

        if (overBudgetCategories.isNotEmpty()) {
            val topOver = overBudgetCategories.first()
            val catSw = FormatUtils.localizedCategory(topOver.categoryName, AppLanguage.SW)
            val catEn = FormatUtils.localizedCategory(topOver.categoryName, AppLanguage.EN)
            insights += BusinessInsight(
                id = "budget_overage",
                titleSw = "Bajeti ya \"$catSw\" imevuka",
                titleEn = "\"$catEn\" exceeded budget",
                detailSw = "${FormatUtils.formatCompactMoney(topOver.totalAmount, currency)} / ${FormatUtils.formatCompactMoney(topOver.monthlyBudget, currency)}",
                detailEn = "${FormatUtils.formatCompactMoney(topOver.totalAmount, currency)} / ${FormatUtils.formatCompactMoney(topOver.monthlyBudget, currency)}",
                severity = InsightSeverity.WARNING
            )
        }

        if (incomeMoM != null) {
            val rounded = abs(incomeMoM).roundToInt()
            if (incomeMoM >= 5.0) {
                insights += BusinessInsight(
                    id = "income_growth",
                    titleSw = "Mapato +$rounded%",
                    titleEn = "Revenue +$rounded%",
                    detailSw = "Tenga 15% kwenye Akiba.",
                    detailEn = "Set aside 15% in Savings.",
                    severity = InsightSeverity.POSITIVE
                )
            } else if (incomeMoM <= -15.0) {
                insights += BusinessInsight(
                    id = "income_dip",
                    titleSw = "Mapato -$rounded%",
                    titleEn = "Revenue -$rounded%",
                    detailSw = "Kagua ankara na matumizi.",
                    detailEn = "Review unpaid invoices and spending.",
                    severity = InsightSeverity.WARNING
                )
            }
        }

        val topIncomeCat = categoryAnalytics.incomeBreakdown.firstOrNull()
        if (topIncomeCat != null && insights.size < 4) {
            val catSw = FormatUtils.localizedCategory(topIncomeCat.categoryName, AppLanguage.SW)
            val catEn = FormatUtils.localizedCategory(topIncomeCat.categoryName, AppLanguage.EN)
            insights += BusinessInsight(
                id = "top_revenue_driver",
                titleSw = "Chanzo kikuu: $catSw",
                titleEn = "Top revenue driver: $catEn",
                detailSw = "${topIncomeCat.sharePercent}% · ${FormatUtils.formatCompactMoney(topIncomeCat.totalAmount, currency)}",
                detailEn = "${topIncomeCat.sharePercent}% · ${FormatUtils.formatCompactMoney(topIncomeCat.totalAmount, currency)}",
                severity = InsightSeverity.POSITIVE
            )
        }

        val diagnostics = buildAllDataDiagnostics(
            operationalTxns = operationalTxns,
            allOperationalTxns = allOperationalTxns,
            scopedInvoices = scopedInvoices,
            scopedBills = scopedBills,
            scopedPending = scopedPending,
            savingsGoals = savingsGoals,
            savingsLogs = savingsLogs.orEmpty(),
            prevMonthKey = prevMonthKey,
            operatingIncome = FinancialMathEngine.sumMoneyOf(
                operationalTxns.filter { AutoAccountingEngine.classifyLedgerFlow(it) == LedgerFlowKind.OPERATING_INCOME }
            ) { it.amount },
            incomeMoM = incomeMoM,
            categoryAnalytics = categoryAnalytics,
            overdueBillsCount = overdueBills.size + overduePendingOut.size,
            overdueBillsTotal = FinancialMathEngine.sumMoneyOf(overdueBills) { it.amount },
            openInvoiceReceivables = openInvoiceReceivables,
            pendingIncomingRemaining = pendingIncomingRemaining,
            pendingOutgoingRemaining = pendingOutgoingRemaining,
            overdueInvoicesCount = overdueInvoices.size + overduePendingIn.size,
            totalSaved = totalSaved,
            totalSavingsTarget = totalSavingsTarget,
            runwayMonths = runwayMonths,
            walletSnapshot = walletSnapshot,
            detectedAccounts = detectedAccounts,
            pendingAlertsCount = pendingAlertsCount,
            networkFeeSummary = networkFeeSummary,
            deletedRecordsCount = deletedRecordsCount,
            autoPhoneBackupEnabled = autoPhoneBackupEnabled,
            pinOrBiometricEnabled = pinOrBiometricEnabled,
            currency = currency
        )

        if (diagnostics.topCategoryAmount > 0.005 && insights.size < 4) {
            val topShare = diagnostics.topCategorySharePct.roundToInt()
            insights += BusinessInsight(
                id = "top_cash_consumer",
                titleSw = "Inayokula pesa nyingi: ${diagnostics.topCategoryNameSw} ($topShare%)",
                titleEn = "Top spend: ${diagnostics.topCategoryNameEn} ($topShare%)",
                detailSw = "${FormatUtils.formatCompactMoney(diagnostics.topCategoryAmount, currency)} · Fungua injini ya uchambuzi wa data zote.",
                detailEn = "${FormatUtils.formatCompactMoney(diagnostics.topCategoryAmount, currency)} · Open full-data analyzer.",
                severity = if (diagnostics.topCategorySharePct >= 45f) InsightSeverity.WARNING else InsightSeverity.INFO
            )
        }

        if (diagnostics.estimatedLeakTotal > 0.005 && insights.size < 4) {
            insights += BusinessInsight(
                id = "money_leak_alert",
                titleSw = "Uvujaji uliogunduliwa: ${FormatUtils.formatCompactMoney(diagnostics.estimatedLeakTotal, currency)}",
                titleEn = "Detected leaks: ${FormatUtils.formatCompactMoney(diagnostics.estimatedLeakTotal, currency)}",
                detailSw = diagnostics.leaks.firstOrNull()?.whySw
                    ?: "Kagua makato, matumizi madogo au rekodi zisizo na maelezo.",
                detailEn = diagnostics.leaks.firstOrNull()?.whyEn
                    ?: "Review fees, micro-spend, or unlabeled expenses.",
                severity = InsightSeverity.WARNING
            )
        }

        return BusinessHealthReport(
            score = finalScore,
            grade = grade,
            profitMarginPct = profitMarginPct,
            incomeMoMDeltaPct = incomeMoM,
            expenseMoMDeltaPct = expenseMoM,
            collectionRatePct = collectionRatePct,
            cashRunwayMonths = runwayMonths,
            overdueBillsCount = overdueBills.size + overduePendingOut.size,
            overdueInvoicesCount = overdueInvoices.size + overduePendingIn.size,
            budgetAlertsCount = overBudgetCategories.size,
            insights = insights.take(4),
            diagnostics = diagnostics
        )
    }

    private fun buildAllDataDiagnostics(
        operationalTxns: List<TransactionEntity>,
        allOperationalTxns: List<TransactionEntity>,
        scopedInvoices: List<InvoiceWithItems>,
        scopedBills: List<BillEntity>,
        scopedPending: List<PendingTransactionEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsLogs: List<SavingsLogEntity>,
        prevMonthKey: String,
        operatingIncome: Double,
        incomeMoM: Double?,
        categoryAnalytics: CategoryAnalyticsReport,
        overdueBillsCount: Int,
        overdueBillsTotal: Double,
        openInvoiceReceivables: Double,
        pendingIncomingRemaining: Double,
        pendingOutgoingRemaining: Double,
        overdueInvoicesCount: Int,
        totalSaved: Double,
        totalSavingsTarget: Double,
        runwayMonths: Double,
        walletSnapshot: WalletSnapshot,
        detectedAccounts: DetectedAccountsSummary,
        pendingAlertsCount: Int,
        networkFeeSummary: NetworkFeeSummary,
        deletedRecordsCount: Int,
        autoPhoneBackupEnabled: Boolean,
        pinOrBiometricEnabled: Boolean,
        currency: String
    ): SpendDiagnosticsSummary {
        val outflowTxns = operationalTxns.filter {
            !it.isIncome && AutoAccountingEngine.classifyLedgerFlow(it) != LedgerFlowKind.SAVINGS_DEPOSIT_OUT
        }
        val allOutflowTxns = allOperationalTxns.filter {
            !it.isIncome && AutoAccountingEngine.classifyLedgerFlow(it) != LedgerFlowKind.SAVINGS_DEPOSIT_OUT
        }
        val incomeTxns = operationalTxns.filter {
            AutoAccountingEngine.classifyLedgerFlow(it) == LedgerFlowKind.OPERATING_INCOME
        }
        val totalRecordsAnalyzed = operationalTxns.size + scopedInvoices.size + scopedBills.size +
            scopedPending.size + savingsGoals.size + detectedAccounts.accounts.size
        val openReceivables = FinancialMathEngine.addMoney(openInvoiceReceivables, pendingIncomingRemaining)
        val totalOutflow = FinancialMathEngine.sumMoneyOf(outflowTxns) { it.amount }
        val safeIncome = FinancialMathEngine.safeMoney(operatingIncome)

        val burnRatioPct = when {
            safeIncome > 0.005 -> FinancialMathEngine.percentageOf(totalOutflow, safeIncome)
            totalOutflow > 0.005 -> 100.0
            else -> 0.0
        }

        val budgetLookup = categoryAnalytics.expenseBreakdown.associateBy {
            it.categoryName.trim().lowercase(Locale.ROOT)
        }

        val prevMonthByCategory = allOutflowTxns
            .filter { FormatUtils.monthKey(it.date) == prevMonthKey }
            .groupBy { it.category.trim().ifBlank { "General" }.lowercase(Locale.ROOT) }
            .mapValues { (_, list) -> FinancialMathEngine.sumMoneyOf(list) { it.amount } }

        // 1. Top money-consuming categories across ALL outflows (operations, bills, household, fees, depends)
        val topCategories = outflowTxns
            .groupBy { it.category.trim().ifBlank { "General" } }
            .map { (rawCat, list) ->
                val catKey = rawCat.lowercase(Locale.ROOT)
                val amt = FinancialMathEngine.sumMoneyOf(list) { it.amount }
                val share = if (totalOutflow > 0.005) {
                    FinancialMathEngine.percentageOf(amt, totalOutflow, clamp0To100 = true).toFloat()
                } else 0f
                val catSw = FormatUtils.localizedCategory(rawCat, AppLanguage.SW)
                val catEn = FormatUtils.localizedCategory(rawCat, AppLanguage.EN)
                val budgetItem = budgetLookup[catKey]
                val prevAmt = prevMonthByCategory[catKey] ?: 0.0
                val momDelta = if (prevAmt > 0.005) {
                    FinancialMathEngine.percentageOf(FinancialMathEngine.subtractMoney(amt, prevAmt), prevAmt)
                } else null
                val dominantFlow = list
                    .groupingBy { AutoAccountingEngine.classifyLedgerFlow(it) }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: LedgerFlowKind.DIRECT_EXPENSE_OUT
                val (flowSw, flowEn) = flowLabels(dominantFlow)
                val budgetWarnSw = if (budgetItem?.isOverBudget == true) " · Imevuka bajeti" else ""
                val budgetWarnEn = if (budgetItem?.isOverBudget == true) " · Over budget" else ""

                SpendConsumerItem(
                    id = "cat_$catKey",
                    labelSw = catSw,
                    labelEn = catEn,
                    subtitleSw = "Miamala ${list.size}$budgetWarnSw",
                    subtitleEn = "${list.size} txns$budgetWarnEn",
                    amount = amt,
                    sharePct = share,
                    txnCount = list.size,
                    flowTagSw = flowSw,
                    flowTagEn = flowEn,
                    isOverBudget = budgetItem?.isOverBudget == true,
                    momDeltaPct = momDelta,
                    kind = SpendConsumerKind.CATEGORY
                )
            }
            .sortedByDescending { it.amount }
            .take(6)

        // 2. Top money-consuming payees / items
        val topPayees = outflowTxns
            .mapNotNull { txn ->
                val label = txn.party.trim().ifBlank { txn.description.trim() }
                if (label.isBlank()) null else label to txn
            }
            .groupBy({ it.first.lowercase(Locale.ROOT) }, { it.second })
            .map { (_, list) ->
                val displayName = list.firstNotNullOfOrNull { it.party.trim().takeIf(String::isNotBlank) }
                    ?: list.first().description.trim()
                val amt = FinancialMathEngine.sumMoneyOf(list) { it.amount }
                val share = if (totalOutflow > 0.005) {
                    FinancialMathEngine.percentageOf(amt, totalOutflow, clamp0To100 = true).toFloat()
                } else 0f
                val dominantFlow = list
                    .groupingBy { AutoAccountingEngine.classifyLedgerFlow(it) }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: LedgerFlowKind.DIRECT_EXPENSE_OUT
                val (flowSw, flowEn) = flowLabels(dominantFlow)
                val topCat = list.first().category.trim()
                val catLabelSw = if (topCat.isNotBlank()) FormatUtils.localizedCategory(topCat, AppLanguage.SW) else flowSw
                val catLabelEn = if (topCat.isNotBlank()) FormatUtils.localizedCategory(topCat, AppLanguage.EN) else flowEn

                SpendConsumerItem(
                    id = "payee_${displayName.lowercase(Locale.ROOT)}",
                    labelSw = displayName,
                    labelEn = displayName,
                    subtitleSw = "$catLabelSw · Mara ${list.size}",
                    subtitleEn = "$catLabelEn · ${list.size}x",
                    amount = amt,
                    sharePct = share,
                    txnCount = list.size,
                    flowTagSw = flowSw,
                    flowTagEn = flowEn,
                    kind = SpendConsumerKind.PAYEE
                )
            }
            .sortedByDescending { it.amount }
            .take(6)

        // 3. Flow buckets (Operations vs Bills vs Household vs Network Fees vs Personal/Depends)
        val bucketOrder = listOf(
            LedgerFlowKind.DIRECT_EXPENSE_OUT,
            LedgerFlowKind.BILL_OUT,
            LedgerFlowKind.HOUSEHOLD_OUT,
            LedgerFlowKind.NETWORK_FEE_OUT,
            LedgerFlowKind.DEPENDS_SPEND_OUT
        )
        val groupedByFlow = outflowTxns.groupBy { AutoAccountingEngine.classifyLedgerFlow(it) }
        val flowBuckets = bucketOrder.mapNotNull { kind ->
            val list = groupedByFlow[kind].orEmpty()
            if (list.isEmpty()) return@mapNotNull null
            val amt = FinancialMathEngine.sumMoneyOf(list) { it.amount }
            if (amt <= 0.005) return@mapNotNull null
            val share = if (totalOutflow > 0.005) {
                FinancialMathEngine.percentageOf(amt, totalOutflow, clamp0To100 = true).toFloat()
            } else 0f
            val (labelSw, labelEn) = flowLabels(kind)
            SpendConsumerItem(
                id = "flow_${kind.name.lowercase(Locale.ROOT)}",
                labelSw = labelSw,
                labelEn = labelEn,
                subtitleSw = "Miamala ${list.size}",
                subtitleEn = "${list.size} txns",
                amount = amt,
                sharePct = share,
                txnCount = list.size,
                flowTagSw = labelSw,
                flowTagEn = labelEn,
                kind = SpendConsumerKind.FLOW_BUCKET
            )
        }.sortedByDescending { it.amount }

        // 4. Leak Detection Engine (tracks non-overlapping transaction IDs for honest totals)
        val leaks = mutableListOf<MoneyLeakAlert>()
        val countedLeakTxnIds = HashSet<String>()

        // Leak A: Network & Bank Transfer Fees
        val feeTxns = groupedByFlow[LedgerFlowKind.NETWORK_FEE_OUT].orEmpty()
        val feeTotal = FinancialMathEngine.sumMoneyOf(feeTxns) { it.amount }
        if (feeTotal > 0.005) {
            feeTxns.forEach { countedLeakTxnIds += it.id }
            val feeShare = if (totalOutflow > 0.005) {
                FinancialMathEngine.percentageOf(feeTotal, totalOutflow, clamp0To100 = true).toFloat()
            } else 0f
            leaks += MoneyLeakAlert(
                id = "leak_network_fees",
                leakType = MoneyLeakType.NETWORK_FEES,
                titleSw = "Makato ya mitandao & benki",
                titleEn = "Mobile money & bank transfer fees",
                whySw = "Miamala ${feeTxns.size} ya kutuma/kutoa imekula ${FormatUtils.formatCompactMoney(feeTotal, currency)} (${feeShare.roundToInt()}%) bila kukuongezea faida.",
                whyEn = "${feeTxns.size} transfer/cash-out fees drained ${FormatUtils.formatCompactMoney(feeTotal, currency)} (${feeShare.roundToInt()}%) with zero return.",
                impactAmount = feeTotal,
                shareOfOutflowPct = feeShare,
                occurrenceCount = feeTxns.size,
                severity = if (feeShare >= 5f || feeTxns.size >= 6) InsightSeverity.ACTION else InsightSeverity.WARNING
            )
        }

        // Leak B: Unlabeled / Generic ("Mengineyo / General") Spending — literal "lost without clear reason"
        val genericCats = setOf(
            "", "general", "mengineyo", "other", "misc", "miscellaneous",
            "matumizi", "matumizi mengine", "uncategorized"
        )
        val blindTxns = outflowTxns.filter { txn ->
            if (txn.id in countedLeakTxnIds) return@filter false
            val catLow = txn.category.trim().lowercase(Locale.ROOT)
            val missingNoteAndParty = txn.party.isBlank() && txn.description.trim().length <= 3
            (catLow in genericCats && txn.source in setOf("manual", "smart", "sms", "auto")) || missingNoteAndParty
        }
        val blindTotal = FinancialMathEngine.sumMoneyOf(blindTxns) { it.amount }
        if (blindTotal > 0.005) {
            blindTxns.forEach { countedLeakTxnIds += it.id }
            val blindShare = if (totalOutflow > 0.005) {
                FinancialMathEngine.percentageOf(blindTotal, totalOutflow, clamp0To100 = true).toFloat()
            } else 0f
            leaks += MoneyLeakAlert(
                id = "leak_blind_spend",
                leakType = MoneyLeakType.UNCATEGORIZED_OR_BLIND,
                titleSw = "Pesa iliyotoka bila sababu wazi",
                titleEn = "Unexplained or generic spending",
                whySw = "Rekodi ${blindTxns.size} (${FormatUtils.formatCompactMoney(blindTotal, currency)}) zipo chini ya 'Mengineyo' au hazina maelezo kamili.",
                whyEn = "${blindTxns.size} entries (${FormatUtils.formatCompactMoney(blindTotal, currency)}) sit in 'General' or lack a clear description/party.",
                impactAmount = blindTotal,
                shareOfOutflowPct = blindShare,
                occurrenceCount = blindTxns.size,
                severity = if (blindShare >= 15f) InsightSeverity.ACTION else InsightSeverity.WARNING
            )
        }

        // Leak C: Micro-Spending Drips (frequent small leaks that quietly stack up)
        val microThreshold = max(totalOutflow * 0.04, 1.0)
        val microTxns = outflowTxns.filter { txn ->
            txn.id !in countedLeakTxnIds &&
                txn.amount > 0.0 &&
                txn.amount <= microThreshold
        }
        val microTotal = FinancialMathEngine.sumMoneyOf(microTxns) { it.amount }
        if (microTxns.size >= 3 && microTotal > 0.005) {
            microTxns.forEach { countedLeakTxnIds += it.id }
            val microShare = if (totalOutflow > 0.005) {
                FinancialMathEngine.percentageOf(microTotal, totalOutflow, clamp0To100 = true).toFloat()
            } else 0f
            val avgMicro = FinancialMathEngine.divideMoney(microTotal, microTxns.size.toDouble())
            leaks += MoneyLeakAlert(
                id = "leak_micro_drips",
                leakType = MoneyLeakType.MICRO_DRIPS,
                titleSw = "Matumizi madogo yanayovuja (${microTxns.size}x)",
                titleEn = "Frequent micro-spending drips (${microTxns.size}x)",
                whySw = "Malipo madogo madogo (wastani ${FormatUtils.formatCompactMoney(avgMicro, currency)}) yamekusanyika kimya kimya hadi kufikia ${FormatUtils.formatCompactMoney(microTotal, currency)}.",
                whyEn = "Small purchases averaging ${FormatUtils.formatCompactMoney(avgMicro, currency)} quietly stacked up to ${FormatUtils.formatCompactMoney(microTotal, currency)}.",
                impactAmount = microTotal,
                shareOfOutflowPct = microShare,
                occurrenceCount = microTxns.size,
                severity = if (microShare >= 12f) InsightSeverity.ACTION else InsightSeverity.WARNING
            )
        }

        // Leak D: Over-Budget Category Overruns
        val overBudgetList = categoryAnalytics.expenseBreakdown.filter { it.isOverBudget }
        val budgetOverrunTotal = FinancialMathEngine.sumMoneyOf(overBudgetList) {
            FinancialMathEngine.subtractNonNegative(it.totalAmount, it.monthlyBudget)
        }
        if (budgetOverrunTotal > 0.005) {
            val topOver = overBudgetList.first()
            val topOverSw = FormatUtils.localizedCategory(topOver.categoryName, AppLanguage.SW)
            val topOverEn = FormatUtils.localizedCategory(topOver.categoryName, AppLanguage.EN)
            val overShare = if (totalOutflow > 0.005) {
                FinancialMathEngine.percentageOf(budgetOverrunTotal, totalOutflow, clamp0To100 = true).toFloat()
            } else 0f
            leaks += MoneyLeakAlert(
                id = "leak_budget_overrun",
                leakType = MoneyLeakType.BUDGET_OVERRUN,
                titleSw = "Kuvuka bajeti (${overBudgetList.size})",
                titleEn = "Budget overruns (${overBudgetList.size})",
                whySw = "\"$topOverSw\" na zingine zimevuka ukomo wa bajeti kwa ziada ya ${FormatUtils.formatCompactMoney(budgetOverrunTotal, currency)}.",
                whyEn = "\"$topOverEn\" and peers exceeded set budgets by ${FormatUtils.formatCompactMoney(budgetOverrunTotal, currency)}.",
                impactAmount = budgetOverrunTotal,
                shareOfOutflowPct = overShare,
                occurrenceCount = overBudgetList.size,
                severity = InsightSeverity.ACTION
            )
        }

        // Leak E: Personal & Household Capital Drain on Business Income
        val householdTotal = FinancialMathEngine.sumMoneyOf(groupedByFlow[LedgerFlowKind.HOUSEHOLD_OUT].orEmpty()) { it.amount }
        val dependsTotal = FinancialMathEngine.sumMoneyOf(groupedByFlow[LedgerFlowKind.DEPENDS_SPEND_OUT].orEmpty()) { it.amount }
        val personalDrainTotal = FinancialMathEngine.addMoney(householdTotal, dependsTotal)
        if (personalDrainTotal > 0.005 && (
                (safeIncome > 0.005 && personalDrainTotal >= safeIncome * 0.28) ||
                    (totalOutflow > 0.005 && personalDrainTotal >= totalOutflow * 0.35)
                )
        ) {
            val drainShare = if (totalOutflow > 0.005) {
                FinancialMathEngine.percentageOf(personalDrainTotal, totalOutflow, clamp0To100 = true).toFloat()
            } else 0f
            val drainPctIncome = if (safeIncome > 0.005) {
                FinancialMathEngine.percentageOf(personalDrainTotal, safeIncome).roundToInt()
            } else drainShare.roundToInt()
            leaks += MoneyLeakAlert(
                id = "leak_personal_drain",
                leakType = MoneyLeakType.PERSONAL_HOUSEHOLD_DRAIN,
                titleSw = "Matumizi binafsi/nyumbani yanakula mtaji",
                titleEn = "Personal & household draws draining float",
                whySw = "Matumizi yasiyo ya biashara yamechukua ${FormatUtils.formatCompactMoney(personalDrainTotal, currency)} ($drainPctIncome% ya mzunguko).",
                whyEn = "Non-business draws took ${FormatUtils.formatCompactMoney(personalDrainTotal, currency)} ($drainPctIncome% of flow).",
                impactAmount = personalDrainTotal,
                shareOfOutflowPct = drainShare,
                occurrenceCount = groupedByFlow[LedgerFlowKind.HOUSEHOLD_OUT].orEmpty().size +
                    groupedByFlow[LedgerFlowKind.DEPENDS_SPEND_OUT].orEmpty().size,
                severity = InsightSeverity.WARNING
            )
        }

        // Leak F: Deficit / Overspending relative to Income
        if (totalOutflow > 0.005 && safeIncome > 0.005 && burnRatioPct >= 85.0) {
            val overIncome = FinancialMathEngine.subtractNonNegative(totalOutflow, safeIncome)
            val burnInt = burnRatioPct.roundToInt()
            leaks += MoneyLeakAlert(
                id = "leak_high_burn",
                leakType = MoneyLeakType.HIGH_BURN_DEFICIT,
                titleSw = if (overIncome > 0.005) "Matumizi yamezidi mapato" else "Kasi kubwa ya matumizi ($burnInt%)",
                titleEn = if (overIncome > 0.005) "Spending exceeds income" else "High expense burn rate ($burnInt%)",
                whySw = if (overIncome > 0.005) {
                    "Umetumia ${FormatUtils.formatCompactMoney(overIncome, currency)} zaidi ya mapato yako ya kipindi hiki."
                } else {
                    "Asilimia $burnInt% ya mapato yako yanakwenda moja kwa moja kwenye matumizi — nafasi ya faida ni finyu."
                },
                whyEn = if (overIncome > 0.005) {
                    "Outflows exceeded income by ${FormatUtils.formatCompactMoney(overIncome, currency)} this period."
                } else {
                    "$burnInt% of income is being burned immediately, leaving razor-thin retained profit."
                },
                impactAmount = if (overIncome > 0.005) overIncome else totalOutflow,
                shareOfOutflowPct = burnRatioPct.coerceIn(0.0, 100.0).toFloat(),
                occurrenceCount = outflowTxns.size,
                severity = if (overIncome > 0.005) InsightSeverity.ACTION else InsightSeverity.WARNING
            )
        }

        // Leak G: Overdue Bills / Late Penalty Exposure
        if (overdueBillsCount > 0 && overdueBillsTotal > 0.005) {
            val overdueShare = if (totalOutflow > 0.005) {
                FinancialMathEngine.percentageOf(overdueBillsTotal, totalOutflow, clamp0To100 = true).toFloat()
            } else 0f
            leaks += MoneyLeakAlert(
                id = "leak_overdue_bills",
                leakType = MoneyLeakType.OVERDUE_OBLIGATIONS,
                titleSw = "Bili zilizopitiliza muda ($overdueBillsCount)",
                titleEn = "Overdue bills exposure ($overdueBillsCount)",
                whySw = "Bili zenye thamani ya ${FormatUtils.formatCompactMoney(overdueBillsTotal, currency)} zimechelewa kulipwa — zinahatarisha faini na kukatika kwa huduma.",
                whyEn = "${FormatUtils.formatCompactMoney(overdueBillsTotal, currency)} in overdue bills risks late penalties or service disruption.",
                impactAmount = overdueBillsTotal,
                shareOfOutflowPct = overdueShare,
                occurrenceCount = overdueBillsCount,
                severity = InsightSeverity.ACTION
            )
        }

        val estimatedLeakTotal = leaks
            .filter {
                it.leakType == MoneyLeakType.NETWORK_FEES ||
                    it.leakType == MoneyLeakType.UNCATEGORIZED_OR_BLIND ||
                    it.leakType == MoneyLeakType.MICRO_DRIPS ||
                    it.leakType == MoneyLeakType.BUDGET_OVERRUN
            }
            .sumOf { it.impactAmount }
            .coerceAtMost(totalOutflow)

        // 5. Concrete "Nini Kifanyike" Action Plan with issue/cut tags & bullet points
        val actions = mutableListOf<HealthActionDirective>()
        var priorityCounter = 1
        var potentialSaved = 0.0

        val topCat = topCategories.firstOrNull()
        val topFeeProvider = networkFeeSummary.providers.maxByOrNull { it.totalAmount }
        val topPayeeOverall = topPayees.firstOrNull()
        if (topCat != null && topCat.sharePct >= 25f) {
            val save20 = topCat.amount * 0.20
            val cap80 = topCat.amount * 0.80
            val shareInt = topCat.sharePct.roundToInt()
            potentialSaved = FinancialMathEngine.addMoney(potentialSaved, save20)
            actions += HealthActionDirective(
                id = "act_trim_top_cat",
                priority = priorityCounter++,
                titleSw = "Punguza '${topCat.labelSw}' kwa 20%",
                titleEn = "Trim '${topCat.labelEn}' by 20%",
                actionStepSw = "Kipengele hiki kinakula $shareInt% ya matumizi yote (${FormatUtils.formatCompactMoney(topCat.amount, currency)}). Kata gharama zisizo za lazima hapa kuokoa ~${FormatUtils.formatCompactMoney(save20, currency)}.",
                actionStepEn = "Consumes $shareInt% of all outflows (${FormatUtils.formatCompactMoney(topCat.amount, currency)}). Cutting non-essential spend here saves ~${FormatUtils.formatCompactMoney(save20, currency)}.",
                estimatedSavingsMonthly = save20,
                targetRoute = "transactions",
                severity = InsightSeverity.ACTION,
                issueTagSw = "Shida: '${topCat.labelSw}' ($shareInt%)",
                issueTagEn = "Issue: '${topCat.labelEn}' ($shareInt%)",
                cutTargetTagSw = "Punguza: ${topCat.labelSw} (-20%)",
                cutTargetTagEn = "Cut: ${topCat.labelEn} (-20%)",
                bulletPointsSw = buildList {
                    add("Shida kuu: '${topCat.labelSw}' imekula ${FormatUtils.formatCompactMoney(topCat.amount, currency)} ($shareInt% ya matumizi yote, miamala ${topCat.txnCount}).")
                    if (topPayeeOverall != null && topPayeeOverall.amount > 0.005) {
                        add("Angalia malipo makubwa kama '${topPayeeOverall.labelSw}' (${FormatUtils.formatCompactMoney(topPayeeOverall.amount, currency)}) na ukate yasiyo ya lazima.")
                    }
                    add("Punguza matumizi hapa hadi chini ya ${FormatUtils.formatCompactMoney(cap80, currency)} ili kuokoa ~${FormatUtils.formatCompactMoney(save20, currency)}.")
                },
                bulletPointsEn = buildList {
                    add("Main drain: '${topCat.labelEn}' consumed ${FormatUtils.formatCompactMoney(topCat.amount, currency)} ($shareInt% of outflows across ${topCat.txnCount} entries).")
                    if (topPayeeOverall != null && topPayeeOverall.amount > 0.005) {
                        add("Inspect top destination '${topPayeeOverall.labelEn}' (${FormatUtils.formatCompactMoney(topPayeeOverall.amount, currency)}) and remove non-essential items.")
                    }
                    add("Cap spend under ${FormatUtils.formatCompactMoney(cap80, currency)} to recover ~${FormatUtils.formatCompactMoney(save20, currency)}.")
                }
            )
        }

        if (overBudgetList.isNotEmpty() && budgetOverrunTotal > 0.005) {
            val topOver = overBudgetList.first()
            val topOverSw = FormatUtils.localizedCategory(topOver.categoryName, AppLanguage.SW)
            val topOverEn = FormatUtils.localizedCategory(topOver.categoryName, AppLanguage.EN)
            val overListSw = overBudgetList.take(2).joinToString(", ") { FormatUtils.localizedCategory(it.categoryName, AppLanguage.SW) }
            val overListEn = overBudgetList.take(2).joinToString(", ") { FormatUtils.localizedCategory(it.categoryName, AppLanguage.EN) }
            actions += HealthActionDirective(
                id = "act_cut_budget_overrun",
                priority = priorityCounter++,
                titleSw = "Rudisha '$topOverSw' chini ya bajeti",
                titleEn = "Bring '$topOverEn' back under budget",
                actionStepSw = "Kategoria ${overBudgetList.size} ($overListSw) zimevuka ukomo wa bajeti kwa ${FormatUtils.formatCompactMoney(budgetOverrunTotal, currency)}.",
                actionStepEn = "${overBudgetList.size} category budget(s) ($overListEn) exceeded limits by ${FormatUtils.formatCompactMoney(budgetOverrunTotal, currency)}.",
                estimatedSavingsMonthly = budgetOverrunTotal,
                targetRoute = "transactions",
                severity = InsightSeverity.ACTION,
                issueTagSw = "Shida: Bajeti imevukwa (${overBudgetList.size})",
                issueTagEn = "Issue: Over budget (${overBudgetList.size})",
                cutTargetTagSw = "Punguza: $overListSw",
                cutTargetTagEn = "Cut: $overListEn",
                bulletPointsSw = listOf(
                    "Shida: $overListSw zimezidi bajeti uliyojiwekea kwa ${FormatUtils.formatCompactMoney(budgetOverrunTotal, currency)}.",
                    "Punguza: simamisha manunuzi yasiyo ya dharura kwenye '$topOverSw' (bajeti ${FormatUtils.formatCompactMoney(topOver.monthlyBudget, currency)} vs matumizi ${FormatUtils.formatCompactMoney(topOver.totalAmount, currency)}).",
                    "Kuzingatia ukomo wa bajeti kunaokoa ~${FormatUtils.formatCompactMoney(budgetOverrunTotal, currency)}."
                ),
                bulletPointsEn = listOf(
                    "Issue: $overListEn exceeded your budget cap by ${FormatUtils.formatCompactMoney(budgetOverrunTotal, currency)}.",
                    "Cut: freeze discretionary spend in '$topOverEn' (budget ${FormatUtils.formatCompactMoney(topOver.monthlyBudget, currency)} vs spent ${FormatUtils.formatCompactMoney(topOver.totalAmount, currency)}).",
                    "Restoring the budget cap recovers ~${FormatUtils.formatCompactMoney(budgetOverrunTotal, currency)}."
                )
            )
        }

        if (feeTotal > 0.005) {
            val feeSave = feeTotal * 0.45
            potentialSaved = FinancialMathEngine.addMoney(potentialSaved, feeSave)
            val providerSuffixSw = topFeeProvider?.let { " (mengi kupitia ${it.channelKey})" }.orEmpty()
            val providerSuffixEn = topFeeProvider?.let { " (mostly via ${it.channelKey})" }.orEmpty()
            actions += HealthActionDirective(
                id = "act_cut_fees",
                priority = priorityCounter++,
                titleSw = "Kusanya malipo ili kupunguza makato",
                titleEn = "Batch transfers to slash fees",
                actionStepSw = "Badala ya kutuma pesa mara nyingi (${feeTxns.size}x), lipa kwa pamoja au tumia Lipa Namba/benki yenye ada nafuu kuokoa ~${FormatUtils.formatCompactMoney(feeSave, currency)}.",
                actionStepEn = "Combine frequent transfers (${feeTxns.size}x) or prefer zero-fee merchant channels to recover ~${FormatUtils.formatCompactMoney(feeSave, currency)}.",
                estimatedSavingsMonthly = feeSave,
                targetRoute = "network_fees",
                severity = InsightSeverity.WARNING,
                issueTagSw = "Shida: Makato mengi (${feeTxns.size}x)",
                issueTagEn = "Issue: High fees (${feeTxns.size}x)",
                cutTargetTagSw = "Punguza: Miamala midogo ya kutuma",
                cutTargetTagEn = "Cut: Split transfers & fees",
                bulletPointsSw = listOf(
                    "Shida: makato ya mitandao/benki yamekula ${FormatUtils.formatCompactMoney(feeTotal, currency)} kwenye miamala ${feeTxns.size}$providerSuffixSw.",
                    "Punguza: kusanya malipo madogo ya kila siku kuwa mkupuo mmoja au tumia Lipa Namba yenye ada ndogo.",
                    "Matokeo: utaokoa ~${FormatUtils.formatCompactMoney(feeSave, currency)} ya ada zisizo na faida."
                ),
                bulletPointsEn = listOf(
                    "Issue: transfer and cash-out fees cost ${FormatUtils.formatCompactMoney(feeTotal, currency)} across ${feeTxns.size} transactions$providerSuffixEn.",
                    "Cut: batch split transfers into fewer runs and favor Lipa Namba or low-fee bank rails.",
                    "Result: save ~${FormatUtils.formatCompactMoney(feeSave, currency)} directly in fees."
                )
            )
        }

        if (blindTotal > 0.005) {
            val blindSave = blindTotal * 0.25
            potentialSaved = FinancialMathEngine.addMoney(potentialSaved, blindSave)
            actions += HealthActionDirective(
                id = "act_label_blind",
                priority = priorityCounter++,
                titleSw = "Ziba uvujaji wa 'Mengineyo' (${blindTxns.size})",
                titleEn = "Audit unlabeled spending (${blindTxns.size})",
                actionStepSw = "Kila shilingi inayotoka lazima iandikiwe jina na kategoria halisi. Kuacha kuandika 'Mengineyo' huzuia upotevu wa ~${FormatUtils.formatCompactMoney(blindSave, currency)}.",
                actionStepEn = "Assign a concrete category & payee to every generic entry — strict labeling stops ~${FormatUtils.formatCompactMoney(blindSave, currency)} in blind spend.",
                estimatedSavingsMonthly = blindSave,
                targetRoute = "transactions",
                severity = InsightSeverity.WARNING,
                issueTagSw = "Shida: Rekodi ${blindTxns.size} bila jina wazi",
                issueTagEn = "Issue: ${blindTxns.size} unlabeled entries",
                cutTargetTagSw = "Punguza: Gharama za 'Mengineyo'",
                cutTargetTagEn = "Cut: Untracked 'General' spend",
                bulletPointsSw = listOf(
                    "Shida: ${FormatUtils.formatCompactMoney(blindTotal, currency)} (${blindTxns.size}x) zimetoka chini ya 'Mengineyo' au bila jina la mpokeaji.",
                    "Punguza: kagua miamala hiyo, weka kategoria halisi, na ukate matumizi yasiyoweza kuthibitishwa.",
                    "Matokeo: uwazi wa maelezo huzuia upotevu wa ~${FormatUtils.formatCompactMoney(blindSave, currency)}."
                ),
                bulletPointsEn = listOf(
                    "Issue: ${FormatUtils.formatCompactMoney(blindTotal, currency)} (${blindTxns.size} entries) went out under 'General' or missing notes.",
                    "Cut: tag every entry with its real category & recipient and stop untracked cash-outs.",
                    "Result: stops ~${FormatUtils.formatCompactMoney(blindSave, currency)} in blind cash leaks."
                )
            )
        }

        if (microTxns.size >= 3 && microTotal > 0.005) {
            val microSave = microTotal * 0.30
            potentialSaved = FinancialMathEngine.addMoney(potentialSaved, microSave)
            actions += HealthActionDirective(
                id = "act_cap_micro",
                priority = priorityCounter++,
                titleSw = "Weka ukomo wa matumizi madogo kwa wiki",
                titleEn = "Set a weekly micro-expense cap",
                actionStepSw = "Malipo madogo ${microTxns.size} yanamaliza pesa kimya kimya. Tenga kikomo maalum cha wiki ili usivuke bajeti na kuokoa ~${FormatUtils.formatCompactMoney(microSave, currency)}.",
                actionStepEn = "Cap daily small cash-outs under a fixed weekly petty-cash budget to save ~${FormatUtils.formatCompactMoney(microSave, currency)}.",
                estimatedSavingsMonthly = microSave,
                targetRoute = "transactions",
                severity = InsightSeverity.INFO,
                issueTagSw = "Shida: Matumizi madogo ${microTxns.size}x",
                issueTagEn = "Issue: ${microTxns.size}x micro-spends",
                cutTargetTagSw = "Punguza: Vijimambo vya kila siku",
                cutTargetTagEn = "Cut: Daily petty cash drips",
                bulletPointsSw = listOf(
                    "Shida: manunuzi madogo madogo ${microTxns.size} yamekusanyika kimya kimya hadi ${FormatUtils.formatCompactMoney(microTotal, currency)}.",
                    "Punguza: punguza malipo ya dharura kwa asilimia 30% na tenga bajeti moja ya wiki kwa matumizi madogo.",
                    "Matokeo: itaongeza ~${FormatUtils.formatCompactMoney(microSave, currency)} kwenye salio lako."
                ),
                bulletPointsEn = listOf(
                    "Issue: ${microTxns.size} small purchases stacked quietly to ${FormatUtils.formatCompactMoney(microTotal, currency)}.",
                    "Cut: reduce impulse petty spending by 30% using a strict weekly cash allowance.",
                    "Result: preserves ~${FormatUtils.formatCompactMoney(microSave, currency)} in cashflow."
                )
            )
        }

        if (personalDrainTotal > 0.005 && (
                (safeIncome > 0.005 && personalDrainTotal >= safeIncome * 0.28) ||
                    (totalOutflow > 0.005 && personalDrainTotal >= totalOutflow * 0.35)
                )
        ) {
            val drainSave = personalDrainTotal * 0.20
            potentialSaved = FinancialMathEngine.addMoney(potentialSaved, drainSave)
            actions += HealthActionDirective(
                id = "act_separate_personal",
                priority = priorityCounter++,
                titleSw = "Tenganisha matumizi binafsi na mtaji",
                titleEn = "Ring-fence personal draws from business cash",
                actionStepSw = "Jilipe mshahara/posho maalum badala ya kuchota mtaji kwa bili za nyumbani (${FormatUtils.formatCompactMoney(personalDrainTotal, currency)}).",
                actionStepEn = "Pay yourself a fixed owner allowance rather than drawing ad-hoc from working capital (${FormatUtils.formatCompactMoney(personalDrainTotal, currency)}).",
                estimatedSavingsMonthly = drainSave,
                targetRoute = "bills",
                severity = InsightSeverity.ACTION,
                issueTagSw = "Shida: Mtaji unavuja nyumbani",
                issueTagEn = "Issue: Personal capital drain",
                cutTargetTagSw = "Punguza: Kuchota mtaji binafsi",
                cutTargetTagEn = "Cut: Unplanned owner draws",
                bulletPointsSw = listOf(
                    "Shida: matumizi ya nyumbani & binafsi yamechukua ${FormatUtils.formatCompactMoney(personalDrainTotal, currency)} kutoka mfuko wa biashara.",
                    "Punguza: sitisha kuchota mtaji moja kwa moja na jipangie posho maalum ya wiki/mwezi.",
                    "Matokeo: kuweka mpaka huu kunaokoa ~${FormatUtils.formatCompactMoney(drainSave, currency)} ya mtaji."
                ),
                bulletPointsEn = listOf(
                    "Issue: household and personal draws took ${FormatUtils.formatCompactMoney(personalDrainTotal, currency)} out of working capital.",
                    "Cut: stop ad-hoc cash draws and switch to a fixed owner salary/allowance.",
                    "Result: keeps ~${FormatUtils.formatCompactMoney(drainSave, currency)} working inside the business."
                )
            )
        }

        if (openReceivables > 0.005 || overdueBillsCount > 0) {
            val hasReceivables = openReceivables > 0.005
            actions += HealthActionDirective(
                id = "act_collect_and_clear",
                priority = priorityCounter++,
                titleSw = if (hasReceivables) {
                    "Kusanya madai (${FormatUtils.formatCompactMoney(openReceivables, currency)})"
                } else {
                    "Kamilisha bili zilizochelewa ($overdueBillsCount)"
                },
                titleEn = if (hasReceivables) {
                    "Collect receivables (${FormatUtils.formatCompactMoney(openReceivables, currency)})"
                } else {
                    "Clear overdue bills ($overdueBillsCount)"
                },
                actionStepSw = if (hasReceivables) {
                    "Tuma vikumbusho vya ankara na malipo yanayosubiri kurudisha ukwasi wa biashara haraka."
                } else {
                    "Lipa bili zilizopitiliza muda kuepuka faini au kukwamisha huduma muhimu."
                },
                actionStepEn = if (hasReceivables) {
                    "Follow up on unpaid invoices and pending incoming funds to restore liquid cash immediately."
                } else {
                    "Settle overdue bills immediately to avoid late fees or service disruption."
                },
                estimatedSavingsMonthly = 0.0,
                targetRoute = if (hasReceivables) "invoices" else "bills",
                severity = if (overdueInvoicesCount > 0 || overdueBillsCount > 0) InsightSeverity.ACTION else InsightSeverity.INFO,
                impactKind = if (hasReceivables) "collect" else "protect",
                issueTagSw = if (hasReceivables) {
                    "Shida: Madai nje (${FormatUtils.formatCompactMoney(openReceivables, currency)})"
                } else {
                    "Shida: Bili $overdueBillsCount zimechelewa"
                },
                issueTagEn = if (hasReceivables) {
                    "Issue: Unpaid receivables (${FormatUtils.formatCompactMoney(openReceivables, currency)})"
                } else {
                    "Issue: $overdueBillsCount overdue bill(s)"
                },
                cutTargetTagSw = if (hasReceivables) "Kusanya: Madai & ankara wazi" else "Punguza: Faini za kuchelewa",
                cutTargetTagEn = if (hasReceivables) "Collect: Overdue client balances" else "Cut: Late penalty risk",
                bulletPointsSw = buildList {
                    if (hasReceivables) {
                        add("Shida: wateja wanashikilia ${FormatUtils.formatCompactMoney(openReceivables, currency)} (${overdueInvoicesCount} zimepitiliza muda).")
                        add("Hatua: fuatilia na tuma vikumbusho leo kurudisha pesa mkononi haraka.")
                    }
                    if (overdueBillsCount > 0) {
                        add("Bili $overdueBillsCount (${FormatUtils.formatCompactMoney(overdueBillsTotal, currency)}) zimechelewa — zilipa mapema kupunguza faini.")
                    }
                },
                bulletPointsEn = buildList {
                    if (hasReceivables) {
                        add("Issue: ${FormatUtils.formatCompactMoney(openReceivables, currency)} is tied up in unpaid invoices/pending inflows ($overdueInvoicesCount overdue).")
                        add("Action: send payment reminders today to recover working liquidity fast.")
                    }
                    if (overdueBillsCount > 0) {
                        add("$overdueBillsCount overdue bill(s) (${FormatUtils.formatCompactMoney(overdueBillsTotal, currency)}) risk penalties — clear them first.")
                    }
                }
            )
        }

        if (actions.isEmpty() && totalOutflow > 0.005) {
            val targetCatSw = topCat?.labelSw ?: "Matumizi"
            val targetCatEn = topCat?.labelEn ?: "Expenses"
            actions += HealthActionDirective(
                id = "act_maintain_budget",
                priority = 1,
                titleSw = "Weka bajeti ya kategoria kuu & ongeza Akiba",
                titleEn = "Set category budgets & grow reserves",
                actionStepSw = "Matumizi yako yana uwiano mzuri. Tenga bajeti ya mwezi kwa '$targetCatSw' na hifadhi 15% ya faida.",
                actionStepEn = "Your spend mix is well controlled. Lock a monthly cap on '$targetCatEn' and save 15% of profit.",
                estimatedSavingsMonthly = totalOutflow * 0.10,
                targetRoute = "transactions",
                severity = InsightSeverity.POSITIVE,
                issueTagSw = "Hali: Mzunguko uko sawa",
                issueTagEn = "Status: Disciplined cashflow",
                cutTargetTagSw = "Punguza: Ziada ya $targetCatSw (-10%)",
                cutTargetTagEn = "Trim: $targetCatEn cap (-10%)",
                bulletPointsSw = listOf(
                    "Hakuna uvujaji mkubwa uliogunduliwa — endelea kusimamia nidhamu ya '$targetCatSw'.",
                    "Weka ukomo wa bajeti ya mwezi ili kupunguza gharama zisizo za lazima kwa 10%.",
                    "Hifadhi 15% ya faida kwenye Akiba kuongeza kinga ya biashara."
                ),
                bulletPointsEn = listOf(
                    "No major cash leaks found — keep monitoring '$targetCatEn' consistently.",
                    "Lock a monthly category budget to trim 10% of non-essential spend.",
                    "Route 15% of net profit into Savings reserves."
                )
            )
        }

        val topIncomeSources = incomeTxns
            .groupBy { it.category.trim().ifBlank { "Mauzo ya bidhaa" } }
            .map { (rawCat, list) ->
                val amt = FinancialMathEngine.sumMoneyOf(list) { it.amount }
                val share = if (safeIncome > 0.005) {
                    FinancialMathEngine.percentageOf(amt, safeIncome, clamp0To100 = true).toFloat()
                } else 0f
                val catSw = FormatUtils.localizedCategory(rawCat, AppLanguage.SW)
                val catEn = FormatUtils.localizedCategory(rawCat, AppLanguage.EN)
                val topCustomer = list
                    .filter { it.party.isNotBlank() }
                    .groupBy { it.party.trim() }
                    .maxByOrNull { (_, pList) -> pList.sumOf { it.amount } }
                    ?.key.orEmpty()
                val subSw = if (topCustomer.isNotBlank()) "Miamala ${list.size} · Juu: $topCustomer" else "Miamala ${list.size}"
                val subEn = if (topCustomer.isNotBlank()) "${list.size} txns · Top: $topCustomer" else "${list.size} txns"
                SpendConsumerItem(
                    id = "inc_${rawCat.lowercase(Locale.ROOT)}",
                    labelSw = catSw,
                    labelEn = catEn,
                    subtitleSw = subSw,
                    subtitleEn = subEn,
                    amount = amt,
                    sharePct = share,
                    txnCount = list.size,
                    flowTagSw = "Mapato",
                    flowTagEn = "Income",
                    kind = SpendConsumerKind.CATEGORY
                )
            }
            .sortedByDescending { it.amount }
            .take(5)

        // 6. All-Data Cross-Module Audits (6 Domains across the entire app)
        val moduleAudits = mutableListOf<DataModuleAudit>()

        // Domain 1: Income & Invoices (including drafts & Material/Labour split)
        val draftInvoices = scopedInvoices.filter { it.isDraft }
        val draftInvoicesTotal = FinancialMathEngine.sumMoneyOf(draftInvoices) { it.total }
        val issuedInvoices = scopedInvoices.filter { !it.isDraft }
        val labourTotal = FinancialMathEngine.sumMoneyOf(issuedInvoices) { it.labourSplit.labourSubtotal }
        val materialTotal = FinancialMathEngine.sumMoneyOf(issuedInvoices) { it.labourSplit.materialSubtotal }
        val topInc = topIncomeSources.firstOrNull()
        val incFindingSw = buildString {
            append(
                if (safeIncome > 0.005 && topInc != null) {
                    "Mapato ${FormatUtils.formatCompactMoney(safeIncome, currency)} — chanzo kikuu ni ${topInc.labelSw} (${topInc.sharePct.roundToInt()}%)."
                } else {
                    "Hakuna mapato halisi yaliyoingia kwenye kipindi hiki bado."
                }
            )
            if (draftInvoices.isNotEmpty()) {
                append(" Kuna ankara za rasimu ${draftInvoices.size} (${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)}) hazijatumwa.")
            } else if (labourTotal > 0.005 || materialTotal > 0.005) {
                append(" Ankara: Ufundi ${FormatUtils.formatCompactMoney(labourTotal, currency)} vs Vifaa ${FormatUtils.formatCompactMoney(materialTotal, currency)}.")
            }
        }
        val incFindingEn = buildString {
            append(
                if (safeIncome > 0.005 && topInc != null) {
                    "Revenue ${FormatUtils.formatCompactMoney(safeIncome, currency)} — top driver is ${topInc.labelEn} (${topInc.sharePct.roundToInt()}%)."
                } else {
                    "No operating revenue logged in this period yet."
                }
            )
            if (draftInvoices.isNotEmpty()) {
                append(" ${draftInvoices.size} draft invoice(s) (${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)}) remain unsent.")
            } else if (labourTotal > 0.005 || materialTotal > 0.005) {
                append(" Invoices: Labour ${FormatUtils.formatCompactMoney(labourTotal, currency)} vs Material ${FormatUtils.formatCompactMoney(materialTotal, currency)}.")
            }
        }
        val incAdviceSw = when {
            draftInvoices.isNotEmpty() ->
                "Tuma ankara ${draftInvoices.size} za rasimu kwa wateja leo ili zianze kuingiza pesa."
            topInc != null && topInc.sharePct >= 65f ->
                "Mapato yanategemea '${topInc.labelSw}' pekee (${topInc.sharePct.roundToInt()}%). Panua bidhaa/huduma zingine kupunguza hatari."
            incomeMoM != null && incomeMoM <= -15.0 ->
                "Mapato yameshuka ${abs(incomeMoM).roundToInt()}% — fuatilia wateja wa zamani na uongeze mauzo."
            else ->
                "Ongeza wateja wapya kupitia ankara rasmi na ufuatilie faida ya ufundi dhidi ya vifaa."
        }
        val incAdviceEn = when {
            draftInvoices.isNotEmpty() ->
                "Issue the ${draftInvoices.size} pending draft invoice(s) to customers so revenue starts flowing."
            topInc != null && topInc.sharePct >= 65f ->
                "${topInc.sharePct.roundToInt()}% of income relies on '${topInc.labelEn}'. Diversify revenue streams to cut risk."
            incomeMoM != null && incomeMoM <= -15.0 ->
                "Revenue dipped ${abs(incomeMoM).roundToInt()}% MoM — reconnect with repeat buyers."
            else ->
                "Keep growing repeat customers with issued invoices and separate labour margins."
        }
        moduleAudits += DataModuleAudit(
            domain = BusinessDataDomain.INCOME_GROWTH,
            titleSw = "Mapato, Wateja & Ankara",
            titleEn = "Revenue, Buyers & Invoices",
            headlineValue = FormatUtils.formatCompactMoney(safeIncome, currency),
            statusLabelSw = if (draftInvoices.isNotEmpty() || (incomeMoM != null && incomeMoM <= -15.0)) "Angalizo" else if (safeIncome > 0.005) "Imara" else "Tayari",
            statusLabelEn = if (draftInvoices.isNotEmpty() || (incomeMoM != null && incomeMoM <= -15.0)) "Watch" else if (safeIncome > 0.005) "Strong" else "Ready",
            findingSw = incFindingSw,
            findingEn = incFindingEn,
            adviceSw = incAdviceSw,
            adviceEn = incAdviceEn,
            severity = if (draftInvoices.isNotEmpty() || (incomeMoM != null && incomeMoM <= -15.0)) InsightSeverity.WARNING else InsightSeverity.POSITIVE,
            targetRoute = if (draftInvoices.isNotEmpty()) "invoices" else "transactions",
            issueTagSw = when {
                draftInvoices.isNotEmpty() -> "Shida: Rasimu ${draftInvoices.size} hazijatumwa"
                incomeMoM != null && incomeMoM <= -15.0 -> "Shida: Mapato yameshuka ${abs(incomeMoM).roundToInt()}%"
                topInc != null && topInc.sharePct >= 65f -> "Tahadhari: Chanzo kimoja (${topInc.sharePct.roundToInt()}%)"
                else -> ""
            },
            issueTagEn = when {
                draftInvoices.isNotEmpty() -> "Issue: ${draftInvoices.size} unsent draft(s)"
                incomeMoM != null && incomeMoM <= -15.0 -> "Issue: Revenue down ${abs(incomeMoM).roundToInt()}%"
                topInc != null && topInc.sharePct >= 65f -> "Watch: Single driver (${topInc.sharePct.roundToInt()}%)"
                else -> ""
            },
            cutTargetTagSw = when {
                draftInvoices.isNotEmpty() -> "Hatua: Tuma ankara leo"
                topInc != null && topInc.sharePct >= 65f -> "Punguza: Utegemezi wa ${topInc.labelSw}"
                else -> ""
            },
            cutTargetTagEn = when {
                draftInvoices.isNotEmpty() -> "Action: Send invoices now"
                topInc != null && topInc.sharePct >= 65f -> "Reduce: '${topInc.labelEn}' reliance"
                else -> ""
            },
            advicePointsSw = listOfNotNull(
                incAdviceSw,
                if (draftInvoices.isNotEmpty()) "Kukamilisha rasimu kutaingiza ~${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)}." else null
            ),
            advicePointsEn = listOfNotNull(
                incAdviceEn,
                if (draftInvoices.isNotEmpty()) "Sending drafts unlocks ~${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)}." else null
            )
        )

        // Domain 2: Spending, Top Consumers & Leaks
        val spendFindingSw = buildString {
            append(
                if (topCat != null) {
                    "Matumizi ${FormatUtils.formatCompactMoney(totalOutflow, currency)} · '${topCat.labelSw}' inakula ${topCat.sharePct.roundToInt()}%."
                } else {
                    "Matumizi ni ${FormatUtils.formatCompactMoney(totalOutflow, currency)}."
                }
            )
            if (estimatedLeakTotal > 0.005) {
                append(" Uvujaji ${FormatUtils.formatCompactMoney(estimatedLeakTotal, currency)}")
                if (topFeeProvider != null) {
                    append(" (Makato makubwa: ${topFeeProvider.channelKey}).")
                } else {
                    append(".")
                }
            }
        }
        val spendFindingEn = buildString {
            append(
                if (topCat != null) {
                    "Total spend ${FormatUtils.formatCompactMoney(totalOutflow, currency)} · '${topCat.labelEn}' eats ${topCat.sharePct.roundToInt()}%."
                } else {
                    "Total spend is ${FormatUtils.formatCompactMoney(totalOutflow, currency)}."
                }
            )
            if (estimatedLeakTotal > 0.005) {
                append(" Leaks total ${FormatUtils.formatCompactMoney(estimatedLeakTotal, currency)}")
                if (topFeeProvider != null) {
                    append(" (Highest fee channel: ${topFeeProvider.channelKey}).")
                } else {
                    append(".")
                }
            }
        }
        val spendAdviceSwText = when {
            topCat != null && estimatedLeakTotal > 0.005 ->
                "Punguza '${topCat.labelSw}' na udhibiti makato/matumizi yasiyo na maelezo kuokoa ~${FormatUtils.formatCompactMoney(potentialSaved, currency)}."
            topCat != null ->
                "Kagua gharama kuu kwenye '${topCat.labelSw}' ili kuongeza faida halisi."
            else -> "Rekodi matumizi yote kwa uwazi."
        }
        val spendAdviceEnText = when {
            topCat != null && estimatedLeakTotal > 0.005 ->
                "Trim '${topCat.labelEn}' and curb fees/unlabeled leaks to recover ~${FormatUtils.formatCompactMoney(potentialSaved, currency)}."
            topCat != null ->
                "Audit top spend in '${topCat.labelEn}' to widen net profit margin."
            else -> "Keep logging expenses cleanly."
        }
        moduleAudits += DataModuleAudit(
            domain = BusinessDataDomain.SPENDING_LEAKS,
            titleSw = "Matumizi, Makato & Uvujaji",
            titleEn = "Spending, Fees & Leaks",
            headlineValue = FormatUtils.formatCompactMoney(totalOutflow, currency),
            statusLabelSw = if (burnRatioPct >= 95.0 || estimatedLeakTotal > totalOutflow * 0.25) "Hatua Haraka" else if (estimatedLeakTotal > 0.005) "Kagua" else "Safi",
            statusLabelEn = if (burnRatioPct >= 95.0 || estimatedLeakTotal > totalOutflow * 0.25) "Action" else if (estimatedLeakTotal > 0.005) "Review" else "Clean",
            findingSw = spendFindingSw,
            findingEn = spendFindingEn,
            adviceSw = spendAdviceSwText,
            adviceEn = spendAdviceEnText,
            severity = if (burnRatioPct >= 95.0) InsightSeverity.ACTION else if (estimatedLeakTotal > 0.005) InsightSeverity.WARNING else InsightSeverity.POSITIVE,
            targetRoute = if (feeTotal > 0.005 && feeTotal >= blindTotal) "network_fees" else "transactions",
            issueTagSw = when {
                estimatedLeakTotal > 0.005 -> "Shida: Uvujaji ${FormatUtils.formatCompactMoney(estimatedLeakTotal, currency)}"
                topCat != null && topCat.sharePct >= 35f -> "Shida: '${topCat.labelSw}' (${topCat.sharePct.roundToInt()}%)"
                else -> ""
            },
            issueTagEn = when {
                estimatedLeakTotal > 0.005 -> "Issue: ${FormatUtils.formatCompactMoney(estimatedLeakTotal, currency)} leaks"
                topCat != null && topCat.sharePct >= 35f -> "Issue: '${topCat.labelEn}' (${topCat.sharePct.roundToInt()}%)"
                else -> ""
            },
            cutTargetTagSw = when {
                topCat != null -> "Punguza: ${topCat.labelSw}"
                feeTotal > 0.005 -> "Punguza: Makato"
                else -> ""
            },
            cutTargetTagEn = when {
                topCat != null -> "Cut: ${topCat.labelEn}"
                feeTotal > 0.005 -> "Cut: Transfer fees"
                else -> ""
            },
            advicePointsSw = buildList {
                if (topCat != null) add("Punguza matumizi ya '${topCat.labelSw}' (${FormatUtils.formatCompactMoney(topCat.amount, currency)}).")
                if (feeTotal > 0.005) add("Kusanya malipo kupunguza makato (${FormatUtils.formatCompactMoney(feeTotal, currency)}).")
                if (blindTotal > 0.005) add("Badili rekodi ${blindTxns.size} za 'Mengineyo' ziwe na jina halisi.")
                if (isEmpty()) add(spendAdviceSwText)
            },
            advicePointsEn = buildList {
                if (topCat != null) add("Trim spend in '${topCat.labelEn}' (${FormatUtils.formatCompactMoney(topCat.amount, currency)}).")
                if (feeTotal > 0.005) add("Batch transfers to cut fee drain (${FormatUtils.formatCompactMoney(feeTotal, currency)}).")
                if (blindTotal > 0.005) add("Label ${blindTxns.size} generic 'General' entries properly.")
                if (isEmpty()) add(spendAdviceEnText)
            }
        )

        // Domain 3: Wallet, Channels & Detected Bank/Mobile Accounts
        val walletBal = walletSnapshot.totalBalance
        val topChannel = walletSnapshot.channels.maxByOrNull { abs(it.balance) }
        val detectedCount = detectedAccounts.accounts.size
        val channelSummarySw = walletSnapshot.channels.take(3).joinToString(" · ") {
            "${it.channelKey}: ${FormatUtils.formatCompactMoney(it.balance, currency)}"
        }
        val channelSummaryEn = channelSummarySw
        val walletFindingSw = buildString {
            append("Salio la Wallet: ${FormatUtils.formatCompactMoney(walletBal, currency)}.")
            if (topChannel != null) {
                append(" Njia kuu: ${topChannel.channelKey} (${FormatUtils.formatCompactMoney(topChannel.balance, currency)}).")
            }
            if (detectedCount > 0) {
                append(" Akaunti $detectedCount za SMS/Benki (${FormatUtils.formatCompactMoney(detectedAccounts.combinedTotal, currency)}).")
            }
            if (pendingAlertsCount > 0) {
                append(" Kuna arifa $pendingAlertsCount hazijathibitishwa!")
            }
        }
        val walletFindingEn = buildString {
            append("Wallet balance: ${FormatUtils.formatCompactMoney(walletBal, currency)}.")
            if (topChannel != null) {
                append(" Top channel: ${topChannel.channelKey} (${FormatUtils.formatCompactMoney(topChannel.balance, currency)}).")
            }
            if (detectedCount > 0) {
                append(" $detectedCount detected SMS/Bank account(s) (${FormatUtils.formatCompactMoney(detectedAccounts.combinedTotal, currency)}).")
            }
            if (pendingAlertsCount > 0) {
                append(" $pendingAlertsCount alert(s) awaiting confirmation!")
            }
        }
        val walletAdviceSwText = when {
            pendingAlertsCount > 0 ->
                "Thibitisha arifa $pendingAlertsCount kwenye Wallet ili salio la benki/simu lilingane na daftari."
            walletBal < 0.0 ->
                "Wallet ina nakisi — sawazisha miamala au kusanya madai kuimarisha ukwasi."
            walletSnapshot.dependsBalance > 0.005 ->
                "Simamia mfuko wa matumizi (Depends: ${FormatUtils.formatCompactMoney(walletSnapshot.dependsBalance, currency)}) usizidi ukomo."
            else -> "Kagua uwiano wa Cash vs M-Pesa/Benki kila mwisho wa siku."
        }
        val walletAdviceEnText = when {
            pendingAlertsCount > 0 ->
                "Review $pendingAlertsCount pending SMS/bank alert(s) in Wallet so ledger matches actual balances."
            walletBal < 0.0 ->
                "Wallet shows deficit — reconcile balances or collect receivables to restore cash flow."
            walletSnapshot.dependsBalance > 0.005 ->
                "Monitor Depends petty-cash float (${FormatUtils.formatCompactMoney(walletSnapshot.dependsBalance, currency)}) closely."
            else -> "Reconcile Cash vs Mobile Money & Bank channels daily."
        }
        moduleAudits += DataModuleAudit(
            domain = BusinessDataDomain.WALLET_LIQUIDITY,
            titleSw = "Wallet, Mifereji & SMS",
            titleEn = "Wallet, Channels & SMS",
            headlineValue = FormatUtils.formatCompactMoney(walletBal, currency),
            statusLabelSw = if (walletBal < 0.0) "Hasi" else if (pendingAlertsCount > 0) "Arifa $pendingAlertsCount" else "Imara",
            statusLabelEn = if (walletBal < 0.0) "Deficit" else if (pendingAlertsCount > 0) "$pendingAlertsCount Alerts" else "Balanced",
            findingSw = walletFindingSw,
            findingEn = walletFindingEn,
            adviceSw = walletAdviceSwText,
            adviceEn = walletAdviceEnText,
            severity = if (walletBal < 0.0 || pendingAlertsCount > 0) InsightSeverity.WARNING else InsightSeverity.INFO,
            targetRoute = "wallet",
            issueTagSw = when {
                walletBal < 0.0 -> "Shida: Salio lina nakisi"
                pendingAlertsCount > 0 -> "Shida: Arifa $pendingAlertsCount hazijathibitishwa"
                else -> ""
            },
            issueTagEn = when {
                walletBal < 0.0 -> "Issue: Negative wallet balance"
                pendingAlertsCount > 0 -> "Issue: $pendingAlertsCount unconfirmed alert(s)"
                else -> ""
            },
            cutTargetTagSw = when {
                walletSnapshot.dependsBalance > 0.005 -> "Simamia: Depends (${FormatUtils.formatCompactMoney(walletSnapshot.dependsBalance, currency)})"
                pendingAlertsCount > 0 -> "Thibitisha: Arifa za SMS"
                else -> ""
            },
            cutTargetTagEn = when {
                walletSnapshot.dependsBalance > 0.005 -> "Monitor: Depends float"
                pendingAlertsCount > 0 -> "Verify: SMS alerts"
                else -> ""
            },
            advicePointsSw = buildList {
                add(walletAdviceSwText)
                if (walletSnapshot.dependsBalance > 0.005 && pendingAlertsCount > 0) {
                    add("Punguza matumizi yasiyopangwa kwenye mfuko wa Depends (${FormatUtils.formatCompactMoney(walletSnapshot.dependsBalance, currency)}).")
                }
            },
            advicePointsEn = buildList {
                add(walletAdviceEnText)
                if (walletSnapshot.dependsBalance > 0.005 && pendingAlertsCount > 0) {
                    add("Control unplanned spend from Depends float (${FormatUtils.formatCompactMoney(walletSnapshot.dependsBalance, currency)}).")
                }
            }
        )

        // Domain 4: Receivables & Pending Debts
        val openPendingIn = scopedPending.filter { it.isIncome && !it.isFullyPaid }
        val openPendingOut = scopedPending.filter { !it.isIncome && !it.isFullyPaid }
        val topDebtor = openPendingIn.maxByOrNull { it.remainingAmount }?.party
            ?: issuedInvoices.filter { !it.isPaid }.maxByOrNull { it.balance }?.invoice?.customerName
            ?: ""
        val debtFindingSw = buildString {
            append("Unadai: ${FormatUtils.formatCompactMoney(openReceivables, currency)}")
            if (topDebtor.isNotBlank()) append(" (Mdeni mkuu: $topDebtor)")
            append(" · Unadaiwa: ${FormatUtils.formatCompactMoney(pendingOutgoingRemaining, currency)}.")
        }
        val debtFindingEn = buildString {
            append("Owed to you: ${FormatUtils.formatCompactMoney(openReceivables, currency)}")
            if (topDebtor.isNotBlank()) append(" (Top: $topDebtor)")
            append(" · You owe: ${FormatUtils.formatCompactMoney(pendingOutgoingRemaining, currency)}.")
        }
        val debtAdviceSwText = when {
            openReceivables > 0.005 ->
                "Fuatilia madai (${FormatUtils.formatCompactMoney(openReceivables, currency)}) kabla hayajachelewa zaidi — tuma ukumbusho sasa."
            pendingOutgoingRemaining > 0.005 ->
                "Panga ratiba ya kulipa madeni ya wasambazaji (${FormatUtils.formatCompactMoney(pendingOutgoingRemaining, currency)}) mapema."
            else -> "Hakuna madeni yanayosubiri — endelea kukusanya malipo kwa wakati."
        }
        val debtAdviceEnText = when {
            openReceivables > 0.005 ->
                "Follow up on ${FormatUtils.formatCompactMoney(openReceivables, currency)} open receivables before aging worsens."
            pendingOutgoingRemaining > 0.005 ->
                "Schedule vendor payables (${FormatUtils.formatCompactMoney(pendingOutgoingRemaining, currency)}) smoothly."
            else -> "Receivables & payables are clear."
        }
        moduleAudits += DataModuleAudit(
            domain = BusinessDataDomain.RECEIVABLES_DEBTS,
            titleSw = "Madai & Malipo Yanayosubiri",
            titleEn = "Receivables & Pending",
            headlineValue = FormatUtils.formatCompactMoney(openReceivables, currency),
            statusLabelSw = if (overdueInvoicesCount > 0) "Cheleweshwa" else if (openReceivables > 0.005) "Fuatilia" else "Safi",
            statusLabelEn = if (overdueInvoicesCount > 0) "Overdue" else if (openReceivables > 0.005) "Open" else "Clear",
            findingSw = debtFindingSw,
            findingEn = debtFindingEn,
            adviceSw = debtAdviceSwText,
            adviceEn = debtAdviceEnText,
            severity = if (overdueInvoicesCount > 0) InsightSeverity.ACTION else if (openReceivables > 0.005) InsightSeverity.WARNING else InsightSeverity.POSITIVE,
            targetRoute = if (openInvoiceReceivables >= pendingIncomingRemaining) "invoices" else "transactions",
            issueTagSw = when {
                overdueInvoicesCount > 0 -> "Shida: Ankara $overdueInvoicesCount zimepitiliza"
                openReceivables > 0.005 -> "Shida: Madai nje (${FormatUtils.formatCompactMoney(openReceivables, currency)})"
                else -> ""
            },
            issueTagEn = when {
                overdueInvoicesCount > 0 -> "Issue: $overdueInvoicesCount overdue invoice(s)"
                openReceivables > 0.005 -> "Issue: ${FormatUtils.formatCompactMoney(openReceivables, currency)} uncollected"
                else -> ""
            },
            cutTargetTagSw = when {
                openReceivables > 0.005 -> "Kusanya: Kutoka wateja"
                pendingOutgoingRemaining > 0.005 -> "Punguza: Madeni ya nje"
                else -> ""
            },
            cutTargetTagEn = when {
                openReceivables > 0.005 -> "Collect: Client balances"
                pendingOutgoingRemaining > 0.005 -> "Reduce: Pending payables"
                else -> ""
            },
            advicePointsSw = buildList {
                add(debtAdviceSwText)
                if (topDebtor.isNotBlank()) add("Anza kumfuatilia $topDebtor kwanza kurudisha ukwasi.")
            },
            advicePointsEn = buildList {
                add(debtAdviceEnText)
                if (topDebtor.isNotBlank()) add("Prioritize follow-up with $topDebtor first.")
            }
        )

        // Domain 5: Bills & Household Separation
        val unpaidBillsList = scopedBills.filter { !it.paid }
        val unpaidBillsTotal = FinancialMathEngine.sumMoneyOf(unpaidBillsList) { it.amount }
        val recurringBillsCount = scopedBills.count { it.recurring }
        val hhBillCount = scopedBills.count { AutoAccountingEngine.isHouseholdBill(it) }
        val billsFindingSw = "Bili ${unpaidBillsList.size} hazijalipwa (${FormatUtils.formatCompactMoney(unpaidBillsTotal, currency)}) · Zilizochelewa: $overdueBillsCount · Nyumbani: $hhBillCount · Zinajirudia: $recurringBillsCount."
        val billsFindingEn = "${unpaidBillsList.size} unpaid bill(s) (${FormatUtils.formatCompactMoney(unpaidBillsTotal, currency)}) · Overdue: $overdueBillsCount · Household: $hhBillCount · Recurring: $recurringBillsCount."
        val billsAdviceSwText = when {
            overdueBillsCount > 0 ->
                "Kamilisha bili $overdueBillsCount zilizochelewa kuepuka usumbufu na faini."
            personalDrainTotal > 0.005 && safeIncome > 0.005 && personalDrainTotal >= safeIncome * 0.25 ->
                "Bili za nyumbani/binafsi zimefikia ${FormatUtils.formatCompactMoney(personalDrainTotal, currency)} — weka mpaka kati ya nyumbani na mtaji."
            unpaidBillsTotal > 0.005 ->
                "Tenga ${FormatUtils.formatCompactMoney(unpaidBillsTotal, currency)} kwenye bajeti yako kufidia bili zilizobaki."
            else -> "Bili zote ziko sawa na nyumbani imetengwa na biashara."
        }
        val billsAdviceEnText = when {
            overdueBillsCount > 0 ->
                "Pay $overdueBillsCount overdue bill(s) promptly to avoid penalties."
            personalDrainTotal > 0.005 && safeIncome > 0.005 && personalDrainTotal >= safeIncome * 0.25 ->
                "Personal/household outflows hit ${FormatUtils.formatCompactMoney(personalDrainTotal, currency)} — cap owner draws."
            unpaidBillsTotal > 0.005 ->
                "Reserve ${FormatUtils.formatCompactMoney(unpaidBillsTotal, currency)} to cover upcoming bills."
            else -> "All bills are up to date with clean household separation."
        }
        moduleAudits += DataModuleAudit(
            domain = BusinessDataDomain.BILLS_HOUSEHOLD,
            titleSw = "Bili (Biashara vs Nyumbani)",
            titleEn = "Bills & Household Split",
            headlineValue = FormatUtils.formatCompactMoney(unpaidBillsTotal, currency),
            statusLabelSw = if (overdueBillsCount > 0) "Cheleweshwa $overdueBillsCount" else if (unpaidBillsList.isNotEmpty()) "Wazi ${unpaidBillsList.size}" else "Zote Lipwa",
            statusLabelEn = if (overdueBillsCount > 0) "$overdueBillsCount Overdue" else if (unpaidBillsList.isNotEmpty()) "${unpaidBillsList.size} Unpaid" else "All Paid",
            findingSw = billsFindingSw,
            findingEn = billsFindingEn,
            adviceSw = billsAdviceSwText,
            adviceEn = billsAdviceEnText,
            severity = if (overdueBillsCount > 0) InsightSeverity.ACTION else if (unpaidBillsList.isNotEmpty()) InsightSeverity.INFO else InsightSeverity.POSITIVE,
            targetRoute = "bills",
            issueTagSw = when {
                overdueBillsCount > 0 -> "Shida: Bili $overdueBillsCount zimechelewa"
                personalDrainTotal > 0.005 && safeIncome > 0.005 && personalDrainTotal >= safeIncome * 0.25 -> "Shida: Nyumbani inakula mtaji"
                else -> ""
            },
            issueTagEn = when {
                overdueBillsCount > 0 -> "Issue: $overdueBillsCount overdue bill(s)"
                personalDrainTotal > 0.005 && safeIncome > 0.005 && personalDrainTotal >= safeIncome * 0.25 -> "Issue: Household spend high"
                else -> ""
            },
            cutTargetTagSw = when {
                personalDrainTotal > 0.005 && safeIncome > 0.005 && personalDrainTotal >= safeIncome * 0.25 -> "Punguza: Bili binafsi kutoka mtaji"
                overdueBillsCount > 0 -> "Lipa: Bili za haraka"
                else -> ""
            },
            cutTargetTagEn = when {
                personalDrainTotal > 0.005 && safeIncome > 0.005 && personalDrainTotal >= safeIncome * 0.25 -> "Cut: Personal draws"
                overdueBillsCount > 0 -> "Pay: Overdue bills"
                else -> ""
            },
            advicePointsSw = buildList {
                add(billsAdviceSwText)
                if (overdueBillsCount > 0 && overdueBillsTotal > 0.005) {
                    add("Kiasi cha haraka kinachohitajika kwa bili zilizopitiliza: ${FormatUtils.formatCompactMoney(overdueBillsTotal, currency)}.")
                }
            },
            advicePointsEn = buildList {
                add(billsAdviceEnText)
                if (overdueBillsCount > 0 && overdueBillsTotal > 0.005) {
                    add("Immediate amount needed to clear overdue bills: ${FormatUtils.formatCompactMoney(overdueBillsTotal, currency)}.")
                }
            }
        )

        // Domain 6: Savings Reserves, Runway & Data Security Posture
        val depositsSum = FinancialMathEngine.sumMoneyOf(savingsLogs.filter { it.isDeposit }) { it.amount }
        val withdrawalsSum = FinancialMathEngine.sumMoneyOf(savingsLogs.filter { !it.isDeposit }) { it.amount }
        val netSavingsFlow = FinancialMathEngine.subtractMoney(depositsSum, withdrawalsSum)
        val pctTarget = if (totalSavingsTarget > 0.005) {
            FinancialMathEngine.percentageOf(totalSaved, totalSavingsTarget, clamp0To100 = true).roundToInt()
        } else 0
        val securityGaps = mutableListOf<String>()
        val securityGapsEn = mutableListOf<String>()
        if (!pinOrBiometricEnabled) {
            securityGaps += "PIN/Biometric imezimwa"
            securityGapsEn += "PIN/Biometric off"
        }
        if (!autoPhoneBackupEnabled) {
            securityGaps += "Auto-Backup imezimwa"
            securityGapsEn += "Auto-Backup off"
        }
        val savFindingSw = buildString {
            append("Akiba: ${FormatUtils.formatCompactMoney(totalSaved, currency)} ($pctTarget% ya malengo ${savingsGoals.size}) · Uhimilivu: ${String.format(Locale.US, "%.1f", runwayMonths)} miezi.")
            if (withdrawalsSum > depositsSum * 0.6 && withdrawalsSum > 0.005) {
                append(" Utoaji akiba (${FormatUtils.formatCompactMoney(withdrawalsSum, currency)}) ni mkubwa.")
            }
            if (deletedRecordsCount > 0) {
                append(" Kikapu kina rekodi $deletedRecordsCount.")
            }
        }
        val savFindingEn = buildString {
            append("Saved: ${FormatUtils.formatCompactMoney(totalSaved, currency)} ($pctTarget% across ${savingsGoals.size} goals) · Runway: ${String.format(Locale.US, "%.1f", runwayMonths)} mo.")
            if (withdrawalsSum > depositsSum * 0.6 && withdrawalsSum > 0.005) {
                append(" Heavy savings withdrawals (${FormatUtils.formatCompactMoney(withdrawalsSum, currency)}).")
            }
            if (deletedRecordsCount > 0) {
                append(" Recovery vault holds $deletedRecordsCount deleted item(s).")
            }
        }
        val savAdviceSwText = when {
            !pinOrBiometricEnabled || !autoPhoneBackupEnabled ->
                "Washa ${securityGaps.joinToString(" na ")} kwenye Mipangilio kulinda data zako, na uhifadhi akiba kufikia miezi 3 ya matumizi."
            withdrawalsSum > depositsSum * 0.6 && withdrawalsSum > 0.005 ->
                "Punguza kutoa akiba mara kwa mara; weka akiba ya dharura kufidia miezi 3+."
            runwayMonths < 3.0 ->
                "Ongeza akiba kidogo kidogo kila mapato yanapoingia ili ufikie akiba ya miezi 3+."
            else -> "Akiba na usalama wa data vipo katika kiwango bora sana!"
        }
        val savAdviceEnText = when {
            !pinOrBiometricEnabled || !autoPhoneBackupEnabled ->
                "Enable ${securityGapsEn.joinToString(" and ")} in Settings to protect data, and build toward 3+ months cash runway."
            withdrawalsSum > depositsSum * 0.6 && withdrawalsSum > 0.005 ->
                "Slow down savings withdrawals so emergency reserves stay intact."
            runwayMonths < 3.0 ->
                "Keep channeling 10–15% of net profit into savings until runway reaches 3+ months."
            else -> "Reserves, runway, and data security are all in great shape!"
        }
        moduleAudits += DataModuleAudit(
            domain = BusinessDataDomain.SAVINGS_PROTECTION,
            titleSw = "Akiba, Uhimilivu & Usalama",
            titleEn = "Savings, Runway & Security",
            headlineValue = FormatUtils.formatCompactMoney(totalSaved, currency),
            statusLabelSw = if (runwayMonths < 1.0 || securityGaps.isNotEmpty()) "Boresha" else "Imara",
            statusLabelEn = if (runwayMonths < 1.0 || securityGapsEn.isNotEmpty()) "Strengthen" else "Strong",
            findingSw = savFindingSw,
            findingEn = savFindingEn,
            adviceSw = savAdviceSwText,
            adviceEn = savAdviceEnText,
            severity = if (runwayMonths < 1.0 || (!pinOrBiometricEnabled && totalRecordsAnalyzed >= 5)) InsightSeverity.WARNING else InsightSeverity.POSITIVE,
            targetRoute = if (!pinOrBiometricEnabled || !autoPhoneBackupEnabled) "settings" else "savings",
            issueTagSw = when {
                securityGaps.isNotEmpty() -> "Shida: ${securityGaps.first()}"
                runwayMonths < 1.0 -> "Shida: Uhimilivu chini ya mwezi 1"
                else -> ""
            },
            issueTagEn = when {
                securityGapsEn.isNotEmpty() -> "Issue: ${securityGapsEn.first()}"
                runwayMonths < 1.0 -> "Issue: Under 1 mo runway"
                else -> ""
            },
            cutTargetTagSw = when {
                withdrawalsSum > depositsSum * 0.6 && withdrawalsSum > 0.005 -> "Punguza: Kutoa akiba"
                securityGaps.isNotEmpty() -> "Washa: Ulinzi & Backup"
                else -> ""
            },
            cutTargetTagEn = when {
                withdrawalsSum > depositsSum * 0.6 && withdrawalsSum > 0.005 -> "Cut: Savings withdrawals"
                securityGapsEn.isNotEmpty() -> "Enable: Lock & Backup"
                else -> ""
            },
            advicePointsSw = listOfNotNull(
                savAdviceSwText,
                if (securityGaps.isNotEmpty() && withdrawalsSum > depositsSum * 0.6 && withdrawalsSum > 0.005) {
                    "Punguza kutoa akiba (${FormatUtils.formatCompactMoney(withdrawalsSum, currency)}) ili uhimilivu usishuke."
                } else null
            ),
            advicePointsEn = listOfNotNull(
                savAdviceEnText,
                if (securityGapsEn.isNotEmpty() && withdrawalsSum > depositsSum * 0.6 && withdrawalsSum > 0.005) {
                    "Reduce savings withdrawals (${FormatUtils.formatCompactMoney(withdrawalsSum, currency)}) to protect reserves."
                } else null
            )
        )

        // Append extra cross-module action directives (Draft Invoices, Pending SMS Alerts, Security/Backup, Savings)
        if (draftInvoices.isNotEmpty()) {
            actions += HealthActionDirective(
                id = "act_issue_draft_invoices",
                priority = priorityCounter++,
                titleSw = "Tuma ankara za rasimu ${draftInvoices.size} (${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)})",
                titleEn = "Issue ${draftInvoices.size} draft invoice(s) (${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)})",
                actionStepSw = "Una ankara ambazo bado hazijatumwa kwa wateja. Zikamilishe na uzitume leo kuongeza mapato.",
                actionStepEn = "You have unsent draft invoices ready. Finalize and send them to accelerate incoming cash.",
                estimatedSavingsMonthly = draftInvoicesTotal,
                targetRoute = "invoices",
                severity = InsightSeverity.WARNING,
                domain = BusinessDataDomain.INCOME_GROWTH,
                impactKind = "collect",
                issueTagSw = "Shida: Rasimu ${draftInvoices.size} hazijatumwa",
                issueTagEn = "Issue: ${draftInvoices.size} unsent draft(s)",
                cutTargetTagSw = "Kusanya: ~${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)}",
                cutTargetTagEn = "Collect: ~${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)}",
                bulletPointsSw = listOf(
                    "Shida: kuna ankara ${draftInvoices.size} zimebaki rasimu bila kutumwa kwa wateja.",
                    "Hatua: kagua na zitume leo ili kugeuza rasimu kuwa fedha halisi (~${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)})."
                ),
                bulletPointsEn = listOf(
                    "Issue: ${draftInvoices.size} draft invoice(s) are sitting unsent to buyers.",
                    "Action: finalize and send them today to unlock ~${FormatUtils.formatCompactMoney(draftInvoicesTotal, currency)}."
                )
            )
        }

        if (pendingAlertsCount > 0) {
            actions += HealthActionDirective(
                id = "act_confirm_sms_alerts",
                priority = priorityCounter++,
                titleSw = "Thibitisha arifa $pendingAlertsCount za SMS/Benki",
                titleEn = "Review $pendingAlertsCount SMS/bank balance alert(s)",
                actionStepSw = "Kuna mabadiliko ya salio la benki au mtandao yametambuliwa — yapitie kwenye Wallet kuweka hesabu sawa.",
                actionStepEn = "Unconfirmed bank/mobile alerts were detected — approve them in Wallet to keep balances synced.",
                estimatedSavingsMonthly = 0.0,
                targetRoute = "wallet",
                severity = InsightSeverity.WARNING,
                domain = BusinessDataDomain.WALLET_LIQUIDITY,
                impactKind = "protect",
                issueTagSw = "Shida: Arifa $pendingAlertsCount za SMS wazi",
                issueTagEn = "Issue: $pendingAlertsCount unconfirmed alert(s)",
                cutTargetTagSw = "Sawazisha: Wallet & Benki",
                cutTargetTagEn = "Sync: Wallet & Bank balances",
                bulletPointsSw = listOf(
                    "Shida: arifa $pendingAlertsCount za mabadiliko ya salio hazijathibitishwa kwenye daftari.",
                    "Hatua: fungua Wallet upitie na uthibitishe ili kuepuka tofauti ya mahesabu."
                ),
                bulletPointsEn = listOf(
                    "Issue: $pendingAlertsCount SMS/bank balance alerts remain unconfirmed.",
                    "Action: review and confirm them in Wallet so ledger totals stay accurate."
                )
            )
        }

        if (!pinOrBiometricEnabled || !autoPhoneBackupEnabled) {
            actions += HealthActionDirective(
                id = "act_harden_security_backup",
                priority = priorityCounter++,
                titleSw = "Linda daftari: ${securityGaps.joinToString(" & ")}",
                titleEn = "Protect ledger: ${securityGapsEn.joinToString(" & ")}",
                actionStepSw = "Washa kufuli la Fingerprint/PIN na hifadhi ya kiotomatiki kwenye Mipangilio ili usipoteze rekodi zako.",
                actionStepEn = "Turn on Fingerprint/PIN lock and automatic phone backup in Settings to safeguard your financial records.",
                estimatedSavingsMonthly = 0.0,
                targetRoute = "settings",
                severity = InsightSeverity.INFO,
                domain = BusinessDataDomain.SAVINGS_PROTECTION,
                impactKind = "protect",
                issueTagSw = "Shida: ${securityGaps.joinToString(" · ")}",
                issueTagEn = "Issue: ${securityGapsEn.joinToString(" · ")}",
                cutTargetTagSw = "Punguza: Hatari ya kupoteza data",
                cutTargetTagEn = "Reduce: Data loss exposure",
                bulletPointsSw = buildList {
                    if (!pinOrBiometricEnabled) add("Shida: ulinzi wa PIN/Fingerprint umezimwa — mtu yeyote anaweza kufungua daftari.")
                    if (!autoPhoneBackupEnabled) add("Shida: hifadhi ya kiotomatiki (Auto-Backup) imezimwa.")
                    add("Hatua: washa ulinzi na backup kwenye Mipangilio kulinda historia yako yote.")
                },
                bulletPointsEn = buildList {
                    if (!pinOrBiometricEnabled) add("Issue: PIN/Fingerprint lock is off — ledger data is unprotected.")
                    if (!autoPhoneBackupEnabled) add("Issue: Automatic backup is disabled.")
                    add("Action: enable lock & auto-backup in Settings to safeguard all records.")
                }
            )
        }

        if (runwayMonths < 2.0 && safeIncome > 0.005 && actions.size < 8) {
            val targetMonthlyReserve = safeIncome * 0.15
            actions += HealthActionDirective(
                id = "act_build_runway",
                priority = priorityCounter++,
                titleSw = "Jenga akiba ya dharura (15% ya mapato)",
                titleEn = "Build emergency buffer (15% of revenue)",
                actionStepSw = "Uhimilivu wako ni miezi ${String.format(Locale.US, "%.1f", runwayMonths)}. Tenga ~${FormatUtils.formatCompactMoney(targetMonthlyReserve, currency)} kwenye Akiba kujikinga na dharura.",
                actionStepEn = "Cash runway is ${String.format(Locale.US, "%.1f", runwayMonths)} mo. Transfer ~${FormatUtils.formatCompactMoney(targetMonthlyReserve, currency)} to Savings.",
                estimatedSavingsMonthly = targetMonthlyReserve,
                targetRoute = "savings",
                severity = InsightSeverity.INFO,
                domain = BusinessDataDomain.SAVINGS_PROTECTION,
                impactKind = "protect",
                issueTagSw = "Shida: Uhimilivu mfupi (${String.format(Locale.US, "%.1f", runwayMonths)} miezi)",
                issueTagEn = "Issue: Short runway (${String.format(Locale.US, "%.1f", runwayMonths)} mo)",
                cutTargetTagSw = "Tenga: Akiba 15% ya mapato",
                cutTargetTagEn = "Reserve: 15% into Savings",
                bulletPointsSw = listOf(
                    "Shida: akiba ya sasa inatosha miezi ${String.format(Locale.US, "%.1f", runwayMonths)} pekee (chini ya miezi 3 salama).",
                    "Hatua: punguza matumizi yasiyo ya lazima na uhamishe ~${FormatUtils.formatCompactMoney(targetMonthlyReserve, currency)} kwenda Akiba."
                ),
                bulletPointsEn = listOf(
                    "Issue: current reserves cover only ${String.format(Locale.US, "%.1f", runwayMonths)} months (below the 3-month safety target).",
                    "Action: trim discretionary spend and route ~${FormatUtils.formatCompactMoney(targetMonthlyReserve, currency)} into Savings."
                )
            )
        }

        val finalActions = actions
            .mapIndexed { idx, dir -> dir.copy(priority = idx + 1) }
            .take(8)

        val topPayee = topPayees.firstOrNull()
        return SpendDiagnosticsSummary(
            totalOutflow = totalOutflow,
            totalOperatingIncome = safeIncome,
            burnRatioPct = burnRatioPct,
            estimatedLeakTotal = estimatedLeakTotal,
            potentialRecoverableAmount = potentialSaved,
            topCategoryNameSw = topCat?.labelSw.orEmpty(),
            topCategoryNameEn = topCat?.labelEn.orEmpty(),
            topCategoryAmount = topCat?.amount ?: 0.0,
            topCategorySharePct = topCat?.sharePct ?: 0f,
            topPayeeName = topPayee?.labelEn.orEmpty(),
            topPayeeAmount = topPayee?.amount ?: 0.0,
            topCategories = topCategories,
            topPayees = topPayees,
            flowBuckets = flowBuckets,
            leaks = leaks,
            actionPlan = finalActions,
            totalRecordsAnalyzed = totalRecordsAnalyzed,
            moduleAudits = moduleAudits,
            topIncomeSources = topIncomeSources,
            walletBalanceTotal = walletBal,
            pendingAlertsCount = pendingAlertsCount,
            draftInvoicesCount = draftInvoices.size,
            draftInvoicesTotal = draftInvoicesTotal,
            openReceivablesTotal = openReceivables,
            savingsTotalSaved = totalSaved,
            savingsNetPeriod = netSavingsFlow,
            channelBalancesSummarySw = channelSummarySw,
            channelBalancesSummaryEn = channelSummaryEn,
            currency = currency
        )
    }

    private fun flowLabels(kind: LedgerFlowKind): Pair<String, String> = when (kind) {
        LedgerFlowKind.DIRECT_EXPENSE_OUT -> "Matumizi ya Kazi" to "Business Expenses"
        LedgerFlowKind.BILL_OUT -> "Bili" to "Bills"
        LedgerFlowKind.HOUSEHOLD_OUT -> "Nyumbani" to "Household"
        LedgerFlowKind.NETWORK_FEE_OUT -> "Makato & Ada" to "Network Fees"
        LedgerFlowKind.DEPENDS_SPEND_OUT -> "Matumizi Mengine" to "Personal & Other"
        LedgerFlowKind.SAVINGS_DEPOSIT_OUT -> "Akiba" to "Savings"
        LedgerFlowKind.SAVINGS_WITHDRAWAL_IN -> "Kutoa Akiba" to "Savings Draw"
        LedgerFlowKind.OPERATING_INCOME -> "Mapato" to "Income"
        LedgerFlowKind.WALLET_TRANSFER -> "Uhamisho" to "Transfer"
        LedgerFlowKind.BALANCE_SYNC -> "Usawazisho" to "Balance Sync"
    }
}

object PartyDirectoryEngine {

    private data class MutableParty(
        var displayName: String,
        var phone: String = "",
        var email: String = "",
        var address: String = "",
        var isHousehold: Boolean = false,
        var isCustomer: Boolean = false,
        var isVendor: Boolean = false,
        var isSavings: Boolean = false,
        var totalReceived: Double = 0.0,
        var totalPaidOut: Double = 0.0,
        var savingsTotal: Double = 0.0,
        var unpaidReceivables: Double = 0.0,
        var unpaidBills: Double = 0.0,
        var invoiceCount: Int = 0,
        var billCount: Int = 0,
        var savingsCount: Int = 0,
        var transactionCount: Int = 0,
        var pendingCount: Int = 0,
        val modules: MutableSet<String> = mutableSetOf(),
        var lastActivityDate: String = ""
    )

    /**
     * Extracts a recognized person/party name from a savings log note formatted as "Name · Note".
     */
    fun extractPartyFromSavingsNote(note: String): String {
        val clean = note.trim()
        if (clean.isEmpty()) return ""
        val sepIndex = clean.indexOf("·")
        if (sepIndex > 0) {
            return clean.substring(0, sepIndex).trim()
        }
        return ""
    }

    /**
     * Indexes EVERY name entered anywhere across Transactions, Pending Payments, Bills, Savings, and Invoices
     * so the entire app recognizes and remembers every person or entity automatically.
     */
    fun buildDirectory(
        transactions: List<TransactionEntity>,
        invoices: List<InvoiceWithItems>,
        bills: List<BillEntity>,
        savingsGoals: List<SavingsGoalEntity> = emptyList(),
        savingsLogs: List<SavingsLogEntity> = emptyList(),
        pendingTransactions: List<PendingTransactionEntity> = emptyList()
    ): List<PartySummary> {
        val map = LinkedHashMap<String, MutableParty>()
        val seenTxnIds = transactions.map { it.id }.toSet()

        fun getOrCreate(rawName: String): MutableParty? {
            val clean = rawName.trim()
            if (clean.isBlank()) return null
            val key = clean.lowercase(Locale.ROOT)
            return map.getOrPut(key) { MutableParty(displayName = clean) }
        }

        // 1. Transactions (including manual, invoice, bill, household, and savings-linked entries)
        val savingsLogIdsSeen = mutableSetOf<String>()
        transactions.forEach { txn ->
            val p = getOrCreate(txn.party) ?: return@forEach
            val cleanAmt = FinancialMathEngine.safeMoney(txn.amount)
            if (AutoAccountingEngine.isHouseholdTransaction(txn)) {
                p.isHousehold = true
            }
            if (txn.source == "savings") {
                p.isSavings = true
                p.savingsCount++
                p.savingsTotal = FinancialMathEngine.addMoney(p.savingsTotal, cleanAmt)
                p.modules += "savings"
                txn.linkedId?.let { savingsLogIdsSeen += it }
            } else {
                p.transactionCount++
                p.modules += "transaction"
                if (txn.isIncome) {
                    p.isCustomer = true
                    p.totalReceived = FinancialMathEngine.addMoney(p.totalReceived, cleanAmt)
                } else {
                    p.isVendor = true
                    p.totalPaidOut = FinancialMathEngine.addMoney(p.totalPaidOut, cleanAmt)
                }
            }
            if (txn.date > p.lastActivityDate) p.lastActivityDate = txn.date
        }

        // 2. Invoices (Customer names + contact details)
        invoices.forEach { inv ->
            val p = getOrCreate(inv.invoice.customerName) ?: return@forEach
            p.isCustomer = true
            p.invoiceCount++
            p.modules += "invoice"
            if (p.phone.isBlank() && inv.invoice.customerPhone.isNotBlank()) p.phone = inv.invoice.customerPhone
            if (p.email.isBlank() && inv.invoice.customerEmail.isNotBlank()) p.email = inv.invoice.customerEmail
            if (p.address.isBlank() && inv.invoice.customerAddress.isNotBlank()) p.address = inv.invoice.customerAddress
            if (!inv.isDraft && inv.balance > 0.005) {
                p.unpaidReceivables = FinancialMathEngine.addMoney(p.unpaidReceivables, inv.balance)
            }
            if (inv.invoice.issueDate > p.lastActivityDate) p.lastActivityDate = inv.invoice.issueDate
        }

        // 3. Bills (Payee names)
        bills.forEach { bill ->
            val p = getOrCreate(bill.payee) ?: return@forEach
            if (AutoAccountingEngine.isHouseholdBill(bill)) {
                p.isHousehold = true
            }
            p.isVendor = true
            p.billCount++
            p.modules += "bill"
            if (!bill.paid) {
                p.unpaidBills = FinancialMathEngine.addMoney(p.unpaidBills, bill.amount)
            }
            if (bill.dueDate > p.lastActivityDate) p.lastActivityDate = bill.dueDate
        }

        // 4. Savings Goals & Logs (Contributor names and goal titles not already covered by linked txns)
        val goalsById = savingsGoals.associateBy { it.id }
        savingsLogs.forEach { log ->
            if (log.id in savingsLogIdsSeen) return@forEach
            val parsedParty = extractPartyFromSavingsNote(log.note)
            val name = parsedParty.ifBlank { goalsById[log.savingsId]?.title.orEmpty() }
            val p = getOrCreate(name) ?: return@forEach
            p.isSavings = true
            p.savingsCount++
            p.savingsTotal = FinancialMathEngine.addMoney(p.savingsTotal, log.amount)
            p.modules += "savings"
            if (log.date > p.lastActivityDate) p.lastActivityDate = log.date
        }

        savingsGoals.forEach { goal ->
            val key = goal.title.trim().lowercase(Locale.ROOT)
            if (key.isNotBlank() && key !in map) {
                val p = getOrCreate(goal.title) ?: return@forEach
                p.isSavings = true
                p.savingsTotal = FinancialMathEngine.addMoney(p.savingsTotal, goal.currentAmount)
                p.modules += "savings"
                if (goal.updatedAt > p.lastActivityDate) p.lastActivityDate = goal.updatedAt
            }
        }

        // 5. Pending Transactions (Incoming & Outgoing — including unpaid, partial, phone, location, zero double counting)
        pendingTransactions.forEach { pending ->
            val p = getOrCreate(pending.party) ?: return@forEach
            p.pendingCount++
            p.modules += "pending"
            if (p.phone.isBlank() && pending.phoneNumber.isNotBlank()) p.phone = pending.phoneNumber
            if (p.address.isBlank() && pending.location.isNotBlank()) p.address = pending.location
            val isLinkedInLedger = !pending.linkedTxnId.isNullOrBlank() && pending.linkedTxnId in seenTxnIds
            if (pending.isIncome) {
                p.isCustomer = true
                if (!pending.isFullyPaid) {
                    p.unpaidReceivables = FinancialMathEngine.addMoney(p.unpaidReceivables, pending.remainingAmount)
                }
                if (pending.effectivePaidAmount > 0.005 && !isLinkedInLedger) {
                    p.totalReceived = FinancialMathEngine.addMoney(p.totalReceived, pending.effectivePaidAmount)
                }
            } else {
                if (AutoAccountingEngine.isHouseholdText("${pending.description} ${pending.category} ${pending.party}")) {
                    p.isHousehold = true
                }
                p.isVendor = true
                if (!pending.isFullyPaid) {
                    p.unpaidBills = FinancialMathEngine.addMoney(p.unpaidBills, pending.remainingAmount)
                }
                if (pending.effectivePaidAmount > 0.005 && !isLinkedInLedger) {
                    p.totalPaidOut = FinancialMathEngine.addMoney(p.totalPaidOut, pending.effectivePaidAmount)
                }
            }
            if (pending.expectedDate > p.lastActivityDate) p.lastActivityDate = pending.expectedDate
        }

        return map.values.map { p ->
            val role = when {
                p.isHousehold -> PartyRole.HOUSEHOLD
                p.isCustomer && p.isVendor -> PartyRole.BOTH
                p.isCustomer -> PartyRole.CUSTOMER
                p.isVendor -> PartyRole.VENDOR
                p.isSavings -> PartyRole.SAVINGS
                else -> PartyRole.VENDOR
            }
            PartySummary(
                name = p.displayName,
                role = role,
                phone = p.phone,
                email = p.email,
                address = p.address,
                totalReceived = p.totalReceived,
                totalPaidOut = p.totalPaidOut,
                savingsTotal = p.savingsTotal,
                unpaidReceivables = p.unpaidReceivables,
                unpaidBills = p.unpaidBills,
                invoiceCount = p.invoiceCount,
                billCount = p.billCount,
                savingsCount = p.savingsCount,
                transactionCount = p.transactionCount,
                pendingCount = p.pendingCount,
                modules = p.modules.toSet(),
                lastActivityDate = p.lastActivityDate
            )
        }.sortedWith(
            compareByDescending<PartySummary> { it.unpaidReceivables > 0.0 }
                .thenByDescending { it.unpaidReceivables + it.unpaidBills + it.totalReceived + it.totalPaidOut + it.savingsTotal }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
    }

    /**
     * Finds an exact case-insensitive match for any typed name in the directory.
     */
    fun matchParty(query: String, directory: List<PartySummary>): PartySummary? {
        val clean = query.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return null
        return directory.firstOrNull { it.name.trim().lowercase(Locale.ROOT) == clean }
    }

    /**
     * Returns all names the user has saved under Household Bills so the system
     * automatically recognizes them in future entries.
     */
    fun householdNames(directory: List<PartySummary>): Set<String> =
        directory
            .filter { it.role == PartyRole.HOUSEHOLD }
            .map { it.name.trim() }
            .filter { it.isNotBlank() }
            .toSet()

    /**
     * Suggests matching names across all modules using real user-saved records only.
     */
    fun suggestParties(
        query: String,
        directory: List<PartySummary>,
        limit: Int = 8
    ): List<PartySummary> {
        val q = query.trim().lowercase(Locale.ROOT)
        val combined = LinkedHashMap<String, PartySummary>()

        directory.forEach { p ->
            val key = p.name.trim().lowercase(Locale.ROOT)
            if (key.isNotBlank()) {
                combined[key] = p
            }
        }

        val all = combined.values.toList()
        if (q.isEmpty()) return all.take(limit)

        val startsWith = all.filter { it.name.lowercase(Locale.ROOT).startsWith(q) }
        val contains = all.filter {
            val low = it.name.lowercase(Locale.ROOT)
            !low.startsWith(q) && low.contains(q)
        }
        return (startsWith + contains).take(limit)
    }
}
