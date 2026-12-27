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
    val updatedDateIso: String = FormatUtils.todayIso(),
    val hasExplicitBalance: Boolean = true,
    val lastInflowAmount: Double = 0.0,
    val lastOutflowAmount: Double = 0.0,
    val lastFeeAmount: Double = 0.0,
    val lastCounterparty: String = ""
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
    val rawSnippet: String = "",
    val hasExplicitBalance: Boolean = true,
    val inflowAmount: Double = 0.0,
    val outflowAmount: Double = 0.0,
    val feeAmount: Double = 0.0,
    val counterparty: String = ""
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
 * Separately extracts:
 * 1. Existing / New Balance (`Salio lililopo`)
 * 2. Money In (`Pesa iliyoingia`)
 * 3. Money Spent / Sent / Withdrawn (`Pesa iliyotumiwa`)
 * 4. Deducted Fees / Levies / Bank Charges (`Pesa iliyokatwa`)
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
            matchTokens = listOf("mixx by yas", "mixx", "tigo pesa", "tigo-pesa", "tigopesa", "yas pesa", "tigo", "yas"),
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
            matchTokens = listOf("selcom pesa", "selcompesa", "selcom pay", "selcom"),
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
            matchTokens = listOf("nmb mkononi", "nmb", "mkononi"),
            packageHints = listOf("com.nmb", "tz.co.nmb"),
            ussdHint = "*150*66#"
        ),
        AccountProviderSpec(
            providerKey = "nbc",
            displayName = "NBC Bank",
            kind = DetectedAccountKind.BANK,
            walletChannel = "Bank",
            matchTokens = listOf("nbc bank", "nbc kiganjani", "kiganjani", "nbc"),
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
            matchTokens = listOf("tcb bank", "tanzania commercial bank", "tpb", "tcb", "popote"),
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

    // Shared currency & money number patterns (handles Tsh., TZS., 450,200.00, 450,200/= and avoids phone numbers starting with 07/06/0152)
    private const val CUR_PAT = """(?:tzs|tshs?|shs?|usd|kes|ugx|ksh|\$)\.?"""
    private const val AMT_PAT = """(?:0(?:\.[0-9]{1,2})?|[1-9][0-9,]*(?:\.[0-9]{1,2})?)(?![0-9*xX])"""
    private const val AMT_TAIL_PAT = """(?:\s*(?:/=|/-))?\s*(?:($CUR_PAT))?"""

    private val otpNoiseRegex = Regex(
        """\b(otp|one[\s-]?time[\s-]?password|verification\s+code|namba\s+ya\s+siri|pin\s+yako|msimbo\s+wa\s+uthibitisho|usimpe\s+mtu\s+yeyote|do\s+not\s+share)\b""",
        RegexOption.IGNORE_CASE
    )

    private val promoNoiseRegex = Regex(
        """\b(pata\s+mkopo|omba\s+mkopo|kopesha|jiunge\s+na|ofa\s+ya|bonasi\s+ya|piga\s+\*\d|dial\s+\*\d|hadi\s+(?:tsh|tzs))\b""",
        RegexOption.IGNORE_CASE
    )

    private val balanceKeywordRegex = Regex(
        """\b(?:salio|balance|bal\.?)\b""",
        RegexOption.IGNORE_CASE
    )

    private val priorBalancePrefixRegex = Regex(
        """\b(?:awali|kabla|opening|prev(?:ious)?|prior|before|old)\b\s*$""",
        RegexOption.IGNORE_CASE
    )

    // Prioritized explicit "current / new / available" balance patterns first, then general balance patterns
    private val prioritizedNewBalanceRegexes: List<Regex> = listOf(
        // Swahili explicit current/new balance: "Salio lako jipya la M-Pesa ni Tsh. 450,200.00", "Salio lililopo: TZS 85,000"
        Regex(
            """\bsalio(?:\s+[a-z0-9'*\-/\.]{1,20}){0,6}?\s+\b(?:jipya|sasa|lililopo|halisi|linalopatikana|la\s+sasa)\b(?:\s+[a-z0-9'*\-/\.]{1,20}){0,4}?\s*(?:\bni\b|\bis\b|:|=|-)?\s*($CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)$AMT_TAIL_PAT""",
            RegexOption.IGNORE_CASE
        ),
        // English explicit new/available/current/closing balance: "New M-Pesa balance is Tsh 125,000", "Avail Bal: TZS 1,850,000.00"
        Regex(
            """\b(?:new|avail(?:able)?|curr(?:ent)?|closing|actual|clear(?:ed)?|remaining|updated)\s+(?:[a-z0-9'*\-/\.]{1,20}\s+){0,4}?bal(?:ance)?\.?\s*(?:\bis\b|\bni\b|:|=|-)?\s*($CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)$AMT_TAIL_PAT""",
            RegexOption.IGNORE_CASE
        )
    )

    private val generalBalanceRegexes: List<Regex> = listOf(
        // Swahili general balance with connector or masked account inside: "Salio lako la akaunti 0152****8912 ni TZS 1,850,000.00"
        Regex(
            """\bsalio(?:\s+[a-z0-9'*\-/\.]{1,20}){0,7}?\s*(?:\bni\b|\bis\b|:|=)\s*($CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)$AMT_TAIL_PAT""",
            RegexOption.IGNORE_CASE
        ),
        // Swahili balance without "ni/:" when currency token immediately precedes number: "Salio la sasa TZS 920,500.00"
        Regex(
            """\bsalio(?:\s+[a-z0-9'*\-/\.]{1,18}){0,4}?\s+($CUR_PAT)\s*(?<![0-9,])($AMT_PAT)$AMT_TAIL_PAT""",
            RegexOption.IGNORE_CASE
        ),
        // English balance: "Account Balance: TZS 3,420,500.00", "Current Balance is 640,000", "Bal TZS 1,800,000"
        Regex(
            """\b(?:ledger\s+|account\s+|wallet\s+|your\s+)?(?:balance|bal\.?)\s*(?:\bis\b|\bni\b|:|=|-)?\s*($CUR_PAT)\s*(?<![0-9,])($AMT_PAT)$AMT_TAIL_PAT""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """\b(?:balance|bal\.?)\s*(?:\bis\b|\bni\b|:|=)\s*($CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)$AMT_TAIL_PAT""",
            RegexOption.IGNORE_CASE
        )
    )

    private val accountMaskRegex = Regex(
        """(?:a/c|acct|acc(?:ount)?|akaunti(?:\s+namba)?|namba\s+ya\s+akaunti)\s*(?:no\.?|#|:|ya|yako)?\s*([0-9xX*]{2,8}[xX*]{2,8}[0-9]{2,6}|[0-9]{4,16})""",
        RegexOption.IGNORE_CASE
    )

    private val referenceRegex = Regex(
        """(?:\b(?:ref(?:erence)?|kumb(?:ukumbu)?(?:\s+ya\s+(?:malipo|muamala)|\s+namba|\s*no)?\.?|txn\s*id|muamala(?:\s*na\.?)?|receipt|risiti|id)\s*(?:no\.?|#|:|ni)?\s*((?=[A-Z0-9]*[0-9])[A-Z0-9]{5,20})\b|\b([A-Z]{2,4}[0-9][A-Z0-9]{4,12})\b)""",
        RegexOption.IGNORE_CASE
    )

    // Total Fee summary regex (takes precedence over summing itemized fees if present)
    private val totalFeeRegex = Regex(
        """\b(?:jumla\s+ya\s+(?:ada|makato|tozo|gharama)|total\s+(?:fee|fees|charges?))\s*(?:\bni\b|\bis\b|:|=|-)?\s*(?:$CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)""",
        RegexOption.IGNORE_CASE
    )

    // Individual Fee / Charge / Levy / Tax segments (supports combined "Ada/Tozo", "Ada & VAT", "Bank Charges", etc.)
    private val itemizedFeeRegex = Regex(
        """\b(?:(?:ada|makato|tozo|gharama)(?:\s*(?:/|&|\bna\b)\s*(?:ada|makato|tozo|gharama|vat|ushuru))?(?:\s+ya\s+[a-z]{2,16}){0,3}|kodi\s+(?:ya\s+)?(?:serikali|muamala|miamala|simu|vat|tozo)|ushuru(?:\s+wa\s+serikali)?|(?:govt\.?|government|service|txn|transaction|transfer|withdrawal|monthly|ledger|maintenance|sms(?:\s+alert)?|bank|atm|card|stamp)?\s*(?:fee|fees|charges?|levy|vat|excise(?:\s+duty)?|stamp\s+duty|commission)(?:\s*(?:/|&|\band\b)\s*(?:fee|fees|charges?|levy|vat))?)\b\s*(?:\bni\b|\bis\b|\bof\b|\bwa\b|:|=|-)?\s*(?:kiasi\s+cha\s+|ya\s+)?(?:$CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)""",
        RegexOption.IGNORE_CASE
    )

    // Passive Swahili or English fee-after-amount deduction:
    // e.g. "Imekatwa Tsh 2,500 ada ya akaunti", "A/C debited with TZS 2,000 being Monthly Maintenance Fee", "charged TZS 500 as Transfer Fee"
    private val standaloneFeeDeductionVerbRegex = Regex(
        """(?:(?:imekatwa|kimekatwa|zimekatwa|umekatwa|debited(?:\s+with)?|charged(?:\s+with)?|deducted)\s+(?:kiasi\s+cha\s+|of\s+)?(?:$CUR_PAT)?\s*($AMT_PAT)[^.\n]{0,60}\b(?:ada|makato|tozo|gharama|fee|fees|charge|charges|levy|vat|commission|excise|stamp\s+duty|huduma(?:\s+ya\s+(?:mwezi|akaunti|sms|ujumbe|benki|kadi))?|mwezi|monthly|ledger|maintenance|sms(?:\s+alert)?)\b|(?:$CUR_PAT)\s*($AMT_PAT)\s+(?:imekatwa|zimekatwa|kimekatwa|deducted|charged|debited)[^.\n]{0,60}\b(?:ada|makato|tozo|gharama|fee|fees|charge|charges|levy|vat|commission|excise|stamp\s+duty|huduma|mwezi|monthly|ledger|maintenance|sms(?:\s+alert)?)\b)""",
        RegexOption.IGNORE_CASE
    )

    // Credit / Money In patterns (direct, descriptive+currency, and amount-first Swahili passive)
    private val creditVerbFirstRegexes: List<Regex> = listOf(
        Regex(
            """\b(?:umepokea|imeingia|zimeingia|umeingiziwa|imeingiziwa|imewekwa|zimewekwa|umeweka|umewekewa|umeongezewa|umerudishiwa|received|credited(?:\s+with)?|deposited|deposit\s+of|credit(?:\s+amt|\s+amount|\s+of)?|cash[\s-]?in|incoming|inward|\bcr\b)\b\s*(?:kiasi\s+cha\s+|pesa\s+|malipo\s+ya\s+)?(?:\bni\b|\bof\b|:|=)?\s*(?:$CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """\b(?:umepokea|imeingia|zimeingia|umeingiziwa|imeingiziwa|imewekwa|zimewekwa|umeweka|umewekewa|umeongezewa|umerudishiwa|received|credited(?:\s+with)?|deposited|deposit\s+of|credit(?:\s+amt|\s+amount|\s+of)?|cash[\s-]?in|incoming|inward)\b\s+(?:(?!(?:salio|balance|bal|ada|makato|tozo|gharama|fee|fees|charges?|levy|vat|kodi\s+ya\s+serikali)\b)[a-z0-9'*\-/]{1,18}\s+){1,6}(?:$CUR_PAT)\s*(?<![0-9,])($AMT_PAT)""",
            RegexOption.IGNORE_CASE
        )
    )

    private val creditAmountFirstRegex = Regex(
        """(?:$CUR_PAT)\s*($AMT_PAT)\s+(?:zimeingia|imeingia|zimeingizwa|imeingizwa|zimewekwa|imewekwa|zimepokelewa|imepokelewa|credited|deposited|received)""",
        RegexOption.IGNORE_CASE
    )

    // Debit / Money Out / Spent / Sent / Withdrawn patterns (direct, descriptive+currency, and amount-first)
    private val debitVerbFirstRegexes: List<Regex> = listOf(
        Regex(
            """\b(?:umetuma|umelipa|umelipia|umetoa|umenunua|umefanya\s+malipo(?:\s+ya)?|malipo\s+ya|imetumwa|zimetumwa|imelipwa|zimelipwa|imetolewa|zimetolewa|imetoka|zimetoka|imekatwa|zimekatwa|kimekatwa|sent|paid|withdrawn|withdrew|withdrawal\s+of|payment\s+of|purchase\s+of|debited(?:\s+with)?|debit(?:\s+amt|\s+amount|\s+of)?|cash[\s-]?out|transferred\s+out|\bdr\b)\b\s*(?:kiasi\s+cha\s+|pesa\s+|malipo\s+ya\s+|bili\s+ya\s+|muda\s+wa\s+maongezi\s+wa\s+|luku\s+ya\s+|bando\s+la\s+)?(?:\bni\b|\bof\b|:|=)?\s*(?:$CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """\b(?:umetuma|umelipa|umelipia|umetoa|umenunua|umefanya\s+malipo(?:\s+ya)?|malipo\s+ya|imetumwa|zimetumwa|imelipwa|zimelipwa|imetolewa|zimetolewa|imetoka|zimetoka|sent|paid|withdrawn|withdrew|withdrawal\s+of|payment\s+of|purchase\s+of|debited(?:\s+with)?|debit(?:\s+amt|\s+amount|\s+of)?|cash[\s-]?out|transferred\s+out)\b\s+(?:(?!(?:salio|balance|bal|ada|makato|tozo|gharama|fee|fees|charges?|levy|vat|kodi\s+ya\s+serikali)\b)[a-z0-9'*\-/]{1,18}\s+){1,6}(?:$CUR_PAT)\s*(?<![0-9,])($AMT_PAT)""",
            RegexOption.IGNORE_CASE
        )
    )

    private val debitAmountFirstRegex = Regex(
        """(?:$CUR_PAT)\s*($AMT_PAT)\s+(?:zimetumwa|imetumwa|zimelipwa|imelipwa|zimetolewa|imetolewa|zimetoka|imetoka|zimekatwa|imekatwa|kimekatwa|debited|withdrawn|sent|paid)""",
        RegexOption.IGNORE_CASE
    )

    private val transferGenericRegex = Regex(
        """\btransfer(?:red)?\s*(?:kiasi\s+cha\s+|of\s+)?(?:$CUR_PAT)?\s*(?<![0-9,])($AMT_PAT)([^.\n]{0,60})""",
        RegexOption.IGNORE_CASE
    )

    private val creditCounterpartyRegex = Regex(
        """(?:kutoka\s+kwa|kutoka|from)\s+(?:(?:mpesa|m-pesa|airtel(?:\s+money)?|halopesa|halo\s+pesa|mixx(?:\s+by\s+yas)?|tigopesa|tigo\s+pesa|t-?pesa|azampesa|selcom)\s*[;:\-]\s*)?(?:(?:255|0)\d{8,11}\s+(?=[A-Za-z]))?([A-Za-z0-9][A-Za-z0-9\s\-&'./]{1,42}?)(?=\s*(?:\(|,|;|tarehe|mnamo|kumb|ref|salio|ada|makato|tozo|vat|new\s+bal|avail|bal|on\s+\d|\.|\n|$))""",
        RegexOption.IGNORE_CASE
    )

    private val debitCounterpartyRegex = Regex(
        """(?:kwenda\s+kwa|kwenda|kwa\s+wakala|kwa|to)\s+(?:mpokeaji\s+(?:wa\s+(?:[A-Za-z]+\s+)?)?|wakala\s+|lipa\s+namba\s+)?([A-Za-z0-9][A-Za-z0-9\s\-&'./]{1,42}?)(?=\s*(?:\(|,|;|-\s*\d|tarehe|mnamo|kumb|ref|salio|ada|makato|tozo|vat|new\s+bal|avail|bal|on\s+\d|\.|\n|$))""",
        RegexOption.IGNORE_CASE
    )

    private val inclusiveFeePrefixRegex = Regex(
        """\b(?:ikijumuisha|pamoja\s+na|incl(?:usive)?(?:\s+of)?)\s*$""",
        RegexOption.IGNORE_CASE
    )

    fun findProviderByKey(key: String): AccountProviderSpec? =
        supportedProviders.firstOrNull { it.providerKey.equals(key.trim(), ignoreCase = true) }

    /**
     * Parses a single SMS or push notification into a [ParsedAccountAlert], accurately separating
     * existing balance (`balance`), money received (`inflowAmount`), money spent (`outflowAmount`),
     * and fees/charges deducted (`feeAmount`).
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

        val hasBalanceKeyword = balanceKeywordRegex.containsMatchIn(combined)
        val hasMovementVerb = creditVerbFirstRegexes.any { it.containsMatchIn(combined) } ||
            creditAmountFirstRegex.containsMatchIn(combined) ||
            debitVerbFirstRegexes.any { it.containsMatchIn(combined) } ||
            debitAmountFirstRegex.containsMatchIn(combined)
        if (otpNoiseRegex.containsMatchIn(combined) && !hasBalanceKeyword && !hasMovementVerb) {
            return null
        }

        // Identify provider from package name, sender/title, or message text
        val provider = detectProvider(cleanSender, cleanBody, packageName) ?: return null

        // 1. Extract current/new balance (`Salio lililopo`)
        val balanceMatch = extractBalance(cleanBody, combined)
        val hasExplicitBalance = balanceMatch != null
        if (!hasBalanceKeyword && promoNoiseRegex.containsMatchIn(combined)) {
            return null
        }
        if (hasBalanceKeyword && !hasExplicitBalance && promoNoiseRegex.containsMatchIn(combined)) {
            return null
        }

        val excludedRanges = mutableListOf<IntRange>()
        if (balanceMatch != null) {
            excludedRanges += balanceMatch.fullRange
        }

        // 2. Extract deducted fees / charges (`Pesa iliyokatwa`) BEFORE principal credit/debit
        val feeExtraction = extractFees(cleanBody, excludedRanges)
        val feeAmount = feeExtraction.totalFee
        excludedRanges.addAll(feeExtraction.matchedRanges)

        // 3. Extract Money In (`Pesa iliyoingia`) excluding balance and fee ranges
        val inflowMatch = extractInflow(cleanBody, excludedRanges)
        val inflowAmount = inflowMatch?.amount ?: 0.0
        if (inflowMatch != null) {
            excludedRanges += inflowMatch.numberRange
        }

        // 4. Extract Money Out / Spent (`Pesa iliyotumiwa`) excluding balance, fee, and inflow ranges
        val outflowMatch = extractOutflow(cleanBody, excludedRanges)
        val outflowAmount = outflowMatch?.amount ?: 0.0

        // Must have either a verified balance OR (non-promo SMS with at least one verified inflow/outflow/fee)
        val hasAnyMovement = inflowAmount > 0.0 || outflowAmount > 0.0 || feeAmount > 0.0
        if (!hasExplicitBalance && !hasAnyMovement) return null
        if (!hasExplicitBalance && promoNoiseRegex.containsMatchIn(combined)) return null

        val finalBalance = balanceMatch?.amount ?: 0.0
        val currency = balanceMatch?.currency ?: detectFallbackCurrency(cleanBody)

        val accountHint = accountMaskRegex.find(combined)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        val txnAmount: Double?
        val txnIsCredit: Boolean?
        when {
            inflowAmount > 0.0 && outflowAmount <= 0.0 -> {
                txnAmount = inflowAmount
                txnIsCredit = true
            }
            outflowAmount > 0.0 && inflowAmount <= 0.0 -> {
                txnAmount = outflowAmount
                txnIsCredit = false
            }
            inflowAmount > 0.0 && outflowAmount > 0.0 -> {
                if ((inflowMatch?.numberRange?.first ?: Int.MAX_VALUE) <= (outflowMatch?.numberRange?.first ?: Int.MAX_VALUE)) {
                    txnAmount = inflowAmount
                    txnIsCredit = true
                } else {
                    txnAmount = outflowAmount
                    txnIsCredit = false
                }
            }
            feeAmount > 0.0 -> {
                txnAmount = feeAmount
                txnIsCredit = false
            }
            else -> {
                txnAmount = null
                txnIsCredit = null
            }
        }

        val counterparty = extractCounterparty(cleanBody, isCredit = txnIsCredit == true)

        val refMatch = referenceRegex.find(cleanBody)
        val ref = (refMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: refMatch?.groupValues?.getOrNull(2)?.takeIf { it.isNotBlank() }
            ?: "").uppercase(Locale.ROOT)

        val snippet = cleanBody.replace(Regex("""\s+"""), " ").take(160)

        return ParsedAccountAlert(
            provider = provider,
            balance = finalBalance,
            currency = currency,
            accountHint = accountHint,
            txnAmount = txnAmount,
            txnIsCredit = txnIsCredit,
            reference = ref,
            rawSnippet = snippet,
            hasExplicitBalance = hasExplicitBalance,
            inflowAmount = FinancialMathEngine.safeMoney(inflowAmount),
            outflowAmount = FinancialMathEngine.safeMoney(outflowAmount),
            feeAmount = FinancialMathEngine.safeMoney(feeAmount),
            counterparty = counterparty
        )
    }

    /**
     * Parses pasted text containing ONE or MULTIPLE Bank / Mobile Money SMS messages,
     * returning EVERY parsed SMS entry in order (without collapsing multiple transactions
     * belonging to the same account).
     */
    fun parseTransactionBatch(rawText: String): List<ParsedAccountAlert> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val doubleLineChunks = trimmed.split(Regex("""\n\s*\n+""")).map { it.trim() }.filter { it.isNotEmpty() }
        val chunks = if (doubleLineChunks.size > 1) {
            doubleLineChunks
        } else {
            val singleLines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
            fun isAlertLine(line: String): Boolean =
                balanceKeywordRegex.containsMatchIn(line) ||
                    creditVerbFirstRegexes.any { it.containsMatchIn(line) } ||
                    debitVerbFirstRegexes.any { it.containsMatchIn(line) } ||
                    creditAmountFirstRegex.containsMatchIn(line) ||
                    debitAmountFirstRegex.containsMatchIn(line)

            val alertLineCount = singleLines.count { isAlertLine(it) }
            if (alertLineCount > 1) {
                val grouped = mutableListOf<String>()
                var pendingHeader: String? = null
                singleLines.forEach { line ->
                    if (!isAlertLine(line) && line.length <= 36 && !line.any { it.isDigit() }) {
                        pendingHeader = line
                    } else {
                        grouped += if (pendingHeader != null) "$pendingHeader\n$line" else line
                        pendingHeader = null
                    }
                }
                grouped
            } else {
                listOf(trimmed)
            }
        }

        val results = mutableListOf<ParsedAccountAlert>()
        chunks.forEach { chunk ->
            val lines = chunk.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val sender = if (lines.size >= 2 && lines.first().length <= 36) lines.first() else ""
            val parsed = parseAlert(senderOrTitle = sender, body = chunk)
            if (parsed != null) {
                results += parsed
            }
        }
        return results
    }

    /**
     * Parses pasted text that may contain ONE or MULTIPLE Bank / Mobile Money SMS messages
     * separated by blank lines or message boundaries. Keeps the latest/last balance per account.
     */
    fun parseBatch(rawText: String): List<ParsedAccountAlert> {
        val all = parseTransactionBatch(rawText)
        if (all.isEmpty()) return emptyList()
        val byAccountId = LinkedHashMap<String, ParsedAccountAlert>()
        all.forEach { parsed ->
            val id = accountIdFor(parsed.provider.providerKey, parsed.accountHint)
            val prev = byAccountId[id]
            byAccountId[id] = if (prev != null && !parsed.hasExplicitBalance && prev.hasExplicitBalance) {
                parsed.copy(balance = prev.balance, hasExplicitBalance = true)
            } else {
                parsed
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

    private data class BalanceExtraction(
        val amount: Double,
        val currency: String,
        val fullRange: IntRange
    )

    private data class FeeExtraction(
        val totalFee: Double,
        val matchedRanges: List<IntRange>
    )

    private data class AmountSpanMatch(
        val amount: Double,
        val numberRange: IntRange
    )

    private fun extractBalance(cleanBody: String, combined: String): BalanceExtraction? {
        fun tryRegexList(regexes: List<Regex>, skipPriorPrefixed: Boolean): BalanceExtraction? {
            var bestCandidate: BalanceExtraction? = null
            for (regex in regexes) {
                val targetText = if (regex.containsMatchIn(cleanBody)) cleanBody else combined
                val matches = regex.findAll(targetText).toList()
                for (match in matches) {
                    if (skipPriorPrefixed) {
                        val before = targetText.substring(maxOf(0, match.range.first - 24), match.range.first)
                        if (priorBalancePrefixRegex.containsMatchIn(before) ||
                            match.value.contains("awali", ignoreCase = true) ||
                            match.value.contains("opening", ignoreCase = true) ||
                            match.value.contains("kabla", ignoreCase = true)
                        ) {
                            continue
                        }
                    }
                    val curBefore = match.groupValues.getOrNull(1).orEmpty().trim()
                    val rawNum = match.groupValues.getOrNull(2).orEmpty().replace(",", "").trim()
                    val curAfter = match.groupValues.getOrNull(3).orEmpty().trim()
                    val amount = rawNum.toDoubleOrNull()
                    if (amount != null && amount.isFinite() && amount >= 0.0 && amount <= 100_000_000_000.0) {
                        val rangeInBody = if (targetText === cleanBody) match.range else IntRange.EMPTY
                        val candidate = BalanceExtraction(
                            amount = FinancialMathEngine.safeMoney(amount),
                            currency = normalizeCurrency(curBefore.ifBlank { curAfter }),
                            fullRange = rangeInBody
                        )
                        // Prefer the last balance if multiple balances appear in one statement SMS (closing balance at end)
                        bestCandidate = candidate
                    }
                }
                if (bestCandidate != null) return bestCandidate
            }
            return null
        }

        // 1. Try explicit new/current/available balance patterns first
        tryRegexList(prioritizedNewBalanceRegexes, skipPriorPrefixed = true)?.let { return it }
        // 2. Try general balance patterns skipping opening/previous balance
        tryRegexList(generalBalanceRegexes, skipPriorPrefixed = true)?.let { return it }
        // 3. Fallback if only a single labeled balance exists
        return tryRegexList(generalBalanceRegexes, skipPriorPrefixed = false)
    }

    private fun extractFees(cleanBody: String, excluded: List<IntRange>): FeeExtraction {
        val matchedRanges = mutableListOf<IntRange>()

        // Check if an explicit "Total Fee / Jumla ya makato" appears
        val totalMatch = totalFeeRegex.findAll(cleanBody).firstOrNull { match ->
            !overlapsAny(match.groups[1]?.range ?: match.range, excluded)
        }
        if (totalMatch != null) {
            val totalVal = parseSafePositiveOrZero(totalMatch.groupValues.getOrNull(1))
            matchedRanges += (totalMatch.groups[1]?.range ?: totalMatch.range)
            // Also exclude all itemized fee sub-ranges so principal extractor never mistakes e.g. "Ada 500, Tozo 200"
            itemizedFeeRegex.findAll(cleanBody).forEach { m ->
                m.groups[1]?.range?.let { matchedRanges += it }
            }
            if (totalVal != null) {
                return FeeExtraction(FinancialMathEngine.safeMoney(totalVal), matchedRanges)
            }
        }

        var sumFee = 0.0
        itemizedFeeRegex.findAll(cleanBody).forEach { match ->
            val numRange = match.groups[1]?.range ?: match.range
            val beforePrefix = cleanBody.substring(maxOf(0, match.range.first - 24), match.range.first)
            if (inclusiveFeePrefixRegex.containsMatchIn(beforePrefix)) {
                matchedRanges += numRange
                return@forEach
            }
            if (!overlapsAny(numRange, excluded) && !overlapsAny(numRange, matchedRanges)) {
                val amt = parseSafePositiveOrZero(match.groupValues.getOrNull(1))
                if (amt != null) {
                    matchedRanges += numRange
                    if (amt > 0.0) {
                        sumFee = FinancialMathEngine.addMoney(sumFee, amt)
                    }
                }
            }
        }

        // Handle passive fee sentence (e.g. "Imekatwa Tsh 2,500 ada ya akaunti" or "debited with TZS 2,000 being Monthly Maintenance Fee")
        standaloneFeeDeductionVerbRegex.findAll(cleanBody).forEach { match ->
            val g1 = match.groups[1]
            val g2 = match.groups[2]
            val targetGroup = if (g1 != null && g1.value.isNotBlank()) g1 else g2
            val numRange = targetGroup?.range ?: match.range
            if (!overlapsAny(numRange, excluded) && !overlapsAny(numRange, matchedRanges)) {
                val amt = parseSafePositiveOrZero(targetGroup?.value)
                if (amt != null && amt > 0.0) {
                    matchedRanges += numRange
                    matchedRanges += match.range
                    sumFee = FinancialMathEngine.addMoney(sumFee, amt)
                }
            }
        }

        return FeeExtraction(FinancialMathEngine.safeMoney(sumFee), matchedRanges)
    }

    private fun extractInflow(cleanBody: String, excluded: List<IntRange>): AmountSpanMatch? {
        for (regex in creditVerbFirstRegexes) {
            for (match in regex.findAll(cleanBody)) {
                val numGroup = match.groups[1] ?: continue
                if (overlapsAny(numGroup.range, excluded)) continue
                val amt = parseSafePositiveOrZero(numGroup.value)?.takeIf { it > 0.0 } ?: continue
                return AmountSpanMatch(amt, numGroup.range)
            }
        }
        for (match in creditAmountFirstRegex.findAll(cleanBody)) {
            val numGroup = match.groups[1] ?: continue
            if (overlapsAny(numGroup.range, excluded)) continue
            val amt = parseSafePositiveOrZero(numGroup.value)?.takeIf { it > 0.0 } ?: continue
            return AmountSpanMatch(amt, numGroup.range)
        }
        for (match in transferGenericRegex.findAll(cleanBody)) {
            val numGroup = match.groups[1] ?: continue
            if (overlapsAny(numGroup.range, excluded)) continue
            val tail = match.groupValues.getOrNull(2).orEmpty().lowercase(Locale.ROOT)
            if (tail.contains("to your") || tail.contains("kwenye akaunti yako") || tail.contains("into a/c")) {
                val amt = parseSafePositiveOrZero(numGroup.value)?.takeIf { it > 0.0 } ?: continue
                return AmountSpanMatch(amt, numGroup.range)
            }
        }
        return null
    }

    private fun extractOutflow(cleanBody: String, excluded: List<IntRange>): AmountSpanMatch? {
        for (regex in debitVerbFirstRegexes) {
            for (match in regex.findAll(cleanBody)) {
                val numGroup = match.groups[1] ?: continue
                if (overlapsAny(numGroup.range, excluded)) continue
                // Guard against "Umepokea malipo ya Tsh 50,000" and "kumbukumbu ya malipo.: 26405..."
                val prefixWindow = cleanBody.substring(maxOf(0, match.range.first - 24), match.range.first).lowercase(Locale.ROOT)
                if (prefixWindow.contains("umepokea") ||
                    prefixWindow.contains("received") ||
                    prefixWindow.contains("kumbukumbu") ||
                    prefixWindow.contains("kumb.") ||
                    prefixWindow.contains("risiti")
                ) {
                    continue
                }
                val amt = parseSafePositiveOrZero(numGroup.value)?.takeIf { it > 0.0 } ?: continue
                return AmountSpanMatch(amt, numGroup.range)
            }
        }
        for (match in debitAmountFirstRegex.findAll(cleanBody)) {
            val numGroup = match.groups[1] ?: continue
            if (overlapsAny(numGroup.range, excluded)) continue
            val amt = parseSafePositiveOrZero(numGroup.value)?.takeIf { it > 0.0 } ?: continue
            return AmountSpanMatch(amt, numGroup.range)
        }
        for (match in transferGenericRegex.findAll(cleanBody)) {
            val numGroup = match.groups[1] ?: continue
            if (overlapsAny(numGroup.range, excluded)) continue
            val tail = match.groupValues.getOrNull(2).orEmpty().lowercase(Locale.ROOT)
            if (!(tail.contains("to your") || tail.contains("kwenye akaunti yako") || tail.contains("into a/c"))) {
                val amt = parseSafePositiveOrZero(numGroup.value)?.takeIf { it > 0.0 } ?: continue
                return AmountSpanMatch(amt, numGroup.range)
            }
        }
        return null
    }

    private fun extractCounterparty(cleanBody: String, isCredit: Boolean): String {
        val regex = if (isCredit) creditCounterpartyRegex else debitCounterpartyRegex
        val raw = regex.find(cleanBody)?.groupValues?.getOrNull(1).orEmpty()
        return raw.replace(Regex("""\s+"""), " ")
            .trim(' ', '-', ':', '.', ',', '/')
            .take(40)
    }

    private fun overlapsAny(range: IntRange, others: List<IntRange>): Boolean {
        if (range.isEmpty()) return false
        return others.any { o -> !o.isEmpty() && range.first <= o.last && o.first <= range.last }
    }

    private fun parseSafePositiveOrZero(raw: String?): Double? {
        val clean = raw.orEmpty().replace(",", "").trim()
        val parsed = clean.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed < 0.0 || parsed > 100_000_000_000.0) return null
        return FinancialMathEngine.safeMoney(parsed)
    }

    private fun detectFallbackCurrency(text: String): String {
        val upper = text.uppercase(Locale.ROOT)
        return when {
            upper.contains("USD") || upper.contains("$") -> "USD"
            upper.contains("KES") || upper.contains("KSH") -> "KES"
            upper.contains("UGX") -> "UGX"
            else -> "TZS"
        }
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

        fun findTokenRange(text: String, token: String): IntRange? {
            if (text.isBlank()) return null
            val cleanTok = token.trim().lowercase(Locale.ROOT)
            return if (cleanTok.contains(" ") || cleanTok.contains("-") || cleanTok.contains("&") || cleanTok.length >= 6) {
                val idx = text.indexOf(cleanTok)
                if (idx >= 0) idx until (idx + cleanTok.length) else null
            } else {
                Regex("""\b${Regex.escape(cleanTok)}\b""").find(text)?.range
            }
        }

        // Check specific providers (excluding generic bank_other) in sender first
        val specificProviders = supportedProviders.filter { it.providerKey != "bank_other" }
        specificProviders.firstOrNull { spec ->
            spec.matchTokens.any { token -> findTokenRange(lowerSender, token) != null }
        }?.let { return it }

        // In body text, score each provider so recipient/sender counterparty networks ("kwenda kwa Airtel", "kutoka Halopesa")
        // never override the user's own wallet ("miamala ya Mixx", "MIXX huwasiliana", "Salio la M-Pesa").
        val scored = specificProviders.mapNotNull { spec ->
            var bestScore = Int.MIN_VALUE
            for (token in spec.matchTokens) {
                val cleanTok = token.trim().lowercase(Locale.ROOT)
                val regex = if (cleanTok.contains(" ") || cleanTok.contains("-") || cleanTok.contains("&") || cleanTok.length >= 6) {
                    Regex(Regex.escape(cleanTok))
                } else {
                    Regex("""\b${Regex.escape(cleanTok)}\b""")
                }
                for (m in regex.findAll(lowerBody)) {
                    val before = lowerBody.substring(maxOf(0, m.range.first - 36), m.range.first)
                    val after = lowerBody.substring(m.range.last + 1, minOf(lowerBody.length, m.range.last + 28))
                    var score = 3
                    if (Regex("""\b(?:kutoka(?:\s+kwa)?|kwenda(?:\s+kwa)?|mpokeaji(?:\s+wa)?|from|to)\s+(?:[a-z]+\s+){0,2}$""").containsMatchIn(before)) {
                        score -= 10
                    }
                    if (Regex("""\b(?:salio(?:\s+[a-z]+){0,3}\s+la|miamala\s+ya|huduma\s+ya|akaunti\s+ya)\s*$""").containsMatchIn(before) ||
                        Regex("""^\s*(?:huwasiliana|mkononi|kiganjani|simbanking|balance|bal)\b""").containsMatchIn(after)
                    ) {
                        score += 10
                    }
                    // Sign-off footer near end of SMS (e.g. "... Mixx.LKS", "... MIXX huwasiliana...")
                    if (m.range.first >= lowerBody.length / 2 && score > 0) {
                        score += 2
                    }
                    if (score > bestScore) bestScore = score
                }
            }
            if (bestScore > Int.MIN_VALUE) spec to bestScore else null
        }
        if (scored.isNotEmpty()) {
            return scored.maxBy { it.second }.first
        }

        // Fallback to generic Bank only if bank/account wording is present
        val genericBank = supportedProviders.first { it.providerKey == "bank_other" }
        if (genericBank.matchTokens.any { findTokenRange(lowerSender, it) != null || findTokenRange(lowerBody, it) != null }) {
            return genericBank
        }
        return null
    }

    private fun normalizeCurrency(raw: String): String {
        val clean = raw.trim().trimEnd('.').uppercase(Locale.ROOT)
        return when {
            clean.isEmpty() || clean.startsWith("T") || clean.startsWith("SH") -> "TZS"
            clean == "$" || clean == "USD" -> "USD"
            clean == "KES" || clean == "KSH" -> "KES"
            clean == "UGX" -> "UGX"
            else -> "TZS"
        }
    }
}
