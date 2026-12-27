package tz.mengidata.app.i18n

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class AppLanguage(val code: String) {
    SW("sw"),
    EN("en")
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: LIGHT
    }
}

enum class PeriodFilter(val key: String, val labelSw: String, val labelEn: String) {
    DAY("day", "Leo", "Today"),
    WEEK("week", "Wiki", "Week"),
    MONTH("month", "Mwezi Huu", "This Month"),
    LAST_MONTHS("last_months", "Miezi Iliyopita", "Last Months"),
    MONTHS_6("months6", "Miezi 6", "6 Months"),
    YEAR("year", "Mwaka", "Year"),
    ALL("all", "Yote", "All")
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val nameSw: String,
    val nameEn: String,
    val isInternational: Boolean = true
)

fun tr(lang: AppLanguage, sw: String, en: String): String =
    if (lang == AppLanguage.EN) en else sw

object FormatUtils {
    val supportedCurrencies: List<CurrencyOption> = listOf(
        CurrencyOption("TZS", "TSh (TZ)", "Shilingi ya Tanzania", "Tanzanian Shilling", isInternational = false)
    )

    val internationalCurrencies: List<CurrencyOption>
        get() = supportedCurrencies.filter { it.isInternational }

    fun normalizeCurrencyCode(raw: String?): String {
        val clean = raw?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return supportedCurrencies.firstOrNull { it.code == clean }?.code ?: "TZS"
    }

    fun findCurrency(code: String?): CurrencyOption {
        val clean = code?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return supportedCurrencies.firstOrNull { it.code == clean } ?: supportedCurrencies.first()
    }

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val isoTimestampFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US)

    private val numberFormatLocal: ThreadLocal<DecimalFormat> = ThreadLocal.withInitial {
        DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    }

    private val decimalFormatLocal: ThreadLocal<DecimalFormat> = ThreadLocal.withInitial {
        DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
    }

    private val monthsSw = arrayOf("Jan", "Feb", "Mac", "Apr", "Mei", "Jun", "Jul", "Ago", "Sep", "Okt", "Nov", "Des")
    private val monthsEn = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    fun todayIso(): String = LocalDate.now().format(isoDateFormatter)

    fun nowIsoTimestamp(): String = LocalDateTime.now().format(isoTimestampFormatter)

    fun addDaysIso(baseIso: String, days: Int): String {
        val date = parseLocalDateFast(baseIso) ?: LocalDate.now()
        return date.plusDays(days.toLong()).format(isoDateFormatter)
    }

    fun addMonthsIso(baseIso: String, months: Int): String {
        val date = parseLocalDateFast(baseIso) ?: LocalDate.now()
        return date.plusMonths(months.toLong()).format(isoDateFormatter)
    }

    private val isoMonthPrefixRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])")
    private val isoDatePrefixRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])")

    fun monthKey(isoDate: String): String {
        val clean = isoDate.trim()
        return if (clean.length >= 7 && isoMonthPrefixRegex.containsMatchIn(clean)) {
            clean.substring(0, 7)
        } else {
            todayIso().substring(0, 7)
        }
    }

    fun currentMonthKey(reference: LocalDate = LocalDate.now()): String =
        reference.format(isoDateFormatter).substring(0, 7)

    fun previousMonthKey(reference: LocalDate = LocalDate.now()): String =
        reference.minusMonths(1).format(isoDateFormatter).substring(0, 7)

    fun shortMonthLabel(monthKey: String, lang: AppLanguage): String {
        val monthNum = if (monthKey.length >= 2) monthKey.substring(monthKey.length - 2).toIntOrNull() else null
        if (monthNum == null || monthNum !in 1..12) return monthKey
        val arr = if (lang == AppLanguage.EN) monthsEn else monthsSw
        return arr[monthNum - 1]
    }

    fun monthYearLabel(monthKey: String, lang: AppLanguage): String {
        val clean = monthKey.trim()
        if (clean.length < 7 || !isoMonthPrefixRegex.containsMatchIn(clean)) return clean
        val monthShort = shortMonthLabel(clean.substring(0, 7), lang)
        val year = clean.substring(0, 4)
        return "$monthShort $year"
    }

    fun completedPastMonthKeys(
        extraIsoDates: Collection<String> = emptyList(),
        minMonths: Int = 12,
        reference: LocalDate = LocalDate.now()
    ): List<String> {
        val currentKey = currentMonthKey(reference)
        val keys = LinkedHashSet<String>(minMonths + 4)
        for (offset in 1..minMonths.coerceAtLeast(1)) {
            keys.add(reference.minusMonths(offset.toLong()).format(isoDateFormatter).substring(0, 7))
        }
        extraIsoDates.forEach { iso ->
            val clean = iso.trim()
            if (clean.length >= 7 && isoMonthPrefixRegex.containsMatchIn(clean)) {
                val mk = clean.substring(0, 7)
                if (mk < currentKey) keys.add(mk)
            }
        }
        return keys.sortedDescending()
    }

    fun periodDisplayLabel(
        period: PeriodFilter,
        lang: AppLanguage,
        selectedPastMonthKey: String? = null,
        reference: LocalDate = LocalDate.now()
    ): String {
        if (period == PeriodFilter.LAST_MONTHS) {
            val target = resolvePastMonthKey(selectedPastMonthKey, reference)
            return monthYearLabel(target, lang)
        }
        return if (lang == AppLanguage.EN) period.labelEn else period.labelSw
    }

    fun resolvePastMonthKey(
        selectedPastMonthKey: String?,
        reference: LocalDate = LocalDate.now()
    ): String {
        val currentKey = currentMonthKey(reference)
        val candidate = selectedPastMonthKey?.trim()?.take(7).orEmpty()
        return if (candidate.length == 7 && isoMonthPrefixRegex.containsMatchIn(candidate) && candidate < currentKey) {
            candidate
        } else {
            previousMonthKey(reference)
        }
    }

    fun nowTimeHHmm(): String =
        LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

    private val isoTimeRegex = Regex("(?:T|\\s)(\\d{2}:\\d{2})")

    /**
     * Extracts a clean 24-hour clock string (`HH:mm`, e.g. `14:35`) from an ISO timestamp
     * such as `2026-12-06T14:35:12.123`. Returns empty string if no time component exists.
     */
    fun formatTimeFromIso(timestampIso: String): String {
        val match = isoTimeRegex.find(timestampIso.trim()) ?: return ""
        return match.groupValues.getOrNull(1).orEmpty()
    }

    /**
     * Combines an ISO date (or friendly date label) with the HH:mm clock time extracted
     * from [timestampIso], e.g. `2026-12-06 · 14:35` or `Leo · 6 Des · 14:35`.
     */
    fun formatDateWithTime(
        dateIso: String,
        timestampIso: String,
        lang: AppLanguage,
        friendly: Boolean = false
    ): String {
        val cleanDate = dateIso.trim()
        val baseDate = when {
            cleanDate.isBlank() -> ""
            friendly -> friendlyDateLabel(cleanDate, lang)
            else -> cleanDate.take(10)
        }
        val timePart = formatTimeFromIso(timestampIso).ifBlank { formatTimeFromIso(cleanDate) }
        return when {
            baseDate.isNotBlank() && timePart.isNotBlank() -> "$baseDate · $timePart"
            baseDate.isNotBlank() -> baseDate
            timePart.isNotBlank() -> timePart
            else -> "—"
        }
    }

    fun friendlyDateLabel(isoDate: String, lang: AppLanguage): String {
        val clean = isoDate.trim()
        if (clean.length < 10) return clean
        val datePart = clean.substring(0, 10)
        val today = LocalDate.now()
        val todayStr = today.format(isoDateFormatter)
        val day = datePart.substring(8, 10).toIntOrNull()
        val monthShort = shortMonthLabel(datePart.substring(0, 7), lang)
        val year = datePart.substring(0, 4)
        val compact = if (day != null) "$day $monthShort" else clean
        return when (datePart) {
            todayStr -> "${tr(lang, "Leo", "Today")} · $compact"
            today.minusDays(1).format(isoDateFormatter) -> "${tr(lang, "Jana", "Yesterday")} · $compact"
            today.plusDays(1).format(isoDateFormatter) -> "${tr(lang, "Kesho", "Tomorrow")} · $compact"
            else -> if (year == todayStr.substring(0, 4)) compact else "$compact $year"
        }
    }

    fun formatMoney(amount: Double, currency: String = "TZS"): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val cur = currency.trim().ifBlank { "TZS" }.uppercase(Locale.ROOT)
        if (cur == "TZS") {
            val rounded = safeAmount.roundToLong()
            val prefix = if (rounded < 0) "-" else ""
            val formatted = numberFormatLocal.get()?.format(abs(rounded)) ?: abs(rounded).toString()
            return "$prefix$cur $formatted"
        }
        val absVal = abs(safeAmount)
        val prefix = if (safeAmount < -0.004) "-" else ""
        val hasDecimals = abs(absVal - absVal.roundToLong()) > 0.004
        val formatted = if (hasDecimals) {
            decimalFormatLocal.get()?.format(absVal) ?: String.format(Locale.US, "%.2f", absVal)
        } else {
            val rounded = absVal.roundToLong()
            numberFormatLocal.get()?.format(rounded) ?: rounded.toString()
        }
        return "$prefix$cur $formatted"
    }

    fun formatCompactMoney(amount: Double, currency: String = "TZS"): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val cur = currency.trim().ifBlank { "TZS" }.uppercase(Locale.ROOT)
        val absVal = abs(safeAmount)
        val sign = if (safeAmount < -0.004) "-" else ""
        return when {
            absVal >= 1_000_000_000 -> String.format(Locale.US, "%s%s %.1fB", sign, cur, absVal / 1_000_000_000.0)
            absVal >= 1_000_000 -> String.format(Locale.US, "%s%s %.1fM", sign, cur, absVal / 1_000_000.0)
            absVal >= 10_000 -> String.format(Locale.US, "%s%s %.0fK", sign, cur, absVal / 1_000.0)
            else -> formatMoney(safeAmount, cur)
        }
    }

    fun formatEditableAmount(amount: Double, currency: String = "TZS"): String {
        if (!amount.isFinite() || amount <= 0.0) return ""
        val cur = currency.trim().ifBlank { "TZS" }.uppercase(Locale.ROOT)
        if (cur == "TZS") {
            return amount.roundToLong().toString()
        }
        val roundedTwo = (amount * 100.0).roundToLong() / 100.0
        return if (abs(roundedTwo - roundedTwo.roundToLong()) <= 0.004) {
            roundedTwo.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.2f", roundedTwo)
        }
    }

    val invoiceQuantityUnits: List<String> = listOf(
        "",
        "pcs",
        "Meter",
        "cm",
        "km",
        "ft",
        "in",
        "m²",
        "kg",
        "g",
        "L",
        "roll",
        "box",
        "bag",
        "set",
        "pair",
        "hr",
        "siku"
    )

    fun formatCleanQuantity(qty: Double): String {
        val safe = if (qty.isFinite() && qty >= 0.0) qty else 0.0
        val rounded = (safe * 100.0).roundToLong() / 100.0
        return if (abs(rounded - rounded.roundToLong()) <= 0.004) {
            rounded.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded)
                .trimEnd('0')
                .trimEnd('.')
        }
    }

    fun formatQtyWithUnit(qty: Double, unit: String = ""): String {
        val qtyStr = formatCleanQuantity(qty)
        val cleanUnit = unit.trim()
        return if (cleanUnit.isBlank()) qtyStr else "$qtyStr $cleanUnit"
    }

    fun isDateInPeriod(
        isoDate: String,
        period: PeriodFilter,
        selectedPastMonthKey: String? = null,
        reference: LocalDate = LocalDate.now()
    ): Boolean {
        if (period == PeriodFilter.ALL) return true
        val clean = isoDate.trim()
        if (clean.length < 10 || !isoDatePrefixRegex.containsMatchIn(clean)) return false
        val datePart = clean.substring(0, 10)
        return when (period) {
            PeriodFilter.DAY -> datePart == reference.format(isoDateFormatter)
            PeriodFilter.WEEK -> {
                val monthPrefix = currentMonthKey(reference)
                val weekStart = maxOf(reference.minusDays(7), reference.withDayOfMonth(1))
                val refIso = reference.format(isoDateFormatter)
                datePart.startsWith(monthPrefix) &&
                    datePart >= weekStart.format(isoDateFormatter) &&
                    datePart <= refIso
            }
            PeriodFilter.MONTH -> {
                val monthPrefix = currentMonthKey(reference)
                datePart.startsWith(monthPrefix)
            }
            PeriodFilter.LAST_MONTHS -> {
                val targetMonth = resolvePastMonthKey(selectedPastMonthKey, reference)
                datePart.startsWith(targetMonth)
            }
            PeriodFilter.MONTHS_6 -> datePart >= reference.minusMonths(6).format(isoDateFormatter)
            PeriodFilter.YEAR -> datePart.startsWith(reference.year.toString())
            PeriodFilter.ALL -> true
        }
    }

    fun isOverdue(dueDateIso: String): Boolean {
        val clean = dueDateIso.trim()
        if (clean.length < 10 || !isoDatePrefixRegex.containsMatchIn(clean)) return false
        return clean.substring(0, 10) < todayIso()
    }

    private fun parseLocalDateFast(iso: String): LocalDate? {
        if (iso.length < 10) return null
        return runCatching { LocalDate.parse(iso.substring(0, 10), isoDateFormatter) }.getOrNull()
    }

    val incomeCategories = listOf(
        "Mauzo ya bidhaa",
        "Huduma",
        "Malipo ya ankara",
        "Ushauri",
        "Kamisheni",
        "Pango & kodi",
        "Mshahara & posho",
        "Riba & gawio",
        "Mazao & mifugo",
        "Usafirishaji & mizigo",
        "Ruzuku & michango",
        "Marejesho",
        "Zawadi & bonasi",
        "Mapato mengine"
    )

    val expenseCategories = listOf(
        "Kodi ya pango",
        "Umeme & maji",
        "Maji",
        "Mtandao & simu",
        "Internet & simu",
        "Mishahara",
        "Manunuzi ya bidhaa",
        "Manunuzi / stock",
        "Usafiri",
        "Mafuta & usafiri",
        "Chakula",
        "Matengenezo",
        "Ukarabati & vifaa",
        "Masoko & matangazo",
        "Kodi & vibali",
        "Kodi & leseni",
        "Afya & bima",
        "Ulinzi & usafi",
        "Usafi & mazingira",
        "Mkopo & marejesho",
        "Vifaa vya ofisi",
        "Elimu & mafunzo",
        "Ujenzi & vifaa",
        "Kilimo & mifugo",
        "Mavazi & saluni",
        "Safari & malazi",
        "Michango & sadaka",
        "Makato ya benki & simu",
        "Bili Zangu",
        "Bili ya Nyumbani",
        "Akiba",
        "Matumizi mengine",
        "Mengineyo"
    )

    val householdBillCategories = listOf(
        "Umeme & maji",
        "Maji",
        "Kodi ya pango",
        "Chakula",
        "Ulinzi & usafi",
        "Usafi & mazingira",
        "Mtandao & simu",
        "Elimu & mafunzo",
        "Afya & bima",
        "Matengenezo",
        "Ukarabati & vifaa",
        "Ujenzi & vifaa",
        "Bili ya Nyumbani",
        "Mengineyo"
    )

    val personalBillCategories = listOf(
        "Mtandao & simu",
        "Internet & simu",
        "Usafiri",
        "Mafuta & usafiri",
        "Chakula",
        "Kodi ya pango",
        "Umeme & maji",
        "Afya & bima",
        "Mkopo & marejesho",
        "Mishahara",
        "Kodi & vibali",
        "Kodi & leseni",
        "Manunuzi ya bidhaa",
        "Manunuzi / stock",
        "Masoko & matangazo",
        "Vifaa vya ofisi",
        "Mavazi & saluni",
        "Safari & malazi",
        "Michango & sadaka",
        "Makato ya benki & simu",
        "Bili Zangu",
        "Matumizi mengine",
        "Mengineyo"
    )

    val billCategories = listOf(
        "Kodi ya pango",
        "Umeme & maji",
        "Maji",
        "Mtandao & simu",
        "Internet & simu",
        "Mishahara",
        "Kodi & vibali",
        "Kodi & leseni",
        "Ulinzi & usafi",
        "Usafi & mazingira",
        "Afya & bima",
        "Mkopo & marejesho",
        "Manunuzi ya bidhaa",
        "Manunuzi / stock",
        "Matengenezo",
        "Ukarabati & vifaa",
        "Usafiri",
        "Mafuta & usafiri",
        "Chakula",
        "Masoko & matangazo",
        "Vifaa vya ofisi",
        "Elimu & mafunzo",
        "Ujenzi & vifaa",
        "Kilimo & mifugo",
        "Mavazi & saluni",
        "Safari & malazi",
        "Michango & sadaka",
        "Makato ya benki & simu",
        "Bili Zangu",
        "Bili ya Nyumbani",
        "Matumizi mengine",
        "Mengineyo"
    )

    val paymentMethods = listOf(
        "Taslimu",
        "M-Pesa",
        "Tigo Pesa",
        "Airtel Money",
        "HaloPesa",
        "AzamPesa",
        "T-Pesa",
        "Benki",
        "CRDB / NMB",
        "Lipa Namba",
        "Kadi",
        "Hundi"
    )

    fun normalizePaymentMethod(raw: String): String {
        val clean = raw.trim()
        return when (clean.lowercase(Locale.ROOT)) {
            "cash", "taslimu", "pesa taslimu" -> "Taslimu"
            "m-pesa", "mpesa" -> "M-Pesa"
            "tigo pesa", "tigopesa", "tigo-pesa", "mixx by yas", "mixx", "yas", "yas pesa", "tigo" -> "Tigo Pesa"
            "airtel money", "airtel" -> "Airtel Money"
            "halopesa", "halo pesa" -> "HaloPesa"
            "azampesa", "azam pesa" -> "AzamPesa"
            "t-pesa", "tpesa" -> "T-Pesa"
            "mobile", "simu", "mobile money" -> "M-Pesa"
            "bank", "benki", "bank transfer", "uhamisho wa benki" -> "Benki"
            "crdb", "nmb", "crdb / nmb", "benki (crdb/nmb)" -> "CRDB / NMB"
            "lipa namba", "lipanamba", "selcom", "selcom pesa", "selcompesa", "masterpass" -> "Lipa Namba"
            "card", "kadi", "visa", "mastercard" -> "Kadi"
            "cheque", "check", "hundi" -> "Hundi"
            "depends", "depend", "depends (binafsi)", "depends (personal)", "depends (matumizi binafsi)" -> "Depends"
            else -> clean.ifBlank { "Taslimu" }
        }
    }

    fun samePaymentMethod(a: String, b: String): Boolean {
        return normalizePaymentMethod(a).equals(normalizePaymentMethod(b), ignoreCase = true)
    }

    fun localizedMethod(code: String, lang: AppLanguage): String = when (code.trim().lowercase(Locale.ROOT)) {
        "cash", "taslimu", "pesa taslimu" -> tr(lang, "Taslimu", "Cash")
        "m-pesa", "mpesa" -> "M-Pesa"
        "tigo pesa", "tigopesa", "tigo-pesa", "mixx by yas", "mixx", "yas", "yas pesa" -> "Tigo Pesa"
        "airtel money", "airtel" -> "Airtel Money"
        "halopesa", "halo pesa" -> "HaloPesa"
        "azampesa", "azam pesa" -> "AzamPesa"
        "t-pesa", "tpesa" -> "T-Pesa"
        "mobile", "simu", "mobile money" -> tr(lang, "Simu (M-Pesa/Tigo/Airtel)", "Mobile Money")
        "bank", "benki", "bank transfer", "uhamisho wa benki" -> tr(lang, "Uhamisho wa Benki", "Bank Transfer")
        "crdb / nmb", "crdb", "nmb", "benki (crdb/nmb)" -> tr(lang, "CRDB / NMB", "CRDB / NMB Bank")
        "lipa namba", "lipanamba", "selcom", "selcom pesa", "selcompesa" -> tr(lang, "Lipa Namba", "Merchant Till (Lipa Namba)")
        "card", "kadi" -> tr(lang, "Kadi", "Card")
        "hundi", "cheque", "check" -> tr(lang, "Hundi", "Cheque")
        "depends", "depend", "depends (binafsi)", "depends (personal)", "depends (matumizi binafsi)" ->
            tr(lang, "Depends (Binafsi)", "Depends (Personal)")
        else -> code
    }

    fun localizedCategory(category: String, lang: AppLanguage): String {
        val clean = category.trim()
        return when (clean.lowercase(Locale.ROOT)) {
            "mauzo ya bidhaa", "product sales", "sales" -> tr(lang, "Mauzo ya bidhaa", "Product Sales")
            "huduma", "services" -> tr(lang, "Huduma", "Services")
            "ushauri", "consulting" -> tr(lang, "Ushauri", "Consulting")
            "malipo ya ankara", "invoice payment", "invoice payments" -> tr(lang, "Malipo ya ankara", "Invoice Payment")
            "kamisheni", "commission" -> tr(lang, "Kamisheni", "Commission")
            "pango & kodi", "kodi / pango", "rental income" -> tr(lang, "Pango & kodi", "Rental Income")
            "mshahara & posho", "mshahara", "salary & allowance", "salary income" ->
                tr(lang, "Mshahara & posho", "Salary & Allowance")
            "riba & gawio", "interest & dividends", "dividends", "interest" ->
                tr(lang, "Riba & gawio", "Interest & Dividends")
            "mazao & mifugo", "farm & livestock sales", "crop sales" ->
                tr(lang, "Mazao & mifugo", "Crop & Livestock Sales")
            "usafirishaji & mizigo", "logistics & freight", "delivery income" ->
                tr(lang, "Usafirishaji & mizigo", "Logistics & Delivery")
            "ruzuku & michango", "grants & contributions", "grants" ->
                tr(lang, "Ruzuku & michango", "Grants & Contributions")
            "marejesho", "refunds & returns", "refunds" -> tr(lang, "Marejesho", "Refunds & Returns")
            "zawadi & bonasi", "gifts & bonus", "bonus" ->
                tr(lang, "Zawadi & bonasi", "Gifts & Bonuses")
            "mapato mengine", "other income" -> tr(lang, "Mapato mengine", "Other Income")
            "manunuzi / stock", "manunuzi ya stock", "inventory / stock" ->
                tr(lang, "Manunuzi ya bidhaa", "Stock & Inventory")
            "manunuzi ya bidhaa", "inventory" ->
                tr(lang, "Manunuzi ya bidhaa", "Inventory & Goods")
            "kodi ya pango", "rent" -> tr(lang, "Kodi ya pango", "Rent")
            "umeme & maji", "utilities" -> tr(lang, "Umeme & maji", "Electricity & Water")
            "maji", "water", "dawasa" -> tr(lang, "Maji", "Water")
            "mishahara", "salaries", "payroll" -> tr(lang, "Mishahara", "Salaries & Payroll")
            "usafiri", "transport" -> tr(lang, "Usafiri", "Transport")
            "mafuta & usafiri", "fuel & transport", "mafuta" ->
                tr(lang, "Mafuta & usafiri", "Fuel & Transport")
            "chakula", "food", "meals", "food & meals" -> tr(lang, "Chakula", "Food & Meals")
            "mtandao & simu", "internet & phone", "communication" ->
                tr(lang, "Mtandao & simu", "Internet & Phone")
            "internet & simu", "data & airtime" ->
                tr(lang, "Mtandao & simu", "Internet & Mobile")
            "matengenezo", "maintenance", "repairs & maintenance" ->
                tr(lang, "Matengenezo", "Repairs & Maintenance")
            "ukarabati & vifaa", "repairs & equipment" ->
                tr(lang, "Ukarabati & vifaa", "Equipment & Repairs")
            "masoko", "masoko & matangazo", "marketing", "marketing & ads" ->
                tr(lang, "Masoko & matangazo", "Marketing & Ads")
            "kodi & vibali", "taxes & permits" ->
                tr(lang, "Kodi & vibali", "Taxes & Permits")
            "kodi & leseni", "tax & licenses" ->
                tr(lang, "Kodi & leseni", "Tax & Licenses")
            "afya & bima", "bima", "health & insurance", "insurance" ->
                tr(lang, "Afya & bima", "Health & Insurance")
            "ulinzi & usafi", "security & cleaning" ->
                tr(lang, "Ulinzi & usafi", "Security & Cleaning")
            "usafi & mazingira", "cleaning & sanitation" ->
                tr(lang, "Usafi & mazingira", "Cleaning & Sanitation")
            "mkopo & marejesho", "loan repayment", "loans & credit" ->
                tr(lang, "Mkopo & marejesho", "Loan Repayment")
            "vifaa vya ofisi", "office supplies" ->
                tr(lang, "Vifaa vya ofisi", "Office Supplies")
            "elimu & mafunzo", "education & training", "school fees", "ada" ->
                tr(lang, "Elimu & mafunzo", "Education & Training")
            "ujenzi & vifaa", "construction & hardware" ->
                tr(lang, "Ujenzi & vifaa", "Construction & Hardware")
            "kilimo & mifugo", "agriculture & livestock" ->
                tr(lang, "Kilimo & mifugo", "Agriculture & Livestock")
            "mavazi & saluni", "fashion & salon", "clothing" ->
                tr(lang, "Mavazi & saluni", "Clothing & Salon")
            "safari & malazi", "travel & lodging", "hotel" ->
                tr(lang, "Safari & malazi", "Travel & Lodging")
            "michango & sadaka", "charity & donations", "donations" ->
                tr(lang, "Michango & sadaka", "Charity & Contributions")
            "makato ya benki & simu", "bank & mobile fees", "transaction fees" ->
                tr(lang, "Makato ya benki & simu", "Bank & Mobile Fees")
            "household bill", "bili ya nyumbani", "bili za nyumbani", "matumizi ya nyumbani", "household bills" ->
                tr(lang, "Bili ya Nyumbani", "Household Bill")
            "bili", "bili zangu", "my bills", "bills" -> tr(lang, "Bili Zangu", "My Bills")
            "akiba", "akiba / akiba vault", "savings", "savings transfer" -> tr(lang, "Akiba", "Savings")
            "matumizi mengine" -> tr(lang, "Matumizi mengine", "Other Expenses")
            "mengineyo", "other expense", "other" -> tr(lang, "Mengineyo", "Miscellaneous")
            else -> clean
        }
    }

    fun localizedBillFrequency(freq: String, lang: AppLanguage): String = when (freq.lowercase(Locale.ROOT)) {
        "weekly" -> tr(lang, "Kila wiki", "Weekly")
        "monthly" -> tr(lang, "Kila mwezi", "Monthly")
        "quarterly" -> tr(lang, "Kila robo mwaka", "Quarterly")
        "yearly" -> tr(lang, "Kila mwaka", "Yearly")
        else -> tr(lang, "Mara moja", "One-time")
    }
}
