package tz.mengidata.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.components.MengiMotion
import tz.mengidata.app.ui.components.PremiumReveal
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import tz.mengidata.app.ui.components.LuxuryDialogContent
import tz.mengidata.app.ui.components.LuxuryOptionPill
import tz.mengidata.app.ui.components.LuxuryRotatingChevron
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.ModernSearchBar
import tz.mengidata.app.ui.components.OneUiDialogShape
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiFloatingFab
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.ReUiButtonShape
import tz.mengidata.app.ui.components.ReUiDropdownShape
import tz.mengidata.app.ui.components.RecognizedNameSuggestionsBar
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.accessibleCategoryAccent
import tz.mengidata.app.ui.components.bucketVisualColors
import tz.mengidata.app.ui.components.categoryIconForKey
import tz.mengidata.app.ui.components.categoryIconForName
import tz.mengidata.app.ui.components.luxuryPressScale
import tz.mengidata.app.ui.components.luxurySpecularTopEdge
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.components.rememberLuxuryHaptic
import tz.mengidata.app.ui.theme.ContrastAccessibility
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
    onSaveAutoExpense: (TransactionEntity) -> Unit = {},
    onDeleteAutoExpense: (String) -> Unit = {},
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
    var editingAutoExpense by remember { mutableStateOf<BillLedgerEntry.AutoExpense?>(null) }
    var pendingDeleteAutoTxnId by remember { mutableStateOf<String?>(null) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var expandOldBillGroups by rememberSaveable { mutableStateOf(false) }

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

    val billsTodayIso = FormatUtils.todayIso()
    val isPastMonthSelected = activeMonthKey < currentMonthKey
    val (recentDailyGroups, oldDailyGroups) = remember(
        activeDailyGroups,
        billsTodayIso,
        isPastMonthSelected,
        search
    ) {
        BillsComparisonEngine.partitionRecentAndOldGroups(
            groups = activeDailyGroups,
            todayIso = billsTodayIso,
            isPastMonthSelected = isPastMonthSelected,
            searchQuery = search
        )
    }

    val activeTotalCount = comparison.countFor(selectedCategoryTab)
    val activeUnpaidCount = comparison.unpaidCountFor(selectedCategoryTab)
    val activeOverdueCount = comparison.overdueCountFor(selectedCategoryTab)
    val activePaidCount = comparison.paidCountFor(selectedCategoryTab)
    val activeAutoCount = comparison.autoCountFor(selectedCategoryTab)

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWide = maxWidth >= 740.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header", contentType = "header") {
                val headerColors = LocalMengiColors.current
                OneUiScreenHeader(
                    title = tr(language, "Bili", "Bills"),
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { showCategoryManager = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, headerColors.cardBorder),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("bills_manage_categories_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Category,
                                        contentDescription = tr(language, "Simamia Makundi", "Manage Categories"),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onExportBillsCsv,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("bills_screen_export_csv_btn")
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "CSV",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                )
            }

            // Independent Monthly Switcher Bar: Sleek borderless horizontal month pills with 48.dp touch targets and crisp typography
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
                        val monthHaptic = rememberLuxuryHaptic()
                        val monthPerf = LocalDevicePerformance.current
                        val monthAnimOn = monthPerf.animationScale > 0.01f
                        comparison.availableMonths.forEach { monthSummary ->
                            val isSelected = monthSummary.monthKey == activeMonthKey
                            val monthName = FormatUtils.monthYearLabel(monthSummary.monthKey, language)
                            val pillLabel = monthName
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                animationSpec = if (!monthAnimOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                                label = "bill_month_bg"
                            )
                            val border by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else billColors.cardBorder,
                                animationSpec = if (!monthAnimOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                                label = "bill_month_border"
                            )
                            val fg = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            val unselectedAccent = MaterialTheme.colorScheme.primary
                            val monthInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    monthHaptic(true)
                                    if (!isSelected) {
                                        onSelectMonth(monthSummary.monthKey)
                                    }
                                },
                                interactionSource = monthInteraction,
                                shape = RoundedCornerShape(15.dp),
                                color = bg,
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, border),
                                shadowElevation = if (isSelected) 2.dp else 1.dp,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .luxuryPressScale(monthInteraction, pressedScale = 0.945f)
                                    .luxurySpecularTopEdge(15.dp, if (isSelected) 0.24f else if (billColors.isDark) 0.09f else 0.30f)
                                    .testTag("bill_month_pill_${monthSummary.monthKey}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = if (isSelected) fg else unselectedAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = pillLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = fg,
                                        maxLines = 1
                                    )
                                    if (monthSummary.totalCount > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) {
                                                fg.copy(alpha = 0.16f)
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            }
                                        ) {
                                            Text(
                                                text = "${monthSummary.totalCount}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSelected) fg else MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Automatic Household vs Personal comparison hero card
            item(key = "comparison_overview", contentType = "comparison_overview") {
                PremiumReveal(delayMillis = 0) {
                    BillsComparisonOverviewCard(
                        summary = comparison,
                        selectedTab = selectedCategoryTab,
                        currency = currency,
                        language = language,
                        onSelectTab = {
                            if (selectedCategoryTab != it) {
                                selectedCategoryTab = it
                                billCategoryFilter = null
                            }
                        },
                        onPayAllDueBills = onPayAllDueBills
                    )
                }
            }

            item(key = "search_and_filters", contentType = "search_and_filters") {
                val billColors = LocalMengiColors.current
                val catPillActive = showBillCategoryPop || billCategoryFilter != null
                val activeBillCatMeta = remember(billFilterCategories, billCategoryFilter) {
                    billCategoryFilter?.let { cf ->
                        billFilterCategories.firstOrNull { it.name.equals(cf, ignoreCase = true) }
                    }
                }
                val activeBillCatAccent = if (activeBillCatMeta != null) {
                    tz.mengidata.app.ui.components.accessibleCategoryAccent(activeBillCatMeta.colorHex)
                } else {
                    MaterialTheme.colorScheme.primary
                }

                // Clean borderless Search + Single-Row Horizontal Filter & Category Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModernSearchBar(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = if (selectedCategoryTab == BillCategoryTab.HOUSEHOLD) {
                            tr(language, "Tafuta bili ya nyumbani au tarehe...", "Search household bill or date...")
                        } else {
                            tr(language, "Tafuta bili binafsi au matumizi...", "Search personal bill or expense...")
                        },
                        inputTestTag = "bills_search_input",
                        clearContentDescription = tr(language, "Futa utafutaji", "Clear search"),
                        accentColor = activeBillCatAccent,
                        matchCount = activeDailyGroups.sumOf { it.entries.size }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        data class BillStatusTab(
                            val key: String,
                            val label: String,
                            val count: Int,
                            val icon: androidx.compose.ui.graphics.vector.ImageVector,
                            val tint: Color
                        )
                        val statusTabs = listOf(
                            BillStatusTab(
                                key = "all",
                                label = tr(language, "Zote", "All"),
                                count = activeTotalCount,
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                tint = MaterialTheme.colorScheme.primary
                            ),
                            BillStatusTab(
                                key = "unpaid",
                                label = tr(language, "Hazijalipwa", "Unpaid"),
                                count = activeUnpaidCount,
                                icon = Icons.Rounded.Schedule,
                                tint = Color(0xFF9A580B)
                            ),
                            BillStatusTab(
                                key = "overdue",
                                label = tr(language, "Zimechelewa", "Overdue"),
                                count = activeOverdueCount,
                                icon = Icons.Rounded.WarningAmber,
                                tint = LocalMengiColors.current.expense
                            ),
                            BillStatusTab(
                                key = "paid",
                                label = tr(language, "Zimelipwa", "Paid"),
                                count = activePaidCount,
                                icon = Icons.Rounded.CheckCircle,
                                tint = Color(0xFF166E4E)
                            ),
                            BillStatusTab(
                                key = "auto",
                                label = tr(language, "Auto", "Auto"),
                                count = activeAutoCount,
                                icon = Icons.Rounded.Autorenew,
                                tint = Color(0xFF333540)
                            )
                        )
                        statusTabs.forEach { tab ->
                            BillsSolidFilterPill(
                                label = tab.label,
                                count = tab.count,
                                icon = tab.icon,
                                accentColor = tab.tint,
                                selected = filter == tab.key,
                                onClick = { filter = tab.key },
                                modifier = Modifier.testTag("bill_filter_${tab.key}")
                            )
                        }

                        val catHaptic = rememberLuxuryHaptic()
                        val catPerf = LocalDevicePerformance.current
                        val catAnimOn = catPerf.animationScale > 0.01f
                        val catPillBg by animateColorAsState(
                            targetValue = when {
                                catPillActive -> activeBillCatAccent
                                billColors.isDark -> Color(0xFF1A1A1F)
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            animationSpec = if (!catAnimOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                            label = "bill_cat_pill_bg"
                        )
                        val catPillBorder by animateColorAsState(
                            targetValue = if (catPillActive) activeBillCatAccent else billColors.cardBorder,
                            animationSpec = if (!catAnimOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                            label = "bill_cat_pill_border"
                        )
                        val catPillFg = if (catPillActive) {
                            if (activeBillCatAccent.luminance() > 0.42f) Color(0xFF0A0F1A) else Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        val unselectedCatAccent = if (activeBillCatMeta != null) {
                            activeBillCatAccent
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        val catPillInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                catHaptic(true)
                                showBillCategoryPop = true
                            },
                            interactionSource = catPillInteraction,
                            shape = RoundedCornerShape(14.dp),
                            color = catPillBg,
                            border = BorderStroke(if (catPillActive) 1.5.dp else 1.dp, catPillBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .luxuryPressScale(catPillInteraction, pressedScale = 0.945f)
                                .luxurySpecularTopEdge(14.dp, if (catPillActive) 0.22f else if (billColors.isDark) 0.09f else 0.30f)
                                .testTag("bill_category_pop_filter_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = if (activeBillCatMeta != null) {
                                        tz.mengidata.app.ui.components.categoryIconForKey(activeBillCatMeta.iconKey)
                                    } else {
                                        Icons.Rounded.Category
                                    },
                                    contentDescription = null,
                                    tint = if (catPillActive) catPillFg else unselectedCatAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = if (billCategoryFilter != null) {
                                        FormatUtils.localizedCategory(billCategoryFilter!!, language)
                                    } else {
                                        tr(language, "Makundi", "Categories")
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = catPillFg,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = catPillFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (billCategoryFilter != null) {
                            val clearInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    catHaptic(false)
                                    billCategoryFilter = null
                                },
                                interactionSource = clearInteraction,
                                shape = RoundedCornerShape(14.dp),
                                color = billColors.expenseSoft,
                                border = BorderStroke(1.dp, billColors.expense.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .luxuryPressScale(clearInteraction, pressedScale = 0.945f)
                                    .luxurySpecularTopEdge(14.dp, if (billColors.isDark) 0.12f else 0.30f)
                                    .testTag("clear_bill_category_filter_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = tr(language, "Ondoa kichujio", "Clear filter"),
                                        tint = billColors.expense,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = tr(language, "Futa", "Clear"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = billColors.expense,
                                        maxLines = 1
                                    )
                                }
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
                val emitBillGroups: (List<tz.mengidata.app.data.accounting.DailyBillGroup>, String) -> Unit = { groups, keyPrefix ->
                    groups.forEach { dayGroup ->
                        item(
                            key = "day_header_${keyPrefix}_${selectedCategoryTab.name}_${dayGroup.dayIso}",
                            contentType = "day_header"
                        ) {
                            val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                                    placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                                    fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                                )
                            ) {
                                BillsDailyGroupHeader(
                                    group = dayGroup,
                                    tab = selectedCategoryTab,
                                    currency = currency,
                                    language = language
                                )
                            }
                        }

                        val renderDailyEntry: @Composable (BillLedgerEntry, Modifier) -> Unit = { entry, itemMod ->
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
                                        modifier = itemMod,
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
                                        language = language,
                                        modifier = itemMod,
                                        onEdit = { editingAutoExpense = entry },
                                        onQuickSwitchScope = {
                                            val txn = entry.txn
                                            val movingToPersonal = entry.tab == BillCategoryTab.HOUSEHOLD
                                            val updatedTxn = if (movingToPersonal) {
                                                val personalCats = buildAllBillCategories(
                                                    categories = categories,
                                                    prioritizeHousehold = false
                                                )
                                                val matchedPersonalCat = CategoryAnalyticsEngine.autoMatchCategoryForText(
                                                    inputText = "${txn.description} ${txn.party}".trim(),
                                                    categories = personalCats,
                                                    preferredType = "expense"
                                                )?.category?.name
                                                val safeCategory = when {
                                                    !matchedPersonalCat.isNullOrBlank() -> matchedPersonalCat
                                                    txn.category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                                                        txn.category.equals("Bili ya Nyumbani", ignoreCase = true) ||
                                                        txn.category.isBlank() -> FormatUtils.personalBillCategories.first()
                                                    else -> txn.category
                                                }
                                                txn.copy(
                                                    source = AutoAccountingEngine.PERSONAL_EXPENSE_SOURCE,
                                                    category = safeCategory
                                                )
                                            } else {
                                                txn.copy(
                                                    source = AutoAccountingEngine.HOUSEHOLD_SOURCE,
                                                    category = AutoAccountingEngine.HOUSEHOLD_CATEGORY
                                                )
                                            }
                                            onSaveAutoExpense(updatedTxn)
                                            selectedCategoryTab = if (movingToPersonal) {
                                                BillCategoryTab.PERSONAL
                                            } else {
                                                BillCategoryTab.HOUSEHOLD
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        if (isWide) {
                            items(
                                items = dayGroup.entries.chunked(2),
                                key = { row -> "${keyPrefix}_${selectedCategoryTab.name}_row_${row.first().stableKey}" },
                                contentType = { "bill_row_pair" }
                            ) { rowEntries ->
                                val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                                val rowAnimModifier = Modifier.animateItem(
                                    fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                                    placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                                    fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                                )
                                Row(
                                    modifier = rowAnimModifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    renderDailyEntry(rowEntries[0], Modifier.weight(1f))
                                    if (rowEntries.size > 1) {
                                        renderDailyEntry(rowEntries[1], Modifier.weight(1f))
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(
                                items = dayGroup.entries,
                                key = { "${keyPrefix}_${selectedCategoryTab.name}_${it.stableKey}" },
                                contentType = { entry ->
                                    when (entry) {
                                        is BillLedgerEntry.ScheduledBill -> "bill_card"
                                        is BillLedgerEntry.AutoExpense -> "auto_expense_card"
                                    }
                                }
                            ) { entry ->
                                val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                                val itemAnimModifier = Modifier.animateItem(
                                    fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                                    placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                                    fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                                )
                                renderDailyEntry(entry, itemAnimModifier)
                            }
                        }
                    }
                }

                emitBillGroups(recentDailyGroups, "recent")

                if (oldDailyGroups.isNotEmpty()) {
                    item(
                        key = "bills_old_groups_toggle_${selectedCategoryTab.name}",
                        contentType = "bills_old_toggle"
                    ) {
                        val billToggleColors = LocalMengiColors.current
                        val oldCount = remember(oldDailyGroups) { oldDailyGroups.sumOf { it.entries.size } }
                        val oldTotal = remember(oldDailyGroups) {
                            tz.mengidata.app.data.accounting.FinancialMathEngine.sumMoneyOf(oldDailyGroups) { it.dayTotal }
                        }
                        val billToggleHaptic = rememberLuxuryHaptic()
                        val billToggleInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                billToggleHaptic(false)
                                expandOldBillGroups = !expandOldBillGroups
                            },
                            interactionSource = billToggleInteraction,
                            shape = RoundedCornerShape(16.dp),
                            color = billToggleColors.subtleSurface,
                            border = BorderStroke(1.dp, billToggleColors.luxuryGoldBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .luxuryPressScale(billToggleInteraction, pressedScale = 0.968f)
                                .luxurySpecularTopEdge(16.dp, if (billToggleColors.isDark) 0.24f else 0.55f, tintColor = billToggleColors.luxuryGold)
                                .testTag("bills_old_groups_toggle_btn")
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
                                        border = BorderStroke(1.dp, billToggleColors.cardBorder),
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
                                                "Bili za Zamani ($oldCount)",
                                                "Older Bills ($oldCount)"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (expandOldBillGroups) {
                                                tr(
                                                    language,
                                                    "Inaonyesha siku ${oldDailyGroups.size} zilizopita",
                                                    "Showing ${oldDailyGroups.size} past days"
                                                )
                                            } else {
                                                tr(
                                                    language,
                                                    "Siku ${oldDailyGroups.size} zilizopita · Jumla ${FormatUtils.formatCompactMoney(oldTotal, currency)}",
                                                    "${oldDailyGroups.size} past days · Total ${FormatUtils.formatCompactMoney(oldTotal, currency)}"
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
                                    border = BorderStroke(1.dp, billToggleColors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (expandOldBillGroups) {
                                                tr(language, "Funga", "Minimize")
                                            } else {
                                                tr(language, "Fungua", "Show")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        LuxuryRotatingChevron(
                                            expanded = expandOldBillGroups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            size = 16.dp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (expandOldBillGroups) {
                        emitBillGroups(oldDailyGroups, "old")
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
                selectedCategoryTab = if (AutoAccountingEngine.isHouseholdBill(bill)) {
                    BillCategoryTab.HOUSEHOLD
                } else {
                    BillCategoryTab.PERSONAL
                }
                showEditor = false
                editingBill = null
            }
        )
    }

    editingAutoExpense?.let { autoEntry ->
        AutoBillExpenseEditorDialog(
            entry = autoEntry,
            categories = categories,
            knownParties = knownParties,
            currency = currency,
            language = language,
            onOpenCategoryManager = { showCategoryManager = true },
            onDismiss = { editingAutoExpense = null },
            onRequestDelete = { txnId ->
                editingAutoExpense = null
                pendingDeleteAutoTxnId = txnId
            },
            onSave = { updatedTxn, targetTab ->
                onSaveAutoExpense(updatedTxn)
                selectedCategoryTab = targetTab
                editingAutoExpense = null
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

    pendingDeleteAutoTxnId?.let { txnId ->
        ConfirmActionDialog(
            title = tr(language, "Futa muamala huu?", "Delete this auto bill?"),
            message = tr(
                language,
                "Muamala huu wa matumizi utaondolewa kwenye Bili na Miamala.",
                "This expense record will be removed from Bills and Transactions."
            ),
            confirmLabel = tr(language, "Futa", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = {
                onDeleteAutoExpense(txnId)
                pendingDeleteAutoTxnId = null
            },
            onDismiss = { pendingDeleteAutoTxnId = null }
        )
    }
}

@Composable
internal fun BillScopeSegmentedSwitcher(
    isHouseholdSelected: Boolean,
    householdCount: Int?,
    personalCount: Int?,
    householdFirst: Boolean,
    language: AppLanguage,
    onSelectHousehold: () -> Unit,
    onSelectPersonal: () -> Unit,
    householdTestTag: String,
    personalTestTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    val householdAccent = if (colors.isDark) Color(0xFF2C2C30) else Color(0xFF161C2B)
    val householdBorder = if (colors.isDark) Color(0xFF525258) else Color(0xFF161C2B)
    val householdInk = MaterialTheme.colorScheme.primary
    val smokeAccent = if (colors.isDark) Color(0xFF222225) else Color(0xFF3E485C)
    val smokeInk = if (colors.isDark) Color(0xFFCECED4) else Color(0xFF3E485C)
    val householdTitle = if (householdCount != null) {
        tr(language, "Nyumbani", "Household")
    } else {
        tr(language, "Bili ya Nyumbani", "Household Bill")
    }
    val personalTitle = if (personalCount != null) {
        tr(language, "Binafsi", "Personal")
    } else {
        tr(language, "Bili Binafsi", "Personal Bill")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.subtleSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (householdFirst) {
                BillScopeOptionPill(
                    title = householdTitle,
                    count = householdCount,
                    icon = Icons.Rounded.Home,
                    selected = isHouseholdSelected,
                    accentFill = householdAccent,
                    accentBorder = householdBorder,
                    accentInk = householdInk,
                    onClick = onSelectHousehold,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(householdTestTag)
                )
                BillScopeOptionPill(
                    title = personalTitle,
                    count = personalCount,
                    icon = Icons.Rounded.Person,
                    selected = !isHouseholdSelected,
                    accentFill = smokeAccent,
                    accentBorder = Color(0xFF6B6D7C),
                    accentInk = smokeInk,
                    onClick = onSelectPersonal,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(personalTestTag)
                )
            } else {
                BillScopeOptionPill(
                    title = personalTitle,
                    count = personalCount,
                    icon = Icons.Rounded.Person,
                    selected = !isHouseholdSelected,
                    accentFill = smokeAccent,
                    accentBorder = Color(0xFF6B6D7C),
                    accentInk = smokeInk,
                    onClick = onSelectPersonal,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(personalTestTag)
                )
                BillScopeOptionPill(
                    title = householdTitle,
                    count = householdCount,
                    icon = Icons.Rounded.Home,
                    selected = isHouseholdSelected,
                    accentFill = householdAccent,
                    accentBorder = householdBorder,
                    accentInk = householdInk,
                    onClick = onSelectHousehold,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(householdTestTag)
                )
            }
        }
    }
}

@Composable
private fun BillScopeOptionPill(
    title: String,
    count: Int?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentFill: Color,
    accentBorder: Color,
    accentInk: Color,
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
            isPressed && animationsActive -> 0.96f
            else -> 1f
        },
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "bill_scope_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentFill else Color.Transparent,
        animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
        label = "bill_scope_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentBorder else Color.Transparent,
        animationSpec = if (!animationsActive) snap() else tween(200, easing = MengiMotion.StandardEasing),
        label = "bill_scope_border"
    )

    Surface(
        onClick = {
            haptic(true)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = if (selected) BorderStroke(1.2.dp, borderColor) else null,
        shadowElevation = if (selected && !colors.isDark) 2.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .luxurySpecularTopEdge(12.dp, highlightAlpha = if (selected) 0.20f else 0f, enabled = selected)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else accentInk,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count != null) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = if (selected) {
                        Color.White.copy(alpha = 0.24f)
                    } else if (colors.isDark) {
                        Color(0xFF1F1F26)
                    } else {
                        Color(0xFFE1E6EF)
                    }
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Builds the complete list of ALL categories for Household Bill and Personal Bill pickers/filters.
 * Keeps the active bill scope's most common categories first for fast picking, then appends every
 * remaining bill, expense, default, and user-created category so no category is ever hidden.
 */
internal fun buildAllBillCategories(
    categories: List<TransactionCategoryEntity>,
    prioritizeHousehold: Boolean
): List<TransactionCategoryEntity> {
    val dbAll = categories
    val defaultAll = CategoryAnalyticsEngine.defaultCategories()
    val seen = mutableSetOf<String>()
    val result = mutableListOf<TransactionCategoryEntity>()
    val byName = (defaultAll + dbAll).associateBy { it.name.trim().lowercase(Locale.ROOT) }

    fun isHouseholdOnlyCategory(rawName: String): Boolean {
        val clean = rawName.trim()
        return clean.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
            clean.equals("Bili ya Nyumbani", ignoreCase = true)
    }

    fun addByName(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        if (!prioritizeHousehold && isHouseholdOnlyCategory(clean)) return
        val key = clean.lowercase(Locale.ROOT)
        if (key !in seen) {
            seen += key
            val smartIcon = CategoryAnalyticsEngine.resolveSmartIconKey(clean, null)
            result += byName[key] ?: TransactionCategoryEntity(
                id = "bill_all_$key",
                name = clean,
                type = "expense",
                colorHex = CategoryAnalyticsEngine.uniqueColorHexForIcon(smartIcon),
                iconKey = smartIcon
            )
        }
    }

    val primaryNames = if (prioritizeHousehold) FormatUtils.householdBillCategories else FormatUtils.personalBillCategories
    val secondaryNames = if (prioritizeHousehold) FormatUtils.personalBillCategories else FormatUtils.householdBillCategories

    primaryNames.forEach { addByName(it) }
    secondaryNames.forEach { addByName(it) }
    FormatUtils.billCategories.forEach { addByName(it) }
    FormatUtils.expenseCategories.forEach { addByName(it) }

    // Include ALL user-created and default categories (excluding Household-only category when editing Personal Bill)
    dbAll.forEach { cat ->
        val key = cat.name.trim().lowercase(Locale.ROOT)
        if (key.isNotBlank() && key !in seen && (prioritizeHousehold || !isHouseholdOnlyCategory(cat.name))) {
            seen += key
            result += cat
        }
    }
    defaultAll.forEach { cat ->
        val key = cat.name.trim().lowercase(Locale.ROOT)
        if (key.isNotBlank() && key !in seen && (prioritizeHousehold || !isHouseholdOnlyCategory(cat.name))) {
            seen += key
            result += cat
        }
    }
    return result
}

@Composable
private fun BillsSolidFilterPill(
    label: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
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
            isPressed && animationsActive -> 0.95f
            else -> 1f
        },
        animationSpec = if (!animationsActive) snap() else MengiMotion.snappySpring(),
        label = "bill_filter_pill_scale"
    )
    val unselectedBg = if (colors.isDark) Color(0xFF1A1A1F) else MaterialTheme.colorScheme.surfaceContainerLow
    val selectedFill = accentColor
    val selectedFg = if (selectedFill.luminance() > 0.44f) Color(0xFF0A0F1A) else Color.White
    val unselectedAccent = ContrastAccessibility.ensureAccessibleForeground(
        preferred = when {
            colors.isDark && accentColor == Color(0xFF333540) -> Color(0xFFD6D6E0)
            colors.isDark && accentColor == Color(0xFF9A580B) -> Color(0xFFF0BE78)
            colors.isDark && accentColor == Color(0xFF166E4E) -> Color(0xFF7FD9B3)
            else -> accentColor
        },
        background = unselectedBg,
        minRatio = 4.5f
    )

    val bg by animateColorAsState(
        targetValue = if (selected) selectedFill else unselectedBg,
        animationSpec = if (!animationsActive) snap() else tween(180, easing = MengiMotion.StandardEasing),
        label = "bill_filter_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            lerp(selectedFill, Color.White, 0.25f)
        } else {
            colors.cardBorder
        },
        animationSpec = if (!animationsActive) snap() else tween(180, easing = MengiMotion.StandardEasing),
        label = "bill_filter_pill_border"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedFg else MaterialTheme.colorScheme.onSurface,
        animationSpec = if (!animationsActive) snap() else tween(180, easing = MengiMotion.StandardEasing),
        label = "bill_filter_pill_fg"
    )
    Surface(
        onClick = {
            haptic(true)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .luxurySpecularTopEdge(14.dp, if (selected) 0.22f else if (colors.isDark) 0.09f else 0.30f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) selectedFg else unselectedAccent,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1
            )
            Surface(
                shape = CircleShape,
                color = if (selected) {
                    selectedFg.copy(alpha = 0.24f)
                } else {
                    unselectedAccent.copy(alpha = if (colors.isDark) 0.20f else 0.13f)
                }
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) selectedFg else unselectedAccent,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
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

    val resolvedCatAccent = tz.mengidata.app.ui.components.accessibleCategoryAccent(
        categoryMeta?.colorHex
            ?: CategoryAnalyticsEngine.uniqueColorHexForIcon(
                CategoryAnalyticsEngine.resolveSmartIconKey(bill.category, categoryMeta?.iconKey)
            )
    )
    val badgeBg = when {
        bill.paid -> colors.incomeSoft
        isHighToday || isOverdue -> highColors.softBg
        isHousehold -> householdColors.softBg
        else -> resolvedCatAccent.copy(alpha = if (colors.isDark) 0.22f else 0.13f)
    }
    val badgeFg = when {
        bill.paid -> colors.income
        isHighToday || isOverdue -> highColors.ink
        isHousehold -> householdColors.dot
        else -> resolvedCatAccent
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
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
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

        val cleanNotes = bill.notes.trim()
        if (cleanNotes.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.subtleSurface,
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bill_card_notes_${bill.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Notes,
                        contentDescription = tr(language, "Maelezo mafupi", "Short note"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = cleanNotes,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                val payHaptic = rememberLuxuryHaptic()
                val payPerf = LocalDevicePerformance.current
                val payAnimOn = payPerf.animationScale > 0.01f
                val payInteraction = remember { MutableInteractionSource() }
                val payBg by animateColorAsState(
                    targetValue = if (bill.paid) colors.incomeSoft else MaterialTheme.colorScheme.primary,
                    animationSpec = if (!payAnimOn) snap() else tween(180, easing = MengiMotion.StandardEasing),
                    label = "bill_pay_btn_bg"
                )
                Surface(
                    onClick = {
                        payHaptic(false)
                        onTogglePaid()
                    },
                    interactionSource = payInteraction,
                    shape = CircleShape,
                    color = payBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 42.dp)
                        .luxuryPressScale(payInteraction, pressedScale = 0.94f)
                        .luxurySpecularTopEdge(21.dp, if (bill.paid) 0.14f else 0.24f)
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
                        modifier = Modifier.size(48.dp)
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
                        shape = ReUiDropdownShape,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, LocalMengiColors.current.cardBorder)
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
            val schedHaptic = rememberLuxuryHaptic()
            val schedInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    schedHaptic(false)
                    onScheduleNextMonth()
                },
                interactionSource = schedInteraction,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .luxuryPressScale(schedInteraction, pressedScale = 0.975f)
                    .luxurySpecularTopEdge(14.dp, if (colors.isDark) 0.14f else 0.34f)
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
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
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
                    BillScopeSegmentedSwitcher(
                        isHouseholdSelected = isHouseholdBill,
                        householdCount = null,
                        personalCount = null,
                        householdFirst = false,
                        language = language,
                        onSelectHousehold = {
                            isHouseholdBill = true
                            if (category.isBlank()) {
                                category = FormatUtils.householdBillCategories.first()
                            }
                        },
                        onSelectPersonal = {
                            isHouseholdBill = false
                            if (category.isBlank() ||
                                category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                                category.equals("Bili ya Nyumbani", ignoreCase = true)
                            ) {
                                category = FormatUtils.personalBillCategories.first()
                            }
                        },
                        householdTestTag = "bill_type_household",
                        personalTestTag = "bill_type_personal"
                    )

                    // Scoped Quick Bill Templates Strip (stays strictly inside selected Household vs Personal tab)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        quickBillTemplates.forEach { (presetName, presetPayee, presetCat) ->
                            val selectedPreset = name.equals(presetName, ignoreCase = true)
                            LuxuryOptionPill(
                                label = presetName,
                                selected = selectedPreset,
                                onClick = {
                                    name = presetName
                                    if (presetPayee.isNotBlank() && payee.isBlank()) {
                                        payee = presetPayee
                                    }
                                    category = presetCat
                                    errorText = null
                                },
                                leadingIcon = categoryIconForName(presetCat),
                                unselectedContainerColor = colors.subtleSurface
                            )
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
                            // Always keep the user's explicit Personal/Household Bill choice — never force Household
                            payee = selected.name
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
                            LuxuryOptionPill(
                                label = FormatUtils.localizedMethod(m, language),
                                selected = selectedMethod,
                                onClick = { method = m },
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedBorderColor = MaterialTheme.colorScheme.secondary,
                                unselectedContainerColor = colors.subtleSurface
                            )
                        }
                    }

                    // Side-by-side compact toggle chips for Recurring & Paid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LuxuryOptionPill(
                            label = tr(language, "Inajirudia Mwezi", "Monthly"),
                            selected = recurring,
                            onClick = { recurring = !recurring },
                            leadingIcon = Icons.Rounded.EventRepeat,
                            modifier = Modifier.weight(1f)
                        )
                        LuxuryOptionPill(
                            label = tr(language, "Imelipwa", "Already Paid"),
                            selected = paid,
                            onClick = { paid = !paid },
                            leadingIcon = Icons.Rounded.CheckCircle,
                            selectedContainerColor = colors.incomeSoft,
                            selectedContentColor = colors.income,
                            selectedBorderColor = colors.income,
                            modifier = Modifier.weight(1f)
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
                        shape = ReUiButtonShape,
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
                        shape = ReUiButtonShape,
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
}

