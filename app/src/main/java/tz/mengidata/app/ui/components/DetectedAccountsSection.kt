package tz.mengidata.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onDeleteAccount: (accountId: String) -> Unit,
    pendingAlerts: List<DetectedAccountBalance> = emptyList(),
    onApprovePendingAlert: (alertId: String, syncToWallet: Boolean) -> Unit = { _, _ -> },
    onDismissPendingAlert: (alertId: String) -> Unit = {}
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
                            text = tr(language, "Benki & Mitandao", "Banks & Mobile"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (summary.accounts.isNotEmpty()) {
                                val amt = if (masked) "••••••" else FormatUtils.formatMoney(summary.combinedTotal, currency)
                                "$amt · ${tr(language, "Akaunti za Simu & Benki (bila Cash)", "Mobile & Bank only (excl. Cash)")}"
                            } else {
                                tr(language, "Akaunti za Simu & Benki (bila Cash)", "Mobile & Bank only (excl. Cash)")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = if (summary.accounts.isNotEmpty()) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (summary.accounts.isNotEmpty()) colors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val listenerInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onOpenListenerSettings,
                    interactionSource = listenerInteraction,
                    shape = CircleShape,
                    color = if (listenerEnabled) colors.incomeSoft else colors.subtleSurface,
                    border = BorderStroke(
                        1.dp,
                        if (listenerEnabled) colors.income.copy(alpha = 0.4f) else colors.cardBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .luxuryPressScale(listenerInteraction, pressedScale = 0.94f)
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
                val bannerInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onOpenListenerSettings,
                    interactionSource = bannerInteraction,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .luxuryPressScale(bannerInteraction, pressedScale = 0.975f)
                        .luxurySpecularTopEdge(cornerRadius = 14.dp, highlightAlpha = if (colors.isDark) 0.10f else 0.35f)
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
                        Text(
                            text = tr(
                                language,
                                "Washa Utambuzi Otomatiki",
                                "Enable Live Detection"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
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

            // Pending Arrival Approval Queue (requires explicit user confirmation before any amount enters)
            if (pendingAlerts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.warningSoft,
                    border = BorderStroke(1.2.dp, colors.warning.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_incoming_alerts_queue")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PulsingStatusDot(color = colors.warning, size = 8.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(
                                        language,
                                        "Kitu Kipya Kimeingia (${pendingAlerts.size})",
                                        "New Arrival Waiting (${pendingAlerts.size})"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.warning
                                )
                                Text(
                                    text = tr(
                                        language,
                                        "Haijaongezwa kwenye mfumo auto. Thibitisha au puuza.",
                                        "Not auto-added to your system. Approve or dismiss."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        pendingAlerts.forEach { pending ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pending_alert_card_${pending.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = buildString {
                                                append(pending.displayName)
                                                if (pending.accountHint.isNotBlank()) {
                                                    append(" · ")
                                                    append(pending.accountHint)
                                                }
                                                if (pending.lastReference.isNotBlank()) {
                                                    append(" · ")
                                                    append(pending.lastReference)
                                                }
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        SmsBreakdownChipsRow(
                                            inflow = pending.lastInflowAmount,
                                            outflow = pending.lastOutflowAmount,
                                            fee = pending.lastFeeAmount,
                                            balance = pending.balance,
                                            hasExplicitBalance = pending.hasExplicitBalance,
                                            counterparty = pending.lastCounterparty,
                                            currency = pending.currency.ifBlank { currency },
                                            language = language,
                                            masked = masked
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onApprovePendingAlert(pending.id, true) },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("approve_pending_alert_${pending.id}")
                                        ) {
                                            Text(
                                                text = tr(language, "Thibitisha & Ongeza", "Approve & Add"),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onDismissPendingAlert(pending.id) },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("dismiss_pending_alert_${pending.id}")
                                        ) {
                                            Text(
                                                text = tr(language, "Puuza", "Dismiss"),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Notify-First Protection Banner (Zero Silent Auto-Add Guarantee)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.incomeSoft,
                border = BorderStroke(1.dp, colors.income.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detected_accounts_auto_sync_switch")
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
                        tint = colors.income,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                language,
                                "Ulinzi: Arifa Kwanza (Hakuna Auto-Add)",
                                "Protected: Notify First (No Auto-Add)"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.income
                        )
                        Text(
                            text = tr(
                                language,
                                "Kiasi kipya kikiingia utapewa notification ukitaka ukiongeze mwenyewe.",
                                "New arrivals trigger a notification first — nothing adds automatically."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            @Suppress("UNUSED_VARIABLE")
            val _compatAutoSync = autoSyncEnabled to onToggleAutoSync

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
                        text = tr(language, "Sawazisha Zote", "Sync All"),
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
        modifier = modifier.luxurySpecularTopEdge(
            cornerRadius = 14.dp,
            highlightAlpha = if (colors.isDark) 0.10f else 0.35f
        )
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
            if (masked) {
                Text(
                    text = "••••••",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                AnimatedMoneyText(
                    amount = amount,
                    currency = currency,
                    compact = true,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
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
            .luxurySpecularTopEdge(cornerRadius = 14.dp, highlightAlpha = if (colors.isDark) 0.09f else 0.32f)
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
                val lastMovementSummary = buildList {
                    if (account.lastInflowAmount > 0.005) {
                        add("${tr(language, "Ingia", "In")} +${if (masked) "•••" else FormatUtils.formatCompactMoney(account.lastInflowAmount, currency)}")
                    }
                    if (account.lastOutflowAmount > 0.005) {
                        add("${tr(language, "Tumia", "Out")} -${if (masked) "•••" else FormatUtils.formatCompactMoney(account.lastOutflowAmount, currency)}")
                    }
                    if (account.lastFeeAmount > 0.005) {
                        add("${tr(language, "Kata", "Fee")} -${if (masked) "•••" else FormatUtils.formatCompactMoney(account.lastFeeAmount, currency)}")
                    }
                }.joinToString(" · ")
                if (lastMovementSummary.isNotBlank()) {
                    Text(
                        text = lastMovementSummary,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = if (account.lastInflowAmount > 0.005 && account.lastOutflowAmount <= 0.005) colors.income else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (masked) "••••••" else FormatUtils.formatMoney(account.balance, currency),
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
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
    onOpenWallet: () -> Unit,
    pendingAlertsCount: Int = 0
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
                        .background(if (pendingAlertsCount > 0) colors.warningSoft else colors.incomeSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (pendingAlertsCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = if (pendingAlertsCount > 0) colors.warning else colors.income,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr(language, "Benki & Simu", "Banks & Mobile"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pendingAlertsCount > 0) {
                            tr(
                                language,
                                "Kitu kipya ($pendingAlertsCount) kinasubiri ruhusa yako",
                                "$pendingAlertsCount new arrival(s) awaiting approval"
                            )
                        } else if (summary.accounts.isEmpty()) {
                            if (listenerEnabled) {
                                tr(language, "Utambuzi Hai (Arifa Kwanza)", "Live ON (Notify First)")
                            } else {
                                tr(language, "Changanua SMS / Washa", "Scan SMS / Setup")
                            }
                        } else {
                            tr(
                                language,
                                "Benki: ${if (masked) "••••" else FormatUtils.formatCompactMoney(summary.bankTotal, currency)} · Simu: ${if (masked) "••••" else FormatUtils.formatCompactMoney(summary.mobileMoneyTotal, currency)}",
                                "Banks: ${if (masked) "••••" else FormatUtils.formatCompactMoney(summary.bankTotal, currency)} · Mobile: ${if (masked) "••••" else FormatUtils.formatCompactMoney(summary.mobileMoneyTotal, currency)}"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pendingAlertsCount > 0) colors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (pendingAlertsCount > 0) {
                StatusPill(
                    text = tr(language, "Kipya · $pendingAlertsCount", "New · $pendingAlertsCount"),
                    containerColor = colors.warningSoft,
                    contentColor = colors.warning
                )
            } else if (summary.accounts.isNotEmpty()) {
                Text(
                    text = if (masked) "••••••" else FormatUtils.formatCompactMoney(summary.combinedTotal, currency),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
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
        AccountAlertParser.parseTransactionBatch(rawText)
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
                text = tr(language, "Changanua SMS", "Scan SMS"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                label = {
                    Text(tr(language, "Bandika SMS", "Paste SMS"))
                },
                placeholder = {
                    Text("M-Pesa, Mixx, Airtel, CRDB, NMB...")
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
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.income.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr(
                                language,
                                "Miamala & Salio Zilizotambuliwa (${liveMatches.size})",
                                "Detected Alerts (${liveMatches.size})"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.income
                        )
                        liveMatches.forEachIndexed { idx, match ->
                            if (idx > 0) {
                                HorizontalDivider(color = colors.cardBorder)
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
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
                                            text = buildString {
                                                append(match.provider.kind.label(language))
                                                if (match.reference.isNotBlank()) {
                                                    append(" · Ref: ")
                                                    append(match.reference)
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (match.hasExplicitBalance) {
                                        Text(
                                            text = FormatUtils.formatMoney(match.balance, match.currency.ifBlank { currency }),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colors.income
                                        )
                                    }
                                }
                                SmsBreakdownChipsRow(
                                    inflow = match.inflowAmount,
                                    outflow = match.outflowAmount,
                                    fee = match.feeAmount,
                                    balance = match.balance,
                                    hasExplicitBalance = match.hasExplicitBalance,
                                    counterparty = match.counterparty,
                                    currency = match.currency.ifBlank { currency },
                                    language = language,
                                    masked = false
                                )
                            }
                        }
                    }
                }
            } else if (rawText.trim().length > 10) {
                Text(
                    text = tr(
                        language,
                        "Hakuna salio au muamala wa benki/simu uliotambuliwa",
                        "No bank or mobile money balance or transaction found"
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(language, "Sawazisha na Wallet", "Sync to Wallet"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr(
                            language,
                            "Ingiza pesa iliyoingia, iliyotumiwa, makato na salio lililopo.",
                            "Records money in, spent, fees deducted, and updates balance."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                        tr(language, "Hifadhi (${liveMatches.size})", "Save (${liveMatches.size})")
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
    var alsoSyncWallet by remember { mutableStateOf(false) }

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
                text = tr(language, "Weka Akaunti", "Add Account"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OneUiSegmentedTabs(
                options = listOf(
                    tr(language, "Benki", "Banks"),
                    tr(language, "Mitandao", "Mobile")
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
                    text = "USSD: ${selectedProvider.ussdHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = balanceText,
                onValueChange = { balanceText = it },
                label = {
                    Text(tr(language, "Salio ($currency)", "Balance ($currency)"))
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
                    Text(tr(language, "Namba fupi (hiari)", "Account hint (optional)"))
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
                    text = tr(language, "Sawazisha na Wallet", "Sync to Wallet"),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmsBreakdownChipsRow(
    inflow: Double,
    outflow: Double,
    fee: Double,
    balance: Double,
    hasExplicitBalance: Boolean,
    counterparty: String,
    currency: String,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (inflow > 0.005) {
            SmsPill(
                text = "${tr(language, "Imeingia", "Money In")}: +${if (masked) "••••" else FormatUtils.formatCompactMoney(inflow, currency)}",
                containerColor = colors.incomeSoft,
                contentColor = colors.income
            )
        }
        if (outflow > 0.005) {
            SmsPill(
                text = "${tr(language, "Imetumiwa", "Spent")}: -${if (masked) "••••" else FormatUtils.formatCompactMoney(outflow, currency)}",
                containerColor = colors.expenseSoft,
                contentColor = colors.expense
            )
        }
        if (fee > 0.005) {
            SmsPill(
                text = "${tr(language, "Imekatwa", "Fee")}: -${if (masked) "••••" else FormatUtils.formatCompactMoney(fee, currency)}",
                containerColor = colors.warningSoft,
                contentColor = colors.warning
            )
        }
        if (hasExplicitBalance) {
            SmsPill(
                text = "${tr(language, "Salio lililopo", "Balance")}: ${if (masked) "••••••" else FormatUtils.formatMoney(balance, currency)}",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            SmsPill(
                text = tr(language, "Salio halikutajwa", "No balance in SMS"),
                containerColor = colors.subtleSurface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (counterparty.isNotBlank()) {
            SmsPill(
                text = counterparty,
                containerColor = colors.subtleSurface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SmsPill(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.22f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

