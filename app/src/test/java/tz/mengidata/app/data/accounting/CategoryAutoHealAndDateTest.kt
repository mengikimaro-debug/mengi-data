package tz.mengidata.app.data.accounting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils

class CategoryAutoHealAndDateTest {

    @Test
    fun `stripTrailingCloneNumber removes 1 through 99 suffixes while keeping years`() {
        assertEquals("Transaction", UniqueIdentityGuard.stripTrailingCloneNumber("Transaction 1"))
        assertEquals("Transaction", UniqueIdentityGuard.stripTrailingCloneNumber("Transaction 2"))
        assertEquals("Transaction", UniqueIdentityGuard.stripTrailingCloneNumber("Transaction 8"))
        assertEquals("Transport", UniqueIdentityGuard.stripTrailingCloneNumber("Transport 3"))
        assertEquals("Transport", UniqueIdentityGuard.stripTrailingCloneNumber("Transport (4)"))
        assertEquals("Transport", UniqueIdentityGuard.stripTrailingCloneNumber("Transport #5"))
        assertEquals("Kodi 2026", UniqueIdentityGuard.stripTrailingCloneNumber("Kodi 2026"))
        assertEquals("Invoice 001", UniqueIdentityGuard.stripTrailingCloneNumber("Invoice 001"))
    }

    @Test
    fun `healLegacyNumberedLabel cleans cloned names and preserves invoice references`() {
        assertEquals("Transaction", UniqueIdentityGuard.healLegacyNumberedLabel("Transaction 1"))
        assertEquals("Transaction", UniqueIdentityGuard.healLegacyNumberedLabel("Transaction 8"))
        assertEquals("Transport", UniqueIdentityGuard.healLegacyNumberedLabel("Transport 4"))
        assertEquals(
            "Malipo ya Ankara #MD-2026-001",
            UniqueIdentityGuard.healLegacyNumberedLabel("Malipo ya Ankara #MD-2026-001")
        )
        assertEquals(
            "INV-2026-12",
            UniqueIdentityGuard.healLegacyNumberedLabel("INV-2026-12")
        )
    }

    @Test
    fun `deduplicateCategories collapses Transaction 1 through 8 into one canonical category`() {
        val raw = (1..8).map { i ->
            TransactionCategoryEntity(
                id = "cat_$i",
                name = "Transaction $i",
                type = "expense",
                isDefault = false
            )
        }
        val result = UniqueIdentityGuard.deduplicateCategories(raw)
        assertEquals(1, result.size)
        assertEquals("Transaction", result.first().name)
    }

    @Test
    fun `formatTimeFromIso and formatDateWithTime include clock time cleanly`() {
        assertEquals("14:35", FormatUtils.formatTimeFromIso("2026-12-06T14:35:12.123"))
        assertEquals("09:05", FormatUtils.formatTimeFromIso("2026-12-06 09:05:00"))
        assertEquals("", FormatUtils.formatTimeFromIso("2026-12-06"))
        assertEquals(
            "2026-12-06 · 14:35",
            FormatUtils.formatDateWithTime("2026-12-06", "2026-12-06T14:35:12.123", AppLanguage.SW)
        )
        assertEquals(
            "2026-12-06",
            FormatUtils.formatDateWithTime("2026-12-06", "", AppLanguage.SW)
        )
    }

    @Test
    fun `blank optional invoice dueDate is never treated as overdue`() {
        assertFalse(FormatUtils.isOverdue(""))
        assertFalse(FormatUtils.isOverdue("   "))
        assertTrue(FormatUtils.isOverdue("2020-01-01"))
    }

    @Test
    fun `canonical category index and analytics engine scale cleanly on 2000 transactions`() {
        val defaults = CategoryAnalyticsEngine.defaultCategories("2026-12-06")
        val index = UniqueIdentityGuard.buildCanonicalCategoryIndex(defaults)
        assertEquals("Usafiri", index.find("Transport 4", "expense")?.name)
        assertEquals("Usafiri", index.find("Usafiri 2", "expense")?.name)

        val today = FormatUtils.todayIso()
        val categories = listOf("Transport 2", "Transport 3", "Usafiri", "Chakula", "Umeme & maji", "Mauzo ya bidhaa")
        val txns = (1..2000).map { i ->
            val isInc = i % 4 == 0
            tz.mengidata.app.data.db.TransactionEntity(
                id = "txn_$i",
                type = if (isInc) "income" else "expense",
                date = today,
                description = "Entry $i",
                category = if (isInc) "Mauzo ya bidhaa" else categories[i % 5],
                amount = 10_000.0
            )
        }

        val startMs = System.currentTimeMillis()
        val report = CategoryAnalyticsEngine.analyze(txns, defaults, tz.mengidata.app.i18n.PeriodFilter.ALL)
        val elapsedMs = System.currentTimeMillis() - startMs

        assertEquals(2000, report.totalTransactionsAnalyzed)
        // Transport 2, Transport 3, and Usafiri must all collapse into ONE canonical "Usafiri" bucket
        val transportBuckets = report.expenseBreakdown.filter {
            it.categoryName.equals("Usafiri", ignoreCase = true) ||
                it.categoryName.startsWith("Transport", ignoreCase = true)
        }
        assertEquals(1, transportBuckets.size)
        assertTrue("Expected analytics on 2000 txns to finish quickly, took ${elapsedMs}ms", elapsedMs < 1500L)
    }
}
