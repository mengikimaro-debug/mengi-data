package tz.mengidata.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
                    .fillMaxHeight(0.92f)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Signature Elevated Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Analytics,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tr(language, "Injini ya Data Zote & Ushauri", "Full-Data Business Advisor"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PulsingStatusDot(color = burnColor, size = 6.dp)
                                Text(
                                    text = tr(
                                        language,
                                        "Rekodi ${diagnostics.totalRecordsAnalyzed} · Moduli ${diagnostics.moduleAudits.size}",
                                        "${diagnostics.totalRecordsAnalyzed} records · ${diagnostics.moduleAudits.size} modules"
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("bh_diagnostics_close_btn")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = tr(language, "Funga", "Close"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 3-KPI Holistic Telemetry Strip with Top Accent Rules
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DiagnosticMetricPill(
                        label = tr(language, "WALLET", "WALLET"),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        value = diagFormatMoney(diagnostics.walletBalanceTotal, diagnostics.currency, masked),
                        badge = tr(language, "Matumizi $burnPctInt%", "$burnPctInt% burn"),
                        accent = burnColor,
                        badgeBg = burnBg,
                        modifier = Modifier.weight(1f)
                    )
                    DiagnosticMetricPill(
                        label = tr(language, "UVUJAJI", "LEAKS"),
                        icon = Icons.Rounded.WarningAmber,
                        value = diagFormatMoney(
                            diagnostics.estimatedLeakTotal + diagnostics.openReceivablesTotal,
                            diagnostics.currency,
                            masked
                        ),
                        badge = tr(language, "Hoja ${diagnostics.leaks.size}", "${diagnostics.leaks.size} leaks"),
                        accent = if (diagnostics.estimatedLeakTotal > 0.005 || diagnostics.leaks.isNotEmpty()) colors.expense else colors.income,
                        badgeBg = if (diagnostics.estimatedLeakTotal > 0.005 || diagnostics.leaks.isNotEmpty()) colors.expenseSoft else colors.incomeSoft,
                        modifier = Modifier.weight(1f)
                    )
                    DiagnosticMetricPill(
                        label = tr(language, "OKOA", "RECOVER"),
                        icon = Icons.Rounded.Bolt,
                        value = diagFormatMoney(
                            diagnostics.potentialRecoverableAmount + diagnostics.draftInvoicesTotal,
                            diagnostics.currency,
                            masked
                        ),
                        badge = tr(language, "Hatua ${diagnostics.actionPlan.size}", "${diagnostics.actionPlan.size} steps"),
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
                            item(key = "diag_hero_gauge") {
                                ExecutiveHeroOverviewCard(
                                    diagnostics = diagnostics,
                                    language = language,
                                    masked = masked,
                                    burnColor = burnColor
                                )
                            }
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
                                if (diagnostics.topCategories.isNotEmpty()) {
                                    item(key = "diag_spend_mix_chart") {
                                        SpendOutflowMixCard(
                                            categories = diagnostics.topCategories,
                                            totalOutflow = diagnostics.totalOutflow,
                                            currency = diagnostics.currency,
                                            language = language,
                                            masked = masked
                                        )
                                    }
                                }

                                if (diagnostics.topIncomeSources.isNotEmpty()) {
                                    item(key = "diag_inc_hdr") {
                                        DiagnosticSectionHeading(
                                            title = tr(language, "Vyanzo Vikuu vya Mapato", "Top Revenue Drivers"),
                                            count = diagnostics.topIncomeSources.size
                                        )
                                    }
                                    itemsIndexed(diagnostics.topIncomeSources, key = { _, it -> it.id }) { idx, item ->
                                        SpendConsumerRowCard(
                                            item = item,
                                            currency = diagnostics.currency,
                                            language = language,
                                            masked = masked,
                                            accentColor = colors.income,
                                            rank = idx + 1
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
                                    itemsIndexed(diagnostics.topCategories, key = { _, it -> it.id }) { idx, item ->
                                        SpendConsumerRowCard(
                                            item = item,
                                            currency = diagnostics.currency,
                                            language = language,
                                            masked = masked,
                                            accentColor = if (item.isOverBudget) colors.expense else colors.warning,
                                            rank = idx + 1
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
                                    itemsIndexed(diagnostics.topPayees, key = { _, it -> it.id }) { idx, item ->
                                        SpendConsumerRowCard(
                                            item = item,
                                            currency = diagnostics.currency,
                                            language = language,
                                            masked = masked,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            rank = idx + 1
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
                                    MengiCard(
                                        contentPadding = 16.dp,
                                        borderColor = colors.income.copy(alpha = 0.35f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.incomeSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Verified,
                                                    contentDescription = null,
                                                    tint = colors.income,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = tr(language, "Hakuna uvujaji mbaya uliogunduliwa", "No major cash leaks detected"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = tr(
                                                        language,
                                                        "Rekodi zako zina maelezo mazuri na makato yako chini ya udhibiti.",
                                                        "Your entries are well labeled and fees/micro-spend look disciplined."
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    lineHeight = 18.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                item(key = "diag_leak_spotlight") {
                                    LeakSummarySpotlightCard(
                                        diagnostics = diagnostics,
                                        language = language,
                                        masked = masked
                                    )
                                }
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
                                if (diagnostics.potentialRecoverableAmount + diagnostics.draftInvoicesTotal > 0.005) {
                                    item(key = "diag_recovery_spotlight") {
                                        RecoveryOpportunityBanner(
                                            diagnostics = diagnostics,
                                            language = language,
                                            masked = masked
                                        )
                                    }
                                }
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
private fun ExecutiveHeroOverviewCard(
    diagnostics: SpendDiagnosticsSummary,
    language: AppLanguage,
    masked: Boolean,
    burnColor: Color
) {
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
        tween<Float>(durationMillis = perf.scaledDuration(600), easing = FastOutSlowInEasing)
    } else {
        snap()
    }
    val keptFrac by animateFloatAsState(keptTarget, animSpec, label = "diag_hero_kept")
    val coreFrac by animateFloatAsState(coreTarget, animSpec, label = "diag_hero_core")
    val leakFrac by animateFloatAsState(leakTarget, animSpec, label = "diag_hero_leak")

    val burnInt = diagnostics.burnRatioPct.roundToInt()
    val netRetained = incomeVal - outflowVal
    val heroTint = when {
        diagnostics.burnRatioPct >= 95.0 -> Color(0xFFB3193B)
        diagnostics.burnRatioPct >= 75.0 -> Color(0xFFC27215)
        else -> Color(0xFF137A56)
    }
    val burnVerdict = when {
        diagnostics.burnRatioPct >= 95.0 -> tr(language, "Hatari · $burnInt%", "Critical · $burnInt%")
        diagnostics.burnRatioPct >= 75.0 -> tr(language, "Tahadhari · $burnInt%", "Caution · $burnInt%")
        else -> tr(language, "Salama · $burnInt%", "Healthy · $burnInt%")
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF16181E),
        border = BorderStroke(1.dp, heroTint.copy(alpha = 0.48f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(22.dp))
            ) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val washCenter = Offset(size.width * 0.90f, size.height * 0.20f)
                val washRadius = (size.width * 0.65f).coerceAtLeast(16f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(heroTint.copy(alpha = 0.34f), Color.Transparent),
                        center = washCenter,
                        radius = washRadius
                    ),
                    center = washCenter,
                    radius = washRadius
                )
                val lineW = (size.width * 0.42f).coerceAtLeast(24f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(heroTint.copy(alpha = 0.9f), Color.Transparent),
                        startX = 20.dp.toPx(),
                        endX = 20.dp.toPx() + lineW
                    ),
                    start = Offset(20.dp.toPx(), 1.dp.toPx()),
                    end = Offset(20.dp.toPx() + lineW, 1.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val step = 16.dp.toPx()
                val dotColor = Color.White.copy(alpha = 0.045f)
                var y = 16.dp.toPx()
                while (y < size.height - 12.dp.toPx()) {
                    var x = size.width * 0.56f
                    while (x < size.width - 14.dp.toPx()) {
                        drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "HALI YA MZUNGUKO WA PESA", "CASHFLOW & BURN GAUGE"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFD5D7E0)
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(0.9.dp, heroTint.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = burnVerdict,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFFFFFF),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                // 3-Column Financial Snapshot inside Hero Banner
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroDiagStat(
                        label = tr(language, "Mapato", "Inflow"),
                        value = diagFormatMoney(incomeVal, diagnostics.currency, masked),
                        valueColor = Color(0xFF7AE2B5),
                        modifier = Modifier.weight(1f)
                    )
                    HeroDiagStat(
                        label = tr(language, "Matumizi", "Outflow"),
                        value = diagFormatMoney(outflowVal, diagnostics.currency, masked),
                        valueColor = Color(0xFFFFA5B5),
                        modifier = Modifier.weight(1f)
                    )
                    HeroDiagStat(
                        label = tr(language, "Salio Halisi", "Net Flow"),
                        value = diagFormatMoney(netRetained, diagnostics.currency, masked),
                        valueColor = if (netRetained >= 0.0) Color(0xFFFFFFFF) else Color(0xFFFF889C),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Multi-segment Animated Burn & Leak Proportion Bar
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(1.5.dp),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroDotLegend(color = Color(0xFF5EE2A8), label = tr(language, "Imebaki", "Kept"))
                        HeroDotLegend(color = Color(0xFFE8B862), label = tr(language, "Uendeshaji", "Core Spend"))
                        HeroDotLegend(color = Color(0xFFF25C7A), label = tr(language, "Uvujaji", "Leaks"))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroDiagStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = Color(0xBF0E1014),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFFBEC3CF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeroDotLegend(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = Color(0xFFD5D7E0),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpendOutflowMixCard(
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

    MengiCard(contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.warningSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PieChart,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = tr(language, "Mgawanyo wa Matumizi", "Outflow Distribution"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = diagFormatMoney(totalOutflow, currency, masked),
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Segmented Horizontal Distribution Track
            Surface(
                shape = CircleShape,
                color = colors.subtleSurface,
                border = BorderStroke(0.8.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topSlice.forEachIndexed { idx, cat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette[idx % palette.size])
                        )
                        Text(
                            text = "${cat.label(language)} ${cat.sharePct.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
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
private fun LeakSummarySpotlightCard(
    diagnostics: SpendDiagnosticsSummary,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    val leakTotal = diagnostics.estimatedLeakTotal.takeIf { it > 0.005 }
        ?: diagnostics.leaks.sumOf { it.impactAmount }
    MengiCard(
        contentPadding = 14.dp,
        containerColor = colors.expenseSoft,
        borderColor = colors.expense.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = colors.expense,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tr(language, "JUMLA YA UVUJAJI & HATARI", "TOTAL ESTIMATED LEAKS"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.expense
                )
                Text(
                    text = diagFormatMoney(leakTotal, diagnostics.currency, masked),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "Mianya ${diagnostics.leaks.size} imetambuliwa kutoka miamala na bili zako",
                        "${diagnostics.leaks.size} leak vectors detected across your records"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecoveryOpportunityBanner(
    diagnostics: SpendDiagnosticsSummary,
    language: AppLanguage,
    masked: Boolean
) {
    val colors = LocalMengiColors.current
    val totalOpportunity = diagnostics.potentialRecoverableAmount + diagnostics.draftInvoicesTotal
    MengiCard(
        contentPadding = 14.dp,
        containerColor = colors.incomeSoft,
        borderColor = colors.income.copy(alpha = 0.38f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = colors.income,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tr(language, "NAFASI YA KUOKOA & KUKUSANYA", "RECOVERY & SAVINGS UPSIDE"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.income
                )
                Text(
                    text = diagFormatMoney(totalOpportunity, diagnostics.currency, masked),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "Fuata hatua ${diagnostics.actionPlan.size} hapa chini kuboresha mtaji wako",
                        "Complete these ${diagnostics.actionPlan.size} steps below to strengthen cash reserves"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                icon = Icons.Rounded.LocalFireDepartment,
                text = drainLine,
                accent = colors.warning,
                softBg = colors.warningSoft,
                onClick = { onSelectTab(1) },
                testTag = "bh_brief_drain_row"
            )
            ExecutiveBriefRow(
                badge = tr(language, "WAPI INAPOTEA", "WHERE IT LEAKS"),
                icon = if (topLeak != null) Icons.Rounded.WarningAmber else Icons.Rounded.Shield,
                text = leakLine,
                accent = if (topLeak != null) colors.expense else colors.income,
                softBg = if (topLeak != null) colors.expenseSoft else colors.incomeSoft,
                onClick = { onSelectTab(2) },
                testTag = "bh_brief_leak_row"
            )
            ExecutiveBriefRow(
                badge = tr(language, "NINI KIFANYIKE", "WHAT TO DO"),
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
    val colors = LocalMengiColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = colors.subtleSurface,
        border = BorderStroke(0.9.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            letterSpacing = 0.65.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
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
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = domainIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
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
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        maxLines = 1
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = softBg,
                    border = BorderStroke(0.75.dp, accent.copy(alpha = 0.28f))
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(accent)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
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
    icon: ImageVector,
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
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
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
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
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
        contentPadding = 13.dp,
        borderColor = if (item.isOverBudget) colors.expense.copy(alpha = 0.4f) else null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        if (rank != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accentColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "#$rank",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = item.label(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(
                            text = item.flowTag(language),
                            containerColor = colors.subtleSurface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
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
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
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
                            fontWeight = FontWeight.ExtraBold,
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

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        shadowElevation = if (colors.isDark) 2.dp else 2.5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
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
                            color = softBg,
                            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = diagFormatMoney(leak.impactAmount, currency, masked),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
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
        contentPadding = 14.dp,
        borderColor = if (isTopPriority) accent.copy(alpha = 0.42f) else null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (isTopPriority) accent else softBg
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", directive.priority),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isTopPriority) {
                            if (colors.isDark) Color(0xFF0A0A0B) else Color.White
                        } else accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = directive.domain.label(language),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                        fontWeight = FontWeight.Bold,
                        color = accent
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
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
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
}
