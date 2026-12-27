package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.InvoiceLabourEngine
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.TransactionEntity

class InvoiceLabourEngineTest {

    @Test
    fun autoClassifiesEnglishAndSwahiliLabourChargeAndMaterialsAccurately() {
        // Labour charge variations (including "labour change" spelling)
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Labour charge"))
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Labour change"))
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Gharama za ufundi"))
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Ufundi wa kufunga CCTV"))
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Labour charge ya kufunga cable"))
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Installation & Setup"))
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Malipo ya fundi"))

        // Material / supply items
        assertEquals(InvoiceLabourEngine.TYPE_MATERIAL, InvoiceLabourEngine.classifyDescription("CCTV Camera 4MP"))
        assertEquals(InvoiceLabourEngine.TYPE_MATERIAL, InvoiceLabourEngine.classifyDescription("Cable 100m"))
        assertEquals(InvoiceLabourEngine.TYPE_MATERIAL, InvoiceLabourEngine.classifyDescription("Saruji / Cement mifuko 10"))
        assertEquals(InvoiceLabourEngine.TYPE_MATERIAL, InvoiceLabourEngine.classifyDescription("Vifaa vya umeme"))
        assertEquals(InvoiceLabourEngine.TYPE_MATERIAL, InvoiceLabourEngine.classifyDescription("Wiring cable 2.5mm"))
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Kazi ya ufundi"))
        assertEquals(InvoiceLabourEngine.TYPE_LABOUR, InvoiceLabourEngine.classifyDescription("Pesa ya fundi"))
        assertEquals(InvoiceLabourEngine.TYPE_MATERIAL, InvoiceLabourEngine.classifyDescription("Vifaa vya mteja"))
        assertEquals(InvoiceLabourEngine.TYPE_MATERIAL, InvoiceLabourEngine.classifyDescription("Client materials"))
    }

    @Test
    fun manualItemTypeOverrideTakesPriorityOverAutoDetection() {
        val forcedMaterial = InvoiceItemEntity(
            invoiceId = "inv_1",
            description = "Installation Kit",
            qty = 1.0,
            price = 150_000.0,
            itemType = InvoiceLabourEngine.TYPE_MATERIAL
        )
        val forcedLabour = InvoiceItemEntity(
            invoiceId = "inv_1",
            description = "Special Project Package",
            qty = 1.0,
            price = 250_000.0,
            itemType = InvoiceLabourEngine.TYPE_LABOUR
        )
        assertTrue(forcedMaterial.isMaterialItem)
        assertFalse(forcedMaterial.isLabourCharge)
        assertTrue(forcedLabour.isLabourCharge)
        assertFalse(forcedLabour.isMaterialItem)
    }

    @Test
    fun mixedInvoiceRecognizesOnlyLabourChargeAsRealPersonalIncomeOnFullAndPartialPayment() {
        val items = listOf(
            InvoiceItemEntity(invoiceId = "inv_mix", description = "CCTV Camera 4MP", qty = 4.0, price = 150_000.0, position = 0),
            InvoiceItemEntity(invoiceId = "inv_mix", description = "Cable & Connectors (Materials)", qty = 1.0, price = 400_000.0, position = 1),
            InvoiceItemEntity(invoiceId = "inv_mix", description = "Labour charge (Ufundi)", qty = 1.0, price = 250_000.0, position = 2)
        )
        // Total = 600,000 + 400,000 (Materials = 1,000,000) + 250,000 (Labour) = 1,250,000

        // Case 1: Fully paid
        val paidFull = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_mix",
                number = "MD-2026-01",
                customerName = "Juma Hardware",
                state = "issued",
                amountPaid = 1_250_000.0,
                linkedTxnId = "txn_labour_only"
            ),
            items = items
        )
        val fullSplit = paidFull.labourSplit
        assertTrue(fullSplit.hasBothMaterialAndLabour)
        assertEquals(1_000_000.0, fullSplit.netMaterialTotal, 0.01)
        assertEquals(250_000.0, fullSplit.netLabourTotal, 0.01)
        assertEquals(20, fullSplit.labourSharePercent)
        assertEquals(80, fullSplit.materialSharePercent)
        assertEquals(listOf("Labour charge (Ufundi)"), fullSplit.labourItemNames)
        // Only the TSh 250,000 Labour Charge is recognized as user's personal income!
        assertEquals(250_000.0, fullSplit.recognizedIncomeAmountPaid, 0.01)
        assertEquals(1_000_000.0, fullSplit.materialPortionOfPaid, 0.01)
        assertEquals(0.0, fullSplit.remainingLabourBalance, 0.01)

        // Zero-loss integrity audit verifies 0 drift when Ledger holds the TSh 250,000 Labour Charge txn
        val auditSummary = AutoAccountingEngine.computeZeroLossSummary(
            transactions = listOf(
                TransactionEntity(
                    id = "txn_labour_only",
                    type = "income",
                    date = "2026-12-06",
                    description = "Labour Charge · Ankara MD-2026-01",
                    party = "Juma Hardware",
                    category = "Malipo ya ankara",
                    amount = 250_000.0,
                    source = "invoice",
                    linkedId = "inv_mix"
                )
            ),
            bills = emptyList(),
            invoices = listOf(paidFull),
            savingsGoals = emptyList(),
            savingsLogs = emptyList()
        )
        assertEquals(0, auditSummary.missingSyncCount)
        assertEquals(250_000.0, auditSummary.totalMoneyIn, 0.01)

        // Case 2: 50% Partial payment (TSh 625,000 paid -> TSh 125,000 is Labour Charge)
        val paidHalf = paidFull.copy(invoice = paidFull.invoice.copy(amountPaid = 625_000.0))
        val halfSplit = paidHalf.labourSplit
        assertEquals(125_000.0, halfSplit.recognizedIncomeAmountPaid, 0.01)
        assertEquals(500_000.0, halfSplit.materialPortionOfPaid, 0.01)
        assertEquals(125_000.0, halfSplit.remainingLabourBalance, 0.01)
    }

    @Test
    fun pureMaterialInvoiceExcludesClientMaterialFundsFromWalletAndPersonalIncome() {
        val pureMaterials = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_sales",
                number = "MD-2026-02",
                customerName = "Amina Shop",
                state = "issued",
                amountPaid = 500_000.0
            ),
            items = listOf(
                InvoiceItemEntity(invoiceId = "inv_sales", description = "Carton of Supplies", qty = 5.0, price = 100_000.0)
            )
        )
        val split = pureMaterials.labourSplit
        assertFalse(split.hasLabourItems)
        assertTrue(split.hasMaterialItems)
        assertFalse(split.hasBothMaterialAndLabour)
        assertEquals(500_000.0, split.netMaterialTotal, 0.01)
        assertEquals(0.0, split.netLabourTotal, 0.01)
        assertEquals(0.0, split.recognizedIncomeAmountPaid, 0.01)
        assertEquals(500_000.0, split.materialPortionOfPaid, 0.01)
        assertEquals(0.0, split.remainingLabourBalance, 0.01)
    }

    @Test
    fun pureLabourInvoiceCreditsFullPaidAmountToWalletAndIncome() {
        val pureLabour = InvoiceWithItems(
            invoice = InvoiceEntity(
                id = "inv_labour",
                number = "MD-2026-03",
                customerName = "Bakari Mwita",
                state = "issued",
                amountPaid = 250_000.0
            ),
            items = listOf(
                InvoiceItemEntity(
                    invoiceId = "inv_labour",
                    description = "Labour change / Ufundi wa umeme",
                    qty = 1.0,
                    price = 250_000.0
                )
            )
        )
        val split = pureLabour.labourSplit
        assertTrue(split.hasLabourItems)
        assertFalse(split.hasMaterialItems)
        assertFalse(split.hasBothMaterialAndLabour)
        assertEquals(0.0, split.netMaterialTotal, 0.01)
        assertEquals(250_000.0, split.netLabourTotal, 0.01)
        assertEquals(250_000.0, split.recognizedIncomeAmountPaid, 0.01)
        assertEquals(0.0, split.materialPortionOfPaid, 0.01)
        assertEquals(0.0, split.remainingLabourBalance, 0.01)
    }

    @Test
    fun invoiceItemQuantityUnits_formatMeterCmDecimalAndEmptyCleanly() {
        val meterCable = InvoiceItemEntity(
            invoiceId = "inv_units",
            description = "Cable 2.5mm",
            qty = 12.5,
            unit = "Meter",
            price = 3_500.0
        )
        val cmPipe = InvoiceItemEntity(
            invoiceId = "inv_units",
            description = "PVC Pipe",
            qty = 50.0,
            unit = "cm",
            price = 800.0
        )
        val plainItem = InvoiceItemEntity(
            invoiceId = "inv_units",
            description = "Junction Box",
            qty = 3.0,
            unit = "",
            price = 5_000.0
        )

        assertEquals("12.5 Meter", meterCable.formattedQtyWithUnit)
        assertEquals("50 cm", cmPipe.formattedQtyWithUnit)
        assertEquals("3", plainItem.formattedQtyWithUnit)
        assertEquals(43_750.0, meterCable.lineTotal, 0.01)
    }
}
