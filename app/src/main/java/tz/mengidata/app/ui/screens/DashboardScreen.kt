package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import tz.mengidata.app.ui.components.HighBillTodayAlertBanner
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.AnimatedCherryPulseDot
import tz.mengidata.app.ui.components.PulsingStatusDot
import tz.mengidata.app.ui.components.SmartAutoEntrySheet
import tz.mengidata.app.ui.components.SpendingTrendsChartCard
import tz.mengidata.app.ui.components.DashboardUpdateCapsule
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.cherryRedPartialNeonEdge
import tz.mengidata.app.ui.theme.LocalMengiColors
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

            // Matte Android 17 Bento Hero Balance Card (Zero Green / Zero Glow / Zero Glare)
            item(key = "hero_balance") {
                PremiumReveal(delayMillis = 0) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = colors.heroStart,
                        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF2B2E38) else Color(0xFF2D303A)),
                        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .cherryRedPartialNeonEdge(
                                cornerRadius = 34.dp,
                                isDark = colors.isDark,
                                startFraction = 0.08f,
                                endFraction = 0.40f
                            )
                            .testTag("dashboard_hero_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(colors.heroStart, colors.heroMid, colors.heroEnd)
                                    )
                                )
                        ) {
                            HeroArchitecturalBackdrop(modifier = Modifier.matchParentSize())
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(15.dp)
                            ) {
                                // Top Hero Status Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedCherryPulseDot(size = 7.5.dp, isDark = true)
                                        Text(
                                            text = tr(language, "SALIO", "BALANCE"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (colors.isDark) Color(0xFFB4BAC6) else Color(0xFFD0D4DE)
                                        )
                                    }
                                    StatusPill(
                                        text = metrics.activePeriodLabel.ifBlank {
                                            FormatUtils.periodDisplayLabel(selectedPeriod, language, selectedPastMonthKey)
                                        },
                                        containerColor = if (colors.isDark) Color(0xFF242730) else Color(0xFFFFFFFF),
                                        contentColor = if (colors.isDark) Color(0xFFF2F3F5) else Color(0xFF101216)
                                    )
                                }

                                // Calm Matte Balance Display
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (privacyMaskEnabled) {
                                        Text(
                                            text = "••••••",
                                            style = MaterialTheme.typography.displayLarge,
                                            color = if (colors.isDark) Color(0xFFECEFF4) else Color(0xFFFFFFFF)
                                        )
                                    } else {
                                        AnimatedMoneyText(
                                            amount = metrics.netProfit,
                                            currency = currency,
                                            style = MaterialTheme.typography.displayLarge,
                                            color = if (colors.isDark) Color(0xFFECEFF4) else Color(0xFFFFFFFF)
                                        )
                                    }
                                }

                                // Matte 4-Segment Cashflow Proportion Track (Zero Green)
                                val flowBase = (metrics.periodIncome.coerceAtLeast(metrics.periodTotalOutflow)).coerceAtLeast(1.0)
                                val personalShare = ((metrics.periodExpense / flowBase).toFloat()).coerceIn(0f, 1f)
                                val householdShare = ((metrics.periodHouseholdBills / flowBase).toFloat()).coerceIn(0f, 1f - personalShare)
                                val savingsShare = ((metrics.periodSavingsOutflow / flowBase).toFloat()).coerceIn(0f, 1f - personalShare - householdShare)
                                val keptShare = (1f - personalShare - householdShare - savingsShare).coerceAtLeast(0f)
                                Surface(
                                    shape = CircleShape,
                                    color = if (colors.isDark) Color(0xFF0A0B0E) else Color(0xFF0E1014),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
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
                                                    .background(if (colors.isDark) Color(0xFF9EA6B8) else Color(0xFFB4BCCB))
                                            )
                                        }
                                        if (personalShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(personalShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(if (colors.isDark) Color(0xFF6B7180) else Color(0xFF7D8394))
                                            )
                                        }
                                        if (householdShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(householdShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(if (colors.isDark) Color(0xFFB88C9E) else Color(0xFFC9A0B0))
                                            )
                                        }
                                        if (savingsShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(savingsShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(if (colors.isDark) Color(0xFFD4C4B0) else Color(0xFFE5DFD3))
                                            )
                                        }
                                    }
                                }

                                // Matte 2x2 Bento Stat Grid
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowDownward,
                                        iconTint = if (colors.isDark) Color(0xFFD2D8E4) else Color(0xFFE2E6EF),
                                        iconBg = if (colors.isDark) Color(0xFF222630) else Color(0xFF262A35),
                                        containerColor = if (colors.isDark) Color(0xFF13151A) else Color(0xFF17191F),
                                        borderColor = if (colors.isDark) Color(0xFF2A2E38) else Color(0xFF2E323D),
                                        label = tr(language, "Mapato Yote", "Total Income"),
                                        amount = metrics.periodIncome,
                                        currency = currency,
                                        masked = privacyMaskEnabled
                                    )
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowUpward,
                                        iconTint = if (colors.isDark) Color(0xFFF43F5E) else Color(0xFFFB7185),
                                        iconBg = if (colors.isDark) Color(0xFF22252E) else Color(0xFF262A35),
                                        containerColor = if (colors.isDark) Color(0xFF13151A) else Color(0xFF17191F),
                                        borderColor = if (colors.isDark) Color(0xFF2A2E38) else Color(0xFF2E323D),
                                        label = tr(language, "Matumizi Yangu", "My Expenses"),
                                        amount = metrics.periodExpense,
                                        currency = currency,
                                        masked = privacyMaskEnabled
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.Home,
                                        iconTint = if (colors.isDark) Color(0xFFD2D8E4) else Color(0xFFE2E6EF),
                                        iconBg = if (colors.isDark) Color(0xFF22252E) else Color(0xFF262A35),
                                        containerColor = if (colors.isDark) Color(0xFF13151A) else Color(0xFF17191F),
                                        borderColor = if (colors.isDark) Color(0xFF2A2E38) else Color(0xFF2E323D),
                                        label = tr(language, "Bili ya Nyumbani", "Household Bill"),
                                        amount = metrics.periodHouseholdBills,
                                        currency = currency,
                                        masked = privacyMaskEnabled
                                    )
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.Savings,
                                        iconTint = if (colors.isDark) Color(0xFFD6CEC2) else Color(0xFFFFFFFF),
                                        iconBg = if (colors.isDark) Color(0xFF26262C) else Color(0xFF2C2D35),
                                        containerColor = if (colors.isDark) Color(0xFF13151A) else Color(0xFF17191F),
                                        borderColor = if (colors.isDark) Color(0xFF2A2E38) else Color(0xFF2E323D),
                                        label = tr(language, "Akiba", "Savings"),
                                        amount = metrics.periodSavingsOutflow,
                                        currency = currency,
                                        masked = privacyMaskEnabled
                                    )
                                }

                                // Matte Quick-Action Pill Dock inside Hero
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onQuickAddTransaction,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (colors.isDark) Color(0xFF454A56) else Color(0xFF484D5B),
                                            contentColor = Color(0xFFFFFFFF)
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
                                            containerColor = if (colors.isDark) Color(0xFF22252D) else Color(0xFF242832),
                                            contentColor = if (colors.isDark) Color(0xFFECEEF2) else Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF383D4A) else Color(0xFF3D4250)),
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
                                            containerColor = if (colors.isDark) Color(0xFF16181E) else Color(0xFF191B22),
                                            contentColor = if (colors.isDark) Color(0xFFECEEF2) else Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF2E323D) else Color(0xFF323744)),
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
                }
            }

            // Live System-Wide Wallet Bar (1-Tap to Wallet)
            item(key = "dashboard_wallet_bar") {
                PremiumReveal(delayMillis = 15) {
                    Surface(
                        onClick = onOpenWallet,
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .cherryRedPartialNeonEdge(
                                cornerRadius = 22.dp,
                                isDark = colors.isDark,
                                startFraction = 0.12f,
                                endFraction = 0.44f
                            )
                            .testTag("dashboard_wallet_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.subtleSurface,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = tr(language, "Wallet", "Wallet"),
                                        tint = if (colors.isDark) Color(0xFFF43F5E) else Color(0xFFE11D48),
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
                                        "+${FormatUtils.formatCompactMoney(walletSnapshot.totalMoneyIn, currency)}  ·  -${FormatUtils.formatCompactMoney(walletSnapshot.totalMoneyOut, currency)}"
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
                                    text = tr(language, "Fungua →", "Open →"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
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
    containerColor: Color = Color(0xFF13151A),
    borderColor: Color = Color(0xFF2A2E38),
    iconBg: Color = Color(0xFF222630)
) {
    val isDark = LocalMengiColors.current.isDark
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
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
                    color = if (isDark) Color(0xFFB4BAC6) else Color(0xFFD0D4DE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (masked) {
                    Text(
                        text = "••••",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFFECEFF4) else Color(0xFFFFFFFF)
                    )
                } else {
                    AnimatedMoneyText(
                        amount = amount,
                        currency = currency,
                        compact = compact,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        color = if (isDark) Color(0xFFECEFF4) else Color(0xFFFFFFFF)
                    )
                }
            }
        }
    }
}
