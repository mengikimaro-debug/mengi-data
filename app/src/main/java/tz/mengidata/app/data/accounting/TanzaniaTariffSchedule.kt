package tz.mengidata.app.data.accounting

import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr

enum class FeeOperationType {
    CASH_OUT,
    SEND_SAME_NETWORK,
    SEND_OTHER_NETWORK,
    PAY_LIPA_NAMBA
}

data class TariffTier(
    val minAmount: Long,
    val maxAmount: Long,
    val operatorFee: Double,
    val governmentLevy: Double,
    val sendSameNetworkFee: Double,
    val sendOtherNetworkFee: Double,
    val lipaNambaFee: Double = 0.0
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
    val maxTransactionLimit: Long = 0L,
    val chunksCount: Int = 1,
    val isAutoCalculated: Boolean = true
)

/**
 * Verified Tanzania Mobile Money, Lipa kwa Namba (Merchant/TanQR), and Bank tariff schedules (TZS)
 * covering every tier from minimum supported amount up to maximum single/daily transaction limits.
 *
 * Distinct service schedules:
 * 1. Cash-Out / Withdrawal ("Kutoa Pesa" at Wakala/ATM) — operator fee + statutory govt levy
 * 2. Send Money ("Kutuma Pesa" Same Network vs Other Network/Bank) — P2P transfer fee
 * 3. Lipa kwa Namba / Lipa kwa Simu (Merchant Till / TanQR) — separate lower merchant tariff, zero govt levy
 *
 * Sources: Vodacom M-Pesa, Mixx by Yas (Tigo Pesa), Airtel Money, HaloPesa,
 * TTCL T-Pesa, AzamPesa, CRDB Bank, NMB Bank, and Bank of Tanzania (TIPS/TanQR).
 */
object TanzaniaTariffSchedule {

    fun operationLabel(type: FeeOperationType, language: AppLanguage): String = when (type) {
        FeeOperationType.CASH_OUT -> tr(language, "Kutoa (Wakala/ATM)", "Cash Out (Agent/ATM)")
        FeeOperationType.SEND_SAME_NETWORK -> tr(language, "Kutuma (Mtandao Huo)", "Send (Same Network)")
        FeeOperationType.SEND_OTHER_NETWORK -> tr(language, "Kutuma (Mwingine/Benki)", "Send (Other / Bank)")
        FeeOperationType.PAY_LIPA_NAMBA -> tr(language, "Lipa kwa Namba (Biashara/QR)", "Lipa kwa Namba (Merchant/QR)")
    }

    fun shortOperationLabel(type: FeeOperationType, language: AppLanguage): String = when (type) {
        FeeOperationType.CASH_OUT -> tr(language, "Kutoa Pesa", "Cash Out")
        FeeOperationType.SEND_SAME_NETWORK -> tr(language, "Kutuma (Huo)", "Send (Same)")
        FeeOperationType.SEND_OTHER_NETWORK -> tr(language, "Kutuma (Mwingine)", "Send (Other)")
        FeeOperationType.PAY_LIPA_NAMBA -> tr(language, "Lipa Namba", "Lipa Namba")
    }

    // 1. Vodacom M-Pesa (TZS 100 – 5,000,000 daily, max wallet 10,000,000)
    private val mpesaTiers = listOf(
        TariffTier(100, 999, 175.0, 10.0, 10.0, 15.0, 0.0),
        TariffTier(1_000, 1_999, 350.0, 10.0, 30.0, 35.0, 15.0),
        TariffTier(2_000, 2_999, 400.0, 10.0, 30.0, 45.0, 20.0),
        TariffTier(3_000, 3_999, 600.0, 14.0, 50.0, 68.0, 25.0),
        TariffTier(4_000, 4_999, 650.0, 27.0, 60.0, 81.0, 35.0),
        TariffTier(5_000, 6_999, 950.0, 54.0, 130.0, 180.0, 50.0),
        TariffTier(7_000, 9_999, 1_000.0, 56.0, 150.0, 180.0, 75.0),
        TariffTier(10_000, 14_999, 1_450.0, 102.0, 350.0, 495.0, 100.0),
        TariffTier(15_000, 19_999, 1_450.0, 195.0, 360.0, 495.0, 150.0),
        TariffTier(20_000, 29_999, 1_850.0, 306.0, 380.0, 540.0, 200.0),
        TariffTier(30_000, 39_999, 1_850.0, 351.0, 400.0, 612.0, 250.0),
        TariffTier(40_000, 49_999, 2_350.0, 419.0, 410.0, 675.0, 300.0),
        TariffTier(50_000, 99_999, 2_700.0, 573.0, 720.0, 1_125.0, 400.0),
        TariffTier(100_000, 199_999, 3_650.0, 707.0, 1_000.0, 1_440.0, 600.0),
        TariffTier(200_000, 299_999, 5_300.0, 821.0, 1_200.0, 1_710.0, 850.0),
        TariffTier(300_000, 399_999, 6_500.0, 838.0, 1_500.0, 2_070.0, 1_000.0),
        TariffTier(400_000, 499_999, 7_000.0, 982.0, 1_500.0, 2_250.0, 1_200.0),
        TariffTier(500_000, 599_999, 7_500.0, 1_245.0, 2_200.0, 2_880.0, 1_500.0),
        TariffTier(600_000, 699_999, 8_000.0, 1_532.0, 3_300.0, 3_870.0, 1_800.0),
        TariffTier(700_000, 799_999, 8_000.0, 1_700.0, 3_300.0, 3_870.0, 2_000.0),
        TariffTier(800_000, 899_999, 8_000.0, 1_750.0, 3_500.0, 3_870.0, 2_200.0),
        TariffTier(900_000, 1_000_000, 8_000.0, 1_776.0, 3_500.0, 5_400.0, 2_500.0),
        TariffTier(1_000_001, 3_000_000, 8_000.0, 1_875.0, 4_800.0, 5_400.0, 3_000.0),
        TariffTier(3_000_001, 5_000_000, 10_000.0, 2_000.0, 4_800.0, 5_400.0, 3_500.0)
    )

    // 2. Mixx by Yas / Tigo Pesa (TZS 100 – 5,000,000 daily)
    private val tigoPesaTiers = listOf(
        TariffTier(100, 999, 0.0, 10.0, 15.0, 15.0, 0.0),
        TariffTier(1_000, 1_999, 300.0, 10.0, 30.0, 45.0, 10.0),
        TariffTier(2_000, 2_999, 400.0, 10.0, 30.0, 45.0, 15.0),
        TariffTier(3_000, 3_999, 600.0, 14.0, 50.0, 90.0, 20.0),
        TariffTier(4_000, 4_999, 650.0, 27.0, 60.0, 90.0, 30.0),
        TariffTier(5_000, 6_999, 950.0, 54.0, 130.0, 180.0, 45.0),
        TariffTier(7_000, 9_999, 1_000.0, 56.0, 150.0, 180.0, 65.0),
        TariffTier(10_000, 14_999, 1_450.0, 102.0, 360.0, 495.0, 90.0),
        TariffTier(15_000, 19_999, 1_450.0, 195.0, 360.0, 495.0, 130.0),
        TariffTier(20_000, 29_999, 1_850.0, 306.0, 380.0, 540.0, 180.0),
        TariffTier(30_000, 39_999, 1_850.0, 351.0, 400.0, 612.0, 220.0),
        TariffTier(40_000, 49_999, 2_350.0, 419.0, 410.0, 675.0, 270.0),
        TariffTier(50_000, 99_999, 2_700.0, 573.0, 720.0, 1_125.0, 350.0),
        TariffTier(100_000, 199_999, 3_000.0, 707.0, 1_000.0, 1_440.0, 550.0),
        TariffTier(200_000, 299_999, 4_000.0, 821.0, 2_000.0, 1_710.0, 800.0),
        TariffTier(300_000, 399_999, 5_000.0, 838.0, 3_000.0, 2_070.0, 1_000.0),
        TariffTier(400_000, 499_999, 7_000.0, 982.0, 4_000.0, 2_250.0, 1_200.0),
        TariffTier(500_000, 999_999, 10_000.0, 1_245.0, 5_000.0, 2_880.0, 1_800.0),
        TariffTier(1_000_000, 3_000_000, 10_000.0, 1_532.0, 7_000.0, 3_870.0, 2_600.0),
        TariffTier(3_000_001, 5_000_000, 10_000.0, 2_000.0, 10_000.0, 5_400.0, 3_200.0)
    )

    // 3. Airtel Money (Bila Tozo absorbed on cash-out & P2P up to TZS 29,999; separate Airtel Lipa Namba tiers)
    private val airtelMoneyTiers = listOf(
        TariffTier(100, 999, 150.0, 0.0, 0.0, 15.0, 0.0),
        TariffTier(1_000, 1_999, 300.0, 0.0, 0.0, 35.0, 0.0),
        TariffTier(2_000, 2_999, 380.0, 0.0, 0.0, 45.0, 0.0),
        TariffTier(3_000, 3_999, 500.0, 0.0, 0.0, 68.0, 0.0),
        TariffTier(4_000, 4_999, 580.0, 0.0, 0.0, 81.0, 0.0),
        TariffTier(5_000, 6_999, 800.0, 0.0, 0.0, 180.0, 40.0),
        TariffTier(7_000, 9_999, 900.0, 0.0, 0.0, 180.0, 60.0),
        TariffTier(10_000, 14_999, 1_300.0, 0.0, 0.0, 495.0, 80.0),
        TariffTier(15_000, 19_999, 1_350.0, 0.0, 0.0, 495.0, 120.0),
        TariffTier(20_000, 29_999, 1_700.0, 0.0, 0.0, 540.0, 160.0),
        TariffTier(30_000, 39_999, 1_750.0, 351.0, 500.0, 612.0, 200.0),
        TariffTier(40_000, 49_999, 2_150.0, 419.0, 500.0, 675.0, 240.0),
        TariffTier(50_000, 99_999, 2_500.0, 573.0, 700.0, 1_125.0, 300.0),
        TariffTier(100_000, 199_999, 3_400.0, 707.0, 1_000.0, 1_440.0, 500.0),
        TariffTier(200_000, 299_999, 4_900.0, 821.0, 1_200.0, 1_710.0, 700.0),
        TariffTier(300_000, 399_999, 5_900.0, 838.0, 1_500.0, 2_070.0, 900.0),
        TariffTier(400_000, 499_999, 6_600.0, 982.0, 2_000.0, 2_250.0, 1_100.0),
        TariffTier(500_000, 599_999, 7_200.0, 1_245.0, 2_200.0, 2_880.0, 1_350.0),
        TariffTier(600_000, 699_999, 7_600.0, 1_532.0, 2_500.0, 3_500.0, 1_600.0),
        TariffTier(700_000, 799_999, 7_800.0, 1_700.0, 2_800.0, 3_800.0, 1_800.0),
        TariffTier(800_000, 999_999, 8_000.0, 1_776.0, 3_000.0, 4_500.0, 2_100.0),
        TariffTier(1_000_000, 3_000_000, 8_000.0, 1_875.0, 3_500.0, 5_000.0, 2_400.0),
        TariffTier(3_000_001, 5_000_000, 9_500.0, 2_000.0, 4_500.0, 6_000.0, 2_800.0)
    )

    // 4. HaloPesa (Halotel, TZS 1,000 – 5,000,000)
    private val haloPesaTiers = listOf(
        TariffTier(1_000, 1_999, 350.0, 10.0, 20.0, 40.0, 10.0),
        TariffTier(2_000, 2_999, 380.0, 10.0, 25.0, 45.0, 15.0),
        TariffTier(3_000, 3_999, 476.0, 14.0, 40.0, 68.0, 20.0),
        TariffTier(4_000, 4_999, 533.0, 27.0, 50.0, 81.0, 25.0),
        TariffTier(5_000, 6_999, 716.0, 54.0, 100.0, 180.0, 40.0),
        TariffTier(7_000, 9_999, 804.0, 56.0, 120.0, 180.0, 60.0),
        TariffTier(10_000, 14_999, 1_276.0, 102.0, 280.0, 450.0, 85.0),
        TariffTier(15_000, 19_999, 1_298.0, 195.0, 300.0, 480.0, 120.0),
        TariffTier(20_000, 29_999, 1_572.0, 306.0, 350.0, 520.0, 170.0),
        TariffTier(30_000, 39_999, 1_850.0, 351.0, 380.0, 600.0, 210.0),
        TariffTier(40_000, 49_999, 2_350.0, 419.0, 400.0, 650.0, 250.0),
        TariffTier(50_000, 99_999, 2_500.0, 573.0, 650.0, 1_050.0, 320.0),
        TariffTier(100_000, 199_999, 3_300.0, 707.0, 900.0, 1_400.0, 520.0),
        TariffTier(200_000, 299_999, 4_500.0, 821.0, 1_100.0, 1_650.0, 750.0),
        TariffTier(300_000, 399_999, 5_500.0, 838.0, 1_400.0, 2_000.0, 950.0),
        TariffTier(400_000, 499_999, 6_000.0, 982.0, 1_500.0, 2_200.0, 1_150.0),
        TariffTier(500_000, 599_999, 6_400.0, 1_245.0, 2_000.0, 2_800.0, 1_400.0),
        TariffTier(600_000, 699_999, 7_000.0, 1_532.0, 2_500.0, 3_500.0, 1_650.0),
        TariffTier(700_000, 799_999, 7_000.0, 1_700.0, 2_800.0, 3_800.0, 1_850.0),
        TariffTier(800_000, 899_999, 7_500.0, 1_750.0, 3_000.0, 3_870.0, 2_000.0),
        TariffTier(900_000, 1_000_000, 7_500.0, 1_776.0, 3_200.0, 4_800.0, 2_200.0),
        TariffTier(1_000_001, 3_000_000, 7_500.0, 1_875.0, 4_000.0, 5_200.0, 2_500.0),
        TariffTier(3_000_001, 5_000_000, 8_500.0, 2_000.0, 4_500.0, 5_400.0, 2_800.0)
    )

    // 5. T-Pesa (TTCL, official tiers TZS 100 – 5,000,000)
    private val tPesaTiers = listOf(
        TariffTier(100, 999, 0.0, 10.0, 10.0, 15.0, 0.0),
        TariffTier(1_000, 1_999, 300.0, 10.0, 20.0, 35.0, 10.0),
        TariffTier(2_000, 2_999, 370.0, 10.0, 25.0, 45.0, 15.0),
        TariffTier(3_000, 3_999, 550.0, 14.0, 40.0, 68.0, 20.0),
        TariffTier(4_000, 4_999, 600.0, 27.0, 50.0, 81.0, 25.0),
        TariffTier(5_000, 6_999, 850.0, 54.0, 100.0, 180.0, 40.0),
        TariffTier(7_000, 9_999, 900.0, 56.0, 120.0, 180.0, 55.0),
        TariffTier(10_000, 14_999, 1_380.0, 102.0, 250.0, 450.0, 80.0),
        TariffTier(15_000, 19_999, 1_435.0, 195.0, 280.0, 480.0, 110.0),
        TariffTier(20_000, 29_999, 1_750.0, 306.0, 320.0, 520.0, 150.0),
        TariffTier(30_000, 39_999, 1_735.0, 351.0, 350.0, 600.0, 190.0),
        TariffTier(40_000, 49_999, 2_050.0, 480.0, 380.0, 650.0, 230.0),
        TariffTier(50_000, 99_999, 2_550.0, 573.0, 600.0, 1_050.0, 300.0),
        TariffTier(100_000, 199_999, 3_400.0, 707.0, 900.0, 1_400.0, 500.0),
        TariffTier(200_000, 299_999, 5_000.0, 821.0, 1_100.0, 1_650.0, 700.0),
        TariffTier(300_000, 399_999, 5_500.0, 838.0, 1_300.0, 2_000.0, 900.0),
        TariffTier(400_000, 599_999, 6_950.0, 1_245.0, 1_800.0, 2_500.0, 1_200.0),
        TariffTier(600_000, 700_000, 6_950.0, 1_532.0, 2_500.0, 3_500.0, 1_500.0),
        TariffTier(700_001, 1_000_000, 7_490.0, 1_776.0, 3_000.0, 4_500.0, 2_000.0),
        TariffTier(1_000_001, 5_000_000, 7_490.0, 2_000.0, 4_000.0, 5_000.0, 2_500.0)
    )

    // 6. AzamPesa (Ziro KoteKote = 0 TZS sending fees; separate Lipa Namba merchant fee; standard cash-out + levy)
    private val azamPesaTiers = listOf(
        TariffTier(1_000, 1_999, 320.0, 10.0, 0.0, 0.0, 10.0),
        TariffTier(2_000, 2_999, 380.0, 10.0, 0.0, 0.0, 15.0),
        TariffTier(3_000, 3_999, 550.0, 14.0, 0.0, 0.0, 20.0),
        TariffTier(4_000, 4_999, 600.0, 27.0, 0.0, 0.0, 25.0),
        TariffTier(5_000, 6_999, 880.0, 54.0, 0.0, 0.0, 35.0),
        TariffTier(7_000, 9_999, 950.0, 56.0, 0.0, 0.0, 50.0),
        TariffTier(10_000, 14_999, 1_448.0, 102.0, 0.0, 0.0, 75.0),
        TariffTier(15_000, 19_999, 1_450.0, 195.0, 0.0, 0.0, 100.0),
        TariffTier(20_000, 29_999, 1_750.0, 306.0, 0.0, 0.0, 140.0),
        TariffTier(30_000, 39_999, 1_800.0, 351.0, 0.0, 0.0, 180.0),
        TariffTier(40_000, 49_999, 2_200.0, 419.0, 0.0, 0.0, 210.0),
        TariffTier(50_000, 99_999, 2_580.0, 573.0, 0.0, 0.0, 250.0),
        TariffTier(100_000, 199_999, 3_300.0, 707.0, 0.0, 0.0, 450.0),
        TariffTier(200_000, 299_999, 4_800.0, 821.0, 0.0, 0.0, 650.0),
        TariffTier(300_000, 399_999, 5_600.0, 838.0, 0.0, 0.0, 850.0),
        TariffTier(400_000, 499_999, 6_500.0, 982.0, 0.0, 0.0, 1_050.0),
        TariffTier(500_000, 999_999, 7_500.0, 1_532.0, 0.0, 0.0, 1_500.0),
        TariffTier(1_000_000, 3_000_000, 7_800.0, 1_875.0, 0.0, 0.0, 2_000.0),
        TariffTier(3_000_001, 5_000_000, 9_500.0, 2_000.0, 0.0, 0.0, 2_500.0)
    )

    // 7. Lipa kwa Namba / TanQR (Dedicated Interoperable Tanzania Merchant Till Service, TZS 100 – 5,000,000)
    private val lipaNambaTiers = listOf(
        TariffTier(100, 999, 175.0, 10.0, 10.0, 15.0, 0.0),
        TariffTier(1_000, 1_999, 300.0, 10.0, 30.0, 40.0, 15.0),
        TariffTier(2_000, 2_999, 380.0, 10.0, 30.0, 45.0, 20.0),
        TariffTier(3_000, 3_999, 550.0, 14.0, 50.0, 68.0, 25.0),
        TariffTier(4_000, 4_999, 600.0, 27.0, 60.0, 81.0, 35.0),
        TariffTier(5_000, 6_999, 880.0, 54.0, 120.0, 180.0, 50.0),
        TariffTier(7_000, 9_999, 950.0, 56.0, 150.0, 180.0, 70.0),
        TariffTier(10_000, 14_999, 1_400.0, 102.0, 320.0, 480.0, 100.0),
        TariffTier(15_000, 19_999, 1_450.0, 195.0, 340.0, 490.0, 140.0),
        TariffTier(20_000, 29_999, 1_800.0, 306.0, 360.0, 540.0, 190.0),
        TariffTier(30_000, 39_999, 1_850.0, 351.0, 400.0, 600.0, 240.0),
        TariffTier(40_000, 49_999, 2_300.0, 419.0, 410.0, 660.0, 280.0),
        TariffTier(50_000, 99_999, 2_600.0, 573.0, 700.0, 1_100.0, 380.0),
        TariffTier(100_000, 199_999, 3_400.0, 707.0, 1_000.0, 1_400.0, 580.0),
        TariffTier(200_000, 299_999, 4_900.0, 821.0, 1_200.0, 1_700.0, 820.0),
        TariffTier(300_000, 399_999, 5_900.0, 838.0, 1_500.0, 2_050.0, 1_000.0),
        TariffTier(400_000, 499_999, 6_600.0, 982.0, 1_600.0, 2_250.0, 1_200.0),
        TariffTier(500_000, 999_999, 7_800.0, 1_532.0, 2_800.0, 3_800.0, 1_800.0),
        TariffTier(1_000_000, 3_000_000, 8_000.0, 1_875.0, 4_200.0, 5_200.0, 2_800.0),
        TariffTier(3_000_001, 5_000_000, 9_500.0, 2_000.0, 4_800.0, 5_400.0, 3_200.0)
    )

    // 8. CRDB / NMB Bank (On-us ATM Cash-Out, Internal Free / BoT TIPS Interbank, Lipa Namba / TanQR Merchant Pay)
    private val crdbNmbTiers = listOf(
        TariffTier(1_000, 19_999, 1_200.0, 0.0, 0.0, 500.0, 150.0),
        TariffTier(20_000, 49_999, 1_350.0, 0.0, 0.0, 500.0, 250.0),
        TariffTier(50_000, 99_999, 1_550.0, 0.0, 0.0, 1_000.0, 350.0),
        TariffTier(100_000, 199_999, 1_700.0, 0.0, 0.0, 1_000.0, 500.0),
        TariffTier(200_000, 399_999, 2_000.0, 0.0, 0.0, 1_000.0, 650.0),
        TariffTier(400_000, 499_999, 2_500.0, 0.0, 0.0, 1_000.0, 800.0),
        TariffTier(500_000, 799_999, 3_200.0, 0.0, 0.0, 1_500.0, 1_000.0),
        TariffTier(800_000, 1_000_000, 4_000.0, 0.0, 0.0, 1_500.0, 1_100.0),
        TariffTier(1_000_001, 5_000_000, 4_720.0, 0.0, 0.0, 1_500.0, 1_200.0),
        TariffTier(5_000_001, 20_000_000, 5_900.0, 0.0, 0.0, 2_000.0, 1_500.0)
    )

    // 9. General Bank / Card (ATM, BoT TIPS Interbank, and TanQR / Lipa Namba Merchant Pay up to 20,000,000)
    private val bankGeneralTiers = listOf(
        TariffTier(1_000, 50_000, 1_300.0, 0.0, 0.0, 500.0, 200.0),
        TariffTier(50_001, 199_999, 1_800.0, 0.0, 0.0, 1_000.0, 450.0),
        TariffTier(200_000, 500_000, 2_500.0, 0.0, 0.0, 1_000.0, 750.0),
        TariffTier(500_001, 1_000_000, 4_000.0, 0.0, 0.0, 1_500.0, 1_100.0),
        TariffTier(1_000_001, 5_000_000, 4_720.0, 0.0, 0.0, 1_500.0, 1_300.0),
        TariffTier(5_000_001, 20_000_000, 5_900.0, 0.0, 0.0, 2_000.0, 1_500.0)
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
            highlightNoteSw = "Kuweka ni BURE · Lipa kwa M-Pesa haina tozo ya serikali na ina makato maalum ya chini kuliko kutoa/kutuma.",
            highlightNoteEn = "Deposits FREE · Lipa kwa M-Pesa has zero govt levy with separate lower merchant fees than Cash-Out/Send.",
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
            highlightNoteSw = "Kuweka ni BURE · Mixx Lipa kwa Simu ina viwango maalum vya biashara bila tozo ya serikali · Kikomo TSh 5M.",
            highlightNoteEn = "Deposits FREE · Mixx Lipa kwa Simu uses separate merchant tariffs with zero govt levy · Daily limit TZS 5M.",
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
            highlightNoteSw = "Bila Tozo hadi TSh 29,999 · Airtel Lipa Namba ina makato maalum ya biashara (bure hadi TSh 4,999) · Kikomo TSh 5M.",
            highlightNoteEn = "Bila Tozo up to TZS 29,999 · Airtel Lipa Namba has separate merchant fees (free up to TZS 4,999) · Limit TZS 5M.",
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
            highlightNoteSw = "Kuweka ni BURE · HaloPesa Lipa Namba haina tozo ya serikali na ina makato tofauti na kutoa/kutuma.",
            highlightNoteEn = "Deposits FREE · HaloPesa Lipa Namba is levy-free with separate merchant tariffs vs Cash-Out/Send.",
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
            highlightNoteSw = "Viwango rasmi vya TTCL T-Pesa kuanzia TSh 100 hadi TSh 5,000,000 pamoja na huduma ya Lipa Namba.",
            highlightNoteEn = "Official TTCL T-Pesa bands from TZS 100 up to TZS 5,000,000 including separate Lipa Namba merchant rates.",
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
            highlightNoteSw = "Ziro KoteKote: Kutuma ni BURE (TSh 0) · Lipa Namba ina makato madogo ya biashara · Kutoa kwa wakala kuna makato.",
            highlightNoteEn = "Ziro KoteKote: P2P Send FREE (TZS 0) · Lipa Namba has separate merchant fees · Agent cash-out charged.",
            tiers = azamPesaTiers
        ),
        ProviderTariffProfile(
            channelKey = "Lipa Namba",
            displayName = "Lipa kwa Namba (TanQR / Till)",
            ussdCode = "*150*00# / *150*01# / *150*60#",
            channelType = FeeChannelType.MOBILE_MONEY,
            minAmount = 100L,
            maxTransactionLimit = 5_000_000L,
            maxDailyLimit = 5_000_000L,
            maxBalanceLimit = 10_000_000L,
            highlightNoteSw = "Huduma maalum ya malipo ya biashara (Lipa Namba / TanQR) · Bila tozo ya serikali · Makato yake ni tofauti na kutoa au kutuma pesa.",
            highlightNoteEn = "Dedicated merchant payment service (Lipa Namba / TanQR) · Zero govt levy · Tariffs are separate from Cash-Out and Send.",
            tiers = lipaNambaTiers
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
            highlightNoteSw = "ATM TSh 1,200–5,900 · BoT TIPS max TSh 2,000 · Lipa Namba / TanQR ya benki TSh 150–1,500 (huduma tofauti).",
            highlightNoteEn = "On-us ATM TZS 1,200–5,900 · BoT TIPS capped TZS 2,000 · Bank Lipa Namba / TanQR TZS 150–1,500.",
            tiers = crdbNmbTiers
        ),
        ProviderTariffProfile(
            channelKey = "Benki",
            displayName = "Benki & Kadi (BoT TIPS)",
            ussdCode = "ATM / Mobile / TanQR",
            channelType = FeeChannelType.BANK,
            minAmount = 1_000L,
            maxTransactionLimit = 20_000_000L,
            maxDailyLimit = 20_000_000L,
            maxBalanceLimit = 0L,
            highlightNoteSw = "Uhamisho (BoT TIPS) TSh 500–2,000 · Lipa Namba / POS / TanQR TSh 200–1,500 · Kuingia ni BURE.",
            highlightNoteEn = "Bank-to-Bank (BoT TIPS) TZS 500–2,000 · Lipa Namba / POS / TanQR TZS 200–1,500 · Incoming FREE.",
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
            normTo == "Lipa Namba" || normFrom == "Lipa Namba" -> FeeOperationType.PAY_LIPA_NAMBA
            normTo == "Taslimu" || AutoAccountingEngine.isDependsMethod(normTo) -> FeeOperationType.CASH_OUT
            FormatUtils.samePaymentMethod(normFrom, normTo) -> FeeOperationType.SEND_SAME_NETWORK
            else -> FeeOperationType.SEND_OTHER_NETWORK
        }
    }

    /**
     * Automatically distinguishes the 3 separate Tanzania mobile-money / bank fee services:
     * 1. Lipa kwa Namba / Lipa kwa Simu / Merchant Till / TanQR -> [FeeOperationType.PAY_LIPA_NAMBA]
     * 2. Cash-Out / Withdrawal ("Kutoa Pesa" at Wakala/ATM) -> [FeeOperationType.CASH_OUT]
     * 3. Sending / Transferring ("Kutuma Pesa" Same Network vs Other Network/Bank) ->
     *    [FeeOperationType.SEND_SAME_NETWORK] / [FeeOperationType.SEND_OTHER_NETWORK]
     */
    fun detectOperationType(
        channel: String,
        description: String = "",
        party: String = "",
        destinationChannel: String? = null,
        fallback: FeeOperationType = FeeOperationType.CASH_OUT
    ): FeeOperationType {
        if (!destinationChannel.isNullOrBlank()) {
            return defaultOperationForTransfer(channel, destinationChannel)
        }
        val normSource = FormatUtils.normalizePaymentMethod(channel)
        val combined = "$description $party".trim().lowercase(java.util.Locale.ROOT)
        if (combined.isBlank()) {
            return if (normSource == "Lipa Namba") FeeOperationType.PAY_LIPA_NAMBA else fallback
        }

        val cashOutSignals = listOf(
            "wakala", "agent", "atm", "kutoa", "toa pesa", "nimetoa", "natoa",
            "cash out", "cashout", "cash-out", "withdraw", "withdrawal", "taslimu", "depends"
        )
        if (cashOutSignals.any { combined.contains(it) }) {
            return FeeOperationType.CASH_OUT
        }

        val lipaNambaSignals = listOf(
            "lipa namba", "lipanamba", "lipa kwa namba", "lipa kwa simu",
            "lipa kwa m-pesa", "lipa kwa mpesa", "lipa kwa tigo", "lipa kwa mixx",
            "lipa kwa yas", "lipa kwa airtel", "lipa kwa halo", "lipa kwa azam",
            "lipa kwa t-pesa", "lipa kwa benki", "namba ya biashara", "namba ya malipo",
            "till", "merchant", "tanqr", "qr code", "scan qr", "pay by phone",
            "lipa bidhaa", "lipa dukani", "lipa duka", "lipa mafuta", "lipa mgahawa",
            "lipa supermarket", "lipa hoteli", "lipa famasi", "lipa sheli"
        )
        val merchantContextSignals = listOf(
            "duka", "dukani", "supermarket", "mgahawa", "restaurant", "hoteli", "hotel",
            "sheli", "petrol", "fuel", "famasi", "pharmacy", "bucha", "bar", "shop", "store"
        )
        val hasLipaKeyword = combined.contains("lipa") || combined.contains("nimelipa") || combined.contains("kulipa")
        if (
            lipaNambaSignals.any { combined.contains(it) } ||
            (hasLipaKeyword && merchantContextSignals.any { combined.contains(it) }) ||
            normSource == "Lipa Namba"
        ) {
            return FeeOperationType.PAY_LIPA_NAMBA
        }

        val mentionedProvider = detectMentionedChannel(combined)
        val isCrossNetwork = mentionedProvider != null &&
            !FormatUtils.samePaymentMethod(normSource, mentionedProvider)

        val sendSignals = listOf(
            "kutuma", "tuma", "nimetuma", "natuma", "mtumie", "kumtumia", "tumia pesa",
            "send", "sent", "transfer", "hamisha", "kuhamisha", "malipo", "lipa", "nimelipa",
            "kulipa", "pay", "paid", "bili", "bill", "luku", "dawasa", "tanesco",
            "pango", "kodi", "mshahara", "mishahara", "ada", "ankara", "invoice"
        )
        val isSendIntent = sendSignals.any { combined.contains(it) }

        return when {
            isCrossNetwork -> FeeOperationType.SEND_OTHER_NETWORK
            isSendIntent -> FeeOperationType.SEND_SAME_NETWORK
            else -> fallback
        }
    }

    private fun detectMentionedChannel(lowerText: String): String? = when {
        lowerText.contains("m-pesa") || lowerText.contains("mpesa") || lowerText.contains("vodacom") -> "M-Pesa"
        lowerText.contains("tigo") || lowerText.contains("mixx") || lowerText.contains("yas") -> "Tigo Pesa"
        lowerText.contains("airtel") -> "Airtel Money"
        lowerText.contains("halo") -> "HaloPesa"
        lowerText.contains("azam") -> "AzamPesa"
        lowerText.contains("t-pesa") || lowerText.contains("tpesa") || lowerText.contains("ttcl") -> "T-Pesa"
        lowerText.contains("crdb") || lowerText.contains("nmb") -> "CRDB / NMB"
        lowerText.contains("benki") || lowerText.contains("bank") || lowerText.contains("nbc") || lowerText.contains("stanbic") || lowerText.contains("absa") || lowerText.contains("dtb") -> "Benki"
        else -> null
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
                FeeOperationType.PAY_LIPA_NAMBA -> 0.003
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
        if (roundedLong <= 0L) {
            return TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = amount,
                maxTransactionLimit = profile.maxTransactionLimit
            )
        }

        val maxLimit = profile.maxTransactionLimit.coerceAtLeast(1L)
        if (roundedLong > maxLimit) {
            val fullChunks = (roundedLong / maxLimit).toInt()
            val remainder = roundedLong % maxLimit
            val maxChunkQuote = quoteWithinSingleLimit(norm, profile, maxLimit, operationType)
            val remQuote = if (remainder > 0L) {
                quoteWithinSingleLimit(norm, profile, remainder, operationType)
            } else {
                null
            }
            val totalOp = FinancialMathEngine.safeMoney(
                (maxChunkQuote.operatorFee * fullChunks) + (remQuote?.operatorFee ?: 0.0)
            )
            val totalLevy = FinancialMathEngine.safeMoney(
                (maxChunkQuote.governmentLevy * fullChunks) + (remQuote?.governmentLevy ?: 0.0)
            )
            val totalCombined = FinancialMathEngine.addMoney(totalOp, totalLevy)
            return TariffQuote(
                channelKey = norm,
                operationType = operationType,
                amount = amount,
                operatorFee = totalOp,
                governmentLevy = totalLevy,
                totalFee = totalCombined,
                matchedTier = maxChunkQuote.matchedTier,
                exceedsSingleLimit = true,
                maxTransactionLimit = profile.maxTransactionLimit,
                chunksCount = fullChunks + (if (remainder > 0L) 1 else 0),
                isAutoCalculated = true
            )
        }

        return quoteWithinSingleLimit(norm, profile, roundedLong, operationType).copy(amount = amount)
    }

    private fun quoteWithinSingleLimit(
        normChannel: String,
        profile: ProviderTariffProfile,
        amountLong: Long,
        operationType: FeeOperationType
    ): TariffQuote {
        val firstTier = profile.tiers.firstOrNull()
        val matched = profile.tiers.firstOrNull { amountLong in it.minAmount..it.maxAmount }
            ?: if (amountLong < (firstTier?.minAmount ?: 0L)) {
                firstTier
            } else {
                profile.tiers.lastOrNull()
            }

        if (matched == null) {
            return TariffQuote(
                channelKey = normChannel,
                operationType = operationType,
                amount = amountLong.toDouble(),
                maxTransactionLimit = profile.maxTransactionLimit
            )
        }

        val (rawOp, rawLevy) = when (operationType) {
            FeeOperationType.CASH_OUT -> matched.operatorFee to matched.governmentLevy
            FeeOperationType.SEND_SAME_NETWORK -> matched.sendSameNetworkFee to 0.0
            FeeOperationType.SEND_OTHER_NETWORK -> matched.sendOtherNetworkFee to 0.0
            FeeOperationType.PAY_LIPA_NAMBA -> matched.lipaNambaFee to 0.0
        }

        // Below official minimum tier (e.g. TZS 1..99 or 1..999 on 1,000-min providers):
        // scale proportionally per shilling so fee stays exact and realistic without exceeding principal.
        if (firstTier != null && amountLong < firstTier.minAmount) {
            val baseTotal = rawOp + rawLevy
            if (baseTotal <= 0.0) {
                return TariffQuote(
                    channelKey = normChannel,
                    operationType = operationType,
                    amount = amountLong.toDouble(),
                    operatorFee = 0.0,
                    governmentLevy = 0.0,
                    totalFee = 0.0,
                    matchedTier = matched,
                    exceedsSingleLimit = false,
                    maxTransactionLimit = profile.maxTransactionLimit
                )
            }
            val ratio = (amountLong.toDouble() / firstTier.minAmount.toDouble()).coerceIn(0.0, 1.0)
            val maxReasonableFee = kotlin.math.floor(amountLong * 0.25).coerceAtLeast(if (amountLong >= 10L) 1.0 else 0.0)
            val scaledTotal = kotlin.math.round(baseTotal * ratio)
                .coerceAtLeast(if (amountLong >= 10L) 1.0 else 0.0)
                .coerceAtMost(maxReasonableFee)
            val levyShare = if (baseTotal > 0.0) rawLevy / baseTotal else 0.0
            val scaledLevy = kotlin.math.round(scaledTotal * levyShare)
            val scaledOp = (scaledTotal - scaledLevy).coerceAtLeast(0.0)
            return TariffQuote(
                channelKey = normChannel,
                operationType = operationType,
                amount = amountLong.toDouble(),
                operatorFee = scaledOp,
                governmentLevy = scaledLevy,
                totalFee = scaledOp + scaledLevy,
                matchedTier = matched,
                exceedsSingleLimit = false,
                maxTransactionLimit = profile.maxTransactionLimit
            )
        }

        return TariffQuote(
            channelKey = normChannel,
            operationType = operationType,
            amount = amountLong.toDouble(),
            operatorFee = rawOp,
            governmentLevy = rawLevy,
            totalFee = rawOp + rawLevy,
            matchedTier = matched,
            exceedsSingleLimit = false,
            maxTransactionLimit = profile.maxTransactionLimit
        )
    }
}
