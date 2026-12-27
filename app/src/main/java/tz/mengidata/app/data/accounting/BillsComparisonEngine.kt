package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import java.util.Locale
import kotlin.math.abs

enum class BillCategoryTab {
    HOUSEHOLD,
    PERSONAL
}

enum class HigherBillCategory {
    HOUSEHOLD,
    PERSONAL,
    EQUAL,
    NONE
}

sealed interface BillLedgerEntry {
    val stableKey: String
    val title: String
    val party: String
    val category: String
    val method: String
    val amount: Double
    val dayIso: String
    val sortTimestamp: String
    val tab: BillCategoryTab
    val isPaid: Boolean
    val isOverdue: Boolean
    val isAutoFromLedger: Boolean
    val notes: String

    data class ScheduledBill(
        val bill: BillEntity,
        override val dayIso: String,
        override val tab: BillCategoryTab
    ) : BillLedgerEntry {
        override val stableKey: String get() = "bill_${bill.id}"
        override val title: String get() = bill.name
        override val party: String get() = bill.payee
        override val category: String get() = bill.category
        override val method: String get() = bill.method
        override val amount: Double get() = FinancialMathEngine.safeMoney(bill.amount)
        override val sortTimestamp: String get() = bill.createdAt.ifBlank { dayIso }
        override val isPaid: Boolean get() = bill.paid
        override val isOverdue: Boolean get() = bill.isOverdue
        override val isAutoFromLedger: Boolean get() = false
        override val notes: String get() = bill.notes
    }

    data class AutoExpense(
        val txn: TransactionEntity,
        override val dayIso: String,
        override val tab: BillCategoryTab
    ) : BillLedgerEntry {
        override val stableKey: String get() = "txn_${txn.id}"
        override val title: String get() = txn.description.ifBlank { txn.category }
        override val party: String get() = txn.party
        override val category: String get() = txn.category
        override val method: String get() = txn.method
        override val amount: Double get() = FinancialMathEngine.safeMoney(txn.amount)
        override val sortTimestamp: String get() = txn.createdAt.ifBlank { dayIso }
        override val isPaid: Boolean get() = true
        override val isOverdue: Boolean get() = false
        override val isAutoFromLedger: Boolean get() = true
        override val notes: String get() = txn.notes
    }
}

data class DailyBillGroup(
    val dayIso: String,
    val entries: List<BillLedgerEntry>,
    val dayTotal: Double,
    val otherCategoryDayTotal: Double,
    val billCount: Int,
    val autoTxnCount: Int
) {
    val totalCount: Int get() = entries.size
    val isHigherThanOtherOnDay: Boolean get() = dayTotal > otherCategoryDayTotal + 0.005 && otherCategoryDayTotal > 0.005
    val isLowerThanOtherOnDay: Boolean get() = otherCategoryDayTotal > dayTotal + 0.005 && dayTotal > 0.005
    val dayDifference: Double get() = abs(FinancialMathEngine.subtractMoney(dayTotal, otherCategoryDayTotal))
}

data class BillMonthSummary(
    val monthKey: String,
    val householdTotal: Double = 0.0,
    val personalTotal: Double = 0.0,
    val totalCount: Int = 0,
    val unpaidCount: Int = 0
) {
    val combinedTotal: Double get() = FinancialMathEngine.addMoney(householdTotal, personalTotal)
}

data class BillsComparisonSummary(
    val todayIso: String,
    val activeMonthKey: String = "",
    val availableMonths: List<BillMonthSummary> = emptyList(),
    val householdTotal: Double = 0.0,
    val personalTotal: Double = 0.0,
    val householdTodayTotal: Double = 0.0,
    val personalTodayTotal: Double = 0.0,
    val householdDailyAvg: Double = 0.0,
    val personalDailyAvg: Double = 0.0,
    val householdCount: Int = 0,
    val personalCount: Int = 0,
    val householdUnpaidCount: Int = 0,
    val personalUnpaidCount: Int = 0,
    val householdOverdueCount: Int = 0,
    val personalOverdueCount: Int = 0,
    val householdPaidCount: Int = 0,
    val personalPaidCount: Int = 0,
    val householdAutoCount: Int = 0,
    val personalAutoCount: Int = 0,
    val householdDaysCount: Int = 0,
    val personalDaysCount: Int = 0,
    val householdShare: Float = 0.5f,
    val personalShare: Float = 0.5f,
    val higherOverall: HigherBillCategory = HigherBillCategory.NONE,
    val overallDifference: Double = 0.0,
    val higherToday: HigherBillCategory = HigherBillCategory.NONE,
    val todayDifference: Double = 0.0,
    val householdDailyGroups: List<DailyBillGroup> = emptyList(),
    val personalDailyGroups: List<DailyBillGroup> = emptyList(),
    val dueNowCount: Int = 0,
    val householdPaidTotal: Double = 0.0,
    val personalPaidTotal: Double = 0.0,
    val householdUnpaidTotal: Double = 0.0,
    val personalUnpaidTotal: Double = 0.0
) {
    val combinedTotal: Double get() = FinancialMathEngine.addMoney(householdTotal, personalTotal)
    val paidTotal: Double get() = FinancialMathEngine.addMoney(householdPaidTotal, personalPaidTotal)
    val unpaidTotal: Double get() = FinancialMathEngine.addMoney(householdUnpaidTotal, personalUnpaidTotal)

    fun dailyGroupsFor(tab: BillCategoryTab): List<DailyBillGroup> =
        if (tab == BillCategoryTab.HOUSEHOLD) householdDailyGroups else personalDailyGroups

    fun countFor(tab: BillCategoryTab): Int =
        if (tab == BillCategoryTab.HOUSEHOLD) householdCount else personalCount

    fun unpaidCountFor(tab: BillCategoryTab): Int =
        if (tab == BillCategoryTab.HOUSEHOLD) householdUnpaidCount else personalUnpaidCount

    fun overdueCountFor(tab: BillCategoryTab): Int =
        if (tab == BillCategoryTab.HOUSEHOLD) householdOverdueCount else personalOverdueCount

    fun paidCountFor(tab: BillCategoryTab): Int =
        if (tab == BillCategoryTab.HOUSEHOLD) householdPaidCount else personalPaidCount

    fun autoCountFor(tab: BillCategoryTab): Int =
        if (tab == BillCategoryTab.HOUSEHOLD) householdAutoCount else personalAutoCount
}

/**
 * Automatically separates all Bills and unlinked Expense Transactions into two
 * comparable categories — Household Bill vs Personal Bill — grouped automatically per day
 * with zero duplicate counting and instant higher-spending detection.
 */
object BillsComparisonEngine {

    private val isoDatePrefixRegex = Regex("^\\d{4}-\\d{2}-\\d{2}")

    fun normalizeDayIso(raw: String, fallback: String): String {
        val clean = raw.trim()
        return if (clean.length >= 10 && isoDatePrefixRegex.containsMatchIn(clean)) {
            clean.substring(0, 10)
        } else {
            fallback
        }
    }

    fun resolveBillMonthKey(bill: BillEntity, fallbackTodayIso: String = FormatUtils.todayIso()): String {
        val rawDate = when {
            bill.paid && bill.paidDate.isNotBlank() -> bill.paidDate
            bill.dueDate.isNotBlank() -> bill.dueDate
            else -> bill.createdAt
        }
        return FormatUtils.monthKey(normalizeDayIso(rawDate, fallbackTodayIso))
    }

    fun analyze(
        bills: List<BillEntity>,
        transactions: List<TransactionEntity>,
        todayIso: String = FormatUtils.todayIso(),
        monthKey: String? = null
    ): BillsComparisonSummary {
        val linkedTxnIds = bills
            .mapNotNull { it.linkedTxnId?.takeIf { id -> id.isNotBlank() } }
            .toSet()
        val billIds = bills.map { it.id }.toSet()

        val allEntries = ArrayList<BillLedgerEntry>(bills.size + transactions.size)

        // 1. Scheduled / recorded bills (automatically routed into Household vs Personal)
        for (bill in bills) {
            val tab = if (AutoAccountingEngine.isHouseholdBill(bill)) {
                BillCategoryTab.HOUSEHOLD
            } else {
                BillCategoryTab.PERSONAL
            }
            val rawDate = when {
                bill.paid && bill.paidDate.isNotBlank() -> bill.paidDate
                bill.dueDate.isNotBlank() -> bill.dueDate
                else -> bill.createdAt
            }
            val dayIso = normalizeDayIso(rawDate, todayIso)
            allEntries += BillLedgerEntry.ScheduledBill(
                bill = bill,
                dayIso = dayIso,
                tab = tab
            )
        }

        // 2. Unlinked ledger expense transactions (auto-pulled per day, zero duplicates)
        for (txn in transactions) {
            if (txn.isIncome) continue
            if (AutoAccountingEngine.isWalletTransfer(txn) || AutoAccountingEngine.isWalletBalanceSync(txn)) continue
            if (AutoAccountingEngine.isSavingsTransaction(txn)) continue
            if (txn.id in linkedTxnIds) continue
            if (txn.source == "bill" && txn.linkedId != null && txn.linkedId in billIds) continue

            val tab = if (AutoAccountingEngine.isHouseholdTransaction(txn)) {
                BillCategoryTab.HOUSEHOLD
            } else {
                BillCategoryTab.PERSONAL
            }
            val dayIso = normalizeDayIso(txn.date.ifBlank { txn.createdAt }, todayIso)
            allEntries += BillLedgerEntry.AutoExpense(
                txn = txn,
                dayIso = dayIso,
                tab = tab
            )
        }

        // Build independent per-month summaries so every month stands completely on its own
        val currentMonthKey = FormatUtils.monthKey(todayIso)
        val prevMonthKey = FormatUtils.monthKey(FormatUtils.addMonthsIso(todayIso, -1))
        val targetMonth = monthKey?.trim()?.takeIf { it.length >= 7 }?.substring(0, 7)

        val entriesByMonth = allEntries.groupBy { FormatUtils.monthKey(it.dayIso) }
        val monthKeysSet = LinkedHashSet<String>().apply {
            add(currentMonthKey)
            add(prevMonthKey)
            if (targetMonth != null) add(targetMonth)
            addAll(entriesByMonth.keys)
        }
        val availableMonths = monthKeysSet
            .sortedDescending()
            .map { mk ->
                val list = entriesByMonth[mk].orEmpty()
                val hhTotal = FinancialMathEngine.sumMoneyOf(list.filter { it.tab == BillCategoryTab.HOUSEHOLD }) { it.amount }
                val psTotal = FinancialMathEngine.sumMoneyOf(list.filter { it.tab == BillCategoryTab.PERSONAL }) { it.amount }
                BillMonthSummary(
                    monthKey = mk,
                    householdTotal = hhTotal,
                    personalTotal = psTotal,
                    totalCount = list.size,
                    unpaidCount = list.count { !it.isPaid }
                )
            }

        // Strict single-month isolation when monthKey is provided — previous months never mix into this month
        val scopedEntries = if (targetMonth != null) {
            entriesByMonth[targetMonth].orEmpty()
        } else {
            allEntries
        }
        val scopedBills = if (targetMonth != null) {
            bills.filter { resolveBillMonthKey(it, todayIso) == targetMonth }
        } else {
            bills
        }

        val householdEntries = scopedEntries.filter { it.tab == BillCategoryTab.HOUSEHOLD }
        val personalEntries = scopedEntries.filter { it.tab == BillCategoryTab.PERSONAL }

        val householdByDay = householdEntries.groupBy { it.dayIso }
        val personalByDay = personalEntries.groupBy { it.dayIso }

        val householdDayTotals = householdByDay.mapValues { (_, list) -> FinancialMathEngine.sumMoneyOf(list) { it.amount } }
        val personalDayTotals = personalByDay.mapValues { (_, list) -> FinancialMathEngine.sumMoneyOf(list) { it.amount } }

        val householdDailyGroups = buildDailyGroups(
            grouped = householdByDay,
            otherDayTotals = personalDayTotals
        )
        val personalDailyGroups = buildDailyGroups(
            grouped = personalByDay,
            otherDayTotals = householdDayTotals
        )

        val householdTotal = FinancialMathEngine.sumMoneyOf(householdEntries) { it.amount }
        val personalTotal = FinancialMathEngine.sumMoneyOf(personalEntries) { it.amount }
        val householdPaidTotal = FinancialMathEngine.sumMoneyOf(householdEntries.filter { it.isPaid }) { it.amount }
        val personalPaidTotal = FinancialMathEngine.sumMoneyOf(personalEntries.filter { it.isPaid }) { it.amount }
        val householdUnpaidTotal = FinancialMathEngine.sumMoneyOf(householdEntries.filter { !it.isPaid }) { it.amount }
        val personalUnpaidTotal = FinancialMathEngine.sumMoneyOf(personalEntries.filter { !it.isPaid }) { it.amount }
        val householdTodayTotal = householdDayTotals[todayIso] ?: 0.0
        val personalTodayTotal = personalDayTotals[todayIso] ?: 0.0

        val householdDaysCount = householdDailyGroups.size
        val personalDaysCount = personalDailyGroups.size
        val householdDailyAvg = if (householdDaysCount > 0) {
            FinancialMathEngine.divideMoney(householdTotal, householdDaysCount.toDouble())
        } else 0.0
        val personalDailyAvg = if (personalDaysCount > 0) {
            FinancialMathEngine.divideMoney(personalTotal, personalDaysCount.toDouble())
        } else 0.0

        val combined = FinancialMathEngine.addMoney(householdTotal, personalTotal)
        val householdShare = if (combined > 0.005) FinancialMathEngine.ratioOf(householdTotal, combined) else 0.5f
        val personalShare = if (combined > 0.005) (1f - householdShare).coerceIn(0f, 1f) else 0.5f

        val higherOverall = comparePair(householdTotal, personalTotal)
        val higherToday = comparePair(householdTodayTotal, personalTodayTotal)

        val dueNowCount = scopedBills.count { !it.paid && (it.isOverdue || it.dueDate <= todayIso) }

        return BillsComparisonSummary(
            todayIso = todayIso,
            activeMonthKey = targetMonth ?: "",
            availableMonths = availableMonths,
            householdTotal = householdTotal,
            personalTotal = personalTotal,
            householdTodayTotal = householdTodayTotal,
            personalTodayTotal = personalTodayTotal,
            householdDailyAvg = householdDailyAvg,
            personalDailyAvg = personalDailyAvg,
            householdCount = householdEntries.size,
            personalCount = personalEntries.size,
            householdUnpaidCount = householdEntries.count { !it.isPaid },
            personalUnpaidCount = personalEntries.count { !it.isPaid },
            householdOverdueCount = householdEntries.count { it.isOverdue },
            personalOverdueCount = personalEntries.count { it.isOverdue },
            householdPaidCount = householdEntries.count { it.isPaid },
            personalPaidCount = personalEntries.count { it.isPaid },
            householdAutoCount = householdEntries.count { it.isAutoFromLedger },
            personalAutoCount = personalEntries.count { it.isAutoFromLedger },
            householdDaysCount = householdDaysCount,
            personalDaysCount = personalDaysCount,
            householdShare = householdShare,
            personalShare = personalShare,
            higherOverall = higherOverall,
            overallDifference = abs(FinancialMathEngine.subtractMoney(householdTotal, personalTotal)),
            higherToday = higherToday,
            todayDifference = abs(FinancialMathEngine.subtractMoney(householdTodayTotal, personalTodayTotal)),
            householdDailyGroups = householdDailyGroups,
            personalDailyGroups = personalDailyGroups,
            dueNowCount = dueNowCount,
            householdPaidTotal = householdPaidTotal,
            personalPaidTotal = personalPaidTotal,
            householdUnpaidTotal = householdUnpaidTotal,
            personalUnpaidTotal = personalUnpaidTotal
        )
    }

    fun filterDailyGroups(
        groups: List<DailyBillGroup>,
        filterKey: String,
        query: String,
        language: AppLanguage
    ): List<DailyBillGroup> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (filterKey == "all" && q.isEmpty()) return groups

        return groups.mapNotNull { group ->
            val filteredEntries = group.entries.filter { entry ->
                val filterOk = when (filterKey) {
                    "unpaid" -> !entry.isPaid
                    "overdue" -> entry.isOverdue
                    "paid" -> entry.isPaid
                    "auto" -> entry.isAutoFromLedger
                    else -> true
                }
                if (!filterOk) return@filter false
                if (q.isEmpty()) return@filter true

                entry.title.lowercase(Locale.ROOT).contains(q) ||
                    entry.party.lowercase(Locale.ROOT).contains(q) ||
                    entry.notes.lowercase(Locale.ROOT).contains(q) ||
                    entry.category.lowercase(Locale.ROOT).contains(q) ||
                    FormatUtils.localizedCategory(entry.category, language).lowercase(Locale.ROOT).contains(q) ||
                    FormatUtils.localizedMethod(entry.method, language).lowercase(Locale.ROOT).contains(q) ||
                    entry.dayIso.contains(q)
            }
            if (filteredEntries.isEmpty()) {
                null
            } else {
                DailyBillGroup(
                    dayIso = group.dayIso,
                    entries = filteredEntries,
                    dayTotal = FinancialMathEngine.sumMoneyOf(filteredEntries) { it.amount },
                    otherCategoryDayTotal = group.otherCategoryDayTotal,
                    billCount = filteredEntries.count { !it.isAutoFromLedger },
                    autoTxnCount = filteredEntries.count { it.isAutoFromLedger }
                )
            }
        }
    }

    fun partitionRecentAndOldGroups(
        groups: List<DailyBillGroup>,
        todayIso: String = FormatUtils.todayIso(),
        isPastMonthSelected: Boolean = false,
        searchQuery: String = ""
    ): Pair<List<DailyBillGroup>, List<DailyBillGroup>> {
        if (groups.isEmpty() || isPastMonthSelected || searchQuery.isNotBlank()) {
            return groups to emptyList()
        }
        val recent = ArrayList<DailyBillGroup>()
        val old = ArrayList<DailyBillGroup>()
        for (group in groups) {
            if (group.dayIso >= todayIso || group.dayIso.length < 10) {
                recent += group
            } else {
                val activeEntries = group.entries.filter { !it.isPaid }
                val settledEntries = group.entries.filter { it.isPaid }
                if (activeEntries.isNotEmpty()) {
                    recent += DailyBillGroup(
                        dayIso = group.dayIso,
                        entries = activeEntries,
                        dayTotal = FinancialMathEngine.sumMoneyOf(activeEntries) { it.amount },
                        otherCategoryDayTotal = group.otherCategoryDayTotal,
                        billCount = activeEntries.count { !it.isAutoFromLedger },
                        autoTxnCount = activeEntries.count { it.isAutoFromLedger }
                    )
                }
                if (settledEntries.isNotEmpty()) {
                    old += DailyBillGroup(
                        dayIso = group.dayIso,
                        entries = settledEntries,
                        dayTotal = FinancialMathEngine.sumMoneyOf(settledEntries) { it.amount },
                        otherCategoryDayTotal = group.otherCategoryDayTotal,
                        billCount = settledEntries.count { !it.isAutoFromLedger },
                        autoTxnCount = settledEntries.count { it.isAutoFromLedger }
                    )
                }
            }
        }
        return recent to old
    }

    private fun buildDailyGroups(
        grouped: Map<String, List<BillLedgerEntry>>,
        otherDayTotals: Map<String, Double>
    ): List<DailyBillGroup> {
        return grouped.entries
            .sortedByDescending { it.key }
            .map { (dayIso, entries) ->
                val ordered = entries.sortedWith(
                    compareBy<BillLedgerEntry> { it.isPaid }
                        .thenByDescending { it.sortTimestamp }
                        .thenByDescending { it.amount }
                )
                DailyBillGroup(
                    dayIso = dayIso,
                    entries = ordered,
                    dayTotal = FinancialMathEngine.sumMoneyOf(ordered) { it.amount },
                    otherCategoryDayTotal = otherDayTotals[dayIso] ?: 0.0,
                    billCount = ordered.count { !it.isAutoFromLedger },
                    autoTxnCount = ordered.count { it.isAutoFromLedger }
                )
            }
    }

    private fun comparePair(household: Double, personal: Double): HigherBillCategory {
        if (household <= 0.005 && personal <= 0.005) return HigherBillCategory.NONE
        val diff = household - personal
        return when {
            diff > 0.005 -> HigherBillCategory.HOUSEHOLD
            diff < -0.005 -> HigherBillCategory.PERSONAL
            else -> HigherBillCategory.EQUAL
        }
    }
}
