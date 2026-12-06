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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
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
import androidx.compose.ui.graphics.Brush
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
 * Flagship high-contrast Deep Navy Hero Summary Card for Pending Transactions,
 * presenting razor-sharp white figures, clear Incoming vs Outgoing progress, and
 * clean status counters without cluttered pill noise.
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

    val totalRemainingAll = pendingInRemaining + pendingOutRemaining
    val totalAlreadySynced = pendingInReceived + pendingOutPaid
    val overdueCount = remember(pendingItems) { pendingItems.count { it.isOverdue } }
    val partialCount = remember(pendingItems) { pendingItems.count { it.isPartiallyPaid } }
    val fullPaidCount = remember(pendingItems) { pendingItems.count { it.isFullyPaid } }
    val openCount = pendingInCount + pendingOutCount
    val inRatio = if (pendingInTotal > 0.005) (pendingInReceived / pendingInTotal).toFloat().coerceIn(0f, 1f) else 0f
    val outRatio = if (pendingOutTotal > 0.005) (pendingOutPaid / pendingOutTotal).toFloat().coerceIn(0f, 1f) else 0f

    val heroInkPrimary = Color(0xFFFFFFFF)
    val heroInkSecondary = Color(0xFFD5E1EE)
    val heroTileBg = Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.11f)
    val heroTileBorder = Color.White.copy(alpha = if (colors.isDark) 0.16f else 0.20f)
    val incomingAccent = Color(0xFF93C5FD)
    val outgoingAccent = Color(0xFFFCA5A5)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.heroStart,
        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF334254) else Color(0xFF284263)),
        shadowElevation = if (colors.isDark) 0.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pending_txns_summary_card")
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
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
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(heroTileBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = heroInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = tr(language, "Miamala Inayosubiri", "Pending Transactions"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = heroInkPrimary
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Salio Linalosubiri Kukamilika",
                                    "Total Remaining Balance"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = heroInkSecondary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (overdueCount > 0) Color(0xFF991B1B) else Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (overdueCount > 0) Color(0xFFFCA5A5).copy(alpha = 0.6f) else heroTileBorder
                        )
                    ) {
                        Text(
                            text = if (overdueCount > 0) {
                                tr(language, "$overdueCount Zimechelewa", "$overdueCount Overdue")
                            } else {
                                tr(language, "$openCount Wazi", "$openCount Open")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = heroInkPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }

                // Big Crisp Total Remaining Headline
                Text(
                    text = FormatUtils.formatMoney(totalRemainingAll, currency),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = heroInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Crisp 2-Column Split Tiles: Incoming vs Outgoing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left Tile: Pending Incoming (Mapato)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = heroTileBg,
                        border = BorderStroke(1.dp, heroTileBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pending_summary_incoming_tile")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = incomingAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tr(language, "Kuingia ($pendingInCount)", "Incoming ($pendingInCount)"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = incomingAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = FormatUtils.formatCompactMoney(pendingInRemaining, currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = heroInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                            ) {
                                if (inRatio > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(inRatio)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(incomingAccent)
                                    )
                                }
                            }
                            Text(
                                text = tr(
                                    language,
                                    "Imepokea ${FormatUtils.formatCompactMoney(pendingInReceived, currency)} (${(inRatio * 100).toInt()}%)",
                                    "Received ${FormatUtils.formatCompactMoney(pendingInReceived, currency)} (${(inRatio * 100).toInt()}%)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = heroInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right Tile: Pending Outgoing (Matumizi)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = heroTileBg,
                        border = BorderStroke(1.dp, heroTileBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pending_summary_outgoing_tile")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = outgoingAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tr(language, "Kulipa ($pendingOutCount)", "Outgoing ($pendingOutCount)"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = outgoingAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = FormatUtils.formatCompactMoney(pendingOutRemaining, currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = heroInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                            ) {
                                if (outRatio > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(outRatio)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(outgoingAccent)
                                    )
                                }
                            }
                            Text(
                                text = tr(
                                    language,
                                    "Umelipa ${FormatUtils.formatCompactMoney(pendingOutPaid, currency)} (${(outRatio * 100).toInt()}%)",
                                    "Paid ${FormatUtils.formatCompactMoney(pendingOutPaid, currency)} (${(outRatio * 100).toInt()}%)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = heroInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Clean Bottom Stats Strip (Auto-Synced, Partial, Completed)
                if (partialCount > 0 || fullPaidCount > 0 || totalAlreadySynced > 0.005) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (totalAlreadySynced > 0.005) {
                            Surface(
                                shape = CircleShape,
                                color = heroTileBg,
                                border = BorderStroke(0.8.dp, heroTileBorder)
                            ) {
                                Text(
                                    text = tr(
                                        language,
                                        "Auto-Sync: ${FormatUtils.formatCompactMoney(totalAlreadySynced, currency)}",
                                        "Synced: ${FormatUtils.formatCompactMoney(totalAlreadySynced, currency)}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = heroInkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (partialCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = heroTileBg,
                                border = BorderStroke(0.8.dp, heroTileBorder)
                            ) {
                                Text(
                                    text = tr(language, "$partialCount Nusu", "$partialCount Partial"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = heroInkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (fullPaidCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = heroTileBg,
                                border = BorderStroke(0.8.dp, heroTileBorder)
                            ) {
                                Text(
                                    text = tr(language, "$fullPaidCount Kamili", "$fullPaidCount Paid Full"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = incomingAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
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
 * Clean, spacious card list for Pending Payments inside the Transactions screen.
 * Each pending record gets its own crisp framed Pure White / Matte Dark card with clear typography,
 * a structured 3-column payment breakdown strip, progress bar, and zero cluttered pill soup.
 */
@Composable
fun PendingConversationListCard(
    items: List<PendingTransactionEntity>,
    currency: String,
    language: AppLanguage,
    onSelectItem: (PendingTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pending_conversation_list_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { item ->
            PendingConversationListRow(
                item = item,
                currency = currency,
                language = language,
                onClick = { onSelectItem(item) }
            )
        }
    }
}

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
        item.isOverdue -> colors.expenseSoft
        item.isPartiallyPaid -> colors.warningSoft
        item.isIncome -> colors.incomeSoft
        else -> colors.expenseSoft
    }
    val statusFg = when {
        item.isFullyPaid -> colors.income
        item.isOverdue -> colors.expense
        item.isPartiallyPaid -> colors.warning
        item.isIncome -> colors.income
        else -> colors.expense
    }
    val statusLabel = when {
        item.isFullyPaid -> if (item.isIncome) tr(language, "Amelipa Chote", "Received Full") else tr(language, "Nimelipa Chote", "Paid Full")
        item.isOverdue -> tr(language, "Imechelewa", "Overdue")
        item.isPartiallyPaid -> if (item.isIncome) tr(language, "Amelipa Nusu", "Paid Partial") else tr(language, "Nimelipa Nusu", "Paid Partial")
        else -> if (item.isIncome) tr(language, "Hajanilipa", "Unpaid") else tr(language, "Sijalipa", "Unpaid")
    }

    val primaryTitle = item.party.trim().ifBlank { item.description.trim() }
    val subtitleLine = buildList {
        if (item.party.isNotBlank() && item.description.isNotBlank()) {
            add(item.description.trim())
        }
        if (item.category.isNotBlank()) {
            add(FormatUtils.localizedCategory(item.category, language))
        }
        if (item.details.isNotBlank()) {
            add(item.details.trim())
        }
    }.joinToString(" · ")

    val footerMeta = buildList {
        add(
            if (item.isIncome) tr(language, "Kuingia (Mapato)", "Incoming")
            else tr(language, "Kulipa (Matumizi)", "Outgoing")
        )
        if (item.method.isNotBlank()) {
            add(FormatUtils.localizedMethod(item.method, language))
        }
        if (item.location.isNotBlank()) {
            add(item.location.trim())
        } else if (item.phoneNumber.isNotBlank()) {
            add(item.phoneNumber.trim())
        }
    }.joinToString(" · ")

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isOverdue) colors.expense.copy(alpha = 0.45f) else colors.cardBorder
        ),
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_txn_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tier 1: Avatar + Clear Bold Name/Subtitle + Prominent Total Amount & Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(46.dp)) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(statusBg),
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
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(if (item.isIncome) colors.income else colors.expense)
                            .align(Alignment.BottomEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (item.isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = primaryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitleLine.isNotBlank()) {
                        Text(
                            text = subtitleLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        text = (if (item.isIncome) "+" else "-") + FormatUtils.formatMoney(item.amount, currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.isIncome) colors.income else colors.expense,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = if (item.isOverdue) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = FormatUtils.friendlyDateLabel(item.expectedDate, language),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (item.isOverdue) FontWeight.Bold else FontWeight.Medium,
                            color = if (item.isOverdue) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Tier 2: Structured Clean Payment Breakdown Strip (Replaces cluttered pills!)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Col 1: Status
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tr(language, "Hali", "Status"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Col 2: Received / Paid so far
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (item.isIncome) tr(language, "Imepokea", "Received") else tr(language, "Umelipa", "Paid"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatCompactMoney(item.effectivePaidAmount, currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (item.effectivePaidAmount > 0.005) colors.income else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }

                        // Col 3: Remaining
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tr(language, "Bado", "Remaining"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (item.isFullyPaid) {
                                    tr(language, "TSh 0", "TSh 0")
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

                    // Clean Progress Bar when partially or fully paid
                    if (item.effectivePaidAmount > 0.005) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(item.paymentProgressRatio.coerceIn(0.03f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(if (item.isFullyPaid) colors.income else colors.warning)
                                )
                            }
                            Text(
                                text = "${(item.paymentProgressRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Tier 3: Clean Single-Line Meta Footer + Action Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = footerMeta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = tr(language, "Simamia", "Manage"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 440.dp)
                .testTag("pending_detail_popup_${item.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Squircle Avatar + Crisp Name/Title + 48dp Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(statusBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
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
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.party.isNotBlank()) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_pending_popup_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Crisp Status & Payment Breakdown Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_txn_payment_status_${item.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                containerColor = if (item.isOverdue) colors.expenseSoft else MaterialTheme.colorScheme.surface,
                                contentColor = if (item.isOverdue) colors.expense else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = tr(language, "Jumla", "Total"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatCompactMoney(item.amount, currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (item.isIncome) tr(language, "Imepokea", "Received") else tr(language, "Umelipa", "Paid"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatCompactMoney(item.effectivePaidAmount, currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.income,
                                    maxLines = 1
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = tr(language, "Bado", "Left"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (item.isFullyPaid) {
                                        tr(language, "TSh 0", "TSh 0")
                                    } else {
                                        FormatUtils.formatCompactMoney(item.remainingAmount, currency)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (item.isFullyPaid) colors.income else colors.expense,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                if (item.paymentProgressRatio > 0.005f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(item.paymentProgressRatio.coerceIn(0.03f, 1f))
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(if (item.isFullyPaid) colors.income else colors.warning)
                                    )
                                }
                            }
                            Text(
                                text = "${(item.paymentProgressRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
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

                // Contact & Details Card (Simu, Eneo, Maelezo, Kundi)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_txn_details_${item.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (hasContactInfo && (item.phoneNumber.isNotBlank() || item.location.isNotBlank())) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Phone,
                                                contentDescription = tr(language, "Piga simu", "Call"),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = item.phoneNumber,
                                                style = MaterialTheme.typography.labelLarge,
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
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = tr(language, "Eneo", "Location"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = item.location,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
                        }

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Notes,
                                contentDescription = tr(language, "Maelezo", "Details"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = tr(language, "Maelezo", "Details"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = item.details.ifBlank {
                                        tr(language, "Hakuna maelezo ya ziada.", "No extra details added.")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (item.details.isBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }

                        HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = FormatUtils.localizedCategory(item.category, language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = FormatUtils.localizedMethod(item.method, language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Action Row 1: Partial/Full Payment + Post to Ledger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!item.isFullyPaid) {
                        OutlinedButton(
                            onClick = onRecordPayment,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("record_payment_pending_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tr(language, "Ongeza Malipo", "Pay Part"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onCompleteToLedger,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("complete_pending_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (item.isFullyPaid) {
                                tr(language, "Hamishia Ledger", "Move to Ledger")
                            } else {
                                tr(language, "Malizia Chote", "Finish Full")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Action Row 2: Edit + Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(language, "Hariri", "Edit"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.expense.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.expense),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("delete_pending_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(language, "Futa", "Delete"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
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
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 440.dp)
                .heightIn(max = 580.dp)
                .testTag("pending_payment_small_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "Rekodi Malipo", "Record Payment"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.party.ifBlank { item.description },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subInfo = listOf(
                                item.description.takeIf { item.party.isNotBlank() }.orEmpty(),
                                item.phoneNumber,
                                item.location
                            ).filter { it.isNotBlank() }.joinToString(" · ")
                            if (subInfo.isNotBlank()) {
                                Text(
                                    text = subInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr(language, "Jumla: ${FormatUtils.formatCompactMoney(item.amount, currency)}", "Total: ${FormatUtils.formatCompactMoney(item.amount, currency)}"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tr(language, "Bado: ${FormatUtils.formatCompactMoney(item.remainingAmount, currency)}", "Rem: ${FormatUtils.formatCompactMoney(item.remainingAmount, currency)}"),
                                    style = MaterialTheme.typography.bodyMedium,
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
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        placeholder = {
                            Text(
                                "${(item.remainingAmount / 2.0).roundToLong()}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag(tag)
                                )
                            }
                        }
                    }

                    if (addedAmount > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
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
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (projectedRemaining <= 0.005) colors.income else colors.warning,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (addedAmount <= 0.0) {
                                errorText = tr(language, "Weka kiasi kilicholipwa kwanza.", "Enter the amount paid first.")
                                return@Button
                            }
                            onRecordPartialPayment(addedAmount)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("confirm_partial_payment_btn")
                    ) {
                        Text(
                            tr(language, "Hifadhi & Sawazisha Kiasi", "Save & Auto-Sync Amount"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalButton(
                        onClick = onMarkFullyPaid,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("confirm_full_payment_btn")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(
                                language,
                                "Kamilisha Chote (${FormatUtils.formatCompactMoney(item.amount, currency)})",
                                "Mark Full (${FormatUtils.formatCompactMoney(item.amount, currency)})"
                            ),
                            style = MaterialTheme.typography.titleSmall,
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
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 480.dp)
                .heightIn(max = 680.dp)
                .testTag("pending_editor_small_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Crisp Modal Header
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
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_pending_editor_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag(tag)
                                    )
                                }
                            }
                        }
                    }

                    if (parsedTotal > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when (paymentMode) {
                                2 -> colors.incomeSoft
                                1 -> colors.warningSoft
                                else -> colors.subtleSurface
                            },
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_balance_preview")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = (if (type == "income") tr(language, "Imepokea: ", "Received: ") else tr(language, "Umelipa: ", "Paid: ")) +
                                        FormatUtils.formatCompactMoney(computedPaid, currency),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.income
                                )
                                Text(
                                    text = tr(language, "Bado: ", "Rem: ") + if (computedRemaining <= 0.005) {
                                        tr(language, "TSh 0 (Kamili)", "TSh 0 (Full)")
                                    } else {
                                        FormatUtils.formatCompactMoney(computedRemaining, currency)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (computedRemaining <= 0.005) colors.income else colors.expense
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text(tr(language, "Maelezo ya Muamala (Hiari)", "Transaction Details / Notes"), style = MaterialTheme.typography.labelMedium) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_details_input")
                    )

                    // Crisp Payment Method Strip
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FormatUtils.paymentMethods.forEach { m ->
                            val selectedMethod = FormatUtils.samePaymentMethod(method, m)
                            Surface(
                                onClick = { method = m },
                                shape = CircleShape,
                                color = if (selectedMethod) MaterialTheme.colorScheme.primary else colors.subtleSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedMethod) MaterialTheme.colorScheme.primary else colors.cardBorder
                                ),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = FormatUtils.localizedMethod(m, language),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selectedMethod) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (selectedMethod) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Sticky Footer Actions (48dp touch target)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cancel_pending_txn_btn")
                    ) {
                        Text(
                            tr(language, "Ghairi", "Cancel"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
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
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("save_pending_txn_btn")
                    ) {
                        Text(
                            tr(language, "Hifadhi Inayosubiri", "Save Pending"),
                            style = MaterialTheme.typography.titleSmall,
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
