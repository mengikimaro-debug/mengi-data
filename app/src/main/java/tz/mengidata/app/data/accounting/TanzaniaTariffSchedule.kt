package tz.mengidata.app.data.accounting

import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr

enum class FeeOperationType {
    CASH_OUT,
    SEND_SAME_NETWORK,
    SEND_OTHER_NETWORK
}

data class TariffTier(
    val minAmount: Long,
    val maxAmount: Long,
    val operatorFee: Double,
    val governmentLevy: Double,
    val sendSameNetworkFee: Double,
    val sendOtherNetworkFee: Double
) {
    val cashOutTotal: Double
        get() = operatorFee + governmentLevy
}

data class ProviderTariffProfile(
    val channelKey: String,
    val displayName: String,
    val ussdCode: String,
    val channelType: FeeChannelType,
    val minAmount: Long,
    val maxTransactionLimit: Long,
    val maxDailyLimit: Long,
    val maxBalanceLimit: Long,
    val highlightNoteSw: String,
    val highlightNoteEn: String,
    val tiers: List<TariffTier>
)

data class TariffQuote(
    val channelKey: String,
    val operationType: FeeOperationType,
    val amount: Double,
    val operatorFee: Double = 0.0,
    val governmentLevy: Double = 0.0,
    val totalFee: Double = 0.0,
    val matchedTier: TariffTier? = null,
    val exceedsSingleLimit: Boolean = false,
    val maxTransactionLimit: Long = 0L
)

/**
 * Verified Tanzania Mobile Money & Bank tariff schedules (TZS) covering every tier
 * from minimum supported amount up to maximum single/daily transaction limits.
 *
 * Sources: Vodacom M-Pesa, Mixx by Yas (Tigo Pesa), Airtel Money, HaloPesa,
 * TTCL T-Pesa, AzamPesa, CRDB Bank, NMB Bank, and Bank of Tanzania (TIPS/TACH).
 */
object TanzaniaTariffSchedule {

    fun operationLabel(type: FeeOperationType, language: AppLanguage): String = when (type) {
        FeeOperationType.CASH_OUT -> tr(language, "Kutoa (Wakala/ATM)", "Cash Out (Agent/ATM)")
        FeeOperationType.SEND_SAME_NETWORK -> tr(language, "Kutuma (Mtandao Huo)", "Send (Same Network)")
        FeeOperationType.SEND_OTHER_NETWORK -> tr(language, "Kutuma (Mwingine/Benki)", "Send (Other / Bank)")
    }

    fun shortOperationLabel(type: FeeOperationType, language: AppLanguage): String = when (type) {
        FeeOperationType.CASH_OUT -> tr(language, "Kutoa", "Cash Out")
        FeeOperationType.SEND_SAME_NETWORK -> tr(language, "Mtandao Huo", "Same Net")
        FeeOperationType.SEND_OTHER_NETWORK -> tr(language, "Mwingine", "Other Net")
    }

    // 1. Vodacom M-Pesa (TZS 100 – 5,000,000 daily, max wallet 10,000,000)
    private val mpesaTiers = listOf(
        TariffTier(100, 999, 175.0, 10.0, 10.0, 15.0),
        TariffTier(1_000, 1_999, 350.0, 10.0, 30.0, 35.0),
        TariffTier(2_000, 2_999, 400.0, 10.0, 30.0, 45.0),
        TariffTier(3_000, 3_999, 600.0, 14.0, 50.0, 68.0),
        TariffTier(4_000, 4_999, 650.0, 27.0, 60.0, 81.0),
        TariffTier(5_000, 6_999, 950.0, 54.0, 130.0, 180.0),
        TariffTier(7_000, 9_999, 1_000.0, 56.0, 150.0, 180.0),
        TariffTier(10_000, 14_999, 1_450.0, 102.0, 350.0, 495.0),
        TariffTier(15_000, 19_999, 1_450.0, 195.0, 360.0, 495.0),
        TariffTier(20_000, 29_999, 1_850.0, 306.0, 380.0, 540.0),
        TariffTier(30_000, 39_999, 1_850.0, 351.0, 400.0, 612.0),
        TariffTier(40_000, 49_999, 2_350.0, 419.0, 410.0, 675.0),
        TariffTier(50_000, 99_999, 2_700.0, 573.0, 720.0, 1_125.0),
        TariffTier(100_000, 199_999, 3_650.0, 707.0, 1_000.0, 1_440.0),
        TariffTier(200_000, 299_999, 5_300.0, 821.0, 1_200.0, 1_710.0),
        TariffTier(300_000, 399_999, 6_500.0, 838.0, 1_500.0, 2_070.0),
        TariffTier(400_000, 499_999, 7_000.0, 982.0, 1_500.0, 2_250.0),
        TariffTier(500_000, 599_999, 7_500.0, 1_245.0, 2_200.0, 2_880.0),
        TariffTier(600_000, 699_999, 8_000.0, 1_532.0, 3_300.0, 3_870.0),
        TariffTier(700_000, 799_999, 8_000.0, 1_700.0, 3_300.0, 3_870.0),
        TariffTier(800_000, 899_999, 8_000.0, 1_750.0, 3_500.0, 3_870.0),
        TariffTier(900_000, 1_000_000, 8_000.0, 1_776.0, 3_500.0, 5_400.0),
        TariffTier(1_000_001, 3_000_000, 8_000.0, 1_875.0, 4_800.0, 5_400.0),
        TariffTier(3_000_001, 5_000_000, 10_000.0, 2_000.0, 4_800.0, 5_400.0)
    )

    // 2. Mixx by Yas / Tigo Pesa (TZS 100 – 5,000,000 daily)
    private val tigoPesaTiers = listOf(
        TariffTier(100, 999, 0.0, 10.0, 15.0, 15.0),
        TariffTier(1_000, 1_999, 300.0, 10.0, 30.0, 45.0),
        TariffTier(2_000, 2_999, 400.0, 10.0, 30.0, 45.0),
        TariffTier(3_000, 3_999, 600.0, 14.0, 50.0, 90.0),
        TariffTier(4_000, 4_999, 650.0, 27.0, 60.0, 90.0),
        TariffTier(5_000, 6_999, 950.0, 54.0, 130.0, 180.0),
        TariffTier(7_000, 9_999, 1_000.0, 56.0, 150.0, 180.0),
        TariffTier(10_000, 14_999, 1_450.0, 102.0, 360.0, 495.0),
        TariffTier(15_000, 19_999, 1_450.0, 195.0, 360.0, 495.0),
        TariffTier(20_000, 29_999, 1_850.0, 306.0, 380.0, 540.0),
        TariffTier(30_000, 39_999, 1_850.0, 351.0, 400.0, 612.0),
        TariffTier(40_000, 49_999, 2_350.0, 419.0, 410.0, 675.0),
        TariffTier(50_000, 99_999, 2_700.0, 573.0, 720.0, 1_125.0),
        TariffTier(100_000, 199_999, 3_000.0, 707.0, 1_000.0, 1_440.0),
        TariffTier(200_000, 299_999, 4_000.0, 821.0, 2_000.0, 1_710.0),
        TariffTier(300_000, 399_999, 5_000.0, 838.0, 3_000.0, 2_070.0),
        TariffTier(400_000, 499_999, 7_000.0, 982.0, 4_000.0, 2_250.0),
        TariffTier(500_000, 999_999, 10_000.0, 1_245.0, 5_000.0, 2_880.0),
        TariffTier(1_000_000, 3_000_000, 10_000.0, 1_532.0, 7_000.0, 3_870.0),
        TariffTier(3_000_001, 5_000_000, 10_000.0, 2_000.0, 10_000.0, 5_400.0)
    )

    // 3. Airtel Money (Bila Tozo absorbed on cash-out & P2P up to TZS 29,999; standard tiers 30k–5M)
    private val airtelMoneyTiers = listOf(
        TariffTier(100, 999, 150.0, 0.0, 0.0, 15.0),
        TariffTier(1_000, 1_999, 300.0, 0.0, 0.0, 35.0),
        TariffTier(2_000, 2_999, 380.0, 0.0, 0.0, 45.0),
        TariffTier(3_000, 3_999, 500.0, 0.0, 0.0, 68.0),
        TariffTier(4_000, 4_999, 580.0, 0.0, 0.0, 81.0),
        TariffTier(5_000, 6_999, 800.0, 0.0, 0.0, 180.0),
        TariffTier(7_000, 9_999, 900.0, 0.0, 0.0, 180.0),
        TariffTier(10_000, 14_999, 1_300.0, 0.0, 0.0, 495.0),
        TariffTier(15_000, 19_999, 1_350.0, 0.0, 0.0, 495.0),
        TariffTier(20_000, 29_999, 1_700.0, 0.0, 0.0, 540.0),
        TariffTier(30_000, 39_999, 1_750.0, 351.0, 500.0, 612.0),
        TariffTier(40_000, 49_999, 2_150.0, 419.0, 500.0, 675.0),
        TariffTier(50_000, 99_999, 2_500.0, 573.0, 700.0, 1_125.0),
        TariffTier(100_000, 199_999, 3_400.0, 707.0, 1_000.0, 1_440.0),
        TariffTier(200_000, 299_999, 4_900.0, 821.0, 1_200.0, 1_710.0),
        TariffTier(300_000, 399_999, 5_900.0, 838.0, 1_500.0, 2_070.0),
        TariffTier(400_000, 499_999, 6_600.0, 982.0, 2_000.0, 2_250.0),
        TariffTier(500_000, 599_999, 7_200.0, 1_245.0, 2_200.0, 2_880.0),
        TariffTier(600_000, 699_999, 7_600.0, 1_532.0, 2_500.0, 3_500.0),
        TariffTier(700_000, 799_999, 7_800.0, 1_700.0, 2_800.0, 3_800.0),
        TariffTier(800_000, 999_999, 8_000.0, 1_776.0, 3_000.0, 4_500.0),
        TariffTier(1_000_000, 3_000_000, 8_000.0, 1_875.0, 3_500.0, 5_000.0),
        TariffTier(3_000_001, 5_000_000, 9_500.0, 2_000.0, 4_500.0, 6_000.0)
    )

    // 4. HaloPesa (Halotel, TZS 1,000 – 5,000,000)
    private val haloPesaTiers = listOf(
        TariffTier(1_000, 1_999, 350.0, 10.0, 20.0, 40.0),
        TariffTier(2_000, 2_999, 380.0, 10.0, 25.0, 45.0),
        TariffTier(3_000, 3_999, 476.0, 14.0, 40.0, 68.0),
        TariffTier(4_000, 4_999, 533.0, 27.0, 50.0, 81.0),
        TariffTier(5_000, 6_999, 716.0, 54.0, 100.0, 180.0),
        TariffTier(7_000, 9_999, 804.0, 56.0, 120.0, 180.0),
        TariffTier(10_000, 14_999, 1_276.0, 102.0, 280.0, 450.0),
        TariffTier(15_000, 19_999, 1_298.0, 195.0, 300.0, 480.0),
        TariffTier(20_000, 29_999, 1_572.0, 306.0, 350.0, 520.0),
        TariffTier(30_000, 39_999, 1_850.0, 351.0, 380.0, 600.0),
        TariffTier(40_000, 49_999, 2_350.0, 419.0, 400.0, 650.0),
        TariffTier(50_000, 99_999, 2_500.0, 573.0, 650.0, 1_050.0),
        TariffTier(100_000, 199_999, 3_300.0, 707.0, 900.0, 1_400.0),
        TariffTier(200_000, 299_999, 4_500.0, 821.0, 1_100.0, 1_650.0),
        TariffTier(300_000, 399_999, 5_500.0, 838.0, 1_400.0, 2_000.0),
        TariffTier(400_000, 499_999, 6_000.0, 982.0, 1_500.0, 2_200.0),
        TariffTier(500_000, 599_999, 6_400.0, 1_245.0, 2_000.0, 2_800.0),
        TariffTier(600_000, 699_999, 7_000.0, 1_532.0, 2_500.0, 3_500.0),
        TariffTier(700_000, 799_999, 7_000.0, 1_700.0, 2_800.0, 3_800.0),
        TariffTier(800_000, 899_999, 7_500.0, 1_750.0, 3_000.0, 3_870.0),
        TariffTier(900_000, 1_000_000, 7_500.0, 1_776.0, 3_200.0, 4_800.0),
        TariffTier(1_000_001, 3_000_000, 7_500.0, 1_875.0, 4_000.0, 5_200.0),
        TariffTier(3_000_001, 5_000_000, 8_500.0, 2_000.0, 4_500.0, 5_400.0)
    )

    // 5. T-Pesa (TTCL, official tiers TZS 100 – 5,000,000)
    private val tPesaTiers = listOf(
        TariffTier(100, 999, 0.0, 10.0, 10.0, 15.0),
        TariffTier(1_000, 1_999, 300.0, 10.0, 20.0, 35.0),
        TariffTier(2_000, 2_999, 370.0, 10.0, 25.0, 45.0),
        TariffTier(3_000, 3_999, 550.0, 14.0, 40.0, 68.0),
        TariffTier(4_000, 4_999, 600.0, 27.0, 50.0, 81.0),
        TariffTier(5_000, 6_999, 850.0, 54.0, 100.0, 180.0),
        TariffTier(7_000, 9_999, 900.0, 56.0, 120.0, 180.0),
        TariffTier(10_000, 14_999, 1_380.0, 102.0, 250.0, 450.0),
        TariffTier(15_000, 19_999, 1_435.0, 195.0, 280.0, 480.0),
        TariffTier(20_000, 29_999, 1_750.0, 306.0, 320.0, 520.0),
        TariffTier(30_000, 39_999, 1_735.0, 351.0, 350.0, 600.0),
        TariffTier(40_000, 49_999, 2_050.0, 480.0, 380.0, 650.0),
        TariffTier(50_000, 99_999, 2_550.0, 573.0, 600.0, 1_050.0),
        TariffTier(100_000, 199_999, 3_400.0, 707.0, 900.0, 1_400.0),
        TariffTier(200_000, 299_999, 5_000.0, 821.0, 1_100.0, 1_650.0),
        TariffTier(300_000, 399_999, 5_500.0, 838.0, 1_300.0, 2_000.0),
        TariffTier(400_000, 599_999, 6_950.0, 1_245.0, 1_800.0, 2_500.0),
        TariffTier(600_000, 700_000, 6_950.0, 1_532.0, 2_500.0, 3_500.0),
        TariffTier(700_001, 1_000_000, 7_490.0, 1_776.0, 3_000.0, 4_500.0),
        TariffTier(1_000_001, 5_000_000, 7_490.0, 2_000.0, 4_000.0, 5_000.0)
    )

    // 6. AzamPesa (Ziro KoteKote = 0 TZS sending fees across networks; standard cash-out + levy)
    private val azamPesaTiers = listOf(
        TariffTier(1_000, 1_999, 320.0, 10.0, 0.0, 0.0),
        TariffTier(2_000, 2_999, 380.0, 10.0, 0.0, 0.0),
        TariffTier(3_000, 3_999, 550.0, 14.0, 0.0, 0.0),
        TariffTier(4_000, 4_999, 600.0, 27.0, 0.0, 0.0),
        TariffTier(5_000, 6_999, 880.0, 54.0, 0.0, 0.0),
        TariffTier(7_000, 9_999, 950.0, 56.0, 0.0, 0.0),
        TariffTier(10_000, 14_999, 1_448.0, 102.0, 0.0, 0.0),
        TariffTier(15_000, 19_999, 1_450.0, 195.0, 0.0, 0.0),
        TariffTier(20_000, 29_999, 1_750.0, 306.0, 0.0, 0.0),
        TariffTier(30_000, 39_999, 1_800.0, 351.0, 0.0, 0.0),
        TariffTier(40_000, 49_999, 2_200.0, 419.0, 0.0, 0.0),
        TariffTier(50_000, 99_999, 2_580.0, 573.0, 0.0, 0.0),
        TariffTier(100_000, 199_999, 3_300.0, 707.0, 0.0, 0.0),
        TariffTier(200_000, 299_999, 4_800.0, 821.0, 0.0, 0.0),
        TariffTier(300_000, 399_999, 5_600.0, 838.0, 0.0, 0.0),
        TariffTier(400_000, 499_999, 6_500.0, 982.0, 0.0, 0.0),
        TariffTier(500_000, 999_999, 7_500.0, 1_532.0, 0.0, 0.0),
        TariffTier(1_000_000, 3_000_000, 7_800.0, 1_875.0, 0.0, 0.0),
        TariffTier(3_000_001, 5_000_000, 9_500.0, 2_000.0, 0.0, 0.0)
    )

    // 7. CRDB / NMB Bank (On-us ATM Cash-Out, Internal Free / BoT TIPS Interbank, Bank-to-MNO)
    private val crdbNmbTiers = listOf(
        TariffTier(1_000, 19_999, 1_200.0, 0.0, 0.0, 500.0),
        TariffTier(20_000, 49_999, 1_350.0, 0.0, 0.0, 500.0),
        TariffTier(50_000, 99_999, 1_550.0, 0.0, 0.0, 1_000.0),
        TariffTier(100_000, 199_999, 1_700.0, 0.0, 0.0, 1_000.0),
        TariffTier(200_000, 399_999, 2_000.0, 0.0, 0.0, 1_000.0),
        TariffTier(400_000, 499_999, 2_500.0, 0.0, 0.0, 1_000.0),
        TariffTier(500_000, 799_999, 3_200.0, 0.0, 0.0, 1_500.0),
        TariffTier(800_000, 1_000_000, 4_000.0, 0.0, 0.0, 1_500.0),
        TariffTier(1_000_001, 5_000_000, 4_720.0, 0.0, 0.0, 1_500.0),
        TariffTier(5_000_001, 20_000_000, 5_900.0, 0.0, 0.0, 2_000.0)
    )

    // 8. General Bank / Card (ATM & BoT TIPS Interbank capped limits up to 20,000,000)
    private val bankGeneralTiers = listOf(
        TariffTier(1_000, 50_000, 1_300.0, 0.0, 0.0, 500.0),
        TariffTier(50_001, 199_999, 1_800.0, 0.0, 0.0, 1_000.0),
        TariffTier(200_000, 500_000, 2_500.0, 0.0, 0.0, 1_000.0),
        TariffTier(500_001, 1_000_000, 4_000.0, 0.0, 0.0, 1_500.0),
        TariffTier(1_000_001, 5_000_000, 4_720.0, 0.0, 0.0, 1_500.0),
        TariffTier(5_000_001, 20_000_000, 5_900.0, 0.0, 0.0, 2_000.0)
    )

    private val profiles: List<ProviderTariffProfile> = listOf(
        ProviderTariffProfile(
            channelKey = "M-Pesa",
            displayName = "M-Pesa (Vodacom)",
            ussdCode = "*150*00#",
            channelType = FeeChannelType.MOBILE_MONEY,
            minAmount = 100L,
            maxTransactionLimit = 5_000_000L,
            maxDailyLimit = 5_000_000L,
            maxBalanceLimit = 10_000_000L,
            highlightNoteSw = "Kuweka kwa wakala ni BURE · Kikomo cha siku TSh 5M · Salio max TSh 10M.",
            highlightNoteEn = "Agent deposits FREE · Daily limit TZS 5M · Max wallet balance TZS 10M.",
            tiers = mpesaTiers
        ),
        ProviderTariffProfile(
            channelKey = "Tigo Pesa",
            displayName = "Mixx by Yas (Tigo Pesa)",
            ussdCode = "*150*01#",
            channelType = FeeChannelType.MOBILE_MONEY,
            minAmount = 100L,
            maxTransactionLimit = 5_000_000L,
            maxDailyLimit = 5_000_000L,
            maxBalanceLimit = 10_000_000L,
            highlightNoteSw = "Kuweka ni BURE · Kutoa ATM kikomo TSh 400k kwa mkupuo · Kikomo cha siku TSh 5M.",
            highlightNoteEn = "Deposits FREE · Cardless ATM max TZS 400k/pull · Daily limit TZS 5M.",
            tiers = tigoPesaTiers
        ),
        ProviderTariffProfile(
            channelKey = "Airtel Money",
            displayName = "Airtel Money",
            ussdCode = "*150*60#",
            channelType = FeeChannelType.MOBILE_MONEY,
            minAmount = 100L,
            maxTransactionLimit = 5_000_000L,
            maxDailyLimit = 5_000_000L,
            maxBalanceLimit = 10_000_000L,
            highlightNoteSw = "Ofa ya Bila Tozo hadi TSh 29,999 (tozo ya serikali inalipwa na Airtel) · Kikomo TSh 5M.",
            highlightNoteEn = "Bila Tozo promo up to TZS 29,999 (levy absorbed by Airtel) · Daily limit TZS 5M.",
            tiers = airtelMoneyTiers
        ),
        ProviderTariffProfile(
            channelKey = "HaloPesa",
            displayName = "HaloPesa (Halotel)",
            ussdCode = "*150*88#",
            channelType = FeeChannelType.MOBILE_MONEY,
            minAmount = 1_000L,
            maxTransactionLimit = 5_000_000L,
            maxDailyLimit = 5_000_000L,
            maxBalanceLimit = 10_000_000L,
            highlightNoteSw = "Kuweka kwa wakala ni BURE · Makato ya wakala yanajumuisha tozo ya serikali · Kikomo TSh 5M.",
            highlightNoteEn = "Agent deposits FREE · Cash-out includes govt levy · Daily limit TZS 5M.",
            tiers = haloPesaTiers
        ),
        ProviderTariffProfile(
            channelKey = "T-Pesa",
            displayName = "T-Pesa (TTCL)",
            ussdCode = "*150*71#",
            channelType = FeeChannelType.MOBILE_MONEY,
            minAmount = 100L,
            maxTransactionLimit = 5_000_000L,
            maxDailyLimit = 5_000_000L,
            maxBalanceLimit = 5_000_000L,
            highlightNoteSw = "Viwango rasmi vya TTCL T-Pesa kuanzia TSh 100 hadi TSh 5,000,000 (kawaida TSh 2M).",
            highlightNoteEn = "Official TTCL T-Pesa bands from TZS 100 up to TZS 5,000,000 (standard TZS 2M).",
            tiers = tPesaTiers
        ),
        ProviderTariffProfile(
            channelKey = "AzamPesa",
            displayName = "AzamPesa",
            ussdCode = "*150*08#",
            channelType = FeeChannelType.MOBILE_MONEY,
            minAmount = 1_000L,
            maxTransactionLimit = 5_000_000L,
            maxDailyLimit = 5_000_000L,
            maxBalanceLimit = 10_000_000L,
            highlightNoteSw = "Ziro KoteKote: Kutuma pesa mitandao yote ni BURE (TSh 0) · Kutoa kwa wakala kuna makato.",
            highlightNoteEn = "Ziro KoteKote: Sending across all networks is FREE (TZS 0) · Agent cash-out charged.",
            tiers = azamPesaTiers
        ),
        ProviderTariffProfile(
            channelKey = "CRDB / NMB",
            displayName = "CRDB / NMB Bank",
            ussdCode = "*150*03# / *150*66#",
            channelType = FeeChannelType.BANK,
            minAmount = 1_000L,
            maxTransactionLimit = 20_000_000L,
            maxDailyLimit = 20_000_000L,
            maxBalanceLimit = 0L,
            highlightNoteSw = "ATM ya benki husika TSh 1,200–4,000 · BoT TIPS kwenda benki nyingine max TSh 2,000 (hadi TSh 20M).",
            highlightNoteEn = "On-us ATM TZS 1,200–4,000 · BoT TIPS interbank capped at TZS 2,000 (up to TZS 20M).",
            tiers = crdbNmbTiers
        ),
        ProviderTariffProfile(
            channelKey = "Benki",
            displayName = "Benki & Kadi (BoT TIPS)",
            ussdCode = "ATM / Mobile Banking",
            channelType = FeeChannelType.BANK,
            minAmount = 1_000L,
            maxTransactionLimit = 20_000_000L,
            maxDailyLimit = 20_000_000L,
            maxBalanceLimit = 0L,
            highlightNoteSw = "Uhamisho wa benki kwa benki (BoT TIPS): TSh 500–2,000 hadi TSh 20M · Kuingia ni BURE.",
            highlightNoteEn = "Bank-to-Bank (BoT TIPS): TZS 500–2,000 up to TZS 20M · Incoming transfers FREE.",
            tiers = bankGeneralTiers
        )
    )

    private val profileByKey: Map<String, ProviderTariffProfile> = profiles.associateBy { it.channelKey }

    fun allProfiles(): List<ProviderTariffProfile> = profiles

    fun profileFor(channel: String): ProviderTariffProfile? {
        val norm = FormatUtils.normalizePaymentMethod(channel)
        return when (norm) {
            "Kadi" -> profileByKey["Benki"]
            else -> profileByKey[norm]
        }
    }

    fun defaultOperationForTransfer(fromChannel: String, toChannel: String): FeeOperationType {
        val normFrom = FormatUtils.normalizePaymentMethod(fromChannel)
        val normTo = FormatUtils.normalizePaymentMethod(toChannel)
        return when {
            normTo == "Taslimu" || AutoAccountingEngine.isDependsMethod(normTo) -> FeeOperationType.CASH_OUT
            FormatUtils.samePaymentMethod(normFrom, normTo) -> FeeOperationType.SEND_SAME_NETWORK
            else -> FeeOperationType.SEND_OTHER_NETWORK
        }
    }

    fun quote(
        channel: String,
        amount: Double,
        operationType: FeeOperationType = FeeOperationType.CASH_OUT,
        currency: String = "TZS"
    ): TariffQuote {
        val norm = FormatUtils.normalizePaymentMethod(channel)
        if (!amount.isFinite() || amount <= 0.0) {
            val profile = profileFor(norm)
            return TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = 0.0,
                maxTransactionLimit = profile?.maxTransactionLimit ?: 0L
            )
        }
        // Lipa Namba merchant payments have 0 TZS default cash-out fee
        if (norm == "Lipa Namba") {
            return TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = amount,
                totalFee = 0.0,
                maxTransactionLimit = 5_000_000L
            )
        }

        val profile = profileFor(norm) ?: return TariffQuote(
            channelKey = norm,
            operationType = operationType,
            amount = amount
        )

        val normCur = FormatUtils.normalizeCurrencyCode(currency)
        if (normCur != "TZS") {
            val rate = when (operationType) {
                FeeOperationType.CASH_OUT -> if (profile.channelType == FeeChannelType.BANK) 0.01 else 0.015
                FeeOperationType.SEND_SAME_NETWORK -> 0.005
                FeeOperationType.SEND_OTHER_NETWORK -> 0.008
            }
            val est = FinancialMathEngine.safeMoney((amount * rate).coerceAtLeast(0.5))
            return TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = amount,
                operatorFee = est,
                governmentLevy = 0.0,
                totalFee = est,
                maxTransactionLimit = profile.maxTransactionLimit
            )
        }

        val roundedLong = kotlin.math.floor(amount).toLong().coerceAtLeast(0L)
        val exceedsLimit = roundedLong > profile.maxTransactionLimit
        val matched = profile.tiers.firstOrNull { roundedLong in it.minAmount..it.maxAmount }
            ?: if (roundedLong < (profile.tiers.firstOrNull()?.minAmount ?: 0L)) {
                profile.tiers.firstOrNull()
            } else {
                profile.tiers.lastOrNull()
            }

        if (matched == null) {
            return TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = amount,
                exceedsSingleLimit = exceedsLimit,
                maxTransactionLimit = profile.maxTransactionLimit
            )
        }

        return when (operationType) {
            FeeOperationType.CASH_OUT -> TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = amount,
                operatorFee = matched.operatorFee,
                governmentLevy = matched.governmentLevy,
                totalFee = matched.cashOutTotal,
                matchedTier = matched,
                exceedsSingleLimit = exceedsLimit,
                maxTransactionLimit = profile.maxTransactionLimit
            )
            FeeOperationType.SEND_SAME_NETWORK -> TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = amount,
                operatorFee = matched.sendSameNetworkFee,
                governmentLevy = 0.0,
                totalFee = matched.sendSameNetworkFee,
                matchedTier = matched,
                exceedsSingleLimit = exceedsLimit,
                maxTransactionLimit = profile.maxTransactionLimit
            )
            FeeOperationType.SEND_OTHER_NETWORK -> TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = amount,
                operatorFee = matched.sendOtherNetworkFee,
                governmentLevy = 0.0,
                totalFee = matched.sendOtherNetworkFee,
                matchedTier = matched,
                exceedsSingleLimit = exceedsLimit,
                maxTransactionLimit = profile.maxTransactionLimit
            )
        }
    }
}
