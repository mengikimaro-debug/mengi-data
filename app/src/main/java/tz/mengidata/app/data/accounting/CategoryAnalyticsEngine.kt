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

    data class ColorSwatchSpec(
        val hex: String,
        val labelSw: String,
        val labelEn: String
    )

    /**
     * Expanded catalog of 48 distinct, rich color swatches covering every shade family
     * (Navy, Royal Blue, Sapphire, Cyan, Indigo, Violet, Plum, Magenta, Rose, Crimson,
     * Coral, Terracotta, Amber, Gold, Bronze, Caramel, Copper, Mocha, Graphite, Slate, Obsidian).
     */
    val colorSwatchCatalog: List<ColorSwatchSpec> = listOf(
        // Royal & Navy Blues
        ColorSwatchSpec("#2C4C70", "Bluu ya Kifalme", "Royal Slate Blue"),
        ColorSwatchSpec("#1E3A5F", "Bluu ya Bahari Kuu", "Deep Navy Blue"),
        ColorSwatchSpec("#1D4ED8", "Bluu Ng'avu", "Cobalt Blue"),
        ColorSwatchSpec("#2563EB", "Bluu ya Anga", "Sapphire Blue"),
        ColorSwatchSpec("#334B63", "Bluu ya Kijivu", "Slate Navy"),
        ColorSwatchSpec("#3E5A7A", "Bluu ya Mawimbi", "Ocean Slate"),
        ColorSwatchSpec("#4C6378", "Bluu ya Chuma", "Steel Blue"),
        ColorSwatchSpec("#0369A1", "Bluu ya Samawati", "Cerulean Blue"),
        // Cyan, Fjord & Lagoon
        ColorSwatchSpec("#0E7490", "Samawati yaZiwa", "Deep Cyan"),
        ColorSwatchSpec("#0284C7", "Bluu ya Maji", "Azure Sky"),
        ColorSwatchSpec("#3F6570", "Bluu ya Fjord", "Fjord Slate"),
        ColorSwatchSpec("#155E75", "Bluu ya Lagoon", "Lagoon Blue"),
        ColorSwatchSpec("#1E6091", "Bluu ya Atlantiki", "Atlantic Blue"),
        ColorSwatchSpec("#2A6F97", "Bluu ya Marina", "Marina Blue"),
        // Indigo, Periwinkle & Iris
        ColorSwatchSpec("#3730A3", "Nili Kuu", "Deep Indigo"),
        ColorSwatchSpec("#4338CA", "Nili Ng'avu", "Royal Indigo"),
        ColorSwatchSpec("#4F46E5", "Nili ya Iris", "Iris Indigo"),
        ColorSwatchSpec("#4E5975", "Nili ya Slate", "Slate Indigo"),
        ColorSwatchSpec("#312E81", "Nili ya Usiku", "Midnight Indigo"),
        ColorSwatchSpec("#5B5F97", "Nili ya Periwinkle", "Periwinkle"),
        // Purple, Violet, Amethyst & Plum
        ColorSwatchSpec("#5D526E", "Zambarau ya Plum", "Indigo Plum"),
        ColorSwatchSpec("#6D28D9", "Zambarau Kuu", "Royal Purple"),
        ColorSwatchSpec("#7C3AED", "Zambarau ya Amethyst", "Amethyst Violet"),
        ColorSwatchSpec("#581C87", "Zambarau ya Giza", "Deep Mulberry"),
        ColorSwatchSpec("#7E22CE", "Zambarau ya Orchid", "Orchid Purple"),
        ColorSwatchSpec("#86198F", "Zambarau ya Fuchsia", "Fuchsia Plum"),
        // Rose, Magenta, Berry & Crimson
        ColorSwatchSpec("#9D174D", "Waridi Kuu", "Deep Magenta"),
        ColorSwatchSpec("#BE185D", "Waridi ya Berry", "Berry Rose"),
        ColorSwatchSpec("#E11D48", "Nyekundu ya Ruby", "Ruby Crimson"),
        ColorSwatchSpec("#BE123C", "Nyekundu yaGarnet", "Garnet Red"),
        ColorSwatchSpec("#9F1239", "Nyekundu ya Mvinyo", "Burgundy Wine"),
        ColorSwatchSpec("#6B4E57", "Waridi ya Mbao", "Matte Rosewood"),
        // Coral, Rust, Terracotta & Vermilion
        ColorSwatchSpec("#991B1B", "Nyekundu ya Damu", "Deep Crimson"),
        ColorSwatchSpec("#C2410C", "Chungwa ya Kutu", "Burnt Terracotta"),
        ColorSwatchSpec("#DC2626", "Nyekundu ya Moto", "Scarlet Red"),
        ColorSwatchSpec("#EA580C", "Chungwa Ng'avu", "Tangerine Orange"),
        ColorSwatchSpec("#B45309", "Chungwa ya Shaba", "Copper Rust"),
        ColorSwatchSpec("#9A3412", "Hudhurungi ya Udongo", "Sienna Clay"),
        // Gold, Amber, Bronze & Ochre
        ColorSwatchSpec("#D97706", "Dhahabu ya Kaharabu", "Warm Amber"),
        ColorSwatchSpec("#B8860B", "Dhahabu Kuu", "Antique Gold"),
        ColorSwatchSpec("#A16207", "Dhahabu yaAsali", "Honey Ochre"),
        ColorSwatchSpec("#7D5D3B", "Shaba ya Mchanga", "Warm Bronze"),
        ColorSwatchSpec("#6E563B", "Hudhurungi ya Ochre", "Warm Ochre"),
        ColorSwatchSpec("#854D0E", "Dhahabu yaMustard", "Mustard Bronze"),
        // Coffee, Mocha, Charcoal, Graphite & Obsidian
        ColorSwatchSpec("#5C4033", "Kahawa Kuu", "Espresso Brown"),
        ColorSwatchSpec("#4A5563", "Kijivu cha Mkaa", "Charcoal Slate"),
        ColorSwatchSpec("#334155", "Kijivu cha Graphite", "Graphite"),
        ColorSwatchSpec("#253447", "Obsidian ya Usiku", "Midnight Obsidian")
    )

    val paletteHexOptions: List<String> = colorSwatchCatalog.map { it.hex }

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
        "barcode",
        "redeem",
        "diamond",
        "warehouse",
        "mall",
        "discount",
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
        "atm",
        "pie_chart",
        "bar_chart",
        "calc",
        "safe",
        "tax",
        "mobile_money",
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
        "headset",
        "call",
        "email",
        "attach",
        "folder",
        "cloud",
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
        "bed",
        "kitchen",
        "laundry",
        "ac",
        "key",
        "lightbulb",
        "trash",
        // Transport, Auto & Logistics
        "truck",
        "car",
        "bike",
        "bus",
        "flight",
        "fuel",
        "route",
        "train",
        "boat",
        "motorcycle",
        "tractor",
        "parking",
        "luggage",
        "map",
        // Food, Cafe & Hospitality
        "food",
        "coffee",
        "bakery",
        "grocery",
        "hotel",
        "celebration",
        "pizza",
        "fastfood",
        "icecream",
        "drink",
        "cake",
        "soup",
        // Health, Care & Fashion
        "medical",
        "pharmacy",
        "fitness",
        "spa",
        "checkroom",
        "child",
        "hospital",
        "heart",
        "psychology",
        "watch",
        "cut",
        "baby",
        // Industry, Construction, Farming & Livestock
        "build",
        "handyman",
        "engineering",
        "factory",
        "agriculture",
        "eco",
        "pets",
        "hardware",
        "plumbing",
        "electrical",
        "paint",
        "forest",
        "precision",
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
        "tag",
        "gamepad",
        "movie",
        "mic",
        "trophy",
        "verified",
        "fingerprint"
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

    fun resolveSmartIconKey(categoryName: String, storedIconKey: String?): String {
        val cleanStored = storedIconKey?.trim().orEmpty()
        if (cleanStored.isNotEmpty() && cleanStored != "tag") return cleanStored
        val lower = categoryName.trim().lowercase()
        return when {
            lower.contains("kodi ya pango") || lower.contains("nyumbani") || lower.contains("pango") || lower.contains("rent") || lower.contains("household") -> "home"
            lower.contains("umeme") || lower.contains("luku") || lower.contains("utilities") -> "bolt"
            lower.contains("maji") || lower.contains("dawasa") || lower.contains("water") -> "water"
            lower.contains("mtandao") || lower.contains("internet") || lower.contains("wifi") -> "wifi"
            lower.contains("simu") || lower.contains("vocha") || lower.contains("airtime") -> "phone"
            lower.contains("mishahara") || lower.contains("mshahara") || lower.contains("posho") || lower.contains("salar") || lower.contains("payroll") -> "people"
            lower.contains("manunuzi") || lower.contains("stock") || lower.contains("inventory") -> "inventory"
            lower.contains("mauzo") || lower.contains("duka") || lower.contains("sales") -> "store"
            lower.contains("huduma") || lower.contains("service") -> "work"
            lower.contains("ushauri") || lower.contains("consult") -> "handshake"
            lower.contains("kamisheni") || lower.contains("commission") -> "trend"
            lower.contains("riba") || lower.contains("gawio") || lower.contains("dividend") -> "analytics"
            lower.contains("usafiri") || lower.contains("mizigo") || lower.contains("transport") || lower.contains("delivery") -> "truck"
            lower.contains("bodaboda") || lower.contains("pikipiki") -> "motorcycle"
            lower.contains("basi") || lower.contains("daladala") || lower.contains("nauli") -> "bus"
            lower.contains("gari") || lower.contains("taxi") || lower.contains("uber") || lower.contains("bolt") -> "car"
            lower.contains("mafuta") || lower.contains("sheli") || lower.contains("fuel") || lower.contains("petrol") -> "fuel"
            lower.contains("chakula") || lower.contains("mgahawa") || lower.contains("food") -> "food"
            lower.contains("kahawa") || lower.contains("chai") || lower.contains("coffee") -> "coffee"
            lower.contains("soko") || lower.contains("mboga") || lower.contains("grocery") -> "grocery"
            lower.contains("matengenezo") || lower.contains("maintenance") -> "build"
            lower.contains("ukarabati") || lower.contains("fundi") -> "handyman"
            lower.contains("ujenzi") || lower.contains("construction") -> "engineering"
            lower.contains("kilimo") || lower.contains("mazao") || lower.contains("agriculture") -> "agriculture"
            lower.contains("mifugo") || lower.contains("wanyama") -> "pets"
            lower.contains("masoko") || lower.contains("matangazo") || lower.contains("marketing") -> "campaign"
            lower.contains("leseni") || lower.contains("sheria") || lower.contains("license") -> "gavel"
            lower.contains("kodi") || lower.contains("vibali") || lower.contains("tra") || lower.contains("tax") -> "bank"
            lower.contains("makato") || lower.contains("tozo") || lower.contains("fees") -> "card"
            lower.contains("ulinzi") || lower.contains("security") -> "shield"
            lower.contains("usafi") || lower.contains("mazingira") || lower.contains("cleaning") -> "cleaning"
            lower.contains("afya") || lower.contains("hospital") || lower.contains("bima") || lower.contains("health") -> "medical"
            lower.contains("dawa") || lower.contains("famasi") || lower.contains("pharmacy") -> "pharmacy"
            lower.contains("mavazi") || lower.contains("nguo") || lower.contains("fashion") -> "checkroom"
            lower.contains("saluni") || lower.contains("urembo") -> "spa"
            lower.contains("elimu") || lower.contains("mafunzo") || lower.contains("shule") || lower.contains("ada") || lower.contains("school") -> "school"
            lower.contains("safari") || lower.contains("ndege") || lower.contains("travel") -> "flight"
            lower.contains("malazi") || lower.contains("hotel") -> "hotel"
            lower.contains("ruzuku") || lower.contains("michango") || lower.contains("sadaka") || lower.contains("charity") -> "charity"
            lower.contains("zawadi") || lower.contains("bonasi") || lower.contains("gift") -> "gift"
            lower.contains("mkopo") || lower.contains("marejesho") || lower.contains("loan") -> "payments"
            lower.contains("ofisi") || lower.contains("office") -> "laptop"
            lower.contains("akiba") || lower.contains("saving") -> "savings"
            lower.contains("depends") || lower.contains("binafsi") -> "wallet"
            lower.contains("bili") || lower.contains("ankara") || lower.contains("bill") || lower.contains("invoice") -> "receipt"
            else -> cleanStored.ifEmpty { "tag" }
        }
    }

    fun resolveDistinctColorHex(categoryName: String, storedColorHex: String?, index: Int): String {
        val clean = storedColorHex?.trim().orEmpty()
        if (clean.isNotEmpty() && clean.uppercase() !in legacyGreenHexCodes) {
            return clean
        }
        val hashIdx = ((categoryName.trim().lowercase().hashCode() and 0x7FFFFFFF) + index) % paletteHexOptions.size
        return paletteHexOptions[hashIdx]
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

        val defaultLookup = defaultCategories().associateBy { "${it.type}:${it.name.trim().lowercase()}" }

        return txns
            .groupBy { txn ->
                when {
                    type == "expense" && AutoAccountingEngine.isHouseholdTransaction(txn) -> AutoAccountingEngine.HOUSEHOLD_CATEGORY
                    type == "expense" && AutoAccountingEngine.isSavingsTransaction(txn) -> "Akiba"
                    else -> txn.category.trim().ifBlank { fallbackName }
                }
            }
            .entries
            .mapIndexed { idx, (catName, group) ->
                val isHousehold = catName.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true)
                val isSavings = catName.equals("Akiba", ignoreCase = true)
                val key = "$type:${catName.lowercase()}"
                val meta = lookup[key] ?: defaultLookup[key]
                val sum = FinancialMathEngine.sumMoneyOf(group) { it.amount }
                val share = FinancialMathEngine.percentageOf(sum, total, clamp0To100 = true).toFloat()
                val resolvedIcon = when {
                    isHousehold -> "home"
                    isSavings -> "savings"
                    else -> resolveSmartIconKey(catName, meta?.iconKey)
                }
                val resolvedColor = when {
                    isHousehold -> "#0E7490"
                    isSavings -> "#4338CA"
                    else -> resolveDistinctColorHex(catName, meta?.colorHex, idx)
                }
                CategoryBreakdownItem(
                    categoryName = catName,
                    type = type,
                    iconKey = resolvedIcon,
                    colorHex = resolvedColor,
                    totalAmount = sum,
                    transactionCount = group.size,
                    sharePercent = share,
                    monthlyBudget = FinancialMathEngine.safeMoney(meta?.monthlyBudget ?: 0.0)
                )
            }
            .sortedByDescending { it.totalAmount }
    }
}
