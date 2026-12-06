package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.BusinessHealthReport
import tz.mengidata.app.data.accounting.CategoryAnalyticsReport
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.WalletSnapshot
import tz.mengidata.app.data.accounting.ZeroLossLedgerSummary
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.BusinessHealthScoreCard
import tz.mengidata.app.ui.components.CategoryAnalyticsCard
import tz.mengidata.app.ui.components.CategoryManagerSheet
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.HeroArchitecturalBackdrop
import tz.mengidata.app.ui.components.HighBillTodayAlertBanner
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.PulsingStatusDot
import tz.mengidata.app.ui.components.SmartAutoEntrySheet
import tz.mengidata.app.ui.components.SpendingTrendsChartCard
import tz.mengidata.app.ui.components.DashboardUpdateCapsule
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.bucketVisualColors
import tz.mengidata.app.ui.components.categoryIconForName
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.updater.UpdateInfo
import tz.mengidata.app.updater.UpdateUiState
import tz.mengidata.app.viewmodel.DashboardMetrics

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    walletSnapshot: WalletSnapshot = WalletSnapshot(),
    zeroLossLedger: ZeroLossLedgerSummary,
    categoryAnalytics: CategoryAnalyticsReport,
    categories: List<TransactionCategoryEntity> = emptyList(),
    businessHealth: BusinessHealthReport,
    partyCount: Int,
    deletedCount: Int = 0,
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
    onOpenPartyDirectory: () -> Unit,
    onOpenRecoveryVault: () -> Unit = {},
    onSyncPhoneStorage: () -> Unit = {},
    onExportStatementPdf: () -> Unit = {},
    onQuickAddTransaction: () -> Unit,
    onSaveSmartAutoEntry: (String, Double, String, String, String, AutoBucket?, Boolean, Boolean, Double, String) -> Unit,
    onSaveCategory: (TransactionCategoryEntity, String?) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onRestoreDefaultCategories: () -> Unit = {},
    onReconcileLedger: () -> Unit,
    onExportColorExcel: () -> Unit,
    onExportCategoryCsv: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit = {},
    onCancelDownloadUpdate: () -> Unit = {},
    onOpenInstallPermissionSettings: () -> Unit = {},
    onOpenUpdateScreen: () -> Unit = {},
    onInstallReadyApk: (UpdateInfo, String) -> Unit = { info, _ -> onDownloadUpdate(info) }
) {
    val colors = LocalMengiColors.current
    val currency = settings.currency.ifBlank { "TZS" }
    var showSmartEntry by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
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
                        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF334254) else Color(0xFF3A4E66)),
                        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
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
                                        PulsingStatusDot(color = if (colors.isDark) Color(0xFF8AAEE0) else Color(0xFFA2C0E8), size = 8.dp)
                                        Text(
                                            text = tr(language, "SALIO", "BALANCE"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (colors.isDark) Color(0xFFBCCAD8) else Color(0xFFD2DCE8)
                                        )
                                    }
                                    StatusPill(
                                        text = metrics.activePeriodLabel.ifBlank {
                                            FormatUtils.periodDisplayLabel(selectedPeriod, language, selectedPastMonthKey)
                                        },
                                        containerColor = if (colors.isDark) Color(0xFF2B3A4C) else Color(0xFFFFFFFF),
                                        contentColor = if (colors.isDark) Color(0xFFE6ECF2) else Color(0xFF1F2B3A)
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
                                    color = if (colors.isDark) Color(0xFF121821) else Color(0xFF17212D),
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
                                                    .background(if (colors.isDark) Color(0xFF7FA8D6) else Color(0xFF8FB4DE))
                                            )
                                        }
                                        if (personalShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(personalShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(if (colors.isDark) Color(0xFFC98684) else Color(0xFFD69A98))
                                            )
                                        }
                                        if (householdShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(householdShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(if (colors.isDark) Color(0xFF9E94C4) else Color(0xFFB0A7D4))
                                            )
                                        }
                                        if (savingsShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(savingsShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(if (colors.isDark) Color(0xFFC9A679) else Color(0xFFE5DFD3))
                                            )
                                        }
                                    }
                                }

                                // Matte 2x2 Bento Stat Grid (Zero Green)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowDownward,
                                        iconTint = if (colors.isDark) Color(0xFF8AB2E0) else Color(0xFFA6C4EB),
                                        iconBg = if (colors.isDark) Color(0xFF1E2D40) else Color(0xFF283B52),
                                        containerColor = if (colors.isDark) Color(0xFF141B24) else Color(0xFF1B2634),
                                        borderColor = if (colors.isDark) Color(0xFF2B394A) else Color(0xFF354961),
                                        label = tr(language, "Mapato Yote", "Total Income"),
                                        amount = metrics.periodIncome,
                                        currency = currency,
                                        masked = privacyMaskEnabled
                                    )
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowUpward,
                                        iconTint = if (colors.isDark) Color(0xFFD49490) else Color(0xFFE0AEB2),
                                        iconBg = if (colors.isDark) Color(0xFF332325) else Color(0xFF3B282B),
                                        containerColor = if (colors.isDark) Color(0xFF141B24) else Color(0xFF1B2634),
                                        borderColor = if (colors.isDark) Color(0xFF2B394A) else Color(0xFF354961),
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
                                        iconTint = if (colors.isDark) Color(0xFFA89EC9) else Color(0xFFC2BAE0),
                                        iconBg = if (colors.isDark) Color(0xFF262336) else Color(0xFF2E2B42),
                                        containerColor = if (colors.isDark) Color(0xFF141B24) else Color(0xFF1B2634),
                                        borderColor = if (colors.isDark) Color(0xFF2B394A) else Color(0xFF354961),
                                        label = tr(language, "Bili ya Nyumbani", "Household Bill"),
                                        amount = metrics.periodHouseholdBills,
                                        currency = currency,
                                        masked = privacyMaskEnabled
                                    )
                                    HeroStatChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.Savings,
                                        iconTint = if (colors.isDark) Color(0xFFD1A97D) else Color(0xFFFFFFFF),
                                        iconBg = if (colors.isDark) Color(0xFF332A1F) else Color(0xFF33394A),
                                        containerColor = if (colors.isDark) Color(0xFF141B24) else Color(0xFF1B2634),
                                        borderColor = if (colors.isDark) Color(0xFF2B394A) else Color(0xFF354961),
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
                                            containerColor = if (colors.isDark) Color(0xFF314963) else Color(0xFFFFFFFF),
                                            contentColor = if (colors.isDark) Color(0xFFEDF2F7) else Color(0xFF1F2B3A)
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
                                            containerColor = if (colors.isDark) Color(0xFF233142) else Color(0xFF2E3F54),
                                            contentColor = if (colors.isDark) Color(0xFFE6ECF2) else Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF394D63) else Color(0xFF465D78)),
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
                                            containerColor = if (colors.isDark) Color(0xFF19222E) else Color(0xFF1D2836),
                                            contentColor = if (colors.isDark) Color(0xFFE6ECF2) else Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF324254) else Color(0xFF3A4E66)),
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
                                color = colors.incomeSoft,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = tr(language, "Wallet", "Wallet"),
                                        tint = colors.income,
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

            // All-Services Command Hub (Huduma Zote) — 1-Tap Access to Every Upgraded Service
            item(key = "all_services_hub") {
                PremiumReveal(delayMillis = 30) {
                    MengiCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(language, "Huduma", "Tools"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_statement_pdf_tile"),
                                    icon = Icons.Rounded.PictureAsPdf,
                                    iconBg = colors.incomeSoft,
                                    iconTint = colors.income,
                                    label = tr(language, "Taarifa PDF", "Statement PDF"),
                                    onClick = onExportStatementPdf
                                )
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_excel_tile"),
                                    icon = Icons.Rounded.TableChart,
                                    iconBg = colors.limeSoft,
                                    iconTint = colors.limeInk,
                                    label = tr(language, "Ripoti Excel", "Excel Report"),
                                    onClick = onExportColorExcel
                                )
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_phone_sync_tile"),
                                    icon = Icons.Rounded.PhoneAndroid,
                                    iconBg = colors.savingsSoft,
                                    iconTint = colors.savings,
                                    label = tr(language, "Hifadhi Simu", "Phone Sync"),
                                    onClick = onSyncPhoneStorage
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_recovery_vault_tile"),
                                    icon = Icons.Rounded.RestoreFromTrash,
                                    iconBg = colors.warningSoft,
                                    iconTint = colors.warning,
                                    label = if (deletedCount > 0) {
                                        tr(language, "Kikapu ($deletedCount)", "Vault ($deletedCount)")
                                    } else {
                                        tr(language, "Kikapu", "Recovery")
                                    },
                                    onClick = onOpenRecoveryVault
                                )
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_contacts_tile"),
                                    icon = Icons.Rounded.Groups,
                                    iconBg = colors.subtleSurface,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    label = tr(language, "Wahusika ($partyCount)", "Contacts ($partyCount)"),
                                    onClick = onOpenPartyDirectory
                                )
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_reconcile_tile"),
                                    icon = Icons.Rounded.VerifiedUser,
                                    iconBg = colors.incomeSoft,
                                    iconTint = colors.income,
                                    label = tr(language, "Kagua Salio", "Verify Ledger"),
                                    onClick = onReconcileLedger
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_network_fees_tile"),
                                    icon = Icons.Rounded.Percent,
                                    iconBg = colors.expenseSoft,
                                    iconTint = colors.expense,
                                    label = tr(language, "Makato TZ", "TZ Fees"),
                                    onClick = onOpenNetworkFees
                                )
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_bills_tile"),
                                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    iconBg = colors.warningSoft,
                                    iconTint = colors.warning,
                                    label = tr(language, "Bili Zote", "Bills"),
                                    onClick = onOpenBills
                                )
                                ServiceQuickTile(
                                    modifier = Modifier.weight(1f).testTag("service_savings_tile"),
                                    icon = Icons.Rounded.Savings,
                                    iconBg = colors.savingsSoft,
                                    iconTint = colors.savings,
                                    label = tr(language, "Akiba", "Savings"),
                                    onClick = onOpenHub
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
                        partyCount = partyCount,
                        language = language,
                        onOpenPartyDirectory = onOpenPartyDirectory
                    )
                }
            }

            // Secondary KPI Grid (2x2 One UI Squircles)
            item(key = "kpi_grid") {
                PremiumReveal(delayMillis = 120) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardKpiTile(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Description,
                                iconBg = colors.warningSoft,
                                iconTint = colors.warning,
                                label = tr(language, "Madai", "Receivables"),
                                value = if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.receivablesBalance + metrics.pendingReceivables, currency),
                                caption = if (metrics.pendingReceivables > 0.005) {
                                    tr(
                                        language,
                                        "Inayosubiri: ${if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.pendingReceivables, currency)}",
                                        "Pending: ${if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.pendingReceivables, currency)}"
                                    )
                                } else "",
                                onClick = onOpenInvoices
                            )
                            DashboardKpiTile(
                                modifier = Modifier.weight(1f),
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                iconBg = colors.expenseSoft,
                                iconTint = colors.expense,
                                label = tr(language, "Bili", "Unpaid Bills"),
                                value = if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.unpaidBillsTotal + metrics.pendingPayables, currency),
                                caption = when {
                                    metrics.overdueBillsCount > 0 ->
                                        tr(language, "${metrics.overdueBillsCount} zimechelewa", "${metrics.overdueBillsCount} overdue")
                                    metrics.pendingPayables > 0.005 ->
                                        tr(
                                            language,
                                            "Inayosubiri: ${if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.pendingPayables, currency)}",
                                            "Pending: ${if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.pendingPayables, currency)}"
                                        )
                                    else -> ""
                                },
                                onClick = onOpenBills
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardKpiTile(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Savings,
                                iconBg = colors.incomeSoft,
                                iconTint = colors.income,
                                label = tr(language, "Akiba", "Savings"),
                                value = if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.totalSavings, currency),
                                caption = if (metrics.totalSavingsTarget > 0) {
                                    val pct = ((metrics.totalSavings / metrics.totalSavingsTarget) * 100).toInt().coerceIn(0, 100)
                                    "$pct%"
                                } else "",
                                onClick = onOpenHub
                            )
                            DashboardKpiTile(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.AccountBalanceWallet,
                                iconBg = colors.limeSoft,
                                iconTint = colors.limeInk,
                                label = tr(language, "Kuingia Leo", "Today In"),
                                value = if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(zeroLossLedger.todayMoneyIn, currency),
                                caption = "",
                                onClick = onOpenTransactions
                            )
                        }
                        // Dedicated Separated Household Bill Card
                        val householdColors = bucketVisualColors(AutoBucket.HOUSEHOLD_BILL)
                        MengiCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_household_bill_card"),
                            containerColor = householdColors.softBg,
                            borderColor = householdColors.border,
                            onClick = onOpenTransactions,
                            contentPadding = 16.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(householdColors.dot),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Home,
                                            contentDescription = tr(language, "Bili ya Nyumbani", "Household Bill"),
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = tr(language, "Bili ya Nyumbani", "Household Bill"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = householdColors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tr(
                                                language,
                                                "Leo: ${if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.todayHouseholdBills, currency)}",
                                                "Today: ${if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.todayHouseholdBills, currency)}"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = householdColors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(metrics.periodHouseholdBills, currency),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = householdColors.ink
                                )
                            }
                        }

                        // Pending Outgoing Payments Card (Roomy, Readable Full-Width Layout)
                        if (metrics.pendingOutgoingCount > 0 || metrics.pendingOutgoingPaid > 0.005) {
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

            // Category Analytical Breakdown Card
            item(key = "category_analytics_card") {
                PremiumReveal(delayMillis = 200) {
                    CategoryAnalyticsCard(
                        report = categoryAnalytics,
                        currency = currency,
                        language = language,
                        maxVisibleItems = 5,
                        onCategoryClick = { _, _ -> onOpenTransactions() },
                        onManageCategories = { showCategoryManager = true },
                        onExportCategoryCsv = onExportCategoryCsv,
                        onQuickCustomizeCategory = { catName, catType, newIcon, newColor ->
                            val existing = categories.firstOrNull {
                                it.type == catType && it.name.equals(catName, ignoreCase = true)
                            }
                            val entity = (existing ?: tz.mengidata.app.data.db.TransactionCategoryEntity(
                                id = "",
                                name = catName,
                                type = catType
                            )).copy(
                                iconKey = newIcon,
                                colorHex = newColor
                            )
                            onSaveCategory(entity, existing?.name)
                        }
                    )
                }
            }

            // Recent Activity Section Header
            item(key = "recent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "Miamala ya Hivi Karibuni", "Recent Transactions"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onOpenTransactions, shape = CircleShape) {
                        Text(tr(language, "Ona yote", "View all"))
                    }
                }
            }

            // One UI 8.5 Signature Grouped List Card for Recent Transactions
            if (metrics.recentTransactions.isEmpty()) {
                item(key = "empty_recent") {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = tr(language, "Hakuna miamala bado", "No transactions yet"),
                        actionLabel = tr(language, "Ongeza Muamala", "Add Transaction"),
                        onAction = onQuickAddTransaction
                    )
                }
            } else {
                itemsIndexed(
                    items = metrics.recentTransactions,
                    key = { _, txn -> "recent_${txn.id}" },
                    contentType = { _, _ -> "recent_txn" }
                ) { _, txn ->
                    MengiCard(contentPadding = 0.dp) {
                        RecentTransactionRow(
                            txn = txn,
                            currency = currency,
                            language = language,
                            onClick = onOpenTransactions
                        )
                    }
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

    if (showCategoryManager) {
        CategoryManagerSheet(
            categories = categories,
            initialType = "expense",
            currency = currency,
            language = language,
            onDismiss = { showCategoryManager = false },
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onRestoreDefaults = onRestoreDefaultCategories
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
    containerColor: Color = Color(0xFF1B2634),
    borderColor: Color = Color(0xFF354961),
    iconBg: Color = Color(0xFF283B52)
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
                    color = if (isDark) Color(0xFFB5C3D2) else Color(0xFFCFD9E6),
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

@Composable
private fun DashboardKpiTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    value: String,
    caption: String,
    onClick: () -> Unit
) {
    MengiCard(modifier = modifier, onClick = onClick, contentPadding = 16.dp) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (caption.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentTransactionRow(
    txn: TransactionEntity,
    currency: String,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val colors = LocalMengiColors.current
    val isHousehold = remember(txn) { AutoAccountingEngine.isHouseholdTransaction(txn) }
    val householdColors = bucketVisualColors(AutoBucket.HOUSEHOLD_BILL)
    val iconBg = when {
        isHousehold -> householdColors.softBg
        txn.isIncome -> colors.incomeSoft
        else -> colors.expenseSoft
    }
    val iconTint = when {
        isHousehold -> householdColors.dot
        txn.isIncome -> colors.income
        else -> colors.expense
    }
    val amountColor = when {
        isHousehold -> householdColors.ink
        txn.isIncome -> colors.income
        else -> colors.expense
    }
    val localizedCategory = remember(isHousehold, txn.category, language) {
        FormatUtils.localizedCategory(
            if (isHousehold) AutoAccountingEngine.HOUSEHOLD_CATEGORY else txn.category,
            language
        )
    }
    val subtitleLine = remember(txn.party, localizedCategory, txn.date) {
        listOf(
            txn.party.trim(),
            localizedCategory,
            txn.date
        ).filter { it.isNotBlank() }.joinToString(" · ")
    }
    val formattedAmount = remember(txn.amount, txn.isIncome, currency) {
        (if (txn.isIncome) "+" else "-") + FormatUtils.formatMoney(txn.amount, currency)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    isHousehold -> Icons.Rounded.Home
                    txn.category.isNotBlank() -> categoryIconForName(txn.category)
                    txn.isIncome -> Icons.Rounded.ArrowDownward
                    else -> Icons.Rounded.ArrowUpward
                },
                contentDescription = if (isHousehold) tr(language, "Bili ya Nyumbani", "Household Bill") else localizedCategory,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = txn.description.ifBlank { localizedCategory },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleLine,
                style = MaterialTheme.typography.bodySmall,
                color = if (isHousehold) householdColors.ink else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = formattedAmount,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = amountColor
        )
    }
}

@Composable
private fun ServiceQuickTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
