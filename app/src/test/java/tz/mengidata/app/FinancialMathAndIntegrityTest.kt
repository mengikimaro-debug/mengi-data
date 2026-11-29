package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BillsComparisonEngine
import tz.mengidata.app.data.accounting.BusinessHealthEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.FinancialMathEngine
import tz.mengidata.app.data.accounting.PartyDirectoryEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.export.ColorReportExporter
import tz.mengidata.app.data.pdf.FinancialStatementPdfGenerator
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter

class FinancialMathAndIntegrityTest {

    @Test
    fun bigDecimalArithmeticEliminatesFloatingPointDrift() {
        assertEquals(0.30, FinancialMathEngine.addMoney(0.1, 0.2), 0.0)
        assertEquals(0.10, FinancialMathEngine.subtractMoney(0.3, 0.2), 0.0)
        assertEquals(99.99, FinancialMathEngine.multiplyMoney(3.0, 33.33), 0.0)

        // 1,000 fractional entries of 0.10 MUST equal exactly 100.00 (no IEEE-754 residue)
        val thousandTenths = List(1_000) { 0.10 }
        assertEquals(100.0, FinancialMathEngine.sumMoney(thousandTenths), 0.0)

        // NaN, Infinity, negative values never poison sums
        val poisoned = listOf(10.25, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -500.0, 20.75)
        assertEquals(31.0, FinancialMathEngine.sumMoney(poisoned), 0.0)
    }

    @Test
    fun invoiceBreakdownComputesExactVatDiscountAndClampedBalance() {
        val inv = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_exact",
                number = "MD-2026-001",
                customerName = "Acme Ltd",
                issueDate = "2026-05-01",
                dueDate = "2026-05-15",
                discount = 10.0,
                vatRate = 18.0,
                amountPaid = 50.0,
                state = "issued"
            ),
            items = listOf(
                InvoiceItemEntity(invoiceId = "inv_exact", description = "Item A", qty = 3.0, price = 33.33, position = 0),
                InvoiceItemEntity(invoiceId = "inv_exact", description = "Item B", qty = 1.0, price = 10.01, position = 1)
            )
        )
        // Subtotal = 99.99 + 10.01 = 110.00; discount = 10.00 -> taxable = 100.00; VAT 18% = 18.00; total = 118.00
        assertEquals(110.0, inv.subtotal, 0.0)
        assertEquals(10.0, inv.effectiveDiscount, 0.0)
        assertEquals(18.0, inv.vatAmount, 0.0)
        assertEquals(118.0, inv.total, 0.0)
        assertEquals(68.0, inv.balance, 0.0)
        assertTrue(inv.isPartial)

        // NaN & over-discount / over-payment safety
        val corrupted = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_bad",
                number = "MD-2026-002",
                customerName = "Bad Data",
                issueDate = "2026-05-01",
                dueDate = "2026-05-15",
                discount = Double.NaN,
                vatRate = Double.POSITIVE_INFINITY,
                amountPaid = 999_999.0,
                state = "issued"
            ),
            items = listOf(
                InvoiceItemEntity(invoiceId = "inv_bad", description = "Bad item", qty = Double.NaN, price = Double.POSITIVE_INFINITY, position = 0),
                InvoiceItemEntity(invoiceId = "inv_bad", description = "Good item", qty = 2.0, price = 250.0, position = 1)
            )
        )
        assertEquals(500.0, corrupted.subtotal, 0.0)
        assertEquals(0.0, corrupted.effectiveDiscount, 0.0)
        assertEquals(0.0, corrupted.balance, 0.0)
        assertTrue(corrupted.total.isFinite())
    }

    @Test
    fun savingsAndPendingEntitiesResistCorruptValues() {
        val goal = SavingsGoalEntity(
            id = "svg_1",
            title = "Emergency",
            targetAmount = Double.NaN,
            currentAmount = Double.POSITIVE_INFINITY,
            targetDate = "2026-12-31"
        )
        assertEquals(0f, goal.progressRatio, 0f)
        assertEquals(0, goal.progressPercent)
        assertEquals(0.0, goal.remaining, 0.0)

        val pending = PendingTransactionEntity(
            id = "ptx_1",
            type = "income",
            description = "Client Deposit",
            amount = 100.0,
            paidAmount = Double.NaN
        )
        assertEquals(100.0, pending.safeTotalAmount, 0.0)
        assertEquals(0.0, pending.effectivePaidAmount, 0.0)
        assertEquals(100.0, pending.remainingAmount, 0.0)
        assertEquals(0f, pending.paymentProgressRatio, 0f)
    }

    @Test
    fun chronologicalRunningBalancesStayAccurateWhenDisplayedNewestFirst() {
        val txnsNewestFirst = listOf(
            TransactionEntity(id = "t3", type = "expense", date = "2026-05-03", description = "Fuel", amount = 25.40, createdAt = "2026-05-03T12:00:00Z"),
            TransactionEntity(id = "t2", type = "income", date = "2026-05-02", description = "Sale 2", amount = 50.20, createdAt = "2026-05-02T10:00:00Z"),
            TransactionEntity(id = "t1", type = "income", date = "2026-05-01", description = "Opening", amount = 100.10, createdAt = "2026-05-01T08:00:00Z")
        )
        val map = FinancialMathEngine.computeChronologicalRunningBalances(txnsNewestFirst)
        assertEquals(100.10, map["t1"] ?: -1.0, 0.0)
        assertEquals(150.30, map["t2"] ?: -1.0, 0.0)
        assertEquals(124.90, map["t3"] ?: -1.0, 0.0)

        // CSV displays newest first (t3 on first data row), yet t3 MUST show final balance 124.90, not -25.40!
        val csv = ColorReportExporter.buildTransactionsOnlyCsv(txnsNewestFirst, AppLanguage.EN)
        val lines = csv.trim().lines()
        val t3Row = lines.first { it.contains("Fuel") }
        val t1Row = lines.first { it.contains("Opening") }
        assertTrue("Newest row must display cumulative 124.90", t3Row.contains(",124.90,"))
        assertTrue("Oldest row must display opening 100.10", t1Row.contains(",100.10,"))
    }

    @Test
    fun zeroLossLedgerAuditDetectsAmountDriftAndBuildsDeterministicFingerprint() {
        val txns = listOf(
            TransactionEntity(id = "tx_in", type = "income", date = "2026-05-01", description = "Sales", amount = 500_000.10),
            TransactionEntity(id = "tx_bill", type = "expense", date = "2026-05-02", description = "Rent", amount = 100_000.00, source = "bill", linkedId = "b1"),
            TransactionEntity(id = "tx_nan", type = "expense", date = "2026-05-02", description = "Corrupt", amount = Double.NaN)
        )
        // Paid bill has amount 120,000 while linked txn has 100,000 -> MUST flag drift!
        val driftedBill = BillEntity(
            id = "b1",
            name = "Rent",
            category = "Kodi ya pango",
            payee = "Landlord",
            amount = 120_000.0,
            dueDate = "2026-05-02",
            paid = true,
            paidDate = "2026-05-02",
            linkedTxnId = "tx_bill"
        )
        val audit1 = FinancialMathEngine.auditLedger(
            transactions = txns,
            bills = listOf(driftedBill),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = emptyList()
        )
        val audit2 = FinancialMathEngine.auditLedger(
            transactions = txns,
            bills = listOf(driftedBill),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList(),
            pendingTransactions = emptyList()
        )
        assertEquals(500_000.10, audit1.totalMoneyIn, 0.0)
        assertEquals(100_000.00, audit1.totalMoneyOut, 0.0)
        assertEquals(400_000.10, audit1.verifiedCashBalance, 0.0)
        assertEquals(1, audit1.driftCount)
        assertFalse(audit1.isVerified)
        assertTrue(audit1.integrityFingerprint.startsWith("VL-"))
        assertEquals(19, audit1.integrityFingerprint.length)
        assertEquals(audit1.integrityFingerprint, audit2.integrityFingerprint)
    }

    @Test
    fun allAnalyticsEnginesResistNaNAndMaintainExactCrossEngineIdentities() {
        val today = FormatUtils.todayIso()
        val txns = listOf(
            TransactionEntity(id = "t1", type = "income", date = today, description = "Sale A", party = "Client 1", category = "Mauzo ya bidhaa", amount = 1000.10),
            TransactionEntity(id = "t2", type = "income", date = today, description = "Sale B", party = "Client 1", category = "Mauzo ya bidhaa", amount = 2000.20),
            TransactionEntity(id = "t3", type = "expense", date = today, description = "Food", party = "Market", category = AutoAccountingEngine.HOUSEHOLD_CATEGORY, amount = 300.15, source = AutoAccountingEngine.HOUSEHOLD_SOURCE),
            TransactionEntity(id = "t4", type = "expense", date = today, description = "Save", party = "Vault", category = "Akiba", amount = 200.05, source = "savings"),
            TransactionEntity(id = "t5", type = "expense", date = today, description = "Transport", party = "Fuel", category = "Usafiri", amount = 100.10),
            TransactionEntity(id = "t_bad", type = "expense", date = "invalid-date", description = "Bad", party = "X", category = "Usafiri", amount = Double.NaN)
        )
        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList()
        )
        assertEquals(3000.30, summary.totalMoneyIn, 0.0)
        assertEquals(600.30, summary.totalMoneyOut, 0.0)
        assertEquals(2400.00, summary.verifiedCashBalance, 0.0)
        assertEquals(
            summary.totalMoneyOut,
            FinancialMathEngine.addAllMoney(
                summary.totalDirectExpenses,
                summary.totalBillsPaid,
                summary.totalHouseholdBills,
                summary.totalSavingsDeposited
            ),
            0.0
        )

        val catReport = CategoryAnalyticsEngine.analyze(txns, CategoryAnalyticsEngine.defaultCategories(), PeriodFilter.ALL)
        assertEquals(3000.30, catReport.totalIncome, 0.0)
        assertEquals(600.30, catReport.totalExpense, 0.0)
        assertEquals(2400.00, catReport.netResult, 0.0)

        val health = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = emptyList(),
            bills = emptyList(),
            savingsGoals = emptyList(),
            categoryAnalytics = catReport
        )
        assertTrue(health.score in 0..100)
        assertTrue(health.profitMarginPct.isFinite())

        val parties = PartyDirectoryEngine.buildDirectory(txns, emptyList(), emptyList())
        val client1 = parties.first { it.name == "Client 1" }
        assertEquals(3000.30, client1.totalReceived, 0.0)

        val billsAnalysis = BillsComparisonEngine.analyze(
            bills = listOf(
                BillEntity(id = "b1", name = "Bad Bill", category = "Umeme & maji", payee = "TANESCO", amount = Double.NaN, dueDate = today, paid = false),
                BillEntity(id = "b2", name = "Good Bill", category = "Umeme & maji", payee = "TANESCO", amount = 50_000.25, dueDate = today, paid = false)
            ),
            transactions = txns
        )
        assertEquals(50_100.35, billsAnalysis.personalTotal, 0.0)
        assertEquals(300.15, billsAnalysis.householdTotal, 0.0)

        val pdfSnap = FinancialStatementPdfGenerator.computeSnapshot(
            transactions = txns,
            bills = emptyList(),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            period = PeriodFilter.ALL,
            pendingTransactions = emptyList()
        )
        assertEquals(3000.30, pdfSnap.incomeTotal, 0.0)
        assertEquals(600.30, pdfSnap.totalOutflow, 0.0)
        assertEquals(2400.00, pdfSnap.netBalance, 0.0)
    }

    @Test
    fun formatUtilsRejectsMalformedDatesSafely() {
        val currentMonth = FormatUtils.todayIso().substring(0, 7)
        assertEquals("2026-05", FormatUtils.monthKey("2026-05-19"))
        assertEquals(currentMonth, FormatUtils.monthKey("not-a-date"))
        assertEquals(currentMonth, FormatUtils.monthKey("2026-9"))
        assertFalse(FormatUtils.isOverdue("not-a-date"))
        assertFalse(FormatUtils.isOverdue(""))
        assertFalse(FormatUtils.isDateInPeriod("not-a-date", PeriodFilter.MONTH))
        assertTrue(FormatUtils.isDateInPeriod("2026-05-19", PeriodFilter.ALL))
    }
}
