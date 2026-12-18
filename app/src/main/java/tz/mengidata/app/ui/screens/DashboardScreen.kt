package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.BusinessHealthReport
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.WalletSnapshot
import tz.mengidata.app.data.accounting.ZeroLossLedgerSummary
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.BusinessHealthScoreCard
import tz.mengidata.app.ui.components.HeroArchitecturalBackdrop
import tz.mengidata.app.ui.components.HeroDashboardCard
import tz.mengidata.app.ui.components.HeroDashboardEyebrow
import tz.mengidata.app.ui.components.HeroStatusCapsule
import tz.mengidata.app.ui.components.HighBillTodayAlertBanner
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PaymentBrandBadge
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.MengiMotion
import tz.mengidata.app.ui.components.SmartAutoEntrySheet
import tz.mengidata.app.ui.components.SpendingTrendsChartCard
import tz.mengidata.app.ui.components.DashboardUpdateCapsule
import tz.mengidata.app.ui.components.ReUiButtonShape
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.heroDashboardBrush
import tz.mengidata.app.updater.UpdateInfo
import tz.mengidata.app.updater.UpdateUiState
import tz.mengidata.app.viewmodel.DashboardMetrics

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    walletSnapshot: WalletSnapshot = WalletSnapshot(),
    zeroLossLedger: ZeroLossLedgerSummary,
    businessHealth: BusinessHealthReport,
    knownParties: List<PartySummary> = emptyList(),
    privacyMaskEnabled: Boolean,
    settings: BusinessSettingsEntity,
    selectedPeriod: PeriodFilter,
    selectedPastMonthKey: String = FormatUtils.previousMonthKey(),
    language: AppLanguage,
    updateState: UpdateUiState,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onSelectPastMonth: (String) -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onOpenTransactions: () -> Unit,
    onOpenPendingTransactions: () -> Unit = onOpenTransactions,
    onOpenPendingIncomingTransactions: () -> Unit = onOpenPendingTransactions,
    onOpenInvoices: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickAddTransaction: () -> Unit,
    onSaveSmartAutoEntry: (String, Double, String, String, String, AutoBucket?, Boolean, Boolean, Double, String) -> Unit,
    onExportColorExcel: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit = {},
    onCancelDownloadUpdate: () -> Unit = {},
    onOpenInstallPermissionSettings: () -> Unit = {},
    onOpenUpdateScreen: () -> Unit = {},
    onInstallReadyApk: (UpdateInfo, String) -> Unit = { info, _ -> onDownloadUpdate(info) }
) {
    val colors = LocalMengiColors.current
    val currency = settings.currency.ifBlank { "TZS" }
    var showSmartEntry by remember { mutableStateOf(false) }
    var dismissedUpdateVersion by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sleek Non-Intrusive Software Update Banner (Available / Downloading / ReadyToInstall / Permission)
            val bannerVersion = when (updateState) {
                is UpdateUiState.Available -> updateState.info.version
                is UpdateUiState.ReadyToInstall -> updateState.info.version
                is UpdateUiState.Downloading -> updateState.info.version
                is UpdateUiState.Verifying -> updateState.info.version
                is UpdateUiState.PermissionRequired -> updateState.info.version
                else -> null
            }
            val showUpdateBanner = bannerVersion != null && (
                updateState is UpdateUiState.Downloading ||
                    updateState is UpdateUiState.Verifying ||
                    updateState is UpdateUiState.ReadyToInstall ||
                    dismissedUpdateVersion != bannerVersion
                )
            if (showUpdateBanner) {
                item(key = "dashboard_update_banner") {
                    DashboardUpdateCapsule(
                        updateState = updateState,
                        language = language,
                        onOpenSettings = onOpenUpdateScreen,
                        onDownloadUpdate = { info ->
                            val current = updateState
                            if (current is UpdateUiState.ReadyToInstall) {
                                onInstallReadyApk(current.info, current.apkPath)
                            } else {
                                onDownloadUpdate(info)
                            }
                        },
                        onCancelDownload = onCancelDownloadUpdate,
                        onOpenInstallPermissionSettings = onOpenInstallPermissionSettings
                    )
                }
            }

            // High Bill Today Soft Alert Banner
            if (zeroLossLedger.isTodayBillHigh) {
                item(key = "high_bill_alert") {
                    HighBillTodayAlertBanner(
                        ledger = zeroLossLedger,
                        currency = currency,
                        language = language,
                        onOpenBills = onOpenBills,
                        onExportColorReport = onExportColorExcel
                    )
                }
            }

            // Samsung One UI 8.5 Viewing Area Header + Pill Period Selector
            item(key = "header") {
                OneUiScreenHeader(
                    title = tr(language, "Dashibodi", "Dashboard")
                )
                Spacer(Modifier.height(10.dp))
                PeriodSelectorRow(
                    selected = selectedPeriod,
                    language = language,
                    onSelect = onSelectPeriod
                )
                AnimatedVisibility(visible = selectedPeriod == PeriodFilter.LAST_MONTHS) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        PastMonthSelectorRow(
                            months = metrics.completedPastMonths,
                            selectedMonthKey = selectedPastMonthKey,
                            onSelectMonth = onSelectPastMonth
                        )
                    }
                }
            }

            // Executive 70% Smoke Grey + 30% Cherry Red Dashboard Hero Card
            item(key = "hero_balance") {
                PremiumReveal(delayMillis = 0) {
                    HeroDashboardCard(
                        contentPadding = 20.dp,
                        contentSpacing = 14.dp,
                        modifier = Modifier.testTag("dashboard_hero_card")
                    ) {
                                // Top Hero Status Header
                                val isAllTimeView = selectedPeriod == PeriodFilter.ALL
                                val heroDisplayAmount = if (isAllTimeView) walletSnapshot.totalBalance else metrics.periodRealNet
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HeroDashboardEyebrow(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        text = if (isAllTimeView) {
                                            tr(language, "SALIO LA WALLET (MFUMO)", "SYSTEM WALLET BALANCE")
                                        } else {
                                            tr(language, "BAKI HALISI LA KIPINDI", "PERIOD REAL NET")
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatusCapsule(
                                        text = metrics.activePeriodLabel.ifBlank {
                                            FormatUtils.periodDisplayLabel(selectedPeriod, language, selectedPastMonthKey)
                                        }
                                    )
                                }

                                // Calm Matte Balance Display — synchronized 1:1 with Wallet
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (privacyMaskEnabled) {
                                        Text(
                                            text = "••••••",
                                            style = MaterialTheme.typography.displayLarge,
                                            color = Color(0xFFFFFFFF)
                                        )
                                    } else {
                                        AnimatedMoneyText(
                                            amount = heroDisplayAmount,
                                            currency = currency,
                                            style = MaterialTheme.typography.displayLarge,
                                            color = Color(0xFFFFFFFF)
                                        )
                                    }

                                    if (!privacyMaskEnabled) {
                                        if (!isAllTimeView) {
                                            Surface(
                                                onClick = onOpenWallet,
                                                shape = RoundedCornerShape(14.dp),
                                                color = colors.heroTileBg,
                                                border = BorderStroke(1.dp, colors.heroTileBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("dashboard_hero_wallet_sync_pill")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                                                contentDescription = null,
                                                                tint = Color(0xFFD4D4DC),
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Text(
                                                                text = tr(language, "Salio la Wallet (Jumla)", "Wallet Balance (Total)"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFFDCDCE4)
                                                            )
                                                        }
                                                        Text(
                                                            text = FormatUtils.formatMoney(walletSnapshot.totalBalance, currency),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (walletSnapshot.totalBalance < 0.0) Color(0xFFF49AA8) else Color(0xFFFFFFFF),
                                                            maxLines = 1
                                                        )
                                                    }
                                                    val periodNotes = buildList {
                                                        if (kotlin.math.abs(walletSnapshot.dependsBalance) > 0.005) {
                                                            add(
                                                                tr(language, "Na Depends: ", "Incl. Depends: ") +
                                                                    FormatUtils.formatCompactMoney(walletSnapshot.totalCashWithDepends, currency)
                                                            )
                                                        }
                                                        if (metrics.periodSavingsOutflow > 0.005 || metrics.periodSavingsWithdrawals > 0.005) {
                                                            add(
                                                                tr(language, "Baada ya Akiba: ", "After Savings: ") +
                                                                    FormatUtils.formatCompactMoney(metrics.netProfit, currency)
                                                            )
                                                        }
                                                        if (metrics.periodTransfersCount > 0) {
                                                            add(
                                                                tr(language, "Uhamisho: ", "Transfers: ") +
                                                                    FormatUtils.formatCompactMoney(metrics.periodTransfersVolume, currency)
                                                            )
                                                        }
                                                        if (kotlin.math.abs(metrics.periodBalanceSyncNet) > 0.005) {
                                                            val sign = if (metrics.periodBalanceSyncNet >= 0.0) "+" else ""
                                                            add("Sync: $sign${FormatUtils.formatCompactMoney(metrics.periodBalanceSyncNet, currency)}")
                                                        }
                                                    }
                                                    if (periodNotes.isNotEmpty()) {
                                                        Text(
                                                            text = periodNotes.joinToString("  ·  "),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Color(0xFFC8C8D4),
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        } else if (
                                            walletSnapshot.realMoneyIn > 0.005 ||
                                            walletSnapshot.realMoneyOut > 0.005 ||
                                            kotlin.math.abs(walletSnapshot.dependsBalance) > 0.005 ||
                                            kotlin.math.abs(walletSnapshot.balanceSyncNetAdjustment) > 0.005 ||
                                            kotlin.math.abs(walletSnapshot.unpairedTransferDelta) > 0.005
                                        ) {
                                            val syncParts = buildList {
                                                add(
                                                    tr(language, "Baki Halisi (In − Out): ", "Real Net (In − Out): ") +
                                                        FormatUtils.formatCompactMoney(walletSnapshot.realNetOperatingBalance, currency)
                                                )
                                                if (kotlin.math.abs(walletSnapshot.dependsBalance) > 0.005) {
                                                    add(
                                                        tr(language, "Na Depends: ", "Incl. Depends: ") +
                                                            FormatUtils.formatCompactMoney(walletSnapshot.totalCashWithDepends, currency)
                                                    )
                                                }
                                                if (kotlin.math.abs(walletSnapshot.balanceSyncNetAdjustment) > 0.005) {
                                                    val sign = if (walletSnapshot.balanceSyncNetAdjustment >= 0.0) "+" else ""
                                                    add(
                                                        tr(language, "Salio Halisi: ", "Sync Adj: ") +
                                                            "$sign${FormatUtils.formatCompactMoney(walletSnapshot.balanceSyncNetAdjustment, currency)}"
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = colors.heroTileBg,
                                                border = BorderStroke(1.dp, colors.heroTileBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = syncParts.joinToString("  ·  "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFDCDCE4),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Animated Matte 4-Segment Cashflow Proportion Track (aligned with Real Operating Flow)
                                val combinedTrackedOut = tz.mengidata.app.data.accounting.FinancialMathEngine.addMoney(
                                    metrics.periodRealOutflow,
                                    metrics.periodSavingsOutflow
                                )
                                val flowBase = (metrics.periodOperatingIncome.coerceAtLeast(combinedTrackedOut)).coerceAtLeast(1.0)
                                val nonHouseholdRealOut = tz.mengidata.app.data.accounting.FinancialMathEngine
                                    .subtractMoney(metrics.periodRealOutflow, metrics.periodHouseholdBills)
                                    .coerceAtLeast(0.0)
                                val personalTarget = ((nonHouseholdRealOut / flowBase).toFloat()).let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
                                val householdMax = (1f - personalTarget).coerceAtLeast(0f)
                                val householdTarget = ((metrics.periodHouseholdBills / flowBase).toFloat()).let { if (it.isFinite()) it.coerceIn(0f, householdMax) else 0f }
                                val savingsMax = (1f - personalTarget - householdTarget).coerceAtLeast(0f)
                                val savingsTarget = ((metrics.periodSavingsOutflow / flowBase).toFloat()).let { if (it.isFinite()) it.coerceIn(0f, savingsMax) else 0f }
                                val keptTarget = (1f - personalTarget - householdTarget - savingsTarget).coerceAtLeast(0f)
                                val keptShare by animateFloatAsState(
                                    targetValue = keptTarget,
                                    animationSpec = tween(520, easing = MengiMotion.EmphasizedDecelerate),
                                    label = "dash_kept_share"
                                )
                                val personalShare by animateFloatAsState(
                                    targetValue = personalTarget,
                                    animationSpec = tween(520, easing = MengiMotion.EmphasizedDecelerate),
                                    label = "dash_personal_share"
                                )
                                val householdShare by animateFloatAsState(
                                    targetValue = householdTarget,
                                    animationSpec = tween(520, easing = MengiMotion.EmphasizedDecelerate),
                                    label = "dash_household_share"
                                )
                                val savingsShare by animateFloatAsState(
                                    targetValue = savingsTarget,
                                    animationSpec = tween(520, easing = MengiMotion.EmphasizedDecelerate),
                                    label = "dash_savings_share"
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.36f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (keptShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(keptShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF7FD9B3))
                                            )
                                        }
                                        if (personalShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(personalShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFEF5370))
                                            )
                                        }
                                        if (householdShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(householdShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFA2A6B4))
                                            )
                                        }
                                        if (savingsShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(savingsShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFE0E2EC))
                                            )
                                        }
                                    }
                                }

                                // Primary Real Cashflow Pair: Kiliingia Halisi vs Kimetumika Halisi (Savings shown separately)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowDownward,
                                        iconTint = Color(0xFF7FD9B3),
                                        iconBg = Color(0xFF112920),
                                        containerColor = colors.heroTileBg,
                                        borderColor = colors.heroTileBorder,
                                        label = tr(language, "Kiliingia Halisi", "Real Money In"),
                                        amount = metrics.periodOperatingIncome,
                                        currency = currency,
                                        masked = privacyMaskEnabled,
                                        compact = false,
                                        subtitle = if (!privacyMaskEnabled && metrics.periodSavingsWithdrawals > 0.005) {
                                            "${tr(language, "Toa Akiba", "From Savings")}: +${FormatUtils.formatCompactMoney(metrics.periodSavingsWithdrawals, currency)}"
                                        } else null
                                    )
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowUpward,
                                        iconTint = Color(0xFFFF96A8),
                                        iconBg = Color(0xFF34141D),
                                        containerColor = colors.heroTileBg,
                                        borderColor = colors.heroTileBorder,
                                        label = tr(language, "Kimetumika Halisi", "Real Money Out"),
                                        amount = metrics.periodRealOutflow,
                                        currency = currency,
                                        masked = privacyMaskEnabled,
                                        compact = false,
                                        subtitle = if (!privacyMaskEnabled && metrics.periodSavingsOutflow > 0.005) {
                                            "${tr(language, "Weka Akiba", "To Savings")}: ${FormatUtils.formatCompactMoney(metrics.periodSavingsOutflow, currency)}"
                                        } else null
                                    )
                                }

                                // Exact Breakdown of Real Outflows + Savings & Real Net
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.heroTileBg,
                                    border = BorderStroke(1.dp, colors.heroTileBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HeroBreakdownCell(
                                                modifier = Modifier.weight(1f),
                                                label = tr(language, "Matumizi", "Expenses"),
                                                amount = tz.mengidata.app.data.accounting.FinancialMathEngine.addMoney(
                                                    metrics.periodDirectExpenses,
                                                    metrics.periodDependsSpent
                                                ),
                                                currency = currency,
                                                masked = privacyMaskEnabled,
                                                subtitle = if (!privacyMaskEnabled && metrics.periodDependsSpent > 0.005) {
                                                    "Depends: ${FormatUtils.formatCompactMoney(metrics.periodDependsSpent, currency)}"
                                                } else null
                                            )
                                            HeroBreakdownCell(
                                                modifier = Modifier.weight(1f),
                                                label = tr(language, "Bili Zangu", "My Bills"),
                                                amount = metrics.periodBillsPaid,
                                                currency = currency,
                                                masked = privacyMaskEnabled
                                            )
                                            HeroBreakdownCell(
                                                modifier = Modifier.weight(1f),
                                                label = tr(language, "Nyumbani", "Household"),
                                                amount = metrics.periodHouseholdBills,
                                                currency = currency,
                                                masked = privacyMaskEnabled
                                            )
                                        }
                                        if (
                                            metrics.periodNetworkFees > 0.005 ||
                                            metrics.periodSavingsOutflow > 0.005 ||
                                            metrics.totalSavings > 0.005 ||
                                            metrics.periodOperatingIncome > 0.005 ||
                                            metrics.periodRealOutflow > 0.005
                                        ) {
                                            HorizontalDivider(
                                                thickness = 0.6.dp,
                                                color = Color(0xFF2B2B33)
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                HeroBreakdownCell(
                                                    modifier = Modifier.weight(1f),
                                                    label = tr(language, "Makato", "Fees"),
                                                    amount = metrics.periodNetworkFees,
                                                    currency = currency,
                                                    masked = privacyMaskEnabled
                                                )
                                                HeroBreakdownCell(
                                                    modifier = Modifier.weight(1f),
                                                    label = tr(language, "Akiba", "Savings"),
                                                    amount = metrics.periodSavingsOutflow,
                                                    currency = currency,
                                                    masked = privacyMaskEnabled,
                                                    subtitle = if (!privacyMaskEnabled &&
                                                        metrics.totalSavings > 0.005 &&
                                                        kotlin.math.abs(metrics.totalSavings - metrics.periodSavingsOutflow) > 0.005
                                                    ) {
                                                        "${tr(language, "Jumla", "Vault")}: ${FormatUtils.formatCompactMoney(metrics.totalSavings, currency)}"
                                                    } else null
                                                )
                                                HeroBreakdownCell(
                                                    modifier = Modifier.weight(1f),
                                                    label = tr(language, "Baki Halisi", "Real Net"),
                                                    amount = metrics.periodRealNet,
                                                    currency = currency,
                                                    masked = privacyMaskEnabled
                                                )
                                            }
                                        }
                                    }
                                }

                                // Crisp Quick-Action Pill Dock inside Hero
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onQuickAddTransaction,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFFFFFF),
                                            contentColor = Color(0xFF070708)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp),
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .height(48.dp)
                                            .testTag("dashboard_add_txn_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Rekodi", "New Entry"), maxLines = 1, fontWeight = FontWeight.ExtraBold)
                                    }
                                    FilledTonalButton(
                                        onClick = { showSmartEntry = true },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xB8111216),
                                            contentColor = Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dashboard_smart_auto_btn")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Haraka", "Smart"), maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenInvoices,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xB8111216),
                                            contentColor = Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dashboard_invoices_btn")
                                    ) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Ankara", "Invoices"), maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                }
                    }
                }
            }

            // Live System-Wide Wallet Bar (1-Tap to Wallet)
            item(key = "dashboard_wallet_bar") {
                PremiumReveal(delayMillis = 15) {
                    Surface(
                        onClick = onOpenWallet,
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        tonalElevation = 0.dp,
                        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_wallet_bar")
                    ) {
                        val activeAccounts = remember(walletSnapshot.channels) {
                            walletSnapshot.channels
                                .filter { it.transactionCount > 0 || kotlin.math.abs(it.balance) > 0.005 }
                                .sortedByDescending { kotlin.math.abs(it.balance) }
                                .take(4)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = tr(language, "Wallet", "Wallet"),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = tr(language, "Wallet", "Wallet"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        StatusPill(
                                            text = if (walletSnapshot.dependsBalance > 0.005 && !privacyMaskEnabled) {
                                                "Depends: ${FormatUtils.formatCompactMoney(walletSnapshot.dependsBalance, currency)}"
                                            } else {
                                                "${walletSnapshot.activeChannelsCount.coerceAtLeast(1)} ${tr(language, "njia", "accts")}"
                                            },
                                            containerColor = if (walletSnapshot.dependsBalance > 0.005) colors.warningSoft else colors.subtleSurface,
                                            contentColor = if (walletSnapshot.dependsBalance > 0.005) colors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (privacyMaskEnabled) {
                                            "••••••"
                                        } else {
                                            val baseFlow = "+${FormatUtils.formatCompactMoney(walletSnapshot.realMoneyIn, currency)}  ·  -${FormatUtils.formatCompactMoney(walletSnapshot.realMoneyOut, currency)}"
                                            "$baseFlow  ·  ${tr(language, "Halisi", "Real Net")}: ${FormatUtils.formatCompactMoney(walletSnapshot.realNetOperatingBalance, currency)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (privacyMaskEnabled) "••••••" else FormatUtils.formatMoney(walletSnapshot.totalBalance, currency),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (walletSnapshot.totalBalance < 0.0) colors.expense else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (!privacyMaskEnabled && kotlin.math.abs(walletSnapshot.dependsBalance) > 0.005) {
                                            "${tr(language, "Jumla", "Total")}: ${FormatUtils.formatCompactMoney(walletSnapshot.totalCashWithDepends, currency)}"
                                        } else {
                                            tr(language, "Fungua →", "Open →")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (activeAccounts.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    activeAccounts.forEach { acc ->
                                        Surface(
                                            shape = ReUiButtonShape,
                                            color = colors.subtleSurface,
                                            border = BorderStroke(1.dp, colors.cardBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                PaymentBrandBadge(
                                                    channelKey = acc.channelKey,
                                                    size = 18.dp
                                                )
                                                Text(
                                                    text = FormatUtils.localizedMethod(acc.channelKey, language),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = if (privacyMaskEnabled) "•••" else FormatUtils.formatCompactMoney(acc.balance, currency),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (acc.balance < 0.0) colors.expense else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live System Quick Command Grid (1-Tap to Core Modules)
            item(key = "dashboard_quick_hub_grid") {
                PremiumReveal(delayMillis = 30) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_quick_hub_grid"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val quickItems = listOf(
                            Triple(Icons.Rounded.SwapHoriz, tr(language, "Miamala", "Ledger"), onOpenTransactions),
                            Triple(Icons.Rounded.Home, tr(language, "Bili", "Bills"), onOpenBills),
                            Triple(Icons.Rounded.Savings, tr(language, "Akiba", "Savings"), onOpenHub),
                            Triple(Icons.Rounded.TableChart, tr(language, "Excel", "Report"), onExportColorExcel)
                        )
                        quickItems.forEachIndexed { index, (icon, label, action) ->
                            Surface(
                                onClick = action,
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                tonalElevation = 0.dp,
                                shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 68.dp)
                                    .testTag("dashboard_quick_tile_$index")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = ReUiButtonShape,
                                        color = colors.subtleSurface,
                                        border = BorderStroke(1.dp, colors.cardBorder),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Business Intelligence & Health Score Card
            item(key = "business_health_card") {
                PremiumReveal(delayMillis = 50) {
                    BusinessHealthScoreCard(
                        report = businessHealth,
                        language = language
                    )
                }
            }

            // Pending Outgoing Payments Card (Roomy, Readable Full-Width Layout)
            if (metrics.pendingOutgoingCount > 0 || metrics.pendingOutgoingPaid > 0.005) {
                item(key = "pending_outgoing_summary") {
                    PremiumReveal(delayMillis = 120) {
                        MengiCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_pending_summary_card"),
                            onClick = onOpenPendingTransactions,
                            contentPadding = 16.dp
                        ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = colors.expense,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = tr(language, "Malipo Yanayosubiri Kulipa", "Pending Outgoing Payments"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    StatusPill(
                                        text = tr(
                                            language,
                                            "${metrics.pendingOutgoingCount} wazi",
                                            "${metrics.pendingOutgoingCount} open"
                                        ),
                                        containerColor = colors.expenseSoft,
                                        contentColor = colors.expense
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.expenseSoft,
                                        border = BorderStroke(1.dp, colors.expense.copy(alpha = 0.25f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                            Text(
                                                text = tr(language, "Bado Kulipa", "Remaining Out"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.expense
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(metrics.pendingPayables, currency),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colors.expense
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.subtleSurface,
                                        border = BorderStroke(1.dp, colors.cardBorder),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                            Text(
                                                text = tr(language, "Umelipa Tayari", "Paid So Far"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(metrics.pendingOutgoingPaid, currency),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                        }
                    }
                }
            }

            // Interactive Monthly Spending & Savings Trends Chart (Household vs Personal vs Savings)
            item(key = "spending_trends_chart_card") {
                PremiumReveal(delayMillis = 150) {
                    SpendingTrendsChartCard(
                        points = metrics.spendingTrendPoints,
                        totalSavings = metrics.totalSavings,
                        totalSavingsTarget = metrics.totalSavingsTarget,
                        currency = currency,
                        language = language,
                        privacyMaskEnabled = privacyMaskEnabled,
                        onOpenSavings = onOpenHub
                    )
                }
            }
        }
    }

    if (showSmartEntry) {
        SmartAutoEntrySheet(
            language = language,
            currency = settings.currency.ifBlank { "TZS" },
            knownParties = knownParties,
            onDismiss = { showSmartEntry = false },
            onSave = { desc, amt, party, method, date, overrideBucket, markBillPaid, isPending, partialPaid, expectedDate ->
                onSaveSmartAutoEntry(desc, amt, party, method, date, overrideBucket, markBillPaid, isPending, partialPaid, expectedDate)
                showSmartEntry = false
            }
        )
    }
}

@Composable
private fun HeroStatChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    label: String,
    amount: Double,
    currency: String,
    masked: Boolean = false,
    compact: Boolean = true,
    containerColor: Color = Color(0xFF151518),
    borderColor: Color = Color(0xFF2B2B31),
    iconBg: Color = Color(0xFF222227),
    subtitle: String? = null
) {
    val isDark = LocalMengiColors.current.isDark
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFD6D6DE) else Color(0xFFD0D4DE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (masked) {
                    Text(
                        text = "••••",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFFFFF)
                    )
                } else {
                    AnimatedMoneyText(
                        amount = amount,
                        currency = currency,
                        compact = compact,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isDark) Color(0xFFECEFF4) else Color(0xFFFFFFFF)
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFC5C5D2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBreakdownCell(
    modifier: Modifier = Modifier,
    label: String,
    amount: Double,
    currency: String,
    masked: Boolean = false,
    subtitle: String? = null
) {
    val isDark = LocalMengiColors.current.isDark
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFD8D8E0),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (masked) "••••" else FormatUtils.formatMoney(amount, currency),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFFFFF),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFC8C8D2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
