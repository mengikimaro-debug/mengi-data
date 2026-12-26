package tz.mengidata.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun diagFormatMoney(amount: Double, currency: String, masked: Boolean): String =
    if (masked) "••••" else FormatUtils.formatCompactMoney(amount, currency)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BusinessHealthDiagnosticsSheet(
    diagnostics: SpendDiagnosticsSummary,
    language: AppLanguage,
    masked: Boolean = false,
    initialTab: Int = 0,
    onNavigateModule: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    val burnPctInt = diagnostics.burnRatioPct.roundToInt()
    val burnColor = when {
        diagnostics.burnRatioPct >= 95.0 -> colors.expense
        diagnostics.burnRatioPct >= 75.0 -> colors.warning
        else -> colors.income
    }
    val burnBg = when {
        diagnostics.burnRatioPct >= 95.0 -> colors.expenseSoft
        diagnostics.burnRatioPct >= 75.0 -> colors.warningSoft
        else -> colors.incomeSoft
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = { ReUiSheetDragHandle() }
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 780.dp)
                    .fillMaxHeight(0.91f)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Analytics,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Injini ya Data Zote & Ushauri", "Full-Data Business Advisor"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr(
                                    language,
                                    "Rekodi ${diagnostics.totalRecordsAnalyzed} zimechambuliwa · Moduli ${diagnostics.moduleAudits.size}",
                                    "${diagnostics.totalRecordsAnalyzed} records analyzed · ${diagnostics.moduleAudits.size} modules"
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("bh_diagnostics_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close")
                        )
                    }
                }

                // 3-KPI Holistic Telemetry Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DiagnosticMetricPill(
                        label = tr(language, "WALLET / MKONONI", "WALLET BALANCE"),
                        value = diagFormatMoney(diagnostics.walletBalanceTotal, diagnostics.currency, masked),
                        badge = tr(language, "Matumizi $burnPctInt%", "$burnPctInt% burn rate"),
                        accent = burnColor,
                        badgeBg = burnBg,
                        modifier = Modifier.weight(1f)
                    )
                    DiagnosticMetricPill(
                        label = tr(language, "UVUJAJI & MADAI", "LEAKS & DUE"),
                        value = diagFormatMoney(
                            diagnostics.estimatedLeakTotal + diagnostics.openReceivablesTotal,
                            diagnostics.currency,
                            masked
                        ),
                        badge = tr(language, "Hoja ${diagnostics.leaks.size}", "${diagnostics.leaks.size} leaks"),
                        accent = if (diagnostics.estimatedLeakTotal > 0.005) colors.warning else colors.income,
                        badgeBg = if (diagnostics.estimatedLeakTotal > 0.005) colors.warningSoft else colors.incomeSoft,
                        modifier = Modifier.weight(1f)
                    )
                    DiagnosticMetricPill(
                        label = tr(language, "OKOA / KUSANYA", "RECOVER / SAVE"),
                        value = diagFormatMoney(
                            diagnostics.potentialRecoverableAmount + diagnostics.draftInvoicesTotal,
                            diagnostics.currency,
                            masked
                        ),
                        badge = tr(language, "Ushauri ${diagnostics.actionPlan.size}", "${diagnostics.actionPlan.size} actions"),
                        accent = colors.income,
                        badgeBg = colors.incomeSoft,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 4-Section Full-Data Advisor Switcher
                OneUiSegmentedTabs(
                    options = listOf(
                        tr(language, "Data Zote", "All Data"),
                        tr(language, "Mzunguko", "Drivers"),
                        tr(language, "Uvujaji", "Leaks"),
                        tr(language, "Ushauri", "Advice")
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    testTags = listOf(
                        "bh_diag_tab_all_data",
                        "bh_diag_tab_consumers",
                        "bh_diag_tab_leaks",
                        "bh_diag_tab_actions"
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bh_diagnostics_list"),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            item(key = "diag_exec_brief") {
                                ExecutiveDiagnosticBriefCard(
                                    diagnostics = diagnostics,
                                    language = language,
                                    masked = masked,
                                    onSelectTab = { selectedTab = it }
                                )
                            }
                            if (diagnostics.moduleAudits.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.Analytics,
                                        title = tr(language, "Ongeza data kuanza uchambuzi wa moduli zote", "Add records to audit all modules")
                                    )
                                }
                            } else {
                                item(key = "diag_all_modules_hdr") {
                                    DiagnosticSectionHeading(
                                        title = tr(language, "Uchambuzi wa Kila Sehemu ya Mfumo", "Cross-App Full Data Audit"),
                                        count = diagnostics.moduleAudits.size
                                    )
                                }
                                items(diagnostics.moduleAudits, key = { it.domain.name }) { audit ->
                                    ModuleAuditCard(
                                        audit = audit,
                                        language = language,
                                        masked = masked,
                                        onJump = { route ->
                                            onDismiss()
                                            onNavigateModule(route)
                                        }
                                    )
                                }
                            }
                        }

                        1 -> {
                            if (diagnostics.topIncomeSources.isEmpty() && diagnostics.topCategories.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.Payments,
                                        title = tr(language, "Hakuna miamala ya mzunguko iliyorekodiwa", "No cashflow entries recorded yet")
                                    )
                                }
                            } else {
                                if (diagnostics.topIncomeSources.isNotEmpty()) {
                                    item(key = "diag_inc_hdr") {
                                        DiagnosticSectionHeading(
                                            title = tr(language, "Vyanzo Vikuu vya Mapato", "Top Revenue Drivers"),
                                            count = diagnostics.topIncomeSources.size
                                        )
                                    }
                                    items(diagnostics.topIncomeSources, key = { it.id }) { item ->
                                        SpendConsumerRowCard(
                                            item = item,
                                            currency = diagnostics.currency,
                                            language = language,
                                            masked = masked,
                                            accentColor = colors.income
                                        )
                                    }
                                }

                                if (diagnostics.topCategories.isNotEmpty()) {
                                    item(key = "diag_cats_hdr") {
                                        Spacer(Modifier.height(4.dp))
                                        DiagnosticSectionHeading(
                                            title = tr(language, "Kategoria Zinazokula Pesa Nyingi", "Categories Eating the Most Cash"),
                                            count = diagnostics.topCategories.size
                                        )
                                    }
                                    items(diagnostics.topCategories, key = { it.id }) { item ->
                                        SpendConsumerRowCard(
                                            item = item,
                                            currency = diagnostics.currency,
                                            language = language,
                                            masked = masked,
                                            accentColor = if (item.isOverBudget) colors.expense else colors.warning
                                        )
                                    }
                                }

                                if (diagnostics.topPayees.isNotEmpty()) {
                                    item(key = "diag_payees_hdr") {
                                        Spacer(Modifier.height(4.dp))
                                        DiagnosticSectionHeading(
                                            title = tr(language, "Wapokeaji / Vitu Vinavyotumia Zaidi", "Top Cash Destinations & Items"),
                                            count = diagnostics.topPayees.size
                                        )
                                    }
                                    items(diagnostics.topPayees, key = { it.id }) { item ->
                                        SpendConsumerRowCard(
                                            item = item,
                                            currency = diagnostics.currency,
                                            language = language,
                                            masked = masked,
                                            accentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                if (diagnostics.flowBuckets.isNotEmpty()) {
                                    item(key = "diag_flows_hdr") {
                                        Spacer(Modifier.height(4.dp))
                                        DiagnosticSectionHeading(
                                            title = tr(language, "Mgawanyo wa Mkondo wa Pesa", "Outflow Mix by Channel"),
                                            count = diagnostics.flowBuckets.size
                                        )
                                    }
                                    items(diagnostics.flowBuckets, key = { it.id }) { item ->
                                        SpendConsumerRowCard(
                                            item = item,
                                            currency = diagnostics.currency,
                                            language = language,
                                            masked = masked,
                                            accentColor = colors.savings
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (diagnostics.leaks.isEmpty()) {
                                item(key = "diag_no_leaks") {
                                    MengiCard(contentPadding = 16.dp) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.incomeSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = colors.income
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tr(language, "Hakuna uvujaji mbaya uliogunduliwa", "No major cash leaks detected"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = tr(
                                                        language,
                                                        "Rekodi zako zina maelezo mazuri na makato yako chini ya udhibiti.",
                                                        "Your entries are well labeled and fees/micro-spend look disciplined."
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                item(key = "diag_leaks_hdr") {
                                    DiagnosticSectionHeading(
                                        title = tr(language, "Wapi Pesa Inapotea Bila Sababu", "Where Money Is Leaking"),
                                        count = diagnostics.leaks.size
                                    )
                                }
                                items(diagnostics.leaks, key = { it.id }) { leak ->
                                    LeakAlertCard(
                                        leak = leak,
                                        currency = diagnostics.currency,
                                        language = language,
                                        masked = masked
                                    )
                                }
                            }
                        }

                        else -> {
                            if (diagnostics.actionPlan.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.Bolt,
                                        title = tr(language, "Rekodi data kupata ushauri wa hatua", "Add data to generate advisory steps")
                                    )
                                }
                            } else {
                                item(key = "diag_actions_hdr") {
                                    DiagnosticSectionHeading(
                                        title = tr(language, "Ushauri & Mpango wa Hatua", "Personalized Advisory & Action Plan"),
                                        count = diagnostics.actionPlan.size
                                    )
                                }
                                items(diagnostics.actionPlan, key = { it.id }) { action ->
                                    ActionDirectiveCard(
                                        directive = action,
                                        currency = diagnostics.currency,
                                        language = language,
                                        masked = masked,
                                        onJump = { route ->
                                            onDismiss()
                                            onNavigateModule(route)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExecutiveDiagnosticBriefCard(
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
                tr(language, " (Juu: ${diagnostics.topPayeeName} · $pAmt)", " (Top: ${diagnostics.topPayeeName} · $pAmt)")
            } else ""
            tr(
                language,
                "'$topCatLabel' inakula $pct% ($amt)$payeeSuffix.",
                "'$topCatLabel' eats $pct% ($amt)$payeeSuffix."
            )
        }
        else -> tr(
            language,
            "Bado hakuna matumizi makubwa yaliyorekodiwa kwenye kipindi hiki.",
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
            "Hakuna pesa inayopotea bila sababu (hakuna makato makubwa wala 'Mengineyo' bila maelezo).",
            "No unexplained cash leaks found across fees, blind entries, or micro-spend."
        )
    }

    val actionLine = when {
        topAction != null -> "${topAction.title(language)} — ${topAction.actionStep(language)}"
        else -> tr(
            language,
            "Rekodi mapato na matumizi kila siku kupata mwongozo wa kuokoa mtaji.",
            "Keep logging daily entries to receive targeted saving actions."
        )
    }

    MengiCard(contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(
                text = tr(language, "Mwongozo wa Haraka wa Injini", "Engine Quick Diagnosis"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            ExecutiveBriefRow(
                badge = tr(language, "KINACHOKULA PESA", "EATING CASH"),
                text = drainLine,
                accent = colors.warning,
                softBg = colors.warningSoft,
                onClick = { onSelectTab(1) },
                testTag = "bh_brief_drain_row"
            )
            ExecutiveBriefRow(
                badge = tr(language, "WAPI INAPOTEA", "WHERE IT LEAKS"),
                text = leakLine,
                accent = if (topLeak != null) colors.expense else colors.income,
                softBg = if (topLeak != null) colors.expenseSoft else colors.incomeSoft,
                onClick = { onSelectTab(2) },
                testTag = "bh_brief_leak_row"
            )
            ExecutiveBriefRow(
                badge = tr(language, "NINI KIFANYIKE", "WHAT TO DO"),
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
    text: String,
    accent: Color,
    softBg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalMengiColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.subtleSurface,
        border = BorderStroke(0.8.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Surface(shape = CircleShape, color = softBg) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            letterSpacing = 0.5.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 17.sp
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ModuleAuditCard(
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

    MengiCard(contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = domainIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = audit.title(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (masked) "••••" else audit.headlineValue,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = softBg
                ) {
                    Text(
                        text = audit.statusLabel(language),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = audit.finding(language),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 18.sp
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.subtleSurface,
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp).padding(top = 1.dp)
                    )
                    Text(
                        text = audit.advice(language),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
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
                            style = MaterialTheme.typography.labelMedium,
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
private fun DiagnosticMetricPill(
    label: String,
    value: String,
    badge: String,
    accent: Color,
    badgeBg: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalMengiColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.subtleSurface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.6.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = CircleShape,
                color = badgeBg
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun DiagnosticSectionHeading(
    title: String,
    count: Int
) {
    val colors = LocalMengiColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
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
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun SpendConsumerRowCard(
    item: SpendConsumerItem,
    currency: String,
    language: AppLanguage,
    masked: Boolean,
    accentColor: Color
) {
    val colors = LocalMengiColors.current
    val shareFrac = (item.sharePct / 100f).coerceIn(0f, 1f)
    val shareInt = item.sharePct.roundToInt()

    MengiCard(contentPadding = 13.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.label(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = item.flowTag(language),
                            containerColor = colors.subtleSurface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = item.subtitle(language),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = if (item.isOverBudget) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = diagFormatMoney(item.amount, currency, masked),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$shareInt%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        item.momDeltaPct?.let { delta ->
                            if (delta.isFinite() && abs(delta) >= 5.0) {
                                val up = delta > 0.0
                                Text(
                                    text = "${if (up) "+" else ""}${delta.roundToInt()}% MoM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = if (up) colors.expense else colors.income
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.subtleSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(shareFrac.coerceAtLeast(0.03f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun LeakAlertCard(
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

    MengiCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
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
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = leak.title(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = softBg
                    ) {
                        Text(
                            text = diagFormatMoney(leak.impactAmount, currency, masked),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = leak.why(language),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionDirectiveCard(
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

    MengiCard(contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = softBg
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", directive.priority),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = directive.domain.label(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = directive.title(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = directive.actionStep(language),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            HorizontalDivider(color = colors.cardBorder)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (directive.estimatedSavingsMonthly > 0.005 || directive.impactKind == "protect") {
                    Surface(
                        shape = CircleShape,
                        color = if (directive.impactKind == "protect") MaterialTheme.colorScheme.primaryContainer else colors.incomeSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (directive.impactKind == "protect") Icons.Rounded.Shield else Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (directive.impactKind == "protect") MaterialTheme.colorScheme.onPrimaryContainer else colors.income,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = impactBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (directive.impactKind == "protect") MaterialTheme.colorScheme.onPrimaryContainer else colors.income
                            )
                        }
                    }
                }
                if (routeLabel.isNotBlank()) {
                    FilledTonalButton(
                        onClick = { onJump(directive.targetRoute) },
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("bh_action_jump_${directive.id}")
                    ) {
                        Text(
                            text = routeLabel,
                            style = MaterialTheme.typography.labelMedium,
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
