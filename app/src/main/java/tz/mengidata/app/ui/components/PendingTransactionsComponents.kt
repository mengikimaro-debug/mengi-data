package tz.mengidata.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Matte Android 17 summary card for Pending Transactions inside the Ledger bar,
 * showing remaining balances and partial/full payment counts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PendingTransactionsSummaryCard(
    pendingItems: List<PendingTransactionEntity>,
    currency: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val pendingInItems = remember(pendingItems) { pendingItems.filter { it.isIncome } }
    val pendingOutItems = remember(pendingItems) { pendingItems.filter { !it.isIncome } }
    val pendingInCount = remember(pendingInItems) { pendingInItems.count { !it.isFullyPaid } }
    val pendingInTotal = remember(pendingInItems) { pendingInItems.sumOf { kotlin.math.max(it.amount, 0.0) } }
    val pendingInRemaining = remember(pendingInItems) { pendingInItems.filter { !it.isFullyPaid }.sumOf { it.remainingAmount } }
    val pendingInReceived = remember(pendingInItems) { pendingInItems.sumOf { it.effectivePaidAmount } }
    val pendingOutCount = remember(pendingOutItems) { pendingOutItems.count { !it.isFullyPaid } }
    val pendingOutTotal = remember(pendingOutItems) { pendingOutItems.sumOf { kotlin.math.max(it.amount, 0.0) } }
    val pendingOutRemaining = remember(pendingOutItems) { pendingOutItems.filter { !it.isFullyPaid }.sumOf { it.remainingAmount } }
    val pendingOutPaid = remember(pendingOutItems) { pendingOutItems.sumOf { it.effectivePaidAmount } }

    val totalAlreadySynced = pendingInReceived + pendingOutPaid
    val overdueCount = remember(pendingItems) { pendingItems.count { it.isOverdue } }
    val partialCount = remember(pendingItems) { pendingItems.count { it.isPartiallyPaid } }
    val fullPaidCount = remember(pendingItems) { pendingItems.count { it.isFullyPaid } }
    val inRatio = if (pendingInTotal > 0.005) (pendingInReceived / pendingInTotal).toFloat().coerceIn(0f, 1f) else 0f

    MengiCard(
        modifier = modifier.testTag("pending_txns_summary_card"),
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
                    tint = colors.warning,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = tr(language, "Muhtasari wa Miamala Inayosubiri", "Pending Transactions Summary"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            StatusPill(
                text = if (overdueCount > 0) {
                    tr(language, "$overdueCount zimechelewa", "$overdueCount overdue")
                } else {
                    tr(language, "${pendingInCount + pendingOutCount} bado", "${pendingInCount + pendingOutCount} open")
                },
                containerColor = if (overdueCount > 0) colors.expenseSoft else colors.warningSoft,
                contentColor = if (overdueCount > 0) colors.expense else colors.warning
            )
        }

        Spacer(Modifier.height(12.dp))

        // Section 1: Spacious Full-Width Pending Incoming Card (Recognized as Income / Mapato)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.incomeSoft,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pending_summary_incoming_tile")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = tr(language, "Inayosubiri Kuingia · MAPATO", "Pending Incoming · INCOME"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.income
                        )
                    }
                    StatusPill(
                        text = tr(language, "$pendingInCount wazi", "$pendingInCount open"),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = colors.income
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Bado Kuingia", "Remaining In"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatMoney(pendingInRemaining, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.warning
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = tr(language, "✓ Imeshaingia (Mapato)", "✓ Received (Income)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatMoney(pendingInReceived, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.income
                        )
                    }
                }

                if (pendingInTotal > 0.005) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                    ) {
                        if (inRatio > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(inRatio)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(colors.income)
                            )
                        }
                    }
                    Text(
                        text = tr(
                            language,
                            "Jumla Tarajiwa: ${FormatUtils.formatMoney(pendingInTotal, currency)} (${(inRatio * 100).toInt()}% imeingia kwenye Mapato)",
                            "Expected Total: ${FormatUtils.formatMoney(pendingInTotal, currency)} (${(inRatio * 100).toInt()}% synced to Income)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.income
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Section 2: Spacious Full-Width Pending Outgoing Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.expenseSoft,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pending_summary_outgoing_tile")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = colors.expense,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = tr(language, "Inayosubiri Kulipa · MATUMIZI", "Pending Outgoing · EXPENSE"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.expense
                        )
                    }
                    StatusPill(
                        text = tr(language, "$pendingOutCount wazi", "$pendingOutCount open"),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = colors.expense
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Bado Kulipa", "Remaining Out"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatMoney(pendingOutRemaining, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.expense
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = tr(language, "✓ Umelipa Tayari", "✓ Paid So Far"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatMoney(pendingOutPaid, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (pendingOutTotal > 0.005) {
                    Text(
                        text = tr(
                            language,
                            "Jumla ya Ahadi ya Kulipa: ${FormatUtils.formatMoney(pendingOutTotal, currency)}",
                            "Total Outgoing Commitment: ${FormatUtils.formatMoney(pendingOutTotal, currency)}"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (partialCount > 0 || fullPaidCount > 0 || totalAlreadySynced > 0.005) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (totalAlreadySynced > 0.005) {
                    StatusPill(
                        text = tr(
                            language,
                            "Auto-Sync: ${FormatUtils.formatMoney(totalAlreadySynced, currency)}",
                            "Auto-Synced: ${FormatUtils.formatMoney(totalAlreadySynced, currency)}"
                        ),
                        containerColor = colors.incomeSoft,
                        contentColor = colors.income
                    )
                }
                if (partialCount > 0) {
                    StatusPill(
                        text = tr(language, "$partialCount Malipo Nusu", "$partialCount Partial"),
                        containerColor = colors.warningSoft,
                        contentColor = colors.warning
                    )
                }
                if (fullPaidCount > 0) {
                    StatusPill(
                        text = tr(language, "$fullPaidCount Kamili Chote", "$fullPaidCount Completed"),
                        containerColor = colors.incomeSoft,
                        contentColor = colors.income
                    )
                }
            }
        }
    }
}

private fun pendingInitials(item: PendingTransactionEntity): String {
    val source = item.party.trim().ifBlank { item.description.trim() }
    if (source.isBlank()) return "ML"
    val parts = source.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 && parts[0].length >= 2 -> parts[0].substring(0, 2).uppercase()
        else -> parts[0].first().uppercaseChar().toString()
    }
}

/**
 * Conversation-style inbox list for Pending Payments inside the Ledger bar.
 * Displays compact, scannable threads (initials avatar + status dot, name/title,
 * 1-line details preview, date & amount). Tapping any row opens the compact popup view.
 */
@Composable
fun PendingConversationListCard(
    items: List<PendingTransactionEntity>,
    currency: String,
    language: AppLanguage,
    onSelectItem: (PendingTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    MengiCard(
        modifier = modifier.testTag("pending_conversation_list_card"),
        contentPadding = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, item ->
                PendingConversationListRow(
                    item = item,
                    currency = currency,
                    language = language,
                    onClick = { onSelectItem(item) }
                )
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        color = colors.cardBorder,
                        thickness = 0.8.dp,
                        modifier = Modifier.padding(start = 74.dp, end = 14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PendingConversationListRow(
    item: PendingTransactionEntity,
    currency: String,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val colors = LocalMengiColors.current
    val initials = remember(item.party, item.description) { pendingInitials(item) }

    val statusBg = when {
        item.isFullyPaid -> colors.incomeSoft
        item.isPartiallyPaid -> colors.warningSoft
        else -> colors.expenseSoft
    }
    val statusFg = when {
        item.isFullyPaid -> colors.income
        item.isPartiallyPaid -> colors.warning
        else -> colors.expense
    }
    val statusLabel = when {
        item.isFullyPaid -> if (item.isIncome) tr(language, "Amelipa Chote", "Received Full") else tr(language, "Nimelipa Chote", "Paid Full")
        item.isPartiallyPaid -> if (item.isIncome) tr(language, "Nimelipwa Nusu", "Paid Partial") else tr(language, "Nimelipa Nusu", "Paid Partial")
        else -> if (item.isIncome) tr(language, "Hajanilipa", "Unpaid") else tr(language, "Sijalipa", "Unpaid")
    }

    val primaryTitle = item.party.trim().ifBlank { item.description.trim() }
    val previewLine = buildList {
        if (item.party.isNotBlank() && item.description.isNotBlank()) {
            add(item.description.trim())
        }
        if (item.details.isNotBlank()) {
            add(item.details.trim())
        }
        if (item.location.isNotBlank()) {
            add(item.location.trim())
        }
        if (isEmpty() && item.phoneNumber.isNotBlank()) {
            add(item.phoneNumber.trim())
        }
        if (isEmpty()) {
            add(FormatUtils.localizedCategory(item.category, language))
        }
    }.joinToString(" · ")

    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .testTag("pending_txn_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar with live payment-status dot
            Box(modifier = Modifier.padding(top = 2.dp).size(48.dp)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(statusBg)
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusFg,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(statusFg)
                        .align(Alignment.BottomEnd)
                )
            }

            // Roomy multi-line content with zero badge truncation
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = primaryTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2
                        )
                        if (previewLine.isNotBlank()) {
                            Text(
                                text = previewLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = (if (item.isIncome) "+" else "-") + FormatUtils.formatMoney(item.amount, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (item.isIncome) colors.income else statusFg
                        )
                        Text(
                            text = FormatUtils.friendlyDateLabel(item.expectedDate, language),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (item.isOverdue) FontWeight.Bold else FontWeight.Medium,
                            color = if (item.isOverdue) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = if (item.isIncome) {
                            tr(language, "Mapato · Kuingia", "Income · In")
                        } else {
                            tr(language, "Matumizi · Kulipa", "Expense · Out")
                        },
                        containerColor = if (item.isIncome) colors.incomeSoft else colors.subtleSurface,
                        contentColor = if (item.isIncome) colors.income else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.category.isNotBlank()) {
                        StatusPill(
                            text = FormatUtils.localizedCategory(item.category, language),
                            containerColor = colors.subtleSurface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = statusLabel,
                        containerColor = statusBg,
                        contentColor = statusFg
                    )
                    if (item.effectivePaidAmount > 0.005) {
                        StatusPill(
                            text = if (item.isIncome) {
                                tr(
                                    language,
                                    "✓ Nimepokea ${FormatUtils.formatMoney(item.effectivePaidAmount, currency)}",
                                    "✓ Received ${FormatUtils.formatMoney(item.effectivePaidAmount, currency)}"
                                )
                            } else {
                                tr(
                                    language,
                                    "✓ Nimelipa ${FormatUtils.formatMoney(item.effectivePaidAmount, currency)}",
                                    "✓ Paid ${FormatUtils.formatMoney(item.effectivePaidAmount, currency)}"
                                )
                            },
                            containerColor = colors.incomeSoft,
                            contentColor = colors.income
                        )
                    }
                    if (!item.isFullyPaid) {
                        val leftWord = if (item.isIncome) {
                            tr(language, "Bado Kuingia", "Remaining In")
                        } else {
                            tr(language, "Bado Kulipa", "Remaining Out")
                        }
                        StatusPill(
                            text = "$leftWord ${FormatUtils.formatMoney(item.remainingAmount, currency)}",
                            containerColor = if (item.isIncome) colors.warningSoft else colors.expenseSoft,
                            contentColor = if (item.isIncome) colors.warning else colors.expense
                        )
                    }
                    if (item.isOverdue) {
                        StatusPill(
                            text = tr(language, "Imechelewa", "Overdue"),
                            containerColor = colors.expenseSoft,
                            contentColor = colors.expense
                        )
                    }
                }

                if (item.isPartiallyPaid) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(item.paymentProgressRatio)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(if (item.isIncome) colors.income else colors.warning)
                            )
                        }
                        Text(
                            text = "${(item.paymentProgressRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact small-size Popup View showing complete details and quick actions when the user
 * taps a pending payment from the conversation list.
 */
@Composable
fun PendingTransactionDetailPopup(
    item: PendingTransactionEntity,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onRecordPayment: () -> Unit,
    onCompleteToLedger: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalMengiColors.current
    val initials = remember(item.party, item.description) { pendingInitials(item) }

    val statusBg = when {
        item.isFullyPaid -> colors.incomeSoft
        item.isPartiallyPaid -> colors.warningSoft
        else -> colors.expenseSoft
    }
    val statusFg = when {
        item.isFullyPaid -> colors.income
        item.isPartiallyPaid -> colors.warning
        else -> colors.expense
    }
    val statusLabel = when {
        item.isFullyPaid -> if (item.isIncome) tr(language, "Amelipa Kiasi Chote", "Received in Full") else tr(language, "Nimelipa Kiasi Chote", "Paid in Full")
        item.isPartiallyPaid -> if (item.isIncome) tr(language, "Nimelipwa Nusu", "Paid Partial") else tr(language, "Nimelipa Nusu", "Paid Partial")
        else -> if (item.isIncome) tr(language, "Hajanilipa Bado", "Unpaid") else tr(language, "Sijalipa Bado", "Unpaid")
    }
    val hasContactInfo = item.party.isNotBlank() || item.phoneNumber.isNotBlank() || item.location.isNotBlank()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 348.dp)
                .testTag("pending_detail_popup_${item.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Avatar + Name/Title + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(statusBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusFg
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = item.party.ifBlank { item.description },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.party.isNotBlank()) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("close_pending_popup_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Compact Status & Payment Breakdown Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_txn_payment_status_${item.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = statusLabel,
                                containerColor = statusBg,
                                contentColor = statusFg
                            )
                            StatusPill(
                                text = FormatUtils.friendlyDateLabel(item.expectedDate, language),
                                containerColor = if (item.isOverdue) colors.expenseSoft else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (item.isOverdue) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(language, "Jumla", "Total"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatCompactMoney(item.amount, currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (item.isIncome) tr(language, "Nimelipwa", "Received") else tr(language, "Nimelipa", "Paid"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.income
                                )
                                Text(
                                    text = FormatUtils.formatCompactMoney(item.effectivePaidAmount, currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.income,
                                    maxLines = 1
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = tr(language, "Bado", "Left"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isFullyPaid) colors.income else colors.expense
                                )
                                Text(
                                    text = if (item.isFullyPaid) {
                                        tr(language, "0 (Chote)", "0 (Full)")
                                    } else {
                                        FormatUtils.formatCompactMoney(item.remainingAmount, currency)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (item.isFullyPaid) colors.income else colors.expense,
                                    maxLines = 1
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            if (item.paymentProgressRatio > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(item.paymentProgressRatio)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(if (item.isFullyPaid) colors.income else colors.warning)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (item.isIncome) {
                                    tr(language, "Mapato · Nalipwa", "Income · Receiving")
                                } else {
                                    tr(language, "Matumizi · Nalipa", "Expense · Paying")
                                },
                                containerColor = if (item.isIncome) colors.incomeSoft else colors.expenseSoft,
                                contentColor = if (item.isIncome) colors.income else colors.expense
                            )
                            if (item.effectivePaidAmount > 0.005) {
                                StatusPill(
                                    text = tr(language, "✓ Imetambuliwa", "✓ Auto-Synced"),
                                    containerColor = colors.incomeSoft,
                                    contentColor = colors.income
                                )
                            }
                        }
                    }
                }

                // Contact & Details Card (Jina, Simu, Eneo, Maelezo)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_txn_details_${item.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasContactInfo) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.phoneNumber.isNotBlank()) {
                                    Surface(
                                        onClick = {
                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${item.phoneNumber.trim()}"))
                                            runCatching { context.startActivity(dial) }
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.heightIn(min = 34.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Phone,
                                                contentDescription = tr(language, "Piga simu", "Call"),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = item.phoneNumber,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                if (item.location.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = tr(language, "Eneo", "Location"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = item.location,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (item.phoneNumber.isNotBlank() || item.location.isNotBlank()) {
                                HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Notes,
                                contentDescription = tr(language, "Maelezo", "Details"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(language, "Maelezo", "Details"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.details.ifBlank {
                                        tr(language, "Hakuna maelezo ya ziada.", "No extra details added.")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.details.isBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }

                        Text(
                            text = "${FormatUtils.localizedCategory(item.category, language)} · ${FormatUtils.localizedMethod(item.method, language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact Action Row 1: Partial/Full Payment + Post to Ledger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!item.isFullyPaid) {
                        OutlinedButton(
                            onClick = onRecordPayment,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("record_payment_pending_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = tr(language, "Ongeza Malipo", "Pay Part"),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onCompleteToLedger,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("complete_pending_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (item.isFullyPaid) {
                                tr(language, "Hamishia Ledger", "Move to Ledger")
                            } else {
                                tr(language, "Malizia Chote", "Finish Full")
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact Action Row 2: Edit + Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onEdit,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("edit_pending_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = tr(language, "Hariri", "Edit"),
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.expense.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.expense),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("delete_pending_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = tr(language, "Futa", "Delete"),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fast bottom sheet for recording a partial payment (Amelipa Nusu) or marking Paid in Full (Kalipa Chote)
 * directly from a pending transaction card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingPaymentUpdateSheet(
    item: PendingTransactionEntity,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onRecordPartialPayment: (Double) -> Unit,
    onMarkFullyPaid: () -> Unit
) {
    val colors = LocalMengiColors.current
    var addedPaymentText by rememberSaveable(item.id) { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val addedAmount = addedPaymentText.toDoubleOrNull() ?: 0.0
    val projectedPaid = (item.effectivePaidAmount + addedAmount).coerceAtMost(item.amount)
    val projectedRemaining = (item.amount - projectedPaid).coerceAtLeast(0.0)

    Dialog(
        onDismissRequest = {
            if (addedPaymentText.isBlank()) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = addedPaymentText.isBlank(),
            dismissOnClickOutside = addedPaymentText.isBlank(),
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 335.dp)
                .heightIn(max = 415.dp)
                .testTag("pending_payment_small_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "Rekodi Malipo", "Record Payment"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.party.isNotBlank() || item.phoneNumber.isNotBlank()) {
                                Text(
                                    text = listOf(item.party, item.phoneNumber, item.location)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr(language, "Jumla: ${FormatUtils.formatCompactMoney(item.amount, currency)}", "Total: ${FormatUtils.formatCompactMoney(item.amount, currency)}"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = tr(language, "Bado: ${FormatUtils.formatCompactMoney(item.remainingAmount, currency)}", "Rem: ${FormatUtils.formatCompactMoney(item.remainingAmount, currency)}"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.expense
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = addedPaymentText,
                        onValueChange = {
                            addedPaymentText = it.filter { c -> c.isDigit() || c == '.' }
                            errorText = null
                        },
                        label = {
                            Text(
                                if (item.isIncome) {
                                    tr(language, "Kiasi Nilicholipwa Sasa ($currency)", "Amount Received Now ($currency)")
                                } else {
                                    tr(language, "Kiasi Nilicholipa Sasa ($currency)", "Amount Paid Now ($currency)")
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        placeholder = {
                            Text(
                                "${(item.remainingAmount / 2.0).roundToLong()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_partial_payment_input")
                    )

                    if (item.remainingAmount > 0.01) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(0.25, "25%", "pending_quick_25"),
                                Triple(0.50, tr(language, "50% (Nusu)", "50% (Half)"), "pending_quick_50"),
                                Triple(0.75, "75%", "pending_quick_75")
                            ).forEach { (ratio, label, tag) ->
                                val quickVal = (item.remainingAmount * ratio).roundToLong().toDouble()
                                FilterChip(
                                    selected = addedAmount > 0.0 && kotlin.math.abs(addedAmount - quickVal) < 0.5,
                                    onClick = {
                                        addedPaymentText = FormatUtils.formatEditableAmount(quickVal, currency)
                                        errorText = null
                                    },
                                    shape = CircleShape,
                                    label = {
                                        Text(
                                            text = "$label · ${FormatUtils.formatCompactMoney(quickVal, currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag(tag)
                                )
                            }
                        }
                    }

                    if (addedAmount > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (projectedRemaining <= 0.005) colors.incomeSoft else colors.warningSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (projectedRemaining <= 0.005) {
                                    tr(language, "Kamili Kiasi Chote (Bado 0) · Auto-Sync", "Paid in Full (Rem 0) · Auto-Sync")
                                } else {
                                    tr(
                                        language,
                                        "Jumla: ${FormatUtils.formatCompactMoney(projectedPaid, currency)} • Bado ${FormatUtils.formatCompactMoney(projectedRemaining, currency)}",
                                        "Paid: ${FormatUtils.formatCompactMoney(projectedPaid, currency)} • Rem ${FormatUtils.formatCompactMoney(projectedRemaining, currency)}"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (projectedRemaining <= 0.005) colors.income else colors.warning,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            if (addedAmount <= 0.0) {
                                errorText = tr(language, "Weka kiasi kilicholipwa kwanza.", "Enter the amount paid first.")
                                return@Button
                            }
                            onRecordPartialPayment(addedAmount)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("confirm_partial_payment_btn")
                    ) {
                        Text(
                            tr(language, "Hifadhi & Sawazisha Kiasi", "Save & Auto-Sync Amount"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    FilledTonalButton(
                        onClick = onMarkFullyPaid,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("confirm_full_payment_btn")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(
                                language,
                                "Kamilisha Chote (${FormatUtils.formatCompactMoney(item.amount, currency)})",
                                "Mark Full (${FormatUtils.formatCompactMoney(item.amount, currency)})"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Small-Size Pop-View Dialog for adding or editing a Pending Transaction inside the Ledger bar,
 * including:
 * - Jina (Name), Namba ya Simu (Phone Number), Eneo (Location)
 * - Pop-List Category Selector (CompactCategoryPickerField)
 * - Payment Status: Hajalipa / Amelipa Nusu (+ Bado kiasi gani) / Kalipa Kiasi Chote
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PendingTransactionEditorSheet(
    initial: PendingTransactionEntity?,
    existingPending: List<PendingTransactionEntity> = emptyList(),
    knownParties: List<PartySummary>,
    categories: List<TransactionCategoryEntity> = emptyList(),
    currency: String,
    language: AppLanguage,
    onOpenCategoryManager: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (PendingTransactionEntity) -> Unit
) {
    val colors = LocalMengiColors.current
    val keyId = initial?.id ?: "new_pending_txn"
    var type by rememberSaveable(keyId) { mutableStateOf(initial?.type ?: "income") }
    var description by rememberSaveable(keyId) { mutableStateOf(initial?.description ?: "") }
    var details by rememberSaveable(keyId) { mutableStateOf(initial?.details ?: "") }
    var amountText by rememberSaveable(keyId, currency) {
        mutableStateOf(if (initial != null && initial.amount > 0) FormatUtils.formatEditableAmount(initial.amount, currency) else "")
    }
    var expectedDate by rememberSaveable(keyId) {
        mutableStateOf(initial?.expectedDate ?: FormatUtils.todayIso())
    }
    var party by rememberSaveable(keyId) { mutableStateOf(initial?.party ?: "") }
    var phoneNumber by rememberSaveable(keyId) { mutableStateOf(initial?.phoneNumber ?: "") }
    var location by rememberSaveable(keyId) { mutableStateOf(initial?.location ?: "") }

    // 0 = Hajalipa (Unpaid), 1 = Amelipa Nusu / Kiasi (Partial / Any), 2 = Kamili Chote (Full)
    var paymentMode by rememberSaveable(keyId) {
        mutableIntStateOf(
            when {
                initial == null -> 0
                initial.isFullyPaid -> 2
                initial.isPartiallyPaid -> 1
                else -> 0
            }
        )
    }
    var paidAmountText by rememberSaveable(keyId, currency) {
        mutableStateOf(
            if (initial != null && initial.effectivePaidAmount > 0.0) {
                FormatUtils.formatEditableAmount(initial.effectivePaidAmount, currency)
            } else {
                ""
            }
        )
    }

    val availableCats = remember(categories, type) {
        val dbMatching = categories.filter { it.type == type }
        val defaults = CategoryAnalyticsEngine.defaultCategories().filter { it.type == type }
        val seen = dbMatching.map { it.name.trim().lowercase(Locale.ROOT) }.toMutableSet()
        val combined = dbMatching.toMutableList()
        defaults.forEach { def ->
            val key = def.name.trim().lowercase(Locale.ROOT)
            if (key !in seen) {
                seen += key
                combined += def
            }
        }
        combined
    }
    var category by rememberSaveable(keyId) {
        val initType = initial?.type ?: "income"
        val cats = if (initType == "income") FormatUtils.incomeCategories else FormatUtils.expenseCategories
        mutableStateOf(initial?.category?.takeIf { it.isNotBlank() } ?: cats.first())
    }
    var method by rememberSaveable(keyId) {
        mutableStateOf(FormatUtils.normalizePaymentMethod(initial?.method ?: "M-Pesa"))
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedTotal = amountText.toDoubleOrNull() ?: 0.0
    val parsedPartialPaid = paidAmountText.toDoubleOrNull() ?: 0.0
    val computedPaid = when (paymentMode) {
        2 -> parsedTotal
        1 -> parsedPartialPaid.coerceIn(0.0, parsedTotal)
        else -> 0.0
    }
    val computedRemaining = (parsedTotal - computedPaid).coerceAtLeast(0.0)
    val hasUnsavedInput = description.isNotBlank() || details.isNotBlank() || amountText.isNotBlank() || party.isNotBlank() || phoneNumber.isNotBlank() || location.isNotBlank()

    val allCategoriesWithDefaults = remember(categories) {
        val defaults = CategoryAnalyticsEngine.defaultCategories()
        val seen = categories.map { it.name.trim().lowercase(Locale.ROOT) }.toMutableSet()
        val combined = categories.toMutableList()
        defaults.forEach { def ->
            val key = def.name.trim().lowercase(Locale.ROOT)
            if (key !in seen) {
                seen += key
                combined += def
            }
        }
        combined
    }
    val autoMatchedCategory = remember(description, allCategoriesWithDefaults, type) {
        if (description.isNotBlank()) {
            CategoryAnalyticsEngine.autoMatchCategoryForText(
                inputText = description,
                categories = allCategoriesWithDefaults,
                preferredType = type
            )
        } else {
            null
        }
    }
    val cleanPendingTitle = remember(description) {
        AutoAccountingEngine.stripSlashTag(description).trim().removePrefix("@").trim()
    }
    val pendingUniqueCheck = remember(cleanPendingTitle, existingPending, initial?.id) {
        UniqueIdentityGuard.checkPendingTitleAvailability(
            candidateTitle = cleanPendingTitle,
            existingPending = existingPending,
            editingPendingId = initial?.id
        )
    }

    Dialog(
        onDismissRequest = {
            if (!hasUnsavedInput) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !hasUnsavedInput,
            dismissOnClickOutside = !hasUnsavedInput,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 345.dp)
                .heightIn(max = 465.dp)
                .testTag("pending_editor_small_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Compact Small-Size Pop-View Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initial == null) {
                            tr(language, "Muamala Unaosubiri", "Pending Transaction")
                        } else {
                            tr(language, "Hariri Unaosubiri", "Edit Pending")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("close_pending_editor_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Scrollable Small Pop-View Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    OneUiSegmentedTabs(
                        options = listOf(
                            tr(language, "Kuingia (Income)", "Money In"),
                            tr(language, "Kulipa (Matumizi)", "Money Out")
                        ),
                        selectedIndex = if (type == "income") 0 else 1,
                        onSelect = { idx ->
                            val nextType = if (idx == 0) "income" else "expense"
                            if (type != nextType) {
                                type = nextType
                                val nextNames = categories
                                    .filter { it.type == nextType }
                                    .map { it.name }
                                    .ifEmpty {
                                        if (nextType == "income") FormatUtils.incomeCategories else FormatUtils.expenseCategories
                                    }
                                if (nextNames.none { it.equals(category, ignoreCase = true) }) {
                                    category = nextNames.first()
                                }
                            }
                        },
                        testTags = listOf("pending_type_income", "pending_type_expense")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { newVal ->
                            description = newVal
                            errorText = null
                            val slash = AutoAccountingEngine.parseSlashTag(newVal)
                            if (slash.hasSlashTag) {
                                when (slash.detectedBucket) {
                                    AutoBucket.MONEY_IN -> {
                                        type = "income"
                                        category = slash.suggestedCategory ?: FormatUtils.incomeCategories.first()
                                    }
                                    AutoBucket.HOUSEHOLD_BILL -> {
                                        type = "expense"
                                        category = AutoAccountingEngine.HOUSEHOLD_CATEGORY
                                    }
                                    AutoBucket.SAVINGS -> {
                                        type = "expense"
                                        category = "Akiba"
                                    }
                                    AutoBucket.BILL, AutoBucket.EXPENSE -> {
                                        type = "expense"
                                        slash.suggestedCategory?.let { category = it }
                                    }
                                    else -> Unit
                                }
                            } else if (newVal.isNotBlank()) {
                                val matched = CategoryAnalyticsEngine.autoMatchCategoryForText(
                                    inputText = newVal,
                                    categories = allCategoriesWithDefaults,
                                    preferredType = type
                                )
                                if (matched != null) {
                                    if (matched.category.type != type && matched.score >= 85) {
                                        type = matched.category.type
                                    }
                                    category = matched.category.name
                                }
                            }
                        },
                        label = { Text(tr(language, "Kichwa cha Muamala (@handle) *", "Unique Transaction Title (@handle) *"), style = MaterialTheme.typography.labelSmall) },
                        placeholder = {
                            Text(
                                if (type == "income") {
                                    tr(language, "Mf. Malipo ya oda / deni", "e.g. Client order / invoice")
                                } else {
                                    tr(language, "Mf. Malipo ya vifaa", "e.g. Stock order payment")
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        isError = false,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_title_input")
                    )

                    UniqueHandleStatusBar(
                        check = pendingUniqueCheck,
                        language = language,
                        entityTypeSw = "Muamala Unaosubiri",
                        entityTypeEn = "Pending Record",
                        autoResolveMode = true,
                        onSelectSuggestion = { suggested ->
                            description = suggested
                            errorText = null
                        },
                        testTag = "pending_unique_handle_status"
                    )

                    // Amount & Expected Date
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' }; errorText = null },
                            label = { Text(tr(language, "Kiasi ($currency) *", "Amount ($currency) *"), style = MaterialTheme.typography.labelSmall) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("pending_amount_input")
                        )
                        OutlinedTextField(
                            value = expectedDate,
                            onValueChange = { expectedDate = it },
                            label = { Text(tr(language, "Tarehe Tarajiwa", "Expected Date"), style = MaterialTheme.typography.labelSmall) },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("pending_date_input")
                        )
                    }

                    AutoCategoryMatchPill(
                        match = autoMatchedCategory,
                        language = language,
                        testTag = "pending_auto_cat_pill"
                    )

                    // Pop-List Category Selector placed prominently right below Amount & Date
                    CompactCategoryPickerField(
                        label = tr(language, "Kundi (${availableCats.size})", "Category (${availableCats.size})"),
                        categories = availableCats,
                        selectedCategoryName = category,
                        language = language,
                        onSelectCategory = { category = it },
                        onOpenCategoryManager = if (onOpenCategoryManager != null) {
                            { onOpenCategoryManager(type) }
                        } else {
                            null
                        },
                        newCategoryButtonTestTag = "pending_editor_new_category_chip",
                        popGridButtonTestTag = "pending_editor_category_pop_grid_btn"
                    )

                    OutlinedTextField(
                        value = party,
                        onValueChange = { party = it },
                        label = { Text(tr(language, "Jina la Mhusika / Mteja", "Full Name / Client"), style = MaterialTheme.typography.labelSmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_party_input")
                    )

                    RecognizedNameSuggestionsBar(
                        query = party,
                        knownParties = knownParties,
                        language = language,
                        onSelectParty = { selected -> party = selected.name }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = it },
                            label = { Text(tr(language, "Namba ya Simu", "Phone"), style = MaterialTheme.typography.labelSmall) },
                            placeholder = { Text("07XX...", style = MaterialTheme.typography.bodySmall) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pending_phone_input")
                        )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text(tr(language, "Eneo / Mahali", "Location"), style = MaterialTheme.typography.labelSmall) },
                            placeholder = { Text(tr(language, "Kariakoo", "Location"), style = MaterialTheme.typography.bodySmall) },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pending_location_input")
                        )
                    }

                    OneUiSegmentedTabs(
                        options = listOf(
                            if (type == "income") tr(language, "Hajanilipa", "Unpaid") else tr(language, "Sijalipa", "Unpaid"),
                            if (type == "income") tr(language, "Nusu", "Partial") else tr(language, "Nusu", "Partial"),
                            tr(language, "Kamili", "Full")
                        ),
                        selectedIndex = paymentMode,
                        onSelect = { idx ->
                            paymentMode = idx
                            errorText = null
                            if (idx == 0) {
                                paidAmountText = ""
                            } else if (idx == 2 && parsedTotal > 0.0) {
                                paidAmountText = FormatUtils.formatEditableAmount(parsedTotal, currency)
                            }
                        },
                        testTags = listOf("pending_pay_unpaid", "pending_pay_partial", "pending_pay_full")
                    )

                    if (paymentMode == 1) {
                        OutlinedTextField(
                            value = paidAmountText,
                            onValueChange = {
                                paidAmountText = it.filter { c -> c.isDigit() || c == '.' }
                                errorText = null
                            },
                            label = {
                                Text(
                                    if (type == "income") {
                                        tr(language, "Nilicholipwa Sasa ($currency) *", "Received Now ($currency) *")
                                    } else {
                                        tr(language, "Nilicholipa Sasa ($currency) *", "Paid Now ($currency) *")
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_paid_amount_input")
                        )

                        if (parsedTotal > 0.0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Triple(0.25, "25%", "editor_pending_quick_25"),
                                    Triple(0.50, tr(language, "50% (Nusu)", "50% (Half)"), "editor_pending_quick_50"),
                                    Triple(0.75, "75%", "editor_pending_quick_75")
                                ).forEach { (ratio, label, tag) ->
                                    val quickVal = (parsedTotal * ratio).roundToLong().toDouble()
                                    FilterChip(
                                        selected = kotlin.math.abs(parsedPartialPaid - quickVal) < 0.5,
                                        onClick = {
                                            paidAmountText = FormatUtils.formatEditableAmount(quickVal, currency)
                                            errorText = null
                                        },
                                        shape = CircleShape,
                                        label = {
                                            Text(
                                                "$label · ${FormatUtils.formatCompactMoney(quickVal, currency)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier
                                            .height(32.dp)
                                            .testTag(tag)
                                    )
                                }
                            }
                        }
                    }

                    if (parsedTotal > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when (paymentMode) {
                                2 -> colors.incomeSoft
                                1 -> colors.warningSoft
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_balance_preview")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = (if (type == "income") tr(language, "Nimelipwa: ", "Received: ") else tr(language, "Nimelipa: ", "Paid: ")) +
                                        FormatUtils.formatCompactMoney(computedPaid, currency),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.income
                                )
                                Text(
                                    text = tr(language, "Bado: ", "Rem: ") + if (computedRemaining <= 0.005) {
                                        tr(language, "0 (Kamili)", "0 (Full)")
                                    } else {
                                        FormatUtils.formatCompactMoney(computedRemaining, currency)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (computedRemaining <= 0.005) colors.income else colors.expense
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text(tr(language, "Maelezo ya Muamala (Hiari)", "Transaction Details / Notes"), style = MaterialTheme.typography.labelSmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_details_input")
                    )

                    // Compact Payment Method Strip
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FormatUtils.paymentMethods.forEach { m ->
                            val selectedMethod = FormatUtils.samePaymentMethod(method, m)
                            Surface(
                                onClick = { method = m },
                                shape = CircleShape,
                                color = if (selectedMethod) MaterialTheme.colorScheme.secondaryContainer else colors.subtleSurface,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selectedMethod) MaterialTheme.colorScheme.secondary else colors.cardBorder
                                ),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = FormatUtils.localizedMethod(m, language),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selectedMethod) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedMethod) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                // Compact Sticky Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("cancel_pending_txn_btn")
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            val amt = amountText.replace(",", "").trim().toDoubleOrNull() ?: 0.0
                            val resolvedTitle = description.trim().ifBlank {
                                details.trim().ifBlank {
                                    party.trim().ifBlank { category }
                                }
                            }
                            if ((description.isBlank() && party.isBlank() && details.isBlank()) || amt <= 0.0) {
                                errorText = tr(
                                    language,
                                    "Jaza kichwa au jina la mhusika na jumla ya kiasi sahihi.",
                                    "Enter a transaction title or contact name and a valid total amount."
                                )
                                return@Button
                            }
                            val finalPaid = when (paymentMode) {
                                2 -> amt
                                1 -> {
                                    val partial = paidAmountText.replace(",", "").trim().toDoubleOrNull() ?: 0.0
                                    if (!partial.isFinite() || partial <= 0.0) {
                                        errorText = tr(
                                            language,
                                            "Weka kiasi kilicholipwa zaidi ya 0.",
                                            "Enter a paid amount greater than 0."
                                        )
                                        return@Button
                                    }
                                    partial.coerceAtMost(amt)
                                }
                                else -> 0.0
                            }
                            val base = initial ?: PendingTransactionEntity(
                                id = "",
                                description = resolvedTitle
                            )
                            val cleanDesc = AutoAccountingEngine.stripSlashTag(resolvedTitle).trim().removePrefix("@").trim().ifBlank { resolvedTitle }
                            val finalDesc = if (!pendingUniqueCheck.isValidLength || pendingUniqueCheck.isAvailable) {
                                cleanDesc
                            } else {
                                pendingUniqueCheck.autoResolvedName
                            }
                            val cleanParty = AutoAccountingEngine.stripSlashTag(party).ifBlank { party.trim() }
                            onSave(
                                base.copy(
                                    type = type,
                                    description = finalDesc,
                                    details = details.trim(),
                                    party = cleanParty,
                                    phoneNumber = phoneNumber.trim(),
                                    location = location.trim(),
                                    category = category,
                                    amount = amt,
                                    paidAmount = finalPaid,
                                    method = method,
                                    expectedDate = expectedDate.ifBlank { FormatUtils.todayIso() }
                                )
                            )
                        },
                        enabled = true,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(40.dp)
                            .testTag("save_pending_txn_btn")
                    ) {
                        Text(
                            tr(language, "Hifadhi Inayosubiri", "Save Pending"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
