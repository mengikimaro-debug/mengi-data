package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.FullVaultRecoveryEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity

class FullVaultRecoveryEngineTest {

    @Test
    fun emptySnapshotWithDemoFalseIsNeverTreatedAsRealUserData() {
        val emptyFreshInstallJson = """
            {
              "version": 4,
              "settings": {
                "businessName": "VaultLedger",
                "ownerName": "",
                "phone": "",
                "email": "",
                "tin": "",
                "demo": false
              },
              "transactions": [],
              "bills": [],
              "invoices": [],
              "savings": [],
              "savingsLogs": [],
              "pendingTransactions": []
            }
        """.trimIndent()

        assertEquals(0, FullVaultRecoveryEngine.countRealRecordsInJson(emptyFreshInstallJson))
        assertTrue(FullVaultRecoveryEngine.isEmptyOrDemoOnlySnapshot(emptyFreshInstallJson))

        val demoOnlyWithDemoFalseJson = """
            {
              "version": 4,
              "settings": { "businessName": "Mengidata", "demo": false },
              "transactions": [{ "id": "demo_t1", "type": "income", "date": "2026-10-01", "amount": 50000 }],
              "bills": [{ "id": "demo_bill_1", "name": "Kodi", "amount": 100000, "dueDate": "2026-10-01" }],
              "invoices": [],
              "savings": [],
              "savingsLogs": [],
              "pendingTransactions": []
            }
        """.trimIndent()

        assertEquals(0, FullVaultRecoveryEngine.countRealRecordsInJson(demoOnlyWithDemoFalseJson))
        assertTrue(FullVaultRecoveryEngine.isEmptyOrDemoOnlySnapshot(demoOnlyWithDemoFalseJson))

        val customProfileOnlyJson = """
            {
              "version": 4,
              "settings": { "businessName": "Juma Hardware Ltd", "ownerName": "Juma", "demo": false },
              "transactions": [],
              "bills": [],
              "invoices": []
            }
        """.trimIndent()

        assertFalse(FullVaultRecoveryEngine.isEmptyOrDemoOnlySnapshot(customProfileOnlyJson))
    }

    @Test
    fun shrinkGuardArchivesAndBlocksSevereDrop() {
        // Any drop to 0 real records from a non-empty backup MUST be blocked
        assertTrue(FullVaultRecoveryEngine.shouldBlockDestructiveOverwrite(existingRealCount = 1, newRealCount = 0))
        assertTrue(FullVaultRecoveryEngine.shouldBlockDestructiveOverwrite(existingRealCount = 40, newRealCount = 0))

        // Sudden >35% drop when existing has >= 5 records MUST be blocked and archived
        assertTrue(FullVaultRecoveryEngine.shouldBlockDestructiveOverwrite(existingRealCount = 20, newRealCount = 5))
        assertTrue(FullVaultRecoveryEngine.shouldArchiveBeforeShrink(existingRealCount = 20, newRealCount = 5))

        // Normal deletion of 1-2 records from 20 records is allowed (but still archives prior state first)
        assertFalse(FullVaultRecoveryEngine.shouldBlockDestructiveOverwrite(existingRealCount = 20, newRealCount = 18))
        assertTrue(FullVaultRecoveryEngine.shouldArchiveBeforeShrink(existingRealCount = 20, newRealCount = 18))

        // Growing backup is never blocked and doesn't need pre-shrink archiving
        assertFalse(FullVaultRecoveryEngine.shouldBlockDestructiveOverwrite(existingRealCount = 20, newRealCount = 22))
        assertFalse(FullVaultRecoveryEngine.shouldArchiveBeforeShrink(existingRealCount = 20, newRealCount = 22))
    }

    @Test
    fun recoversMissingTransactionsBillsInvoicesWithItemsSavingsAndPendingAcrossMultipleSnapshots() {
        val newerPartialSnapshot = """
            {
              "version": 4,
              "settings": { "businessName": "Kariakoo Traders", "ownerName": "Amina", "demo": false },
              "transactions": [
                { "id": "tx_new_1", "type": "income", "date": "2026-12-01", "description": "Mauzo Leo", "amount": 250000, "category": "Mauzo ya bidhaa", "method": "M-Pesa", "source": "manual" }
              ],
              "bills": [
                { "id": "bill_new_1", "name": "LUKU Nyumbani", "category": "Umeme & maji", "amount": 45000, "dueDate": "2026-12-05", "paid": false, "billScope": "household" }
              ],
              "invoices": [],
              "savings": [],
              "savingsLogs": [],
              "pendingTransactions": [
                { "id": "ptx_open_1", "type": "income", "description": "Deni la Duka", "amount": 180000, "paidAmount": 50000, "expectedDate": "2026-12-20" }
              ],
              "categories": [
                { "id": "cat_custom_1", "name": "Usafirishaji Mkoa", "type": "expense", "isDefault": false }
              ]
            }
        """.trimIndent()

        val olderRicherSnapshot = """
            {
              "version": 4,
              "settings": { "businessName": "Old Name", "ownerName": "Amina", "demo": false },
              "transactions": [
                { "id": "tx_old_1", "type": "expense", "date": "2026-10-14", "description": "Manunuzi ya Stock", "amount": 420000, "category": "Manunuzi / stock", "method": "Cash", "source": "manual" },
                { "id": "demo_t1", "type": "income", "date": "2026-10-10", "description": "Demo", "amount": 999999 }
              ],
              "bills": [
                { "id": "bill_old_1", "name": "Kodi ya Fremu", "category": "Kodi ya pango", "amount": 350000, "dueDate": "2026-10-01", "paid": true, "paidDate": "2026-10-01", "billScope": "personal" }
              ],
              "invoices": [
                {
                  "id": "inv_old_1",
                  "number": "MD-2026-011",
                  "customerName": "Mwanga Hardware",
                  "issueDate": "2026-10-08",
                  "state": "issued",
                  "amountPaid": 300000,
                  "items": [
                    { "description": "Saruji Mifuko 15", "qty": 15, "unit": "Meter", "price": 20000, "itemType": "product" }
                  ]
                }
              ],
              "savings": [
                { "id": "svg_old_1", "title": "Mtaji 2027", "targetAmount": 3000000, "currentAmount": 600000 }
              ],
              "savingsLogs": [
                { "id": "slog_old_1", "savingsId": "svg_old_1", "type": "deposit", "amount": 600000, "date": "2026-10-20", "note": "Akiba ya Oktoba" }
              ],
              "pendingTransactions": []
            }
        """.trimIndent()

        val result = FullVaultRecoveryEngine.recoverMissingRecordsFromSnapshots(
            currentSettings = BusinessSettingsEntity(id = 1, demo = false),
            currentTransactions = emptyList(),
            currentBills = emptyList(),
            currentInvoices = emptyList(),
            currentSavingsGoals = emptyList(),
            currentSavingsLogs = emptyList(),
            currentPendingTransactions = emptyList(),
            currentCategories = emptyList(),
            deletedOriginalIds = emptySet(),
            rawBackupJsons = listOf(newerPartialSnapshot, olderRicherSnapshot)
        )

        assertNotNull(result.recoveredSettings)
        assertEquals("Kariakoo Traders", result.recoveredSettings?.businessName)
        assertEquals(setOf("tx_new_1", "tx_old_1"), result.recoveredTransactions.map { it.id }.toSet())
        assertEquals(setOf("bill_new_1", "bill_old_1"), result.recoveredBills.map { it.id }.toSet())
        assertEquals(1, result.recoveredInvoices.size)
        assertEquals("inv_old_1", result.recoveredInvoices.first().first.id)
        assertEquals(1, result.recoveredInvoices.first().second.size)
        assertEquals("Saruji Mifuko 15", result.recoveredInvoices.first().second.first().description)
        assertEquals("Meter", result.recoveredInvoices.first().second.first().unit)
        assertEquals(listOf("svg_old_1"), result.recoveredSavingsGoals.map { it.id })
        assertEquals(listOf("slog_old_1"), result.recoveredSavingsLogs.map { it.id })
        assertEquals(listOf("ptx_open_1"), result.recoveredPendingTransactions.map { it.id })
        assertEquals(listOf("Usafirishaji Mkoa"), result.recoveredCategories.map { it.name })
    }

    @Test
    fun strictlyRespectsDeletedOriginalIdsAndNeverResurrectsTrashedRecords() {
        val snapshot = """
            {
              "version": 4,
              "transactions": [
                { "id": "tx_deleted", "type": "expense", "date": "2026-11-01", "description": "Futa Hii", "amount": 15000 },
                { "id": "tx_keep", "type": "income", "date": "2026-11-02", "description": "Baki Hii", "amount": 80000 },
                { "id": "tx_of_deleted_bill", "type": "expense", "date": "2026-11-01", "description": "Bill Mirror", "amount": 50000, "source": "bill", "linkedId": "bill_deleted" }
              ],
              "bills": [
                { "id": "bill_deleted", "name": "Bili Iliyofutwa", "amount": 50000, "dueDate": "2026-11-01", "paid": true }
              ],
              "invoices": [
                { "id": "inv_deleted", "number": "MD-2026-099", "customerName": "Deleted Client", "issueDate": "2026-11-01", "items": [] }
              ],
              "savings": [
                { "id": "svg_deleted", "title": "Goal Iliyofutwa", "targetAmount": 100000, "currentAmount": 20000 }
              ],
              "savingsLogs": [
                { "id": "slog_deleted", "savingsId": "svg_deleted", "type": "deposit", "amount": 20000, "date": "2026-11-01" }
              ],
              "pendingTransactions": [
                { "id": "ptx_deleted", "type": "expense", "description": "Pending Iliyofutwa", "amount": 30000, "expectedDate": "2026-11-10" }
              ]
            }
        """.trimIndent()

        val result = FullVaultRecoveryEngine.recoverMissingRecordsFromSnapshots(
            currentSettings = BusinessSettingsEntity(id = 1, businessName = "My Shop", ownerName = "Juma", demo = false),
            currentTransactions = emptyList(),
            currentBills = emptyList(),
            currentInvoices = emptyList(),
            currentSavingsGoals = emptyList(),
            currentSavingsLogs = emptyList(),
            currentPendingTransactions = emptyList(),
            currentCategories = emptyList(),
            deletedOriginalIds = setOf("tx_deleted", "bill_deleted", "inv_deleted", "svg_deleted", "ptx_deleted"),
            rawBackupJsons = listOf(snapshot)
        )

        assertNull(result.recoveredSettings)
        assertEquals(listOf("tx_keep"), result.recoveredTransactions.map { it.id })
        assertTrue(result.recoveredBills.isEmpty())
        assertTrue(result.recoveredInvoices.isEmpty())
        assertTrue(result.recoveredSavingsGoals.isEmpty())
        assertTrue(result.recoveredSavingsLogs.isEmpty())
        assertTrue(result.recoveredPendingTransactions.isEmpty())
    }

    @Test
    fun nonDestructiveMergeNeverOverwritesExistingLiveRecordsAndRepairsMissingInvoiceItems() {
        val liveTxn = TransactionEntity(
            id = "tx_1",
            type = "income",
            date = "2026-12-01",
            description = "Edited Live Description",
            party = "Client A",
            category = "Mauzo ya bidhaa",
            amount = 999_000.0
        )
        val liveBill = BillEntity(
            id = "bill_1",
            name = "Live Updated Bill",
            amount = 120_000.0,
            dueDate = "2026-12-10",
            paid = true
        )
        val liveInvoiceMissingItems = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_1",
                number = "MD-2026-001",
                customerName = "Live Customer",
                issueDate = "2026-11-20",
                state = "issued",
                amountPaid = 150_000.0
            ),
            items = emptyList()
        )
        val liveCategory = TransactionCategoryEntity(
            id = "cat_live",
            name = "Usafirishaji",
            type = "expense",
            isDefault = false
        )

        val olderSnapshot = """
            {
              "version": 4,
              "transactions": [
                { "id": "tx_1", "type": "income", "date": "2026-12-01", "description": "Stale Old Description", "amount": 100000 },
                { "id": "tx_missing", "type": "expense", "date": "2026-11-15", "description": "Recovered Expense", "amount": 65000 }
              ],
              "bills": [
                { "id": "bill_1", "name": "Stale Unpaid Bill", "amount": 50000, "dueDate": "2026-12-10", "paid": false }
              ],
              "invoices": [
                {
                  "id": "inv_1",
                  "number": "MD-2026-001",
                  "customerName": "Stale Customer",
                  "issueDate": "2026-11-20",
                  "state": "draft",
                  "items": [
                    { "description": "Bidhaa A", "qty": 3, "price": 50000, "itemType": "product" }
                  ]
                }
              ],
              "categories": [
                { "id": "cat_dup_name", "name": "usafirishaji", "type": "expense", "isDefault": false }
              ]
            }
        """.trimIndent()

        val result = FullVaultRecoveryEngine.recoverMissingRecordsFromSnapshots(
            currentSettings = BusinessSettingsEntity(id = 1, businessName = "My Biz", ownerName = "Owner", demo = false),
            currentTransactions = listOf(liveTxn),
            currentBills = listOf(liveBill),
            currentInvoices = listOf(liveInvoiceMissingItems),
            currentSavingsGoals = emptyList(),
            currentSavingsLogs = emptyList(),
            currentPendingTransactions = emptyList(),
            currentCategories = listOf(liveCategory),
            deletedOriginalIds = emptySet(),
            rawBackupJsons = listOf(olderSnapshot)
        )

        // Live tx_1 and bill_1 must NOT be in recovered deltas; only tx_missing is added
        assertEquals(listOf("tx_missing"), result.recoveredTransactions.map { it.id })
        assertTrue(result.recoveredBills.isEmpty())
        assertTrue(result.recoveredInvoices.isEmpty())
        assertTrue(result.recoveredCategories.isEmpty())

        // Live invoice inv_1 had 0 items -> repaired from snapshot without overwriting invoice header
        assertEquals(1, result.repairedInvoiceItems.size)
        assertEquals("Bidhaa A", result.repairedInvoiceItems["inv_1"]?.firstOrNull()?.description)
    }

    @Test
    fun doesNotResurrectCompletedPendingTransactionAlreadyInLedger() {
        val settledByDeterministicMirror = TransactionEntity(
            id = "txn_ptx_abc123",
            type = "income",
            date = "2026-12-03",
            description = "Malipo ya Mteja",
            party = "Hassan",
            category = "Mauzo ya bidhaa",
            amount = 200_000.0
        )
        val settledByMatchingEntry = TransactionEntity(
            id = "tx_random_999",
            type = "expense",
            date = "2026-12-04",
            description = "Kulipa Fundi Rangi",
            party = "Fundi",
            category = "Matengenezo",
            amount = 75_000.0
        )

        val olderSnapshot = """
            {
              "version": 4,
              "pendingTransactions": [
                { "id": "ptx_abc123", "type": "income", "description": "Malipo ya Mteja", "amount": 200000, "paidAmount": 0, "expectedDate": "2026-12-03" },
                { "id": "ptx_fundi", "type": "expense", "description": "Kulipa Fundi Rangi", "amount": 75000, "paidAmount": 0, "expectedDate": "2026-12-04" },
                { "id": "ptx_still_pending", "type": "income", "description": "Deni Bado Lipo", "amount": 90000, "paidAmount": 0, "expectedDate": "2026-12-15" }
              ]
            }
        """.trimIndent()

        val result = FullVaultRecoveryEngine.recoverMissingRecordsFromSnapshots(
            currentSettings = BusinessSettingsEntity(id = 1, demo = false),
            currentTransactions = listOf(settledByDeterministicMirror, settledByMatchingEntry),
            currentBills = emptyList(),
            currentInvoices = emptyList(),
            currentSavingsGoals = emptyList(),
            currentSavingsLogs = emptyList(),
            currentPendingTransactions = emptyList(),
            currentCategories = emptyList(),
            deletedOriginalIds = emptySet(),
            rawBackupJsons = listOf(olderSnapshot)
        )

        assertEquals(listOf("ptx_still_pending"), result.recoveredPendingTransactions.map { it.id })
    }
}
