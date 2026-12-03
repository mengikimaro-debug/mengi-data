package tz.mengidata.app.data.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.tr
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Flexible multi-device & multi-size PDF format profiles.
 * Ensures every PDF in VaultLedger™ (Invoices, Financial Statements, and Saved Public PDFs)
 * can open seamlessly on Phone, Tablet, Desktop widescreen, or A4/Letter Print at the
 * appropriate page size, aspect ratio, and readability scale depending on where it is opened.
 */
enum class PdfPageFormat(
    val key: String,
    val labelSw: String,
    val labelEn: String,
    val shortBadgeSw: String,
    val shortBadgeEn: String,
    val pageWidthPt: Int,
    val pageHeightPt: Int,
    val paperBgHex: String
) {
    AUTO_DEVICE(
        key = "auto",
        labelSw = "Auto (Kulingana na Kifaa)",
        labelEn = "Auto (Match Device)",
        shortBadgeSw = "Auto",
        shortBadgeEn = "Auto",
        pageWidthPt = 595,
        pageHeightPt = 842,
        paperBgHex = "#F8F6F1"
    ),
    PHONE_MOBILE(
        key = "phone",
        labelSw = "Simu (Phone Reader)",
        labelEn = "Phone (Mobile Reader)",
        shortBadgeSw = "Simu",
        shortBadgeEn = "Phone",
        pageWidthPt = 440,
        pageHeightPt = 780,
        paperBgHex = "#F8F6F1"
    ),
    TABLET_READER(
        key = "tablet",
        labelSw = "Tablet (4:3 Screen)",
        labelEn = "Tablet (4:3 Screen)",
        shortBadgeSw = "Tablet",
        shortBadgeEn = "Tablet",
        pageWidthPt = 680,
        pageHeightPt = 906,
        paperBgHex = "#F7F5EF"
    ),
    DESKTOP_WIDESCREEN(
        key = "desktop",
        labelSw = "Desktop (Wide / PC)",
        labelEn = "Desktop (Wide / PC)",
        shortBadgeSw = "Desktop",
        shortBadgeEn = "Desktop",
        pageWidthPt = 920,
        pageHeightPt = 1120,
        paperBgHex = "#F4F2EC"
    ),
    A4_STANDARD(
        key = "a4",
        labelSw = "A4 Rasmi (Print & PC)",
        labelEn = "Standard A4 (Print & PC)",
        shortBadgeSw = "A4",
        shortBadgeEn = "A4",
        pageWidthPt = 595,
        pageHeightPt = 842,
        paperBgHex = "#FFFFFF"
    ),
    LETTER_US(
        key = "letter",
        labelSw = "US Letter (8.5×11\")",
        labelEn = "US Letter (8.5×11\")",
        shortBadgeSw = "Letter",
        shortBadgeEn = "Letter",
        pageWidthPt = 612,
        pageHeightPt = 792,
        paperBgHex = "#FFFFFF"
    );

    val aspectRatio: Float
        get() = pageWidthPt.toFloat() / pageHeightPt.coerceAtLeast(1).toFloat()

    val dimensionsLabel: String
        get() = "${pageWidthPt}×${pageHeightPt} pt"

    fun localizedLabel(language: AppLanguage): String =
        if (language == AppLanguage.EN) labelEn else labelSw

    fun localizedShortBadge(language: AppLanguage): String =
        if (language == AppLanguage.EN) shortBadgeEn else shortBadgeSw

    companion object {
        /**
         * Automatically resolves the best physical PDF page format based on the
         * opening device's window width in dp (Phone vs Tablet/Foldable vs Desktop/PC).
         */
        fun resolveForScreenWidthDp(screenWidthDp: Int): PdfPageFormat = when {
            screenWidthDp < 600 -> PHONE_MOBILE
            screenWidthDp < 840 -> TABLET_READER
            else -> DESKTOP_WIDESCREEN
        }

        fun resolveEffectiveFormat(selected: PdfPageFormat, screenWidthDp: Int): PdfPageFormat =
            if (selected == AUTO_DEVICE) resolveForScreenWidthDp(screenWidthDp) else selected

        fun deviceCategoryLabel(screenWidthDp: Int, language: AppLanguage): String = when {
            screenWidthDp < 600 -> tr(language, "Simu (Phone)", "Phone")
            screenWidthDp < 840 -> tr(language, "Tablet / Foldable", "Tablet / Foldable")
            else -> tr(language, "Desktop / Kompyuta", "Desktop / PC")
        }
    }
}

/**
 * Multi-Size Vector PDF Canvas Wrapper.
 * Allows any PDF generator authored against the canonical 595x842 coordinate space
 * to render natively at ANY target device page dimensions (Phone 440x780, Tablet 680x906,
 * Desktop Wide 920x1120, Standard A4 595x842, or US Letter 612x792) with crisp vector scaling,
 * adaptive margins, and full-bleed background framing.
 */
class AdaptivePdfDocumentSession(
    val requestedFormat: PdfPageFormat,
    private val baseWidth: Int = 595,
    private val baseHeight: Int = 842,
    private val defaultBgColor: Int = Color.WHITE
) {
    val effectiveFormat: PdfPageFormat =
        if (requestedFormat == PdfPageFormat.AUTO_DEVICE) PdfPageFormat.A4_STANDARD else requestedFormat

    val targetWidth: Int = effectiveFormat.pageWidthPt
    val targetHeight: Int = effectiveFormat.pageHeightPt

    private val pdfDocument = PdfDocument()
    private var currentPage: PdfDocument.Page? = null

    val scaleFactor: Float
        get() {
            val sx = targetWidth.toFloat() / baseWidth.toFloat()
            val sy = targetHeight.toFloat() / baseHeight.toFloat()
            return min(sx, sy)
        }

    val offsetX: Float
        get() = (targetWidth - (baseWidth * scaleFactor)) / 2f

    val offsetY: Float
        get() = (targetHeight - (baseHeight * scaleFactor)) / 2f

    fun startAdaptivePage(pageNumber: Int, pageBgColor: Int = defaultBgColor): Canvas {
        val pageInfo = PdfDocument.PageInfo.Builder(targetWidth, targetHeight, pageNumber).create()
        val page = pdfDocument.startPage(pageInfo)
        currentPage = page
        val canvas = page.canvas

        // Fill full physical target page so widescreen/mobile margins look seamless
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pageBgColor }
        canvas.drawRect(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat(), bgPaint)

        // When rendering on Desktop Wide or Tablet, draw a subtle executive sheet frame around the page
        if (effectiveFormat == PdfPageFormat.DESKTOP_WIDESCREEN || effectiveFormat == PdfPageFormat.TABLET_READER) {
            val sheetRect = RectF(
                offsetX.coerceAtLeast(0f),
                offsetY.coerceAtLeast(0f),
                (offsetX + baseWidth * scaleFactor).coerceAtMost(targetWidth.toFloat()),
                (offsetY + baseHeight * scaleFactor).coerceAtMost(targetHeight.toFloat())
            )
            val sheetFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pageBgColor }
            canvas.drawRect(sheetRect, sheetFill)
        }

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scaleFactor, scaleFactor)
        return canvas
    }

    fun finishCurrentPage(language: AppLanguage = AppLanguage.SW) {
        val page = currentPage ?: return
        val canvas = page.canvas
        runCatching { canvas.restore() }

        // Stamp subtle format size watermark tag in outer margin if non-A4 so user knows the active profile
        if (effectiveFormat != PdfPageFormat.A4_STANDARD) {
            val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#7A8694")
                alpha = 140
                textSize = (7.0f * scaleFactor).coerceIn(5.5f, 10f)
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val badgeText = "${effectiveFormat.localizedShortBadge(language).uppercase()} · ${effectiveFormat.dimensionsLabel}"
            canvas.drawText(
                badgeText,
                targetWidth - 10f,
                targetHeight - 6f,
                tagPaint
            )
        }

        pdfDocument.finishPage(page)
        currentPage = null
    }

    fun toByteArrayAndClose(): ByteArray {
        return try {
            ByteArrayOutputStream().use { out ->
                pdfDocument.writeTo(out)
                out.toByteArray()
            }
        } finally {
            runCatching { pdfDocument.close() }
        }
    }

    fun close() {
        runCatching { pdfDocument.close() }
    }
}
