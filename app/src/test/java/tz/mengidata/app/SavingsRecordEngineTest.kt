package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.SavingsRecordEngine
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity

class SavingsRecordEngineTest {

    @Test
    fun activeGoalWithPastRecordsCannotBeDeletedUntilCompleted() {
        val activeGoal = SavingsGoalEntity(
            id = "svg_kodi",
            title = "Akiba ya Kodi",
            targetAmount = 1_000_000.0,
            currentAmount = 450_000.0,
            targetDate = "2027-06-01"
        )
        val logs = listOf(
            SavingsLogEntity(
                id = "slog_1",
                savingsId = "svg_kodi",
                type = "deposit",
                amount = 200_000.0,
                date = "2026-10-10",
                note = "Mchango wa kwanza"
            ),
            SavingsLogEntity(
                id = "slog_2",
                savingsId = "svg_kodi",
                type = "deposit",
                amount = 250_000.0,
                date = "2026-11-12",
                note = "Mchango wa pili"
            )
        )

        val summary = SavingsRecordEngine.summarizeGoalHistory(activeGoal, logs)
        assertFalse(summary.isCompleted)
        assertFalse(summary.canDelete)
        assertEquals(2, summary.recordCount)
        assertEquals(450_000.0, summary.totalDeposited, 0.001)
        assertEquals(550_000.0, summary.remainingAmount, 0.001)
        assertEquals(listOf("slog_2", "slog_1"), summary.orderedLogs.map { it.id })
    }

    @Test
    fun completedGoalIsMarkedCompletedAndAllowsArchiveDelete() {
        val completedGoal = SavingsGoalEntity(
            id = "svg_mtaji",
            title = "Akiba ya Mtaji",
            targetAmount = 500_000.0,
            currentAmount = 500_000.0
        )
        val logs = listOf(
            SavingsLogEntity(
                id = "slog_a",
                savingsId = "svg_mtaji",
                type = "deposit",
                amount = 500_000.0,
                date = "2026-11-01"
            )
        )

        val summary = SavingsRecordEngine.summarizeGoalHistory(completedGoal, logs)
        assertTrue(summary.isCompleted)
        assertTrue(summary.canDelete)
        assertEquals(0.0, summary.remainingAmount, 0.001)
    }

    @Test
    fun emptyZeroBalanceGoalCanBeDeleted() {
        val emptyGoal = SavingsGoalEntity(
            id = "svg_empty",
            title = "Akiba Mpya",
            targetAmount = 300_000.0,
            currentAmount = 0.0
        )
        assertFalse(SavingsRecordEngine.isGoalCompleted(emptyGoal))
        assertTrue(SavingsRecordEngine.canDeleteGoal(emptyGoal, emptyList()))
    }

    @Test
    fun recoversMissingPastLogsFromSurvivingMirrorTransactions() {
        val goal = SavingsGoalEntity(
            id = "svg_kodi",
            title = "Akiba ya Kodi",
            targetAmount = 1_000_000.0,
            currentAmount = 600_000.0
        )
        // Simulate only the latest log surviving previously while 2 earlier mirrored transactions exist
        val survivingLogs = listOf(
            SavingsLogEntity(
                id = "slog_3",
                savingsId = "svg_kodi",
                type = "deposit",
                amount = 100_000.0,
                date = "2026-12-01",
                note = "Mwezi wa 12",
                createdAt = "2026-12-01T10:00:00Z"
            )
        )
        val mirrorTxns = listOf(
            TransactionEntity(
                id = "txn_slog_1",
                type = "expense",
                date = "2026-10-05",
                description = "Akiba: Akiba ya Kodi",
                party = "Juma",
                category = "Akiba",
                amount = 350_000.0,
                notes = "Mchango wa Oktoba",
                source = "savings",
                linkedId = "slog_1",
                createdAt = "2026-10-05T09:00:00Z"
            ),
            TransactionEntity(
                id = "txn_slog_2",
                type = "expense",
                date = "2026-11-08",
                description = "Akiba: Akiba ya Kodi",
                party = "Akiba ya Kodi",
                category = "Akiba",
                amount = 150_000.0,
                notes = "Muamala wa Akiba.",
                source = "savings",
                linkedId = "slog_2",
                createdAt = "2026-11-08T11:00:00Z"
            ),
            TransactionEntity(
                id = "txn_slog_3",
                type = "expense",
                date = "2026-12-01",
                description = "Akiba: Akiba ya Kodi",
                party = "Akiba ya Kodi",
                category = "Akiba",
                amount = 100_000.0,
                notes = "Mwezi wa 12",
                source = "savings",
                linkedId = "slog_3",
                createdAt = "2026-12-01T10:00:00Z"
            )
        )

        val recovered = SavingsRecordEngine.recoverMissingLogsFromMirrorTransactions(
            goals = listOf(goal),
            existingLogs = survivingLogs,
            transactions = mirrorTxns
        )

        assertEquals(2, recovered.size)
        assertEquals(listOf("slog_1", "slog_2"), recovered.map { it.id })
        assertEquals("Juma · Mchango wa Oktoba", recovered[0].note)

        val combinedSummary = SavingsRecordEngine.summarizeGoalHistory(goal, survivingLogs + recovered)
        assertEquals(3, combinedSummary.recordCount)
        assertEquals(600_000.0, combinedSummary.totalDeposited, 0.001)
    }

    @Test
    fun recoversWithdrawalsAndMultiGoalMatchesCorrectly() {
        val goalA = SavingsGoalEntity(id = "svg_a", title = "Duka", targetAmount = 1_000_000.0, currentAmount = 200_000.0)
        val goalB = SavingsGoalEntity(id = "svg_b", title = "Elimu", targetAmount = 800_000.0, currentAmount = 300_000.0)

        val txns = listOf(
            TransactionEntity(
                id = "txn_slog_a1",
                type = "expense",
                date = "2026-09-10",
                description = "Akiba: Duka",
                party = "Duka",
                category = "Akiba",
                amount = 300_000.0,
                source = "savings",
                linkedId = "slog_a1"
            ),
            TransactionEntity(
                id = "txn_slog_a2",
                type = "income",
                date = "2026-09-20",
                description = "Kutoa Akiba: Duka",
                party = "Duka",
                category = "Akiba",
                amount = 100_000.0,
                source = "savings",
                linkedId = "slog_a2"
            ),
            TransactionEntity(
                id = "txn_slog_b1",
                type = "expense",
                date = "2026-09-25",
                description = "Akiba: Elimu",
                party = "Elimu",
                category = "Akiba",
                amount = 300_000.0,
                source = "savings",
                linkedId = "slog_b1"
            )
        )

        val recovered = SavingsRecordEngine.recoverMissingLogsFromMirrorTransactions(
            goals = listOf(goalA, goalB),
            existingLogs = emptyList(),
            transactions = txns
        )

        assertEquals(3, recovered.size)
        val summaryA = SavingsRecordEngine.summarizeGoalHistory(goalA, recovered)
        assertEquals(2, summaryA.recordCount)
        assertEquals(300_000.0, summaryA.totalDeposited, 0.001)
        assertEquals(100_000.0, summaryA.totalWithdrawn, 0.001)

        val summaryB = SavingsRecordEngine.summarizeGoalHistory(goalB, recovered)
        assertEquals(1, summaryB.recordCount)
        assertEquals(300_000.0, summaryB.totalDeposited, 0.001)
    }

    @Test
    fun recoversLostLastMonthSavingsGoalsAndLogsFromHistoricalBackupJson() {
        val lastMonthBackupJson = """
            {
              "exportedAtMillis": 1764000000000,
              "savings": [
                {
                  "id": "svg_nyumba",
                  "title": "Akiba ya Nyumba",
                  "targetAmount": 2000000.0,
                  "currentAmount": 350000.0,
                  "targetDate": "2027-06-01",
                  "notes": "Kujenga nyumba",
                  "createdAt": "2026-10-01T08:00:00Z",
                  "updatedAt": "2026-11-22T08:00:00Z"
                },
                {
                  "id": "svg_deleted_goal",
                  "title": "Lengo Lililofutwa",
                  "targetAmount": 100000.0,
                  "currentAmount": 100000.0
                }
              ],
              "savingsLogs": [
                {
                  "id": "slog_nov_1",
                  "savingsId": "svg_nyumba",
                  "type": "deposit",
                  "amount": 200000.0,
                  "date": "2026-11-05",
                  "note": "Mchango wa Novemba 1",
                  "createdAt": "2026-11-05T09:00:00Z"
                },
                {
                  "id": "slog_nov_2",
                  "savingsId": "svg_nyumba",
                  "type": "deposit",
                  "amount": 150000.0,
                  "date": "2026-11-20",
                  "note": "Mchango wa Novemba 2",
                  "createdAt": "2026-11-20T14:00:00Z"
                },
                {
                  "id": "slog_deleted",
                  "savingsId": "svg_nyumba",
                  "type": "deposit",
                  "amount": 50000.0,
                  "date": "2026-11-21",
                  "note": "Ilifutwa na mtumiaji"
                }
              ],
              "transactions": []
            }
        """.trimIndent()

        val result = SavingsRecordEngine.recoverFromHistoricalSnapshots(
            currentGoals = emptyList(),
            currentLogs = emptyList(),
            deletedOriginalIds = setOf("svg_deleted_goal", "slog_deleted"),
            rawBackupJsons = listOf(lastMonthBackupJson)
        )

        assertEquals(1, result.recoveredGoals.size)
        assertEquals("svg_nyumba", result.recoveredGoals.first().id)
        assertEquals(2, result.recoveredLogs.size)
        assertEquals(setOf("slog_nov_1", "slog_nov_2"), result.recoveredLogs.map { it.id }.toSet())
    }

    @Test
    fun reconcileGoalBalanceWithoutLossNeverShrinksCurrentAmountAndSynthesizesCarryOverLog() {
        val goal = SavingsGoalEntity(
            id = "svg_biashara",
            title = "Mtaji wa Biashara",
            targetAmount = 1_000_000.0,
            currentAmount = 500_000.0,
            createdAt = "2026-10-15T10:00:00Z"
        )
        // Simulate older logs missing while only a 50,000 log survives
        val survivingLogs = listOf(
            SavingsLogEntity(
                id = "slog_dec_1",
                savingsId = "svg_biashara",
                type = "deposit",
                amount = 50_000.0,
                date = "2026-12-02",
                note = "Mchango mpya"
            )
        )

        val result = SavingsRecordEngine.reconcileGoalBalanceWithoutLoss(goal, survivingLogs)
        assertEquals(null, result.updatedGoal)
        assertTrue(result.carryOverLog != null)
        assertEquals("${SavingsRecordEngine.CARRY_OVER_LOG_PREFIX}svg_biashara", result.carryOverLog!!.id)
        assertEquals(450_000.0, result.carryOverLog!!.amount, 0.001)

        // Now simulate recovered historical logs exceeding a stale lower currentAmount -> sync UPWARD
        val staleGoal = goal.copy(currentAmount = 50_000.0)
        val restoredLogs = survivingLogs + SavingsLogEntity(
            id = "slog_nov_restored",
            savingsId = "svg_biashara",
            type = "deposit",
            amount = 450_000.0,
            date = "2026-11-10",
            note = "Mwezi uliopita"
        )
        val upward = SavingsRecordEngine.reconcileGoalBalanceWithoutLoss(staleGoal, restoredLogs)
        assertEquals(null, upward.carryOverLog)
        assertTrue(upward.updatedGoal != null)
        assertEquals(500_000.0, upward.updatedGoal!!.currentAmount, 0.001)
    }

    @Test
    fun synthesizesSavingsGoalWhenManualAkibaTransactionsExistWithoutGoal() {
        val manualSavingsTxns = listOf(
            TransactionEntity(
                id = "txn_manual_sav_1",
                type = "expense",
                date = "2026-11-12",
                description = "Akiba: Ada ya Shule",
                party = "Benki",
                category = "Akiba",
                amount = 120_000.0,
                source = "savings"
            ),
            TransactionEntity(
                id = "txn_manual_sav_2",
                type = "expense",
                date = "2026-11-28",
                description = "Akiba",
                party = "M-Pesa",
                category = "Akiba",
                amount = 80_000.0,
                source = "manual"
            )
        )

        val recovery = SavingsRecordEngine.recoverSavingsFromMirrorTransactions(
            goals = emptyList(),
            existingLogs = emptyList(),
            transactions = manualSavingsTxns
        )

        assertEquals(1, recovery.synthesizedGoals.size)
        assertEquals("Ada ya Shule", recovery.synthesizedGoals.first().title)
        assertEquals(200_000.0, recovery.synthesizedGoals.first().currentAmount, 0.001)
        assertEquals(2, recovery.recoveredLogs.size)
        assertEquals(2, recovery.linkedTxnUpdates.size)
    }

    @Test
    fun savingsRecordsRemainVisibleAcrossMonthRolloverUnlessExplicitPastMonthSelected() {
        val lastMonthDate = "2026-11-18"
        assertTrue(
            SavingsRecordEngine.isSavingsVisibleForLedgerPeriod(
                txnDate = lastMonthDate,
                selectedPeriod = tz.mengidata.app.i18n.PeriodFilter.MONTH,
                selectedPastMonthKey = ""
            )
        )
        assertTrue(
            SavingsRecordEngine.isSavingsVisibleForLedgerPeriod(
                txnDate = lastMonthDate,
                selectedPeriod = tz.mengidata.app.i18n.PeriodFilter.DAY,
                selectedPastMonthKey = ""
            )
        )
        assertTrue(
            SavingsRecordEngine.isSavingsVisibleForLedgerPeriod(
                txnDate = lastMonthDate,
                selectedPeriod = tz.mengidata.app.i18n.PeriodFilter.LAST_MONTHS,
                selectedPastMonthKey = "2026-11"
            )
        )
        assertFalse(
            SavingsRecordEngine.isSavingsVisibleForLedgerPeriod(
                txnDate = lastMonthDate,
                selectedPeriod = tz.mengidata.app.i18n.PeriodFilter.LAST_MONTHS,
                selectedPastMonthKey = "2026-10"
            )
        )
    }
}
