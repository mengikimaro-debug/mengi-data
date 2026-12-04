package tz.mengidata.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.data.accounting.FeeChannelType
import tz.mengidata.app.data.accounting.FeeOperationType
import tz.mengidata.app.data.accounting.ProviderTariffProfile
import tz.mengidata.app.data.accounting.TanzaniaTariffSchedule
import tz.mengidata.app.data.accounting.TariffTier
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.text.NumberFormat
import java.util.Locale

fun LazyListScope.tanzaniaTariffGuideItems(
    selectedProfile: ProviderTariffProfile,
    allProfiles: List<ProviderTariffProfile>,
    calcAmountText: String,
    language: AppLanguage,
    onSelectProfile: (ProviderTariffProfile) -> Unit,
    onCalcAmountChange: (String) -> Unit,
    onQuickRecordFee: (amount: Double, channel: String, description: String) -> Unit
) {
    val parsedAmount = calcAmountText.toDoubleOrNull() ?: 0.0
    val cashOutQuote = TanzaniaTariffSchedule.quote(
        channel = selectedProfile.channelKey,
        amount = parsedAmount,
        operationType = FeeOperationType.CASH_OUT,
        currency = "TZS"
    )
    val sameNetQuote = TanzaniaTariffSchedule.quote(
        channel = selectedProfile.channelKey,
        amount = parsedAmount,
        operationType = FeeOperationType.SEND_SAME_NETWORK,
        currency = "TZS"
    )
    val otherNetQuote = TanzaniaTariffSchedule.quote(
        channel = selectedProfile.channelKey,
        amount = parsedAmount,
        operationType = FeeOperationType.SEND_OTHER_NETWORK,
        currency = "TZS"
    )
    val lipaNambaQuote = TanzaniaTariffSchedule.quote(
        channel = selectedProfile.channelKey,
        amount = parsedAmount,
        operationType = FeeOperationType.PAY_LIPA_NAMBA,
        currency = "TZS"
    )

    // 1. Provider Selector Strip
    item(key = "tariff_provider_selector") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr(language, "Chagua Mtandao au Benki (Tanzania)", "Select Tanzania Network or Bank"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allProfiles.forEach { profile ->
                    val isSelected = profile.channelKey == selectedProfile.channelKey
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectProfile(profile) },
                        shape = CircleShape,
                        leadingIcon = {
                            Icon(
                                imageVector = if (profile.channelType == FeeChannelType.BANK) {
                                    Icons.Rounded.AccountBalance
                                } else {
                                    Icons.Rounded.PhoneAndroid
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = FormatUtils.localizedMethod(profile.channelKey, language),
                                maxLines = 1,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag(
                            "tariff_provider_${profile.channelKey.lowercase(Locale.ROOT).replace(" ", "_")}"
                        )
                    )
                }
            }
        }
    }

    // 2. Provider Limits & Overview Card
    item(key = "tariff_provider_limits") {
        ProviderLimitsCard(profile = selectedProfile, language = language)
    }

    // 3. Live Instant Fee Calculator
    item(key = "tariff_live_calculator") {
        TariffLiveCalculatorCard(
            profile = selectedProfile,
            amountText = calcAmountText,
            parsedAmount = parsedAmount,
            cashOutFee = cashOutQuote.totalFee,
            cashOutOperatorFee = cashOutQuote.operatorFee,
            cashOutLevy = cashOutQuote.governmentLevy,
            sameNetFee = sameNetQuote.totalFee,
            otherNetFee = otherNetQuote.totalFee,
            lipaNambaFee = lipaNambaQuote.totalFee,
            exceedsLimit = cashOutQuote.exceedsSingleLimit,
            language = language,
            onAmountChange = onCalcAmountChange,
            onRecordFee = { fee, opLabel ->
                val desc = "${tr(language, "Makato ya", "Fee for")} ${selectedProfile.channelKey} ($opLabel)"
                onQuickRecordFee(fee, selectedProfile.channelKey, desc)
            }
        )
    }

    // 4. Full Tariff Table Header
    item(key = "tariff_table_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr(
                    language,
                    "Jedwali Kamili: ${selectedProfile.displayName}",
                    "Full Tariff Table: ${selectedProfile.displayName}"
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            StatusPill(
                text = "${selectedProfile.tiers.size} ${tr(language, "ngazi", "tiers")}",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // 5. All Tiers from Lowest Amount to Max Limit
    itemsIndexed(
        items = selectedProfile.tiers,
        key = { idx, tier -> "${selectedProfile.channelKey}_${tier.minAmount}_${tier.maxAmount}_$idx" },
        contentType = { _, _ -> "tariff_tier_row" }
    ) { _, tier ->
        val isMatched = parsedAmount > 0.0 && cashOutQuote.matchedTier == tier
        TariffTierRow(
            tier = tier,
            isBank = selectedProfile.channelType == FeeChannelType.BANK,
            isLipaNambaProfile = selectedProfile.channelKey == "Lipa Namba",
            highlighted = isMatched,
            language = language
        )
    }
}

@Composable
private fun ProviderLimitsCard(
    profile: ProviderTariffProfile,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val isBank = profile.channelType == FeeChannelType.BANK
    val accent = if (isBank) colors.warning else MaterialTheme.colorScheme.primary
    val accentSoft = if (isBank) colors.warningSoft else MaterialTheme.colorScheme.primaryContainer

    MengiCard(
        contentPadding = 16.dp,
        modifier = Modifier.testTag("tariff_provider_limits_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Surface(
                        shape = CircleShape,
                        color = accentSoft,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBank) Icons.Rounded.AccountBalance else Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "USSD: ${profile.ussdCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    text = "TZS",
                    containerColor = accentSoft,
                    contentColor = accent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LimitMiniPill(
                    label = tr(language, "Chini Kabisa", "Minimum"),
                    value = "TSh ${formatTzsLong(profile.minAmount)}",
                    modifier = Modifier.weight(1f)
                )
                LimitMiniPill(
                    label = tr(language, "Kikomo (Siku)", "Max Limit"),
                    value = "TSh ${formatTzsLong(profile.maxTransactionLimit)}",
                    modifier = Modifier.weight(1.25f)
                )
                if (profile.maxBalanceLimit > 0L) {
                    LimitMiniPill(
                        label = tr(language, "Salio Max", "Max Bal"),
                        value = "TSh ${formatTzsLong(profile.maxBalanceLimit)}",
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }

            Text(
                text = if (language == AppLanguage.EN) profile.highlightNoteEn else profile.highlightNoteSw,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LimitMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.subtleSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TariffLiveCalculatorCard(
    profile: ProviderTariffProfile,
    amountText: String,
    parsedAmount: Double,
    cashOutFee: Double,
    cashOutOperatorFee: Double,
    cashOutLevy: Double,
    sameNetFee: Double,
    otherNetFee: Double,
    lipaNambaFee: Double,
    exceedsLimit: Boolean,
    language: AppLanguage,
    onAmountChange: (String) -> Unit,
    onRecordFee: (fee: Double, opLabel: String) -> Unit
) {
    val colors = LocalMengiColors.current
    val isBank = profile.channelType == FeeChannelType.BANK
    val isLipaNambaProfile = profile.channelKey == "Lipa Namba"

    MengiCard(contentPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = tr(language, "Kikokotoo cha Makato Automatic", "Automatic Fee Calculator"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d{0,9}$"))) {
                        onAmountChange(input)
                    }
                },
                label = { Text(tr(language, "Ingiza Kiasi (TSh)", "Enter Amount (TZS)")) },
                placeholder = { Text(tr(language, "Mf. 50000 au 500000", "e.g. 50000 or 500000")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tariff_calculator_amount_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(10_000L, 50_000L, 100_000L, 500_000L, 1_000_000L, 3_000_000L).forEach { sample ->
                    FilterChip(
                        selected = parsedAmount.toLong() == sample,
                        onClick = { onAmountChange(sample.toString()) },
                        shape = CircleShape,
                        label = { Text(FormatUtils.formatCompactMoney(sample.toDouble(), "TZS"), maxLines = 1) }
                    )
                }
            }

            if (parsedAmount > 0.0) {
                if (exceedsLimit) {
                    Text(
                        text = tr(
                            language,
                            "Kiasi kinazidi kikomo cha muamala mmoja (TSh ${formatTzsLong(profile.maxTransactionLimit)}).",
                            "Amount exceeds single transaction limit (TZS ${formatTzsLong(profile.maxTransactionLimit)})."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.warning
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBank) {
                                        tr(language, "Kutoa ATM (Benki Husika)", "ATM Withdrawal (On-Us)")
                                    } else {
                                        tr(language, "Kutoa kwa Wakala (Jumla)", "Agent Cash-Out (Total)")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (cashOutLevy > 0.005) {
                                    Text(
                                        text = "${tr(language, "Ada", "Fee")}: ${FormatUtils.formatMoney(cashOutOperatorFee, "TZS")} + ${tr(language, "Tozo", "Levy")}: ${FormatUtils.formatMoney(cashOutLevy, "TZS")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = FormatUtils.formatMoney(cashOutFee, "TZS"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.expense
                            )
                        }

                        HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBank) {
                                    tr(language, "Ndani ya Benki Moja", "Same Bank Transfer")
                                } else {
                                    tr(language, "Kutuma (Mtandao Huo)", "Send (Same Network)")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (sameNetFee <= 0.005) tr(language, "BURE (0)", "FREE (0)") else FormatUtils.formatMoney(sameNetFee, "TZS"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (sameNetFee <= 0.005) colors.income else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBank) {
                                    tr(language, "Kwenda Benki Nyingine (TIPS)", "Interbank (BoT TIPS)")
                                } else {
                                    tr(language, "Kutuma (Mtandao Mwingine)", "Send (Other Network)")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (otherNetFee <= 0.005) tr(language, "BURE (0)", "FREE (0)") else FormatUtils.formatMoney(otherNetFee, "TZS"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (otherNetFee <= 0.005) colors.income else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tariff_calculator_lipa_namba_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(language, "Lipa kwa Namba (Biashara/QR)", "Lipa kwa Namba (Merchant/QR)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = tr(
                                        language,
                                        "Huduma tofauti ya malipo · Bila tozo ya serikali",
                                        "Separate merchant service · Zero govt levy"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (lipaNambaFee <= 0.005) {
                                    tr(language, "BURE (0)", "FREE (0)")
                                } else {
                                    FormatUtils.formatMoney(lipaNambaFee, "TZS")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (lipaNambaFee <= 0.005) colors.income else MaterialTheme.colorScheme.primary
                            )
                        }

                        val primaryFeeToRecord = if (isLipaNambaProfile && lipaNambaFee > 0.005) lipaNambaFee else cashOutFee
                        val primaryLabelToRecord = if (isLipaNambaProfile && lipaNambaFee > 0.005) {
                            tr(language, "Lipa Namba TSh ${formatTzsLong(parsedAmount.toLong())}", "Lipa Namba TZS ${formatTzsLong(parsedAmount.toLong())}")
                        } else {
                            tr(language, "Kutoa TSh ${formatTzsLong(parsedAmount.toLong())}", "Cash-Out TZS ${formatTzsLong(parsedAmount.toLong())}")
                        }
                        if (primaryFeeToRecord > 0.005) {
                            Spacer(Modifier.height(2.dp))
                            FilledTonalButton(
                                onClick = { onRecordFee(primaryFeeToRecord, primaryLabelToRecord) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("tariff_calculator_record_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = tr(
                                        language,
                                        "Rekodi Makato (${FormatUtils.formatMoney(primaryFeeToRecord, "TZS")})",
                                        "Record Fee (${FormatUtils.formatMoney(primaryFeeToRecord, "TZS")})"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TariffTierRow(
    tier: TariffTier,
    isBank: Boolean,
    isLipaNambaProfile: Boolean,
    highlighted: Boolean,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) colors.expenseSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) colors.expense else colors.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TSh ${formatTzsLong(tier.minAmount)} – ${formatTzsLong(tier.maxAmount)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (isLipaNambaProfile) {
                        if (tier.lipaNambaFee <= 0.005) tr(language, "BURE", "FREE") else FormatUtils.formatMoney(tier.lipaNambaFee, "TZS")
                    } else {
                        FormatUtils.formatMoney(tier.cashOutTotal, "TZS")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLipaNambaProfile) MaterialTheme.colorScheme.primary else colors.expense,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isLipaNambaProfile) {
                        "${tr(language, "Kutoa Wakala", "Cash-Out")}: TSh ${formatTzsLong(tier.cashOutTotal.toLong())}"
                    } else if (tier.governmentLevy > 0.005) {
                        "${tr(language, "Ada", "Fee")} ${formatTzsLong(tier.operatorFee.toLong())} + ${tr(language, "Tozo", "Levy")} ${formatTzsLong(tier.governmentLevy.toLong())}"
                    } else if (isBank) {
                        tr(language, "ATM Benki Husika", "On-Us ATM")
                    } else {
                        tr(language, "Tozo: TSh 0 (Bila Tozo)", "Govt Levy: TZS 0")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${tr(language, "Kutuma", "Send")}: ${formatTzsLong(tier.sendSameNetworkFee.toLong())} / ${formatTzsLong(tier.sendOtherNetworkFee.toLong())}",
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
                    text = tr(language, "Lipa kwa Namba (Biashara/QR)", "Lipa kwa Namba (Merchant/QR)"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (tier.lipaNambaFee <= 0.005) {
                        tr(language, "BURE (0)", "FREE (0)")
                    } else {
                        FormatUtils.formatMoney(tier.lipaNambaFee, "TZS")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun formatTzsLong(value: Long): String {
    return NumberFormat.getNumberInstance(Locale.US).format(value)
}
