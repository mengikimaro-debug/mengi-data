package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AccountAlertParser
import tz.mengidata.app.data.accounting.DetectedAccountBalance
import tz.mengidata.app.data.accounting.DetectedAccountKind

class AccountAlertParserTest {

    @Test
    fun parsesMpesaSwahiliCreditSms() {
        val alert = AccountAlertParser.parseAlert(
            senderOrTitle = "M-PESA",
            body = "BL94K82Q1X Imethibitishwa. Umepokea Tsh 150,000.00 kutoka kwa JUMA HASSAN. Salio lako jipya la M-Pesa ni Tsh 450,200.00."
        )
        assertNotNull(alert)
        assertEquals("mpesa", alert!!.provider.providerKey)
        assertEquals(DetectedAccountKind.MOBILE_MONEY, alert.provider.kind)
        assertEquals("M-Pesa", alert.provider.walletChannel)
        assertEquals(450_200.0, alert.balance, 0.01)
        assertEquals("TZS", alert.currency)
        assertEquals(150_000.0, alert.txnAmount!!, 0.01)
        assertEquals(true, alert.txnIsCredit)
        assertEquals("BL94K82Q1X", alert.reference)
    }

    @Test
    fun parsesMpesaEnglishDebitSms() {
        val alert = AccountAlertParser.parseAlert(
            senderOrTitle = "MPESA",
            body = "QR72M91P0A Confirmed. You have sent Tsh 25,000.00 to AMINA SALIM. New M-Pesa balance is Tsh 125,000.00."
        )
        assertNotNull(alert)
        assertEquals("mpesa", alert!!.provider.providerKey)
        assertEquals(125_000.0, alert.balance, 0.01)
        assertEquals(25_000.0, alert.txnAmount!!, 0.01)
        assertEquals(false, alert.txnIsCredit)
    }

    @Test
    fun parsesMixxByYasTigoPesaAirtelAndHaloPesa() {
        val mixx = AccountAlertParser.parseAlert(
            senderOrTitle = "Mixx by Yas",
            body = "Umepokea TZS 80,000 kutoka 0714000111. Salio lako jipya la Mixx ni TZS 310,500.00."
        )
        assertNotNull(mixx)
        assertEquals("tigopesa", mixx!!.provider.providerKey)
        assertEquals("Tigo Pesa", mixx.provider.walletChannel)
        assertEquals(310_500.0, mixx.balance, 0.01)

        val airtel = AccountAlertParser.parseAlert(
            senderOrTitle = "AirtelMoney",
            body = "You have received TZS 45,000.00. Available Balance: TZS 215,000.00. Ref: AM9928172."
        )
        assertNotNull(airtel)
        assertEquals("airtelmoney", airtel!!.provider.providerKey)
        assertEquals("Airtel Money", airtel.provider.walletChannel)
        assertEquals(215_000.0, airtel.balance, 0.01)

        val halo = AccountAlertParser.parseAlert(
            senderOrTitle = "HaloPesa",
            body = "Umelipa Tsh 12,000. Salio jipya: Tsh 98,400."
        )
        assertNotNull(halo)
        assertEquals("halopesa", halo!!.provider.providerKey)
        assertEquals("HaloPesa", halo.provider.walletChannel)
        assertEquals(98_400.0, halo.balance, 0.01)
        assertEquals(false, halo.txnIsCredit)
    }

    @Test
    fun parsesTanzanianBankAlertsWithMaskedAccountNumbers() {
        val crdb = AccountAlertParser.parseAlert(
            senderOrTitle = "CRDB Bank",
            body = "SimBanking: Akaunti 0152****8912 imewekwa TZS 250,000.00. Salio jipya: TZS 1,850,000.00."
        )
        assertNotNull(crdb)
        assertEquals("crdb", crdb!!.provider.providerKey)
        assertEquals(DetectedAccountKind.BANK, crdb.provider.kind)
        assertEquals("Bank", crdb.provider.walletChannel)
        assertEquals(1_850_000.0, crdb.balance, 0.01)
        assertEquals("0152****8912", crdb.accountHint)

        val nmb = AccountAlertParser.parseAlert(
            senderOrTitle = "NMB",
            body = "NMB Mkononi: Umetuma TZS 40,000.00 kutoka A/C 2011****4421. Salio lako la sasa ni TZS 920,500.00."
        )
        assertNotNull(nmb)
        assertEquals("nmb", nmb!!.provider.providerKey)
        assertEquals("Bank", nmb.provider.walletChannel)
        assertEquals(920_500.0, nmb.balance, 0.01)
        assertEquals("2011****4421", nmb.accountHint)
        assertEquals(false, nmb.txnIsCredit)

        val nbc = AccountAlertParser.parseAlert(
            senderOrTitle = "NBC Bank",
            body = "Your account 011****7732 has been credited with TZS 500,000.00. Available Balance: TZS 3,420,500.00."
        )
        assertNotNull(nbc)
        assertEquals("nbc", nbc!!.provider.providerKey)
        assertEquals(3_420_500.0, nbc.balance, 0.01)
        assertEquals(true, nbc.txnIsCredit)

        val equity = AccountAlertParser.parseAlert(
            senderOrTitle = "Equity Bank",
            body = "Account 3001****1120 debited with TZS 75,000.00. Current Balance: TZS 640,000.00."
        )
        assertNotNull(equity)
        assertEquals("equity", equity!!.provider.providerKey)
        assertEquals(640_000.0, equity.balance, 0.01)
        assertEquals(false, equity.txnIsCredit)
    }

    @Test
    fun detectsProviderFromNotificationPackageName() {
        val alert = AccountAlertParser.parseAlert(
            senderOrTitle = "Transaction Alert",
            body = "Available Balance: TZS 1,100,000.00",
            packageName = "tz.co.crdb.simbanking"
        )
        assertNotNull(alert)
        assertEquals("crdb", alert!!.provider.providerKey)
        assertEquals(1_100_000.0, alert.balance, 0.01)
    }

    @Test
    fun batchParsingAndSummaryAggregatesMultipleBanksWithoutOverwriting() {
        val rawBatch = """
            M-PESA
            Umepokea Tsh 50,000.00. Salio lako jipya la M-Pesa ni Tsh 450,000.00.

            CRDB Bank
            SimBanking A/C 0152****8912 credited TZS 100,000. Salio jipya: TZS 1,500,000.00.

            NMB Bank
            NMB Mkononi A/C 2011****4421. Salio lako la sasa ni TZS 800,000.00.
        """.trimIndent()

        val parsed = AccountAlertParser.parseBatch(rawBatch)
        assertEquals(3, parsed.size)

        val stored = parsed.map { item ->
            DetectedAccountBalance(
                id = AccountAlertParser.accountIdFor(item.provider.providerKey, item.accountHint),
                providerKey = item.provider.providerKey,
                displayName = item.provider.displayName,
                kind = item.provider.kind,
                walletChannel = item.provider.walletChannel,
                balance = item.balance,
                accountHint = item.accountHint
            )
        }

        val summary = AccountAlertParser.summarize(stored)
        assertEquals(2, summary.bankCount)
        assertEquals(1, summary.mobileMoneyCount)
        assertEquals(2_300_000.0, summary.bankTotal, 0.01)
        assertEquals(450_000.0, summary.mobileMoneyTotal, 0.01)
        assertEquals(2_750_000.0, summary.combinedTotal, 0.01)
        assertEquals(2_300_000.0, summary.channelTotals["Benki"]!!, 0.01)
        assertEquals(450_000.0, summary.channelTotals["M-Pesa"]!!, 0.01)
    }

    @Test
    fun keepsDistinctIdsForTwoAccountsAtSameBankAndLatestForSameAccount() {
        val id1 = AccountAlertParser.accountIdFor("crdb", "0152****8912")
        val id2 = AccountAlertParser.accountIdFor("crdb", "0152****3301")
        assertTrue(id1 != id2)

        val duplicateMpesaBatch = """
            M-PESA: Umepokea Tsh 20,000. Salio lako jipya la M-Pesa ni Tsh 100,000.00.

            M-PESA: Umetuma Tsh 30,000. Salio lako jipya la M-Pesa ni Tsh 70,000.00.
        """.trimIndent()
        val parsed = AccountAlertParser.parseBatch(duplicateMpesaBatch)
        assertEquals(1, parsed.size)
        assertEquals(70_000.0, parsed.first().balance, 0.01)
    }

    @Test
    fun rejectsOtpPinAndPromotionalMessagesWithoutBalance() {
        val otpSwahili = AccountAlertParser.parseAlert(
            senderOrTitle = "CRDB",
            body = "Namba yako ya siri (OTP) ya uthibitisho ni 482910. Usimpe mtu yeyote."
        )
        assertNull(otpSwahili)

        val otpEnglish = AccountAlertParser.parseAlert(
            senderOrTitle = "NMB",
            body = "Your one-time password is 918273. Do not share with anyone."
        )
        assertNull(otpEnglish)

        val promo = AccountAlertParser.parseAlert(
            senderOrTitle = "M-PESA",
            body = "Pata mkopo wa M-Pesa hadi Tsh 500,000 leo kwa kupiga *150*00#."
        )
        assertNull(promo)

        val randomChat = AccountAlertParser.parseAlert(
            senderOrTitle = "John",
            body = "Tutaonana kesho saa nne asubuhi."
        )
        assertNull(randomChat)
        assertFalse(AccountAlertParser.parseBatch("Hello world").isNotEmpty())
    }

    @Test
    fun suppressesDuplicateAutoNotificationsWithinWindow() {
        val baseTime = 1_700_000_000_000L
        val existing = DetectedAccountBalance(
            id = "mpesa",
            providerKey = "mpesa",
            displayName = "M-Pesa",
            kind = DetectedAccountKind.MOBILE_MONEY,
            walletChannel = "M-Pesa",
            balance = 450_200.0,
            lastTxnAmount = 150_000.0,
            lastReference = "BL94K82Q1X",
            sourceLabel = "auto_notification",
            updatedAtMillis = baseTime
        )

        val duplicateRepost = existing.copy(updatedAtMillis = baseTime + 15_000L)
        assertTrue(tz.mengidata.app.data.accounting.AccountBalanceVault.isDuplicateAlert(existing, duplicateRepost))

        val differentBalance = existing.copy(balance = 400_200.0, updatedAtMillis = baseTime + 15_000L)
        assertFalse(tz.mengidata.app.data.accounting.AccountBalanceVault.isDuplicateAlert(existing, differentBalance))

        val laterSameBalance = existing.copy(updatedAtMillis = baseTime + 120_000L)
        assertFalse(tz.mengidata.app.data.accounting.AccountBalanceVault.isDuplicateAlert(existing, laterSameBalance))

        val manualUpdate = existing.copy(sourceLabel = "manual", updatedAtMillis = baseTime + 5_000L)
        assertFalse(tz.mengidata.app.data.accounting.AccountBalanceVault.isDuplicateAlert(existing, manualUpdate))
    }

    @Test
    fun autoSyncToWalletDefaultsToDisabledForNotifyFirstProtection() {
        assertFalse(tz.mengidata.app.data.accounting.AccountBalanceVault.autoSyncToWallet.value)
        assertTrue(tz.mengidata.app.data.accounting.AccountBalanceVault.pendingAlerts.value.isEmpty())
    }

    @Test
    fun separatesBalanceInflowOutflowAndFeesAcrossTanzanianMobileAndBankSms() {
        // 1. Swahili passive spend ("Tsh 15,000 zimetumwa") + Ada + Tozo + Tsh. trailing dot
        val mpesaPaybill = AccountAlertParser.parseAlert(
            senderOrTitle = "M-PESA",
            body = "AB12CD34EF Imethibitishwa. Tsh 15,000.00 zimetumwa kwa LIPA NAMBA 554433 - DUKA LA MAMA. Ada ya muamala Tsh. 350.00, Tozo ya Serikali Tsh 150.00. Salio lako jipya la M-Pesa ni Tsh. 84,500.00."
        )
        assertNotNull(mpesaPaybill)
        assertEquals(84_500.0, mpesaPaybill!!.balance, 0.01)
        assertEquals(0.0, mpesaPaybill.inflowAmount, 0.01)
        assertEquals(15_000.0, mpesaPaybill.outflowAmount, 0.01)
        assertEquals(500.0, mpesaPaybill.feeAmount, 0.01)
        assertTrue(mpesaPaybill.hasExplicitBalance)

        // 2. Mixx by Yas inflow + Makato 0
        val mixxIn = AccountAlertParser.parseAlert(
            senderOrTitle = "Mixx by Yas",
            body = "Umepokea TZS 120,000 kutoka kwa HALIMA JUMA (0714000111). Makato: TZS 0. Salio lako jipya ni TZS 310,500.00."
        )
        assertNotNull(mixxIn)
        assertEquals(310_500.0, mixxIn!!.balance, 0.01)
        assertEquals(120_000.0, mixxIn.inflowAmount, 0.01)
        assertEquals(0.0, mixxIn.outflowAmount, 0.01)
        assertEquals(0.0, mixxIn.feeAmount, 0.01)
        assertEquals("HALIMA JUMA", mixxIn.counterparty)

        // 3. CRDB Bank with account number inside balance clause & separate Charges + Opening/Closing Bal
        val crdbOpeningClosing = AccountAlertParser.parseAlert(
            senderOrTitle = "CRDB",
            body = "Dear Customer, A/C 0152****8912 debited with TZS 50,000.00. Charges: TZS 1,700.00. Opening Bal: TZS 500,000.00. Avail Bal: TZS 448,300.00."
        )
        assertNotNull(crdbOpeningClosing)
        assertEquals("crdb", crdbOpeningClosing!!.provider.providerKey)
        assertEquals(448_300.0, crdbOpeningClosing.balance, 0.01)
        assertEquals(0.0, crdbOpeningClosing.inflowAmount, 0.01)
        assertEquals(50_000.0, crdbOpeningClosing.outflowAmount, 0.01)
        assertEquals(1_700.0, crdbOpeningClosing.feeAmount, 0.01)

        // 4. Standalone fee-only deduction SMS (no spend, only fee deducted)
        val nmbFeeOnly = AccountAlertParser.parseAlert(
            senderOrTitle = "NMB",
            body = "Ndugu Mteja, imekatwa Tsh 2,500.00 kama ada ya huduma ya akaunti 2011****4421. Salio lako la sasa ni TZS 197,500.00."
        )
        assertNotNull(nmbFeeOnly)
        assertEquals("nmb", nmbFeeOnly!!.provider.providerKey)
        assertEquals(197_500.0, nmbFeeOnly.balance, 0.01)
        assertEquals(0.0, nmbFeeOnly.inflowAmount, 0.01)
        assertEquals(0.0, nmbFeeOnly.outflowAmount, 0.01)
        assertEquals(2_500.0, nmbFeeOnly.feeAmount, 0.01)

        // 5. NBC exact sender & CR shorthand + Rent ("kodi ya nyumba") NOT treated as fee
        val nbcRentPay = AccountAlertParser.parseAlert(
            senderOrTitle = "NBC",
            body = "Ndugu Mteja, Umelipa kodi ya nyumba ya TZS 200,000.00 kutoka A/C 011****7732. Ada: TZS 1,500.00. Salio la akaunti 011****7732 ni TZS 1,000,000.00."
        )
        assertNotNull(nbcRentPay)
        assertEquals("nbc", nbcRentPay!!.provider.providerKey)
        assertEquals(1_000_000.0, nbcRentPay.balance, 0.01)
        assertEquals(200_000.0, nbcRentPay.outflowAmount, 0.01)
        assertEquals(1_500.0, nbcRentPay.feeAmount, 0.01)

        // 6. Bank CR SMS without explicit balance still parsed with hasExplicitBalance = false
        val noBalCredit = AccountAlertParser.parseAlert(
            senderOrTitle = "CRDB",
            body = "A/C 0152****8912 credited with TZS 300,000.00 from ZAINAB LTD Ref: CR991122."
        )
        assertNotNull(noBalCredit)
        assertFalse(noBalCredit!!.hasExplicitBalance)
        assertEquals(300_000.0, noBalCredit.inflowAmount, 0.01)
        assertEquals(0.0, noBalCredit.outflowAmount, 0.01)
        assertEquals("ZAINAB LTD", noBalCredit.counterparty)
    }

    @Test
    fun parseTransactionBatchPreservesMultipleTransactionsForSameAccount() {
        val batch = """
            M-PESA: Umepokea Tsh 100,000.00 kutoka kwa JUMA. Salio lako jipya la M-Pesa ni Tsh 250,000.00.

            M-PESA: Umetuma Tsh 30,000.00 kwa AMINA. Ada Tsh 1,000.00. Salio lako jipya la M-Pesa ni Tsh 219,000.00.
        """.trimIndent()

        val allTxns = AccountAlertParser.parseTransactionBatch(batch)
        assertEquals(2, allTxns.size)
        assertEquals(100_000.0, allTxns[0].inflowAmount, 0.01)
        assertEquals(30_000.0, allTxns[1].outflowAmount, 0.01)
        assertEquals(1_000.0, allTxns[1].feeAmount, 0.01)

        val latestByAcc = AccountAlertParser.parseBatch(batch)
        assertEquals(1, latestByAcc.size)
        assertEquals(219_000.0, latestByAcc.first().balance, 0.01)
    }

    @Test
    fun parsesRealWorldMixxSentAndReceivedCrossNetworkSmsAccurately() {
        val sentSms =
            "Umetuma TSh 1,000 kwenda kwa mpokeaji wa Airtel ZUHURAIBRAHIMUATHUMANI - 328322047. Ada TSh 50. VAT TSh 8. Salio jipya ni TSh 161,965. Muamala: 26819077100735. 27/12/26 19:12. Tafadhali subiri. Furahia Punguzo kubwa la bei unapofanya miamala ya Mixx.LKS"
        val sentAlert = AccountAlertParser.parseAlert(senderOrTitle = "", body = sentSms)
        assertNotNull(sentAlert)
        assertEquals("tigopesa", sentAlert!!.provider.providerKey)
        assertEquals("Tigo Pesa", sentAlert.provider.walletChannel)
        assertTrue(sentAlert.hasExplicitBalance)
        assertEquals(161_965.0, sentAlert.balance, 0.01)
        assertEquals(0.0, sentAlert.inflowAmount, 0.01)
        assertEquals(1_000.0, sentAlert.outflowAmount, 0.01)
        assertEquals(58.0, sentAlert.feeAmount, 0.01)
        assertEquals("26819077100735", sentAlert.reference)
        assertEquals("ZUHURAIBRAHIMUATHUMANI", sentAlert.counterparty)

        val receivedSms =
            "Hamisho la pesa limekamilika. Salio jipya TSh 190,565. Umepokea TSh 10,000 kutoka Halopesa; 255614174332 SAMSON MISANA VENANCE, kumbukumbu ya malipo.: 26405115540037. 506_6359826720981602. 26/12/26 22:58. PIN na OTP ni Siri yako! MIXX huwasiliana kwa namba 100 tu"
        val receivedAlert = AccountAlertParser.parseAlert(senderOrTitle = "", body = receivedSms)
        assertNotNull(receivedAlert)
        assertEquals("tigopesa", receivedAlert!!.provider.providerKey)
        assertTrue(receivedAlert.hasExplicitBalance)
        assertEquals(190_565.0, receivedAlert.balance, 0.01)
        assertEquals(10_000.0, receivedAlert.inflowAmount, 0.01)
        assertEquals(0.0, receivedAlert.outflowAmount, 0.01)
        assertEquals(0.0, receivedAlert.feeAmount, 0.01)
        assertEquals("26405115540037", receivedAlert.reference)
        assertEquals("SAMSON MISANA VENANCE", receivedAlert.counterparty)

        // Ensure counterparty network ("kutoka M-Pesa") does NOT beat owner wallet ("HaloPesa")
        val haloFromMpesa = AccountAlertParser.parseAlert(
            senderOrTitle = "",
            body = "Umepokea TSh 25,000 kutoka M-Pesa; 255754000111 NEEMA JOSEPH. Salio lako jipya la HaloPesa ni TSh 75,000."
        )
        assertNotNull(haloFromMpesa)
        assertEquals("halopesa", haloFromMpesa!!.provider.providerKey)
        assertEquals(25_000.0, haloFromMpesa.inflowAmount, 0.01)
        assertEquals(75_000.0, haloFromMpesa.balance, 0.01)

        // Ensure pasting both Mixx SMS separated by single newline parses both transactions cleanly
        val combinedBatch = AccountAlertParser.parseTransactionBatch("$sentSms\n$receivedSms")
        assertEquals(2, combinedBatch.size)
        assertEquals(1_000.0, combinedBatch[0].outflowAmount, 0.01)
        assertEquals(58.0, combinedBatch[0].feeAmount, 0.01)
        assertEquals(10_000.0, combinedBatch[1].inflowAmount, 0.01)
        assertEquals(190_565.0, combinedBatch[1].balance, 0.01)
    }

    @Test
    fun extractsCombinedSlashFeesEnglishBankDebitsAndPassiveSwahiliFees() {
        val slashFeeAlert = AccountAlertParser.parseAlert(
            senderOrTitle = "TIGO-PESA",
            body = "Umetuma TSh 20,000 kwenda kwa JUMA ALI. Ada/Tozo: TSh 500. Salio jipya ni TSh 80,000."
        )
        assertNotNull(slashFeeAlert)
        assertEquals(20_000.0, slashFeeAlert!!.outflowAmount, 0.01)
        assertEquals(500.0, slashFeeAlert.feeAmount, 0.01)
        assertEquals(80_000.0, slashFeeAlert.balance, 0.01)

        val bankMaintenance = AccountAlertParser.parseAlert(
            senderOrTitle = "CRDB",
            body = "A/C 0152****8912 debited with TZS 2,000.00 being Monthly Maintenance Fee. Avail Bal: TZS 198,000.00."
        )
        assertNotNull(bankMaintenance)
        assertEquals(0.0, bankMaintenance!!.outflowAmount, 0.01)
        assertEquals(2_000.0, bankMaintenance.feeAmount, 0.01)
        assertEquals(198_000.0, bankMaintenance.balance, 0.01)

        val smsAlertCharge = AccountAlertParser.parseAlert(
            senderOrTitle = "NBC",
            body = "Your account has been charged TZS 1,180.00 for SMS Alert Charges. Avail Bal: TZS 498,820.00."
        )
        assertNotNull(smsAlertCharge)
        assertEquals(0.0, smsAlertCharge!!.outflowAmount, 0.01)
        assertEquals(1_180.0, smsAlertCharge.feeAmount, 0.01)
        assertEquals(498_820.0, smsAlertCharge.balance, 0.01)

        val swahiliMonthlyFee = AccountAlertParser.parseAlert(
            senderOrTitle = "NMB",
            body = "Imekatwa TSh 1,500 kwa ajili ya huduma ya mwezi. Salio lako la sasa ni TSh 50,000."
        )
        assertNotNull(swahiliMonthlyFee)
        assertEquals(0.0, swahiliMonthlyFee!!.outflowAmount, 0.01)
        assertEquals(1_500.0, swahiliMonthlyFee.feeAmount, 0.01)
        assertEquals(50_000.0, swahiliMonthlyFee.balance, 0.01)
    }
}
