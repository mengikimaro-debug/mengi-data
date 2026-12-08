package tz.mengidata.app.data.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.FinancialMathEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.security.CopyrightVault
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Top category insight extracted for the Statement Summary section.
 */
data class StatementCategoryHighlight(
    val categoryName: String,
    val isIncome: Boolean,
    val amount: Double,
    val count: Int
)

/**
 * Pure deterministic analytics snapshot powering the bespoke Private-Bank
 * Executive Financial Statement PDF. Kept pure-Kotlin for fast JVM unit testing.
 */
data class StatementAnalyticsSnapshot(
    val periodTransactions: List<TransactionEntity>,
    val incomeTotal: Double,
    val personalExpenseTotal: Double,
    val householdTotal: Double,
    val savingsTotal: Double,
    val totalOutflow: Double,
    val totalFlowVolume: Double,
    val netBalance: Double,
    val netMarginPercent: Double?,
    val incomeCount: Int,
    val personalCount: Int,
    val householdCount: Int,
    val savingsCount: Int,
    val incomeFlowSharePct: Int,
    val personalFlowSharePct: Int,
    val householdFlowSharePct: Int,
    val savingsFlowSharePct: Int,
    val unpaidBillsAmount: Double,
    val unpaidBillsCount: Int,
    val receivablesAmount: Double,
    val openInvoicesCount: Int,
    val totalSavingsVault: Double,
    val savingsGoalsCount: Int,
    val averageGoalCompletionPct: Int,
    val topCategories: List<StatementCategoryHighlight>,
    val pendingIncomingReceived: Double = 0.0,
    val pendingIncomingRemaining: Double = 0.0,
    val pendingIncomingCount: Int = 0,
    val pendingOutgoingPaid: Double = 0.0,
    val pendingOutgoingRemaining: Double = 0.0,
    val pendingOutgoingCount: Int = 0,
    val pendingIncomingEntries: List<PendingTransactionEntity> = emptyList(),
    val pendingOutgoingEntries: List<PendingTransactionEntity> = emptyList(),
    val unpaidBillsList: List<BillEntity> = emptyList(),
    val openInvoicesList: List<InvoiceWithItems> = emptyList(),
    val linkedPendingByTxnId: Map<String, PendingTransactionEntity> = emptyMap(),
    val highBillThreshold: Double = 100_000.0,
    val highBillIds: Set<String> = emptySet()
)

/**
 * Generates a Private-Bank / Executive Ledger Financial Statement PDF:
 * - Clean Editorial Masthead & Dossier Metadata at the TOP (strictly NO money totals at top)
 * - Itemized Chronological / Period Ledger Table in the BODY
 * - Complete Financial Totals ("Jumla"), 4-Bucket Breakdown, Grand Closing Net Monolith,
 *   Cashflow Proportion Bar, Obligations Vault & Verified Signatory Seal at the BOTTOM.
 * Zero-Green Matte palette strictly enforced across every surface, indicator, and accent.
 */
object FinancialStatementPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val SPINE_WIDTH = 10f
    private const val SPINE_TRIM = 2.2f
    private const val MARGIN_LEFT = 34f
    private const val MARGIN_RIGHT = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT
    private const val CONTENT_RIGHT = PAGE_WIDTH - MARGIN_RIGHT

    // Architectural Paper & Obsidian Palette (Zero-Green, Matte, Non-Glare)
    private class StatementPalette {
        val paperAlabaster = Color.parseColor("#F7F5F0")
        val cardIvory = Color.parseColor("#FFFFFF")
        val stoneWarm = Color.parseColor("#EFECE4")
        val stoneMuted = Color.parseColor("#EAE5DA")
        val ivoryTint = Color.parseColor("#FAF8F4")

        val obsidian = Color.parseColor("#141D28")
        val obsidianMid = Color.parseColor("#212E3F")
        val obsidianLine = Color.parseColor("#2B3B4F")
        val inkPrimary = Color.parseColor("#141D28")
        val inkSecondary = Color.parseColor("#495666")
        val inkMuted = Color.parseColor("#75808E")

        val borderWarm = Color.parseColor("#DCD6CA")
        val hairlineWarm = Color.parseColor("#E6E1D7")
        val borderStone = Color.parseColor("#CFC5B4")

        val bronze = Color.parseColor("#B68E5D")
        val bronzeLight = Color.parseColor("#DFC7A2")
        val bronzeSoft = Color.parseColor("#F4EDE1")

        // Semantic Bucket Palette (Zero Green) + Horizontal Row Fill Backgrounds
        val income = Color.parseColor("#24476E")
        val incomeSoft = Color.parseColor("#D3E1F0")
        val incomeRowBg = Color.parseColor("#E8F0F8")

        val highBill = Color.parseColor("#5B4378")
        val highBillSoft = Color.parseColor("#DFD6EE")
        val highBillRowBg = Color.parseColor("#EDE7F6")

        val bill = Color.parseColor("#7D5D3B")
        val billSoft = Color.parseColor("#EADECB")
        val billRowBg = Color.parseColor("#F6EFE3")

        val household = Color.parseColor("#355C69")
        val householdSoft = Color.parseColor("#D4E5EA")
        val householdRowBg = Color.parseColor("#E5F1F4")

        val savings = Color.parseColor("#4E446B")
        val savingsSoft = Color.parseColor("#DDD7EC")
        val savingsRowBg = Color.parseColor("#ECE9F5")

        val personal = Color.parseColor("#8A4436")
        val personalSoft = Color.parseColor("#F2DDD7")
        val personalRowBg = Color.parseColor("#FAECE8")

        val monoLabelMuted = Color.parseColor("#9BA8B8")
        val surplusBg = Color.parseColor("#243A52")
        val surplusText = Color.parseColor("#C7D9EC")
        val deficitBg = Color.parseColor("#4F2D32")
        val deficitText = Color.parseColor("#EED0D0")
        val vaultHeaderInk = Color.parseColor("#73532C")
        val sealHeaderInk = Color.parseColor("#7A592F")
    }

    fun computeSnapshot(
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        invoices: List<InvoiceWithItems>,
        savingsGoals: List<SavingsGoalEntity>,
        period: PeriodFilter,
        pendingTransactions: List<PendingTransactionEntity> = emptyList(),
        selectedPastMonthKey: String? = null
    ): StatementAnalyticsSnapshot {
        val periodTxns = transactions
            .filter {
                !AutoAccountingEngine.isWalletTransfer(it) &&
                    !AutoAccountingEngine.isWalletBalanceSync(it) &&
                    FormatUtils.isDateInPeriod(it.date, period, selectedPastMonthKey)
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })

        val incomeTxns = periodTxns.filter { it.isIncome }
        val householdTxns = periodTxns.filter { !it.isIncome && AutoAccountingEngine.isHouseholdTransaction(it) }
        val savingsTxns = periodTxns.filter {
            !it.isIncome && !AutoAccountingEngine.isHouseholdTransaction(it) && AutoAccountingEngine.isSavingsTransaction(it)
        }
        val personalTxns = periodTxns.filter {
            !it.isIncome && !AutoAccountingEngine.isHouseholdTransaction(it) && !AutoAccountingEngine.isSavingsTransaction(it)
        }

        val incomeTotal = FinancialMathEngine.sumMoneyOf(incomeTxns) { it.amount }
        val personalTotal = FinancialMathEngine.sumMoneyOf(personalTxns) { it.amount }
        val householdTotal = FinancialMathEngine.sumMoneyOf(householdTxns) { it.amount }
        val savingsTotal = FinancialMathEngine.sumMoneyOf(savingsTxns) { it.amount }
        val totalOutflow = FinancialMathEngine.addAllMoney(personalTotal, householdTotal, savingsTotal)
        val totalFlowVolume = FinancialMathEngine.addMoney(incomeTotal, totalOutflow)
        val netBalance = FinancialMathEngine.subtractMoney(incomeTotal, totalOutflow)
        val marginPct = if (incomeTotal > 0.005) {
            FinancialMathEngine.percentageOf(netBalance, incomeTotal)
        } else null

        fun sharePct(part: Double): Int {
            if (totalFlowVolume <= 0.005 || part <= 0.0 || !part.isFinite()) return 0
            val ratio = FinancialMathEngine.percentageOf(part, totalFlowVolume, clamp0To100 = true)
            return if (ratio.isFinite()) ratio.roundToInt().coerceIn(0, 100) else 0
        }

        val unpaidBills = bills.filter { !it.paid }
        val openInvoices = invoices.filter { !it.isDraft && FinancialMathEngine.safeMoney(it.balance) > 0.005 }
        val totalVault = FinancialMathEngine.sumMoneyOf(savingsGoals) { it.currentAmount }
        val avgCompletion = if (savingsGoals.isEmpty()) {
            0
        } else {
            val avg = savingsGoals.map {
                val r = it.progressRatio.toDouble()
                if (r.isFinite()) r.coerceIn(0.0, 1.0) else 0.0
            }.average() * 100.0
            if (avg.isFinite()) avg.roundToInt().coerceIn(0, 100) else 0
        }

        val topCats = periodTxns
            .groupBy { it.isIncome to it.category.trim().ifBlank { "Mengineyo" } }
            .map { (key, list) ->
                StatementCategoryHighlight(
                    categoryName = key.second,
                    isIncome = key.first,
                    amount = FinancialMathEngine.sumMoneyOf(list) { it.amount },
                    count = list.size
                )
            }
            .sortedByDescending { it.amount }
            .take(3)

        val pendingIn = pendingTransactions
            .filter { it.isIncome }
            .sortedWith(compareBy<PendingTransactionEntity> { it.isFullyPaid }.thenBy { it.expectedDate })
        val pendingOut = pendingTransactions
            .filter { !it.isIncome }
            .sortedWith(compareBy<PendingTransactionEntity> { it.isFullyPaid }.thenBy { it.expectedDate })
        val pendingInReceived = FinancialMathEngine.sumMoneyOf(pendingIn) { it.effectivePaidAmount }
        val pendingInRemaining = FinancialMathEngine.sumMoneyOf(pendingIn.filter { !it.isFullyPaid }) { it.remainingAmount }
        val pendingInOpenCount = pendingIn.count { !it.isFullyPaid }
        val pendingOutPaid = FinancialMathEngine.sumMoneyOf(pendingOut) { it.effectivePaidAmount }
        val pendingOutRemaining = FinancialMathEngine.sumMoneyOf(pendingOut.filter { !it.isFullyPaid }) { it.remainingAmount }
        val pendingOutOpenCount = pendingOut.count { !it.isFullyPaid }

        val linkedMap = buildMap<String, PendingTransactionEntity> {
            pendingTransactions.forEach { p ->
                val lId = p.linkedTxnId?.trim().orEmpty()
                if (lId.isNotEmpty()) put(lId, p)
                put(p.id, p)
            }
        }

        val nonHouseholdBills = bills.filter { !AutoAccountingEngine.isHouseholdBill(it) }
        val avgBillAmt = if (nonHouseholdBills.isNotEmpty()) {
            FinancialMathEngine.divideMoney(
                FinancialMathEngine.sumMoneyOf(nonHouseholdBills) { it.amount },
                nonHouseholdBills.size.toDouble()
            )
        } else 0.0
        val highBillThreshold = max(100_000.0, FinancialMathEngine.multiplyMoney(avgBillAmt, 1.25))
        val highBillIds = buildSet<String> {
            nonHouseholdBills.forEach { b ->
                if (FinancialMathEngine.safeMoney(b.amount) >= highBillThreshold) {
                    add(b.id)
                    val lTxn = b.linkedTxnId?.trim().orEmpty()
                    if (lTxn.isNotEmpty()) add(lTxn)
                }
            }
            periodTxns.forEach { t ->
                val b = AutoAccountingEngine.classifyTransaction(t)
                if (!t.isIncome && (b == AutoBucket.BILL || b == AutoBucket.HIGH_BILL_TODAY || t.source == "bill") && FinancialMathEngine.safeMoney(t.amount) >= highBillThreshold) {
                    add(t.id)
                }
            }
        }

        return StatementAnalyticsSnapshot(
            periodTransactions = periodTxns,
            incomeTotal = incomeTotal,
            personalExpenseTotal = personalTotal,
            householdTotal = householdTotal,
            savingsTotal = savingsTotal,
            totalOutflow = totalOutflow,
            totalFlowVolume = totalFlowVolume,
            netBalance = netBalance,
            netMarginPercent = marginPct,
            incomeCount = incomeTxns.size,
            personalCount = personalTxns.size,
            householdCount = householdTxns.size,
            savingsCount = savingsTxns.size,
            incomeFlowSharePct = sharePct(incomeTotal),
            personalFlowSharePct = sharePct(personalTotal),
            householdFlowSharePct = sharePct(householdTotal),
            savingsFlowSharePct = sharePct(savingsTotal),
            unpaidBillsAmount = FinancialMathEngine.sumMoneyOf(unpaidBills) { it.amount },
            unpaidBillsCount = unpaidBills.size,
            receivablesAmount = FinancialMathEngine.sumMoneyOf(openInvoices) { it.balance },
            openInvoicesCount = openInvoices.size,
            totalSavingsVault = totalVault,
            savingsGoalsCount = savingsGoals.size,
            averageGoalCompletionPct = avgCompletion,
            topCategories = topCats,
            pendingIncomingReceived = pendingInReceived,
            pendingIncomingRemaining = pendingInRemaining,
            pendingIncomingCount = pendingInOpenCount,
            pendingOutgoingPaid = pendingOutPaid,
            pendingOutgoingRemaining = pendingOutRemaining,
            pendingOutgoingCount = pendingOutOpenCount,
            pendingIncomingEntries = pendingIn,
            pendingOutgoingEntries = pendingOut,
            unpaidBillsList = unpaidBills.sortedBy { it.dueDate },
            openInvoicesList = openInvoices.sortedBy { it.invoice.dueDate },
            linkedPendingByTxnId = linkedMap,
            highBillThreshold = highBillThreshold,
            highBillIds = highBillIds
        )
    }

    fun generateStatementPdfBytes(
        settings: BusinessSettingsEntity,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        invoices: List<InvoiceWithItems>,
        savingsGoals: List<SavingsGoalEntity>,
        period: PeriodFilter,
        language: AppLanguage,
        pendingTransactions: List<PendingTransactionEntity> = emptyList(),
        selectedPastMonthKey: String? = null,
        pageFormat: PdfPageFormat = PdfPageFormat.A4_STANDARD
    ): ByteArray {
        val pal = StatementPalette()
        val doc = AdaptivePdfDocumentSession(
            requestedFormat = pageFormat,
            baseWidth = PAGE_WIDTH,
            baseHeight = PAGE_HEIGHT,
            defaultBgColor = pal.paperAlabaster
        )
        try {
            val currency = settings.currency.ifBlank { "TZS" }
            val today = FormatUtils.todayIso()
            val businessName = settings.businessName.ifBlank { "VaultLedger" }
            val periodLabel = FormatUtils.periodDisplayLabel(period, language, selectedPastMonthKey)
            val snapshot = computeSnapshot(
                transactions = transactions,
                bills = bills,
                invoices = invoices,
                savingsGoals = savingsGoals,
                period = period,
                pendingTransactions = pendingTransactions,
                selectedPastMonthKey = selectedPastMonthKey
            )
            val statementRef = "VL-${today.replace("-", "")}-${period.name.take(3)}"

            // Core Vector Paints
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val warmBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
                color = pal.borderWarm
            }
            val stoneBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
                color = pal.borderStone
            }
            val bronzeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
                color = pal.bronze
            }
            val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.hairlineWarm
                strokeWidth = 0.8f
            }

            // Editorial Typography Paints
            val heroSerifTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkPrimary
                textSize = 24f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val trackedEyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkSecondary
                textSize = 7.4f
                letterSpacing = 0.14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val businessPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkPrimary
                textSize = 11.4f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkPrimary
                textSize = 9.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkSecondary
                textSize = 8.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkMuted
                textSize = 7.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val rightBoldPaint = Paint(bodyBoldPaint).apply {
                textAlign = Paint.Align.RIGHT
            }

            var pageNumber = 1
            var canvas = doc.startAdaptivePage(pageNumber, pal.paperAlabaster)

            fun drawPaperAndArchitecturalSpine(c: Canvas) {
                fillPaint.color = pal.paperAlabaster
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), fillPaint)

                // Subtle geometric architectural corner arcs
                val wmRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = pal.bronze
                    alpha = 20
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f
                }
                c.drawCircle(PAGE_WIDTH - 24f, 16f, 64f, wmRing)
                c.drawCircle(PAGE_WIDTH - 24f, 16f, 92f, wmRing)

                // Full-height Obsidian-Indigo + Champagne Bronze left binding spine
                fillPaint.color = pal.obsidian
                c.drawRect(0f, 0f, SPINE_WIDTH, PAGE_HEIGHT.toFloat(), fillPaint)
                fillPaint.color = pal.bronze
                c.drawRect(SPINE_WIDTH, 0f, SPINE_WIDTH + SPINE_TRIM, PAGE_HEIGHT.toFloat(), fillPaint)
            }

            fun drawSoftElevation(c: Canvas, rect: RectF, radius: Float) {
                val shadow1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(12, 20, 29, 40) }
                val shadow2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(6, 20, 29, 40) }
                c.drawRoundRect(
                    RectF(rect.left + 0.8f, rect.top + 2.4f, rect.right + 0.8f, rect.bottom + 3.6f),
                    radius + 1f,
                    radius + 1f,
                    shadow2
                )
                c.drawRoundRect(
                    RectF(rect.left + 0.4f, rect.top + 1.1f, rect.right + 0.4f, rect.bottom + 1.9f),
                    radius,
                    radius,
                    shadow1
                )
            }

            fun drawFooter(c: Canvas, pNum: Int) {
                val ruleY = PAGE_HEIGHT - 40f
                fillPaint.color = pal.borderWarm
                c.drawRect(MARGIN_LEFT, ruleY, CONTENT_RIGHT, ruleY + 0.8f, fillPaint)
                fillPaint.color = pal.bronze
                c.drawRect(MARGIN_LEFT, ruleY - 0.5f, MARGIN_LEFT + 44f, ruleY + 1.4f, fillPaint)

                val footerLeft = "$businessName  ·  ${CopyrightVault.pdfFooterBrand(language)}"
                c.drawText(
                    truncateText(footerLeft, CONTENT_WIDTH - 88f, smallMutedPaint),
                    MARGIN_LEFT,
                    PAGE_HEIGHT - 22f,
                    smallMutedPaint
                )

                val folioLabel = "${tr(language, "FOLIO", "FOLIO")} ${String.format(Locale.US, "%02d", pNum)}"
                val folioTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = pal.cardIvory
                    textSize = 7.4f
                    letterSpacing = 0.08f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val folioW = max(56f, folioTextPaint.measureText(folioLabel) + 18f)
                val folioRect = RectF(CONTENT_RIGHT - folioW, PAGE_HEIGHT - 32f, CONTENT_RIGHT, PAGE_HEIGHT - 16f)
                fillPaint.color = pal.obsidian
                c.drawRoundRect(folioRect, 4f, 4f, fillPaint)
                c.drawText(folioLabel, folioRect.centerX(), folioRect.centerY() + 2.6f, folioTextPaint)
            }

            fun drawLedgerColumnHeaders(c: Canvas, yTop: Float): Float {
                val headerRect = RectF(MARGIN_LEFT, yTop, CONTENT_RIGHT, yTop + 26f)
                val topRounded = Path().apply {
                    addRoundRect(headerRect, floatArrayOf(8f, 8f, 8f, 8f, 0f, 0f, 0f, 0f), Path.Direction.CW)
                }
                fillPaint.color = pal.stoneMuted
                c.drawPath(topRounded, fillPaint)
                // Architectural Obsidian bottom baseline + Bronze notch
                fillPaint.color = pal.obsidian
                c.drawRect(MARGIN_LEFT, yTop + 24.3f, CONTENT_RIGHT, yTop + 26f, fillPaint)
                fillPaint.color = pal.bronze
                c.drawRect(MARGIN_LEFT, yTop + 23.8f, MARGIN_LEFT + 54f, yTop + 26.2f, fillPaint)

                val th = Paint(trackedEyebrowPaint).apply {
                    color = pal.inkPrimary
                    textSize = 7.3f
                    letterSpacing = 0.09f
                }
                val thRight = Paint(th).apply { textAlign = Paint.Align.RIGHT }
                val textY = yTop + 16.4f
                c.drawText(tr(language, "TAREHE", "DATE"), MARGIN_LEFT + 12f, textY, th)
                c.drawText(tr(language, "MAELEZO & MHUSIKA", "ENTRY & COUNTERPARTY"), MARGIN_LEFT + 88f, textY, th)
                c.drawText(tr(language, "AINA · NJIA", "BUCKET · METHOD"), MARGIN_LEFT + 314f, textY, th)
                c.drawText(tr(language, "KIASI ($currency)", "AMOUNT ($currency)"), CONTENT_RIGHT - 12f, textY, thRight)
                return yTop + 26f
            }

            fun startNewPageWithMasthead(subtitle: String, withLedgerHeaders: Boolean): Float {
                drawFooter(canvas, pageNumber)
                doc.finishCurrentPage(language)
                pageNumber++
                canvas = doc.startAdaptivePage(pageNumber, pal.paperAlabaster)
                drawPaperAndArchitecturalSpine(canvas)

                val runTitle = Paint(heroSerifTitlePaint).apply { textSize = 13.5f }
                val runMeta = Paint(trackedEyebrowPaint).apply {
                    color = pal.bronze
                    textSize = 7.5f
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(subtitle, MARGIN_LEFT, 32f, runTitle)
                canvas.drawText(
                    "${businessName.uppercase(Locale.ROOT)}  ·  $periodLabel",
                    CONTENT_RIGHT,
                    31f,
                    runMeta
                )
                fillPaint.color = pal.bronze
                canvas.drawRect(MARGIN_LEFT, 40f, MARGIN_LEFT + 44f, 41.8f, fillPaint)
                fillPaint.color = pal.borderWarm
                canvas.drawRect(MARGIN_LEFT + 48f, 40.5f, CONTENT_RIGHT, 41.3f, fillPaint)

                return if (withLedgerHeaders) drawLedgerColumnHeaders(canvas, 54f) else 56f
            }

            // ==================== PAGE 1 CANVAS & SPINE ====================
            drawPaperAndArchitecturalSpine(canvas)

            // ==================== 1. CLEAN EXECUTIVE LETTERHEAD (NO TOTALS AT TOP!) ====================
            val mastTop = 26f
            val leftMastW = CONTENT_WIDTH * 0.58f
            val metaLeft = MARGIN_LEFT + leftMastW + 14f
            val metaW = CONTENT_RIGHT - metaLeft

            // Left Masthead: Executive Eyebrow + Serif Title + Bronze Rule + Business Identity
            val eyebrowText = "${tr(language, "TAARIFA RASMI YA FEDHA", "STATEMENT OF ACCOUNT")}  ·  ${period.name}"
            val eyebrowBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.bronzeLight
                textSize = 6.9f
                letterSpacing = 0.13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val ebW = eyebrowBadgePaint.measureText(eyebrowText) + 18f
            val ebRect = RectF(MARGIN_LEFT, mastTop, MARGIN_LEFT + ebW, mastTop + 16f)
            fillPaint.color = pal.obsidian
            canvas.drawRoundRect(ebRect, 4f, 4f, fillPaint)
            canvas.drawText(eyebrowText, ebRect.left + 9f, ebRect.centerY() + 2.4f, eyebrowBadgePaint)

            val heroTitle = tr(language, "Taarifa ya Fedha", "Financial Statement")
            canvas.drawText(heroTitle, MARGIN_LEFT, mastTop + 44f, heroSerifTitlePaint)
            fillPaint.color = pal.bronze
            canvas.drawRoundRect(
                RectF(MARGIN_LEFT, mastTop + 50f, MARGIN_LEFT + 58f, mastTop + 52.6f),
                1.3f,
                1.3f,
                fillPaint
            )

            canvas.drawText(truncateText(businessName, leftMastW, businessPaint), MARGIN_LEFT, mastTop + 72f, businessPaint)

            val identityLine1 = buildList {
                if (settings.ownerName.isNotBlank()) add(settings.ownerName.trim())
                if (settings.phone.isNotBlank()) add(settings.phone.trim())
            }.joinToString("  ·  ")
            if (identityLine1.isNotBlank()) {
                canvas.drawText(truncateText(identityLine1, leftMastW, mutedPaint), MARGIN_LEFT, mastTop + 86f, mutedPaint)
            }

            val identityLine2 = buildList {
                if (settings.email.isNotBlank()) add(settings.email.trim())
                if (settings.tin.isNotBlank()) add("TIN ${settings.tin.trim()}")
                if (settings.address.isNotBlank()) add(settings.address.trim())
            }.joinToString("  ·  ")
            if (identityLine2.isNotBlank()) {
                canvas.drawText(truncateText(identityLine2, leftMastW, smallMutedPaint), MARGIN_LEFT, mastTop + 99f, smallMutedPaint)
            }

            // Right Masthead: Clean Ivory Dossier Metadata Card (Strictly Non-Monetary!)
            val metaCardH = 104f
            val metaRect = RectF(metaLeft, mastTop, CONTENT_RIGHT, mastTop + metaCardH)
            drawSoftElevation(canvas, metaRect, 10f)
            fillPaint.color = pal.cardIvory
            canvas.drawRoundRect(metaRect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(metaRect, 10f, 10f, warmBorderPaint)

            canvas.save()
            canvas.clipRect(metaRect)
            fillPaint.color = pal.obsidian
            canvas.drawRect(metaRect.left, metaRect.top, metaRect.right, metaRect.top + 3.2f, fillPaint)
            fillPaint.color = pal.bronze
            canvas.drawRect(metaRect.left, metaRect.top, metaRect.left + metaW * 0.45f, metaRect.top + 3.2f, fillPaint)
            canvas.restore()

            val metaHdrP = Paint(trackedEyebrowPaint).apply {
                color = pal.bronze
                textSize = 6.8f
                letterSpacing = 0.11f
            }
            canvas.drawText(
                tr(language, "TAARIFA ZA JALADA", "DOCUMENT DOSSIER"),
                metaRect.left + 13f,
                metaRect.top + 18f,
                metaHdrP
            )

            val metaLblP = Paint(smallMutedPaint).apply {
                color = pal.inkMuted
                textSize = 7.4f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val metaValP = Paint(bodyBoldPaint).apply {
                color = pal.inkPrimary
                textSize = 8.1f
                textAlign = Paint.Align.RIGHT
            }
            val metaRows = listOf(
                tr(language, "Kipindi", "Period") to periodLabel,
                tr(language, "Imetolewa", "Issued") to today,
                tr(language, "Sarafu", "Currency") to currency,
                tr(language, "Miamala", "Entries") to "${snapshot.periodTransactions.size}",
                tr(language, "Kumbukumbu", "Ref No.") to statementRef
            )
            metaRows.forEachIndexed { idx, (lbl, valStr) ->
                val ry = metaRect.top + 33f + idx * 14.5f
                canvas.drawText(lbl, metaRect.left + 13f, ry, metaLblP)
                canvas.drawText(truncateText(valStr, metaW - 78f, metaValP), metaRect.right - 13f, ry, metaValP)
                if (idx < metaRows.lastIndex) {
                    canvas.drawLine(metaRect.left + 13f, ry + 3.8f, metaRect.right - 13f, ry + 3.8f, hairlinePaint)
                }
            }

            // Subtle Architectural Masthead Rule
            var y = mastTop + metaCardH + 14f
            fillPaint.color = pal.obsidian
            canvas.drawRect(MARGIN_LEFT, y, MARGIN_LEFT + 54f, y + 1.8f, fillPaint)
            fillPaint.color = pal.bronze
            canvas.drawRect(MARGIN_LEFT + 54f, y, MARGIN_LEFT + 104f, y + 1.8f, fillPaint)
            fillPaint.color = pal.borderWarm
            canvas.drawRect(MARGIN_LEFT + 104f, y + 0.5f, CONTENT_RIGHT, y + 1.3f, fillPaint)
            y += 16f

            // ==================== 2. ITEMIZED TRANSACTION LEDGER (BODY FIRST) ====================
            canvas.drawText(
                tr(language, "DAFTARI LA MIAMALA KWA KIPINDI", "ITEMIZED TRANSACTION LEDGER"),
                MARGIN_LEFT,
                y,
                trackedEyebrowPaint
            )
            val countRightP = Paint(smallMutedPaint).apply {
                textAlign = Paint.Align.RIGHT
                color = pal.inkSecondary
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(
                "${snapshot.periodTransactions.size} ${tr(language, "miamala iliyohakikiwa", "verified entries")}",
                CONTENT_RIGHT,
                y,
                countRightP
            )
            y += 6f

            // Horizontal Row Color Key Strip (Mwongozo wa Rangi za Kila Mstari)
            val legendChips = listOf(
                Triple(tr(language, "Mapato (Income)", "Income"), pal.incomeRowBg, pal.income),
                Triple(tr(language, "Bili Kubwa (High Bill)", "High Bill"), pal.highBillRowBg, pal.highBill),
                Triple(tr(language, "Bili (Bill)", "Bill"), pal.billRowBg, pal.bill),
                Triple(tr(language, "Bili Nyumbani", "Household"), pal.householdRowBg, pal.household),
                Triple(tr(language, "Akiba", "Savings"), pal.savingsRowBg, pal.savings),
                Triple(tr(language, "Matumizi", "Expense"), pal.personalRowBg, pal.personal)
            )
            var legX = MARGIN_LEFT
            val legChipH = 14f
            val legTxtP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 6.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            legendChips.forEach { (lbl, bgCol, dotCol) ->
                val chipW = legTxtP.measureText(lbl) + 18f
                val chipRect = RectF(legX, y, (legX + chipW).coerceAtMost(CONTENT_RIGHT), y + legChipH)
                fillPaint.color = bgCol
                canvas.drawRoundRect(chipRect, 4f, 4f, fillPaint)
                val chipBorderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.6f
                    color = dotCol
                    alpha = 90
                }
                canvas.drawRoundRect(chipRect, 4f, 4f, chipBorderP)
                fillPaint.color = dotCol
                canvas.drawCircle(chipRect.left + 6f, chipRect.centerY(), 2.3f, fillPaint)
                legTxtP.color = dotCol
                canvas.drawText(lbl, chipRect.left + 11f, chipRect.centerY() + 2.2f, legTxtP)
                legX = chipRect.right + 5f
            }
            y += legChipH + 6f

            var tableBlockTop = y
            y = drawLedgerColumnHeaders(canvas, y)

            if (snapshot.periodTransactions.isEmpty()) {
                val emptyRect = RectF(MARGIN_LEFT, y, CONTENT_RIGHT, y + 48f)
                val emptyPath = Path().apply {
                    addRoundRect(emptyRect, floatArrayOf(0f, 0f, 0f, 0f, 8f, 8f, 8f, 8f), Path.Direction.CW)
                }
                fillPaint.color = pal.cardIvory
                canvas.drawPath(emptyPath, fillPaint)
                canvas.drawRoundRect(RectF(MARGIN_LEFT, tableBlockTop, CONTENT_RIGHT, emptyRect.bottom), 8f, 8f, warmBorderPaint)
                canvas.drawText(
                    tr(language, "Hakuna miamala iliyorekodiwa katika kipindi hiki.", "No transactions recorded during this period."),
                    MARGIN_LEFT + 14f,
                    y + 27f,
                    mutedPaint
                )
                y = emptyRect.bottom + 18f
            } else {
                val rowH = 34f
                snapshot.periodTransactions.forEachIndexed { idx, txn ->
                    if (y + rowH > PAGE_HEIGHT - 56f) {
                        canvas.drawRoundRect(RectF(MARGIN_LEFT, tableBlockTop, CONTENT_RIGHT, y), 8f, 8f, warmBorderPaint)
                        y = startNewPageWithMasthead(
                            subtitle = tr(language, "Taarifa ya Fedha", "Financial Statement"),
                            withLedgerHeaders = true
                        )
                        tableBlockTop = y - 26f
                    }

                    val rawBucket = AutoAccountingEngine.classifyTransaction(txn)
                    val isHighBillRow = !txn.isIncome && (
                        txn.id in snapshot.highBillIds ||
                            (txn.linkedId != null && txn.linkedId in snapshot.highBillIds) ||
                            rawBucket == AutoBucket.HIGH_BILL_TODAY ||
                            ((rawBucket == AutoBucket.BILL || txn.source == "bill") && txn.amount >= snapshot.highBillThreshold)
                        )
                    val effectiveBucket = if (isHighBillRow) AutoBucket.HIGH_BILL_TODAY else rawBucket

                    data class RowColorTheme(val accent: Int, val pillBg: Int, val rowHorizontalBg: Int)
                    val rowTheme = when {
                        txn.isIncome -> RowColorTheme(pal.income, pal.incomeSoft, pal.incomeRowBg)
                        isHighBillRow -> RowColorTheme(pal.highBill, pal.highBillSoft, pal.highBillRowBg)
                        effectiveBucket == AutoBucket.HOUSEHOLD_BILL -> RowColorTheme(pal.household, pal.householdSoft, pal.householdRowBg)
                        effectiveBucket == AutoBucket.SAVINGS -> RowColorTheme(pal.savings, pal.savingsSoft, pal.savingsRowBg)
                        effectiveBucket == AutoBucket.BILL || txn.source == "bill" -> RowColorTheme(pal.bill, pal.billSoft, pal.billRowBg)
                        else -> RowColorTheme(pal.personal, pal.personalSoft, pal.personalRowBg)
                    }
                    val accentColor = rowTheme.accent
                    val softBg = rowTheme.pillBg

                    val isLastRow = idx == snapshot.periodTransactions.lastIndex
                    val rowRect = RectF(MARGIN_LEFT, y, CONTENT_RIGHT, y + rowH)
                    // Full-width horizontal background color for this line based on its bucket (Income, High Bill, Bill, Household, Savings, Expense)
                    fillPaint.color = rowTheme.rowHorizontalBg
                    if (isLastRow) {
                        val lastPath = Path().apply {
                            addRoundRect(rowRect, floatArrayOf(0f, 0f, 0f, 0f, 8f, 8f, 8f, 8f), Path.Direction.CW)
                        }
                        canvas.drawPath(lastPath, fillPaint)
                    } else {
                        canvas.drawRect(rowRect, fillPaint)
                    }
                    // Left edge vertical accent stripe on the horizontal colored line
                    fillPaint.color = accentColor
                    canvas.drawRect(MARGIN_LEFT, y + 1.5f, MARGIN_LEFT + 3.6f, y + rowH - 1.5f, fillPaint)

                    // Bucket color indicator dot + Date
                    fillPaint.color = accentColor
                    canvas.drawCircle(MARGIN_LEFT + 14f, y + 13.5f, 3.0f, fillPaint)
                    val dateP = Paint(smallMutedPaint).apply {
                        color = pal.inkSecondary
                        textSize = 8.0f
                    }
                    canvas.drawText(txn.date.take(10), MARGIN_LEFT + 22f, y + 16f, dateP)

                    // Entry Title + Sub-caption (Party · Category · Auto Payment Status)
                    val descMain = txn.description.ifBlank { FormatUtils.localizedCategory(txn.category, language) }
                    canvas.drawText(
                        truncateText(descMain, 214f, bodyBoldPaint),
                        MARGIN_LEFT + 88f,
                        y + 14.2f,
                        bodyBoldPaint
                    )

                    val linkedPending = snapshot.linkedPendingByTxnId[txn.id]
                        ?: txn.linkedId?.let { snapshot.linkedPendingByTxnId[it] }
                    val autoStatusLabel = when {
                        linkedPending != null && linkedPending.isPartiallyPaid -> {
                            val remStr = FormatUtils.formatCompactMoney(linkedPending.remainingAmount, currency)
                            if (txn.isIncome) {
                                tr(language, "IMELIPWA NUSU · Bado Kuingia $remStr", "PARTIAL · Awaiting $remStr")
                            } else {
                                tr(language, "IMELIPWA NUSU · Bado Kulipa $remStr", "PARTIAL · Remaining $remStr")
                            }
                        }
                        txn.isIncome -> tr(language, "✓ IMESHAINGIA / IMELIPWA", "✓ RECEIVED / PAID")
                        else -> tr(language, "✓ IMELIPWA TAYARI", "✓ PAID IN FULL")
                    }

                    val subParts = listOf(
                        txn.party.trim(),
                        FormatUtils.localizedCategory(txn.category, language),
                        autoStatusLabel
                    ).filter { it.isNotBlank() }.distinct().joinToString(" · ")
                    canvas.drawText(
                        truncateText(subParts.ifBlank { "—" }, 214f, smallMutedPaint),
                        MARGIN_LEFT + 88f,
                        y + 25.8f,
                        smallMutedPaint
                    )

                    // Soft Bucket Pill + Payment Method & Auto-Settlement sub-caption
                    val bucketDisplayLabel = if (isHighBillRow) {
                        tr(language, "Bili Kubwa (High Bill)", "High Bill")
                    } else {
                        effectiveBucket.label(language)
                    }
                    val bucketLbl = truncateText(bucketDisplayLabel, 104f, smallMutedPaint)
                    val pillTxtP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        textSize = 7.1f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    val pillW = (pillTxtP.measureText(bucketLbl) + 12f).coerceAtMost(116f)
                    val pillRect = RectF(MARGIN_LEFT + 314f, y + 5.8f, MARGIN_LEFT + 314f + pillW, y + 18.8f)
                    fillPaint.color = softBg
                    canvas.drawRoundRect(pillRect, 4f, 4f, fillPaint)
                    canvas.drawText(truncateText(bucketLbl, pillW - 10f, pillTxtP), pillRect.left + 6f, pillRect.centerY() + 2.3f, pillTxtP)

                    val methodBadge = buildString {
                        append(FormatUtils.localizedMethod(txn.method, language))
                        append(" · ")
                        if (linkedPending != null && linkedPending.isPartiallyPaid) {
                            append(tr(language, "Nusu", "Partial"))
                        } else if (txn.isIncome) {
                            append(tr(language, "Imeingia", "Settled In"))
                        } else if (isHighBillRow) {
                            append(tr(language, "Bili Kubwa", "High Bill"))
                        } else {
                            append(tr(language, "Imelipwa", "Paid"))
                        }
                    }
                    canvas.drawText(
                        truncateText(methodBadge, 114f, smallMutedPaint),
                        MARGIN_LEFT + 314f,
                        y + 28f,
                        smallMutedPaint
                    )

                    // Tabular Right-Aligned Amount
                    val amtPaint = Paint(rightBoldPaint).apply {
                        color = accentColor
                        textSize = 9.2f
                    }
                    val sign = if (txn.isIncome) "+" else "-"
                    val amtStr = "$sign${FormatUtils.formatMoney(txn.amount, currency)}"
                    canvas.drawText(
                        truncateText(amtStr, 118f, amtPaint),
                        CONTENT_RIGHT - 12f,
                        y + 19.2f,
                        amtPaint
                    )

                    if (!isLastRow) {
                        canvas.drawLine(MARGIN_LEFT + 12f, y + rowH, CONTENT_RIGHT - 12f, y + rowH, hairlinePaint)
                    }
                    y += rowH
                }

                // Frame completed ledger table
                canvas.drawRoundRect(RectF(MARGIN_LEFT, tableBlockTop, CONTENT_RIGHT, y), 8f, 8f, warmBorderPaint)
                y += 16f
            }

            // ==================== 2B. AUTO-RECOGNITION LEDGER: SETTLED VS AWAITING INCOMING & OUTGOING ====================
            val hasPendingOrObligations = snapshot.pendingIncomingEntries.isNotEmpty() ||
                snapshot.pendingOutgoingEntries.isNotEmpty() ||
                snapshot.unpaidBillsList.isNotEmpty() ||
                snapshot.openInvoicesList.isNotEmpty()

            if (hasPendingOrObligations) {
                if (y + 92f > PAGE_HEIGHT - 56f) {
                    y = startNewPageWithMasthead(
                        subtitle = tr(language, "Utambuzi Otomatiki wa Malipo & Inayosubiri", "Auto Payment & Pending Recognition"),
                        withLedgerHeaders = false
                    )
                }

                fillPaint.color = pal.bronze
                canvas.drawRect(MARGIN_LEFT, y, MARGIN_LEFT + 36f, y + 2f, fillPaint)
                canvas.drawText(
                    tr(
                        language,
                        "UTAMBUZI OTOMATIKI: MIAMALA ILIYOLIPWA TAYARI & INAYOSUBIRI KUINGIA / KULIPWA",
                        "AUTO-RECOGNITION: SETTLED ENTRIES VS AWAITING INCOMING & OUTGOING"
                    ),
                    MARGIN_LEFT + 44f,
                    y + 3.2f,
                    trackedEyebrowPaint
                )
                y += 12f

                // Build unified auto-recognized status rows with horizontal row background colors
                data class AutoRecognitionRow(
                    val dateStr: String,
                    val title: String,
                    val subtitle: String,
                    val statusBadge: String,
                    val paidSoFarStr: String,
                    val remainingStr: String,
                    val isIncoming: Boolean,
                    val isSettled: Boolean,
                    val isHighBill: Boolean = false,
                    val isBill: Boolean = false,
                    val isHousehold: Boolean = false
                )

                val autoRows = buildList {
                    // 1. Pending Incoming (Miamala Inayosubiri Kuingia / Imeshaingia)
                    snapshot.pendingIncomingEntries.forEach { p ->
                        val title = listOf(p.party.trim(), p.description.trim()).filter { it.isNotBlank() }.joinToString(" · ")
                            .ifBlank { FormatUtils.localizedCategory(p.category, language) }
                        val statusBadge = when {
                            p.isFullyPaid -> tr(language, "✓ IMESHAINGIA YOTE", "✓ FULLY RECEIVED")
                            p.isPartiallyPaid -> tr(language, "IMELIPWA NUSU · INASUBIRI KUINGIA", "PARTIAL · AWAITING INCOMING")
                            else -> tr(language, "BADO · INASUBIRI KUINGIA", "UNPAID · AWAITING INCOMING")
                        }
                        val sub = buildList {
                            add(FormatUtils.localizedCategory(p.category, language))
                            add(FormatUtils.localizedMethod(p.method, language))
                            if (p.phoneNumber.isNotBlank()) add(p.phoneNumber.trim())
                        }.joinToString(" · ")
                        add(
                            AutoRecognitionRow(
                                dateStr = p.expectedDate.take(10),
                                title = title,
                                subtitle = sub,
                                statusBadge = statusBadge,
                                paidSoFarStr = "${tr(language, "Imeingia", "Received")}: ${FormatUtils.formatMoney(p.effectivePaidAmount, currency)}",
                                remainingStr = if (p.isFullyPaid) {
                                    tr(language, "Baki: 0 (Imekamilika)", "Rem: 0 (Settled)")
                                } else {
                                    "${tr(language, "Inasubiri Kuingia", "Awaiting In")}: ${FormatUtils.formatMoney(p.remainingAmount, currency)}"
                                },
                                isIncoming = true,
                                isSettled = p.isFullyPaid
                            )
                        )
                    }

                    // 2. Open Customer Invoices awaiting incoming payment
                    snapshot.openInvoicesList.forEach { inv ->
                        val paidAmt = inv.invoice.amountPaid
                        val remAmt = inv.balance
                        val statusBadge = if (paidAmt > 0.005) {
                            tr(language, "ANKARA NUSU · INASUBIRI KUINGIA", "INVOICE PARTIAL · AWAITING IN")
                        } else {
                            tr(language, "ANKARA · INASUBIRI KUINGIA", "INVOICE · AWAITING INCOMING")
                        }
                        add(
                            AutoRecognitionRow(
                                dateStr = inv.invoice.dueDate.take(10),
                                title = "${inv.invoice.number} · ${inv.invoice.customerName}",
                                subtitle = tr(language, "Ankara ya Mteja", "Customer Invoice"),
                                statusBadge = statusBadge,
                                paidSoFarStr = "${tr(language, "Imeingia", "Received")}: ${FormatUtils.formatMoney(paidAmt, currency)}",
                                remainingStr = "${tr(language, "Inasubiri Kuingia", "Awaiting In")}: ${FormatUtils.formatMoney(remAmt, currency)}",
                                isIncoming = true,
                                isSettled = false
                            )
                        )
                    }

                    // 3. Pending Outgoing (Malipo Yanayosubiri Kulipwa / Yaliyolipa)
                    snapshot.pendingOutgoingEntries.forEach { p ->
                        val title = listOf(p.party.trim(), p.description.trim()).filter { it.isNotBlank() }.joinToString(" · ")
                            .ifBlank { FormatUtils.localizedCategory(p.category, language) }
                        val isHigh = p.amount >= snapshot.highBillThreshold
                        val isHouse = AutoAccountingEngine.isHouseholdText("${p.description} ${p.category} ${p.party}")
                        val statusBadge = when {
                            p.isFullyPaid -> tr(language, "✓ IMESHAINGIA / IMELIPWA", "✓ PAID IN FULL")
                            isHigh && p.isPartiallyPaid -> tr(language, "BILI KUBWA NUSU · BADO KULIPA", "HIGH BILL PARTIAL · REMAINING")
                            isHigh -> tr(language, "BILI KUBWA · BADO HAIJALIPWA", "HIGH BILL · UNPAID")
                            p.isPartiallyPaid -> tr(language, "IMELIPWA NUSU · BADO KULIPA", "PARTIAL · REMAINING TO PAY")
                            else -> tr(language, "BADO HAIJALIPWA", "UNPAID · AWAITING PAYMENT")
                        }
                        val sub = buildList {
                            add(FormatUtils.localizedCategory(p.category, language))
                            add(FormatUtils.localizedMethod(p.method, language))
                        }.joinToString(" · ")
                        add(
                            AutoRecognitionRow(
                                dateStr = p.expectedDate.take(10),
                                title = title,
                                subtitle = sub,
                                statusBadge = statusBadge,
                                paidSoFarStr = "${tr(language, "Imelipwa Tayari", "Paid So Far")}: ${FormatUtils.formatMoney(p.effectivePaidAmount, currency)}",
                                remainingStr = if (p.isFullyPaid) {
                                    tr(language, "Baki: 0 (Imelipwa)", "Rem: 0 (Paid)")
                                } else {
                                    "${tr(language, "Bado Kulipa", "Remaining Out")}: ${FormatUtils.formatMoney(p.remainingAmount, currency)}"
                                },
                                isIncoming = false,
                                isSettled = p.isFullyPaid,
                                isHighBill = isHigh,
                                isHousehold = isHouse
                            )
                        )
                    }

                    // 4. Unpaid Bills (with High Bill detection)
                    snapshot.unpaidBillsList.forEach { bill ->
                        val title = listOf(bill.name.trim(), bill.payee.trim()).filter { it.isNotBlank() }.joinToString(" · ")
                        val isHigh = bill.id in snapshot.highBillIds || bill.amount >= snapshot.highBillThreshold
                        val isHouse = AutoAccountingEngine.isHouseholdBill(bill)
                        add(
                            AutoRecognitionRow(
                                dateStr = bill.dueDate.take(10),
                                title = title,
                                subtitle = FormatUtils.localizedCategory(bill.category, language),
                                statusBadge = if (isHigh) {
                                    tr(language, "BILI KUBWA · BADO HAIJALIPWA", "HIGH BILL · UNPAID")
                                } else {
                                    tr(language, "BILI · BADO HAIJALIPWA", "BILL · UNPAID")
                                },
                                paidSoFarStr = "${tr(language, "Imelipwa Tayari", "Paid So Far")}: ${FormatUtils.formatMoney(0.0, currency)}",
                                remainingStr = "${tr(language, "Bado Kulipa", "Remaining Out")}: ${FormatUtils.formatMoney(bill.amount, currency)}",
                                isIncoming = false,
                                isSettled = false,
                                isHighBill = isHigh,
                                isBill = true,
                                isHousehold = isHouse
                            )
                        )
                    }
                }

                if (autoRows.isNotEmpty()) {
                    var pendingBlockTop = y
                    val hdrRect = RectF(MARGIN_LEFT, y, CONTENT_RIGHT, y + 24f)
                    fillPaint.color = pal.stoneMuted
                    canvas.drawRoundRect(hdrRect, 6f, 6f, fillPaint)
                    fillPaint.color = pal.obsidian
                    canvas.drawRect(MARGIN_LEFT, y + 22.5f, CONTENT_RIGHT, y + 24f, fillPaint)

                    val th = Paint(trackedEyebrowPaint).apply {
                        color = pal.inkPrimary
                        textSize = 7.0f
                    }
                    val thRight = Paint(th).apply { textAlign = Paint.Align.RIGHT }
                    canvas.drawText(tr(language, "TAREHE", "DATE"), MARGIN_LEFT + 10f, y + 15.5f, th)
                    canvas.drawText(tr(language, "MUAMALA & MHUSIKA", "ENTRY & PARTY"), MARGIN_LEFT + 82f, y + 15.5f, th)
                    canvas.drawText(tr(language, "HALI YA MALIPO (AUTO)", "AUTO STATUS"), MARGIN_LEFT + 266f, y + 15.5f, th)
                    canvas.drawText(tr(language, "IMELIPWA / BADO KUINGIA", "PAID / AWAITING"), CONTENT_RIGHT - 10f, y + 15.5f, thRight)
                    y += 24f

                    val pRowH = 34f
                    autoRows.forEachIndexed { idx, row ->
                        if (y + pRowH > PAGE_HEIGHT - 56f) {
                            canvas.drawRoundRect(RectF(MARGIN_LEFT, pendingBlockTop, CONTENT_RIGHT, y), 8f, 8f, warmBorderPaint)
                            y = startNewPageWithMasthead(
                                subtitle = tr(language, "Utambuzi Otomatiki wa Malipo & Inayosubiri", "Auto Payment & Pending Recognition"),
                                withLedgerHeaders = false
                            )
                            pendingBlockTop = y
                        }

                        val (accent, softBg, rowHorizontalBg) = when {
                            row.isIncoming -> Triple(pal.income, pal.incomeSoft, pal.incomeRowBg)
                            row.isHighBill -> Triple(pal.highBill, pal.highBillSoft, pal.highBillRowBg)
                            row.isHousehold -> Triple(pal.household, pal.householdSoft, pal.householdRowBg)
                            row.isBill -> Triple(pal.bill, pal.billSoft, pal.billRowBg)
                            else -> Triple(pal.personal, pal.personalSoft, pal.personalRowBg)
                        }

                        val rowRect = RectF(MARGIN_LEFT, y, CONTENT_RIGHT, y + pRowH)
                        // Full-width horizontal background color for this row
                        fillPaint.color = rowHorizontalBg
                        canvas.drawRect(rowRect, fillPaint)
                        // Left edge vertical accent stripe
                        fillPaint.color = accent
                        canvas.drawRect(MARGIN_LEFT, y + 1.5f, MARGIN_LEFT + 3.6f, y + pRowH - 1.5f, fillPaint)

                        fillPaint.color = accent
                        canvas.drawCircle(MARGIN_LEFT + 12f, y + 13.5f, 2.8f, fillPaint)
                        val dateP = Paint(smallMutedPaint).apply {
                            color = pal.inkSecondary
                            textSize = 7.8f
                        }
                        canvas.drawText(row.dateStr, MARGIN_LEFT + 20f, y + 16f, dateP)

                        canvas.drawText(
                            truncateText(row.title, 176f, bodyBoldPaint),
                            MARGIN_LEFT + 82f,
                            y + 14.0f,
                            bodyBoldPaint
                        )
                        canvas.drawText(
                            truncateText(row.subtitle, 176f, smallMutedPaint),
                            MARGIN_LEFT + 82f,
                            y + 25.5f,
                            smallMutedPaint
                        )

                        val badgeTxtP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = accent
                            textSize = 6.7f
                            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        }
                        val badgeLbl = truncateText(row.statusBadge, 118f, badgeTxtP)
                        val badgeW = (badgeTxtP.measureText(badgeLbl) + 10f).coerceAtMost(128f)
                        val badgeRect = RectF(MARGIN_LEFT + 266f, y + 6f, MARGIN_LEFT + 266f + badgeW, y + 18.5f)
                        fillPaint.color = softBg
                        canvas.drawRoundRect(badgeRect, 4f, 4f, fillPaint)
                        canvas.drawText(badgeLbl, badgeRect.left + 5f, badgeRect.centerY() + 2.2f, badgeTxtP)

                        val dirCaption = if (row.isIncoming) {
                            tr(language, "Mapato · Inotarajiwa Kuingia", "Income · Expected Inflow")
                        } else {
                            tr(language, "Matumizi · Yanayosubiri Kulipwa", "Expense · Outgoing Payable")
                        }
                        canvas.drawText(
                            truncateText(dirCaption, 128f, smallMutedPaint),
                            MARGIN_LEFT + 266f,
                            y + 28f,
                            smallMutedPaint
                        )

                        val rightTopP = Paint(rightBoldPaint).apply {
                            color = if (row.isSettled) pal.income else accent
                            textSize = 8.0f
                        }
                        val rightBottomP = Paint(smallMutedPaint).apply {
                            color = pal.inkSecondary
                            textSize = 7.4f
                            textAlign = Paint.Align.RIGHT
                            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        }
                        canvas.drawText(
                            truncateText(row.remainingStr, 146f, rightTopP),
                            CONTENT_RIGHT - 10f,
                            y + 14.2f,
                            rightTopP
                        )
                        canvas.drawText(
                            truncateText(row.paidSoFarStr, 146f, rightBottomP),
                            CONTENT_RIGHT - 10f,
                            y + 25.8f,
                            rightBottomP
                        )

                        if (idx < autoRows.lastIndex) {
                            canvas.drawLine(MARGIN_LEFT + 10f, y + pRowH, CONTENT_RIGHT - 10f, y + pRowH, hairlinePaint)
                        }
                        y += pRowH
                    }

                    canvas.drawRoundRect(RectF(MARGIN_LEFT, pendingBlockTop, CONTENT_RIGHT, y), 8f, 8f, warmBorderPaint)
                    y += 16f
                }
            }

            // ==================== 3. BOTTOM TOTALS & EXECUTIVE FINANCIAL SUMMARY ====================
            // All monetary totals, breakdown cards, net monolith & cashflow shares live exclusively at the BOTTOM.
            val grandSummaryCoreH = 262f
            if (y + grandSummaryCoreH > PAGE_HEIGHT - 52f) {
                y = startNewPageWithMasthead(
                    subtitle = tr(language, "Muhtasari wa Jumla ya Fedha", "Closing Totals & Summary"),
                    withLedgerHeaders = false
                )
            }

            // Section Divider & Eyebrow
            fillPaint.color = pal.bronze
            canvas.drawRect(MARGIN_LEFT, y, MARGIN_LEFT + 36f, y + 2f, fillPaint)
            canvas.drawText(
                tr(language, "MUHTASARI WA JUMLA NA HESABU KUU", "STATEMENT TOTALS & FINANCIAL SUMMARY"),
                MARGIN_LEFT + 44f,
                y + 3.2f,
                trackedEyebrowPaint
            )
            y += 14f

            // A. Grand Closing Totals Monolith (Dark Obsidian + Bronze Accent)
            val monoRect = RectF(MARGIN_LEFT, y, CONTENT_RIGHT, y + 98f)
            drawSoftElevation(canvas, monoRect, 11f)
            fillPaint.color = pal.obsidian
            canvas.drawRoundRect(monoRect, 11f, 11f, fillPaint)

            canvas.save()
            canvas.clipRect(monoRect)
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.bronze
                alpha = 34
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
            canvas.drawCircle(monoRect.right - 12f, monoRect.top + 10f, 46f, arcPaint)
            canvas.drawCircle(monoRect.right - 12f, monoRect.top + 10f, 68f, arcPaint)
            fillPaint.color = pal.bronze
            canvas.drawRect(monoRect.left, monoRect.top, monoRect.right, monoRect.top + 3.2f, fillPaint)
            canvas.restore()

            val monoLbl = Paint(trackedEyebrowPaint).apply {
                color = pal.bronzeLight
                textSize = 6.9f
                letterSpacing = 0.11f
            }
            val monoSubLbl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.monoLabelMuted
                textSize = 7.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val colW3 = CONTENT_WIDTH / 3f

            val inflowStr = "+${FormatUtils.formatMoney(snapshot.incomeTotal, currency)}"
            val outflowStr = "-${FormatUtils.formatMoney(snapshot.totalOutflow, currency)}"
            val netFormatted = FormatUtils.formatMoney(snapshot.netBalance, currency)

            val topCols = listOf(
                Triple(tr(language, "JUMLA YA MAPATO", "TOTAL INFLOWS"), inflowStr, Color.parseColor("#B9D3EE")),
                Triple(tr(language, "JUMLA YA MATOKEO", "TOTAL OUTFLOWS"), outflowStr, Color.parseColor("#E6C6C6")),
                Triple(tr(language, "SALIO HALISI (JUMLA KUU)", "NET CLOSING BALANCE"), netFormatted, pal.cardIvory)
            )
            topCols.forEachIndexed { idx, (lbl, valStr, valColor) ->
                val cx = monoRect.left + 16f + idx * colW3
                canvas.drawText(lbl, cx, monoRect.top + 22f, monoLbl)
                val valP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = valColor
                    textSize = fitTextSize(valStr, colW3 - 24f, if (idx == 2) 15.5f else 13.0f, 9.0f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                canvas.drawText(valStr, cx, monoRect.top + 45f, valP)
            }

            // Internal Obsidian Hairline
            fillPaint.color = pal.obsidianLine
            canvas.drawRect(monoRect.left + 16f, monoRect.top + 59f, monoRect.right - 16f, monoRect.top + 60f, fillPaint)

            val monoMetaVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.cardIvory
                textSize = 9.4f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val marginStr = snapshot.netMarginPercent?.let {
                val sign = if (it >= 0.0) "+" else ""
                String.format(Locale.US, "%s%.1f%%", sign, it)
            } ?: "—"

            canvas.drawText(
                "${tr(language, "KIWANGO CHA SALIO", "NET MARGIN")}: $marginStr",
                monoRect.left + 16f,
                monoRect.top + 80f,
                monoMetaVal
            )
            canvas.drawText(
                "${tr(language, "MZUNGUKO JUMLA", "TOTAL VOLUME")}: ${FormatUtils.formatCompactMoney(snapshot.totalFlowVolume, currency)}",
                monoRect.left + colW3 + 16f,
                monoRect.top + 80f,
                monoSubLbl
            )

            // Surplus / Deficit badge
            val isSurplus = snapshot.netBalance >= 0.0
            val statusText = when {
                snapshot.periodTransactions.isEmpty() -> tr(language, "HAKUNA MIAMALA", "NO ACTIVITY")
                isSurplus -> tr(language, "SALIO ZURI · SURPLUS", "VERIFIED SURPLUS")
                else -> tr(language, "NAKISI · DEFICIT", "NET DEFICIT")
            }
            val statusBg = if (isSurplus) pal.surplusBg else pal.deficitBg
            val statusTextColor = if (isSurplus) pal.surplusText else pal.deficitText
            val stPaint = Paint(monoLbl).apply {
                color = statusTextColor
                textSize = 6.9f
                textAlign = Paint.Align.CENTER
            }
            val stW = max(78f, stPaint.measureText(statusText) + 18f)
            val stRect = RectF(monoRect.right - 16f - stW, monoRect.top + 69f, monoRect.right - 16f, monoRect.top + 87f)
            fillPaint.color = statusBg
            canvas.drawRoundRect(stRect, 5f, 5f, fillPaint)
            canvas.drawText(statusText, stRect.centerX(), stRect.centerY() + 2.4f, stPaint)

            y = monoRect.bottom + 12f

            // B. 2x2 Bucket Totals Grid + Obligations & Reserve Vault (At Bottom!)
            val gridLeftW = CONTENT_WIDTH * 0.64f
            val pillarGap = 9f
            val pillarW = (gridLeftW - pillarGap) / 2f
            val pillarH = 62f
            val matrixTotalH = pillarH * 2f + pillarGap

            data class PillarSpec(
                val title: String,
                val amount: Double,
                val count: Int,
                val sharePct: Int,
                val accentColor: Int,
                val softColor: Int
            )

            val pillars = listOf(
                PillarSpec(
                    tr(language, "MAPATO YALIYOINGIA", "TOTAL INCOME"),
                    snapshot.incomeTotal,
                    snapshot.incomeCount,
                    snapshot.incomeFlowSharePct,
                    pal.income,
                    pal.incomeSoft
                ),
                PillarSpec(
                    tr(language, "MATUMIZI BINAFSI", "PERSONAL EXPENSES"),
                    snapshot.personalExpenseTotal,
                    snapshot.personalCount,
                    snapshot.personalFlowSharePct,
                    pal.personal,
                    pal.personalSoft
                ),
                PillarSpec(
                    tr(language, "BILI ZA NYUMBANI", "HOUSEHOLD BILLS"),
                    snapshot.householdTotal,
                    snapshot.householdCount,
                    snapshot.householdFlowSharePct,
                    pal.household,
                    pal.householdSoft
                ),
                PillarSpec(
                    tr(language, "AKIBA ILIYOWEKWA", "SAVINGS ALLOCATED"),
                    snapshot.savingsTotal,
                    snapshot.savingsCount,
                    snapshot.savingsFlowSharePct,
                    pal.savings,
                    pal.savingsSoft
                )
            )

            pillars.forEachIndexed { idx, p ->
                val col = idx % 2
                val row = idx / 2
                val pLeft = MARGIN_LEFT + col * (pillarW + pillarGap)
                val pTop = y + row * (pillarH + pillarGap)
                val pRect = RectF(pLeft, pTop, pLeft + pillarW, pTop + pillarH)

                drawSoftElevation(canvas, pRect, 9f)
                fillPaint.color = pal.cardIvory
                canvas.drawRoundRect(pRect, 9f, 9f, fillPaint)
                canvas.drawRoundRect(pRect, 9f, 9f, warmBorderPaint)

                fillPaint.color = p.accentColor
                canvas.drawRoundRect(RectF(pRect.left, pRect.top + 10f, pRect.left + 3.5f, pRect.bottom - 10f), 2f, 2f, fillPaint)

                fillPaint.color = p.softColor
                canvas.drawCircle(pRect.right - 15f, pRect.top + 15f, 6.0f, fillPaint)
                fillPaint.color = p.accentColor
                canvas.drawCircle(pRect.right - 15f, pRect.top + 15f, 2.4f, fillPaint)

                val pTitlePaint = Paint(trackedEyebrowPaint).apply {
                    color = pal.inkSecondary
                    textSize = 6.8f
                    letterSpacing = 0.08f
                }
                val pAmountText = FormatUtils.formatMoney(p.amount, currency)
                val pValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accentColor
                    textSize = fitTextSize(pAmountText, pillarW - 26f, 11.8f, 8.4f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val pSubPaint = Paint(smallMutedPaint).apply { textSize = 7.3f }

                canvas.drawText(truncateText(p.title, pillarW - 36f, pTitlePaint), pRect.left + 12f, pRect.top + 18f, pTitlePaint)
                canvas.drawText(pAmountText, pRect.left + 12f, pRect.top + 38f, pValPaint)
                val metaTxt = "${p.count} ${tr(language, "miamala", "entries")}  ·  ${p.sharePct}% ${tr(language, "mzunguko", "flow")}"
                canvas.drawText(truncateText(metaTxt, pillarW - 20f, pSubPaint), pRect.left + 12f, pRect.top + 52.5f, pSubPaint)
            }

            // Right Column: Obligations & Reserve Vault Card
            val vaultLeft = MARGIN_LEFT + gridLeftW + 10f
            val vaultW = CONTENT_RIGHT - vaultLeft
            val vaultRect = RectF(vaultLeft, y, CONTENT_RIGHT, y + matrixTotalH)
            fillPaint.color = pal.stoneWarm
            canvas.drawRoundRect(vaultRect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(vaultRect, 10f, 10f, stoneBorderPaint)

            val vaultHeaderRect = RectF(vaultRect.left, vaultRect.top, vaultRect.right, vaultRect.top + 22f)
            val vaultHeaderPath = Path().apply {
                addRoundRect(vaultHeaderRect, floatArrayOf(10f, 10f, 10f, 10f, 0f, 0f, 0f, 0f), Path.Direction.CW)
            }
            fillPaint.color = pal.bronzeSoft
            canvas.drawPath(vaultHeaderPath, fillPaint)
            fillPaint.color = pal.bronze
            canvas.drawRect(vaultRect.left, vaultRect.top + 21f, vaultRect.right, vaultRect.top + 22.2f, fillPaint)

            val vaultHdrPaint = Paint(trackedEyebrowPaint).apply {
                color = pal.vaultHeaderInk
                textSize = 6.9f
                letterSpacing = 0.10f
            }
            canvas.drawText(
                tr(language, "MADAI & AKIBA KUU", "OBLIGATIONS & VAULT"),
                vaultRect.left + 12f,
                vaultRect.top + 14.5f,
                vaultHdrPaint
            )

            val vaultSlotH = (matrixTotalH - 23f) / 3f
            val totalReceivablePlusPendingIn = snapshot.receivablesAmount + snapshot.pendingIncomingRemaining
            val receivableSub = buildList {
                add("${snapshot.openInvoicesCount} ${tr(language, "ankara", "inv")}")
                if (snapshot.pendingIncomingCount > 0 || snapshot.pendingIncomingReceived > 0.005) {
                    add(
                        tr(
                            language,
                            "Inasubiri(${snapshot.pendingIncomingCount}) Imepokea ${FormatUtils.formatCompactMoney(snapshot.pendingIncomingReceived, currency)}",
                            "Pend(${snapshot.pendingIncomingCount}) Rec ${FormatUtils.formatCompactMoney(snapshot.pendingIncomingReceived, currency)}"
                        )
                    )
                }
            }.joinToString(" · ")

            val totalPayablePlusPendingOut = snapshot.unpaidBillsAmount + snapshot.pendingOutgoingRemaining
            val payableSub = buildList {
                add("${snapshot.unpaidBillsCount} ${tr(language, "bili", "bills")}")
                if (snapshot.pendingOutgoingCount > 0 || snapshot.pendingOutgoingPaid > 0.005) {
                    add(
                        tr(
                            language,
                            "Kulipa(${snapshot.pendingOutgoingCount}) Imelipa ${FormatUtils.formatCompactMoney(snapshot.pendingOutgoingPaid, currency)}",
                            "Out(${snapshot.pendingOutgoingCount}) Paid ${FormatUtils.formatCompactMoney(snapshot.pendingOutgoingPaid, currency)}"
                        )
                    )
                }
            }.joinToString(" · ")

            val vRows = listOf(
                Triple(
                    tr(language, "Madai & Inayosubiri Kuingia", "Receivables & Pending In"),
                    FormatUtils.formatCompactMoney(totalReceivablePlusPendingIn, currency),
                    receivableSub
                ),
                Triple(
                    tr(language, "Bili & Malipo Yanayosubiri", "Unpaid Bills & Pending Out"),
                    FormatUtils.formatCompactMoney(totalPayablePlusPendingOut, currency),
                    payableSub
                ),
                Triple(
                    tr(language, "Mfuko wa Akiba", "Savings Vault"),
                    FormatUtils.formatCompactMoney(snapshot.totalSavingsVault, currency),
                    "${snapshot.savingsGoalsCount} ${tr(language, "malengo", "goals")} · ${snapshot.averageGoalCompletionPct}%"
                )
            )
            vRows.forEachIndexed { idx, (lbl, amt, sub) ->
                val slotTop = vaultRect.top + 23f + idx * vaultSlotH
                val vLblP = Paint(smallMutedPaint).apply {
                    color = pal.inkSecondary
                    textSize = 7.3f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val vAmtP = Paint(bodyBoldPaint).apply {
                    color = if (idx == 1 && totalPayablePlusPendingOut > 0.0) pal.personal else pal.inkPrimary
                    textSize = fitTextSize(amt, vaultW - 24f, 10.4f, 8.2f)
                }
                canvas.drawText(lbl, vaultRect.left + 12f, slotTop + 11.5f, vLblP)
                canvas.drawText(amt, vaultRect.left + 12f, slotTop + 23.5f, vAmtP)
                canvas.drawText(truncateText(sub, vaultW - 24f, smallMutedPaint), vaultRect.left + 12f, slotTop + 32.8f, smallMutedPaint)
                if (idx < vRows.lastIndex) {
                    canvas.drawLine(
                        vaultRect.left + 12f,
                        slotTop + vaultSlotH,
                        vaultRect.right - 12f,
                        slotTop + vaultSlotH,
                        hairlinePaint
                    )
                }
            }
            y = vaultRect.bottom + 12f

            // C. Cashflow Allocation Proportion Ribbon (Bottom Analytics)
            if (y + 74f > PAGE_HEIGHT - 50f) {
                y = startNewPageWithMasthead(
                    subtitle = tr(language, "Mgawanyo wa Fedha & Uthibitisho", "Allocation & Attestation"),
                    withLedgerHeaders = false
                )
            }

            val allocRect = RectF(MARGIN_LEFT, y, CONTENT_RIGHT, y + 68f)
            drawSoftElevation(canvas, allocRect, 10f)
            fillPaint.color = pal.cardIvory
            canvas.drawRoundRect(allocRect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(allocRect, 10f, 10f, warmBorderPaint)

            canvas.drawText(
                tr(language, "MGAWANYO WA MTIRIRIKO WA FEDHA", "CASHFLOW ALLOCATION RATIO"),
                allocRect.left + 14f,
                allocRect.top + 17f,
                trackedEyebrowPaint
            )

            val barLeft = allocRect.left + 14f
            val barRight = allocRect.right - 14f
            val barWidth = barRight - barLeft
            val barTop = allocRect.top + 25f
            val barBottom = barTop + 9.5f

            data class FlowSegment(
                val label: String,
                val amount: Double,
                val pct: Int,
                val color: Int
            )

            val segments = listOf(
                FlowSegment(tr(language, "Mapato", "Money In"), snapshot.incomeTotal, snapshot.incomeFlowSharePct, pal.income),
                FlowSegment(tr(language, "Matumizi", "Expenses"), snapshot.personalExpenseTotal, snapshot.personalFlowSharePct, pal.personal),
                FlowSegment(tr(language, "Nyumbani", "Household"), snapshot.householdTotal, snapshot.householdFlowSharePct, pal.household),
                FlowSegment(tr(language, "Akiba", "Savings"), snapshot.savingsTotal, snapshot.savingsFlowSharePct, pal.savings)
            )

            val activeSegments = segments.filter { it.amount > 0.005 }
            if (activeSegments.isEmpty() || snapshot.totalFlowVolume <= 0.005) {
                fillPaint.color = pal.stoneMuted
                canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barBottom), 4.5f, 4.5f, fillPaint)
            } else {
                val segGap = 2.5f
                val usableW = (barWidth - segGap * (activeSegments.size - 1)).coerceAtLeast(16f)
                var curX = barLeft
                activeSegments.forEachIndexed { idx, seg ->
                    if (curX >= barRight - 2f) return@forEachIndexed
                    val rawW = ((seg.amount / snapshot.totalFlowVolume) * usableW).toFloat()
                    val segW = if (idx == activeSegments.lastIndex) {
                        (barRight - curX).coerceAtLeast(2f)
                    } else {
                        rawW.coerceAtLeast(4f).coerceAtMost((barRight - curX - segGap).coerceAtLeast(2f))
                    }
                    val segRight = (curX + segW).coerceIn(curX + 1.5f, barRight)
                    val segRect = RectF(curX, barTop, segRight, barBottom)
                    fillPaint.color = seg.color
                    val r = 4.2f
                    val radii = when {
                        activeSegments.size == 1 -> floatArrayOf(r, r, r, r, r, r, r, r)
                        idx == 0 -> floatArrayOf(r, r, 1.5f, 1.5f, 1.5f, 1.5f, r, r)
                        idx == activeSegments.lastIndex -> floatArrayOf(1.5f, 1.5f, r, r, r, r, 1.5f, 1.5f)
                        else -> floatArrayOf(1.5f, 1.5f, 1.5f, 1.5f, 1.5f, 1.5f, 1.5f, 1.5f)
                    }
                    val segPath = Path().apply { addRoundRect(segRect, radii, Path.Direction.CW) }
                    canvas.drawPath(segPath, fillPaint)
                    curX = segRect.right + segGap
                }
            }

            val legColW = barWidth / 4f
            val legLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkSecondary
                textSize = 7.3f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val legValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.inkPrimary
                textSize = 8.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            segments.forEachIndexed { idx, seg ->
                val lx = barLeft + idx * legColW
                fillPaint.color = seg.color
                canvas.drawRoundRect(RectF(lx, allocRect.top + 42f, lx + 3.5f, allocRect.top + 59f), 1.5f, 1.5f, fillPaint)
                canvas.drawText("${seg.label} (${seg.pct}%)", lx + 8f, allocRect.top + 48.5f, legLblPaint)
                canvas.drawText(
                    truncateText(FormatUtils.formatCompactMoney(seg.amount, currency), legColW - 12f, legValPaint),
                    lx + 8f,
                    allocRect.top + 59.5f,
                    legValPaint
                )
            }
            y = allocRect.bottom + 10f

            // D. Top Activity Strip (if categories exist)
            if (snapshot.topCategories.isNotEmpty()) {
                if (y + 38f > PAGE_HEIGHT - 50f) {
                    y = startNewPageWithMasthead(
                        subtitle = tr(language, "Makundi Kuu & Uthibitisho", "Top Categories & Attestation"),
                        withLedgerHeaders = false
                    )
                }
                val stripRect = RectF(MARGIN_LEFT, y, CONTENT_RIGHT, y + 30f)
                fillPaint.color = pal.ivoryTint
                canvas.drawRoundRect(stripRect, 8f, 8f, fillPaint)
                canvas.drawRoundRect(stripRect, 8f, 8f, warmBorderPaint)

                val stripTitle = tr(language, "MAKUNDI KUU:", "TOP ACTIVITY:")
                val sTitleP = Paint(trackedEyebrowPaint).apply {
                    color = pal.bronze
                    textSize = 6.9f
                }
                canvas.drawText(stripTitle, stripRect.left + 12f, stripRect.centerY() + 2.4f, sTitleP)

                var sx = stripRect.left + 12f + sTitleP.measureText(stripTitle) + 12f
                val availablePerChip = ((stripRect.right - 12f) - sx) / snapshot.topCategories.size
                val catNameP = Paint(bodyBoldPaint).apply { textSize = 7.7f }
                val catAmtP = Paint(mutedPaint).apply { textSize = 7.5f }

                snapshot.topCategories.forEach { cat ->
                    val dotColor = if (cat.isIncome) pal.income else pal.personal
                    fillPaint.color = dotColor
                    canvas.drawCircle(sx + 3f, stripRect.centerY(), 2.8f, fillPaint)
                    val locCat = FormatUtils.localizedCategory(cat.categoryName, language)
                    val catText = "$locCat · ${FormatUtils.formatCompactMoney(cat.amount, currency)}"
                    canvas.drawText(
                        truncateText(catText, (availablePerChip - 16f).coerceAtLeast(60f), catNameP),
                        sx + 9f,
                        stripRect.centerY() + 2.5f,
                        if (cat.isIncome) catNameP else catAmtP
                    )
                    sx += availablePerChip
                }
                y = stripRect.bottom + 12f
            }

            // E. Executive Signatory & Verified Copyright Seal
            if (y + 52f > PAGE_HEIGHT - 46f) {
                y = startNewPageWithMasthead(
                    subtitle = tr(language, "Uthibitisho Rasmi", "Official Attestation"),
                    withLedgerHeaders = false
                )
            }
            val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.borderStone
                style = Paint.Style.STROKE
                strokeWidth = 1f
                pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
            }
            val sigY = y + 22f
            canvas.drawLine(MARGIN_LEFT, sigY, MARGIN_LEFT + 195f, sigY, dashedPaint)
            val signer = settings.ownerName.ifBlank { businessName }
            canvas.drawText(truncateText(signer, 195f, bodyBoldPaint), MARGIN_LEFT, sigY + 12.5f, bodyBoldPaint)
            canvas.drawText(
                "${tr(language, "Muidhinishaji", "Authorized Signatory")}  ·  $today",
                MARGIN_LEFT,
                sigY + 23.5f,
                smallMutedPaint
            )

            val sealBox = RectF(CONTENT_RIGHT - 204f, y, CONTENT_RIGHT, y + 44f)
            fillPaint.color = pal.stoneWarm
            canvas.drawRoundRect(sealBox, 6f, 6f, fillPaint)
            canvas.drawRoundRect(sealBox, 6f, 6f, bronzeBorderPaint)
            fillPaint.color = pal.obsidian
            canvas.drawRoundRect(RectF(sealBox.left + 6f, sealBox.top + 8f, sealBox.left + 9f, sealBox.bottom - 8f), 1.5f, 1.5f, fillPaint)

            val sealHdr = Paint(trackedEyebrowPaint).apply {
                color = pal.sealHeaderInk
                textSize = 6.7f
                letterSpacing = 0.11f
            }
            val sealCode = Paint(bodyBoldPaint).apply {
                color = pal.inkPrimary
                textSize = 8.1f
            }
            canvas.drawText(
                tr(language, "MUHURI WA MFUMO · 0% UPOTEVU", "VERIFIED DOSSIER · 0% LOSS"),
                sealBox.left + 16f,
                sealBox.top + 17f,
                sealHdr
            )
            canvas.drawText(
                "REG ${CopyrightVault.REGISTRATION_CODE}  ·  ${period.name}",
                sealBox.left + 16f,
                sealBox.top + 32f,
                sealCode
            )

            drawFooter(canvas, pageNumber)
            doc.finishCurrentPage(language)

            return doc.toByteArrayAndClose()
        } finally {
            doc.close()
        }
    }

    fun printStatementPdf(context: Context, title: String, pdfBytes: ByteArray): Boolean {
        return PdfPrintHelper.printPdfBytes(
            context = context,
            jobTitle = title,
            pdfBytes = pdfBytes
        )
    }

    private fun fitTextSize(text: String, maxWidth: Float, maxSize: Float, minSize: Float): Float {
        var size = maxSize
        val probe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        while (size > minSize) {
            probe.textSize = size
            if (probe.measureText(text) <= maxWidth) return size
            size -= 0.6f
        }
        return minSize
    }

    private fun truncateText(text: String, maxWidth: Float, paint: Paint): String {
        if (text.isEmpty() || maxWidth <= 0f || paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
            if (end > 1 && Character.isHighSurrogate(text[end - 1])) {
                end--
            }
        }
        if (end > 0 && Character.isHighSurrogate(text[end - 1])) {
            end = (end - 1).coerceAtLeast(1)
        }
        return text.substring(0, end) + "…"
    }
}
