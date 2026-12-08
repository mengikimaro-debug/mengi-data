package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import java.math.BigDecimal
import java.util.Locale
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

data class AutoCategoryMatch(
    val category: TransactionCategoryEntity,
    val matchedToken: String,
    val score: Int
)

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

    private val cachedDefaultsBase: List<TransactionCategoryEntity> by lazy {
        defaultCategories(today = "2026-01-01")
    }

    private val cachedDefaultLookup: Map<String, TransactionCategoryEntity> by lazy {
        cachedDefaultsBase.associateBy { "${it.type}:${it.name.trim().lowercase(Locale.ROOT)}" }
    }

    fun analyze(
        transactions: List<TransactionEntity>,
        categories: List<TransactionCategoryEntity>,
        period: PeriodFilter = PeriodFilter.ALL,
        selectedPastMonthKey: String? = null
    ): CategoryAnalyticsReport {
        val categoryLookup = HashMap<String, TransactionCategoryEntity>(categories.size * 2)
        for (cat in categories) {
            categoryLookup["${cat.type}:${cat.name.trim().lowercase(Locale.ROOT)}"] = cat
        }

        // Build ONE canonical O(1) category index shared across both income & expense breakdowns
        val canonicalPool = UniqueIdentityGuard.deduplicateCategories(categories + cachedDefaultsBase)
        val canonicalIndex = UniqueIdentityGuard.buildCanonicalCategoryIndex(canonicalPool)

        val incomeTxns = ArrayList<TransactionEntity>()
        val expenseTxns = ArrayList<TransactionEntity>()
        var incomeDec = BigDecimal.ZERO
        var personalDec = BigDecimal.ZERO
        var householdDec = BigDecimal.ZERO
        var savingsDec = BigDecimal.ZERO
        var analyzedCount = 0

        for (txn in transactions) {
            if (AutoAccountingEngine.isWalletTransfer(txn) || AutoAccountingEngine.isWalletBalanceSync(txn)) continue
            if (!FormatUtils.isDateInPeriod(txn.date, period, selectedPastMonthKey)) continue
            analyzedCount++
            val amtDec = FinancialMathEngine.toSafeDecimal(txn.amount)
            if (txn.isIncome) {
                incomeTxns += txn
                incomeDec = incomeDec.add(amtDec)
            } else {
                expenseTxns += txn
                when {
                    AutoAccountingEngine.isHouseholdTransaction(txn) -> {
                        householdDec = householdDec.add(amtDec)
                    }
                    AutoAccountingEngine.isSavingsTransaction(txn) -> {
                        savingsDec = savingsDec.add(amtDec)
                    }
                    else -> {
                        personalDec = personalDec.add(amtDec)
                    }
                }
            }
        }

        val totalIncome = FinancialMathEngine.roundNonNegativeMoney(incomeDec)
        val totalPersonalExpense = FinancialMathEngine.roundNonNegativeMoney(personalDec)
        val totalHouseholdBills = FinancialMathEngine.roundNonNegativeMoney(householdDec)
        val totalSavingsOutflow = FinancialMathEngine.roundNonNegativeMoney(savingsDec)
        val totalExpense = FinancialMathEngine.addAllMoney(totalPersonalExpense, totalHouseholdBills, totalSavingsOutflow)

        val incomeBreakdown = buildBreakdown(
            txns = incomeTxns,
            type = "income",
            total = totalIncome,
            fallbackName = "Mapato mengine",
            fallbackColor = "#2C4C70",
            lookup = categoryLookup,
            canonicalIndex = canonicalIndex
        )

        val expenseBreakdown = buildBreakdown(
            txns = expenseTxns,
            type = "expense",
            total = totalExpense,
            fallbackName = "Matumizi mengine",
            fallbackColor = "#5E4D82",
            lookup = categoryLookup,
            canonicalIndex = canonicalIndex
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
            totalTransactionsAnalyzed = analyzedCount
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

    private val autoCategoryStopWords: Set<String> = setOf(
        "ya", "wa", "la", "na", "za", "kwa", "cha", "vya", "pa", "ku", "ni", "si",
        "the", "and", "for", "of", "in", "to", "my", "on", "at", "by", "from", "with"
    )

    private val autoCategorySynonyms: List<Pair<Set<String>, List<String>>> = listOf(
        setOf("luku", "tanesco", "umeme", "token", "electric", "electricity", "power", "solar") to listOf("Umeme & maji"),
        setOf("dawasa", "maji", "water", "bomba", "kisima") to listOf("Maji", "Umeme & maji"),
        setOf("pango", "rent", "nyumba", "chumba", "fremu", "frame", "landlord", "mwenye") to listOf("Kodi ya pango", "Pango & kodi"),
        setOf("wifi", "bando", "bundle", "vocha", "airtime", "internet", "mtandao", "simu", "fiber", "data", "halotel", "vodacom", "tigo", "airtel", "yas") to listOf("Mtandao & simu", "Internet & simu"),
        setOf("mshahara", "mishahara", "salary", "salaries", "payroll", "posho", "allowance", "wafanyakazi", "staff") to listOf("Mishahara", "Mshahara & posho"),
        setOf("mafuta", "petrol", "diesel", "sheli", "shell", "fuel", "total", "oryx", "puma") to listOf("Mafuta & usafiri", "Usafiri"),
        setOf("usafiri", "nauli", "boda", "bodaboda", "daladala", "bajaji", "uber", "bolt", "taxi", "basi", "transport", "delivery", "mizigo") to listOf("Usafiri", "Usafirishaji & mizigo"),
        setOf("chakula", "msosi", "lunch", "breakfast", "dinner", "chai", "kahawa", "mchele", "unga", "nyama", "mboga", "soko", "mgahawa", "food", "grocery", "mkate", "sukari") to listOf("Chakula"),
        setOf("hospitali", "hospital", "dawa", "famasi", "pharmacy", "nhif", "bima", "afya", "clinic", "matibabu", "daktari", "health", "medical") to listOf("Afya & bima"),
        setOf("tra", "leseni", "kibali", "vibali", "vat", "tax", "license", "permit", "halmashauri", "brela") to listOf("Kodi & vibali", "Kodi & leseni"),
        setOf("shule", "ada", "chuo", "elimu", "mafunzo", "vitabu", "tuition", "school", "college", "course", "education") to listOf("Elimu & mafunzo"),
        setOf("mkopo", "marejesho", "rejesho", "riba", "loan", "vicoba", "saccos", "kibubu", "installment") to listOf("Mkopo & marejesho"),
        setOf("fundi", "garage", "spea", "matengenezo", "ukarabati", "repair", "maintenance", "service") to listOf("Matengenezo", "Ukarabati & vifaa"),
        setOf("ujenzi", "saruji", "cement", "mabati", "nondo", "mchanga", "kokoto", "matofali", "rangi", "construction") to listOf("Ujenzi & vifaa"),
        setOf("ulinzi", "mlinzi", "security", "guard", "camera", "cctv") to listOf("Ulinzi & usafi"),
        setOf("usafi", "sabuni", "taka", "mazingira", "cleaning", "laundry", "fua") to listOf("Usafi & mazingira", "Ulinzi & usafi"),
        setOf("nguo", "mavazi", "viatu", "saluni", "salon", "nywele", "urembo", "vipodozi", "fashion", "clothes") to listOf("Mavazi & saluni"),
        setOf("safari", "ndege", "tiketi", "ticket", "hotel", "hoteli", "lodge", "malazi", "flight", "travel") to listOf("Safari & malazi"),
        setOf("sadaka", "zaka", "mchango", "michango", "harusi", "msiba", "charity", "donation", "kanisa", "msikiti") to listOf("Michango & sadaka", "Ruzuku & michango"),
        setOf("tangazo", "matangazo", "masoko", "marketing", "ads", "instagram", "facebook", "tiktok", "promo", "bango") to listOf("Masoko & matangazo"),
        setOf("ofisi", "stationery", "karatasi", "wino", "toner", "printer", "laptop", "computer", "office") to listOf("Vifaa vya ofisi"),
        setOf("kilimo", "mbegu", "mbolea", "mazao", "mifugo", "kuku", "ngombe", "mbuzi", "shamba", "farm", "agriculture") to listOf("Kilimo & mifugo", "Mazao & mifugo"),
        setOf("makato", "tozo", "charges", "fee", "fees", "wakala") to listOf("Makato ya benki & simu"),
        setOf("nyumbani", "familia", "home", "household", "housekeeping") to listOf(AutoAccountingEngine.HOUSEHOLD_CATEGORY, "Bili ya Nyumbani"),
        setOf("akiba", "saving", "savings", "reserve", "utt", "hisa", "uwekezaji") to listOf("Akiba"),
        setOf("manunuzi", "stock", "stoo", "jumla", "supplier", "msambazaji", "bidhaa", "inventory") to listOf("Manunuzi ya bidhaa", "Manunuzi / stock"),
        setOf("mauzo", "sale", "sales", "mteja", "duka", "dukani") to listOf("Mauzo ya bidhaa"),
        setOf("ankara", "invoice") to listOf("Malipo ya ankara"),
        setOf("huduma", "service", "services") to listOf("Huduma"),
        setOf("ushauri", "consulting", "consultant") to listOf("Ushauri"),
        setOf("kamisheni", "commission") to listOf("Kamisheni"),
        setOf("zawadi", "bonasi", "bonus", "gift") to listOf("Zawadi & bonasi"),
        setOf("dstv", "azam", "startimes", "netflix", "subscription") to listOf("Mtandao & simu", "Bili Zangu")
    )

    private val nonAlnumRegex = Regex("[^a-z0-9]+")
    private val whitespaceRegex = Regex("\\s+")

    private fun tokenizeForAutoCategory(raw: String): List<String> = raw
        .lowercase(Locale.ROOT)
        .replace(nonAlnumRegex, " ")
        .trim()
        .split(whitespaceRegex)
        .filter { token ->
            token.isNotBlank() &&
                token !in autoCategoryStopWords &&
                (token.length >= 3 || token in setOf("tv", "ac"))
        }

    /**
     * Automatically matches ANY typed word (from Bill Name, Transaction Description, Pending Title,
     * or Wallet Withdrawal) against EVERY existing Category in the system (both user-created custom
     * categories and built-in Swahili/English defaults) plus everyday Tanzania domain keywords.
     */
    fun autoMatchCategoryForText(
        inputText: String,
        categories: List<TransactionCategoryEntity>,
        preferredType: String? = null
    ): AutoCategoryMatch? {
        val cleaned = AutoAccountingEngine.stripSlashTag(inputText)
            .trim()
            .removePrefix("@")
            .trim()
        if (cleaned.length < 2 || categories.isEmpty()) return null

        val normInput = cleaned
            .lowercase(Locale.ROOT)
            .replace(nonAlnumRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim()
        val inputTokens = tokenizeForAutoCategory(cleaned)
        if (normInput.isBlank()) return null

        var bestMatch: AutoCategoryMatch? = null

        for (cat in categories) {
            val rawName = cat.name.trim()
            if (rawName.isBlank()) continue
            val swName = FormatUtils.localizedCategory(rawName, AppLanguage.SW).trim()
            val enName = FormatUtils.localizedCategory(rawName, AppLanguage.EN).trim()

            val candidateNames = listOf(rawName, swName, enName)
                .map { it.lowercase(Locale.ROOT).replace(nonAlnumRegex, " ").replace(whitespaceRegex, " ").trim() }
                .filter { it.isNotBlank() }
                .distinct()

            val catTokens = candidateNames.flatMap { tokenizeForAutoCategory(it) }.distinct()

            var score = 0
            var matchedToken = ""

            // 1. Exact full category name match or input contains full category name
            for (cn in candidateNames) {
                if (normInput == cn) {
                    if (135 > score) {
                        score = 135
                        matchedToken = cn
                    }
                } else if (cn.length >= 4 && normInput.contains(cn)) {
                    if (120 > score) {
                        score = 120
                        matchedToken = cn
                    }
                } else if (normInput.length >= 4 && cn.contains(normInput)) {
                    if (110 > score) {
                        score = 110
                        matchedToken = normInput
                    }
                }
            }

            // 2. Direct word-to-word match against ANY word inside the category name
            if (inputTokens.isNotEmpty() && catTokens.isNotEmpty()) {
                var exactWordHits = 0
                var bestWord = ""
                for (t in inputTokens) {
                    if (t in catTokens) {
                        exactWordHits++
                        if (t.length > bestWord.length) bestWord = t
                    }
                }
                if (exactWordHits > 0) {
                    // Single-word category exact match (e.g. "Maji" for "maji") scores higher than multi-word
                    val wordScore = 95 + (exactWordHits - 1) * 10 + (if (catTokens.size == 1) 8 else 0)
                    if (wordScore > score) {
                        score = wordScore
                        matchedToken = bestWord
                    }
                } else {
                    // 3. Prefix / stem match (e.g. "mshahara" <-> "mishahara", "matengenez" <-> "matengenezo")
                    for (t in inputTokens) {
                        if (t.length < 4) continue
                        val stemHit = catTokens.firstOrNull { ct ->
                            ct.length >= 4 && (ct.startsWith(t) || t.startsWith(ct) ||
                                (t.length >= 5 && ct.length >= 5 && t.take(5) == ct.take(5)))
                        }
                        if (stemHit != null && 78 > score) {
                            score = 78
                            matchedToken = t
                        }
                    }
                }
            }

            // 4. Domain synonym match (Swahili + English everyday words -> Category)
            if (score < 70 && inputTokens.isNotEmpty()) {
                for ((keywords, targetCategoryNames) in autoCategorySynonyms) {
                    val hitKeyword = inputTokens.firstOrNull { it in keywords }
                    if (hitKeyword != null) {
                        val isTarget = targetCategoryNames.any { target ->
                            rawName.equals(target, ignoreCase = true) ||
                                swName.equals(target, ignoreCase = true) ||
                                enName.equals(target, ignoreCase = true)
                        }
                        if (isTarget) {
                            val synScore = 68 + if (targetCategoryNames.first().equals(rawName, ignoreCase = true)) 4 else 0
                            if (synScore > score) {
                                score = synScore
                                matchedToken = hitKeyword
                            }
                        }
                    }
                }
            }

            if (score >= 60) {
                var finalScore = score
                if (preferredType != null && cat.type.equals(preferredType, ignoreCase = true)) {
                    finalScore += 12
                }
                if (!cat.isDefault) {
                    finalScore += 6
                }
                if (bestMatch == null || finalScore > bestMatch.score) {
                    bestMatch = AutoCategoryMatch(
                        category = cat,
                        matchedToken = matchedToken.ifBlank { cleaned },
                        score = finalScore
                    )
                }
            }
        }

        return bestMatch
    }

    private class BreakdownAccumulator {
        var amountDec: BigDecimal = BigDecimal.ZERO
        var count: Int = 0
    }

    private fun buildBreakdown(
        txns: List<TransactionEntity>,
        type: String,
        total: Double,
        fallbackName: String,
        fallbackColor: String,
        lookup: Map<String, TransactionCategoryEntity>,
        canonicalIndex: UniqueIdentityGuard.CanonicalCategoryIndex
    ): List<CategoryBreakdownItem> {
        if (txns.isEmpty()) return emptyList()

        // Local memo map avoids re-running strip/lookup for repeated identical raw category names
        val resolvedNameCache = HashMap<String, String>(32)
        val accumulators = LinkedHashMap<String, BreakdownAccumulator>(24)

        for (txn in txns) {
            val catName = when {
                type == "expense" && AutoAccountingEngine.isHouseholdTransaction(txn) ->
                    AutoAccountingEngine.HOUSEHOLD_CATEGORY
                type == "expense" && AutoAccountingEngine.isSavingsTransaction(txn) ->
                    "Akiba"
                else -> {
                    val rawCat = txn.category.trim().ifBlank { fallbackName }
                    resolvedNameCache.getOrPut(rawCat) {
                        val stripped = UniqueIdentityGuard.stripTrailingCloneNumber(rawCat).ifBlank { rawCat }
                        canonicalIndex.find(stripped, preferredType = type)?.name ?: stripped
                    }
                }
            }
            val acc = accumulators.getOrPut(catName) { BreakdownAccumulator() }
            acc.amountDec = acc.amountDec.add(FinancialMathEngine.toSafeDecimal(txn.amount))
            acc.count++
        }

        val items = ArrayList<CategoryBreakdownItem>(accumulators.size)
        var idx = 0
        for ((catName, acc) in accumulators) {
            val isHousehold = catName.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true)
            val isSavings = catName.equals("Akiba", ignoreCase = true)
            val key = "$type:${catName.lowercase(Locale.ROOT)}"
            val meta = lookup[key] ?: cachedDefaultLookup[key]
            val sum = FinancialMathEngine.roundNonNegativeMoney(acc.amountDec)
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
            items += CategoryBreakdownItem(
                categoryName = catName,
                type = type,
                iconKey = resolvedIcon,
                colorHex = resolvedColor,
                totalAmount = sum,
                transactionCount = acc.count,
                sharePercent = share,
                monthlyBudget = FinancialMathEngine.safeMoney(meta?.monthlyBudget ?: 0.0)
            )
            idx++
        }
        items.sortByDescending { it.totalAmount }
        return items
    }
}
