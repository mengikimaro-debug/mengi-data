package tz.mengidata.app.data.accounting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity

class AutoFeeAndCategoryTest {

    @Test
    fun `resolveAutomaticFee computes shilling-accurate Tanzania tariff for M-Pesa, Airtel, sub-min, and multi-chunk`() {
        // M-Pesa cash out 50,000 TZS (operator + govt levy = exact bracket total)
        val mpesa50k = NetworkFeeEngine.resolveAutomaticFee(
            channel = "M-Pesa",
            amount = 50_000.0,
            currency = "TZS",
            operationType = FeeOperationType.CASH_OUT
        )
        assertTrue(mpesa50k.isAutoCalculated)
        assertEquals(1, mpesa50k.chunksCount)
        assertTrue("Expected positive M-Pesa fee for 50k", mpesa50k.totalFee > 0.0)
        assertEquals(
            TanzaniaTariffSchedule.quote("M-Pesa", 50_000.0, FeeOperationType.CASH_OUT, "TZS").totalFee,
            mpesa50k.totalFee,
            0.001
        )

        // Airtel Money 25,000 TZS cash out (statutory levy exemption under 30,000 TZS)
        val airtel25k = NetworkFeeEngine.resolveAutomaticFee(
            channel = "Airtel Money",
            amount = 25_000.0,
            currency = "TZS",
            operationType = FeeOperationType.CASH_OUT
        )
        assertEquals(0.0, airtel25k.governmentLevy, 0.001)
        assertTrue(airtel25k.totalFee > 0.0)

        // Sub-minimum amount (50 TZS) still returns a valid auto-calculated quote without error
        val tinyQuote = NetworkFeeEngine.resolveAutomaticFee(
            channel = "M-Pesa",
            amount = 50.0,
            currency = "TZS",
            operationType = FeeOperationType.CASH_OUT
        )
        assertTrue(tinyQuote.isAutoCalculated)
        assertEquals(1, tinyQuote.chunksCount)
        assertTrue(tinyQuote.totalFee >= 0.0)

        // Multi-chunk amount above single M-Pesa transaction limit (7,500,000 = 5,000,000 + 2,500,000)
        val chunkedQuote = NetworkFeeEngine.resolveAutomaticFee(
            channel = "M-Pesa",
            amount = 7_500_000.0,
            currency = "TZS",
            operationType = FeeOperationType.CASH_OUT
        )
        val chunk1 = TanzaniaTariffSchedule.quote("M-Pesa", 5_000_000.0, FeeOperationType.CASH_OUT, "TZS")
        val chunk2 = TanzaniaTariffSchedule.quote("M-Pesa", 2_500_000.0, FeeOperationType.CASH_OUT, "TZS")
        assertEquals(2, chunkedQuote.chunksCount)
        assertEquals(chunk1.totalFee + chunk2.totalFee, chunkedQuote.totalFee, 0.01)

        // Cash (Taslimu) and Depends have zero network fee
        assertEquals(0.0, NetworkFeeEngine.resolveAutomaticFee("Taslimu", 50_000.0).totalFee, 0.001)
        assertEquals(0.0, NetworkFeeEngine.resolveAutomaticFee(AutoAccountingEngine.DEPENDS_CHANNEL, 50_000.0).totalFee, 0.001)

        // Explicit waiver (0.0) overrides automatic tariff
        val waived = NetworkFeeEngine.resolveAutomaticFee(
            channel = "M-Pesa",
            amount = 50_000.0,
            explicitFeeOverride = 0.0
        )
        assertFalse(waived.isAutoCalculated)
        assertEquals(0.0, waived.totalFee, 0.001)
    }

    @Test
    fun `wallet snapshot deducts network fee from exact wallet channel and tracks networkFeesPaid`() {
        val mpesaFee = NetworkFeeEngine.resolveAutomaticFee("M-Pesa", 50_000.0).totalFee
        val txns = listOf(
            TransactionEntity(
                id = "t_in",
                type = "income",
                date = "2026-04-01",
                description = "Mauzo M-Pesa",
                category = "Mauzo ya bidhaa",
                amount = 100_000.0,
                method = "M-Pesa",
                source = "manual"
            ),
            TransactionEntity(
                id = "t_out",
                type = "expense",
                date = "2026-04-01",
                description = "Kutoa Pesa M-Pesa",
                category = "Matumizi mengine",
                amount = 50_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.WALLET_SOURCE
            ),
            TransactionEntity(
                id = "t_fee",
                type = "expense",
                date = "2026-04-01",
                description = "Makato ya M-Pesa (Kutoa Pesa M-Pesa)",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = mpesaFee,
                method = "M-Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            )
        )

        val snapshot = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = "2026-04-01")
        val mpesaChannel = snapshot.channels.firstOrNull { it.channelKey == "M-Pesa" }
        assertNotNull(mpesaChannel)
        assertEquals(100_000.0 - 50_000.0 - mpesaFee, mpesaChannel!!.balance, 0.01)
        assertEquals(mpesaFee, mpesaChannel.networkFeesPaid, 0.01)
        assertEquals(mpesaFee, snapshot.totalNetworkFees, 0.01)
    }

    @Test
    fun `autoMatchCategoryForText matches words from custom and default categories automatically`() {
        val categories = CategoryAnalyticsEngine.defaultCategories() + listOf(
            TransactionCategoryEntity(
                id = "custom_vipodozi",
                name = "Vipodozi & Saluni",
                type = "expense",
                colorHex = "#BE185D",
                iconKey = "spa"
            ),
            TransactionCategoryEntity(
                id = "custom_kilimo",
                name = "Kilimo cha Mahindi",
                type = "income",
                colorHex = "#2C4C70",
                iconKey = "agriculture"
            )
        )

        // Custom category word match
        val cosmeticsMatch = CategoryAnalyticsEngine.autoMatchCategoryForText(
            inputText = "Manunuzi ya vipodozi Kariakoo",
            categories = categories,
            preferredType = "expense"
        )
        assertNotNull(cosmeticsMatch)
        assertEquals("Vipodozi & Saluni", cosmeticsMatch!!.category.name)

        // Custom income category word match
        val farmMatch = CategoryAnalyticsEngine.autoMatchCategoryForText(
            inputText = "Mauzo ya mahindi shambani",
            categories = categories,
            preferredType = "income"
        )
        assertNotNull(farmMatch)
        assertEquals("Kilimo cha Mahindi", farmMatch!!.category.name)

        // Default Swahili/Tanzania keyword match (LUKU dukani -> Umeme & maji)
        val lukuMatch = CategoryAnalyticsEngine.autoMatchCategoryForText(
            inputText = "LUKU dukani mwezi huu",
            categories = categories,
            preferredType = "expense"
        )
        assertNotNull(lukuMatch)
        assertEquals("Umeme & maji", lukuMatch!!.category.name)

        // Direct word inside category name ("nyumbani" -> Bili ya Nyumbani)
        val householdMatch = CategoryAnalyticsEngine.autoMatchCategoryForText(
            inputText = "LUKU nyumbani mwezi huu",
            categories = categories,
            preferredType = "expense"
        )
        assertNotNull(householdMatch)
        assertEquals("Bili ya Nyumbani", householdMatch!!.category.name)

        // Default rent match
        val rentMatch = CategoryAnalyticsEngine.autoMatchCategoryForText(
            inputText = "Malipo ya pango la ofisi",
            categories = categories,
            preferredType = "expense"
        )
        assertNotNull(rentMatch)
        assertEquals("Kodi ya pango", rentMatch!!.category.name)
    }

    @Test
    fun `unique identity guard never generates numbered clones while keeping category duplicates blocked`() {
        val bills = listOf(
            BillEntity(id = "b1", name = "LUKU", category = "Umeme & maji", amount = 30_000.0),
            BillEntity(id = "b2", name = "LUKU 2", category = "Umeme & maji", amount = 40_000.0)
        )
        val billCheck = UniqueIdentityGuard.checkBillNameAvailability(
            candidateName = "LUKU",
            existingBills = bills
        )
        assertFalse(billCheck.isAvailable)
        assertEquals("LUKU", billCheck.autoResolvedName)

        // Categories strictly reject duplicates and numbered clones
        val cats = listOf(
            TransactionCategoryEntity(id = "c1", name = "Umeme & maji", type = "expense"),
            TransactionCategoryEntity(id = "c2", name = "Usafiri", type = "expense")
        )
        val catCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "umeme & maji",
            existingCategories = cats
        )
        assertFalse(catCheck.isAvailable)
        assertTrue(catCheck.suggestions.isEmpty())

        val cloneCatCheck = UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = "Transport 2",
            existingCategories = cats
        )
        assertFalse(cloneCatCheck.isAvailable)
    }

    @Test
    fun `detectOperationType distinguishes sending money vs cash-out with distinctly different fees`() {
        // Cash-out at Wakala / ATM -> CASH_OUT
        assertEquals(
            FeeOperationType.CASH_OUT,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "M-Pesa",
                description = "Kutoa pesa kwa wakala Kariakoo"
            )
        )
        // Sending money on same network -> SEND_SAME_NETWORK
        assertEquals(
            FeeOperationType.SEND_SAME_NETWORK,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "M-Pesa",
                description = "Kutuma pesa kwa Mama"
            )
        )
        // Sending money to another network/bank -> SEND_OTHER_NETWORK
        assertEquals(
            FeeOperationType.SEND_OTHER_NETWORK,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "M-Pesa",
                description = "Tuma pesa Airtel Money kwa Juma"
            )
        )
        assertEquals(
            FeeOperationType.SEND_OTHER_NETWORK,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "Tigo Pesa",
                description = "Malipo CRDB Bank"
            )
        )

        // Verify fees for 50,000 TZS are genuinely distinct between Cash-Out vs Send Same vs Send Other
        for (provider in listOf("M-Pesa", "Tigo Pesa", "Airtel Money", "HaloPesa")) {
            val cashOutFee = TanzaniaTariffSchedule.quote(provider, 50_000.0, FeeOperationType.CASH_OUT, "TZS").totalFee
            val sendSameFee = TanzaniaTariffSchedule.quote(provider, 50_000.0, FeeOperationType.SEND_SAME_NETWORK, "TZS").totalFee
            val sendOtherFee = TanzaniaTariffSchedule.quote(provider, 50_000.0, FeeOperationType.SEND_OTHER_NETWORK, "TZS").totalFee
            assertTrue("$provider Cash-Out ($cashOutFee) should be higher than Send Same ($sendSameFee)", cashOutFee > sendSameFee)
            assertTrue("$provider Cash-Out ($cashOutFee) should be higher than Send Other ($sendOtherFee)", cashOutFee > sendOtherFee)
            assertTrue("$provider Send Other ($sendOtherFee) should be >= Send Same ($sendSameFee)", sendOtherFee >= sendSameFee)
        }
    }

    @Test
    fun `lipa kwa namba is recognized as a distinct service with separate levy-free tariffs`() {
        // Auto-detection from Swahili/English Lipa kwa Namba phrases and channel
        assertEquals(
            FeeOperationType.PAY_LIPA_NAMBA,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "M-Pesa",
                description = "Lipa kwa namba dukani Kariakoo"
            )
        )
        assertEquals(
            FeeOperationType.PAY_LIPA_NAMBA,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "Tigo Pesa",
                description = "Lipa kwa M-Pesa supermarket"
            )
        )
        assertEquals(
            FeeOperationType.PAY_LIPA_NAMBA,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "Airtel Money",
                description = "Malipo ya Till number mgahawa"
            )
        )
        assertEquals(
            FeeOperationType.PAY_LIPA_NAMBA,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "CRDB / NMB",
                description = "Scan TanQR lipa mafuta sheli"
            )
        )
        assertEquals(
            FeeOperationType.PAY_LIPA_NAMBA,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "Lipa Namba",
                description = ""
            )
        )
        assertEquals(
            FeeOperationType.PAY_LIPA_NAMBA,
            TanzaniaTariffSchedule.defaultOperationForTransfer("M-Pesa", "Lipa Namba")
        )
        assertEquals(
            FeeOperationType.CASH_OUT,
            TanzaniaTariffSchedule.defaultOperationForTransfer("Lipa Namba", "Taslimu")
        )
        assertEquals(
            FeeOperationType.CASH_OUT,
            TanzaniaTariffSchedule.defaultOperationForTransfer("Lipa Namba", "Depends")
        )
        assertEquals(
            FeeOperationType.SEND_OTHER_NETWORK,
            TanzaniaTariffSchedule.defaultOperationForTransfer("Lipa Namba", "CRDB / NMB")
        )
        assertEquals(
            FeeOperationType.CASH_OUT,
            TanzaniaTariffSchedule.detectOperationType(
                channel = "Lipa Namba",
                description = "Kutoa pesa wakala"
            )
        )

        // Real Tanzania rule: customer Lipa kwa Namba / TanQR merchant payment is BURE (TSh 0, 0 govt levy)
        for (provider in listOf("M-Pesa", "Tigo Pesa", "Airtel Money", "HaloPesa", "T-Pesa", "AzamPesa", "Lipa Namba", "CRDB / NMB", "Benki")) {
            val cashOut = TanzaniaTariffSchedule.quote(provider, 50_000.0, FeeOperationType.CASH_OUT, "TZS")
            val lipaNamba = TanzaniaTariffSchedule.quote(provider, 50_000.0, FeeOperationType.PAY_LIPA_NAMBA, "TZS")

            assertEquals("$provider Lipa Namba must have 0 government levy", 0.0, lipaNamba.governmentLevy, 0.001)
            assertEquals("$provider Lipa Namba customer payment must be BURE (0)", 0.0, lipaNamba.totalFee, 0.001)
            assertTrue(
                "$provider Cash-Out (${cashOut.totalFee}) must remain positive for 50k",
                cashOut.totalFee > 0.0
            )
        }

        // Lipa Namba Wakala Cash-Out uses official Tanzania Cash-Out + Levy tiers
        assertEquals(1_552.0, TanzaniaTariffSchedule.quote("Lipa Namba", 10_000.0, FeeOperationType.CASH_OUT, "TZS").totalFee, 0.001)
        assertEquals(3_273.0, TanzaniaTariffSchedule.quote("Lipa Namba", 50_000.0, FeeOperationType.CASH_OUT, "TZS").totalFee, 0.001)
        assertEquals(4_357.0, TanzaniaTariffSchedule.quote("Lipa Namba", 100_000.0, FeeOperationType.CASH_OUT, "TZS").totalFee, 0.001)
        assertEquals(8_745.0, TanzaniaTariffSchedule.quote("Lipa Namba", 500_000.0, FeeOperationType.CASH_OUT, "TZS").totalFee, 0.001)
        assertEquals(9_776.0, TanzaniaTariffSchedule.quote("Lipa Namba", 1_000_000.0, FeeOperationType.CASH_OUT, "TZS").totalFee, 0.001)
        assertEquals(12_000.0, TanzaniaTariffSchedule.quote("Lipa Namba", 5_000_000.0, FeeOperationType.CASH_OUT, "TZS").totalFee, 0.001)

        // Dedicated Lipa Namba profile is present in TanzaniaTariffSchedule.allProfiles()
        assertNotNull(TanzaniaTariffSchedule.allProfiles().firstOrNull { it.channelKey == "Lipa Namba" })
    }

    @Test
    fun `computeSummary separates Cash-Out, Send Money, and Lipa kwa Namba fees accurately`() {
        val txns = listOf(
            TransactionEntity(
                id = "fee_cashout",
                type = "expense",
                date = "2026-04-10",
                description = "Makato ya M-Pesa (Kutoa pesa kwa wakala)",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 3_273.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            ),
            TransactionEntity(
                id = "fee_send_same",
                type = "expense",
                date = "2026-04-10",
                description = "Makato ya Tigo Pesa (Kutuma pesa kwa Mama)",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 720.0,
                method = "Tigo Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            ),
            TransactionEntity(
                id = "fee_send_other",
                type = "expense",
                date = "2026-04-10",
                description = "Makato ya Airtel Money (Tuma pesa kwenda CRDB)",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 1_125.0,
                method = "Airtel Money",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            ),
            TransactionEntity(
                id = "fee_lipa_mpesa",
                type = "expense",
                date = "2026-04-10",
                description = "Makato ya M-Pesa (Lipa kwa Namba dukani)",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 400.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            ),
            TransactionEntity(
                id = "fee_lipa_channel",
                type = "expense",
                date = "2026-04-10",
                description = "Malipo ya biashara",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = 350.0,
                method = "Lipa Namba",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE
            )
        )

        val summary = NetworkFeeEngine.computeSummary(txns, todayIso = "2026-04-10")
        assertEquals(5, summary.totalCount)
        assertEquals(3_273.0 + 720.0 + 1_125.0 + 400.0 + 350.0, summary.totalInPeriod, 0.01)
        assertEquals(1, summary.cashOutCount)
        assertEquals(3_273.0, summary.cashOutTotal, 0.01)
        assertEquals(2, summary.sendCount)
        assertEquals(720.0 + 1_125.0, summary.sendTotal, 0.01)
        assertEquals(2, summary.lipaNambaCount)
        assertEquals(400.0 + 350.0, summary.lipaNambaTotal, 0.01)
    }

    @Test
    fun `direct cash-out moves money to Cash Taslimu without counting principal as expense`() {
        val cashOutQuote = NetworkFeeEngine.resolveAutomaticFee(
            channel = "M-Pesa",
            amount = 50_000.0,
            currency = "TZS",
            operationType = FeeOperationType.CASH_OUT
        )
        assertTrue(cashOutQuote.totalFee > 0.0)

        val txns = listOf(
            // Initial M-Pesa deposit of 200,000 TZS
            TransactionEntity(
                id = "dep_1",
                type = "income",
                date = "2026-04-12",
                description = "Mauzo ya siku",
                category = "Mauzo",
                amount = 200_000.0,
                method = "M-Pesa",
                source = AutoAccountingEngine.WALLET_SOURCE
            ),
            // Direct Cash-Out: 50,000 TZS from M-Pesa -> Taslimu (paired WALLET_TRANSFER_SOURCE)
            TransactionEntity(
                id = "csh_out_1",
                type = "expense",
                date = "2026-04-12",
                description = "Kutoa Pesa Cash (M-Pesa → Taslimu)",
                party = "Taslimu",
                category = "Kutoa Pesa Taslimu",
                amount = 50_000.0,
                method = "M-Pesa",
                reference = "CSH-ABC123",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "csh_in_1"
            ),
            TransactionEntity(
                id = "csh_in_1",
                type = "income",
                date = "2026-04-12",
                description = "Kutoa Pesa Cash (M-Pesa → Taslimu)",
                party = "M-Pesa",
                category = "Kutoa Pesa Taslimu",
                amount = 50_000.0,
                method = "Taslimu",
                reference = "CSH-ABC123",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = "csh_out_1"
            ),
            // Only the automatic Cash-Out fee is recorded as a fee expense on M-Pesa
            TransactionEntity(
                id = "fee_csh_1",
                type = "expense",
                date = "2026-04-12",
                description = "Makato ya M-Pesa (Kutoa Pesa Cash)",
                category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
                amount = cashOutQuote.totalFee,
                method = "M-Pesa",
                source = AutoAccountingEngine.NETWORK_FEE_SOURCE,
                linkedId = "csh_out_1"
            )
        )

        val wallet = WalletEngine.computeSnapshot(txns, emptyList(), todayIso = "2026-04-12")
        val mpesa = wallet.channels.first { it.channelKey == "M-Pesa" }
        val taslimu = wallet.channels.first { it.channelKey == "Taslimu" }

        // M-Pesa decreases by 50,000 + fee; Taslimu (Cash) increases by 50,000
        assertEquals(200_000.0 - 50_000.0 - cashOutQuote.totalFee, mpesa.balance, 0.01)
        assertEquals(50_000.0, taslimu.balance, 0.01)

        // Total money out is ONLY the Wakala fee, NOT the 50,000 Cash principal!
        assertEquals(cashOutQuote.totalFee, wallet.totalMoneyOut, 0.01)
        assertEquals(cashOutQuote.totalFee, wallet.totalNetworkFees, 0.01)
        assertEquals(200_000.0 - cashOutQuote.totalFee, wallet.totalBalance, 0.01)
    }

    @Test
    fun `internet bundle purchases and Internet and Phone bills incur zero network fees`() {
        // Selecting "Mtandao & simu" (localized as "Internet & Phone") on a bill paid via M-Pesa -> TSh 0
        val swCatQuote = NetworkFeeEngine.resolveAutomaticFee(
            channel = "M-Pesa",
            amount = 20_000.0,
            currency = "TZS",
            operationType = FeeOperationType.SEND_SAME_NETWORK,
            category = "Mtandao & simu",
            description = "Malipo ya mwezi"
        )
        assertEquals(0.0, swCatQuote.totalFee, 0.001)

        // Selecting English "Internet & Phone" or "Internet & simu" -> TSh 0
        val enCatQuote = NetworkFeeEngine.resolveAutomaticFee(
            channel = "Tigo Pesa",
            amount = 15_000.0,
            currency = "TZS",
            operationType = FeeOperationType.SEND_SAME_NETWORK,
            category = "Internet & Phone",
            description = "Simu"
        )
        assertEquals(0.0, enCatQuote.totalFee, 0.001)

        // Buying internet bundle ("kununua bando la internet" / "10GB") -> TSh 0 regardless of category
        val bundleQuote = NetworkFeeEngine.resolveAutomaticFee(
            channel = "Airtel Money",
            amount = 10_000.0,
            currency = "TZS",
            operationType = FeeOperationType.CASH_OUT,
            category = "Matumizi mengine",
            description = "Kununua bando la internet 10GB"
        )
        assertEquals(0.0, bundleQuote.totalFee, 0.001)

        // Normal bills (e.g., Electricity / Rent) still apply automatic fees
        val rentQuote = NetworkFeeEngine.resolveAutomaticFee(
            channel = "M-Pesa",
            amount = 100_000.0,
            currency = "TZS",
            operationType = FeeOperationType.SEND_SAME_NETWORK,
            category = "Kodi ya pango",
            description = "Kodi ya nyumba"
        )
        assertTrue(rentQuote.totalFee > 0.0)
    }
}


