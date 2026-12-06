package tz.mengidata.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.system.SystemStabilityEngine
import tz.mengidata.app.ui.theme.LocalMengiColors

private enum class AutoLedgerFilterTab(val key: String, val labelSw: String, val labelEn: String) {
    ALL("all", "Zote", "All"),
    MONEY_IN("in", "Kuingia", "Money In"),
    EXPENSE("expense", "Matumizi", "Expenses"),
    BILL("bill", "Bili", "Bills"),
    HOUSEHOLD("household", "Nyumbani", "Household"),
    SAVINGS("savings", "Akiba", "Savings"),
    TRANSFER("transfer", "Cash / Uhamisho", "Cash / Transfer");

    fun label(language: AppLanguage): String = if (language == AppLanguage.EN) labelEn else labelSw
}

/**
 * Interactive Auto Ledger entry browser & inline editor embedded inside AutoAccountingSheet.
 * Allows searching, filtering by auto-bucket, tapping any ledger entry to edit, and saving/deleting
 * directly into Room with automatic ledger recalculation.
 */
@Composable
fun AutoLedgerEditableSection(
    transactions: List<TransactionEntity>,
    categories: List<TransactionCategoryEntity>,
    currency: String,
    language: AppLanguage,
    onSaveTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val colors = LocalMengiColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(AutoLedgerFilterTab.ALL) }
    var visibleLimit by remember { mutableIntStateOf(30) }
    var editingTxn by remember { mutableStateOf<TransactionEntity?>(null) }

    val sortedFiltered = remember(transactions, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        transactions
            .asSequence()
            .filter { txn ->
                when (selectedFilter) {
                    AutoLedgerFilterTab.ALL -> true
                    AutoLedgerFilterTab.TRANSFER -> AutoAccountingEngine.isWalletTransfer(txn)
                    AutoLedgerFilterTab.MONEY_IN ->
                        !AutoAccountingEngine.isWalletTransfer(txn) &&
                            AutoAccountingEngine.classifyTransaction(txn) == AutoBucket.MONEY_IN
                    AutoLedgerFilterTab.EXPENSE ->
                        !AutoAccountingEngine.isWalletTransfer(txn) &&
                            AutoAccountingEngine.classifyTransaction(txn) == AutoBucket.EXPENSE
                    AutoLedgerFilterTab.BILL -> {
                        val b = AutoAccountingEngine.classifyTransaction(txn)
                        !AutoAccountingEngine.isWalletTransfer(txn) &&
                            (b == AutoBucket.BILL || b == AutoBucket.HIGH_BILL_TODAY)
                    }
                    AutoLedgerFilterTab.HOUSEHOLD ->
                        !AutoAccountingEngine.isWalletTransfer(txn) &&
                            AutoAccountingEngine.classifyTransaction(txn) == AutoBucket.HOUSEHOLD_BILL
                    AutoLedgerFilterTab.SAVINGS ->
                        !AutoAccountingEngine.isWalletTransfer(txn) &&
                            AutoAccountingEngine.classifyTransaction(txn) == AutoBucket.SAVINGS
                }
            }
            .filter { txn ->
                if (q.isEmpty()) true
                else {
                    txn.description.lowercase().contains(q) ||
                        txn.category.lowercase().contains(q) ||
                        txn.party.lowercase().contains(q) ||
                        txn.method.lowercase().contains(q) ||
                        txn.date.lowercase().contains(q) ||
                        txn.notes.lowercase().contains(q)
                }
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })
            .toList()
    }

    MengiCard(
        contentPadding = 14.dp,
        modifier = Modifier.testTag("auto_ledger_entries_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(language, "Rekodi za Auto Ledger (Hariri)", "Auto Ledger Entries (Edit)"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "Gusa rekodi yoyote au kalamu ili kuhariri kiasi, maelezo, njia au kundi.",
                        "Tap any entry or edit icon to update amount, description, channel, or category."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = "${sortedFiltered.size}",
                containerColor = colors.subtleSurface,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                visibleLimit = 30
            },
            placeholder = {
                Text(
                    tr(language, "Tafuta rekodi ya kuhariri...", "Search entry to edit..."),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = tr(language, "Tafuta", "Search")
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Futa utafutaji", "Clear search")
                        )
                    }
                }
            },
            singleLine = true,
            shape = OneUiFieldShape,
            colors = oneUiTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auto_ledger_search_input")
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AutoLedgerFilterTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedFilter == tab,
                    onClick = {
                        selectedFilter = tab
                        visibleLimit = 30
                    },
                    shape = CircleShape,
                    label = { Text(tab.label(language), maxLines = 1) },
                    modifier = Modifier.testTag("auto_ledger_filter_${tab.key}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (sortedFiltered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr(
                        language,
                        "Hakuna rekodi inayolingana na chaguo hili.",
                        "No entries match this filter."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            val shown = sortedFiltered.take(visibleLimit)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shown.forEach { txn ->
                    AutoLedgerEntryRow(
                        txn = txn,
                        currency = currency,
                        language = language,
                        onEdit = { editingTxn = txn }
                    )
                }
            }
            if (sortedFiltered.size > visibleLimit) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { visibleLimit += 30 },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("auto_ledger_load_more_btn")
                ) {
                    Text(
                        tr(
                            language,
                            "Onyesha Zaidi (${sortedFiltered.size - visibleLimit} zimebaki)",
                            "Show More (${sortedFiltered.size - visibleLimit} remaining)"
                        )
                    )
                }
            }
        }
    }

    editingTxn?.let { current ->
        AutoLedgerEditDialog(
            transaction = current,
            allTransactions = transactions,
            categories = categories,
            currency = currency,
            language = language,
            onSave = { updated ->
                onSaveTransaction(updated)
                editingTxn = null
            },
            onDelete = { id ->
                onDeleteTransaction(id)
                editingTxn = null
            },
            onDismiss = { editingTxn = null }
        )
    }
}

@Composable
private fun AutoLedgerEntryRow(
    txn: TransactionEntity,
    currency: String,
    language: AppLanguage,
    onEdit: () -> Unit
) {
    val colors = LocalMengiColors.current
    val isTransfer = AutoAccountingEngine.isWalletTransfer(txn)
    val bucket = AutoAccountingEngine.classifyTransaction(txn)
    val visual = bucketVisualColors(bucket)

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(16.dp),
        color = colors.subtleSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auto_ledger_row_${txn.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isTransfer) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else visual.softBg)
            ) {
                if (isTransfer) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(visual.dot)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = txn.description.ifBlank { FormatUtils.localizedCategory(txn.category, language) },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    append(FormatUtils.localizedMethod(txn.method, language))
                    append(" · ")
                    if (isTransfer) {
                        append(tr(language, "Cash/Uhamisho", "Cash/Transfer"))
                    } else {
                        append(FormatUtils.localizedCategory(txn.category, language))
                    }
                    append(" · ")
                    append(txn.date)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                val sign = if (txn.isIncome) "+" else "-"
                val amtColor = when {
                    isTransfer -> MaterialTheme.colorScheme.primary
                    txn.isIncome -> colors.income
                    else -> colors.expense
                }
                Text(
                    text = "$sign${FormatUtils.formatCompactMoney(txn.amount, currency)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = amtColor,
                    maxLines = 1
                )
                Text(
                    text = if (isTransfer) {
                        tr(language, "Uhamisho", "Transfer")
                    } else {
                        bucket.label(language).substringBefore(" (")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("auto_ledger_edit_${txn.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = tr(language, "Hariri rekodi", "Edit entry"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AutoLedgerEditDialog(
    transaction: TransactionEntity,
    allTransactions: List<TransactionEntity>,
    categories: List<TransactionCategoryEntity>,
    currency: String,
    language: AppLanguage,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    val isTransfer = AutoAccountingEngine.isWalletTransfer(transaction)
    var typeIndex by remember(transaction.id) { mutableIntStateOf(if (transaction.isIncome) 0 else 1) }
    var description by remember(transaction.id) { mutableStateOf(transaction.description) }
    var amountText by remember(transaction.id) {
        mutableStateOf(FormatUtils.formatEditableAmount(transaction.amount, currency))
    }
    var category by remember(transaction.id) { mutableStateOf(transaction.category) }
    var method by remember(transaction.id) { mutableStateOf(FormatUtils.normalizePaymentMethod(transaction.method)) }
    var party by remember(transaction.id) { mutableStateOf(transaction.party) }
    var dateText by remember(transaction.id) { mutableStateOf(transaction.date) }
    var notes by remember(transaction.id) { mutableStateOf(transaction.notes) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val selectedType = if (typeIndex == 0) "income" else "expense"
    val availableCategories = remember(categories, selectedType, category) {
        val base = (categories.filter { it.type == selectedType } +
            CategoryAnalyticsEngine.defaultCategories().filter { it.type == selectedType })
            .distinctBy { it.name.lowercase() }
            .map { it.name }
        if (category.isNotBlank() && base.none { it.equals(category, ignoreCase = true) }) {
            listOf(category) + base
        } else {
            base
        }
    }
    val autoMatchedCategory = remember(description, categories, selectedType, isTransfer) {
        if (!isTransfer && description.isNotBlank()) {
            CategoryAnalyticsEngine.autoMatchCategoryForText(
                inputText = description,
                categories = (categories + CategoryAnalyticsEngine.defaultCategories()).distinctBy { it.name.lowercase() },
                preferredType = selectedType
            )
        } else {
            null
        }
    }

    val otherTransactionsForUniqueCheck = remember(allTransactions, transaction.id, transaction.linkedId) {
        allTransactions.filter { it.id != transaction.id && (transaction.linkedId.isNullOrBlank() || it.id != transaction.linkedId) }
    }
    val uniqueCheck = remember(description, otherTransactionsForUniqueCheck, transaction.id) {
        UniqueIdentityGuard.checkTransactionDescriptionAvailability(
            candidateDesc = description,
            existingTransactions = otherTransactionsForUniqueCheck,
            editingTransactionId = transaction.id
        )
    }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val canSave = parsedAmount > 0.005 && description.trim().length >= 2

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = OneUiDialogShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp)
                .testTag("auto_ledger_edit_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Hariri Rekodi ya Auto Ledger", "Edit Auto Ledger Entry"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isTransfer) {
                                tr(language, "Uhamisho / Kutoa Pesa Cash", "Wallet Transfer / Cash Out")
                            } else {
                                "${tr(language, "Chanzo", "Source")}: ${transaction.source}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close")
                        )
                    }
                }

                if (!isTransfer) {
                    OneUiSegmentedTabs(
                        options = listOf(
                            tr(language, "Pesa Kuingia", "Income"),
                            tr(language, "Matumizi / Bili", "Expense / Bill")
                        ),
                        selectedIndex = typeIndex,
                        onSelect = { typeIndex = it },
                        testTags = listOf("auto_ledger_edit_type_income", "auto_ledger_edit_type_expense")
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { newVal ->
                        description = newVal
                        if (!isTransfer && newVal.isNotBlank()) {
                            CategoryAnalyticsEngine.autoMatchCategoryForText(
                                inputText = newVal,
                                categories = (categories + CategoryAnalyticsEngine.defaultCategories()).distinctBy { it.name.lowercase() },
                                preferredType = selectedType
                            )?.let { matched ->
                                category = matched.category.name
                            }
                        }
                    },
                    label = { Text(tr(language, "Maelezo / Jina la Rekodi", "Description / Entry Title")) },
                    singleLine = true,
                    shape = OneUiFieldShape,
                    colors = oneUiTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_ledger_edit_desc_input")
                )

                if (description.trim().length >= 2 && !uniqueCheck.isAvailable) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Jina hili tayari lipo; ukihifadhi litapewa utambulisho wa kipekee kiotomatiki (${uniqueCheck.autoResolvedName}).",
                                    "Title already exists; saving will auto-assign a unique handle (${uniqueCheck.autoResolvedName})."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                AutoCategoryMatchPill(
                    match = autoMatchedCategory,
                    language = language,
                    testTag = "auto_ledger_edit_auto_cat_pill"
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountText = input
                        }
                    },
                    label = { Text("${tr(language, "Kiasi", "Amount")} ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = OneUiFieldShape,
                    colors = oneUiTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_ledger_edit_amount_input")
                )

                // Payment channel picker
                Text(
                    text = tr(language, "Njia ya Malipo / Wallet", "Payment Channel / Wallet"),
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
                        FilterChip(
                            selected = FormatUtils.samePaymentMethod(method, ch),
                            onClick = { method = ch },
                            shape = CircleShape,
                            label = { Text(FormatUtils.localizedMethod(ch, language), maxLines = 1) }
                        )
                    }
                }

                // Category picker
                if (!isTransfer) {
                    Text(
                        text = tr(language, "Kundi (Category)", "Category"),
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
                        availableCategories.forEach { catName ->
                            FilterChip(
                                selected = category.equals(catName, ignoreCase = true),
                                onClick = { category = catName },
                                shape = CircleShape,
                                label = { Text(FormatUtils.localizedCategory(catName, language), maxLines = 1) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = party,
                        onValueChange = { party = it },
                        label = { Text(tr(language, "Mhusika (Hiari)", "Party (Optional)")) },
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text(tr(language, "Tarehe (YYYY-MM-DD)", "Date (YYYY-MM-DD)")) },
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(tr(language, "Maelezo ya Ziada (Hiari)", "Notes (Optional)")) },
                    maxLines = 3,
                    shape = OneUiFieldShape,
                    colors = oneUiTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = colors.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auto_ledger_edit_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            tr(language, "Futa", "Delete"),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(tr(language, "Ghairi", "Cancel"))
                        }
                        Button(
                            onClick = {
                                if (canSave) {
                                    val cleanDesc = description.trim()
                                    val resolvedDesc = if (uniqueCheck.isAvailable) cleanDesc else uniqueCheck.autoResolvedName
                                    val updated = transaction.copy(
                                        type = if (isTransfer) transaction.type else selectedType,
                                        description = resolvedDesc,
                                        amount = SystemStabilityEngine.safeMoney(parsedAmount),
                                        category = if (isTransfer) transaction.category else category.trim().ifBlank { transaction.category },
                                        method = FormatUtils.normalizePaymentMethod(method),
                                        party = party.trim(),
                                        date = SystemStabilityEngine.sanitizeIsoDate(dateText),
                                        notes = notes.trim()
                                    )
                                    onSave(updated)
                                }
                            },
                            enabled = canSave,
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("auto_ledger_edit_save_btn")
                        ) {
                            Text(
                                tr(language, "Hifadhi", "Save"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = tr(language, "Futa Rekodi?", "Delete Entry?"),
            message = tr(
                language,
                "Una uhakika unataka kufuta \"${transaction.description}\"? Rekodi itahifadhiwa kwenye Recovery Vault.",
                "Are you sure you want to delete \"${transaction.description}\"? It will be backed up in the Recovery Vault."
            ),
            confirmLabel = tr(language, "Futa", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(transaction.id)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
