package tz.mengidata.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import tz.mengidata.app.data.accounting.BillCategoryTab
import tz.mengidata.app.data.accounting.BillLedgerEntry
import tz.mengidata.app.data.accounting.BillsComparisonEngine
import tz.mengidata.app.data.accounting.BillsComparisonSummary
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.PartyDirectoryEngine
import tz.mengidata.app.data.accounting.PartyRole
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.accounting.ZeroLossLedgerSummary
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.ui.components.AutoCategoryMatchPill
import tz.mengidata.app.ui.components.UniqueHandleStatusBar
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AutoBillExpenseRowCard
import tz.mengidata.app.ui.components.BillsComparisonOverviewCard
import tz.mengidata.app.ui.components.BillsDailyGroupHeader
import tz.mengidata.app.ui.components.CategoryManagerSheet
import tz.mengidata.app.ui.components.CompactCategoryPickerField
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiFloatingFab
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.RecognizedNameSuggestionsBar
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.accessibleCategoryAccent
import tz.mengidata.app.ui.components.bucketVisualColors
import tz.mengidata.app.ui.components.categoryIconForKey
import tz.mengidata.app.ui.components.categoryIconForName
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.util.Locale

@Composable
fun BillsScreen(
    bills: List<BillEntity>,
    transactions: List<TransactionEntity> = emptyList(),
    categories: List<TransactionCategoryEntity> = emptyList(),
    zeroLossLedger: ZeroLossLedgerSummary,
    comparisonOverride: BillsComparisonSummary? = null,
    selectedMonthKey: String = FormatUtils.currentMonthKey(),
    onSelectMonth: (String) -> Unit = {},
    knownParties: List<PartySummary> = emptyList(),
    currency: String,
    language: AppLanguage,
    onSaveBill: (BillEntity, Double?) -> Unit,
    onTogglePaid: (String) -> Unit,
    onDuplicateBill: (BillEntity) -> Unit = {},
    onPayAllDueBills: () -> Unit = {},
    onScheduleNextMonth: (String) -> Unit,
    onDeleteBill: (String) -> Unit,
    onSaveCategory: (TransactionCategoryEntity, String?) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onRestoreDefaultCategories: () -> Unit = {},
    onExportBillsCsv: () -> Unit
) {
    var selectedCategoryTab by remember { mutableStateOf(BillCategoryTab.HOUSEHOLD) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var billCategoryFilter by remember { mutableStateOf<String?>(null) }
    var showBillCategoryPop by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<BillEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val billFilterCategories = remember(categories, selectedCategoryTab) {
        buildAllBillCategories(
            categories = categories,
            prioritizeHousehold = selectedCategoryTab == BillCategoryTab.HOUSEHOLD
        )
    }

    val categoryLookup = remember(categories) {
        val merged = CategoryAnalyticsEngine.defaultCategories().toMutableList().apply {
            addAll(categories)
        }
        merged.associateBy { it.name.trim().lowercase(Locale.ROOT) }
    }

    val activeMonthKey = selectedMonthKey.ifBlank { FormatUtils.currentMonthKey() }
    val comparison = comparisonOverride ?: remember(bills, transactions, activeMonthKey) {
        BillsComparisonEngine.analyze(
            bills = bills,
            transactions = transactions,
            monthKey = activeMonthKey
        )
    }
    val currentMonthKey = remember { FormatUtils.currentMonthKey() }
    val activeMonthLabel = remember(activeMonthKey, language) {
        FormatUtils.monthYearLabel(activeMonthKey, language)
    }

    val activeDailyGroups = remember(comparison, selectedCategoryTab, filter, search, billCategoryFilter, language) {
        val baseGroups = BillsComparisonEngine.filterDailyGroups(
            groups = comparison.dailyGroupsFor(selectedCategoryTab),
            filterKey = filter,
            query = search,
            language = language
        )
        val catFilter = billCategoryFilter
        if (catFilter.isNullOrBlank()) {
            baseGroups
        } else {
            baseGroups.mapNotNull { group ->
                val matchingEntries = group.entries.filter { entry ->
                    entry.category.equals(catFilter, ignoreCase = true)
                }
                if (matchingEntries.isEmpty()) null else group.copy(entries = matchingEntries)
            }
        }
    }

    val activeTotalCount = comparison.countFor(selectedCategoryTab)
    val activeUnpaidCount = comparison.unpaidCountFor(selectedCategoryTab)
    val activeOverdueCount = comparison.overdueCountFor(selectedCategoryTab)
    val activePaidCount = comparison.paidCountFor(selectedCategoryTab)
    val activeAutoCount = comparison.autoCountFor(selectedCategoryTab)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header", contentType = "header") {
                OneUiScreenHeader(
                    title = tr(language, "Bili", "Bills"),
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { showCategoryManager = true },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("bills_manage_categories_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Category,
                                        contentDescription = tr(language, "Simamia Makundi", "Manage Categories"),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onExportBillsCsv,
                                shape = CircleShape,
                                modifier = Modifier.testTag("bills_screen_export_csv_btn")
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(tr(language, "Hamisha CSV", "Export CSV"), maxLines = 1)
                            }
                        }
                    }
                )
            }

            // Independent Monthly Switcher: Every month stands strictly on its own (no mixing with previous months)
            if (comparison.availableMonths.isNotEmpty()) {
                item(key = "bill_month_switcher", contentType = "bill_month_switcher") {
                    val billColors = LocalMengiColors.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("bills_month_switcher_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        comparison.availableMonths.forEach { monthSummary ->
                            val isSelected = monthSummary.monthKey == activeMonthKey
                            val isCurrent = monthSummary.monthKey == currentMonthKey
                            val monthName = FormatUtils.monthYearLabel(monthSummary.monthKey, language)
                            val pillLabel = buildString {
                                append(monthName)
                                if (isCurrent) {
                                    append(" · ")
                                    append(tr(language, "Mwezi Huu", "This Month"))
                                }
                                if (monthSummary.totalCount > 0) {
                                    append(" (${monthSummary.totalCount})")
                                }
                            }
                            val bg = when {
                                isSelected && billColors.isDark -> Color(0xFF333845)
                                isSelected -> Color(0xFF282C36)
                                billColors.isDark -> Color(0xFF121419)
                                else -> Color(0xFFFFFFFF)
                            }
                            val border = if (isSelected) Color(0xFF5A6072) else billColors.cardBorder
                            val fg = if (isSelected) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
                            Surface(
                                onClick = {
                                    if (!isSelected) {
                                        onSelectMonth(monthSummary.monthKey)
                                    }
                                },
                                shape = CircleShape,
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("bill_month_pill_${monthSummary.monthKey}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (billColors.isDark) Color(0xFFFB7185) else Color(0xFFF43F5E))
                                        )
                                    }
                                    Text(
                                        text = pillLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = fg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2-option Category Switcher inside the Bills tab: Household Bill vs Personal Bill
            item(key = "category_tabs", contentType = "category_tabs") {
                OneUiSegmentedTabs(
                    options = listOf(
                        tr(
                            language,
                            "Bili ya Nyumbani (${comparison.householdCount})",
                            "Household Bill (${comparison.householdCount})"
                        ),
                        tr(
                            language,
                            "Bili Binafsi (${comparison.personalCount})",
                            "Personal Bill (${comparison.personalCount})"
                        )
                    ),
                    selectedIndex = if (selectedCategoryTab == BillCategoryTab.HOUSEHOLD) 0 else 1,
                    onSelect = { idx ->
                        val nextTab = if (idx == 0) BillCategoryTab.HOUSEHOLD else BillCategoryTab.PERSONAL
                        if (nextTab != selectedCategoryTab) {
                            selectedCategoryTab = nextTab
                            billCategoryFilter = null
                        }
                    },
                    testTags = listOf("bills_cat_household", "bills_cat_personal")
                )
            }

            // Automatic Household vs Personal comparison card ("Ipi Iko Juu")
            item(key = "comparison_overview", contentType = "comparison_overview") {
                BillsComparisonOverviewCard(
                    summary = comparison,
                    selectedTab = selectedCategoryTab,
                    currency = currency,
                    language = language,
                    onSelectTab = { selectedCategoryTab = it },
                    onPayAllDueBills = onPayAllDueBills
                )
            }

            item(key = "search_and_filters", contentType = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = {
                            Text(
                                if (selectedCategoryTab == BillCategoryTab.HOUSEHOLD) {
                                    tr(language, "Tafuta bili ya nyumbani au tarehe...", "Search household bill or date...")
                                } else {
                                    tr(language, "Tafuta bili binafsi au matumizi...", "Search personal bill or expense...")
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (search.isNotEmpty()) {
                            {
                                IconButton(onClick = { search = "" }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = tr(language, "Futa utafutaji", "Clear search")
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = CircleShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bills_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to tr(language, "Zote ($activeTotalCount)", "All ($activeTotalCount)"),
                            "unpaid" to tr(language, "Hazijalipwa ($activeUnpaidCount)", "Unpaid ($activeUnpaidCount)"),
                            "overdue" to tr(language, "Zimechelewa ($activeOverdueCount)", "Overdue ($activeOverdueCount)"),
                            "paid" to tr(language, "Zimelipwa ($activePaidCount)", "Paid ($activePaidCount)"),
                            "auto" to tr(language, "Auto Miamala ($activeAutoCount)", "Auto Ledger ($activeAutoCount)")
                        ).forEach { (key, label) ->
                            BillsSolidFilterPill(
                                label = label,
                                selected = filter == key,
                                onClick = { filter = key },
                                modifier = Modifier.testTag("bill_filter_$key")
                            )
                        }

                        // Pop-List Category Filter Pill on Bills Screen (Jet Black · Smoke Grey · restrained Cherry Red)
                        val billColors = LocalMengiColors.current
                        val catPillActive = showBillCategoryPop || billCategoryFilter != null
                        val catPillBg = when {
                            catPillActive && billColors.isDark -> Color(0xFF333845)
                            catPillActive -> Color(0xFF454A56)
                            billColors.isDark -> Color(0xFF14161B)
                            else -> Color(0xFFFFFFFF)
                        }
                        val catPillBorder = if (catPillActive) Color(0xFF5A6072) else billColors.cardBorder
                        val catPillFg = if (catPillActive) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
                        Surface(
                            onClick = { showBillCategoryPop = true },
                            shape = CircleShape,
                            color = catPillBg,
                            border = BorderStroke(1.dp, catPillBorder),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("bill_category_pop_filter_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Category,
                                    contentDescription = null,
                                    tint = if (billCategoryFilter != null) {
                                        if (billColors.isDark) Color(0xFFFB7185) else Color(0xFFF43F5E)
                                    } else {
                                        catPillFg
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (billCategoryFilter != null) {
                                        FormatUtils.localizedCategory(billCategoryFilter!!, language) + " ▾"
                                    } else {
                                        tr(language, "Makundi (${billFilterCategories.size}) ▾", "Categories (${billFilterCategories.size}) ▾")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (catPillActive) FontWeight.Bold else FontWeight.SemiBold,
                                    color = catPillFg,
                                    maxLines = 1
                                )
                            }
                        }

                        if (billCategoryFilter != null) {
                            Surface(
                                onClick = { billCategoryFilter = null },
                                shape = CircleShape,
                                color = if (billColors.isDark) Color(0xFF22252E) else Color(0xFFE7EAF0),
                                border = BorderStroke(1.dp, billColors.cardBorder),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("clear_bill_category_filter_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.localizedCategory(billCategoryFilter!!, language),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = tr(language, "Ondoa kichujio", "Clear filter"),
                                        tint = if (billColors.isDark) Color(0xFFFB7185) else Color(0xFFC41438),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showBillCategoryPop) {
                        tz.mengidata.app.ui.components.CompactCategoryGridPopDialog(
                            title = if (selectedCategoryTab == BillCategoryTab.HOUSEHOLD) {
                                tr(language, "Makundi ya Bili ya Nyumbani", "Household Bill Categories")
                            } else {
                                tr(language, "Makundi ya Bili Binafsi", "Personal Bill Categories")
                            },
                            categories = billFilterCategories,
                            selectedCategoryName = billCategoryFilter ?: "",
                            language = language,
                            onSelectCategory = { picked ->
                                billCategoryFilter = if (billCategoryFilter.equals(picked, ignoreCase = true)) null else picked
                                showBillCategoryPop = false
                            },
                            onOpenCategoryManager = {
                                showBillCategoryPop = false
                                showCategoryManager = true
                            },
                            onDismiss = { showBillCategoryPop = false }
                        )
                    }
                }
            }

            if (activeDailyGroups.isEmpty()) {
                item(key = "empty_${selectedCategoryTab.name}", contentType = "empty") {
                    val isHouseholdTab = selectedCategoryTab == BillCategoryTab.HOUSEHOLD
                    EmptyStateCard(
                        icon = if (isHouseholdTab) Icons.Rounded.Home else Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = if (isHouseholdTab) {
                            tr(language, "Hakuna bili ya nyumbani ($activeMonthLabel)", "No household bills ($activeMonthLabel)")
                        } else {
                            tr(language, "Hakuna bili binafsi ($activeMonthLabel)", "No personal bills ($activeMonthLabel)")
                        },
                        actionLabel = if (isHouseholdTab) {
                            tr(language, "Ongeza Bili ya Nyumbani", "Add Household Bill")
                        } else {
                            tr(language, "Ongeza Bili Binafsi", "Add Personal Bill")
                        },
                        onAction = {
                            editingBill = null
                            showEditor = true
                        }
                    )
                }
            } else {
                activeDailyGroups.forEach { dayGroup ->
                    item(
                        key = "day_header_${selectedCategoryTab.name}_${dayGroup.dayIso}",
                        contentType = "day_header"
                    ) {
                        BillsDailyGroupHeader(
                            group = dayGroup,
                            tab = selectedCategoryTab,
                            currency = currency,
                            language = language
                        )
                    }

                    items(
                        items = dayGroup.entries,
                        key = { "${selectedCategoryTab.name}_${it.stableKey}" },
                        contentType = { entry ->
                            when (entry) {
                                is BillLedgerEntry.ScheduledBill -> "bill_card"
                                is BillLedgerEntry.AutoExpense -> "auto_expense_card"
                            }
                        }
                    ) { entry ->
                        when (entry) {
                            is BillLedgerEntry.ScheduledBill -> {
                                val bill = entry.bill
                                val isHighToday = bill.id in zeroLossLedger.highBillIds
                                BillCard(
                                    bill = bill,
                                    categoryMeta = categoryLookup[bill.category.trim().lowercase(Locale.ROOT)],
                                    isHighToday = isHighToday,
                                    currency = currency,
                                    language = language,
                                    onTogglePaid = { onTogglePaid(bill.id) },
                                    onDuplicate = { onDuplicateBill(bill) },
                                    onScheduleNextMonth = { onScheduleNextMonth(bill.id) },
                                    onEdit = {
                                        editingBill = bill
                                        showEditor = true
                                    },
                                    onDelete = { pendingDeleteId = bill.id }
                                )
                            }
                            is BillLedgerEntry.AutoExpense -> {
                                AutoBillExpenseRowCard(
                                    entry = entry,
                                    currency = currency,
                                    language = language
                                )
                            }
                        }
                    }
                }
            }
        }

        OneUiFloatingFab(
            icon = Icons.Rounded.Add,
            contentDescription = tr(language, "Ongeza bili", "Add bill"),
            onClick = {
                editingBill = null
                showEditor = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 96.dp)
                .testTag("add_bill_fab")
        )
    }

    if (showEditor) {
        BillEditorSheet(
            initial = editingBill,
            defaultHousehold = selectedCategoryTab == BillCategoryTab.HOUSEHOLD,
            defaultMonthKey = activeMonthKey,
            existingBills = bills,
            categories = categories,
            knownParties = knownParties,
            currency = currency,
            language = language,
            onOpenCategoryManager = { showCategoryManager = true },
            onDismiss = {
                showEditor = false
                editingBill = null
            },
            onSave = { bill, feeOverride ->
                onSaveBill(bill, feeOverride)
                showEditor = false
                editingBill = null
            }
        )
    }

    if (showCategoryManager) {
        CategoryManagerSheet(
            categories = categories,
            initialType = "expense",
            currency = currency,
            language = language,
            existingBills = bills,
            onDismiss = { showCategoryManager = false },
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onRestoreDefaults = onRestoreDefaultCategories
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmActionDialog(
            title = tr(language, "Futa bili?", "Delete bill?"),
            message = tr(
                language,
                "Bili hii na muamala wa matumizi uliounganishwa nayo vitaondolewa.",
                "This bill and any linked expense transaction will be removed."
            ),
            confirmLabel = tr(language, "Futa", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = {
                onDeleteBill(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

/**
 * Builds the complete list of ALL categories for Household Bill and Personal Bill pickers/filters.
 * Keeps the active bill scope's most common categories first for fast picking, then appends every
 * remaining bill, expense, default, and user-created category so no category is ever hidden.
 */
private fun buildAllBillCategories(
    categories: List<TransactionCategoryEntity>,
    prioritizeHousehold: Boolean
): List<TransactionCategoryEntity> {
    val dbAll = categories
    val defaultAll = CategoryAnalyticsEngine.defaultCategories()
    val seen = mutableSetOf<String>()
    val result = mutableListOf<TransactionCategoryEntity>()
    val byName = (defaultAll + dbAll).associateBy { it.name.trim().lowercase(Locale.ROOT) }

    fun addByName(name: String, fallbackColor: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val key = clean.lowercase(Locale.ROOT)
        if (key !in seen) {
            seen += key
            result += byName[key] ?: TransactionCategoryEntity(
                id = "bill_all_$key",
                name = clean,
                type = "expense",
                colorHex = fallbackColor,
                iconKey = CategoryAnalyticsEngine.resolveSmartIconKey(clean, null)
            )
        }
    }

    val primaryNames = if (prioritizeHousehold) FormatUtils.householdBillCategories else FormatUtils.personalBillCategories
    val secondaryNames = if (prioritizeHousehold) FormatUtils.personalBillCategories else FormatUtils.householdBillCategories

    primaryNames.forEach { addByName(it, if (prioritizeHousehold) "#0F766E" else "#334B63") }
    secondaryNames.forEach { addByName(it, if (prioritizeHousehold) "#334B63" else "#0F766E") }
    FormatUtils.billCategories.forEach { addByName(it, "#475569") }
    FormatUtils.expenseCategories.forEach { addByName(it, "#64748B") }

    // Include ALL user-created and default categories (expense + any custom/other categories)
    dbAll.forEach { cat ->
        val key = cat.name.trim().lowercase(Locale.ROOT)
        if (key.isNotBlank() && key !in seen) {
            seen += key
            result += cat
        }
    }
    defaultAll.forEach { cat ->
        val key = cat.name.trim().lowercase(Locale.ROOT)
        if (key.isNotBlank() && key !in seen) {
            seen += key
            result += cat
        }
    }
    return result
}

@Composable
private fun BillsSolidFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val bg = when {
        selected && colors.isDark -> Color(0xFF333845)
        selected -> Color(0xFF454A56)
        colors.isDark -> Color(0xFF14161B)
        else -> Color(0xFFFFFFFF)
    }
    val borderColor = if (selected) Color(0xFF5A6072) else colors.cardBorder
    val fg = if (selected) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.heightIn(min = 36.dp)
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
private fun BillCard(
    bill: BillEntity,
    categoryMeta: TransactionCategoryEntity? = null,
    isHighToday: Boolean,
    currency: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    onTogglePaid: () -> Unit,
    onDuplicate: () -> Unit = {},
    onScheduleNextMonth: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalMengiColors.current
    val isHousehold = remember(bill) { AutoAccountingEngine.isHouseholdBill(bill) }
    val isOverdue = remember(bill.paid, bill.dueDate) { bill.isOverdue }
    val subtitleText = remember(bill.payee, bill.category, bill.method, language) {
        listOf(bill.payee, FormatUtils.localizedCategory(bill.category, language))
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { FormatUtils.localizedMethod(bill.method, language) }
    }
    val formattedAmount = remember(bill.amount, currency) {
        FormatUtils.formatMoney(bill.amount, currency)
    }
    val friendlyDueDate = remember(bill.dueDate, bill.createdAt, language) {
        FormatUtils.formatDateWithTime(bill.dueDate, bill.createdAt, language, friendly = true)
    }
    val highColors = bucketVisualColors(AutoBucket.HIGH_BILL_TODAY)
    val householdColors = bucketVisualColors(AutoBucket.HOUSEHOLD_BILL)
    val billColors = bucketVisualColors(AutoBucket.BILL)

    var showMenu by remember { mutableStateOf(false) }

    val (statusText, statusBg, statusFg) = when {
        isHighToday -> Triple(tr(language, "Kubwa Leo", "High Today"), highColors.softBg, highColors.ink)
        bill.paid -> Triple(tr(language, "Imelipwa", "Paid"), colors.incomeSoft, colors.income)
        isOverdue -> Triple(tr(language, "Imechelewa", "Overdue"), highColors.softBg, highColors.ink)
        else -> Triple(tr(language, "Inasubiri", "Upcoming"), colors.warningSoft, colors.warning)
    }

    val badgeBg = when {
        isHousehold -> householdColors.softBg
        bill.paid -> colors.incomeSoft
        isHighToday || isOverdue -> highColors.softBg
        else -> billColors.softBg
    }
    val badgeFg = when {
        isHousehold -> householdColors.dot
        bill.paid -> colors.income
        isHighToday || isOverdue -> highColors.ink
        else -> billColors.dot
    }

    MengiCard(
        modifier = modifier,
        onClick = onEdit,
        containerColor = if (isHighToday) highColors.softBg else MaterialTheme.colorScheme.surface,
        borderColor = when {
            isHighToday -> highColors.border
            isHousehold -> householdColors.border
            else -> null
        },
        contentPadding = 16.dp
    ) {
        // Row 1: Spacious Primary Info (Icon + Name/Payee + Amount/Due Date)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isHousehold -> Icons.Rounded.Home
                        bill.paid -> Icons.Rounded.CheckCircle
                        categoryMeta != null -> categoryIconForKey(categoryMeta.iconKey)
                        else -> categoryIconForName(bill.category)
                    },
                    contentDescription = bill.name,
                    tint = badgeFg,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = bill.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = when {
                        bill.paid -> colors.income
                        isHousehold -> householdColors.ink
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1
                )
                Text(
                    text = friendlyDueDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOverdue) highColors.ink else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)
        Spacer(Modifier.height(10.dp))

        // Row 2: Clean Status Tags on Left + One-Tap Pay Action & Overflow Menu on Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = statusText, containerColor = statusBg, contentColor = statusFg)
                if (isHousehold) {
                    StatusPill(
                        text = tr(language, "Bili ya Nyumbani", "Household"),
                        containerColor = householdColors.softBg,
                        contentColor = householdColors.ink
                    )
                }
                if (bill.recurring) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            Icons.Rounded.Autorenew,
                            contentDescription = tr(language, "Inajirudia", "Recurring"),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(13.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = onTogglePaid,
                    shape = CircleShape,
                    color = if (bill.paid) colors.incomeSoft else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("toggle_bill_paid_${bill.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (bill.paid) Icons.Rounded.Check else Icons.Rounded.Payments,
                            contentDescription = tr(language, "Badili hali ya malipo", "Toggle paid status"),
                            tint = if (bill.paid) colors.income else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (bill.paid) {
                                tr(language, "Imelipwa", "Paid")
                            } else {
                                tr(language, "Lipa", "Pay")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (bill.paid) colors.income else MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = tr(language, "Chaguo zaidi", "More options"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text(tr(language, "Hariri Bili", "Edit Bill")) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(tr(language, "Nakili kwa Mwezi Ujao", "Duplicate for Next Month")) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onDuplicate()
                            }
                        )
                        if (bill.paid && bill.recurring) {
                            DropdownMenuItem(
                                text = { Text(tr(language, "Panga Mwezi Ujao", "Schedule Next Month")) },
                                leadingIcon = { Icon(Icons.Rounded.EventRepeat, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onScheduleNextMonth()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    tr(language, "Futa Bili", "Delete Bill"),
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

        if (bill.paid && bill.recurring) {
            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = onScheduleNextMonth,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_next_bill_${bill.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.EventRepeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr(language, "Panga Bili ya Mwezi Ujao", "Schedule Next Month's Bill"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BillEditorSheet(
    initial: BillEntity?,
    defaultHousehold: Boolean = false,
    defaultMonthKey: String = FormatUtils.currentMonthKey(),
    existingBills: List<BillEntity> = emptyList(),
    categories: List<TransactionCategoryEntity> = emptyList(),
    knownParties: List<PartySummary>,
    currency: String = "TZS",
    language: AppLanguage,
    onOpenCategoryManager: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (BillEntity, Double?) -> Unit
) {
    val colors = LocalMengiColors.current
    val learnedHouseholdNames = remember(knownParties) {
        PartyDirectoryEngine.householdNames(knownParties)
    }
    val keyId = initial?.id ?: "new_bill_$defaultMonthKey"
    var isHouseholdBill by rememberSaveable(keyId, defaultHousehold) {
        mutableStateOf(initial?.let { AutoAccountingEngine.isHouseholdBill(it) } ?: defaultHousehold)
    }
    val availableBillCats = remember(categories, isHouseholdBill) {
        buildAllBillCategories(
            categories = categories,
            prioritizeHousehold = isHouseholdBill
        )
    }
    var name by rememberSaveable(keyId) { mutableStateOf(initial?.name ?: "") }
    var payee by rememberSaveable(keyId) { mutableStateOf(initial?.payee ?: "") }
    var amountText by rememberSaveable(keyId, currency) {
        mutableStateOf(if (initial != null && initial.amount > 0) FormatUtils.formatEditableAmount(initial.amount, currency) else "")
    }
    val defaultDueDate = remember(defaultMonthKey) {
        val today = FormatUtils.todayIso()
        val curMonth = FormatUtils.currentMonthKey()
        if (defaultMonthKey.length == 7 && defaultMonthKey != curMonth) {
            "$defaultMonthKey-01"
        } else {
            today
        }
    }
    var dueDate by rememberSaveable(keyId) { mutableStateOf(initial?.dueDate ?: defaultDueDate) }
    var category by rememberSaveable(keyId, defaultHousehold) {
        mutableStateOf(
            initial?.category ?: if (defaultHousehold) {
                FormatUtils.householdBillCategories.first()
            } else {
                FormatUtils.personalBillCategories.first()
            }
        )
    }
    var method by rememberSaveable(keyId) {
        mutableStateOf(FormatUtils.normalizePaymentMethod(initial?.method ?: "M-Pesa"))
    }
    var recurring by rememberSaveable(keyId) { mutableStateOf(initial?.recurring ?: false) }
    var paid by rememberSaveable(keyId) { mutableStateOf(initial?.paid ?: false) }
    var notes by rememberSaveable(keyId) { mutableStateOf(initial?.notes ?: "") }
    var feeText by rememberSaveable(keyId) { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val hasUnsavedInput = name.isNotBlank() || amountText.isNotBlank() || payee.isNotBlank() || notes.isNotBlank()

    val autoMatchedCategory = remember(name, availableBillCats) {
        if (name.isNotBlank()) {
            CategoryAnalyticsEngine.autoMatchCategoryForText(
                inputText = name,
                categories = availableBillCats,
                preferredType = "expense"
            )
        } else {
            null
        }
    }
    val cleanCandidateBillName = remember(name) {
        AutoAccountingEngine.stripSlashTag(name).trim().removePrefix("@").trim()
    }
    val billUniqueCheck = remember(cleanCandidateBillName, existingBills, categories, initial?.id) {
        UniqueIdentityGuard.checkBillNameAvailability(
            candidateName = cleanCandidateBillName,
            existingBills = existingBills,
            existingCategories = categories,
            editingBillId = initial?.id
        )
    }

    val quickBillTemplates = remember(language, isHouseholdBill) {
        if (isHouseholdBill) {
            listOf(
                Triple(tr(language, "LUKU Nyumbani", "Home Electricity (LUKU)"), "TANESCO", "Umeme & maji"),
                Triple(tr(language, "Maji Nyumbani", "Home Water (DAWASA)"), "DAWASA", "Maji"),
                Triple(tr(language, "Kodi ya Nyumba", "House Rent"), "", "Kodi ya pango"),
                Triple(tr(language, "Chakula & Gesi", "Groceries & Gas"), "", "Chakula"),
                Triple(tr(language, "Ulinzi & Usafi", "Home Security & Cleaning"), "", "Ulinzi & usafi"),
                Triple(tr(language, "Wi-Fi Nyumbani", "Home Wi-Fi"), "", "Mtandao & simu"),
                Triple(tr(language, "Ada ya Shule", "School Fees"), "", "Elimu & mafunzo"),
                Triple(tr(language, "Matibabu Familia", "Family Health"), "NHIF", "Afya & bima"),
                Triple(tr(language, "Pesa ya Nyumbani", "Household Allowance"), "", "Bili ya Nyumbani")
            )
        } else {
            listOf(
                Triple(tr(language, "Bando / Mtandao", "Internet / Bundle"), "", "Mtandao & simu"),
                Triple(tr(language, "Usafiri / Mafuta", "Transport / Fuel"), "", "Usafiri"),
                Triple(tr(language, "Chakula Kazini", "Work Lunch / Food"), "", "Chakula"),
                Triple(tr(language, "Kodi ya Ofisi", "Office Rent"), "", "Kodi ya pango"),
                Triple(tr(language, "LUKU Ofisi", "Office Electricity"), "TANESCO", "Umeme & maji"),
                Triple(tr(language, "Mishahara", "Salaries / Payroll"), "", "Mishahara"),
                Triple(tr(language, "Kodi / TRA", "Tax / TRA"), "TRA", "Kodi & vibali"),
                Triple(tr(language, "Afya / NHIF", "Health / Insurance"), "NHIF", "Afya & bima"),
                Triple(tr(language, "Marejesho ya Mkopo", "Loan Installment"), "", "Mkopo & marejesho"),
                Triple(tr(language, "Manunuzi ya Bidhaa", "Inventory / Stock"), "", "Manunuzi ya bidhaa")
            )
        }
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
                .testTag("bill_editor_medium_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Compact Medium Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initial == null) tr(language, "Ongeza Bili Mpya", "Add New Bill") else tr(language, "Hariri Bili", "Edit Bill"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("close_bill_editor_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Scrollable Medium Form Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OneUiSegmentedTabs(
                        options = listOf(
                            tr(language, "Bili Binafsi", "Personal Bill"),
                            tr(language, "Bili ya Nyumbani", "Household Bill")
                        ),
                        selectedIndex = if (isHouseholdBill) 1 else 0,
                        onSelect = { idx ->
                            val homeSelected = idx == 1
                            isHouseholdBill = homeSelected
                            if (category.isBlank()) {
                                category = if (homeSelected) {
                                    FormatUtils.householdBillCategories.first()
                                } else {
                                    FormatUtils.personalBillCategories.first()
                                }
                            }
                        },
                        testTags = listOf("bill_type_personal", "bill_type_household")
                    )

                    // Scoped Quick Bill Templates Strip (stays strictly inside selected Household vs Personal tab)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        quickBillTemplates.forEach { (presetName, presetPayee, presetCat) ->
                            val selectedPreset = name.equals(presetName, ignoreCase = true)
                            Surface(
                                onClick = {
                                    name = presetName
                                    if (presetPayee.isNotBlank() && payee.isBlank()) {
                                        payee = presetPayee
                                    }
                                    category = presetCat
                                    errorText = null
                                },
                                shape = CircleShape,
                                color = if (selectedPreset) MaterialTheme.colorScheme.primary else colors.subtleSurface,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selectedPreset) MaterialTheme.colorScheme.primary else colors.cardBorder
                                ),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = categoryIconForName(presetCat),
                                        contentDescription = null,
                                        tint = if (selectedPreset) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = presetName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selectedPreset) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedPreset) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { newVal ->
                            name = newVal
                            errorText = null
                            val slash = AutoAccountingEngine.parseSlashTag(newVal)
                            when {
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.HOUSEHOLD_BILL -> {
                                    isHouseholdBill = true
                                    if (FormatUtils.householdBillCategories.none { it.equals(category, ignoreCase = true) }) {
                                        category = FormatUtils.householdBillCategories.first()
                                    }
                                }
                                slash.hasSlashTag && (slash.detectedBucket == AutoBucket.BILL || slash.detectedBucket == AutoBucket.EXPENSE) -> {
                                    isHouseholdBill = false
                                    if (FormatUtils.personalBillCategories.none { it.equals(category, ignoreCase = true) }) {
                                        category = FormatUtils.personalBillCategories.first()
                                    }
                                }
                                newVal.isNotBlank() -> {
                                    val matched = CategoryAnalyticsEngine.autoMatchCategoryForText(
                                        inputText = newVal,
                                        categories = availableBillCats,
                                        preferredType = "expense"
                                    )
                                    if (matched != null) {
                                        category = matched.category.name
                                    }
                                }
                            }
                        },
                        label = { Text(tr(language, "Jina la Bili *", "Bill Name *"), style = MaterialTheme.typography.labelSmall) },
                        placeholder = {
                            Text(
                                tr(language, "Mf. LUKU Nyumbani au Jina/household", "e.g. LUKU Home or Name/household"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        isError = false,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("bill_name_input")
                    )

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
                            modifier = Modifier.weight(1.1f).testTag("bill_amount_input")
                        )
                        OutlinedTextField(
                            value = dueDate,
                            onValueChange = { dueDate = it },
                            label = { Text(tr(language, "Tarehe ya mwisho", "Due Date"), style = MaterialTheme.typography.labelSmall) },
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
                        testTag = "bill_auto_cat_pill"
                    )

                    // Scoped Pop-List Category Picker (Household Categories vs Personal Categories — never flips tab)
                    CompactCategoryPickerField(
                        label = if (isHouseholdBill) {
                            tr(language, "Kundi la Bili ya Nyumbani (${availableBillCats.size})", "Household Bill Category (${availableBillCats.size})")
                        } else {
                            tr(language, "Kundi la Bili Binafsi (${availableBillCats.size})", "Personal Bill Category (${availableBillCats.size})")
                        },
                        categories = availableBillCats,
                        selectedCategoryName = category,
                        language = language,
                        onSelectCategory = { picked ->
                            category = picked
                        },
                        onOpenCategoryManager = onOpenCategoryManager,
                        newCategoryButtonTestTag = "bill_editor_new_category_chip",
                        popGridButtonTestTag = "bill_editor_category_pop_grid_btn"
                    )

                    OutlinedTextField(
                        value = payee,
                        onValueChange = { newVal ->
                            payee = newVal
                            val slash = AutoAccountingEngine.parseSlashTag(newVal)
                            when {
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.HOUSEHOLD_BILL -> {
                                    isHouseholdBill = true
                                    if (FormatUtils.householdBillCategories.none { it.equals(category, ignoreCase = true) }) {
                                        category = FormatUtils.householdBillCategories.first()
                                    }
                                }
                                slash.hasSlashTag && slash.detectedBucket == AutoBucket.BILL -> {
                                    isHouseholdBill = false
                                    if (FormatUtils.personalBillCategories.none { it.equals(category, ignoreCase = true) }) {
                                        category = FormatUtils.personalBillCategories.first()
                                    }
                                }
                                AutoAccountingEngine.isHouseholdParty(newVal, learnedHouseholdNames) -> {
                                    isHouseholdBill = true
                                }
                            }
                        },
                        label = { Text(tr(language, "Mpokeaji (hiari)", "Payee / Recipient (optional)"), style = MaterialTheme.typography.labelSmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("bill_payee_input")
                    )

                    RecognizedNameSuggestionsBar(
                        query = payee,
                        knownParties = knownParties,
                        language = language,
                        onSelectParty = { selected ->
                            payee = selected.name
                            if (selected.role == PartyRole.HOUSEHOLD) {
                                isHouseholdBill = true
                                if (name.isBlank()) name = tr(language, "Bili ya Nyumbani", "Household Bill")
                            }
                        }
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

                    // Side-by-side compact toggle chips for Recurring & Paid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = recurring,
                            onClick = { recurring = !recurring },
                            shape = CircleShape,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.EventRepeat,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tr(language, "Inajirudia Mwezi", "Monthly"),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f).height(34.dp)
                        )
                        FilterChip(
                            selected = paid,
                            onClick = { paid = !paid },
                            shape = CircleShape,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tr(language, "Imelipwa", "Already Paid"),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f).height(34.dp)
                        )
                    }

                    if (paid && NetworkFeeEngine.hasFeeByDefault(method)) {
                        NetworkBankFeeInputSection(
                            channel = method,
                            mainAmount = amountText.toDoubleOrNull() ?: 0.0,
                            feeText = feeText,
                            onFeeTextChange = { feeText = it },
                            currency = currency,
                            language = language,
                            defaultOperation = tz.mengidata.app.data.accounting.FeeOperationType.SEND_SAME_NETWORK,
                            contextText = "$name $payee $notes",
                            compact = true,
                            category = category
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(tr(language, "Maelezo mafupi (hiari)", "Short notes (optional)"), style = MaterialTheme.typography.labelSmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorText != null) {
                        Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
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
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("cancel_bill_btn")
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (name.isBlank() || amt <= 0.0) {
                                errorText = tr(language, "Jaza jina la bili na kiasi sahihi.", "Enter bill name and a valid amount.")
                                return@Button
                            }
                            val nameSlash = AutoAccountingEngine.parseSlashTag(name)
                            val cleanName = AutoAccountingEngine.stripSlashTag(name).trim().removePrefix("@").trim().ifBlank {
                                if (isHouseholdBill) tr(language, "Bili ya Nyumbani", "Household Bill")
                                else tr(language, "Bili", "Bill")
                            }
                            val finalUniqueName = cleanName
                            val cleanPayee = AutoAccountingEngine.stripSlashTag(payee).ifBlank {
                                if (nameSlash.hasSlashTag) nameSlash.cleanName else ""
                            }
                            val resolvedScope = if (isHouseholdBill) {
                                AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD
                            } else {
                                AutoAccountingEngine.BILL_SCOPE_PERSONAL
                            }
                            val resolvedCategory = category.ifBlank {
                                if (isHouseholdBill) FormatUtils.householdBillCategories.first()
                                else FormatUtils.personalBillCategories.first()
                            }
                            val feeOverride: Double = when {
                                !paid || !NetworkFeeEngine.hasFeeByDefault(method) -> 0.0
                                NetworkFeeEngine.isFeeExemptPurchase(
                                    category = resolvedCategory,
                                    description = "$finalUniqueName $notes",
                                    party = cleanPayee
                                ) -> 0.0
                                feeText.isBlank() || feeText.trim() == "0" -> 0.0
                                else -> feeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            }
                            val base = initial ?: BillEntity(id = "", name = finalUniqueName)
                            onSave(
                                base.copy(
                                    name = finalUniqueName,
                                    payee = cleanPayee,
                                    category = resolvedCategory,
                                    amount = amt,
                                    dueDate = dueDate.ifBlank { FormatUtils.todayIso() },
                                    method = method,
                                    recurring = recurring,
                                    paid = paid,
                                    paidDate = if (paid) base.paidDate.ifBlank { FormatUtils.todayIso() } else "",
                                    notes = notes.trim(),
                                    billScope = resolvedScope
                                ),
                                feeOverride
                            )
                        },
                        enabled = cleanCandidateBillName.length >= 2,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(42.dp)
                            .testTag("save_bill_btn")
                    ) {
                        Text(tr(language, "Hifadhi Bili", "Save Bill"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
