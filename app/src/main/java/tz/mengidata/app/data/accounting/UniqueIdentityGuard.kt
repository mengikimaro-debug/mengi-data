package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import java.util.Locale

data class IdentityCheckResult(
    val candidateRaw: String,
    val normalizedHandle: String,
    val displayHandle: String,
    val isValidLength: Boolean,
    val isAvailable: Boolean,
    val conflictEntityLabelSw: String = "",
    val conflictEntityLabelEn: String = "",
    val conflictExistingName: String = "",
    val suggestions: List<String> = emptyList(),
    val autoResolvedName: String = candidateRaw
)

/**
 * Enforces strict social-media @username-style uniqueness across Categories, Bills,
 * Savings Goals, Invoices, and Financial Records so no duplicate names ever corrupt
 * or confuse accounting totals.
 */
object UniqueIdentityGuard {

    private val whitespaceRegex = Regex("\\s+")
    private val nonAlnumRegex = Regex("[^a-z0-9]")

    /**
     * Normalizes a name into a canonical social-media-style comparison key:
     * - Strips leading '@'
     * - Trims & collapses internal whitespace
     * - Lowercases using root locale
     */
    fun normalizeNameKey(raw: String): String {
        val cleaned = raw
            .trim()
            .removePrefix("@")
            .trim()
            .replace(whitespaceRegex, " ")
            .lowercase(Locale.ROOT)
        return cleaned
    }

    /**
     * Strict compact handle slug (strips punctuation/spaces) so "Kodi-Ya-Nyumba" and
     * "Kodi ya Nyumba" are also detected as identical handles.
     */
    fun normalizeCompactHandle(raw: String): String {
        val base = normalizeNameKey(raw)
        val compact = base.replace(nonAlnumRegex, "")
        return compact.ifBlank { base }
    }

    /**
     * Formats a user-facing @handle preview similar to social networks (e.g. "@umeme_luku").
     */
    fun formatSocialHandle(raw: String): String {
        val clean = normalizeNameKey(raw)
        if (clean.isBlank()) return "@"
        val slug = clean
            .replace(" ", "_")
            .replace(Regex("[^a-z0-9_.-]"), "")
            .trim('_')
        return "@${slug.ifBlank { clean.replace(" ", "_") }}"
    }

    fun isSameIdentity(a: String, b: String): Boolean {
        val keyA = normalizeNameKey(a)
        val keyB = normalizeNameKey(b)
        if (keyA.isBlank() || keyB.isBlank()) return false
        if (keyA == keyB) return true
        val compactA = normalizeCompactHandle(a)
        val compactB = normalizeCompactHandle(b)
        return compactA.length >= 2 && compactA == compactB
    }

    /**
     * Checks whether a Category name is unique across ALL categories (Income & Expense,
     * including both raw and localized Swahili/English names) as well as existing Bills
     * and Savings Goals if strict cross-system isolation is enabled.
     */
    fun checkCategoryNameAvailability(
        candidateName: String,
        existingCategories: List<TransactionCategoryEntity>,
        existingBills: List<BillEntity> = emptyList(),
        existingGoals: List<SavingsGoalEntity> = emptyList(),
        editingCategoryId: String? = null
    ): IdentityCheckResult {
        val clean = candidateName.trim().removePrefix("@").trim().replace(whitespaceRegex, " ")
        val key = normalizeNameKey(clean)
        val handle = formatSocialHandle(clean)

        if (clean.length < 2) {
            return IdentityCheckResult(
                candidateRaw = clean,
                normalizedHandle = key,
                displayHandle = handle,
                isValidLength = false,
                isAvailable = false
            )
        }

        // 1. Check all existing categories (both income and expense, raw + localized Sw/En)
        val activeCategories = existingCategories.filter { it.id != editingCategoryId }
        val takenKeys = mutableSetOf<String>()
        activeCategories.forEach { cat ->
            takenKeys += normalizeNameKey(cat.name)
            takenKeys += normalizeCompactHandle(cat.name)
            takenKeys += normalizeNameKey(FormatUtils.localizedCategory(cat.name, AppLanguage.SW))
            takenKeys += normalizeNameKey(FormatUtils.localizedCategory(cat.name, AppLanguage.EN))
        }
        existingBills.forEach { bill ->
            takenKeys += normalizeNameKey(bill.name)
            takenKeys += normalizeCompactHandle(bill.name)
        }
        existingGoals.forEach { goal ->
            takenKeys += normalizeNameKey(goal.title)
            takenKeys += normalizeCompactHandle(goal.title)
        }

        for (cat in activeCategories) {
            val swName = FormatUtils.localizedCategory(cat.name, AppLanguage.SW)
            val enName = FormatUtils.localizedCategory(cat.name, AppLanguage.EN)
            if (isSameIdentity(clean, cat.name) || isSameIdentity(clean, swName) || isSameIdentity(clean, enName)) {
                val typeSw = if (cat.type.equals("income", ignoreCase = true)) "Kundi la Mapato" else "Kundi la Matumizi"
                val typeEn = if (cat.type.equals("income", ignoreCase = true)) "Income Category" else "Expense Category"
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Biashara", "Nyumbani", "Binafsi", "Maalum", "Mpya")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = typeSw,
                    conflictEntityLabelEn = typeEn,
                    conflictExistingName = cat.name,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        // 2. Check against existing Bills (if a bill already uses this exact name)
        for (bill in existingBills) {
            if (isSameIdentity(clean, bill.name)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Kundi", "Jumla", "Biashara", "Nyumbani")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Jina la Bili",
                    conflictEntityLabelEn = "Bill Name",
                    conflictExistingName = bill.name,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        // 3. Check against existing Savings Goals
        for (goal in existingGoals) {
            if (isSameIdentity(clean, goal.title)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Kundi", "Bajeti", "Matumizi")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Lengo la Akiba",
                    conflictEntityLabelEn = "Savings Goal",
                    conflictExistingName = goal.title,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        return IdentityCheckResult(
            candidateRaw = clean,
            normalizedHandle = key,
            displayHandle = handle,
            isValidLength = true,
            isAvailable = true
        )
    }

    /**
     * Checks whether a Bill name is unique across all Bills and system names.
     */
    fun checkBillNameAvailability(
        candidateName: String,
        existingBills: List<BillEntity>,
        existingCategories: List<TransactionCategoryEntity> = emptyList(),
        existingGoals: List<SavingsGoalEntity> = emptyList(),
        editingBillId: String? = null
    ): IdentityCheckResult {
        val clean = candidateName.trim().removePrefix("@").trim().replace(whitespaceRegex, " ")
        val key = normalizeNameKey(clean)
        val handle = formatSocialHandle(clean)

        if (clean.length < 2) {
            return IdentityCheckResult(
                candidateRaw = clean,
                normalizedHandle = key,
                displayHandle = handle,
                isValidLength = false,
                isAvailable = false
            )
        }

        val otherBills = existingBills.filter { it.id != editingBillId }
        val takenKeys = mutableSetOf<String>()
        otherBills.forEach {
            takenKeys += normalizeNameKey(it.name)
            takenKeys += normalizeCompactHandle(it.name)
        }
        existingCategories.forEach {
            takenKeys += normalizeNameKey(it.name)
            takenKeys += normalizeCompactHandle(it.name)
        }
        existingGoals.forEach {
            takenKeys += normalizeNameKey(it.title)
            takenKeys += normalizeCompactHandle(it.title)
        }

        for (bill in otherBills) {
            if (isSameIdentity(clean, bill.name)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Nyumbani", "Ofisi", "Awamu 2", FormatUtils.todayIso().take(7), "Mpya")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Bili iliyopo (${bill.category})",
                    conflictEntityLabelEn = "Existing Bill (${bill.category})",
                    conflictExistingName = bill.name,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        for (goal in existingGoals) {
            if (isSameIdentity(clean, goal.title)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Bili", "Malipo", "Ofisi", "Nyumbani")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Lengo la Akiba",
                    conflictEntityLabelEn = "Savings Goal",
                    conflictExistingName = goal.title,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        return IdentityCheckResult(
            candidateRaw = clean,
            normalizedHandle = key,
            displayHandle = handle,
            isValidLength = true,
            isAvailable = true
        )
    }

    /**
     * Checks whether a Savings Goal title is unique across all Savings Goals, Bills, and Categories.
     */
    fun checkSavingsGoalTitleAvailability(
        candidateTitle: String,
        existingGoals: List<SavingsGoalEntity>,
        existingBills: List<BillEntity> = emptyList(),
        existingCategories: List<TransactionCategoryEntity> = emptyList(),
        editingGoalId: String? = null
    ): IdentityCheckResult {
        val clean = candidateTitle.trim().removePrefix("@").trim().replace(whitespaceRegex, " ")
        val key = normalizeNameKey(clean)
        val handle = formatSocialHandle(clean)

        if (clean.length < 2) {
            return IdentityCheckResult(
                candidateRaw = clean,
                normalizedHandle = key,
                displayHandle = handle,
                isValidLength = false,
                isAvailable = false
            )
        }

        val otherGoals = existingGoals.filter { it.id != editingGoalId }
        val takenKeys = mutableSetOf<String>()
        otherGoals.forEach {
            takenKeys += normalizeNameKey(it.title)
            takenKeys += normalizeCompactHandle(it.title)
        }
        existingBills.forEach {
            takenKeys += normalizeNameKey(it.name)
            takenKeys += normalizeCompactHandle(it.name)
        }
        existingCategories.forEach {
            takenKeys += normalizeNameKey(it.name)
            takenKeys += normalizeCompactHandle(it.name)
        }

        for (goal in otherGoals) {
            if (isSameIdentity(clean, goal.title)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Awamu 2", FormatUtils.todayIso().take(4), "Maalum", "Familia")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Lengo la Akiba lililopo",
                    conflictEntityLabelEn = "Existing Savings Goal",
                    conflictExistingName = goal.title,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        for (bill in existingBills) {
            if (isSameIdentity(clean, bill.name)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Akiba", "Hazina", "Lengo")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Jina la Bili",
                    conflictEntityLabelEn = "Bill Name",
                    conflictExistingName = bill.name,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        return IdentityCheckResult(
            candidateRaw = clean,
            normalizedHandle = key,
            displayHandle = handle,
            isValidLength = true,
            isAvailable = true
        )
    }

    /**
     * Checks whether an Invoice Number is unique across all invoices.
     */
    fun checkInvoiceNumberAvailability(
        candidateNumber: String,
        existingInvoices: List<InvoiceWithItems>,
        editingInvoiceId: String? = null
    ): IdentityCheckResult {
        val clean = candidateNumber.trim().replace(whitespaceRegex, " ")
        val key = normalizeNameKey(clean)
        val handle = formatSocialHandle(clean)

        if (clean.length < 2) {
            return IdentityCheckResult(
                candidateRaw = clean,
                normalizedHandle = key,
                displayHandle = handle,
                isValidLength = false,
                isAvailable = false
            )
        }

        val otherInvoices = existingInvoices.filter { it.invoice.id != editingInvoiceId }
        val takenKeys = mutableSetOf<String>()
        otherInvoices.forEach {
            takenKeys += normalizeNameKey(it.invoice.number)
            takenKeys += normalizeCompactHandle(it.invoice.number)
        }

        for (item in otherInvoices) {
            if (isSameIdentity(clean, item.invoice.number)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("B", "REV2", FormatUtils.todayIso().takeLast(2))
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Ankara (${item.invoice.customerName})",
                    conflictEntityLabelEn = "Invoice (${item.invoice.customerName})",
                    conflictExistingName = item.invoice.number,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean-2"
                )
            }
        }

        return IdentityCheckResult(
            candidateRaw = clean,
            normalizedHandle = key,
            displayHandle = handle,
            isValidLength = true,
            isAvailable = true
        )
    }

    /**
     * Checks whether a Transaction description/reference title is unique among recorded transactions
     * so users never accidentally log two identically named entries that muddle statement reconciliation.
     */
    fun checkTransactionDescriptionAvailability(
        candidateDesc: String,
        existingTransactions: List<TransactionEntity>,
        editingTransactionId: String? = null
    ): IdentityCheckResult {
        val clean = candidateDesc.trim().removePrefix("@").trim().replace(whitespaceRegex, " ")
        val key = normalizeNameKey(clean)
        val handle = formatSocialHandle(clean)

        if (clean.length < 2) {
            return IdentityCheckResult(
                candidateRaw = clean,
                normalizedHandle = key,
                displayHandle = handle,
                isValidLength = false,
                isAvailable = false
            )
        }

        val others = existingTransactions.filter { it.id != editingTransactionId }
        val takenKeys = mutableSetOf<String>()
        others.forEach {
            takenKeys += normalizeNameKey(it.description)
            takenKeys += normalizeCompactHandle(it.description)
        }

        for (txn in others) {
            if (isSameIdentity(clean, txn.description)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf(FormatUtils.todayIso(), "Awamu 2", "Mpya")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Muamala (${txn.date.take(10)})",
                    conflictEntityLabelEn = "Transaction (${txn.date.take(10)})",
                    conflictExistingName = txn.description,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        return IdentityCheckResult(
            candidateRaw = clean,
            normalizedHandle = key,
            displayHandle = handle,
            isValidLength = true,
            isAvailable = true
        )
    }

    /**
     * Checks whether a Pending Transaction title is unique across pending items and bills.
     */
    fun checkPendingTitleAvailability(
        candidateTitle: String,
        existingPending: List<PendingTransactionEntity>,
        editingPendingId: String? = null
    ): IdentityCheckResult {
        val clean = candidateTitle.trim().removePrefix("@").trim().replace(whitespaceRegex, " ")
        val key = normalizeNameKey(clean)
        val handle = formatSocialHandle(clean)

        if (clean.length < 2) {
            return IdentityCheckResult(
                candidateRaw = clean,
                normalizedHandle = key,
                displayHandle = handle,
                isValidLength = false,
                isAvailable = false
            )
        }

        val others = existingPending.filter { it.id != editingPendingId }
        val takenKeys = mutableSetOf<String>()
        others.forEach {
            takenKeys += normalizeNameKey(it.description)
            takenKeys += normalizeCompactHandle(it.description)
        }

        for (item in others) {
            if (isSameIdentity(clean, item.description)) {
                val nextSuggestions = buildUniqueSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Awamu 2", FormatUtils.todayIso().take(7), "Mpya")
                )
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Muamala unaosubiri (${item.expectedDate})",
                    conflictEntityLabelEn = "Pending Record (${item.expectedDate})",
                    conflictExistingName = item.description,
                    suggestions = nextSuggestions,
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean 2"
                )
            }
        }

        return IdentityCheckResult(
            candidateRaw = clean,
            normalizedHandle = key,
            displayHandle = handle,
            isValidLength = true,
            isAvailable = true
        )
    }

    /**
     * Deduplicates any category list so that even if legacy rows had duplicate normalized names,
     * only the primary canonical category is returned.
     */
    fun deduplicateCategories(
        categories: List<TransactionCategoryEntity>
    ): List<TransactionCategoryEntity> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<TransactionCategoryEntity>()
        val sorted = categories.sortedWith(
            compareByDescending<TransactionCategoryEntity> { it.isDefault }
                .thenBy { it.createdAt }
        )
        for (cat in sorted) {
            val key = normalizeNameKey(cat.name)
            val compact = normalizeCompactHandle(cat.name)
            if (key.isNotBlank() && key !in seenKeys && compact !in seenKeys) {
                seenKeys += key
                seenKeys += compact
                result += cat
            }
        }
        return result
    }

    private fun buildUniqueSuggestions(
        baseName: String,
        takenKeys: Set<String>,
        suffixesSw: List<String>
    ): List<String> {
        val suggestions = mutableListOf<String>()
        for (num in 2..99) {
            val candidate = "$baseName $num"
            if (normalizeNameKey(candidate) !in takenKeys && normalizeCompactHandle(candidate) !in takenKeys) {
                suggestions += candidate
                if (suggestions.size >= 2) break
            }
        }
        for (suffix in suffixesSw) {
            val candidate = "$baseName - $suffix"
            if (normalizeNameKey(candidate) !in takenKeys && normalizeCompactHandle(candidate) !in takenKeys) {
                suggestions += candidate
                if (suggestions.size >= 4) break
            }
        }
        return suggestions.distinct().take(3)
    }
}
