package tz.mengidata.app.data.accounting

import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Exact decimal breakdown for an invoice computed with [BigDecimal] to eliminate
 * binary floating-point drift on quantities, discounts, VAT, and partial payments.
 */
data class InvoiceMathBreakdown(
    val subtotal: Double,
    val effectiveDiscount: Double,
    val vatAmount: Double,
    val total: Double,
    val effectivePaid: Double,
    val balance: Double
)

/**
 * Cross-table financial audit snapshot verifying zero-loss invariants across
 * Transactions, Bills, Invoices, Savings, and Pending Transactions.
 */
data class FinancialIntegrityAudit(
    val totalMoneyIn: Double,
    val totalMoneyOut: Double,
    val verifiedCashBalance: Double,
    val totalSavingsVault: Double,
    val totalNetWorth: Double,
    val totalRecordsCount: Int,
    val driftCount: Int,
    val integrityFingerprint: String
) {
    val isVerified: Boolean get() = driftCount == 0
}

/**
 * High-precision, crash-proof financial arithmetic engine for VaultLedger.
 *
 * Uses [BigDecimal] with banking standard [RoundingMode.HALF_UP] for every summation,
 * subtraction, invoice tax/discount computation, running balance, and cross-table audit:
 * - Zero IEEE-754 floating-point accumulation drift (e.g., 0.1 + 0.2 == 0.30 exactly).
 * - Total immunity against NaN, Infinity, -0.0, negative corruption, and overflow.
 * - Single corrupt row can NEVER poison an aggregate statistic or crash rounding.
 */
object FinancialMathEngine {

    private const val MAX_FINANCIAL_AMOUNT = 1_000_000_000_000_000.0 // 1 Quadrillion cap
    private const val MAX_QUANTITY = 10_000_000.0
    private val MATH_CTX = MathContext(16, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal("100")

    fun safeMoney(value: Double, fallback: Double = 0.0): Double {
        val cleanFallback = if (fallback.isFinite() && fallback >= 0.0) fallback else 0.0
        if (!value.isFinite() || value <= 0.0) return if (value == 0.0) 0.0 else cleanFallback
        val clamped = value.coerceAtMost(MAX_FINANCIAL_AMOUNT)
        return if (abs(clamped) < 1e-9) 0.0 else clamped
    }

    fun safeSigned(value: Double, fallback: Double = 0.0): Double {
        val cleanFallback = if (fallback.isFinite()) fallback else 0.0
        if (!value.isFinite()) return cleanFallback
        val clamped = value.coerceIn(-MAX_FINANCIAL_AMOUNT, MAX_FINANCIAL_AMOUNT)
        return if (abs(clamped) < 1e-9) 0.0 else clamped
    }

    fun safeQuantity(value: Double, fallback: Double = 1.0): Double {
        val cleanFallback = if (fallback.isFinite() && fallback > 0.0) fallback else 1.0
        if (!value.isFinite() || value <= 0.0) return cleanFallback
        return value.coerceAtMost(MAX_QUANTITY)
    }

    fun safePercent(value: Double, fallback: Double = 0.0): Double {
        val cleanFallback = if (fallback.isFinite()) fallback.coerceIn(0.0, 100.0) else 0.0
        if (!value.isFinite()) return cleanFallback
        return value.coerceIn(0.0, 100.0)
    }

    fun toSafeDecimal(value: Double): BigDecimal {
        val clean = safeMoney(value)
        return if (clean == 0.0) BigDecimal.ZERO else BigDecimal.valueOf(clean)
    }

    fun toSignedDecimal(value: Double): BigDecimal {
        val clean = safeSigned(value)
        return if (clean == 0.0) BigDecimal.ZERO else BigDecimal.valueOf(clean)
    }

    fun roundMoney(value: BigDecimal, scale: Int = 2): Double {
        val rounded = value.setScale(scale, RoundingMode.HALF_UP).toDouble()
        return safeSigned(rounded)
    }

    fun roundNonNegativeMoney(value: BigDecimal, scale: Int = 2): Double {
        if (value <= BigDecimal.ZERO) return 0.0
        val rounded = value.setScale(scale, RoundingMode.HALF_UP).toDouble()
        return safeMoney(rounded)
    }

    fun roundCurrency(value: Double, scale: Int = 2): Double {
        val clean = safeSigned(value)
        if (clean == 0.0) return 0.0
        return roundMoney(BigDecimal.valueOf(clean), scale)
    }

    /**
     * Exact non-negative money summation using [BigDecimal].
     * Any NaN, Infinity, or negative element is safely treated as 0.0 and never poisons the sum.
     */
    fun sumMoney(values: Iterable<Double>): Double {
        var acc = BigDecimal.ZERO
        for (v in values) {
            val clean = safeMoney(v)
            if (clean > 0.0) {
                acc = acc.add(BigDecimal.valueOf(clean))
            }
        }
        return roundNonNegativeMoney(acc)
    }

    inline fun <T> sumMoneyOf(items: Iterable<T>, selector: (T) -> Double): Double {
        var acc = BigDecimal.ZERO
        for (item in items) {
            val clean = safeMoney(selector(item))
            if (clean > 0.0) {
                acc = acc.add(BigDecimal.valueOf(clean))
            }
        }
        return roundNonNegativeMoney(acc)
    }

    fun addMoney(a: Double, b: Double): Double {
        val res = toSafeDecimal(a).add(toSafeDecimal(b))
        return roundNonNegativeMoney(res)
    }

    fun addAllMoney(vararg values: Double): Double {
        var acc = BigDecimal.ZERO
        for (v in values) {
            val clean = safeMoney(v)
            if (clean > 0.0) {
                acc = acc.add(BigDecimal.valueOf(clean))
            }
        }
        return roundNonNegativeMoney(acc)
    }

    fun addSigned(a: Double, b: Double): Double {
        val res = toSignedDecimal(a).add(toSignedDecimal(b))
        return roundMoney(res)
    }

    /**
     * Safely parses user-entered currency strings including commas, spaces, or currency symbols
     * (e.g. "50,000", "125 000.50", "TZS 10,500") into a sanitized non-negative Double.
     */
    fun parseCleanAmount(raw: String): Double {
        val cleaned = raw.trim()
            .replace(",", "")
            .replace(" ", "")
            .replace("_", "")
        if (cleaned.isEmpty()) return 0.0
        val filtered = StringBuilder(cleaned.length)
        var dotSeen = false
        for (ch in cleaned) {
            when {
                ch.isDigit() -> filtered.append(ch)
                ch == '.' && !dotSeen -> {
                    dotSeen = true
                    filtered.append(ch)
                }
            }
        }
        val parsed = filtered.toString().toDoubleOrNull() ?: return 0.0
        return safeMoney(parsed)
    }

    fun subtractMoney(a: Double, b: Double): Double {
        val res = toSignedDecimal(a).subtract(toSignedDecimal(b))
        return roundMoney(res)
    }

    fun subtractNonNegative(a: Double, b: Double): Double {
        val res = toSafeDecimal(a).subtract(toSafeDecimal(b))
        return roundNonNegativeMoney(res)
    }

    fun multiplyMoney(a: Double, b: Double): Double {
        val da = toSafeDecimal(a)
        val db = toSafeDecimal(b)
        if (da.signum() == 0 || db.signum() == 0) return 0.0
        return roundNonNegativeMoney(da.multiply(db, MATH_CTX))
    }

    fun divideMoney(numerator: Double, denominator: Double, fallback: Double = 0.0): Double {
        val cleanDen = safeSigned(denominator)
        if (abs(cleanDen) < 1e-9) return safeSigned(fallback)
        val cleanNum = safeSigned(numerator)
        if (cleanNum == 0.0) return 0.0
        val res = BigDecimal.valueOf(cleanNum)
            .divide(BigDecimal.valueOf(cleanDen), MATH_CTX)
            .toDouble()
        return safeSigned(res, fallback)
    }

    fun percentageOf(part: Double, whole: Double, clamp0To100: Boolean = false): Double {
        val cleanWhole = safeMoney(whole)
        if (cleanWhole <= 0.0) return 0.0
        val cleanPart = safeSigned(part)
        val pct = BigDecimal.valueOf(cleanPart)
            .multiply(HUNDRED, MATH_CTX)
            .divide(BigDecimal.valueOf(cleanWhole), MATH_CTX)
            .toDouble()
        val safe = safeSigned(pct)
        return if (clamp0To100) safe.coerceIn(0.0, 100.0) else safe
    }

    fun ratioOf(part: Double, whole: Double): Float {
        val cleanWhole = safeMoney(whole)
        if (cleanWhole <= 0.0) return 0f
        val cleanPart = safeMoney(part)
        val ratio = BigDecimal.valueOf(cleanPart)
            .divide(BigDecimal.valueOf(cleanWhole), MATH_CTX)
            .toDouble()
        return if (ratio.isFinite()) ratio.toFloat().coerceIn(0f, 1f) else 0f
    }

    /**
     * Exact invoice calculation:
     * subtotal = sum(qty * price)
     * effectiveDiscount = min(max(discount, 0), subtotal)
     * vatAmount = (subtotal - effectiveDiscount) * vatRate / 100
     * total = subtotal - effectiveDiscount + vatAmount
     * balance = max(total - effectivePaid, 0)
     */
    fun computeInvoiceBreakdown(
        lineItems: Iterable<Pair<Double, Double>>,
        discount: Double,
        vatRate: Double,
        amountPaid: Double
    ): InvoiceMathBreakdown {
        var subtotalDec = BigDecimal.ZERO
        for ((qty, price) in lineItems) {
            val q = toSafeDecimal(qty)
            val p = toSafeDecimal(price)
            if (q.signum() > 0 && p.signum() > 0) {
                subtotalDec = subtotalDec.add(q.multiply(p, MATH_CTX))
            }
        }
        val subtotalRounded = subtotalDec.setScale(2, RoundingMode.HALF_UP)

        val rawDiscount = toSafeDecimal(discount).setScale(2, RoundingMode.HALF_UP)
        val effectiveDiscountDec = rawDiscount.min(subtotalRounded).max(BigDecimal.ZERO)

        val taxableBase = subtotalRounded.subtract(effectiveDiscountDec).max(BigDecimal.ZERO)
        val vatRateDec = BigDecimal.valueOf(safePercent(vatRate))
        val vatDec = if (taxableBase.signum() > 0 && vatRateDec.signum() > 0) {
            taxableBase.multiply(vatRateDec, MATH_CTX)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        val totalDec = taxableBase.add(vatDec).setScale(2, RoundingMode.HALF_UP)
        val rawPaid = toSafeDecimal(amountPaid).setScale(2, RoundingMode.HALF_UP)
        val effectivePaidDec = rawPaid.min(totalDec).max(BigDecimal.ZERO)
        val balanceDec = totalDec.subtract(rawPaid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

        return InvoiceMathBreakdown(
            subtotal = safeMoney(subtotalRounded.toDouble()),
            effectiveDiscount = safeMoney(effectiveDiscountDec.toDouble()),
            vatAmount = safeMoney(vatDec.toDouble()),
            total = safeMoney(totalDec.toDouble()),
            effectivePaid = safeMoney(effectivePaidDec.toDouble()),
            balance = safeMoney(balanceDec.toDouble())
        )
    }

    /**
     * Computes true chronological running balances (oldest -> newest) for a list of
     * transactions displayed in ANY order (such as newest-first tables in Excel/CSV/UI).
     * Returns a map of transactionId -> exact running balance right after that transaction.
     */
    fun computeChronologicalRunningBalances(
        transactions: List<TransactionEntity>
    ): Map<String, Double> {
        if (transactions.isEmpty()) return emptyMap()
        val chronological = transactions.sortedWith(
            compareBy<TransactionEntity> { it.date }
                .thenBy { it.createdAt }
                .thenBy { it.id }
        )
        val result = HashMap<String, Double>(chronological.size)
        var running = BigDecimal.ZERO
        for (t in chronological) {
            if (!AutoAccountingEngine.isWalletTransfer(t) && !AutoAccountingEngine.isWalletBalanceSync(t)) {
                val amt = toSafeDecimal(t.amount)
                running = if (t.isIncome) running.add(amt) else running.subtract(amt)
            }
            result[t.id] = roundMoney(running)
        }
        return result
    }

    /**
     * Produces a deterministic financial integrity audit & fingerprint across all tables.
     * Used during backup verification and system diagnostics to prove zero silent data loss.
     */
    fun auditLedger(
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        invoices: List<InvoiceWithItems>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsLogs: List<SavingsLogEntity>,
        pendingTransactions: List<PendingTransactionEntity>
    ): FinancialIntegrityAudit {
        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = transactions,
            bills = bills,
            invoices = invoices,
            savingsGoals = savingsGoals,
            savingsLogs = savingsLogs,
            pendingTransactions = pendingTransactions
        )
        val rawSig = buildString {
            append("in=").append(BigDecimal.valueOf(summary.totalMoneyIn).setScale(2, RoundingMode.HALF_UP))
            append("|out=").append(BigDecimal.valueOf(summary.totalMoneyOut).setScale(2, RoundingMode.HALF_UP))
            append("|cash=").append(BigDecimal.valueOf(summary.verifiedCashBalance).setScale(2, RoundingMode.HALF_UP))
            append("|sav=").append(BigDecimal.valueOf(summary.netSavingsBalance).setScale(2, RoundingMode.HALF_UP))
            append("|tx=").append(transactions.size)
            append("|bl=").append(bills.size)
            append("|inv=").append(invoices.size)
            append("|sg=").append(savingsGoals.size)
            append("|sl=").append(savingsLogs.size)
            append("|pt=").append(pendingTransactions.size)
        }
        // Lightweight deterministic FNV-1a 64-bit hex fingerprint (pure Kotlin, zero platform dependency)
        var hash = -3750763034362895579L // 0xcbf29ce484222325
        for (ch in rawSig) {
            hash = hash xor ch.code.toLong()
            hash *= 1099511628211L // 0x100000001b3
        }
        val hex = java.lang.Long.toHexString(hash).uppercase().padStart(16, '0')
        return FinancialIntegrityAudit(
            totalMoneyIn = summary.totalMoneyIn,
            totalMoneyOut = summary.totalMoneyOut,
            verifiedCashBalance = summary.verifiedCashBalance,
            totalSavingsVault = summary.netSavingsBalance,
            totalNetWorth = summary.totalNetWorthWithSavings,
            totalRecordsCount = summary.totalRecordsCount,
            driftCount = summary.missingSyncCount,
            integrityFingerprint = "VL-$hex"
        )
    }
}
