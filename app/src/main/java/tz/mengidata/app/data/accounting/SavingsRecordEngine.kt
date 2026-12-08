package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.system.SystemStabilityEngine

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
    val canDelete: Boolean
)

/**
 * Pure accounting and lifecycle engine for Savings (Akiba) history preservation.
 * Ensures every past deposit and withdrawal log stays intact until a savings goal
 * reaches completion, and recovers any missing log records from mirrored ledger entries.
 */
object SavingsRecordEngine {

    fun isGoalCompleted(goal: SavingsGoalEntity): Boolean {
        val safeTarget = FinancialMathEngine.safeMoney(goal.targetAmount)
        val safeCurrent = FinancialMathEngine.safeMoney(goal.currentAmount)
        return safeTarget > 0.005 && safeCurrent + 0.005 >= safeTarget
    }

    fun canDeleteGoal(goal: SavingsGoalEntity, logsForGoal: List<SavingsLogEntity>): Boolean {
        if (isGoalCompleted(goal)) return true
        return logsForGoal.isEmpty() && FinancialMathEngine.safeMoney(goal.currentAmount) <= 0.005
    }

    fun sortLogsNewestFirst(logs: List<SavingsLogEntity>): List<SavingsLogEntity> =
        logs.sortedWith(
            compareByDescending<SavingsLogEntity> { SystemStabilityEngine.sanitizeIsoDate(it.date) }
                .thenByDescending { it.createdAt }
                .thenByDescending { it.id }
        )

    fun summarizeGoalHistory(
        goal: SavingsGoalEntity,
        allLogs: List<SavingsLogEntity>
    ): SavingsGoalHistorySummary {
        val goalLogs = sortLogsNewestFirst(allLogs.filter { it.savingsId == goal.id })
        val deposits = goalLogs.filter { it.type != "withdraw" }
        val withdrawals = goalLogs.filter { it.type == "withdraw" }
        val isCompleted = isGoalCompleted(goal)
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
            canDelete = canDeleteGoal(goal, goalLogs)
        )
    }

    fun recoverMissingLogsFromMirrorTransactions(
        goals: List<SavingsGoalEntity>,
        existingLogs: List<SavingsLogEntity>,
        transactions: List<TransactionEntity>
    ): List<SavingsLogEntity> {
        val realGoals = goals.filter { !it.id.startsWith("demo_") }
        if (realGoals.isEmpty()) return emptyList()

        val existingIds = existingLogs.mapTo(HashSet()) { it.id }
        val recovered = mutableListOf<SavingsLogEntity>()

        transactions.forEach { txn ->
            if (txn.source != "savings" || txn.id.startsWith("demo_")) return@forEach
            val cleanAmt = FinancialMathEngine.safeMoney(txn.amount)
            if (cleanAmt <= 0.005) return@forEach

            val candidateLogId = txn.linkedId?.trim()?.takeIf { it.isNotBlank() }
                ?: txn.id.removePrefix("txn_").trim()
            if (candidateLogId.isBlank() || candidateLogId.startsWith("demo_") || !existingIds.add(candidateLogId)) {
                return@forEach
            }

            val matchedGoal = matchGoalForMirrorTransaction(txn, realGoals) ?: return@forEach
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
        }

        return recovered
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
        if (realGoals.size == 1 && txn.category.trim().equals("Akiba", ignoreCase = true)) {
            return realGoals.first()
        }
        return null
    }

    private fun buildRecoveredNote(txn: TransactionEntity, goal: SavingsGoalEntity): String {
        val cleanNotes = txn.notes.trim()
        val cleanParty = txn.party.trim()
        val hasCustomNote = cleanNotes.isNotBlank() && !cleanNotes.equals("Muamala wa Akiba.", ignoreCase = true)
        val hasContributorParty = cleanParty.isNotBlank() && !cleanParty.equals(goal.title.trim(), ignoreCase = true)
        return when {
            hasCustomNote && hasContributorParty && !cleanNotes.contains(cleanParty, ignoreCase = true) ->
                "$cleanParty · $cleanNotes"
            hasCustomNote -> cleanNotes
            hasContributorParty -> cleanParty
            else -> ""
        }
    }
}
