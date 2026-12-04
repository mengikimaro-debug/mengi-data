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
    fun `checkCategoryNameAvailability blocks duplicate category names across income and expense`() {
        val categories = listOf(
            TransactionCategoryEntity(id = "c1", name = "Umeme & maji", type = "expense"),
            TransactionCategoryEntity(id = "c2", name = "Mauzo ya bidhaa", type = "income")
        )
        val duplicateCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "  @Umeme & Maji  ",
            existingCategories = categories
        )
        assertFalse(duplicateCheck.isAvailable)
        assertTrue(duplicateCheck.suggestions.isNotEmpty())

        // Editing the same category ID is allowed
        val selfEditCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "Umeme & maji",
            existingCategories = categories,
            editingCategoryId = "c1"
        )
        assertTrue(selfEditCheck.isAvailable)

        // Fresh category name is available
        val availableCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "Usafiri wa Mizigo Mpya",
            existingCategories = categories
        )
        assertTrue(availableCheck.isAvailable)
    }

    @Test
    fun `checkBillNameAvailability blocks duplicate bill names and suggests unique alternatives`() {
        val bills = listOf(
            BillEntity(id = "b1", name = "LUKU Nyumbani", category = "Umeme & maji", amount = 50000.0),
            BillEntity(id = "b2", name = "Kodi ya Duka", category = "Kodi ya pango", amount = 250000.0)
        )
        val taken = UniqueIdentityGuard.checkBillNameAvailability(
            candidateName = "luku   nyumbani",
            existingBills = bills
        )
        assertFalse(taken.isAvailable)
        assertTrue(taken.suggestions.isNotEmpty())
        // Every suggestion must itself be available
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
    fun `checkInvoiceNumberAvailability and transaction description uniqueness`() {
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
            TransactionEntity(id = "t1", type = "expense", date = "2026-03-01", description = "Manunuzi ya Cement")
        )
        assertFalse(
            UniqueIdentityGuard.checkTransactionDescriptionAvailability("manunuzi ya cement", txns).isAvailable
        )

        val pendings = listOf(
            PendingTransactionEntity(id = "p1", description = "Oda ya Mbao", expectedDate = "2026-03-10")
        )
        assertFalse(
            UniqueIdentityGuard.checkPendingTitleAvailability("ODA YA MBAO", pendings).isAvailable
        )
    }

    @Test
    fun `deduplicateCategories removes duplicate normalized category names`() {
        val list = listOf(
            TransactionCategoryEntity(id = "c1", name = "Mafuta ya Gari", type = "expense", isDefault = true),
            TransactionCategoryEntity(id = "c2", name = "mafuta  ya gari", type = "expense", isDefault = false),
            TransactionCategoryEntity(id = "c3", name = "MAFUTA-YA-GARI", type = "income", isDefault = false)
        )
        val deduplicated = UniqueIdentityGuard.deduplicateCategories(list)
        assertEquals(1, deduplicated.size)
        assertEquals("c1", deduplicated.first().id)
    }
}
