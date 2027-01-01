package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.components.MengiMotion
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.VaultListRowReveal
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsReport
import tz.mengidata.app.data.accounting.CategoryBreakdownItem
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.PartyDirectoryEngine
import tz.mengidata.app.data.accounting.PartyRole
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.SavingsRecordEngine
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.ui.components.AutoCategoryMatchPill
import tz.mengidata.app.ui.components.UniqueHandleStatusBar
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AdaptiveBentoPane
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.CategoryManagerSheet
import tz.mengidata.app.ui.components.CompactCategoryPickerField
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.HeroDashboardCard
import tz.mengidata.app.ui.components.HeroDashboardEyebrow
import tz.mengidata.app.ui.components.HeroStatusCapsule
import tz.mengidata.app.ui.components.LuxuryDialogContent
import tz.mengidata.app.ui.components.LuxuryOptionPill
import tz.mengidata.app.ui.components.LuxuryRotatingChevron
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.ModernSearchBar
import tz.mengidata.app.ui.components.OneUiDialogShape
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiFloatingFab
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.ReUiButtonShape
import tz.mengidata.app.ui.components.ReUiDropdownShape
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PendingPaymentUpdateSheet
import tz.mengidata.app.ui.components.PendingTransactionEditorSheet
import tz.mengidata.app.ui.components.PendingConversationListCard
import tz.mengidata.app.ui.components.PendingTransactionDetailPopup
import tz.mengidata.app.ui.components.PendingTransactionsSummaryCard
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.QuickCategoryIconColorPickerDialog
import tz.mengidata.app.ui.components.RecognizedNameSuggestionsBar
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.accessibleCategoryAccent
import tz.mengidata.app.ui.components.bucketVisualColors
import tz.mengidata.app.ui.components.categoryAnalyticsLazyItems
import tz.mengidata.app.ui.components.categoryIconForKey
import tz.mengidata.app.ui.components.categoryIconForName
import tz.mengidata.app.ui.components.luxuryPressScale
import tz.mengidata.app.ui.components.luxurySpecularTopEdge
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.components.rememberLuxuryHaptic
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.heroDashboardBrush
import tz.mengidata.app.viewmodel.PastMonthSummary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    pendingTransactions: List<PendingTransactionEntity> = emptyList(),
    categories: List<TransactionCategoryEntity>,
    categoryAnalytics: CategoryAnalyticsReport? = null,
    knownParties: List<PartySummary> = emptyList(),
    selectedPeriod: PeriodFilter,
    selectedPastMonthKey: String = FormatUtils.previousMonthKey(),
    completedPastMonths: List<PastMonthSummary> = emptyList(),
    dependsBalance: Double = 0.0,
    currency: String,
    language: AppLanguage,
    openEditorTrigger: Int,
    initialTabRequestTrigger: Int = 0,
    initialTabRequest: String = "list",
    initialPendingFilterRequest: String = "all",
    onSelectPeriod: (PeriodFilter) -> Unit,
    onSelectPastMonth: (String) -> Unit = {},
    onSaveTransaction: (TransactionEntity, Double?) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit = {},
    onShareTransactionReceipt: (TransactionEntity) -> Unit = {},
    onDeleteTransaction: (String) -> Unit,
    onSavePendingTransaction: (PendingTransactionEntity) -> Unit = {},
    onRecordPendingPayment: (id: String, addedAmount: Double, markFull: Boolean) -> Unit = { _, _, _ -> },
    onCompletePendingTransaction: (String) -> Unit = {},
    onDeletePendingTransaction: (String) -> Unit = {},
    onSaveCategory: (TransactionCategoryEntity, previousName: String?) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onRestoreDefaultCategories: () -> Unit = {},
    onExportStatementPdf: (PeriodFilter) -> Unit = {},
    onExportTransactionsCsv: () -> Unit,
    onExportCategoryAnalyticsCsv: (PeriodFilter) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var pendingSearch by remember { mutableStateOf("") }
    var pendingFilter by remember { mutableStateOf("all") } // "all" | "income" | "expense" | "unpaid" | "partial" | "full" | "overdue"
    var pendingCategoryFilter by remember { mutableStateOf<String?>(null) }
    var showPendingCategoryPop by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf("all") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var showCategoryStrip by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf("list") } // "list" | "pending" | "analytics"
    var expandOldLedgerGroups by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialTabRequestTrigger) {
        if (initialTabRequestTrigger > 0) {
            activeTab = initialTabRequest
            if (initialTabRequest == "pending") {
                pendingFilter = initialPendingFilterRequest
            }
        }
    }
    var editingTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var showEditor by remember(openEditorTrigger) { mutableStateOf(openEditorTrigger > 0) }
    var editingPending by remember { mutableStateOf<PendingTransactionEntity?>(null) }
    var showPendingEditor by remember { mutableStateOf(false) }
    var inspectingPendingId by remember { mutableStateOf<String?>(null) }
    var paymentUpdatingPending by remember { mutableStateOf<PendingTransactionEntity?>(null) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var categoryManagerInitialType by remember { mutableStateOf("expense") }
    var pendingDeleteTxnId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteWaitingId by remember { mutableStateOf<String?>(null) }

    var analyticsShowExpense by remember { mutableStateOf(true) }
    var customizingAnalyticsItem by remember { mutableStateOf<CategoryBreakdownItem?>(null) }
    var analyticsLocalIconOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var analyticsLocalColorOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val periodPendingTransactions = remember(pendingTransactions, selectedPeriod, selectedPastMonthKey) {
        if (selectedPeriod == PeriodFilter.ALL) {
            pendingTransactions
        } else {
            val resolvedPast = FormatUtils.resolvePastMonthKey(selectedPastMonthKey)
            pendingTransactions.filter { item ->
                val pDate = item.expectedDate.ifBlank { item.createdAt.take(10) }
                FormatUtils.isDateInPeriod(pDate, selectedPeriod, resolvedPast)
            }
        }
    }

    val filteredPending = remember(activeTab, periodPendingTransactions, pendingSearch, pendingFilter, pendingCategoryFilter, language) {
        if (activeTab != "pending") return@remember emptyList()
        val q = pendingSearch.trim().lowercase()
        periodPendingTransactions.filter { item ->
            val filterOk = when (pendingFilter) {
                "income" -> item.isIncome
                "expense" -> !item.isIncome
                "unpaid" -> item.isUnpaid
                "partial" -> item.isPartiallyPaid
                "full" -> item.isFullyPaid
                "overdue" -> item.isOverdue
                else -> true
            }
            val catOk = pendingCategoryFilter == null ||
                item.category.trim().equals(pendingCategoryFilter, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                item.description.lowercase().contains(q) ||
                item.details.lowercase().contains(q) ||
                item.party.lowercase().contains(q) ||
                item.phoneNumber.lowercase().contains(q) ||
                item.location.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                FormatUtils.localizedCategory(item.category, language).lowercase().contains(q) ||
                item.expectedDate.contains(q)
            filterOk && catOk && queryOk
        }
    }

    val categoryLookup = remember(categories) {
        categories.associateBy { "${it.type}:${it.name.trim().lowercase()}" }
    }

    val usedCategoryNames = remember(transactions, categories, showCategoryManager) {
        if (!showCategoryManager) return@remember emptyList()
        val fromTxns = transactions.map { it.category.trim() }.filter { it.isNotBlank() }
        val fromDb = categories.map { it.name.trim() }.filter { it.isNotBlank() }
        (fromTxns + fromDb).distinct()
    }

    val effectivePastMonths = remember(completedPastMonths, transactions, language, selectedPeriod) {
        if (selectedPeriod != PeriodFilter.LAST_MONTHS) return@remember completedPastMonths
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

    // Prefer the ViewModel's pre-computed background Dispatchers.Default CategoryAnalyticsReport
    // so opening Ledger -> Analytics is 0ms instant with zero main-thread blocking!
    val analyticsReport = categoryAnalytics ?: remember(transactions, categories, selectedPeriod, selectedPastMonthKey, activeTab) {
        if (activeTab == "analytics") {
            CategoryAnalyticsEngine.analyze(transactions, categories, selectedPeriod, selectedPastMonthKey)
        } else {
            null
        }
    }

    val analyticsRawItems = remember(analyticsReport, analyticsShowExpense) {
        if (analyticsReport == null) emptyList()
        else if (analyticsShowExpense) analyticsReport.realExpenseBreakdown.ifEmpty { analyticsReport.expenseBreakdown }
        else analyticsReport.realIncomeBreakdown.ifEmpty { analyticsReport.incomeBreakdown }
    }
    val analyticsVisibleItems = remember(analyticsRawItems, analyticsLocalIconOverrides, analyticsLocalColorOverrides) {
        if (analyticsLocalIconOverrides.isEmpty() && analyticsLocalColorOverrides.isEmpty()) {
            analyticsRawItems.take(40)
        } else {
            analyticsRawItems.take(40).map { item ->
                val key = "${item.type}:${item.categoryName.lowercase()}"
                item.copy(
                    iconKey = analyticsLocalIconOverrides[key] ?: item.iconKey,
                    colorHex = analyticsLocalColorOverrides[key] ?: item.colorHex
                )
            }
        }
    }

    val savingsTotalCount = remember(transactions, selectedPeriod, selectedPastMonthKey) {
        transactions.count {
            SavingsRecordEngine.isSavingsVisibleForLedgerPeriod(
                txnDate = it.date,
                selectedPeriod = selectedPeriod,
                selectedPastMonthKey = selectedPastMonthKey
            ) && (
                AutoAccountingEngine.isSavingsTransaction(it) ||
                    AutoAccountingEngine.classifyTransaction(it) == AutoBucket.SAVINGS
                )
        }
    }

    val filtered = remember(transactions, search, typeFilter, categoryFilter, selectedPeriod, selectedPastMonthKey, language) {
        val q = search.trim().lowercase()
        transactions.filter { txn ->
            val inPeriod = if (typeFilter == "savings") {
                SavingsRecordEngine.isSavingsVisibleForLedgerPeriod(
                    txnDate = txn.date,
                    selectedPeriod = selectedPeriod,
                    selectedPastMonthKey = selectedPastMonthKey
                )
            } else {
                FormatUtils.isDateInPeriod(txn.date, selectedPeriod, selectedPastMonthKey)
            }
            if (!inPeriod) return@filter false
            val isInternal = AutoAccountingEngine.isWalletTransfer(txn) || AutoAccountingEngine.isWalletBalanceSync(txn)
            val matchesType = when (typeFilter) {
                "all" -> true
                "income" -> !isInternal && txn.isIncome
                "direct" -> !isInternal && txn.source != "bill" && !AutoAccountingEngine.isSavingsTransaction(txn) && !AutoAccountingEngine.isHouseholdTransaction(txn)
                "expense" -> !isInternal && !txn.isIncome && AutoAccountingEngine.classifyTransaction(txn) == AutoBucket.EXPENSE
                "household" -> !isInternal && (AutoAccountingEngine.isHouseholdTransaction(txn) || AutoAccountingEngine.classifyTransaction(txn) == AutoBucket.HOUSEHOLD_BILL)
                "personal" -> !isInternal && !txn.isIncome && !AutoAccountingEngine.isHouseholdTransaction(txn) && !AutoAccountingEngine.isSavingsTransaction(txn)
                "bill" -> !isInternal && (AutoAccountingEngine.classifyTransaction(txn) == AutoBucket.BILL || (txn.source == "bill" && !AutoAccountingEngine.isHouseholdTransaction(txn)))
                "savings" -> !isInternal && (AutoAccountingEngine.isSavingsTransaction(txn) || AutoAccountingEngine.classifyTransaction(txn) == AutoBucket.SAVINGS)
                "transfers" -> isInternal
                else -> true
            }
            if (!matchesType) return@filter false
            val effectiveCat = txn.category.trim().ifBlank {
                when {
                    txn.isIncome -> "Mapato mengine"
                    AutoAccountingEngine.isHouseholdTransaction(txn) -> AutoAccountingEngine.HOUSEHOLD_CATEGORY
                    AutoAccountingEngine.isSavingsTransaction(txn) -> "Akiba"
                    else -> "Matumizi mengine"
                }
            }
            val matchesCategory = categoryFilter == null ||
                effectiveCat.equals(categoryFilter, ignoreCase = true) ||
                UniqueIdentityGuard.isSameCategoryIdentity(effectiveCat, categoryFilter!!)
            if (!matchesCategory) return@filter false
            q.isEmpty() ||
                txn.description.lowercase().contains(q) ||
                txn.party.lowercase().contains(q) ||
                txn.category.lowercase().contains(q) ||
                FormatUtils.localizedCategory(txn.category, language).lowercase().contains(q) ||
                txn.reference.lowercase().contains(q)
        }
    }

    val groupedByDate = remember(activeTab, filtered) {
        if (activeTab != "list") return@remember emptyList()
        filtered
            .groupBy { it.date.ifBlank { FormatUtils.todayIso() } }
            .entries
            .sortedByDescending { it.key }
            .map { it.key to it.value }
    }

    val ledgerTodayIso = FormatUtils.todayIso()
    val autoExpandOldLedger = search.isNotBlank() || selectedPeriod == PeriodFilter.LAST_MONTHS
    val (recentGroups, oldGroups) = remember(groupedByDate, ledgerTodayIso, autoExpandOldLedger) {
        if (autoExpandOldLedger) {
            groupedByDate to emptyList()
        } else {
            groupedByDate.partition { (dateIso, _) ->
                !tz.mengidata.app.data.accounting.WalletEngine.isOldRecordDate(dateIso, ledgerTodayIso)
            }
        }
    }

    val ledgerTotals = remember(activeTab, filtered) {
        if (activeTab != "list") return@remember tz.mengidata.app.data.accounting.WalletEngine.LedgerHeroTotals()
        tz.mengidata.app.data.accounting.WalletEngine.computeLedgerHeroTotals(filtered)
    }
    val realIn = ledgerTotals.realIn
    val savingsIn = ledgerTotals.savingsIn
    val realOut = ledgerTotals.realOut
    val savingsOut = ledgerTotals.savingsOut
    val transferVol = ledgerTotals.transferVolume
    val balanceSyncNet = ledgerTotals.balanceSyncNet
    val openPendingIncoming = remember(activeTab, periodPendingTransactions) {
        if (activeTab != "list") return@remember emptyList()
        periodPendingTransactions.filter { it.isIncome && !it.isFullyPaid }.sortedBy { it.expectedDate }
    }
    val colors = LocalMengiColors.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                OneUiScreenHeader(
                    title = tr(language, "Miamala", "Transactions"),
                    trailing = {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        categoryManagerInitialType = "expense"
                                        showCategoryManager = true
                                    },
                                    modifier = Modifier.testTag("txns_manage_categories_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Category,
                                        contentDescription = tr(language, "Simamia Makundi", "Manage Categories"),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onExportStatementPdf(selectedPeriod) },
                                    modifier = Modifier.testTag("txns_export_statement_pdf_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = tr(language, "Pakua Taarifa PDF", "Export Statement PDF"),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                val csvHaptic = rememberLuxuryHaptic()
                                val csvInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = {
                                        csvHaptic(false)
                                        if (activeTab == "analytics") {
                                            onExportCategoryAnalyticsCsv(selectedPeriod)
                                        } else {
                                            onExportTransactionsCsv()
                                        }
                                    },
                                    interactionSource = csvInteraction,
                                    shape = CircleShape,
                                    color = if (colors.isDark) Color(0xFF222227) else Color(0xFF353A46),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 36.dp)
                                        .padding(end = 2.dp)
                                        .luxuryPressScale(csvInteraction, pressedScale = 0.94f)
                                        .luxurySpecularTopEdge(18.dp, 0.22f)
                                        .testTag("txns_screen_export_csv_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.TableChart,
                                            contentDescription = null,
                                            tint = Color(0xFFFFFFFF),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (activeTab == "analytics") {
                                                tr(language, "CSV", "CSV")
                                            } else {
                                                "CSV"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFFFFF),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }

            item(key = "view_mode_switcher") {
                OneUiSegmentedTabs(
                    options = listOf(
                        tr(language, "Ledger (${filtered.size})", "Ledger (${filtered.size})"),
                        tr(language, "Inayosubiri (${periodPendingTransactions.size})", "Pending (${periodPendingTransactions.size})"),
                        tr(language, "Makundi", "Analytics")
                    ),
                    selectedIndex = when (activeTab) {
                        "list" -> 0
                        "pending" -> 1
                        else -> 2
                    },
                    onSelect = { idx ->
                        activeTab = when (idx) {
                            0 -> "list"
                            1 -> "pending"
                            else -> "analytics"
                        }
                    },
                    testTags = listOf("txns_tab_list", "txns_tab_pending", "txns_tab_analytics")
                )
            }

            item(key = "ledger_period_selector") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PeriodSelectorRow(
                        selected = selectedPeriod,
                        language = language,
                        onSelect = onSelectPeriod
                    )
                    val perf = LocalDevicePerformance.current
                    AnimatedVisibility(
                        visible = selectedPeriod == PeriodFilter.LAST_MONTHS,
                        enter = MengiMotion.luxuryExpandEnter(perf.animationScale),
                        exit = MengiMotion.luxuryExpandExit(perf.animationScale)
                    ) {
                        PastMonthSelectorRow(
                            months = effectivePastMonths,
                            selectedMonthKey = selectedPastMonthKey,
                            onSelectMonth = onSelectPastMonth
                        )
                    }
                }
            }

            if (activeTab == "pending") {
                item(key = "pending_summary", contentType = "pending_summary") {
                    PendingTransactionsSummaryCard(
                        pendingItems = periodPendingTransactions,
                        currency = currency,
                        language = language
                    )
                }

                item(key = "pending_search_and_filters", contentType = "pending_search") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModernSearchBar(
                            value = pendingSearch,
                            onValueChange = { pendingSearch = it },
                            placeholder = tr(language, "Tafuta...", "Search..."),
                            inputTestTag = "pending_txns_search_input",
                            clearContentDescription = tr(language, "Futa utafutaji", "Clear search"),
                            matchCount = filteredPending.size
                        )

                        val pIncomeCount = remember(periodPendingTransactions) { periodPendingTransactions.count { it.isIncome } }
                        val pExpenseCount = remember(periodPendingTransactions) { periodPendingTransactions.count { !it.isIncome } }
                        val pUnpaidCount = remember(periodPendingTransactions) { periodPendingTransactions.count { it.isUnpaid } }
                        val pPartialCount = remember(periodPendingTransactions) { periodPendingTransactions.count { it.isPartiallyPaid } }
                        val pFullCount = remember(periodPendingTransactions) { periodPendingTransactions.count { it.isFullyPaid } }
                        val pOverdueCount = remember(periodPendingTransactions) { periodPendingTransactions.count { it.isOverdue } }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                "all" to tr(language, "Zote (${periodPendingTransactions.size})", "All (${periodPendingTransactions.size})"),
                                "income" to tr(language, "Kuingia ($pIncomeCount)", "Incoming ($pIncomeCount)"),
                                "expense" to tr(language, "Kulipa ($pExpenseCount)", "Outgoing ($pExpenseCount)"),
                                "unpaid" to tr(language, "Hajalipa ($pUnpaidCount)", "Unpaid ($pUnpaidCount)"),
                                "partial" to tr(language, "Nusu ($pPartialCount)", "Partial ($pPartialCount)"),
                                "full" to tr(language, "Kamili ($pFullCount)", "Paid Full ($pFullCount)"),
                                "overdue" to tr(language, "Zimechelewa ($pOverdueCount)", "Overdue ($pOverdueCount)")
                            ).forEach { (key, label) ->
                                LedgerSolidFilterPill(
                                    label = label,
                                    selected = pendingFilter == key,
                                    onClick = { pendingFilter = key },
                                    modifier = Modifier.testTag("pending_filter_$key")
                                )
                            }

                            // Crisp Category Filter Pill on Pending Transactions Tab
                            val pendingHaptic = rememberLuxuryHaptic()
                            val perf = LocalDevicePerformance.current
                            val animOn = perf.animationScale > 0.01f
                            val catActive = showPendingCategoryPop || pendingCategoryFilter != null
                            val catBg by animateColorAsState(
                                targetValue = when {
                                    catActive && colors.isDark -> Color(0xFF2C2C30)
                                    catActive -> Color(0xFF161C2B)
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                animationSpec = if (!animOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                                label = "pending_cat_bg"
                            )
                            val catBorder by animateColorAsState(
                                targetValue = if (catActive) MaterialTheme.colorScheme.primary else colors.cardBorder,
                                animationSpec = if (!animOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                                label = "pending_cat_border"
                            )
                            val catFg = if (catActive) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
                            val catInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    pendingHaptic(true)
                                    showPendingCategoryPop = true
                                },
                                interactionSource = catInteraction,
                                shape = CircleShape,
                                color = catBg,
                                border = BorderStroke(1.dp, catBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 38.dp)
                                    .luxuryPressScale(catInteraction, pressedScale = 0.945f)
                                    .luxurySpecularTopEdge(19.dp, if (catActive) 0.22f else if (colors.isDark) 0.09f else 0.30f)
                                    .testTag("pending_category_pop_filter_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Category,
                                        contentDescription = null,
                                        tint = catFg,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (pendingCategoryFilter != null) {
                                            FormatUtils.localizedCategory(pendingCategoryFilter!!, language) + " ▾"
                                        } else {
                                            tr(language, "Makundi ▾", "Categories ▾")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (catActive) FontWeight.Bold else FontWeight.SemiBold,
                                        color = catFg,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (pendingCategoryFilter != null) {
                                val clearInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = {
                                        pendingHaptic(false)
                                        pendingCategoryFilter = null
                                    },
                                    interactionSource = clearInteraction,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 38.dp)
                                        .luxuryPressScale(clearInteraction, pressedScale = 0.945f)
                                        .luxurySpecularTopEdge(19.dp, if (colors.isDark) 0.09f else 0.30f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = FormatUtils.localizedCategory(pendingCategoryFilter!!, language),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = tr(language, "Ondoa kichujio", "Clear filter"),
                                            tint = colors.expense,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (showPendingCategoryPop) {
                            val pendingFilterCats = remember(categories, pendingFilter) {
                                when (pendingFilter) {
                                    "income" -> categories.filter { it.isIncome }
                                    "expense" -> categories.filter { !it.isIncome }
                                    else -> categories
                                }.ifEmpty { CategoryAnalyticsEngine.defaultCategories() }
                            }
                            tz.mengidata.app.ui.components.CompactCategoryGridPopDialog(
                                title = tr(language, "Chuja Inayosubiri kwa Kundi", "Filter Pending by Category"),
                                categories = pendingFilterCats,
                                selectedCategoryName = pendingCategoryFilter ?: "",
                                language = language,
                                onSelectCategory = { picked ->
                                    pendingCategoryFilter = if (pendingCategoryFilter.equals(picked, ignoreCase = true)) null else picked
                                    showPendingCategoryPop = false
                                },
                                onOpenCategoryManager = {
                                    showPendingCategoryPop = false
                                    categoryManagerInitialType = if (pendingFilter == "expense") "expense" else "income"
                                    showCategoryManager = true
                                },
                                onDismiss = { showPendingCategoryPop = false }
                            )
                        }
                    }
                }

                if (filteredPending.isEmpty()) {
                    item(key = "pending_empty", contentType = "pending_empty") {
                        EmptyStateCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = tr(language, "Hakuna malipo yanayosubiri", "No pending payments"),
                            actionLabel = tr(language, "Ongeza", "Add"),
                            onAction = {
                                editingPending = null
                                showPendingEditor = true
                            }
                        )
                    }
                } else {
                    item(
                        key = "pending_conversation_list",
                        contentType = "pending_conversation_list"
                    ) {
                        PendingConversationListCard(
                            items = filteredPending,
                            currency = currency,
                            language = language,
                            onSelectItem = { selected -> inspectingPendingId = selected.id }
                        )
                    }
                }
            } else if (activeTab == "analytics" && analyticsReport != null) {
                categoryAnalyticsLazyItems(
                    report = analyticsReport,
                    showExpense = analyticsShowExpense,
                    onSelectShowExpense = { analyticsShowExpense = it },
                    visibleItems = analyticsVisibleItems,
                    totalCategoryCount = analyticsRawItems.size,
                    currency = currency,
                    language = language,
                    onCategoryClick = { catName, catType ->
                        categoryFilter = catName
                        typeFilter = if (catType == "income") "income" else "all"
                        activeTab = "list"
                    },
                    onCustomizeItem = { item -> customizingAnalyticsItem = item },
                    onManageCategories = {
                        categoryManagerInitialType = if (analyticsShowExpense) "expense" else "income"
                        showCategoryManager = true
                    },
                    onExportCategoryCsv = { onExportCategoryAnalyticsCsv(selectedPeriod) }
                )
            } else {
                // Obsidian Jet Black · Smoke Grey Ledger Hero Card + Pending Incoming Banner (Bento 2-col on >= 740.dp)
                item(key = "summary_strip") {
                    val perf = LocalDevicePerformance.current
                    val animationsActive = perf.animationScale > 0.01f
                    val isAllMode = typeFilter == "all"
                    val isTransferMode = typeFilter == "transfers"
                    val isSavingsMode = typeFilter == "savings"
                    val isOutOnlyMode = typeFilter in setOf("expense", "bill", "household", "personal", "direct")
                    val isIncomeOnlyMode = typeFilter == "income"

                    val heroTitle = when {
                        isTransferMode -> tr(language, "UHAMISHO", "TRANSFERS")
                        isSavingsMode -> tr(language, "AKIBA", "SAVINGS")
                        isOutOnlyMode -> tr(language, "KUTOKA", "MONEY OUT")
                        isIncomeOnlyMode -> tr(language, "KUINGIA", "MONEY IN")
                        else -> tr(language, "SALIO LA LEDGER", "LEDGER BALANCE")
                    }
                    val heroAmount = when {
                        isTransferMode -> transferVol
                        isSavingsMode -> tz.mengidata.app.data.accounting.FinancialMathEngine.subtractMoney(savingsOut, savingsIn)
                        isOutOnlyMode -> realOut
                        isIncomeOnlyMode -> realIn
                        else -> ledgerTotals.walletBalance
                    }
                    val displayIn = if (isAllMode) ledgerTotals.allCashIn else realIn
                    val displayOut = if (isAllMode) ledgerTotals.allCashOut else realOut
                    val barLeftVal = when {
                        isTransferMode -> transferVol
                        isSavingsMode -> savingsOut
                        else -> displayIn
                    }
                    val barRightVal = when {
                        isTransferMode -> kotlin.math.abs(balanceSyncNet)
                        isSavingsMode -> savingsIn
                        else -> displayOut
                    }
                    val flowTotal = (barLeftVal + barRightVal).coerceAtLeast(1.0)
                    val inShare by animateFloatAsState(
                        targetValue = (barLeftVal / flowTotal).toFloat().coerceIn(0f, 1f),
                        animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                        label = "ledger_in_share"
                    )
                    val outShare by animateFloatAsState(
                        targetValue = (barRightVal / flowTotal).toFloat().coerceIn(0f, 1f),
                        animationSpec = if (!animationsActive) snap() else MengiMotion.spatialSpring(),
                        label = "ledger_out_share"
                    )
                    val showPendingBanner = openPendingIncoming.isNotEmpty() && (typeFilter == "all" || typeFilter == "income")
                    val heroCard: @Composable () -> Unit = {
                        PremiumReveal(delayMillis = 0) {
                            HeroDashboardCard(
                                modifier = Modifier.testTag("ledger_summary_hero_card")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HeroDashboardEyebrow(
                                        icon = when {
                                            isSavingsMode -> Icons.Rounded.Savings
                                            isTransferMode -> Icons.Rounded.SwapHoriz
                                            else -> Icons.Rounded.AccountBalanceWallet
                                        },
                                        text = heroTitle,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    HeroStatusCapsule(
                                        text = tr(language, "${filtered.size} miamala", "${filtered.size} entries")
                                    )
                                }

                                AnimatedMoneyText(
                                    amount = heroAmount,
                                    currency = currency,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color(0xFFFFFFFF)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    when {
                                        isTransferMode -> {
                                            LedgerHeroStatTile(
                                                icon = Icons.Rounded.ArrowUpward,
                                                iconTint = Color(0xFF7FD9B3),
                                                label = tr(language, "Uhamisho wa Ndani", "Internal Transfers"),
                                                value = FormatUtils.formatMoney(transferVol, currency),
                                                valueColor = Color(0xFFFFFFFF),
                                                modifier = Modifier.weight(1f)
                                            )
                                            val syncSign = if (balanceSyncNet >= 0.0) "+" else "-"
                                            LedgerHeroStatTile(
                                                icon = Icons.Rounded.AccountBalanceWallet,
                                                iconTint = Color(0xFFF49AA8),
                                                label = tr(language, "Marekebisho (Sync)", "Balance Sync"),
                                                value = "$syncSign${FormatUtils.formatMoney(kotlin.math.abs(balanceSyncNet), currency)}",
                                                valueColor = Color(0xFFFFFFFF),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        isSavingsMode -> {
                                            LedgerHeroStatTile(
                                                icon = Icons.Rounded.Savings,
                                                iconTint = Color(0xFF7FD9B3),
                                                label = tr(language, "Imewekwa Akiba", "Saved In"),
                                                value = FormatUtils.formatMoney(savingsOut, currency),
                                                valueColor = Color(0xFFFFFFFF),
                                                modifier = Modifier.weight(1f)
                                            )
                                            LedgerHeroStatTile(
                                                icon = Icons.Rounded.ArrowDownward,
                                                iconTint = Color(0xFFF49AA8),
                                                label = tr(language, "Imetolewa Akiba", "Withdrawn"),
                                                value = FormatUtils.formatMoney(savingsIn, currency),
                                                valueColor = Color(0xFFFFFFFF),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        else -> {
                                            LedgerHeroStatTile(
                                                icon = Icons.Rounded.ArrowDownward,
                                                iconTint = Color(0xFF7FD9B3),
                                                label = tr(language, "Kuingia", "Money In"),
                                                value = "+" + FormatUtils.formatMoney(displayIn, currency),
                                                valueColor = Color(0xFFFFFFFF),
                                                modifier = Modifier.weight(1f)
                                            )
                                            LedgerHeroStatTile(
                                                icon = Icons.Rounded.ArrowUpward,
                                                iconTint = Color(0xFFF49AA8),
                                                label = tr(language, "Kutoka", "Money Out"),
                                                value = "-" + FormatUtils.formatMoney(displayOut, currency),
                                                valueColor = Color(0xFFFFFFFF),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                if (isAllMode && kotlin.math.abs(ledgerTotals.dependsBalance) > 0.005) {
                                    Text(
                                        text = "Ledger: ${FormatUtils.formatMoney(ledgerTotals.totalCashWithDepends, currency)} · Depends: ${FormatUtils.formatMoney(ledgerTotals.dependsBalance, currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFC8C8CE),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("ledger_hero_depends_reconcile_note")
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.36f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (inShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(inShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF7FD9B3))
                                            )
                                        }
                                        if (outShare > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(outShare)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFEF5370))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showPendingBanner) {
                        val pendingInRemaining = remember(openPendingIncoming) {
                            openPendingIncoming.sumOf { it.remainingAmount }
                        }
                        val pendingInReceived = remember(periodPendingTransactions) {
                            periodPendingTransactions.filter { it.isIncome }.sumOf { it.effectivePaidAmount }
                        }
                        AdaptiveBentoPane(
                            breakpoint = 740.dp,
                            leftWeight = 1.15f,
                            rightWeight = 0.85f,
                            first = heroCard,
                            second = {
                                MengiCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ledger_pending_income_card"),
                                    onClick = {
                                        pendingFilter = "income"
                                        activeTab = "pending"
                                    },
                                    contentPadding = 16.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(colors.incomeSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = colors.income,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = tr(language, "Inayosubiri Kuingia", "Pending Incoming"),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = tr(
                                                        language,
                                                        "Imepokea ${FormatUtils.formatCompactMoney(pendingInReceived, currency)} · Bado ${FormatUtils.formatCompactMoney(pendingInRemaining, currency)}",
                                                        "Received ${FormatUtils.formatCompactMoney(pendingInReceived, currency)} · Left ${FormatUtils.formatCompactMoney(pendingInRemaining, currency)}"
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        StatusPill(
                                            text = tr(language, "${openPendingIncoming.size} Mapato", "${openPendingIncoming.size} Income"),
                                            containerColor = colors.incomeSoft,
                                            contentColor = colors.income
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        openPendingIncoming.take(2).forEach { item ->
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = colors.subtleSurface,
                                                border = BorderStroke(1.dp, colors.cardBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = item.party.trim().ifBlank { item.description.trim() },
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = tr(
                                                                language,
                                                                "Bado ${FormatUtils.formatCompactMoney(item.remainingAmount, currency)} · ${FormatUtils.formatDateWithTime(item.expectedDate, item.createdAt, language, friendly = true)}",
                                                                "Left ${FormatUtils.formatCompactMoney(item.remainingAmount, currency)} · ${FormatUtils.formatDateWithTime(item.expectedDate, item.createdAt, language, friendly = true)}"
                                                            ),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = "+" + FormatUtils.formatCompactMoney(item.amount, currency),
                                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = colors.income,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    } else {
                        heroCard()
                    }
                }

                item(key = "search_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModernSearchBar(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = tr(language, "Tafuta maelezo, jina, kundi...", "Search description, party, category..."),
                            inputTestTag = "txn_search_input",
                            clearContentDescription = tr(language, "Futa utafutaji", "Clear search"),
                            matchCount = filtered.size
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                "all" to tr(language, "Yote (${transactions.size})", "All (${transactions.size})"),
                                "income" to tr(language, "Mapato", "Income"),
                                "expense" to tr(language, "Matumizi Yangu", "My Expenses"),
                                "household" to tr(language, "Bili ya Nyumbani", "Household Bill"),
                                "personal" to tr(language, "Bili Binafsi", "Personal Bill"),
                                "savings" to tr(language, "Akiba ($savingsTotalCount)", "Savings ($savingsTotalCount)"),
                                "bill" to tr(language, "Bili Zangu", "My Bills"),
                                "direct" to tr(language, "Miamala Pekee", "Direct Only"),
                                "transfers" to tr(language, "Uhamisho / Salio", "Transfers / Sync")
                            ).forEach { (key, label) ->
                                LedgerSolidFilterPill(
                                    label = label,
                                    selected = typeFilter == key,
                                    onClick = { typeFilter = key },
                                    modifier = Modifier.testTag("txn_filter_$key")
                                )
                            }

                            // Spacious Category Filter Pill with vivid icon & active category color
                            val txnHaptic = rememberLuxuryHaptic()
                            val perf = LocalDevicePerformance.current
                            val animOn = perf.animationScale > 0.01f
                            val activeCatMeta = remember(categories, categoryFilter) {
                                categoryFilter?.let { cf ->
                                    categories.firstOrNull { it.name.equals(cf, ignoreCase = true) }
                                }
                            }
                            val catPillActive = showCategoryStrip || categoryFilter != null
                            val activeCatAccent = if (activeCatMeta != null) {
                                tz.mengidata.app.ui.components.accessibleCategoryAccent(activeCatMeta.colorHex)
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                            val catPillBg by animateColorAsState(
                                targetValue = when {
                                    catPillActive -> activeCatAccent
                                    colors.isDark -> Color(0xFF151518)
                                    else -> Color(0xFFFFFFFF)
                                },
                                animationSpec = if (!animOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                                label = "txn_cat_pill_bg"
                            )
                            val catPillBorder by animateColorAsState(
                                targetValue = if (catPillActive) activeCatAccent else colors.cardBorder,
                                animationSpec = if (!animOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                                label = "txn_cat_pill_border"
                            )
                            val catPillFg = if (catPillActive) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurface
                            val catInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    txnHaptic(true)
                                    showCategoryStrip = true
                                },
                                interactionSource = catInteraction,
                                shape = RoundedCornerShape(14.dp),
                                color = catPillBg,
                                border = BorderStroke(if (catPillActive) 1.4.dp else 1.dp, catPillBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 40.dp)
                                    .luxuryPressScale(catInteraction, pressedScale = 0.945f)
                                    .luxurySpecularTopEdge(14.dp, if (catPillActive) 0.22f else if (colors.isDark) 0.09f else 0.30f)
                                    .testTag("txn_category_pop_filter_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = if (activeCatMeta != null) {
                                            tz.mengidata.app.ui.components.categoryIconForKey(activeCatMeta.iconKey)
                                        } else {
                                            Icons.Rounded.Category
                                        },
                                        contentDescription = null,
                                        tint = catPillFg,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = if (categoryFilter != null) {
                                            FormatUtils.localizedCategory(categoryFilter!!, language) + " ▾"
                                        } else {
                                            tr(language, "Makundi ▾", "Categories ▾")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = catPillFg,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (categoryFilter != null) {
                                val clearCatInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = {
                                        txnHaptic(false)
                                        categoryFilter = null
                                    },
                                    interactionSource = clearCatInteraction,
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (colors.isDark) Color(0xFF222227) else Color(0xFFE7EAF0),
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 40.dp)
                                        .luxuryPressScale(clearCatInteraction, pressedScale = 0.945f)
                                        .luxurySpecularTopEdge(14.dp, if (colors.isDark) 0.09f else 0.30f)
                                        .testTag("clear_category_filter_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = FormatUtils.localizedCategory(categoryFilter!!, language),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = tr(language, "Ondoa kichujio", "Clear filter"),
                                            tint = colors.expense,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (showCategoryStrip) {
                            val filterCategories = remember(categories, typeFilter) {
                                val merged = buildList {
                                    val seen = mutableSetOf<String>()
                                    val defaultMap = CategoryAnalyticsEngine.defaultCategories()
                                        .associateBy { it.name.trim().lowercase() }
                                    categories.forEach { cat ->
                                        val key = cat.name.trim().lowercase()
                                        if (key.isNotBlank() && seen.add(key)) add(cat)
                                    }
                                    CategoryAnalyticsEngine.defaultCategories().forEach { def ->
                                        val key = def.name.trim().lowercase()
                                        if (key.isNotBlank() && seen.add(key)) add(def)
                                    }
                                    (FormatUtils.householdBillCategories + FormatUtils.personalBillCategories + FormatUtils.billCategories + FormatUtils.expenseCategories).forEach { name ->
                                        val key = name.trim().lowercase()
                                        if (key.isNotBlank() && seen.add(key)) {
                                            val smartIcon = CategoryAnalyticsEngine.resolveSmartIconKey(name, null)
                                            add(
                                                defaultMap[key] ?: TransactionCategoryEntity(
                                                    id = "txn_filter_$key",
                                                    name = name,
                                                    type = "expense",
                                                    iconKey = smartIcon,
                                                    colorHex = CategoryAnalyticsEngine.uniqueColorHexForIcon(smartIcon)
                                                )
                                            )
                                        }
                                    }
                                }
                                when (typeFilter) {
                                    "income" -> merged.filter { it.isIncome }
                                    "expense", "bill", "household", "personal" -> merged
                                    else -> merged
                                }.ifEmpty { merged }
                            }
                            tz.mengidata.app.ui.components.CompactCategoryGridPopDialog(
                                title = tr(language, "Chuja Miamala kwa Kundi", "Filter Transactions by Category"),
                                categories = filterCategories,
                                selectedCategoryName = categoryFilter ?: "",
                                language = language,
                                onSelectCategory = { picked ->
                                    categoryFilter = if (categoryFilter.equals(picked, ignoreCase = true)) null else picked
                                    showCategoryStrip = false
                                },
                                onOpenCategoryManager = {
                                    showCategoryStrip = false
                                    categoryManagerInitialType = if (typeFilter == "income") "income" else "expense"
                                    showCategoryManager = true
                                },
                                onDismiss = { showCategoryStrip = false }
                            )
                        }
                    }
                }

                if (groupedByDate.isEmpty()) {
                    item(key = "empty") {
                        EmptyStateCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = tr(language, "Hakuna miamala", "No transactions"),
                            actionLabel = tr(language, "Ongeza Muamala", "Add Transaction"),
                            onAction = {
                                editingTxn = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    val renderDateGroup: @Composable (String, List<TransactionEntity>, Modifier) -> Unit = { dateIso, dayTxns, groupModifier ->
                        val dayNet = remember(dayTxns) {
                            var incDec = java.math.BigDecimal.ZERO
                            var outDec = java.math.BigDecimal.ZERO
                            for (t in dayTxns) {
                                if (AutoAccountingEngine.isWalletTransfer(t)) continue
                                val amtDec = tz.mengidata.app.data.accounting.FinancialMathEngine.toSafeDecimal(t.amount)
                                if (amtDec.signum() <= 0) continue
                                if (t.isIncome) incDec = incDec.add(amtDec) else outDec = outDec.add(amtDec)
                            }
                            tz.mengidata.app.data.accounting.FinancialMathEngine.roundMoney(incDec.subtract(outDec))
                        }
                        val friendlyDate = remember(dateIso, language) {
                            FormatUtils.friendlyDateLabel(dateIso, language).uppercase()
                        }
                        val formattedDayNet = remember(dayNet, currency) {
                            (if (dayNet >= 0.0) "+" else "") + FormatUtils.formatMoney(dayNet, currency)
                        }
                        Column(
                            modifier = groupModifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = friendlyDate,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            letterSpacing = 0.6.sp
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.subtleSurface,
                                        border = BorderStroke(0.8.dp, colors.cardBorder)
                                    ) {
                                        Text(
                                            text = "${dayTxns.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (dayNet >= 0.0) colors.incomeSoft else colors.expenseSoft,
                                    border = BorderStroke(
                                        0.75.dp,
                                        (if (dayNet >= 0.0) colors.income else colors.expense).copy(alpha = 0.28f)
                                    )
                                ) {
                                    Text(
                                        text = formattedDayNet,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (dayNet >= 0.0) colors.income else colors.expense,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            MengiCard(contentPadding = 0.dp) {
                                dayTxns.forEachIndexed { index, txn ->
                                    val catMeta = remember(categoryLookup, txn.type, txn.category) {
                                        categoryLookup["${txn.type}:${txn.category.trim().lowercase()}"]
                                    }
                                    VaultListRowReveal(index = index) {
                                        LedgerTransactionRow(
                                            txn = txn,
                                            categoryMeta = catMeta,
                                            currency = currency,
                                            language = language,
                                            onEdit = {
                                                editingTxn = txn
                                                showEditor = true
                                            },
                                            onDuplicate = { onDuplicateTransaction(txn) },
                                            onShareReceipt = { onShareTransactionReceipt(txn) },
                                            onDelete = { pendingDeleteTxnId = txn.id }
                                        )
                                    }
                                    if (index < dayTxns.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 77.dp, end = 16.dp),
                                            thickness = 0.75.dp,
                                            color = colors.cardBorder.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    recentGroups.forEach { (dateIso, dayTxns) ->
                        item(
                            key = "date_group_$dateIso",
                            contentType = "txn_day_group"
                        ) {
                            val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                            renderDateGroup(
                                dateIso,
                                dayTxns,
                                Modifier.animateItem(
                                    fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                                    placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                                    fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                                )
                            )
                        }
                    }

                    if (oldGroups.isNotEmpty()) {
                        item(
                            key = "ledger_old_groups_toggle",
                            contentType = "ledger_old_toggle"
                        ) {
                            val oldTxnCount = remember(oldGroups) { oldGroups.sumOf { it.second.size } }
                            val latestOldDate = oldGroups.firstOrNull()?.first.orEmpty()
                            val toggleHaptic = rememberLuxuryHaptic()
                            val toggleInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    toggleHaptic(false)
                                    expandOldLedgerGroups = !expandOldLedgerGroups
                                },
                                interactionSource = toggleInteraction,
                                shape = RoundedCornerShape(16.dp),
                                color = colors.subtleSurface,
                                border = BorderStroke(1.dp, colors.luxuryGoldBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .luxuryPressScale(toggleInteraction, pressedScale = 0.968f)
                                    .luxurySpecularTopEdge(16.dp, if (colors.isDark) 0.24f else 0.55f, tintColor = colors.luxuryGold)
                                    .testTag("ledger_old_groups_toggle_btn")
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
                                                    "Miamala ya Zamani ($oldTxnCount)",
                                                    "Older Ledger ($oldTxnCount)"
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (expandOldLedgerGroups) {
                                                    tr(
                                                        language,
                                                        "Inaonyesha siku ${oldGroups.size} zilizopita",
                                                        "Showing ${oldGroups.size} past days"
                                                    )
                                                } else {
                                                    tr(
                                                        language,
                                                        "Siku ${oldGroups.size} · Hivi karibuni: ${FormatUtils.friendlyDateLabel(latestOldDate, language)}",
                                                        "${oldGroups.size} past days · Latest: ${FormatUtils.friendlyDateLabel(latestOldDate, language)}"
                                                    )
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
                                                text = if (expandOldLedgerGroups) {
                                                    tr(language, "Funga", "Minimize")
                                                } else {
                                                    tr(language, "Fungua", "Show")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            LuxuryRotatingChevron(
                                                expanded = expandOldLedgerGroups,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                size = 16.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (expandOldLedgerGroups) {
                            oldGroups.forEach { (dateIso, dayTxns) ->
                                item(
                                    key = "date_group_old_$dateIso",
                                    contentType = "txn_day_group"
                                ) {
                                    val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                                    renderDateGroup(
                                        dateIso,
                                        dayTxns,
                                        Modifier.animateItem(
                                            fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                                            placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                                            fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        OneUiFloatingFab(
            icon = Icons.Rounded.Add,
            contentDescription = if (activeTab == "pending") {
                tr(language, "Ongeza muamala unaosubiri", "Add pending transaction")
            } else {
                tr(language, "Ongeza muamala", "Add transaction")
            },
            onClick = {
                if (activeTab == "pending") {
                    editingPending = null
                    showPendingEditor = true
                } else {
                    editingTxn = null
                    showEditor = true
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 96.dp)
                .testTag("add_transaction_fab")
        )
    }

    if (showEditor) {
        TransactionEditorSheet(
            initial = editingTxn,
            existingTransactions = transactions,
            existingPending = pendingTransactions,
            categories = categories,
            knownParties = knownParties,
            dependsBalance = dependsBalance,
            currency = currency,
            language = language,
            onDismiss = {
                showEditor = false
                editingTxn = null
            },
            onOpenCategoryManager = { activeType ->
                categoryManagerInitialType = activeType
                showCategoryManager = true
            },
            onSave = { txn, feeAmount ->
                onSaveTransaction(txn, feeAmount)
                showEditor = false
                editingTxn = null
            },
            onSavePending = { pending ->
                onSavePendingTransaction(pending)
                showEditor = false
                editingTxn = null
            }
        )
    }

    if (showPendingEditor) {
        PendingTransactionEditorSheet(
            initial = editingPending,
            existingPending = pendingTransactions,
            knownParties = knownParties,
            categories = categories,
            currency = currency,
            language = language,
            onOpenCategoryManager = { activeType ->
                categoryManagerInitialType = activeType
                showCategoryManager = true
            },
            onDismiss = {
                showPendingEditor = false
                editingPending = null
            },
            onSave = { item ->
                onSavePendingTransaction(item)
                showPendingEditor = false
                editingPending = null
            }
        )
    }

    customizingAnalyticsItem?.let { target ->
        QuickCategoryIconColorPickerDialog(
            item = target,
            language = language,
            onApply = { newIconKey, newColorHex ->
                val mapKey = "${target.type}:${target.categoryName.lowercase()}"
                analyticsLocalIconOverrides = analyticsLocalIconOverrides + (mapKey to newIconKey)
                analyticsLocalColorOverrides = analyticsLocalColorOverrides + (mapKey to newColorHex)
                val existing = categories.firstOrNull {
                    it.type == target.type && it.name.equals(target.categoryName, ignoreCase = true)
                }
                val entity = (existing ?: TransactionCategoryEntity(
                    id = "",
                    name = target.categoryName,
                    type = target.type
                )).copy(
                    iconKey = newIconKey,
                    colorHex = newColorHex
                )
                onSaveCategory(entity, existing?.name)
                customizingAnalyticsItem = null
            },
            onDismiss = { customizingAnalyticsItem = null }
        )
    }

    val inspectingPending = remember(inspectingPendingId, pendingTransactions) {
        inspectingPendingId?.let { id -> pendingTransactions.firstOrNull { it.id == id } }
    }
    inspectingPending?.let { item ->
        PendingTransactionDetailPopup(
            item = item,
            currency = currency,
            language = language,
            onDismiss = { inspectingPendingId = null },
            onRecordPayment = {
                inspectingPendingId = null
                paymentUpdatingPending = item
            },
            onCompleteToLedger = {
                inspectingPendingId = null
                onCompletePendingTransaction(item.id)
            },
            onEdit = {
                inspectingPendingId = null
                editingPending = item
                showPendingEditor = true
            },
            onDelete = {
                inspectingPendingId = null
                pendingDeleteWaitingId = item.id
            }
        )
    }

    paymentUpdatingPending?.let { item ->
        PendingPaymentUpdateSheet(
            item = item,
            currency = currency,
            language = language,
            onDismiss = { paymentUpdatingPending = null },
            onRecordPartialPayment = { added ->
                onRecordPendingPayment(item.id, added, false)
                paymentUpdatingPending = null
            },
            onMarkFullyPaid = {
                onRecordPendingPayment(item.id, 0.0, true)
                paymentUpdatingPending = null
            }
        )
    }

    if (showCategoryManager) {
        CategoryManagerSheet(
            categories = categories,
            initialType = categoryManagerInitialType,
            currency = currency,
            language = language,
            onDismiss = { showCategoryManager = false },
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onRestoreDefaults = onRestoreDefaultCategories
        )
    }

    pendingDeleteTxnId?.let { id ->
        ConfirmActionDialog(
            title = tr(language, "Futa muamala?", "Delete transaction?"),
            message = tr(
                language,
                "Muamala huu utaondolewa kwenye kitabu cha fedha na salio litasasishwa.",
                "This transaction will be removed from your cash ledger and balances will update."
            ),
            confirmLabel = tr(language, "Futa", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = {
                onDeleteTransaction(id)
                pendingDeleteTxnId = null
            },
            onDismiss = { pendingDeleteTxnId = null }
        )
    }

    pendingDeleteWaitingId?.let { id ->
        ConfirmActionDialog(
            title = tr(language, "Futa muamala unaosubiri?", "Delete pending transaction?"),
            message = tr(
                language,
                "Muamala huu unaosubiri na maelezo yake vitaondolewa.",
                "This pending transaction and its details will be removed."
            ),
            confirmLabel = tr(language, "Futa", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = {
                onDeletePendingTransaction(id)
                pendingDeleteWaitingId = null
            },
            onDismiss = { pendingDeleteWaitingId = null }
        )
    }
}

@Composable
private fun LedgerHeroStatTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.heroTileBg,
        border = BorderStroke(1.dp, colors.heroTileBorder),
        modifier = modifier.luxurySpecularTopEdge(18.dp, highlightAlpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF28262C),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD6D6DE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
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
}

@Composable
private fun LedgerSolidFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val haptic = rememberLuxuryHaptic()
    val animationsActive = perf.animationScale > 0.01f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pillScale by animateFloatAsState(
        targetValue = when {
            isPressed && animationsActive -> 0.94f
            selected && animationsActive -> 1.02f
            else -> 1f
        },
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "ledger_filter_pill_scale"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = if (!animationsActive) snap() else tween(180, easing = MengiMotion.StandardEasing),
        label = "ledger_filter_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder,
        animationSpec = if (!animationsActive) snap() else tween(180, easing = MengiMotion.StandardEasing),
        label = "ledger_filter_pill_border"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        animationSpec = if (!animationsActive) snap() else tween(180, easing = MengiMotion.StandardEasing),
        label = "ledger_filter_pill_fg"
    )
    Surface(
        onClick = {
            haptic(true)
            onClick()
        },
        interactionSource = interactionSource,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .luxurySpecularTopEdge(19.dp, if (selected) 0.22f else if (colors.isDark) 0.09f else 0.30f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LedgerTransactionRow(
    txn: TransactionEntity,
    categoryMeta: TransactionCategoryEntity?,
    currency: String,
    language: AppLanguage,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onShareReceipt: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalMengiColors.current
    val isTransfer = remember(txn) { AutoAccountingEngine.isWalletTransfer(txn) }
    val isBalanceSync = remember(txn) { AutoAccountingEngine.isWalletBalanceSync(txn) }
    val isDepends = remember(txn) { AutoAccountingEngine.isDependsMethod(txn.method) || AutoAccountingEngine.isDependsSpend(txn) }
    val bucket = remember(txn) { AutoAccountingEngine.classifyTransaction(txn) }
    val bColors = bucketVisualColors(bucket)
    val isHousehold = bucket == AutoBucket.HOUSEHOLD_BILL
    val isSavings = bucket == AutoBucket.SAVINGS
    var showMenu by remember { mutableStateOf(false) }

    val accentColor = when {
        isTransfer || isBalanceSync -> if (colors.isDark) Color(0xFF9E9EA8) else Color(0xFF5C6478)
        isDepends -> colors.warning
        isHousehold -> bColors.dot
        isSavings -> colors.savings
        txn.isIncome -> colors.income
        else -> colors.expense
    }
    val iconBg = when {
        isTransfer || isBalanceSync -> colors.subtleSurface
        isDepends -> colors.warningSoft
        isHousehold -> bColors.softBg
        isSavings -> colors.savingsSoft
        txn.isIncome -> colors.incomeSoft
        else -> colors.expenseSoft
    }
    val iconBorder = accentColor.copy(alpha = if (colors.isDark) 0.28f else 0.22f)
    val iconTint = accentColor
    val amountColor = when {
        isTransfer || isBalanceSync -> MaterialTheme.colorScheme.onSurface
        txn.isIncome -> colors.income
        isHousehold -> bColors.ink
        isSavings -> colors.savings
        else -> colors.expense
    }

    val localizedCat = remember(txn.category, language) {
        FormatUtils.localizedCategory(txn.category, language)
    }
    val localizedMethod = remember(txn.method, language) {
        FormatUtils.localizedMethod(txn.method, language)
    }
    val timeLabel = remember(txn.createdAt) {
        FormatUtils.formatTimeFromIso(txn.createdAt)
    }
    val titleText = remember(txn.description, localizedCat) {
        txn.description.trim().ifBlank { localizedCat }
    }
    val metadataLine = remember(txn.party, localizedCat, timeLabel, titleText) {
        val parts = buildList {
            val partyClean = txn.party.trim()
            if (partyClean.isNotBlank() && !partyClean.equals(titleText, ignoreCase = true)) {
                add(partyClean)
            }
            if (localizedCat.isNotBlank() && !localizedCat.equals(titleText, ignoreCase = true)) {
                add(localizedCat)
            }
            if (timeLabel.isNotBlank()) add(timeLabel)
        }.distinct()
        parts.joinToString(" · ")
    }
    val mutedTagColor = MaterialTheme.colorScheme.onSurfaceVariant
    val secondaryTag: Pair<String, Color>? = remember(
        txn.source, txn.isIncome, txn.reference, localizedMethod, isTransfer, isBalanceSync, isDepends, isHousehold, isSavings, language, colors, mutedTagColor, bColors
    ) {
        when {
            isTransfer -> tr(language, "Uhamisho", "Transfer") to mutedTagColor
            isBalanceSync -> "Sync" to mutedTagColor
            txn.source == "pending" -> tr(language, "Pending", "Pending") to (if (txn.isIncome) colors.income else colors.warning)
            isDepends -> "Depends" to colors.warning
            isHousehold -> tr(language, "Nyumbani", "Home") to bColors.ink
            isSavings -> tr(language, "Akiba", "Savings") to colors.savings
            localizedMethod.isNotBlank() -> localizedMethod to mutedTagColor
            txn.reference.isNotBlank() -> "#${txn.reference.take(10)}" to mutedTagColor
            else -> null
        }
    }
    val formattedAmount = remember(txn.amount, txn.isIncome, isTransfer, currency) {
        val prefix = when {
            isTransfer -> ""
            txn.isIncome -> "+"
            else -> "-"
        }
        prefix + FormatUtils.formatMoney(txn.amount, currency)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(start = 10.dp, end = 2.dp, top = 13.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Subtle 3dp vertical accent indicator
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (colors.isDark) 0.78f else 0.72f))
        )

        // Left: Crisp 46dp Tonal Squircle Icon Badge
        Surface(
            shape = RoundedCornerShape(15.dp),
            color = iconBg,
            border = BorderStroke(0.9.dp, iconBorder),
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when {
                        isTransfer -> Icons.Rounded.SwapHoriz
                        isBalanceSync -> Icons.Rounded.AccountBalanceWallet
                        isHousehold -> Icons.Rounded.Home
                        isSavings -> Icons.Rounded.Savings
                        categoryMeta != null -> categoryIconForKey(categoryMeta.iconKey)
                        txn.category.isNotBlank() -> categoryIconForName(txn.category)
                        txn.isIncome -> Icons.Rounded.ArrowDownward
                        else -> Icons.Rounded.ArrowUpward
                    },
                    contentDescription = localizedCat.ifBlank { txn.type },
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Center: High-Legibility 2-Line Fintech Hierarchy
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp,
                        letterSpacing = (-0.1).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = amountColor,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metadataLine.ifBlank { localizedMethod.ifBlank { bucket.label(language) } },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    ),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                if (secondaryTag != null) {
                    val (tagLabel, tagColor) = secondaryTag
                    Surface(
                        shape = CircleShape,
                        color = colors.subtleSurface,
                        border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.85f))
                    ) {
                        Text(
                            text = tagLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = tagColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Right: Accessible 48dp Overflow Menu Touch Target
        Box {
            IconButton(
                onClick = { showMenu = true }
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = tr(language, "Chaguo zaidi", "More options"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                shape = ReUiDropdownShape,
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, LocalMengiColors.current.cardBorder)
            ) {
                DropdownMenuItem(
                    text = { Text(tr(language, "Hariri Muamala", "Edit Transaction")) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text(tr(language, "Nakili kwa Leo", "Duplicate for Today")) },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        onDuplicate()
                    }
                )
                DropdownMenuItem(
                    text = { Text(tr(language, "Tuma Risiti", "Share Receipt")) },
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        onShareReceipt()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            tr(language, "Futa Muamala", "Delete Transaction"),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        showMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TransactionEditorSheet(
    initial: TransactionEntity?,
    existingTransactions: List<TransactionEntity> = emptyList(),
    existingPending: List<PendingTransactionEntity> = emptyList(),
    categories: List<TransactionCategoryEntity>,
    knownParties: List<PartySummary>,
    dependsBalance: Double = 0.0,
    currency: String = "TZS",
    language: AppLanguage,
    onDismiss: () -> Unit,
    onOpenCategoryManager: (activeType: String) -> Unit,
    onSave: (TransactionEntity, Double?) -> Unit,
    onSavePending: (PendingTransactionEntity) -> Unit = {}
) {
    val colors = LocalMengiColors.current
    val learnedHouseholdNames = remember(knownParties) {
        PartyDirectoryEngine.householdNames(knownParties)
    }
    val keyId = initial?.id ?: "new_txn"
    var type by rememberSaveable(keyId) { mutableStateOf(initial?.type ?: "income") }
    var isHouseholdSelected by rememberSaveable(keyId) {
        mutableStateOf(initial?.let { AutoAccountingEngine.isHouseholdTransaction(it) } ?: false)
    }
    var isPendingEntry by rememberSaveable(keyId) { mutableStateOf(false) }
    var partialPaidText by rememberSaveable(keyId) { mutableStateOf("") }
    var expectedDate by rememberSaveable(keyId) { mutableStateOf(FormatUtils.todayIso()) }
    var description by rememberSaveable(keyId) { mutableStateOf(initial?.description ?: "") }
    var amountText by rememberSaveable(keyId, currency) {
        mutableStateOf(if (initial != null && initial.amount > 0) FormatUtils.formatEditableAmount(initial.amount, currency) else "")
    }
    var party by rememberSaveable(keyId) { mutableStateOf(initial?.party ?: "") }

    val allCategoriesWithDefaults = remember(categories) {
        val defaults = CategoryAnalyticsEngine.defaultCategories()
        val seen = categories.map { it.name.trim().lowercase() }.toMutableSet()
        val combined = categories.toMutableList()
        defaults.forEach { def ->
            val key = def.name.trim().lowercase()
            if (key !in seen) {
                seen += key
                combined += def
            }
        }
        (FormatUtils.householdBillCategories + FormatUtils.personalBillCategories + FormatUtils.billCategories + FormatUtils.expenseCategories).forEach { billName ->
            val key = billName.trim().lowercase()
            if (key.isNotBlank() && key !in seen) {
                seen += key
                combined += TransactionCategoryEntity(
                    id = "txn_all_$key",
                    name = billName,
                    type = "expense",
                    iconKey = CategoryAnalyticsEngine.resolveSmartIconKey(billName, null),
                    colorHex = "#475569"
                )
            }
        }
        combined
    }
    val availableCats = remember(allCategoriesWithDefaults, type, isHouseholdSelected) {
        if (isHouseholdSelected) {
            allCategoriesWithDefaults
        } else {
            allCategoriesWithDefaults.filter { it.type == type }
        }
    }
    val autoMatchedCategory = remember(description, availableCats, type) {
        if (description.isNotBlank()) {
            CategoryAnalyticsEngine.autoMatchCategoryForText(
                inputText = description,
                categories = availableCats,
                preferredType = type
            )
        } else {
            null
        }
    }

    var category by rememberSaveable(keyId) {
        mutableStateOf(
            initial?.category?.takeIf { it.isNotBlank() }
                ?: availableCats.firstOrNull()?.name
                ?: FormatUtils.incomeCategories.first()
        )
    }
    var method by rememberSaveable(keyId) {
        mutableStateOf(
            FormatUtils.normalizePaymentMethod(initial?.method ?: FormatUtils.paymentMethods.first())
        )
    }
    var date by rememberSaveable(keyId) { mutableStateOf(initial?.date ?: FormatUtils.todayIso()) }
    var reference by rememberSaveable(keyId) { mutableStateOf(initial?.reference ?: "") }
    var notes by rememberSaveable(keyId) { mutableStateOf(initial?.notes ?: "") }
    var feeText by rememberSaveable(keyId) { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val hasUnsavedInput = description.isNotBlank() || amountText.isNotBlank() || party.isNotBlank() || notes.isNotBlank() || reference.isNotBlank()
    val cleanCandidateDesc = remember(description) {
        AutoAccountingEngine.stripSlashTag(description).trim().removePrefix("@").trim()
    }
    val txnUniqueCheck = remember(cleanCandidateDesc, isPendingEntry, existingTransactions, existingPending, initial?.id) {
        if (isPendingEntry && initial == null) {
            UniqueIdentityGuard.checkPendingTitleAvailability(
                candidateTitle = cleanCandidateDesc,
                existingPending = existingPending,
                editingPendingId = null
            )
        } else {
            UniqueIdentityGuard.checkTransactionDescriptionAvailability(
                candidateDesc = cleanCandidateDesc,
                existingTransactions = existingTransactions,
                editingTransactionId = initial?.id
            )
        }
    }
    val detected = remember(description, category, party, type, isHouseholdSelected, learnedHouseholdNames) {
        AutoAccountingEngine.classifyText(
            description = description,
            category = if (isHouseholdSelected) AutoAccountingEngine.HOUSEHOLD_CATEGORY else category,
            party = party,
            explicitType = type,
            learnedHouseholdNames = learnedHouseholdNames
        )
    }

    // Small-Size Pop-View Dialog for Adding / Editing Transactions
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
        LuxuryDialogContent {
            Surface(
                shape = OneUiDialogShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .widthIn(max = 345.dp)
                    .heightIn(max = 465.dp)
                    .luxurySpecularTopEdge(26.dp, if (colors.isDark) 0.15f else 0.45f)
                    .testTag("txn_editor_small_pop_dialog")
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
                                tr(language, "Ongeza Muamala", "Add Transaction")
                            } else {
                                tr(language, "Hariri Muamala", "Edit Transaction")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("close_txn_editor_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                modifier = Modifier.size(18.dp)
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
                            tr(language, "Mapato", "Income"),
                            tr(language, "Matumizi", "Expense"),
                            tr(language, "Nyumbani", "Household")
                        ),
                        selectedIndex = when {
                            isHouseholdSelected -> 2
                            type == "income" -> 0
                            else -> 1
                        },
                        onSelect = { idx ->
                            when (idx) {
                                0 -> {
                                    isHouseholdSelected = false
                                    type = "income"
                                    if (AutoAccountingEngine.isDependsMethod(method)) {
                                        method = FormatUtils.paymentMethods.first()
                                    }
                                    val incomeNames = categories.filter { it.isIncome }.map { it.name }.ifEmpty { FormatUtils.incomeCategories }
                                    if (category !in incomeNames) category = incomeNames.first()
                                }
                                1 -> {
                                    isHouseholdSelected = false
                                    type = "expense"
                                    if (initial == null && dependsBalance > 0.005) {
                                        method = AutoAccountingEngine.DEPENDS_CHANNEL
                                    }
                                    val expenseNames = categories.filter { !it.isIncome }.map { it.name }.ifEmpty { FormatUtils.expenseCategories }
                                    if (category !in expenseNames || category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true)) {
                                        category = expenseNames.first()
                                    }
                                }
                                else -> {
                                    isHouseholdSelected = true
                                    type = "expense"
                                    if (AutoAccountingEngine.isDependsMethod(method)) {
                                        method = "M-Pesa"
                                    }
                                    category = AutoAccountingEngine.HOUSEHOLD_CATEGORY
                                    if (description.isBlank()) {
                                        description = tr(language, "Bili ya Nyumbani", "Household Bill")
                                    }
                                }
                            }
                        },
                        testTags = listOf("txn_type_income", "txn_type_expense", "txn_type_household")
                    )

                    if (initial == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LuxuryOptionPill(
                                label = tr(language, "Imekamilika", "Completed"),
                                selected = !isPendingEntry,
                                onClick = { isPendingEntry = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("txn_status_completed")
                            )
                            LuxuryOptionPill(
                                label = if (type == "income") {
                                    tr(language, "Inasubiri (Income)", "Pending (Income)")
                                } else {
                                    tr(language, "Inasubiri (Pending)", "Pending")
                                },
                                selected = isPendingEntry,
                                onClick = { isPendingEntry = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("txn_status_pending")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { newVal ->
                            description = newVal
                            errorText = null
                            val incomeNames = categories.filter { it.isIncome }.map { it.name }.ifEmpty { FormatUtils.incomeCategories }
                            val slash = AutoAccountingEngine.parseSlashTag(newVal)
                            // Only explicit slash-tags (e.g. /pending, /household, /akiba) may switch type or pending mode;
                            // ordinary typing MUST respect the user's selected Mapato / Matumizi / Nyumbani tab.
                            if (initial == null && slash.isPendingTag) {
                                isPendingEntry = true
                                val resolvedPendingType = slash.pendingTypeHint
                                if (resolvedPendingType == "income") {
                                    type = "income"
                                    isHouseholdSelected = false
                                    if (category !in incomeNames) {
                                        category = incomeNames.first()
                                    }
                                } else if (resolvedPendingType == "expense") {
                                    type = "expense"
                                    isHouseholdSelected = false
                                }
                            }
                            when {
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.HOUSEHOLD_BILL -> {
                                    isHouseholdSelected = true
                                    type = "expense"
                                    category = AutoAccountingEngine.HOUSEHOLD_CATEGORY
                                }
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.MONEY_IN -> {
                                    isHouseholdSelected = false
                                    type = "income"
                                    category = if (slash.isInvoiceTag) "Malipo ya ankara" else "Mauzo ya bidhaa"
                                }
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.SAVINGS -> {
                                    isHouseholdSelected = false
                                    type = "expense"
                                    category = "Akiba"
                                }
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.BILL -> {
                                    isHouseholdSelected = false
                                    type = "expense"
                                    category = "Bili"
                                }
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.EXPENSE -> {
                                    isHouseholdSelected = false
                                    type = "expense"
                                }
                                newVal.isNotBlank() -> {
                                    val matched = CategoryAnalyticsEngine.autoMatchCategoryForText(
                                        inputText = newVal,
                                        categories = availableCats,
                                        preferredType = type
                                    )
                                    if (matched != null && matched.category.type == type) {
                                        category = matched.category.name
                                    }
                                }
                            }
                        },
                        label = { Text(tr(language, "Maelezo / Kichwa *", "Description / Title *"), style = MaterialTheme.typography.labelSmall) },
                        placeholder = {
                            Text(
                                tr(language, "Mf. Mauzo au Jina/household", "e.g. Sales or Name/household"),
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
                            .testTag("txn_description_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }; errorText = null },
                            label = { Text(tr(language, "Kiasi ($currency) *", "Amount ($currency) *"), style = MaterialTheme.typography.labelSmall) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("txn_amount_input")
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

                    AutoCategoryMatchPill(
                        match = autoMatchedCategory,
                        language = language,
                        testTag = "txn_auto_cat_pill"
                    )

                    // Pop-List Category Selector placed prominently right below Amount & Date
                    CompactCategoryPickerField(
                        label = tr(language, "Kundi la Biashara (${availableCats.size})", "Business Category (${availableCats.size})"),
                        categories = availableCats,
                        selectedCategoryName = category,
                        language = language,
                        onSelectCategory = { picked ->
                            category = picked
                            if (picked.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true)) {
                                isHouseholdSelected = true
                                type = "expense"
                            }
                        },
                        onOpenCategoryManager = { onOpenCategoryManager(type) },
                        newCategoryButtonTestTag = "editor_new_category_chip",
                        popGridButtonTestTag = "txn_editor_category_pop_grid_btn"
                    )

                    OutlinedTextField(
                        value = party,
                        onValueChange = { newVal ->
                            party = newVal
                            val incomeNames = categories.filter { it.isIncome }.map { it.name }.ifEmpty { FormatUtils.incomeCategories }
                            val slash = AutoAccountingEngine.parseSlashTag(newVal)
                            if (initial == null && slash.isPendingTag) {
                                isPendingEntry = true
                                val resolvedPendingType = slash.pendingTypeHint
                                if (resolvedPendingType == "income") {
                                    type = "income"
                                    isHouseholdSelected = false
                                    if (category !in incomeNames) {
                                        category = incomeNames.first()
                                    }
                                } else if (resolvedPendingType == "expense") {
                                    type = "expense"
                                    isHouseholdSelected = false
                                }
                            }
                            when {
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.HOUSEHOLD_BILL -> {
                                    isHouseholdSelected = true
                                    type = "expense"
                                    category = AutoAccountingEngine.HOUSEHOLD_CATEGORY
                                }
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.MONEY_IN -> {
                                    isHouseholdSelected = false
                                    type = "income"
                                    category = if (slash.isInvoiceTag) "Malipo ya ankara" else "Mauzo ya bidhaa"
                                }
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.SAVINGS -> {
                                    isHouseholdSelected = false
                                    type = "expense"
                                    category = "Akiba"
                                }
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.BILL -> {
                                    isHouseholdSelected = false
                                    type = "expense"
                                    category = "Bili"
                                }
                            }
                        },
                        label = { Text(tr(language, "Jina la Mhusika (hiari)", "Contact / Name (optional)"), style = MaterialTheme.typography.labelSmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("txn_party_input")
                    )

                    RecognizedNameSuggestionsBar(
                        query = party,
                        knownParties = knownParties,
                        language = language,
                        onSelectParty = { selected ->
                            // Respect the user's selected tab (Income / Expense / Household) — never hijack into Household
                            party = selected.name
                        }
                    )

                    val detected = remember(description, category, party, type, isHouseholdSelected, learnedHouseholdNames) {
                        AutoAccountingEngine.classifyText(
                            description = description,
                            category = if (isHouseholdSelected) AutoAccountingEngine.HOUSEHOLD_CATEGORY else category,
                            party = party,
                            explicitType = type,
                            learnedHouseholdNames = learnedHouseholdNames
                        )
                    }
                    if (isHouseholdSelected || description.isNotBlank() || party.isNotBlank()) {
                        val dColors = bucketVisualColors(detected.bucket)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = dColors.softBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${tr(language, "Mfumo umetambua:", "System detected:")} ${detected.bucket.label(language)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = dColors.ink,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    val isPersonalExpenseNow = type == "expense" && !isHouseholdSelected && !isPendingEntry
                    if (initial == null && isPersonalExpenseNow && dependsBalance > 0.005) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.warningSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("txn_depends_auto_banner")
                        ) {
                            Text(
                                text = tr(
                                    language,
                                    "Depends: ${FormatUtils.formatMoney(dependsBalance, currency)}",
                                    "Depends: ${FormatUtils.formatMoney(dependsBalance, currency)}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.warning,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Compact Payment Method Strip (includes Depends for personal expenses)
                    val editorMethods = remember(isPersonalExpenseNow) {
                        if (isPersonalExpenseNow) {
                            listOf(AutoAccountingEngine.DEPENDS_CHANNEL) + FormatUtils.paymentMethods
                        } else {
                            FormatUtils.paymentMethods
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        editorMethods.forEach { m ->
                            val selectedMethod = FormatUtils.samePaymentMethod(method, m)
                            LuxuryOptionPill(
                                label = FormatUtils.localizedMethod(m, language),
                                selected = selectedMethod,
                                onClick = {
                                    method = m
                                    if (!NetworkFeeEngine.hasFeeByDefault(m)) {
                                        feeText = ""
                                    }
                                },
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedBorderColor = MaterialTheme.colorScheme.secondary,
                                unselectedContainerColor = colors.subtleSurface
                            )
                        }
                    }

                    if (initial == null && type == "expense" && !isPendingEntry && NetworkFeeEngine.hasFeeByDefault(method)) {
                        NetworkBankFeeInputSection(
                            channel = method,
                            mainAmount = amountText.toDoubleOrNull() ?: 0.0,
                            feeText = feeText,
                            onFeeTextChange = { feeText = it },
                            currency = currency,
                            language = language,
                            contextText = "$description $party $notes",
                            compact = true,
                            category = if (isHouseholdSelected) AutoAccountingEngine.HOUSEHOLD_CATEGORY else category
                        )
                    }

                    // Compact side-by-side Reference & Notes row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = reference,
                            onValueChange = { reference = it },
                            label = { Text(tr(language, "Risiti / Ref", "Reference"), style = MaterialTheme.typography.labelSmall) },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier.weight(0.95f)
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text(tr(language, "Maelezo ya ziada", "Extra notes"), style = MaterialTheme.typography.labelSmall) },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier.weight(1.05f)
                        )
                    }

                    val pendingPerf = LocalDevicePerformance.current
                    AnimatedVisibility(
                        visible = isPendingEntry && initial == null,
                        enter = MengiMotion.luxuryExpandEnter(pendingPerf.animationScale),
                        exit = MengiMotion.luxuryExpandExit(pendingPerf.animationScale)
                    ) {
                        val totalVal = amountText.toDoubleOrNull() ?: 0.0
                        val partialVal = (partialPaidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalVal.coerceAtLeast(0.0))
                        val remainVal = (totalVal - partialVal).coerceAtLeast(0.0)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = partialPaidText,
                                    onValueChange = { partialPaidText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = {
                                        Text(
                                            if (type == "income") {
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
                                        .testTag("txn_pending_partial_input")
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
                                        "Auto-Sync: ${FormatUtils.formatCompactMoney(partialVal, currency)} · Bado ${FormatUtils.formatCompactMoney(remainVal, currency)}",
                                        "Auto-Sync: ${FormatUtils.formatCompactMoney(partialVal, currency)} · Remaining ${FormatUtils.formatCompactMoney(remainVal, currency)}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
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
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("cancel_transaction_btn")
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            val amount = tz.mengidata.app.data.accounting.FinancialMathEngine.parseCleanAmount(amountText)
                            if ((description.isBlank() && party.isBlank()) || amount <= 0.0) {
                                errorText = tr(
                                    language,
                                    "Tafadhali jaza maelezo na kiasi sahihi.",
                                    "Please enter a description and valid amount."
                                )
                                return@Button
                            }
                            val descSlash = AutoAccountingEngine.parseSlashTag(description)
                            val partySlash = AutoAccountingEngine.parseSlashTag(party)
                            val cleanParty = AutoAccountingEngine.stripSlashTag(party).ifBlank {
                                if (descSlash.hasSlashTag) descSlash.cleanName else ""
                            }
                            val cleanDesc = AutoAccountingEngine.stripSlashTag(description).trim().removePrefix("@").trim().ifBlank {
                                descSlash.suggestedSavingsGoalTitle
                                    ?: partySlash.suggestedSavingsGoalTitle
                                    ?: detected.bucket.label(language)
                            }
                            val finalUniqueDesc = cleanDesc
                            val isHousehold = isHouseholdSelected && type == "expense"
                            val isSavings = !isHousehold && type == "expense" && (
                                category.equals("Akiba", ignoreCase = true) ||
                                    category.equals("Savings", ignoreCase = true) ||
                                    (descSlash.hasSlashTag && descSlash.detectedBucket == AutoBucket.SAVINGS) ||
                                    (partySlash.hasSlashTag && partySlash.detectedBucket == AutoBucket.SAVINGS)
                                )
                            val wouldTriggerHouseholdHeuristic = !isHousehold && !isSavings && type == "expense" && (
                                initial?.source == AutoAccountingEngine.HOUSEHOLD_SOURCE ||
                                    AutoAccountingEngine.isHouseholdText("$finalUniqueDesc $category $cleanParty")
                                )
                            val resolvedSource = when {
                                isHousehold -> AutoAccountingEngine.HOUSEHOLD_SOURCE
                                isSavings -> "savings"
                                wouldTriggerHouseholdHeuristic -> AutoAccountingEngine.PERSONAL_EXPENSE_SOURCE
                                initial?.source == AutoAccountingEngine.HOUSEHOLD_SOURCE -> AutoAccountingEngine.PERSONAL_EXPENSE_SOURCE
                                else -> initial?.source ?: "manual"
                            }
                            val resolvedCategory = when {
                                isHousehold -> category.ifBlank { AutoAccountingEngine.HOUSEHOLD_CATEGORY }
                                isSavings -> "Akiba"
                                category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                                    category.equals("Bili ya Nyumbani", ignoreCase = true) -> "Matumizi mengine"
                                else -> category
                            }
                            if (isPendingEntry && initial == null) {
                                val partialPaid = tz.mengidata.app.data.accounting.FinancialMathEngine.parseCleanAmount(partialPaidText).coerceIn(0.0, amount)
                                onSavePending(
                                    PendingTransactionEntity(
                                        id = "",
                                        type = if (isHousehold) "expense" else type,
                                        description = finalUniqueDesc,
                                        details = notes.trim(),
                                        party = cleanParty,
                                        category = resolvedCategory,
                                        amount = amount,
                                        paidAmount = partialPaid,
                                        method = method,
                                        expectedDate = expectedDate.ifBlank { date.ifBlank { FormatUtils.todayIso() } }
                                    )
                                )
                            } else {
                                val resolvedFeeOverride: Double = when {
                                    initial != null || type != "expense" || !NetworkFeeEngine.hasFeeByDefault(method) -> 0.0
                                    feeText.isBlank() || feeText.trim() == "0" -> 0.0
                                    else -> tz.mengidata.app.data.accounting.FinancialMathEngine.parseCleanAmount(feeText).coerceAtLeast(0.0)
                                }
                                onSave(
                                    (initial ?: TransactionEntity(id = "", type = type, date = date, description = finalUniqueDesc)).copy(
                                        type = type,
                                        date = date.ifBlank { FormatUtils.todayIso() },
                                        description = finalUniqueDesc,
                                        party = cleanParty,
                                        category = resolvedCategory,
                                        amount = amount,
                                        method = method,
                                        reference = reference.trim(),
                                        notes = notes.trim(),
                                        source = resolvedSource
                                    ),
                                    resolvedFeeOverride
                                )
                            }
                        },
                        enabled = true,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(40.dp)
                            .testTag("save_transaction_btn")
                    ) {
                        Text(
                            text = if (isPendingEntry && initial == null) {
                                tr(language, "Hifadhi Inayosubiri", "Save Pending")
                            } else {
                                tr(language, "Hifadhi Muamala", "Save Transaction")
                            },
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
}
