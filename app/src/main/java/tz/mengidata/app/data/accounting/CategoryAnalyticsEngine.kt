package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import kotlin.math.max

data class CategoryBreakdownItem(
    val categoryName: String,
    val type: String, // "income" | "expense"
    val iconKey: String,
    val colorHex: String,
    val totalAmount: Double,
    val transactionCount: Int,
    val sharePercent: Float, // 0f..100f
    val monthlyBudget: Double = 0.0
) {
    val budgetRatio: Float
        get() {
            val safeBudget = FinancialMathEngine.safeMoney(monthlyBudget)
            if (safeBudget <= 0.0) return 0f
            val r = FinancialMathEngine.divideMoney(FinancialMathEngine.safeMoney(totalAmount), safeBudget)
            return if (r.isFinite() && r >= 0.0) r.toFloat() else 0f
        }

    val isOverBudget: Boolean
        get() {
            val safeBudget = FinancialMathEngine.safeMoney(monthlyBudget)
            return safeBudget > 0.0 && FinancialMathEngine.safeMoney(totalAmount) > safeBudget
        }
}

data class CategoryAnalyticsReport(
    val period: PeriodFilter = PeriodFilter.MONTH,
    val incomeBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val expenseBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val totalPersonalExpense: Double = 0.0,
    val totalHouseholdBills: Double = 0.0,
    val totalSavingsOutflow: Double = 0.0,
    val totalTransactionsAnalyzed: Int = 0
) {
    val topIncomeCategory: CategoryBreakdownItem? get() = incomeBreakdown.firstOrNull()
    val topExpenseCategory: CategoryBreakdownItem? get() = expenseBreakdown.firstOrNull()
    val netResult: Double get() = FinancialMathEngine.subtractMoney(totalIncome, totalExpense)
}

object CategoryAnalyticsEngine {

    /**
     * Calm, matte, non-glare color swatches for user-created business categories (Zero-Green palette).
     */
    val paletteHexOptions: List<String> = listOf(
        "#2C4C70", // Matte Royal Slate-Blue
        "#334B63", // Matte Slate Navy
        "#4E5975", // Matte Slate Indigo
        "#3F6570", // Matte Muted Fjord Blue
        "#7D5D3B", // Matte Warm Bronze-Sand
        "#5D526E", // Matte Indigo-Plum
        "#4A5563", // Matte Charcoal Slate
        "#4C6378", // Matte Steel Blue
        "#253447", // Matte Deep Indigo-Navy
        "#6B4E57", // Matte Rosewood
        "#6E563B", // Matte Warm Ochre
        "#3E5A7A"  // Matte Ocean Slate
    )

    val legacyGreenHexCodes: Set<String> = setOf(
        "#346352",
        "#2F6B5F",
        "#5C6643",
        "#10B981",
        "#059669",
        "#047857",
        "#16A34A",
        "#15803D",
        "#1B4B3E",
        "#205C4B",
        "#2B5B49",
        "#0D2818"
    )

    val iconKeyOptions: List<String> = listOf(
        // Commerce, Sales & Retail
        "store",
        "cart",
        "shop_bag",
        "inventory",
        "qr",
        "sell",
        "loyalty",
        "pos",
        // Finance, Banking, Mobile Money & Tax
        "payments",
        "bank",
        "card",
        "wallet",
        "savings",
        "monetization",
        "receipt",
        "trend",
        "analytics",
        "percent",
        "currency",
        // Work, Services & Office
        "work",
        "handshake",
        "people",
        "person",
        "badge",
        "laptop",
        "print",
        "calendar",
        "description",
        "gavel",
        // Home, Property & Utilities
        "home",
        "apartment",
        "bolt",
        "water",
        "wifi",
        "phone",
        "solar",
        "fire",
        "cleaning",
        "yard",
        "chair",
        // Transport, Auto & Logistics
        "truck",
        "car",
        "bike",
        "bus",
        "flight",
        "fuel",
        "route",
        // Food, Cafe & Hospitality
        "food",
        "coffee",
        "bakery",
        "grocery",
        "hotel",
        "celebration",
        // Health, Care & Fashion
        "medical",
        "pharmacy",
        "fitness",
        "spa",
        "checkroom",
        "child",
        // Industry, Construction, Farming & Livestock
        "build",
        "handyman",
        "engineering",
        "factory",
        "agriculture",
        "eco",
        "pets",
        // Education, Media, Marketing & Security
        "school",
        "book",
        "campaign",
        "camera",
        "music",
        "tv",
        "sports",
        "shield",
        "lock",
        "gift",
        "charity",
        "star",
        "tag"
    )

    fun defaultCategories(today: String = FormatUtils.todayIso()): List<TransactionCategoryEntity> = listOf(
        // Income categories (complete restored business, service, salary, rental & investment catalog)
        TransactionCategoryEntity("cat_inc_sales", "Mauzo ya bidhaa", "income", "store", "#2C4C70", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_services", "Huduma", "income", "work", "#334B63", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_invoices", "Malipo ya ankara", "income", "receipt", "#3F6570", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_consulting", "Ushauri", "income", "handshake", "#4E5975", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_commission", "Kamisheni", "income", "trend", "#7D5D3B", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_rent_in", "Pango & kodi", "income", "home", "#5D526E", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_salary", "Mshahara & posho", "income", "payments", "#2C4C70", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_dividend", "Riba & gawio", "income", "analytics", "#3E5A7A", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_agri", "Mazao & mifugo", "income", "agriculture", "#6E563B", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_transport_in", "Usafirishaji & mizigo", "income", "truck", "#4C6378", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_grants", "Ruzuku & michango", "income", "charity", "#5D526E", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_refunds", "Marejesho", "income", "payments", "#3F6570", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_gifts", "Zawadi & bonasi", "income", "gift", "#6B4E57", 0.0, true, today),
        TransactionCategoryEntity("cat_inc_other", "Mapato mengine", "income", "tag", "#4C6378", 0.0, true, today),

        // Expense & Bill categories (complete restored business, legacy, bill, household & personal catalog)
        TransactionCategoryEntity("cat_exp_stock", "Manunuzi ya bidhaa", "expense", "inventory", "#334B63", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_stock_legacy", "Manunuzi / stock", "expense", "cart", "#2C4C70", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_rent", "Kodi ya pango", "expense", "home", "#5D526E", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_utilities", "Umeme & maji", "expense", "bolt", "#7D5D3B", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_water", "Maji", "expense", "water", "#3F6570", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_internet", "Mtandao & simu", "expense", "wifi", "#3F6570", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_internet_legacy", "Internet & simu", "expense", "phone", "#3E5A7A", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_payroll", "Mishahara", "expense", "people", "#4E5975", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_transport", "Usafiri", "expense", "truck", "#4C6378", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_fuel", "Mafuta & usafiri", "expense", "fuel", "#6E563B", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_food", "Chakula", "expense", "food", "#7D5D3B", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_maintenance", "Matengenezo", "expense", "build", "#4A5563", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_repairs_legacy", "Ukarabati & vifaa", "expense", "handyman", "#4A5563", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_marketing", "Masoko & matangazo", "expense", "campaign", "#4E5975", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_tax", "Kodi & vibali", "expense", "bank", "#5D526E", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_licenses_legacy", "Kodi & leseni", "expense", "gavel", "#5D526E", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_security", "Ulinzi & usafi", "expense", "shield", "#253447", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_cleaning", "Usafi & mazingira", "expense", "cleaning", "#3F6570", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_health", "Afya & bima", "expense", "medical", "#3F6570", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_loans", "Mkopo & marejesho", "expense", "payments", "#5D526E", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_office", "Vifaa vya ofisi", "expense", "laptop", "#334B63", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_education", "Elimu & mafunzo", "expense", "school", "#3E5A7A", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_construction", "Ujenzi & vifaa", "expense", "engineering", "#6E563B", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_agriculture", "Kilimo & mifugo", "expense", "agriculture", "#7D5D3B", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_fashion", "Mavazi & saluni", "expense", "checkroom", "#6B4E57", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_travel", "Safari & malazi", "expense", "flight", "#3E5A7A", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_charity", "Michango & sadaka", "expense", "charity", "#6B4E57", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_bank_fees", "Makato ya benki & simu", "expense", "card", "#4A5563", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_bills", "Bili Zangu", "expense", "receipt", "#7D5D3B", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_household", "Bili ya Nyumbani", "expense", "home", "#3F6570", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_savings", "Akiba", "expense", "savings", "#4E5975", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_other_legacy", "Matumizi mengine", "expense", "tag", "#4A5563", 0.0, true, today),
        TransactionCategoryEntity("cat_exp_other", "Mengineyo", "expense", "tag", "#4A5563", 0.0, true, today)
    )

    fun analyze(
        transactions: List<TransactionEntity>,
        categories: List<TransactionCategoryEntity>,
        period: PeriodFilter = PeriodFilter.ALL,
        selectedPastMonthKey: String? = null
    ): CategoryAnalyticsReport {
        val inPeriod = transactions.filter {
            !AutoAccountingEngine.isWalletTransfer(it) &&
                FormatUtils.isDateInPeriod(it.date, period, selectedPastMonthKey)
        }
        val categoryLookup = categories.associateBy { "${it.type}:${it.name.trim().lowercase()}" }

        val incomeTxns = inPeriod.filter { it.isIncome }
        val allExpenseTxns = inPeriod.filter { !it.isIncome }
        val householdTxns = allExpenseTxns.filter { AutoAccountingEngine.isHouseholdTransaction(it) }
        val savingsTxns = allExpenseTxns.filter { AutoAccountingEngine.isSavingsTransaction(it) }
        val personalExpenseTxns = allExpenseTxns.filter {
            !AutoAccountingEngine.isHouseholdTransaction(it) && !AutoAccountingEngine.isSavingsTransaction(it)
        }

        val totalIncome = FinancialMathEngine.sumMoneyOf(incomeTxns) { it.amount }
        val totalPersonalExpense = FinancialMathEngine.sumMoneyOf(personalExpenseTxns) { it.amount }
        val totalHouseholdBills = FinancialMathEngine.sumMoneyOf(householdTxns) { it.amount }
        val totalSavingsOutflow = FinancialMathEngine.sumMoneyOf(savingsTxns) { it.amount }
        val totalExpense = FinancialMathEngine.addAllMoney(totalPersonalExpense, totalHouseholdBills, totalSavingsOutflow)

        val incomeBreakdown = buildBreakdown(
            txns = incomeTxns,
            type = "income",
            total = totalIncome,
            fallbackName = "Mapato mengine",
            fallbackColor = "#2C4C70",
            lookup = categoryLookup
        )

        val expenseBreakdown = buildBreakdown(
            txns = allExpenseTxns,
            type = "expense",
            total = totalExpense,
            fallbackName = "Matumizi mengine",
            fallbackColor = "#5E4D82",
            lookup = categoryLookup
        )

        return CategoryAnalyticsReport(
            period = period,
            incomeBreakdown = incomeBreakdown,
            expenseBreakdown = expenseBreakdown,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            totalPersonalExpense = totalPersonalExpense,
            totalHouseholdBills = totalHouseholdBills,
            totalSavingsOutflow = totalSavingsOutflow,
            totalTransactionsAnalyzed = inPeriod.size
        )
    }

    private fun buildBreakdown(
        txns: List<TransactionEntity>,
        type: String,
        total: Double,
        fallbackName: String,
        fallbackColor: String,
        lookup: Map<String, TransactionCategoryEntity>
    ): List<CategoryBreakdownItem> {
        if (txns.isEmpty()) return emptyList()

        return txns
            .groupBy { txn ->
                when {
                    type == "expense" && AutoAccountingEngine.isHouseholdTransaction(txn) -> AutoAccountingEngine.HOUSEHOLD_CATEGORY
                    type == "expense" && AutoAccountingEngine.isSavingsTransaction(txn) -> "Akiba"
                    else -> txn.category.trim().ifBlank { fallbackName }
                }
            }
            .map { (catName, group) ->
                val isHousehold = catName.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true)
                val isSavings = catName.equals("Akiba", ignoreCase = true)
                val meta = lookup["$type:${catName.lowercase()}"]
                val sum = FinancialMathEngine.sumMoneyOf(group) { it.amount }
                val share = FinancialMathEngine.percentageOf(sum, total, clamp0To100 = true).toFloat()
                CategoryBreakdownItem(
                    categoryName = catName,
                    type = type,
                    iconKey = when {
                        isHousehold -> "home"
                        isSavings -> "savings"
                        else -> meta?.iconKey ?: "tag"
                    },
                    colorHex = when {
                        isHousehold -> "#3F6570"
                        isSavings -> "#4E5975"
                        else -> meta?.colorHex ?: fallbackColor
                    },
                    totalAmount = sum,
                    transactionCount = group.size,
                    sharePercent = share,
                    monthlyBudget = FinancialMathEngine.safeMoney(meta?.monthlyBudget ?: 0.0)
                )
            }
            .sortedByDescending { it.totalAmount }
    }
}
