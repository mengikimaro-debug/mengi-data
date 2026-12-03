package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.data.accounting.FeeChannelType
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.NetworkFeeProviderSummary
import tz.mengidata.app.data.accounting.TanzaniaTariffSchedule
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.PulsingStatusDot
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.viewmodel.PastMonthSummary
import java.util.Locale

@Composable
fun NetworkFeesScreen(
    transactions: List<TransactionEntity>,
    completedPastMonths: List<PastMonthSummary> = emptyList(),
    currency: String,
    language: AppLanguage,
    privacyMaskEnabled: Boolean,
    onRecordNetworkFee: (amount: Double, channel: String, description: String, date: String) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val colors = LocalMengiColors.current
    var activeTabIndex by remember { mutableIntStateOf(0) } // 0 = My Fees, 1 = TZ Tariff Guide
    var selectedPeriod by remember { mutableStateOf(PeriodFilter.ALL) }
    var selectedPastMonthKey by remember { mutableStateOf(FormatUtils.previousMonthKey()) }
    var typeFilter by remember { mutableStateOf("all") } // "all" | "mobile" | "bank"
    var selectedProvider by remember { mutableStateOf<String?>(null) }
    var showRecordSheet by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val allTariffProfiles = remember { TanzaniaTariffSchedule.allProfiles() }
    var selectedTariffProfile by remember { mutableStateOf(allTariffProfiles.first()) }
    var calcAmountText by remember { mutableStateOf("50000") }

    val summary = remember(transactions, selectedPeriod, selectedPastMonthKey) {
        NetworkFeeEngine.computeSummary(
            transactions = transactions,
            period = selectedPeriod,
            pastMonthKey = selectedPastMonthKey
        )
    }

    val effectivePastMonths = remember(completedPastMonths, transactions, language) {
        if (completedPastMonths.isNotEmpty()) {
            completedPastMonths
        } else {
            val counts = transactions.groupingBy { FormatUtils.monthKey(it.date) }.eachCount()
            FormatUtils.completedPastMonthKeys(transactions.map { it.date }, minMonths = 12).map { key ->
                PastMonthSummary(
                    monthKey = key,
                    label = FormatUtils.monthYearLabel(key, language),
                    transactionCount = counts[key] ?: 0
                )
            }
        }
    }

    val filteredFeeTxns = remember(summary.feeTransactions, typeFilter, selectedProvider) {
        summary.feeTransactions.filter { txn ->
            val normMethod = FormatUtils.normalizePaymentMethod(txn.method)
            val chType = NetworkFeeEngine.classifyChannel(normMethod)
            val typeOk = when (typeFilter) {
                "mobile" -> chType == FeeChannelType.MOBILE_MONEY
                "bank" -> chType == FeeChannelType.BANK
                else -> true
            }
            val providerOk = selectedProvider == null ||
                FormatUtils.samePaymentMethod(normMethod, selectedProvider!!)
            typeOk && providerOk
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "fees_tab_switcher") {
                OneUiSegmentedTabs(
                    options = listOf(
                        tr(language, "Makato Yangu", "My Fees"),
                        tr(language, "Viwango vya TZ", "TZ Tariffs")
                    ),
                    selectedIndex = activeTabIndex,
                    onSelect = { activeTabIndex = it },
                    testTags = listOf("network_fees_tab_my_fees", "network_fees_tab_tariffs")
                )
            }

            if (activeTabIndex == 1) {
                tanzaniaTariffGuideItems(
                    selectedProfile = selectedTariffProfile,
                    allProfiles = allTariffProfiles,
                    calcAmountText = calcAmountText,
                    language = language,
                    onSelectProfile = { selectedTariffProfile = it },
                    onCalcAmountChange = { calcAmountText = it },
                    onQuickRecordFee = { amt, ch, desc ->
                        onRecordNetworkFee(amt, ch, desc, FormatUtils.todayIso())
                        activeTabIndex = 0
                    }
                )
            } else {
            // Matte Hero Summary Card
            item(key = "fees_hero") {
                PremiumReveal(delayMillis = 0) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = colors.heroStart,
                        border = BorderStroke(
                            1.dp,
                            if (colors.isDark) Color(0xFF334254) else Color(0xFF3A4E66)
                        ),
                        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("network_fees_hero_card")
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
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PulsingStatusDot(
                                            color = if (colors.isDark) Color(0xFFD49490) else Color(0xFFE0AEB2),
                                            size = 8.dp
                                        )
                                        Text(
                                            text = if (selectedPeriod == PeriodFilter.ALL) {
                                                tr(language, "MAKATO HADI SASA", "FEES DEDUCTED SO FAR")
                                            } else {
                                                tr(language, "MAKATO KWA KIPINDI", "PERIOD FEES")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (colors.isDark) Color(0xFFBCCAD8) else Color(0xFFD2DCE8)
                                        )
                                    }
                                    StatusPill(
                                        text = tr(
                                            language,
                                            "${summary.totalCount} makato",
                                            "${summary.totalCount} fees"
                                        ),
                                        containerColor = if (colors.isDark) Color(0xFF2B3A4C) else Color(0xFFECEAE3),
                                        contentColor = if (colors.isDark) Color(0xFFE6ECF2) else Color(0xFF1F2B3A)
                                    )
                                }

                                if (privacyMaskEnabled) {
                                    Text(
                                        text = "••••••",
                                        style = MaterialTheme.typography.displayLarge,
                                        color = if (colors.isDark) Color(0xFFECEFF4) else Color(0xFFF6F5F2)
                                    )
                                } else {
                                    AnimatedMoneyText(
                                        amount = summary.totalInPeriod,
                                        currency = currency,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = if (colors.isDark) Color(0xFFECEFF4) else Color(0xFFF6F5F2)
                                    )
                                }

                                if (!privacyMaskEnabled) {
                                    Text(
                                        text = tr(
                                            language,
                                            "Mwezi Huu: ${FormatUtils.formatCompactMoney(summary.thisMonthTotal, currency)} · Leo: ${FormatUtils.formatCompactMoney(summary.todayTotal, currency)}",
                                            "This Month: ${FormatUtils.formatCompactMoney(summary.thisMonthTotal, currency)} · Today: ${FormatUtils.formatCompactMoney(summary.todayTotal, currency)}"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (colors.isDark) Color(0xFFB5C3D2) else Color(0xFFCFD9E6)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FeeHeroBucketTile(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.PhoneAndroid,
                                        iconTint = if (colors.isDark) Color(0xFF8AB2E0) else Color(0xFFA6C4EB),
                                        iconBg = if (colors.isDark) Color(0xFF1E2D40) else Color(0xFF283B52),
                                        label = tr(language, "Mitandao ya Simu", "Mobile Networks"),
                                        amount = summary.mobileNetworksTotal,
                                        count = summary.mobileNetworksCount,
                                        currency = currency,
                                        language = language,
                                        masked = privacyMaskEnabled
                                    )
                                    FeeHeroBucketTile(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.AccountBalance,
                                        iconTint = if (colors.isDark) Color(0xFFD4AC82) else Color(0xFFE6C5A1),
                                        iconBg = if (colors.isDark) Color(0xFF31281E) else Color(0xFF3E3224),
                                        label = tr(language, "Benki & Kadi", "Banks & Cards"),
                                        amount = summary.banksTotal,
                                        count = summary.banksCount,
                                        currency = currency,
                                        language = language,
                                        masked = privacyMaskEnabled
                                    )
                                }

                                Button(
                                    onClick = { showRecordSheet = true },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (colors.isDark) Color(0xFF314963) else Color(0xFFECEAE3),
                                        contentColor = if (colors.isDark) Color(0xFFEDF2F7) else Color(0xFF1F2B3A)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("network_fees_add_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        text = tr(language, "Rekodi Makato ya Mtandao / Benki", "Record Network / Bank Fee"),
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Period Selector
            item(key = "fees_period_selector") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PeriodSelectorRow(
                        selected = selectedPeriod,
                        language = language,
                        onSelect = { selectedPeriod = it }
                    )
                    AnimatedVisibility(visible = selectedPeriod == PeriodFilter.LAST_MONTHS) {
                        PastMonthSelectorRow(
                            months = effectivePastMonths,
                            selectedMonthKey = selectedPastMonthKey,
                            onSelectMonth = { selectedPastMonthKey = it }
                        )
                    }
                }
            }

            // Per-Provider Breakdown Card (M-Pesa, Tigo Pesa, Airtel Money, CRDB/NMB, Benki, etc.)
            if (summary.providers.isNotEmpty()) {
                item(key = "fees_providers_card") {
                    MengiCard(
                        contentPadding = 16.dp,
                        modifier = Modifier.testTag("network_fees_providers_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(language, "Makato kwa Kila Mtandao & Benki", "Fees by Network & Bank"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (selectedProvider != null) {
                                    TextButton(
                                        onClick = { selectedProvider = null },
                                        modifier = Modifier.testTag("network_fees_clear_provider_btn")
                                    ) {
                                        Text(tr(language, "Zote", "All"))
                                    }
                                }
                            }

                            summary.providers.forEach { provider ->
                                val isPicked = selectedProvider != null &&
                                    FormatUtils.samePaymentMethod(provider.channelKey, selectedProvider!!)
                                ProviderFeeRow(
                                    provider = provider,
                                    selected = isPicked,
                                    currency = currency,
                                    language = language,
                                    masked = privacyMaskEnabled,
                                    onClick = {
                                        selectedProvider = if (isPicked) null else provider.channelKey
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // History Header & Type Filter Chips
            item(key = "fees_history_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "Historia ya Makato", "Fee History"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredFeeTxns.size}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to tr(language, "Zote", "All"),
                            "mobile" to tr(language, "Mitandao ya Simu", "Mobile Networks"),
                            "bank" to tr(language, "Benki & Kadi", "Banks & Cards")
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = typeFilter == key,
                                onClick = { typeFilter = key },
                                shape = CircleShape,
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("network_fees_filter_$key")
                            )
                        }
                        if (selectedProvider != null) {
                            FilterChip(
                                selected = true,
                                onClick = { selectedProvider = null },
                                shape = CircleShape,
                                label = {
                                    Text(FormatUtils.localizedMethod(selectedProvider!!, language), maxLines = 1)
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

            if (filteredFeeTxns.isEmpty()) {
                item(key = "fees_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Percent,
                        title = tr(language, "Hakuna makato yaliyorekodiwa bado", "No network or bank fees recorded yet"),
                        subtitle = tr(
                            language,
                            "Ukitoa au kuhamisha pesa kupitia M-Pesa, Tigo Pesa, Airtel Money au Benki, makato yote yatakusanywa hapa.",
                            "Whenever you withdraw or transfer via Mobile Money or Bank, all fees are automatically tracked here."
                        ),
                        actionLabel = tr(language, "Rekodi Makato", "Record Fee"),
                        onAction = { showRecordSheet = true }
                    )
                }
            } else {
                itemsIndexed(
                    items = filteredFeeTxns,
                    key = { _, txn -> txn.id },
                    contentType = { _, _ -> "fee_txn_row" }
                ) { _, txn ->
                    FeeHistoryRow(
                        txn = txn,
                        currency = currency,
                        language = language,
                        masked = privacyMaskEnabled,
                        onDelete = { pendingDeleteId = txn.id }
                    )
                }
            }
            }
        }
    }

    if (showRecordSheet) {
        RecordNetworkFeeSheet(
            currency = currency,
            language = language,
            onDismiss = { showRecordSheet = false },
            onConfirm = { amount, channel, desc, date ->
                onRecordNetworkFee(amount, channel, desc, date)
                showRecordSheet = false
            }
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmActionDialog(
            title = tr(language, "Futa rekodi ya makato?", "Delete fee record?"),
            message = tr(
                language,
                "Makato haya yataondolewa na salio la Wallet litasasishwa kiotomatiki.",
                "This fee record will be removed and your Wallet balance will update automatically."
            ),
            confirmLabel = tr(language, "Futa", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = {
                onDeleteTransaction(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun FeeHeroBucketTile(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    amount: Double,
    count: Int,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (colors.isDark) Color(0xFF141B24) else Color(0xFF1B2634),
        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF2B394A) else Color(0xFF354961)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    color = if (colors.isDark) Color(0xFFB5C3D2) else Color(0xFFCBD6E2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (masked) "••••••" else FormatUtils.formatMoney(amount, currency),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (colors.isDark) Color(0xFFECEFF4) else Color(0xFFF6F5F2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tr(language, "$count miamala", "$count fees"),
                style = MaterialTheme.typography.labelSmall,
                color = iconTint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProviderFeeRow(
    provider: NetworkFeeProviderSummary,
    selected: Boolean,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalMengiColors.current
    val ratio = (provider.sharePercent / 100.0).toFloat().coerceIn(0f, 1f)
    val isBank = provider.channelType == FeeChannelType.BANK
    val accent = if (isBank) colors.warning else colors.expense
    val accentSoft = if (isBank) colors.warningSoft else colors.expenseSoft

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accentSoft else colors.subtleSurface,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) accent else colors.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fee_provider_${provider.channelKey.lowercase(Locale.ROOT).replace(" ", "_")}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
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
                        color = accentSoft,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBank) Icons.Rounded.AccountBalance else Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = FormatUtils.localizedMethod(provider.channelKey, language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${NetworkFeeEngine.channelTypeLabel(provider.channelType, language)} · ${provider.count}x · ${String.format(Locale.US, "%.0f%%", provider.sharePercent)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = if (masked) "••••" else FormatUtils.formatMoney(provider.totalAmount, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                if (ratio > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeeHistoryRow(
    txn: TransactionEntity,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onDelete: () -> Unit
) {
    val colors = LocalMengiColors.current
    val chType = NetworkFeeEngine.classifyChannel(txn.method)
    val isBank = chType == FeeChannelType.BANK
    val accent = if (isBank) colors.warning else colors.expense
    val accentSoft = if (isBank) colors.warningSoft else colors.expenseSoft

    MengiCard(contentPadding = 12.dp) {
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
                    color = accentSoft,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isBank) Icons.Rounded.AccountBalance else Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = txn.description.ifBlank { tr(language, "Makato", "Fee") },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${FormatUtils.localizedMethod(txn.method, language)} · ${FormatUtils.friendlyDateLabel(txn.date, language)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (masked) "••••" else "-${FormatUtils.formatMoney(txn.amount, currency)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = tr(language, "Futa makato", "Delete fee"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordNetworkFeeSheet(
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, channel: String, description: String, date: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedChannel by remember { mutableStateOf(NetworkFeeEngine.feeBearingChannels.first()) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(FormatUtils.todayIso()) }

    val quickAmounts = remember(currency) {
        val norm = FormatUtils.normalizeCurrencyCode(currency)
        if (norm == "TZS") listOf(500.0, 1_000.0, 1_500.0, 2_000.0, 3_000.0, 5_000.0)
        else listOf(1.0, 2.0, 5.0, 10.0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = tr(language, "Rekodi Makato ya Mtandao / Benki", "Record Network / Bank Fee"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = tr(language, "Chagua Mtandao wa Simu au Benki", "Select Mobile Network or Bank"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NetworkFeeEngine.feeBearingChannels.forEach { ch ->
                    FilterChip(
                        selected = FormatUtils.samePaymentMethod(selectedChannel, ch),
                        onClick = { selectedChannel = ch },
                        shape = CircleShape,
                        label = { Text(FormatUtils.localizedMethod(ch, language), maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = input
                    }
                },
                label = { Text("${tr(language, "Kiasi cha Makato", "Fee Amount")} ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("record_fee_amount_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val parsedNow = amountText.toDoubleOrNull() ?: 0.0
                quickAmounts.forEach { preset ->
                    FilterChip(
                        selected = kotlin.math.abs(parsedNow - preset) < 0.01,
                        onClick = { amountText = FormatUtils.formatEditableAmount(preset, currency) },
                        shape = CircleShape,
                        label = { Text(FormatUtils.formatCompactMoney(preset, currency), maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(tr(language, "Maelezo (Mf. Kutoa kwa Wakala / ATM)", "Note (e.g. Agent cash-out / ATM)")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("record_fee_desc_input")
            )

            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text(tr(language, "Tarehe", "Date")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (parsedAmount > 0.0) {
                        onConfirm(parsedAmount, selectedChannel, description, date)
                    }
                },
                enabled = parsedAmount > 0.0,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("record_fee_confirm_btn")
            ) {
                Text(
                    text = tr(language, "Hifadhi Makato", "Save Fee"),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
