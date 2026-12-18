package tz.mengidata.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.data.accounting.AccountAlertParser
import tz.mengidata.app.data.accounting.DetectedAccountBalance
import tz.mengidata.app.data.accounting.DetectedAccountKind
import tz.mengidata.app.data.accounting.DetectedAccountsSummary
import tz.mengidata.app.data.accounting.WalletChannelBalance
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.LocalMengiColors
import kotlin.math.abs

@Composable
fun DetectedBankAndMobileAccountsCard(
    summary: DetectedAccountsSummary,
    walletChannels: List<WalletChannelBalance>,
    listenerEnabled: Boolean,
    autoSyncEnabled: Boolean,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onOpenListenerSettings: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onOpenScanSms: () -> Unit,
    onOpenAddManualAccount: () -> Unit,
    onSyncChannelToWallet: (walletChannel: String) -> Unit,
    onSyncAllToWallet: () -> Unit,
    onDeleteAccount: (accountId: String) -> Unit
) {
    val colors = LocalMengiColors.current

    val walletBalByChannel = remember(walletChannels) {
        walletChannels.associate { FormatUtils.normalizePaymentMethod(it.channelKey) to it.balance }
    }
    val hasAnyUnsyncedChannel = remember(summary, walletBalByChannel) {
        summary.channelTotals.any { (ch, detectedTotal) ->
            val walletBal = walletBalByChannel[ch] ?: 0.0
            abs(detectedTotal - walletBal) > 1.0
        }
    }

    MengiCard(
        contentPadding = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_detected_accounts_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.incomeSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Akaunti za Benki & Mitandao", "Bank & Mobile Accounts"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (summary.accounts.isEmpty()) {
                                tr(
                                    language,
                                    "Tambua pesa za Benki (CRDB, NMB, NBC...) na M-Pesa/Mixx/Airtel",
                                    "Detect balances in Banks (CRDB, NMB, NBC...) & Mobile Money"
                                )
                            } else {
                                tr(
                                    language,
                                    "Jumla iliyotambuliwa: ${if (masked) "••••••" else FormatUtils.formatMoney(summary.combinedTotal, currency)}",
                                    "Total detected: ${if (masked) "••••••" else FormatUtils.formatMoney(summary.combinedTotal, currency)}"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = onOpenListenerSettings,
                    shape = CircleShape,
                    color = if (listenerEnabled) colors.incomeSoft else colors.subtleSurface,
                    border = BorderStroke(
                        1.dp,
                        if (listenerEnabled) colors.income.copy(alpha = 0.4f) else colors.cardBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("detected_accounts_listener_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (listenerEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = if (listenerEnabled) colors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (listenerEnabled) {
                                tr(language, "Hai", "Live")
                            } else {
                                tr(language, "Washa", "Enable")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (listenerEnabled) colors.income else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Live listener banner when not yet enabled
            if (!listenerEnabled) {
                Surface(
                    onClick = onOpenListenerSettings,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enable_live_detection_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    language,
                                    "Washa Utambuzi wa Moja kwa Moja",
                                    "Turn On Automatic Balance Detection"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Ruhusu Notification Access ili VaultLedger isome kiotomatiki taarifa za salio kutoka M-Pesa, Mixx/Tigo Pesa, Airtel Money, CRDB, NMB na benki zote.",
                                    "Grant Notification Access so VaultLedger reads balance alerts automatically from M-Pesa, Mixx/Tigo Pesa, Airtel Money, CRDB, NMB & all banks."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Split summary tiles: Banks vs Mobile Money
            if (summary.accounts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetectedCategoryTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.AccountBalance,
                        title = tr(language, "Benki (${summary.bankCount})", "Banks (${summary.bankCount})"),
                        amount = summary.bankTotal,
                        currency = currency,
                        masked = masked
                    )
                    DetectedCategoryTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Smartphone,
                        title = tr(language, "Mitandao (${summary.mobileMoneyCount})", "Mobile (${summary.mobileMoneyCount})"),
                        amount = summary.mobileMoneyTotal,
                        currency = currency,
                        masked = masked
                    )
                }

                // Individual detected account rows
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.accounts.forEach { acc ->
                        val chNorm = FormatUtils.normalizePaymentMethod(acc.walletChannel)
                        val chDetectedTotal = summary.channelTotals[chNorm] ?: acc.balance
                        val chWalletBal = walletBalByChannel[chNorm] ?: 0.0
                        val isSynced = abs(chDetectedTotal - chWalletBal) <= 1.0
                        DetectedAccountRow(
                            account = acc,
                            isChannelSynced = isSynced,
                            currency = currency,
                            language = language,
                            masked = masked,
                            onSyncClick = { onSyncChannelToWallet(acc.walletChannel) },
                            onDeleteClick = { onDeleteAccount(acc.id) }
                        )
                    }
                }
            }

            // Auto-sync preference switch (visible when listener is on or accounts exist)
            if (listenerEnabled || summary.accounts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = tr(language, "Sawazisha na Wallet Kiotomatiki", "Auto-Sync to Wallet"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Taarifa mpya ya benki/mtandao ikija, sasisha salio la Wallet kiotomatiki",
                                    "Automatically reconcile Wallet channel when a new bank/mobile alert arrives"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoSyncEnabled,
                            onCheckedChange = onToggleAutoSync,
                            modifier = Modifier.testTag("detected_accounts_auto_sync_switch")
                        )
                    }
                }
            }

            // Action buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenScanSms,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wallet_scan_sms_btn")
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = tr(language, "Changanua SMS", "Scan SMS"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenAddManualAccount,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wallet_add_detected_account_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = tr(language, "Weka Akaunti", "Add Account"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (summary.accounts.isNotEmpty() && hasAnyUnsyncedChannel) {
                Button(
                    onClick = onSyncAllToWallet,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("wallet_sync_all_detected_btn")
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = tr(
                            language,
                            "Sawazisha Akaunti Zote na Wallet",
                            "Sync All Accounts to Wallet"
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DetectedCategoryTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    amount: Double,
    currency: String,
    masked: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.subtleSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (masked) "••••••" else FormatUtils.formatCompactMoney(amount, currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetectedAccountRow(
    account: DetectedAccountBalance,
    isChannelSynced: Boolean,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onSyncClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = LocalMengiColors.current
    val isBank = account.kind == DetectedAccountKind.BANK
    val sourceText = when (account.sourceLabel) {
        "auto_notification" -> tr(language, "Moja kwa moja", "Live alert")
        "sms_scan" -> tr(language, "SMS", "SMS scan")
        else -> tr(language, "Mkono", "Manual")
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detected_account_row_${account.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isBank) colors.savingsSoft else colors.incomeSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBank) Icons.Rounded.AccountBalance else Icons.Rounded.Smartphone,
                    contentDescription = account.displayName,
                    tint = if (isBank) colors.savings else colors.income,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = buildString {
                        append(account.displayName)
                        if (account.accountHint.isNotBlank()) {
                            append(" · ")
                            append(account.accountHint)
                        }
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$sourceText · ${account.updatedDateIso}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (masked) "••••••" else FormatUtils.formatMoney(account.balance, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (isChannelSynced) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr(language, "Sawa", "Synced"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.income
                        )
                    }
                } else {
                    Surface(
                        onClick = onSyncClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sync_detected_account_${account.id}")
                    ) {
                        Text(
                            text = tr(language, "Sawazisha", "Sync"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("delete_detected_account_${account.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = tr(language, "Ondoa akaunti", "Remove account"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun DashboardDetectedAccountsStrip(
    summary: DetectedAccountsSummary,
    listenerEnabled: Boolean,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onOpenWallet: () -> Unit
) {
    val colors = LocalMengiColors.current
    MengiCard(
        onClick = onOpenWallet,
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_detected_accounts_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.incomeSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = colors.income,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr(language, "Benki & Mitandao ya Simu", "Bank & Mobile Accounts"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (summary.accounts.isEmpty()) {
                            if (listenerEnabled) {
                                tr(language, "Utambuzi Hai · Inasubiri taarifa ya Benki/Mtandao", "Live ON · Waiting for Bank/Mobile alert")
                            } else {
                                tr(language, "Gusa kuchanganua SMS au kuwasha utambuzi wa salio", "Tap to scan SMS or enable live balance detection")
                            }
                        } else {
                            tr(
                                language,
                                "Benki: ${if (masked) "••••" else FormatUtils.formatCompactMoney(summary.bankTotal, currency)} · Mitandao: ${if (masked) "••••" else FormatUtils.formatCompactMoney(summary.mobileMoneyTotal, currency)}",
                                "Banks: ${if (masked) "••••" else FormatUtils.formatCompactMoney(summary.bankTotal, currency)} · Mobile: ${if (masked) "••••" else FormatUtils.formatCompactMoney(summary.mobileMoneyTotal, currency)}"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (summary.accounts.isNotEmpty()) {
                Text(
                    text = if (masked) "••••••" else FormatUtils.formatCompactMoney(summary.combinedTotal, currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.income,
                    maxLines = 1
                )
            } else {
                StatusPill(
                    text = if (listenerEnabled) tr(language, "Hai", "Live") else tr(language, "Washa", "Setup"),
                    containerColor = if (listenerEnabled) colors.incomeSoft else colors.subtleSurface,
                    contentColor = if (listenerEnabled) colors.income else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanAccountAlertSheet(
    initialText: String = "",
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSaveAlerts: (rawText: String, alsoSyncWallet: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalMengiColors.current
    var rawText by remember(initialText) { mutableStateOf(initialText) }
    var alsoSyncWallet by remember { mutableStateOf(true) }

    val liveMatches = remember(rawText) {
        AccountAlertParser.parseBatch(rawText)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        dragHandle = { ReUiSheetDragHandle() },
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = tr(language, "Changanua SMS ya Benki / Mtandao", "Scan Bank / Mobile Money SMS"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    language,
                    "Bandika (Paste) SMS moja au nyingi kutoka M-Pesa, Mixx/Tigo Pesa, Airtel Money, HaloPesa, CRDB, NMB, NBC, Absa au benki yoyote — mfumo utatambua salio halisi moja kwa moja.",
                    "Paste one or multiple SMS alerts from M-Pesa, Mixx/Tigo Pesa, Airtel Money, HaloPesa, CRDB, NMB, NBC, Absa or any bank — balances are extracted automatically."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                label = {
                    Text(tr(language, "Bandika SMS ya Benki au Mtandao hapa", "Paste Bank or Mobile Money SMS here"))
                },
                placeholder = {
                    Text(
                        tr(
                            language,
                            "Mfano: M-Pesa: Umepokea Tsh 50,000... Salio lako jipya la M-Pesa ni Tsh 450,200.00",
                            "Example: CRDB Bank A/C 0152****8912 Available Balance: TZS 1,250,000.00"
                        )
                    )
                },
                minLines = 4,
                maxLines = 8,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scan_alert_sms_input")
            )

            if (liveMatches.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.incomeSoft,
                    border = BorderStroke(1.dp, colors.income.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr(
                                language,
                                "Akaunti zilizotambuliwa (${liveMatches.size}):",
                                "Recognized accounts (${liveMatches.size}):"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.income
                        )
                        liveMatches.forEachIndexed { idx, match ->
                            if (idx > 0) {
                                HorizontalDivider(color = colors.income.copy(alpha = 0.2f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(match.provider.displayName)
                                            if (match.accountHint.isNotBlank()) {
                                                append(" · ")
                                                append(match.accountHint)
                                            }
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = match.provider.kind.label(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = FormatUtils.formatMoney(match.balance, currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.income
                                )
                            }
                        }
                    }
                }
            } else if (rawText.trim().length > 10) {
                Text(
                    text = tr(
                        language,
                        "Hakuna salio lililotambuliwa bado. Hakikisha ujumbe una jina la Benki/Mtandao na neno 'Salio' au 'Balance'.",
                        "No balance detected yet. Make sure the message includes the Bank/Network name and 'Salio' or 'Balance'."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.expense
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "Sawazisha salio na Wallet mara moja", "Sync balance to Wallet immediately"),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = alsoSyncWallet,
                    onCheckedChange = { alsoSyncWallet = it },
                    modifier = Modifier.testTag("scan_alert_sync_switch")
                )
            }

            Button(
                onClick = { onSaveAlerts(rawText, alsoSyncWallet) },
                enabled = liveMatches.isNotEmpty(),
                shape = ReUiButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("scan_alert_save_btn")
            ) {
                Text(
                    text = if (liveMatches.isNotEmpty()) {
                        tr(language, "Hifadhi Salio (${liveMatches.size})", "Save Balances (${liveMatches.size})")
                    } else {
                        tr(language, "Hifadhi Salio", "Save Balance")
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualAccountBalanceSheet(
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (
        providerKey: String,
        displayName: String,
        kind: DetectedAccountKind,
        walletChannel: String,
        balance: Double,
        accountHint: String,
        alsoSyncWallet: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalMengiColors.current
    var kindTab by remember { mutableIntStateOf(0) } // 0 = Bank, 1 = Mobile Money
    val bankProviders = remember {
        AccountAlertParser.supportedProviders.filter { it.kind == DetectedAccountKind.BANK }
    }
    val mobileProviders = remember {
        AccountAlertParser.supportedProviders.filter { it.kind == DetectedAccountKind.MOBILE_MONEY }
    }
    val activeProviders = if (kindTab == 0) bankProviders else mobileProviders
    var selectedProviderKey by remember(kindTab) {
        mutableStateOf(activeProviders.first().providerKey)
    }
    val selectedProvider = activeProviders.firstOrNull { it.providerKey == selectedProviderKey }
        ?: activeProviders.first()

    var balanceText by remember { mutableStateOf("") }
    var accountHint by remember { mutableStateOf("") }
    var alsoSyncWallet by remember { mutableStateOf(true) }

    val parsedBalance = balanceText.replace(",", "").trim().toDoubleOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        dragHandle = { ReUiSheetDragHandle() },
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = tr(language, "Weka Salio la Benki / Mtandao", "Set Bank / Mobile Balance"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OneUiSegmentedTabs(
                options = listOf(
                    tr(language, "Benki", "Banks"),
                    tr(language, "Mitandao ya Simu", "Mobile Money")
                ),
                selectedIndex = kindTab,
                onSelect = { kindTab = it },
                testTags = listOf("manual_account_tab_bank", "manual_account_tab_mobile")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeProviders.forEach { spec ->
                    val isSelected = spec.providerKey == selectedProvider.providerKey
                    Surface(
                        onClick = { selectedProviderKey = spec.providerKey },
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else colors.cardBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manual_provider_${spec.providerKey}")
                    ) {
                        Text(
                            text = spec.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            if (selectedProvider.ussdHint.isNotBlank()) {
                Text(
                    text = tr(
                        language,
                        "Kidokezo cha kuangalia salio (${selectedProvider.displayName}): ${selectedProvider.ussdHint}",
                        "Quick balance check USSD (${selectedProvider.displayName}): ${selectedProvider.ussdHint}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = balanceText,
                onValueChange = { balanceText = it },
                label = {
                    Text(tr(language, "Salio lililopo ($currency)", "Current balance ($currency)"))
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_account_balance_input")
            )

            OutlinedTextField(
                value = accountHint,
                onValueChange = { accountHint = it.take(16) },
                label = {
                    Text(tr(language, "Namba fupi ya akaunti / simu (hiari)", "Last 4 digits / phone hint (optional)"))
                },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_account_hint_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "Sawazisha salio na Wallet mara moja", "Sync balance to Wallet immediately"),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = alsoSyncWallet,
                    onCheckedChange = { alsoSyncWallet = it }
                )
            }

            Button(
                onClick = {
                    val amt = parsedBalance ?: return@Button
                    onSave(
                        selectedProvider.providerKey,
                        selectedProvider.displayName,
                        selectedProvider.kind,
                        selectedProvider.walletChannel,
                        amt,
                        accountHint.trim(),
                        alsoSyncWallet
                    )
                },
                enabled = parsedBalance != null && parsedBalance >= 0.0,
                shape = ReUiButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("manual_account_save_btn")
            ) {
                Text(
                    text = tr(language, "Hifadhi Salio la Akaunti", "Save Account Balance"),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
