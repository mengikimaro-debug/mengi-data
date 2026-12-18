package tz.mengidata.app.data.accounting

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.system.SystemStabilityEngine
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import kotlin.math.abs

data class SavingsMonthGroup(
    val monthKey: String,
    val totalDeposited: Double,
    val totalWithdrawn: Double,
    val netSaved: Double,
    val recordCount: Int,
    val logs: List<SavingsLogEntity>
)

data class SavingsGoalHistorySummary(
    val goalId: String,
    val orderedLogs: List<SavingsLogEntity>,
    val recordCount: Int,
    val depositCount: Int,
    val withdrawCount: Int,
    val totalDeposited: Double,
    val totalWithdrawn: Double,
    val remainingAmount: Double,
    val isCompleted: Boolean,
    val canDelete: Boolean,
    val thisMonthDeposited: Double = 0.0,
    val thisMonthWithdrawn: Double = 0.0,
    val thisMonthNet: Double = 0.0,
    val thisMonthCount: Int = 0,
    val previousMonthsDeposited: Double = 0.0,
    val previousMonthsWithdrawn: Double = 0.0,
    val previousMonthsNet: Double = 0.0,
    val previousMonthsCount: Int = 0,
    val monthlyGroups: List<SavingsMonthGroup> = emptyList()
)

data class SavingsVaultPeriodBreakdown(
    val currentMonthKey: String,
    val thisMonthDeposited: Double,
    val thisMonthWithdrawn: Double,
    val thisMonthNet: Double,
    val thisMonthCount: Int,
    val previousMonthsDeposited: Double,
    val previousMonthsWithdrawn: Double,
    val previousMonthsNet: Double,
    val previousMonthsCount: Int,
    val selectedDeposited: Double,
    val selectedWithdrawn: Double,
    val selectedNet: Double,
    val selectedCount: Int,
    val allTimeTotalSaved: Double,
    val availablePastMonthKeys: List<String>,
    val monthlyGroups: List<SavingsMonthGroup>
)

data class SavingsBackupSnapshot(
    val goals: List<SavingsGoalEntity>,
    val logs: List<SavingsLogEntity>,
    val savingsTransactions: List<TransactionEntity>
)

data class HistoricalSavingsRecoveryResult(
    val recoveredGoals: List<SavingsGoalEntity>,
    val recoveredLogs: List<SavingsLogEntity>
)

data class MirrorSavingsRecoveryResult(
    val synthesizedGoals: List<SavingsGoalEntity>,
    val recoveredLogs: List<SavingsLogEntity>,
    val linkedTxnUpdates: Map<String, String>
)

data class GoalBalanceReconciliationResult(
    val updatedGoal: SavingsGoalEntity?,
    val carryOverLog: SavingsLogEntity?
)

/**
 * Pure accounting and lifecycle engine for Savings (Akiba) history preservation.
 * Guarantees that:
 * 1. Savings goals and past deposit/withdrawal records NEVER reset or disappear on month rollover,
 *    while strictly separating This Month vs Previous Months so monthly numbers are never mixed.
 * 2. Standalone / external savings logs (`slog_ext_`, `slog_carry_`) NEVER auto-deduct money from Wallet.
 * 3. Lost savings goals/logs from previous months are automatically recovered from historical
 *    device backup snapshots and surviving ledger mirror transactions (respecting user deletions).
 * 4. Reconciling a goal's balance NEVER slashes currentAmount downward when historical logs are missing.
 */
object SavingsRecordEngine {

    const val FALLBACK_MAIN_GOAL_ID = "svg_akiba_kuu"
    const val FALLBACK_MAIN_GOAL_TITLE = "Akiba Kuu"
    const val CARRY_OVER_LOG_PREFIX = "slog_carry_"
    const val EXTERNAL_LOG_PREFIX = "slog_ext_"

    private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }

    fun isGoalCompleted(goal: SavingsGoalEntity): Boolean {
        val safeTarget = FinancialMathEngine.safeMoney(goal.targetAmount)
        val safeCurrent = FinancialMathEngine.safeMoney(goal.currentAmount)
        return safeTarget > 0.005 && safeCurrent + 0.005 >= safeTarget
    }

    fun canDeleteGoal(goal: SavingsGoalEntity, logsForGoal: List<SavingsLogEntity>): Boolean {
        if (isGoalCompleted(goal)) return true
        return logsForGoal.isEmpty() && FinancialMathEngine.safeMoney(goal.currentAmount) <= 0.005
    }

    fun isCarryOverLogId(logId: String): Boolean = logId.startsWith(CARRY_OVER_LOG_PREFIX)

    /**
     * Returns true when a savings log was recorded independently of Wallet (external/existing
     * savings or carry-over opening balance) and therefore must NEVER deduct from or credit Wallet.
     */
    fun isExternalSavingsLogId(logId: String): Boolean =
        logId.startsWith(EXTERNAL_LOG_PREFIX) || isCarryOverLogId(logId)

    /**
     * Determines whether a savings transaction should be visible in Ledger for the active period.
     * Strictly respects the selected period filter (DAY, WEEK, MONTH, LAST_MONTHS, ALL) so that
     * This Month's savings are NEVER mixed with Previous Months' savings.
     */
    fun isSavingsVisibleForLedgerPeriod(
        txnDate: String,
        selectedPeriod: PeriodFilter,
        selectedPastMonthKey: String
    ): Boolean {
        return FormatUtils.isDateInPeriod(txnDate, selectedPeriod, selectedPastMonthKey)
    }

    fun sortLogsNewestFirst(logs: List<SavingsLogEntity>): List<SavingsLogEntity> =
        logs.sortedWith(
            compareByDescending<SavingsLogEntity> { SystemStabilityEngine.sanitizeIsoDate(it.date) }
                .thenByDescending { it.createdAt }
                .thenByDescending { it.id }
        )

    fun groupLogsByMonth(logs: List<SavingsLogEntity>): List<SavingsMonthGroup> {
        if (logs.isEmpty()) return emptyList()
        val ordered = sortLogsNewestFirst(logs)
        return ordered
            .groupBy { FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(it.date)) }
            .entries
            .sortedByDescending { it.key }
            .map { (monthKey, monthLogs) ->
                val deposited = FinancialMathEngine.sumMoneyOf(monthLogs.filter { it.type != "withdraw" }) { it.amount }
                val withdrawn = FinancialMathEngine.sumMoneyOf(monthLogs.filter { it.type == "withdraw" }) { it.amount }
                SavingsMonthGroup(
                    monthKey = monthKey,
                    totalDeposited = deposited,
                    totalWithdrawn = withdrawn,
                    netSaved = FinancialMathEngine.subtractMoney(deposited, withdrawn),
                    recordCount = monthLogs.size,
                    logs = monthLogs
                )
            }
    }

    fun summarizeGoalHistory(
        goal: SavingsGoalEntity,
        allLogs: List<SavingsLogEntity>,
        referenceDateIso: String = FormatUtils.todayIso()
    ): SavingsGoalHistorySummary {
        val currentMonthKey = FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(referenceDateIso))
        val goalLogs = sortLogsNewestFirst(allLogs.filter { it.savingsId == goal.id })
        val deposits = goalLogs.filter { it.type != "withdraw" }
        val withdrawals = goalLogs.filter { it.type == "withdraw" }
        val isCompleted = isGoalCompleted(goal)

        val thisMonthLogs = goalLogs.filter {
            FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(it.date)) == currentMonthKey
        }
        val previousMonthLogs = goalLogs.filter {
            FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(it.date)) < currentMonthKey
        }

        val thisMonthDep = FinancialMathEngine.sumMoneyOf(thisMonthLogs.filter { it.type != "withdraw" }) { it.amount }
        val thisMonthWdr = FinancialMathEngine.sumMoneyOf(thisMonthLogs.filter { it.type == "withdraw" }) { it.amount }
        val prevMonthDep = FinancialMathEngine.sumMoneyOf(previousMonthLogs.filter { it.type != "withdraw" }) { it.amount }
        val prevMonthWdr = FinancialMathEngine.sumMoneyOf(previousMonthLogs.filter { it.type == "withdraw" }) { it.amount }

        return SavingsGoalHistorySummary(
            goalId = goal.id,
            orderedLogs = goalLogs,
            recordCount = goalLogs.size,
            depositCount = deposits.size,
            withdrawCount = withdrawals.size,
            totalDeposited = FinancialMathEngine.sumMoneyOf(deposits) { it.amount },
            totalWithdrawn = FinancialMathEngine.sumMoneyOf(withdrawals) { it.amount },
            remainingAmount = FinancialMathEngine.subtractNonNegative(goal.targetAmount, goal.currentAmount),
            isCompleted = isCompleted,
            canDelete = canDeleteGoal(goal, goalLogs),
            thisMonthDeposited = thisMonthDep,
            thisMonthWithdrawn = thisMonthWdr,
            thisMonthNet = FinancialMathEngine.subtractMoney(thisMonthDep, thisMonthWdr),
            thisMonthCount = thisMonthLogs.size,
            previousMonthsDeposited = prevMonthDep,
            previousMonthsWithdrawn = prevMonthWdr,
            previousMonthsNet = FinancialMathEngine.subtractMoney(prevMonthDep, prevMonthWdr),
            previousMonthsCount = previousMonthLogs.size,
            monthlyGroups = groupLogsByMonth(goalLogs)
        )
    }

    /**
     * Computes a strict month-separated summary across the entire Savings vault so This Month
     * (`Mwezi Huu`), Previous Months (`Miezi Iliyopita`), and All Time (`Jumla Yote`) are never mixed.
     *
     * [periodMode]: `"all"` | `"this_month"` | `"past_months"`
     * [selectedPastMonthKey]: `""` (all past months) or `"YYYY-MM"` (specific archived month)
     */
    fun summarizeVaultByPeriod(
        goals: List<SavingsGoalEntity>,
        allLogs: List<SavingsLogEntity>,
        periodMode: String = "all",
        selectedPastMonthKey: String = "",
        referenceDateIso: String = FormatUtils.todayIso()
    ): SavingsVaultPeriodBreakdown {
        val currentMonthKey = FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(referenceDateIso))
        val activeGoalIds = goals.mapTo(HashSet()) { it.id }
        val relevantLogs = sortLogsNewestFirst(allLogs.filter { it.savingsId in activeGoalIds })
        val monthlyGroups = groupLogsByMonth(relevantLogs)

        val thisMonthLogs = relevantLogs.filter {
            FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(it.date)) == currentMonthKey
        }
        val previousMonthLogs = relevantLogs.filter {
            FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(it.date)) < currentMonthKey
        }

        val thisMonthDep = FinancialMathEngine.sumMoneyOf(thisMonthLogs.filter { it.type != "withdraw" }) { it.amount }
        val thisMonthWdr = FinancialMathEngine.sumMoneyOf(thisMonthLogs.filter { it.type == "withdraw" }) { it.amount }
        val prevMonthDep = FinancialMathEngine.sumMoneyOf(previousMonthLogs.filter { it.type != "withdraw" }) { it.amount }
        val prevMonthWdr = FinancialMathEngine.sumMoneyOf(previousMonthLogs.filter { it.type == "withdraw" }) { it.amount }

        val selectedLogs = when (periodMode) {
            "this_month" -> thisMonthLogs
            "past_months" -> if (selectedPastMonthKey.isNotBlank()) {
                previousMonthLogs.filter {
                    FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(it.date)) == selectedPastMonthKey
                }
            } else {
                previousMonthLogs
            }
            else -> relevantLogs
        }

        val selDep = FinancialMathEngine.sumMoneyOf(selectedLogs.filter { it.type != "withdraw" }) { it.amount }
        val selWdr = FinancialMathEngine.sumMoneyOf(selectedLogs.filter { it.type == "withdraw" }) { it.amount }
        val allTimeSaved = FinancialMathEngine.sumMoneyOf(goals) { it.currentAmount }

        val pastMonthKeys = monthlyGroups
            .map { it.monthKey }
            .filter { it < currentMonthKey }
            .distinct()
            .sortedDescending()

        return SavingsVaultPeriodBreakdown(
            currentMonthKey = currentMonthKey,
            thisMonthDeposited = thisMonthDep,
            thisMonthWithdrawn = thisMonthWdr,
            thisMonthNet = FinancialMathEngine.subtractMoney(thisMonthDep, thisMonthWdr),
            thisMonthCount = thisMonthLogs.size,
            previousMonthsDeposited = prevMonthDep,
            previousMonthsWithdrawn = prevMonthWdr,
            previousMonthsNet = FinancialMathEngine.subtractMoney(prevMonthDep, prevMonthWdr),
            previousMonthsCount = previousMonthLogs.size,
            selectedDeposited = selDep,
            selectedWithdrawn = selWdr,
            selectedNet = if (periodMode == "all") allTimeSaved else FinancialMathEngine.subtractMoney(selDep, selWdr),
            selectedCount = selectedLogs.size,
            allTimeTotalSaved = allTimeSaved,
            availablePastMonthKeys = pastMonthKeys,
            monthlyGroups = monthlyGroups
        )
    }

    /**
     * Filters a single goal's logs to match the active Savings period view so This Month and
     * Previous Months are strictly separated inside each goal card.
     */
    fun filterLogsForPeriodView(
        logs: List<SavingsLogEntity>,
        periodMode: String,
        selectedPastMonthKey: String,
        referenceDateIso: String = FormatUtils.todayIso()
    ): List<SavingsLogEntity> {
        val currentMonthKey = FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(referenceDateIso))
        return when (periodMode) {
            "this_month" -> logs.filter {
                FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(it.date)) == currentMonthKey
            }
            "past_months" -> logs.filter {
                val mk = FormatUtils.monthKey(SystemStabilityEngine.sanitizeIsoDate(it.date))
                if (selectedPastMonthKey.isNotBlank()) mk == selectedPastMonthKey else mk < currentMonthKey
            }
            else -> logs
        }
    }

    /**
     * Parses savings goals, savings logs, and savings-classified transactions out of a raw
     * Mengidata backup JSON string using pure Kotlin kotlinx.serialization so it runs cleanly
     * both on Android and in JVM unit tests.
     */
    fun parseSavingsFromBackupJson(rawJson: String): SavingsBackupSnapshot? {
        if (rawJson.isBlank()) return null
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
            ?: return null

        val parsedGoals = mutableListOf<SavingsGoalEntity>()
        (root["savings"] as? JsonArray)?.forEach { elem ->
            val obj = elem as? JsonObject ?: return@forEach
            val id = obj.str("id")
            if (id.isBlank() || id.startsWith("demo_")) return@forEach
            parsedGoals += SavingsGoalEntity(
                id = id,
                title = obj.str("title").ifBlank { FALLBACK_MAIN_GOAL_TITLE },
                targetAmount = FinancialMathEngine.safeMoney(obj.num("targetAmount")),
                currentAmount = FinancialMathEngine.safeMoney(obj.num("currentAmount")),
                targetDate = SystemStabilityEngine.sanitizeOptionalIsoDate(obj.str("targetDate")),
                notes = obj.str("notes"),
                createdAt = obj.str("createdAt"),
                updatedAt = obj.str("updatedAt")
            )
        }

        val parsedLogs = mutableListOf<SavingsLogEntity>()
        (root["savingsLogs"] as? JsonArray)?.forEach { elem ->
            val obj = elem as? JsonObject ?: return@forEach
            val id = obj.str("id")
            val savingsId = obj.str("savingsId")
            val amount = FinancialMathEngine.safeMoney(obj.num("amount"))
            if (id.isBlank() || id.startsWith("demo_") || savingsId.isBlank() || savingsId.startsWith("demo_") || amount <= 0.005) {
                return@forEach
            }
            val cleanDate = SystemStabilityEngine.sanitizeIsoDate(obj.str("date"))
            parsedLogs += SavingsLogEntity(
                id = id,
                savingsId = savingsId,
                type = if (obj.str("type") == "withdraw") "withdraw" else "deposit",
                amount = amount,
                date = cleanDate,
                note = obj.str("note"),
                createdAt = obj.str("createdAt").ifBlank { cleanDate }
            )
        }

        val parsedSavingsTxns = mutableListOf<TransactionEntity>()
        (root["transactions"] as? JsonArray)?.forEach { elem ->
            val obj = elem as? JsonObject ?: return@forEach
            val id = obj.str("id")
            if (id.isBlank() || id.startsWith("demo_")) return@forEach
            val amount = FinancialMathEngine.safeMoney(obj.num("amount"))
            if (amount <= 0.005) return@forEach
            val txn = TransactionEntity(
                id = id,
                type = if (obj.str("type") == "income") "income" else "expense",
                date = SystemStabilityEngine.sanitizeIsoDate(obj.str("date")),
                description = obj.str("description"),
                party = obj.str("party"),
                category = obj.str("category"),
                amount = amount,
                method = obj.str("method").ifBlank { "M-Pesa" },
                reference = obj.str("reference"),
                notes = obj.str("notes"),
                source = obj.str("source").ifBlank { "manual" },
                linkedId = obj.strOrNull("linkedId"),
                createdAt = obj.str("createdAt")
            )
            if (txn.source == "savings" || AutoAccountingEngine.isSavingsTransaction(txn)) {
                parsedSavingsTxns += txn
            }
        }

        if (parsedGoals.isEmpty() && parsedLogs.isEmpty() && parsedSavingsTxns.isEmpty()) {
            return null
        }
        return SavingsBackupSnapshot(
            goals = parsedGoals,
            logs = parsedLogs,
            savingsTransactions = parsedSavingsTxns
        )
    }

    /**
     * Scans historical backup JSON snapshots (ordered newest-first) and recovers any real
     * savings goals and savings logs that disappeared from the live database (e.g. from prior
     * month rollover bugs or old Room REPLACE cascade), strictly skipping any ID explicitly
     * soft-deleted by the user in deleted_records.
     */
    fun recoverFromHistoricalSnapshots(
        currentGoals: List<SavingsGoalEntity>,
        currentLogs: List<SavingsLogEntity>,
        deletedOriginalIds: Set<String>,
        rawBackupJsons: List<String>
    ): HistoricalSavingsRecoveryResult {
        if (rawBackupJsons.isEmpty()) {
            return HistoricalSavingsRecoveryResult(emptyList(), emptyList())
        }

        val knownGoalsById = LinkedHashMap<String, SavingsGoalEntity>()
        currentGoals.filter { !it.id.startsWith("demo_") }.forEach { knownGoalsById[it.id] = it }

        val knownLogIds = currentLogs.mapTo(HashSet()) { it.id }
        val recoveredGoalsById = LinkedHashMap<String, SavingsGoalEntity>()
        val recoveredLogsById = LinkedHashMap<String, SavingsLogEntity>()
        val historicalSavingsTxns = mutableListOf<TransactionEntity>()

        rawBackupJsons.forEach { rawJson ->
            val snapshot = parseSavingsFromBackupJson(rawJson) ?: return@forEach

            snapshot.goals.forEach { snapGoal ->
                if (snapGoal.id.startsWith("demo_") || snapGoal.id in deletedOriginalIds) return@forEach
                if (!knownGoalsById.containsKey(snapGoal.id)) {
                    knownGoalsById[snapGoal.id] = snapGoal
                    recoveredGoalsById[snapGoal.id] = snapGoal
                }
            }

            snapshot.logs.forEach { snapLog ->
                if (snapLog.id.startsWith("demo_") ||
                    snapLog.id in deletedOriginalIds ||
                    "txn_${snapLog.id}" in deletedOriginalIds ||
                    snapLog.savingsId in deletedOriginalIds
                ) {
                    return@forEach
                }
                if (knownGoalsById.containsKey(snapLog.savingsId) && knownLogIds.add(snapLog.id)) {
                    recoveredLogsById[snapLog.id] = snapLog
                }
            }

            historicalSavingsTxns += snapshot.savingsTransactions
        }

        if (historicalSavingsTxns.isNotEmpty() && knownGoalsById.isNotEmpty()) {
            val allKnownLogs = currentLogs + recoveredLogsById.values
            val mirrorRecovered = recoverSavingsFromMirrorTransactions(
                goals = knownGoalsById.values.toList(),
                existingLogs = allKnownLogs,
                transactions = historicalSavingsTxns,
                deletedOriginalIds = deletedOriginalIds
            )
            mirrorRecovered.synthesizedGoals.forEach { g ->
                if (!knownGoalsById.containsKey(g.id)) {
                    knownGoalsById[g.id] = g
                    recoveredGoalsById[g.id] = g
                }
            }
            mirrorRecovered.recoveredLogs.forEach { log ->
                if (knownLogIds.add(log.id)) {
                    recoveredLogsById[log.id] = log
                }
            }
        }

        return HistoricalSavingsRecoveryResult(
            recoveredGoals = recoveredGoalsById.values.toList(),
            recoveredLogs = recoveredLogsById.values.toList()
        )
    }

    /**
     * Backward-compatible convenience overload used by existing callers and unit tests.
     */
    fun recoverMissingLogsFromMirrorTransactions(
        goals: List<SavingsGoalEntity>,
        existingLogs: List<SavingsLogEntity>,
        transactions: List<TransactionEntity>
    ): List<SavingsLogEntity> {
        return recoverSavingsFromMirrorTransactions(
            goals = goals,
            existingLogs = existingLogs,
            transactions = transactions,
            deletedOriginalIds = emptySet()
        ).recoveredLogs
    }

    /**
     * Recovers missing SavingsLogEntity entries from ANY real savings transaction in the ledger
     * (whether created from Hub with source = "savings" or entered manually in Transactions with
     * category = "Akiba"). If savings transactions exist while zero real goals exist, synthesizes
     * a real fallback goal ("Akiba Kuu") so past savings records are never orphaned or hidden.
     */
    fun recoverSavingsFromMirrorTransactions(
        goals: List<SavingsGoalEntity>,
        existingLogs: List<SavingsLogEntity>,
        transactions: List<TransactionEntity>,
        deletedOriginalIds: Set<String> = emptySet()
    ): MirrorSavingsRecoveryResult {
        val realGoals = goals.filter { !it.id.startsWith("demo_") }.toMutableList()
        val existingIds = existingLogs.mapTo(HashSet()) { it.id }
        val synthesizedGoals = mutableListOf<SavingsGoalEntity>()
        val recovered = mutableListOf<SavingsLogEntity>()
        val linkedTxnUpdates = LinkedHashMap<String, String>()

        val candidateTxns = transactions.filter { txn ->
            !txn.id.startsWith("demo_") &&
                txn.id !in deletedOriginalIds &&
                (txn.source == "savings" || AutoAccountingEngine.isSavingsTransaction(txn)) &&
                !AutoAccountingEngine.isWalletTransfer(txn) &&
                !AutoAccountingEngine.isWalletBalanceSync(txn) &&
                FinancialMathEngine.safeMoney(txn.amount) > 0.005
        }
        if (candidateTxns.isEmpty()) {
            return MirrorSavingsRecoveryResult(emptyList(), emptyList(), emptyMap())
        }

        // If user has real savings transactions in the ledger but no real goal exists yet
        // (e.g., goal was lost or savings were logged via TransactionsScreen), synthesize one cleanly.
        if (realGoals.isEmpty() && FALLBACK_MAIN_GOAL_ID !in deletedOriginalIds) {
            val inferredTitle = candidateTxns.firstNotNullOfOrNull { txn ->
                val hint = txn.description
                    .trim()
                    .removePrefix("Akiba:")
                    .removePrefix("Kutoa Akiba:")
                    .trim()
                hint.takeIf { it.isNotBlank() && !it.equals("Akiba", ignoreCase = true) }
            } ?: FALLBACK_MAIN_GOAL_TITLE
            val earliestDate = candidateTxns
                .map { SystemStabilityEngine.sanitizeIsoDate(it.date) }
                .minOrNull()
                ?: FormatUtils.todayIso()
            val netDeposit = FinancialMathEngine.subtractNonNegative(
                FinancialMathEngine.sumMoneyOf(candidateTxns.filter { !it.isIncome }) { it.amount },
                FinancialMathEngine.sumMoneyOf(candidateTxns.filter { it.isIncome }) { it.amount }
            )
            val fallbackGoal = SavingsGoalEntity(
                id = FALLBACK_MAIN_GOAL_ID,
                title = inferredTitle,
                targetAmount = maxOf(netDeposit * 2.0, 100_000.0),
                currentAmount = netDeposit,
                targetDate = "",
                notes = "Imerejeshwa kiotomatiki kutoka rekodi za Akiba.",
                createdAt = earliestDate,
                updatedAt = earliestDate
            )
            realGoals += fallbackGoal
            synthesizedGoals += fallbackGoal
        }

        if (realGoals.isEmpty()) {
            return MirrorSavingsRecoveryResult(emptyList(), emptyList(), emptyMap())
        }

        candidateTxns.forEach { txn ->
            val cleanAmt = FinancialMathEngine.safeMoney(txn.amount)
            val candidateLogId = txn.linkedId?.trim()?.takeIf { it.isNotBlank() }
                ?: "slog_rec_${txn.id.removePrefix("txn_").trim()}"
            if (candidateLogId.isBlank() ||
                candidateLogId.startsWith("demo_") ||
                candidateLogId in deletedOriginalIds ||
                !existingIds.add(candidateLogId)
            ) {
                return@forEach
            }

            val matchedGoal = matchGoalForMirrorTransaction(txn, realGoals)
                ?: pickFallbackGoalForUnmatchedSavings(realGoals)
                ?: return@forEach
            val cleanDate = SystemStabilityEngine.sanitizeIsoDate(txn.date)
            val resolvedNote = buildRecoveredNote(txn, matchedGoal)

            recovered += SavingsLogEntity(
                id = candidateLogId,
                savingsId = matchedGoal.id,
                type = if (txn.type == "income") "withdraw" else "deposit",
                amount = cleanAmt,
                date = cleanDate,
                note = resolvedNote,
                createdAt = txn.createdAt.ifBlank { cleanDate }
            )
            if (txn.linkedId != candidateLogId || txn.source != "savings") {
                linkedTxnUpdates[txn.id] = candidateLogId
            }
        }

        return MirrorSavingsRecoveryResult(
            synthesizedGoals = synthesizedGoals,
            recoveredLogs = recovered,
            linkedTxnUpdates = linkedTxnUpdates
        )
    }

    /**
     * Reconciles a real SavingsGoal's currentAmount against its logs WITHOUT EVER slashing
     * the user's saved balance downward if older logs were lost in a previous month.
     * - If goal.currentAmount > net(logs): preserves goal.currentAmount and synthesizes a
     *   visible prior-records log ("Rekodi za awali za akiba") for the missing difference.
     * - If net(logs) > goal.currentAmount: updates goal.currentAmount UPWARD to reflect
     *   newly recovered historical logs.
     */
    fun reconcileGoalBalanceWithoutLoss(
        goal: SavingsGoalEntity,
        goalLogs: List<SavingsLogEntity>,
        nowIsoTimestamp: String = FormatUtils.nowIsoTimestamp()
    ): GoalBalanceReconciliationResult {
        if (goal.id.startsWith("demo_")) {
            return GoalBalanceReconciliationResult(null, null)
        }
        val recordedCurrent = FinancialMathEngine.safeMoney(goal.currentAmount)
        val deposits = FinancialMathEngine.sumMoneyOf(goalLogs.filter { it.type != "withdraw" }) { it.amount }
        val withdrawals = FinancialMathEngine.sumMoneyOf(goalLogs.filter { it.type == "withdraw" }) { it.amount }
        val logsNet = FinancialMathEngine.subtractNonNegative(deposits, withdrawals)

        // Case 1: Recovered or existing logs total MORE than stale goal.currentAmount -> sync UPWARD
        if (logsNet > recordedCurrent + 0.005) {
            return GoalBalanceReconciliationResult(
                updatedGoal = goal.copy(currentAmount = logsNet, updatedAt = nowIsoTimestamp),
                carryOverLog = null
            )
        }

        // Case 2: goal.currentAmount is HIGHER than sum of surviving logs -> historical logs were lost!
        // Preserve goal.currentAmount AND synthesize a prior-balance record so "Rekodi za Nyuma" is never empty.
        if (recordedCurrent > logsNet + 0.005) {
            val missingDiff = FinancialMathEngine.subtractNonNegative(recordedCurrent, logsNet)
            val carryId = "$CARRY_OVER_LOG_PREFIX${goal.id}"
            val existingCarry = goalLogs.firstOrNull { it.id == carryId }
            val carryDate = SystemStabilityEngine.sanitizeIsoDate(
                goal.createdAt.take(10).ifBlank { FormatUtils.todayIso() }
            )
            val carryAmount = if (existingCarry != null) {
                FinancialMathEngine.addMoney(existingCarry.amount, missingDiff)
            } else {
                missingDiff
            }
            val carryLog = SavingsLogEntity(
                id = carryId,
                savingsId = goal.id,
                type = "deposit",
                amount = carryAmount,
                date = existingCarry?.date ?: carryDate,
                note = existingCarry?.note?.ifBlank { "Rekodi za awali za akiba" } ?: "Rekodi za awali za akiba",
                createdAt = existingCarry?.createdAt?.ifBlank { goal.createdAt.ifBlank { carryDate } }
                    ?: goal.createdAt.ifBlank { carryDate }
            )
            return GoalBalanceReconciliationResult(
                updatedGoal = null,
                carryOverLog = carryLog
            )
        }

        // Case 3: Balanced (within 0.005)
        if (abs(logsNet - recordedCurrent) <= 0.005) {
            return GoalBalanceReconciliationResult(null, null)
        }
        return GoalBalanceReconciliationResult(null, null)
    }

    /**
     * Picks the best target goal when a user logs a manual Savings transaction from TransactionsScreen.
     */
    fun matchGoalForNewManualSavingsTransaction(
        txn: TransactionEntity,
        realGoals: List<SavingsGoalEntity>
    ): SavingsGoalEntity? {
        val activeGoals = realGoals.filter { !it.id.startsWith("demo_") }
        if (activeGoals.isEmpty()) return null
        return matchGoalForMirrorTransaction(txn, activeGoals)
            ?: pickFallbackGoalForUnmatchedSavings(activeGoals)
    }

    private fun pickFallbackGoalForUnmatchedSavings(realGoals: List<SavingsGoalEntity>): SavingsGoalEntity? {
        return realGoals.firstOrNull { !isGoalCompleted(it) } ?: realGoals.firstOrNull()
    }

    private fun matchGoalForMirrorTransaction(
        txn: TransactionEntity,
        realGoals: List<SavingsGoalEntity>
    ): SavingsGoalEntity? {
        val descHint = txn.description
            .trim()
            .removePrefix("Akiba:")
            .removePrefix("Kutoa Akiba:")
            .trim()
        val partyHint = txn.party.trim()

        if (descHint.isNotBlank()) {
            realGoals.firstOrNull { it.title.trim().equals(descHint, ignoreCase = true) }?.let { return it }
        }
        if (partyHint.isNotBlank()) {
            realGoals.firstOrNull { it.title.trim().equals(partyHint, ignoreCase = true) }?.let { return it }
        }
        if (descHint.isNotBlank()) {
            val fuzzyMatches = realGoals.filter { AutoAccountingEngine.matchesSavingsGoal(it.title, descHint) }
            if (fuzzyMatches.size == 1) return fuzzyMatches.first()
        }
        if (realGoals.size == 1 && (txn.source == "savings" || txn.category.trim().equals("Akiba", ignoreCase = true))) {
            return realGoals.first()
        }
        return null
    }

    private fun buildRecoveredNote(txn: TransactionEntity, goal: SavingsGoalEntity): String {
        val cleanNotes = txn.notes.trim()
        val cleanParty = txn.party.trim()
        val cleanDesc = txn.description
            .trim()
            .removePrefix("Akiba:")
            .removePrefix("Kutoa Akiba:")
            .trim()
        val hasCustomNote = cleanNotes.isNotBlank() && !cleanNotes.equals("Muamala wa Akiba.", ignoreCase = true)
        val hasContributorParty = cleanParty.isNotBlank() && !cleanParty.equals(goal.title.trim(), ignoreCase = true)
        val hasCustomDesc = cleanDesc.isNotBlank() &&
            !cleanDesc.equals(goal.title.trim(), ignoreCase = true) &&
            !cleanDesc.equals("Akiba", ignoreCase = true)
        return when {
            hasCustomNote && hasContributorParty && !cleanNotes.contains(cleanParty, ignoreCase = true) ->
                "$cleanParty · $cleanNotes"
            hasCustomNote -> cleanNotes
            hasContributorParty -> cleanParty
            hasCustomDesc -> cleanDesc
            else -> ""
        }
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.strOrNull(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() && it != "null" }

    private fun JsonObject.num(key: String): Double {
        val elem: JsonElement = this[key] ?: return 0.0
        val prim = elem as? JsonPrimitive ?: return 0.0
        return prim.doubleOrNull ?: prim.contentOrNull?.toDoubleOrNull() ?: 0.0
    }
}
