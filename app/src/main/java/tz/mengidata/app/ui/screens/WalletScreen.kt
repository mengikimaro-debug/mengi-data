package tz.mengidata.app.ui.screens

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import tz.mengidata.app.data.accounting.DetectedAccountKind
import tz.mengidata.app.data.accounting.DetectedAccountsSummary
import tz.mengidata.app.data.accounting.WalletChannelBalance
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.accounting.WalletSnapshot
import tz.mengidata.app.data.accounting.WalletSourceFlow
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.TransactionEntity
import androidx.compose.animation.AnimatedVisibility
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AnimatedMetricProgressBar
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.DetectedBankAndMobileAccountsCard
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.HeroArchitecturalBackdrop
import tz.mengidata.app.ui.components.HeroDashboardCard
import tz.mengidata.app.ui.components.HeroDashboardEyebrow
import tz.mengidata.app.ui.components.HeroStatusCapsule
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
import tz.mengidata.app.ui.components.paymentBrandAccent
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
    onDeleteDetectedAccount: (accountId: String) -> Unit = {}
) {
    val colors = LocalMengiColors.current
    var selectedChannel by remember { mutableStateOf<String?>(null) }
    var flowFilter by remember { mutableStateOf("all") } // "all" | "depends" | "in" | "out" | "transfer"
    var sourceTabIndex by remember { mutableIntStateOf(0) } // 0 = Inflows, 1 = Outflows
    var showDepositSheet by remember { mutableStateOf(false) }
    var withdrawSheetMode by remember { mutableStateOf<WalletWithdrawMode?>(null) }
    var showAddDependsDialog by remember { mutableStateOf(false) }
    var showSpendDependsSheet by remember { mutableStateOf(false) }
    var showReturnDependsSheet by remember { mutableStateOf(false) }
    var expandDependsList by remember { mutableStateOf(false) }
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
                AnimatedVisibility(visible = selectedPeriod == PeriodFilter.LAST_MONTHS) {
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
                                            tr(
                                                language,
                                                "SALIO LA ${FormatUtils.localizedMethod(activeChannelBal.channelKey, language).uppercase()}",
                                                "${FormatUtils.localizedMethod(activeChannelBal.channelKey, language).uppercase()} BALANCE"
                                            )
                                        } else if (selectedPeriod == PeriodFilter.ALL) {
                                            tr(language, "SALIO LA WALLET (JUMLA YOTE)", "SYSTEM WALLET (ALL TIME)")
                                        } else {
                                            tr(language, "SALIO LA WALLET · MWEZI HURU", "WALLET BALANCE · INDEPENDENT MONTH")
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

                                // Unified Inflow / Outflow Summary Row — 1:1 synced with Dashboard for active period!
                                val isAllTimeView = selectedPeriod == PeriodFilter.ALL
                                val heroInAmount = when {
                                    activeChannelBal != null -> activeChannelBal.totalIn
                                    isAllTimeView -> snapshot.realMoneyIn
                                    else -> snapshot.periodOperatingIncome
                                }
                                val heroOutAmount = when {
                                    activeChannelBal != null -> activeChannelBal.totalOut
                                    isAllTimeView -> snapshot.realMoneyOut
                                    else -> snapshot.periodRealOut
                                }
                                val heroSavingsIn = if (isAllTimeView) snapshot.savingsInflow else snapshot.periodSavingsIn
                                val heroSavingsOut = if (isAllTimeView) snapshot.savingsOutflow else snapshot.periodSavingsOut

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WalletHeroStatTile(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowDownward,
                                        iconTint = Color(0xFF7FD9B3),
                                        iconBg = Color(0xFF112920),
                                        label = if (activeChannelBal != null) {
                                            tr(language, "Zilizoingia Yote", "Total In")
                                        } else {
                                            tr(language, "Kiliingia Halisi", "Real Money In")
                                        },
                                        amount = heroInAmount,
                                        todayAmount = if (activeChannelBal != null) {
                                            activeChannelBal.todayIn
                                        } else if (isAllTimeView) {
                                            snapshot.realTodayIn
                                        } else {
                                            0.0
                                        },
                                        extraNote = if (activeChannelBal != null) {
                                            val chParts = buildList {
                                                if (activeChannelBal.transferIn > 0.005) {
                                                    add("${tr(language, "Uhamisho", "Trf")}: +${FormatUtils.formatCompactMoney(activeChannelBal.transferIn, currency)}")
                                                }
                                                if (activeChannelBal.savingsIn > 0.005) {
                                                    add("${tr(language, "Akiba", "Sav")}: +${FormatUtils.formatCompactMoney(activeChannelBal.savingsIn, currency)}")
                                                }
                                                if (activeChannelBal.balanceSyncIn > 0.005) {
                                                    add("Sync: +${FormatUtils.formatCompactMoney(activeChannelBal.balanceSyncIn, currency)}")
                                                }
                                            }
                                            chParts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
                                        } else if (heroSavingsIn > 0.005) {
                                            "${tr(language, "Toa Akiba", "From Savings")}: +${FormatUtils.formatCompactMoney(heroSavingsIn, currency)}"
                                        } else null,
                                        currency = currency,
                                        language = language,
                                        masked = privacyMaskEnabled
                                    )
                                    WalletHeroStatTile(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.ArrowUpward,
                                        iconTint = Color(0xFFFF96A8),
                                        iconBg = Color(0xFF34141D),
                                        label = if (activeChannelBal != null) {
                                            tr(language, "Zilizotoka Yote", "Total Out")
                                        } else {
                                            tr(language, "Kilichotoka Halisi", "Real Money Out")
                                        },
                                        amount = heroOutAmount,
                                        todayAmount = if (activeChannelBal != null) {
                                            activeChannelBal.todayOut
                                        } else if (isAllTimeView) {
                                            snapshot.realTodayOut
                                        } else {
                                            0.0
                                        },
                                        extraNote = if (activeChannelBal != null) {
                                            val chParts = buildList {
                                                if (activeChannelBal.transferOut > 0.005) {
                                                    add("${tr(language, "Uhamisho", "Trf")}: -${FormatUtils.formatCompactMoney(activeChannelBal.transferOut, currency)}")
                                                }
                                                if (activeChannelBal.savingsOut > 0.005) {
                                                    add("${tr(language, "Akiba", "Sav")}: -${FormatUtils.formatCompactMoney(activeChannelBal.savingsOut, currency)}")
                                                }
                                                if (activeChannelBal.balanceSyncOut > 0.005) {
                                                    add("Sync: -${FormatUtils.formatCompactMoney(activeChannelBal.balanceSyncOut, currency)}")
                                                }
                                            }
                                            chParts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
                                        } else if (heroSavingsOut > 0.005) {
                                            "${tr(language, "Weka Akiba", "To Savings")}: ${FormatUtils.formatCompactMoney(heroSavingsOut, currency)}"
                                        } else null,
                                        currency = currency,
                                        language = language,
                                        masked = privacyMaskEnabled
                                    )
                                }

                                if (!privacyMaskEnabled && (
                                    activeChannelBal != null ||
                                        !isAllTimeView ||
                                        snapshot.realMoneyIn > 0.005 ||
                                        snapshot.realMoneyOut > 0.005 ||
                                        snapshot.savingsVaultTotal > 0.005 ||
                                        kotlin.math.abs(snapshot.dependsBalance) > 0.005 ||
                                        kotlin.math.abs(snapshot.balanceSyncNetAdjustment) > 0.005
                                    )
                                ) {
                                    val parts = buildList {
                                        if (activeChannelBal != null) {
                                            add(
                                                "${tr(language, "Wallet ya Mfumo", "System Wallet")}: ${FormatUtils.formatCompactMoney(snapshot.totalBalance, currency)}"
                                            )
                                            if (kotlin.math.abs(activeChannelBal.balanceSyncNet) > 0.005) {
                                                val sign = if (activeChannelBal.balanceSyncNet >= 0.0) "+" else ""
                                                add("${tr(language, "Salio Halisi", "Sync")}: $sign${FormatUtils.formatCompactMoney(activeChannelBal.balanceSyncNet, currency)}")
                                            }
                                        } else {
                                            if (!isAllTimeView) {
                                                add(
                                                    tr(language, "Baki la Kipindi (In − Out): ", "Period Net (In − Out): ") +
                                                        FormatUtils.formatCompactMoney(snapshot.periodRealNet, currency)
                                                )
                                            } else {
                                                add(
                                                    tr(language, "Baki Halisi (In − Out): ", "Real Net (In − Out): ") +
                                                        FormatUtils.formatCompactMoney(snapshot.realNetOperatingBalance, currency)
                                                )
                                            }
                                            if (kotlin.math.abs(snapshot.savingsNetReserved) > 0.005) {
                                                val sign = if (snapshot.savingsNetReserved > 0.0) "-" else "+"
                                                add("${tr(language, "Akiba", "Savings")}: $sign${FormatUtils.formatCompactMoney(kotlin.math.abs(snapshot.savingsNetReserved), currency)}")
                                            }
                                            if (kotlin.math.abs(snapshot.dependsBalance) > 0.005) {
                                                add("${tr(language, "Depends", "Depends")}: ${FormatUtils.formatCompactMoney(snapshot.dependsBalance, currency)} (${tr(language, "Jumla", "Total")}: ${FormatUtils.formatCompactMoney(snapshot.totalCashWithDepends, currency)})")
                                            }
                                            if (kotlin.math.abs(snapshot.balanceSyncNetAdjustment) > 0.005) {
                                                val sign = if (snapshot.balanceSyncNetAdjustment >= 0.0) "+" else ""
                                                add(
                                                    tr(language, "Salio Halisi: ", "Sync: ") +
                                                        "$sign${FormatUtils.formatCompactMoney(snapshot.balanceSyncNetAdjustment, currency)}"
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.heroTileBg,
                                        border = BorderStroke(1.dp, colors.heroTileBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = parts.joinToString("  ·  "),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFDCDCE4),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                // Primary Wallet Actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { showDepositSheet = true },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFFFFFF),
                                            contentColor = Color(0xFF070708)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("wallet_deposit_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Weka", "Add"), maxLines = 1, fontWeight = FontWeight.ExtraBold)
                                    }
                                    FilledTonalButton(
                                        onClick = { withdrawSheetMode = WalletWithdrawMode.DIRECT_OUT },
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
                                            .testTag("wallet_withdraw_btn")
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Toa", "Withdraw"), maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                    FilledTonalButton(
                                        onClick = { showTransferSheet = true },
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
                                            .testTag("wallet_transfer_btn")
                                    ) {
                                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(tr(language, "Hamisha", "Transfer"), maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Quick 1-Tap Household Bill Payout from Wallet
                                FilledTonalButton(
                                    onClick = { withdrawSheetMode = WalletWithdrawMode.HOUSEHOLD_BILL },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color(0xB8111216),
                                        contentColor = Color(0xFFFFFFFF)
                                    ),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("wallet_household_bill_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = Color(0xFFFFA8B8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        text = if (unpaidHouseholdBills.isNotEmpty()) {
                                            tr(
                                                language,
                                                "Toa kwa Household Bill (${unpaidHouseholdBills.size} zinasubiri)",
                                                "Pay Household Bill (${unpaidHouseholdBills.size} due)"
                                            )
                                        } else {
                                            tr(language, "Toa kwa Household Bill (Bili ya Nyumbani)", "Withdraw for Household Bill")
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                    }
                }
            }

            // Full-System Truth Mirror Card: Exact In - Out = Balance Proof + Bills/Invoices/Pending Awareness
            item(key = "wallet_truth_mirror") {
                PremiumReveal(delayMillis = 12) {
                    MengiCard(
                        contentPadding = 16.dp,
                        modifier = Modifier.testTag("wallet_truth_mirror_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = tr(language, "Uhalisia Kamili wa Wallet", "Complete Wallet Audit"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = tr(
                                            language,
                                            "Inasoma kila shillingi inayoingia na kutoka kwenye mfumo mzima",
                                            "Reads every inflow, outflow & obligation across the entire system"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(
                                    text = tr(language, "100% Sawa", "100% Synced"),
                                    containerColor = colors.incomeSoft,
                                    contentColor = colors.income
                                )
                            }

                            // Exact Shilling-for-Shilling Cash Equation: All Cash In - All Cash Out - Depends = Wallet Balance
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.subtleSurface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WalletAuditLine(
                                        label = tr(language, "Zote Zilizoingia (Mapato + Akiba + Sync)", "All Cash In (Income + Savings + Sync)"),
                                        amountText = if (privacyMaskEnabled) "••••" else "+" + FormatUtils.formatMoney(snapshot.allCashIn, currency),
                                        amountColor = colors.income
                                    )
                                    WalletAuditLine(
                                        label = tr(language, "Zote Zilizotoka (Matumizi + Bili + Akiba + Sync)", "All Cash Out (Expenses + Bills + Savings + Sync)"),
                                        amountText = if (privacyMaskEnabled) "••••" else "-" + FormatUtils.formatMoney(snapshot.allCashOut, currency),
                                        amountColor = colors.expense
                                    )
                                    if (kotlin.math.abs(snapshot.dependsBalance) > 0.005) {
                                        WalletAuditLine(
                                            label = tr(language, "Zilizowekwa Depends (Hifadhi Binafsi)", "Held in Depends (Personal Reserve)"),
                                            amountText = if (privacyMaskEnabled) "••••" else "-" + FormatUtils.formatMoney(snapshot.dependsBalance, currency),
                                            amountColor = colors.warning
                                        )
                                    }
                                    HorizontalDivider(color = colors.cardBorder)
                                    WalletAuditLine(
                                        label = tr(language, "Salio Halisi la Wallet (= Jumla ya Akaunti)", "Verified Wallet Balance (= Sum of Accounts)"),
                                        amountText = if (privacyMaskEnabled) "••••••" else FormatUtils.formatMoney(snapshot.totalBalance, currency),
                                        amountColor = if (snapshot.totalBalance < 0.0) colors.expense else MaterialTheme.colorScheme.onSurface,
                                        bold = true
                                    )
                                }
                            }

                            // Full-System Open Obligations & Receivables Awareness (clickable jumps)
                            val hasSystemObligations = snapshot.invoiceReceivablesTotal > 0.005 ||
                                snapshot.unpaidBillsTotal > 0.005 ||
                                snapshot.pendingReceivablesTotal > 0.005 ||
                                snapshot.pendingPayablesTotal > 0.005 ||
                                snapshot.savingsVaultTotal > 0.005
                            if (hasSystemObligations) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        WalletSystemAwarenessTile(
                                            label = tr(language, "Ankara Zinazodaiwa", "Unpaid Invoices"),
                                            value = if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(snapshot.invoiceReceivablesTotal, currency),
                                            sub = if (snapshot.unpaidInvoicesCount > 0) "${snapshot.unpaidInvoicesCount} ${tr(language, "ankara", "inv")}" else tr(language, "Safi", "Clear"),
                                            accent = colors.income,
                                            onClick = onOpenInvoices,
                                            modifier = Modifier.weight(1f)
                                        )
                                        WalletSystemAwarenessTile(
                                            label = tr(language, "Bili Zisizolipwa", "Unpaid Bills"),
                                            value = if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(snapshot.unpaidBillsTotal, currency),
                                            sub = if (snapshot.unpaidBillsCount > 0) "${snapshot.unpaidBillsCount} ${tr(language, "bili", "due")}" else tr(language, "Safi", "Clear"),
                                            accent = colors.expense,
                                            onClick = onOpenBills,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        WalletSystemAwarenessTile(
                                            label = tr(language, "Inayosubiri (+/−)", "Pending (+/−)"),
                                            value = if (privacyMaskEnabled) "••••" else {
                                                "+${FormatUtils.formatCompactMoney(snapshot.pendingReceivablesTotal, currency)} / -${FormatUtils.formatCompactMoney(snapshot.pendingPayablesTotal, currency)}"
                                            },
                                            sub = if (snapshot.pendingOpenCount > 0) "${snapshot.pendingOpenCount} ${tr(language, "wazi", "open")}" else tr(language, "Safi", "Clear"),
                                            accent = colors.warning,
                                            onClick = onOpenPendingTransactions,
                                            modifier = Modifier.weight(1f)
                                        )
                                        WalletSystemAwarenessTile(
                                            label = tr(language, "Akiba (Vault)", "Savings Vault"),
                                            value = if (privacyMaskEnabled) "••••" else FormatUtils.formatCompactMoney(snapshot.savingsVaultTotal, currency),
                                            sub = "${tr(language, "Jumla Mali", "Net Worth")}: ${if (privacyMaskEnabled) "•••" else FormatUtils.formatCompactMoney(snapshot.combinedNetWorth, currency)}",
                                            accent = MaterialTheme.colorScheme.primary,
                                            onClick = onOpenSavings,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Depends Card — Personal Spending Reserve (Inasubiri Matumizi Binafsi) + Clean Depends List
            item(key = "wallet_depends_card") {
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
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = tr(language, "Depends", "Depends"),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = tr(language, "Inasubiri Matumizi Binafsi", "Awaiting Personal Spending"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                                                text = tr(language, "Jumla Iliyowekwa", "Total Allocated"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(snapshot.dependsTotalAdded, currency),
                                                style = MaterialTheme.typography.titleSmall,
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
                                                style = MaterialTheme.typography.titleSmall,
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showAddDependsDialog = true },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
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
                                    onClick = { showSpendDependsSheet = true },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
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
                                    onClick = { showReturnDependsSheet = true },
                                    enabled = snapshot.dependsBalance > 0.005,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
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

                            // Dedicated, crystal-clear Depends Activity List right inside the Depends section
                            if (snapshot.dependsTransactions.isNotEmpty()) {
                                HorizontalDivider(color = colors.cardBorder)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wallet_depends_list_section")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr(
                                                language,
                                                "Orodha ya Depends (${snapshot.dependsTransactions.size})",
                                                "Depends List (${snapshot.dependsTransactions.size})"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (snapshot.dependsTransactions.size > 4) {
                                            TextButton(
                                                onClick = { expandDependsList = !expandDependsList },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("wallet_depends_toggle_all_btn")
                                            ) {
                                                Text(
                                                    text = if (expandDependsList) {
                                                        tr(language, "Punguza", "Show Less")
                                                    } else {
                                                        tr(language, "Ona Zote (${snapshot.dependsTransactions.size})", "View All (${snapshot.dependsTransactions.size})")
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    val visibleDepends = if (expandDependsList) {
                                        snapshot.dependsTransactions.take(25)
                                    } else {
                                        snapshot.dependsTransactions.take(4)
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        visibleDepends.forEach { depTxn ->
                                            DependsActivityRow(
                                                txn = depTxn,
                                                currency = currency,
                                                language = language,
                                                masked = privacyMaskEnabled,
                                                onClick = onOpenTransactions,
                                                onDelete = { pendingDeleteTxn = depTxn }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Bank & Mobile Money Account Detection Card
            item(key = "wallet_detected_accounts") {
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
                    onDeleteAccount = onDeleteDetectedAccount
                )
            }

            // Wallet Channels Strip
            item(key = "wallet_channels") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "Njia za Wallet", "Wallet Accounts"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = { reconcileChannelTarget = selectedChannel ?: "M-Pesa" },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("wallet_reconcile_header_btn")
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
                                    modifier = Modifier.testTag("wallet_clear_channel_btn")
                                ) {
                                    Text(tr(language, "Zote", "All"))
                                }
                            }
                        }
                    }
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

            // System-Wide Flow Card (Every Module Synced with Wallet)
            item(key = "wallet_system_flow") {
                MengiCard(contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(language, "Mzunguko wa Mfumo", "System Flow"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (snapshot.transferCount > 0) {
                                StatusPill(
                                    text = "${tr(language, "Uhamisho", "Transfers")}: ${snapshot.transferCount}",
                                    containerColor = colors.subtleSurface,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OneUiSegmentedTabs(
                            options = listOf(
                                tr(language, "Zilizoingia", "Money In"),
                                tr(language, "Zilizotoka", "Money Out")
                            ),
                            selectedIndex = sourceTabIndex,
                            onSelect = { sourceTabIndex = it },
                            testTags = listOf("wallet_flow_tab_in", "wallet_flow_tab_out")
                        )

                        val activeSources = if (sourceTabIndex == 0) snapshot.inflowSources else snapshot.outflowSources
                        val realDenominator = (if (sourceTabIndex == 0) snapshot.realMoneyIn else snapshot.realMoneyOut)
                            .coerceAtLeast(1.0)
                        val totalDenominator = (if (sourceTabIndex == 0) snapshot.totalMoneyIn else snapshot.totalMoneyOut)
                            .coerceAtLeast(1.0)
                        val barAccent = if (sourceTabIndex == 0) colors.income else colors.expense

                        // Real Operating Flow vs Savings Reserve Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (sourceTabIndex == 0) colors.incomeSoft else colors.expenseSoft,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = if (sourceTabIndex == 0) {
                                            tr(language, "Mapato Halisi", "Real Money In")
                                        } else {
                                            tr(language, "Matumizi Halisi", "Real Money Out")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (sourceTabIndex == 0) colors.income else colors.expense,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(
                                            if (sourceTabIndex == 0) snapshot.realMoneyIn else snapshot.realMoneyOut,
                                            currency
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.subtleSurface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = if (sourceTabIndex == 0) {
                                            tr(language, "Toa Akiba (Ndani)", "From Savings")
                                        } else {
                                            tr(language, "Weka Akiba (Hifadhi)", "To Savings")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(
                                            if (sourceTabIndex == 0) snapshot.savingsInflow else snapshot.savingsOutflow,
                                            currency
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            activeSources.forEach { src ->
                                val denom = if (src.sourceKey == "savings") totalDenominator else realDenominator
                                WalletSourceFlowRow(
                                    flow = src,
                                    ratio = (src.amount / denom).toFloat().coerceIn(0f, 1f),
                                    accent = when (src.sourceKey) {
                                        "depends" -> colors.warning
                                        "savings" -> MaterialTheme.colorScheme.primary
                                        else -> barAccent
                                    },
                                    currency = currency,
                                    language = language,
                                    masked = privacyMaskEnabled,
                                    onClick = {
                                        when (src.sourceKey) {
                                            "depends" -> flowFilter = "depends"
                                            "network_fee" -> onOpenNetworkFees()
                                            "invoice" -> onOpenInvoices()
                                            "bill", "household" -> onOpenBills()
                                            "savings" -> onOpenSavings()
                                            "manual", "pending" -> onOpenTransactions()
                                            else -> flowFilter = if (src.isInflow) "in" else "out"
                                        }
                                    }
                                )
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
                            modifier = Modifier.testTag("wallet_open_ledger_btn")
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
                            FilterChip(
                                selected = flowFilter == key,
                                onClick = { flowFilter = key },
                                shape = CircleShape,
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("wallet_filter_$key")
                            )
                        }
                        if (selectedChannel != null) {
                            FilterChip(
                                selected = true,
                                onClick = { selectedChannel = null },
                                shape = CircleShape,
                                leadingIcon = {
                                    PaymentBrandBadge(
                                        channelKey = selectedChannel!!,
                                        size = 20.dp
                                    )
                                },
                                label = {
                                    Text(
                                        FormatUtils.localizedMethod(selectedChannel!!, language),
                                        maxLines = 1
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = tr(language, "Ondoa kichujio", "Clear filter"),
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.heightIn(min = 40.dp)
                            )
                        }
                    }
                }
            }

            if (filteredTransactions.isEmpty()) {
                item(key = "wallet_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = tr(language, "Hakuna miamala ya wallet", "No wallet activity"),
                        subtitle = tr(language, "Pesa zote zinazoingia na kutoka kwenye mfumo zitaonekana hapa.", "All inflows and outflows across the system appear here.")
                    )
                }
            } else {
                itemsIndexed(
                    items = filteredTransactions.take(80),
                    key = { _, txn -> txn.id },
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
            isTransfer && involvesCash -> tr(language, "Futa na Rudisha Pesa Wallet?", "Delete & Return to Wallet?")
            isTransfer -> tr(language, "Batilisha na Rudisha Pesa?", "Reverse & Return Funds?")
            else -> tr(language, "Futa muamala wa Wallet?", "Delete wallet entry?")
        }
        val dialogMessage = when {
            isTransfer && involvesCash -> tr(
                language,
                "Kiasi cha $formattedAmt kitarudishwa moja kwa moja kwenye ${FormatUtils.localizedMethod(sourceChannel, language)} na kuondolewa kwenye Cash (Taslimu) pamoja na makato yoyote ya kutoa.",
                "$formattedAmt will be returned directly to ${FormatUtils.localizedMethod(sourceChannel, language)} and removed from Cash (Taslimu) along with any linked withdrawal fee."
            )
            isTransfer -> tr(
                language,
                "Uhamisho huu wa $formattedAmt utafutwa na pesa itarudishwa kwenye akaunti yake ya awali pamoja na makato yoyote.",
                "This transfer of $formattedAmt will be reversed and funds returned to the original account along with any linked fee."
            )
            else -> tr(
                language,
                "Muamala huu wa $formattedAmt utafutwa na salio la Wallet litasasishwa kiotomatiki.",
                "This entry of $formattedAmt will be deleted and your Wallet balance will update automatically."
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
        modifier = modifier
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
                style = MaterialTheme.typography.titleSmall,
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
    onClick: () -> Unit,
    onReconcileClick: () -> Unit = {}
) {
    val colors = LocalMengiColors.current
    val brandAccent = paymentBrandAccent(channel.channelKey)
    val bg = when {
        selected && colors.isDark -> Color(0xFF1A1A1E)
        selected -> Color(0xFF1B1B1F)
        else -> MaterialTheme.colorScheme.surface
    }
    val titleColor = if (selected) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurface
    val subColor = if (selected) Color(0xFFC8C8D0) else MaterialTheme.colorScheme.onSurfaceVariant
    val border = when {
        selected -> BorderStroke(1.5.dp, brandAccent)
        else -> BorderStroke(1.dp, colors.cardBorder)
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = bg,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
        modifier = Modifier
            .width(178.dp)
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
                text = if (masked) "••••••" else FormatUtils.formatMoney(channel.balance, currency),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = when {
                    selected -> Color(0xFFFFFFFF)
                    channel.balance < 0.0 -> colors.expense
                    else -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = colors.subtleSurface.copy(alpha = if (colors.isDark) 0.78f else 0.72f),
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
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
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = softBg,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = statusLabel,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (masked) "••••" else "$amountPrefix${FormatUtils.formatMoney(txn.amount, currency)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = softBg
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (secondaryText.isNotBlank()) {
                        Text(
                            text = secondaryText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Text(
                        text = txn.date,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
                    style = MaterialTheme.typography.titleSmall,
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

