package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.pdf.FinancialStatementPdfGenerator
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter

class FinancialStatementSnapshotTest {

    @Test
    fun emptyDatasetProducesZeroSafeSnapshot() {
        val snap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = emptyList(),
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.MONTH
        )

        assertTrue(snap.periodTransactions.isEmpty())
        assertEquals(0.0, snap.incomeTotal, 0.001)
        assertEquals(0.0, snap.totalOutflow, 0.001)
        assertEquals(0.0, snap.netBalance, 0.001)
        assertNull(snap.netMarginPercent)
        assertEquals(0, snap.incomeFlowSharePct)
        assertEquals(0, snap.averageGoalCompletionPct)
        assertTrue(snap.topCategories.isEmpty())
    }

    @Test
    fun computesFourBucketsFlowSharesObligationsAndTopCategories() {
        val today = FormatUtils.todayIso()
        val txns = listOf(
            TransactionEntity(
                id = "t1",
                type = "income",
                date = today,
                description = "Client Retainer",
                party = "Kilimanjaro Co",
                category = "Huduma",
                amount = 600_000.0
            ),
            TransactionEntity(
                id = "t2",
                type = "expense",
                date = today,
                description = "Office Supplies",
                party = "Stationery Hub",
                category = "Vifaa vya ofisi",
                amount = 200_000.0
            ),
            TransactionEntity(
                id = "t3",
                type = "expense",
                date = today,
                description = "Pesa ya nyumbani",
                party = "Familia",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                amount = 100_000.0,
                source = AutoAccountingEngine.HOUSEHOLD_SOURCE
            ),
            TransactionEntity(
                id = "t4",
                type = "expense",
                date = today,
                description = "Akiba Kibubu",
                party = "Vault",
                category = "Akiba",
                amount = 100_000.0
            )
        )

        val bills = listOf(
            BillEntity(id = "b1", name = "TANESCO", amount = 85_000.0, paid = false),
            BillEntity(id = "b2", name = "DAWASA", amount = 30_000.0, paid = true)
        )

        val invoices = listOf(
            InvoiceWithItems(
                invoice = InvoiceEntity(id = "i1", number = "MD-101", customerName = "Alpha Ltd", state = "issued", amountPaid = 50_000.0),
                items = listOf(InvoiceItemEntity(invoiceId = "i1", description = "Consulting", qty = 1.0, price = 250_000.0))
            ),
            InvoiceWithItems(
                invoice = InvoiceEntity(id = "i2", number = "MD-102", customerName = "Draft Co", state = "draft", amountPaid = 0.0),
                items = listOf(InvoiceItemEntity(invoiceId = "i2", description = "Draft Item", qty = 1.0, price = 100_000.0))
            )
        )

        val goals = listOf(
            SavingsGoalEntity(id = "g1", title = "Emergency", targetAmount = 1_000_000.0, currentAmount = 500_000.0),
            SavingsGoalEntity(id = "g2", title = "Equipment", targetAmount = 500_000.0, currentAmount = 500_000.0)
        )

        val snap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = bills,
            invoices = invoices,
            savingsGoals = goals,
            period = PeriodFilter.ALL
        )

        assertEquals(4, snap.periodTransactions.size)
        assertEquals(600_000.0, snap.incomeTotal, 0.001)
        assertEquals(200_000.0, snap.personalExpenseTotal, 0.001)
        assertEquals(100_000.0, snap.householdTotal, 0.001)
        assertEquals(100_000.0, snap.savingsTotal, 0.001)
        assertEquals(400_000.0, snap.totalOutflow, 0.001)
        assertEquals(1_000_000.0, snap.totalFlowVolume, 0.001)
        assertEquals(200_000.0, snap.netBalance, 0.001)
        assertEquals(33.333, snap.netMarginPercent!!, 0.1)

        assertEquals(60, snap.incomeFlowSharePct)
        assertEquals(20, snap.personalFlowSharePct)
        assertEquals(10, snap.householdFlowSharePct)
        assertEquals(10, snap.savingsFlowSharePct)

        assertEquals(85_000.0, snap.unpaidBillsAmount, 0.001)
        assertEquals(1, snap.unpaidBillsCount)
        assertEquals(200_000.0, snap.receivablesAmount, 0.001)
        assertEquals(1, snap.openInvoicesCount)
        assertEquals(1_000_000.0, snap.totalSavingsVault, 0.001)
        assertEquals(75, snap.averageGoalCompletionPct)

        assertEquals(3, snap.topCategories.size)
        assertEquals("Huduma", snap.topCategories.first().categoryName)
        assertTrue(snap.topCategories.first().isIncome)
    }

    @Test
    fun nonFiniteAmountsDoNotThrowAndSanitizeSnapshot() {
        val today = FormatUtils.todayIso()
        val txns = listOf(
            TransactionEntity(
                id = "t_nan",
                type = "income",
                date = today,
                description = "Corrupt Income",
                category = "Huduma",
                amount = Double.NaN
            ),
            TransactionEntity(
                id = "t_inf",
                type = "expense",
                date = today,
                description = "Corrupt Expense",
                category = "Matumizi",
                amount = Double.POSITIVE_INFINITY
            ),
            TransactionEntity(
                id = "t_ok",
                type = "income",
                date = today,
                description = "Valid Sale",
                category = "Mauzo",
                amount = 50_000.0
            )
        )
        val bills = listOf(
            BillEntity(id = "b_nan", name = "Bad Bill", amount = Double.NaN, paid = false)
        )
        val goals = listOf(
            SavingsGoalEntity(id = "g_inf", title = "Bad Goal", targetAmount = 0.0, currentAmount = Double.POSITIVE_INFINITY)
        )

        val snap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = bills,
            invoices = emptyList(),
            savingsGoals = goals,
            period = PeriodFilter.ALL
        )

        assertEquals(50_000.0, snap.incomeTotal, 0.001)
        assertEquals(0.0, snap.totalOutflow, 0.001)
        assertTrue(snap.unpaidBillsAmount.isFinite())
        assertTrue(snap.totalSavingsVault.isFinite())
        assertEquals("TZS 0", FormatUtils.formatMoney(Double.NaN, "TZS"))
        assertEquals("TZS 0", FormatUtils.formatMoney(Double.POSITIVE_INFINITY, "TZS"))
        assertEquals("TZS 0", FormatUtils.formatCompactMoney(Double.NaN, "TZS"))
    }

    @Test
    fun autoRecognizesSettledPartiallyPaidAndAwaitingIncomingEntries() {
        val today = FormatUtils.todayIso()
        val txns = listOf(
            TransactionEntity(
                id = "txn_partial_in",
                type = "income",
                date = today,
                description = "Malipo ya awali ya mzigo",
                party = "Asha Mussa",
                category = "Mauzo ya bidhaa",
                amount = 120_000.0,
                linkedId = "pend_in_1"
            ),
            TransactionEntity(
                id = "txn_paid_bill",
                type = "expense",
                date = today,
                description = "TANESCO LUKU",
                party = "TANESCO",
                category = "Umeme & maji",
                amount = 45_000.0
            )
        )
        val pendings = listOf(
            tz.mengidata.app.data.db.PendingTransactionEntity(
                id = "pend_in_1",
                type = "income",
                description = "Mzigo wa jumla",
                party = "Asha Mussa",
                category = "Mauzo ya bidhaa",
                amount = 300_000.0,
                paidAmount = 120_000.0,
                expectedDate = today,
                linkedTxnId = "txn_partial_in"
            ),
            tz.mengidata.app.data.db.PendingTransactionEntity(
                id = "pend_in_2",
                type = "income",
                description = "Huduma ya usafiri",
                party = "Juma Bakari",
                category = "Huduma",
                amount = 80_000.0,
                paidAmount = 0.0,
                expectedDate = today
            )
        )

        val snap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.ALL,
            pendingTransactions = pendings
        )

        assertEquals(2, snap.periodTransactions.size)
        assertEquals(2, snap.pendingIncomingEntries.size)
        assertEquals(120_000.0, snap.pendingIncomingReceived, 0.001)
        assertEquals(260_000.0, snap.pendingIncomingRemaining, 0.001)
        assertEquals(2, snap.pendingIncomingCount)
        assertEquals("pend_in_1", snap.linkedPendingByTxnId["txn_partial_in"]?.id)
    }

    @Test
    fun detectsHighBillIdsForPdfHorizontalRowBackgrounds() {
        val today = FormatUtils.todayIso()
        val txns = listOf(
            TransactionEntity(
                id = "txn_regular_bill",
                type = "expense",
                date = today,
                description = "Maji DAWASA",
                party = "DAWASA",
                category = "Umeme & maji",
                amount = 25_000.0
            ),
            TransactionEntity(
                id = "txn_high_bill",
                type = "expense",
                date = today,
                description = "Kodi ya Pango la Ofisi",
                party = "Landlord",
                category = "Kodi ya pango",
                amount = 450_000.0
            )
        )
        val bills = listOf(
            BillEntity(id = "bill_small", name = "Internet", amount = 40_000.0, paid = false),
            BillEntity(id = "bill_huge", name = "TANESCO Industrial", amount = 320_000.0, paid = false)
        )

        val snap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = bills,
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.ALL
        )

        assertTrue(snap.highBillThreshold >= 100_000.0)
        assertTrue(snap.highBillIds.contains("txn_high_bill"))
        assertTrue(snap.highBillIds.contains("bill_huge"))
        assertTrue(!snap.highBillIds.contains("txn_regular_bill"))
        assertTrue(!snap.highBillIds.contains("bill_small"))
    }
}

