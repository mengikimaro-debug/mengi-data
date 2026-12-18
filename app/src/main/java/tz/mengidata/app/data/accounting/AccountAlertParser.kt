package tz.mengidata.app.data.accounting

import kotlinx.serialization.Serializable
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import java.util.Locale

@Serializable
enum class DetectedAccountKind {
    MOBILE_MONEY,
    BANK;

    fun label(language: AppLanguage): String = when (this) {
        MOBILE_MONEY -> tr(language, "Mtandao wa Simu", "Mobile Money")
        BANK -> tr(language, "Akaunti ya Benki", "Bank Account")
    }
}

@Serializable
data class DetectedAccountBalance(
    val id: String,
    val providerKey: String,
    val displayName: String,
    val kind: DetectedAccountKind,
    val walletChannel: String,
    val balance: Double,
    val currency: String = "TZS",
    val accountHint: String = "",
    val lastTxnAmount: Double? = null,
    val lastTxnIsCredit: Boolean? = null,
    val lastReference: String = "",
    val lastAlertSnippet: String = "",
    val sourceLabel: String = "auto_notification", // "auto_notification" | "sms_scan" | "manual"
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val updatedDateIso: String = FormatUtils.todayIso()
)

data class AccountProviderSpec(
    val providerKey: String,
    val displayName: String,
    val kind: DetectedAccountKind,
    val walletChannel: String,
    val matchTokens: List<String>,
    val packageHints: List<String> = emptyList(),
    val ussdHint: String = ""
)

data class ParsedAccountAlert(
    val provider: AccountProviderSpec,
    val balance: Double,
    val currency: String = "TZS",
    val accountHint: String = "",
    val txnAmount: Double? = null,
    val txnIsCredit: Boolean? = null,
    val reference: String = "",
    val rawSnippet: String = ""
)

data class DetectedAccountsSummary(
    val accounts: List<DetectedAccountBalance> = emptyList(),
    val bankTotal: Double = 0.0,
    val mobileMoneyTotal: Double = 0.0,
    val combinedTotal: Double = 0.0,
    val bankCount: Int = 0,
    val mobileMoneyCount: Int = 0,
    val channelTotals: Map<String, Double> = emptyMap(),
    val lastUpdatedMillis: Long = 0L
)

/**
 * Deterministic on-device parser for Tanzanian & East African Bank and Mobile Money
 * SMS alerts and App Push Notifications.
 *
 * Recognizes balances from:
 * - Mobile Money: M-Pesa (Vodacom), Mixx by Yas / Tigo Pesa, Airtel Money, HaloPesa, T-Pesa, AzamPesa, Selcom Pesa
 * - Banks: CRDB, NMB, NBC, Stanbic, Absa, Equity, Exim, DTB, KCB, Azania, NCBA, PBZ, TCB/TPB, I&M, Standard Chartered, AccessBank, Akiba
 */
object AccountAlertParser {

    val supportedProviders: List<AccountProviderSpec> = listOf(
        // --- Mobile Money Networks ---
        AccountProviderSpec(
            providerKey = "mpesa",
            displayName = "M-Pesa",
            kind = DetectedAccountKind.MOBILE_MONEY,
            walletChannel = "M-Pesa",
            matchTokens = listOf("m-pesa", "mpesa", "vodacom", "voda"),
            packageHints = listOf("com.vodacom.mpesa", "tz.co.vodacom"),
            ussdHint = "*150*00#"
        ),
        AccountProviderSpec(
            providerKey = "tigopesa",
            displayName = "Mixx by Yas (Tigo Pesa)",
            kind = DetectedAccountKind.MOBILE_MONEY,
            walletChannel = "Tigo Pesa",
            matchTokens = listOf("mixx by yas", "mixx", "tigo pesa", "tigopesa", "yas pesa", "tigo"),
            packageHints = listOf("com.tigo", "tz.co.tigo", "com.yas"),
            ussdHint = "*150*01#"
        ),
        AccountProviderSpec(
            providerKey = "airtelmoney",
            displayName = "Airtel Money",
            kind = DetectedAccountKind.MOBILE_MONEY,
            walletChannel = "Airtel Money",
            matchTokens = listOf("airtel money", "airtelmoney", "airtel"),
            packageHints = listOf("com.airtel", "com.myairtel"),
            ussdHint = "*150*60#"
        ),
        AccountProviderSpec(
            providerKey = "halopesa",
            displayName = "HaloPesa",
            kind = DetectedAccountKind.MOBILE_MONEY,
            walletChannel = "HaloPesa",
            matchTokens = listOf("halopesa", "halo pesa", "halotel"),
            packageHints = listOf("com.halotel", "vn.com.viettel.halopesa"),
            ussdHint = "*150*88#"
        ),
        AccountProviderSpec(
            providerKey = "tpesa",
            displayName = "T-Pesa",
            kind = DetectedAccountKind.MOBILE_MONEY,
            walletChannel = "T-Pesa",
            matchTokens = listOf("t-pesa", "tpesa", "ttcl"),
            packageHints = listOf("tz.co.ttcl"),
            ussdHint = "*150*71#"
        ),
        AccountProviderSpec(
            providerKey = "azampesa",
            displayName = "AzamPesa",
            kind = DetectedAccountKind.MOBILE_MONEY,
            walletChannel = "AzamPesa",
            matchTokens = listOf("azampesa", "azam pesa"),
            packageHints = listOf("com.azampay", "com.azampesa"),
            ussdHint = "*150*08#"
        ),
        AccountProviderSpec(
            providerKey = "selcom",
            displayName = "Selcom Pesa",
            kind = DetectedAccountKind.MOBILE_MONEY,
            walletChannel = "Selcom",
            matchTokens = listOf("selcom pesa", "selcompesa", "selcom"),
            packageHints = listOf("com.selcom"),
            ussdHint = ""
        ),
        // --- Banks ---
        AccountProviderSpec(
            providerKey = "crdb",
            displayName = "CRDB Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("crdb", "simbanking", "sim banking"),
            packageHints = listOf("com.crdb", "tz.co.crdb"),
            ussdHint = "*150*03#"
        ),
        AccountProviderSpec(
            providerKey = "nmb",
            displayName = "NMB Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("nmb", "nmb mkononi", "mkononi"),
            packageHints = listOf("com.nmb", "tz.co.nmb"),
            ussdHint = "*150*66#"
        ),
        AccountProviderSpec(
            providerKey = "nbc",
            displayName = "NBC Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("nbc bank", "nbc kiganjani", "kiganjani", "nbc "),
            packageHints = listOf("com.nbc", "tz.co.nbc"),
            ussdHint = "*150*55#"
        ),
        AccountProviderSpec(
            providerKey = "stanbic",
            displayName = "Stanbic Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("stanbic"),
            packageHints = listOf("com.stanbic"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "absa",
            displayName = "Absa Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("absa", "barclays"),
            packageHints = listOf("com.absa"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "equity",
            displayName = "Equity Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("equity bank", "equity", "eazzy"),
            packageHints = listOf("com.equitybank", "ke.co.equity"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "exim",
            displayName = "Exim Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("exim bank", "exim"),
            packageHints = listOf("com.exim"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "dtb",
            displayName = "DTB Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("dtb", "diamond trust"),
            packageHints = listOf("com.dtb"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "kcb",
            displayName = "KCB Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("kcb bank", "kcb"),
            packageHints = listOf("com.kcb"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "azania",
            displayName = "Azania Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("azania bank", "azania"),
            packageHints = listOf("com.azania"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "ncba",
            displayName = "NCBA Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("ncba"),
            packageHints = listOf("com.ncba"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "pbz",
            displayName = "PBZ Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("pbz", "people's bank of zanzibar", "peoples bank"),
            packageHints = listOf("com.pbz"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "tcb",
            displayName = "TCB Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("tcb bank", "tanzania commercial bank", "tpb", "popote"),
            packageHints = listOf("tz.co.tcb", "com.tpb"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "imbank",
            displayName = "I&M Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("i&m bank", "i&m"),
            packageHints = listOf("com.imbank"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "stanchart",
            displayName = "Standard Chartered",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("standard chartered", "sc mobile", "stanchart"),
            packageHints = listOf("com.scb"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "akiba",
            displayName = "Akiba Commercial Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("akiba commercial", "acb bank"),
            packageHints = listOf("com.akiba"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "accessbank",
            displayName = "AccessBank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("accessbank", "access bank"),
            packageHints = listOf("com.accessbank"),
            ussdHint = ""
        ),
        AccountProviderSpec(
            providerKey = "bank_other",
            displayName = "Benki Nyingine",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("benki", "bank", "simbanking", "a/c", "acct", "akaunti"),
            packageHints = emptyList(),
            ussdHint = ""
        )
    )

    private val otpNoiseRegex = Regex(
        """\b(otp|one[\s-]?time[\s-]?password|verification\s+code|namba\s+ya\s+siri|pin\s+yako|msimbo\s+wa\s+uthibitisho|usimpe\s+mtu\s+yeyote)\b""",
        RegexOption.IGNORE_CASE
    )

    // Balance regexes ordered from most explicit to general — captures currency (optional) and numeric balance.
    private val balanceRegexes: List<Regex> = listOf(
        // Swahili explicit balance phrases with connector ("ni" / "is" / ":" / "="):
        // e.g. "Salio lako jipya la M-Pesa ni Tsh 450,200.00", "Salio jipya: TZS 1,850,000.00"
        Regex(
            """\bsalio(?:\s+[a-z'\-]{1,16}){0,7}?\s*(?:\bni\b|\bis\b|:|=)\s*(tzs|tshs?|shs?|usd|kes|ugx|\$)?\s*(?<![0-9,])([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(tzs|tshs?|shs?|usd|kes|ugx)?""",
            RegexOption.IGNORE_CASE
        ),
        // Swahili explicit balance without connector when currency precedes amount:
        // e.g. "Salio jipya Tsh 450,200.00"
        Regex(
            """\bsalio(?:\s+(?:lako|jipya|la|sasa|lililopo|halisi|linalopatikana)){1,4}\s+(tzs|tshs?|shs?|usd|kes|ugx|\$)\s*(?<![0-9,])([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(tzs|tshs?|shs?|usd|kes|ugx)?""",
            RegexOption.IGNORE_CASE
        ),
        // English explicit balance phrases: "New M-Pesa balance is Tsh 120,000.00", "Available Bal: TZS 3,420,500.00"
        Regex(
            """\b(?:new(?:\s+[a-z'\-]{1,14}){0,3}\s+bal(?:ance)?|avail(?:able)?\s*bal(?:ance)?|curr(?:ent)?\s*bal(?:ance)?|closing\s*bal(?:ance)?|ledger\s*bal(?:ance)?|account\s*bal(?:ance)?|wallet\s*bal(?:ance)?|your\s+bal(?:ance)?)\s*(?:\bis\b|\bni\b|:|=)?\s*(tzs|tshs?|shs?|usd|kes|ugx|\$)?\s*(?<![0-9,])([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(tzs|tshs?|shs?|usd|kes|ugx)?""",
            RegexOption.IGNORE_CASE
        ),
        // Compact colon/equals forms: "Salio: Tsh 85,000", "Bal: TZS 450,000.50", "Balance: 1,200,000"
        Regex(
            """\b(?:salio|bal|balance)\s*(?:\bni\b|\bis\b|:|=)\s*(tzs|tshs?|shs?|usd|kes|ugx|\$)?\s*(?<![0-9,])([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(tzs|tshs?|shs?|usd|kes|ugx)?""",
            RegexOption.IGNORE_CASE
        )
    )

    private val accountMaskRegex = Regex(
        """(?:a/c|acct|acc(?:ount)?|akaunti(?:\s+namba)?|namba\s+ya\s+akaunti)\s*(?:no\.?|#|:|ya)?\s*([0-9xX*]{2,8}[xX*]{2,8}[0-9]{2,6}|[0-9]{4,16})""",
        RegexOption.IGNORE_CASE
    )

    private val referenceRegex = Regex(
        """(?:\b(?:ref|kumbukumbu|txn\s*id|id|receipt|risiti)\s*(?:no\.?|#|:|ni)?\s*([A-Z0-9]{6,18})\b|\b([A-Z]{2,4}[0-9][A-Z0-9]{5,12})\b)""",
        RegexOption.IGNORE_CASE
    )

    private val creditAmountRegex = Regex(
        """(?:umepokea|imeingia|imewekwa|imeingizwa|umeweka|umeingiziwa|received|credited(?:\s+with)?|deposited|credit\s+of)\s*(?:kiasi\s+cha\s+|pesa\s+)?(tzs|tshs?|shs?|usd|kes|ugx)?\s*(?<![0-9,])([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val debitAmountRegex = Regex(
        """(?:umetuma|umelipa|umetoa|imekatwa|imetolewa|sent|paid|withdrawn|debited(?:\s+with)?|debit\s+of|transfer(?:red)?)\s*(?:kiasi\s+cha\s+|pesa\s+)?(tzs|tshs?|shs?|usd|kes|ugx)?\s*(?<![0-9,])([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    fun findProviderByKey(key: String): AccountProviderSpec? =
        supportedProviders.firstOrNull { it.providerKey.equals(key.trim(), ignoreCase = true) }

    /**
     * Parses a single SMS or push notification into a [ParsedAccountAlert] if it contains a valid
     * bank or mobile money balance. Returns null for OTPs, promos, or non-balance messages.
     */
    fun parseAlert(
        senderOrTitle: String,
        body: String,
        packageName: String = ""
    ): ParsedAccountAlert? {
        val cleanSender = senderOrTitle.trim()
        val cleanBody = body.trim()
        val combined = "$cleanSender $cleanBody".trim()
        if (combined.length < 8) return null

        // Never mistake OTP / PIN security codes for balances when no balance keyword exists
        val hasBalanceKeyword = combined.contains("salio", ignoreCase = true) ||
            combined.contains("balance", ignoreCase = true) ||
            Regex("""\bbal\s*[:=]""", RegexOption.IGNORE_CASE).containsMatchIn(combined)
        if (!hasBalanceKeyword) return null
        if (otpNoiseRegex.containsMatchIn(combined) && !combined.contains("salio", ignoreCase = true) && !combined.contains("balance", ignoreCase = true)) {
            return null
        }

        // Identify provider from package name, sender/title, or message text
        val provider = detectProvider(cleanSender, cleanBody, packageName) ?: return null

        // Extract balance using prioritized explicit patterns
        var parsedBalance: Double? = null
        var currency = "TZS"
        for (regex in balanceRegexes) {
            val match = regex.find(cleanBody) ?: regex.find(combined)
            if (match != null) {
                val curBefore = match.groupValues.getOrNull(1).orEmpty().trim()
                val rawNum = match.groupValues.getOrNull(2).orEmpty().replace(",", "").trim()
                val curAfter = match.groupValues.getOrNull(3).orEmpty().trim()
                val amount = rawNum.toDoubleOrNull()
                if (amount != null && amount.isFinite() && amount >= 0.0 && amount <= 100_000_000_000.0) {
                    parsedBalance = FinancialMathEngine.safeMoney(amount)
                    currency = normalizeCurrency(curBefore.ifBlank { curAfter })
                    break
                }
            }
        }
        val finalBalance = parsedBalance ?: return null

        val accountHint = accountMaskRegex.find(combined)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        val creditMatch = creditAmountRegex.find(cleanBody)
        val debitMatch = debitAmountRegex.find(cleanBody)
        val txnAmount: Double?
        val txnIsCredit: Boolean?
        when {
            creditMatch != null && (debitMatch == null || creditMatch.range.first <= debitMatch.range.first) -> {
                txnAmount = creditMatch.groupValues.getOrNull(2)?.replace(",", "")?.toDoubleOrNull()
                    ?.takeIf { it.isFinite() && it > 0.0 }
                txnIsCredit = true
            }
            debitMatch != null -> {
                txnAmount = debitMatch.groupValues.getOrNull(2)?.replace(",", "")?.toDoubleOrNull()
                    ?.takeIf { it.isFinite() && it > 0.0 }
                txnIsCredit = false
            }
            else -> {
                txnAmount = null
                txnIsCredit = null
            }
        }

        val refMatch = referenceRegex.find(cleanBody)
        val ref = (refMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: refMatch?.groupValues?.getOrNull(2)?.takeIf { it.isNotBlank() }
            ?: "").uppercase(Locale.ROOT)

        val snippet = cleanBody.replace(Regex("""\s+"""), " ").take(140)

        return ParsedAccountAlert(
            provider = provider,
            balance = finalBalance,
            currency = currency,
            accountHint = accountHint,
            txnAmount = txnAmount,
            txnIsCredit = txnIsCredit,
            reference = ref,
            rawSnippet = snippet
        )
    }

    /**
     * Parses pasted text that may contain ONE or MULTIPLE Bank / Mobile Money SMS messages
     * separated by blank lines or message boundaries. If multiple alerts belong to the same
     * provider, keeps the latest/last one in the pasted block.
     */
    fun parseBatch(rawText: String): List<ParsedAccountAlert> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Split by double newline first; if single block, try line-by-line only if multiple balance keywords appear
        val doubleLineChunks = trimmed.split(Regex("""\n\s*\n+""")).map { it.trim() }.filter { it.isNotEmpty() }
        val chunks = if (doubleLineChunks.size > 1) {
            doubleLineChunks
        } else {
            val singleLines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val balanceLineCount = singleLines.count { line ->
                line.contains("salio", ignoreCase = true) ||
                    line.contains("balance", ignoreCase = true) ||
                    Regex("""\bbal\s*[:=]""", RegexOption.IGNORE_CASE).containsMatchIn(line)
            }
            if (balanceLineCount > 1) singleLines else listOf(trimmed)
        }

        val byAccountId = LinkedHashMap<String, ParsedAccountAlert>()
        chunks.forEach { chunk ->
            val lines = chunk.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val sender = if (lines.size >= 2 && lines.first().length <= 36) lines.first() else ""
            val parsed = parseAlert(senderOrTitle = sender, body = chunk)
            if (parsed != null) {
                val id = accountIdFor(parsed.provider.providerKey, parsed.accountHint)
                byAccountId[id] = parsed
            }
        }
        return byAccountId.values.toList()
    }

    fun accountIdFor(providerKey: String, accountHint: String): String {
        val cleanKey = providerKey.trim().lowercase(Locale.ROOT)
        val cleanHint = accountHint.trim().takeLast(4).filter { it.isDigit() }
        return if (cleanHint.length >= 3) "${cleanKey}_$cleanHint" else cleanKey
    }

    fun summarize(accounts: List<DetectedAccountBalance>): DetectedAccountsSummary {
        if (accounts.isEmpty()) return DetectedAccountsSummary()
        val bankAccounts = accounts.filter { it.kind == DetectedAccountKind.BANK }
        val mobileAccounts = accounts.filter { it.kind == DetectedAccountKind.MOBILE_MONEY }
        val bankTotal = FinancialMathEngine.sumMoneyOf(bankAccounts) { it.balance }
        val mobileTotal = FinancialMathEngine.sumMoneyOf(mobileAccounts) { it.balance }
        val combined = FinancialMathEngine.addMoney(bankTotal, mobileTotal)
        val channelMap = LinkedHashMap<String, Double>()
        accounts.groupBy { FormatUtils.normalizePaymentMethod(it.walletChannel) }.forEach { (ch, items) ->
            channelMap[ch] = FinancialMathEngine.sumMoneyOf(items) { it.balance }
        }
        return DetectedAccountsSummary(
            accounts = accounts.sortedWith(
                compareBy<DetectedAccountBalance> { if (it.kind == DetectedAccountKind.BANK) 0 else 1 }
                    .thenByDescending { it.balance }
                    .thenByDescending { it.updatedAtMillis }
            ),
            bankTotal = bankTotal,
            mobileMoneyTotal = mobileTotal,
            combinedTotal = combined,
            bankCount = bankAccounts.size,
            mobileMoneyCount = mobileAccounts.size,
            channelTotals = channelMap,
            lastUpdatedMillis = accounts.maxOfOrNull { it.updatedAtMillis } ?: 0L
        )
    }

    private fun detectProvider(
        sender: String,
        body: String,
        packageName: String
    ): AccountProviderSpec? {
        val lowerPkg = packageName.trim().lowercase(Locale.ROOT)
        if (lowerPkg.isNotEmpty()) {
            supportedProviders.firstOrNull { spec ->
                spec.packageHints.any { hint -> lowerPkg.contains(hint) }
            }?.let { return it }
        }

        val lowerSender = sender.lowercase(Locale.ROOT)
        val lowerBody = body.lowercase(Locale.ROOT)

        // Check specific providers (excluding generic bank_other) in sender first, then body
        val specificProviders = supportedProviders.filter { it.providerKey != "bank_other" }
        specificProviders.firstOrNull { spec ->
            spec.matchTokens.any { token -> lowerSender.contains(token) }
        }?.let { return it }

        specificProviders.firstOrNull { spec ->
            spec.matchTokens.any { token -> lowerBody.contains(token) }
        }?.let { return it }

        // Fallback to generic Bank only if bank/account wording is present
        val genericBank = supportedProviders.first { it.providerKey == "bank_other" }
        if (genericBank.matchTokens.any { lowerSender.contains(it) || lowerBody.contains(it) }) {
            return genericBank
        }
        return null
    }

    private fun normalizeCurrency(raw: String): String {
        val clean = raw.trim().uppercase(Locale.ROOT)
        return when {
            clean.isEmpty() || clean.startsWith("T") || clean.startsWith("SH") -> "TZS"
            clean == "$" || clean == "USD" -> "USD"
            clean == "KES" -> "KES"
            clean == "UGX" -> "UGX"
            else -> "TZS"
        }
    }
}
