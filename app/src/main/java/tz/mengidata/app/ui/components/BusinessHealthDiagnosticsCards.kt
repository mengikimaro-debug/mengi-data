package tz.mengidata.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mengidata.app.data.accounting.BusinessDataDomain
import tz.mengidata.app.data.accounting.DataModuleAudit
import tz.mengidata.app.data.accounting.HealthActionDirective
import tz.mengidata.app.data.accounting.InsightSeverity
import tz.mengidata.app.data.accounting.MoneyLeakAlert
import tz.mengidata.app.data.accounting.SpendConsumerItem
import tz.mengidata.app.data.accounting.SpendDiagnosticsSummary
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.heroDashboardBorderBrush
import tz.mengidata.app.ui.theme.heroDashboardBrush
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun diagFormatMoney(amount: Double, currency: String, masked: Boolean): String =
    if (masked) "••••" else FormatUtils.formatCompactMoney(amount, currency)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExecutiveHeroOverviewCard(
    diagnostics: SpendDiagnosticsSummary,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.enableChartAnimations && perf.animationScale > 0.01f

    val incomeVal = diagnostics.totalOperatingIncome.coerceAtLeast(0.0)
    val outflowVal = diagnostics.totalOutflow.coerceAtLeast(0.0)
    val leakVal = diagnostics.estimatedLeakTotal.coerceIn(0.0, outflowVal)
    val coreSpendVal = (outflowVal - leakVal).coerceAtLeast(0.0)
    val base = maxOf(incomeVal, outflowVal, 1.0)

    val leakTarget = (leakVal / base).toFloat().coerceIn(0f, 1f)
    val coreTarget = (coreSpendVal / base).toFloat().coerceIn(0f, (1f - leakTarget).coerceAtLeast(0f))
    val keptTarget = (1f - leakTarget - coreTarget).coerceAtLeast(0f)

    val animSpec = if (animationsActive) {
        tween<Float>(durationMillis = perf.scaledDuration(560), easing = FastOutSlowInEasing)
    } else {
        snap()
    }
    val keptFrac by animateFloatAsState(keptTarget, animSpec, label = "diag_hero_kept")
    val coreFrac by animateFloatAsState(coreTarget, animSpec, label = "diag_hero_core")
    val leakFrac by animateFloatAsState(leakTarget, animSpec, label = "diag_hero_leak")

    val burnInt = diagnostics.burnRatioPct.roundToInt()
    val netRetained = incomeVal - outflowVal
    val statusTint = when {
        diagnostics.burnRatioPct >= 95.0 -> Color(0xFFFF889C)
        diagnostics.burnRatioPct >= 75.0 -> Color(0xFFF4C56A)
        else -> Color(0xFF6AE4B0)
    }
    val burnVerdict = when {
        diagnostics.burnRatioPct >= 95.0 -> tr(language, "Hatari · $burnInt%", "Critical · $burnInt%")
        diagnostics.burnRatioPct >= 75.0 -> tr(language, "Tahadhari · $burnInt%", "Caution · $burnInt%")
        else -> tr(language, "Salama · $burnInt%", "Healthy · $burnInt%")
    }
    val recoverTotal = diagnostics.potentialRecoverableAmount + diagnostics.draftInvoicesTotal
    val leakTotal = diagnostics.estimatedLeakTotal + diagnostics.openReceivablesTotal

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, heroDashboardBorderBrush(colors)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroDashboardBrush(colors))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "MZUNGUKO WA KIPINDI", "PERIOD CASHFLOW"),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            letterSpacing = 0.8.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFD5D9E4)
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.30f),
                        border = BorderStroke(0.8.dp, statusTint.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = burnVerdict,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = statusTint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Focal Net Cashflow + Clean Side-by-Side Inflow / Outflow
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = tr(language, "Salio Halisi", "Net Cashflow"),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFFC4C9D4)
                    )
                    Text(
                        text = diagFormatMoney(netRetained, diagnostics.currency, masked),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 28.sp,
                            letterSpacing = (-0.5).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (netRetained >= 0.0) Color(0xFFFFFFFF) else Color(0xFFFF95A8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tr(language, "Mapato ya Kipindi", "Period Inflow"),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFC4C9D4)
                        )
                        Text(
                            text = diagFormatMoney(incomeVal, diagnostics.currency, masked),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7AE2B5),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tr(language, "Matumizi Yote", "Total Outflow"),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFC4C9D4)
                        )
                        Text(
                            text = diagFormatMoney(outflowVal, diagnostics.currency, masked),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB2C0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Multi-segment Animated Burn & Leak Proportion Bar
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(1.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (keptFrac > 0.015f) {
                                Box(
                                    modifier = Modifier
                                        .weight(keptFrac)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(Color(0xFF5EE2A8))
                                )
                            }
                            if (coreFrac > 0.015f) {
                                Box(
                                    modifier = Modifier
                                        .weight(coreFrac)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(Color(0xFFE8B862))
                                )
                            }
                            if (leakFrac > 0.015f) {
                                Box(
                                    modifier = Modifier
                                        .weight(leakFrac)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(Color(0xFFF25C7A))
                                )
                            }
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HeroDotLegend(color = Color(0xFF5EE2A8), label = tr(language, "Imebaki", "Kept"))
                        HeroDotLegend(color = Color(0xFFE8B862), label = tr(language, "Uendeshaji", "Operations"))
                        HeroDotLegend(color = Color(0xFFF25C7A), label = tr(language, "Uvujaji", "Leaks"))
                    }
                }

                // Clean Integrated 3-Metric Footer Strip (Replaces cramped pinned 3-box strip)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.heroTileBg,
                    border = BorderStroke(0.8.dp, colors.heroTileBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroFooterStat(
                            label = tr(language, "Wallet", "Wallet"),
                            value = diagFormatMoney(diagnostics.walletBalanceTotal, diagnostics.currency, masked),
                            valueColor = Color(0xFFFFFFFF),
                            modifier = Modifier.weight(1f)
                        )
                        HeroFooterDivider()
                        HeroFooterStat(
                            label = tr(language, "Uvujaji", "Leaks"),
                            value = diagFormatMoney(leakTotal, diagnostics.currency, masked),
                            valueColor = if (leakTotal > 0.005) Color(0xFFFF98AA) else Color(0xFF7AE2B5),
                            modifier = Modifier.weight(1f)
                        )
                        HeroFooterDivider()
                        HeroFooterStat(
                            label = tr(language, "Okoa", "Recover"),
                            value = diagFormatMoney(recoverTotal, diagnostics.currency, masked),
                            valueColor = Color(0xFF7AE2B5),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroFooterDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .width(1.dp)
            .fillMaxHeight()
            .background(Color.White.copy(alpha = 0.14f))
    )
}

@Composable
private fun HeroFooterStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.Normal,
            color = Color(0xFFBDC3D0),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.5.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroDotLegend(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            fontWeight = FontWeight.Normal,
            color = Color(0xFFD5D9E4),
            maxLines = 1
        )
    }
}

@Composable
internal fun ExecutiveDiagnosticBriefCard(
    diagnostics: SpendDiagnosticsSummary,
    language: AppLanguage,
    masked: Boolean,
    onSelectTab: (Int) -> Unit
) {
    val colors = LocalMengiColors.current
    val topCatLabel = diagnostics.topCategoryLabel(language)
    val topLeak = diagnostics.leaks.firstOrNull()
    val topAction = diagnostics.actionPlan.firstOrNull()

    val drainLine = when {
        topCatLabel.isNotBlank() && diagnostics.topCategoryAmount > 0.005 -> {
            val amt = diagFormatMoney(diagnostics.topCategoryAmount, diagnostics.currency, masked)
            val pct = diagnostics.topCategorySharePct.roundToInt()
            val payeeSuffix = if (diagnostics.topPayeeName.isNotBlank()) {
                val pAmt = diagFormatMoney(diagnostics.topPayeeAmount, diagnostics.currency, masked)
                tr(language, " (${diagnostics.topPayeeName} · $pAmt)", " (${diagnostics.topPayeeName} · $pAmt)")
            } else ""
            tr(
                language,
                "$topCatLabel inakula $pct% ($amt)$payeeSuffix.",
                "$topCatLabel takes $pct% ($amt)$payeeSuffix."
            )
        }
        else -> tr(
            language,
            "Bado hakuna matumizi makubwa yaliyorekodiwa katika kipindi hiki.",
            "No major expenses recorded in this period yet."
        )
    }

    val leakLine = when {
        topLeak != null -> {
            val amt = diagFormatMoney(topLeak.impactAmount, diagnostics.currency, masked)
            "${topLeak.title(language)} ($amt) — ${topLeak.why(language)}"
        }
        else -> tr(
            language,
            "Hakuna uvujaji wa pesa bila sababu uliogunduliwa kwenye rekodi zako.",
            "No unexplained cash leaks detected across fees or blind entries."
        )
    }

    val actionLine = when {
        topAction != null -> "${topAction.title(language)} — ${topAction.actionStep(language)}"
        else -> tr(
            language,
            "Endelea kurekodi miamala kila siku kupata mwongozo wa kuokoa mtaji.",
            "Keep logging daily entries to receive targeted saving actions."
        )
    }

    MengiCard(contentPadding = 16.dp) {
        Column {
            Text(
                text = tr(language, "Muhtasari wa Injini", "Engine Quick Diagnosis"),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))

            ExecutiveBriefRow(
                badge = tr(language, "KINACHOKULA PESA", "TOP SPEND DRIVER"),
                icon = Icons.Rounded.LocalFireDepartment,
                text = drainLine,
                accent = colors.warning,
                softBg = colors.warningSoft,
                onClick = { onSelectTab(1) },
                testTag = "bh_brief_drain_row"
            )
            HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.7f))
            ExecutiveBriefRow(
                badge = tr(language, "WAPI PESA INAPOTEA", "WHERE MONEY LEAKS"),
                icon = if (topLeak != null) Icons.Rounded.WarningAmber else Icons.Rounded.Shield,
                text = leakLine,
                accent = if (topLeak != null) colors.expense else colors.income,
                softBg = if (topLeak != null) colors.expenseSoft else colors.incomeSoft,
                onClick = { onSelectTab(2) },
                testTag = "bh_brief_leak_row"
            )
            HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.7f))
            ExecutiveBriefRow(
                badge = tr(language, "NINI KIFANYIKE", "RECOMMENDED ACTION"),
                icon = Icons.Rounded.Bolt,
                text = actionLine,
                accent = colors.income,
                softBg = colors.incomeSoft,
                onClick = { onSelectTab(3) },
                testTag = "bh_brief_action_row"
            )
        }
    }
}

@Composable
private fun ExecutiveBriefRow(
    badge: String,
    icon: ImageVector,
    text: String,
    accent: Color,
    softBg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(softBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                ),
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 19.5.sp
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun DiagnosticTagChip(
    text: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DiagnosticBulletRow(
    text: String,
    dotColor: Color,
    textColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.Normal,
            color = textColor,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModuleAuditCard(
    audit: DataModuleAudit,
    language: AppLanguage,
    masked: Boolean,
    onJump: (String) -> Unit
) {
    val colors = LocalMengiColors.current
    val (accent, softBg) = when (audit.severity) {
        InsightSeverity.ACTION -> colors.expense to colors.expenseSoft
        InsightSeverity.WARNING -> colors.warning to colors.warningSoft
        InsightSeverity.POSITIVE -> colors.income to colors.incomeSoft
        InsightSeverity.INFO -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
    }
    val domainIcon: ImageVector = when (audit.domain) {
        BusinessDataDomain.INCOME_GROWTH -> Icons.AutoMirrored.Rounded.TrendingUp
        BusinessDataDomain.SPENDING_LEAKS -> Icons.Rounded.Payments
        BusinessDataDomain.WALLET_LIQUIDITY -> Icons.Rounded.AccountBalanceWallet
        BusinessDataDomain.RECEIVABLES_DEBTS -> Icons.Rounded.ReceiptLong
        BusinessDataDomain.BILLS_HOUSEHOLD -> Icons.Rounded.Home
        BusinessDataDomain.SAVINGS_PROTECTION -> Icons.Rounded.Savings
    }
    val actionLabel = routeActionLabel(audit.targetRoute, language)

    MengiCard(contentPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = domainIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = audit.title(language),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (masked) "••••" else audit.headlineValue,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1
                    )
                }
                StatusPill(
                    text = audit.statusLabel(language),
                    containerColor = softBg,
                    contentColor = accent
                )
            }

            val issueTag = audit.issueTag(language)
            val cutTag = audit.cutTargetTag(language)
            if (issueTag.isNotBlank() || cutTag.isNotBlank()) {
                val (issueBg, issueFg) = when (audit.severity) {
                    InsightSeverity.ACTION -> colors.expenseSoft to colors.expense
                    InsightSeverity.WARNING -> colors.warningSoft to colors.warning
                    else -> softBg to accent
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (issueTag.isNotBlank()) {
                        DiagnosticTagChip(
                            text = issueTag,
                            icon = Icons.Rounded.WarningAmber,
                            containerColor = issueBg,
                            contentColor = issueFg
                        )
                    }
                    if (cutTag.isNotBlank()) {
                        DiagnosticTagChip(
                            text = cutTag,
                            icon = Icons.Rounded.ContentCut,
                            containerColor = colors.incomeSoft,
                            contentColor = colors.income
                        )
                    }
                }
            }

            Text(
                text = audit.finding(language),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 20.sp
            )

            val advicePoints = audit.advicePoints(language).ifEmpty { listOf(audit.advice(language)) }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.subtleSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr(language, "Pointi za Ushauri", "Action Points"),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    advicePoints.forEach { point ->
                        DiagnosticBulletRow(
                            text = point,
                            dotColor = accent,
                            textColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (actionLabel.isNotBlank()) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    FilledTonalButton(
                        onClick = { onJump(audit.targetRoute) },
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("bh_audit_jump_${audit.domain.name.lowercase(Locale.ROOT)}")
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun routeActionLabel(route: String, language: AppLanguage): String = when (route) {
    "transactions" -> tr(language, "Kagua Miamala", "Open Ledger")
    "wallet" -> tr(language, "Fungua Wallet", "Open Wallet")
    "network_fees" -> tr(language, "Tazama Makato", "Review Fees")
    "bills" -> tr(language, "Kagua Bili", "Open Bills")
    "invoices" -> tr(language, "Fuatilia Ankara", "Open Invoices")
    "savings" -> tr(language, "Fungua Akiba", "Open Savings")
    "settings" -> tr(language, "Nenda Mipangilio", "Open Settings")
    else -> ""
}

@Composable
internal fun DiagnosticSectionHeading(
    title: String,
    count: Int
) {
    val colors = LocalMengiColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = CircleShape,
            color = colors.subtleSurface,
            border = BorderStroke(0.8.dp, colors.cardBorder)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpendOutflowMixCard(
    categories: List<SpendConsumerItem>,
    totalOutflow: Double,
    currency: String,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.enableChartAnimations && perf.animationScale > 0.01f
    val topSlice = categories.take(4)
    val palette = listOf(
        colors.expense,
        colors.warning,
        MaterialTheme.colorScheme.primary,
        colors.savings,
        MaterialTheme.colorScheme.outline
    )
    val otherPct = (100f - topSlice.sumOf { it.sharePct.toDouble() }.toFloat()).coerceAtLeast(0f)

    MengiCard(contentPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.warningSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PieChart,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = tr(language, "Mgawanyo wa Matumizi", "Outflow Distribution"),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = diagFormatMoney(totalOutflow, currency, masked),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = CircleShape,
                color = colors.subtleSurface,
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    topSlice.forEachIndexed { idx, cat ->
                        val frac = (cat.sharePct / 100f).coerceIn(0.02f, 1f)
                        val animFrac by animateFloatAsState(
                            targetValue = frac,
                            animationSpec = if (animationsActive) {
                                tween(perf.scaledDuration(520), easing = FastOutSlowInEasing)
                            } else snap(),
                            label = "mix_seg_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .weight(animFrac)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(palette[idx % palette.size])
                        )
                    }
                    if (otherPct >= 2f) {
                        Box(
                            modifier = Modifier
                                .weight((otherPct / 100f).coerceIn(0.02f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(palette.last())
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topSlice.forEachIndexed { idx, cat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette[idx % palette.size])
                        )
                        Text(
                            text = "${cat.label(language)} ${cat.sharePct.roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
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
}

@Composable
internal fun LeakSummarySpotlightCard(
    diagnostics: SpendDiagnosticsSummary,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    val leakTotal = diagnostics.estimatedLeakTotal.takeIf { it > 0.005 }
        ?: diagnostics.leaks.sumOf { it.impactAmount }
    MengiCard(
        contentPadding = 16.dp,
        containerColor = colors.expenseSoft,
        borderColor = colors.expense.copy(alpha = 0.28f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = colors.expense,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = tr(language, "JUMLA YA UVUJAJI & HATARI", "TOTAL ESTIMATED LEAKS"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        letterSpacing = 0.55.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = colors.expense
                )
                Text(
                    text = diagFormatMoney(leakTotal, diagnostics.currency, masked),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        letterSpacing = (-0.3).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "Mianya ${diagnostics.leaks.size} imetambuliwa kutoka miamala na bili zako",
                        "${diagnostics.leaks.size} leak vectors detected across your records"
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Normal,
                    lineHeight = 18.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun RecoveryOpportunityBanner(
    diagnostics: SpendDiagnosticsSummary,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    val totalOpportunity = diagnostics.potentialRecoverableAmount + diagnostics.draftInvoicesTotal
    MengiCard(
        contentPadding = 16.dp,
        containerColor = colors.incomeSoft,
        borderColor = colors.income.copy(alpha = 0.28f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = colors.income,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = tr(language, "NAFASI YA KUOKOA & KUKUSANYA", "RECOVERY & SAVINGS UPSIDE"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        letterSpacing = 0.55.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = colors.income
                )
                Text(
                    text = diagFormatMoney(totalOpportunity, diagnostics.currency, masked),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        letterSpacing = (-0.3).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "Fuata hatua ${diagnostics.actionPlan.size} hapa chini kuboresha mtaji wako",
                        "Complete these ${diagnostics.actionPlan.size} steps below to strengthen cash reserves"
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Normal,
                    lineHeight = 18.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpendConsumerRowCard(
    item: SpendConsumerItem,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    accentColor: Color,
    rank: Int? = null
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.enableChartAnimations && perf.animationScale > 0.01f
    val shareTarget = (item.sharePct / 100f).coerceIn(0f, 1f)
    val shareFrac by animateFloatAsState(
        targetValue = shareTarget,
        animationSpec = if (animationsActive) {
            tween(perf.scaledDuration(460), easing = FastOutSlowInEasing)
        } else snap(),
        label = "consumer_share_bar_${item.id}"
    )
    val shareInt = item.sharePct.roundToInt()

    MengiCard(
        contentPadding = 16.dp,
        borderColor = if (item.isOverBudget) colors.expense.copy(alpha = 0.35f) else null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rank != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = item.label(language),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 20.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = diagFormatMoney(item.amount, currency, masked),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$shareInt%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        item.momDeltaPct?.let { delta ->
                            if (delta.isFinite() && abs(delta) >= 5.0) {
                                val up = delta > 0.0
                                Text(
                                    text = "${if (up) "+" else ""}${delta.roundToInt()}% MoM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (up) colors.expense else colors.income
                                )
                            }
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = item.flowTag(language),
                    containerColor = colors.subtleSurface,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = item.subtitle(language),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Normal,
                    color = if (item.isOverBudget) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(colors.subtleSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(shareFrac.coerceAtLeast(0.03f))
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(accentColor.copy(alpha = 0.78f), accentColor)
                            )
                        )
                )
            }
        }
    }
}

@Composable
internal fun LeakAlertCard(
    leak: MoneyLeakAlert,
    currency: String,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    val (accent, softBg, icon) = when (leak.severity) {
        InsightSeverity.ACTION -> Triple(colors.expense, colors.expenseSoft, Icons.Rounded.ErrorOutline)
        InsightSeverity.WARNING -> Triple(colors.warning, colors.warningSoft, Icons.Rounded.WarningAmber)
        InsightSeverity.POSITIVE -> Triple(colors.income, colors.incomeSoft, Icons.AutoMirrored.Rounded.TrendingUp)
        InsightSeverity.INFO -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Icons.Rounded.Info)
    }

    MengiCard(
        contentPadding = 16.dp,
        borderColor = accent.copy(alpha = 0.25f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(softBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = leak.title(language),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 20.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = softBg,
                        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = diagFormatMoney(leak.impactAmount, currency, masked),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = leak.why(language),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.5.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActionDirectiveCard(
    directive: HealthActionDirective,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    onJump: (String) -> Unit
) {
    val colors = LocalMengiColors.current
    val (accent, softBg) = when (directive.severity) {
        InsightSeverity.ACTION -> colors.expense to colors.expenseSoft
        InsightSeverity.WARNING -> colors.warning to colors.warningSoft
        InsightSeverity.POSITIVE -> colors.income to colors.incomeSoft
        InsightSeverity.INFO -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
    }
    val isTopPriority = directive.priority == 1

    val routeLabel = routeActionLabel(directive.targetRoute, language)
    val impactBadgeText = when (directive.impactKind) {
        "collect" -> tr(
            language,
            "Kusanya ~${diagFormatMoney(directive.estimatedSavingsMonthly, currency, masked)}",
            "Collect ~${diagFormatMoney(directive.estimatedSavingsMonthly, currency, masked)}"
        )
        "protect" -> tr(language, "Linda Mtaji & Data", "Protect Capital & Data")
        else -> tr(
            language,
            "Okoa ~${diagFormatMoney(directive.estimatedSavingsMonthly, currency, masked)}",
            "Save ~${diagFormatMoney(directive.estimatedSavingsMonthly, currency, masked)}"
        )
    }

    MengiCard(
        contentPadding = 16.dp,
        borderColor = if (isTopPriority) accent.copy(alpha = 0.4f) else null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isTopPriority) accent else softBg
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", directive.priority),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isTopPriority) {
                            if (colors.isDark) Color(0xFF0A0A0B) else Color.White
                        } else accent,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = directive.domain.label(language),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.3.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Text(
                        text = directive.title(language),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 21.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            val issueTag = directive.issueTag(language)
            val cutTag = directive.cutTargetTag(language)
            if (issueTag.isNotBlank() || cutTag.isNotBlank()) {
                val (issueBg, issueFg) = when (directive.severity) {
                    InsightSeverity.ACTION -> colors.expenseSoft to colors.expense
                    InsightSeverity.WARNING -> colors.warningSoft to colors.warning
                    else -> softBg to accent
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (issueTag.isNotBlank()) {
                        DiagnosticTagChip(
                            text = issueTag,
                            icon = Icons.Rounded.WarningAmber,
                            containerColor = issueBg,
                            contentColor = issueFg
                        )
                    }
                    if (cutTag.isNotBlank()) {
                        DiagnosticTagChip(
                            text = cutTag,
                            icon = Icons.Rounded.ContentCut,
                            containerColor = colors.incomeSoft,
                            contentColor = colors.income
                        )
                    }
                }
            }

            Text(
                text = directive.actionStep(language),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )

            val bulletPoints = directive.bulletPoints(language)
            if (bulletPoints.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tr(language, "Hatua za Kufuata", "Steps to Take"),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                        bulletPoints.forEach { point ->
                            DiagnosticBulletRow(
                                text = point,
                                dotColor = accent,
                                textColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.cardBorder)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                if (directive.estimatedSavingsMonthly > 0.005 || directive.impactKind == "protect") {
                    Surface(
                        shape = CircleShape,
                        color = if (directive.impactKind == "protect") MaterialTheme.colorScheme.primaryContainer else colors.incomeSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (directive.impactKind == "protect") Icons.Rounded.Shield else Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (directive.impactKind == "protect") MaterialTheme.colorScheme.onPrimaryContainer else colors.income,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = impactBadgeText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (directive.impactKind == "protect") MaterialTheme.colorScheme.onPrimaryContainer else colors.income
                            )
                        }
                    }
                }
                if (routeLabel.isNotBlank()) {
                    if (isTopPriority) {
                        Button(
                            onClick = { onJump(directive.targetRoute) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bh_action_jump_${directive.id}")
                        ) {
                            Text(
                                text = routeLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { onJump(directive.targetRoute) },
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bh_action_jump_${directive.id}")
                        ) {
                            Text(
                                text = routeLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
