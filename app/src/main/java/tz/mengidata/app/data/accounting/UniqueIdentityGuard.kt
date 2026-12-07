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
    // Matches auto-generated numbered clone suffixes like "Transaction 1", "Transaction 8",
    // "Transport 2", "Transport-4", "Transport #5", "Transport (3)".
    // Limits to 1..99 preceded by whitespace or separator so real years ("2026") and 3-digit IDs ("001") are untouched.
    private val trailingCloneNumberRegex = Regex("(?:\\s+[-_#]?|\\s*[-_#]\\s*)\\(?([1-9]\\d?)\\)?$")
    private val invoiceRefGuardRegex = Regex("\\b(?:inv|md|ankara|invoice|receipt|risiti|ref)\\b|#[a-z]{1,4}-?\\d", RegexOption.IGNORE_CASE)

    /**
     * Normalizes a name into a canonical comparison key:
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
     * Strips auto-generated trailing clone numbers (e.g. "Transaction 1", "Transaction 8",
     * "Transport 2", "Transport 3", "Transport (4)" -> "Transaction" / "Transport") so numbered
     * clones cannot masquerade as separate categories or records.
     */
    fun stripTrailingCloneNumber(raw: String): String {
        var current = raw
            .trim()
            .removePrefix("@")
            .trim()
            .replace(whitespaceRegex, " ")
        while (true) {
            val match = trailingCloneNumberRegex.find(current) ?: break
            val stripped = current.substring(0, match.range.first).trim()
            if (stripped.length < 2) break
            current = stripped
        }
        return current
    }

    /**
     * Safely heals auto-numbered legacy transaction/bill/pending titles (e.g. "Transaction 1..8",
     * "Transport 2..8") back to their clean single base name while preserving real invoice/receipt numbers.
     */
    fun healLegacyNumberedLabel(raw: String): String {
        val trimmed = raw.trim().replace(whitespaceRegex, " ")
        if (trimmed.isBlank() || invoiceRefGuardRegex.containsMatchIn(trimmed)) return trimmed
        val stripped = stripTrailingCloneNumber(trimmed)
        return stripped.ifBlank { trimmed }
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

    private val handleStripRegex = Regex("[^a-z0-9_.-]")

    /**
     * Formats a user-facing @handle preview (e.g. "@umeme_luku").
     */
    fun formatSocialHandle(raw: String): String {
        val clean = normalizeNameKey(raw)
        if (clean.isBlank()) return "@"
        val slug = clean
            .replace(" ", "_")
            .replace(handleStripRegex, "")
            .trim('_')
        return "@${slug.ifBlank { clean.replace(" ", "_") }}"
    }

    /**
     * Computes the canonical lookup keys (normalized + compact across raw, stripped, SW, and EN forms)
     * in O(1) so category deduplication and analytics grouping run in linear time.
     */
    fun categoryIdentityKeys(raw: String): List<String> {
        val base = stripTrailingCloneNumber(raw)
        if (base.isBlank()) return emptyList()
        val keys = LinkedHashSet<String>(6)
        fun addVariant(v: String) {
            val norm = normalizeNameKey(v)
            if (norm.isNotBlank()) {
                keys += norm
                val compact = norm.replace(nonAlnumRegex, "")
                if (compact.length >= 2) keys += compact
            }
        }
        addVariant(base)
        val sw = FormatUtils.localizedCategory(base, AppLanguage.SW)
        if (!sw.equals(base, ignoreCase = true)) addVariant(sw)
        val en = FormatUtils.localizedCategory(base, AppLanguage.EN)
        if (!en.equals(base, ignoreCase = true) && !en.equals(sw, ignoreCase = true)) addVariant(en)
        return keys.toList()
    }

    /**
     * Pre-built O(1) lookup index mapping any raw, localized, or numbered-clone category name
     * to its single surviving canonical [TransactionCategoryEntity].
     */
    class CanonicalCategoryIndex internal constructor(
        private val byTypedKey: Map<String, TransactionCategoryEntity>,
        private val byAnyKey: Map<String, TransactionCategoryEntity>
    ) {
        fun find(rawCategoryName: String, preferredType: String? = null): TransactionCategoryEntity? {
            if (rawCategoryName.isBlank()) return null
            val keys = categoryIdentityKeys(rawCategoryName)
            if (keys.isEmpty()) return null
            val pref = preferredType?.trim()?.lowercase(Locale.ROOT)
            if (!pref.isNullOrEmpty()) {
                for (k in keys) {
                    byTypedKey["$pref:$k"]?.let { return it }
                }
            }
            for (k in keys) {
                byAnyKey[k]?.let { return it }
            }
            return null
        }
    }

    fun buildCanonicalCategoryIndex(
        canonicalCategories: List<TransactionCategoryEntity>
    ): CanonicalCategoryIndex {
        val byTyped = HashMap<String, TransactionCategoryEntity>(canonicalCategories.size * 4)
        val byAny = HashMap<String, TransactionCategoryEntity>(canonicalCategories.size * 4)
        val ordered = canonicalCategories.sortedByDescending { it.isDefault }
        for (cat in ordered) {
            val typeKey = cat.type.trim().lowercase(Locale.ROOT)
            val keys = categoryIdentityKeys(cat.name)
            for (k in keys) {
                byTyped.putIfAbsent("$typeKey:$k", cat)
                byAny.putIfAbsent(k, cat)
            }
        }
        return CanonicalCategoryIndex(byTyped, byAny)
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
     * Returns true when [a] and [b] represent the same standalone category, including:
     * - exact or punctuation-normalized equality
     * - Swahili/English localized equivalents (e.g. "Usafiri" <-> "Transport")
     * - numbered clone variants (e.g. "Transport 2", "Transport 3", "Transport 4", "Transport 5" <-> "Transport"/"Usafiri")
     */
    fun isSameCategoryIdentity(a: String, b: String): Boolean {
        val baseA = stripTrailingCloneNumber(a)
        val baseB = stripTrailingCloneNumber(b)
        if (baseA.isBlank() || baseB.isBlank()) return false

        val variantsA = listOf(
            a,
            baseA,
            FormatUtils.localizedCategory(baseA, AppLanguage.SW),
            FormatUtils.localizedCategory(baseA, AppLanguage.EN)
        ).distinct()

        val variantsB = listOf(
            b,
            baseB,
            FormatUtils.localizedCategory(baseB, AppLanguage.SW),
            FormatUtils.localizedCategory(baseB, AppLanguage.EN)
        ).distinct()

        for (va in variantsA) {
            for (vb in variantsB) {
                if (isSameIdentity(va, vb)) return true
            }
        }
        return false
    }

    /**
     * Checks whether a Category name is strictly standalone and unique across ALL categories
     * (Income & Expense, raw + localized Swahili/English + numbered clone suffixes like "Transport 2..5").
     * Categories NEVER auto-generate numbered clones ("Transport 2", "Transport 3", etc.).
     */
    fun checkCategoryNameAvailability(
        candidateName: String,
        existingCategories: List<TransactionCategoryEntity>,
        existingBills: List<BillEntity> = emptyList(),
        existingGoals: List<SavingsGoalEntity> = emptyList(),
        editingCategoryId: String? = null
    ): IdentityCheckResult {
        val clean = candidateName.trim().removePrefix("@").trim().replace(whitespaceRegex, " ")
        val baseClean = stripTrailingCloneNumber(clean)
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

        // 1. Check all existing categories (both income and expense, raw + localized Sw/En + numbered clones)
        val activeCategories = existingCategories.filter { it.id != editingCategoryId }
        for (cat in activeCategories) {
            if (isSameCategoryIdentity(clean, cat.name)) {
                val typeSw = if (cat.type.equals("income", ignoreCase = true)) "Kundi la Mapato" else "Kundi la Matumizi"
                val typeEn = if (cat.type.equals("income", ignoreCase = true)) "Income Category" else "Expense Category"
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = typeSw,
                    conflictEntityLabelEn = typeEn,
                    conflictExistingName = cat.name,
                    suggestions = emptyList(),
                    autoResolvedName = cat.name
                )
            }
        }

        // 2. Also forbid creating a numbered clone category like "Transport 2" even when typed standalone
        if (!baseClean.equals(clean, ignoreCase = true)) {
            return IdentityCheckResult(
                candidateRaw = clean,
                normalizedHandle = key,
                displayHandle = handle,
                isValidLength = true,
                isAvailable = false,
                conflictEntityLabelSw = "Kundi la Namba (Hairuhusiwi)",
                conflictEntityLabelEn = "Numbered Clone Category (Not Allowed)",
                conflictExistingName = baseClean,
                suggestions = emptyList(),
                autoResolvedName = baseClean
            )
        }

        // 3. Check against existing Bills (if a bill already uses this exact name)
        for (bill in existingBills) {
            if (isSameIdentity(clean, bill.name)) {
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Jina la Bili",
                    conflictEntityLabelEn = "Bill Name",
                    conflictExistingName = bill.name,
                    suggestions = emptyList(),
                    autoResolvedName = bill.name
                )
            }
        }

        // 4. Check against existing Savings Goals
        for (goal in existingGoals) {
            if (isSameIdentity(clean, goal.title)) {
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Lengo la Akiba",
                    conflictEntityLabelEn = "Savings Goal",
                    conflictExistingName = goal.title,
                    suggestions = emptyList(),
                    autoResolvedName = goal.title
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
     * Checks Bill name validity without auto-generating numbered clones ("Transport 2", "Transport 3", ...).
     * Users can keep a single clean bill name (e.g. "Transport", "LUKU") without suffixes being appended.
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
                val nextSuggestions = buildDescriptiveSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf("Nyumbani", "Ofisi", FormatUtils.todayIso().take(7), "Mpya")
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
                    autoResolvedName = clean
                )
            }
        }

        for (goal in existingGoals) {
            if (isSameIdentity(clean, goal.title)) {
                val nextSuggestions = buildDescriptiveSuggestions(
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
                    autoResolvedName = clean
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
     * Checks whether a Savings Goal title is unique across all Savings Goals and Bills,
     * never auto-appending numbered clone suffixes ("2, 3, 4, 5").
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
                val nextSuggestions = buildDescriptiveSuggestions(
                    baseName = clean,
                    takenKeys = takenKeys,
                    suffixesSw = listOf(FormatUtils.todayIso().take(4), "Maalum", "Familia", "Biashara")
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
                    autoResolvedName = clean
                )
            }
        }

        for (bill in existingBills) {
            if (isSameIdentity(clean, bill.name)) {
                val nextSuggestions = buildDescriptiveSuggestions(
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
                    autoResolvedName = clean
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
                val nextSuggestions = buildInvoiceSuggestions(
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
                    autoResolvedName = nextSuggestions.firstOrNull() ?: "$clean-B"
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
     * Checks transaction description status without ever auto-appending clone numbers ("2, 3, 4, 5").
     * Repeated everyday expenses like "Transport" keep their clean original title.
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
        for (txn in others) {
            if (isSameIdentity(clean, txn.description)) {
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Muamala (${txn.date.take(10)})",
                    conflictEntityLabelEn = "Transaction (${txn.date.take(10)})",
                    conflictExistingName = txn.description,
                    suggestions = emptyList(),
                    autoResolvedName = clean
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
     * Checks pending transaction title status without ever auto-appending clone numbers ("2, 3, 4, 5").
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
        for (item in others) {
            if (isSameIdentity(clean, item.description)) {
                return IdentityCheckResult(
                    candidateRaw = clean,
                    normalizedHandle = key,
                    displayHandle = handle,
                    isValidLength = true,
                    isAvailable = false,
                    conflictEntityLabelSw = "Muamala unaosubiri (${item.expectedDate})",
                    conflictEntityLabelEn = "Pending Record (${item.expectedDate})",
                    conflictExistingName = item.description,
                    suggestions = emptyList(),
                    autoResolvedName = clean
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
     * Deduplicates any category list so each category stands alone as ONE canonical entry:
     * - Collapses exact / case / punctuation duplicates
     * - Collapses bilingual equivalents (e.g. "Usafiri" and "Transport")
     * - Collapses numbered clones (e.g. "Transport 2", "Transport 3", "Transport 4", "Transport 5")
     *   back into the single primary category.
     */
    fun deduplicateCategories(
        categories: List<TransactionCategoryEntity>
    ): List<TransactionCategoryEntity> {
        if (categories.isEmpty()) return emptyList()
        val result = ArrayList<TransactionCategoryEntity>(categories.size)
        val seenKeys = HashSet<String>(categories.size * 4)
        val sorted = categories.sortedWith(
            compareByDescending<TransactionCategoryEntity> { it.isDefault }
                .thenBy { !stripTrailingCloneNumber(it.name).equals(it.name.trim(), ignoreCase = true) }
                .thenBy { it.createdAt }
        )
        for (cat in sorted) {
            val cleanBase = stripTrailingCloneNumber(cat.name)
            if (cleanBase.isBlank()) continue
            val keys = categoryIdentityKeys(cleanBase)
            if (keys.isEmpty()) continue
            var alreadyExists = false
            for (k in keys) {
                if (k in seenKeys) {
                    alreadyExists = true
                    break
                }
            }
            if (!alreadyExists) {
                seenKeys.addAll(keys)
                val canonical = if (!cleanBase.equals(cat.name.trim(), ignoreCase = true)) {
                    cat.copy(name = cleanBase)
                } else {
                    cat
                }
                result += canonical
            }
        }
        return result
    }

    /**
     * Finds the single canonical surviving category for any raw or numbered-clone category name
     * (e.g. "Transport 3" -> "Usafiri" / "Transport").
     */
    fun findCanonicalCategoryFor(
        rawCategoryName: String,
        canonicalCategories: List<TransactionCategoryEntity>,
        preferredType: String? = null
    ): TransactionCategoryEntity? {
        if (rawCategoryName.isBlank() || canonicalCategories.isEmpty()) return null
        val targetKeys = categoryIdentityKeys(rawCategoryName)
        if (targetKeys.isEmpty()) return null
        val targetSet = if (targetKeys.size <= 2) null else targetKeys.toHashSet()
        var fallbackMatch: TransactionCategoryEntity? = null
        for (cat in canonicalCategories) {
            val catKeys = categoryIdentityKeys(cat.name)
            val matched = if (targetSet != null) {
                catKeys.any { it in targetSet }
            } else {
                catKeys.any { ck -> targetKeys.any { it == ck } }
            }
            if (matched) {
                if (preferredType != null && cat.type.equals(preferredType, ignoreCase = true)) {
                    return cat
                }
                if (fallbackMatch == null || (cat.isDefault && !fallbackMatch.isDefault)) {
                    fallbackMatch = cat
                }
            }
        }
        return fallbackMatch
    }

    private fun buildDescriptiveSuggestions(
        baseName: String,
        takenKeys: Set<String>,
        suffixesSw: List<String>
    ): List<String> {
        val suggestions = mutableListOf<String>()
        for (suffix in suffixesSw) {
            val candidate = "$baseName - $suffix"
            if (normalizeNameKey(candidate) !in takenKeys && normalizeCompactHandle(candidate) !in takenKeys) {
                suggestions += candidate
                if (suggestions.size >= 3) break
            }
        }
        return suggestions.distinct().take(3)
    }

    private fun buildInvoiceSuggestions(
        baseName: String,
        takenKeys: Set<String>,
        suffixesSw: List<String>
    ): List<String> {
        val suggestions = mutableListOf<String>()
        for (suffix in suffixesSw) {
            val candidate = "$baseName-$suffix"
            if (normalizeNameKey(candidate) !in takenKeys && normalizeCompactHandle(candidate) !in takenKeys) {
                suggestions += candidate
                if (suggestions.size >= 3) break
            }
        }
        return suggestions.distinct().take(3)
    }
}
