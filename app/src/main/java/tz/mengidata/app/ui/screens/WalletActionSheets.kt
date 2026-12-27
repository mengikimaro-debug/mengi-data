package tz.mengidata.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.FeeChannelType
import tz.mengidata.app.data.accounting.FeeOperationType
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.TanzaniaTariffSchedule
import tz.mengidata.app.data.accounting.WalletChannelBalance
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AutoCategoryMatchPill
import tz.mengidata.app.ui.components.OneUiDialogShape
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiSegmentedTabs
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.PaymentBrandBadge
import tz.mengidata.app.ui.components.ReUiButtonShape
import tz.mengidata.app.ui.components.ReUiSheetDragHandle
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors

enum class WalletWithdrawMode {
    DIRECT_OUT,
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
                        shape = ReUiButtonShape,
                        leadingIcon = { PaymentBrandBadge(channelKey = ch, size = 20.dp) },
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
                shape = ReUiButtonShape,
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
    category: String = "",
    defaultAutoEnabled: Boolean = false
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
                Text(
                    text = tr(language, "Hakuna Makato", "No Fee"),
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(8.dp))
                StatusPill(
                    text = "TSh 0",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
        return
    }

    val effectiveDefaultOp = remember(channel, defaultOperation) {
        if (defaultOperation == FeeOperationType.SEND_SAME_NETWORK && FormatUtils.samePaymentMethod(channel, "Lipa Namba")) {
            FeeOperationType.PAY_LIPA_NAMBA
        } else {
            defaultOperation
        }
    }
    var userPinnedOperation by remember(channel, effectiveDefaultOp) { mutableStateOf(false) }
    var operationType by remember(channel, effectiveDefaultOp) { mutableStateOf(effectiveDefaultOp) }
    // 0 = No Fee (0), 1 = Auto TZ Tariff, 2 = Custom Exact Fee (from SMS/Wakala receipt)
    var feeMode by remember(channel, effectiveDefaultOp, defaultAutoEnabled) {
        mutableIntStateOf(if (defaultAutoEnabled && effectiveDefaultOp != FeeOperationType.PAY_LIPA_NAMBA) 1 else 0)
    }
    var customFeeText by remember(channel, effectiveDefaultOp) { mutableStateOf("") }

    val smartDetectedOp = remember(channel, contextText, effectiveDefaultOp) {
        if (contextText.isBlank()) {
            effectiveDefaultOp
        } else {
            TanzaniaTariffSchedule.detectOperationType(
                channel = channel,
                description = contextText,
                fallback = effectiveDefaultOp
            )
        }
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

    LaunchedEffect(feeMode, customFeeText, quote.totalFee, mainAmount, channel, operationType, currency) {
        val nextText = when (feeMode) {
            0 -> "0"
            2 -> customFeeText.ifBlank { "0" }
            else -> if (mainAmount > 0.0 && quote.totalFee > 0.0) {
                FormatUtils.formatEditableAmount(quote.totalFee, currency)
            } else {
                "0"
            }
        }
        if (feeText != nextText) {
            onFeeTextChange(nextText)
        }
    }

    val parsedCustomFee = tz.mengidata.app.data.accounting.FinancialMathEngine.parseCleanAmount(customFeeText)
    val activeFee = when (feeMode) {
        1 -> if (mainAmount > 0.0) quote.totalFee else 0.0
        2 -> parsedCustomFee
        else -> 0.0
    }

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
                    PaymentBrandBadge(
                        channelKey = channel,
                        size = if (compact) 20.dp else 24.dp
                    )
                    Text(
                        text = if (channelType == FeeChannelType.BANK) {
                            tr(language, "Makato ya Mfuko ($localizedChannel)", "Wallet Bank Fee ($localizedChannel)")
                        } else {
                            tr(language, "Makato ya Mfuko ($localizedChannel)", "Wallet Network Fee ($localizedChannel)")
                        },
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = when (feeMode) {
                        1 -> tr(language, "⚡ Auto TZ", "⚡ Auto TZ")
                        2 -> tr(language, "Ada Halisi", "Custom Fee")
                        else -> tr(language, "Bila Makato", "Fee Waived")
                    },
                    containerColor = when (feeMode) {
                        1 -> MaterialTheme.colorScheme.primaryContainer
                        2 -> colors.expenseSoft
                        else -> colors.subtleSurface
                    },
                    contentColor = when (feeMode) {
                        1 -> MaterialTheme.colorScheme.primary
                        2 -> colors.expense
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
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
                        selected = operationType == op && feeMode == 1,
                        onClick = {
                            userPinnedOperation = true
                            operationType = op
                            feeMode = 1
                        },
                        shape = ReUiButtonShape,
                        label = {
                            val labelBase = TanzaniaTariffSchedule.shortOperationLabel(op, language)
                            Text(
                                text = if (mainAmount > 0.0) {
                                    val feeLabel = if (opFeePreview <= 0.005) {
                                        tr(language, "BURE", "FREE")
                                    } else {
                                        FormatUtils.formatCompactMoney(opFeePreview, currency)
                                    }
                                    "$labelBase · $feeLabel"
                                } else {
                                    labelBase
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (operationType == op && feeMode == 1) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("network_fee_op_${op.name.lowercase()}")
                    )
                }
            }

            // Fee breakdown or Custom Exact Fee input card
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (feeMode == 2) {
                        OutlinedTextField(
                            value = customFeeText,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                    customFeeText = input
                                }
                            },
                            label = {
                                Text(
                                    text = "${tr(language, "Ada Halisi kutoka SMS / Wakala", "Exact Fee from SMS / Agent")} ($currency)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            placeholder = {
                                if (quote.totalFee > 0.005) {
                                    Text(FormatUtils.formatEditableAmount(quote.totalFee, currency))
                                } else {
                                    Text("0")
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("network_fee_custom_input")
                        )
                        if (mainAmount > 0.0) {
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
                    } else if (mainAmount <= 0.0) {
                        Text(
                            text = tr(
                                language,
                                "Bila makato ya ziada (0). Kiasi utakachoweka ndicho pekee kitakachorekodiwa — au chagua Auto TZ / Weka Ada Halisi.",
                                "No extra fee by default (0). Only the exact amount you enter will be recorded — or pick Auto TZ / Custom Fee."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (feeMode == 0) {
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
                                text = if (activeFee <= 0.005) {
                                    tr(language, "BURE (0)", "FREE (0)")
                                } else {
                                    FormatUtils.formatMoney(activeFee, currency)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (activeFee <= 0.005) colors.income else colors.expense,
                                maxLines = 1
                            )
                        }

                        if (operationType == FeeOperationType.PAY_LIPA_NAMBA && activeFee <= 0.005) {
                            Text(
                                text = tr(
                                    language,
                                    "Malipo ya Lipa Namba kwa mteja ni BURE (TSh 0, bila tozo). Ukitoa pesa au ukikatwa ada maalum, chagua 'Kutoa Pesa' au 'Weka Ada Halisi'.",
                                    "Lipa Namba customer payments are FREE (TZS 0, no levy). If cashing out or charged a settlement fee, pick 'Cash-Out' or 'Custom Fee'."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (quote.operatorFee > 0.005 || quote.governmentLevy > 0.005) {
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

            // Toggle between No Fee (0) vs Auto TZ vs Custom Exact Fee
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = feeMode == 0,
                    onClick = { feeMode = 0 },
                    shape = ReUiButtonShape,
                    label = {
                        Text(
                            text = tr(language, "Bila Makato (0)", "No Fee (0)"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (feeMode == 0) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("network_fee_zero_chip")
                )
                FilterChip(
                    selected = feeMode == 1,
                    onClick = { feeMode = 1 },
                    shape = ReUiButtonShape,
                    label = {
                        Text(
                            text = if (mainAmount > 0.0) {
                                val feeDisplay = if (quote.totalFee <= 0.005) {
                                    tr(language, "BURE", "FREE")
                                } else {
                                    FormatUtils.formatMoney(quote.totalFee, currency)
                                }
                                "${tr(language, "⚡ Auto TZ", "⚡ Auto TZ")}: $feeDisplay"
                            } else {
                                tr(language, "⚡ Auto TZ", "⚡ Auto TZ")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (feeMode == 1) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("network_fee_suggest_chip")
                )
                FilterChip(
                    selected = feeMode == 2,
                    onClick = { feeMode = 2 },
                    shape = ReUiButtonShape,
                    label = {
                        Text(
                            text = tr(language, "Weka Ada Halisi", "Custom Fee"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (feeMode == 2) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("network_fee_custom_chip")
                )
            }

            if (quote.exceedsSingleLimit && quote.maxTransactionLimit > 0L && feeMode == 1) {
                Text(
                    text = tr(
                        language,
                        "Kikomo ($localizedChannel): ${FormatUtils.formatMoney(quote.maxTransactionLimit.toDouble(), currency)} · Miamala ${quote.chunksCount}.",
                        "Limit ($localizedChannel): ${FormatUtils.formatMoney(quote.maxTransactionLimit.toDouble(), currency)} · ${quote.chunksCount} txns."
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
    totalWalletBalance: Double = channels.sumOf { it.balance },
    onDismiss: () -> Unit,
    onWithdrawDirectOut: (amount: Double, channel: String, description: String, party: String, category: String, feeAmount: Double, coverFromSystemWallet: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onWithdrawToDepends: (amount: Double, fromChannel: String, note: String, feeAmount: Double) -> Unit,
    onWithdrawForHouseholdBill: (amount: Double, channel: String, description: String, payee: String, existingBillId: String?, feeAmount: Double) -> Unit,
    onWithdrawGeneral: (amount: Double, channel: String, description: String, party: String, category: String, feeAmount: Double) -> Unit
) {
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var modeIndex by remember {
        mutableIntStateOf(
            when (initialMode) {
                WalletWithdrawMode.DIRECT_OUT -> 0
                WalletWithdrawMode.GENERAL -> 1
                WalletWithdrawMode.DEPENDS_PERSONAL -> 2
                WalletWithdrawMode.HOUSEHOLD_BILL -> 3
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
    var selectedCategory by remember { mutableStateOf("Matumizi mengine") }
    var coverFromSystemWallet by remember { mutableStateOf(true) }
    var selectedHouseholdBillId by remember { mutableStateOf<String?>(null) }

    val expenseCategories = remember(categories) {
        val list = categories
            .filter { it.type.equals("expense", ignoreCase = true) || it.type.equals("both", ignoreCase = true) }
            .map { it.name }
            .distinct()
        if (list.isEmpty()) listOf("Matumizi mengine", "Chakula", "Usafiri", "Mawasiliano", "Huduma") else list
    }

    val visibleChannels = remember(modeIndex, nonCashChannels) {
        if (modeIndex == 1) nonCashChannels else FormatUtils.paymentMethods
    }

    val selectedChannelBalance = remember(channels, selectedChannel) {
        channels.firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, selectedChannel) }?.balance ?: 0.0
    }
    val cashBalance = remember(channels) {
        channels.firstOrNull { WalletEngine.isCashChannel(it.channelKey) }?.balance ?: 0.0
    }
    val digitalTotalBalance = remember(channels) {
        channels.filter { WalletEngine.isMobileOrBankChannel(it.channelKey) }.sumOf { it.balance }
    }
    val selectedIsCash = WalletEngine.isCashChannel(selectedChannel)
    val otherChannelsAvailable = remember(channels, selectedChannel, selectedIsCash) {
        // Keep Cash (Taslimu) and Mobile/Bank physically distinct:
        // Cash never silently pulls from Simu/Benki; digital channels only draw from other digital channels.
        if (selectedIsCash) {
            0.0
        } else {
            channels
                .filter {
                    !FormatUtils.samePaymentMethod(it.channelKey, selectedChannel) &&
                        WalletEngine.isMobileOrBankChannel(it.channelKey) &&
                        it.balance > 0.005
                }
                .sumOf { it.balance }
        }
    }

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
            Text(
                text = tr(language, "Toa Pesa Kwenye Wallet", "Withdraw from Wallet"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // 4 Clear Withdrawal Modes (Scrollable Pills with >= 48.dp touch target)
            val modeItems = listOf(
                Triple(0, tr(language, "Toa Pesa", "Withdraw"), Icons.Rounded.ArrowUpward),
                Triple(1, tr(language, "Toa Cash", "Cash Out"), Icons.Rounded.AccountBalanceWallet),
                Triple(2, tr(language, "Depends", "Depends"), Icons.Rounded.PersonOutline),
                Triple(3, tr(language, "Nyumbani", "Household"), Icons.Rounded.Home)
            )
            val modeTags = listOf(
                "wallet_withdraw_mode_direct_out",
                "wallet_withdraw_mode_general",
                "wallet_withdraw_mode_depends",
                "wallet_withdraw_mode_household"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modeItems.forEachIndexed { i, (idx, label, icon) ->
                    FilterChip(
                        selected = modeIndex == idx,
                        onClick = {
                            modeIndex = idx
                            if (idx != 3) selectedHouseholdBillId = null
                            if (idx == 1 && FormatUtils.samePaymentMethod(selectedChannel, "Taslimu")) {
                                selectedChannel = preferredCashOutChannel
                            }
                        },
                        shape = CircleShape,
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (modeIndex == idx) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(modeTags[i])
                    )
                }
            }

            // Context info banner for selected withdrawal mode showing Cash vs Simu/Bank split
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (modeIndex) {
                                0 -> Icons.Rounded.ArrowUpward
                                1 -> Icons.Rounded.AccountBalanceWallet
                                2 -> Icons.Rounded.PersonOutline
                                else -> Icons.Rounded.Home
                            },
                            contentDescription = null,
                            tint = if (modeIndex == 0) colors.expense else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = when (modeIndex) {
                                0 -> tr(
                                    language,
                                    "Chagua kama unatoa kwenye Cash (Mkononi) au Akaunti ya Simu / Benki.",
                                    "Choose whether to withdraw from Physical Cash or Mobile / Bank Account."
                                )
                                1 -> tr(
                                    language,
                                    "Toa pesa kutoka Simu/Benki kuja Cash Mkononi (Taslimu).",
                                    "Cash out from Mobile/Bank into Physical Cash (Taslimu)."
                                )
                                2 -> tr(
                                    language,
                                    "Hamisha kwenda Depends (${FormatUtils.formatMoney(dependsBalance, currency)}).",
                                    "Move to Depends (${FormatUtils.formatMoney(dependsBalance, currency)})."
                                )
                                else -> tr(
                                    language,
                                    "Lipa Bili ya Nyumbani kutoka Cash au Simu/Benki.",
                                    "Pay Household Bill from Cash or Mobile/Bank."
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = tr(language, "Cash Mkononi", "Physical Cash"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatMoney(cashBalance, currency),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = tr(language, "Simu & Benki", "Mobile & Bank"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatMoney(digitalTotalBalance, currency),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (modeIndex == 1) {
                        tr(language, "Toa Cash Kutoka", "Cash Out From")
                    } else {
                        tr(language, "Toa Kutoka", "Withdraw From")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${FormatUtils.localizedMethod(selectedChannel, language)}: ${FormatUtils.formatMoney(selectedChannelBalance, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = WalletEngine.channelKindLabel(selectedChannel, language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                        shape = ReUiButtonShape,
                        leadingIcon = { PaymentBrandBadge(channelKey = ch, size = 20.dp) },
                        label = { Text(FormatUtils.localizedMethod(ch, language), maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            // Quick-pick unpaid Household Bills when Household Bill mode is selected
            if (modeIndex == 3 && unpaidHouseholdBills.isNotEmpty()) {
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
                                shape = ReUiButtonShape,
                                label = {
                                    Text(
                                        text = "${bill.name} · ${FormatUtils.formatCompactMoney(bill.amount, currency)}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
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
                    modeIndex == 0 && FormatUtils.samePaymentMethod(selectedChannel, "Lipa Namba") -> FeeOperationType.PAY_LIPA_NAMBA
                    modeIndex == 0 -> FeeOperationType.CASH_OUT
                    modeIndex == 1 -> FeeOperationType.CASH_OUT
                    modeIndex == 2 -> FeeOperationType.CASH_OUT
                    FormatUtils.samePaymentMethod(selectedChannel, "Lipa Namba") -> FeeOperationType.PAY_LIPA_NAMBA
                    else -> FeeOperationType.SEND_SAME_NETWORK
                },
                contextText = when (modeIndex) {
                    0 -> "toa pesa $description $party"
                    1 -> "kutoa pesa wakala cash out $description"
                    2 -> "kutoa pesa depends $description"
                    else -> "$description $party"
                },
                defaultAutoEnabled = (modeIndex == 1 || modeIndex == 2)
            )

            val parsedFee = if (NetworkFeeEngine.hasFeeByDefault(selectedChannel)) {
                tz.mengidata.app.data.accounting.FinancialMathEngine.parseCleanAmount(feeText)
            } else {
                0.0
            }
            val totalDeduction = tz.mengidata.app.data.accounting.FinancialMathEngine.addMoney(parsedAmount, parsedFee)
            val channelShortfall = tz.mengidata.app.data.accounting.FinancialMathEngine.subtractMoney(
                totalDeduction,
                selectedChannelBalance.coerceAtLeast(0.0)
            ).coerceAtLeast(0.0)

            // System Wallet Inclusion Option when Direct Out exceeds single channel balance
            if (modeIndex == 0 && channelShortfall > 0.005 && otherChannelsAvailable > 0.005) {
                val coverableAmount = minOf(channelShortfall, otherChannelsAvailable)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.warningSoft,
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = tr(language, "Jumuisha pesa za Wallet ya Mfumo", "Include System Wallet balance"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Ongeza ${FormatUtils.formatMoney(coverableAmount, currency)} kutoka akaunti zingine.",
                                    "Draw ${FormatUtils.formatMoney(coverableAmount, currency)} from other accounts."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = coverFromSystemWallet,
                            onCheckedChange = { coverFromSystemWallet = it },
                            modifier = Modifier.testTag("wallet_withdraw_cover_system_switch")
                        )
                    }
                }
            }

            // Category picker for Direct Money-Out Withdrawal
            if (modeIndex == 0 && expenseCategories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr(language, "Kategoria ya Matumizi (Hiari)", "Expense Category (Optional)"),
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
                        expenseCategories.take(10).forEach { catName ->
                            FilterChip(
                                selected = selectedCategory.equals(catName, ignoreCase = true),
                                onClick = { selectedCategory = catName },
                                shape = CircleShape,
                                label = { Text(FormatUtils.localizedCategory(catName, language), maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = {
                    Text(
                        when (modeIndex) {
                            0 -> tr(language, "Maelezo (Mf. Malipo, Manunuzi, Kutoa)", "Description (e.g. Payment, Purchase, Withdrawal)")
                            1 -> tr(language, "Maelezo (Hiari · Mf. Wakala Kariakoo / ATM)", "Note (Optional · e.g. Agent / ATM)")
                            2 -> tr(language, "Maelezo (Mf. Pesa ya wiki / Binafsi)", "Note (e.g. Weekly personal cash)")
                            else -> tr(language, "Jina la Bili ya Nyumbani (Mf. Umeme, Chakula)", "Household Bill Title (e.g. Electricity, Groceries)")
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

            if (modeIndex == 0 || modeIndex == 3) {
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

            if (modeIndex == 0 && parsedAmount > 0.0) {
                val math = tz.mengidata.app.data.accounting.FinancialMathEngine
                val cashAfter = if (selectedIsCash) math.subtractMoney(cashBalance, totalDeduction) else cashBalance
                val digitalAfter = if (selectedIsCash) digitalTotalBalance else math.subtractMoney(digitalTotalBalance, totalDeduction)
                val projectedSystemBalance = math.subtractMoney(totalWalletBalance, totalDeduction)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.expenseSoft,
                    border = BorderStroke(1.dp, colors.expense.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (selectedIsCash) {
                                tr(
                                    language,
                                    "Cash Mkononi: ${FormatUtils.formatMoney(cashBalance, currency)} → ${FormatUtils.formatMoney(cashAfter, currency)} (Simu/Benki inabaki ${FormatUtils.formatMoney(digitalAfter, currency)})",
                                    "Physical Cash: ${FormatUtils.formatMoney(cashBalance, currency)} → ${FormatUtils.formatMoney(cashAfter, currency)} (Mobile/Bank stays ${FormatUtils.formatMoney(digitalAfter, currency)})"
                                )
                            } else {
                                tr(
                                    language,
                                    "Simu & Benki: ${FormatUtils.formatMoney(digitalTotalBalance, currency)} → ${FormatUtils.formatMoney(digitalAfter, currency)} (Cash inabaki ${FormatUtils.formatMoney(cashAfter, currency)})",
                                    "Mobile & Bank: ${FormatUtils.formatMoney(digitalTotalBalance, currency)} → ${FormatUtils.formatMoney(digitalAfter, currency)} (Cash stays ${FormatUtils.formatMoney(cashAfter, currency)})"
                                )
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.expense
                        )
                        if (selectedIsCash && totalDeduction > cashBalance + 0.005) {
                            Text(
                                text = tr(
                                    language,
                                    "Salio la Cash Mkononi halitoshi. Tumia 'Toa Cash' kutoa kwenye Simu/Benki kwanza kama umetumia pesa ya mtandaoni.",
                                    "Physical Cash is lower than this amount. Use 'Cash Out' first if withdrawing from Mobile/Bank."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.expense
                            )
                        } else {
                            Text(
                                text = tr(
                                    language,
                                    "Jumla ya Wallet baada ya kutoa: ${FormatUtils.formatMoney(projectedSystemBalance, currency)}",
                                    "Total Wallet after withdrawal: ${FormatUtils.formatMoney(projectedSystemBalance, currency)}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (modeIndex == 1 && parsedAmount > 0.0) {
                val math = tz.mengidata.app.data.accounting.FinancialMathEngine
                val sourceAfter = math.subtractMoney(selectedChannelBalance, totalDeduction)
                val digitalAfter = math.subtractMoney(digitalTotalBalance, totalDeduction)
                val cashAfter = math.addMoney(cashBalance, parsedAmount)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.incomeSoft,
                    border = BorderStroke(1.dp, colors.income.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "${FormatUtils.localizedMethod(selectedChannel, language)}: ${FormatUtils.formatMoney(selectedChannelBalance, currency)} → ${FormatUtils.formatMoney(sourceAfter, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.expense
                        )
                        Text(
                            text = tr(
                                language,
                                "Cash Mkononi (Taslimu): ${FormatUtils.formatMoney(cashBalance, currency)} → ${FormatUtils.formatMoney(cashAfter, currency)}",
                                "Physical Cash (Taslimu): ${FormatUtils.formatMoney(cashBalance, currency)} → ${FormatUtils.formatMoney(cashAfter, currency)}"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.income
                        )
                        Text(
                            text = if (parsedFee <= 0.005) {
                                tr(
                                    language,
                                    "Simu & Benki zote: ${FormatUtils.formatMoney(digitalAfter, currency)} · Hakuna makato yaliyoingizwa.",
                                    "All Mobile & Bank: ${FormatUtils.formatMoney(digitalAfter, currency)} · No fee applied."
                                )
                            } else {
                                tr(
                                    language,
                                    "Simu & Benki zote: ${FormatUtils.formatMoney(digitalAfter, currency)} · Makato (${FormatUtils.formatMoney(parsedFee, currency)}) yamekatwa kwenye Mfuko wa Fee.",
                                    "All Mobile & Bank: ${FormatUtils.formatMoney(digitalAfter, currency)} · Fee (${FormatUtils.formatMoney(parsedFee, currency)}) logged in Fee Fund."
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val canConfirm = parsedAmount > 0.0 && (modeIndex != 1 || !FormatUtils.samePaymentMethod(selectedChannel, "Taslimu"))
            Button(
                onClick = {
                    if (canConfirm) {
                        when (modeIndex) {
                            0 -> onWithdrawDirectOut(
                                parsedAmount,
                                selectedChannel,
                                description,
                                party,
                                selectedCategory,
                                parsedFee,
                                coverFromSystemWallet && !selectedIsCash
                            )
                            1 -> onWithdrawGeneral(
                                parsedAmount,
                                selectedChannel,
                                description,
                                "",
                                "Kutoa Pesa Taslimu",
                                parsedFee
                            )
                            2 -> onWithdrawToDepends(parsedAmount, selectedChannel, description, parsedFee)
                            else -> onWithdrawForHouseholdBill(
                                parsedAmount,
                                selectedChannel,
                                description,
                                party,
                                selectedHouseholdBillId,
                                parsedFee
                            )
                        }
                    }
                },
                enabled = canConfirm,
                shape = ReUiButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("wallet_withdraw_confirm_btn")
            ) {
                Text(
                    text = when (modeIndex) {
                        0 -> tr(language, "Toa Pesa Kwenye Wallet", "Withdraw from Wallet")
                        1 -> tr(language, "Toa Pesa Cash (Taslimu)", "Withdraw to Cash")
                        2 -> tr(language, "Weka Kwenye Depends", "Move to Depends")
                        else -> tr(language, "Lipa Bili ya Nyumbani", "Pay Household Bill")
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun AddDependsPopDialog(
    initialChannel: String,
    channels: List<WalletChannelBalance>,
    dependsBalance: Double,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, fromChannel: String, note: String, feeAmount: Double) -> Unit
) {
    val colors = LocalMengiColors.current
    var selectedChannel by remember {
        mutableStateOf(FormatUtils.normalizePaymentMethod(initialChannel))
    }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val selectedChannelBalance = remember(channels, selectedChannel) {
        channels.firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, selectedChannel) }?.balance ?: 0.0
    }
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val parsedFee = if (NetworkFeeEngine.hasFeeByDefault(selectedChannel)) {
        tz.mengidata.app.data.accounting.FinancialMathEngine.parseCleanAmount(feeText)
    } else {
        0.0
    }
    val hasUnsavedInput = amountText.isNotBlank() || feeText.isNotBlank() || note.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = !hasUnsavedInput,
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
                .widthIn(max = 365.dp)
                .heightIn(max = 540.dp)
                .testTag("depends_add_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Pop Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.warningSoft,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonOutline,
                                    contentDescription = null,
                                    tint = colors.warning,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = tr(language, "Weka Kwenye Depends", "Add to Depends"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tr(language, "Salio sasa", "Current")}: ${FormatUtils.formatMoney(dependsBalance, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("depends_add_pop_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Scrollable Pop Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                language,
                                "Pesa inatoka Wallet na kuwekwa kwenye Depends kusubiri matumizi binafsi.",
                                "Moves cash from Wallet into Depends awaiting personal spending."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "Toa Kutoka Wallet", "From Wallet"),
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
                                shape = ReUiButtonShape,
                                leadingIcon = { PaymentBrandBadge(channelKey = ch, size = 18.dp) },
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
                            .testTag("depends_add_amount_input")
                    )

                    NetworkBankFeeInputSection(
                        channel = selectedChannel,
                        mainAmount = parsedAmount,
                        feeText = feeText,
                        onFeeTextChange = { feeText = it },
                        currency = currency,
                        language = language,
                        defaultOperation = FeeOperationType.CASH_OUT,
                        contextText = "kutoa pesa depends $note",
                        defaultAutoEnabled = true
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = {
                            Text(
                                tr(
                                    language,
                                    "Maelezo (Mf. Pesa ya wiki / Binafsi)",
                                    "Note (e.g. Weekly personal cash)"
                                )
                            )
                        },
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("depends_add_note_input")
                    )
                }

                // Pop Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("depends_add_cancel_btn")
                    ) {
                        Text(
                            text = tr(language, "Ghairi", "Cancel"),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            if (parsedAmount > 0.0) {
                                onConfirm(parsedAmount, selectedChannel, note, parsedFee)
                            }
                        },
                        enabled = parsedAmount > 0.0,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("depends_add_confirm_btn")
                    ) {
                        Text(
                            text = tr(language, "Weka Depends", "Add to Depends"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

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
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val hasUnsavedInput = amountText.isNotBlank() || description.isNotBlank() || party.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = !hasUnsavedInput,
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
                .widthIn(max = 365.dp)
                .heightIn(max = 560.dp)
                .testTag("depends_spend_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Pop Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.warningSoft,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = colors.warning,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = tr(language, "Tumia Pesa za Depends", "Spend from Depends"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tr(language, "Salio la Depends", "Depends Balance")}: ${FormatUtils.formatMoney(dependsBalance, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("depends_spend_pop_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Scrollable Pop Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                language,
                                "Matumizi haya yanakatwa kwenye Depends pekee — Wallet yako haitakatwa.",
                                "This personal expense deducts from Depends only — your Wallet will not be touched."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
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
                                shape = ReUiButtonShape,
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
                }

                // Pop Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .height(48.dp)
                            .testTag("depends_spend_cancel_btn")
                    ) {
                        Text(
                            text = tr(language, "Ghairi", "Cancel"),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            if (parsedAmount > 0.0) {
                                onConfirm(parsedAmount, description, selectedCategory, party)
                            }
                        },
                        enabled = parsedAmount > 0.0,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("depends_spend_confirm_btn")
                    ) {
                        Text(
                            text = tr(language, "Kata Kwenye Depends", "Deduct from Depends"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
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
                        shape = ReUiButtonShape,
                        leadingIcon = { PaymentBrandBadge(channelKey = ch, size = 20.dp) },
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
                shape = ReUiButtonShape,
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
                        shape = ReUiButtonShape,
                        leadingIcon = { PaymentBrandBadge(channelKey = ch, size = 20.dp) },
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
                        shape = ReUiButtonShape,
                        leadingIcon = { PaymentBrandBadge(channelKey = ch, size = 20.dp) },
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
                defaultOperation = transferOp,
                defaultAutoEnabled = (transferOp != FeeOperationType.PAY_LIPA_NAMBA)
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
                tz.mengidata.app.data.accounting.FinancialMathEngine.parseCleanAmount(feeText)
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
                shape = ReUiButtonShape,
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
                        shape = ReUiButtonShape,
                        leadingIcon = { PaymentBrandBadge(channelKey = ch, size = 20.dp) },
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
                    shape = ReUiButtonShape,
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
                shape = ReUiButtonShape,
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
