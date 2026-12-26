package tz.mengidata.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.PartyDirectoryEngine
import tz.mengidata.app.data.accounting.PartyRole
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.ZeroLossLedgerSummary
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.LocalMengiColors

data class BucketVisualColors(
    val dot: Color,
    val softBg: Color,
    val border: Color,
    val ink: Color
)

@Composable
fun bucketVisualColors(bucket: AutoBucket): BucketVisualColors {
    val isDark = LocalMengiColors.current.isDark
    return if (isDark) {
        when (bucket) {
            AutoBucket.MONEY_IN -> BucketVisualColors(
                dot = Color(0xFF1E7E5A),
                softBg = Color(0xFF10241C),
                border = Color(0xFF23523F),
                ink = Color(0xFFD6FCEB)
            )
            AutoBucket.SAVINGS -> BucketVisualColors(
                dot = Color(0xFF6B6E7A),
                softBg = Color(0xFF1B1B20),
                border = Color(0xFF383842),
                ink = Color(0xFFFFFFFF)
            )
            AutoBucket.BILL -> BucketVisualColors(
                dot = Color(0xFFB5720F),
                softBg = Color(0xFF241B0D),
                border = Color(0xFF523D1C),
                ink = Color(0xFFFFF0D4)
            )
            AutoBucket.HIGH_BILL_TODAY -> BucketVisualColors(
                dot = Color(0xFFA82039),
                softBg = Color(0xFF281217),
                border = Color(0xFF61232F),
                ink = Color(0xFFFFDCE2)
            )
            AutoBucket.HOUSEHOLD_BILL -> BucketVisualColors(
                dot = Color(0xFF238276),
                softBg = Color(0xFF112321),
                border = Color(0xFF234F49),
                ink = Color(0xFFD8FAF5)
            )
            AutoBucket.EXPENSE -> BucketVisualColors(
                dot = Color(0xFFC24C34),
                softBg = Color(0xFF291612),
                border = Color(0xFF5C2E24),
                ink = Color(0xFFFFE0D8)
            )
        }
    } else {
        when (bucket) {
            AutoBucket.MONEY_IN -> BucketVisualColors(
                dot = Color(0xFF0E7450),
                softBg = Color(0xFFE6F6EF),
                border = Color(0xFFB5E2D0),
                ink = Color(0xFF094E35)
            )
            AutoBucket.SAVINGS -> BucketVisualColors(
                dot = Color(0xFF2B4C7E),
                softBg = Color(0xFFEAF0FA),
                border = Color(0xFFC2D2EC),
                ink = Color(0xFF1A3154)
            )
            AutoBucket.BILL -> BucketVisualColors(
                dot = Color(0xFF9A5B13),
                softBg = Color(0xFFFEF3E2),
                border = Color(0xFFEED3A8),
                ink = Color(0xFF5E3608)
            )
            AutoBucket.HIGH_BILL_TODAY -> BucketVisualColors(
                dot = Color(0xFFC21B3A),
                softBg = Color(0xFFFDECEF),
                border = Color(0xFFF3B8C4),
                ink = Color(0xFF7A0F24)
            )
            AutoBucket.HOUSEHOLD_BILL -> BucketVisualColors(
                dot = Color(0xFF1E568A),
                softBg = Color(0xFFE8F1FA),
                border = Color(0xFFBBD3EC),
                ink = Color(0xFF123659)
            )
            AutoBucket.EXPENSE -> BucketVisualColors(
                dot = Color(0xFFA63A2B),
                softBg = Color(0xFFFCEEEB),
                border = Color(0xFFEDC6BE),
                ink = Color(0xFF6B2117)
            )
        }
    }
}

@Composable
fun HighBillTodayAlertBanner(
    ledger: ZeroLossLedgerSummary,
    currency: String,
    language: AppLanguage,
    onOpenBills: () -> Unit,
    onExportColorReport: () -> Unit
) {
    if (!ledger.isTodayBillHigh) return
    val accent = bucketVisualColors(AutoBucket.HIGH_BILL_TODAY)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = accent.softBg,
        border = BorderStroke(0.9.dp, accent.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("high_bill_today_alert")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PulsingStatusDot(color = accent.dot, size = 10.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(
                            language,
                            "Bili ya leo ni kubwa",
                            "Today's bills are high"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent.ink
                    )
                    Text(
                        text = tr(
                            language,
                            "Bili za leo: ${FormatUtils.formatMoney(ledger.todayBillsTotal, currency)} (${ledger.todayBillsCount} bili).",
                            "Today's bills: ${FormatUtils.formatMoney(ledger.todayBillsTotal, currency)} (${ledger.todayBillsCount} bills)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.ink
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenBills, shape = CircleShape) {
                    Text(tr(language, "Kagua Bili", "Review Bills"), color = accent.ink, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onExportColorReport, shape = CircleShape) {
                    Text(tr(language, "Pakua Ripoti", "Export Report"), color = accent.ink)
                }
            }
        }
    }
}

@Composable
fun ZeroLossAutoBreakdownCard(
    ledger: ZeroLossLedgerSummary,
    currency: String,
    language: AppLanguage,
    onVerifyLedger: () -> Unit,
    onExportColorExcel: () -> Unit
) {
    val green = bucketVisualColors(AutoBucket.MONEY_IN)
    val blue = bucketVisualColors(AutoBucket.SAVINGS)
    val orange = bucketVisualColors(AutoBucket.EXPENSE)
    val householdTeal = bucketVisualColors(AutoBucket.HOUSEHOLD_BILL)
    val billColor = if (ledger.isTodayBillHigh) {
        bucketVisualColors(AutoBucket.HIGH_BILL_TODAY)
    } else {
        bucketVisualColors(AutoBucket.BILL)
    }

    MengiCard(modifier = Modifier.testTag("zero_loss_auto_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(language, "Uchambuzi", "Auto-Accounting"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "${ledger.totalRecordsCount} rekodi",
                        "${ledger.totalRecordsCount} records"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = if (ledger.integrityVerified) {
                    tr(language, "0% Upotevu", "0% Loss")
                } else {
                    tr(language, "Sawazisha", "Sync Needed")
                },
                containerColor = if (ledger.integrityVerified) green.softBg else billColor.softBg,
                contentColor = if (ledger.integrityVerified) green.ink else billColor.ink
            )
        }

        Spacer(Modifier.height(14.dp))

        // Explicit Real Inflow vs Real Outflow Summary Banner (excluding Savings transfers & BAL-SYNC)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = LocalMengiColors.current.subtleSurface,
            border = BorderStroke(1.dp, LocalMengiColors.current.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("zero_loss_real_flow_banner")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr(
                        language,
                        "Mzunguko Halisi",
                        "Real Cashflow"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Kuingia", "In"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatCompactMoney(ledger.operatingIncome, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = green.ink,
                            maxLines = 1
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Kutoka", "Out"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatCompactMoney(ledger.realMoneyOut, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = orange.ink,
                            maxLines = 1
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = tr(language, "Baki Halisi", "Real Net"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatCompactMoney(ledger.realNetOperatingBalance, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 2x2 One UI 8.5 Squircle Auto Buckets + Separated Household Bill Row
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AutoBucketTile(
                    modifier = Modifier.weight(1f),
                    colors = green,
                    badge = tr(language, "Pesa Kuingia", "Money In"),
                    value = FormatUtils.formatMoney(ledger.operatingIncome, currency),
                    subtitle = if (ledger.savingsWithdrawalsIn > 0.005) {
                        "${tr(language, "Toa Akiba", "From Savings")}: +${FormatUtils.formatCompactMoney(ledger.savingsWithdrawalsIn, currency)}"
                    } else null
                )
                AutoBucketTile(
                    modifier = Modifier.weight(1f),
                    colors = blue,
                    badge = tr(language, "Akiba", "Savings"),
                    value = FormatUtils.formatMoney(ledger.netSavingsBalance, currency),
                    subtitle = if (ledger.totalSavingsDeposited > 0.005) {
                        "${tr(language, "Iliyowekwa", "Deposited")}: ${FormatUtils.formatCompactMoney(ledger.totalSavingsDeposited, currency)}"
                    } else null
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val directSub = buildList {
                    if (ledger.totalCoreExpenses > 0.005 && (ledger.totalNetworkFees > 0.005 || ledger.totalDependsSpent > 0.005)) {
                        add("${tr(language, "Kawaida", "Core")}: ${FormatUtils.formatCompactMoney(ledger.totalCoreExpenses, currency)}")
                    }
                    if (ledger.totalNetworkFees > 0.005) {
                        add("${tr(language, "Makato", "Fees")}: ${FormatUtils.formatCompactMoney(ledger.totalNetworkFees, currency)}")
                    }
                    if (ledger.totalDependsSpent > 0.005) {
                        add("Depends: ${FormatUtils.formatCompactMoney(ledger.totalDependsSpent, currency)}")
                    }
                }.joinToString(" · ").ifBlank { null }
                AutoBucketTile(
                    modifier = Modifier.weight(1f),
                    colors = orange,
                    badge = tr(language, "Matumizi Yangu", "My Expenses"),
                    value = FormatUtils.formatMoney(ledger.totalDirectExpenses, currency),
                    subtitle = directSub
                )
                AutoBucketTile(
                    modifier = Modifier.weight(1f),
                    colors = billColor,
                    badge = if (ledger.isTodayBillHigh) {
                        tr(language, "Bili Kubwa Leo", "High Bill Today")
                    } else {
                        tr(language, "Bili Zangu", "My Bills")
                    },
                    value = FormatUtils.formatMoney(ledger.totalBillsPaid, currency),
                    subtitle = if (ledger.totalBillsUnpaid > 0.005) {
                        "${tr(language, "Bado Kulipa", "Unpaid")}: ${FormatUtils.formatCompactMoney(ledger.totalBillsUnpaid, currency)}"
                    } else null
                )
            }
            // Dedicated Household Bill Tile (Strictly Separated from Personal Expenses)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auto_bucket_household_tile"),
                shape = RoundedCornerShape(18.dp),
                color = householdTeal.softBg,
                border = BorderStroke(1.dp, householdTeal.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = householdTeal.dot,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = tr(language, "Bili ya Nyumbani", "Household Bill"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = householdTeal.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Leo: ${FormatUtils.formatMoney(ledger.todayHouseholdBills, currency)}",
                                    "Today: ${FormatUtils.formatMoney(ledger.todayHouseholdBills, currency)}"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = householdTeal.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = FormatUtils.formatMoney(ledger.totalHouseholdBills, currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = householdTeal.ink
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = LocalMengiColors.current.subtleSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr(language, "Salio + Akiba", "Cash + Savings"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedMoneyText(
                        amount = ledger.totalNetWorthWithSavings,
                        currency = currency,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${tr(language, "Salio la Fedha Mkononi", "Verified Cash Balance")}: ${FormatUtils.formatCompactMoney(ledger.verifiedCashBalance, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (ledger.integrityVerified) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = if (ledger.integrityVerified) green.dot else billColor.dot,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onExportColorExcel,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("dashboard_export_color_btn")
            ) {
                Text(tr(language, "Ripoti Excel", "Excel Report"), maxLines = 1)
            }
            if (!ledger.integrityVerified) {
                TextButton(
                    onClick = onVerifyLedger,
                    shape = CircleShape,
                    modifier = Modifier.height(44.dp)
                ) {
                    Text(tr(language, "Sawazisha", "Sync"), maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoAccountingSheet(
    ledger: ZeroLossLedgerSummary,
    currency: String,
    language: AppLanguage,
    onVerifyLedger: () -> Unit,
    onExportColorExcel: () -> Unit,
    onDismiss: () -> Unit,
    transactions: List<TransactionEntity> = emptyList(),
    categories: List<TransactionCategoryEntity> = emptyList(),
    onSaveTransaction: (TransactionEntity) -> Unit = {},
    onDeleteTransaction: (String) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = { ReUiSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ZeroLossAutoBreakdownCard(
                ledger = ledger,
                currency = currency,
                language = language,
                onVerifyLedger = onVerifyLedger,
                onExportColorExcel = onExportColorExcel
            )
            AutoLedgerEditableSection(
                transactions = transactions,
                categories = categories,
                currency = currency,
                language = language,
                onSaveTransaction = onSaveTransaction,
                onDeleteTransaction = onDeleteTransaction
            )
            MengiCard(contentPadding = 14.dp) {
                ReportColorLegendStrip(language = language)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AutoBucketTile(
    modifier: Modifier = Modifier,
    colors: BucketVisualColors,
    badge: String,
    value: String,
    subtitle: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.softBg,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.dot)
                )
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ReportColorLegendStrip(language: AppLanguage) {
    val items = listOf(
        AutoBucket.MONEY_IN to tr(language, "Kijani: Pesa Kuingia", "Green: Money In"),
        AutoBucket.HOUSEHOLD_BILL to tr(language, "Samawati: Bili ya Nyumbani", "Teal: Household Bill"),
        AutoBucket.HIGH_BILL_TODAY to tr(language, "Zambarau: Bili Kubwa Leo", "Lavender: High Bill Today"),
        AutoBucket.BILL to tr(language, "Manjano: Bili Zangu", "Amber: My Bills"),
        AutoBucket.EXPENSE to tr(language, "Machungwa: Matumizi Yangu", "Orange: My Expenses"),
        AutoBucket.SAVINGS to tr(language, "Bluu: Akiba", "Blue: Savings")
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { (bucket, label) ->
            val c = bucketVisualColors(bucket)
            Surface(
                shape = CircleShape,
                color = c.softBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(c.dot)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAutoEntrySheet(
    language: AppLanguage,
    currency: String = "TZS",
    knownParties: List<PartySummary> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        description: String,
        amount: Double,
        party: String,
        method: String,
        date: String,
        overrideBucket: AutoBucket?,
        markBillPaid: Boolean,
        isPending: Boolean,
        partialPaidAmount: Double,
        expectedDate: String
    ) -> Unit
) {
    val colors = LocalMengiColors.current
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(FormatUtils.paymentMethods.first()) }
    var date by remember { mutableStateOf(FormatUtils.todayIso()) }
    var manualOverride by remember { mutableStateOf<AutoBucket?>(null) }
    var markBillPaid by remember { mutableStateOf(true) }
    var pendingOverride by remember { mutableStateOf<Boolean?>(null) }
    var partialPaidText by remember { mutableStateOf("") }
    var expectedDate by remember { mutableStateOf(FormatUtils.todayIso()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val learnedHouseholdNames = remember(knownParties) {
        PartyDirectoryEngine.householdNames(knownParties)
    }
    val autoResult = remember(description, party, learnedHouseholdNames) {
        AutoAccountingEngine.classifyText(
            description = description,
            party = party,
            learnedHouseholdNames = learnedHouseholdNames
        )
    }
    val activeBucket = manualOverride ?: autoResult.bucket
    val isPendingActive = pendingOverride ?: (manualOverride == null && autoResult.isPending)
    val activeColors = bucketVisualColors(activeBucket)
    val hasUnsavedInput = description.isNotBlank() || amountText.isNotBlank() || party.isNotBlank()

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
            shape = OneUiDialogShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 400.dp)
                .heightIn(max = 520.dp)
                .testTag("smart_entry_small_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tr(language, "Ingiza Haraka (Auto)", "Smart Auto-Entry"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it; errorText = null },
                        label = { Text(tr(language, "Maelezo au Jina/Tag *", "Description or Name/Tag *"), style = MaterialTheme.typography.labelSmall) },
                        placeholder = { Text(tr(language, "Mf. Juma/pendingin, Asha my/mybill...", "e.g. Alex/pendingin, Sam my/mybill..."), style = MaterialTheme.typography.bodySmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_entry_description")
                    )

                    // Live Auto-Classification Preview Card
                    val animBg by animateColorAsState(activeColors.softBg, tween(240), label = "preview_bg")
                    val animBorder by animateColorAsState(activeColors.border, tween(240), label = "preview_border")
                    val animInk by animateColorAsState(activeColors.ink, tween(240), label = "preview_ink")
                    val animDot by animateColorAsState(activeColors.dot, tween(240), label = "preview_dot")

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = animBg,
                        border = BorderStroke(1.dp, animBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_entry_preview")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (activeBucket == AutoBucket.HOUSEHOLD_BILL) Icons.Rounded.Home else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = animDot,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${tr(language, "Imetambuliwa:", "Detected:")} ${activeBucket.label(language)}${if (isPendingActive) tr(language, " · Inasubiri", " · Pending") else ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = animInk
                                )
                                Text(
                                    text = if (manualOverride != null) {
                                        tr(language, "Umechagua mwenyewe aina hii.", "Manually selected bucket.")
                                    } else {
                                        autoResult.reason(language)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = animInk
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = manualOverride == null,
                            onClick = { manualOverride = null },
                            shape = CircleShape,
                            label = { Text(tr(language, "Kiotomatiki", "Auto"), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 36.dp)
                        )
                        listOf(
                            AutoBucket.HOUSEHOLD_BILL to tr(language, "Bili ya Nyumbani", "Household Bill"),
                            AutoBucket.EXPENSE to tr(language, "Matumizi Yangu", "My Expense"),
                            AutoBucket.BILL to tr(language, "Bili Zangu", "My Bill"),
                            AutoBucket.MONEY_IN to tr(language, "Pesa Kuingia", "Money In"),
                            AutoBucket.SAVINGS to tr(language, "Akiba", "Savings")
                        ).forEach { (bucket, label) ->
                            FilterChip(
                                selected = manualOverride == bucket,
                                onClick = { manualOverride = bucket },
                                shape = CircleShape,
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                                    .testTag("smart_override_${bucket.code.lowercase()}")
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }; errorText = null },
                            label = { Text(tr(language, "Kiasi ($currency) *", "Amount ($currency) *"), style = MaterialTheme.typography.labelSmall) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("smart_entry_amount")
                        )
                        OutlinedTextField(
                            value = date,
                            onValueChange = { date = it },
                            label = { Text(tr(language, "Tarehe", "Date"), style = MaterialTheme.typography.labelSmall) },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    OutlinedTextField(
                        value = party,
                        onValueChange = { party = it; errorText = null },
                        label = { Text(tr(language, "Jina au Jina/Tag (hiari)", "Name or Name/Tag (optional)"), style = MaterialTheme.typography.labelSmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_entry_party")
                    )

                    RecognizedNameSuggestionsBar(
                        query = party,
                        knownParties = knownParties,
                        language = language,
                        onSelectParty = { selected ->
                            party = selected.name
                            if (selected.role == PartyRole.HOUSEHOLD) {
                                if (description.isBlank()) {
                                    description = tr(language, "Bili ya Nyumbani", "Household Bill")
                                }
                                manualOverride = AutoBucket.HOUSEHOLD_BILL
                            } else {
                                manualOverride = null
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !isPendingActive,
                            onClick = { pendingOverride = false },
                            shape = ReUiButtonShape,
                            label = { Text(tr(language, "Kamili", "Completed"), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 36.dp)
                                .testTag("smart_status_completed")
                        )
                        FilterChip(
                            selected = isPendingActive,
                            onClick = { pendingOverride = true },
                            shape = ReUiButtonShape,
                            label = { Text(tr(language, "Inasubiri (Pending)", "Pending"), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 36.dp)
                                .testTag("smart_status_pending")
                        )
                    }

                    if (isPendingActive) {
                        val totalVal = amountText.toDoubleOrNull() ?: 0.0
                        val partialVal = (partialPaidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalVal.coerceAtLeast(0.0))
                        val remVal = (totalVal - partialVal).coerceAtLeast(0.0)
                        val isIn = activeBucket == AutoBucket.MONEY_IN
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = partialPaidText,
                                onValueChange = { partialPaidText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = {
                                    Text(
                                        if (isIn) {
                                            tr(language, "Nilichopokea Sasa", "Received So Far")
                                        } else {
                                            tr(language, "Nilicholipa Sasa", "Paid So Far")
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.bodyMedium,
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("smart_entry_partial_paid")
                            )
                            OutlinedTextField(
                                value = expectedDate,
                                onValueChange = { expectedDate = it },
                                label = { Text(tr(language, "Tarehe Tarajiwa", "Expected Date"), style = MaterialTheme.typography.labelSmall) },
                                textStyle = MaterialTheme.typography.bodyMedium,
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier.weight(0.9f)
                            )
                        }
                        if (totalVal > 0.0) {
                            Text(
                                text = tr(
                                    language,
                                    "Auto-Sync: ${FormatUtils.formatCompactMoney(partialVal, currency)} · Bado ${FormatUtils.formatCompactMoney(remVal, currency)}",
                                    "Auto-Sync: ${FormatUtils.formatCompactMoney(partialVal, currency)} · Remaining ${FormatUtils.formatCompactMoney(remVal, currency)}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else if (activeBucket == AutoBucket.BILL || activeBucket == AutoBucket.HIGH_BILL_TODAY) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Checkbox(checked = markBillPaid, onCheckedChange = { markBillPaid = it })
                            Text(
                                text = tr(language, "Bili hii imeshalipwa leo", "Bill already paid today"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FormatUtils.paymentMethods.forEach { m ->
                            val selectedMethod = FormatUtils.samePaymentMethod(method, m)
                            Surface(
                                onClick = { method = m },
                                shape = ReUiButtonShape,
                                color = if (selectedMethod) MaterialTheme.colorScheme.secondaryContainer else colors.subtleSurface,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selectedMethod) MaterialTheme.colorScheme.secondary else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                        Text(text = errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }

                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if ((description.isBlank() && party.isBlank()) || amt <= 0.0) {
                            errorText = tr(language, "Tafadhali jaza maelezo (au jina) na kiasi sahihi.", "Please enter description (or name) and valid amount.")
                            return@Button
                        }
                        val cleanPartial = if (isPendingActive) {
                            (partialPaidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, amt)
                        } else {
                            0.0
                        }
                        onSave(
                            description.trim(),
                            amt,
                            party.trim(),
                            method,
                            date,
                            manualOverride,
                            markBillPaid,
                            isPendingActive,
                            cleanPartial,
                            expectedDate.ifBlank { date }
                        )
                    },
                    shape = ReUiButtonShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("smart_entry_save_btn")
                ) {
                    Text(
                        if (isPendingActive) {
                            tr(language, "Hifadhi Inayosubiri", "Save Pending Auto-Entry")
                        } else {
                            tr(language, "Hifadhi Kiotomatiki", "Auto-Save Entry")
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
