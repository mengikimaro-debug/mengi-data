package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Automatic financial classification buckets with standardized report colors.
 * Every shilling entering or leaving the system falls into exactly one bucket,
 * keeping Household Bills clearly tagged and separated from Personal/System Expenses.
 */
enum class AutoBucket(
    val code: String,
    val labelSw: String,
    val labelEn: String,
    val colorNameSw: String,
    val colorNameEn: String,
    val colorHex: String,
    val bgHex: String,
    val textHex: String
) {
    MONEY_IN(
        code = "MONEY_IN",
        labelSw = "Pesa Kuingia (Mapato)",
        labelEn = "Money In (Income)",
        colorNameSw = "BLUU YA SLATE - Pesa Kuingia",
        colorNameEn = "SLATE BLUE - Money In",
        colorHex = "#2C4C70",
        bgHex = "#DCE5F0",
        textHex = "#182B40"
    ),
    SAVINGS(
        code = "SAVINGS",
        labelSw = "Akiba",
        labelEn = "Savings",
        colorNameSw = "ZAMBARAU YA INDIGO - Akiba",
        colorNameEn = "INDIGO PLUM - Savings",
        colorHex = "#4E446B",
        bgHex = "#E3DFEC",
        textHex = "#2C2540"
    ),
    BILL(
        code = "BILL",
        labelSw = "Bili Zangu",
        labelEn = "My Bills",
        colorNameSw = "MANJANO - Bili Zangu",
        colorNameEn = "AMBER - My Bills",
        colorHex = "#7D5D3B",
        bgHex = "#F0EAE1",
        textHex = "#5B432A"
    ),
    HIGH_BILL_TODAY(
        code = "HIGH_BILL_TODAY",
        labelSw = "Bili Kubwa Leo",
        labelEn = "High Bill Today",
        colorNameSw = "ZAMBARAU - Bili Kubwa Leo",
        colorNameEn = "LAVENDER - High Bill Today",
        colorHex = "#665B7A",
        bgHex = "#ECE9F2",
        textHex = "#4A4159"
    ),
    HOUSEHOLD_BILL(
        code = "HOUSEHOLD_BILL",
        labelSw = "Bili ya Nyumbani",
        labelEn = "Household Bill",
        colorNameSw = "SAMAWATI - Bili ya Nyumbani",
        colorNameEn = "TEAL - Household Bill",
        colorHex = "#3F6570",
        bgHex = "#E2ECEF",
        textHex = "#2C4A52"
    ),
    EXPENSE(
        code = "EXPENSE",
        labelSw = "Matumizi Yangu",
        labelEn = "My Expenses",
        colorNameSw = "MACHUNGWA - Matumizi Yangu",
        colorNameEn = "ORANGE - My Expenses",
        colorHex = "#EA580C",
        bgHex = "#FFEDD5",
        textHex = "#9A3412"
    );

    fun label(language: AppLanguage): String = if (language == AppLanguage.EN) labelEn else labelSw
    fun colorMeaning(language: AppLanguage): String = if (language == AppLanguage.EN) colorNameEn else colorNameSw
}

data class SlashTagParseResult(
    val hasSlashTag: Boolean = false,
    val cleanName: String = "",
    val rawTag: String = "",
    val detectedBucket: AutoBucket? = null,
    val isInvoiceTag: Boolean = false,
    val isPendingTag: Boolean = false,
    val pendingTypeHint: String? = null,
    val suggestedCategory: String? = null,
    val suggestedSavingsGoalTitle: String? = null
)

data class AutoClassificationResult(
    val bucket: AutoBucket,
    val suggestedTxnType: String, // "income" or "expense"
    val suggestedCategory: String,
    val reasonSw: String,
    val reasonEn: String,
    val slashTag: SlashTagParseResult = SlashTagParseResult(),
    val isPendingDetected: Boolean = false
) {
    val isSavings: Boolean get() = bucket == AutoBucket.SAVINGS
    val isBill: Boolean get() = bucket == AutoBucket.BILL || bucket == AutoBucket.HIGH_BILL_TODAY
    val isHousehold: Boolean get() = bucket == AutoBucket.HOUSEHOLD_BILL
    val isInvoiceTagged: Boolean get() = slashTag.isInvoiceTag
    val isPending: Boolean get() = isPendingDetected || slashTag.isPendingTag
    val suggestedSavingsGoalTitle: String? get() = slashTag.suggestedSavingsGoalTitle
    fun reason(language: AppLanguage): String = if (language == AppLanguage.EN) reasonEn else reasonSw
}

/**
 * Auditable, zero-loss accounting snapshot across Transactions, Bills, Household Bills,
 * Invoices, Savings, and Pending Transactions. Guarantees no money entering or leaving is silently dropped,
 * while clearly separating Household Bills from Personal Expenses and tracking partial/unreceived Pending items.
 */
/**
 * Single canonical classification for EVERY ledger transaction across Dashboard, Wallet,
 * Zero-Loss Ledger, Transactions, and Category Analytics so no two screens can ever
 * classify the same shilling differently.
 */
enum class LedgerFlowKind {
    WALLET_TRANSFER,
    BALANCE_SYNC,
    OPERATING_INCOME,
    SAVINGS_WITHDRAWAL_IN,
    NETWORK_FEE_OUT,
    DEPENDS_SPEND_OUT,
    HOUSEHOLD_OUT,
    SAVINGS_DEPOSIT_OUT,
    BILL_OUT,
    DIRECT_EXPENSE_OUT
}

data class ZeroLossLedgerSummary(
    val totalMoneyIn: Double = 0.0,
    val operatingIncome: Double = 0.0,
    val savingsWithdrawalsIn: Double = 0.0,
    val totalDirectExpenses: Double = 0.0,
    val totalCoreExpenses: Double = 0.0,
    val totalNetworkFees: Double = 0.0,
    val totalDependsSpent: Double = 0.0,
    val totalBillsPaid: Double = 0.0,
    val totalBillsUnpaid: Double = 0.0,
    val totalHouseholdBills: Double = 0.0,
    val todayHouseholdBills: Double = 0.0,
    val householdBillsCount: Int = 0,
    val totalSavingsDeposited: Double = 0.0,
    val netSavingsBalance: Double = 0.0,
    val realMoneyOut: Double = 0.0,
    val realNetOperatingBalance: Double = 0.0,
    val totalMoneyOut: Double = 0.0,
    val verifiedCashBalance: Double = 0.0,
    val balanceSyncNetAdjustment: Double = 0.0,
    val actualWalletCashTotal: Double = 0.0,
    val totalNetWorthWithSavings: Double = 0.0,
    val todayMoneyIn: Double = 0.0,
    val todayExpensesTotal: Double = 0.0,
    val todayBillsTotal: Double = 0.0,
    val todayBillsCount: Int = 0,
    val averageBillAmount: Double = 0.0,
    val highBillThreshold: Double = 150_000.0,
    val isTodayBillHigh: Boolean = false,
    val highBillIds: Set<String> = emptySet(),
    val highBillAlertSw: String = "",
    val highBillAlertEn: String = "",
    val pendingPaidSynced: Double = 0.0,
    val pendingRemainingReceivable: Double = 0.0,
    val pendingRemainingPayable: Double = 0.0,
    val pendingIncomingTotal: Double = 0.0,
    val pendingIncomingReceived: Double = 0.0,
    val pendingIncomingCount: Int = 0,
    val pendingOutgoingTotal: Double = 0.0,
    val pendingOutgoingPaid: Double = 0.0,
    val pendingOutgoingCount: Int = 0,
    val totalRecordsCount: Int = 0,
    val missingSyncCount: Int = 0
) {
    val integrityVerified: Boolean get() = missingSyncCount == 0
}

object AutoAccountingEngine {

    const val HOUSEHOLD_CATEGORY = "Household Bill"
    const val HOUSEHOLD_SOURCE = "household"
    const val PERSONAL_EXPENSE_SOURCE = "personal_expense"
    const val BILL_SCOPE_AUTO = ""
    const val BILL_SCOPE_HOUSEHOLD = "household"
    const val BILL_SCOPE_PERSONAL = "personal"
    const val WALLET_SOURCE = "wallet"
    const val WALLET_TRANSFER_SOURCE = "wallet_transfer"
    const val DEPENDS_CHANNEL = "Depends"
    const val DEPENDS_SOURCE = "depends"
    const val NETWORK_FEE_SOURCE = "network_fee"
    const val NETWORK_FEE_CATEGORY = "Makato ya benki & simu"

    fun normalizeBillScope(raw: String): String = when (raw.trim().lowercase(Locale.ROOT)) {
        BILL_SCOPE_HOUSEHOLD, "home", "nyumbani" -> BILL_SCOPE_HOUSEHOLD
        BILL_SCOPE_PERSONAL, "binafsi", "mybill", "bill" -> BILL_SCOPE_PERSONAL
        else -> BILL_SCOPE_AUTO
    }

    fun isDependsMethod(method: String): Boolean {
        val trim = method.trim()
        if (trim.equals(DEPENDS_CHANNEL, ignoreCase = true)) return true
        return FormatUtils.normalizePaymentMethod(trim).equals(DEPENDS_CHANNEL, ignoreCase = true)
    }

    fun isWalletTransfer(txn: TransactionEntity): Boolean =
        txn.source == WALLET_TRANSFER_SOURCE ||
            txn.category.equals("Uhamisho wa Wallet", ignoreCase = true) ||
            txn.category.equals("Wallet Transfer", ignoreCase = true)

    fun isWalletBalanceSync(txn: TransactionEntity): Boolean {
        if (isWalletTransfer(txn)) return false
        val refUpper = txn.reference.trim().uppercase(Locale.ROOT)
        return refUpper.startsWith("BAL-SYNC") ||
            txn.category.equals("Marekebisho ya Salio", ignoreCase = true) ||
            txn.category.equals("Balance Sync", ignoreCase = true)
    }

    fun isDependsSpend(txn: TransactionEntity): Boolean =
        !txn.isIncome &&
            !isWalletTransfer(txn) &&
            !isWalletBalanceSync(txn) &&
            (txn.source == DEPENDS_SOURCE || isDependsMethod(txn.method))

    fun isDependsAllocation(txn: TransactionEntity): Boolean =
        isWalletTransfer(txn) && (
            isDependsMethod(txn.method) ||
                isDependsMethod(txn.party) ||
                txn.category.contains(DEPENDS_CHANNEL, ignoreCase = true) ||
                txn.reference.trim().uppercase(Locale.ROOT).startsWith("DEP-")
            )

    private val networkFeeKeywords = listOf(
        "makato", "tozo", "charges", "charge", "bank fee", "mobile fee",
        "transaction fee", "withdrawal fee", "service fee", "sms fee", "sms alert fee",
        "transfer fee", "maintenance fee", "ledger fee", "monthly fee", "atm fee", "card fee",
        "makato ya", "gharama za benki", "gharama za kutuma", "gharama za kutoa",
        "gharama za muamala", "gharama za miamala", "gharama za uhamisho",
        "ada ya muamala", "ada ya miamala", "ada ya kutuma", "ada ya kutoa",
        "ada ya benki", "ada ya mtandao", "ada ya simu", "ada ya atm",
        "ada ya wakala", "ada ya huduma", "ada ya akaunti", "ada ya mwezi",
        "ada ya uhamisho", "ada ya sms", "kodi ya serikali", "kodi ya simu",
        "kodi ya muamala", "excise duty", "stamp duty"
    )

    private val networkFeeRegex = Regex(
        """\b(?:vat|govt\s*levy|government\s*levy|levy)\b""",
        RegexOption.IGNORE_CASE
    )

    private val nonNetworkFeeExclusions = listOf(
        "ada ya shule", "school fee", "tuition", "kodi ya nyumba", "kodi ya pango", "house rent"
    )

    fun isNetworkFeeTransaction(txn: TransactionEntity): Boolean {
        if (txn.isIncome || isWalletTransfer(txn)) return false
        if (txn.source == NETWORK_FEE_SOURCE) return true
        val normCat = txn.category.trim().lowercase(Locale.ROOT)
        if (normCat == NETWORK_FEE_CATEGORY.lowercase(Locale.ROOT) ||
            normCat == "makato ya mitandao" ||
            normCat == "makato" ||
            normCat == "bank & mobile fees" ||
            normCat == "transaction fees" ||
            normCat == "fees & charges" ||
            normCat == "ada za miamala" ||
            normCat == "bank charges"
        ) {
            return true
        }
        val normDesc = txn.description.trim().lowercase(Locale.ROOT)
        val normNotes = txn.notes.trim().lowercase(Locale.ROOT)
        if (nonNetworkFeeExclusions.any { normDesc.contains(it) }) return false
        if (networkFeeKeywords.any { normDesc.contains(it) } || networkFeeRegex.containsMatchIn(normDesc)) {
            return true
        }
        return normNotes.startsWith("makato ya sms") || normNotes.startsWith("makato otomatiki tz")
    }

    /**
     * Single canonical classifier used by Dashboard, Wallet, Zero-Loss Ledger, and Transactions
     * so every screen assigns every transaction to the exact same flow bucket.
     */
    fun classifyLedgerFlow(txn: TransactionEntity): LedgerFlowKind {
        if (isWalletTransfer(txn)) return LedgerFlowKind.WALLET_TRANSFER
        if (isWalletBalanceSync(txn)) return LedgerFlowKind.BALANCE_SYNC
        if (txn.isIncome) {
            return if (txn.source == "savings" || isSavingsTransaction(txn)) {
                LedgerFlowKind.SAVINGS_WITHDRAWAL_IN
            } else {
                LedgerFlowKind.OPERATING_INCOME
            }
        }
        return when {
            isNetworkFeeTransaction(txn) -> LedgerFlowKind.NETWORK_FEE_OUT
            isDependsSpend(txn) -> LedgerFlowKind.DEPENDS_SPEND_OUT
            isHouseholdTransaction(txn) -> LedgerFlowKind.HOUSEHOLD_OUT
            isSavingsTransaction(txn) -> LedgerFlowKind.SAVINGS_DEPOSIT_OUT
            txn.source == "bill" -> LedgerFlowKind.BILL_OUT
            else -> LedgerFlowKind.DIRECT_EXPENSE_OUT
        }
    }

    fun isPersonalExpenseCandidate(txn: TransactionEntity): Boolean =
        !txn.isIncome &&
            !isWalletTransfer(txn) &&
            !isHouseholdTransaction(txn) &&
            !isSavingsTransaction(txn) &&
            !isNetworkFeeTransaction(txn) &&
            txn.source != "bill" &&
            txn.source != "pending" &&
            txn.source != WALLET_SOURCE

    private val homeWordRegex = Regex("\\bhome\\b")

    private val householdKeywords = listOf(
        "household bill", "household", "pesa ya home", "pesa home", "pesa nyumbani",
        "pesa ya nyumbani", "matumizi ya home", "matumizi ya nyumbani", "matumizi home",
        "matumizi nyumbani", "bili ya nyumbani", "bili nyumbani", "nyumbani",
        "home bill", "home allowance", "home money", "familia", "family",
        "housekeeping", "kuacha pesa home", "nimeacha home", "kuacha nyumbani",
        "nimeacha nyumbani", "pesa ya familia"
    )

    private val savingsKeywords = listOf(
        "akiba", "kibubu", "saving", "savings", "mfuko wa akiba", "mfuko wa dharura",
        "hisa", "utt", "uwekezaji", "invest", "investment",
        "weka akiba", "lengo la akiba", "fungu la akiba"
    )

    private val billKeywords = listOf(
        "bili", "bill", "luku", "umeme", "tanesco", "maji", "dawasa",
        "kodi", "pango", "rent", "fiber", "dstv", "azam", "startimes",
        "bima", "insurance", "tra", "vibali", "leseni", "license",
        "ada", "school", "tuition", "mshahara", "mishahara", "salary",
        "payroll", "subscription"
    )

    /**
     * Personal / daily work expenses taken when going to work:
     * transport, food, internet, airtime, fuel, lunch, etc.
     */
    private val personalDailyExpenseKeywords = listOf(
        "transport", "usafiri", "nauli", "mafuta", "fuel", "petrol", "diesel",
        "bodaboda", "daladala", "bajaji", "uber", "bolt",
        "food", "chakula", "msosi", "lunch", "breakfast", "dinner", "chai", "kahawa",
        "internet", "wifi", "bando", "bundle", "data", "vocha", "airtime", "simu",
        "kazini", "kazi", "matumizi yangu", "matumizi binafsi", "binafsi", "personal"
    )

    private val incomeKeywords = listOf(
        "mauzo", "sale", "sales", "mapato", "income", "malipo", "payment",
        "imeingia", "pesa imeingia", "kuingia", "faida", "profit", "ankara",
        "invoice", "mteja", "client", "ushauri", "consulting", "huduma",
        "service", "kamisheni", "commission", "bonus", "zawadi", "gift",
        "mshahara wangu", "received", "pokea", "imepokelewa", "refund"
    )

    private val otherExpenseKeywords = listOf(
        "matumizi", "expense", "manunuzi", "stock", "duka", "matengenezo", "repair",
        "garage", "matibabu", "hospital", "dawa", "vifaa", "supplies", "stationery",
        "printer", "toner", "nunua", "buy", "bought", "lipa", "paid"
    )

    private val pendingKeywords = listOf(
        "inasubiri", "nasubiri", "nasubiria", "ninasubiri", "ninayosubiri", "ninayosubiria",
        "ninazosubiri", "ninazosubiria", "inayosubiri", "yanayosubiri", "subiri", "subiria",
        "kusubiri", "kusubiria", "unasubiri", "pending", "waiting", "awaiting",
        "bado kuingia", "haijaingia", "haikijaingia", "bado haijaingia", "bado haikijaingia",
        "bado hajalipa", "hajanilipa", "bado kulipwa", "receivable", "payable"
    )

    private val pendingIncomingHints = listOf(
        "kuingia", "ingia", "inaingia", "unaingia", "zinaingia", "inakuja", "unakuja", "zinakuja",
        "mapato", "mteja", "client", "mauzo", "sale", "hajanilipa", "hajapokea", "nalipwa",
        "ninadai", "anadaiwa", "ankara", "invoice", "pokea", "receivable", "incoming", "income"
    )

    private val pendingOutgoingHints = listOf(
        "kulipa", "kutoa", "natakiwa kulipa", "nalipa", "sijalipa", "matumizi", "expense",
        "manunuzi", "supplier", "msambazaji", "payable", "outgoing", "bili", "bill", "deni langu"
    )

    private fun normalize(raw: String): String = raw
        .lowercase(Locale.ROOT)
        .replace(Regex("[._\\-/]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private val slashCommandRegex = Regex("""(?i)^(.*?)(?:\s+my)?\s*/\s*([a-z0-9_\-]+)\s*$""")

    /**
     * Parses universal slash-tag shorthand on ANY random name:
     * - "<name> my/mybill", "<name>/mybilll", "<name>/bill", "<name>/bili" -> My Bills (BILL)
     * - "<name>/household", "<name>/home", "<name>/nyumbani" -> Household Bill (HOUSEHOLD_BILL)
     * - "<name>/invoice", "<name>/ankara", "<name>/inv" -> Invoice / Money In (MONEY_IN + isInvoiceTag)
     * - "<name>/saving", "<name>/savings", "<name>/akiba" -> Savings (SAVINGS)
     * - "<name>/<goal>saving" (e.g. "<name>/rentsaving", "<name>/carsaving") -> Savings with specific goal
     * - "<name>/expense", "<name>/matumizi", "<name>/personal" -> My Expenses (EXPENSE)
     * - "<name>/income", "<name>/mapato", "<name>/mauzo" -> Money In (MONEY_IN)
     *
     * Unrecognized slashes (e.g. "Food / Lunch") are ignored so normal text is never altered.
     */
    fun parseSlashTag(raw: String): SlashTagParseResult {
        val trimmed = raw.trim()
        if (!trimmed.contains('/')) return SlashTagParseResult(cleanName = trimmed)

        val match = slashCommandRegex.find(trimmed) ?: return SlashTagParseResult(cleanName = trimmed)
        val rawBefore = match.groupValues[1].trim()
        val rawTag = match.groupValues[2].trim()
        val lowerTag = rawTag.lowercase(Locale.ROOT)
        // Collapse repeated letters at the end for typo tolerance (e.g. "mybilll" -> "mybill")
        val compactTag = lowerTag
            .replace(Regex("[^a-z0-9]"), "")
            .replace(Regex("([a-z])\\1{2,}"), "$1$1")

        // If the prefix ended with standalone "my" (e.g. "Juma my" or "my"), clean it off
        val cleanedPrefix = rawBefore
            .replace(Regex("(?i)\\s+my$"), "")
            .let { if (it.equals("my", ignoreCase = true)) "" else it }
            .trim()

        // 1. Household tags: /household, /house, /home, /nyumbani, /homebill, /familia
        if (compactTag in setOf("household", "house", "home", "nyumbani", "nyumba", "familia", "family", "homebill", "householdbill") ||
            compactTag.startsWith("household") ||
            compactTag.startsWith("nyumban")
        ) {
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = AutoBucket.HOUSEHOLD_BILL,
                suggestedCategory = HOUSEHOLD_CATEGORY
            )
        }

        // 2. Savings & Named Goal Savings tags: /saving, /savings, /akiba, /rentsaving, /carsaving, /akiba_kodi
        val isPlainSaving = compactTag in setOf("saving", "savings", "save", "akiba", "kibubu")
        val goalPrefixFromSaving = when {
            isPlainSaving -> null
            lowerTag.endsWith("savings") -> lowerTag.removeSuffix("savings").trim('_', '-')
            lowerTag.endsWith("saving") -> lowerTag.removeSuffix("saving").trim('_', '-')
            lowerTag.startsWith("saving_") || lowerTag.startsWith("saving-") ->
                lowerTag.removePrefix("saving").trim('_', '-')
            lowerTag.startsWith("akiba_") || lowerTag.startsWith("akiba-") ->
                lowerTag.removePrefix("akiba").trim('_', '-')
            lowerTag.endsWith("akiba") && lowerTag.length > 5 ->
                lowerTag.removeSuffix("akiba").trim('_', '-')
            else -> null
        }
        if (isPlainSaving || !goalPrefixFromSaving.isNullOrBlank()) {
            val formattedGoal = goalPrefixFromSaving
                ?.takeIf { it.isNotBlank() }
                ?.let { formatSavingsGoalTitle(it) }
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = AutoBucket.SAVINGS,
                suggestedCategory = "Akiba",
                suggestedSavingsGoalTitle = formattedGoal
            )
        }

        // 3. Invoice tags: /invoice, /invoices, /inv, /ankara, /invoce, /invoise
        if (compactTag in setOf("invoice", "invoices", "inv", "ankara", "invoce", "invoise", "invoic") ||
            compactTag.startsWith("invoic") ||
            compactTag.startsWith("ankar")
        ) {
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = AutoBucket.MONEY_IN,
                isInvoiceTag = true,
                suggestedCategory = "Malipo ya ankara"
            )
        }

        // 4. My Bill tags: my/mybill, /mybill, /mybilll, /mybills, /bill, /bills, /bili, /my
        if (compactTag in setOf("mybill", "mybills", "mybil", "bill", "bills", "bili", "my", "luku", "umeme", "maji", "kodi", "rent") ||
            compactTag.startsWith("mybil") ||
            compactTag.startsWith("bill")
        ) {
            val cat = inferBillCategory("$lowerTag $cleanedPrefix")
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = AutoBucket.BILL,
                suggestedCategory = cat
            )
        }

        // 5. Personal Expense tags: /expense, /expenses, /matumizi, /personal, /binafsi, /myexpense
        if (compactTag in setOf("expense", "expenses", "exp", "matumizi", "personal", "binafsi", "myexpense")) {
            val cat = inferExpenseCategory(cleanedPrefix)
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = AutoBucket.EXPENSE,
                suggestedCategory = cat
            )
        }

        // 6. Income tags: /income, /mapato, /mauzo, /sale, /sales
        if (compactTag in setOf("income", "mapato", "mauzo", "sale", "sales")) {
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = AutoBucket.MONEY_IN,
                suggestedCategory = "Mauzo ya bidhaa"
            )
        }

        // 7. Pending Incoming & Outgoing tags:
        // /pendingin, /subirikuingia, /nasubiriakuingia, /receivable -> Pending Income
        // /pendingout, /subirikulipa, /payable -> Pending Expense
        // /pending, /inasubiri, /subiri, /kusubiri, /nasubiri, /waiting -> Pending (type inferred from prefix)
        if (compactTag in setOf("pendingin", "subirikuingia", "nasubirikuingia", "nasubiriakuingia", "kuingiasubiri", "receivable", "waitin")) {
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = AutoBucket.MONEY_IN,
                isPendingTag = true,
                pendingTypeHint = "income",
                suggestedCategory = "Mauzo ya bidhaa"
            )
        }
        if (compactTag in setOf("pendingout", "subirikulipa", "nasubirikulipa", "kulipasubiri", "payable", "waitout")) {
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = AutoBucket.EXPENSE,
                isPendingTag = true,
                pendingTypeHint = "expense",
                suggestedCategory = inferExpenseCategory(cleanedPrefix)
            )
        }
        if (compactTag in setOf("pending", "inasubiri", "subiri", "subiria", "kusubiri", "nasubiri", "nasubiria", "unasubiri", "waiting", "wait")) {
            val normPrefix = normalize(cleanedPrefix)
            val inferredIncome = pendingIncomingHints.any { normPrefix.contains(it) } ||
                !pendingOutgoingHints.any { normPrefix.contains(it) }
            val bucket = if (inferredIncome) AutoBucket.MONEY_IN else AutoBucket.EXPENSE
            val cat = if (inferredIncome) inferIncomeCategory(normPrefix) else inferExpenseCategory(normPrefix)
            return SlashTagParseResult(
                hasSlashTag = true,
                cleanName = cleanedPrefix,
                rawTag = rawTag,
                detectedBucket = bucket,
                isPendingTag = true,
                pendingTypeHint = if (inferredIncome) "income" else "expense",
                suggestedCategory = cat
            )
        }

        return SlashTagParseResult(cleanName = trimmed)
    }

    /**
     * Strips recognized slash-tag suffixes cleanly from any name or description.
     */
    fun stripSlashTag(raw: String): String {
        val parsed = parseSlashTag(raw)
        return if (parsed.hasSlashTag) parsed.cleanName else raw.trim()
    }

    /**
     * Matches an existing SavingsGoalEntity title against a slash-tag goal name (e.g. "Rent Savings" matches "Kodi ya Pango").
     */
    fun matchesSavingsGoal(existingTitle: String, suggestedGoalTitle: String): Boolean {
        val existingNorm = normalize(existingTitle)
        val suggestedNorm = normalize(suggestedGoalTitle)
        if (existingNorm.isBlank() || suggestedNorm.isBlank()) return false
        if (existingNorm == suggestedNorm || existingNorm.contains(suggestedNorm) || suggestedNorm.contains(existingNorm)) {
            return true
        }
        val keyWord = suggestedNorm
            .replace("savings", "")
            .replace("akiba", "")
            .replace("ya", "")
            .trim()
        if (keyWord.length >= 3 && existingNorm.contains(keyWord)) return true
        val synonymGroups = listOf(
            setOf("rent", "kodi", "pango"),
            setOf("emergency", "dharura"),
            setOf("car", "gari", "vehicle"),
            setOf("school", "shule", "ada", "tuition", "education"),
            setOf("house", "nyumba", "ujenzi", "home"),
            setOf("business", "biashara", "mtaji", "capital"),
            setOf("land", "kiwanja", "ardhi", "plot"),
            setOf("equipment", "vifaa", "tools"),
            setOf("travel", "safari")
        )
        val matchedGroup = synonymGroups.firstOrNull { group -> group.any { suggestedNorm.contains(it) } }
        return matchedGroup?.any { existingNorm.contains(it) } == true
    }

    private fun formatSavingsGoalTitle(rawGoalKey: String): String {
        val cleanKey = rawGoalKey.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ").trim()
        return when (cleanKey) {
            "rent", "kodi", "pango" -> "Rent Savings"
            "emergency", "dharura" -> "Emergency Savings"
            "car", "gari" -> "Car Savings"
            "school", "shule", "ada" -> "School Savings"
            "house", "nyumba" -> "House Savings"
            "business", "biashara" -> "Business Savings"
            "land", "kiwanja" -> "Land Savings"
            else -> {
                val pretty = cleanKey.split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                if (pretty.isBlank()) "Akiba Kuu" else "$pretty Savings"
            }
        }
    }

    /**
     * Recognizes Household Bill recipients dynamically from user-saved household names
     * or explicit household wording / slash tags (zero hardcoded example names).
     */
    fun isHouseholdParty(
        party: String,
        learnedHouseholdNames: Set<String> = emptySet()
    ): Boolean {
        val slash = parseSlashTag(party)
        if (slash.hasSlashTag) {
            return slash.detectedBucket == AutoBucket.HOUSEHOLD_BILL
        }
        val norm = normalize(party)
        if (norm.isEmpty()) return false
        if (learnedHouseholdNames.any { normalize(it) == norm }) return true
        return isHouseholdText(norm)
    }

    /**
     * Checks whether description/category text explicitly denotes a Household Bill (money left at home).
     */
    fun isHouseholdText(text: String): Boolean {
        val slash = parseSlashTag(text)
        if (slash.hasSlashTag) {
            return slash.detectedBucket == AutoBucket.HOUSEHOLD_BILL
        }
        val norm = normalize(text)
        if (norm.isEmpty()) return false
        return householdKeywords.any { norm.contains(it) } || homeWordRegex.containsMatchIn(norm)
    }

    /**
     * True if a stored transaction is a Household Bill.
     */
    fun isHouseholdTransaction(txn: TransactionEntity): Boolean {
        if (txn.isIncome) return false
        // Explicit user-chosen Personal expense or Personal bill ALWAYS overrides household text/category heuristics
        if (txn.source == PERSONAL_EXPENSE_SOURCE || txn.source == "bill") return false
        if (txn.source == HOUSEHOLD_SOURCE) return true
        if (txn.category.equals(HOUSEHOLD_CATEGORY, ignoreCase = true) ||
            txn.category.equals("Bili ya Nyumbani", ignoreCase = true)
        ) return true
        return isHouseholdText("${txn.description} ${txn.category} ${txn.party}")
    }

    /**
     * True if a bill entry belongs to Household Bills.
     * Respects explicit [BillEntity.billScope] first so Household Bills can use any real category
     * (e.g. LUKU / Water / Rent / Food) without leaking into Personal Bills and vice versa.
     */
    fun isHouseholdBill(bill: BillEntity): Boolean {
        when (normalizeBillScope(bill.billScope)) {
            BILL_SCOPE_HOUSEHOLD -> return true
            BILL_SCOPE_PERSONAL -> return false
        }
        if (bill.category.equals(HOUSEHOLD_CATEGORY, ignoreCase = true) ||
            bill.category.equals("Bili ya Nyumbani", ignoreCase = true)
        ) return true
        return isHouseholdText("${bill.name} ${bill.category} ${bill.payee}")
    }

    /**
     * True if a stored transaction is a Savings deposit/withdrawal (Akiba).
     * Savings deposits are deducted normally from the system balance while clearly tagged as Akiba.
     */
    fun isSavingsTransaction(txn: TransactionEntity): Boolean {
        if (isHouseholdTransaction(txn)) return false
        if (isWalletTransfer(txn) || isWalletBalanceSync(txn)) return false
        if (txn.source == "savings") return true
        // Income transactions are ONLY savings withdrawals when explicitly tagged with source == "savings"
        // (never treat a manual client deposit or sale as a savings withdrawal)
        if (txn.isIncome) return false
        // Explicit user-chosen personal expenses, bills, network fees, or Depends spends are never hijacked into savings
        if (txn.source == PERSONAL_EXPENSE_SOURCE ||
            txn.source == "bill" ||
            txn.source == NETWORK_FEE_SOURCE ||
            txn.source == DEPENDS_SOURCE
        ) return false
        if (txn.category.equals("Akiba", ignoreCase = true) || txn.category.equals("Savings", ignoreCase = true)) {
            return true
        }
        val norm = normalize("${txn.description} ${txn.category}")
        return savingsKeywords.any { norm.contains(it) }
    }

    /**
     * Checks whether text explicitly describes a transaction waiting to come in or be paid (Pending).
     */
    fun isPendingText(text: String): Boolean {
        val slash = parseSlashTag(text)
        if (slash.hasSlashTag && slash.isPendingTag) return true
        val norm = normalize(text)
        if (norm.isEmpty()) return false
        return pendingKeywords.any { norm.contains(it) }
    }

    fun classifyText(
        description: String,
        category: String = "",
        party: String = "",
        explicitType: String? = null,
        learnedHouseholdNames: Set<String> = emptySet()
    ): AutoClassificationResult {
        // 0. Universal Slash-Tag Auto-Routing (works with ANY random name in Party OR Description!)
        val partySlash = parseSlashTag(party)
        val descSlash = parseSlashTag(description)
        val activeSlash = when {
            partySlash.hasSlashTag && partySlash.detectedBucket != null -> partySlash
            descSlash.hasSlashTag && descSlash.detectedBucket != null -> descSlash
            else -> null
        }
        if (activeSlash != null && activeSlash.detectedBucket != null) {
            val tagBucket = activeSlash.detectedBucket
            val cleanName = activeSlash.cleanName.ifBlank {
                if (activeSlash === descSlash) stripSlashTag(party) else stripSlashTag(description)
            }
            val namePrefixSw = if (cleanName.isNotBlank()) "($cleanName) " else ""
            val namePrefixEn = if (cleanName.isNotBlank()) "($cleanName) " else ""
            val txnType = when {
                activeSlash.pendingTypeHint != null -> activeSlash.pendingTypeHint
                tagBucket == AutoBucket.MONEY_IN -> "income"
                else -> "expense"
            }
            val resolvedCat = activeSlash.suggestedCategory ?: when (tagBucket) {
                AutoBucket.HOUSEHOLD_BILL -> HOUSEHOLD_CATEGORY
                AutoBucket.SAVINGS -> "Akiba"
                AutoBucket.MONEY_IN -> if (activeSlash.isInvoiceTag) "Malipo ya ankara" else "Mauzo ya bidhaa"
                AutoBucket.BILL, AutoBucket.HIGH_BILL_TODAY -> inferBillCategory("$description $party")
                AutoBucket.EXPENSE -> inferExpenseCategory("$description $party")
            }
            val (reasonSw, reasonEn) = when {
                activeSlash.isPendingTag && txnType == "income" -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kama MUAMALA UNAOSUBIRI KUINGIA — kiasi kilichopokelewa kitasawazishwa na salio litabaki.",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}detected as PENDING INCOMING — received amount auto-syncs and remaining stays tracked."
                )
                activeSlash.isPendingTag -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kama MUAMALA UNAOSUBIRI KULIPA.",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}detected as PENDING OUTGOING."
                )
                activeSlash.isInvoiceTag -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kiotomatiki kama ANKARA — itarekodiwa kwenye Ankara na Mapato.",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}auto-routed as INVOICE — recorded under Invoices and Income."
                )
                tagBucket == AutoBucket.SAVINGS && !activeSlash.suggestedSavingsGoalTitle.isNullOrBlank() -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kiotomatiki kama AKIBA (${activeSlash.suggestedSavingsGoalTitle}).",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}auto-routed to SAVINGS goal (${activeSlash.suggestedSavingsGoalTitle})."
                )
                tagBucket == AutoBucket.SAVINGS -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kiotomatiki kama AKIBA — itakatwa kawaida na kuhifadhiwa kwenye Akiba.",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}auto-routed to SAVINGS — deducted and stored in Savings vault."
                )
                tagBucket == AutoBucket.HOUSEHOLD_BILL -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kiotomatiki kama BILI YA NYUMBANI.",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}auto-routed to HOUSEHOLD BILL."
                )
                tagBucket == AutoBucket.BILL -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kiotomatiki kama BILI ZANGU.",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}auto-routed to MY BILLS."
                )
                tagBucket == AutoBucket.EXPENSE -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kiotomatiki kama MATUMIZI YANGU.",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}auto-routed to MY EXPENSES."
                )
                else -> Pair(
                    "Alama /${activeSlash.rawTag} ${namePrefixSw}imetambuliwa kiotomatiki kama PESA KUINGIA.",
                    "Tag /${activeSlash.rawTag} ${namePrefixEn}auto-routed to MONEY IN."
                )
            }
            return AutoClassificationResult(
                bucket = tagBucket,
                suggestedTxnType = txnType,
                suggestedCategory = resolvedCat,
                reasonSw = reasonSw,
                reasonEn = reasonEn,
                slashTag = activeSlash,
                isPendingDetected = activeSlash.isPendingTag
            )
        }

        val userText = normalize("$description $party")
        val text = normalize("$description $party $category")
        val partyIsHousehold = isHouseholdParty(party, learnedHouseholdNames)

        // 0b. Pending Incoming / Outgoing phrases ("inasubiri kuingia", "nasubiri kulipa", n.k.)
        if (isPendingText(userText) || isPendingText(text)) {
            val userHasInHint = pendingIncomingHints.any { userText.contains(it) }
            val userHasOutHint = pendingOutgoingHints.any { userText.contains(it) } ||
                partyIsHousehold ||
                isHouseholdText(userText)
            val isExplicitIn = userHasInHint ||
                (!userHasOutHint && (pendingIncomingHints.any { text.contains(it) } || explicitType == "income"))
            val isExplicitOut = userHasOutHint ||
                (!userHasInHint && (pendingOutgoingHints.any { text.contains(it) } || explicitType == "expense"))
            val pendingType = when {
                userHasInHint && !userHasOutHint -> "income"
                userHasOutHint && !userHasInHint -> "expense"
                isExplicitIn && !isExplicitOut -> "income"
                isExplicitOut && !isExplicitIn -> "expense"
                else -> "income"
            }
            val bucket = when {
                pendingType == "income" -> AutoBucket.MONEY_IN
                partyIsHousehold || isHouseholdText(text) -> AutoBucket.HOUSEHOLD_BILL
                else -> AutoBucket.EXPENSE
            }
            val cat = when {
                bucket == AutoBucket.HOUSEHOLD_BILL -> HOUSEHOLD_CATEGORY
                pendingType == "income" -> inferIncomeCategory(userText.ifBlank { text })
                else -> inferExpenseCategory(userText.ifBlank { text })
            }
            return AutoClassificationResult(
                bucket = bucket,
                suggestedTxnType = pendingType,
                suggestedCategory = cat,
                reasonSw = if (pendingType == "income") {
                    "Imetambuliwa kama MAPATO YANAYOSUBIRI KUINGIA (Income) — kiasi kilichopokelewa kinaingia kwenye Mapato na Dashibodi kiotomatiki."
                } else {
                    "Imetambuliwa kama MALIPO YANAYOSUBIRI KULIPA — kiasi kilicholipwa kitasawazishwa na baki itaendelea kufuatiliwa."
                },
                reasonEn = if (pendingType == "income") {
                    "Detected as PENDING INCOMING (Income) — received amount auto-syncs to Income & Dashboard while remaining stays tracked."
                } else {
                    "Detected as PENDING OUTGOING — any amount paid so far auto-syncs while remaining stays tracked."
                },
                isPendingDetected = true
            )
        }

        // 1. Household Bill ALWAYS has highest priority:
        // deducted normally from system balance while clearly tagged & saved as Household Bill
        if (partyIsHousehold || isHouseholdText(text)) {
            val reasonSw = if (partyIsHousehold && party.isNotBlank()) {
                "Jina \"${party.trim()}\" limetambuliwa kama BILI YA NYUMBANI — inakatwa kwenye mfumo na kuhifadhiwa kama Bili ya Nyumbani."
            } else {
                "Imetambuliwa kama BILI YA NYUMBANI — inakatwa kwenye mfumo na kuhifadhiwa kama Bili ya Nyumbani."
            }
            val reasonEn = if (partyIsHousehold && party.isNotBlank()) {
                "Name \"${party.trim()}\" recognized as HOUSEHOLD BILL — deducted in the system and saved under Household Bills."
            } else {
                "Auto-detected as HOUSEHOLD BILL — deducted in the system and saved under Household Bills."
            }
            return AutoClassificationResult(
                bucket = AutoBucket.HOUSEHOLD_BILL,
                suggestedTxnType = "expense",
                suggestedCategory = HOUSEHOLD_CATEGORY,
                reasonSw = reasonSw,
                reasonEn = reasonEn
            )
        }

        // 2. Savings (Akiba) — deducted normally from system balance & stored in Savings vault
        if (savingsKeywords.any { text.contains(it) }) {
            return AutoClassificationResult(
                bucket = AutoBucket.SAVINGS,
                suggestedTxnType = "expense",
                suggestedCategory = "Akiba",
                reasonSw = "Imetambuliwa kama AKIBA — inakatwa kwenye mfumo kawaida na kuhifadhiwa kwenye mfuko wa akiba.",
                reasonEn = "Auto-detected as SAVINGS — deducted normally from system balance and stored in Savings vault."
            )
        }

        // 3. Personal Daily Expenses (Transport, Food, Internet, Work pocket money)
        if (personalDailyExpenseKeywords.any { text.contains(it) }) {
            val cat = inferExpenseCategory(text)
            val catSw = FormatUtils.localizedCategory(cat, AppLanguage.SW)
            val catEn = FormatUtils.localizedCategory(cat, AppLanguage.EN)
            return AutoClassificationResult(
                bucket = AutoBucket.EXPENSE,
                suggestedTxnType = "expense",
                suggestedCategory = cat,
                reasonSw = "Imetambuliwa kama MATUMIZI YANGU ($catSw) — matumizi binafsi ya kazi na kila siku.",
                reasonEn = "Auto-detected as MY EXPENSES ($catEn) — personal daily/work spending."
            )
        }

        // 4. Explicit Bills (LUKU, Kodi, Maji, Bili, Fiber, TRA, n.k.)
        if (billKeywords.any { text.contains(it) }) {
            val cat = inferBillCategory(text)
            val catSw = FormatUtils.localizedCategory(cat, AppLanguage.SW)
            val catEn = FormatUtils.localizedCategory(cat, AppLanguage.EN)
            return AutoClassificationResult(
                bucket = AutoBucket.BILL,
                suggestedTxnType = "expense",
                suggestedCategory = cat,
                reasonSw = "Imetambuliwa kiotomatiki kama BILI ZANGU ($catSw) — imetenganishwa na Bili ya Nyumbani.",
                reasonEn = "Auto-detected as MY BILLS ($catEn) — separated from Household Bills."
            )
        }

        // 6. Money In (Income)
        if (incomeKeywords.any { text.contains(it) }) {
            val cat = inferIncomeCategory(text)
            val catSw = FormatUtils.localizedCategory(cat, AppLanguage.SW)
            val catEn = FormatUtils.localizedCategory(cat, AppLanguage.EN)
            return AutoClassificationResult(
                bucket = AutoBucket.MONEY_IN,
                suggestedTxnType = "income",
                suggestedCategory = cat,
                reasonSw = "Imetambuliwa kiotomatiki kama PESA KUINGIA ($catSw).",
                reasonEn = "Auto-detected as MONEY IN ($catEn)."
            )
        }

        // 7. Other Personal/Business Expenses
        if (otherExpenseKeywords.any { text.contains(it) }) {
            val cat = inferExpenseCategory(text)
            val catSw = FormatUtils.localizedCategory(cat, AppLanguage.SW)
            val catEn = FormatUtils.localizedCategory(cat, AppLanguage.EN)
            return AutoClassificationResult(
                bucket = AutoBucket.EXPENSE,
                suggestedTxnType = "expense",
                suggestedCategory = cat,
                reasonSw = "Imetambuliwa kiotomatiki kama MATUMIZI YANGU ($catSw).",
                reasonEn = "Auto-detected as MY EXPENSES ($catEn)."
            )
        }

        // 8. Fallback to explicit type or default
        return if (explicitType == "expense") {
            AutoClassificationResult(
                bucket = AutoBucket.EXPENSE,
                suggestedTxnType = "expense",
                suggestedCategory = category.ifBlank { "Matumizi mengine" },
                reasonSw = "Imeainishwa kama MATUMIZI YANGU (pesa kutoka).",
                reasonEn = "Classified as MY EXPENSES (money out)."
            )
        } else {
            AutoClassificationResult(
                bucket = AutoBucket.MONEY_IN,
                suggestedTxnType = "income",
                suggestedCategory = category.ifBlank { "Mauzo ya bidhaa" },
                reasonSw = "Imeainishwa kama PESA KUINGIA (mapato).",
                reasonEn = "Classified as MONEY IN (income)."
            )
        }
    }

    /**
     * Classifies an existing stored transaction into its true accounting bucket.
     */
    fun classifyTransaction(txn: TransactionEntity): AutoBucket {
        if (isHouseholdTransaction(txn)) {
            return AutoBucket.HOUSEHOLD_BILL
        }
        if (isSavingsTransaction(txn)) {
            return AutoBucket.SAVINGS
        }
        if (txn.source == "bill") {
            return AutoBucket.BILL
        }
        if (txn.isIncome) {
            return AutoBucket.MONEY_IN
        }
        return classifyText(
            description = txn.description,
            category = txn.category,
            party = txn.party,
            explicitType = "expense"
        ).bucket
    }

    /**
     * Computes a complete zero-loss summary across every financial table in Room.
     * Clearly tags and separates Household Bills from Personal Expenses and Personal Bills,
     * while keeping 0% cash balance loss.
     */
    fun computeZeroLossSummary(
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        invoices: List<InvoiceWithItems>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsLogs: List<SavingsLogEntity>,
        currency: String = "TZS",
        pendingTransactions: List<PendingTransactionEntity> = emptyList(),
        period: tz.mengidata.app.i18n.PeriodFilter = tz.mengidata.app.i18n.PeriodFilter.ALL,
        pastMonthKey: String = "",
        referenceDateIso: String = FormatUtils.todayIso()
    ): ZeroLossLedgerSummary {
        val today = tz.mengidata.app.system.SystemStabilityEngine.sanitizeIsoDate(referenceDateIso)
        val referenceDate = runCatching { java.time.LocalDate.parse(today.take(10)) }
            .getOrElse { java.time.LocalDate.now() }
        val resolvedPastMonthKey = FormatUtils.resolvePastMonthKey(pastMonthKey, referenceDate)
        val isAllTime = period == tz.mengidata.app.i18n.PeriodFilter.ALL
        val isPastMonthView = period == tz.mengidata.app.i18n.PeriodFilter.LAST_MONTHS

        val scopedTransactions = if (isAllTime) {
            transactions
        } else {
            transactions.filter { FormatUtils.isDateInPeriod(it.date, period, resolvedPastMonthKey, referenceDate) }
        }
        val scopedBills = if (isAllTime) {
            bills
        } else {
            bills.filter { b ->
                val rawDate = when {
                    b.paid && b.paidDate.isNotBlank() -> b.paidDate
                    b.dueDate.isNotBlank() -> b.dueDate
                    else -> b.createdAt
                }
                val billDate = BillsComparisonEngine.normalizeDayIso(rawDate, today)
                FormatUtils.isDateInPeriod(billDate, period, resolvedPastMonthKey, referenceDate)
            }
        }
        val scopedInvoices = if (isAllTime) {
            invoices
        } else {
            invoices.filter { inv ->
                val invDate = inv.invoice.issueDate.ifBlank { inv.invoice.createdAt.take(10) }
                FormatUtils.isDateInPeriod(invDate, period, resolvedPastMonthKey, referenceDate)
            }
        }
        val scopedSavingsLogs = if (isAllTime) {
            savingsLogs
        } else {
            savingsLogs.filter { FormatUtils.isDateInPeriod(it.date, period, resolvedPastMonthKey, referenceDate) }
        }
        val scopedPendingTransactions = if (isAllTime) {
            pendingTransactions
        } else {
            pendingTransactions.filter { p ->
                val pDate = p.expectedDate.ifBlank { p.createdAt.take(10) }
                FormatUtils.isDateInPeriod(pDate, period, resolvedPastMonthKey, referenceDate)
            }
        }

        val txnsById = scopedTransactions.associateBy { it.id }
        val allTxnsById = transactions.associateBy { it.id }
        val txnIds = txnsById.keys

        // Verify zero-loss sync integrity for paid bills, paid invoices & paid/partial pending transactions (including amount/type drift)
        val missingBillLinks = scopedBills.count { b ->
            val amt = FinancialMathEngine.safeMoney(b.amount)
            val linked = b.linkedTxnId?.let { allTxnsById[it] }
            b.paid && (linked == null || abs(FinancialMathEngine.safeMoney(linked.amount) - amt) > 0.005)
        }
        val missingInvoiceLinks = scopedInvoices.count { inv ->
            val expectedIncomePaid = FinancialMathEngine.safeMoney(inv.effectiveLedgerIncomePaid)
            val linked = inv.invoice.linkedTxnId?.let { allTxnsById[it] }
            !inv.isDraft && expectedIncomePaid > 0.005 &&
                (linked == null || abs(FinancialMathEngine.safeMoney(linked.amount) - expectedIncomePaid) > 0.005)
        }
        val missingPendingLinks = scopedPendingTransactions.count { p ->
            val paid = p.effectivePaidAmount
            val linked = p.linkedTxnId?.let { allTxnsById[it] }
            (paid > 0.005 && (linked == null || abs(FinancialMathEngine.safeMoney(linked.amount) - paid) > 0.005 || linked.type != p.type)) ||
                (paid <= 0.005 && linked != null && linked.source == "pending")
        }
        val pendingPaidSynced = FinancialMathEngine.sumMoneyOf(scopedPendingTransactions) { it.effectivePaidAmount }
        val pendingIncomingItems = scopedPendingTransactions.filter { it.isIncome }
        val pendingOutgoingItems = scopedPendingTransactions.filter { !it.isIncome }
        val pendingIncomingTotal = FinancialMathEngine.sumMoneyOf(pendingIncomingItems) { it.amount }
        val pendingIncomingReceived = FinancialMathEngine.sumMoneyOf(pendingIncomingItems) { it.effectivePaidAmount }
        val pendingIncomingCount = pendingIncomingItems.count { !it.isFullyPaid }
        val pendingOutgoingTotal = FinancialMathEngine.sumMoneyOf(pendingOutgoingItems) { it.amount }
        val pendingOutgoingPaid = FinancialMathEngine.sumMoneyOf(pendingOutgoingItems) { it.effectivePaidAmount }
        val pendingOutgoingCount = pendingOutgoingItems.count { !it.isFullyPaid }
        val pendingRemainingReceivable = FinancialMathEngine.sumMoneyOf(pendingIncomingItems.filter { !it.isFullyPaid }) { it.remainingAmount }
        val pendingRemainingPayable = FinancialMathEngine.sumMoneyOf(pendingOutgoingItems.filter { !it.isFullyPaid }) { it.remainingAmount }

        var operatingIncomeDec = java.math.BigDecimal.ZERO
        var savingsWithdrawalsDec = java.math.BigDecimal.ZERO
        var householdTxnDec = java.math.BigDecimal.ZERO
        var todayHouseholdTxnDec = java.math.BigDecimal.ZERO
        var householdTxnCount = 0
        var totalNetworkFeesDec = java.math.BigDecimal.ZERO
        var totalDependsSpentDec = java.math.BigDecimal.ZERO
        var totalCoreExpensesDec = java.math.BigDecimal.ZERO
        var billsPaidViaTxnsDec = java.math.BigDecimal.ZERO
        var totalSavingsDepositedDec = java.math.BigDecimal.ZERO
        var balanceSyncNetDec = java.math.BigDecimal.ZERO
        var todayMoneyInDec = java.math.BigDecimal.ZERO
        var todayExpensesTotalDec = java.math.BigDecimal.ZERO

        for (t in scopedTransactions) {
            val amtDec = FinancialMathEngine.toSafeDecimal(t.amount)
            if (amtDec.signum() <= 0) continue
            val isToday = !isPastMonthView && t.date == today
            when (classifyLedgerFlow(t)) {
                LedgerFlowKind.WALLET_TRANSFER -> Unit
                LedgerFlowKind.BALANCE_SYNC -> {
                    balanceSyncNetDec = if (t.isIncome) {
                        balanceSyncNetDec.add(amtDec)
                    } else {
                        balanceSyncNetDec.subtract(amtDec)
                    }
                }
                LedgerFlowKind.OPERATING_INCOME -> {
                    operatingIncomeDec = operatingIncomeDec.add(amtDec)
                    if (isToday) todayMoneyInDec = todayMoneyInDec.add(amtDec)
                }
                LedgerFlowKind.SAVINGS_WITHDRAWAL_IN -> {
                    savingsWithdrawalsDec = savingsWithdrawalsDec.add(amtDec)
                    if (isToday) todayMoneyInDec = todayMoneyInDec.add(amtDec)
                }
                LedgerFlowKind.HOUSEHOLD_OUT -> {
                    householdTxnDec = householdTxnDec.add(amtDec)
                    householdTxnCount++
                    if (isToday) todayHouseholdTxnDec = todayHouseholdTxnDec.add(amtDec)
                }
                LedgerFlowKind.NETWORK_FEE_OUT -> {
                    totalNetworkFeesDec = totalNetworkFeesDec.add(amtDec)
                    if (isToday) todayExpensesTotalDec = todayExpensesTotalDec.add(amtDec)
                }
                LedgerFlowKind.DEPENDS_SPEND_OUT -> {
                    totalDependsSpentDec = totalDependsSpentDec.add(amtDec)
                    if (isToday) todayExpensesTotalDec = todayExpensesTotalDec.add(amtDec)
                }
                LedgerFlowKind.DIRECT_EXPENSE_OUT -> {
                    totalCoreExpensesDec = totalCoreExpensesDec.add(amtDec)
                    if (isToday) todayExpensesTotalDec = todayExpensesTotalDec.add(amtDec)
                }
                LedgerFlowKind.BILL_OUT -> {
                    billsPaidViaTxnsDec = billsPaidViaTxnsDec.add(amtDec)
                }
                LedgerFlowKind.SAVINGS_DEPOSIT_OUT -> {
                    totalSavingsDepositedDec = totalSavingsDepositedDec.add(amtDec)
                }
            }
        }

        val operatingIncome = FinancialMathEngine.roundNonNegativeMoney(operatingIncomeDec)
        val savingsWithdrawalsTxn = FinancialMathEngine.roundNonNegativeMoney(savingsWithdrawalsDec)
        val totalMoneyIn = FinancialMathEngine.addMoney(operatingIncome, savingsWithdrawalsTxn)

        // Household Bills — clearly tagged and tracked (including any unsynced paid household bill)
        val unsyncedPaidHouseholdBills = scopedBills.filter {
            it.paid && isHouseholdBill(it) && (it.linkedTxnId.isNullOrBlank() || it.linkedTxnId !in txnIds)
        }
        val totalHouseholdBills = FinancialMathEngine.addMoney(
            FinancialMathEngine.roundNonNegativeMoney(householdTxnDec),
            FinancialMathEngine.sumMoneyOf(unsyncedPaidHouseholdBills) { it.amount }
        )
        val todayHouseholdBills = if (isPastMonthView) {
            0.0
        } else {
            FinancialMathEngine.addMoney(
                FinancialMathEngine.roundNonNegativeMoney(todayHouseholdTxnDec),
                FinancialMathEngine.sumMoneyOf(
                    unsyncedPaidHouseholdBills.filter { it.paidDate == today || it.dueDate == today }
                ) { it.amount }
            )
        }
        val householdBillsCount = householdTxnCount + unsyncedPaidHouseholdBills.size

        val totalNetworkFees = FinancialMathEngine.roundNonNegativeMoney(totalNetworkFeesDec)
        val totalDependsSpent = FinancialMathEngine.roundNonNegativeMoney(totalDependsSpentDec)
        val totalCoreExpenses = FinancialMathEngine.roundNonNegativeMoney(totalCoreExpensesDec)
        val directExpenses = FinancialMathEngine.addAllMoney(totalCoreExpenses, totalNetworkFees, totalDependsSpent)

        // Personal / Business Bills Paid (EXCLUDING household bills)
        val billsPaidViaTxns = FinancialMathEngine.roundNonNegativeMoney(billsPaidViaTxnsDec)
        val unsyncedPaidBills = FinancialMathEngine.sumMoneyOf(
            scopedBills.filter { it.paid && !isHouseholdBill(it) && (it.linkedTxnId.isNullOrBlank() || it.linkedTxnId !in txnIds) }
        ) { it.amount }
        val totalBillsPaid = FinancialMathEngine.addMoney(billsPaidViaTxns, unsyncedPaidBills)
        val totalBillsUnpaid = FinancialMathEngine.sumMoneyOf(scopedBills.filter { !it.paid }) { it.amount }

        val totalSavingsDeposited = FinancialMathEngine.roundNonNegativeMoney(totalSavingsDepositedDec)
        val netSavingsBalance = if (isAllTime) {
            FinancialMathEngine.sumMoneyOf(savingsGoals) { it.currentAmount }
        } else {
            val activeGoalIds = savingsGoals.mapTo(HashSet()) { it.id }
            val activeLogs = if (activeGoalIds.isNotEmpty()) {
                scopedSavingsLogs.filter { it.savingsId in activeGoalIds }
            } else {
                scopedSavingsLogs
            }
            if (activeLogs.isNotEmpty()) {
                val dep = FinancialMathEngine.sumMoneyOf(activeLogs.filter { it.type != "withdraw" }) { it.amount }
                val wdr = FinancialMathEngine.sumMoneyOf(activeLogs.filter { it.type == "withdraw" }) { it.amount }
                FinancialMathEngine.subtractNonNegative(dep, wdr)
            } else {
                FinancialMathEngine.subtractNonNegative(totalSavingsDeposited, savingsWithdrawalsTxn)
            }
        }

        // Real money out strictly excludes Savings deposits (internal vault reserve)
        val realMoneyOut = FinancialMathEngine.addAllMoney(
            directExpenses,
            totalBillsPaid,
            totalHouseholdBills
        )
        val realNetOperatingBalance = FinancialMathEngine.subtractMoney(operatingIncome, realMoneyOut)

        // Zero-loss total money out includes every bucket (Personal, Bills, Household, Savings) so cash balance never loses a shilling
        val totalMoneyOut = FinancialMathEngine.addAllMoney(
            directExpenses,
            totalBillsPaid,
            totalHouseholdBills,
            totalSavingsDeposited
        )
        val verifiedCashBalance = FinancialMathEngine.subtractMoney(totalMoneyIn, totalMoneyOut)
        val balanceSyncNetAdjustment = FinancialMathEngine.roundMoney(balanceSyncNetDec)
        val actualWalletCashTotal = FinancialMathEngine.addSigned(verifiedCashBalance, balanceSyncNetAdjustment)
        val totalNetWorthWithSavings = FinancialMathEngine.addSigned(actualWalletCashTotal, netSavingsBalance)

        val todayMoneyIn = FinancialMathEngine.roundNonNegativeMoney(todayMoneyInDec)
        val todayExpensesTotal = FinancialMathEngine.roundNonNegativeMoney(todayExpensesTotalDec)

        // High Bill Today detection (for personal/business bills — excluding household bills)
        val nonHouseholdBills = scopedBills.filter { !isHouseholdBill(it) }
        val todayBills = if (isPastMonthView) {
            emptyList()
        } else {
            nonHouseholdBills.filter { b ->
                b.dueDate == today || b.paidDate == today || (b.createdAt == today && !b.paid)
            }
        }
        val todayBillsTotal = FinancialMathEngine.sumMoneyOf(todayBills) { it.amount }
        val averageBillAmount = if (nonHouseholdBills.isNotEmpty()) {
            FinancialMathEngine.divideMoney(
                FinancialMathEngine.sumMoneyOf(nonHouseholdBills) { it.amount },
                nonHouseholdBills.size.toDouble()
            )
        } else {
            0.0
        }
        val highBillThreshold = max(100_000.0, FinancialMathEngine.multiplyMoney(averageBillAmount, 1.25))

        val highBillIds = mutableSetOf<String>()
        nonHouseholdBills.forEach { b ->
            val cleanAmt = FinancialMathEngine.safeMoney(b.amount)
            val isToday = !isPastMonthView && (b.dueDate == today || b.paidDate == today || b.createdAt == today)
            if (isToday && (cleanAmt >= highBillThreshold || todayBillsTotal >= highBillThreshold)) {
                highBillIds += b.id
            } else if (b.isOverdue && cleanAmt >= highBillThreshold) {
                highBillIds += b.id
            }
        }

        val isTodayBillHigh = !isPastMonthView && todayBills.isNotEmpty() && (
            todayBillsTotal >= highBillThreshold ||
                (todayMoneyIn > 0.0 && todayBillsTotal > FinancialMathEngine.multiplyMoney(todayMoneyIn, 0.5))
            )

        val highBillAlertSw = if (isTodayBillHigh) {
            "Tahadhari: Bili za leo (${FormatUtils.formatMoney(todayBillsTotal, currency)}) zimekuwa kubwa sana kuliko wastani!"
        } else {
            ""
        }
        val highBillAlertEn = if (isTodayBillHigh) {
            "Alert: Today's bills (${FormatUtils.formatMoney(todayBillsTotal, currency)}) are unusually high!"
        } else {
            ""
        }

        return ZeroLossLedgerSummary(
            totalMoneyIn = totalMoneyIn,
            operatingIncome = operatingIncome,
            savingsWithdrawalsIn = savingsWithdrawalsTxn,
            totalDirectExpenses = directExpenses,
            totalCoreExpenses = totalCoreExpenses,
            totalNetworkFees = totalNetworkFees,
            totalDependsSpent = totalDependsSpent,
            totalBillsPaid = totalBillsPaid,
            totalBillsUnpaid = totalBillsUnpaid,
            totalHouseholdBills = totalHouseholdBills,
            todayHouseholdBills = todayHouseholdBills,
            householdBillsCount = householdBillsCount,
            totalSavingsDeposited = totalSavingsDeposited,
            netSavingsBalance = netSavingsBalance,
            realMoneyOut = realMoneyOut,
            realNetOperatingBalance = realNetOperatingBalance,
            totalMoneyOut = totalMoneyOut,
            verifiedCashBalance = verifiedCashBalance,
            balanceSyncNetAdjustment = balanceSyncNetAdjustment,
            actualWalletCashTotal = actualWalletCashTotal,
            totalNetWorthWithSavings = totalNetWorthWithSavings,
            todayMoneyIn = todayMoneyIn,
            todayExpensesTotal = todayExpensesTotal,
            todayBillsTotal = todayBillsTotal,
            todayBillsCount = todayBills.size,
            averageBillAmount = averageBillAmount,
            highBillThreshold = highBillThreshold,
            isTodayBillHigh = isTodayBillHigh,
            highBillIds = highBillIds,
            highBillAlertSw = highBillAlertSw,
            highBillAlertEn = highBillAlertEn,
            pendingPaidSynced = pendingPaidSynced,
            pendingRemainingReceivable = pendingRemainingReceivable,
            pendingRemainingPayable = pendingRemainingPayable,
            pendingIncomingTotal = pendingIncomingTotal,
            pendingIncomingReceived = pendingIncomingReceived,
            pendingIncomingCount = pendingIncomingCount,
            pendingOutgoingTotal = pendingOutgoingTotal,
            pendingOutgoingPaid = pendingOutgoingPaid,
            pendingOutgoingCount = pendingOutgoingCount,
            totalRecordsCount = scopedTransactions.size + scopedBills.size + scopedInvoices.size + scopedSavingsLogs.size + scopedPendingTransactions.size,
            missingSyncCount = missingBillLinks + missingInvoiceLinks + missingPendingLinks
        )
    }

    private fun inferBillCategory(text: String): String = when {
        text.contains("luku") || text.contains("umeme") || text.contains("maji") || text.contains("tanesco") || text.contains("dawasa") -> "Umeme & maji"
        text.contains("kodi") && (text.contains("pango") || text.contains("nyumba") || text.contains("ofisi") || text.contains("rent")) -> "Kodi ya pango"
        text.contains("rent") || text.contains("pango") -> "Kodi ya pango"
        text.contains("tra") || text.contains("kodi") || text.contains("leseni") || text.contains("vibali") -> "Kodi & vibali"
        text.contains("fiber") || text.contains("dstv") || text.contains("azam") || text.contains("subscription") -> "Internet & simu"
        text.contains("mshahara") || text.contains("mishahara") || text.contains("salary") -> "Mishahara"
        else -> "Matumizi mengine"
    }

    private fun inferIncomeCategory(text: String): String = when {
        text.contains("ankara") || text.contains("invoice") -> "Malipo ya ankara"
        text.contains("ushauri") || text.contains("consult") -> "Ushauri"
        text.contains("huduma") || text.contains("service") -> "Huduma"
        text.contains("kamisheni") || text.contains("commission") -> "Kamisheni"
        text.contains("mauzo") || text.contains("sale") -> "Mauzo ya bidhaa"
        else -> "Mapato mengine"
    }

    private fun inferExpenseCategory(text: String): String = when {
        text.contains("stock") || text.contains("manunuzi") || text.contains("bidhaa") -> "Manunuzi / stock"
        text.contains("mafuta") || text.contains("fuel") || text.contains("nauli") || text.contains("usafiri") || text.contains("transport") ||
            text.contains("bodaboda") || text.contains("daladala") || text.contains("bajaji") || text.contains("uber") || text.contains("bolt") -> "Usafiri"
        text.contains("food") || text.contains("chakula") || text.contains("msosi") || text.contains("lunch") ||
            text.contains("breakfast") || text.contains("dinner") || text.contains("chai") || text.contains("kahawa") -> "Chakula"
        text.contains("internet") || text.contains("wifi") || text.contains("bando") || text.contains("bundle") ||
            text.contains("data") || text.contains("vocha") || text.contains("airtime") || text.contains("simu") -> "Internet & simu"
        text.contains("matengenezo") || text.contains("repair") || text.contains("garage") -> "Matengenezo"
        text.contains("matangazo") || text.contains("ads") || text.contains("marketing") -> "Masoko & matangazo"
        else -> "Matumizi mengine"
    }

    /**
     * Builds the mirrored [TransactionEntity] for a partially paid, fully paid, or completed
     * [PendingTransactionEntity] so every shilling recognized updates Dashboard, Balance,
     * Category Analytics, Business Health, and Statement PDFs identically.
     */
    fun buildPendingSyncTransaction(
        pending: PendingTransactionEntity,
        txnId: String,
        txnDate: String,
        currency: String = "TZS",
        completedToLedger: Boolean = false,
        existingCreatedAt: String = ""
    ): TransactionEntity {
        val cleanTotal = if (pending.amount.isFinite()) max(pending.amount, 0.0) else 0.0
        val cleanAmount = if (completedToLedger) cleanTotal else pending.effectivePaidAmount
        val cleanType = if (pending.type == "income") "income" else "expense"
        val isHousehold = cleanType == "expense" &&
            isHouseholdText("${pending.description} ${pending.category} ${pending.party}")
        val isSavings = cleanType == "expense" && !isHousehold &&
            (pending.category.equals("Akiba", ignoreCase = true) ||
                pending.category.equals("Savings", ignoreCase = true))

        val resolvedSource = when {
            isHousehold -> HOUSEHOLD_SOURCE
            isSavings -> "savings"
            completedToLedger -> "manual"
            else -> "pending"
        }
        val resolvedCategory = when {
            isHousehold -> HOUSEHOLD_CATEGORY
            isSavings -> "Akiba"
            pending.category.isNotBlank() -> pending.category.trim()
            cleanType == "income" -> "Mapato mengine"
            else -> "Matumizi mengine"
        }

        val cur = currency.ifBlank { "TZS" }
        val syncSummary = if (!completedToLedger) {
            if (pending.isFullyPaid) {
                if (pending.isIncome) {
                    "Malipo kamili yamepokelewa kutoka Miamala Inayosubiri Kuingia"
                } else {
                    "Malipo kamili kutoka Miamala Inayosubiri"
                }
            } else {
                if (pending.isIncome) {
                    "Imepokelewa sehemu (${FormatUtils.formatCompactMoney(cleanAmount, cur)} / ${FormatUtils.formatCompactMoney(cleanTotal, cur)} · Bado kuingia: ${FormatUtils.formatCompactMoney(pending.remainingAmount, cur)})"
                } else {
                    "Malipo ya sehemu (${FormatUtils.formatCompactMoney(cleanAmount, cur)} / ${FormatUtils.formatCompactMoney(cleanTotal, cur)} · Bado kulipa: ${FormatUtils.formatCompactMoney(pending.remainingAmount, cur)})"
                }
            }
        } else {
            ""
        }
        val combinedNotes = buildList {
            if (syncSummary.isNotBlank()) add(syncSummary)
            if (pending.phoneNumber.isNotBlank()) add("Simu: ${pending.phoneNumber.trim()}")
            if (pending.location.isNotBlank()) add("Eneo: ${pending.location.trim()}")
            if (pending.details.isNotBlank()) add(pending.details.trim())
        }.joinToString(" • ")

        return TransactionEntity(
            id = txnId,
            type = cleanType,
            date = txnDate.ifBlank { FormatUtils.todayIso() },
            description = pending.description.trim(),
            party = pending.party.trim(),
            category = resolvedCategory,
            amount = cleanAmount,
            method = pending.method.ifBlank { "M-Pesa" },
            reference = when {
                completedToLedger -> ""
                pending.isFullyPaid -> "FULL"
                else -> "PARTIAL"
            },
            notes = combinedNotes,
            source = resolvedSource,
            linkedId = if (completedToLedger) null else pending.id,
            createdAt = existingCreatedAt.ifBlank { FormatUtils.nowIsoTimestamp() }
        )
    }
}
