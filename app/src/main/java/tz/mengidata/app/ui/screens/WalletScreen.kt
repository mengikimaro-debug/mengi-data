package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.components.MengiMotion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import tz.mengidata.app.data.accounting.DetectedAccountBalance
import tz.mengidata.app.data.accounting.DetectedAccountKind
import tz.mengidata.app.data.accounting.DetectedAccountsSummary
import tz.mengidata.app.data.accounting.WalletChannelBalance
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.accounting.WalletSnapshot
import tz.mengidata.app.data.accounting.WalletSourceFlow
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AdaptiveBentoPane
import tz.mengidata.app.ui.components.AnimatedMetricProgressBar
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.DetectedBankAndMobileAccountsCard
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.HeroArchitecturalBackdrop
import tz.mengidata.app.ui.components.HeroDashboardCard
import tz.mengidata.app.ui.components.HeroDashboardEyebrow
import tz.mengidata.app.ui.components.HeroStatusCapsule
import tz.mengidata.app.ui.components.LuxuryOptionPill
import tz.mengidata.app.ui.components.LuxuryRotatingChevron
import tz.mengidata.app.ui.components.ManualAccountBalanceSheet
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PaymentBrandBadge
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.ScanAccountAlertSheet
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.VaultListRowReveal
import tz.mengidata.app.ui.components.luxuryPressScale
import tz.mengidata.app.ui.components.luxurySpecularTopEdge
import tz.mengidata.app.ui.components.paymentBrandAccent
import tz.mengidata.app.ui.components.rememberLuxuryHaptic
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.heroDashboardBrush
import tz.mengidata.app.viewmodel.PastMonthSummary

@Composable
fun WalletScreen(
    snapshot: WalletSnapshot,
    unpaidHouseholdBills: List<BillEntity> = emptyList(),
    categories: List<tz.mengidata.app.data.db.TransactionCategoryEntity> = emptyList(),
    selectedPeriod: PeriodFilter = PeriodFilter.MONTH,
    selectedPastMonthKey: String = "",
    completedPastMonths: List<PastMonthSummary> = emptyList(),
    currency: String,
    language: AppLanguage,
    privacyMaskEnabled: Boolean,
    onSelectPeriod: (PeriodFilter) -> Unit = {},
    onSelectPastMonth: (String) -> Unit = {},
    onDepositToWallet: (amount: Double, channel: String, description: String, party: String) -> Unit,
    onWithdrawOutOfWallet: (amount: Double, channel: String, description: String, party: String, category: String, feeAmount: Double, coverFromSystemWallet: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onWithdrawFromWallet: (amount: Double, channel: String, description: String, party: String, category: String, feeAmount: Double) -> Unit,
    onWithdrawToDepends: (amount: Double, fromChannel: String, note: String, feeAmount: Double) -> Unit,
    onSpendFromDepends: (amount: Double, description: String, category: String, party: String) -> Unit,
    onReturnDependsToWallet: (amount: Double, toChannel: String, note: String) -> Unit,
    onWithdrawForHouseholdBill: (amount: Double, channel: String, description: String, payee: String, existingBillId: String?, feeAmount: Double) -> Unit,
    onTransferBetweenWallets: (fromChannel: String, toChannel: String, amount: Double, note: String, feeAmount: Double) -> Unit,
    onReconcileWalletBalance: (channel: String, actualBalance: Double, note: String) -> Unit = { _, _, _ -> },
    onDeleteTransaction: (String) -> Unit = {},
    onOpenNetworkFees: () -> Unit = {},
    onOpenTransactions: () -> Unit,
    onOpenPendingTransactions: () -> Unit = onOpenTransactions,
    onOpenInvoices: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenSavings: () -> Unit,
    detectedAccountsSummary: DetectedAccountsSummary = DetectedAccountsSummary(),
    notificationListenerEnabled: Boolean = false,
    autoSyncDetectedBalances: Boolean = false,
    onOpenNotificationListenerSettings: () -> Unit = {},
    onToggleAutoSyncDetectedBalances: (Boolean) -> Unit = {},
    onScanAccountAlerts: (rawText: String, alsoSyncWallet: Boolean) -> Unit = { _, _ -> },
    onSaveManualDetectedAccount: (providerKey: String, displayName: String, kind: DetectedAccountKind, walletChannel: String, balance: Double, accountHint: String, alsoSyncWallet: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onSyncDetectedChannelToWallet: (walletChannel: String) -> Unit = {},
    onSyncAllDetectedAccountsToWallet: () -> Unit = {},
    onDeleteDetectedAccount: (accountId: String) -> Unit = {},
    pendingIncomingAlerts: List<DetectedAccountBalance> = emptyList(),
    onApproveIncomingAlert: (alertId: String, syncToWallet: Boolean) -> Unit = { _, _ -> },
    onDismissIncomingAlert: (alertId: String) -> Unit = {}
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val haptic = rememberLuxuryHaptic()
    var selectedChannel by remember { mutableStateOf<String?>(null) }
    var flowFilter by remember { mutableStateOf("all") } // "all" | "depends" | "in" | "out" | "transfer"
    var sourceTabIndex by remember { mutableIntStateOf(0) } // 0 = Inflows, 1 = Outflows
    var showDepositSheet by remember { mutableStateOf(false) }
    var withdrawSheetMode by remember { mutableStateOf<WalletWithdrawMode?>(null) }
    var showAddDependsDialog by remember { mutableStateOf(false) }
    var showSpendDependsSheet by remember { mutableStateOf(false) }
    var showReturnDependsSheet by remember { mutableStateOf(false) }
    var expandDependsList by rememberSaveable { mutableStateOf(false) }
    var expandOldWalletActivity by rememberSaveable { mutableStateOf(false) }
    var showTransferSheet by remember { mutableStateOf(false) }
    var reconcileChannelTarget by remember { mutableStateOf<String?>(null) }
    var pendingDeleteTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var showScanAlertSheet by remember { mutableStateOf(false) }
    var showManualAccountSheet by remember { mutableStateOf(false) }

    val resolvedPastMonthKey = remember(selectedPastMonthKey) {
        FormatUtils.resolvePastMonthKey(selectedPastMonthKey)
    }

    val filteredTransactions = remember(
        snapshot.transactions,
        selectedChannel,
        flowFilter,
        selectedPeriod,
        resolvedPastMonthKey
    ) {
        snapshot.transactions.filter { txn ->
            val periodOk = selectedPeriod == PeriodFilter.ALL ||
                FormatUtils.isDateInPeriod(txn.date, selectedPeriod, resolvedPastMonthKey)
            if (!periodOk) return@filter false
            val channelOk = selectedChannel == null ||
                FormatUtils.samePaymentMethod(txn.method, selectedChannel!!)
            val isTransfer = AutoAccountingEngine.isWalletTransfer(txn)
            val isBalanceSync = AutoAccountingEngine.isWalletBalanceSync(txn)
            val isDepends = AutoAccountingEngine.isDependsMethod(txn.method) ||
                AutoAccountingEngine.isDependsAllocation(txn) ||
                AutoAccountingEngine.isDependsSpend(txn)
            val flowOk = when (flowFilter) {
                "depends" -> isDepends
                "in" -> txn.isIncome && !isTransfer && !isBalanceSync
                "out" -> !txn.isIncome && !isTransfer && !isBalanceSync
                "transfer" -> isTransfer || isBalanceSync
                else -> true
            }
            channelOk && flowOk
        }
    }

    val walletTodayIso = FormatUtils.todayIso()
    val (recentWalletTxns, oldWalletTxns) = remember(
        filteredTransactions,
        walletTodayIso,
        selectedPeriod
    ) {
        if (selectedPeriod == PeriodFilter.LAST_MONTHS) {
            filteredTransactions to emptyList()
        } else {
            WalletEngine.splitRecentAndOldTransactions(filteredTransactions, walletTodayIso)
        }
    }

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
            item(key = "wallet_header") {
                OneUiScreenHeader(
                    title = tr(language, "Wallet", "Wallet")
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
                            months = completedPastMonths,
                            selectedMonthKey = resolvedPastMonthKey,
                            onSelectMonth = onSelectPastMonth
                        )
                    }
                }
            }

            // Master Wallet Hero Card
            item(key = "wallet_hero") {
                PremiumReveal(delayMillis = 0) {
                    HeroDashboardCard(
                        contentPadding = 20.dp,
                        contentSpacing = 14.dp,
                        modifier = Modifier.testTag("wallet_hero_card")
                    ) {
                            val activeChannelBal = remember(snapshot.channels, selectedChannel) {
                                selectedChannel?.let { sel ->
                                    snapshot.channels.firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, sel) }
                                }
                            }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HeroDashboardEyebrow(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        text = if (activeChannelBal != null) {
                                            "${FormatUtils.localizedMethod(activeChannelBal.channelKey, language).uppercase()} · ${WalletEngine.channelKindLabel(activeChannelBal.channelKey, language).uppercase()}"
                                        } else {
                                            tr(language, "WALLET", "WALLET")
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (activeChannelBal != null) {
                                        HeroStatusCapsule(
                                            text = tr(language, "Wallet Yote ×", "All Wallet ×"),
                                            highlighted = true,
                                            onClick = { selectedChannel = null },
                                            modifier = Modifier.testTag("wallet_hero_all_channels_pill")
                                        )
                                    } else {
                                        HeroStatusCapsule(
                                            text = FormatUtils.periodDisplayLabel(selectedPeriod, language, resolvedPastMonthKey)
                                        )
                                    }
                                }

                                if (privacyMaskEnabled) {
                                    Text(
                                        text = "••••••",
                                        style = MaterialTheme.typography.displayLarge,
                                        color = Color(0xFFFFFFFF)
                                    )
                                } else {
                                    AnimatedMoneyText(
                                        amount = activeChannelBal?.balance ?: snapshot.totalBalance,
                                        currency = currency,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = Color(0xFFFFFFFF)
                                    )
                                }

                                // Explicit Physical Cash (Taslimu) vs Mobile & Bank Accounts Split
                                if (activeChannelBal == null) {
                                    val digitalNote = if (!privacyMaskEnabled && kotlin.math.abs(snapshot.bankBalance) > 0.005) {
                                        tr(
                                            language,
                                            "Simu: ${FormatUtils.formatCompactMoney(snapshot.mobileMoneyBalance, currency)} · Benki: ${FormatUtils.formatCompactMoney(snapshot.bankBalance, currency)}",
                                            "Mobile: ${FormatUtils.formatCompactMoney(snapshot.mobileMoneyBalance, currency)} · Bank: ${FormatUtils.formatCompactMoney(snapshot.bankBalance, currency)}"
                                        )
                                    } else {
                                        tr(language, "Akaunti za Simu & Benki", "Mobile & Bank Balances")
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val cashTileInteraction = remember { MutableInteractionSource() }
                                        WalletHeroStatTile(
                                            modifier = Modifier
                                                .weight(1f)
                                                .luxuryPressScale(cashTileInteraction, pressedScale = 0.965f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable(
                                                    interactionSource = cashTileInteraction,
                                                    indication = null
                                                ) {
                                                    haptic(false)
                                                    selectedChannel = "Taslimu"
                                                }
                                                .testTag("wallet_hero_cash_tile"),
                                            icon = Icons.Rounded.Payments,
                                            iconTint = Color(0xFFF4C56A),
                                            iconBg = Color(0xFF2B2312),
                                            label = tr(language, "Cash Mkononi", "Physical Cash"),
                                            amount = snapshot.cashBalance,
                                            todayAmount = 0.0,
                                            extraNote = tr(language, "Taslimu pekee", "Cash in hand only"),
                                            currency = currency,
                                            language = language,
                                            masked = privacyMaskEnabled
                                        )
                                        WalletHeroStatTile(
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("wallet_hero_digital_tile"),
                                            icon = Icons.Rounded.AccountBalance,
                                            iconTint = Color(0xFF91C8FF),
                                            iconBg = Color(0xFF132436),
                                            label = tr(language, "Simu & Benki", "Mobile & Bank"),
                                            amount = snapshot.digitalAccountsBalance,
                                            todayAmount = 0.0,
                                            extraNote = digitalNote,
                                            currency = currency,
                                            language = language,
                                            masked = privacyMaskEnabled
                                        )
                                    }
                                }

                                // Unified Inflow / Outflow Summary Row — derived 1:1 from Ledger transactions
                                val heroInAmount = activeChannelBal?.totalIn ?: snapshot.allCashIn
                                val heroOutAmount = activeChannelBal?.totalOut ?: snapshot.allCashOut

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WalletHeroStatTile(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowDownward,
                                        iconTint = Color(0xFF7FD9B3),
                                        iconBg = Color(0xFF112920),
                                        label = tr(language, "Kuingia", "Money In"),
                                        amount = heroInAmount,
                                        todayAmount = 0.0,
                                        extraNote = null,
                                        currency = currency,
                                        language = language,
                                        masked = privacyMaskEnabled
                                    )
                                    WalletHeroStatTile(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowUpward,
                                        iconTint = Color(0xFFFF96A8),
                                        iconBg = Color(0xFF34141D),
                                        label = tr(language, "Kutoka", "Money Out"),
                                        amount = heroOutAmount,
                                        todayAmount = 0.0,
                                        extraNote = null,
                                        currency = currency,
                                        language = language,
                                        masked = privacyMaskEnabled
                                    )
                                }

                                if (activeChannelBal == null && !privacyMaskEnabled &&
                                    kotlin.math.abs(snapshot.dependsBalance) > 0.005
                                ) {
                                    Text(
                                        text = "Ledger: ${FormatUtils.formatMoney(snapshot.totalCashWithDepends, currency)} · Depends: ${FormatUtils.formatMoney(snapshot.dependsBalance, currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFC8C8CE),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("wallet_hero_ledger_reconcile_note")
                                    )
                                }

                                // Primary Wallet Actions
                                val depositBtnInteraction = remember { MutableInteractionSource() }
                                val withdrawBtnInteraction = remember { MutableInteractionSource() }
                                val transferBtnInteraction = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            haptic(true)
                                            showDepositSheet = true
                                        },
                                        interactionSource = depositBtnInteraction,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFFFFFF),
                                            contentColor = Color(0xFF070708)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .luxuryPressScale(depositBtnInteraction)
                                            .testTag("wallet_deposit_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Weka", "Add"), maxLines = 1, fontWeight = FontWeight.ExtraBold)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            haptic(false)
                                            withdrawSheetMode = WalletWithdrawMode.DIRECT_OUT
                                        },
                                        interactionSource = withdrawBtnInteraction,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xB8111216),
                                            contentColor = Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .luxuryPressScale(withdrawBtnInteraction)
                                            .testTag("wallet_withdraw_btn")
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Toa", "Withdraw"), maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            haptic(false)
                                            showTransferSheet = true
                                        },
                                        interactionSource = transferBtnInteraction,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xB8111216),
                                            contentColor = Color(0xFFFFFFFF)
                                        ),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .height(48.dp)
                                            .luxuryPressScale(transferBtnInteraction)
                                            .testTag("wallet_transfer_btn")
                                    ) {
                                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Hamisha", "Transfer"), maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                }
                    }
                }
            }

            // Depends Card + Live Bank & Mobile Money Detection Card (Bento 2-col on >= 760.dp)
            val showDetectedSection = selectedPeriod != PeriodFilter.LAST_MONTHS || pendingIncomingAlerts.isNotEmpty()
            item(key = "wallet_depends_and_detected") {
                val dependsCard: @Composable () -> Unit = {
                    PremiumReveal(delayMillis = 20) {
                        MengiCard(
                            contentPadding = 16.dp,
                            modifier = Modifier.testTag("wallet_depends_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.warningSoft,
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PersonOutline,
                                                    contentDescription = tr(language, "Depends", "Depends"),
                                                    tint = colors.warning,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Depends",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    StatusPill(
                                        text = if (snapshot.dependsBalance > 0.005) {
                                            tr(language, "Auto-Kata", "Auto-Deduct")
                                        } else {
                                            tr(language, "Tupu", "Empty")
                                        },
                                        containerColor = if (snapshot.dependsBalance > 0.005) colors.warningSoft else colors.subtleSurface,
                                        contentColor = if (snapshot.dependsBalance > 0.005) colors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Crisp full-width balance display (never collides with stats)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = if (privacyMaskEnabled) {
                                            "••••••"
                                        } else {
                                            FormatUtils.formatMoney(snapshot.dependsBalance, currency)
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (snapshot.dependsBalance < 0.0) colors.expense else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // Clean 2-column readable summary stats
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.subtleSurface,
                                            border = BorderStroke(1.dp, colors.cardBorder),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = tr(language, "Iliyowekwa", "Allocated"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(snapshot.dependsTotalAdded, currency),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.subtleSurface,
                                            border = BorderStroke(1.dp, colors.cardBorder),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = tr(language, "Imetumika", "Total Spent"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(snapshot.dependsTotalSpent, currency),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (snapshot.dependsTotalSpent > 0.005) colors.expense else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (snapshot.dependsTotalAdded > 0.005) {
                                        val dependsRatio = (snapshot.dependsTotalSpent / snapshot.dependsTotalAdded).toFloat().coerceIn(0f, 1f)
                                        AnimatedMetricProgressBar(
                                            targetFraction = dependsRatio,
                                            trackColor = colors.subtleSurface,
                                            fillColor = if (dependsRatio >= 0.85f) colors.expense else colors.warning,
                                            height = 6.dp,
                                            shimmerHighlight = dependsRatio > 0.1f
                                        )
                                    }
                                }

                                val depTopUpInteraction = remember { MutableInteractionSource() }
                                val depSpendInteraction = remember { MutableInteractionSource() }
                                val depReturnInteraction = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            haptic(true)
                                            showAddDependsDialog = true
                                        },
                                        interactionSource = depTopUpInteraction,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .luxuryPressScale(depTopUpInteraction)
                                            .testTag("wallet_depends_topup_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            text = tr(language, "Weka", "Add Cash"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            haptic(false)
                                            showSpendDependsSheet = true
                                        },
                                        interactionSource = depSpendInteraction,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .luxuryPressScale(depSpendInteraction)
                                            .testTag("wallet_depends_spend_btn")
                                    ) {
                                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            text = tr(language, "Tumia", "Spend"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptic(false)
                                            showReturnDependsSheet = true
                                        },
                                        interactionSource = depReturnInteraction,
                                        enabled = snapshot.dependsBalance > 0.005,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .luxuryPressScale(depReturnInteraction, enabled = snapshot.dependsBalance > 0.005)
                                            .testTag("wallet_depends_return_btn")
                                    ) {
                                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            text = tr(language, "Rudisha", "Return"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Minimized by default Depends Activity List inside Depends section
                                if (snapshot.dependsTransactions.isNotEmpty()) {
                                    HorizontalDivider(color = colors.cardBorder)
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wallet_depends_list_section")
                                    ) {
                                        val latestDep = snapshot.dependsTransactions.firstOrNull()
                                        val collapsedSubtitle = if (latestDep != null) {
                                            val prefix = if (latestDep.isIncome && AutoAccountingEngine.isDependsMethod(latestDep.method)) "+" else "-"
                                            val amtLabel = if (privacyMaskEnabled) "••••" else "$prefix${FormatUtils.formatCompactMoney(latestDep.amount, currency)}"
                                            "${latestDep.description.ifBlank { FormatUtils.localizedCategory(latestDep.category, language) }} · $amtLabel"
                                        } else {
                                            tr(language, "Gusa kufungua orodha", "Tap to expand list")
                                        }
                                        val dependsToggleInteraction = remember { MutableInteractionSource() }
                                        Surface(
                                            onClick = {
                                                haptic(false)
                                                expandDependsList = !expandDependsList
                                            },
                                            interactionSource = dependsToggleInteraction,
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.subtleSurface,
                                            border = BorderStroke(1.dp, colors.cardBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .luxuryPressScale(dependsToggleInteraction, pressedScale = 0.985f)
                                                .luxurySpecularTopEdge(14.dp, highlightAlpha = if (colors.isDark) 0.12f else 0.08f)
                                                .testTag("wallet_depends_toggle_all_btn")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = tr(
                                                            language,
                                                            "Orodha ya Depends (${snapshot.dependsTransactions.size})",
                                                            "Depends List (${snapshot.dependsTransactions.size})"
                                                        ),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (!expandDependsList) {
                                                        Text(
                                                            text = collapsedSubtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(1.dp, colors.cardBorder)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Text(
                                                            text = if (expandDependsList) {
                                                                tr(language, "Funga", "Minimize")
                                                            } else {
                                                                tr(language, "Fungua", "Show")
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        LuxuryRotatingChevron(
                                                            expanded = expandDependsList,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            size = 15.dp
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = expandDependsList,
                                            enter = MengiMotion.luxuryExpandEnter(perf.animationScale),
                                            exit = MengiMotion.luxuryExpandExit(perf.animationScale)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                snapshot.dependsTransactions.take(15).forEach { depTxn ->
                                                    DependsActivityRow(
                                                        txn = depTxn,
                                                        currency = currency,
                                                        language = language,
                                                        masked = privacyMaskEnabled,
                                                        onClick = onOpenTransactions,
                                                        onDelete = { pendingDeleteTxn = depTxn }
                                                    )
                                                }
                                                if (snapshot.dependsTransactions.size > 15) {
                                                    TextButton(
                                                        onClick = onOpenTransactions,
                                                        modifier = Modifier
                                                            .align(Alignment.End)
                                                            .heightIn(min = 48.dp)
                                                    ) {
                                                        Text(
                                                            text = tr(
                                                                language,
                                                                "Ona zote (${snapshot.dependsTransactions.size}) kwenye Miamala",
                                                                "View all ${snapshot.dependsTransactions.size} in Ledger"
                                                            ),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold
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
                }
                if (showDetectedSection) {
                    AdaptiveBentoPane(
                        breakpoint = 760.dp,
                        first = dependsCard,
                        second = {
                            DetectedBankAndMobileAccountsCard(
                                summary = detectedAccountsSummary,
                                walletChannels = snapshot.channels,
                                listenerEnabled = notificationListenerEnabled,
                                autoSyncEnabled = autoSyncDetectedBalances,
                                currency = currency,
                                language = language,
                                masked = privacyMaskEnabled,
                                onOpenListenerSettings = onOpenNotificationListenerSettings,
                                onToggleAutoSync = onToggleAutoSyncDetectedBalances,
                                onOpenScanSms = { showScanAlertSheet = true },
                                onOpenAddManualAccount = { showManualAccountSheet = true },
                                onSyncChannelToWallet = onSyncDetectedChannelToWallet,
                                onSyncAllToWallet = onSyncAllDetectedAccountsToWallet,
                                onDeleteAccount = onDeleteDetectedAccount,
                                pendingAlerts = pendingIncomingAlerts,
                                onApprovePendingAlert = onApproveIncomingAlert,
                                onDismissPendingAlert = onDismissIncomingAlert
                            )
                        }
                    )
                } else {
                    dependsCard()
                }
            }

            // Wallet Channels Strip
            item(key = "wallet_channels") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Njia za Wallet", "Wallet Accounts"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (privacyMaskEnabled) {
                                    tr(language, "Cash Mkononi vs Simu & Benki", "Physical Cash vs Mobile & Bank")
                                } else {
                                    tr(
                                        language,
                                        "Cash: ${FormatUtils.formatCompactMoney(snapshot.cashBalance, currency)} · Simu/Benki: ${FormatUtils.formatCompactMoney(snapshot.digitalAccountsBalance, currency)}",
                                        "Cash: ${FormatUtils.formatCompactMoney(snapshot.cashBalance, currency)} · Mobile/Bank: ${FormatUtils.formatCompactMoney(snapshot.digitalAccountsBalance, currency)}"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = { reconcileChannelTarget = selectedChannel ?: "M-Pesa" },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("wallet_reconcile_header_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = tr(language, "Salio Halisi", "Set Balance"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (selectedChannel != null) {
                                TextButton(
                                    onClick = { selectedChannel = null },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("wallet_clear_channel_btn")
                                ) {
                                    Text(tr(language, "Zote", "All"))
                                }
                            }
                        }
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth >= 680.dp) {
                            val columns = if (maxWidth >= 820.dp) 3 else 2
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                snapshot.channels.chunked(columns).forEach { rowChannels ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowChannels.forEach { ch ->
                                            val isSelected = selectedChannel != null &&
                                                FormatUtils.samePaymentMethod(ch.channelKey, selectedChannel!!)
                                            WalletChannelCard(
                                                channel = ch,
                                                currency = currency,
                                                language = language,
                                                selected = isSelected,
                                                masked = privacyMaskEnabled,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    selectedChannel = if (isSelected) null else ch.channelKey
                                                },
                                                onReconcileClick = {
                                                    reconcileChannelTarget = ch.channelKey
                                                }
                                            )
                                        }
                                        repeat(columns - rowChannels.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                snapshot.channels.forEach { ch ->
                                    val isSelected = selectedChannel != null &&
                                        FormatUtils.samePaymentMethod(ch.channelKey, selectedChannel!!)
                                    WalletChannelCard(
                                        channel = ch,
                                        currency = currency,
                                        language = language,
                                        selected = isSelected,
                                        masked = privacyMaskEnabled,
                                        modifier = Modifier.width(178.dp),
                                        onClick = {
                                            selectedChannel = if (isSelected) null else ch.channelKey
                                        },
                                        onReconcileClick = {
                                            reconcileChannelTarget = ch.channelKey
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Activity Feed Header + Filter Pills
            item(key = "wallet_activity_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "Miamala ya Wallet", "Wallet Activity"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onOpenTransactions,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wallet_open_ledger_btn")
                        ) {
                            Text(tr(language, "Miamala Yote", "Full Ledger"))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to tr(language, "Zote", "All"),
                            "depends" to tr(language, "Depends", "Depends"),
                            "in" to tr(language, "Kuingia (+)", "In (+)"),
                            "out" to tr(language, "Kutoka (-)", "Out (-)"),
                            "transfer" to tr(language, "Uhamisho", "Transfers")
                        ).forEach { (key, label) ->
                            LuxuryOptionPill(
                                label = label,
                                selected = flowFilter == key,
                                onClick = { flowFilter = key },
                                modifier = Modifier.testTag("wallet_filter_$key")
                            )
                        }
                        if (selectedChannel != null) {
                            LuxuryOptionPill(
                                label = FormatUtils.localizedMethod(selectedChannel!!, language),
                                selected = true,
                                onClick = { selectedChannel = null },
                                leadingContent = {
                                    PaymentBrandBadge(
                                        channelKey = selectedChannel!!,
                                        size = 20.dp
                                    )
                                },
                                trailingIcon = Icons.Rounded.Close,
                                trailingContentDescription = tr(language, "Ondoa kichujio", "Clear filter")
                            )
                        }
                    }
                }
            }

            if (filteredTransactions.isEmpty()) {
                item(key = "wallet_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = tr(language, "Hakuna miamala", "No activity"),
                        subtitle = ""
                    )
                }
            } else {
                itemsIndexed(
                    items = recentWalletTxns.take(80),
                    key = { _, txn -> txn.id },
                    contentType = { _, _ -> "wallet_txn_row" }
                ) { idx, txn ->
                    val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                    VaultListRowReveal(
                        index = idx,
                        modifier = Modifier.animateItem(
                            fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                            placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                            fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                        )
                    ) {
                        WalletActivityRow(
                            txn = txn,
                            currency = currency,
                            language = language,
                            masked = privacyMaskEnabled,
                            onClick = onOpenTransactions,
                            onDelete = { pendingDeleteTxn = txn }
                        )
                    }
                }

                if (oldWalletTxns.isNotEmpty()) {
                    item(key = "wallet_old_activity_toggle", contentType = "wallet_old_toggle") {
                        val latestOld = oldWalletTxns.firstOrNull()
                        val oldPreview = if (latestOld != null) {
                            val prefix = if (latestOld.isIncome) "+" else "-"
                            val amtText = if (privacyMaskEnabled) "••••" else "$prefix${FormatUtils.formatCompactMoney(latestOld.amount, currency)}"
                            val titlePart = latestOld.description.ifBlank { FormatUtils.localizedCategory(latestOld.category, language) }
                            "$titlePart · ${FormatUtils.friendlyDateLabel(latestOld.date, language)} · $amtText"
                        } else {
                            tr(language, "Gusa kuona miamala iliyopita", "Tap to view past activity")
                        }
                        val oldActivityInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                haptic(false)
                                expandOldWalletActivity = !expandOldWalletActivity
                            },
                            interactionSource = oldActivityInteraction,
                            shape = RoundedCornerShape(16.dp),
                            color = colors.subtleSurface,
                            border = BorderStroke(1.dp, colors.luxuryGoldBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .luxuryPressScale(oldActivityInteraction, pressedScale = 0.968f)
                                .luxurySpecularTopEdge(16.dp, highlightAlpha = if (colors.isDark) 0.24f else 0.55f, tintColor = colors.luxuryGold)
                                .testTag("wallet_old_activity_toggle_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, colors.cardBorder),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = tr(
                                                language,
                                                "Miamala ya Zamani (${oldWalletTxns.size})",
                                                "Older Activity (${oldWalletTxns.size})"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (expandOldWalletActivity) {
                                                tr(language, "Inaonyesha miamala ya siku zilizopita", "Showing past days activity")
                                            } else {
                                                oldPreview
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (expandOldWalletActivity) {
                                                tr(language, "Funga", "Minimize")
                                            } else {
                                                tr(language, "Fungua", "Show")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        LuxuryRotatingChevron(
                                            expanded = expandOldWalletActivity,
                                            tint = MaterialTheme.colorScheme.primary,
                                            size = 16.dp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (expandOldWalletActivity) {
                        itemsIndexed(
                            items = oldWalletTxns.take(80),
                            key = { _, txn -> "old_${txn.id}" },
                            contentType = { _, _ -> "wallet_txn_row" }
                        ) { _, txn ->
                            val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                            WalletActivityRow(
                                txn = txn,
                                currency = currency,
                                language = language,
                                masked = privacyMaskEnabled,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                                    placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                                    fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                                ),
                                onClick = onOpenTransactions,
                                onDelete = { pendingDeleteTxn = txn }
                            )
                        }
                        if (oldWalletTxns.size > 80) {
                            item(key = "wallet_old_activity_more") {
                                TextButton(
                                    onClick = onOpenTransactions,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = tr(
                                            language,
                                            "Ona zote (${oldWalletTxns.size}) kwenye Miamala",
                                            "View all ${oldWalletTxns.size} in Ledger"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDepositSheet) {
        WalletDepositSheet(
            initialChannel = selectedChannel ?: "M-Pesa",
            currency = currency,
            language = language,
            onDismiss = { showDepositSheet = false },
            onConfirm = { amount, channel, desc, party ->
                onDepositToWallet(amount, channel, desc, party)
                showDepositSheet = false
            }
        )
    }

    withdrawSheetMode?.let { mode ->
        WalletWithdrawSheet(
            initialMode = mode,
            initialChannel = selectedChannel ?: "M-Pesa",
            channels = snapshot.channels,
            unpaidHouseholdBills = unpaidHouseholdBills,
            dependsBalance = snapshot.dependsBalance,
            currency = currency,
            language = language,
            categories = categories,
            totalWalletBalance = snapshot.totalBalance,
            onDismiss = { withdrawSheetMode = null },
            onWithdrawDirectOut = { amount, channel, desc, party, category, feeAmount, coverFromSystem ->
                onWithdrawOutOfWallet(amount, channel, desc, party, category, feeAmount, coverFromSystem)
                withdrawSheetMode = null
            },
            onWithdrawToDepends = { amount, fromChannel, note, feeAmount ->
                onWithdrawToDepends(amount, fromChannel, note, feeAmount)
                withdrawSheetMode = null
            },
            onWithdrawForHouseholdBill = { amount, channel, desc, payee, billId, feeAmount ->
                onWithdrawForHouseholdBill(amount, channel, desc, payee, billId, feeAmount)
                withdrawSheetMode = null
            },
            onWithdrawGeneral = { amount, channel, desc, party, category, feeAmount ->
                onWithdrawFromWallet(amount, channel, desc, party, category, feeAmount)
                withdrawSheetMode = null
            }
        )
    }

    if (showAddDependsDialog) {
        AddDependsPopDialog(
            initialChannel = selectedChannel ?: "M-Pesa",
            channels = snapshot.channels,
            dependsBalance = snapshot.dependsBalance,
            currency = currency,
            language = language,
            onDismiss = { showAddDependsDialog = false },
            onConfirm = { amount, fromChannel, note, feeAmount ->
                onWithdrawToDepends(amount, fromChannel, note, feeAmount)
                showAddDependsDialog = false
            }
        )
    }

    if (showSpendDependsSheet) {
        SpendFromDependsSheet(
            dependsBalance = snapshot.dependsBalance,
            currency = currency,
            language = language,
            categories = categories,
            onDismiss = { showSpendDependsSheet = false },
            onConfirm = { amount, desc, cat, party ->
                onSpendFromDepends(amount, desc, cat, party)
                showSpendDependsSheet = false
            }
        )
    }

    if (showReturnDependsSheet) {
        ReturnDependsToWalletSheet(
            dependsBalance = snapshot.dependsBalance,
            currency = currency,
            language = language,
            onDismiss = { showReturnDependsSheet = false },
            onConfirm = { amount, toChannel, note ->
                onReturnDependsToWallet(amount, toChannel, note)
                showReturnDependsSheet = false
            }
        )
    }

    if (showTransferSheet) {
        WalletTransferSheet(
            initialFrom = selectedChannel ?: "M-Pesa",
            currency = currency,
            language = language,
            onDismiss = { showTransferSheet = false },
            onConfirm = { from, to, amount, note, feeAmount ->
                onTransferBetweenWallets(from, to, amount, note, feeAmount)
                showTransferSheet = false
            }
        )
    }

    reconcileChannelTarget?.let { targetCh ->
        WalletReconcileBalanceSheet(
            initialChannel = targetCh,
            channels = snapshot.channels,
            currency = currency,
            language = language,
            onDismiss = { reconcileChannelTarget = null },
            onConfirm = { ch, actualBal, note ->
                onReconcileWalletBalance(ch, actualBal, note)
                reconcileChannelTarget = null
            }
        )
    }

    pendingDeleteTxn?.let { txn ->
        val isTransfer = AutoAccountingEngine.isWalletTransfer(txn)
        val involvesCash = FormatUtils.samePaymentMethod(txn.method, "Taslimu") ||
            FormatUtils.samePaymentMethod(txn.party, "Taslimu")
        val sourceChannel = if (FormatUtils.samePaymentMethod(txn.method, "Taslimu")) {
            txn.party.ifBlank { "Wallet" }
        } else {
            txn.method
        }
        val formattedAmt = FormatUtils.formatMoney(txn.amount, currency)
        val dialogTitle = when {
            isTransfer -> tr(language, "Batilisha Uhamisho?", "Reverse Transfer?")
            else -> tr(language, "Futa Muamala?", "Delete Entry?")
        }
        val dialogMessage = when {
            isTransfer && involvesCash -> tr(
                language,
                "$formattedAmt itarudishwa ${FormatUtils.localizedMethod(sourceChannel, language)}.",
                "$formattedAmt will return to ${FormatUtils.localizedMethod(sourceChannel, language)}."
            )
            isTransfer -> tr(
                language,
                "Batilisha uhamisho wa $formattedAmt?",
                "Reverse transfer of $formattedAmt?"
            )
            else -> tr(
                language,
                "Futa muamala wa $formattedAmt?",
                "Delete entry of $formattedAmt?"
            )
        }
        ConfirmActionDialog(
            title = dialogTitle,
            message = dialogMessage,
            confirmLabel = tr(language, "Futa & Rudisha", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = {
                onDeleteTransaction(txn.id)
                pendingDeleteTxn = null
            },
            onDismiss = { pendingDeleteTxn = null }
        )
    }

    if (showScanAlertSheet) {
        ScanAccountAlertSheet(
            currency = currency,
            language = language,
            onDismiss = { showScanAlertSheet = false },
            onSaveAlerts = { rawText, alsoSync ->
                onScanAccountAlerts(rawText, alsoSync)
                showScanAlertSheet = false
            }
        )
    }

    if (showManualAccountSheet) {
        ManualAccountBalanceSheet(
            currency = currency,
            language = language,
            onDismiss = { showManualAccountSheet = false },
            onSave = { providerKey, displayName, kind, walletChannel, balance, accountHint, alsoSync ->
                onSaveManualDetectedAccount(providerKey, displayName, kind, walletChannel, balance, accountHint, alsoSync)
                showManualAccountSheet = false
            }
        )
    }
}

@Composable
private fun WalletHeroStatTile(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    amount: Double,
    todayAmount: Double,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    modifier: Modifier = Modifier,
    extraNote: String? = null
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.heroTileBg,
        border = BorderStroke(1.dp, colors.heroTileBorder),
        modifier = modifier.luxurySpecularTopEdge(18.dp, highlightAlpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconBg,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFDCDCE4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (masked) "••••••" else FormatUtils.formatMoney(amount, currency),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFFFFF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (todayAmount > 0.005 && !masked) {
                Text(
                    text = "${tr(language, "Leo", "Today")}: ${FormatUtils.formatCompactMoney(todayAmount, currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = iconTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!extraNote.isNullOrBlank() && !masked) {
                Text(
                    text = extraNote,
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

@Composable
private fun WalletChannelCard(
    channel: WalletChannelBalance,
    currency: String,
    language: AppLanguage,
    selected: Boolean,
    masked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onReconcileClick: () -> Unit = {}
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val haptic = rememberLuxuryHaptic()
    val brandAccent = paymentBrandAccent(channel.channelKey)
    val channelInteraction = remember { MutableInteractionSource() }
    val targetBg = when {
        selected && colors.isDark -> Color(0xFF28282C)
        selected -> Color(0xFF161C2B)
        else -> MaterialTheme.colorScheme.surface
    }
    val bg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = if (perf.animationScale <= 0.01f) snap() else MengiMotion.luxurySpring(),
        label = "wallet_ch_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) brandAccent else colors.cardBorder,
        animationSpec = if (perf.animationScale <= 0.01f) snap() else MengiMotion.luxurySpring(),
        label = "wallet_ch_border"
    )
    val titleColor = if (selected) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurface
    val subColor = if (selected) Color(0xFFC8C8CE) else MaterialTheme.colorScheme.onSurfaceVariant
    val border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)

    Surface(
        onClick = {
            haptic(false)
            onClick()
        },
        interactionSource = channelInteraction,
        shape = MaterialTheme.shapes.large,
        color = bg,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 5.dp else 6.dp,
        modifier = modifier
            .luxuryPressScale(channelInteraction, pressedScale = 0.945f)
            .luxurySpecularTopEdge(
                cornerRadius = 22.dp,
                highlightAlpha = if (selected) 0.42f else if (colors.isDark) 0.24f else 0.45f,
                tintColor = colors.luxuryGold
            )
            .testTag("wallet_channel_${channel.channelKey.lowercase().replace(" ", "_")}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentBrandBadge(
                    channelKey = channel.channelKey,
                    size = 44.dp,
                    contentDescription = FormatUtils.localizedMethod(channel.channelKey, language)
                )
                Surface(
                    shape = CircleShape,
                    color = if (selected) brandAccent.copy(alpha = 0.24f) else colors.subtleSurface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) brandAccent.copy(alpha = 0.55f) else colors.cardBorder
                    )
                ) {
                    Text(
                        text = "${channel.transactionCount}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color(0xFFFFFFFF) else subColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = FormatUtils.localizedMethod(channel.channelKey, language),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = WalletEngine.channelKindLabel(channel.channelKey, language),
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (masked) {
                Text(
                    text = "••••••",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            } else {
                AnimatedMoneyText(
                    amount = channel.balance,
                    currency = currency,
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    color = when {
                        selected -> Color(0xFFFFFFFF)
                        channel.balance < 0.0 -> colors.expense
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            if (channel.totalIn > 0.005 || channel.totalOut > 0.005) {
                val flowText = if (masked) {
                    tr(language, "Mzunguko: •••", "Flow: •••")
                } else {
                    "↑${FormatUtils.formatCompactMoney(channel.totalIn, currency)} · ↓${FormatUtils.formatCompactMoney(channel.totalOut, currency)}"
                }
                Text(
                    text = flowText,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (channel.networkFeesPaid > 0.005) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Percent,
                        contentDescription = null,
                        tint = if (selected) Color(0xFFE0B4AE) else colors.expense,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (masked) {
                            tr(language, "Makato: •••", "Fees: •••")
                        } else {
                            "${tr(language, "Makato", "Fees")}: ${FormatUtils.formatCompactMoney(channel.networkFeesPaid, currency)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color(0xFFE0B4AE) else colors.expense,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                onClick = onReconcileClick,
                shape = CircleShape,
                color = if (selected) Color(0xFF242429) else colors.subtleSurface,
                border = BorderStroke(1.dp, if (selected) Color(0xFF3C3C44) else colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("wallet_reconcile_card_${channel.channelKey.lowercase().replace(" ", "_")}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = if (selected) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = tr(language, "Salio Halisi", "Set Balance"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color(0xFFE2E6EF) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletSourceFlowRow(
    flow: WalletSourceFlow,
    ratio: Float,
    accent: Color,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalMengiColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                val flowIcon = when (flow.sourceKey) {
                    "network_fee" -> Icons.Rounded.Percent
                    "depends" -> Icons.Rounded.PersonOutline
                    "invoice" -> Icons.Rounded.Description
                    "bill", "household" -> Icons.AutoMirrored.Rounded.ReceiptLong
                    "savings" -> Icons.Rounded.Savings
                    "wallet" -> Icons.Rounded.AccountBalanceWallet
                    else -> Icons.Rounded.SwapHoriz
                }
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = flowIcon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = flow.label(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (flow.count > 0) {
                    Text(
                        text = "(${flow.count})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (masked) "••••" else FormatUtils.formatMoney(flow.amount, currency),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (flow.amount > 0.0) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        AnimatedMetricProgressBar(
            targetFraction = ratio,
            trackColor = colors.subtleSurface,
            fillColor = accent,
            height = 6.dp,
            shimmerHighlight = ratio > 0.15f
        )
    }
}

@Composable
private fun DependsActivityRow(
    txn: TransactionEntity,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit = {}
) {
    val colors = LocalMengiColors.current
    val isDepositToDepends = txn.isIncome && AutoAccountingEngine.isDependsMethod(txn.method)
    val isReturnToWallet = !txn.isIncome && AutoAccountingEngine.isWalletTransfer(txn)
    val statusLabel = when {
        isDepositToDepends -> tr(language, "Imewekwa", "Added")
        isReturnToWallet -> tr(language, "Imerudishwa", "Returned")
        else -> tr(language, "Imetumika", "Spent")
    }
    val accent = when {
        isDepositToDepends -> colors.income
        isReturnToWallet -> MaterialTheme.colorScheme.primary
        else -> colors.expense
    }
    val softBg = when {
        isDepositToDepends -> colors.incomeSoft
        isReturnToWallet -> MaterialTheme.colorScheme.primaryContainer
        else -> colors.expenseSoft
    }
    val icon = when {
        isDepositToDepends -> Icons.Rounded.ArrowDownward
        isReturnToWallet -> Icons.Rounded.Replay
        else -> Icons.Rounded.ShoppingBag
    }
    val amountPrefix = if (isDepositToDepends) "+" else "-"
    val titleText = txn.description.ifBlank { FormatUtils.localizedCategory(txn.category, language) }
    val secondaryText = buildList {
        val catLabel = FormatUtils.localizedCategory(txn.category, language)
        if (catLabel.isNotBlank() && !catLabel.equals(titleText, ignoreCase = true)) {
            add(catLabel)
        }
        if (txn.party.isNotBlank()) {
            add(txn.party)
        }
    }.joinToString(" · ")

    val depRowInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = depRowInteraction,
        shape = RoundedCornerShape(13.dp),
        color = colors.subtleSurface.copy(alpha = if (colors.isDark) 0.78f else 0.72f),
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .luxuryPressScale(depRowInteraction, pressedScale = 0.985f)
            .luxurySpecularTopEdge(13.dp, highlightAlpha = if (colors.isDark) 0.1f else 0.06f)
            .testTag("depends_list_row_${txn.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = softBg,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = statusLabel,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(statusLabel)
                            if (secondaryText.isNotBlank()) {
                                append(" · ")
                                append(secondaryText)
                            }
                            append(" · ")
                            append(txn.date)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (masked) "••••" else "$amountPrefix${FormatUtils.formatCompactMoney(txn.amount, currency)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1,
                    softWrap = false
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("depends_delete_txn_${txn.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = tr(language, "Futa na rudisha pesa", "Delete and reverse"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletActivityRow(
    txn: TransactionEntity,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit = {}
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) 0.98f else 1f,
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "wallet_row_scale"
    )
    val isTransfer = AutoAccountingEngine.isWalletTransfer(txn)
    val isNetworkFee = AutoAccountingEngine.isNetworkFeeTransaction(txn)
    val isDepends = AutoAccountingEngine.isDependsMethod(txn.method) ||
        AutoAccountingEngine.isDependsAllocation(txn) ||
        AutoAccountingEngine.isDependsSpend(txn)
    val isDependsDeposit = isDepends && txn.isIncome
    val isDependsSpend = isDepends && !txn.isIncome && !isTransfer
    val icon = when {
        isNetworkFee -> Icons.Rounded.Percent
        isDependsDeposit -> Icons.Rounded.ArrowDownward
        isDependsSpend -> Icons.Rounded.ShoppingBag
        isDepends -> Icons.Rounded.Replay
        isTransfer -> Icons.Rounded.SwapHoriz
        txn.isIncome -> Icons.Rounded.ArrowDownward
        else -> Icons.Rounded.ArrowUpward
    }
    val tint = when {
        isNetworkFee -> colors.expense
        isDependsDeposit -> colors.income
        isDependsSpend -> colors.expense
        isDepends -> MaterialTheme.colorScheme.primary
        isTransfer -> MaterialTheme.colorScheme.primary
        txn.isIncome -> colors.income
        else -> colors.expense
    }
    val iconBg = when {
        isNetworkFee -> colors.expenseSoft
        isDependsDeposit -> colors.incomeSoft
        isDependsSpend -> colors.expenseSoft
        isDepends -> MaterialTheme.colorScheme.primaryContainer
        isTransfer -> colors.subtleSurface
        txn.isIncome -> colors.incomeSoft
        else -> colors.expenseSoft
    }
    val amountPrefix = if (txn.isIncome) "+" else "-"
    val titleText = txn.description.ifBlank { FormatUtils.localizedCategory(txn.category, language) }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .luxurySpecularTopEdge(18.dp, highlightAlpha = if (colors.isDark) 0.1f else 0.06f)
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconBg,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 2.dp)
                )
                Text(
                    text = if (masked) "••••" else "$amountPrefix${FormatUtils.formatMoney(txn.amount, currency)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = tint,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconBg
                ) {
                    Text(
                        text = WalletEngine.sourceBadgeLabel(txn, language),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tint,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                PaymentBrandBadge(
                    channelKey = txn.method,
                    size = 18.dp
                )
                Text(
                    text = "${FormatUtils.localizedMethod(txn.method, language)} · ${txn.date}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("wallet_delete_txn_${txn.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = tr(language, "Futa muamala wa Wallet", "Delete wallet transaction"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun walletChannelIcon(channelKey: String): ImageVector = when (FormatUtils.normalizePaymentMethod(channelKey)) {
    "Taslimu" -> Icons.Rounded.Payments
    "Benki", "CRDB / NMB" -> Icons.Rounded.AccountBalance
    "Kadi", "Hundi" -> Icons.Rounded.CreditCard
    "Depends" -> Icons.Rounded.PersonOutline
    else -> Icons.Rounded.PhoneAndroid
}

@Composable
private fun WalletAuditLine(
    label: String,
    amountText: String,
    amountColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = amountText,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold,
            color = amountColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun WalletSystemAwarenessTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = colors.subtleSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier.heightIn(min = 64.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

