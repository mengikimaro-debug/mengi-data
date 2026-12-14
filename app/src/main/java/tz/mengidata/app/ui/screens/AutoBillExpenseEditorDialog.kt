package tz.mengidata.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.BillCategoryTab
import tz.mengidata.app.data.accounting.BillLedgerEntry
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.CompactCategoryPickerField
import tz.mengidata.app.ui.components.OneUiDialogShape
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.ReUiButtonShape
import tz.mengidata.app.ui.components.RecognizedNameSuggestionsBar
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors

/**
 * Direct editor for auto-synced ledger expenses displayed on the Bills screen.
 * Strictly honors the user's explicit Personal vs Household Bill selection and never
 * forces a Personal expense back into Household Bill.
 */
@Composable
internal fun AutoBillExpenseEditorDialog(
    entry: BillLedgerEntry.AutoExpense,
    categories: List<TransactionCategoryEntity>,
    knownParties: List<PartySummary>,
    currency: String,
    language: AppLanguage,
    onOpenCategoryManager: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onRequestDelete: (String) -> Unit,
    onSave: (updatedTxn: TransactionEntity, targetTab: BillCategoryTab) -> Unit
) {
    val txn = entry.txn
    val colors = LocalMengiColors.current
    val keyId = "auto_bill_edit_${txn.id}"

    var isHousehold by rememberSaveable(keyId) {
        mutableStateOf(entry.tab == BillCategoryTab.HOUSEHOLD)
    }
    var description by rememberSaveable(keyId) { mutableStateOf(txn.description) }
    var amountText by rememberSaveable(keyId, currency) {
        mutableStateOf(
            if (txn.amount > 0.0) FormatUtils.formatEditableAmount(txn.amount, currency) else ""
        )
    }
    var date by rememberSaveable(keyId) { mutableStateOf(txn.date.ifBlank { entry.dayIso }) }
    var party by rememberSaveable(keyId) { mutableStateOf(txn.party) }
    var category by rememberSaveable(keyId) {
        mutableStateOf(
            if (entry.tab == BillCategoryTab.PERSONAL && (
                    txn.category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                        txn.category.equals("Bili ya Nyumbani", ignoreCase = true)
                    )
            ) {
                FormatUtils.personalBillCategories.first()
            } else {
                txn.category.ifBlank {
                    if (entry.tab == BillCategoryTab.HOUSEHOLD) {
                        AutoAccountingEngine.HOUSEHOLD_CATEGORY
                    } else {
                        FormatUtils.personalBillCategories.first()
                    }
                }
            }
        )
    }
    var method by rememberSaveable(keyId) {
        mutableStateOf(FormatUtils.normalizePaymentMethod(txn.method.ifBlank { "Taslimu" }))
    }
    var notes by rememberSaveable(keyId) { mutableStateOf(txn.notes) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val availableCats = remember(categories, isHousehold) {
        buildAllBillCategories(
            categories = categories,
            prioritizeHousehold = isHousehold
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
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
                .widthIn(max = 355.dp)
                .heightIn(max = 510.dp)
                .testTag("auto_bill_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Hariri Bili (Auto)", "Edit Auto Bill"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                language,
                                "Badilisha kundi, kiasi au hamisha kati ya Binafsi na Nyumbani",
                                "Update details or move between Personal and Household"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onRequestDelete(txn.id) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("delete_auto_bill_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = tr(language, "Futa", "Delete"),
                            tint = colors.expense,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_auto_bill_editor_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BillScopeSegmentedSwitcher(
                        isHouseholdSelected = isHousehold,
                        householdCount = null,
                        personalCount = null,
                        householdFirst = false,
                        language = language,
                        onSelectHousehold = {
                            isHousehold = true
                            if (category.isBlank()) {
                                category = AutoAccountingEngine.HOUSEHOLD_CATEGORY
                            }
                        },
                        onSelectPersonal = {
                            isHousehold = false
                            if (category.isBlank() ||
                                category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                                category.equals("Bili ya Nyumbani", ignoreCase = true)
                            ) {
                                category = FormatUtils.personalBillCategories.first()
                            }
                        },
                        householdTestTag = "auto_bill_type_household",
                        personalTestTag = "auto_bill_type_personal"
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it; errorText = null },
                        label = { Text(tr(language, "Jina / Maelezo *", "Name / Description *"), style = MaterialTheme.typography.labelSmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auto_bill_description_input")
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
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("auto_bill_amount_input")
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

                    if (!isHousehold) {
                        CompactCategoryPickerField(
                            label = tr(language, "Kundi la Bili Binafsi (${availableCats.size})", "Personal Bill Category (${availableCats.size})"),
                            categories = availableCats,
                            selectedCategoryName = category,
                            language = language,
                            onSelectCategory = { picked -> category = picked },
                            onOpenCategoryManager = onOpenCategoryManager,
                            newCategoryButtonTestTag = "auto_bill_new_cat_chip",
                            popGridButtonTestTag = "auto_bill_cat_pop_btn"
                        )
                    }

                    OutlinedTextField(
                        value = party,
                        onValueChange = { party = it },
                        label = { Text(tr(language, "Mpokeaji (hiari)", "Payee / Recipient (optional)"), style = MaterialTheme.typography.labelSmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auto_bill_party_input")
                    )

                    RecognizedNameSuggestionsBar(
                        query = party,
                        knownParties = knownParties,
                        language = language,
                        onSelectParty = { selected ->
                            // Respect the user's explicit Personal/Household choice — never auto-flip scope
                            party = selected.name
                        }
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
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
                        Text(
                            text = errorText!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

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
                            .testTag("cancel_auto_bill_btn")
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            val cleanDesc = description.trim()
                            if (cleanDesc.isBlank() || amt <= 0.0) {
                                errorText = tr(
                                    language,
                                    "Jaza maelezo na kiasi sahihi.",
                                    "Enter a description and valid amount."
                                )
                                return@Button
                            }
                            val resolvedSource = if (isHousehold) {
                                AutoAccountingEngine.HOUSEHOLD_SOURCE
                            } else {
                                AutoAccountingEngine.PERSONAL_EXPENSE_SOURCE
                            }
                            val resolvedCategory = if (isHousehold) {
                                AutoAccountingEngine.HOUSEHOLD_CATEGORY
                            } else {
                                if (category.isBlank() ||
                                    category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                                    category.equals("Bili ya Nyumbani", ignoreCase = true)
                                ) {
                                    FormatUtils.personalBillCategories.first()
                                } else {
                                    category
                                }
                            }
                            val targetTab = if (isHousehold) BillCategoryTab.HOUSEHOLD else BillCategoryTab.PERSONAL
                            onSave(
                                txn.copy(
                                    description = cleanDesc,
                                    amount = amt,
                                    date = date.ifBlank { entry.dayIso },
                                    party = party.trim(),
                                    category = resolvedCategory,
                                    method = method,
                                    notes = notes.trim(),
                                    source = resolvedSource
                                ),
                                targetTab
                            )
                        },
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(42.dp)
                            .testTag("save_auto_bill_btn")
                    ) {
                        Text(tr(language, "Hifadhi Mabadiliko", "Save Changes"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
