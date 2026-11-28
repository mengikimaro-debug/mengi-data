package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.export.ColorReportExporter
import tz.mengidata.app.data.export.XlsxWorkbookWriter
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

class ExcelXlsxReportTest {

    @Test
    fun generatesValidSixTabOpenXmlXlsxArchiveWithSpecialCharsEscaped() {
        val today = FormatUtils.todayIso()
        val settings = BusinessSettingsEntity(
            businessName = "Kimaro & Sons <Trading>",
            currency = "TZS"
        )
        val txns = listOf(
            TransactionEntity(
                id = "t1",
                type = "income",
                date = today,
                description = "Mauzo & Huduma",
                party = "Mteja A",
                category = "Mauzo",
                amount = 150_000.0
            ),
            TransactionEntity(
                id = "t2",
                type = "expense",
                date = today,
                description = "Usafiri",
                party = "Dereva",
                category = "Usafiri",
                amount = 25_000.0
            )
        )
        val bills = listOf(
            BillEntity(id = "b1", name = "TANESCO", amount = 45_000.0, paid = false)
        )
        val goals = listOf(
            SavingsGoalEntity(id = "g1", title = "Akiba Kuu", targetAmount = 500_000.0, currentAmount = 80_000.0)
        )
        val logs = listOf(
            SavingsLogEntity(id = "l1", savingsId = "g1", type = "deposit", amount = 80_000.0, date = today, note = "Mwanzo")
        )
        val pending = listOf(
            PendingTransactionEntity(
                id = "p1",
                type = "income",
                description = "Deni la Mteja",
                party = "Juma",
                amount = 100_000.0,
                paidAmount = 40_000.0,
                expectedDate = today
            )
        )

        val bundle = ColorReportExporter.buildColorExcelReportBundle(
            settings = settings,
            transactions = txns,
            bills = bills,
            invoices = emptyList(),
            savingsGoals = goals,
            savingsLogs = logs,
            pendingTransactions = pending,
            language = AppLanguage.SW
        )

        assertTrue(bundle.filename.endsWith(".xlsx"))
        assertEquals(XlsxWorkbookWriter.MIME_XLSX, bundle.mimeType)
        assertEquals(6, bundle.sheets.size)
        assertTrue(bundle.xlsxBytes.size > 500)

        val zipEntries = LinkedHashMap<String, String>()
        ZipInputStream(ByteArrayInputStream(bundle.xlsxBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                zipEntries[entry.name] = zis.readBytes().toString(StandardCharsets.UTF_8)
                zis.closeEntry()
            }
        }

        assertTrue(zipEntries.containsKey("[Content_Types].xml"))
        assertTrue(zipEntries.containsKey("_rels/.rels"))
        assertTrue(zipEntries.containsKey("xl/workbook.xml"))
        assertTrue(zipEntries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(zipEntries.containsKey("xl/styles.xml"))
        for (idx in 1..6) {
            assertTrue("Missing worksheet $idx", zipEntries.containsKey("xl/worksheets/sheet$idx.xml"))
        }

        val sheet1 = zipEntries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet1.contains("Kimaro &amp; Sons &lt;Trading&gt;"))
        assertTrue(sheet1.contains("""<mergeCell ref="A1:C1"/>"""))
        assertTrue(sheet1.contains("""<mergeCell ref="A2:C2"/>"""))

        val stylesXml = zipEntries.getValue("xl/styles.xml")
        assertTrue(stylesXml.contains("""wrapText="1""""))

        val sheet6 = zipEntries.getValue("xl/worksheets/sheet6.xml")
        assertTrue(sheet6.contains("Deni la Mteja"))
        assertTrue(sheet6.contains("40000.00"))
        assertTrue(sheet6.contains("60000.00"))
        assertTrue(sheet6.contains("""<mergeCell ref="A1:H1"/>"""))

        assertEquals(150_000.0, bundle.summary.totalMoneyIn, 0.01)
        assertEquals(25_000.0, bundle.summary.totalDirectExpenses, 0.01)
        assertEquals(60_000.0, bundle.summary.pendingRemaining, 0.01)
    }
}
