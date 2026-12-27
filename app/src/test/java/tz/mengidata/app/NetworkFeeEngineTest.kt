package tz.mengidata.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.FeeChannelType
import tz.mengidata.app.data.accounting.FeeOperationType
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.TanzaniaTariffSchedule
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.PeriodFilter

class NetworkFeeEngineTest {

    @Test
    fun classifyChannel_detectsMobileMoneyBanksAndCashCorrectly() {
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("M-Pesa"))
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("Tigo Pesa"))
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("Airtel Money"))
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("HaloPesa"))
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("AzamPesa"))
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("T-Pesa"))
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("Lipa Namba"))

        assertEquals(FeeChannelType.BANK, NetworkFeeEngine.classifyChannel("Benki"))
        assertEquals(FeeChannelType.BANK, NetworkFeeEngine.classifyChannel("CRDB / NMB"))
        assertEquals(FeeChannelType.BANK, NetworkFeeEngine.classifyChannel("Kadi"))

        assertEquals(FeeChannelType.NONE, NetworkFeeEngine.classifyChannel("Taslimu"))
        assertEquals(FeeChannelType.NONE, NetworkFeeEngine.classifyChannel(AutoAccountingEngine.DEPENDS_CHANNEL))

        assertTrue(NetworkFeeEngine.hasFeeByDefault("M-Pesa"))
        assertTrue(NetworkFeeEngine.hasFeeByDefault("CRDB / NMB"))
        assertFalse(NetworkFeeEngine.hasFeeByDefault("Taslimu"))
        assertFalse(NetworkFeeEngine.hasFeeByDefault(AutoAccountingEngine.DEPENDS_CHANNEL))
    }

    @Test
    fun tanzaniaTariffSchedule_matchesOfficialMinToMaxTiersAcrossProviders() {
        // Vodacom M-Pesa: min (100–999) to max (3M–5M)
        val mpesaMin = TanzaniaTariffSchedule.quote("M-Pesa", 500.0, FeeOperationType.CASH_OUT, "TZS")
        assertEquals(175.0, mpesaMin.operatorFee, 0.01)
        assertEquals(10.0, mpesaMin.governmentLevy, 0.01)
        assertEquals(185.0, mpesaMin.totalFee, 0.01)
        assertFalse(mpesaMin.exceedsSingleLimit)

        val mpesa50k = TanzaniaTariffSchedule.quote("M-Pesa", 50_000.0, FeeOperationType.CASH_OUT, "TZS")
        assertEquals(2_700.0, mpesa50k.operatorFee, 0.01)
        assertEquals(573.0, mpesa50k.governmentLevy, 0.01)
        assertEquals(3_273.0, mpesa50k.totalFee, 0.01)

        val mpesaMax = TanzaniaTariffSchedule.quote("M-Pesa", 5_000_000.0, FeeOperationType.CASH_OUT, "TZS")
        assertEquals(12_000.0, mpesaMax.totalFee, 0.01)
        assertFalse(mpesaMax.exceedsSingleLimit)

        val mpesaOverLimit = TanzaniaTariffSchedule.quote("M-Pesa", 6_000_000.0, FeeOperationType.CASH_OUT, "TZS")
        assertTrue(mpesaOverLimit.exceedsSingleLimit)
        assertEquals(5_000_000L, mpesaOverLimit.maxTransactionLimit)

        // Mixx by Yas (Tigo Pesa)
        val tigo100k = TanzaniaTariffSchedule.quote("Tigo Pesa", 100_000.0, FeeOperationType.CASH_OUT, "TZS")
        assertEquals(3_707.0, tigo100k.totalFee, 0.01)

        // Airtel Money Bila Tozo (up to 29,999 TZS: 0 levy, 0 same-net send)
        val airtel20kOut = TanzaniaTariffSchedule.quote("Airtel Money", 20_000.0, FeeOperationType.CASH_OUT, "TZS")
        assertEquals(0.0, airtel20kOut.governmentLevy, 0.01)
        val airtel20kSend = TanzaniaTariffSchedule.quote("Airtel Money", 20_000.0, FeeOperationType.SEND_SAME_NETWORK, "TZS")
        assertEquals(0.0, airtel20kSend.totalFee, 0.01)

        // HaloPesa & T-Pesa
        assertEquals(2_201.0, NetworkFeeEngine.estimateSuggestedFee("HaloPesa", 30_000.0, "TZS"), 0.01)
        assertEquals(1_482.0, NetworkFeeEngine.estimateSuggestedFee("T-Pesa", 10_000.0, "TZS"), 0.01)

        // AzamPesa Ziro KoteKote (0 TZS cross-network send)
        val azamSendOther = TanzaniaTariffSchedule.quote("AzamPesa", 100_000.0, FeeOperationType.SEND_OTHER_NETWORK, "TZS")
        assertEquals(0.0, azamSendOther.totalFee, 0.01)

        // CRDB / NMB ATM & BoT TIPS Interbank (up to 20,000,000 TZS)
        assertEquals(1_700.0, NetworkFeeEngine.estimateSuggestedFee("CRDB / NMB", 100_000.0, "TZS"), 0.01)
        val tips20m = TanzaniaTariffSchedule.quote("CRDB / NMB", 20_000_000.0, FeeOperationType.SEND_OTHER_NETWORK, "TZS")
        assertEquals(2_000.0, tips20m.totalFee, 0.01)
        assertFalse(tips20m.exceedsSingleLimit)

        // Cash & Depends have 0 fee
        assertEquals(0.0, NetworkFeeEngine.estimateSuggestedFee("Taslimu", 50_000.0, "TZS"), 0.01)
        assertEquals(0.0, NetworkFeeEngine.estimateSuggestedFee(AutoAccountingEngine.DEPENDS_CHANNEL, 50_000.0, "TZS"), 0.01)

        // Smart default transfer operation detection
        assertEquals(FeeOperationType.CASH_OUT, TanzaniaTariffSchedule.defaultOperationForTransfer("M-Pesa", "Taslimu"))
        assertEquals(FeeOperationType.SEND_OTHER_NETWORK, TanzaniaTariffSchedule.defaultOperationForTransfer("M-Pesa", "Tigo Pesa"))
    }

    @Test
    fun computeSummaryAndWalletEngine_trackMobileAndBankFeesWithZeroLossAccounting() {
        val today = "2026-12-03"
        val prevMonth = "2026-11-15"
        val txns = listOf(
            // Deposit 100,000 into M-Pesa and 200,000 into CRDB / NMB
            TransactionEntity(
                id = "dep-1",
                type = "income",
                date = today,
                description = "Mauzo M-Pesa",
                category = "Mauzo ya bidhaa",
                amount = 100_000.0,
                method = "M-Pesa",
                source = "wallet"
            ),
            TransactionEntity(
                id = "dep-2",
                type = "income",
                date = today,
                description = "Malipo Benki",
                category = "Malipo ya ankara",
                amount = 200_000.0,
                method = "CRDB / NMB",
                source = "invoice"
            ),
            // Withdraw 30,000 from M-Pesa to Depends + 2,201 official M-Pesa withdrawal fee
            TransactionEntity(
                id = "dep-alloc-out",
                type = "expense",
                date = today,
                description = "Kuweka kwenye Depends",
                category = "Depends",
                amount = 30_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.DEPENDS_SOURCE
            ),
            TransactionEntity(
                id = "dep-alloc-in",
                type = "income",
                date = today,
                description = "Kuweka kwenye Depends",
                category = "Depends",
                amount = 30_000.0,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                source = AutoAccountingEngine.DEPENDS_SOURCE
            ),
            TransactionEntity(
                id = "fee-mpesa-1",
                type = "expense",
                date = today,
                description = "Makato ya M-Pesa — Kuweka kwenye Depends",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 2_201.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            ),
            // Bank fee on CRDB / NMB today
            TransactionEntity(
                id = "fee-bank-1",
                type = "expense",
                date = today,
                description = "Makato ya CRDB / NMB — ATM",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 1_700.0,
                method = "CRDB / NMB",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            ),
            // Previous month Airtel Money fee
            TransactionEntity(
                id = "fee-airtel-old",
                type = "expense",
                date = prevMonth,
                description = "Makato ya Airtel Money",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 1_300.0,
                method = "Airtel Money",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            )
        )

        // Network fee transactions must never be classified as personal expenses to deduct from Depends
        val feeTxn = txns.first { it.id == "fee-mpesa-1" }
        assertTrue(AutoAccountingEngine.isNetworkFeeTransaction(feeTxn))
        assertFalse(AutoAccountingEngine.isPersonalExpenseCandidate(feeTxn))

        // Summary across ALL periods
        val allSummary = NetworkFeeEngine.computeSummary(
            transactions = txns,
            period = PeriodFilter.ALL,
            todayIso = today
        )
        assertEquals(5_201.0, allSummary.totalAllTime, 0.01)
        assertEquals(5_201.0, allSummary.totalInPeriod, 0.01)
        assertEquals(3_501.0, allSummary.mobileNetworksTotal, 0.01) // 2,201 + 1,300
        assertEquals(2, allSummary.mobileNetworksCount)
        assertEquals(1_700.0, allSummary.banksTotal, 0.01)
        assertEquals(1, allSummary.banksCount)
        assertEquals(3_901.0, allSummary.todayTotal, 0.01)
        assertEquals(3_901.0, allSummary.thisMonthTotal, 0.01)
        assertEquals(3, allSummary.providers.size)
        assertEquals("M-Pesa", allSummary.providers.first().channelKey)

        // Wallet snapshot reflects exact channel deductions while Depends preserves full 30,000
        val wallet = WalletEngine.computeSnapshot(
            transactions = txns,
            savingsGoals = emptyList(),
            todayIso = today
        )
        assertEquals(5_201.0, wallet.totalNetworkFees, 0.01)
        assertEquals(30_000.0, wallet.dependsBalance, 0.01)
        val mpesa = wallet.channels.first { it.channelKey == "M-Pesa" }
        assertEquals(67_799.0, mpesa.balance, 0.01) // 100,000 - 30,000 - 2,201
        val bank = wallet.channels.first { it.channelKey == "CRDB / NMB" }
        assertEquals(198_300.0, bank.balance, 0.01) // 200,000 - 1,700
        assertTrue(wallet.outflowSources.any { it.sourceKey == "network_fee" && kotlin.math.abs(it.amount - 5_201.0) < 0.01 })
    }

    @Test
    fun recognizesExpandedFeeDescriptionsCategoriesBanksAndSmsNotesWithoutFalsePositives() {
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("Mixx"))
        assertEquals(FeeChannelType.MOBILE_MONEY, NetworkFeeEngine.classifyChannel("Yas"))
        assertEquals(FeeChannelType.BANK, NetworkFeeEngine.classifyChannel("NBC"))
        assertEquals(FeeChannelType.BANK, NetworkFeeEngine.classifyChannel("Equity"))
        assertEquals(FeeChannelType.BANK, NetworkFeeEngine.classifyChannel("Stanbic"))

        val positiveFees = listOf(
            TransactionEntity(
                id = "f-1",
                type = "expense",
                date = "2026-12-27",
                description = "Ada ya muamala",
                category = "Matumizi mengine",
                amount = 50.0,
                method = "Mixx"
            ),
            TransactionEntity(
                id = "f-2",
                type = "expense",
                date = "2026-12-27",
                description = "VAT 18%",
                category = "Makato ya mitandao",
                amount = 8.0,
                method = "Tigo Pesa"
            ),
            TransactionEntity(
                id = "f-3",
                type = "expense",
                date = "2026-12-27",
                description = "Monthly Maintenance Fee",
                category = "Bank Charges",
                amount = 2_000.0,
                method = "NBC"
            ),
            TransactionEntity(
                id = "f-4",
                type = "expense",
                date = "2026-12-27",
                description = "Gharama za kutuma",
                category = "Fees & Charges",
                amount = 500.0,
                method = "Equity"
            ),
            TransactionEntity(
                id = "f-5",
                type = "expense",
                date = "2026-12-27",
                description = "Muamala ZUHURA",
                category = "Uhamisho",
                amount = 58.0,
                method = "Mixx",
                notes = "Makato ya SMS: Umetuma TSh 1,000 kwenda kwa Airtel"
            )
        )
        positiveFees.forEach { txn ->
            assertTrue("Expected fee recognition for ${txn.id}", AutoAccountingEngine.isNetworkFeeTransaction(txn))
            assertFalse("Fee ${txn.id} must not reduce Depends", AutoAccountingEngine.isPersonalExpenseCandidate(txn))
        }

        val excludedNonFees = listOf(
            TransactionEntity(
                id = "nf-1",
                type = "expense",
                date = "2026-12-27",
                description = "Ada ya Shule ya mtoto",
                category = "Elimu",
                amount = 150_000.0,
                method = "CRDB / NMB"
            ),
            TransactionEntity(
                id = "nf-2",
                type = "expense",
                date = "2026-12-27",
                description = "Kodi ya nyumba mwezi Desemba",
                category = "Makazi",
                amount = 200_000.0,
                method = "NBC"
            )
        )
        excludedNonFees.forEach { txn ->
            assertFalse("Should NOT classify ${txn.description} as network fee", AutoAccountingEngine.isNetworkFeeTransaction(txn))
        }

        val smsSendFee = TransactionEntity(
            id = "sms-send-fee",
            type = "expense",
            date = "2026-12-27",
            description = "Makato ya Tigo Pesa",
            category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
            amount = 58.0,
            method = "Tigo Pesa",
            source = AutoAccountingEngine.NETWORK_FEE_SOURCE,
            notes = "Umetuma TSh 1,000 kwenda kwa mpokeaji wa Airtel ZUHURA. Ada TSh 50. VAT TSh 8."
        )
        val smsBankFee = TransactionEntity(
            id = "sms-bank-fee",
            type = "expense",
            date = "2026-12-27",
            description = "Monthly Maintenance Fee",
            category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
            amount = 2_000.0,
            method = "NBC",
            source = AutoAccountingEngine.NETWORK_FEE_SOURCE,
            notes = "Debited TZS 2,000 being Monthly Maintenance Fee"
        )
        val summary = NetworkFeeEngine.computeSummary(
            transactions = listOf(smsSendFee, smsBankFee),
            period = PeriodFilter.ALL,
            todayIso = "2026-12-27"
        )
        assertEquals(2_058.0, summary.totalInPeriod, 0.01)
        assertEquals(58.0, summary.mobileNetworksTotal, 0.01)
        assertEquals(2_000.0, summary.banksTotal, 0.01)
        assertEquals(58.0, summary.sendTotal, 0.01)
        assertEquals(1, summary.sendCount)
        assertEquals(2_000.0, summary.cashOutTotal, 0.01)
        assertEquals(1, summary.cashOutCount)
    }
}
