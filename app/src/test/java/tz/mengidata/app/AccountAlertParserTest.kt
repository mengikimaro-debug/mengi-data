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
}
