package tz.mengidata.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mengidata.app.data.accounting.SpendDiagnosticsSummary
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.LocalMengiColors

@OptIn(ExperimentalMaterial3Api::class)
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

    val burnColor = when {
        diagnostics.burnRatioPct >= 95.0 -> colors.expense
        diagnostics.burnRatioPct >= 75.0 -> colors.warning
        else -> colors.income
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        containerColor = MaterialTheme.colorScheme.background,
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
                    .fillMaxHeight(0.93f)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Clean, Breathable Header Bar (Maximizes LazyColumn reading space)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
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
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tr(language, "Injini ya Data Zote & Ushauri", "Full-Data Business Advisor"),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 18.5.sp,
                                    letterSpacing = (-0.25).sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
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
                                        fontSize = 13.sp,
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
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("bh_diagnostics_close_btn")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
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
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            item(key = "diag_hero_gauge") {
                                ExecutiveHeroOverviewCard(
                                    diagnostics = diagnostics,
                                    language = language,
                                    masked = masked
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
                                        borderColor = colors.income.copy(alpha = 0.3f)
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
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = tr(language, "Hakuna uvujaji mbaya uliogunduliwa", "No major cash leaks detected"),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = tr(
                                                        language,
                                                        "Rekodi zako zina maelezo mazuri na makato yako chini ya udhibiti.",
                                                        "Your entries are well labeled and fees/micro-spend look disciplined."
                                                    ),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                                    fontWeight = FontWeight.Normal,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    lineHeight = 19.5.sp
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
