package tz.mengidata.app.data.accounting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity

class UniqueIdentityGuardTest {

    @Test
    fun `normalizeNameKey and isSameIdentity match social media username rules`() {
        assertTrue(UniqueIdentityGuard.isSameIdentity("Kodi ya Pango", "kodi  ya pango"))
        assertTrue(UniqueIdentityGuard.isSameIdentity("@Umeme LUKU", "umeme-luku"))
        assertTrue(UniqueIdentityGuard.isSameIdentity("Maji DAWASA", "MAJI_DAWASA"))
        assertFalse(UniqueIdentityGuard.isSameIdentity("Umeme LUKU", "Umeme Ofisi"))
    }

    @Test
    fun `checkCategoryNameAvailability blocks duplicate and numbered clone category names with zero clone suggestions`() {
        val categories = listOf(
            TransactionCategoryEntity(id = "c1", name = "Umeme & maji", type = "expense"),
            TransactionCategoryEntity(id = "c2", name = "Mauzo ya bidhaa", type = "income"),
            TransactionCategoryEntity(id = "c3", name = "Usafiri", type = "expense", isDefault = true)
        )
        val duplicateCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "  @Umeme & Maji  ",
            existingCategories = categories
        )
        assertFalse(duplicateCheck.isAvailable)
        assertTrue(duplicateCheck.suggestions.isEmpty())

        // Bilingual equivalent & numbered clones ("Transport", "Transport 2", "Transport 3", "Transport 4", "Transport 5") MUST be blocked
        listOf("Transport", "Transport 2", "Transport 3", "Transport 4", "Transport 5", "Usafiri 2", "Usafiri-3").forEach { clone ->
            val cloneCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
                candidateName = clone,
                existingCategories = categories
            )
            assertFalse("Expected '$clone' to be blocked as duplicate/clone of Usafiri", cloneCheck.isAvailable)
            assertTrue("Expected no numbered clone suggestions for '$clone'", cloneCheck.suggestions.isEmpty())
        }

        // Even standalone numbered clone like "Chakula 2" is blocked
        val standaloneNumbered = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "Chakula 2",
            existingCategories = categories
        )
        assertFalse(standaloneNumbered.isAvailable)

        // Editing the same category ID is allowed
        val selfEditCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "Umeme & maji",
            existingCategories = categories,
            editingCategoryId = "c1"
        )
        assertTrue(selfEditCheck.isAvailable)

        // Fresh category name is available
        val availableCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "Vifaa vya Shamba",
            existingCategories = categories
        )
        assertTrue(availableCheck.isAvailable)
    }

    @Test
    fun `checkBillNameAvailability never auto-appends 2 3 4 5 clone numbers`() {
        val bills = listOf(
            BillEntity(id = "b1", name = "LUKU Nyumbani", category = "Umeme & maji", amount = 50000.0),
            BillEntity(id = "b2", name = "Kodi ya Duka", category = "Kodi ya pango", amount = 250000.0)
        )
        val taken = UniqueIdentityGuard.checkBillNameAvailability(
            candidateName = "luku   nyumbani",
            existingBills = bills
        )
        assertFalse(taken.isAvailable)
        // Must preserve clean base name, never append " 2"
        assertEquals("luku nyumbani", taken.autoResolvedName)
        assertTrue(taken.suggestions.none { it.endsWith(" 2") || it.endsWith(" 3") })
        taken.suggestions.forEach { suggested ->
            val verify = UniqueIdentityGuard.checkBillNameAvailability(
                candidateName = suggested,
                existingBills = bills
            )
            assertTrue("Suggestion '$suggested' should be available", verify.isAvailable)
        }
    }

    @Test
    fun `checkSavingsGoalTitleAvailability blocks duplicate goal and bill names`() {
        val goals = listOf(
            SavingsGoalEntity(id = "g1", title = "Akiba ya Dharura", targetAmount = 1000000.0)
        )
        val bills = listOf(
            BillEntity(id = "b1", name = "Ada ya Shule", amount = 450000.0)
        )
        val duplicateGoal = UniqueIdentityGuard.checkSavingsGoalTitleAvailability(
            candidateTitle = "AKIBA YA DHARURA",
            existingGoals = goals,
            existingBills = bills
        )
        assertFalse(duplicateGoal.isAvailable)

        val conflictWithBill = UniqueIdentityGuard.checkSavingsGoalTitleAvailability(
            candidateTitle = "Ada ya Shule",
            existingGoals = goals,
            existingBills = bills
        )
        assertFalse(conflictWithBill.isAvailable)
    }

    @Test
    fun `checkInvoiceNumberAvailability keeps invoice numbers unique while transactions never append clone numbers`() {
        val invoices = listOf(
            InvoiceWithItems(
                invoice = InvoiceEntity(id = "inv1", number = "INV-2026-001", customerName = "Asha"),
                items = emptyList()
            )
        )
        assertFalse(
            UniqueIdentityGuard.checkInvoiceNumberAvailability("inv-2026-001", invoices).isAvailable
        )
        assertTrue(
            UniqueIdentityGuard.checkInvoiceNumberAvailability("INV-2026-002", invoices).isAvailable
        )

        val txns = listOf(
            TransactionEntity(id = "t1", type = "expense", date = "2026-03-01", description = "Transport")
        )
        val txnCheck = UniqueIdentityGuard.checkTransactionDescriptionAvailability("Transport", txns)
        assertFalse(txnCheck.isAvailable)
        assertEquals("Transport", txnCheck.autoResolvedName)
        assertTrue(txnCheck.suggestions.isEmpty())

        val pendings = listOf(
            PendingTransactionEntity(id = "p1", description = "Transport", expectedDate = "2026-03-10")
        )
        val pendingCheck = UniqueIdentityGuard.checkPendingTitleAvailability("Transport", pendings)
        assertFalse(pendingCheck.isAvailable)
        assertEquals("Transport", pendingCheck.autoResolvedName)
        assertTrue(pendingCheck.suggestions.isEmpty())
    }

    @Test
    fun `deduplicateCategories collapses duplicate bilingual and numbered clone categories into one`() {
        val list = listOf(
            TransactionCategoryEntity(id = "c1", name = "Usafiri", type = "expense", isDefault = true),
            TransactionCategoryEntity(id = "c2", name = "Transport", type = "expense", isDefault = false),
            TransactionCategoryEntity(id = "c3", name = "Transport 2", type = "expense", isDefault = false),
            TransactionCategoryEntity(id = "c4", name = "Transport 3", type = "expense", isDefault = false),
            TransactionCategoryEntity(id = "c5", name = "Transport 4", type = "expense", isDefault = false),
            TransactionCategoryEntity(id = "c6", name = "Transport 5", type = "expense", isDefault = false),
            TransactionCategoryEntity(id = "c7", name = "Mafuta ya Gari", type = "expense", isDefault = true),
            TransactionCategoryEntity(id = "c8", name = "mafuta  ya gari", type = "expense", isDefault = false),
            TransactionCategoryEntity(id = "c9", name = "MAFUTA-YA-GARI", type = "income", isDefault = false)
        )
        val deduplicated = UniqueIdentityGuard.deduplicateCategories(list)
        assertEquals(2, deduplicated.size)
        assertEquals(listOf("c1", "c7"), deduplicated.map { it.id })
    }

    @Test
    fun `category analytics folds numbered clone categories into one single category`() {
        val today = "2026-03-10"
        val cats = CategoryAnalyticsEngine.defaultCategories(today)
        val txns = listOf(
            TransactionEntity(id = "t1", type = "expense", date = today, description = "Transport", category = "Usafiri", amount = 5_000.0),
            TransactionEntity(id = "t2", type = "expense", date = today, description = "Transport", category = "Transport", amount = 3_000.0),
            TransactionEntity(id = "t3", type = "expense", date = today, description = "Transport", category = "Transport 2", amount = 2_000.0),
            TransactionEntity(id = "t4", type = "expense", date = today, description = "Transport", category = "Transport 3", amount = 4_000.0)
        )
        val report = CategoryAnalyticsEngine.analyze(txns, cats)
        assertEquals(1, report.expenseBreakdown.size)
        assertEquals("Usafiri", report.expenseBreakdown.first().categoryName)
        assertEquals(14_000.0, report.expenseBreakdown.first().totalAmount, 0.01)
        assertEquals(4, report.expenseBreakdown.first().transactionCount)
    }
}
