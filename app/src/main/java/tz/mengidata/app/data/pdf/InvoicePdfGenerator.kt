package tz.mengidata.app.data.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import java.util.Locale

object InvoicePdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2f)

    // Calm Matte Monochrome Editorial Palette (Zero Glare / Zero Bright Colors)
    private const val HEX_CHARCOAL = "#1F2933"
    private const val HEX_SLATE_DARK = "#2F3B47"
    private const val HEX_SLATE_MID = "#4A5568"
    private const val HEX_SURFACE = "#F6F7F9"
    private const val HEX_LABOUR_TINT = "#F1F3F6"
    private const val HEX_LABOUR_ALT = "#ECEFF3"
    private const val HEX_ZEBRA = "#FAFAFB"
    private const val HEX_BORDER = "#D6DCE2"
    private const val HEX_HAIRLINE = "#E5E9EE"
    private const val HEX_INK_PRIMARY = "#141A21"
    private const val HEX_INK_BODY = "#374151"
    private const val HEX_INK_MUTED = "#6B7280"
    private const val HEX_HEADER_SUB = "#CBD2D9"

    // Muted Matte Status Pill Palettes
    private const val HEX_STATUS_NEUTRAL_BG = "#E8ECEF"
    private const val HEX_STATUS_NEUTRAL_INK = "#24303C"
    private const val HEX_STATUS_MUTED_WARN_BG = "#F2EFEA"
    private const val HEX_STATUS_MUTED_WARN_INK = "#5C4B32"
    private const val HEX_STATUS_MUTED_OVERDUE_BG = "#F3EAE9"
    private const val HEX_STATUS_MUTED_OVERDUE_INK = "#6E302C"

    private data class BadgePalette(
        val label: String,
        val bgColor: Int,
        val inkColor: Int
    )

    fun generatePdfBytes(
        invoiceWithItems: InvoiceWithItems,
        settings: BusinessSettingsEntity,
        language: AppLanguage = AppLanguage.SW,
        pageFormat: PdfPageFormat = PdfPageFormat.A4_STANDARD
    ): ByteArray {
        val doc = AdaptivePdfDocumentSession(
            requestedFormat = pageFormat,
            baseWidth = PAGE_WIDTH,
            baseHeight = PAGE_HEIGHT,
            defaultBgColor = Color.WHITE
        )
        val inv = invoiceWithItems.invoice
        val currency = settings.currency.ifBlank { "TZS" }
        val businessName = settings.businessName.ifBlank { "Mengidata" }
        val badge = resolveStatusBadge(invoiceWithItems, language)
        val isSettled = invoiceWithItems.isPaid || invoiceWithItems.balance <= 0.005

        // Matte Neutral Paints
        val charcoalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_CHARCOAL) }
        val slateDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_SLATE_DARK) }
        val slateMidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_SLATE_MID) }
        val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_SURFACE) }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_BORDER)
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_HAIRLINE)
            strokeWidth = 0.8f
        }

        // Clean Typography Paints
        val brandWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_HEADER_SUB)
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val docHeroRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val invNumRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_HEADER_SUB)
            textSize = 10.2f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_SLATE_DARK)
            textSize = 8.0f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val inkBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_INK_PRIMARY)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val inkBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_INK_BODY)
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val inkMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_INK_MUTED)
            textSize = 8.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.2f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderRight = Paint(tableHeaderPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(inkBold).apply { textAlign = Paint.Align.RIGHT }

        // Strictly NON-BOLD regular weight paints for all list items
        val itemDescRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_INK_PRIMARY)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val itemNumRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_INK_PRIMARY)
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bulletCircleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_SLATE_MID)
            style = Paint.Style.FILL
        }
        val labourBulletCircleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_CHARCOAL)
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var canvas = doc.startAdaptivePage(pageNumber, Color.WHITE)

        fun drawFooter(c: Canvas, pNum: Int) {
            val customNote = settings.invoiceNote.trim()
            val contactLine = listOf(
                businessName,
                settings.phone.trim(),
                settings.email.trim()
            ).filter { it.isNotBlank() }.joinToString("  ·  ")

            if (customNote.isBlank() && contactLine.isBlank() && pNum <= 1) return

            val footerTop = PAGE_HEIGHT - 38f
            c.drawLine(MARGIN, footerTop, PAGE_WIDTH - MARGIN, footerTop, hairlinePaint)

            val footerText = if (customNote.isNotBlank()) customNote else contactLine
            if (footerText.isNotBlank()) {
                c.drawText(
                    trimToWidth(footerText, inkMuted, CONTENT_WIDTH - 48f),
                    MARGIN,
                    footerTop + 16f,
                    inkMuted
                )
            }
            if (pNum > 1) {
                val pageRight = Paint(inkMuted).apply { textAlign = Paint.Align.RIGHT }
                c.drawText("$pNum", PAGE_WIDTH - MARGIN, footerTop + 16f, pageRight)
            }
        }

        // ==================== 1. CLEAN MATTE CHARCOAL HEADER ====================
        val headerHeight = 112f
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, charcoalPaint)

        // Left: Minimal Monogram + Business Identity
        val crestTop = 22f
        val crestSize = 40f
        val crestRect = RectF(MARGIN, crestTop, MARGIN + crestSize, crestTop + crestSize)
        canvas.drawRoundRect(crestRect, 8f, 8f, slateDarkPaint)
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(extractMonogram(businessName), crestRect.centerX(), crestRect.centerY() + 5.2f, monoPaint)

        val brandX = MARGIN + crestSize + 12f
        val brandMaxW = CONTENT_WIDTH * 0.56f
        canvas.drawText(trimToWidth(businessName, brandWhitePaint, brandMaxW), brandX, crestTop + 16f, brandWhitePaint)

        var hy = crestTop + 31f
        val bizContact = listOf(settings.phone.trim(), settings.email.trim())
            .filter { it.isNotBlank() }
            .joinToString("  ·  ")
        if (bizContact.isNotBlank()) {
            canvas.drawText(trimToWidth(bizContact, headerMetaPaint, brandMaxW), brandX, hy, headerMetaPaint)
            hy += 13f
        }
        val bizLocTin = listOf(
            settings.address.trim(),
            settings.tin.trim().takeIf { it.isNotBlank() }?.let { "TIN: $it" }.orEmpty()
        ).filter { it.isNotBlank() }.joinToString("  ·  ")
        if (bizLocTin.isNotBlank()) {
            canvas.drawText(trimToWidth(bizLocTin, headerMetaPaint, brandMaxW), brandX, hy, headerMetaPaint)
        }

        // Right: Invoice Title, Number & Matte Status Pill (No redundant eyebrow text)
        canvas.drawText(
            tr(language, "ANKARA", "INVOICE"),
            PAGE_WIDTH - MARGIN,
            crestTop + 20f,
            docHeroRight
        )
        canvas.drawText(
            "#${inv.number}",
            PAGE_WIDTH - MARGIN,
            crestTop + 36f,
            invNumRight
        )

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badge.inkColor
            textSize = 8.0f
            letterSpacing = 0.05f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pillW = (badgeTextPaint.measureText(badge.label) + 22f).coerceAtLeast(66f)
        val pillRect = RectF(PAGE_WIDTH - MARGIN - pillW, crestTop + 44f, PAGE_WIDTH - MARGIN, crestTop + 63f)
        canvas.drawRoundRect(pillRect, 9.5f, 9.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badge.bgColor })
        canvas.drawText(badge.label, pillRect.left + 11f, pillRect.centerY() + 2.8f, badgeTextPaint)

        // ==================== 2. CLEAN CLIENT & DETAILS BLOCK ====================
        val cardTop = headerHeight + 16f
        val leftColCardW = CONTENT_WIDTH * 0.58f
        val rightColCardW = CONTENT_WIDTH - leftColCardW

        val clientContactLines = buildList {
            if (inv.customerPhone.isNotBlank()) add(inv.customerPhone.trim())
            if (inv.customerEmail.isNotBlank()) add(inv.customerEmail.trim())
            if (inv.customerAddress.isNotBlank()) {
                addAll(wrapText(inv.customerAddress.trim(), inkBody, leftColCardW - 28f, maxLines = 2))
            }
        }
        val infoCardHeight = maxOf(86f, 52f + (clientContactLines.size * 13.5f))
        val infoCardRect = RectF(MARGIN, cardTop, PAGE_WIDTH - MARGIN, cardTop + infoCardHeight)

        canvas.drawRoundRect(infoCardRect, 8f, 8f, whitePaint)
        val detailsPanelLeft = infoCardRect.left + leftColCardW
        val detailsPanelRect = RectF(detailsPanelLeft, infoCardRect.top, infoCardRect.right, infoCardRect.bottom)
        val detailsPanelPath = Path().apply {
            addRoundRect(detailsPanelRect, floatArrayOf(0f, 0f, 8f, 8f, 8f, 8f, 0f, 0f), Path.Direction.CW)
        }
        canvas.drawPath(detailsPanelPath, surfacePaint)
        canvas.drawLine(detailsPanelLeft, infoCardRect.top + 10f, detailsPanelLeft, infoCardRect.bottom - 10f, hairlinePaint)
        canvas.drawRoundRect(infoCardRect, 8f, 8f, borderPaint)

        // Left: Customer
        canvas.drawText(tr(language, "MTEJA", "BILL TO"), infoCardRect.left + 14f, infoCardRect.top + 19f, sectionLabelPaint)
        var cY = infoCardRect.top + 36f
        val custTitlePaint = Paint(inkBold).apply { textSize = 12.8f }
        canvas.drawText(
            trimToWidth(inv.customerName.ifBlank { "—" }, custTitlePaint, leftColCardW - 26f),
            infoCardRect.left + 14f,
            cY,
            custTitlePaint
        )
        cY += 15f
        clientContactLines.forEach { line ->
            canvas.drawText(trimToWidth(line, inkBody, leftColCardW - 26f), infoCardRect.left + 14f, cY, inkBody)
            cY += 13.5f
        }

        // Right: Essential Invoice Dates & Number Only
        val detailX = detailsPanelLeft + 14f
        val detailRightX = infoCardRect.right - 14f
        canvas.drawText(tr(language, "TAARIFA", "DETAILS"), detailX, infoCardRect.top + 19f, sectionLabelPaint)

        var dY = infoCardRect.top + 36f
        val metaLbl = Paint(inkMuted).apply { textSize = 8.5f }
        val metaValRight = Paint(inkBody).apply {
            textSize = 9.0f
            color = Color.parseColor(HEX_INK_PRIMARY)
            textAlign = Paint.Align.RIGHT
        }

        fun drawDetailRow(label: String, value: String) {
            canvas.drawText(label, detailX, dY, metaLbl)
            canvas.drawText(trimToWidth(value, metaValRight, rightColCardW * 0.56f), detailRightX, dY, metaValRight)
            dY += 15f
        }

        drawDetailRow(tr(language, "Namba", "Invoice #"), "#${inv.number}")
        drawDetailRow(
            tr(language, "Tarehe", "Date"),
            FormatUtils.formatDateWithTime(inv.issueDate, inv.createdAt, language)
        )
        if (inv.dueDate.isNotBlank()) {
            drawDetailRow(tr(language, "Mwisho", "Due"), inv.dueDate)
        }

        // ==================== 3. CLEAN LINE-ITEMS TABLE (CIRCLE BULLETS, NON-BOLD) ====================
        var y = infoCardRect.bottom + 16f

        val colBulletCenterX = MARGIN + 18f
        val colDescX = MARGIN + 34f
        val descMaxWidth = 248f
        val colQtyRight = 384f
        val colPriceRight = 468f
        val colTotalRight = PAGE_WIDTH - MARGIN - 14f

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            val hRect = RectF(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 28f)
            val headerPath = Path().apply {
                addRoundRect(hRect, floatArrayOf(8f, 8f, 8f, 8f, 0f, 0f, 0f, 0f), Path.Direction.CW)
            }
            c.drawPath(headerPath, charcoalPaint)

            val ty = topY + 17.5f
            c.drawText(tr(language, "MAELEZO", "DESCRIPTION"), colDescX, ty, tableHeaderPaint)
            c.drawText(tr(language, "IDADI", "QTY"), colQtyRight, ty, tableHeaderRight)
            c.drawText(tr(language, "BEI ($currency)", "PRICE ($currency)"), colPriceRight, ty, tableHeaderRight)
            c.drawText(tr(language, "JUMLA ($currency)", "TOTAL ($currency)"), colTotalRight, ty, tableHeaderRight)
            return topY + 28f
        }

        fun drawContinuationHeader(c: Canvas): Float {
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 38f, charcoalPaint)
            val cb = Paint(brandWhitePaint).apply { textSize = 11.5f }
            val cn = Paint(invNumRight).apply { textSize = 9.6f }
            c.drawText(businessName.take(40), MARGIN, 24f, cb)
            c.drawText("#${inv.number}", PAGE_WIDTH - MARGIN, 24f, cn)
            return drawTableHeader(c, 50f)
        }

        var tableBlockTop = y
        y = drawTableHeader(canvas, y)

        val items = invoiceWithItems.orderedItems
        val itemsEvenBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val itemsOddBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_ZEBRA) }
        val labourRowEvenBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_LABOUR_TINT) }
        val labourRowOddBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_LABOUR_ALT) }
        val itemsBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_BORDER)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }

        val labourSplit = invoiceWithItems.labourSplit
        val showSplitSections = labourSplit.hasBothMaterialAndLabour

        // Calm Matte Section Banners (Materials vs Labour Charge — zero bright/glaring colors)
        val matBannerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EDF0F4") }
        val labBannerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E3E7ED") }
        val bannerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_INK_PRIMARY)
            textSize = 8.8f
            letterSpacing = 0.04f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bannerSubtotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_INK_PRIMARY)
            textSize = 9.0f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        fun ensureTableSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 100f) {
                canvas.drawRoundRect(RectF(MARGIN, tableBlockTop, PAGE_WIDTH - MARGIN, y), 8f, 8f, itemsBorderPaint)
                drawFooter(canvas, pageNumber)
                doc.finishCurrentPage(language)
                pageNumber++
                canvas = doc.startAdaptivePage(pageNumber, Color.WHITE)
                tableBlockTop = 50f
                y = drawContinuationHeader(canvas)
            }
        }

        fun drawSectionBanner(title: String, subtotalLabel: String, isLabourSection: Boolean) {
            val bannerHeight = 26f
            ensureTableSpace(bannerHeight + 34f)
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + bannerHeight)
            canvas.drawRect(rect, if (isLabourSection) labBannerBg else matBannerBg)
            canvas.drawRect(MARGIN, y, MARGIN + 3.5f, y + bannerHeight, if (isLabourSection) charcoalPaint else slateMidPaint)
            val textY = y + 16.5f
            canvas.drawText(title, MARGIN + 12f, textY, bannerTitlePaint)
            canvas.drawText(subtotalLabel, colTotalRight, textY, bannerSubtotalPaint)
            canvas.drawLine(MARGIN, y + bannerHeight, PAGE_WIDTH - MARGIN, y + bannerHeight, hairlinePaint)
            y += bannerHeight
        }

        fun drawItemRows(
            sectionItems: List<InvoiceItemEntity>,
            isFinalSection: Boolean,
            forceLabourStyle: Boolean = false
        ) {
            sectionItems.forEachIndexed { localIdx, item ->
                val isLabour = forceLabourStyle || item.isLabourCharge
                val descLines = wrapText(item.description.ifBlank { "—" }, itemDescRegular, descMaxWidth, maxLines = 3)
                val rowHeight = maxOf(32f, 16f + (descLines.size * 13.5f))
                ensureTableSpace(rowHeight)

                val rowRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight)
                val rowBgPaint = if (isLabour) {
                    if (localIdx % 2 == 1) labourRowOddBg else labourRowEvenBg
                } else {
                    if (localIdx % 2 == 1) itemsOddBgPaint else itemsEvenBgPaint
                }
                val isLastOnTable = isFinalSection && localIdx == sectionItems.lastIndex
                if (isLastOnTable) {
                    val bottomRoundedPath = Path().apply {
                        addRoundRect(rowRect, floatArrayOf(0f, 0f, 0f, 0f, 8f, 8f, 8f, 8f), Path.Direction.CW)
                    }
                    canvas.drawPath(bottomRoundedPath, rowBgPaint)
                } else {
                    canvas.drawRect(rowRect, rowBgPaint)
                }

                if (isLabour) {
                    canvas.drawRect(MARGIN, y, MARGIN + 2.8f, y + rowHeight, charcoalPaint)
                }

                // Clean small circle bullet (NO number, NO bold)
                val firstLineY = y + 19.5f
                canvas.drawCircle(
                    colBulletCenterX,
                    firstLineY - 3.2f,
                    3.0f,
                    if (isLabour) labourBulletCircleFill else bulletCircleFill
                )

                descLines.forEachIndexed { lineIdx, line ->
                    canvas.drawText(line, colDescX, firstLineY + (lineIdx * 13.5f), itemDescRegular)
                }
                canvas.drawText(item.formattedQtyWithUnit, colQtyRight, firstLineY, itemNumRegular)
                canvas.drawText(FormatUtils.formatMoney(item.price, ""), colPriceRight, firstLineY, itemNumRegular)
                canvas.drawText(FormatUtils.formatMoney(item.lineTotal, ""), colTotalRight, firstLineY, itemNumRegular)

                if (!isLastOnTable) {
                    canvas.drawLine(MARGIN + 10f, y + rowHeight, PAGE_WIDTH - MARGIN - 10f, y + rowHeight, hairlinePaint)
                }
                y += rowHeight
            }
        }

        if (showSplitSections) {
            drawSectionBanner(
                title = tr(language, "VIFAA VYA MTEJA (MATERIALS)", "CLIENT MATERIALS"),
                subtotalLabel = FormatUtils.formatMoney(labourSplit.materialSubtotal, currency),
                isLabourSection = false
            )
            drawItemRows(labourSplit.materialItems, isFinalSection = false, forceLabourStyle = false)

            drawSectionBanner(
                title = tr(language, "LABOUR CHARGE", "LABOUR CHARGE"),
                subtotalLabel = FormatUtils.formatMoney(labourSplit.labourSubtotal, currency),
                isLabourSection = true
            )
            drawItemRows(labourSplit.labourItems, isFinalSection = true, forceLabourStyle = true)
        } else {
            if (labourSplit.hasLabourItems) {
                drawSectionBanner(
                    title = tr(language, "LABOUR CHARGE", "LABOUR CHARGE"),
                    subtotalLabel = FormatUtils.formatMoney(labourSplit.labourSubtotal, currency),
                    isLabourSection = true
                )
            } else if (labourSplit.hasMaterialItems) {
                drawSectionBanner(
                    title = tr(language, "VIFAA VYA MTEJA (MATERIALS)", "CLIENT MATERIALS"),
                    subtotalLabel = FormatUtils.formatMoney(labourSplit.materialSubtotal, currency),
                    isLabourSection = false
                )
            }
            drawItemRows(items, isFinalSection = true)
        }

        // Crisp outer frame around the items table
        canvas.drawRoundRect(RectF(MARGIN, tableBlockTop, PAGE_WIDTH - MARGIN, y), 8f, 8f, itemsBorderPaint)

        // ==================== 4. CLEAN PAYMENT DETAILS (OPTIONAL) & TOTALS ====================
        y += 16f

        val paymentLines = settings.paymentDetails
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .flatMap { wrapText(it, inkBody, (CONTENT_WIDTH * 0.48f) - 28f, maxLines = 2) }
            .take(5)
        val customNote = inv.notes.trim()
        val noteLines = if (customNote.isNotBlank()) {
            wrapText(customNote, inkMuted, (CONTENT_WIDTH * 0.48f) - 24f, maxLines = 3)
        } else {
            emptyList()
        }
        val hasLeftInfo = paymentLines.isNotEmpty() || noteLines.isNotEmpty()

        val hasTaxOrDiscount = invoiceWithItems.effectiveDiscount > 0.0 || inv.vatRate > 0.0
        val summaryRowCount = (if (showSplitSections) 2 else 0) +
            (if (hasTaxOrDiscount) 1 else 0) +
            (if (invoiceWithItems.effectiveDiscount > 0.0) 1 else 0) +
            (if (inv.vatRate > 0.0) 1 else 0) +
            (if (inv.amountPaid > 0.005) 1 else 0)
        val totalsCardH = 104f + (summaryRowCount * 21f)

        val payCardHeight = if (hasLeftInfo) {
            val pBlock = if (paymentLines.isNotEmpty()) 26f + (paymentLines.size * 13.5f) else 0f
            val nBlock = if (noteLines.isNotEmpty()) 24f + (noteLines.size * 12.5f) else 0f
            maxOf(totalsCardH, 24f + pBlock + nBlock)
        } else {
            0f
        }

        val neededBottomH = maxOf(totalsCardH, payCardHeight) + 20f
        if (y + neededBottomH > PAGE_HEIGHT - 44f) {
            drawFooter(canvas, pageNumber)
            doc.finishCurrentPage(language)
            pageNumber++
            canvas = doc.startAdaptivePage(pageNumber, Color.WHITE)
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 38f, charcoalPaint)
            canvas.drawText(businessName.take(40), MARGIN, 24f, Paint(brandWhitePaint).apply { textSize = 11.5f })
            canvas.drawText("#${inv.number}", PAGE_WIDTH - MARGIN, 24f, Paint(invNumRight).apply { textSize = 9.6f })
            y = 54f
        }

        val bottomStartY = y
        val leftColW = CONTENT_WIDTH * 0.48f
        val rightColLeft = MARGIN + leftColW + 18f
        val rightColW = CONTENT_WIDTH - leftColW - 18f

        // --- Optional Left Column (Shown ONLY if user entered payment details or notes) ---
        if (hasLeftInfo) {
            val payRect = RectF(MARGIN, bottomStartY, MARGIN + leftColW, bottomStartY + payCardHeight)
            canvas.drawRoundRect(payRect, 8f, 8f, surfacePaint)
            canvas.drawRoundRect(payRect, 8f, 8f, borderPaint)

            var py = payRect.top + 20f
            if (paymentLines.isNotEmpty()) {
                canvas.drawText(tr(language, "MALIPO", "PAYMENT"), payRect.left + 14f, py, sectionLabelPaint)
                py += 15f
                paymentLines.forEach { line ->
                    canvas.drawCircle(payRect.left + 17f, py - 3f, 2.2f, slateMidPaint)
                    canvas.drawText(line, payRect.left + 24f, py, inkBody)
                    py += 13.5f
                }
                py += 8f
            }
            if (noteLines.isNotEmpty()) {
                canvas.drawText(tr(language, "MAELEZO", "NOTES"), payRect.left + 14f, py, sectionLabelPaint)
                py += 14f
                noteLines.forEach { line ->
                    canvas.drawText(line, payRect.left + 14f, py, inkMuted)
                    py += 12.5f
                }
            }
        }

        // --- Right Column: Matte Summary & Grand Total Card ---
        val totalsRect = RectF(rightColLeft, bottomStartY, PAGE_WIDTH - MARGIN, bottomStartY + totalsCardH)
        canvas.drawRoundRect(totalsRect, 8f, 8f, whitePaint)
        canvas.drawRoundRect(totalsRect, 8f, 8f, borderPaint)

        var sy = totalsRect.top + 22f
        val sumLblPaint = Paint(inkBody).apply { textSize = 9.2f }
        val sumValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_INK_PRIMARY)
            textSize = 9.4f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sumLabourLblPaint = Paint(inkBold).apply {
            textSize = 9.2f
            color = Color.parseColor(HEX_INK_PRIMARY)
        }
        val sumLabourValPaint = Paint(rightBold).apply {
            textSize = 9.4f
            color = Color.parseColor(HEX_INK_PRIMARY)
        }
        val labStripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_LABOUR_TINT) }
        val grandBandBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(HEX_SURFACE) }

        fun drawTotalLine(label: String, value: String) {
            canvas.drawText(label, totalsRect.left + 14f, sy, sumLblPaint)
            canvas.drawText(value, totalsRect.right - 14f, sy, sumValPaint)
            sy += 20f
        }

        if (showSplitSections) {
            drawTotalLine(
                tr(language, "Vifaa vya Mteja", "Client Materials"),
                FormatUtils.formatMoney(labourSplit.materialSubtotal, currency)
            )
            val labRowRect = RectF(totalsRect.left + 8f, sy - 13f, totalsRect.right - 8f, sy + 6f)
            canvas.drawRoundRect(labRowRect, 5f, 5f, labStripPaint)
            canvas.drawRect(labRowRect.left, labRowRect.top, labRowRect.left + 3f, labRowRect.bottom, charcoalPaint)
            canvas.drawText(tr(language, "Labour Charge", "Labour Charge"), totalsRect.left + 16f, sy, sumLabourLblPaint)
            canvas.drawText(FormatUtils.formatMoney(labourSplit.labourSubtotal, currency), totalsRect.right - 14f, sy, sumLabourValPaint)
            sy += 22f
        }

        if (hasTaxOrDiscount) {
            drawTotalLine(tr(language, "Jumla Ndogo", "Subtotal"), FormatUtils.formatMoney(invoiceWithItems.subtotal, currency))
        }
        if (invoiceWithItems.effectiveDiscount > 0.0) {
            drawTotalLine(
                tr(language, "Punguzo", "Discount"),
                "-${FormatUtils.formatMoney(invoiceWithItems.effectiveDiscount, currency)}"
            )
        }
        if (inv.vatRate > 0.0) {
            drawTotalLine(
                "VAT (${formatQty(inv.vatRate)}%)",
                FormatUtils.formatMoney(invoiceWithItems.vatAmount, currency)
            )
        }

        // Clean ONE Grand Total Strip (Matte neutral surface, bold total)
        val grandRect = RectF(totalsRect.left + 8f, sy - 13f, totalsRect.right - 8f, sy + 11f)
        canvas.drawRoundRect(grandRect, 6f, 6f, grandBandBg)
        canvas.drawRoundRect(grandRect, 6f, 6f, borderPaint)
        val grandLblPaint = Paint(inkBold).apply { textSize = 10.2f }
        val grandValPaint = Paint(rightBold).apply { textSize = 11.2f }
        canvas.drawText(tr(language, "JUMLA KUU", "TOTAL"), totalsRect.left + 14f, sy + 2.5f, grandLblPaint)
        canvas.drawText(FormatUtils.formatMoney(invoiceWithItems.total, currency), totalsRect.right - 14f, sy + 2.5f, grandValPaint)
        sy += 24f

        if (inv.amountPaid > 0.005) {
            drawTotalLine(
                tr(language, "Imelipwa", "Paid"),
                "-${FormatUtils.formatMoney(inv.amountPaid, currency)}"
            )
        }

        // Matte Charcoal Final Balance Bar
        val finalBarRect = RectF(totalsRect.left, totalsRect.bottom - 36f, totalsRect.right, totalsRect.bottom)
        val finalBarPath = Path().apply {
            addRoundRect(finalBarRect, floatArrayOf(0f, 0f, 0f, 0f, 8f, 8f, 8f, 8f), Path.Direction.CW)
        }
        canvas.drawPath(finalBarPath, if (isSettled) slateDarkPaint else charcoalPaint)

        val finalLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(HEX_HEADER_SUB)
            textSize = 8.4f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val finalBalText = FormatUtils.formatMoney(invoiceWithItems.balance, currency)
        val finalValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = fitTextSize(finalBalText, rightColW * 0.56f, 12.0f, 9.5f)
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            if (isSettled) tr(language, "IMELIPWA", "PAID") else tr(language, "SALIO", "BALANCE"),
            finalBarRect.left + 14f,
            finalBarRect.centerY() + 3.2f,
            finalLblPaint
        )
        canvas.drawText(finalBalText, finalBarRect.right - 14f, finalBarRect.centerY() + 3.8f, finalValPaint)

        drawFooter(canvas, pageNumber)
        doc.finishCurrentPage(language)
        return doc.toByteArrayAndClose()
    }

    private fun fitTextSize(text: String, maxWidth: Float, maxSize: Float, minSize: Float): Float {
        var size = maxSize
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = size
        }
        while (size > minSize && p.measureText(text) > maxWidth) {
            size -= 0.5f
            p.textSize = size
        }
        return size
    }

    private fun extractMonogram(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
            words.size == 1 && words[0].length >= 2 -> words[0].substring(0, 2).uppercase(Locale.US)
            words.size == 1 -> words[0].first().uppercaseChar().toString()
            else -> "MD"
        }
    }

    private fun resolveStatusBadge(item: InvoiceWithItems, language: AppLanguage): BadgePalette = when {
        item.isPaid -> BadgePalette(
            label = tr(language, "IMELIPWA", "PAID"),
            bgColor = Color.parseColor(HEX_STATUS_NEUTRAL_BG),
            inkColor = Color.parseColor(HEX_STATUS_NEUTRAL_INK)
        )
        item.isDraft -> BadgePalette(
            label = tr(language, "RASIMU", "DRAFT"),
            bgColor = Color.parseColor(HEX_STATUS_NEUTRAL_BG),
            inkColor = Color.parseColor(HEX_STATUS_NEUTRAL_INK)
        )
        item.isOverdue -> BadgePalette(
            label = tr(language, "IMECHELEWA", "OVERDUE"),
            bgColor = Color.parseColor(HEX_STATUS_MUTED_OVERDUE_BG),
            inkColor = Color.parseColor(HEX_STATUS_MUTED_OVERDUE_INK)
        )
        item.isPartial -> BadgePalette(
            label = tr(language, "AWAMU", "PARTIAL"),
            bgColor = Color.parseColor(HEX_STATUS_MUTED_WARN_BG),
            inkColor = Color.parseColor(HEX_STATUS_MUTED_WARN_INK)
        )
        else -> BadgePalette(
            label = tr(language, "INADAIWA", "DUE"),
            bgColor = Color.parseColor(HEX_STATUS_NEUTRAL_BG),
            inkColor = Color.parseColor(HEX_STATUS_NEUTRAL_INK)
        )
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int = 3): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        val words = clean.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines += current.toString()
                    if (lines.size >= maxLines) break
                    current = StringBuilder(word)
                } else {
                    lines += trimToWidth(word, paint, maxWidth)
                    if (lines.size >= maxLines) break
                    current = StringBuilder()
                }
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines += trimToWidth(current.toString(), paint, maxWidth)
        }
        return lines
    }

    private fun trimToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    fun printInvoicePdf(context: Context, title: String, pdfBytes: ByteArray): Boolean {
        return PdfPrintHelper.printPdfBytes(
            context = context,
            jobTitle = title,
            pdfBytes = pdfBytes
        )
    }

    private fun formatQty(qty: Double): String =
        if (qty % 1.0 == 0.0) qty.toInt().toString() else String.format(Locale.US, "%.2f", qty)
}
