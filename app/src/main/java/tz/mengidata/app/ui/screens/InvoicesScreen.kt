package tz.mengidata.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.SavedPublicPdf
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiDialogShape
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiFloatingFab
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.RecognizedNameSuggestionsBar
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.UniqueHandleStatusBar
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicesScreen(
    invoices: List<InvoiceWithItems>,
    knownParties: List<PartySummary> = emptyList(),
    settings: BusinessSettingsEntity,
    language: AppLanguage,
    generateNextNumber: suspend () -> String,
    onSaveInvoice: (InvoiceEntity, List<InvoiceItemEntity>) -> Unit,
    onMarkPaid: (String) -> Unit,
    onRecordPayment: (String, Double) -> Unit,
    onDuplicateInvoice: (String) -> Unit,
    onShareInvoice: (InvoiceWithItems) -> Unit,
    onShareInvoicePdf: (InvoiceWithItems) -> Unit = {},
    onMarkUnpaid: (String) -> Unit,
    onDeleteInvoice: (String) -> Unit,
    onOpenPdf: (InvoiceWithItems) -> Unit = {},
    onExportPdf: (InvoiceWithItems) -> Unit,
    onPrintPdf: (InvoiceWithItems) -> Unit,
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
    var partialPayTarget by remember { mutableStateOf<InvoiceWithItems?>(null) }
    var showBuilder by remember { mutableStateOf(false) }
    var showSavedPdfsSheet by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val overdueCount = remember(invoices) { invoices.count { it.isOverdue } }
    val dueCount = remember(invoices) { invoices.count { !it.isDraft && !it.isPaid } }
    val paidCount = remember(invoices) { invoices.count { it.isPaid } }
    val draftCount = remember(invoices) { invoices.count { it.isDraft } }

    val filtered = remember(invoices, filter, search) {
        val q = search.trim().lowercase(Locale.ROOT)
        invoices.filter { inv ->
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

    val totalReceived = remember(invoices) { invoices.filter { !it.isDraft }.sumOf { it.invoice.amountPaid } }
    val totalReceivables = remember(invoices) { invoices.filter { !it.isDraft }.sumOf { it.balance } }
    val totalBilled = totalReceived + totalReceivables
    val collectionRatio = if (totalBilled > 0.0) (totalReceived / totalBilled).toFloat().coerceIn(0f, 1f) else 0f
    val collectionPct = (collectionRatio * 100f).toInt()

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
                    title = tr(language, "Ankara", "Invoices")
                )
            }

            item(key = "summary") {
                MengiCard(contentPadding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Kiwango cha Ukusanyaji", "Collection Rate"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$collectionPct% · ${FormatUtils.formatCompactMoney(totalReceived, currency)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(
                            text = if (overdueCount > 0) {
                                tr(language, "$overdueCount zimechelewa", "$overdueCount overdue")
                            } else {
                                tr(language, "$paidCount zimelipwa", "$paidCount paid")
                            },
                            containerColor = if (overdueCount > 0) colors.expenseSoft else colors.incomeSoft,
                            contentColor = if (overdueCount > 0) colors.expense else colors.income
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(colors.subtleSurface)
                    ) {
                        if (collectionRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(collectionRatio)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(colors.income)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.incomeSoft,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(tr(language, "Zilizopokelewa", "Collected"), style = MaterialTheme.typography.labelSmall, color = colors.income)
                                Text(FormatUtils.formatCompactMoney(totalReceived, currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.income)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.warningSoft,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(tr(language, "Salio Linalodaiwa", "Balance Due"), style = MaterialTheme.typography.labelSmall, color = colors.warning)
                                Text(FormatUtils.formatCompactMoney(totalReceivables, currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.warning)
                            }
                        }
                    }
                }
            }

            item(key = "public_pdf_archive") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(language, "PDF za Ankara", "Saved PDFs"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        language,
                                        "Documents/Mengidata/Ankara · ${savedPublicPdfs.size} faili za PDF",
                                        "Documents/Mengidata/Ankara · ${savedPublicPdfs.size} PDF files"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                onRefreshSavedPublicPdfs()
                                showSavedPdfsSheet = true
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_saved_pdfs_btn")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = tr(language, "PDF Zilizohifadhiwa (${savedPublicPdfs.size})", "Saved PDFs (${savedPublicPdfs.size})"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(tr(language, "Tafuta mteja au namba ya ankara...", "Search customer or invoice #...")) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("invoices_search_input")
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
                            val selected = filter == key
                            Surface(
                                onClick = { filter = key },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier.testTag("inv_filter_$key")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                                )
                            }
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
                items(
                    items = filtered,
                    key = { it.invoice.id },
                    contentType = { "invoice_card" }
                ) { item ->
                    InvoiceRowCard(
                        item = item,
                        currency = currency,
                        language = language,
                        onClick = { viewingInvoice = item },
                        onSavePdf = { onExportPdf(item) },
                        onSharePdf = { onShareInvoicePdf(item) },
                        onMarkPaid = { onMarkPaid(item.invoice.id) }
                    )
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
            currency = currency,
            language = language,
            onDismiss = { viewingInvoice = null },
            onEdit = {
                viewingInvoice = null
                editingInvoice = fresh
                showBuilder = true
            },
            onMarkPaid = { onMarkPaid(fresh.invoice.id) },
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

    partialPayTarget?.let { inv ->
        PartialInvoicePaymentDialog(
            item = inv,
            currency = currency,
            language = language,
            onDismiss = { partialPayTarget = null },
            onConfirm = { amount ->
                onRecordPayment(inv.invoice.id, amount)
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
        ConfirmActionDialog(
            title = tr(language, "Futa ankara?", "Delete invoice?"),
            message = tr(
                language,
                "Ankara hii na muamala wa malipo uliounganishwa nayo vitaondolewa.",
                "This invoice and any linked payment transaction will be removed."
            ),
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
    currency: String,
    language: AppLanguage,
    onClick: () -> Unit,
    onSavePdf: () -> Unit = {},
    onSharePdf: () -> Unit,
    onMarkPaid: () -> Unit
) {
    val colors = LocalMengiColors.current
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
        isPaid -> Triple(tr(language, "Imelipwa", "Paid"), colors.incomeSoft, colors.income)
        isOverdue -> Triple(tr(language, "Imechelewa", "Overdue"), colors.expenseSoft, colors.expense)
        isPartial -> Triple(tr(language, "Sehemu", "Partial"), colors.warningSoft, colors.warning)
        else -> Triple(tr(language, "Inadaiwa", "Due"), colors.warningSoft, colors.warning)
    }

    MengiCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.invoice.number,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.invoice.customerName.ifBlank { "—" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.invoice.issueDate} → ${item.invoice.dueDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(text = statusLabel, containerColor = bg, contentColor = fg)
                Text(
                    text = formattedTotal,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (!isPaid && !isDraft && balanceVal > 0) {
                    Text(
                        text = formattedBalance,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.expense
                    )
                }
            }
        }
        if (isPartial) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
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
                    modifier = Modifier.testTag("save_invoice_pdf_card_${item.invoice.id}")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(tr(language, "Hifadhi PDF", "Save PDF"))
                }
                TextButton(onClick = onSharePdf, shape = CircleShape) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(tr(language, "Tuma PDF", "Share PDF"))
                }
            }
            if (!item.isPaid) {
                TextButton(onClick = onMarkPaid, shape = CircleShape) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(tr(language, "Weka Imelipwa", "Mark Paid"))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoiceDetailSheet(
    item: InvoiceWithItems,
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
    val orderedItems = remember(item.items) { item.orderedItems }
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
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "detail_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.invoice.number, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(item.invoice.customerName, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

                    if (customerContactLine.isNotBlank()) {
                        Text(
                            text = customerContactLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = LocalMengiColors.current.cardBorder)
                }
            }

            items(
                items = orderedItems,
                key = { line -> if (line.id != 0L) "item_${line.id}" else "${line.position}_${line.description}" },
                contentType = { "invoice_line_item" }
            ) { line ->
                val formattedUnitPrice = remember(line.qty, line.price, currency) {
                    "${line.qty.toInt()} × ${FormatUtils.formatMoney(line.price, currency)}"
                }
                val formattedLineTotal = remember(line.lineTotal, currency) {
                    FormatUtils.formatMoney(line.lineTotal, currency)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(line.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = formattedUnitPrice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(formattedLineTotal, style = MaterialTheme.typography.titleSmall)
                }
            }

            item(key = "detail_footer") {
                val colors = LocalMengiColors.current
                var pdfSavedInline by remember(item.invoice.id) { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = colors.cardBorder)

                    SummaryLine(tr(language, "Jumla ndogo", "Subtotal"), subtotalText)
                    if (item.effectiveDiscount > 0) {
                        SummaryLine(tr(language, "Punguzo", "Discount"), discountText)
                    }
                    if (item.invoice.vatRate > 0) {
                        SummaryLine("VAT (${item.invoice.vatRate}%)", vatText)
                    }
                    SummaryLine(tr(language, "Jumla Kuu", "Grand Total"), totalText, bold = true)
                    SummaryLine(tr(language, "Imelipwa", "Paid"), paidText)
                    SummaryLine(tr(language, "Salio", "Balance Due"), balanceText, bold = true)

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
                            shape = CircleShape,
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
                            shape = CircleShape,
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
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("share_invoice_pdf_btn")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(5.dp))
                            Text(tr(language, "Tuma PDF", "Share PDF"), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPrintPdf,
                            shape = CircleShape,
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
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("partial_invoice_pay_btn")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(tr(language, "Rekodi Malipo ya Awamu", "Record Partial Payment"))
                        }
                        Button(
                            onClick = onMarkPaid,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mark_invoice_paid_btn")
                        ) {
                            Text(tr(language, "Weka Imelipwa Yote", "Mark Fully Paid"))
                        }
                    } else {
                        OutlinedButton(
                            onClick = onMarkUnpaid,
                            shape = CircleShape,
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
private fun PartialInvoicePaymentDialog(
    item: InvoiceWithItems,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val colors = LocalMengiColors.current
    var amountText by rememberSaveable(item.invoice.id) { mutableStateOf("") }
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
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 335.dp)
                .heightIn(max = 380.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        modifier = Modifier.size(30.dp)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(40.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) onConfirm(amt)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(40.dp)
                            .testTag("partial_pay_confirm_btn")
                    ) {
                        Text(
                            tr(language, "Thibitisha", "Record"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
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
    val price: String = ""
)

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
        mutableStateOf(initial?.invoice?.dueDate ?: FormatUtils.addDaysIso(FormatUtils.todayIso(), 14))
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

    val lineItems = remember(initial, editorCurrency) {
        mutableStateListOf<DraftLineItem>().apply {
            if (initial != null && initial.orderedItems.isNotEmpty()) {
                initial.orderedItems.forEach {
                    add(DraftLineItem(it.description, it.qty.toInt().toString(), FormatUtils.formatEditableAmount(it.price, editorCurrency)))
                }
            } else {
                add(DraftLineItem())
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

    val lineItemsSubtotal = lineItems.sumOf {
        val q = parseAmount(it.qty).let { v -> if (v > 0.0) v else 1.0 }
        val p = parseAmount(it.price).coerceAtLeast(0.0)
        q * p
    }
    val paidPreview = parseAmount(paidText).coerceAtLeast(0.0)
    val subtotal = if (lineItemsSubtotal > 0.0) lineItemsSubtotal else paidPreview
    val discount = remember(discountText, subtotal) { parseAmount(discountText).coerceIn(0.0, subtotal) }
    val vatRate = remember(vatText) { parseAmount(vatText).coerceAtLeast(0.0) }
    val total = remember(subtotal, discount, vatRate) { subtotal - discount + ((subtotal - discount) * vatRate / 100.0) }
    val currency = settings.currency.ifBlank { "TZS" }
    val formattedTotal = remember(total, currency) { FormatUtils.formatMoney(total, currency) }
    val hasUnsavedInput = customerName.isNotBlank() || paidText.isNotBlank() || lineItems.any { it.description.isNotBlank() || it.price.isNotBlank() }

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
                .testTag("invoice_builder_small_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initial == null) tr(language, "Ankara Mpya", "New Invoice") else tr(language, "Hariri Ankara", "Edit Invoice"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("close_invoice_builder_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item(key = "builder_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr(language, "Bidhaa / Huduma *", "Line Items *"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                TextButton(onClick = { lineItems.add(DraftLineItem()) }, shape = CircleShape) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text(tr(language, "Ongeza mstari", "Add item"), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = lineItems,
                        contentType = { _, _ -> "draft_line_item" }
                    ) { idx, row ->
                        MengiCard(containerColor = colors.subtleSurface, contentPadding = 10.dp) {
                            OutlinedTextField(
                                value = row.description,
                                onValueChange = {
                                    lineItems[idx] = row.copy(description = it)
                                    errorText = null
                                },
                                label = { Text(tr(language, "Maelezo ya bidhaa/huduma *", "Item description *")) },
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_item_desc_$idx")
                            )
                            Spacer(Modifier.height(5.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = row.qty,
                                    onValueChange = {
                                        lineItems[idx] = row.copy(qty = it.filter { c -> c.isDigit() || c == '.' })
                                        errorText = null
                                    },
                                    label = { Text(tr(language, "Idadi", "Qty")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier
                                        .weight(0.7f)
                                        .testTag("invoice_item_qty_$idx")
                                )
                                OutlinedTextField(
                                    value = row.price,
                                    onValueChange = {
                                        lineItems[idx] = row.copy(price = it.filter { c -> c.isDigit() || c == '.' })
                                        errorText = null
                                    },
                                    label = { Text(tr(language, "Bei ($currency) *", "Unit Price *")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("invoice_item_price_$idx")
                                )
                                if (lineItems.size > 1) {
                                    IconButton(onClick = { lineItems.removeAt(idx) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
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
                                    isError = invoiceUniqueCheck.isValidLength && !invoiceUniqueCheck.isAvailable,
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("invoice_number_input")
                                )
                                OutlinedTextField(
                                    value = dueDate,
                                    onValueChange = { dueDate = it },
                                    label = { Text(tr(language, "Mwisho", "Due Date")) },
                                    singleLine = true,
                                    shape = OneUiFieldShape,
                                    colors = oneUiTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (invoiceUniqueCheck.isValidLength && !invoiceUniqueCheck.isAvailable) {
                                UniqueHandleStatusBar(
                                    check = invoiceUniqueCheck,
                                    language = language,
                                    entityTypeSw = "Namba ya Ankara",
                                    entityTypeEn = "Invoice Number",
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

                            MengiCard(containerColor = colors.subtleSurface, contentPadding = 10.dp) {
                                SummaryLine(tr(language, "Jumla Kuu", "Grand Total"), formattedTotal, bold = true)
                            }
                        }
                    }
                }

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(40.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelMedium)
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
                            if (invoiceUniqueCheck.isValidLength && !invoiceUniqueCheck.isAvailable) {
                                errorText = tr(
                                    language,
                                    "Marufuku namba ya ankara kujirudia! '${invoiceUniqueCheck.conflictExistingName}' tayari inatumika.",
                                    "Duplicate invoice number forbidden! '${invoiceUniqueCheck.conflictExistingName}' is already in use."
                                )
                                return@Button
                            }
                            val paidAmount = parseAmount(paidText).coerceAtLeast(0.0)
                            val fallbackDesc = notes.trim().ifEmpty {
                                tr(language, "Huduma / Bidhaa", "Goods / Services")
                            }
                            val parsedItems = lineItems.mapIndexedNotNull { idx, item ->
                                val rawDesc = item.description.trim()
                                val qty = parseAmount(item.qty).let { if (it > 0.0) it else 1.0 }
                                val price = parseAmount(item.price).coerceAtLeast(0.0)
                                if (rawDesc.isNotEmpty() || price > 0.0) {
                                    val effectivePrice = if (price > 0.0) price else if (lineItems.size == 1 && paidAmount > 0.0) paidAmount else 0.0
                                    InvoiceItemEntity(
                                        invoiceId = "",
                                        description = rawDesc.ifEmpty { fallbackDesc },
                                        qty = qty,
                                        price = effectivePrice,
                                        position = idx
                                    )
                                } else {
                                    null
                                }
                            }
                            val validItems = if (parsedItems.isNotEmpty()) {
                                parsedItems
                            } else if (paidAmount > 0.0 || notes.isNotBlank()) {
                                listOf(
                                    InvoiceItemEntity(
                                        invoiceId = "",
                                        description = fallbackDesc,
                                        qty = 1.0,
                                        price = paidAmount,
                                        position = 0
                                    )
                                )
                            } else {
                                emptyList()
                            }
                            if (validItems.isEmpty()) {
                                errorText = tr(
                                    language,
                                    "Weka maelezo au bei ya bidhaa/huduma.",
                                    "Enter an item description or price."
                                )
                                return@Button
                            }
                            val cleanCustomer = AutoAccountingEngine.stripSlashTag(customerName).ifBlank { customerName.trim() }
                            val resolvedNumber = number.trim().ifBlank {
                                "INV-${FormatUtils.todayIso().replace("-", "")}"
                            }
                            val base = initial?.invoice ?: InvoiceEntity(id = "", number = resolvedNumber, customerName = cleanCustomer)
                            onSave(
                                base.copy(
                                    number = resolvedNumber,
                                    customerName = cleanCustomer,
                                    customerPhone = customerPhone.trim(),
                                    customerEmail = customerEmail.trim(),
                                    customerAddress = customerAddress.trim(),
                                    issueDate = issueDate.ifBlank { FormatUtils.todayIso() },
                                    dueDate = dueDate.ifBlank { FormatUtils.todayIso() },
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
                        enabled = !invoiceUniqueCheck.isValidLength || invoiceUniqueCheck.isAvailable,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(40.dp)
                            .testTag("save_invoice_btn")
                    ) {
                        Text(
                            tr(language, "Hifadhi Ankara", "Save Invoice"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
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
        shape = OneUiSheetShape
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

