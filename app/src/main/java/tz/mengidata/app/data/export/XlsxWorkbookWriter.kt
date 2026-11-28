package tz.mengidata.app.data.export

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Semantic matte styles mapped directly to OpenXML cellXfs indices in [XlsxWorkbookWriter].
 * Zero-Green palette strictly enforced across every fill and ink color.
 */
enum class ExcelCellStyle(
    val xfIndex: Int,
    val fillHex: Long,
    val textHex: Long,
    val accentHex: Long,
    val isBold: Boolean = false,
    val isNumeric: Boolean = false
) {
    DEFAULT(0, 0xFFFFFFFFL, 0xFF141D28L, 0xFF75808EL, false, false),
    TITLE(1, 0xFF141D28L, 0xFFFFFFFFL, 0xFFB68E5DL, true, false),
    HEADER(2, 0xFF253447L, 0xFFFFFFFFL, 0xFFB68E5DL, true, false),
    MONEY_IN(3, 0xFFE8EFF7L, 0xFF1F4268L, 0xFF24476EL, true, false),
    MONEY_IN_NUM(4, 0xFFE8EFF7L, 0xFF1F4268L, 0xFF24476EL, true, true),
    HIGH_BILL(5, 0xFFF0ECF7L, 0xFF4A3D63L, 0xFF5D4C7AL, true, false),
    HIGH_BILL_NUM(6, 0xFFF0ECF7L, 0xFF4A3D63L, 0xFF5D4C7AL, true, true),
    BILL(7, 0xFFF5EFE6L, 0xFF5B432AL, 0xFF8C6A43L, false, false),
    BILL_NUM(8, 0xFFF5EFE6L, 0xFF5B432AL, 0xFF8C6A43L, true, true),
    EXPENSE(9, 0xFFF6EBEBL, 0xFF6D3C3CL, 0xFF7E4949L, false, false),
    EXPENSE_NUM(10, 0xFFF6EBEBL, 0xFF6D3C3CL, 0xFF7E4949L, true, true),
    SAVINGS(11, 0xFFEAE6F3L, 0xFF483E69L, 0xFF4E446BL, true, false),
    SAVINGS_NUM(12, 0xFFEAE6F3L, 0xFF483E69L, 0xFF4E446BL, true, true),
    HOUSEHOLD(13, 0xFFE6EDF4L, 0xFF2F4964L, 0xFF3A526EL, true, false),
    HOUSEHOLD_NUM(14, 0xFFE6EDF4L, 0xFF2F4964L, 0xFF3A526EL, true, true),
    TOTAL(15, 0xFFE2E8F0L, 0xFF141D28L, 0xFFB68E5DL, true, false),
    TOTAL_NUM(16, 0xFFE2E8F0L, 0xFF141D28L, 0xFFB68E5DL, true, true),
    SUBTLE(17, 0xFFFAF8F4L, 0xFF495666L, 0xFF75808EL, false, false),
    SUBTITLE(18, 0xFFF4EDE1L, 0xFF73532CL, 0xFFB68E5DL, true, false),
    ZEBRA_ALT(19, 0xFFFAF8F4L, 0xFF141D28L, 0xFF75808EL, false, false)
}

data class ExcelCellModel(
    val textValue: String = "",
    val numericValue: Double? = null,
    val style: ExcelCellStyle = ExcelCellStyle.DEFAULT
) {
    val isNumber: Boolean get() = numericValue != null && numericValue.isFinite()

    companion object {
        fun text(value: String, style: ExcelCellStyle = ExcelCellStyle.DEFAULT): ExcelCellModel =
            ExcelCellModel(textValue = value, numericValue = null, style = style)

        fun number(value: Double, formattedText: String, style: ExcelCellStyle): ExcelCellModel =
            ExcelCellModel(
                textValue = formattedText,
                numericValue = if (value.isFinite()) value else 0.0,
                style = style
            )
    }
}

data class ExcelRowModel(
    val cells: List<ExcelCellModel>,
    val isHeaderRow: Boolean = false,
    val rowHeightPt: Int? = null
)

data class ExcelSheetModel(
    val name: String,
    val rows: List<ExcelRowModel>,
    val freezeFirstRow: Boolean = false,
    val freezeRowsCount: Int = if (freezeFirstRow) 1 else 0,
    val mergedRanges: List<String> = emptyList(),
    val subtitle: String = "",
    val accentHex: Long = 0xFF24476EL
)

/**
 * Pure-Kotlin zero-dependency OpenXML (.xlsx) workbook generator using [ZipOutputStream].
 * Produces 100% standards-compliant Excel .xlsx files with merged executive title banners,
 * wrapped readable text, calibrated column widths, frozen headers, matte semantic colors,
 * and `#,##0.00` numeric formatting.
 */
object XlsxWorkbookWriter {

    const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun writeWorkbookBytes(sheets: List<ExcelSheetModel>): ByteArray {
        val safeSheets = sanitizeSheetNames(
            if (sheets.isEmpty()) listOf(ExcelSheetModel("Summary", emptyList())) else sheets
        )
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            writeZipText(zip, "[Content_Types].xml", buildContentTypesXml(safeSheets.size))
            writeZipText(zip, "_rels/.rels", buildRootRelsXml())
            writeZipText(zip, "xl/workbook.xml", buildWorkbookXml(safeSheets))
            writeZipText(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(safeSheets.size))
            writeZipText(zip, "xl/styles.xml", buildStylesXml())
            safeSheets.forEachIndexed { idx, sheet ->
                writeZipText(zip, "xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(sheet))
            }
        }
        return baos.toByteArray()
    }

    private fun writeZipText(zip: ZipOutputStream, entryName: String, xmlContent: String) {
        zip.putNextEntry(ZipEntry(entryName))
        zip.write(xmlContent.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun sanitizeSheetNames(sheets: List<ExcelSheetModel>): List<ExcelSheetModel> {
        val used = HashSet<String>()
        return sheets.mapIndexed { idx, sheet ->
            val cleaned = sheet.name
                .replace(Regex("[:\\\\/?*\\[\\]]"), "_")
                .trim()
                .trim('\'')
                .ifBlank { "Sheet${idx + 1}" }
            var candidate = cleaned.take(31)
            var counter = 2
            while (!used.add(candidate.lowercase(Locale.ROOT))) {
                val suffix = "_$counter"
                candidate = cleaned.take((31 - suffix.length).coerceAtLeast(1)) + suffix
                counter++
            }
            sheet.copy(name = candidate)
        }
    }

    private fun buildContentTypesXml(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""").append('\n')
        sb.append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""").append('\n')
        sb.append("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""").append('\n')
        sb.append("""  <Default Extension="xml" ContentType="application/xml"/>""").append('\n')
        sb.append("""  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""").append('\n')
        sb.append("""  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""").append('\n')
        for (i in 1..sheetCount) {
            sb.append("""  <Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""").append('\n')
        }
        sb.append("""</Types>""")
        return sb.toString()
    }

    private fun buildRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun buildWorkbookXml(sheets: List<ExcelSheetModel>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""").append('\n')
        sb.append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""").append('\n')
        sb.append("""  <sheets>""").append('\n')
        sheets.forEachIndexed { idx, sheet ->
            sb.append("""    <sheet name="${escapeXmlAttr(sheet.name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""").append('\n')
        }
        sb.append("""  </sheets>""").append('\n')
        sb.append("""</workbook>""")
        return sb.toString()
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""").append('\n')
        sb.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""").append('\n')
        for (i in 1..sheetCount) {
            sb.append("""  <Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""").append('\n')
        }
        sb.append("""  <Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""").append('\n')
        sb.append("""</Relationships>""")
        return sb.toString()
    }

    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0.00"/>
  </numFmts>
  <fonts count="12">
    <font><sz val="10"/><color rgb="FF141D28"/><name val="Calibri"/></font>
    <font><b/><sz val="13"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF1F4268"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF4A3D63"/><name val="Calibri"/></font>
    <font><sz val="10"/><color rgb="FF5B432A"/><name val="Calibri"/></font>
    <font><sz val="10"/><color rgb="FF6D3C3C"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF483E69"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF2F4964"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF141D28"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF73532C"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF6D3C3C"/><name val="Calibri"/></font>
  </fonts>
  <fills count="14">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF141D28"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF253447"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE8EFF7"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF0ECF7"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF5EFE6"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF6EBEB"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEAE6F3"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE6EDF4"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE2E8F0"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFAF8F4"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF4EDE1"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFFFFFF"/></patternFill></fill>
  </fills>
  <borders count="4">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border><left style="thin"><color rgb="FFE2DDD2"/></left><right style="thin"><color rgb="FFE2DDD2"/></right><top style="thin"><color rgb="FFE2DDD2"/></top><bottom style="thin"><color rgb="FFE2DDD2"/></bottom><diagonal/></border>
    <border><left style="thin"><color rgb="FF253447"/></left><right style="thin"><color rgb="FF253447"/></right><top style="medium"><color rgb="FFB68E5D"/></top><bottom style="double"><color rgb="FF141D28"/></bottom><diagonal/></border>
    <border><left style="thin"><color rgb="FF253447"/></left><right style="thin"><color rgb="FF253447"/></right><top style="thin"><color rgb="FF253447"/></top><bottom style="medium"><color rgb="FFB68E5D"/></bottom><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="20">
    <xf numFmtId="0" fontId="0" fillId="13" borderId="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="3" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="3" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="3" fillId="4" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="4" fillId="5" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="5" fillId="6" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="5" fillId="6" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="6" fillId="7" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="11" fillId="7" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="7" fillId="8" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="7" fillId="8" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="8" fillId="9" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="8" fillId="9" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="9" fillId="10" borderId="2" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="9" fillId="10" borderId="2" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="11" borderId="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="10" fillId="12" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="11" borderId="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
  </cellXfs>
  <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""

    private fun buildWorksheetXml(sheet: ExcelSheetModel): String {
        val maxCols = sheet.rows.maxOfOrNull { it.cells.size }?.coerceAtLeast(1) ?: 1
        val mergedRowSet = sheet.mergedRanges
            .mapNotNull { range ->
                val startRef = range.substringBefore(":")
                val rowDigits = startRef.dropWhile { it.isLetter() }.toIntOrNull()
                rowDigits?.minus(1)
            }.toSet()

        val colWidths = IntArray(maxCols) { 15 }
        sheet.rows.forEachIndexed { rIdx, row ->
            if (rIdx in mergedRowSet) return@forEachIndexed
            row.cells.forEachIndexed { cIdx, cell ->
                val len = cell.textValue.length + 6
                if (len > colWidths[cIdx]) {
                    colWidths[cIdx] = len.coerceIn(14, 46)
                }
            }
        }

        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""").append('\n')
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""").append('\n')
        sb.append("""  <sheetViews>""").append('\n')
        val splitRows = sheet.freezeRowsCount.coerceAtLeast(if (sheet.freezeFirstRow) 1 else 0)
        if (splitRows > 0 && sheet.rows.size > splitRows) {
            sb.append("""    <sheetView workbookViewId="0"><pane ySplit="$splitRows" topLeftCell="A${splitRows + 1}" activePane="bottomLeft" state="frozen"/></sheetView>""").append('\n')
        } else {
            sb.append("""    <sheetView workbookViewId="0"/>""").append('\n')
        }
        sb.append("""  </sheetViews>""").append('\n')
        sb.append("""  <sheetFormatPr defaultRowHeight="24"/>""").append('\n')
        sb.append("""  <cols>""").append('\n')
        for (c in 0 until maxCols) {
            sb.append("""    <col min="${c + 1}" max="${c + 1}" width="${colWidths[c]}" customWidth="1"/>""").append('\n')
        }
        sb.append("""  </cols>""").append('\n')
        sb.append("""  <sheetData>""").append('\n')

        sheet.rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            val ht = row.rowHeightPt ?: when {
                row.cells.firstOrNull()?.style == ExcelCellStyle.TITLE -> 34
                row.cells.firstOrNull()?.style == ExcelCellStyle.SUBTITLE -> 24
                row.isHeaderRow || row.cells.firstOrNull()?.style == ExcelCellStyle.HEADER -> 28
                row.cells.firstOrNull()?.style == ExcelCellStyle.TOTAL -> 27
                else -> 24
            }
            if (row.cells.isEmpty()) {
                sb.append("""    <row r="$rowNum" ht="12" customHeight="1"/>""").append('\n')
            } else {
                sb.append("""    <row r="$rowNum" ht="$ht" customHeight="1">""").append('\n')
                row.cells.forEachIndexed { cIdx, cell ->
                    val ref = "${columnLetters(cIdx)}$rowNum"
                    val xf = cell.style.xfIndex
                    if (cell.isNumber) {
                        val safeNum = String.format(Locale.US, "%.2f", cell.numericValue ?: 0.0)
                        sb.append("""      <c r="$ref" s="$xf"><v>$safeNum</v></c>""").append('\n')
                    } else {
                        val txt = sanitizeXmlText(cell.textValue)
                        sb.append("""      <c r="$ref" s="$xf" t="inlineStr"><is><t xml:space="preserve">${escapeXmlText(txt)}</t></is></c>""").append('\n')
                    }
                }
                sb.append("""    </row>""").append('\n')
            }
        }

        sb.append("""  </sheetData>""").append('\n')
        if (sheet.mergedRanges.isNotEmpty()) {
            sb.append("""  <mergeCells count="${sheet.mergedRanges.size}">""").append('\n')
            sheet.mergedRanges.forEach { range ->
                sb.append("""    <mergeCell ref="${escapeXmlAttr(range)}"/>""").append('\n')
            }
            sb.append("""  </mergeCells>""").append('\n')
        }
        sb.append("""</worksheet>""")
        return sb.toString()
    }

    fun columnLetters(zeroBasedIndex: Int): String {
        var idx = zeroBasedIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.append(('A'.code + (idx % 26)).toChar())
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun sanitizeXmlText(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val code = ch.code
            val valid = code == 0x9 || code == 0xA || code == 0xD || (code in 0x20..0xD7FF) || (code in 0xE000..0xFFFD)
            if (valid) sb.append(ch)
        }
        return sb.toString()
    }

    private fun escapeXmlText(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun escapeXmlAttr(raw: String): String = sanitizeXmlText(raw)
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
