package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.BusinessDataDomain
import tz.mengidata.app.data.accounting.BusinessHealthEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.HealthGrade
import tz.mengidata.app.data.accounting.MoneyLeakType
import tz.mengidata.app.data.accounting.PartyDirectoryEngine
import tz.mengidata.app.data.accounting.PartyRole
import tz.mengidata.app.data.accounting.WalletSnapshot
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.prefs.PinSecurityHelper
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.PeriodFilter

class SystemUpgradeEngineTest {

    @Test
    fun pinSecurityHelper_hashesAndVerifiesWithSalt() {
        assertTrue(PinSecurityHelper.isValidPin("2580"))
        assertFalse(PinSecurityHelper.isValidPin("123"))
        assertFalse(PinSecurityHelper.isValidPin("12a4"))

        val salt1 = PinSecurityHelper.generateSalt()
        val salt2 = PinSecurityHelper.generateSalt()
        assertNotEquals(salt1, salt2)

        val hash1 = PinSecurityHelper.hashPin("2580", salt1)
        val hash2 = PinSecurityHelper.hashPin("2580", salt2)
        assertNotEquals(hash1, hash2)
        assertTrue(PinSecurityHelper.verifyPin("2580", salt1, hash1))
        assertFalse(PinSecurityHelper.verifyPin("0000", salt1, hash1))
    }

    @Test
    fun businessHealthEngine_computesStrongScoreAndGrowthInsight() {
        val today = "2026-11-20"
        val txns = listOf(
            TransactionEntity(id = "t1", type = "income", date = "2026-11-10", description = "Mauzo", party = "Tumaini", category = "Mauzo ya bidhaa", amount = 2_000_000.0),
            TransactionEntity(id = "t2", type = "expense", date = "2026-11-12", description = "Stock", party = "Kariakoo", category = "Manunuzi / stock", amount = 500_000.0),
            TransactionEntity(id = "t3", type = "income", date = "2026-10-10", description = "Mauzo Oct", party = "Tumaini", category = "Mauzo ya bidhaa", amount = 1_000_000.0)
        )
        val goals = listOf(
            SavingsGoalEntity(id = "g1", title = "Dharura", targetAmount = 2_000_000.0, currentAmount = 1_600_000.0)
        )
        val catReport = CategoryAnalyticsEngine.analyze(txns, CategoryAnalyticsEngine.defaultCategories(), PeriodFilter.ALL)

        val report = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = emptyList(),
            bills = emptyList(),
            savingsGoals = goals,
            categoryAnalytics = catReport,
            currency = "TZS",
            todayIso = today
        )

        assertTrue("Expected high score >= 80, got ${report.score}", report.score >= 80)
        assertEquals(HealthGrade.EXCELLENT, report.grade)
        assertTrue(report.profitMarginPct > 70.0)
        assertNotNull(report.incomeMoMDeltaPct)
        assertEquals(100.0, report.incomeMoMDeltaPct!!, 0.01)
        assertTrue(report.insights.any { it.id == "income_growth" })
    }

    @Test
    fun partyDirectoryEngine_aggregatesCustomersVendorsAndReceivables() {
        val txns = listOf(
            TransactionEntity(id = "t1", type = "income", date = "2026-11-05", description = "POS", party = "Tumaini Stores", category = "Mauzo ya bidhaa", amount = 800_000.0),
            TransactionEntity(id = "t2", type = "expense", date = "2026-11-06", description = "Umeme", party = "TANESCO", category = "Umeme & maji", amount = 120_000.0)
        )
        val inv = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv1",
                number = "MD-2026-001",
                customerName = "Tumaini Stores",
                customerPhone = "+255754000111",
                issueDate = "2026-11-08",
                dueDate = "2026-11-22",
                state = "issued",
                amountPaid = 300_000.0
            ),
            items = listOf(
                InvoiceItemEntity(invoiceId = "inv1", description = "Mfumo", qty = 1.0, price = 1_000_000.0)
            )
        )
        val bill = BillEntity(
            id = "b1",
            name = "LUKU",
            payee = "TANESCO",
            amount = 85_000.0,
            dueDate = "2026-11-25",
            paid = false
        )

        val parties = PartyDirectoryEngine.buildDirectory(txns, listOf(inv), listOf(bill))
        assertEquals(2, parties.size)

        val tumaini = parties.first { it.name == "Tumaini Stores" }
        assertEquals(PartyRole.CUSTOMER, tumaini.role)
        assertEquals("+255754000111", tumaini.phone)
        assertEquals(800_000.0, tumaini.totalReceived, 0.01)
        assertEquals(700_000.0, tumaini.unpaidReceivables, 0.01)

        val tanesco = parties.first { it.name == "TANESCO" }
        assertEquals(PartyRole.VENDOR, tanesco.role)
        assertEquals(120_000.0, tanesco.totalPaidOut, 0.01)
        assertEquals(85_000.0, tanesco.unpaidBills, 0.01)
    }

    @Test
    fun businessHealthEngine_detectsTopConsumersLeaksAndActionPlan() {
        val today = "2026-12-20"
        val txns = listOf(
            TransactionEntity(id = "in1", type = "income", date = "2026-12-01", description = "Mauzo", party = "Wateja", category = "Mauzo ya bidhaa", amount = 1_000_000.0),
            TransactionEntity(id = "e1", type = "expense", date = "2026-12-03", description = "Stock", party = "Kariakoo", category = "Manunuzi / stock", amount = 600_000.0),
            TransactionEntity(id = "fee1", type = "expense", date = "2026-12-04", description = "Makato M-Pesa", party = "M-Pesa", category = "Makato ya mitandao", source = "network_fee", amount = 45_000.0),
            TransactionEntity(id = "blind1", type = "expense", date = "2026-12-05", description = "xx", party = "", category = "General", source = "manual", amount = 150_000.0),
            TransactionEntity(id = "m1", type = "expense", date = "2026-12-06", description = "Chai", party = "Duka", category = "Matumizi ya ofisi", amount = 8_000.0),
            TransactionEntity(id = "m2", type = "expense", date = "2026-12-07", description = "Bando", party = "Vodacom", category = "Intaneti & simu", amount = 10_000.0),
            TransactionEntity(id = "m3", type = "expense", date = "2026-12-08", description = "Usafiri mfupi", party = "Bodaboda", category = "Usafiri", amount = 12_000.0)
        )
        val catReport = CategoryAnalyticsEngine.analyze(txns, CategoryAnalyticsEngine.defaultCategories(), PeriodFilter.ALL)

        val report = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = emptyList(),
            bills = emptyList(),
            savingsGoals = emptyList(),
            categoryAnalytics = catReport,
            currency = "TZS",
            todayIso = today
        )

        val diag = report.diagnostics
        assertTrue(diag.hasData)
        assertEquals("Manunuzi ya bidhaa", diag.topCategoryNameSw)
        assertEquals("Stock & Inventory", diag.topCategoryNameEn)
        assertEquals(600_000.0, diag.topCategoryAmount, 0.01)
        assertTrue(diag.leaks.any { it.leakType == MoneyLeakType.NETWORK_FEES })
        assertTrue(diag.leaks.any { it.leakType == MoneyLeakType.UNCATEGORIZED_OR_BLIND })
        assertTrue(diag.leaks.any { it.leakType == MoneyLeakType.MICRO_DRIPS })
        assertTrue(diag.estimatedLeakTotal >= 195_000.0)
        assertTrue(diag.potentialRecoverableAmount > 0.0)
        assertTrue(diag.actionPlan.isNotEmpty())
        assertTrue(diag.actionPlan.any { it.id == "act_trim_top_cat" })
        assertTrue(diag.actionPlan.any { it.id == "act_cut_fees" })
        val trimDirective = diag.actionPlan.first { it.id == "act_trim_top_cat" }
        assertTrue(trimDirective.issueTag(AppLanguage.SW).startsWith("Shida:"))
        assertTrue(trimDirective.cutTargetTag(AppLanguage.SW).startsWith("Punguza:"))
        assertTrue(trimDirective.bulletPoints(AppLanguage.SW).size >= 2)
        assertTrue(trimDirective.issueTag(AppLanguage.EN).startsWith("Issue:"))
        assertTrue(trimDirective.cutTargetTag(AppLanguage.EN).startsWith("Cut:"))
        assertTrue(trimDirective.bulletPoints(AppLanguage.EN).size >= 2)

        val spendAudit = diag.moduleAudits.first { it.domain == BusinessDataDomain.SPENDING_LEAKS }
        assertTrue(spendAudit.issueTag(AppLanguage.SW).isNotBlank())
        assertTrue(spendAudit.cutTargetTag(AppLanguage.SW).isNotBlank())
        assertTrue(spendAudit.advicePoints(AppLanguage.SW).size >= 2)
        assertTrue(spendAudit.advicePoints(AppLanguage.EN).size >= 2)
        assertEquals(6, diag.moduleAudits.size)
        assertTrue(diag.topIncomeSources.isNotEmpty())
    }

    @Test
    fun businessHealthEngine_auditsAllSixDataDomainsAcrossApp() {
        val today = "2026-12-20"
        val txns = listOf(
            TransactionEntity(id = "in1", type = "income", date = "2026-12-02", description = "Mauzo", party = "Zainab Ltd", category = "Mauzo ya bidhaa", amount = 1_500_000.0),
            TransactionEntity(id = "ex1", type = "expense", date = "2026-12-05", description = "Mzigo", party = "Supplier", category = "Manunuzi / stock", amount = 450_000.0)
        )
        val draftInv = InvoiceWithItems(
            invoice = InvoiceEntity(id = "inv_d", number = "MD-99", customerName = "Mteja B", issueDate = "2026-12-10", state = "draft"),
            items = listOf(InvoiceItemEntity(invoiceId = "inv_d", description = "Huduma", qty = 1.0, price = 350_000.0))
        )
        val unpaidBill = BillEntity(id = "b_u", name = "Pango", payee = "Mwenye Nyumba", amount = 200_000.0, dueDate = "2026-12-28", paid = false)
        val goal = SavingsGoalEntity(id = "sg1", title = "Mtaji", targetAmount = 1_000_000.0, currentAmount = 250_000.0)
        val catReport = CategoryAnalyticsEngine.analyze(txns, CategoryAnalyticsEngine.defaultCategories(), PeriodFilter.ALL)

        val report = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = listOf(draftInv),
            bills = listOf(unpaidBill),
            savingsGoals = listOf(goal),
            categoryAnalytics = catReport,
            currency = "TZS",
            todayIso = today,
            walletSnapshot = WalletSnapshot(totalBalance = 1_050_000.0),
            pendingAlertsCount = 2,
            autoPhoneBackupEnabled = false,
            pinOrBiometricEnabled = false
        )

        val diag = report.diagnostics
        assertEquals(6, diag.moduleAudits.size)
        assertEquals(BusinessDataDomain.values().toSet(), diag.moduleAudits.map { it.domain }.toSet())
        assertEquals(1, diag.draftInvoicesCount)
        assertEquals(350_000.0, diag.draftInvoicesTotal, 0.01)
        assertEquals(2, diag.pendingAlertsCount)
        assertTrue(diag.actionPlan.any { it.id == "act_issue_draft_invoices" })
        assertTrue(diag.actionPlan.any { it.id == "act_confirm_sms_alerts" })
        assertTrue(diag.actionPlan.any { it.id == "act_harden_security_backup" })
        assertTrue(diag.actionPlan.all {
            it.issueTag(AppLanguage.SW).isNotBlank() &&
                it.cutTargetTag(AppLanguage.SW).isNotBlank() &&
                it.bulletPoints(AppLanguage.SW).isNotEmpty()
        })
        assertTrue(diag.moduleAudits.all {
            it.advicePoints(AppLanguage.SW).isNotEmpty() &&
                it.advicePoints(AppLanguage.EN).isNotEmpty()
        })

        val overdueReport = BusinessHealthEngine.evaluate(
            transactions = txns,
            invoices = emptyList(),
            bills = listOf(
                BillEntity(id = "b_ov", name = "Umeme", payee = "TANESCO", amount = 120_000.0, dueDate = "2026-12-01", paid = false)
            ),
            savingsGoals = emptyList(),
            categoryAnalytics = catReport,
            currency = "TZS",
            todayIso = today
        )
        assertTrue(overdueReport.diagnostics.leaks.any { it.leakType == MoneyLeakType.OVERDUE_OBLIGATIONS })
    }
}
