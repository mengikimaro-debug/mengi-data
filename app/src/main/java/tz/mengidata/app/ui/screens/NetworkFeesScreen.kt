package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.data.accounting.FeeChannelType
import tz.mengidata.app.data.accounting.FeeOperationType
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.NetworkFeeProviderSummary
import tz.mengidata.app.data.accounting.TanzaniaTariffSchedule
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AdaptiveBentoPane
import tz.mengidata.app.ui.components.AnimatedMetricProgressBar
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.HeroDashboardCard
import tz.mengidata.app.ui.components.HeroDashboardEyebrow
import tz.mengidata.app.ui.components.HeroStatusCapsule
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PaymentBrandBadge
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.ReUiButtonShape
import tz.mengidata.app.ui.components.ReUiSheetDragHandle
import tz.mengidata.app.ui.components.ScanAccountAlertSheet
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.heroDashboardBrush
import tz.mengidata.app.viewmodel.PastMonthSummary
import java.util.Locale

@Composable
fun NetworkFeesScreen(
    transactions: List<TransactionEntity>,
    completedPastMonths: List<PastMonthSummary> = emptyList(),
    selectedPeriod: PeriodFilter = PeriodFilter.MONTH,
    selectedPastMonthKey: String = FormatUtils.previousMonthKey(),
    onSelectPeriod: (PeriodFilter) -> Unit = {},
    onSelectPastMonth: (String) -> Unit = {},
    currency: String,
    language: AppLanguage,
    privacyMaskEnabled: Boolean,
    onRecordNetworkFee: (amount: Double, channel: String, description: String, date: String) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onScanSmsAlerts: (rawText: String, alsoSyncWallet: Boolean) -> Unit = { _, _ -> }
) {
    val colors = LocalMengiColors.current
    var activeTabIndex by remember { mutableIntStateOf(0) } // 0 = My Fees, 1 = TZ Tariff Guide
    var typeFilter by remember { mutableStateOf("all") } // "all" | "mobile" | "bank"
    var selectedProvider by remember { mutableStateOf<String?>(null) }
    var showRecordSheet by remember { mutableStateOf(false) }
    var showScanSmsSheet by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val resolvedPastMonthKey = remember(selectedPastMonthKey) {
        FormatUtils.resolvePastMonthKey(selectedPastMonthKey)
    }

    val allTariffProfiles = remember { TanzaniaTariffSchedule.allProfiles() }
    var selectedTariffProfile by remember { mutableStateOf(allTariffProfiles.first()) }
    var calcAmountText by remember { mutableStateOf("50000") }

    val summary = remember(transactions, selectedPeriod, resolvedPastMonthKey) {
        NetworkFeeEngine.computeSummary(
            transactions = transactions,
            period = selectedPeriod,
            pastMonthKey = resolvedPastMonthKey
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

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 740.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "fees_header") {
                OneUiScreenHeader(
                    title = tr(language, "Makato", "Fees")
                )
            }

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
            // Period Selector placed consistently below tab bar
            item(key = "fees_period_selector") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PeriodSelectorRow(
                        selected = selectedPeriod,
                        language = language,
                        onSelect = onSelectPeriod
                    )
                    AnimatedVisibility(visible = selectedPeriod == PeriodFilter.LAST_MONTHS) {
                        PastMonthSelectorRow(
                            months = effectivePastMonths,
                            selectedMonthKey = resolvedPastMonthKey,
                            onSelectMonth = onSelectPastMonth
                        )
                    }
                }
            }

            // Matte Hero Summary Card
            item(key = "fees_hero") {
                PremiumReveal(delayMillis = 0) {
                    HeroDashboardCard(
                        contentPadding = 20.dp,
                        contentSpacing = 14.dp,
                        modifier = Modifier.testTag("network_fees_hero_card")
                    ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HeroDashboardEyebrow(
                                        icon = Icons.Rounded.Percent,
                                        text = tr(language, "MAKATO", "FEES"),
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatusCapsule(
                                        text = tr(
                                            language,
                                            "${summary.totalCount} makato",
                                            "${summary.totalCount} fees"
                                        )
                                    )
                                }

                                if (privacyMaskEnabled) {
                                    Text(
                                        text = "••••••",
                                        style = MaterialTheme.typography.displayLarge,
                                        color = Color(0xFFFFFFFF)
                                    )
                                } else {
                                    AnimatedMoneyText(
                                        amount = summary.totalInPeriod,
                                        currency = currency,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = Color(0xFFFFFFFF)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FeeHeroBucketTile(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.PhoneAndroid,
                                        iconTint = Color(0xFFE4E4EC),
                                        iconBg = Color(0xFF28262C),
                                        label = tr(language, "Mitandao", "Mobile"),
                                        amount = summary.mobileNetworksTotal,
                                        count = summary.mobileNetworksCount,
                                        currency = currency,
                                        language = language,
                                        masked = privacyMaskEnabled
                                    )
                                    FeeHeroBucketTile(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.AccountBalance,
                                        iconTint = Color(0xFFE4E4EC),
                                        iconBg = Color(0xFF28262C),
                                        label = tr(language, "Benki", "Banks"),
                                        amount = summary.banksTotal,
                                        count = summary.banksCount,
                                        currency = currency,
                                        language = language,
                                        masked = privacyMaskEnabled
                                    )
                                }

                                if (summary.otherFeesTotal > 0.005) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.heroTileBg,
                                        border = BorderStroke(1.dp, colors.heroTileBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tr(
                                                    language,
                                                    "Makato mengine (${summary.otherFeesCount})",
                                                    "Other fees (${summary.otherFeesCount})"
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFFD6D6DE),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (privacyMaskEnabled) "••••" else FormatUtils.formatMoney(summary.otherFeesTotal, currency),
                                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFFFFF),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { showRecordSheet = true },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFFFFFF),
                                            contentColor = Color(0xFF101014)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("network_fees_add_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = tr(language, "Rekodi Makato", "Record Fee"),
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showScanSmsSheet = true },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0x1FFFFFFF),
                                            contentColor = Color(0xFFFFFFFF)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("network_fees_scan_sms_btn")
                                    ) {
                                        Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = tr(language, "Soma SMS", "Scan SMS"),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                    }
                }
            }

            // Service Type Breakdown & Per-Provider Breakdown (side-by-side Bento on tablets)
            if (summary.totalCount > 0 || summary.providers.isNotEmpty()) {
                item(key = "fees_breakdown_and_providers") {
                    val providersCard: @Composable () -> Unit = {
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
                                        text = tr(language, "Kwa Mtandao & Benki", "By Network & Bank"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (selectedProvider != null) {
                                        TextButton(
                                            onClick = { selectedProvider = null },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 48.dp)
                                                .testTag("network_fees_clear_provider_btn")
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

                    val serviceBreakdownCard: @Composable () -> Unit = {
                        ServiceFeeBreakdownCard(
                            cashOutTotal = summary.cashOutTotal,
                            cashOutCount = summary.cashOutCount,
                            sendTotal = summary.sendTotal,
                            sendCount = summary.sendCount,
                            lipaNambaTotal = summary.lipaNambaTotal,
                            lipaNambaCount = summary.lipaNambaCount,
                            currency = currency,
                            language = language,
                            masked = privacyMaskEnabled
                        )
                    }

                    if (summary.totalCount > 0 && summary.providers.isNotEmpty()) {
                        AdaptiveBentoPane(
                            breakpoint = 740.dp,
                            leftWeight = 0.92f,
                            rightWeight = 1.08f,
                            first = serviceBreakdownCard,
                            second = providersCard
                        )
                    } else if (summary.totalCount > 0) {
                        serviceBreakdownCard()
                    } else {
                        providersCard()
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
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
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
                            Triple("all", tr(language, "Zote", "All"), Icons.Rounded.Percent),
                            Triple("mobile", tr(language, "Mitandao", "Mobile"), Icons.Rounded.PhoneAndroid),
                            Triple("bank", tr(language, "Benki", "Banks"), Icons.Rounded.AccountBalance)
                        ).forEach { (key, label, chipIcon) ->
                            FilterChip(
                                selected = typeFilter == key,
                                onClick = { typeFilter = key },
                                shape = CircleShape,
                                leadingIcon = {
                                    Icon(
                                        imageVector = chipIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 40.dp)
                                    .testTag("network_fees_filter_$key")
                            )
                        }
                        if (selectedProvider != null) {
                            FilterChip(
                                selected = true,
                                onClick = { selectedProvider = null },
                                shape = CircleShape,
                                leadingIcon = {
                                    PaymentBrandBadge(
                                        channelKey = selectedProvider!!,
                                        size = 18.dp
                                    )
                                },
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
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 40.dp)
                            )
                        }
                    }
                }
            }

            if (filteredFeeTxns.isEmpty()) {
                item(key = "fees_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Percent,
                        title = tr(language, "Hakuna makato", "No fees"),
                        subtitle = "",
                        actionLabel = tr(language, "Rekodi Makato", "Record Fee"),
                        onAction = { showRecordSheet = true }
                    )
                }
            } else if (isWide) {
                itemsIndexed(
                    items = filteredFeeTxns.chunked(2),
                    key = { _, row -> "fee_row_${row.first().id}" },
                    contentType = { _, _ -> "fee_txn_pair" }
                ) { _, rowTxns ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            FeeHistoryRow(
                                txn = rowTxns[0],
                                currency = currency,
                                language = language,
                                masked = privacyMaskEnabled,
                                onDelete = { pendingDeleteId = rowTxns[0].id }
                            )
                        }
                        if (rowTxns.size > 1) {
                            Box(modifier = Modifier.weight(1f)) {
                                FeeHistoryRow(
                                    txn = rowTxns[1],
                                    currency = currency,
                                    language = language,
                                    masked = privacyMaskEnabled,
                                    onDelete = { pendingDeleteId = rowTxns[1].id }
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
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

    if (showScanSmsSheet) {
        ScanAccountAlertSheet(
            currency = currency,
            language = language,
            onDismiss = { showScanSmsSheet = false },
            onSaveAlerts = { rawText, alsoSyncWallet ->
                onScanSmsAlerts(rawText, alsoSyncWallet)
                showScanSmsSheet = false
            }
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmActionDialog(
            title = tr(language, "Futa rekodi ya makato?", "Delete fee record?"),
            message = tr(
                language,
                "Salio la Wallet litasasishwa.",
                "Wallet balance will update."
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
        color = colors.heroTileBg,
        border = BorderStroke(1.dp, colors.heroTileBorder),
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
                    color = Color(0xFFD6D6DE),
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
            Text(
                text = tr(language, "$count miamala", "$count fees"),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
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
                    PaymentBrandBadge(
                        channelKey = provider.channelKey,
                        size = 36.dp,
                        contentDescription = FormatUtils.localizedMethod(provider.channelKey, language)
                    )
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
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1
                )
            }
            AnimatedMetricProgressBar(
                targetFraction = ratio,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                fillColor = accent,
                height = 6.dp,
                shimmerHighlight = ratio > 0.12f
            )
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
                PaymentBrandBadge(
                    channelKey = txn.method,
                    size = 38.dp,
                    contentDescription = FormatUtils.localizedMethod(txn.method, language)
                )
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
                        text = "${FormatUtils.localizedMethod(txn.method, language)} · ${FormatUtils.formatDateWithTime(txn.date, txn.createdAt, language, friendly = true)}",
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
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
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

@Composable
private fun ServiceFeeBreakdownCard(
    cashOutTotal: Double,
    cashOutCount: Int,
    sendTotal: Double,
    sendCount: Int,
    lipaNambaTotal: Double,
    lipaNambaCount: Int,
    currency: String,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    MengiCard(
        contentPadding = 14.dp,
        modifier = Modifier.testTag("network_fees_service_breakdown_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = tr(language, "Makato kwa Aina ya Huduma", "Fees by Service Type"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ServiceFeeMiniTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Payments,
                    tint = colors.expense,
                    softBg = colors.expenseSoft,
                    label = tr(language, "Kutoa Pesa", "Cash Out"),
                    amount = cashOutTotal,
                    count = cashOutCount,
                    currency = currency,
                    masked = masked
                )
                ServiceFeeMiniTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.AutoMirrored.Rounded.Send,
                    tint = MaterialTheme.colorScheme.primary,
                    softBg = MaterialTheme.colorScheme.primaryContainer,
                    label = tr(language, "Kutuma", "Send Money"),
                    amount = sendTotal,
                    count = sendCount,
                    currency = currency,
                    masked = masked
                )
                ServiceFeeMiniTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.QrCode2,
                    tint = colors.warning,
                    softBg = colors.warningSoft,
                    label = tr(language, "Lipa Namba", "Lipa Namba"),
                    amount = lipaNambaTotal,
                    count = lipaNambaCount,
                    currency = currency,
                    masked = masked
                )
            }
        }
    }
}

@Composable
private fun ServiceFeeMiniTile(
    icon: ImageVector,
    tint: Color,
    softBg: Color,
    label: String,
    amount: Double,
    count: Int,
    currency: String,
    masked: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.subtleSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = softBg,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (masked) "••••" else FormatUtils.formatCompactMoney(amount, currency),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${count}x",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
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
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Auto TZ Calculator, 1 = Direct Fee
    var selectedChannel by remember { mutableStateOf(NetworkFeeEngine.feeBearingChannels.first()) }
    var selectedOpType by remember { mutableStateOf(FeeOperationType.CASH_OUT) }
    var txnAmountText by remember { mutableStateOf("50000") }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(FormatUtils.todayIso()) }

    val quickAmounts = remember(currency) {
        val norm = FormatUtils.normalizeCurrencyCode(currency)
        if (norm == "TZS") listOf(500.0, 1_000.0, 1_500.0, 2_000.0, 3_000.0, 5_000.0)
        else listOf(1.0, 2.0, 5.0, 10.0)
    }
    val quickTxnAmounts = remember(currency) {
        val norm = FormatUtils.normalizeCurrencyCode(currency)
        if (norm == "TZS") listOf(10_000.0, 20_000.0, 50_000.0, 100_000.0, 200_000.0, 500_000.0)
        else listOf(10.0, 50.0, 100.0, 500.0)
    }

    val parsedTxnAmount = txnAmountText.toDoubleOrNull() ?: 0.0
    val autoQuote = remember(selectedChannel, parsedTxnAmount, currency, selectedOpType) {
        NetworkFeeEngine.resolveAutomaticFee(
            channel = selectedChannel,
            amount = parsedTxnAmount,
            currency = currency,
            operationType = selectedOpType
        )
    }
    val effectiveFeeAmount = if (modeIndex == 0) autoQuote.totalFee else (amountText.toDoubleOrNull() ?: 0.0)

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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.expenseSoft,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Percent,
                            contentDescription = null,
                            tint = colors.expense,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Text(
                    text = tr(language, "Rekodi Makato ya Mtandao / Benki", "Record Network / Bank Fee"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            OneUiSegmentedTabs(
                options = listOf(
                    tr(language, "Hesabu Otomatiki TZ", "Auto TZ Calculator"),
                    tr(language, "Weka Moja kwa Moja", "Direct Fee")
                ),
                selectedIndex = modeIndex,
                onSelect = { modeIndex = it },
                testTags = listOf("record_fee_mode_auto", "record_fee_mode_direct")
            )

            Text(
                text = tr(language, "Chagua Mtandao wa Simu, Lipa Namba au Benki", "Select Network, Lipa Namba, or Bank"),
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
                        onClick = {
                            selectedChannel = ch
                        },
                        shape = ReUiButtonShape,
                        leadingIcon = {
                            PaymentBrandBadge(
                                channelKey = ch,
                                size = 20.dp
                            )
                        },
                        label = { Text(FormatUtils.localizedMethod(ch, language), maxLines = 1) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            if (modeIndex == 0) {
                Text(
                    text = tr(language, "Aina ya Huduma (Makato Tofauti)", "Service Type (Distinct Tariff)"),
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
                    FeeOperationType.entries.forEach { op ->
                        val opIcon = when (op) {
                            FeeOperationType.CASH_OUT -> Icons.Rounded.Payments
                            FeeOperationType.PAY_LIPA_NAMBA -> Icons.Rounded.QrCode2
                            else -> Icons.AutoMirrored.Rounded.Send
                        }
                        FilterChip(
                            selected = selectedOpType == op,
                            onClick = { selectedOpType = op },
                            shape = ReUiButtonShape,
                            leadingIcon = {
                                Icon(
                                    imageVector = opIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(TanzaniaTariffSchedule.shortOperationLabel(op, language), maxLines = 1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("record_fee_op_${op.name.lowercase(Locale.ROOT)}")
                        )
                    }
                }

                OutlinedTextField(
                    value = txnAmountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            txnAmountText = input
                        }
                    },
                    label = { Text("${tr(language, "Kiasi cha Muamala", "Transaction Amount")} ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = OneUiFieldShape,
                    colors = oneUiTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("record_fee_txn_amount_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickTxnAmounts.forEach { preset ->
                        FilterChip(
                            selected = kotlin.math.abs(parsedTxnAmount - preset) < 0.01,
                            onClick = { txnAmountText = FormatUtils.formatEditableAmount(preset, currency) },
                            shape = CircleShape,
                            label = { Text(FormatUtils.formatCompactMoney(preset, currency), maxLines = 1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                // Live Auto-Calculated Shilling Breakdown Banner
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.expenseSoft,
                    border = BorderStroke(1.dp, colors.expense.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("record_fee_auto_quote_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.expense,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tr(language, "Makato ya Kiotomatiki", "Auto-Calculated Fee"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.expense
                                )
                            }
                            Text(
                                text = FormatUtils.formatMoney(autoQuote.totalFee, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.expense
                            )
                        }
                        val detailLine = when {
                            selectedOpType == FeeOperationType.PAY_LIPA_NAMBA -> tr(
                                language,
                                "Lipa kwa Namba (malipo ya bidhaa) ni BURE (TSh 0) · Ukikatwa ada ya kutoa au makato maalum, chagua 'Kutoa Pesa' au 'Weka Moja kwa Moja'.",
                                "Lipa kwa Namba (merchant payment) is FREE (TZS 0) · For cash-out or custom merchant fees, select 'Cash-Out' or 'Manual Entry'."
                            )
                            autoQuote.governmentLevy > 0.0 -> tr(
                                language,
                                "Ada ya mtandao ${FormatUtils.formatMoney(autoQuote.operatorFee, currency)} + Tozo ${FormatUtils.formatMoney(autoQuote.governmentLevy, currency)}",
                                "Operator fee ${FormatUtils.formatMoney(autoQuote.operatorFee, currency)} + Levy ${FormatUtils.formatMoney(autoQuote.governmentLevy, currency)}"
                            )
                            else -> tr(
                                language,
                                "${TanzaniaTariffSchedule.operationLabel(selectedOpType, language)} · ${FormatUtils.localizedMethod(selectedChannel, language)}",
                                "${TanzaniaTariffSchedule.operationLabel(selectedOpType, language)} · ${FormatUtils.localizedMethod(selectedChannel, language)}"
                            )
                        }
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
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
                            label = { Text(FormatUtils.formatCompactMoney(preset, currency), maxLines = 1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = {
                    Text(
                        tr(
                            language,
                            "Maelezo (Hiari)",
                            "Note (Optional)"
                        )
                    )
                },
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

            Button(
                onClick = {
                    if (effectiveFeeAmount > 0.0) {
                        val finalDesc = description.trim().ifBlank {
                            if (modeIndex == 0) {
                                "${TanzaniaTariffSchedule.shortOperationLabel(selectedOpType, language)} · ${FormatUtils.localizedMethod(selectedChannel, language)} (${FormatUtils.formatCompactMoney(parsedTxnAmount, currency)})"
                            } else {
                                "${tr(language, "Makato ya", "Fee for")} ${FormatUtils.localizedMethod(selectedChannel, language)}"
                            }
                        }
                        onConfirm(effectiveFeeAmount, selectedChannel, finalDesc, date)
                    }
                },
                enabled = effectiveFeeAmount > 0.0,
                shape = ReUiButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("record_fee_confirm_btn")
            ) {
                Text(
                    text = if (effectiveFeeAmount > 0.0) {
                        "${tr(language, "Hifadhi Makato", "Save Fee")} · ${FormatUtils.formatCompactMoney(effectiveFeeAmount, currency)}"
                    } else {
                        tr(language, "Hifadhi Makato", "Save Fee")
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

