package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Exact separation of Materials (Vifaa — pass-through project/supply cost, NOT personal profit)
 * vs. Labour Charge (Ufundi / Gharama za Kazi — actual personal earnings) on an invoice.
 */
data class InvoiceLabourSplit(
    val materialItems: List<InvoiceItemEntity>,
    val labourItems: List<InvoiceItemEntity>,
    val materialSubtotal: Double,
    val labourSubtotal: Double,
    val netMaterialTotal: Double,
    val netLabourTotal: Double,
    val recognizedIncomeAmountPaid: Double,
    val materialPortionOfPaid: Double,
    val remainingLabourBalance: Double,
    val labourSharePercent: Int,
    val materialSharePercent: Int
) {
    val hasLabourItems: Boolean get() = labourItems.isNotEmpty() && labourSubtotal > 0.005
    val hasMaterialItems: Boolean get() = materialItems.isNotEmpty() && materialSubtotal > 0.005
    val hasBothMaterialAndLabour: Boolean get() = hasLabourItems && hasMaterialItems
    val labourItemNames: List<String> get() = labourItems.map { it.description.trim() }.filter { it.isNotBlank() }
    val materialItemNames: List<String> get() = materialItems.map { it.description.trim() }.filter { it.isNotBlank() }
}

/**
 * Automatic Swahili + English + Tanzanian trade classifier and BigDecimal split engine
 * for separating Invoice Materials (Vifaa) from Labour Charge (Ufundi / Pesa Yangu).
 */
object InvoiceLabourEngine {
    const val TYPE_AUTO = ""
    const val TYPE_MATERIAL = "material"
    const val TYPE_LABOUR = "labour"

    private val MATH_CTX = MathContext(16, RoundingMode.HALF_UP)

    /**
     * Explicit high-priority labour/workmanship phrases.
     * If ANY of these appear in an item description (e.g. "Labour charge ya kufunga cable" or
     * "Ufundi wa mabomba"), the item is ALWAYS recognized as Labour Charge even if material words also appear.
     */
    private val EXPLICIT_LABOUR_PHRASES = listOf(
        "labour charge",
        "labor charge",
        "labour change",
        "labor change",
        "labour charges",
        "labor charges",
        "labour changes",
        "labor changes",
        "labour cost",
        "labor cost",
        "labour fee",
        "labor fee",
        "labour only",
        "labor only",
        "labour",
        "labor",
        "workmanship",
        "service charge",
        "service fee",
        "gharama za ufundi",
        "gharama ya ufundi",
        "gharama za fundi",
        "gharama ya fundi",
        "gharama za kazi",
        "gharama ya kazi",
        "kazi ya ufundi",
        "malipo ya fundi",
        "malipo ya ufundi",
        "malipo ya kazi",
        "fee ya ufundi",
        "ujira wa fundi",
        "pesa ya fundi",
        "pesa ya ufundi",
        "pesa ya kazi",
        "kazi ya mkono",
        "ufundi",
        "professional fee",
        "manpower",
        "wages",
        "ujira"
    )

    /**
     * Secondary service / execution keywords (recognized as Labour Charge when no strong material noun overrides them).
     */
    private val SERVICE_LABOUR_KEYWORDS = listOf(
        "installation",
        "install",
        "commissioning",
        "configuration",
        "config",
        "setup",
        "set up",
        "maintenance",
        "servicing",
        "repair",
        "troubleshooting",
        "inspection",
        "testing",
        "consultation",
        "consultancy",
        "consulting",
        "supervision",
        "training",
        "fabrication",
        "welding",
        "plastering",
        "tiling",
        "masonry",
        "carpentry",
        "plumbing",
        "wiring",
        "cabling",
        "mounting",
        "fixing",
        "excavation",
        "demolition",
        "cleaning",
        "design",
        "programming",
        "development",
        "technician",
        "fundi",
        "kufunga",
        "ufungaji",
        "kuweka",
        "uwekaji",
        "matengenezo",
        "kutengeneza",
        "ukarabati",
        "kurekebisha",
        "mafunzo",
        "ushauri",
        "ubunifu",
        "usanifu",
        "usanidi",
        "usimamizi",
        "uchomeleaji",
        "useremala",
        "upakaji",
        "kuunganisha",
        "kusafisha",
        "usafishaji",
        "huduma",
        "kazi"
    )

    /**
     * Strong physical material / hardware / supply indicators.
     * Used when no explicit labour phrase (like "labour charge" or "ufundi") is present.
     */
    private val MATERIAL_INDICATORS = listOf(
        "material",
        "materials",
        "vifaa vya mteja",
        "client material",
        "client materials",
        "equipment",
        "vifaa",
        "kifaa",
        "bidhaa",
        "hardware",
        "spare",
        "spea",
        "cable",
        "kebo",
        "wire",
        "waya",
        "pipe",
        "bomba",
        "cement",
        "saruji",
        "bati",
        "nondo",
        "mbao",
        "timber",
        "mchanga",
        "sand",
        "kokoto",
        "gravel",
        "matofali",
        "brick",
        "block",
        "tiles",
        "vigae",
        "gypsum",
        "plywood",
        "paint",
        "rangi",
        "camera",
        "kamera",
        "router",
        "switch",
        "nvr",
        "dvr",
        "hdd",
        "hard disk",
        "ssd",
        "bulb",
        "taa",
        "socket",
        "soketi",
        "breaker",
        "mcb",
        "conduit",
        "trunking",
        "screw",
        "misumari",
        "nails",
        "bolt",
        "hinge",
        "glass",
        "kioo",
        "battery",
        "betri",
        "solar panel",
        "panel",
        "inverter",
        "tank",
        "tanki",
        "pump",
        "pampu",
        "valve",
        "chuma",
        "steel",
        "iron",
        "sheet",
        "roll",
        "carton",
        "vifungashio",
        "mfuko",
        "mifuko",
        "lita",
        "litre",
        "liter",
        "meter",
        "mita",
        "kg",
        "pcs",
        "box",
        "pack",
        "supply"
    )

    fun normalizeStoredType(raw: String?): String {
        return when (raw?.trim()?.lowercase(Locale.ROOT)) {
            TYPE_LABOUR, "labor", "ufundi", "service", "workmanship" -> TYPE_LABOUR
            TYPE_MATERIAL, "materials", "vifaa", "goods", "product" -> TYPE_MATERIAL
            else -> TYPE_AUTO
        }
    }

    /**
     * Automatically determines whether a line item description represents a Labour Charge
     * (`TYPE_LABOUR`) or Materials / Goods (`TYPE_MATERIAL`).
     */
    fun classifyDescription(description: String): String {
        val clean = description.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return TYPE_MATERIAL

        // 1. Explicit labour / workmanship phrases always win
        if (EXPLICIT_LABOUR_PHRASES.any { phrase -> containsKeyword(clean, phrase) }) {
            return TYPE_LABOUR
        }

        // 2. Check material indicators vs secondary service keywords
        val hasMaterialHint = MATERIAL_INDICATORS.any { kw -> containsKeyword(clean, kw) }
        val hasServiceHint = SERVICE_LABOUR_KEYWORDS.any { kw -> containsKeyword(clean, kw) }

        return when {
            hasServiceHint && !hasMaterialHint -> TYPE_LABOUR
            else -> TYPE_MATERIAL
        }
    }

    /**
     * Returns the effective type (`TYPE_LABOUR` or `TYPE_MATERIAL`) for an [InvoiceItemEntity],
     * honoring explicit manual overrides while auto-detecting legacy/auto rows.
     */
    fun resolveEffectiveType(item: InvoiceItemEntity): String {
        return resolveEffectiveType(item.itemType, item.description)
    }

    fun resolveEffectiveType(storedType: String, description: String): String {
        return when (normalizeStoredType(storedType)) {
            TYPE_LABOUR -> TYPE_LABOUR
            TYPE_MATERIAL -> TYPE_MATERIAL
            else -> classifyDescription(description)
        }
    }

    fun isLabour(item: InvoiceItemEntity): Boolean = resolveEffectiveType(item) == TYPE_LABOUR

    fun isMaterial(item: InvoiceItemEntity): Boolean = resolveEffectiveType(item) == TYPE_MATERIAL

    /**
     * Computes exact [BigDecimal]-backed separation of Materials vs. Labour Charge on an invoice,
     * including proportional allocation of discounts, VAT, and partial/full payments.
     */
    fun computeSplit(invoiceWithItems: InvoiceWithItems): InvoiceLabourSplit {
        val ordered = invoiceWithItems.orderedItems
        val labourItems = mutableListOf<InvoiceItemEntity>()
        val materialItems = mutableListOf<InvoiceItemEntity>()

        for (item in ordered) {
            if (isLabour(item)) {
                labourItems += item
            } else {
                materialItems += item
            }
        }

        val materialSubtotal = FinancialMathEngine.sumMoneyOf(materialItems) { it.lineTotal }
        val labourSubtotal = FinancialMathEngine.sumMoneyOf(labourItems) { it.lineTotal }
        val subtotal = FinancialMathEngine.addMoney(materialSubtotal, labourSubtotal)
        val total = FinancialMathEngine.safeMoney(invoiceWithItems.total)
        val amountPaid = FinancialMathEngine.safeMoney(invoiceWithItems.invoice.amountPaid)
            .coerceAtMost(if (total > 0.0) total else FinancialMathEngine.safeMoney(invoiceWithItems.invoice.amountPaid))

        val hasLabour = labourItems.isNotEmpty() && labourSubtotal > 0.005
        val hasMaterial = materialItems.isNotEmpty() && materialSubtotal > 0.005
        val hasBoth = hasLabour && hasMaterial

        val labourShareRatio = if (subtotal > 0.005) {
            BigDecimal.valueOf(labourSubtotal)
                .divide(BigDecimal.valueOf(subtotal), MATH_CTX)
                .toDouble()
                .coerceIn(0.0, 1.0)
        } else {
            0.0
        }
        val labourSharePercent = (labourShareRatio * 100.0).roundToInt().coerceIn(0, 100)
        val materialSharePercent = if (subtotal > 0.005) (100 - labourSharePercent).coerceIn(0, 100) else 0

        val netLabourTotal = when {
            !hasLabour || total <= 0.005 -> 0.0
            !hasMaterial -> total
            else -> {
                val exact = BigDecimal.valueOf(total)
                    .multiply(BigDecimal.valueOf(labourSubtotal), MATH_CTX)
                    .divide(BigDecimal.valueOf(subtotal), 2, RoundingMode.HALF_UP)
                FinancialMathEngine.roundNonNegativeMoney(exact).coerceAtMost(total)
            }
        }
        val netMaterialTotal = if (hasMaterial && total > 0.005) {
            FinancialMathEngine.subtractNonNegative(total, netLabourTotal)
        } else {
            0.0
        }

        // How much of amountPaid counts as the user's real money entering the Wallet:
        // - Materials belong to the customer ("vifaa vya mteja") -> NEVER enter Wallet/personal income!
        // - Mixed invoice (Materials + Labour): ONLY the Labour Charge portion enters Wallet (proportional on partial payment).
        // - Pure Labour/Service invoice: 100% of amountPaid enters Wallet.
        // - Pure Material invoice (no labour items): 0.0 enters Wallet (100% is customer materials).
        val recognizedIncomePaid = when {
            amountPaid <= 0.005 -> 0.0
            !hasLabour -> 0.0
            hasBoth && total > 0.005 -> {
                if (invoiceWithItems.balance <= 0.005) {
                    netLabourTotal
                } else {
                    val proportional = BigDecimal.valueOf(amountPaid)
                        .multiply(BigDecimal.valueOf(netLabourTotal), MATH_CTX)
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                    FinancialMathEngine.roundNonNegativeMoney(proportional).coerceAtMost(netLabourTotal)
                }
            }
            else -> amountPaid.coerceAtMost(if (total > 0.005) netLabourTotal else amountPaid)
        }

        val materialPortionOfPaid = when {
            amountPaid <= 0.005 -> 0.0
            hasBoth -> FinancialMathEngine.subtractNonNegative(amountPaid, recognizedIncomePaid)
            hasMaterial && !hasLabour -> amountPaid
            else -> 0.0
        }

        val labourPaidActual = when {
            !hasLabour || amountPaid <= 0.005 -> 0.0
            hasBoth -> recognizedIncomePaid
            else -> amountPaid.coerceAtMost(netLabourTotal)
        }
        val remainingLabourBalance = FinancialMathEngine.subtractNonNegative(netLabourTotal, labourPaidActual)

        return InvoiceLabourSplit(
            materialItems = materialItems,
            labourItems = labourItems,
            materialSubtotal = materialSubtotal,
            labourSubtotal = labourSubtotal,
            netMaterialTotal = netMaterialTotal,
            netLabourTotal = netLabourTotal,
            recognizedIncomeAmountPaid = recognizedIncomePaid,
            materialPortionOfPaid = materialPortionOfPaid,
            remainingLabourBalance = remainingLabourBalance,
            labourSharePercent = labourSharePercent,
            materialSharePercent = materialSharePercent
        )
    }

    private fun containsKeyword(text: String, keyword: String): Boolean {
        if (keyword.contains(' ')) {
            return text.contains(keyword)
        }
        val idx = text.indexOf(keyword)
        if (idx < 0) return false
        val beforeOk = idx == 0 || !text[idx - 1].isLetterOrDigit()
        val afterIdx = idx + keyword.length
        val afterOk = afterIdx >= text.length || !text[afterIdx].isLetterOrDigit()
        return beforeOk && afterOk
    }
}
