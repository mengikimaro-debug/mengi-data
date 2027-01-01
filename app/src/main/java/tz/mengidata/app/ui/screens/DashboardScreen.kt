package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import tz.mengidata.app.data.accounting.DetectedAccountsSummary
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.components.AdaptiveBentoPane
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.BusinessHealthScoreCard
import tz.mengidata.app.ui.components.DashboardDetectedAccountsStrip
import tz.mengidata.app.ui.components.HeroDashboardCard
import tz.mengidata.app.ui.components.HeroDashboardEyebrow
import tz.mengidata.app.ui.components.HeroStatusCapsule
import tz.mengidata.app.ui.components.HighBillTodayAlertBanner
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.MengiMotion
import tz.mengidata.app.ui.components.SmartAutoEntrySheet
import tz.mengidata.app.ui.components.DashboardUpdateCapsule
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.luxuryPressScale
import tz.mengidata.app.ui.components.luxurySpecularTopEdge
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.updater.UpdateInfo
import tz.mengidata.app.updater.UpdateUiState
import tz.mengidata.app.viewmodel.DashboardMetrics

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    walletSnapshot: WalletSnapshot = WalletSnapshot(),
    detectedAccountsSummary: DetectedAccountsSummary = DetectedAccountsSummary(),
    notificationListenerEnabled: Boolean = false,
    pendingIncomingAlertsCount: Int = 0,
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
    onOpenNetworkFees: () -> Unit = {},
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
    val perf = LocalDevicePerformance.current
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
            if (selectedPeriod != PeriodFilter.LAST_MONTHS && zeroLossLedger.isTodayBillHigh) {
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
                AnimatedVisibility(
                    visible = selectedPeriod == PeriodFilter.LAST_MONTHS,
                    enter = MengiMotion.luxuryExpandEnter(perf.animationScale),
                    exit = MengiMotion.luxuryExpandExit(perf.animationScale)
                ) {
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
                                // Top Hero Status Header — Primary balance ALWAYS synced 1:1 with System Wallet
                                val isAllTimeView = selectedPeriod == PeriodFilter.ALL
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HeroDashboardEyebrow(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        text = tr(language, "WALLET", "WALLET"),
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatusCapsule(
                                        text = metrics.activePeriodLabel.ifBlank {
                                            FormatUtils.periodDisplayLabel(selectedPeriod, language, selectedPastMonthKey)
                                        }
                                    )
                                }

                                // Calm Matte Balance Display — ALWAYS 1:1 identical with WalletScreen
                                if (privacyMaskEnabled) {
                                    Text(
                                        text = "••••••",
                                        style = MaterialTheme.typography.displayLarge,
                                        color = Color(0xFFFFFFFF)
                                    )
                                } else {
                                    AnimatedMoneyText(
                                        amount = walletSnapshot.totalBalance,
                                        currency = currency,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = Color(0xFFFFFFFF)
                                    )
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

                                // Clean 2-Tile Cashflow Pair — 1:1 identical with Wallet & Ledger for active period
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
                                        label = tr(language, "Kuingia", "Money In"),
                                        amount = walletSnapshot.allCashIn,
                                        currency = currency,
                                        masked = privacyMaskEnabled,
                                        compact = false
                                    )
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowUpward,
                                        iconTint = Color(0xFFFF96A8),
                                        iconBg = Color(0xFF34141D),
                                        containerColor = colors.heroTileBg,
                                        borderColor = colors.heroTileBorder,
                                        label = tr(language, "Kutoka", "Money Out"),
                                        amount = walletSnapshot.allCashOut,
                                        currency = currency,
                                        masked = privacyMaskEnabled,
                                        compact = false
                                    )
                                }

                                // Clean Primary Actions (No repeated nav shortcuts)
                                val addInteraction = remember { MutableInteractionSource() }
                                val smartInteraction = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onQuickAddTransaction,
                                        interactionSource = addInteraction,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFFFFFF),
                                            contentColor = Color(0xFF070708)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(48.dp)
                                            .luxuryPressScale(addInteraction)
                                            .testTag("dashboard_add_txn_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(tr(language, "Rekodi", "New Entry"), maxLines = 1, fontWeight = FontWeight.ExtraBold)
                                    }
                                    FilledTonalButton(
                                        onClick = { showSmartEntry = true },
                                        interactionSource = smartInteraction,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xB8111216),
                                            contentColor = Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                        contentPadding = PaddingValues(horizontal = 14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .luxuryPressScale(smartInteraction)
                                            .testTag("dashboard_smart_auto_btn")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(tr(language, "Haraka", "Smart"), maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                }
                    }
                }
            }

            // Live Bank & Mobile Money Detected Accounts + Pending Outgoing (Responsive 2-pane on wide displays)
            val showDetectedStrip = selectedPeriod != PeriodFilter.LAST_MONTHS || pendingIncomingAlertsCount > 0
            val showPendingSummary = metrics.pendingOutgoingCount > 0 || metrics.pendingOutgoingPaid > 0.005
            if (showDetectedStrip && showPendingSummary) {
                item(key = "dashboard_detected_and_pending_bento") {
                    AdaptiveBentoPane(
                        breakpoint = 700.dp,
                        first = {
                            PremiumReveal(delayMillis = 70) {
                                DashboardDetectedAccountsStrip(
                                    summary = detectedAccountsSummary,
                                    listenerEnabled = notificationListenerEnabled,
                                    currency = currency,
                                    language = language,
                                    masked = privacyMaskEnabled,
                                    onOpenWallet = onOpenWallet,
                                    pendingAlertsCount = pendingIncomingAlertsCount
                                )
                            }
                        },
                        second = {
                            PremiumReveal(delayMillis = 140) {
                                DashboardPendingSummaryCard(
                                    metrics = metrics,
                                    currency = currency,
                                    language = language,
                                    privacyMaskEnabled = privacyMaskEnabled,
                                    onClick = onOpenPendingTransactions
                                )
                            }
                        }
                    )
                }
            } else if (showDetectedStrip) {
                item(key = "dashboard_detected_accounts") {
                    PremiumReveal(delayMillis = 70) {
                        DashboardDetectedAccountsStrip(
                            summary = detectedAccountsSummary,
                            listenerEnabled = notificationListenerEnabled,
                            currency = currency,
                            language = language,
                            masked = privacyMaskEnabled,
                            onOpenWallet = onOpenWallet,
                            pendingAlertsCount = pendingIncomingAlertsCount
                        )
                    }
                }
            } else if (showPendingSummary) {
                item(key = "pending_outgoing_summary") {
                    PremiumReveal(delayMillis = 70) {
                        DashboardPendingSummaryCard(
                            metrics = metrics,
                            currency = currency,
                            language = language,
                            privacyMaskEnabled = privacyMaskEnabled,
                            onClick = onOpenPendingTransactions
                        )
                    }
                }
            }

            // Business Intelligence & Health Score + Live Obligations & Reserves Snapshot (Bento on >= 700.dp)
            item(key = "business_health_and_pulse_bento") {
                AdaptiveBentoPane(
                    breakpoint = 700.dp,
                    first = {
                        PremiumReveal(delayMillis = 160) {
                            BusinessHealthScoreCard(
                                report = businessHealth,
                                language = language,
                                masked = privacyMaskEnabled,
                                onNavigateModule = { route ->
                                    when (route) {
                                        "transactions" -> onOpenTransactions()
                                        "wallet" -> onOpenWallet()
                                        "bills" -> onOpenBills()
                                        "invoices" -> onOpenInvoices()
                                        "savings" -> onOpenHub()
                                        "network_fees" -> onOpenNetworkFees()
                                        "settings" -> onOpenSettings()
                                    }
                                }
                            )
                        }
                    },
                    second = {
                        PremiumReveal(delayMillis = 230) {
                            DashboardObligationsSnapshotCard(
                                metrics = metrics,
                                currency = currency,
                                language = language,
                                masked = privacyMaskEnabled,
                                onOpenInvoices = onOpenInvoices,
                                onOpenBills = onOpenBills,
                                onOpenHub = onOpenHub
                            )
                        }
                    }
                )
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
private fun DashboardPendingSummaryCard(
    metrics: DashboardMetrics,
    currency: String,
    language: AppLanguage,
    privacyMaskEnabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalMengiColors.current
    MengiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_pending_summary_card"),
        onClick = onClick,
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
                    text = tr(language, "Yanayosubiri", "Pending"),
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
                modifier = Modifier
                    .weight(1f)
                    .luxurySpecularTopEdge(16.dp, if (colors.isDark) 0.10f else 0.35f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = tr(language, "Bado", "Remaining"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.expense
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(metrics.pendingPayables, currency),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.expense,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .luxurySpecularTopEdge(16.dp, if (colors.isDark) 0.10f else 0.35f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = tr(language, "Imelipwa", "Paid"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(metrics.pendingOutgoingPaid, currency),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardObligationsSnapshotCard(
    metrics: DashboardMetrics,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onOpenInvoices: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenHub: () -> Unit
) {
    val colors = LocalMengiColors.current
    val totalReceivable = metrics.receivablesBalance + metrics.pendingIncomingTotal
    MengiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_snapshot_card"),
        contentPadding = 16.dp
    ) {
        Text(
            text = tr(language, "Muhtasari wa Shughuli", "Workspace Pulse"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DashboardPulseRow(
                icon = Icons.Rounded.Description,
                iconTint = colors.income,
                iconBg = colors.incomeSoft,
                title = tr(language, "Ankara & Madeni ya Nje", "Invoices & Receivables"),
                value = if (masked) "••••" else FormatUtils.formatMoney(totalReceivable, currency),
                valueColor = colors.income,
                onClick = onOpenInvoices,
                testTag = "dashboard_pulse_invoices_btn"
            )
            DashboardPulseRow(
                icon = Icons.Rounded.Home,
                iconTint = if (metrics.overdueBillsCount > 0) colors.expense else MaterialTheme.colorScheme.primary,
                iconBg = if (metrics.overdueBillsCount > 0) colors.expenseSoft else colors.subtleSurface,
                title = if (metrics.overdueBillsCount > 0) {
                    tr(language, "Bili (${metrics.overdueBillsCount} zimepita)", "Bills (${metrics.overdueBillsCount} overdue)")
                } else {
                    tr(language, "Bili Zinazodaiwa", "Upcoming Bills")
                },
                value = if (masked) "••••" else FormatUtils.formatMoney(metrics.unpaidBillsTotal, currency),
                valueColor = if (metrics.unpaidBillsTotal > 0.005) colors.expense else MaterialTheme.colorScheme.onSurface,
                onClick = onOpenBills,
                testTag = "dashboard_pulse_bills_btn"
            )
            DashboardPulseRow(
                icon = Icons.Rounded.Savings,
                iconTint = colors.savings,
                iconBg = colors.savingsSoft,
                title = tr(language, "Akiba Iliyohifadhiwa", "Savings Reserve"),
                value = if (masked) "••••" else FormatUtils.formatMoney(metrics.totalSavings, currency),
                valueColor = colors.savings,
                onClick = onOpenHub,
                testTag = "dashboard_pulse_savings_btn"
            )
        }
    }
}

@Composable
private fun DashboardPulseRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    value: String,
    valueColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalMengiColors.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(16.dp),
        color = colors.subtleSurface,
        border = BorderStroke(1.dp, colors.luxuryGoldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .luxuryPressScale(interaction, pressedScale = 0.968f)
            .luxurySpecularTopEdge(16.dp, if (colors.isDark) 0.24f else 0.55f, tintColor = colors.luxuryGold)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                softWrap = false
            )
        }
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
    val colors = LocalMengiColors.current
    val isDark = colors.isDark
    Surface(
        modifier = modifier.luxurySpecularTopEdge(18.dp, 0.32f, tintColor = colors.luxuryGold),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, colors.luxuryGoldBorder)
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
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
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
