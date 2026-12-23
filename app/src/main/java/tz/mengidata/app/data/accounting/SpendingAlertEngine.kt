package tz.mengidata.app.data.accounting

import kotlin.math.roundToInt

/**
 * Evaluates real-time spending pressure across the active period so the entire app UI
 * can visibly shift into a Distressed Warning (Amber) or Danger Alert (Crimson) state
 * whenever expenses become dangerously high relative to income or cash balance.
 */
enum class SpendingAlertSeverity {
    NORMAL,
    WARNING,
    CRITICAL
}

data class SpendingAlertState(
    val severity: SpendingAlertSeverity = SpendingAlertSeverity.NORMAL,
    val expenseRatioPct: Int = 0,
    val realOutflow: Double = 0.0,
    val operatingIncome: Double = 0.0,
    val headlineSw: String = "",
    val headlineEn: String = ""
)

object SpendingAlertEngine {

    fun evaluate(
        realOutflow: Double,
        operatingIncome: Double,
        walletBalance: Double = 0.0,
        isTodayBillHigh: Boolean = false,
        isPastMonthView: Boolean = false
    ): SpendingAlertState {
        val safeOut = FinancialMathEngine.safeMoney(realOutflow).coerceAtLeast(0.0)
        val safeIn = FinancialMathEngine.safeMoney(operatingIncome).coerceAtLeast(0.0)
        val safeBal = FinancialMathEngine.safeMoney(walletBalance)

        if (safeOut <= 0.005 && (isPastMonthView || safeBal >= -0.005)) {
            return SpendingAlertState(
                severity = SpendingAlertSeverity.NORMAL,
                expenseRatioPct = 0,
                realOutflow = 0.0,
                operatingIncome = safeIn
            )
        }

        val ratioPct = when {
            safeOut <= 0.005 -> 0
            safeIn <= 0.005 -> 100
            else -> ((safeOut / safeIn) * 100.0).roundToInt().coerceIn(0, 999)
        }

        val isCritical = (safeOut > 0.005 && safeIn <= 0.005) ||
            (safeIn > 0.005 && safeOut >= FinancialMathEngine.multiplyMoney(safeIn, 0.95)) ||
            (!isPastMonthView && safeBal < -0.005) ||
            (isTodayBillHigh && safeIn > 0.005 && safeOut >= FinancialMathEngine.multiplyMoney(safeIn, 0.85))

        if (isCritical) {
            val sw = when {
                !isPastMonthView && safeBal < -0.005 && safeOut <= 0.005 ->
                    "HATARI: Salio la Wallet liko hasi!"
                safeIn <= 0.005 ->
                    "HATARI: Matumizi makubwa bila mapato!"
                else ->
                    "HATARI: Matumizi makubwa (${ratioPct}% ya mapato)!"
            }
            val en = when {
                !isPastMonthView && safeBal < -0.005 && safeOut <= 0.005 ->
                    "DANGER: Wallet balance is negative!"
                safeIn <= 0.005 ->
                    "DANGER: High spending with zero income!"
                else ->
                    "DANGER: Expenses too high (${ratioPct}% of income)!"
            }
            return SpendingAlertState(
                severity = SpendingAlertSeverity.CRITICAL,
                expenseRatioPct = ratioPct,
                realOutflow = safeOut,
                operatingIncome = safeIn,
                headlineSw = sw,
                headlineEn = en
            )
        }

        val isWarning = (safeIn > 0.005 && safeOut >= FinancialMathEngine.multiplyMoney(safeIn, 0.70)) ||
            (isTodayBillHigh && safeOut > 0.005)

        if (isWarning) {
            val sw = if (safeIn > 0.005) {
                "TAHADHARI: Matumizi yanaongezeka (${ratioPct}% ya mapato)"
            } else {
                "TAHADHARI: Bili na matumizi ya leo ni makubwa"
            }
            val en = if (safeIn > 0.005) {
                "WARNING: Spending is high (${ratioPct}% of income)"
            } else {
                "WARNING: Today's bills and spending are high"
            }
            return SpendingAlertState(
                severity = SpendingAlertSeverity.WARNING,
                expenseRatioPct = ratioPct,
                realOutflow = safeOut,
                operatingIncome = safeIn,
                headlineSw = sw,
                headlineEn = en
            )
        }

        return SpendingAlertState(
            severity = SpendingAlertSeverity.NORMAL,
            expenseRatioPct = ratioPct,
            realOutflow = safeOut,
            operatingIncome = safeIn
        )
    }
}
