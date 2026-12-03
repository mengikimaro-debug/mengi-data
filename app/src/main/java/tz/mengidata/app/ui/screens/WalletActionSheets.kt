package tz.mengidata.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.data.accounting.FeeChannelType
import tz.mengidata.app.data.accounting.FeeOperationType
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.TanzaniaTariffSchedule
import tz.mengidata.app.data.accounting.WalletChannelBalance
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors

enum class WalletWithdrawMode {
    DEPENDS_PERSONAL,
    HOUSEHOLD_BILL,
    GENERAL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDepositSheet(
    initialChannel: String,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, channel: String, description: String, party: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf("") }
    var selectedChannel by remember { mutableStateOf(FormatUtils.normalizePaymentMethod(initialChannel)) }
    var description by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }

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
                text = tr(language, "Weka Pesa Kwenye Wallet", "Add Money to Wallet"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = tr(language, "Chagua Wallet", "Select Wallet"),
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
                label = { Text("${tr(language, "Kiasi", "Amount")} ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_action_amount_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(tr(language, "Maelezo", "Description")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_action_desc_input")
            )

            OutlinedTextField(
                value = party,
                onValueChange = { party = it },
                label = { Text(tr(language, "Mhusika (Hiari)", "Party (Optional)")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (parsedAmount > 0.0) {
                        onConfirm(parsedAmount, selectedChannel, description, party)
                    }
                },
                enabled = parsedAmount > 0.0,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("wallet_action_confirm_btn")
            ) {
                Text(
                    text = tr(language, "Weka Kwenye Wallet", "Add to Wallet"),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun NetworkBankFeeInputSection(
    channel: String,
    mainAmount: Double,
    feeText: String,
    onFeeTextChange: (String) -> Unit,
    currency: String,
    language: AppLanguage,
    defaultOperation: FeeOperationType = FeeOperationType.CASH_OUT,
    compact: Boolean = false
) {
    val channelType = NetworkFeeEngine.classifyChannel(channel)
    if (channelType == FeeChannelType.NONE) return

    val colors = LocalMengiColors.current
    val localizedChannel = FormatUtils.localizedMethod(channel, language)
    var operationType by remember(defaultOperation) { mutableStateOf(defaultOperation) }
    var autoMode by remember(channel, defaultOperation) { mutableStateOf(true) }

    val quote = remember(channel, mainAmount, operationType, currency) {
        TanzaniaTariffSchedule.quote(
            channel = channel,
            amount = mainAmount,
            operationType = operationType,
            currency = currency
        )
    }

    LaunchedEffect(autoMode, quote.totalFee, mainAmount, channel, operationType, currency) {
        if (autoMode) {
            val autoText = if (mainAmount > 0.0 && quote.totalFee > 0.0) {
                FormatUtils.formatEditableAmount(quote.totalFee, currency)
            } else {
                ""
            }
            if (feeText != autoText) {
                onFeeTextChange(autoText)
            }
        }
    }

    val parsedFee = (feeText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    Surface(
        shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
        color = colors.expenseSoft.copy(alpha = if (colors.isDark) 0.36f else 0.52f),
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("network_fee_input_section")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 8.dp else 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (channelType == FeeChannelType.BANK) {
                            Icons.Rounded.AccountBalance
                        } else {
                            Icons.Rounded.PhoneAndroid
                        },
                        contentDescription = null,
                        tint = colors.expense,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                    )
                    Text(
                        text = if (channelType == FeeChannelType.BANK) {
                            tr(language, "Makato ya Benki ($localizedChannel)", "Bank Fee ($localizedChannel)")
                        } else {
                            tr(language, "Makato ya Mtandao ($localizedChannel)", "Network Fee ($localizedChannel)")
                        },
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = if (autoMode) {
                        tr(language, "Auto TZ", "Auto TZ")
                    } else {
                        tr(language, "Haririwa", "Custom")
                    },
                    containerColor = if (autoMode) MaterialTheme.colorScheme.primaryContainer else colors.expenseSoft,
                    contentColor = if (autoMode) MaterialTheme.colorScheme.primary else colors.expense
                )
            }

            // Operation selector: Cash-Out (Agent/ATM) vs Same Network vs Other Network/Bank
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeeOperationType.entries.forEach { op ->
                    FilterChip(
                        selected = operationType == op,
                        onClick = {
                            operationType = op
                            autoMode = true
                        },
                        shape = CircleShape,
                        label = {
                            Text(
                                text = TanzaniaTariffSchedule.shortOperationLabel(op, language),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (operationType == op) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("network_fee_op_${op.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = feeText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        autoMode = false
                        onFeeTextChange(input)
                    }
                },
                label = {
                    Text(
                        text = tr(language, "Makato Automatic ($currency)", "Automatic Fee ($currency)"),
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                placeholder = {
                    Text(
                        text = if (quote.totalFee > 0.0) {
                            FormatUtils.formatEditableAmount(quote.totalFee, currency)
                        } else {
                            "0"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("network_fee_amount_input")
            )

            // Quick Auto vs Zero chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = autoMode,
                    onClick = {
                        autoMode = true
                        val autoText = if (mainAmount > 0.0 && quote.totalFee > 0.0) {
                            FormatUtils.formatEditableAmount(quote.totalFee, currency)
                        } else {
                            ""
                        }
                        onFeeTextChange(autoText)
                    },
                    shape = CircleShape,
                    label = {
                        Text(
                            text = if (mainAmount > 0.0) {
                                "${tr(language, "Auto", "Auto")}: ${FormatUtils.formatCompactMoney(quote.totalFee, currency)}"
                            } else {
                                tr(language, "Auto (Viwango vya TZ)", "Auto (TZ Tariffs)")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("network_fee_suggest_chip")
                )
                FilterChip(
                    selected = !autoMode && parsedFee <= 0.0,
                    onClick = {
                        autoMode = false
                        onFeeTextChange("")
                    },
                    shape = CircleShape,
                    label = {
                        Text(
                            text = tr(language, "Hakuna (0)", "None (0)"),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                )
            }

            // Official operator fee + Government Levy breakdown
            if (mainAmount > 0.0 && autoMode && quote.totalFee > 0.0) {
                val breakdownText = if (quote.governmentLevy > 0.005) {
                    tr(
                        language,
                        "Ada ya $localizedChannel: ${FormatUtils.formatMoney(quote.operatorFee, currency)} + Tozo ya Serikali: ${FormatUtils.formatMoney(quote.governmentLevy, currency)}",
                        "$localizedChannel Fee: ${FormatUtils.formatMoney(quote.operatorFee, currency)} + Govt Levy: ${FormatUtils.formatMoney(quote.governmentLevy, currency)}"
                    )
                } else if (quote.matchedTier != null) {
                    tr(
                        language,
                        "Daraja: ${FormatUtils.formatCompactMoney(quote.matchedTier.minAmount.toDouble(), currency)} – ${FormatUtils.formatCompactMoney(quote.matchedTier.maxAmount.toDouble(), currency)}",
                        "Tier: ${FormatUtils.formatCompactMoney(quote.matchedTier.minAmount.toDouble(), currency)} – ${FormatUtils.formatCompactMoney(quote.matchedTier.maxAmount.toDouble(), currency)}"
                    )
                } else {
                    ""
                }
                if (breakdownText.isNotBlank()) {
                    Text(
                        text = breakdownText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (quote.exceedsSingleLimit && quote.maxTransactionLimit > 0L) {
                Text(
                    text = tr(
                        language,
                        "Angalizo: Kikomo cha muamala mmoja ($localizedChannel) ni ${FormatUtils.formatMoney(quote.maxTransactionLimit.toDouble(), currency)}.",
                        "Note: Single transaction limit for $localizedChannel is ${FormatUtils.formatMoney(quote.maxTransactionLimit.toDouble(), currency)}."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.warning
                )
            }

            if (parsedFee > 0.0) {
                Text(
                    text = if (mainAmount > 0.0) {
                        tr(
                            language,
                            "Jumla inayokatwa $localizedChannel: ${FormatUtils.formatMoney(mainAmount + parsedFee, currency)} (Makato: ${FormatUtils.formatMoney(parsedFee, currency)})",
                            "Total deducted from $localizedChannel: ${FormatUtils.formatMoney(mainAmount + parsedFee, currency)} (Fee: ${FormatUtils.formatMoney(parsedFee, currency)})"
                        )
                    } else {
                        tr(
                            language,
                            "Makato yatarekodiwa kiotomatiki kwenye Makato ya Mitandao & Benki.",
                            "Fee will be logged automatically under Network & Bank Fees."
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.expense
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletWithdrawSheet(
    initialMode: WalletWithdrawMode,
    initialChannel: String,
    channels: List<WalletChannelBalance>,
    unpaidHouseholdBills: List<BillEntity>,
    dependsBalance: Double,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onWithdrawToDepends: (amount: Double, fromChannel: String, note: String, feeAmount: Double) -> Unit,
    onWithdrawForHouseholdBill: (amount: Double, channel: String, description: String, payee: String, existingBillId: String?, feeAmount: Double) -> Unit,
    onWithdrawGeneral: (amount: Double, channel: String, description: String, party: String, feeAmount: Double) -> Unit
) {
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var modeIndex by remember {
        mutableIntStateOf(
            when (initialMode) {
                WalletWithdrawMode.DEPENDS_PERSONAL -> 0
                WalletWithdrawMode.HOUSEHOLD_BILL -> 1
                WalletWithdrawMode.GENERAL -> 2
            }
        )
    }
    var selectedChannel by remember { mutableStateOf(FormatUtils.normalizePaymentMethod(initialChannel)) }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var selectedHouseholdBillId by remember { mutableStateOf<String?>(null) }

    val selectedChannelBalance = remember(channels, selectedChannel) {
        channels.firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, selectedChannel) }?.balance ?: 0.0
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
                text = tr(language, "Toa Pesa Kwenye Wallet", "Withdraw from Wallet"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OneUiSegmentedTabs(
                options = listOf(
                    tr(language, "Depends", "Depends"),
                    tr(language, "Household Bill", "Household Bill"),
                    tr(language, "Kawaida", "Direct")
                ),
                selectedIndex = modeIndex,
                onSelect = { idx ->
                    modeIndex = idx
                    if (idx != 1) selectedHouseholdBillId = null
                },
                testTags = listOf(
                    "wallet_withdraw_mode_depends",
                    "wallet_withdraw_mode_household",
                    "wallet_withdraw_mode_general"
                )
            )

            // Context info banner for selected withdrawal destination
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (modeIndex) {
                            0 -> Icons.Rounded.PersonOutline
                            1 -> Icons.Rounded.Home
                            else -> Icons.Rounded.AccountBalanceWallet
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when (modeIndex) {
                            0 -> tr(
                                language,
                                "Pesa inatoka Wallet na kuwekwa kwenye Depends kusubiri matumizi binafsi (Salio sasa: ${FormatUtils.formatMoney(dependsBalance, currency)}). Matumizi binafsi yatakatwa kwenye Depends na siyo Wallet.",
                                "Moves cash from Wallet into Depends awaiting personal spending (Current: ${FormatUtils.formatMoney(dependsBalance, currency)}). Personal expenses will deduct from Depends instead of Wallet."
                            )
                            1 -> tr(
                                language,
                                "Pesa inatoka Wallet moja kwa moja kwenda Bili ya Nyumbani (Household Bill) na kusawazishwa kiotomatiki kwenye Bili, Miamala na Dashibodi.",
                                "Deducts from Wallet directly into Household Bills and syncs automatically with Bills, Transactions, and Dashboard."
                            )
                            else -> tr(
                                language,
                                "Inakata pesa moja kwa moja kwenye njia ya Wallet uliyochagua.",
                                "Deducts directly from your selected Wallet account."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "Toa Kutoka Wallet", "Withdraw From Wallet"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${tr(language, "Salio", "Bal")}: ${FormatUtils.formatMoney(selectedChannelBalance, currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormatUtils.paymentMethods.forEach { ch ->
                    FilterChip(
                        selected = FormatUtils.samePaymentMethod(selectedChannel, ch),
                        onClick = {
                            selectedChannel = ch
                            if (!NetworkFeeEngine.hasFeeByDefault(ch)) {
                                feeText = ""
                            }
                        },
                        shape = CircleShape,
                        label = { Text(FormatUtils.localizedMethod(ch, language), maxLines = 1) }
                    )
                }
            }

            // Quick-pick unpaid Household Bills when Household Bill mode is selected
            if (modeIndex == 1 && unpaidHouseholdBills.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr(language, "Chagua Bili ya Nyumbani Inayosubiri (Hiari)", "Pick Pending Household Bill (Optional)"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        unpaidHouseholdBills.forEach { bill ->
                            val isPicked = selectedHouseholdBillId == bill.id
                            FilterChip(
                                selected = isPicked,
                                onClick = {
                                    if (isPicked) {
                                        selectedHouseholdBillId = null
                                    } else {
                                        selectedHouseholdBillId = bill.id
                                        amountText = FormatUtils.formatEditableAmount(bill.amount, currency)
                                        description = bill.name
                                        party = bill.payee
                                    }
                                },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = "${bill.name} · ${FormatUtils.formatCompactMoney(bill.amount, currency)}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }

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
                    .testTag("wallet_withdraw_amount_input")
            )

            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            NetworkBankFeeInputSection(
                channel = selectedChannel,
                mainAmount = parsedAmount,
                feeText = feeText,
                onFeeTextChange = { feeText = it },
                currency = currency,
                language = language
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = {
                    Text(
                        when (modeIndex) {
                            0 -> tr(language, "Maelezo (Mf. Pesa ya wiki / Binafsi)", "Note (e.g. Weekly personal cash)")
                            1 -> tr(language, "Jina la Bili ya Nyumbani (Mf. Umeme, Chakula)", "Household Bill Title (e.g. Electricity, Groceries)")
                            else -> tr(language, "Maelezo", "Description")
                        }
                    )
                },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_withdraw_desc_input")
            )

            if (modeIndex != 0) {
                OutlinedTextField(
                    value = party,
                    onValueChange = { party = it },
                    label = {
                        Text(
                            if (modeIndex == 1) {
                                tr(language, "Mpokeaji / Mhusika (Hiari)", "Recipient / Payee (Optional)")
                            } else {
                                tr(language, "Mhusika (Hiari)", "Party (Optional)")
                            }
                        )
                    },
                    singleLine = true,
                    shape = OneUiFieldShape,
                    colors = oneUiTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val parsedFee = if (NetworkFeeEngine.hasFeeByDefault(selectedChannel)) {
                (feeText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            } else {
                0.0
            }
            Button(
                onClick = {
                    if (parsedAmount > 0.0) {
                        when (modeIndex) {
                            0 -> onWithdrawToDepends(parsedAmount, selectedChannel, description, parsedFee)
                            1 -> onWithdrawForHouseholdBill(
                                parsedAmount,
                                selectedChannel,
                                description,
                                party,
                                selectedHouseholdBillId,
                                parsedFee
                            )
                            else -> onWithdrawGeneral(parsedAmount, selectedChannel, description, party, parsedFee)
                        }
                    }
                },
                enabled = parsedAmount > 0.0,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("wallet_withdraw_confirm_btn")
            ) {
                Text(
                    text = when (modeIndex) {
                        0 -> tr(language, "Weka Kwenye Depends", "Move to Depends")
                        1 -> tr(language, "Lipa Bili ya Nyumbani", "Pay Household Bill")
                        else -> tr(language, "Toa Kwenye Wallet", "Withdraw from Wallet")
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendFromDependsSheet(
    dependsBalance: Double,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, description: String, category: String, party: String) -> Unit
) {
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val quickCategories = remember {
        listOf("Chakula", "Usafiri", "Mtandao & simu", "Mafuta & usafiri", "Mavazi & saluni", "Afya & bima", "Matumizi mengine")
    }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(quickCategories.first()) }
    var party by remember { mutableStateOf("") }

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
                text = tr(language, "Tumia Pesa za Depends", "Spend from Depends"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${tr(language, "Salio la Depends", "Depends Balance")}: ${FormatUtils.formatMoney(dependsBalance, currency)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            language,
                            "Matumizi haya yanakatwa kwenye Depends pekee — Wallet yako haitakatwa.",
                            "This personal expense deducts from Depends only — your Wallet will not be touched."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                label = { Text("${tr(language, "Kiasi", "Amount")} ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("depends_spend_amount_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(tr(language, "Maelezo ya Matumizi Binafsi", "Personal Expense Description")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("depends_spend_desc_input")
            )

            Text(
                text = tr(language, "Kundi la Matumizi", "Expense Category"),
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
                quickCategories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        shape = CircleShape,
                        label = { Text(FormatUtils.localizedCategory(cat, language), maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = party,
                onValueChange = { party = it },
                label = { Text(tr(language, "Mhusika (Hiari)", "Party (Optional)")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (parsedAmount > 0.0) {
                        onConfirm(parsedAmount, description, selectedCategory, party)
                    }
                },
                enabled = parsedAmount > 0.0,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("depends_spend_confirm_btn")
            ) {
                Text(
                    text = tr(language, "Kata Kwenye Depends", "Deduct from Depends"),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReturnDependsToWalletSheet(
    dependsBalance: Double,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, toChannel: String, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var toChannel by remember { mutableStateOf("M-Pesa") }
    var amountText by remember {
        mutableStateOf(if (dependsBalance > 0.0) FormatUtils.formatEditableAmount(dependsBalance, currency) else "")
    }
    var note by remember { mutableStateOf("") }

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
                text = tr(language, "Rudisha Depends Kwenye Wallet", "Return Depends to Wallet"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = tr(language, "Chagua Wallet ya Kupokea", "Select Destination Wallet"),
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
                        selected = FormatUtils.samePaymentMethod(toChannel, ch),
                        onClick = { toChannel = ch },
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
                label = { Text("${tr(language, "Kiasi", "Amount")} ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("depends_return_amount_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(tr(language, "Maelezo (Hiari)", "Note (Optional)")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (parsedAmount > 0.0) {
                        onConfirm(parsedAmount, toChannel, note)
                    }
                },
                enabled = parsedAmount > 0.0,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("depends_return_confirm_btn")
            ) {
                Text(
                    text = tr(language, "Rudisha Kwenye Wallet", "Return to Wallet"),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletTransferSheet(
    initialFrom: String,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (fromChannel: String, toChannel: String, amount: Double, note: String, feeAmount: Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val startFrom = FormatUtils.normalizePaymentMethod(initialFrom)
    val startTo = if (FormatUtils.samePaymentMethod(startFrom, "Taslimu")) "M-Pesa" else "Taslimu"
    var fromChannel by remember { mutableStateOf(startFrom) }
    var toChannel by remember { mutableStateOf(startTo) }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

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
                text = tr(language, "Hamisha Kati ya Wallet", "Transfer Between Wallets"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = tr(language, "Kutoka", "From"),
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
                        selected = FormatUtils.samePaymentMethod(fromChannel, ch),
                        onClick = {
                            fromChannel = ch
                            if (!NetworkFeeEngine.hasFeeByDefault(ch)) {
                                feeText = ""
                            }
                        },
                        shape = CircleShape,
                        label = { Text(FormatUtils.localizedMethod(ch, language), maxLines = 1) }
                    )
                }
            }

            Text(
                text = tr(language, "Kwenda", "To"),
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
                        selected = FormatUtils.samePaymentMethod(toChannel, ch),
                        onClick = { toChannel = ch },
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
                label = { Text("${tr(language, "Kiasi", "Amount")} ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_transfer_amount_input")
            )

            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            val transferOp = remember(fromChannel, toChannel) {
                TanzaniaTariffSchedule.defaultOperationForTransfer(fromChannel, toChannel)
            }
            NetworkBankFeeInputSection(
                channel = fromChannel,
                mainAmount = parsedAmount,
                feeText = feeText,
                onFeeTextChange = { feeText = it },
                currency = currency,
                language = language,
                defaultOperation = transferOp
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(tr(language, "Maelezo (Hiari)", "Note (Optional)")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            val parsedFee = if (NetworkFeeEngine.hasFeeByDefault(fromChannel)) {
                (feeText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            } else {
                0.0
            }
            val differentChannels = !FormatUtils.samePaymentMethod(fromChannel, toChannel)
            Button(
                onClick = {
                    if (parsedAmount > 0.0 && differentChannels) {
                        onConfirm(fromChannel, toChannel, parsedAmount, note, parsedFee)
                    }
                },
                enabled = parsedAmount > 0.0 && differentChannels,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("wallet_transfer_confirm_btn")
            ) {
                Text(
                    text = tr(language, "Hamisha Pesa", "Transfer Now"),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
