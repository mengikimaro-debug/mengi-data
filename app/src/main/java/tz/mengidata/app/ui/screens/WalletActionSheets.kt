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
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.FeeChannelType
import tz.mengidata.app.data.accounting.FeeOperationType
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.TanzaniaTariffSchedule
import tz.mengidata.app.data.accounting.WalletChannelBalance
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AutoCategoryMatchPill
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
    contextText: String = "",
    compact: Boolean = false,
    category: String = ""
) {
    val channelType = NetworkFeeEngine.classifyChannel(channel)
    if (channelType == FeeChannelType.NONE) return

    val colors = LocalMengiColors.current
    val localizedChannel = FormatUtils.localizedMethod(channel, language)
    val isFeeExempt = remember(category, contextText) {
        NetworkFeeEngine.isFeeExemptPurchase(category = category, description = contextText)
    }

    if (isFeeExempt) {
        LaunchedEffect(isFeeExempt, channel, mainAmount) {
            if (feeText != "0") {
                onFeeTextChange("0")
            }
        }
        Surface(
            shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
            color = colors.subtleSurface,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("network_fee_exempt_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 8.dp else 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = tr(
                            language,
                            "Hakuna Makato (Bando / Intaneti & Simu)",
                            "No Network Fee (Internet Bundle / Phone)"
                        ),
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            language,
                            "Kununua bando la intaneti au kulipia Intaneti & Simu kwenye $localizedChannel hakuna makato yoyote.",
                            "Buying internet bundles or paying Internet & Phone via $localizedChannel has zero fees."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.size(8.dp))
                StatusPill(
                    text = tr(language, "TSh 0 · BURE", "TSh 0 · FREE"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
        return
    }

    val effectiveDefaultOp = remember(channel, defaultOperation) {
        if (FormatUtils.samePaymentMethod(channel, "Lipa Namba")) {
            FeeOperationType.PAY_LIPA_NAMBA
        } else {
            defaultOperation
        }
    }
    var userPinnedOperation by remember(channel, effectiveDefaultOp) { mutableStateOf(false) }
    var operationType by remember(channel, effectiveDefaultOp) { mutableStateOf(effectiveDefaultOp) }
    var autoEnabled by remember(channel, effectiveDefaultOp) { mutableStateOf(false) }

    val smartDetectedOp = remember(channel, contextText, effectiveDefaultOp) {
        TanzaniaTariffSchedule.detectOperationType(
            channel = channel,
            description = contextText,
            fallback = effectiveDefaultOp
        )
    }

    LaunchedEffect(smartDetectedOp, userPinnedOperation) {
        if (!userPinnedOperation && operationType != smartDetectedOp) {
            operationType = smartDetectedOp
        }
    }

    val quote = remember(channel, mainAmount, operationType, currency) {
        TanzaniaTariffSchedule.quote(
            channel = channel,
            amount = mainAmount,
            operationType = operationType,
            currency = currency
        )
    }
    val cashOutPreviewFee = remember(channel, mainAmount, currency) {
        if (mainAmount > 0.0) TanzaniaTariffSchedule.quote(channel, mainAmount, FeeOperationType.CASH_OUT, currency).totalFee else 0.0
    }
    val sendSamePreviewFee = remember(channel, mainAmount, currency) {
        if (mainAmount > 0.0) TanzaniaTariffSchedule.quote(channel, mainAmount, FeeOperationType.SEND_SAME_NETWORK, currency).totalFee else 0.0
    }
    val sendOtherPreviewFee = remember(channel, mainAmount, currency) {
        if (mainAmount > 0.0) TanzaniaTariffSchedule.quote(channel, mainAmount, FeeOperationType.SEND_OTHER_NETWORK, currency).totalFee else 0.0
    }
    val lipaNambaPreviewFee = remember(channel, mainAmount, currency) {
        if (mainAmount > 0.0) TanzaniaTariffSchedule.quote(channel, mainAmount, FeeOperationType.PAY_LIPA_NAMBA, currency).totalFee else 0.0
    }

    LaunchedEffect(autoEnabled, quote.totalFee, mainAmount, channel, operationType, currency) {
        val nextText = if (!autoEnabled) {
            "0"
        } else if (mainAmount > 0.0 && quote.totalFee > 0.0) {
            FormatUtils.formatEditableAmount(quote.totalFee, currency)
        } else {
            ""
        }
        if (feeText != nextText) {
            onFeeTextChange(nextText)
        }
    }

    val activeFee = if (autoEnabled && mainAmount > 0.0) quote.totalFee else 0.0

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
                            tr(language, "Makato Otomatiki ya Mfuko ($localizedChannel)", "Auto Wallet Bank Fee ($localizedChannel)")
                        } else {
                            tr(language, "Makato Otomatiki ya Mfuko ($localizedChannel)", "Auto Wallet Network Fee ($localizedChannel)")
                        },
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = if (autoEnabled) {
                        tr(language, "⚡ Auto TZ", "⚡ Auto TZ")
                    } else {
                        tr(language, "Bila Makato", "Fee Waived")
                    },
                    containerColor = if (autoEnabled) MaterialTheme.colorScheme.primaryContainer else colors.subtleSurface,
                    contentColor = if (autoEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Operation selector: Cash-Out vs Send (Same/Other) vs Lipa kwa Namba (distinct service)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeeOperationType.entries.forEach { op ->
                    val opFeePreview = when (op) {
                        FeeOperationType.CASH_OUT -> cashOutPreviewFee
                        FeeOperationType.SEND_SAME_NETWORK -> sendSamePreviewFee
                        FeeOperationType.SEND_OTHER_NETWORK -> sendOtherPreviewFee
                        FeeOperationType.PAY_LIPA_NAMBA -> lipaNambaPreviewFee
                    }
                    FilterChip(
                        selected = operationType == op && autoEnabled,
                        onClick = {
                            userPinnedOperation = true
                            operationType = op
                            autoEnabled = true
                        },
                        shape = CircleShape,
                        label = {
                            val labelBase = TanzaniaTariffSchedule.shortOperationLabel(op, language)
                            Text(
                                text = if (mainAmount > 0.0) {
                                    "$labelBase · ${FormatUtils.formatCompactMoney(opFeePreview, currency)}"
                                } else {
                                    labelBase
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (operationType == op && autoEnabled) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("network_fee_op_${op.name.lowercase()}")
                    )
                }
            }

            // Read-only automatic shilling breakdown card (no manual fee typing required)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (colors.isDark) 0.72f else 0.88f),
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("network_fee_auto_breakdown")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (mainAmount <= 0.0) {
                        Text(
                            text = tr(
                                language,
                                "Bila makato ya ziada (0). Kiasi utakachoweka ndicho pekee kitakachorekodiwa — au bonyeza hapa chini kuongeza makato ya $localizedChannel.",
                                "No extra fee by default (0). Only the exact amount you enter will be recorded — or tap below to include $localizedChannel fee."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (!autoEnabled) {
                        Text(
                            text = tr(
                                language,
                                "Hakuna makato ya ziada (0). Kiasi kinachokatwa $localizedChannel: ${FormatUtils.formatMoney(mainAmount, currency)} pekee.",
                                "No extra fee (0). Exact amount deducted from $localizedChannel: ${FormatUtils.formatMoney(mainAmount, currency)}."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = TanzaniaTariffSchedule.operationLabel(operationType, language),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = FormatUtils.formatMoney(activeFee, currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.expense,
                                maxLines = 1
                            )
                        }

                        if (quote.operatorFee > 0.005 || quote.governmentLevy > 0.005) {
                            val parts = buildList {
                                add("${tr(language, "Mtandao", "Operator")}: ${FormatUtils.formatMoney(quote.operatorFee, currency)}")
                                if (quote.governmentLevy > 0.005) {
                                    add("${tr(language, "Tozo Serikali", "Govt Levy")}: ${FormatUtils.formatMoney(quote.governmentLevy, currency)}")
                                } else if (channelType == FeeChannelType.MOBILE_MONEY) {
                                    add(tr(language, "Bila Tozo", "Levy-Free"))
                                }
                                if (quote.chunksCount > 1) {
                                    add(tr(language, "Miamala ${quote.chunksCount}", "${quote.chunksCount} chunks"))
                                }
                            }.joinToString(" · ")
                            Text(
                                text = parts,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(language, "Jumla Inayokatwa Mfuko ($localizedChannel)", "Total Wallet Deduction ($localizedChannel)"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = FormatUtils.formatMoney(mainAmount + activeFee, currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Toggle between Auto TZ (default ON) vs Waived (0)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !autoEnabled,
                    onClick = { autoEnabled = false },
                    shape = CircleShape,
                    label = {
                        Text(
                            text = tr(language, "Bila Makato (0)", "No Fee (0)"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (!autoEnabled) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("network_fee_zero_chip")
                )
                FilterChip(
                    selected = autoEnabled,
                    onClick = { autoEnabled = true },
                    shape = CircleShape,
                    label = {
                        Text(
                            text = if (mainAmount > 0.0) {
                                "${tr(language, "⚡ Ongeza Makato TZ", "⚡ Add TZ Fee")}: ${FormatUtils.formatMoney(quote.totalFee, currency)}"
                            } else {
                                tr(language, "⚡ Ongeza Makato TZ", "⚡ Add TZ Fee")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (autoEnabled) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("network_fee_suggest_chip")
                )
            }

            if (quote.exceedsSingleLimit && quote.maxTransactionLimit > 0L && autoEnabled) {
                Text(
                    text = tr(
                        language,
                        "Kikomo cha muamala mmoja ($localizedChannel) ni ${FormatUtils.formatMoney(quote.maxTransactionLimit.toDouble(), currency)} — makato yamehesabiwa kiotomatiki kwa miamala ${quote.chunksCount}.",
                        "Single limit for $localizedChannel is ${FormatUtils.formatMoney(quote.maxTransactionLimit.toDouble(), currency)} — fee auto-calculated across ${quote.chunksCount} transactions."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.warning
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
    categories: List<TransactionCategoryEntity> = emptyList(),
    onDismiss: () -> Unit,
    onWithdrawToDepends: (amount: Double, fromChannel: String, note: String, feeAmount: Double) -> Unit,
    onWithdrawForHouseholdBill: (amount: Double, channel: String, description: String, payee: String, existingBillId: String?, feeAmount: Double) -> Unit,
    onWithdrawGeneral: (amount: Double, channel: String, description: String, party: String, category: String, feeAmount: Double) -> Unit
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
    val nonCashChannels = remember {
        FormatUtils.paymentMethods.filter { !FormatUtils.samePaymentMethod(it, "Taslimu") }
    }
    val preferredCashOutChannel = remember(channels, nonCashChannels) {
        channels.firstOrNull { !FormatUtils.samePaymentMethod(it.channelKey, "Taslimu") && it.balance > 0.0 }?.channelKey
            ?: nonCashChannels.firstOrNull()
            ?: "M-Pesa"
    }
    var selectedChannel by remember {
        val normalizedInit = FormatUtils.normalizePaymentMethod(initialChannel)
        mutableStateOf(
            if (initialMode == WalletWithdrawMode.GENERAL && FormatUtils.samePaymentMethod(normalizedInit, "Taslimu")) {
                preferredCashOutChannel
            } else {
                normalizedInit
            }
        )
    }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var selectedHouseholdBillId by remember { mutableStateOf<String?>(null) }

    val visibleChannels = remember(modeIndex, nonCashChannels) {
        if (modeIndex == 2) nonCashChannels else FormatUtils.paymentMethods
    }

    val selectedChannelBalance = remember(channels, selectedChannel) {
        channels.firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, selectedChannel) }?.balance ?: 0.0
    }
    val cashBalance = remember(channels) {
        channels.firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, "Taslimu") }?.balance ?: 0.0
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
                    tr(language, "Direct (Cash)", "Direct (Cash)")
                ),
                selectedIndex = modeIndex,
                onSelect = { idx ->
                    modeIndex = idx
                    if (idx != 1) selectedHouseholdBillId = null
                    if (idx == 2 && FormatUtils.samePaymentMethod(selectedChannel, "Taslimu")) {
                        selectedChannel = preferredCashOutChannel
                    }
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
                                "Kutoa Direct kunahamisha pesa kutoka ${FormatUtils.localizedMethod(selectedChannel, language)} kuja pesa Cash (Taslimu — Salio sasa: ${FormatUtils.formatMoney(cashBalance, currency)}). SI matumizi wala manunuzi; ni makato ya Wakala/ATM pekee yatakayorekodiwa kama gharama.",
                                "Direct withdrawal cashes out from ${FormatUtils.localizedMethod(selectedChannel, language)} into physical Cash (Taslimu — Current: ${FormatUtils.formatMoney(cashBalance, currency)}). NOT counted as spending or a purchase; only the agent/ATM fee applies."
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
                    text = if (modeIndex == 2) {
                        tr(language, "Toa Cash Kutoka", "Cash Out From")
                    } else {
                        tr(language, "Toa Kutoka Wallet", "Withdraw From Wallet")
                    },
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
                visibleChannels.forEach { ch ->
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
                language = language,
                defaultOperation = when {
                    modeIndex == 2 -> FeeOperationType.CASH_OUT
                    FormatUtils.samePaymentMethod(selectedChannel, "Lipa Namba") -> FeeOperationType.PAY_LIPA_NAMBA
                    modeIndex == 1 -> FeeOperationType.SEND_SAME_NETWORK
                    else -> FeeOperationType.CASH_OUT
                },
                contextText = if (modeIndex == 2) "kutoa pesa wakala cash out" else "$description $party"
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = {
                    Text(
                        when (modeIndex) {
                            0 -> tr(language, "Maelezo (Mf. Pesa ya wiki / Binafsi)", "Note (e.g. Weekly personal cash)")
                            1 -> tr(language, "Jina la Bili ya Nyumbani (Mf. Umeme, Chakula)", "Household Bill Title (e.g. Electricity, Groceries)")
                            else -> tr(language, "Maelezo (Hiari · Mf. Wakala Kariakoo / ATM)", "Note (Optional · e.g. Agent / ATM)")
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

            if (modeIndex == 1) {
                OutlinedTextField(
                    value = party,
                    onValueChange = { party = it },
                    label = {
                        Text(tr(language, "Mpokeaji / Mhusika (Hiari)", "Recipient / Payee (Optional)"))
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
            val canConfirmCashOut = parsedAmount > 0.0 && (modeIndex != 2 || !FormatUtils.samePaymentMethod(selectedChannel, "Taslimu"))
            Button(
                onClick = {
                    if (canConfirmCashOut) {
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
                            else -> onWithdrawGeneral(
                                parsedAmount,
                                selectedChannel,
                                description,
                                "",
                                "Kutoa Pesa Taslimu",
                                parsedFee
                            )
                        }
                    }
                },
                enabled = canConfirmCashOut,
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
                        else -> tr(language, "Toa Pesa Cash (Taslimu)", "Withdraw to Cash")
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
    categories: List<TransactionCategoryEntity> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, description: String, category: String, party: String) -> Unit
) {
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableExpenseCategories = remember(categories) {
        (categories.filter { !it.isIncome } + CategoryAnalyticsEngine.defaultCategories().filter { !it.isIncome })
            .distinctBy { it.name.lowercase() }
    }
    val quickCategories = remember(availableExpenseCategories) {
        val base = listOf("Chakula", "Usafiri", "Mtandao & simu", "Mafuta & usafiri", "Mavazi & saluni", "Afya & bima", "Matumizi mengine")
        (base + availableExpenseCategories.map { it.name }).distinct()
    }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(quickCategories.first()) }
    var party by remember { mutableStateOf("") }

    val autoMatchedCategory = remember(description, availableExpenseCategories) {
        if (description.isNotBlank()) {
            CategoryAnalyticsEngine.autoMatchCategoryForText(
                inputText = description,
                categories = availableExpenseCategories,
                preferredType = "expense"
            )
        } else {
            null
        }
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
                onValueChange = { newVal ->
                    description = newVal
                    if (newVal.isNotBlank()) {
                        CategoryAnalyticsEngine.autoMatchCategoryForText(
                            inputText = newVal,
                            categories = availableExpenseCategories,
                            preferredType = "expense"
                        )?.let { matched ->
                            selectedCategory = matched.category.name
                        }
                    }
                },
                label = { Text(tr(language, "Maelezo ya Matumizi Binafsi", "Personal Expense Description")) },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("depends_spend_desc_input")
            )

            AutoCategoryMatchPill(
                match = autoMatchedCategory,
                language = language,
                testTag = "depends_spend_auto_cat_pill"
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
                        selected = selectedCategory.equals(cat, ignoreCase = true),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletReconcileBalanceSheet(
    initialChannel: String,
    channels: List<WalletChannelBalance>,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (channel: String, actualBalance: Double, note: String) -> Unit
) {
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedChannel by remember { mutableStateOf(FormatUtils.normalizePaymentMethod(initialChannel)) }
    val selectedChannelInfo = remember(channels, selectedChannel) {
        channels.firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, selectedChannel) }
    }
    val currentComputedBalance = selectedChannelInfo?.balance ?: 0.0
    var actualBalanceText by remember(selectedChannel) {
        mutableStateOf(
            if (currentComputedBalance > 0.0) {
                FormatUtils.formatEditableAmount(currentComputedBalance, currency)
            } else {
                ""
            }
        )
    }
    var note by remember { mutableStateOf("") }

    val parsedActual = actualBalanceText.trim().toDoubleOrNull()
    val hasValidInput = parsedActual != null && parsedActual >= 0.0
    val delta = if (hasValidInput) parsedActual!! - currentComputedBalance else 0.0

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
                text = tr(language, "Weka Salio Halisi la Akaunti", "Set Actual Account Balance"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = tr(
                    language,
                    "Kama ulishatoa pesa awali kwenye M-Pesa, Tigo Pesa au akaunti nyingine, weka kiasi halisi kilichopo sasa. Historia ya pesa zilizopita itabaki salama.",
                    "If you already withdrew money earlier from M-Pesa, Tigo Pesa, or another account, enter the exact amount currently in it. All pass-through history stays preserved."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = tr(language, "Chagua Akaunti ya Wallet", "Select Wallet Account"),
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
                        label = { Text(FormatUtils.localizedMethod(ch, language), maxLines = 1) },
                        modifier = Modifier.testTag("wallet_reconcile_ch_${ch.lowercase().replace(" ", "_")}")
                    )
                }
            }

            // Current system balance & historical pass-through overview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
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
                        Text(
                            text = tr(language, "Salio la Mfumo Sasa", "Current Ledger Balance"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatMoney(currentComputedBalance, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (selectedChannelInfo != null && (selectedChannelInfo.totalIn > 0.005 || selectedChannelInfo.totalOut > 0.005)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(language, "Zilizopita kwenye akaunti hii", "Passed through this account"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "+${FormatUtils.formatCompactMoney(selectedChannelInfo.totalIn, currency)} / -${FormatUtils.formatCompactMoney(selectedChannelInfo.totalOut, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = actualBalanceText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        actualBalanceText = input
                    }
                },
                label = {
                    Text(
                        tr(
                            language,
                            "Salio Halisi Lililopo Sasa ($currency)",
                            "Actual Balance Right Now ($currency)"
                        )
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_reconcile_amount_input")
            )

            // Quick "0 (Tupu)" preset chip for emptied accounts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = actualBalanceText == "0",
                    onClick = { actualBalanceText = "0" },
                    shape = CircleShape,
                    label = {
                        Text(
                            tr(language, "TSh 0 (Nimetoa Zote)", "0 (All Withdrawn)"),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("wallet_reconcile_zero_chip")
                )
            }

            // Live reconciliation delta preview
            if (hasValidInput && kotlin.math.abs(delta) > 0.005) {
                val isDecrease = delta < 0.0
                val deltaLabel = if (isDecrease) {
                    tr(
                        language,
                        "Pesa zilizotolewa awali: -${FormatUtils.formatMoney(-delta, currency)}",
                        "Previously withdrawn: -${FormatUtils.formatMoney(-delta, currency)}"
                    )
                } else {
                    tr(
                        language,
                        "Ongezeko la salio lililopo: +${FormatUtils.formatMoney(delta, currency)}",
                        "Opening/balance addition: +${FormatUtils.formatMoney(delta, currency)}"
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDecrease) colors.expenseSoft else colors.incomeSoft,
                    border = BorderStroke(
                        1.dp,
                        (if (isDecrease) colors.expense else colors.income).copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = deltaLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDecrease) colors.expense else colors.income
                        )
                        Text(
                            text = tr(
                                language,
                                "Baada ya kuhifadhi, salio la ${FormatUtils.localizedMethod(selectedChannel, language)} litakuwa ${FormatUtils.formatMoney(parsedActual!!, currency)} kamili.",
                                "After saving, ${FormatUtils.localizedMethod(selectedChannel, language)} balance will be exactly ${FormatUtils.formatMoney(parsedActual!!, currency)}."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = {
                    Text(
                        tr(
                            language,
                            "Sababu / Maelezo (Hiari · Mf. Nilishatoa awali)",
                            "Note (Optional · e.g. Previously withdrawn)"
                        )
                    )
                },
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (hasValidInput) {
                        onConfirm(selectedChannel, parsedActual!!, note)
                    }
                },
                enabled = hasValidInput,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("wallet_reconcile_confirm_btn")
            ) {
                Text(
                    text = tr(language, "Hifadhi Salio Halisi", "Save Actual Balance"),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
