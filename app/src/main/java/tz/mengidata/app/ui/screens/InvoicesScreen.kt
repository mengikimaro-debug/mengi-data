package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.components.MengiMotion
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.FinancialMathEngine
import tz.mengidata.app.data.accounting.InvoiceLabourEngine
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.SavedPublicPdf
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AnimatedMetricProgressBar
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.HeroDashboardCard
import tz.mengidata.app.ui.components.HeroDashboardEyebrow
import tz.mengidata.app.ui.components.HeroStatusCapsule
import tz.mengidata.app.ui.components.LuxuryDialogContent
import tz.mengidata.app.ui.components.LuxuryOptionPill
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.ModernSearchBar
import tz.mengidata.app.ui.components.OneUiDialogShape
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiFloatingFab
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.PastMonthSelectorRow
import tz.mengidata.app.ui.components.PeriodSelectorRow
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.ReUiButtonShape
import tz.mengidata.app.ui.components.ReUiSheetDragHandle
import tz.mengidata.app.ui.components.RecognizedNameSuggestionsBar
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.UniqueHandleStatusBar
import tz.mengidata.app.ui.components.luxuryPressScale
import tz.mengidata.app.ui.components.luxurySpecularTopEdge
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.components.rememberLuxuryHaptic
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.heroDashboardBrush
import tz.mengidata.app.viewmodel.PastMonthSummary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicesScreen(
    invoices: List<InvoiceWithItems>,
    knownParties: List<PartySummary> = emptyList(),
    selectedPeriod: PeriodFilter = PeriodFilter.MONTH,
    selectedPastMonthKey: String = FormatUtils.previousMonthKey(),
    completedPastMonths: List<PastMonthSummary> = emptyList(),
    onSelectPeriod: (PeriodFilter) -> Unit = {},
    onSelectPastMonth: (String) -> Unit = {},
    settings: BusinessSettingsEntity,
    language: AppLanguage,
    generateNextNumber: suspend () -> String,
    onSaveInvoice: (InvoiceEntity, List<InvoiceItemEntity>) -> Unit,
    onMarkPaid: (invoiceId: String, walletChannel: String) -> Unit,
    onRecordPayment: (invoiceId: String, amount: Double, walletChannel: String) -> Unit,
    onDuplicateInvoice: (String) -> Unit,
    onShareInvoice: (InvoiceWithItems) -> Unit,
    onShareInvoicePdf: (InvoiceWithItems) -> Unit = {},
    onMarkUnpaid: (String) -> Unit,
    onDeleteInvoice: (String) -> Unit,
    onOpenPdf: (InvoiceWithItems) -> Unit = {},
    onExportPdf: (InvoiceWithItems) -> Unit,
    onPrintPdf: (InvoiceWithItems) -> Unit,
    invoiceWalletMethods: Map<String, String> = emptyMap(),
    savedPublicPdfs: List<SavedPublicPdf> = emptyList(),
    storageManagerGranted: Boolean = false,
    onRequestManageStoragePermission: () -> Unit = {},
    onRefreshSavedPublicPdfs: () -> Unit = {},
    onOpenSavedPublicPdf: (SavedPublicPdf) -> Unit = {},
    onShareSavedPublicPdf: (SavedPublicPdf) -> Unit = {},
    onDeleteSavedPublicPdf: (SavedPublicPdf) -> Unit = {}
) {
    val currency = settings.currency.ifBlank { "TZS" }
    val colors = LocalMengiColors.current

    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var viewingInvoice by remember { mutableStateOf<InvoiceWithItems?>(null) }
    var editingInvoice by remember { mutableStateOf<InvoiceWithItems?>(null) }
    var markPaidTarget by remember { mutableStateOf<InvoiceWithItems?>(null) }
    var partialPayTarget by remember { mutableStateOf<InvoiceWithItems?>(null) }
    var showBuilder by remember { mutableStateOf(false) }
    var showSavedPdfsSheet by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val resolvedPastMonthKey = remember(selectedPastMonthKey) {
        FormatUtils.resolvePastMonthKey(selectedPastMonthKey)
    }
    val effectivePastMonths = remember(completedPastMonths, invoices, language, selectedPeriod) {
        if (completedPastMonths.isNotEmpty()) {
            completedPastMonths
        } else {
            val invDates = invoices.map { it.invoice.issueDate.ifBlank { it.invoice.createdAt.take(10) } }
            val counts = invDates.groupingBy { FormatUtils.monthKey(it) }.eachCount()
            FormatUtils.completedPastMonthKeys(invDates, minMonths = 12).map { key ->
                PastMonthSummary(
                    monthKey = key,
                    label = FormatUtils.monthYearLabel(key, language),
                    transactionCount = counts[key] ?: 0
                )
            }
        }
    }
    val periodInvoices = remember(invoices, selectedPeriod, resolvedPastMonthKey) {
        if (selectedPeriod == PeriodFilter.ALL) {
            invoices
        } else {
            invoices.filter { inv ->
                val invDate = inv.invoice.issueDate.ifBlank { inv.invoice.createdAt.take(10) }
                FormatUtils.isDateInPeriod(invDate, selectedPeriod, resolvedPastMonthKey)
            }
        }
    }

    val overdueCount = remember(periodInvoices) { periodInvoices.count { it.isOverdue } }
    val dueCount = remember(periodInvoices) { periodInvoices.count { !it.isDraft && !it.isPaid } }
    val paidCount = remember(periodInvoices) { periodInvoices.count { it.isPaid } }
    val draftCount = remember(periodInvoices) { periodInvoices.count { it.isDraft } }

    val filtered = remember(periodInvoices, filter, search) {
        val q = search.trim().lowercase(Locale.ROOT)
        periodInvoices.filter { inv ->
            val filterOk = when (filter) {
                "due" -> !inv.isDraft && !inv.isPaid
                "overdue" -> inv.isOverdue
                "paid" -> inv.isPaid
                "draft" -> inv.isDraft
                else -> true
            }
            val searchOk = q.isEmpty() ||
                inv.invoice.customerName.lowercase(Locale.ROOT).contains(q) ||
                inv.invoice.number.lowercase(Locale.ROOT).contains(q) ||
                inv.items.any { it.description.lowercase(Locale.ROOT).contains(q) }
            filterOk && searchOk
        }
    }

    val totalReceived = remember(periodInvoices) { periodInvoices.filter { !it.isDraft }.sumOf { it.invoice.amountPaid } }
    val totalReceivables = remember(periodInvoices) { periodInvoices.filter { !it.isDraft }.sumOf { it.balance } }
    val totalLabourBilled = remember(periodInvoices) { periodInvoices.filter { !it.isDraft }.sumOf { it.labourSplit.netLabourTotal } }
    val totalMaterialBilled = remember(periodInvoices) { periodInvoices.filter { !it.isDraft }.sumOf { it.labourSplit.netMaterialTotal } }
    val totalLabourCollected = remember(periodInvoices) {
        periodInvoices.filter { !it.isDraft && it.labourSplit.hasLabourItems }.sumOf {
            val sp = it.labourSplit
            if (sp.hasBothMaterialAndLabour) sp.recognizedIncomeAmountPaid else it.invoice.amountPaid.coerceAtMost(sp.netLabourTotal)
        }
    }
    val totalBilled = totalReceived + totalReceivables
    val collectionRatio = if (totalBilled > 0.0) (totalReceived / totalBilled).toFloat().coerceIn(0f, 1f) else 0f
    val collectionPct = (collectionRatio * 100f).toInt()

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWide = maxWidth >= 740.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                OneUiScreenHeader(
                    title = tr(language, "Ankara", "Invoices")
                )
                Spacer(Modifier.height(10.dp))
                PeriodSelectorRow(
                    selected = selectedPeriod,
                    language = language,
                    onSelect = onSelectPeriod
                )
                val invPerf = LocalDevicePerformance.current
                AnimatedVisibility(
                    visible = selectedPeriod == PeriodFilter.LAST_MONTHS,
                    enter = MengiMotion.luxuryExpandEnter(invPerf.animationScale),
                    exit = MengiMotion.luxuryExpandExit(invPerf.animationScale)
                ) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        PastMonthSelectorRow(
                            months = effectivePastMonths,
                            selectedMonthKey = resolvedPastMonthKey,
                            onSelectMonth = onSelectPastMonth
                        )
                    }
                }
            }

            item(key = "summary") {
                PremiumReveal(delayMillis = 0) {
                    HeroDashboardCard(
                        contentPadding = 20.dp,
                        contentSpacing = 14.dp,
                        modifier = Modifier.testTag("invoices_hero_card")
                    ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HeroDashboardEyebrow(
                                        icon = Icons.Rounded.Description,
                                        text = tr(language, "ANKARA", "INVOICES"),
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatusCapsule(
                                        text = if (overdueCount > 0) {
                                            tr(language, "$overdueCount zimechelewa", "$overdueCount overdue")
                                        } else {
                                            tr(language, "$collectionPct% · $paidCount nyaraka", "$collectionPct% · $paidCount docs")
                                        },
                                        highlighted = overdueCount > 0
                                    )
                                }

                                AnimatedMoneyText(
                                    amount = totalReceived,
                                    currency = currency,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color(0xFFFFFFFF)
                                )

                                AnimatedMetricProgressBar(
                                    targetFraction = collectionRatio,
                                    trackColor = Color.Black.copy(alpha = 0.36f),
                                    fillColor = Color(0xFF7FD9B3),
                                    height = 8.dp,
                                    shimmerHighlight = collectionRatio > 0.05f
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = colors.heroTileBg,
                                        border = BorderStroke(1.dp, colors.heroTileBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .luxurySpecularTopEdge(18.dp, 0.16f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color(0xFF7FD9B3),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = tr(language, "Imepokelewa", "Collected"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFD8D8E0),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = FormatUtils.formatCompactMoney(totalReceived, currency),
                                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFFFFF),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = colors.heroTileBg,
                                        border = BorderStroke(1.dp, colors.heroTileBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .luxurySpecularTopEdge(18.dp, 0.16f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = if (totalReceivables > 0.005) Color(0xFFFF96A8) else Color(0xFFC8C8D4),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = tr(language, "Bado", "Due"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFD8D8E0),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = FormatUtils.formatCompactMoney(totalReceivables, currency),
                                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = if (totalReceivables > 0.005) Color(0xFFFF96A8) else Color(0xFFFFFFFF),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (totalMaterialBilled > 0.005 || totalLabourBilled > 0.005) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = colors.heroTileBg,
                                            border = BorderStroke(1.dp, colors.heroTileBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .luxurySpecularTopEdge(18.dp, 0.16f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = tr(language, "Vifaa vya Mteja", "Client Materials"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFFD8D8E0),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = tr(language, "Siyo Wallet", "Not Wallet"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFFB4B4C2),
                                                        maxLines = 1
                                                    )
                                                }
                                                Text(
                                                    text = FormatUtils.formatCompactMoney(totalMaterialBilled, currency),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFFFFFFF),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = colors.heroTileBg,
                                            border = BorderStroke(1.dp, colors.heroTileBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .luxurySpecularTopEdge(18.dp, 0.16f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Labour → Wallet",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF7FD9B3),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = tr(language, "Pesa Yako", "Wallet Cash"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF7FD9B3),
                                                        maxLines = 1
                                                    )
                                                }
                                                Text(
                                                    text = FormatUtils.formatCompactMoney(totalLabourCollected, currency),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF7FD9B3),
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

            item(key = "public_pdf_archive") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .luxurySpecularTopEdge(26.dp, if (colors.isDark) 0.10f else 0.36f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "PDF za Ankara", "Saved PDFs"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${savedPublicPdfs.size} PDF",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                onRefreshSavedPublicPdfs()
                                showSavedPdfsSheet = true
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("open_saved_pdfs_btn")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = tr(language, "Fungua PDF", "Open PDFs"),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModernSearchBar(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = tr(language, "Tafuta ankara...", "Search invoices..."),
                        inputTestTag = "invoices_search_input",
                        clearContentDescription = tr(language, "Futa utafutaji", "Clear search"),
                        matchCount = filtered.size
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "${tr(language, "Zote", "All")} (${invoices.size})",
                            "due" to "${tr(language, "Zinadaiwa", "Due")} ($dueCount)",
                            "overdue" to "${tr(language, "Zimechelewa", "Overdue")} ($overdueCount)",
                            "paid" to "${tr(language, "Zimelipwa", "Paid")} ($paidCount)",
                            "draft" to "${tr(language, "Rasimu", "Draft")} ($draftCount)"
                        ).forEach { (key, label) ->
                            LuxuryOptionPill(
                                label = label,
                                selected = filter == key,
                                onClick = { filter = key },
                                modifier = Modifier.testTag("inv_filter_$key")
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Description,
                        title = tr(language, "Hakuna ankara", "No invoices"),
                        actionLabel = tr(language, "Unda Ankara", "Create Invoice"),
                        onAction = {
                            editingInvoice = null
                            showBuilder = true
                        }
                    )
                }
            } else {
                val renderInvoiceItem: @Composable (InvoiceWithItems, Modifier) -> Unit = { item, itemModifier ->
                    InvoiceRowCard(
                        item = item,
                        paidWalletChannel = invoiceWalletMethods[item.invoice.id],
                        currency = currency,
                        language = language,
                        modifier = itemModifier,
                        onClick = { viewingInvoice = item },
                        onOpenDocument = { onOpenPdf(item) },
                        onSavePdf = { onExportPdf(item) },
                        onSharePdf = { onShareInvoicePdf(item) },
                        onMarkPaid = { markPaidTarget = item }
                    )
                }
                if (isWide) {
                    items(
                        items = filtered.chunked(2),
                        key = { row -> "inv_row_${row.first().invoice.id}" },
                        contentType = { "invoice_card_pair" }
                    ) { rowItems ->
                        val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                        val rowModifier = Modifier.animateItem(
                            fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                            placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                            fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                        )
                        Row(
                            modifier = rowModifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            renderInvoiceItem(rowItems[0], Modifier.weight(1f))
                            if (rowItems.size > 1) {
                                renderInvoiceItem(rowItems[1], Modifier.weight(1f))
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(
                        items = filtered,
                        key = { it.invoice.id },
                        contentType = { "invoice_card" }
                    ) { item ->
                        val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                        renderInvoiceItem(
                            item,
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

        OneUiFloatingFab(
            icon = Icons.Rounded.Add,
            contentDescription = tr(language, "Ankara mpya", "New invoice"),
            onClick = {
                editingInvoice = null
                showBuilder = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 96.dp)
                .testTag("add_invoice_fab")
        )
    }

    viewingInvoice?.let { current ->
        val fresh = invoices.firstOrNull { it.invoice.id == current.invoice.id } ?: current
        InvoiceDetailSheet(
            item = fresh,
            paidWalletChannel = invoiceWalletMethods[fresh.invoice.id],
            currency = currency,
            language = language,
            onDismiss = { viewingInvoice = null },
            onEdit = {
                viewingInvoice = null
                editingInvoice = fresh
                showBuilder = true
            },
            onMarkPaid = { markPaidTarget = fresh },
            onOpenPartialPayment = { partialPayTarget = fresh },
            onDuplicate = {
                onDuplicateInvoice(fresh.invoice.id)
                viewingInvoice = null
            },
            onShare = { onShareInvoice(fresh) },
            onSharePdf = { onShareInvoicePdf(fresh) },
            onMarkUnpaid = { onMarkUnpaid(fresh.invoice.id) },
            onOpenPdf = { onOpenPdf(fresh) },
            onExportPdf = { onExportPdf(fresh) },
            onPrintPdf = {
                viewingInvoice = null
                onPrintPdf(fresh)
            },
            onDelete = {
                viewingInvoice = null
                pendingDeleteId = fresh.invoice.id
            }
        )
    }

    markPaidTarget?.let { inv ->
        ConfirmInvoicePaidDialog(
            item = inv,
            currency = currency,
            language = language,
            onDismiss = { markPaidTarget = null },
            onConfirm = { walletChannel ->
                onMarkPaid(inv.invoice.id, walletChannel)
                markPaidTarget = null
            }
        )
    }

    partialPayTarget?.let { inv ->
        PartialInvoicePaymentDialog(
            item = inv,
            currency = currency,
            language = language,
            onDismiss = { partialPayTarget = null },
            onConfirm = { amount, walletChannel ->
                onRecordPayment(inv.invoice.id, amount, walletChannel)
                partialPayTarget = null
            }
        )
    }

    if (showBuilder) {
        InvoiceBuilderSheet(
            initial = editingInvoice,
            existingInvoices = invoices,
            knownParties = knownParties,
            settings = settings,
            language = language,
            generateNextNumber = generateNextNumber,
            onDismiss = {
                showBuilder = false
                editingInvoice = null
            },
            onSave = { inv, items ->
                onSaveInvoice(inv, items)
                showBuilder = false
                editingInvoice = null
            }
        )
    }

    if (showSavedPdfsSheet) {
        SavedPublicPdfsSheet(
            savedPdfs = savedPublicPdfs,
            storageManagerGranted = storageManagerGranted,
            language = language,
            onRequestManageStoragePermission = onRequestManageStoragePermission,
            onRefresh = onRefreshSavedPublicPdfs,
            onOpenPdf = onOpenSavedPublicPdf,
            onSharePdf = onShareSavedPublicPdf,
            onDeletePdf = onDeleteSavedPublicPdf,
            onDismiss = { showSavedPdfsSheet = false }
        )
    }

    pendingDeleteId?.let { id ->
        val targetIsPaid = invoices.firstOrNull { it.invoice.id == id }?.isPaid == true
        ConfirmActionDialog(
            title = if (targetIsPaid) {
                tr(language, "Futa Nyaraka ya Kumbukumbu?", "Delete Paid Reference Document?")
            } else {
                tr(language, "Futa ankara?", "Delete invoice?")
            },
            message = if (targetIsPaid) {
                tr(
                    language,
                    "Tahadhari: Ankara hii tayari IMELIPWA na imehifadhiwa kama nyaraka rasmi ya kumbukumbu. Ukiifuta itahamia kwenye Kikapu cha Urejeshaji na muamala wake kwenye Wallet utaondolewa.",
                    "Warning: This invoice is already PAID and archived as a permanent reference document. Deleting moves it to the Recovery Vault and removes its linked Wallet transaction."
                )
            } else {
                tr(
                    language,
                    "Ankara hii na muamala wa malipo uliounganishwa nayo vitaondolewa.",
                    "This invoice and any linked payment transaction will be removed."
                )
            },
            confirmLabel = tr(language, "Futa", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = {
                onDeleteInvoice(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun InvoiceRowCard(
    item: InvoiceWithItems,
    paidWalletChannel: String? = null,
    currency: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onOpenDocument: () -> Unit = {},
    onSavePdf: () -> Unit = {},
    onSharePdf: () -> Unit,
    onMarkPaid: () -> Unit
) {
    val colors = LocalMengiColors.current
    val split = remember(item) { item.labourSplit }
    val totalVal = remember(item) { item.total }
    val balanceVal = remember(item) { item.balance }
    val isPaid = remember(item) { item.isPaid }
    val isDraft = remember(item) { item.isDraft }
    val isOverdue = remember(item) { item.isOverdue }
    val isPartial = remember(item) { item.isPartial }
    val paidRatio = remember(totalVal, item.invoice.amountPaid) {
        if (totalVal > 0.0) (item.invoice.amountPaid / totalVal).toFloat().coerceIn(0f, 1f) else 0f
    }
    val formattedTotal = remember(totalVal, currency) {
        FormatUtils.formatMoney(totalVal, currency)
    }
    val formattedBalance = remember(balanceVal, currency, language) {
        "${tr(language, "Salio", "Balance")}: ${FormatUtils.formatCompactMoney(balanceVal, currency)}"
    }
    val (statusLabel, bg, fg) = when {
        isDraft -> Triple(tr(language, "Rasimu", "Draft"), colors.subtleSurface, MaterialTheme.colorScheme.onSurfaceVariant)
        isPaid -> Triple(tr(language, "Nyaraka · Imelipwa", "Doc · Paid"), colors.incomeSoft, colors.income)
        isOverdue -> Triple(tr(language, "Imechelewa", "Overdue"), colors.expenseSoft, colors.expense)
        isPartial -> Triple(tr(language, "Sehemu", "Partial"), colors.warningSoft, colors.warning)
        else -> Triple(tr(language, "Inadaiwa", "Due"), colors.subtleSurface, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    MengiCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.invoice.number,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = item.invoice.customerName.ifBlank { "—" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val issueDateTime = FormatUtils.formatDateWithTime(
                    dateIso = item.invoice.issueDate,
                    timestampIso = item.invoice.createdAt,
                    lang = language
                )
                val dateSummary = if (item.invoice.dueDate.isNotBlank()) {
                    "$issueDateTime → ${item.invoice.dueDate}"
                } else {
                    issueDateTime
                }
                Text(
                    text = dateSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(text = statusLabel, containerColor = bg, contentColor = fg)
                Text(
                    text = formattedTotal,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!isPaid && !isDraft && balanceVal > 0) {
                    Text(
                        text = formattedBalance,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (split.hasLabourItems || split.hasMaterialItems) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invoice_card_labour_split_${item.invoice.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Vifaa (Mteja · Siyo Wallet)", "Materials (Not Wallet)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatCompactMoney(split.netMaterialTotal, currency),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Labour → Wallet (${split.labourSharePercent}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatCompactMoney(split.netLabourTotal, currency),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (split.netLabourTotal > 0.005) colors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    if (split.labourItemNames.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Text(
                                text = "Labour: ${split.labourItemNames.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        if (isPartial) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.subtleSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(paidRatio)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.income)
                )
            }
        }
        if (isPaid) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invoice_paid_doc_badge_${item.invoice.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = colors.income,
                        modifier = Modifier.size(15.dp)
                    )
                    val paidDateNote = item.invoice.paidDate.ifBlank { item.invoice.issueDate }
                    val walletNote = when {
                        !split.hasLabourItems -> " · ${tr(language, "Vifaa pekee (Siyo Wallet)", "Client materials only (Not Wallet)")}"
                        !paidWalletChannel.isNullOrBlank() -> {
                            val walletLabel = FormatUtils.localizedMethod(paidWalletChannel, language)
                            " · Labour → $walletLabel"
                        }
                        else -> ""
                    }
                    Text(
                        text = "${tr(language, "Nyaraka ya Kumbukumbu", "Archive Document")} ($paidDateNote)$walletNote",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onSavePdf,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("save_invoice_pdf_card_${item.invoice.id}")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(tr(language, "Hifadhi PDF", "Save PDF"), maxLines = 1)
                }
                TextButton(
                    onClick = onSharePdf,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(tr(language, "Tuma PDF", "Share PDF"), maxLines = 1)
                }
            }
            if (!item.isPaid) {
                TextButton(
                    onClick = onMarkPaid,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("card_mark_paid_${item.invoice.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(tr(language, "Weka Imelipwa", "Mark Paid"), maxLines = 1)
                }
            } else {
                TextButton(
                    onClick = onOpenDocument,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("card_open_doc_${item.invoice.id}")
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text(tr(language, "Fungua Nyaraka", "Open Doc"), maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoiceDetailSheet(
    item: InvoiceWithItems,
    paidWalletChannel: String? = null,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onMarkPaid: () -> Unit,
    onOpenPartialPayment: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onSharePdf: () -> Unit,
    onMarkUnpaid: () -> Unit,
    onOpenPdf: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val split = remember(item) { item.labourSplit }
    val subtotalText = remember(item, currency) { FormatUtils.formatMoney(item.subtotal, currency) }
    val discountText = remember(item, currency) { "-${FormatUtils.formatMoney(item.effectiveDiscount, currency)}" }
    val vatText = remember(item, currency) { FormatUtils.formatMoney(item.vatAmount, currency) }
    val totalText = remember(item, currency) { FormatUtils.formatMoney(item.total, currency) }
    val paidText = remember(item.invoice.amountPaid, currency) { FormatUtils.formatMoney(item.invoice.amountPaid, currency) }
    val balanceText = remember(item, currency) { FormatUtils.formatMoney(item.balance, currency) }
    val customerContactLine = remember(item.invoice) {
        listOf(item.invoice.customerPhone, item.invoice.customerEmail, item.invoice.customerAddress)
            .filter { it.isNotBlank() }.joinToString(" · ")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = { ReUiSheetDragHandle() }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "detail_header") {
                val colors = LocalMengiColors.current
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = ReUiButtonShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Text(
                                        text = item.invoice.number,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = item.invoice.customerName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row {
                                IconButton(onClick = onShare, modifier = Modifier.testTag("share_invoice_btn")) {
                                    Icon(Icons.Rounded.Share, contentDescription = tr(language, "Shiriki", "Share"))
                                }
                                IconButton(onClick = onDuplicate, modifier = Modifier.testTag("duplicate_invoice_btn")) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = tr(language, "Nakili", "Duplicate"))
                                }
                                IconButton(onClick = onEdit) {
                                    Icon(Icons.Rounded.Edit, contentDescription = tr(language, "Hariri", "Edit"))
                                }
                                IconButton(onClick = onDelete) {
                                    Icon(Icons.Rounded.Delete, contentDescription = tr(language, "Futa", "Delete"), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        val detailDateTime = FormatUtils.formatDateWithTime(
                            dateIso = item.invoice.issueDate,
                            timestampIso = item.invoice.createdAt,
                            lang = language
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (item.invoice.dueDate.isNotBlank()) {
                                    "${tr(language, "Tarehe", "Date")}: $detailDateTime · ${tr(language, "Mwisho", "Due")}: ${item.invoice.dueDate}"
                                } else {
                                    "${tr(language, "Tarehe", "Date")}: $detailDateTime"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (customerContactLine.isNotBlank()) {
                            Text(
                                text = customerContactLine,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (item.isPaid) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.incomeSoft,
                                border = BorderStroke(1.dp, colors.income.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_detail_paid_archive_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = colors.income,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = tr(
                                                language,
                                                "NYARAKA YA KUMBUKUMBU · IMELIPWA",
                                                "PAID REFERENCE DOCUMENT · ARCHIVED"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colors.income
                                        )
                                    }
                                    val paidDateStr = item.invoice.paidDate.ifBlank { item.invoice.issueDate }
                                    val walletInfo = when {
                                        !split.hasLabourItems -> tr(
                                            language,
                                            "Ankara hii ina vifaa vya mteja pekee — 0 $currency iliingizwa kwenye Wallet. Imelipwa: $paidDateStr.",
                                            "This invoice covers client materials only — 0 $currency credited to Wallet. Paid: $paidDateStr."
                                        )
                                        !paidWalletChannel.isNullOrBlank() -> {
                                            val chLabel = FormatUtils.localizedMethod(paidWalletChannel, language)
                                            tr(
                                                language,
                                                "Labour Charge (${FormatUtils.formatMoney(split.recognizedIncomeAmountPaid, currency)}) iliingia moja kwa moja Wallet ($chLabel). Vifaa vya mteja vimetengwa. Imelipwa: $paidDateStr.",
                                                "Labour Charge (${FormatUtils.formatMoney(split.recognizedIncomeAmountPaid, currency)}) credited straight to Wallet ($chLabel). Client materials excluded. Paid: $paidDateStr."
                                            )
                                        }
                                        else -> tr(
                                            language,
                                            "Ankara hii imehifadhiwa daima kama nyaraka rasmi ya kumbukumbu ($paidDateStr).",
                                            "This invoice is permanently archived as a paid reference document ($paidDateStr)."
                                        )
                                    }
                                    Text(
                                        text = walletInfo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (split.materialItems.isNotEmpty()) {
                item(key = "detail_section_materials") {
                    val colors = LocalMengiColors.current
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invoice_detail_materials_section")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = tr(language, "VIFAA VYA MTEJA · SIYO WALLET", "CLIENT MATERIALS · NOT WALLET"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = FormatUtils.formatMoney(split.materialSubtotal, currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                items(
                    items = split.materialItems,
                    key = { line -> if (line.id != 0L) "mat_${line.id}" else "mat_${line.position}_${line.description}" },
                    contentType = { "invoice_line_item" }
                ) { line ->
                    val colors = LocalMengiColors.current
                    val formattedUnitPrice = remember(line.qty, line.unit, line.price, currency) {
                        "${line.formattedQtyWithUnit} × ${FormatUtils.formatMoney(line.price, currency)}"
                    }
                    val formattedLineTotal = remember(line.lineTotal, currency) {
                        FormatUtils.formatMoney(line.lineTotal, currency)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = line.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = formattedUnitPrice,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formattedLineTotal,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (split.labourItems.isNotEmpty()) {
                item(key = "detail_section_labour") {
                    val colors = LocalMengiColors.current
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invoice_detail_labour_section")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Build,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = tr(language, "LABOUR CHARGE · INAINGIA WALLET", "LABOUR CHARGE · ENTERS WALLET"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = FormatUtils.formatMoney(split.labourSubtotal, currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                items(
                    items = split.labourItems,
                    key = { line -> if (line.id != 0L) "lab_${line.id}" else "lab_${line.position}_${line.description}" },
                    contentType = { "invoice_line_item" }
                ) { line ->
                    val colors = LocalMengiColors.current
                    val formattedUnitPrice = remember(line.qty, line.unit, line.price, currency) {
                        "${line.formattedQtyWithUnit} × ${FormatUtils.formatMoney(line.price, currency)}"
                    }
                    val formattedLineTotal = remember(line.lineTotal, currency) {
                        FormatUtils.formatMoney(line.lineTotal, currency)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurface)
                            )
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = line.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = formattedUnitPrice,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formattedLineTotal,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item(key = "detail_footer") {
                val colors = LocalMengiColors.current
                val split = remember(item) { item.labourSplit }
                var pdfSavedInline by remember(item.invoice.id) { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = colors.cardBorder)

                    // Material vs Labour Charge Recognition Panel (Calm Matte Neutral)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invoice_detail_labour_split_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(language, "Utambuzi wa Labour Charge", "Labour vs Material Breakdown"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill(
                                    text = if (split.hasLabourItems) {
                                        "Labour ${split.labourSharePercent}%"
                                    } else {
                                        tr(language, "Vifaa Pekee", "Materials Only")
                                    },
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = tr(language, "Vifaa vya Mteja", "Client Materials"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = FormatUtils.formatMoney(split.netMaterialTotal, currency),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = tr(language, "Kwa vifaa vya mteja · Siyo Wallet (${split.materialSharePercent}%)", "Client equipment · Not Wallet (${split.materialSharePercent}%)"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = tr(language, "Labour Charge", "Labour Charge"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = FormatUtils.formatMoney(split.netLabourTotal, currency),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (split.netLabourTotal > 0.005) colors.income else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = tr(language, "Inaingia Wallet (${split.labourSharePercent}%)", "Enters Wallet (${split.labourSharePercent}%)"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (split.labourItemNames.isNotEmpty()) {
                                Text(
                                    text = tr(
                                        language,
                                        "Labour Charge: ${split.labourItemNames.joinToString(", ")}",
                                        "Labour Charge: ${split.labourItemNames.joinToString(", ")}"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryLine(tr(language, "Jumla ndogo", "Subtotal"), subtotalText)
                            if (item.effectiveDiscount > 0) {
                                SummaryLine(tr(language, "Punguzo", "Discount"), discountText)
                            }
                            if (item.invoice.vatRate > 0) {
                                SummaryLine("VAT (${item.invoice.vatRate}%)", vatText)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr(language, "JUMLA KUU", "GRAND TOTAL"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.surface
                                    )
                                    Text(
                                        text = totalText,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.surface
                                    )
                                }
                            }
                            SummaryLine(tr(language, "Imelipwa", "Paid"), paidText)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.subtleSurface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr(language, "SALIO LA KULIPA", "BALANCE DUE"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = balanceText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (pdfSavedInline) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.incomeSoft,
                            border = BorderStroke(1.dp, colors.income.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invoice_pdf_saved_banner")
                        ) {
                            Text(
                                text = tr(
                                    language,
                                    "✓ PDF ya Ankara (${item.invoice.number}) imehifadhiwa kwenye Simu (Documents/Mengidata/Ankara & Download/Mengidata)",
                                    "✓ Invoice PDF (${item.invoice.number}) saved to Phone (Documents/Mengidata/Ankara & Download/Mengidata)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.income,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onOpenPdf,
                            shape = ReUiButtonShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("open_invoice_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(5.dp))
                            Text(tr(language, "Fungua PDF", "Open PDF"), maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                pdfSavedInline = true
                                onExportPdf()
                            },
                            shape = ReUiButtonShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("export_invoice_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(5.dp))
                            Text(
                                text = if (pdfSavedInline) {
                                    tr(language, "✓ Imehifadhiwa PDF", "✓ PDF Saved")
                                } else {
                                    tr(language, "Hifadhi PDF", "Save PDF")
                                },
                                maxLines = 1
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSharePdf,
                            shape = ReUiButtonShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("share_invoice_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(5.dp))
                            Text(tr(language, "Tuma PDF", "Share PDF"), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPrintPdf,
                            shape = ReUiButtonShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("print_invoice_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(5.dp))
                            Text(tr(language, "Chapisha", "Print"), maxLines = 1)
                        }
                    }

                    if (!item.isPaid) {
                        OutlinedButton(
                            onClick = onOpenPartialPayment,
                            shape = ReUiButtonShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("partial_invoice_pay_btn")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(tr(language, "Rekodi Malipo ya Awamu", "Record Partial Payment"))
                        }
                        Button(
                            onClick = onMarkPaid,
                            shape = ReUiButtonShape,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mark_invoice_paid_btn")
                        ) {
                            Text(tr(language, "Weka Imelipwa Yote", "Mark Fully Paid"))
                        }
                    } else {
                        OutlinedButton(
                            onClick = onMarkUnpaid,
                            shape = ReUiButtonShape,
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(tr(language, "Rudisha Inadaiwa", "Mark Unpaid"))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ConfirmInvoicePaidDialog(
    item: InvoiceWithItems,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (walletChannel: String) -> Unit
) {
    val colors = LocalMengiColors.current
    val split = remember(item) { item.labourSplit }
    val walletCreditAmount = remember(item, split) {
        when {
            !split.hasLabourItems -> 0.0
            item.invoice.amountPaid <= 0.005 -> split.netLabourTotal
            else -> split.remainingLabourBalance
        }
    }
    var selectedChannel by rememberSaveable(item.invoice.id) { mutableStateOf("M-Pesa") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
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
                    .widthIn(max = 380.dp)
                    .luxurySpecularTopEdge(26.dp, if (colors.isDark) 0.15f else 0.45f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Thibitisha Ankara Imelipwa", "Confirm Invoice Paid"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.invoice.number} · ${item.invoice.customerName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                // Recognized Labour Charge -> Direct to Wallet Breakdown Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr(language, "Jumla ya Ankara", "Invoice Total"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatMoney(item.total, currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (split.hasMaterialItems) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr(language, "Vifaa vya Mteja (Siyo Wallet)", "Client Materials (Not Wallet)"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatMoney(split.netMaterialTotal, currency),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(color = colors.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(language, "Labour Charge → Wallet", "Labour Charge → Wallet"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (walletCreditAmount > 0.005) colors.income else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatMoney(walletCreditAmount, currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (walletCreditAmount > 0.005) colors.income else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Wallet Account Selector (shown only when there is Labour Charge to deposit)
                if (split.hasLabourItems && walletCreditAmount > 0.005) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr(
                                language,
                                "Chagua Akaunti ya Wallet itakayopokea Labour Charge:",
                                "Select Wallet account receiving Labour Charge:"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FormatUtils.paymentMethods.forEach { ch ->
                                LuxuryOptionPill(
                                    label = FormatUtils.localizedMethod(ch, language),
                                    selected = FormatUtils.samePaymentMethod(selectedChannel, ch),
                                    onClick = { selectedChannel = ch },
                                    modifier = Modifier.testTag("confirm_paid_wallet_${ch.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                language,
                                "Ankara hii ina vifaa vya mteja pekee — hakuna Labour Charge ya kuingia Wallet (0 $currency).",
                                "Client materials only — no Labour Charge will be credited to Wallet (0 $currency)."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                // Permanent Document Archive Assurance
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.incomeSoft.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colors.income.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = colors.income,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr(
                                language,
                                "Ankara itahifadhiwa kama PDF ya kumbukumbu.",
                                "Saved permanently as a paid PDF."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        modifier = Modifier
                            .weight(0.85f)
                            .height(44.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onConfirm(selectedChannel) },
                        shape = ReUiButtonShape,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(44.dp)
                            .testTag("confirm_invoice_paid_wallet_btn")
                    ) {
                        Text(
                            text = if (split.hasLabourItems && walletCreditAmount > 0.005) {
                                tr(language, "Imelipwa → Wallet", "Paid → Wallet")
                            } else {
                                tr(language, "Hifadhi Imelipwa", "Save Paid")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun PartialInvoicePaymentDialog(
    item: InvoiceWithItems,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, walletChannel: String) -> Unit
) {
    val colors = LocalMengiColors.current
    val split = remember(item) { item.labourSplit }
    var amountText by rememberSaveable(item.invoice.id) { mutableStateOf("") }
    var selectedChannel by rememberSaveable(item.invoice.id) { mutableStateOf("M-Pesa") }
    val hasUnsavedInput = amountText.isNotBlank()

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
                    .widthIn(max = 360.dp)
                    .luxurySpecularTopEdge(26.dp, if (colors.isDark) 0.15f else 0.45f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Malipo ya Awamu", "Record Partial Payment"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.invoice.number} · ${tr(language, "Salio", "Balance")}: ${FormatUtils.formatMoney(item.balance, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(tr(language, "Kiasi kilicholipwa ($currency)", "Amount Received ($currency)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = OneUiFieldShape,
                    colors = oneUiTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("partial_pay_amount_input")
                )

                val enteredAmt = amountText.toDoubleOrNull()?.coerceIn(0.0, item.balance) ?: 0.0
                val projectedSplit = remember(item, enteredAmt) {
                    if (enteredAmt <= 0.005) {
                        split
                    } else {
                        val projectedPaid = (item.invoice.amountPaid + enteredAmt).coerceAtMost(item.total)
                        InvoiceLabourEngine.computeSplit(
                            item.copy(invoice = item.invoice.copy(amountPaid = projectedPaid))
                        )
                    }
                }
                val liveLabourDelta = remember(split, projectedSplit, enteredAmt) {
                    if (enteredAmt <= 0.005 || !split.hasLabourItems) {
                        0.0
                    } else {
                        FinancialMathEngine.subtractNonNegative(
                            projectedSplit.recognizedIncomeAmountPaid,
                            split.recognizedIncomeAmountPaid
                        )
                    }
                }
                val liveMaterialDelta = remember(enteredAmt, liveLabourDelta) {
                    FinancialMathEngine.subtractNonNegative(enteredAmt, liveLabourDelta)
                }

                if (split.hasLabourItems) {
                    Text(
                        text = tr(language, "Ingiza Labour Charge Kwenye Wallet:", "Credit Labour Charge to Wallet:"),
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
                        FormatUtils.paymentMethods.forEach { ch ->
                            LuxuryOptionPill(
                                label = FormatUtils.localizedMethod(ch, language),
                                selected = FormatUtils.samePaymentMethod(selectedChannel, ch),
                                onClick = { selectedChannel = ch }
                            )
                        }
                    }

                    if (enteredAmt > 0.005 || split.hasMaterialItems) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.subtleSurface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (enteredAmt > 0.005) {
                                        "Labour → ${FormatUtils.localizedMethod(selectedChannel, language)}: ${FormatUtils.formatMoney(liveLabourDelta, currency)}"
                                    } else {
                                        "Labour → ${FormatUtils.localizedMethod(selectedChannel, language)} (${split.labourSharePercent}%)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.income
                                )
                                if (split.hasMaterialItems) {
                                    Text(
                                        text = if (enteredAmt > 0.005) {
                                            "${tr(language, "Vifaa vya Mteja (Siyo Wallet)", "Client Materials (Not Wallet)")}: ${FormatUtils.formatMoney(liveMaterialDelta, currency)}"
                                        } else {
                                            "${tr(language, "Vifaa vya Mteja (Siyo Wallet)", "Client Materials (Not Wallet)")}: ${split.materialSharePercent}%"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                language,
                                "Vifaa vya mteja pekee — 0 $currency itaingia Wallet.",
                                "Client materials only — 0 $currency will enter Wallet."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(42.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) onConfirm(amt, selectedChannel)
                        },
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(42.dp)
                            .testTag("partial_pay_confirm_btn")
                    ) {
                        Text(
                            if (split.hasLabourItems) {
                                tr(language, "Thibitisha → Wallet", "Record → Wallet")
                            } else {
                                tr(language, "Hifadhi Malipo", "Save Payment")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}

private data class DraftLineItem(
    val description: String = "",
    val qty: String = "1",
    val unit: String = "",
    val price: String = "",
    val itemType: String = InvoiceLabourEngine.TYPE_AUTO // "" = Auto, "material", "labour"
)

private data class InvoiceUnitOption(
    val code: String,
    val labelSw: String,
    val labelEn: String
)

private data class InvoiceUnitGroup(
    val titleSw: String,
    val titleEn: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val options: List<InvoiceUnitOption>
)

private val invoiceUnitGroups = listOf(
    InvoiceUnitGroup(
        titleSw = "Idadi",
        titleEn = "Count",
        icon = Icons.Rounded.Tag,
        options = listOf(
            InvoiceUnitOption("", "Bila kipimo", "No unit"),
            InvoiceUnitOption("pcs", "Vipande", "Pieces")
        )
    ),
    InvoiceUnitGroup(
        titleSw = "Urefu & Eneo",
        titleEn = "Length & Area",
        icon = Icons.Rounded.Straighten,
        options = listOf(
            InvoiceUnitOption("Meter", "Mita (m)", "Meter (m)"),
            InvoiceUnitOption("cm", "Sentimita", "Centimeter"),
            InvoiceUnitOption("km", "Kilomita", "Kilometer"),
            InvoiceUnitOption("ft", "Futi", "Feet"),
            InvoiceUnitOption("in", "Inchi", "Inches"),
            InvoiceUnitOption("m²", "Mita mraba", "Sq. Meter")
        )
    ),
    InvoiceUnitGroup(
        titleSw = "Uzito & Lita",
        titleEn = "Weight & Volume",
        icon = Icons.Rounded.Scale,
        options = listOf(
            InvoiceUnitOption("kg", "Kilo", "Kilogram"),
            InvoiceUnitOption("g", "Gramu", "Gram"),
            InvoiceUnitOption("L", "Lita", "Litre")
        )
    ),
    InvoiceUnitGroup(
        titleSw = "Vifungashio",
        titleEn = "Packaging",
        icon = Icons.Rounded.Inventory2,
        options = listOf(
            InvoiceUnitOption("roll", "Rola", "Roll"),
            InvoiceUnitOption("box", "Boksi", "Box"),
            InvoiceUnitOption("bag", "Mfuko", "Sack / Bag"),
            InvoiceUnitOption("set", "Seti", "Set"),
            InvoiceUnitOption("pair", "Jozi", "Pair")
        )
    ),
    InvoiceUnitGroup(
        titleSw = "Muda",
        titleEn = "Time",
        icon = Icons.Rounded.Schedule,
        options = listOf(
            InvoiceUnitOption("hr", "Saa", "Hour"),
            InvoiceUnitOption("siku", "Siku", "Day")
        )
    )
)

private fun invoiceUnitDisplayLabel(unit: String, language: AppLanguage): String {
    val clean = unit.trim()
    if (clean.isBlank()) return tr(language, "Idadi tu", "Count only")
    return when {
        clean.equals("Meter", ignoreCase = true) -> "Meter (m)"
        clean.equals("cm", ignoreCase = true) -> "cm"
        clean.equals("L", ignoreCase = true) -> "L (${tr(language, "Lita", "Litre")})"
        clean.equals("bag", ignoreCase = true) -> "bag (${tr(language, "Mfuko", "Bag")})"
        clean.equals("hr", ignoreCase = true) -> "hr (${tr(language, "Saa", "Hour")})"
        clean.equals("siku", ignoreCase = true) -> tr(language, "Siku", "Day")
        else -> clean
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InvoiceUnitSelectorField(
    selectedUnit: String,
    language: AppLanguage,
    onSelectUnit: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val colors = LocalMengiColors.current
    var showPicker by remember { mutableStateOf(false) }
    val displayText = invoiceUnitDisplayLabel(selectedUnit, language)
    val baseFieldColors = oneUiTextFieldColors()
    val hasUnit = selectedUnit.trim().isNotBlank()

    val unitInteraction = remember { MutableInteractionSource() }
    val unitHaptic = rememberLuxuryHaptic()

    Box(
        modifier = modifier
            .luxuryPressScale(unitInteraction, pressedScale = 0.97f)
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            singleLine = true,
            label = {
                Text(
                    text = tr(language, "Kipimo", "Unit"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Straighten,
                    contentDescription = null,
                    tint = if (hasUnit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = tr(language, "Chagua kipimo", "Select unit"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            },
            shape = OneUiFieldShape,
            colors = baseFieldColors.copy(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledLabelColor = if (hasUnit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLeadingIconColor = if (hasUnit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledIndicatorColor = if (hasUnit) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else colors.cardBorder,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (hasUnit) FontWeight.Bold else FontWeight.Medium
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(OneUiFieldShape)
                .clickable(
                    interactionSource = unitInteraction,
                    indication = null
                ) {
                    unitHaptic(false)
                    showPicker = true
                }
                .testTag(testTag)
        )
    }

    if (showPicker) {
        InvoiceUnitPickerDialog(
            selectedUnit = selectedUnit,
            language = language,
            onSelectUnit = { chosen ->
                onSelectUnit(chosen)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InvoiceUnitPickerDialog(
    selectedUnit: String,
    language: AppLanguage,
    onSelectUnit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    var customUnit by remember {
        val isKnown = FormatUtils.invoiceQuantityUnits.any { it.equals(selectedUnit.trim(), ignoreCase = true) }
        mutableStateOf(if (!isKnown) selectedUnit.trim() else "")
    }

    val unitPickerHaptic = rememberLuxuryHaptic()
    val unitPickerPerf = LocalDevicePerformance.current
    val unitPickerAnimOn = unitPickerPerf.animationScale > 0.01f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LuxuryDialogContent {
            Surface(
                shape = OneUiDialogShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.cardBorder),
                tonalElevation = 0.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .widthIn(max = 460.dp)
                    .luxurySpecularTopEdge(26.dp, if (colors.isDark) 0.16f else 0.45f)
                    .testTag("invoice_unit_picker_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Straighten,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = tr(language, "Chagua Kipimo", "Select Unit"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tr(language, "Kipimo cha idadi kwenye ankara", "Quantity unit shown on invoice & PDF"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("invoice_unit_picker_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr(language, "Funga", "Close"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    invoiceUnitGroups.forEach { group ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = group.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tr(language, group.titleSw, group.titleEn).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                group.options.forEach { opt ->
                                    val isSelected = selectedUnit.trim().equals(opt.code, ignoreCase = true)
                                    val optInteraction = remember { MutableInteractionSource() }
                                    val bg by animateColorAsState(
                                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else colors.subtleSurface,
                                        animationSpec = if (!unitPickerAnimOn) snap() else tween(175, easing = MengiMotion.StandardEasing),
                                        label = "unit_opt_bg"
                                    )
                                    val borderColor by animateColorAsState(
                                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else colors.cardBorder,
                                        animationSpec = if (!unitPickerAnimOn) snap() else tween(175, easing = MengiMotion.StandardEasing),
                                        label = "unit_opt_border"
                                    )
                                    val titleColor = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                    val subColor = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Surface(
                                        onClick = {
                                            unitPickerHaptic(true)
                                            onSelectUnit(opt.code)
                                        },
                                        interactionSource = optInteraction,
                                        shape = RoundedCornerShape(14.dp),
                                        color = bg,
                                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .luxuryPressScale(optInteraction, pressedScale = 0.945f)
                                            .luxurySpecularTopEdge(14.dp, if (isSelected) 0.22f else if (colors.isDark) 0.09f else 0.30f)
                                            .testTag("unit_option_${opt.code.ifBlank { "none" }}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = if (opt.code.isBlank()) tr(language, "Idadi tu", "Count") else opt.code,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = titleColor,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = tr(language, opt.labelSw, opt.labelEn),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = subColor,
                                                    maxLines = 1
                                                )
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = tr(language, "Kipimo kingine (hiari)", "Custom unit (optional)"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customUnit,
                                onValueChange = { if (it.length <= 14) customUnit = it },
                                placeholder = { Text(tr(language, "Mf. tray, drum, doz", "e.g. tray, drum, doz")) },
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("invoice_custom_unit_input")
                            )
                            Button(
                                onClick = {
                                    unitPickerHaptic(false)
                                    onSelectUnit(customUnit.trim())
                                },
                                enabled = customUnit.trim().isNotEmpty(),
                                shape = ReUiButtonShape,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("invoice_custom_unit_apply_btn")
                            ) {
                                Text(tr(language, "Tumia", "Use"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoiceBuilderSheet(
    initial: InvoiceWithItems?,
    existingInvoices: List<InvoiceWithItems> = emptyList(),
    knownParties: List<PartySummary>,
    settings: BusinessSettingsEntity,
    language: AppLanguage,
    generateNextNumber: suspend () -> String,
    onDismiss: () -> Unit,
    onSave: (InvoiceEntity, List<InvoiceItemEntity>) -> Unit
) {
    val colors = LocalMengiColors.current
    val keyId = initial?.invoice?.id ?: "new_invoice"
    var number by rememberSaveable(keyId) { mutableStateOf(initial?.invoice?.number ?: "") }
    var customerName by rememberSaveable(keyId) { mutableStateOf(initial?.invoice?.customerName ?: "") }
    var customerPhone by rememberSaveable(keyId) { mutableStateOf(initial?.invoice?.customerPhone ?: "") }
    var customerEmail by rememberSaveable(keyId) { mutableStateOf(initial?.invoice?.customerEmail ?: "") }
    var customerAddress by rememberSaveable(keyId) { mutableStateOf(initial?.invoice?.customerAddress ?: "") }
    var issueDate by rememberSaveable(keyId) { mutableStateOf(initial?.invoice?.issueDate ?: FormatUtils.todayIso()) }
    var dueDate by rememberSaveable(keyId) {
        mutableStateOf(initial?.invoice?.dueDate ?: "")
    }
    var hasDueDate by rememberSaveable(keyId) {
        mutableStateOf(initial?.invoice?.dueDate?.isNotBlank() == true)
    }
    var showIssueDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    val invoiceTimeLabel = remember(keyId, initial?.invoice?.createdAt) {
        FormatUtils.formatTimeFromIso(initial?.invoice?.createdAt.orEmpty())
            .ifBlank { FormatUtils.nowTimeHHmm() }
    }
    var state by rememberSaveable(keyId) { mutableStateOf(initial?.invoice?.state ?: "issued") }
    val editorCurrency = settings.currency.ifBlank { "TZS" }
    var discountText by rememberSaveable(keyId, editorCurrency) {
        mutableStateOf(if ((initial?.invoice?.discount ?: 0.0) > 0) FormatUtils.formatEditableAmount(initial!!.invoice.discount, editorCurrency) else "")
    }
    var vatText by rememberSaveable(keyId) {
        val v = initial?.invoice?.vatRate ?: settings.vatRate
        mutableStateOf(if (v > 0) v.toString() else "0")
    }
    var paidText by rememberSaveable(keyId, editorCurrency) {
        mutableStateOf(if ((initial?.invoice?.amountPaid ?: 0.0) > 0) FormatUtils.formatEditableAmount(initial!!.invoice.amountPaid, editorCurrency) else "")
    }
    var notes by rememberSaveable(keyId) { mutableStateOf(initial?.invoice?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val materialItems = remember(initial, editorCurrency) {
        mutableStateListOf<DraftLineItem>().apply {
            val existingMaterials = initial?.orderedItems?.filter { !it.isLabourCharge }.orEmpty()
            if (existingMaterials.isNotEmpty()) {
                existingMaterials.forEach {
                    add(
                        DraftLineItem(
                            description = it.description,
                            qty = FormatUtils.formatCleanQuantity(it.qty),
                            unit = it.unit,
                            price = FormatUtils.formatEditableAmount(it.price, editorCurrency),
                            itemType = InvoiceLabourEngine.TYPE_MATERIAL
                        )
                    )
                }
            } else {
                add(DraftLineItem(itemType = InvoiceLabourEngine.TYPE_MATERIAL))
            }
        }
    }

    val labourItems = remember(initial, editorCurrency) {
        mutableStateListOf<DraftLineItem>().apply {
            val existingLabours = initial?.orderedItems?.filter { it.isLabourCharge }.orEmpty()
            if (existingLabours.isNotEmpty()) {
                existingLabours.forEach {
                    add(
                        DraftLineItem(
                            description = it.description,
                            qty = FormatUtils.formatCleanQuantity(it.qty),
                            unit = it.unit,
                            price = FormatUtils.formatEditableAmount(it.price, editorCurrency),
                            itemType = InvoiceLabourEngine.TYPE_LABOUR
                        )
                    )
                }
            } else {
                add(DraftLineItem(itemType = InvoiceLabourEngine.TYPE_LABOUR))
            }
        }
    }

    LaunchedEffect(initial) {
        if (number.isBlank()) {
            number = generateNextNumber()
        }
    }

    fun parseAmount(raw: String): Double =
        raw.replace(",", "").trim().toDoubleOrNull() ?: 0.0

    val materialSubtotalPreview = materialItems.sumOf {
        val q = parseAmount(it.qty).let { v -> if (v > 0.0) v else 1.0 }
        val p = parseAmount(it.price).coerceAtLeast(0.0)
        q * p
    }
    val labourSubtotalPreview = labourItems.sumOf {
        val q = parseAmount(it.qty).let { v -> if (v > 0.0) v else 1.0 }
        val p = parseAmount(it.price).coerceAtLeast(0.0)
        q * p
    }
    val lineItemsSubtotal = materialSubtotalPreview + labourSubtotalPreview
    val paidPreview = parseAmount(paidText).coerceAtLeast(0.0)
    val subtotal = if (lineItemsSubtotal > 0.0) lineItemsSubtotal else paidPreview
    val discount = remember(discountText, subtotal) { parseAmount(discountText).coerceIn(0.0, subtotal) }
    val vatRate = remember(vatText) { parseAmount(vatText).coerceAtLeast(0.0) }
    val total = remember(subtotal, discount, vatRate) { subtotal - discount + ((subtotal - discount) * vatRate / 100.0) }
    val currency = settings.currency.ifBlank { "TZS" }
    val formattedTotal = remember(total, currency) { FormatUtils.formatMoney(total, currency) }
    val hasUnsavedInput = customerName.isNotBlank() ||
        paidText.isNotBlank() ||
        materialItems.any { it.description.isNotBlank() || it.price.isNotBlank() } ||
        labourItems.any { it.description.isNotBlank() || it.price.isNotBlank() }

    val invoiceUniqueCheck = remember(number, existingInvoices, initial?.invoice?.id) {
        UniqueIdentityGuard.checkInvoiceNumberAvailability(
            candidateNumber = number,
            existingInvoices = existingInvoices,
            editingInvoiceId = initial?.invoice?.id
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
        LuxuryDialogContent {
            Surface(
                shape = OneUiDialogShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 480.dp)
                    .heightIn(max = 690.dp)
                    .luxurySpecularTopEdge(26.dp, if (colors.isDark) 0.15f else 0.45f)
                    .testTag("invoice_builder_small_dialog")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initial == null) tr(language, "Ankara Mpya", "New Invoice") else tr(language, "Hariri Ankara", "Edit Invoice"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_invoice_builder_btn")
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

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "builder_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            OneUiSegmentedTabs(
                                options = listOf(
                                    tr(language, "Imetolewa", "Issued"),
                                    tr(language, "Rasimu", "Draft")
                                ),
                                selectedIndex = if (state == "issued") 0 else 1,
                                onSelect = { state = if (it == 0) "issued" else "draft" }
                            )

                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { customerName = it; errorText = null },
                                label = { Text(tr(language, "Jina Lolote la Mteja *", "Any Customer Name *")) },
                                placeholder = { Text(tr(language, "Jina la mteja au Jina/invoice", "Customer name or Name/invoice")) },
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("invoice_customer_input")
                            )

                            RecognizedNameSuggestionsBar(
                                query = customerName,
                                knownParties = knownParties,
                                language = language,
                                onSelectParty = { selected ->
                                    customerName = selected.name
                                    if (selected.phone.isNotBlank()) customerPhone = selected.phone
                                    if (selected.email.isNotBlank()) customerEmail = selected.email
                                    if (selected.address.isNotBlank()) customerAddress = selected.address
                                }
                            )

                            // Materials Header (Calm Matte Neutral)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.subtleSurface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_section_materials")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Inventory2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = tr(language, "VIFAA (MATERIALS)", "MATERIALS"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (materialSubtotalPreview > 0.005) {
                                                    "${FormatUtils.formatMoney(materialSubtotalPreview, currency)} · ${tr(language, "Vifaa vya mteja (Siyo Wallet)", "Client materials (Not Wallet)")}"
                                                } else {
                                                    tr(language, "Kwa vifaa vya mteja · Haiingii Wallet", "For client materials · Not Wallet")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    val addMatHaptic = rememberLuxuryHaptic()
                                    val addMatInteraction = remember { MutableInteractionSource() }
                                    Surface(
                                        onClick = {
                                            addMatHaptic(false)
                                            materialItems.add(DraftLineItem(itemType = InvoiceLabourEngine.TYPE_MATERIAL))
                                        },
                                        interactionSource = addMatInteraction,
                                        shape = ReUiButtonShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, colors.cardBorder),
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .luxuryPressScale(addMatInteraction, pressedScale = 0.94f)
                                            .luxurySpecularTopEdge(18.dp, if (colors.isDark) 0.10f else 0.30f)
                                            .testTag("add_invoice_material_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = tr(language, "Ongeza", "Add"),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = materialItems,
                        contentType = { _, _ -> "draft_material_item" }
                    ) { idx, row ->
                        MengiCard(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentPadding = 12.dp
                        ) {
                            OutlinedTextField(
                                value = row.description,
                                onValueChange = {
                                    materialItems[idx] = row.copy(description = it)
                                    errorText = null
                                },
                                label = { Text(tr(language, "Kifaa / Bidhaa", "Material / Item")) },
                                placeholder = { Text(tr(language, "Mf. Cable, Cement, CCTV Camera", "e.g. Cable, Cement, Hardware")) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                },
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_item_desc_$idx")
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = row.qty,
                                    onValueChange = {
                                        materialItems[idx] = row.copy(qty = it.filter { c -> c.isDigit() || c == '.' })
                                        errorText = null
                                    },
                                    label = { Text(tr(language, "Idadi", "Qty")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .testTag("invoice_item_qty_$idx")
                                )
                                InvoiceUnitSelectorField(
                                    selectedUnit = row.unit,
                                    language = language,
                                    onSelectUnit = { chosenUnit ->
                                        materialItems[idx] = row.copy(unit = chosenUnit)
                                    },
                                    modifier = Modifier.weight(0.58f),
                                    testTag = "invoice_item_unit_$idx"
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = row.price,
                                    onValueChange = {
                                        materialItems[idx] = row.copy(price = it.filter { c -> c.isDigit() || c == '.' })
                                        errorText = null
                                    },
                                    label = { Text(tr(language, "Bei ($currency)", "Unit Price")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("invoice_item_price_$idx")
                                )
                                if (materialItems.size > 1) {
                                    IconButton(
                                        onClick = { materialItems.removeAt(idx) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = tr(language, "Ondoa kifaa", "Remove material"),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            val matQtyVal = row.qty.toDoubleOrNull() ?: 0.0
                            val matPriceVal = row.price.toDoubleOrNull() ?: 0.0
                            if (matQtyVal > 0.0 && matPriceVal > 0.0) {
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.subtleSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${FormatUtils.formatQtyWithUnit(matQtyVal, row.unit)} × ${FormatUtils.formatMoney(matPriceVal, currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = FormatUtils.formatMoney(matQtyVal * matPriceVal, currency),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "section_labour_header") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invoice_section_labour")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Build,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Column {
                                        Text(
                                            text = tr(language, "LABOUR CHARGE", "LABOUR CHARGE"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (labourSubtotalPreview > 0.005) {
                                                "${FormatUtils.formatMoney(labourSubtotalPreview, currency)} · ${tr(language, "Inaingia Wallet", "Enters Wallet")}"
                                            } else {
                                                tr(language, "Pesa ya ufundi · Hii ndiyo inaingia Wallet", "Workmanship · Enters your Wallet")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (labourSubtotalPreview > 0.005) colors.income else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                val addLabHaptic = rememberLuxuryHaptic()
                                val addLabInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = {
                                        addLabHaptic(false)
                                        labourItems.add(DraftLineItem(itemType = InvoiceLabourEngine.TYPE_LABOUR))
                                    },
                                    interactionSource = addLabInteraction,
                                    shape = ReUiButtonShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .luxuryPressScale(addLabInteraction, pressedScale = 0.94f)
                                        .luxurySpecularTopEdge(18.dp, if (colors.isDark) 0.10f else 0.30f)
                                        .testTag("add_invoice_labour_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = tr(language, "Ongeza", "Add"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = labourItems,
                        contentType = { _, _ -> "draft_labour_item" }
                    ) { idx, row ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.subtleSurface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                OutlinedTextField(
                                    value = row.description,
                                    onValueChange = {
                                        labourItems[idx] = row.copy(description = it)
                                        errorText = null
                                    },
                                    label = { Text(tr(language, "Maelezo ya Labour / Ufundi", "Labour / Service")) },
                                    placeholder = { Text(tr(language, "Mf. Labour charge, Ufundi, Installation", "e.g. Labour charge, Installation")) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurface)
                                        )
                                    },
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invoice_labour_desc_$idx")
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = row.qty,
                                        onValueChange = {
                                            labourItems[idx] = row.copy(qty = it.filter { c -> c.isDigit() || c == '.' })
                                            errorText = null
                                        },
                                        label = { Text(tr(language, "Idadi", "Qty")) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        shape = OneUiFieldShape,
                                        colors = oneUiTextFieldColors(),
                                        modifier = Modifier
                                            .weight(0.42f)
                                            .testTag("invoice_labour_qty_$idx")
                                    )
                                    InvoiceUnitSelectorField(
                                        selectedUnit = row.unit,
                                        language = language,
                                        onSelectUnit = { chosenUnit ->
                                            labourItems[idx] = row.copy(unit = chosenUnit)
                                        },
                                        modifier = Modifier.weight(0.58f),
                                        testTag = "invoice_labour_unit_$idx"
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = row.price,
                                        onValueChange = {
                                            labourItems[idx] = row.copy(price = it.filter { c -> c.isDigit() || c == '.' })
                                            errorText = null
                                        },
                                        label = { Text(tr(language, "Bei ($currency)", "Charge")) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        shape = OneUiFieldShape,
                                        colors = oneUiTextFieldColors(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("invoice_labour_price_$idx")
                                    )
                                    if (labourItems.size > 1) {
                                        IconButton(
                                            onClick = { labourItems.removeAt(idx) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = tr(language, "Ondoa labour", "Remove labour item"),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                val labQtyVal = row.qty.toDoubleOrNull() ?: 0.0
                                val labPriceVal = row.price.toDoubleOrNull() ?: 0.0
                                if (labQtyVal > 0.0 && labPriceVal > 0.0) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${FormatUtils.formatQtyWithUnit(labQtyVal, row.unit)} × ${FormatUtils.formatMoney(labPriceVal, currency)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = FormatUtils.formatMoney(labQtyVal * labPriceVal, currency),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "builder_footer") {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = discountText,
                                    onValueChange = { discountText = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text(tr(language, "Punguzo", "Discount")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = vatText,
                                    onValueChange = { vatText = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("VAT (%)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(0.8f)
                                )
                                OutlinedTextField(
                                    value = paidText,
                                    onValueChange = {
                                        paidText = it.filter { c -> c.isDigit() || c == '.' }
                                        errorText = null
                                    },
                                    label = { Text(tr(language, "Amelipa", "Paid")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = number,
                                    onValueChange = { number = it; errorText = null },
                                    label = { Text(tr(language, "Namba ya Kipekee", "Unique Number")) },
                                    isError = false,
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("invoice_number_input")
                                )
                                OutlinedTextField(
                                    value = issueDate,
                                    onValueChange = { issueDate = it },
                                    label = { Text("${tr(language, "Tarehe", "Date")} · $invoiceTimeLabel") },
                                    singleLine = true,
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showIssueDatePicker = true },
                                            modifier = Modifier.testTag("invoice_issue_date_picker_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarMonth,
                                                contentDescription = tr(language, "Chagua tarehe ya ankara", "Pick issue date")
                                            )
                                        }
                                    },
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("invoice_issue_date_input")
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.subtleSurface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tr(language, "Tarehe ya Mwisho (Hiari)", "Due Date (Optional)"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (hasDueDate) {
                                                    tr(language, "Hariri tarehe au chagua siku hapa chini", "Edit the date or pick a preset below")
                                                } else {
                                                    tr(language, "Haijawekwa — mteja anaweza kulipa siku hiyo hiyo", "Not set — customer can pay same day")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = hasDueDate,
                                            onCheckedChange = { enabled ->
                                                hasDueDate = enabled
                                                if (enabled && dueDate.isBlank()) {
                                                    dueDate = issueDate.ifBlank { FormatUtils.todayIso() }
                                                } else if (!enabled) {
                                                    dueDate = ""
                                                }
                                            },
                                            modifier = Modifier.testTag("invoice_due_date_toggle")
                                        )
                                    }

                                    val duePerf = LocalDevicePerformance.current
                                    AnimatedVisibility(
                                        visible = hasDueDate,
                                        enter = MengiMotion.luxuryExpandEnter(duePerf.animationScale),
                                        exit = MengiMotion.luxuryExpandExit(duePerf.animationScale)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            val baseIssue = issueDate.ifBlank { FormatUtils.todayIso() }
                                            val duePresets = remember(baseIssue, language) {
                                                listOf(
                                                    tr(language, "Leo (Siku hiyo hiyo)", "Same Day") to baseIssue,
                                                    tr(language, "+3 Siku", "+3 Days") to FormatUtils.addDaysIso(baseIssue, 3),
                                                    tr(language, "+7 Siku", "+7 Days") to FormatUtils.addDaysIso(baseIssue, 7),
                                                    tr(language, "+14 Siku", "+14 Days") to FormatUtils.addDaysIso(baseIssue, 14)
                                                )
                                            }
                                            OutlinedTextField(
                                                value = dueDate,
                                                onValueChange = { dueDate = it },
                                                label = { Text(tr(language, "Tarehe ya Mwisho (YYYY-MM-DD)", "Due Date (YYYY-MM-DD)")) },
                                                singleLine = true,
                                                trailingIcon = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IconButton(
                                                            onClick = { showDueDatePicker = true },
                                                            modifier = Modifier.testTag("invoice_due_date_picker_btn")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.CalendarMonth,
                                                                contentDescription = tr(language, "Chagua tarehe ya mwisho", "Pick due date")
                                                            )
                                                        }
                                                        if (dueDate.isNotBlank()) {
                                                            IconButton(
                                                                onClick = {
                                                                    dueDate = ""
                                                                    hasDueDate = false
                                                                },
                                                                modifier = Modifier.testTag("invoice_due_date_clear_btn")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Close,
                                                                    contentDescription = tr(language, "Ondoa tarehe ya mwisho", "Clear due date")
                                                                )
                                                            }
                                                        }
                                                    }
                                                },
                                                shape = OneUiFieldShape,
                                                colors = oneUiTextFieldColors(),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("invoice_due_date_input")
                                            )

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                duePresets.forEach { (chipLabel, presetIso) ->
                                                    LuxuryOptionPill(
                                                        label = chipLabel,
                                                        selected = dueDate.trim() == presetIso,
                                                        onClick = { dueDate = presetIso }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (invoiceUniqueCheck.isValidLength && !invoiceUniqueCheck.isAvailable) {
                                UniqueHandleStatusBar(
                                    check = invoiceUniqueCheck,
                                    language = language,
                                    entityTypeSw = "Namba ya Ankara",
                                    entityTypeEn = "Invoice Number",
                                    autoResolveMode = true,
                                    onSelectSuggestion = { suggested ->
                                        number = suggested
                                        errorText = null
                                    },
                                    testTag = "invoice_unique_handle_status"
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = customerPhone,
                                    onValueChange = { customerPhone = it },
                                    label = { Text(tr(language, "Simu", "Phone")) },
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customerEmail,
                                    onValueChange = { customerEmail = it },
                                    label = { Text(tr(language, "Barua pepe", "Email")) },
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = customerAddress,
                                onValueChange = { customerAddress = it },
                                label = { Text(tr(language, "Anwani ya Mteja", "Address")) },
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it; errorText = null },
                                label = { Text(tr(language, "Maelezo", "Notes")) },
                                minLines = 1,
                                maxLines = 2,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )

                            val builderSplit = remember(materialSubtotalPreview, labourSubtotalPreview, discount, vatRate, paidPreview) {
                                val draftItems = buildList {
                                    if (materialSubtotalPreview > 0.005) {
                                        add(
                                            InvoiceItemEntity(
                                                invoiceId = "",
                                                description = "Materials",
                                                qty = 1.0,
                                                price = materialSubtotalPreview,
                                                itemType = InvoiceLabourEngine.TYPE_MATERIAL
                                            )
                                        )
                                    }
                                    if (labourSubtotalPreview > 0.005) {
                                        add(
                                            InvoiceItemEntity(
                                                invoiceId = "",
                                                description = "Labour Charge",
                                                qty = 1.0,
                                                price = labourSubtotalPreview,
                                                itemType = InvoiceLabourEngine.TYPE_LABOUR
                                            )
                                        )
                                    }
                                }
                                InvoiceLabourEngine.computeSplit(
                                    InvoiceWithItems(
                                        invoice = InvoiceEntity(
                                            id = "",
                                            number = "",
                                            customerName = "",
                                            discount = discount,
                                            vatRate = vatRate,
                                            amountPaid = paidPreview
                                        ),
                                        items = draftItems
                                    )
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_builder_split_preview")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.subtleSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tr(language, "Vifaa vya Mteja (Siyo Wallet)", "Client Materials (Not Wallet)"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Normal,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = FormatUtils.formatMoney(builderSplit.netMaterialTotal, currency),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.subtleSurface,
                                        border = BorderStroke(1.dp, colors.cardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tr(language, "Labour Charge (Inaingia Wallet)", "Labour Charge (Enters Wallet)"),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = if (builderSplit.netLabourTotal > 0.005) colors.income else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = FormatUtils.formatMoney(builderSplit.netLabourTotal, currency),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (builderSplit.netLabourTotal > 0.005) colors.income else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tr(language, "JUMLA KUU", "GRAND TOTAL"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.surface
                                            )
                                            Text(
                                                text = formattedTotal,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.surface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            tr(language, "Ghairi", "Cancel"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = {
                            if (customerName.isBlank()) {
                                errorText = tr(
                                    language,
                                    "Tafadhali weka Jina la Mteja.",
                                    "Please enter the customer name."
                                )
                                return@Button
                            }
                            val paidAmount = parseAmount(paidText).coerceAtLeast(0.0)
                            val fallbackMaterialDesc = notes.trim().ifEmpty {
                                tr(language, "Vifaa / Bidhaa", "Materials / Goods")
                            }
                            val fallbackLabourDesc = tr(language, "Labour charge (Ufundi)", "Labour Charge")

                            val parsedMaterials = materialItems.mapNotNull { item ->
                                val rawDesc = item.description.trim()
                                val qty = parseAmount(item.qty).let { if (it > 0.0) it else 1.0 }
                                val price = parseAmount(item.price).coerceAtLeast(0.0)
                                if (rawDesc.isNotEmpty() || price > 0.0) {
                                    InvoiceItemEntity(
                                        invoiceId = "",
                                        description = rawDesc.ifEmpty { fallbackMaterialDesc },
                                        qty = qty,
                                        price = price,
                                        position = 0,
                                        itemType = InvoiceLabourEngine.TYPE_MATERIAL,
                                        unit = item.unit.trim()
                                    )
                                } else {
                                    null
                                }
                            }

                            val parsedLabours = labourItems.mapNotNull { item ->
                                val rawDesc = item.description.trim()
                                val qty = parseAmount(item.qty).let { if (it > 0.0) it else 1.0 }
                                val price = parseAmount(item.price).coerceAtLeast(0.0)
                                if (rawDesc.isNotEmpty() || price > 0.0) {
                                    InvoiceItemEntity(
                                        invoiceId = "",
                                        description = rawDesc.ifEmpty { fallbackLabourDesc },
                                        qty = qty,
                                        price = price,
                                        position = 0,
                                        itemType = InvoiceLabourEngine.TYPE_LABOUR,
                                        unit = item.unit.trim()
                                    )
                                } else {
                                    null
                                }
                            }

                            val combinedRaw = parsedMaterials + parsedLabours
                            val parsedItems = combinedRaw.mapIndexed { idx, entity ->
                                val effectivePrice = if (entity.price > 0.0) {
                                    entity.price
                                } else if (combinedRaw.size == 1 && paidAmount > 0.0) {
                                    paidAmount
                                } else {
                                    0.0
                                }
                                entity.copy(price = effectivePrice, position = idx)
                            }

                            val validItems = if (parsedItems.isNotEmpty()) {
                                parsedItems
                            } else if (paidAmount > 0.0 || notes.isNotBlank()) {
                                listOf(
                                    InvoiceItemEntity(
                                        invoiceId = "",
                                        description = fallbackMaterialDesc,
                                        qty = 1.0,
                                        price = paidAmount,
                                        position = 0,
                                        itemType = InvoiceLabourEngine.TYPE_AUTO
                                    )
                                )
                            } else {
                                emptyList()
                            }
                            if (validItems.isEmpty()) {
                                errorText = tr(
                                    language,
                                    "Weka vifaa au labour charge (maelezo au bei).",
                                    "Enter at least one material or labour charge item."
                                )
                                return@Button
                            }
                            val cleanCustomer = AutoAccountingEngine.stripSlashTag(customerName).ifBlank { customerName.trim() }
                            val resolvedNumber = number.trim().ifBlank {
                                "INV-${FormatUtils.todayIso().replace("-", "")}"
                            }
                            val finalNumber = if (!invoiceUniqueCheck.isValidLength || invoiceUniqueCheck.isAvailable) {
                                resolvedNumber
                            } else {
                                invoiceUniqueCheck.autoResolvedName
                            }
                            val base = initial?.invoice ?: InvoiceEntity(id = "", number = finalNumber, customerName = cleanCustomer)
                            onSave(
                                base.copy(
                                    number = finalNumber,
                                    customerName = cleanCustomer,
                                    customerPhone = customerPhone.trim(),
                                    customerEmail = customerEmail.trim(),
                                    customerAddress = customerAddress.trim(),
                                    issueDate = issueDate.ifBlank { FormatUtils.todayIso() },
                                    dueDate = if (hasDueDate) dueDate.trim() else "",
                                    discount = discount,
                                    vatRate = vatRate,
                                    amountPaid = paidAmount,
                                    state = state,
                                    paidDate = if (paidAmount > 0.0 && base.paidDate.isBlank()) FormatUtils.todayIso() else base.paidDate,
                                    notes = notes.trim()
                                ),
                                validItems
                            )
                        },
                        enabled = true,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("save_invoice_btn")
                    ) {
                        Text(
                            tr(language, "Hifadhi Ankara", "Save Invoice"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            }
        }
    }

    if (showIssueDatePicker) {
        val initialMillis = remember(issueDate) {
            runCatching {
                LocalDate.parse(issueDate.trim().take(10))
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showIssueDatePicker = false },
            shape = OneUiDialogShape,
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            issueDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                        }
                        showIssueDatePicker = false
                    }
                ) {
                    Text(tr(language, "Chagua", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showIssueDatePicker = false }) {
                    Text(tr(language, "Ghairi", "Cancel"))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDueDatePicker) {
        val seedIso = dueDate.trim().ifBlank { issueDate.ifBlank { FormatUtils.todayIso() } }
        val initialMillis = remember(seedIso) {
            runCatching {
                LocalDate.parse(seedIso.take(10))
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            shape = OneUiDialogShape,
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dueDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                            hasDueDate = true
                        }
                        showDueDatePicker = false
                    }
                ) {
                    Text(tr(language, "Chagua", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text(tr(language, "Ghairi", "Cancel"))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedPublicPdfsSheet(
    savedPdfs: List<SavedPublicPdf>,
    storageManagerGranted: Boolean,
    language: AppLanguage,
    onRequestManageStoragePermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPdf: (SavedPublicPdf) -> Unit,
    onSharePdf: (SavedPublicPdf) -> Unit,
    onDeletePdf: (SavedPublicPdf) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = { ReUiSheetDragHandle() }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "saved_pdfs_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "PDF za Ankara Kwenye Simu", "Saved Invoice PDFs"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Documents/Mengidata/Ankara",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = tr(language, "Onyesha upya", "Refresh")
                            )
                        }
                    }
                }
            }

            if (savedPdfs.isEmpty()) {
                item(key = "saved_pdfs_empty") {
                    EmptyStateCard(
                        title = tr(language, "Hakuna PDF bado", "No saved PDFs"),
                        icon = Icons.Rounded.PictureAsPdf
                    )
                }
            } else {
                items(
                    items = savedPdfs,
                    key = { it.absolutePath ?: it.contentUri?.toString() ?: "${it.displayName}_${it.lastModifiedMillis}" },
                    contentType = { "saved_public_pdf" }
                ) { pdf ->
                    val sizeKb = remember(pdf.sizeBytes) {
                        ((pdf.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = colors.expense,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pdf.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$sizeKb KB · ${pdf.locationLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onOpenPdf(pdf) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = tr(language, "Fungua PDF", "Open PDF"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onSharePdf(pdf) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = tr(language, "Tuma PDF", "Share PDF"),
                                    tint = colors.income
                                )
                            }
                            IconButton(onClick = { onDeletePdf(pdf) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = tr(language, "Futa PDF", "Delete PDF"),
                                    tint = colors.expense
                                )
                            }
                        }
                    }
                }
            }

            item(key = "saved_pdfs_footer") {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

