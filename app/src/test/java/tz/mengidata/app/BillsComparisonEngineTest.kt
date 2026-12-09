package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BillCategoryTab
import tz.mengidata.app.data.accounting.BillsComparisonEngine
import tz.mengidata.app.data.accounting.HigherBillCategory
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils

class BillsComparisonEngineTest {

    @Test
    fun separatesHouseholdAndPersonalAutomatically_withZeroDuplicates() {
        val today = "2026-05-15"
        val yesterday = "2026-05-14"

        val bills = listOf(
            // Paid household bill linked to txn_h1 (must NOT be double-counted)
            BillEntity(
                id = "bill_h1",
                name = "Bili ya Nyumbani",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                payee = "Mama",
                amount = 60_000.0,
                dueDate = today,
                paid = true,
                paidDate = today,
                linkedTxnId = "txn_h1"
            ),
            // Unpaid personal bill
            BillEntity(
                id = "bill_p1",
                name = "LUKU Ofisi",
                category = "Umeme & maji",
                payee = "TANESCO",
                amount = 45_000.0,
                dueDate = today,
                paid = false
            )
        )

        val transactions = listOf(
            // Linked to bill_h1 -> MUST be skipped to avoid duplicate counting
            TransactionEntity(
                id = "txn_h1",
                type = "expense",
                date = today,
                description = "Bili ya Nyumbani",
                party = "Mama",
                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                amount = 60_000.0,
                source = "bill",
                linkedId = "bill_h1"
            ),
            // Unlinked direct household expense on yesterday -> MUST appear in Household tab automatically
            TransactionEntity(
                id = "txn_h2",
                type = "expense",
                date = yesterday,
                description = "Pesa ya home sokoni",
                party = "Nyumbani",
                category = "Bili ya Nyumbani",
                amount = 40_000.0,
                source = AutoAccountingEngine.HOUSEHOLD_SOURCE
            ),
            // Unlinked personal expense today -> MUST appear in Personal tab automatically
            TransactionEntity(
                id = "txn_p2",
                type = "expense",
                date = today,
                description = "Usafiri kazini",
                party = "Bolt",
                category = "Usafiri",
                amount = 25_000.0,
                source = "manual"
            ),
            // Income -> MUST be ignored
            TransactionEntity(
                id = "txn_inc",
                type = "income",
                date = today,
                description = "Mauzo ya duka",
                category = "Mauzo ya bidhaa",
                amount = 500_000.0
            ),
            // Savings deposit -> MUST be ignored
            TransactionEntity(
                id = "txn_sav",
                type = "expense",
                date = today,
                description = "Weka akiba kibubu",
                category = "Akiba",
                amount = 80_000.0,
                source = "savings"
            )
        )

        val summary = BillsComparisonEngine.analyze(
            bills = bills,
            transactions = transactions,
            todayIso = today
        )

        // Household: bill_h1 (60k) + txn_h2 (40k) = 100k (no duplicate from txn_h1!)
        assertEquals(100_000.0, summary.householdTotal, 0.01)
        assertEquals(2, summary.householdCount)
        assertEquals(1, summary.householdAutoCount)

        // Personal: bill_p1 (45k) + txn_p2 (25k) = 70k (income & savings ignored)
        assertEquals(70_000.0, summary.personalTotal, 0.01)
        assertEquals(2, summary.personalCount)
        assertEquals(1, summary.personalAutoCount)

        // Overall higher: Household by 30,000
        assertEquals(HigherBillCategory.HOUSEHOLD, summary.higherOverall)
        assertEquals(30_000.0, summary.overallDifference, 0.01)

        // Today higher: Personal (70k) vs Household (60k) -> Personal higher by 10,000
        assertEquals(60_000.0, summary.householdTodayTotal, 0.01)
        assertEquals(70_000.0, summary.personalTodayTotal, 0.01)
        assertEquals(HigherBillCategory.PERSONAL, summary.higherToday)
        assertEquals(10_000.0, summary.todayDifference, 0.01)

        // Daily averages: Household 100k / 2 days = 50k; Personal 70k / 1 day = 70k
        assertEquals(2, summary.householdDaysCount)
        assertEquals(1, summary.personalDaysCount)
        assertEquals(50_000.0, summary.householdDailyAvg, 0.01)
        assertEquals(70_000.0, summary.personalDailyAvg, 0.01)
    }

    @Test
    fun groupsAutomaticallyPerDayNewestFirst_withCrossCategoryComparisonAndFiltering() {
        val today = "2026-05-20"
        val day2 = "2026-05-19"
        val day3 = "2026-05-17"

        val bills = listOf(
            BillEntity(
                id = "p_old",
                name = "Kodi ya Pango",
                category = "Kodi ya pango",
                amount = 200_000.0,
                dueDate = day3,
                paid = true,
                paidDate = day3
            ),
            BillEntity(
                id = "p_today",
                name = "Mtandao Fiber",
                category = "Mtandao & simu",
                amount = 80_000.0,
                dueDate = today,
                paid = false
            )
        )

        val transactions = listOf(
            TransactionEntity(
                id = "p_day2",
                type = "expense",
                date = day2,
                description = "Chakula mchana",
                category = "Chakula",
                amount = 15_000.0
            ),
            TransactionEntity(
                id = "h_today",
                type = "expense",
                date = today,
                description = "Pesa ya nyumbani",
                category = "Bili ya Nyumbani",
                amount = 30_000.0,
                source = AutoAccountingEngine.HOUSEHOLD_SOURCE
            )
        )

        val summary = BillsComparisonEngine.analyze(
            bills = bills,
            transactions = transactions,
            todayIso = today
        )

        val personalGroups = summary.dailyGroupsFor(BillCategoryTab.PERSONAL)
        assertEquals(listOf(today, day2, day3), personalGroups.map { it.dayIso })

        // Today personal (80k) vs household (30k) -> personal higher by 50k
        val todayGroup = personalGroups.first()
        assertEquals(80_000.0, todayGroup.dayTotal, 0.01)
        assertEquals(30_000.0, todayGroup.otherCategoryDayTotal, 0.01)
        assertTrue(todayGroup.isHigherThanOtherOnDay)
        assertEquals(50_000.0, todayGroup.dayDifference, 0.01)

        // Filter to "auto" -> only day2 transaction remains with recalculated dayTotal
        val autoOnly = BillsComparisonEngine.filterDailyGroups(
            groups = personalGroups,
            filterKey = "auto",
            query = "",
            language = AppLanguage.SW
        )
        assertEquals(1, autoOnly.size)
        assertEquals(day2, autoOnly.first().dayIso)
        assertEquals(15_000.0, autoOnly.first().dayTotal, 0.01)
        assertFalse(autoOnly.first().entries.isEmpty())

        // Filter by search query "fiber" -> only today's Fiber bill remains
        val fiberOnly = BillsComparisonEngine.filterDailyGroups(
            groups = personalGroups,
            filterKey = "all",
            query = "fiber",
            language = AppLanguage.SW
        )
        assertEquals(1, fiberOnly.size)
        assertEquals("Mtandao Fiber", fiberOnly.first().entries.first().title)
    }

    @Test
    fun explicitBillScopeKeepsHouseholdAndPersonalStrictlySeparatedWithRealCategories() {
        val today = "2026-05-22"

        val householdElectricity = BillEntity(
            id = "b_hh_luku",
            name = "LUKU",
            category = "Umeme & maji",
            payee = "TANESCO",
            amount = 55_000.0,
            dueDate = today,
            paid = true,
            paidDate = today,
            billScope = AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD
        )
        val householdRent = BillEntity(
            id = "b_hh_rent",
            name = "Kodi ya Nyumba",
            category = "Kodi ya pango",
            payee = "Mwenye Nyumba",
            amount = 350_000.0,
            dueDate = today,
            paid = false,
            billScope = AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD
        )
        val personalWithHomeKeyword = BillEntity(
            id = "b_pers_home_office",
            name = "Home Office Internet",
            category = "Mtandao & simu",
            payee = "TTCL",
            amount = 75_000.0,
            dueDate = today,
            paid = false,
            billScope = AutoAccountingEngine.BILL_SCOPE_PERSONAL
        )

        assertTrue(AutoAccountingEngine.isHouseholdBill(householdElectricity))
        assertTrue(AutoAccountingEngine.isHouseholdBill(householdRent))
        assertFalse(AutoAccountingEngine.isHouseholdBill(personalWithHomeKeyword))

        val summary = BillsComparisonEngine.analyze(
            bills = listOf(householdElectricity, householdRent, personalWithHomeKeyword),
            transactions = emptyList(),
            todayIso = today
        )

        val householdEntries = summary.dailyGroupsFor(BillCategoryTab.HOUSEHOLD).flatMap { it.entries }
        val personalEntries = summary.dailyGroupsFor(BillCategoryTab.PERSONAL).flatMap { it.entries }

        assertEquals(2, householdEntries.size)
        assertEquals(405_000.0, summary.householdTotal, 0.01)
        assertTrue(householdEntries.any { it.title == "LUKU" && it.category == "Umeme & maji" })
        assertTrue(householdEntries.any { it.title == "Kodi ya Nyumba" && it.category == "Kodi ya pango" })

        assertEquals(1, personalEntries.size)
        assertEquals(75_000.0, summary.personalTotal, 0.01)
        assertEquals("Home Office Internet", personalEntries.first().title)
        assertEquals("Mtandao & simu", personalEntries.first().category)

        // Ensure Personal bill category list never contains Household Bill, and Household list has full real categories
        assertFalse(FormatUtils.personalBillCategories.any {
            it.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                it.equals("Bili ya Nyumbani", ignoreCase = true)
        })
        assertTrue(FormatUtils.householdBillCategories.containsAll(
            listOf("Umeme & maji", "Maji", "Kodi ya pango", "Chakula", "Ulinzi & usafi")
        ))
    }

    @Test
    fun eachMonthStandsIndependently_neverMixesLastMonthBillsWithCurrentMonth() {
        val today = "2026-12-08"

        val bills = listOf(
            // November (last month) Household & Personal bills
            BillEntity(
                id = "b_nov_hh",
                name = "Kodi Novemba",
                category = "Kodi ya pango",
                amount = 300_000.0,
                dueDate = "2026-11-05",
                paid = true,
                paidDate = "2026-11-05",
                billScope = AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD
            ),
            BillEntity(
                id = "b_nov_ps",
                name = "Mtandao Novemba",
                category = "Mtandao & simu",
                amount = 50_000.0,
                dueDate = "2026-11-20",
                paid = false,
                billScope = AutoAccountingEngine.BILL_SCOPE_PERSONAL
            ),
            // December (this month) Household & Personal bills
            BillEntity(
                id = "b_dec_hh",
                name = "LUKU Desemba",
                category = "Umeme & maji",
                amount = 75_000.0,
                dueDate = "2026-12-08",
                paid = false,
                billScope = AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD
            )
        )
        val transactions = listOf(
            // Unlinked November expense -> must stay in November ONLY
            TransactionEntity(
                id = "tx_nov_exp",
                type = "expense",
                date = "2026-11-18",
                description = "Usafiri Novemba",
                category = "Usafiri",
                amount = 40_000.0
            ),
            // Unlinked December expense -> must stay in December ONLY
            TransactionEntity(
                id = "tx_dec_exp",
                type = "expense",
                date = "2026-12-06",
                description = "Chakula Desemba",
                category = "Chakula",
                amount = 20_000.0
            )
        )

        // 1. Current month (2026-12) MUST NOT include ANY November bills or expenses
        val dec = BillsComparisonEngine.analyze(
            bills = bills,
            transactions = transactions,
            todayIso = today,
            monthKey = "2026-12"
        )
        assertEquals("2026-12", dec.activeMonthKey)
        assertEquals(75_000.0, dec.householdTotal, 0.01)
        assertEquals(1, dec.householdCount)
        assertEquals(20_000.0, dec.personalTotal, 0.01)
        assertEquals(1, dec.personalCount)
        assertEquals(1, dec.dueNowCount) // Only December's unpaid due bill, NOT November's!

        // 2. Previous month (2026-11) stands completely on its own
        val nov = BillsComparisonEngine.analyze(
            bills = bills,
            transactions = transactions,
            todayIso = today,
            monthKey = "2026-11"
        )
        assertEquals("2026-11", nov.activeMonthKey)
        assertEquals(300_000.0, nov.householdTotal, 0.01)
        assertEquals(1, nov.householdCount)
        assertEquals(90_000.0, nov.personalTotal, 0.01) // 50k bill + 40k Nov expense
        assertEquals(2, nov.personalCount)
        assertEquals(1, nov.dueNowCount)

        // 3. Available months list exposes both months independently in newest-first order
        assertEquals(listOf("2026-12", "2026-11"), dec.availableMonths.map { it.monthKey })
        assertEquals(95_000.0, dec.availableMonths[0].combinedTotal, 0.01)
        assertEquals(390_000.0, dec.availableMonths[1].combinedTotal, 0.01)
    }

    @Test
    fun explicitPersonalBillAndEditedAutoExpenseAreNeverForcedIntoHousehold() {
        val today = "2026-12-09"

        // 1. Personal Bill with household-sounding name & payee MUST stay strictly Personal
        val personalBillWithHomeWords = BillEntity(
            id = "b_pers_override",
            name = "LUKU Nyumbani Ofisi",
            category = "Umeme & maji",
            payee = "Mama Nyumbani",
            amount = 65_000.0,
            dueDate = today,
            paid = true,
            paidDate = today,
            linkedTxnId = "txn_b_pers_override",
            billScope = AutoAccountingEngine.BILL_SCOPE_PERSONAL
        )
        val linkedPersonalBillTxn = TransactionEntity(
            id = "txn_b_pers_override",
            type = "expense",
            date = today,
            description = "Malipo: LUKU Nyumbani Ofisi",
            party = "Mama Nyumbani",
            category = "Umeme & maji",
            amount = 65_000.0,
            source = "bill",
            linkedId = "b_pers_override"
        )
        assertFalse(AutoAccountingEngine.isHouseholdBill(personalBillWithHomeWords))
        assertFalse(AutoAccountingEngine.isHouseholdTransaction(linkedPersonalBillTxn))

        // 2. AutoExpense moved from Household -> Personal via PERSONAL_EXPENSE_SOURCE MUST stay Personal
        //    even if description/party still contain "Nyumbani" / "Home" / "Mama"
        val autoMovedToPersonal = TransactionEntity(
            id = "txn_auto_personal",
            type = "expense",
            date = today,
            description = "Pesa ya home & maji",
            party = "Mama",
            category = "Umeme & maji",
            amount = 35_000.0,
            source = AutoAccountingEngine.PERSONAL_EXPENSE_SOURCE
        )
        assertFalse(AutoAccountingEngine.isHouseholdTransaction(autoMovedToPersonal))

        // 3. AutoExpense moved to Household via HOUSEHOLD_SOURCE MUST stay Household
        val autoMovedToHousehold = TransactionEntity(
            id = "txn_auto_household",
            type = "expense",
            date = today,
            description = "Usafiri wa soko",
            party = "Dereva",
            category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
            amount = 20_000.0,
            source = AutoAccountingEngine.HOUSEHOLD_SOURCE
        )
        assertTrue(AutoAccountingEngine.isHouseholdTransaction(autoMovedToHousehold))

        val summary = BillsComparisonEngine.analyze(
            bills = listOf(personalBillWithHomeWords),
            transactions = listOf(linkedPersonalBillTxn, autoMovedToPersonal, autoMovedToHousehold),
            todayIso = today,
            monthKey = "2026-12"
        )

        // Personal has 65k bill + 35k edited auto expense = 100k (linkedPersonalBillTxn NOT double-counted)
        assertEquals(100_000.0, summary.personalTotal, 0.01)
        assertEquals(2, summary.personalCount)
        assertEquals(1, summary.personalAutoCount)

        // Household has ONLY the 20k household auto expense
        assertEquals(20_000.0, summary.householdTotal, 0.01)
        assertEquals(1, summary.householdCount)
        assertEquals(1, summary.householdAutoCount)

        // Verify zero-loss accounting stays 100% consistent (totalMoneyOut = 120k, household = 20k, bills = 65k, direct = 35k)
        val zeroLoss = AutoAccountingEngine.computeZeroLossSummary(
            transactions = listOf(linkedPersonalBillTxn, autoMovedToPersonal, autoMovedToHousehold),
            bills = listOf(personalBillWithHomeWords),
            invoices = emptyList(),
            savingsGoals = emptyList(),
            savingsLogs = emptyList()
        )
        assertEquals(20_000.0, zeroLoss.totalHouseholdBills, 0.01)
        assertEquals(65_000.0, zeroLoss.totalBillsPaid, 0.01)
        assertEquals(35_000.0, zeroLoss.totalDirectExpenses, 0.01)
        assertEquals(120_000.0, zeroLoss.totalMoneyOut, 0.01)
    }
}

