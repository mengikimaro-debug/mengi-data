package tz.mengidata.app.data.export

import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.FinancialMathEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.security.CopyrightVault
import java.util.Locale

data class ExcelExecutiveSummary(
    val businessName: String,
    val ownerName: String,
    val currency: String,
    val date: String,
    val totalMoneyIn: Double,
    val totalDirectExpenses: Double,
    val totalBillsPaid: Double,
    val totalBillsUnpaid: Double,
    val totalHouseholdBills: Double,
    val netSavingsBalance: Double,
    val pendingRemaining: Double,
    val pendingCount: Int,
    val verifiedCashBalance: Double,
    val totalNetWorthWithSavings: Double,
    val totalRecordsCount: Int,
    val isTodayBillHigh: Boolean,
    val highBillAlertText: String,
    val copyrightNotice: String,
    val copyrightCode: String
)

data class ColorExcelReportBundle(
    val filename: String,
    val mimeType: String,
    val xlsxBytes: ByteArray,
    val sheets: List<ExcelSheetModel>,
    val summary: ExcelExecutiveSummary
)

/**
 * Generates:
 * 1. Genuine OpenXML Excel Workbook (.xlsx) with 6 color-coded worksheets and real cell fills/formats:
 *    Summary, Transactions, Bills, Savings, Household_Bills, Pending_Transactions.
 * 2. Legacy SpreadsheetML (.xls) XML builder kept for backward compatibility.
 * 3. Strictly separated CSV files (Transactions-only, Bills-only, Savings-only, and Master Separated CSV)
 *    with explicit color indicator codes, auto-classification buckets, high-bill-today alerts, and running balances.
 */
object ColorReportExporter {

    private const val UTF8_BOM = "\uFEFF"

    // --- 1. Genuine Color-Coded Excel Workbook (.xlsx OpenXML ZIP) ---

    fun buildColorExcelReportBundle(
        settings: BusinessSettingsEntity,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        invoices: List<InvoiceWithItems>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsLogs: List<SavingsLogEntity>,
        pendingTransactions: List<PendingTransactionEntity> = emptyList(),
        language: AppLanguage
    ): ColorExcelReportBundle {
        val currency = settings.currency.ifBlank { "TZS" }
        val today = FormatUtils.todayIso()
        val bizName = settings.businessName.ifBlank { "VaultLedger" }
        val ownerName = settings.ownerName.trim()
        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = transactions,
            bills = bills,
            invoices = invoices,
            savingsGoals = savingsGoals,
            savingsLogs = savingsLogs,
            pendingTransactions = pendingTransactions,
            currency = currency
        )

        val pureTransactions = transactions
            .filter {
                !AutoAccountingEngine.isWalletTransfer(it) &&
                    !AutoAccountingEngine.isWalletBalanceSync(it) &&
                    it.source != "bill" &&
                    it.source != "savings" &&
                    !AutoAccountingEngine.isHouseholdTransaction(it)
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })
        val householdTransactions = transactions
            .filter {
                !AutoAccountingEngine.isWalletTransfer(it) &&
                    !AutoAccountingEngine.isWalletBalanceSync(it) &&
                    AutoAccountingEngine.isHouseholdTransaction(it)
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })
        val goalsMap = savingsGoals.associateBy { it.id }

        val pendingRemaining = FinancialMathEngine.sumMoneyOf(pendingTransactions) { it.remainingAmount }
        val pendingOpenCount = pendingTransactions.count { !it.isFullyPaid }
        val highBillAlertText = if (summary.isTodayBillHigh) {
            tr(language, summary.highBillAlertSw, summary.highBillAlertEn)
        } else {
            ""
        }

        val executiveSummary = ExcelExecutiveSummary(
            businessName = bizName,
            ownerName = ownerName,
            currency = currency,
            date = today,
            totalMoneyIn = summary.totalMoneyIn,
            totalDirectExpenses = summary.totalDirectExpenses,
            totalBillsPaid = summary.totalBillsPaid,
            totalBillsUnpaid = summary.totalBillsUnpaid,
            totalHouseholdBills = summary.totalHouseholdBills,
            netSavingsBalance = summary.netSavingsBalance,
            pendingRemaining = pendingRemaining,
            pendingCount = pendingOpenCount,
            verifiedCashBalance = summary.verifiedCashBalance,
            totalNetWorthWithSavings = summary.totalNetWorthWithSavings,
            totalRecordsCount = summary.totalRecordsCount,
            isTodayBillHigh = summary.isTodayBillHigh,
            highBillAlertText = highBillAlertText,
            copyrightNotice = CopyrightVault.shortNotice(language),
            copyrightCode = CopyrightVault.REGISTRATION_CODE
        )

        fun row(vararg cells: ExcelCellModel, isHeader: Boolean = false, heightPt: Int? = null) =
            ExcelRowModel(cells.toList(), isHeaderRow = isHeader, rowHeightPt = heightPt)

        fun moneyCell(amount: Double, style: ExcelCellStyle): ExcelCellModel =
            ExcelCellModel.number(amount, FormatUtils.formatMoney(amount, currency), style)

        fun bannerRow(text: String, style: ExcelCellStyle, colCount: Int): ExcelRowModel {
            val cells = List(colCount) { idx ->
                ExcelCellModel.text(if (idx == 0) text else "", style)
            }
            return ExcelRowModel(cells, isHeaderRow = false)
        }

        fun buildSheet(
            name: String,
            titleBanner: String,
            subtitleBanner: String,
            colCount: Int,
            bodyRows: List<ExcelRowModel>,
            freezeDataHeader: Boolean,
            accentHex: Long
        ): ExcelSheetModel {
            val lastCol = XlsxWorkbookWriter.columnLetters((colCount - 1).coerceAtLeast(0))
            val allRows = buildList {
                add(bannerRow(titleBanner, ExcelCellStyle.TITLE, colCount))
                add(bannerRow(subtitleBanner, ExcelCellStyle.SUBTITLE, colCount))
                add(ExcelRowModel(emptyList()))
                addAll(bodyRows)
            }
            return ExcelSheetModel(
                name = name,
                rows = allRows,
                freezeFirstRow = false,
                freezeRowsCount = if (freezeDataHeader) 4 else 0,
                mergedRanges = listOf("A1:${lastCol}1", "A2:${lastCol}2"),
                subtitle = subtitleBanner,
                accentHex = accentHex
            )
        }

        fun zebra(rowIndex: Int): ExcelCellStyle =
            if (rowIndex % 2 == 0) ExcelCellStyle.DEFAULT else ExcelCellStyle.ZEBRA_ALT

        // ==================== SHEET 1: EXECUTIVE SUMMARY & COLOR GUIDE ====================
        val summaryBody = mutableListOf<ExcelRowModel>()
        summaryBody += row(
            ExcelCellModel.text(tr(language, "VIPIMO VYA HESABU (0% UPOTEVU)", "ZERO-LOSS FINANCIAL POSITION"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "KIFUNGU / RANGI", "CLASSIFICATION"), ExcelCellStyle.HEADER),
            ExcelCellModel.text("${tr(language, "KIASI", "AMOUNT")} ($currency)", ExcelCellStyle.HEADER),
            isHeader = true
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "Jumla ya Pesa Kuingia (Mapato na Ankara)", "Total Money In (Income & Invoices)"), ExcelCellStyle.DEFAULT),
            ExcelCellModel.text(tr(language, "PESA KUINGIA", "MONEY IN"), ExcelCellStyle.MONEY_IN),
            moneyCell(summary.totalMoneyIn, ExcelCellStyle.MONEY_IN_NUM)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "Matumizi Binafsi ya Moja kwa Moja", "Personal Direct Expenses"), ExcelCellStyle.ZEBRA_ALT),
            ExcelCellModel.text(tr(language, "MATUMIZI BINAFSI", "PERSONAL EXPENSE"), ExcelCellStyle.EXPENSE),
            moneyCell(summary.totalDirectExpenses, ExcelCellStyle.EXPENSE_NUM)
        )
        val billTextSt = if (summary.isTodayBillHigh) ExcelCellStyle.HIGH_BILL else ExcelCellStyle.BILL
        val billNumSt = if (summary.isTodayBillHigh) ExcelCellStyle.HIGH_BILL_NUM else ExcelCellStyle.BILL_NUM
        summaryBody += row(
            ExcelCellModel.text(tr(language, "Bili Zilizolipwa", "Paid Bills"), ExcelCellStyle.DEFAULT),
            ExcelCellModel.text(tr(language, "BILI ZILIZOLIPWA", "BILLS PAID"), billTextSt),
            moneyCell(summary.totalBillsPaid, billNumSt)
        )
        val unpaidTextSt = if (summary.totalBillsUnpaid > 0) ExcelCellStyle.HIGH_BILL else ExcelCellStyle.BILL
        val unpaidNumSt = if (summary.totalBillsUnpaid > 0) ExcelCellStyle.HIGH_BILL_NUM else ExcelCellStyle.BILL_NUM
        summaryBody += row(
            ExcelCellModel.text(tr(language, "Bili Zinazodaiwa (Bado Kulipwa)", "Unpaid Bills Pending"), ExcelCellStyle.ZEBRA_ALT),
            ExcelCellModel.text(tr(language, "BILI ZINAZODAIWA", "BILLS UNPAID"), unpaidTextSt),
            moneyCell(summary.totalBillsUnpaid, unpaidNumSt)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "Bili ya Nyumbani (Imetenganishwa)", "Household Bill (Separated)"), ExcelCellStyle.DEFAULT),
            ExcelCellModel.text(tr(language, "BILI YA NYUMBANI", "HOUSEHOLD BILL"), ExcelCellStyle.HOUSEHOLD),
            moneyCell(summary.totalHouseholdBills, ExcelCellStyle.HOUSEHOLD_NUM)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "Jumla ya Akiba Iliyopo", "Current Savings Balance"), ExcelCellStyle.ZEBRA_ALT),
            ExcelCellModel.text(tr(language, "AKIBA", "SAVINGS"), ExcelCellStyle.SAVINGS),
            moneyCell(summary.netSavingsBalance, ExcelCellStyle.SAVINGS_NUM)
        )
        val pendingInPaidStr = FormatUtils.formatCompactMoney(summary.pendingIncomingReceived, currency)
        val pendingOutPaidStr = FormatUtils.formatCompactMoney(summary.pendingOutgoingPaid, currency)
        summaryBody += row(
            ExcelCellModel.text(
                tr(
                    language,
                    "Inayosubiri Kuingia (Umepokea Hadi Sasa: $pendingInPaidStr)",
                    "Pending Incoming (Received So Far: $pendingInPaidStr)"
                ),
                ExcelCellStyle.DEFAULT
            ),
            ExcelCellModel.text(
                "${summary.pendingIncomingCount} ${tr(language, "bado kuingia", "incoming")}",
                if (summary.pendingRemainingReceivable > 0.005) ExcelCellStyle.MONEY_IN else ExcelCellStyle.SUBTLE
            ),
            moneyCell(
                summary.pendingRemainingReceivable,
                if (summary.pendingRemainingReceivable > 0.005) ExcelCellStyle.MONEY_IN_NUM else ExcelCellStyle.DEFAULT
            )
        )
        summaryBody += row(
            ExcelCellModel.text(
                tr(
                    language,
                    "Inayosubiri Kulipa (Umelipa Hadi Sasa: $pendingOutPaidStr)",
                    "Pending Outgoing (Paid So Far: $pendingOutPaidStr)"
                ),
                ExcelCellStyle.ZEBRA_ALT
            ),
            ExcelCellModel.text(
                "${summary.pendingOutgoingCount} ${tr(language, "bado kulipa", "outgoing")}",
                if (summary.pendingRemainingPayable > 0.005) ExcelCellStyle.HIGH_BILL else ExcelCellStyle.SUBTLE
            ),
            moneyCell(
                summary.pendingRemainingPayable,
                if (summary.pendingRemainingPayable > 0.005) ExcelCellStyle.HIGH_BILL_NUM else ExcelCellStyle.ZEBRA_ALT
            )
        )
        summaryBody += row(
            ExcelCellModel.text(
                tr(language, "Jumla Inayosubiri Bado Kukamilika", "Total Open Pending Remaining"),
                ExcelCellStyle.DEFAULT
            ),
            ExcelCellModel.text("$pendingOpenCount ${tr(language, "bado", "pending")}", ExcelCellStyle.HIGH_BILL),
            moneyCell(pendingRemaining, ExcelCellStyle.HIGH_BILL_NUM)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "SALIO HALISI LA FEDHA", "VERIFIED CASH BALANCE"), ExcelCellStyle.TOTAL),
            ExcelCellModel.text(tr(language, "0% UPOTEVU", "0% LOSS VERIFIED"), ExcelCellStyle.TOTAL),
            moneyCell(summary.verifiedCashBalance, ExcelCellStyle.TOTAL_NUM)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "JUMLA YA MALI YOTE (SALIO + AKIBA)", "TOTAL NET WORTH (CASH + SAVINGS)"), ExcelCellStyle.TOTAL),
            ExcelCellModel.text("${summary.totalRecordsCount} ${tr(language, "rekodi", "records")}", ExcelCellStyle.TOTAL),
            moneyCell(summary.totalNetWorthWithSavings, ExcelCellStyle.TOTAL_NUM)
        )
        summaryBody += ExcelRowModel(emptyList())
        summaryBody += row(
            ExcelCellModel.text(tr(language, "MWONGOZO WA RANGI ZA RIPOTI", "WORKBOOK COLOR GUIDE"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "MAANA YAKE", "CATEGORY MEANING"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "RANGI YA MFUMO", "PALETTE TONE"), ExcelCellStyle.HEADER),
            isHeader = true
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "BLUU YA SLATE", "SLATE BLUE"), ExcelCellStyle.MONEY_IN),
            ExcelCellModel.text(tr(language, "Pesa Kuingia / Mapato / Malipo ya Ankara", "Money In / Income / Invoice Payments"), ExcelCellStyle.DEFAULT),
            ExcelCellModel.text("Matte Slate (#1F4268)", ExcelCellStyle.SUBTLE)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "ZAMBARAU TULIVU", "SOFT PLUM"), ExcelCellStyle.HIGH_BILL),
            ExcelCellModel.text(tr(language, "Tahadhari: Bili Kubwa / Imechelewa / Inasubiri", "Alert: High / Overdue / Pending Item"), ExcelCellStyle.ZEBRA_ALT),
            ExcelCellModel.text("Matte Plum (#4A3D63)", ExcelCellStyle.SUBTLE)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "KAHAWIA TULIVU", "WARM STONE"), ExcelCellStyle.BILL),
            ExcelCellModel.text(tr(language, "Bili ya Kawaida (Ukurasa wa Bili)", "Regular Bill (Separated Bills Tab)"), ExcelCellStyle.DEFAULT),
            ExcelCellModel.text("Warm Bronze (#5B432A)", ExcelCellStyle.SUBTLE)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "UDONGO TULIVU", "ROSEWOOD CLAY"), ExcelCellStyle.EXPENSE),
            ExcelCellModel.text(tr(language, "Matumizi Binafsi (Pesa Kutoka)", "Personal Expenses (Money Out)"), ExcelCellStyle.ZEBRA_ALT),
            ExcelCellModel.text("Muted Rosewood (#6D3C3C)", ExcelCellStyle.SUBTLE)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "ZAMBARAU YA INDIGO", "INDIGO PLUM"), ExcelCellStyle.SAVINGS),
            ExcelCellModel.text(tr(language, "Akiba (Malengo na Mihamala ya Akiba)", "Savings Goals & Deposits"), ExcelCellStyle.DEFAULT),
            ExcelCellModel.text("Indigo Plum (#483E69)", ExcelCellStyle.SUBTLE)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "BLUU YA FJORD", "FJORD SLATE"), ExcelCellStyle.HOUSEHOLD),
            ExcelCellModel.text(tr(language, "Bili ya Nyumbani (Imetenganishwa)", "Household Bill (Separated)"), ExcelCellStyle.ZEBRA_ALT),
            ExcelCellModel.text("Fjord Blue (#2F4964)", ExcelCellStyle.SUBTLE)
        )
        summaryBody += row(
            ExcelCellModel.text(tr(language, "HATIMILIKI YA MFUMO", "COPYRIGHT SEAL"), ExcelCellStyle.TOTAL),
            ExcelCellModel.text(CopyrightVault.shortNotice(language), ExcelCellStyle.TOTAL),
            ExcelCellModel.text(CopyrightVault.REGISTRATION_CODE, ExcelCellStyle.TOTAL)
        )

        val ownerPart = if (ownerName.isNotBlank()) " · $ownerName" else ""
        val summarySheet = buildSheet(
            name = tr(language, "Muhtasari", "Summary"),
            titleBanner = "$bizName — ${tr(language, "Ripoti Kuu ya Fedha (0% Upotevu)", "Executive Financial Report (0% Loss)")}",
            subtitleBanner = "${tr(language, "Tarehe", "Date")}: $today  ·  ${tr(language, "Sarafu", "Currency")}: $currency$ownerPart  ·  ${summary.totalRecordsCount} ${tr(language, "rekodi", "records")}",
            colCount = 3,
            bodyRows = summaryBody,
            freezeDataHeader = false,
            accentHex = 0xFF1F4268L
        )

        // ==================== SHEET 2: TRANSACTIONS ONLY ====================
        val txnBody = mutableListOf<ExcelRowModel>()
        txnBody += row(
            ExcelCellModel.text(tr(language, "Tarehe", "Date"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Uchambuzi", "Auto Class"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Maelezo", "Description"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Mhusika", "Party"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Kundi", "Category"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Pesa Kuingia (+)", "Money In (+)"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Pesa Kutoka (-)", "Money Out (-)"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Salio Linaloendelea", "Running Balance"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Njia", "Method"), ExcelCellStyle.HEADER),
            isHeader = true
        )
        val chronologicalBalances = FinancialMathEngine.computeChronologicalRunningBalances(pureTransactions)
        val pureTotalIn = FinancialMathEngine.sumMoneyOf(pureTransactions.filter { it.isIncome }) { it.amount }
        val pureTotalOut = FinancialMathEngine.sumMoneyOf(pureTransactions.filter { !it.isIncome }) { it.amount }
        val pureNetBalance = FinancialMathEngine.subtractMoney(pureTotalIn, pureTotalOut)
        pureTransactions.forEachIndexed { idx, t ->
            val z = zebra(idx)
            val isIn = t.isIncome
            val cleanAmt = FinancialMathEngine.safeMoney(t.amount)
            val inAmt = if (isIn) cleanAmt else 0.0
            val outAmt = if (!isIn) cleanAmt else 0.0
            val rowBalance = chronologicalBalances[t.id] ?: 0.0
            val bucket = if (isIn) AutoBucket.MONEY_IN else AutoBucket.EXPENSE
            val textSt = if (isIn) ExcelCellStyle.MONEY_IN else ExcelCellStyle.EXPENSE
            val numSt = if (isIn) ExcelCellStyle.MONEY_IN_NUM else ExcelCellStyle.EXPENSE_NUM
            val balSt = if (rowBalance >= 0) ExcelCellStyle.MONEY_IN_NUM else ExcelCellStyle.EXPENSE_NUM
            txnBody += row(
                ExcelCellModel.text(t.date, z),
                ExcelCellModel.text(bucket.label(language), textSt),
                ExcelCellModel.text(t.description, z),
                ExcelCellModel.text(t.party.ifBlank { "-" }, z),
                ExcelCellModel.text(FormatUtils.localizedCategory(t.category, language), z),
                moneyCell(inAmt, if (inAmt > 0) ExcelCellStyle.MONEY_IN_NUM else numSt.let { z }),
                moneyCell(outAmt, if (outAmt > 0) ExcelCellStyle.EXPENSE_NUM else z),
                moneyCell(rowBalance, balSt),
                ExcelCellModel.text(FormatUtils.localizedMethod(t.method, language), z)
            )
        }
        txnBody += row(
            ExcelCellModel.text(tr(language, "JUMLA MIAMALA", "TRANSACTIONS TOTAL"), ExcelCellStyle.TOTAL),
            ExcelCellModel.text("${pureTransactions.size} ${tr(language, "rekodi", "entries")}", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            moneyCell(pureTotalIn, ExcelCellStyle.TOTAL_NUM),
            moneyCell(pureTotalOut, ExcelCellStyle.TOTAL_NUM),
            moneyCell(pureNetBalance, ExcelCellStyle.TOTAL_NUM),
            ExcelCellModel.text(tr(language, "Imetenganishwa na Bili", "Separated from Bills"), ExcelCellStyle.TOTAL)
        )
        val txnSheet = buildSheet(
            name = tr(language, "Miamala", "Transactions"),
            titleBanner = "$bizName — ${tr(language, "Daftari la Miamala ya Kazi", "Operating Transactions Ledger")}",
            subtitleBanner = "${tr(language, "Mapato & Matumizi Binafsi (Imetenganishwa na Bili)", "Direct Income & Personal Expenses (Separated from Bills)")}  ·  ${pureTransactions.size} ${tr(language, "miamala", "records")}",
            colCount = 9,
            bodyRows = txnBody,
            freezeDataHeader = true,
            accentHex = 0xFF24476EL
        )

        // ==================== SHEET 3: BILLS ONLY ====================
        val billBody = mutableListOf<ExcelRowModel>()
        billBody += row(
            ExcelCellModel.text(tr(language, "Jina la Bili", "Bill Name"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Kundi", "Category"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Mlipwaji", "Payee"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Tarehe ya Mwisho", "Due Date"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Tarehe ya Kulipwa", "Paid Date"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Hali", "Status"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Kiasi", "Amount"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Njia", "Method"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Tahadhari", "Alert"), ExcelCellStyle.HEADER),
            isHeader = true
        )
        bills.sortedWith(compareByDescending<BillEntity> { it.dueDate }.thenByDescending { it.createdAt }).forEachIndexed { idx, b ->
            val z = zebra(idx)
            val isHighToday = b.id in summary.highBillIds ||
                ((b.dueDate == today || b.paidDate == today) && summary.isTodayBillHigh)
            val isAlert = isHighToday || b.isOverdue
            val textSt = if (isAlert) ExcelCellStyle.HIGH_BILL else ExcelCellStyle.BILL
            val numSt = if (isAlert) ExcelCellStyle.HIGH_BILL_NUM else ExcelCellStyle.BILL_NUM
            val alertLabel = when {
                isHighToday -> tr(language, "Bili Kubwa Leo", "High Bill Today")
                b.isOverdue -> tr(language, "Imechelewa!", "Overdue!")
                else -> tr(language, "Kawaida", "Normal")
            }
            val statusText = when {
                b.paid -> tr(language, "Imelipwa", "Paid")
                b.isOverdue -> tr(language, "Imechelewa", "Overdue")
                else -> tr(language, "Inadaiwa", "Unpaid")
            }
            billBody += row(
                ExcelCellModel.text(b.name, z),
                ExcelCellModel.text(FormatUtils.localizedCategory(b.category, language), z),
                ExcelCellModel.text(b.payee.ifBlank { "-" }, z),
                ExcelCellModel.text(b.dueDate, z),
                ExcelCellModel.text(b.paidDate.ifBlank { "-" }, z),
                ExcelCellModel.text(statusText, textSt),
                moneyCell(b.amount, numSt),
                ExcelCellModel.text(FormatUtils.localizedMethod(b.method, language), z),
                ExcelCellModel.text(alertLabel, textSt)
            )
        }
        billBody += row(
            ExcelCellModel.text(tr(language, "JUMLA BILI ZOTE", "ALL BILLS TOTAL"), ExcelCellStyle.TOTAL),
            ExcelCellModel.text("${bills.size} ${tr(language, "bili", "bills")}", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            ExcelCellModel.text(tr(language, "Jumla", "Total"), ExcelCellStyle.TOTAL),
            moneyCell(FinancialMathEngine.sumMoneyOf(bills) { it.amount }, ExcelCellStyle.TOTAL_NUM),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            ExcelCellModel.text(
                if (summary.isTodayBillHigh) tr(language, "TAHADHARI LEO", "HIGH TODAY") else tr(language, "HALI SAWA", "NORMAL"),
                if (summary.isTodayBillHigh) ExcelCellStyle.HIGH_BILL else ExcelCellStyle.TOTAL
            )
        )
        val billSheet = buildSheet(
            name = tr(language, "Bili", "Bills"),
            titleBanner = "$bizName — ${tr(language, "Orodha ya Bili Zilizolipwa na Zinazodaiwa", "Bills & Recurring Obligations Register")}",
            subtitleBanner = "${tr(language, "Imetenganishwa na Miamala ya Kawaida", "Strictly separated from operating transactions")}  ·  ${bills.size} ${tr(language, "bili", "bills")}",
            colCount = 9,
            bodyRows = billBody,
            freezeDataHeader = true,
            accentHex = 0xFF8C6A43L
        )

        // ==================== SHEET 4: SAVINGS ONLY ====================
        val savingsBody = mutableListOf<ExcelRowModel>()
        savingsBody += row(
            ExcelCellModel.text(tr(language, "Tarehe", "Date"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Lengo la Akiba", "Savings Goal"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Aina", "Action"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Kiasi", "Amount"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Maelezo", "Note"), ExcelCellStyle.HEADER),
            isHeader = true
        )
        savingsLogs.sortedWith(compareByDescending<SavingsLogEntity> { it.date }.thenByDescending { it.createdAt }).forEachIndexed { idx, log ->
            val z = zebra(idx)
            val goalName = goalsMap[log.savingsId]?.title ?: tr(language, "Akiba", "Savings")
            val isDeposit = log.type == "deposit"
            val actionLabel = if (isDeposit) tr(language, "Weka Akiba (+)", "Deposit (+)") else tr(language, "Toa Akiba (-)", "Withdraw (-)")
            val actStyle = if (isDeposit) ExcelCellStyle.SAVINGS else ExcelCellStyle.EXPENSE
            val amtStyle = if (isDeposit) ExcelCellStyle.SAVINGS_NUM else ExcelCellStyle.EXPENSE_NUM
            savingsBody += row(
                ExcelCellModel.text(log.date, z),
                ExcelCellModel.text(goalName, z),
                ExcelCellModel.text(actionLabel, actStyle),
                moneyCell(log.amount, amtStyle),
                ExcelCellModel.text(log.note.ifBlank { "-" }, z)
            )
        }
        savingsBody += row(
            ExcelCellModel.text(tr(language, "JUMLA YA AKIBA ILIYOPO", "TOTAL SAVINGS BALANCE"), ExcelCellStyle.TOTAL),
            ExcelCellModel.text("${savingsGoals.size} ${tr(language, "malengo", "goals")}", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            moneyCell(summary.netSavingsBalance, ExcelCellStyle.TOTAL_NUM),
            ExcelCellModel.text(tr(language, "Akiba Kuu Salama", "Verified Savings Reserve"), ExcelCellStyle.TOTAL)
        )
        val savingsSheet = buildSheet(
            name = tr(language, "Akiba", "Savings"),
            titleBanner = "$bizName — ${tr(language, "Mfuko na Malengo ya Akiba", "Savings & Reserve Fund Ledger")}",
            subtitleBanner = "${savingsGoals.size} ${tr(language, "malengo ya akiba", "savings goals")}  ·  ${savingsLogs.size} ${tr(language, "miamala", "entries")}",
            colCount = 5,
            bodyRows = savingsBody,
            freezeDataHeader = true,
            accentHex = 0xFF4E446BL
        )

        // ==================== SHEET 5: HOUSEHOLD BILLS ====================
        val householdBody = mutableListOf<ExcelRowModel>()
        householdBody += row(
            ExcelCellModel.text(tr(language, "Tarehe", "Date"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Maelezo", "Description"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Mpokeaji (Nyumbani)", "Recipient (Home)"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Kiasi", "Amount"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Njia", "Method"), ExcelCellStyle.HEADER),
            isHeader = true
        )
        householdTransactions.forEachIndexed { idx, t ->
            val z = zebra(idx)
            householdBody += row(
                ExcelCellModel.text(t.date, z),
                ExcelCellModel.text(t.description, z),
                ExcelCellModel.text(t.party.ifBlank { tr(language, "Nyumbani", "Household") }, ExcelCellStyle.HOUSEHOLD),
                moneyCell(t.amount, ExcelCellStyle.HOUSEHOLD_NUM),
                ExcelCellModel.text(FormatUtils.localizedMethod(t.method, language), z)
            )
        }
        householdBody += row(
            ExcelCellModel.text(tr(language, "JUMLA YA BILI YA NYUMBANI", "TOTAL HOUSEHOLD BILLS"), ExcelCellStyle.TOTAL),
            ExcelCellModel.text("${householdTransactions.size} ${tr(language, "rekodi", "entries")}", ExcelCellStyle.TOTAL),
            ExcelCellModel.text(tr(language, "Nyumbani", "Household"), ExcelCellStyle.TOTAL),
            moneyCell(summary.totalHouseholdBills, ExcelCellStyle.TOTAL_NUM),
            ExcelCellModel.text(tr(language, "Imekatwa kwenye mfumo", "Deducted cleanly"), ExcelCellStyle.TOTAL)
        )
        val householdSheet = buildSheet(
            name = tr(language, "Bili_Nyumbani", "Household_Bills"),
            titleBanner = "$bizName — ${tr(language, "Bili na Matumizi ya Nyumbani", "Household & Family Allocation Ledger")}",
            subtitleBanner = "${tr(language, "Imetenganishwa na matumizi ya kazi", "Separated from daily business costs")}  ·  ${householdTransactions.size} ${tr(language, "rekodi", "records")}",
            colCount = 5,
            bodyRows = householdBody,
            freezeDataHeader = true,
            accentHex = 0xFF3A526EL
        )

        // ==================== SHEET 6: PENDING TRANSACTIONS ====================
        val pendingBody = mutableListOf<ExcelRowModel>()
        pendingBody += row(
            ExcelCellModel.text(tr(language, "Tarehe Tarajiwa", "Expected Date"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Aina", "Type"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Maelezo", "Description"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Mhusika", "Party"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Jumla ya Kiasi", "Total Amount"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Imelipwa (Auto-Sync)", "Paid (Auto-Synced)"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Baki", "Remaining"), ExcelCellStyle.HEADER),
            ExcelCellModel.text(tr(language, "Hali", "Status"), ExcelCellStyle.HEADER),
            isHeader = true
        )
        pendingTransactions.sortedBy { it.expectedDate }.forEachIndexed { idx, p ->
            val z = zebra(idx)
            val isIn = p.type == "income"
            val textSt = when {
                p.isPartiallyPaid -> ExcelCellStyle.HIGH_BILL
                isIn -> ExcelCellStyle.MONEY_IN
                else -> ExcelCellStyle.EXPENSE
            }
            val numSt = when {
                p.isPartiallyPaid -> ExcelCellStyle.HIGH_BILL_NUM
                isIn -> ExcelCellStyle.MONEY_IN_NUM
                else -> ExcelCellStyle.EXPENSE_NUM
            }
            val statusStr = when {
                p.isFullyPaid -> if (isIn) tr(language, "Imepokelewa Yote (100%)", "Received Full (100%)") else tr(language, "Imelipwa Yote (100%)", "Paid Full (100%)")
                p.isPartiallyPaid -> if (isIn) tr(language, "Imepokelewa Nusu", "Partially Received") else tr(language, "Imelipwa Nusu", "Partially Paid")
                else -> if (isIn) tr(language, "Inasubiri Kuingia", "Awaiting Receipt") else tr(language, "Inasubiri Kulipwa", "Awaiting Payment")
            }
            pendingBody += row(
                ExcelCellModel.text(p.expectedDate, z),
                ExcelCellModel.text(if (isIn) tr(language, "Pesa Kuingia", "Incoming") else tr(language, "Pesa Kutoka", "Outgoing"), textSt),
                ExcelCellModel.text(p.description, z),
                ExcelCellModel.text(p.party.ifBlank { "-" }, z),
                moneyCell(p.amount, z.let { if (isIn) ExcelCellStyle.MONEY_IN_NUM else ExcelCellStyle.EXPENSE_NUM }),
                moneyCell(p.effectivePaidAmount, numSt),
                moneyCell(p.remainingAmount, if (p.remainingAmount > 0.005) ExcelCellStyle.HIGH_BILL_NUM else ExcelCellStyle.MONEY_IN_NUM),
                ExcelCellModel.text(statusStr, textSt)
            )
        }
        pendingBody += row(
            ExcelCellModel.text(tr(language, "JUMLA ZINAZOSUBIRI", "PENDING TOTALS"), ExcelCellStyle.TOTAL),
            ExcelCellModel.text("${pendingTransactions.size} ${tr(language, "rekodi", "entries")}", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            ExcelCellModel.text("", ExcelCellStyle.TOTAL),
            moneyCell(FinancialMathEngine.sumMoneyOf(pendingTransactions) { it.amount }, ExcelCellStyle.TOTAL_NUM),
            moneyCell(FinancialMathEngine.sumMoneyOf(pendingTransactions) { it.effectivePaidAmount }, ExcelCellStyle.TOTAL_NUM),
            moneyCell(pendingRemaining, ExcelCellStyle.TOTAL_NUM),
            ExcelCellModel.text(tr(language, "Inajumuisha Nusu Malipo", "Includes Partial Auto-Sync"), ExcelCellStyle.TOTAL)
        )
        val pendingSheet = buildSheet(
            name = tr(language, "Zinazosubiri", "Pending"),
            titleBanner = "$bizName — ${tr(language, "Miamala Inayosubiri & Malipo ya Nusu", "Pending Receivables, Payables & Partial Payments")}",
            subtitleBanner = "$pendingOpenCount ${tr(language, "bado haijakamilika", "open pending items")}  ·  ${tr(language, "Salio linalosubiriwa", "Open balance")}: ${FormatUtils.formatMoney(pendingRemaining, currency)}",
            colCount = 8,
            bodyRows = pendingBody,
            freezeDataHeader = true,
            accentHex = 0xFF5D4C7AL
        )

        val sheets = listOf(
            summarySheet,
            txnSheet,
            billSheet,
            savingsSheet,
            householdSheet,
            pendingSheet
        )

        val bytes = XlsxWorkbookWriter.writeWorkbookBytes(sheets)
        val filename = "VaultLedger_Ripoti_Excel_$today.xlsx"
        return ColorExcelReportBundle(
            filename = filename,
            mimeType = XlsxWorkbookWriter.MIME_XLSX,
            xlsxBytes = bytes,
            sheets = sheets,
            summary = executiveSummary
        )
    }

    // --- 1B. Legacy Color-Coded Excel Spreadsheet (.xls SpreadsheetML XML) ---

    fun buildColorExcelXml(
        settings: BusinessSettingsEntity,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        invoices: List<InvoiceWithItems>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsLogs: List<SavingsLogEntity>,
        language: AppLanguage,
        pendingTransactions: List<PendingTransactionEntity> = emptyList()
    ): String {
        val currency = settings.currency.ifBlank { "TZS" }
        val today = FormatUtils.todayIso()
        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = transactions,
            bills = bills,
            invoices = invoices,
            savingsGoals = savingsGoals,
            savingsLogs = savingsLogs,
            pendingTransactions = pendingTransactions,
            currency = currency
        )

        // Strictly separate direct transactions (excluding bills, savings, household bills, transfers, and balance syncs)
        val pureTransactions = transactions
            .filter {
                !AutoAccountingEngine.isWalletTransfer(it) &&
                    !AutoAccountingEngine.isWalletBalanceSync(it) &&
                    it.source != "bill" &&
                    it.source != "savings" &&
                    !AutoAccountingEngine.isHouseholdTransaction(it)
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })
        val householdTransactions = transactions
            .filter {
                !AutoAccountingEngine.isWalletTransfer(it) &&
                    !AutoAccountingEngine.isWalletBalanceSync(it) &&
                    AutoAccountingEngine.isHouseholdTransaction(it)
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })

        val goalsMap = savingsGoals.associateBy { it.id }

        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        sb.append("""<?mso-application progid="Excel.Sheet"?>""").append('\n')
        sb.append(
            """<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:o="urn:schemas-microsoft-com:office:office"
 xmlns:x="urn:schemas-microsoft-com:office:excel"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">"""
        ).append('\n')

        // Styles with REAL Excel/Google Sheets colors
        sb.append(
            """
 <Styles>
  <Style ss:ID="Title">
   <Font ss:Bold="1" ss:Size="14" ss:Color="#FFFFFF"/>
   <Interior ss:Color="#242E38" ss:Pattern="Solid"/>
   <Alignment ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="Header">
   <Font ss:Bold="1" ss:Size="11" ss:Color="#FFFFFF"/>
   <Interior ss:Color="#253447" ss:Pattern="Solid"/>
   <Alignment ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="MoneyIn">
   <Font ss:Bold="1" ss:Color="#2C4C70"/>
   <Interior ss:Color="#DCE5F0" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="MoneyInNum">
   <Font ss:Bold="1" ss:Color="#2C4C70"/>
   <Interior ss:Color="#DCE5F0" ss:Pattern="Solid"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
  <Style ss:ID="HighBillRed">
   <Font ss:Bold="1" ss:Color="#4A4159"/>
   <Interior ss:Color="#ECE9F2" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="HighBillRedNum">
   <Font ss:Bold="1" ss:Color="#4A4159"/>
   <Interior ss:Color="#ECE9F2" ss:Pattern="Solid"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
  <Style ss:ID="BillAmber">
   <Font ss:Color="#5B432A"/>
   <Interior ss:Color="#F0EAE1" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="BillAmberNum">
   <Font ss:Color="#5B432A"/>
   <Interior ss:Color="#F0EAE1" ss:Pattern="Solid"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
  <Style ss:ID="ExpenseOrange">
   <Font ss:Color="#6D4343"/>
   <Interior ss:Color="#F2E6E6" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="ExpenseOrangeNum">
   <Font ss:Color="#6D4343"/>
   <Interior ss:Color="#F2E6E6" ss:Pattern="Solid"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
  <Style ss:ID="SavingsBlue">
   <Font ss:Bold="1" ss:Color="#4E446B"/>
   <Interior ss:Color="#E3DFEC" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="SavingsBlueNum">
   <Font ss:Bold="1" ss:Color="#4E446B"/>
   <Interior ss:Color="#E3DFEC" ss:Pattern="Solid"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
  <Style ss:ID="HouseholdTeal">
   <Font ss:Bold="1" ss:Color="#3A526E"/>
   <Interior ss:Color="#DDE5EF" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="HouseholdTealNum">
   <Font ss:Bold="1" ss:Color="#3A526E"/>
   <Interior ss:Color="#DDE5EF" ss:Pattern="Solid"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
  <Style ss:ID="TotalRow">
   <Font ss:Bold="1" ss:Size="11" ss:Color="#182433"/>
   <Interior ss:Color="#D9E1EC" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="TotalRowNum">
   <Font ss:Bold="1" ss:Size="11" ss:Color="#182433"/>
   <Interior ss:Color="#D9E1EC" ss:Pattern="Solid"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
 </Styles>
            """.trimIndent()
        ).append('\n')

        // ==================== SHEET 1: AUTO SUMMARY & COLOR LEGEND ====================
        val sheetSummary = tr(language, "Muhtasari", "Summary")
        sb.append(""" <Worksheet ss:Name="$sheetSummary">""").append('\n')
        sb.append("  <Table>\n")
        xmlRow(sb, listOf(
            XmlCell("${settings.businessName.ifBlank { "Mengidata" }} — ${tr(language, "Ripoti ya Kiotomatiki (0% Upotevu)", "Zero-Loss Auto Financial Report")}", "Title"),
            XmlCell("${tr(language, "Tarehe", "Date")}: $today", "Title"),
            XmlCell("${tr(language, "Sarafu", "Currency")}: $currency", "Title")
        ))
        xmlRow(sb, emptyList())

        // Color Legend
        xmlRow(sb, listOf(
            XmlCell(tr(language, "MWONGOZO WA RANGI", "COLOR LEGEND"), "Header"),
            XmlCell(tr(language, "MAANA YAKE", "MEANING"), "Header"),
            XmlCell(tr(language, "MSIMBO WA RANGI", "COLOR HEX"), "Header")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "BLUU YA SLATE", "SLATE BLUE"), "MoneyIn"),
            XmlCell(tr(language, "Pesa Kuingia / Mapato / Malipo ya Ankara", "Money In / Income / Invoice Payments"), "MoneyIn"),
            XmlCell("#DCE5F0 / #2C4C70", "MoneyIn")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "ZAMBARAU TULIVU", "SOFT LAVENDER"), "HighBillRed"),
            XmlCell(tr(language, "TAHADHARI: Bili Kubwa Leo / Imechelewa", "ALERT: Today's Bill Is High / Overdue"), "HighBillRed"),
            XmlCell("#ECE9F2 / #4A4159", "HighBillRed")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "KAHAWIA TULIVU", "WARM STONE"), "BillAmber"),
            XmlCell(tr(language, "Bili ya Kawaida (Imetenganishwa kwenye Ukurasa wa Bili)", "Regular Bill (Separated in Bills Tab)"), "BillAmber"),
            XmlCell("#F0EAE1 / #5B432A", "BillAmber")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "UDONGO TULIVU", "MUTED ROSE"), "ExpenseOrange"),
            XmlCell(tr(language, "Matumizi Yangu (Pesa Kutoka)", "Personal Expenses (Money Out)"), "ExpenseOrange"),
            XmlCell("#F2E6E6 / #6D4343", "ExpenseOrange")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "ZAMBARAU YA INDIGO", "INDIGO PLUM"), "SavingsBlue"),
            XmlCell(tr(language, "Akiba (Malengo na Mihamala ya Akiba)", "Savings (Goals & Savings Logs)"), "SavingsBlue"),
            XmlCell("#E3DFEC / #4E446B", "SavingsBlue")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "BLUU YA FJORD", "FJORD BLUE"), "HouseholdTeal"),
            XmlCell(tr(language, "Bili ya Nyumbani (Imekatwa na kuhifadhiwa kwenye mfumo)", "Household Bill (Deducted & saved in system)"), "HouseholdTeal"),
            XmlCell("#DDE5EF / #3A526E", "HouseholdTeal")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "HATIMILIKI", "COPYRIGHT"), "TotalRow"),
            XmlCell(CopyrightVault.shortNotice(language), "TotalRow"),
            XmlCell(CopyrightVault.REGISTRATION_CODE, "TotalRow")
        ))
        xmlRow(sb, emptyList())

        // High Bill Today Alert Banner Row
        if (summary.isTodayBillHigh) {
            xmlRow(sb, listOf(
                XmlCell(tr(language, "TAHADHARI YA LEO", "TODAY'S ALERT"), "HighBillRed"),
                XmlCell(tr(language, summary.highBillAlertSw, summary.highBillAlertEn), "HighBillRed"),
                XmlCell(summary.todayBillsTotal, "HighBillRedNum")
            ))
            xmlRow(sb, emptyList())
        }

        // Zero-Loss Balance Reconciliation Table
        xmlRow(sb, listOf(
            XmlCell(tr(language, "HESABU YA KIOTOMATIKI (0% UPOTEVU)", "AUTO LEDGER BREAKDOWN"), "Header"),
            XmlCell(tr(language, "AINA", "BUCKET"), "Header"),
            XmlCell("${tr(language, "KIASI", "AMOUNT")} ($currency)", "Header")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Jumla ya Pesa Kuingia (Mapato na Ankara)", "Total Money In (Income + Invoices)"), "MoneyIn"),
            XmlCell(tr(language, "PESA KUINGIA", "MONEY IN"), "MoneyIn"),
            XmlCell(summary.totalMoneyIn, "MoneyInNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Matumizi Yangu ya Moja kwa Moja", "Personal Direct Expenses"), "ExpenseOrange"),
            XmlCell(tr(language, "MATUMIZI YANGU", "PERSONAL EXPENSE"), "ExpenseOrange"),
            XmlCell(summary.totalDirectExpenses, "ExpenseOrangeNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Bili Zilizolipwa", "Paid Bills"), if (summary.isTodayBillHigh) "HighBillRed" else "BillAmber"),
            XmlCell(tr(language, "BILI ZILIZOLIPWA", "BILLS PAID"), if (summary.isTodayBillHigh) "HighBillRed" else "BillAmber"),
            XmlCell(summary.totalBillsPaid, if (summary.isTodayBillHigh) "HighBillRedNum" else "BillAmberNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Bili Zinazodaiwa (Bado Kulipwa)", "Unpaid Bills Pending"), if (summary.totalBillsUnpaid > 0) "HighBillRed" else "BillAmber"),
            XmlCell(tr(language, "BILI ZINAZODAIWA", "BILLS UNPAID"), if (summary.totalBillsUnpaid > 0) "HighBillRed" else "BillAmber"),
            XmlCell(summary.totalBillsUnpaid, if (summary.totalBillsUnpaid > 0) "HighBillRedNum" else "BillAmberNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Bili ya Nyumbani (Imekatwa kawaida)", "Household Bill (Deducted)"), "HouseholdTeal"),
            XmlCell(tr(language, "BILI YA NYUMBANI", "HOUSEHOLD BILL"), "HouseholdTeal"),
            XmlCell(summary.totalHouseholdBills, "HouseholdTealNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Jumla ya Akiba Iliyopo", "Current Savings Balance"), "SavingsBlue"),
            XmlCell(tr(language, "AKIBA", "SAVINGS"), "SavingsBlue"),
            XmlCell(summary.netSavingsBalance, "SavingsBlueNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Inayosubiri Kuingia (Umepokea: ${FormatUtils.formatCompactMoney(summary.pendingIncomingReceived, currency)})", "Pending Incoming (Received: ${FormatUtils.formatCompactMoney(summary.pendingIncomingReceived, currency)})"), "MoneyIn"),
            XmlCell(tr(language, "BADO KUINGIA", "PENDING INCOMING"), "MoneyIn"),
            XmlCell(summary.pendingRemainingReceivable, "MoneyInNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Inayosubiri Kulipa (Umelipa: ${FormatUtils.formatCompactMoney(summary.pendingOutgoingPaid, currency)})", "Pending Outgoing (Paid: ${FormatUtils.formatCompactMoney(summary.pendingOutgoingPaid, currency)})"), if (summary.pendingRemainingPayable > 0.005) "HighBillRed" else "BillAmber"),
            XmlCell(tr(language, "BADO KULIPA", "PENDING OUTGOING"), if (summary.pendingRemainingPayable > 0.005) "HighBillRed" else "BillAmber"),
            XmlCell(summary.pendingRemainingPayable, if (summary.pendingRemainingPayable > 0.005) "HighBillRedNum" else "BillAmberNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "SALIO HALISI LA FEDHA", "VERIFIED CASH BALANCE"), "TotalRow"),
            XmlCell(tr(language, "0% UPOTEVU", "0% LOSS VERIFIED"), "TotalRow"),
            XmlCell(summary.verifiedCashBalance, "TotalRowNum")
        ))
        xmlRow(sb, listOf(
            XmlCell(tr(language, "JUMLA YA MALI YOTE (SALIO NA AKIBA)", "TOTAL NET WORTH (CASH + SAVINGS)"), "TotalRow"),
            XmlCell("${summary.totalRecordsCount} ${tr(language, "rekodi", "records")}", "TotalRow"),
            XmlCell(summary.totalNetWorthWithSavings, "TotalRowNum")
        ))
        sb.append("  </Table>\n </Worksheet>\n")

        // ==================== SHEET 2: TRANSACTIONS ONLY (SEPARATED FROM BILLS) ====================
        val sheetTxns = tr(language, "Miamala", "Transactions")
        sb.append(""" <Worksheet ss:Name="$sheetTxns">""").append('\n')
        sb.append("  <Table>\n")
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Tarehe", "Date"), "Header"),
            XmlCell(tr(language, "Uchambuzi Kiotomatiki", "Auto Class"), "Header"),
            XmlCell(tr(language, "Maelezo", "Description"), "Header"),
            XmlCell(tr(language, "Mhusika", "Party"), "Header"),
            XmlCell(tr(language, "Kundi", "Category"), "Header"),
            XmlCell(tr(language, "Pesa Kuingia (+)", "Money In (+)"), "Header"),
            XmlCell(tr(language, "Pesa Kutoka (-)", "Money Out (-)"), "Header"),
            XmlCell(tr(language, "Salio Linaloendelea", "Running Balance"), "Header"),
            XmlCell(tr(language, "Njia", "Method"), "Header"),
            XmlCell(tr(language, "Maana ya Rangi", "Color Indicator"), "Header")
        ))

        val xmlChronoBalances = FinancialMathEngine.computeChronologicalRunningBalances(pureTransactions)
        val xmlPureIn = FinancialMathEngine.sumMoneyOf(pureTransactions.filter { it.isIncome }) { it.amount }
        val xmlPureOut = FinancialMathEngine.sumMoneyOf(pureTransactions.filter { !it.isIncome }) { it.amount }
        val xmlPureNet = FinancialMathEngine.subtractMoney(xmlPureIn, xmlPureOut)
        pureTransactions.forEach { t ->
            val isIn = t.isIncome
            val cleanAmt = FinancialMathEngine.safeMoney(t.amount)
            val inAmt = if (isIn) cleanAmt else 0.0
            val outAmt = if (!isIn) cleanAmt else 0.0
            val rowBalance = xmlChronoBalances[t.id] ?: 0.0
            val bucket = if (isIn) AutoBucket.MONEY_IN else AutoBucket.EXPENSE
            val textStyle = if (isIn) "MoneyIn" else "ExpenseOrange"
            val numStyle = if (isIn) "MoneyInNum" else "ExpenseOrangeNum"
            xmlRow(sb, listOf(
                XmlCell(t.date, textStyle),
                XmlCell(bucket.label(language), textStyle),
                XmlCell(t.description, textStyle),
                XmlCell(t.party, textStyle),
                XmlCell(FormatUtils.localizedCategory(t.category, language), textStyle),
                XmlCell(inAmt, numStyle),
                XmlCell(outAmt, numStyle),
                XmlCell(rowBalance, numStyle),
                XmlCell(FormatUtils.localizedMethod(t.method, language), textStyle),
                XmlCell(bucket.colorMeaning(language), textStyle)
            ))
        }
        xmlRow(sb, listOf(
            XmlCell(tr(language, "JUMLA MIAMALA", "TRANSACTIONS TOTAL"), "TotalRow"),
            XmlCell("${pureTransactions.size}", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell(xmlPureIn, "TotalRowNum"),
            XmlCell(xmlPureOut, "TotalRowNum"),
            XmlCell(xmlPureNet, "TotalRowNum"),
            XmlCell("", "TotalRow"),
            XmlCell(tr(language, "Miamala imetenganishwa na Bili", "Separated from Bills"), "TotalRow")
        ))
        sb.append("  </Table>\n </Worksheet>\n")

        // ==================== SHEET 3: BILLS ONLY (SEPARATED FROM TRANSACTIONS) ====================
        val sheetBills = tr(language, "Bili", "Bills")
        sb.append(""" <Worksheet ss:Name="$sheetBills">""").append('\n')
        sb.append("  <Table>\n")
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Jina la Bili", "Bill Name"), "Header"),
            XmlCell(tr(language, "Kundi", "Category"), "Header"),
            XmlCell(tr(language, "Mlipwaji", "Payee"), "Header"),
            XmlCell(tr(language, "Tarehe ya Mwisho", "Due Date"), "Header"),
            XmlCell(tr(language, "Tarehe ya Kulipwa", "Paid Date"), "Header"),
            XmlCell(tr(language, "Hali", "Status"), "Header"),
            XmlCell(tr(language, "Kiasi", "Amount"), "Header"),
            XmlCell(tr(language, "Njia", "Method"), "Header"),
            XmlCell(tr(language, "Tahadhari na Rangi", "Alert & Color"), "Header")
        ))

        bills.sortedWith(compareByDescending<BillEntity> { it.dueDate }.thenByDescending { it.createdAt }).forEach { b ->
            val isHighToday = b.id in summary.highBillIds ||
                ((b.dueDate == today || b.paidDate == today) && summary.isTodayBillHigh)
            val isOverdue = b.isOverdue
            val (textStyle, numStyle, alertLabel) = when {
                isHighToday -> Triple(
                    "HighBillRed",
                    "HighBillRedNum",
                    AutoBucket.HIGH_BILL_TODAY.colorMeaning(language)
                )
                isOverdue -> Triple(
                    "HighBillRed",
                    "HighBillRedNum",
                    tr(language, "ZAMBARAU - Bili Imechelewa!", "LAVENDER - Overdue Bill!")
                )
                else -> Triple(
                    "BillAmber",
                    "BillAmberNum",
                    AutoBucket.BILL.colorMeaning(language)
                )
            }
            val statusText = when {
                b.paid -> tr(language, "Imelipwa", "Paid")
                b.isOverdue -> tr(language, "Imechelewa", "Overdue")
                else -> tr(language, "Inadaiwa", "Unpaid")
            }
            xmlRow(sb, listOf(
                XmlCell(b.name, textStyle),
                XmlCell(FormatUtils.localizedCategory(b.category, language), textStyle),
                XmlCell(b.payee, textStyle),
                XmlCell(b.dueDate, textStyle),
                XmlCell(b.paidDate.ifBlank { "-" }, textStyle),
                XmlCell(statusText, textStyle),
                XmlCell(b.amount, numStyle),
                XmlCell(FormatUtils.localizedMethod(b.method, language), textStyle),
                XmlCell(alertLabel, textStyle)
            ))
        }
        xmlRow(sb, listOf(
            XmlCell(tr(language, "JUMLA BILI ZOTE", "ALL BILLS TOTAL"), "TotalRow"),
            XmlCell("${bills.size}", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell(tr(language, "Zilizolipwa / Zinazodaiwa", "Paid / Unpaid"), "TotalRow"),
            XmlCell(FinancialMathEngine.sumMoneyOf(bills) { it.amount }, "TotalRowNum"),
            XmlCell("", "TotalRow"),
            XmlCell(
                if (summary.isTodayBillHigh) {
                    tr(language, "TAHADHARI: Bili za leo kubwa (${FormatUtils.formatMoney(summary.todayBillsTotal, currency)})", "ALERT: High bills today (${FormatUtils.formatMoney(summary.todayBillsTotal, currency)})")
                } else {
                    tr(language, "Bili za leo zipo sawa", "Today's bills normal")
                },
                if (summary.isTodayBillHigh) "HighBillRed" else "TotalRow"
            )
        ))
        sb.append("  </Table>\n </Worksheet>\n")

        // ==================== SHEET 4: SAVINGS ONLY (AKIBA) ====================
        val sheetSavings = tr(language, "Akiba", "Savings")
        sb.append(""" <Worksheet ss:Name="$sheetSavings">""").append('\n')
        sb.append("  <Table>\n")
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Tarehe", "Date"), "Header"),
            XmlCell(tr(language, "Lengo la Akiba", "Savings Goal"), "Header"),
            XmlCell(tr(language, "Aina", "Action"), "Header"),
            XmlCell(tr(language, "Kiasi", "Amount"), "Header"),
            XmlCell(tr(language, "Maelezo", "Note"), "Header"),
            XmlCell(tr(language, "Rangi", "Color Indicator"), "Header")
        ))
        savingsLogs.sortedWith(compareByDescending<SavingsLogEntity> { it.date }.thenByDescending { it.createdAt }).forEach { log ->
            val goalName = goalsMap[log.savingsId]?.title ?: tr(language, "Akiba", "Savings")
            val isDeposit = log.type == "deposit"
            val actionLabel = if (isDeposit) tr(language, "Weka Akiba (+)", "Deposit (+)") else tr(language, "Toa Akiba (-)", "Withdraw (-)")
            xmlRow(sb, listOf(
                XmlCell(log.date, "SavingsBlue"),
                XmlCell(goalName, "SavingsBlue"),
                XmlCell(actionLabel, "SavingsBlue"),
                XmlCell(log.amount, "SavingsBlueNum"),
                XmlCell(log.note, "SavingsBlue"),
                XmlCell(AutoBucket.SAVINGS.colorMeaning(language), "SavingsBlue")
            ))
        }
        xmlRow(sb, listOf(
            XmlCell(tr(language, "JUMLA YA AKIBA ILIYOPO", "TOTAL SAVINGS BALANCE"), "TotalRow"),
            XmlCell("${savingsGoals.size} ${tr(language, "malengo", "goals")}", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell(summary.netSavingsBalance, "TotalRowNum"),
            XmlCell("", "TotalRow"),
            XmlCell(AutoBucket.SAVINGS.colorMeaning(language), "SavingsBlue")
        ))
        sb.append("  </Table>\n </Worksheet>\n")

        // ==================== SHEET 5: HOUSEHOLD BILLS ONLY ====================
        val sheetHousehold = tr(language, "Bili_Nyumbani", "Household_Bills")
        sb.append(""" <Worksheet ss:Name="$sheetHousehold">""").append('\n')
        sb.append("  <Table>\n")
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Tarehe", "Date"), "Header"),
            XmlCell(tr(language, "Maelezo", "Description"), "Header"),
            XmlCell(tr(language, "Mpokeaji (Nyumbani)", "Recipient (Home)"), "Header"),
            XmlCell(tr(language, "Kiasi", "Amount"), "Header"),
            XmlCell(tr(language, "Njia", "Method"), "Header"),
            XmlCell(tr(language, "Rangi na Hadhi", "Color & Status"), "Header")
        ))
        householdTransactions.forEach { t ->
            xmlRow(sb, listOf(
                XmlCell(t.date, "HouseholdTeal"),
                XmlCell(t.description, "HouseholdTeal"),
                XmlCell(t.party.ifBlank { tr(language, "Nyumbani", "Household") }, "HouseholdTeal"),
                XmlCell(t.amount, "HouseholdTealNum"),
                XmlCell(FormatUtils.localizedMethod(t.method, language), "HouseholdTeal"),
                XmlCell(AutoBucket.HOUSEHOLD_BILL.colorMeaning(language), "HouseholdTeal")
            ))
        }
        xmlRow(sb, listOf(
            XmlCell(tr(language, "JUMLA YA BILI YA NYUMBANI", "TOTAL HOUSEHOLD BILLS"), "TotalRow"),
            XmlCell("${householdTransactions.size}", "TotalRow"),
            XmlCell(tr(language, "Nyumbani", "Household"), "TotalRow"),
            XmlCell(summary.totalHouseholdBills, "TotalRowNum"),
            XmlCell("", "TotalRow"),
            XmlCell(tr(language, "Imekatwa kwenye mfumo · Alama: Bili ya Nyumbani", "Deducted in system · Tagged: Household Bill"), "HouseholdTeal")
        ))
        sb.append("  </Table>\n </Worksheet>\n")

        // ==================== SHEET 6: PENDING TRANSACTIONS (INCOMING & OUTGOING) ====================
        val sheetPending = tr(language, "Zinazosubiri", "Pending")
        sb.append(""" <Worksheet ss:Name="$sheetPending">""").append('\n')
        sb.append("  <Table>\n")
        xmlRow(sb, listOf(
            XmlCell(tr(language, "Tarehe Tarajiwa", "Expected Date"), "Header"),
            XmlCell(tr(language, "Mwelekeo", "Direction"), "Header"),
            XmlCell(tr(language, "Maelezo", "Description"), "Header"),
            XmlCell(tr(language, "Mhusika", "Party"), "Header"),
            XmlCell(tr(language, "Jumla ya Kiasi", "Total Amount"), "Header"),
            XmlCell(tr(language, "Imepokelewa / Imelipwa (Auto)", "Received / Paid (Auto)"), "Header"),
            XmlCell(tr(language, "Baki Inayosubiri", "Remaining Balance"), "Header"),
            XmlCell(tr(language, "Hali", "Status"), "Header")
        ))
        pendingTransactions.sortedBy { it.expectedDate }.forEach { p ->
            val isIn = p.type == "income"
            val textSt = when {
                p.isPartiallyPaid -> "HighBillRed"
                isIn -> "MoneyIn"
                else -> "ExpenseOrange"
            }
            val numSt = when {
                p.isPartiallyPaid -> "HighBillRedNum"
                isIn -> "MoneyInNum"
                else -> "ExpenseOrangeNum"
            }
            val statusStr = when {
                p.isFullyPaid -> if (isIn) tr(language, "Imepokelewa Yote (100%)", "Received Full (100%)") else tr(language, "Imelipwa Yote (100%)", "Paid Full (100%)")
                p.isPartiallyPaid -> if (isIn) tr(language, "Imepokelewa Nusu", "Partially Received") else tr(language, "Imelipwa Nusu", "Partially Paid")
                else -> if (isIn) tr(language, "Inasubiri Kuingia", "Awaiting Receipt") else tr(language, "Inasubiri Kulipwa", "Awaiting Payment")
            }
            xmlRow(sb, listOf(
                XmlCell(p.expectedDate, textSt),
                XmlCell(if (isIn) tr(language, "Pesa Kuingia", "Incoming") else tr(language, "Pesa Kutoka", "Outgoing"), textSt),
                XmlCell(p.description, textSt),
                XmlCell(p.party.ifBlank { "-" }, textSt),
                XmlCell(p.amount, if (isIn) "MoneyInNum" else "ExpenseOrangeNum"),
                XmlCell(p.effectivePaidAmount, numSt),
                XmlCell(p.remainingAmount, if (p.remainingAmount > 0.005) "HighBillRedNum" else "MoneyInNum"),
                XmlCell(statusStr, textSt)
            ))
        }
        xmlRow(sb, listOf(
            XmlCell(tr(language, "JUMLA ZINAZOSUBIRI", "PENDING TOTALS"), "TotalRow"),
            XmlCell("${pendingTransactions.size}", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell("", "TotalRow"),
            XmlCell(FinancialMathEngine.sumMoneyOf(pendingTransactions) { it.amount }, "TotalRowNum"),
            XmlCell(FinancialMathEngine.sumMoneyOf(pendingTransactions) { it.effectivePaidAmount }, "TotalRowNum"),
            XmlCell(FinancialMathEngine.sumMoneyOf(pendingTransactions) { it.remainingAmount }, "TotalRowNum"),
            XmlCell(tr(language, "Auto-Sync Imewashwa", "Auto-Synced"), "TotalRow")
        ))
        sb.append("  </Table>\n </Worksheet>\n")

        sb.append("</Workbook>\n")
        return sb.toString()
    }

    // --- 2. Separated Transactions-Only CSV ---

    fun buildTransactionsOnlyCsv(
        transactions: List<TransactionEntity>,
        language: AppLanguage
    ): String {
        val pureTransactions = transactions
            .filter {
                !AutoAccountingEngine.isWalletTransfer(it) &&
                    !AutoAccountingEngine.isWalletBalanceSync(it) &&
                    it.source != "bill" &&
                    it.source != "savings" &&
                    !AutoAccountingEngine.isHouseholdTransaction(it)
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })
        val sb = StringBuilder(UTF8_BOM)
        sb.append(
            tr(
                language,
                "Tarehe,Aina_Kiotomatiki,Mwelekeo,Maelezo,Mhusika,Kundi,Pesa_Kuingia,Pesa_Kutoka,Salio_Linaloendelea,Njia,Kumbukumbu,Msimbo_Rangi,Maana_Rangi\n",
                "Date,Auto_Bucket,Direction,Description,Party,Category,Money_In,Money_Out,Running_Balance,Method,Reference,Color_Hex,Color_Meaning\n"
            )
        )
        val csvChronoBalances = FinancialMathEngine.computeChronologicalRunningBalances(pureTransactions)
        pureTransactions.forEach { t ->
            val isIn = t.isIncome
            val cleanAmt = FinancialMathEngine.safeMoney(t.amount)
            val inAmt = if (isIn) cleanAmt else 0.0
            val outAmt = if (!isIn) cleanAmt else 0.0
            val rowBalance = csvChronoBalances[t.id] ?: 0.0
            val bucket = if (isIn) AutoBucket.MONEY_IN else AutoBucket.EXPENSE
            sb.append(csv(t.date)).append(',')
                .append(csv(bucket.label(language))).append(',')
                .append(csv(if (isIn) tr(language, "PESA_KUINGIA", "MONEY_IN") else tr(language, "PESA_KUTOKA", "MONEY_OUT"))).append(',')
                .append(csv(t.description)).append(',')
                .append(csv(t.party)).append(',')
                .append(csv(FormatUtils.localizedCategory(t.category, language))).append(',')
                .append(num(inAmt)).append(',')
                .append(num(outAmt)).append(',')
                .append(num(rowBalance)).append(',')
                .append(csv(FormatUtils.localizedMethod(t.method, language))).append(',')
                .append(csv(t.reference)).append(',')
                .append(csv(bucket.colorHex)).append(',')
                .append(csv(bucket.colorMeaning(language))).append('\n')
        }
        return sb.toString()
    }

    // --- 3. Separated Bills-Only CSV ---

    fun buildBillsOnlyCsv(
        bills: List<BillEntity>,
        transactions: List<TransactionEntity>,
        invoices: List<InvoiceWithItems>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsLogs: List<SavingsLogEntity>,
        currency: String,
        language: AppLanguage
    ): String {
        val today = FormatUtils.todayIso()
        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions, bills, invoices, savingsGoals, savingsLogs, currency
        )
        val sb = StringBuilder(UTF8_BOM)
        sb.append(
            tr(
                language,
                "Jina_la_Bili,Kundi,Mlipwaji,Tarehe_ya_Mwisho,Tarehe_ya_Kulipwa,Hali,Kiasi,Njia,Inajirudia,Tahadhari,Msimbo_Rangi,Maana_Rangi\n",
                "Bill_Name,Category,Payee,Due_Date,Paid_Date,Status,Amount,Method,Recurring,High_Bill_Alert,Color_Hex,Color_Meaning\n"
            )
        )
        bills.sortedWith(compareByDescending<BillEntity> { it.dueDate }.thenByDescending { it.createdAt }).forEach { b ->
            val isHighToday = b.id in summary.highBillIds ||
                ((b.dueDate == today || b.paidDate == today) && summary.isTodayBillHigh)
            val bucket = if (isHighToday || b.isOverdue) AutoBucket.HIGH_BILL_TODAY else AutoBucket.BILL
            val alertText = when {
                isHighToday -> tr(language, "TAHADHARI: BILI KUBWA SANA LEO", "ALERT: VERY HIGH BILL TODAY")
                b.isOverdue -> tr(language, "BILI IMECHELEWA", "OVERDUE BILL")
                else -> tr(language, "KAWAIDA", "NORMAL")
            }
            val status = when {
                b.paid -> tr(language, "Imelipwa", "Paid")
                b.isOverdue -> tr(language, "Imechelewa", "Overdue")
                else -> tr(language, "Inadaiwa", "Unpaid")
            }
            sb.append(csv(b.name)).append(',')
                .append(csv(FormatUtils.localizedCategory(b.category, language))).append(',')
                .append(csv(b.payee)).append(',')
                .append(csv(b.dueDate)).append(',')
                .append(csv(b.paidDate)).append(',')
                .append(csv(status)).append(',')
                .append(num(b.amount)).append(',')
                .append(csv(FormatUtils.localizedMethod(b.method, language))).append(',')
                .append(csv(if (b.recurring) tr(language, "NDIO", "YES") else tr(language, "HAPANA", "NO"))).append(',')
                .append(csv(alertText)).append(',')
                .append(csv(bucket.colorHex)).append(',')
                .append(csv(bucket.colorMeaning(language))).append('\n')
        }
        return sb.toString()
    }

    // --- 4. Separated Savings-Only CSV (Akiba) ---

    fun buildSavingsOnlyCsv(
        savingsGoals: List<SavingsGoalEntity>,
        savingsLogs: List<SavingsLogEntity>,
        language: AppLanguage
    ): String {
        val goalsMap = savingsGoals.associateBy { it.id }
        val sb = StringBuilder(UTF8_BOM)
        sb.append(
            tr(
                language,
                "Tarehe,Lengo_la_Akiba,Kitendo,Kiasi,Salio_la_Lengo,Lengo_Kamili,Maelezo,Msimbo_Rangi,Maana_Rangi\n",
                "Date,Savings_Goal,Action,Amount,Goal_Current_Balance,Goal_Target,Note,Color_Hex,Color_Meaning\n"
            )
        )
        savingsLogs.sortedWith(compareByDescending<SavingsLogEntity> { it.date }.thenByDescending { it.createdAt }).forEach { log ->
            val goal = goalsMap[log.savingsId]
            sb.append(csv(log.date)).append(',')
                .append(csv(goal?.title ?: tr(language, "Akiba", "Savings"))).append(',')
                .append(csv(if (log.type == "deposit") tr(language, "WEKA_AKIBA", "DEPOSIT") else tr(language, "TOA_AKIBA", "WITHDRAW"))).append(',')
                .append(num(log.amount)).append(',')
                .append(num(goal?.currentAmount ?: 0.0)).append(',')
                .append(num(goal?.targetAmount ?: 0.0)).append(',')
                .append(csv(log.note)).append(',')
                .append(csv(AutoBucket.SAVINGS.colorHex)).append(',')
                .append(csv(AutoBucket.SAVINGS.colorMeaning(language))).append('\n')
        }
        return sb.toString()
    }

    // --- 5. Master Separated CSV (All 5 sections clearly separated + color legend) ---

    fun buildMasterSeparatedCsv(
        settings: BusinessSettingsEntity,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        invoices: List<InvoiceWithItems>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsLogs: List<SavingsLogEntity>,
        language: AppLanguage,
        pendingTransactions: List<PendingTransactionEntity> = emptyList()
    ): String {
        val currency = settings.currency.ifBlank { "TZS" }
        val summary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = transactions,
            bills = bills,
            invoices = invoices,
            savingsGoals = savingsGoals,
            savingsLogs = savingsLogs,
            pendingTransactions = pendingTransactions,
            currency = currency
        )
        val sb = StringBuilder(UTF8_BOM)
        sb.append(
            tr(
                language,
                "=== SEHEMU YA 1: MUHTASARI WA KIOTOMATIKI NA MWONGOZO WA RANGI (0% UPOTEVU) ===\n",
                "=== SECTION 1: AUTO SUMMARY & COLOR LEGEND (ZERO-LOSS) ===\n"
            )
        )
        sb.append(tr(language, "Kipengele,Kiasi,Msimbo_Rangi,Maana_Rangi\n", "Metric,Amount_Currency,Color_Hex,Color_Meaning\n"))
        sb.append(csv(tr(language, "Pesa Kuingia", "Money In"))).append(',').append(num(summary.totalMoneyIn)).append(',').append(csv(AutoBucket.MONEY_IN.colorHex)).append(',').append(csv(AutoBucket.MONEY_IN.colorMeaning(language))).append('\n')
        sb.append(csv(tr(language, "Matumizi Yangu ya Moja kwa Moja", "Personal Direct Expenses"))).append(',').append(num(summary.totalDirectExpenses)).append(',').append(csv(AutoBucket.EXPENSE.colorHex)).append(',').append(csv(AutoBucket.EXPENSE.colorMeaning(language))).append('\n')
        sb.append(csv(tr(language, "Bili Zilizolipwa", "Paid Bills"))).append(',').append(num(summary.totalBillsPaid)).append(',').append(csv(if (summary.isTodayBillHigh) AutoBucket.HIGH_BILL_TODAY.colorHex else AutoBucket.BILL.colorHex)).append(',').append(csv(if (summary.isTodayBillHigh) AutoBucket.HIGH_BILL_TODAY.colorMeaning(language) else AutoBucket.BILL.colorMeaning(language))).append('\n')
        sb.append(csv(tr(language, "Bili za Leo", "Today's Bills"))).append(',').append(num(summary.todayBillsTotal)).append(',').append(csv(if (summary.isTodayBillHigh) AutoBucket.HIGH_BILL_TODAY.colorHex else AutoBucket.BILL.colorHex)).append(',').append(csv(if (summary.isTodayBillHigh) tr(language, summary.highBillAlertSw, summary.highBillAlertEn) else tr(language, "KAWAIDA", "NORMAL"))).append('\n')
        sb.append(csv(tr(language, "Bili ya Nyumbani", "Household Bill"))).append(',').append(num(summary.totalHouseholdBills)).append(',').append(csv(AutoBucket.HOUSEHOLD_BILL.colorHex)).append(',').append(csv(AutoBucket.HOUSEHOLD_BILL.colorMeaning(language))).append('\n')
        sb.append(csv(tr(language, "Akiba Iliyopo", "Savings Balance"))).append(',').append(num(summary.netSavingsBalance)).append(',').append(csv(AutoBucket.SAVINGS.colorHex)).append(',').append(csv(AutoBucket.SAVINGS.colorMeaning(language))).append('\n')
        sb.append(csv(tr(language, "Inayosubiri Kuingia (Imepokelewa Tayari)", "Pending Incoming (Already Received)"))).append(',').append(num(summary.pendingIncomingReceived)).append(',').append(csv(AutoBucket.MONEY_IN.colorHex)).append(',').append(csv(tr(language, "Auto-Sync kwenye Mapato", "Auto-Synced to Income"))).append('\n')
        sb.append(csv(tr(language, "Inayosubiri Kuingia (Bado Haijaingia)", "Pending Incoming (Still Remaining)"))).append(',').append(num(summary.pendingRemainingReceivable)).append(',').append(csv("#24476E")).append(',').append(csv(tr(language, "Bado Inasubiri Kuingia", "Still Waiting to Come In"))).append('\n')
        sb.append(csv(tr(language, "Inayosubiri Kulipa (Imelipwa Tayari)", "Pending Outgoing (Already Paid)"))).append(',').append(num(summary.pendingOutgoingPaid)).append(',').append(csv(AutoBucket.EXPENSE.colorHex)).append(',').append(csv(tr(language, "Auto-Sync kwenye Matumizi", "Auto-Synced to Expenses"))).append('\n')
        sb.append(csv(tr(language, "Inayosubiri Kulipa (Bado Haijalipwa)", "Pending Outgoing (Still Remaining)"))).append(',').append(num(summary.pendingRemainingPayable)).append(',').append(csv("#5D4C7A")).append(',').append(csv(tr(language, "Bado Inasubiri Kulipwa", "Still Waiting to Be Paid"))).append('\n')
        sb.append(csv(tr(language, "SALIO HALISI", "VERIFIED CASH BALANCE"))).append(',').append(num(summary.verifiedCashBalance)).append(',').append(csv("#253447")).append(',').append(csv(tr(language, "0% UPOTEVU", "0% LOSS VERIFIED"))).append('\n')
        sb.append(csv(tr(language, "HATIMILIKI", "COPYRIGHT"))).append(',').append(csv(CopyrightVault.shortNotice(language))).append(',').append(csv(CopyrightVault.AUTHORIZED_PACKAGE_ID)).append(',').append(csv(CopyrightVault.REGISTRATION_CODE)).append('\n')
        sb.append('\n')

        sb.append(
            tr(
                language,
                "=== SEHEMU YA 2: MIAMALA PEKEE (IMETENGANISHWA NA BILI NA NYUMBANI) ===\n",
                "=== SECTION 2: TRANSACTIONS ONLY (SEPARATED FROM BILLS & HOUSEHOLD) ===\n"
            )
        )
        sb.append(buildTransactionsOnlyCsv(transactions, language).removePrefix(UTF8_BOM))
        sb.append('\n')

        sb.append(
            tr(
                language,
                "=== SEHEMU YA 3: BILI PEKEE (IMETENGANISHWA NA MIAMALA) ===\n",
                "=== SECTION 3: BILLS ONLY (SEPARATED FROM TRANSACTIONS) ===\n"
            )
        )
        sb.append(buildBillsOnlyCsv(bills, transactions, invoices, savingsGoals, savingsLogs, currency, language).removePrefix(UTF8_BOM))
        sb.append('\n')

        sb.append(
            tr(
                language,
                "=== SEHEMU YA 4: AKIBA PEKEE ===\n",
                "=== SECTION 4: SAVINGS ONLY ===\n"
            )
        )
        sb.append(buildSavingsOnlyCsv(savingsGoals, savingsLogs, language).removePrefix(UTF8_BOM))
        sb.append('\n')

        sb.append(
            tr(
                language,
                "=== SEHEMU YA 5: BILI ZA NYUMBANI PEKEE ===\n",
                "=== SECTION 5: HOUSEHOLD BILLS ONLY ===\n"
            )
        )
        sb.append(tr(language, "Tarehe,Maelezo,Mpokeaji,Kiasi,Njia,Msimbo_Rangi,Maana_Rangi\n", "Date,Description,Recipient,Amount,Method,Color_Hex,Color_Meaning\n"))
        transactions.filter { AutoAccountingEngine.isHouseholdTransaction(it) }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })
            .forEach { t ->
            sb.append(csv(t.date)).append(',')
                .append(csv(t.description)).append(',')
                .append(csv(t.party.ifBlank { tr(language, "Nyumbani", "Household") })).append(',')
                .append(num(t.amount)).append(',')
                .append(csv(FormatUtils.localizedMethod(t.method, language))).append(',')
                .append(csv(AutoBucket.HOUSEHOLD_BILL.colorHex)).append(',')
                .append(csv(AutoBucket.HOUSEHOLD_BILL.colorMeaning(language))).append('\n')
        }
        sb.append('\n')

        sb.append(
            tr(
                language,
                "=== SEHEMU YA 6: MIAMALA INAYOSUBIRI (KUINGIA & KULIPA) ===\n",
                "=== SECTION 6: PENDING TRANSACTIONS (INCOMING & OUTGOING) ===\n"
            )
        )
        sb.append(
            tr(
                language,
                "Tarehe_Tarajiwa,Mwelekeo,Maelezo,Mhusika,Jumla_Kiasi,Imepokelewa_Au_Imelipwa,Baki_Inayosubiri,Hali\n",
                "Expected_Date,Direction,Description,Party,Total_Amount,Received_Or_Paid,Remaining_Balance,Status\n"
            )
        )
        pendingTransactions.sortedBy { it.expectedDate }.forEach { p ->
            val isIn = p.type == "income"
            val dir = if (isIn) tr(language, "PESA_KUINGIA", "INCOMING") else tr(language, "PESA_KUTOKA", "OUTGOING")
            val st = when {
                p.isFullyPaid -> if (isIn) tr(language, "Imepokelewa Yote", "Received Full") else tr(language, "Imelipwa Yote", "Paid Full")
                p.isPartiallyPaid -> if (isIn) tr(language, "Imepokelewa Nusu", "Partially Received") else tr(language, "Imelipwa Nusu", "Partially Paid")
                else -> if (isIn) tr(language, "Inasubiri Kuingia", "Awaiting Receipt") else tr(language, "Inasubiri Kulipwa", "Awaiting Payment")
            }
            sb.append(csv(p.expectedDate)).append(',')
                .append(csv(dir)).append(',')
                .append(csv(p.description)).append(',')
                .append(csv(p.party.ifBlank { "-" })).append(',')
                .append(num(p.amount)).append(',')
                .append(num(p.effectivePaidAmount)).append(',')
                .append(num(p.remainingAmount)).append(',')
                .append(csv(st)).append('\n')
        }
        return sb.toString()
    }

    /**
     * Grouped Category Analytical Report CSV (Income by Category & Expenses by Category with share % and budget status).
     */
    fun buildCategoryAnalyticsCsv(
        transactions: List<TransactionEntity>,
        categories: List<TransactionCategoryEntity>,
        period: PeriodFilter,
        currency: String,
        language: AppLanguage,
        selectedPastMonthKey: String? = null
    ): String {
        val report = CategoryAnalyticsEngine.analyze(transactions, categories, period, selectedPastMonthKey)
        val sb = StringBuilder(UTF8_BOM)
        val periodLabel = FormatUtils.periodDisplayLabel(period, language, selectedPastMonthKey)

        sb.append(csv(tr(language, "RIPOTI YA UCHAMBUZI WA MAKUNDI", "CATEGORY ANALYTICAL REPORT"))).append(',')
        sb.append(csv(periodLabel)).append(',')
        sb.append(csv(currency)).append('\n')
        sb.append(
            listOf(
                tr(language, "Aina", "Type"),
                tr(language, "Kundi", "Category"),
                tr(language, "Idadi ya Miamala", "Transactions"),
                tr(language, "Jumla", "Total Amount"),
                tr(language, "Asilimia (%)", "Share (%)"),
                tr(language, "Bajeti ya Mwezi", "Monthly Budget"),
                tr(language, "Hali ya Bajeti", "Budget Status")
            ).joinToString(",") { csv(it) }
        ).append('\n')

        report.incomeBreakdown.forEach { item ->
            sb.append(
                listOf(
                    csv(tr(language, "Mapato", "Income")),
                    csv(FormatUtils.localizedCategory(item.categoryName, language)),
                    item.transactionCount.toString(),
                    num(item.totalAmount),
                    String.format(Locale.US, "%.1f%%", item.sharePercent),
                    num(item.monthlyBudget),
                    csv(if (item.monthlyBudget > 0.0) String.format(Locale.US, "%.0f%%", item.budgetRatio * 100f) else "-")
                ).joinToString(",")
            ).append('\n')
        }

        report.expenseBreakdown.forEach { item ->
            val budgetStatus = when {
                item.monthlyBudget <= 0.0 -> "-"
                item.isOverBudget -> tr(language, "IMEZIDI BAJETI", "OVER BUDGET")
                else -> String.format(Locale.US, "%.0f%%", item.budgetRatio * 100f)
            }
            sb.append(
                listOf(
                    csv(tr(language, "Matumizi", "Expense")),
                    csv(FormatUtils.localizedCategory(item.categoryName, language)),
                    item.transactionCount.toString(),
                    num(item.totalAmount),
                    String.format(Locale.US, "%.1f%%", item.sharePercent),
                    num(item.monthlyBudget),
                    csv(budgetStatus)
                ).joinToString(",")
            ).append('\n')
        }

        sb.append('\n')
        sb.append(listOf(csv(tr(language, "JUMLA YA MAPATO", "TOTAL INCOME")), csv(""), "", num(report.totalIncome), csv("100.0%"), "", "").joinToString(",")).append('\n')
        sb.append(listOf(csv(tr(language, "JUMLA YA MATUMIZI", "TOTAL EXPENSES")), csv(""), "", num(report.totalExpense), csv("100.0%"), "", "").joinToString(",")).append('\n')
        sb.append(listOf(csv(tr(language, "SALIO HALISI", "NET RESULT")), csv(""), "", num(report.netResult), csv(""), "", "").joinToString(",")).append('\n')
        return sb.toString()
    }

    // --- Helpers ---

    private data class XmlCell(
        val value: Any,
        val styleId: String
    )

    private fun xmlRow(sb: StringBuilder, cells: List<XmlCell>) {
        sb.append("   <Row>\n")
        cells.forEach { cell ->
            if (cell.value is Number) {
                val formatted = String.format(Locale.US, "%.2f", cell.value.toDouble())
                sb.append("""    <Cell ss:StyleID="${cell.styleId}"><Data ss:Type="Number">$formatted</Data></Cell>""").append('\n')
            } else {
                sb.append("""    <Cell ss:StyleID="${cell.styleId}"><Data ss:Type="String">${escapeXml(cell.value.toString())}</Data></Cell>""").append('\n')
            }
        }
        sb.append("   </Row>\n")
    }

    private fun escapeXml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun csv(raw: String): String = "\"${raw.replace("\"", "\"\"")}\""

    private fun num(value: Double): String = String.format(Locale.US, "%.2f", value)
}
