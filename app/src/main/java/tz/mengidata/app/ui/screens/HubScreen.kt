package tz.mengidata.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.components.MengiMotion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.PartySummary
import tz.mengidata.app.data.accounting.SavingsGoalHistorySummary
import tz.mengidata.app.data.accounting.SavingsRecordEngine
import tz.mengidata.app.data.accounting.SavingsVaultPeriodBreakdown
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AnimatedMetricProgressBar
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.HeroDashboardCard
import tz.mengidata.app.ui.components.HeroDashboardEyebrow
import tz.mengidata.app.ui.components.HeroStatusCapsule
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.OneUiDialogShape
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.OneUiFloatingFab
import tz.mengidata.app.ui.components.OneUiScreenHeader
import tz.mengidata.app.ui.components.OneUiSheetShape
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.ReUiButtonShape
import tz.mengidata.app.ui.components.ReUiSheetDragHandle
import tz.mengidata.app.ui.components.RecognizedNameSuggestionsBar
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.UniqueHandleStatusBar
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.heroDashboardBrush

private val SAVINGS_WALLET_CHANNELS = listOf("M-Pesa", "Cash", "Tigo Pesa", "Airtel Money", "Bank")

private fun savingsWalletChannelLabel(channel: String, language: AppLanguage): String = when (channel) {
    "Cash" -> tr(language, "Taslimu", "Cash")
    "Bank" -> tr(language, "Benki", "Bank")
    else -> channel
}

private fun lastMonthEndIso(): String {
    val firstOfCurrentMonth = "${FormatUtils.currentMonthKey()}-01"
    return FormatUtils.addDaysIso(firstOfCurrentMonth, -1)
}

@Composable
fun HubScreen(
    savingsGoals: List<SavingsGoalEntity>,
    savingsLogs: List<SavingsLogEntity>,
    knownParties: List<PartySummary> = emptyList(),
    selectedPeriod: PeriodFilter = PeriodFilter.MONTH,
    selectedPastMonthKey: String = FormatUtils.previousMonthKey(),
    onSelectPeriod: (PeriodFilter) -> Unit = {},
    onSelectPastMonth: (String) -> Unit = {},
    currency: String,
    language: AppLanguage,
    onSaveGoal: (goal: SavingsGoalEntity, syncWithWallet: Boolean, walletMethod: String, initialDateIso: String) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onRecordSavingsTxn: (
        goalId: String,
        type: String,
        amount: Double,
        note: String,
        partyName: String,
        syncWithWallet: Boolean,
        walletMethod: String,
        dateIso: String
    ) -> Unit,
    onExportSavingsCsv: () -> Unit
) {
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var showGoalEditor by remember { mutableStateOf(false) }
    var txnTarget by remember { mutableStateOf<Pair<SavingsGoalEntity, String>?>(null) }
    var logsGoalId by remember { mutableStateOf<String?>(null) }
    var deleteGoalId by remember { mutableStateOf<String?>(null) }
    var blockedDeleteGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var goalFilter by rememberSaveable { mutableStateOf("all") }
    var showAllPastMonthsTogether by rememberSaveable(selectedPastMonthKey) { mutableStateOf(false) }

    val periodMode = when (selectedPeriod) {
        PeriodFilter.ALL -> "all"
        PeriodFilter.LAST_MONTHS -> "past_months"
        else -> "this_month"
    }
    val effectivePastMonthKey = if (showAllPastMonthsTogether) {
        ""
    } else {
        FormatUtils.resolvePastMonthKey(selectedPastMonthKey)
    }

    val colors = LocalMengiColors.current
    val todayIso = remember { FormatUtils.todayIso() }
    val currentMonthKey = remember(todayIso) { FormatUtils.monthKey(todayIso) }
    val currentMonthLabel = remember(currentMonthKey, language) {
        FormatUtils.monthYearLabel(currentMonthKey, language)
    }

    val vaultBreakdown = remember(savingsGoals, savingsLogs, periodMode, effectivePastMonthKey, todayIso) {
        SavingsRecordEngine.summarizeVaultByPeriod(
            goals = savingsGoals,
            allLogs = savingsLogs,
            periodMode = periodMode,
            selectedPastMonthKey = effectivePastMonthKey,
            referenceDateIso = todayIso
        )
    }
    val pastMonthChoices = remember(vaultBreakdown.availablePastMonthKeys) {
        if (vaultBreakdown.availablePastMonthKeys.isNotEmpty()) {
            vaultBreakdown.availablePastMonthKeys
        } else {
            listOf(FormatUtils.previousMonthKey())
        }
    }
    val summaryByGoalId = remember(savingsGoals, savingsLogs, todayIso) {
        savingsGoals.associate { goal ->
            goal.id to SavingsRecordEngine.summarizeGoalHistory(goal, savingsLogs, todayIso)
        }
    }
    val activeGoalsCount = remember(savingsGoals) {
        savingsGoals.count { !SavingsRecordEngine.isGoalCompleted(it) }
    }
    val completedGoalsCount = remember(savingsGoals) {
        savingsGoals.count { SavingsRecordEngine.isGoalCompleted(it) }
    }
    val filteredGoals = remember(savingsGoals, goalFilter) {
        when (goalFilter) {
            "active" -> savingsGoals.filter { !SavingsRecordEngine.isGoalCompleted(it) }
            "done" -> savingsGoals.filter { SavingsRecordEngine.isGoalCompleted(it) }
            else -> savingsGoals
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                OneUiScreenHeader(
                    title = tr(language, "Akiba", "Savings"),
                    trailing = {
                        FilledTonalButton(
                            onClick = onExportSavingsCsv,
                            shape = CircleShape,
                            modifier = Modifier.testTag("savings_export_csv_btn")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(tr(language, "Akiba CSV", "Savings CSV"), maxLines = 1)
                        }
                    }
                )
            }

            item(key = "savings_period_selector") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "this_month" to tr(language, "Mwezi Huu ($currentMonthLabel)", "This Month ($currentMonthLabel)"),
                            "past_months" to tr(language, "Miezi Iliyopita", "Previous Months"),
                            "all" to tr(language, "Jumla Yote", "All Time")
                        ).forEach { (mode, label) ->
                            val selected = periodMode == mode
                            Surface(
                                onClick = {
                                    when (mode) {
                                        "this_month" -> {
                                            showAllPastMonthsTogether = false
                                            onSelectPeriod(PeriodFilter.MONTH)
                                        }
                                        "past_months" -> {
                                            showAllPastMonthsTogether = false
                                            onSelectPeriod(PeriodFilter.LAST_MONTHS)
                                        }
                                        else -> {
                                            showAllPastMonthsTogether = false
                                            onSelectPeriod(PeriodFilter.ALL)
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder
                                ),
                                tonalElevation = 0.dp,
                                shadowElevation = if (selected || colors.isDark) 0.dp else 1.5.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("savings_period_$mode")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    if (periodMode == "past_months") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pastMonthChoices.forEach { monthKey ->
                                val isSelected = !showAllPastMonthsTogether && effectivePastMonthKey == monthKey
                                Surface(
                                    onClick = {
                                        showAllPastMonthsTogether = false
                                        onSelectPastMonth(monthKey)
                                    },
                                    shape = CircleShape,
                                    color = if (isSelected) colors.savingsSoft else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) colors.savings else colors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("savings_past_month_$monthKey")
                                ) {
                                    Text(
                                        text = FormatUtils.monthYearLabel(monthKey, language),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.savings else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            val allPastSelected = showAllPastMonthsTogether
                            Surface(
                                onClick = { showAllPastMonthsTogether = true },
                                shape = CircleShape,
                                color = if (allPastSelected) colors.savingsSoft else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (allPastSelected) colors.savings else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("savings_past_month_all")
                            ) {
                                Text(
                                    text = tr(language, "Miezi Yote Iliyopita", "All Past Months"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (allPastSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (allPastSelected) colors.savings else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "savings_summary") {
                PremiumReveal(delayMillis = 0) {
                    OneUiSavingsVaultSummaryCard(
                        goals = savingsGoals,
                        vaultBreakdown = vaultBreakdown,
                        periodMode = periodMode,
                        selectedPastMonthKey = effectivePastMonthKey,
                        activeGoalsCount = activeGoalsCount,
                        completedGoalsCount = completedGoalsCount,
                        currency = currency,
                        language = language
                    )
                }
            }

            if (savingsGoals.isNotEmpty()) {
                item(key = "savings_filters") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "${tr(language, "Zote", "All")} (${savingsGoals.size})",
                            "active" to "${tr(language, "Zinaendelea", "In Progress")} ($activeGoalsCount)",
                            "done" to "${tr(language, "Zimekamilika", "Completed")} ($completedGoalsCount)"
                        ).forEach { (key, label) ->
                            val selected = goalFilter == key
                            Surface(
                                onClick = { goalFilter = key },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder
                                ),
                                tonalElevation = 0.dp,
                                shadowElevation = if (selected || colors.isDark) 0.dp else 1.5.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("savings_filter_$key")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (filteredGoals.isEmpty()) {
                item(key = "empty_savings") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Savings,
                        title = tr(language, "Hakuna malengo ya akiba", "No savings goals"),
                        actionLabel = tr(language, "Ongeza Lengo", "Add Goal"),
                        onAction = {
                            editingGoal = null
                            showGoalEditor = true
                        }
                    )
                }
            } else {
                items(
                    items = filteredGoals,
                    key = { it.id },
                    contentType = { "savings_goal_card" }
                ) { goal ->
                    val goalSummary = summaryByGoalId[goal.id]
                        ?: SavingsRecordEngine.summarizeGoalHistory(goal, emptyList(), todayIso)
                    val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                    OneUiSavingsGoalCard(
                        goal = goal,
                        historySummary = goalSummary,
                        periodMode = periodMode,
                        selectedPastMonthKey = effectivePastMonthKey,
                        todayIso = todayIso,
                        currency = currency,
                        language = language,
                        modifier = Modifier.animateItem(
                            fadeInSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null,
                            placementSpec = if (listAnimOn) MengiMotion.listPlacementSpring() else null,
                            fadeOutSpec = if (listAnimOn) MengiMotion.listFadeSpring() else null
                        ),
                        onDeposit = { txnTarget = goal to "deposit" },
                        onWithdraw = { txnTarget = goal to "withdraw" },
                        onHistory = { logsGoalId = goal.id },
                        onEdit = {
                            editingGoal = goal
                            showGoalEditor = true
                        },
                        onDelete = {
                            if (goalSummary.canDelete) {
                                deleteGoalId = goal.id
                            } else {
                                blockedDeleteGoal = goal
                            }
                        }
                    )
                }
            }
        }

        OneUiFloatingFab(
            icon = Icons.Rounded.Add,
            contentDescription = tr(language, "Lengo jipya la akiba", "New savings goal"),
            onClick = {
                editingGoal = null
                showGoalEditor = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 96.dp)
                .testTag("hub_add_fab")
        )
    }

    if (showGoalEditor) {
        SavingsGoalEditorSheet(
            initial = editingGoal,
            existingGoals = savingsGoals,
            knownParties = knownParties,
            currency = currency,
            language = language,
            onDismiss = { showGoalEditor = false; editingGoal = null },
            onSave = { goal, syncWithWallet, walletMethod, initialDateIso ->
                onSaveGoal(goal, syncWithWallet, walletMethod, initialDateIso)
                showGoalEditor = false
                editingGoal = null
            }
        )
    }

    txnTarget?.let { (goal, type) ->
        SavingsTransactionDialog(
            goal = goal,
            type = type,
            knownParties = knownParties,
            currency = currency,
            language = language,
            onDismiss = { txnTarget = null },
            onSubmit = { amount, note, partyName, syncWithWallet, walletMethod, dateIso ->
                onRecordSavingsTxn(goal.id, type, amount, note, partyName, syncWithWallet, walletMethod, dateIso)
                txnTarget = null
            }
        )
    }

    logsGoalId?.let { goalId ->
        val liveGoal = savingsGoals.firstOrNull { it.id == goalId }
        if (liveGoal != null) {
            val historySummary = summaryByGoalId[liveGoal.id]
                ?: SavingsRecordEngine.summarizeGoalHistory(liveGoal, savingsLogs, todayIso)
            SavingsHistorySheet(
                goal = liveGoal,
                historySummary = historySummary,
                currentMonthKey = currentMonthKey,
                currency = currency,
                language = language,
                onDismiss = { logsGoalId = null }
            )
        } else {
            logsGoalId = null
        }
    }

    blockedDeleteGoal?.let { goal ->
        val summary = summaryByGoalId[goal.id]
            ?: SavingsRecordEngine.summarizeGoalHistory(goal, savingsLogs)
        val colors = LocalMengiColors.current
        Dialog(
            onDismissRequest = { blockedDeleteGoal = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = OneUiDialogShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 390.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr(language, "Rekodi za Akiba Zinalindwa", "Savings Records Protected"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            language,
                            "Kwenye akiba, rekodi za nyuma (${summary.recordCount}) za \"${goal.title}\" lazima zibaki hadi lengo la ${FormatUtils.formatMoney(goal.targetAmount, currency)} litakapokamilika. Bado ${FormatUtils.formatMoney(summary.remainingAmount, currency)}.",
                            "Past savings records (${summary.recordCount}) for \"${goal.title}\" must remain until the goal target of ${FormatUtils.formatMoney(goal.targetAmount, currency)} is completed. ${FormatUtils.formatMoney(summary.remainingAmount, currency)} remaining."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = colors.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { blockedDeleteGoal = null },
                            shape = ReUiButtonShape,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(48.dp)
                        ) {
                            Text(tr(language, "Sawa", "OK"), fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                blockedDeleteGoal = null
                                logsGoalId = goal.id
                            },
                            shape = ReUiButtonShape,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("blocked_delete_view_history_btn")
                        ) {
                            Text(tr(language, "Angalia Rekodi", "View Records"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    deleteGoalId?.let { id ->
        ConfirmActionDialog(
            title = tr(language, "Futa lengo la akiba?", "Delete savings goal?"),
            message = tr(language, "Lengo hili limekamilika au halina rekodi; litahamishiwa kwenye Kikapu cha Urejeshaji.", "This completed or empty savings goal will be moved to the Recovery Vault."),
            confirmLabel = tr(language, "Futa", "Delete"),
            cancelLabel = tr(language, "Ghairi", "Cancel"),
            isDanger = true,
            onConfirm = { onDeleteGoal(id); deleteGoalId = null },
            onDismiss = { deleteGoalId = null }
        )
    }
}

@Composable
private fun OneUiSavingsVaultSummaryCard(
    goals: List<SavingsGoalEntity>,
    vaultBreakdown: SavingsVaultPeriodBreakdown,
    periodMode: String,
    selectedPastMonthKey: String,
    activeGoalsCount: Int,
    completedGoalsCount: Int,
    currency: String,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val totalSaved = vaultBreakdown.allTimeTotalSaved
    val totalTarget = remember(goals) { goals.sumOf { it.targetAmount } }
    val ratio = remember(totalSaved, totalTarget) {
        if (totalTarget > 0.0) (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f) else 0f
    }
    val pct = (ratio * 100f).toInt()
    val currentMonthLabel = remember(vaultBreakdown.currentMonthKey, language) {
        FormatUtils.monthYearLabel(vaultBreakdown.currentMonthKey, language)
    }
    val selectedPastLabel = remember(selectedPastMonthKey, language) {
        if (selectedPastMonthKey.isNotBlank()) {
            FormatUtils.monthYearLabel(selectedPastMonthKey, language)
        } else {
            tr(language, "Miezi Iliyopita", "Previous Months")
        }
    }
    val headlineAmount = when (periodMode) {
        "this_month" -> vaultBreakdown.thisMonthNet
        "past_months" -> vaultBreakdown.selectedNet
        else -> totalSaved
    }
    val eyebrowText = when (periodMode) {
        "this_month" -> tr(language, "AKIBA YA MWEZI HUU · ${currentMonthLabel.uppercase()}", "THIS MONTH SAVINGS · ${currentMonthLabel.uppercase()}")
        "past_months" -> tr(language, "AKIBA YA ${selectedPastLabel.uppercase()}", "SAVINGS · ${selectedPastLabel.uppercase()}")
        else -> tr(language, "JUMLA YA AKIBA YOTE", "TOTAL VAULT SAVINGS")
    }
    val formattedTarget = remember(totalTarget, currency) {
        FormatUtils.formatCompactMoney(totalTarget, currency)
    }
    val formattedRemaining = remember(totalTarget, totalSaved, currency) {
        val remaining = (totalTarget - totalSaved).coerceAtLeast(0.0)
        FormatUtils.formatCompactMoney(remaining, currency)
    }

    HeroDashboardCard(
        contentPadding = 20.dp,
        contentSpacing = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroDashboardEyebrow(
                icon = Icons.Rounded.Savings,
                text = eyebrowText,
                modifier = Modifier.weight(1f)
            )
            HeroStatusCapsule(
                text = if (periodMode == "all") {
                    "$pct% · ${goals.size} ${tr(language, "malengo", "goals")}"
                } else {
                    "${vaultBreakdown.selectedCount} ${tr(language, "rekodi", "records")}"
                }
            )
        }

        AnimatedMoneyText(
            amount = headlineAmount,
            currency = currency,
            style = MaterialTheme.typography.displayLarge,
            color = Color(0xFFFFFFFF)
        )

        if (periodMode == "all") {
            AnimatedMetricProgressBar(
                targetFraction = ratio,
                trackColor = Color.Black.copy(alpha = 0.36f),
                fillColor = Color(0xFF7FD9B3),
                height = 9.dp,
                shimmerHighlight = ratio > 0.05f
            )

            // Strict monthly separation: This Month vs Previous Months
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.heroTileBg,
                    border = BorderStroke(1.dp, colors.heroTileBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = tr(language, "Mwezi Huu ($currentMonthLabel)", "This Month ($currentMonthLabel)"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD8D8E0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatCompactMoney(vaultBreakdown.thisMonthNet, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7FD9B3),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${vaultBreakdown.thisMonthCount} ${tr(language, "miamala", "entries")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBDBDC8),
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.heroTileBg,
                    border = BorderStroke(1.dp, colors.heroTileBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = tr(language, "Miezi Iliyopita", "Previous Months"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD8D8E0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatCompactMoney(vaultBreakdown.previousMonthsNet, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFFFFF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${vaultBreakdown.previousMonthsCount} ${tr(language, "miamala", "entries")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBDBDC8),
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.heroTileBg,
                    border = BorderStroke(1.dp, colors.heroTileBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tr(language, "Lengo la Akiba", "Savings Target"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD8D8E0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formattedTarget,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFFFFF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.heroTileBg,
                    border = BorderStroke(1.dp, colors.heroTileBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tr(language, "Kilichobaki", "Remaining"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD8D8E0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formattedRemaining,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB2C0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.heroTileBg,
                    border = BorderStroke(1.dp, colors.heroTileBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = tr(language, "Zilizowekwa", "Deposited"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD8D8E0),
                            maxLines = 1
                        )
                        Text(
                            text = "+${FormatUtils.formatCompactMoney(vaultBreakdown.selectedDeposited, currency)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7FD9B3),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.heroTileBg,
                    border = BorderStroke(1.dp, colors.heroTileBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = tr(language, "Zilizotolewa", "Withdrawn"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD8D8E0),
                            maxLines = 1
                        )
                        Text(
                            text = "-${FormatUtils.formatCompactMoney(vaultBreakdown.selectedWithdrawn, currency)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFB2C0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.heroTileBg,
            border = BorderStroke(1.dp, colors.heroTileBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = Color(0xFFD6D6DE),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when (periodMode) {
                            "this_month" -> tr(
                                language,
                                "Miezi iliyopita: ${FormatUtils.formatCompactMoney(vaultBreakdown.previousMonthsNet, currency)} · Jumla yote: ${FormatUtils.formatCompactMoney(totalSaved, currency)}",
                                "Previous months: ${FormatUtils.formatCompactMoney(vaultBreakdown.previousMonthsNet, currency)} · All time: ${FormatUtils.formatCompactMoney(totalSaved, currency)}"
                            )
                            "past_months" -> tr(
                                language,
                                "Mwezi huu: ${FormatUtils.formatCompactMoney(vaultBreakdown.thisMonthNet, currency)} · Jumla yote: ${FormatUtils.formatCompactMoney(totalSaved, currency)}",
                                "This month: ${FormatUtils.formatCompactMoney(vaultBreakdown.thisMonthNet, currency)} · All time: ${FormatUtils.formatCompactMoney(totalSaved, currency)}"
                            )
                            else -> tr(
                                language,
                                "Akiba imetenganishwa kwa mwezi · Haikati Wallet bila ruhusa yako",
                                "Separated by month · Never deducts Wallet unless you choose"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFDCD8E2),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (goals.isNotEmpty() && periodMode == "all") {
                    Text(
                        text = "$activeGoalsCount/$completedGoalsCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFFFFF),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OneUiSavingsGoalCard(
    goal: SavingsGoalEntity,
    historySummary: SavingsGoalHistorySummary,
    periodMode: String,
    selectedPastMonthKey: String,
    todayIso: String,
    currency: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onHistory: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalMengiColors.current
    val progress = remember(goal.currentAmount, goal.targetAmount) {
        if (goal.targetAmount > 0.0) (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    }
    val pct = (progress * 100f).toInt()
    val formattedCurrent = remember(goal.currentAmount, currency) {
        FormatUtils.formatMoney(goal.currentAmount, currency)
    }
    val formattedTarget = remember(goal.targetAmount, currency) {
        "/ ${FormatUtils.formatCompactMoney(goal.targetAmount, currency)}"
    }
    val periodFilteredLogs = remember(historySummary.orderedLogs, periodMode, selectedPastMonthKey, todayIso) {
        SavingsRecordEngine.filterLogsForPeriodView(
            logs = historySummary.orderedLogs,
            periodMode = periodMode,
            selectedPastMonthKey = selectedPastMonthKey,
            referenceDateIso = todayIso
        )
    }
    val periodNetAmount = remember(periodFilteredLogs) {
        val dep = periodFilteredLogs.filter { it.type != "withdraw" }.sumOf { it.amount }
        val wdr = periodFilteredLogs.filter { it.type == "withdraw" }.sumOf { it.amount }
        (dep - wdr).coerceAtLeast(0.0)
    }
    val formattedPrimaryAmount = remember(periodMode, periodNetAmount, goal.currentAmount, currency) {
        val amountToShow = if (periodMode == "all") goal.currentAmount else periodNetAmount
        FormatUtils.formatMoney(amountToShow, currency)
    }
    val secondaryTargetText = remember(periodMode, goal.currentAmount, goal.targetAmount, currency, language) {
        if (periodMode == "all") {
            "/ ${FormatUtils.formatCompactMoney(goal.targetAmount, currency)}"
        } else {
            "${tr(language, "Jumla", "Total")}: ${FormatUtils.formatCompactMoney(goal.currentAmount, currency)} / ${FormatUtils.formatCompactMoney(goal.targetAmount, currency)}"
        }
    }
    val recentLogs = remember(periodFilteredLogs) {
        periodFilteredLogs.take(3)
    }

    MengiCard(modifier = modifier) {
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.savingsSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = goal.title,
                        tint = colors.savings,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (goal.targetDate.isNotBlank()) {
                        Text(
                            text = "${tr(language, "Tarehe ya lengo", "Target date")}: ${goal.targetDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            StatusPill(
                text = if (historySummary.isCompleted) {
                    "$pct% · ${tr(language, "Imekamilika", "Completed")}"
                } else {
                    "$pct% · ${tr(language, "Inaendelea", "Active")}"
                },
                containerColor = if (historySummary.isCompleted) colors.incomeSoft else colors.savingsSoft,
                contentColor = if (historySummary.isCompleted) colors.income else colors.savings
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = formattedPrimaryAmount,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = secondaryTargetText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))

        AnimatedMetricProgressBar(
            targetFraction = progress,
            trackColor = colors.subtleSurface,
            fillColor = if (historySummary.isCompleted) colors.income else MaterialTheme.colorScheme.primary,
            height = 8.dp,
            shimmerHighlight = progress > 0.08f
        )

        Spacer(Modifier.height(10.dp))

        // Monthly breakdown pills inside every goal card so This Month & Previous Months never mix
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = tr(language, "Mwezi Huu", "This Month"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = FormatUtils.formatCompactMoney(historySummary.thisMonthNet, currency),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (historySummary.thisMonthNet >= 0.0) colors.income else colors.expense,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = tr(language, "Miezi Iliyopita", "Previous Months"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = FormatUtils.formatCompactMoney(historySummary.previousMonthsNet, currency),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val remainingGoal = historySummary.remainingAmount
        if (remainingGoal > 0.0 && goal.targetDate.isNotBlank()) {
            val daysLeft = remember(goal.targetDate) {
                runCatching {
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    val targetMs = sdf.parse(goal.targetDate)?.time ?: 0L
                    val nowMs = System.currentTimeMillis()
                    ((targetMs - nowMs) / (1000L * 60L * 60L * 24L)).toInt()
                }.getOrDefault(0)
            }
            if (daysLeft > 0) {
                val monthsLeft = (daysLeft / 30.0).coerceAtLeast(1.0)
                val monthlyPace = remainingGoal / monthsLeft
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        language,
                        "Kasi ya kufikia lengo: ${FormatUtils.formatCompactMoney(monthlyPace, currency)}/mwezi · siku $daysLeft zimebaki",
                        "Target pace: ${FormatUtils.formatCompactMoney(monthlyPace, currency)}/mo · $daysLeft days left"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.savings
                )
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        language,
                        "Lengo linaendelea · rekodi zote za miezi iliyopita zipo hadi litimie",
                        "Goal stays active · all past months' records remain until completed"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.savings
                )
            }
        }

        if (goal.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = goal.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        val recordsBoxTitle = when (periodMode) {
            "this_month" -> tr(language, "Rekodi za Mwezi Huu (${periodFilteredLogs.size})", "This Month Records (${periodFilteredLogs.size})")
            "past_months" -> {
                val label = if (selectedPastMonthKey.isNotBlank()) FormatUtils.monthYearLabel(selectedPastMonthKey, language)
                else tr(language, "Miezi Iliyopita", "Previous Months")
                tr(language, "Rekodi za $label (${periodFilteredLogs.size})", "$label Records (${periodFilteredLogs.size})")
            }
            else -> tr(language, "Rekodi za Akiba (${historySummary.recordCount})", "Savings Records (${historySummary.recordCount})")
        }

        if (recentLogs.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = onHistory,
                shape = RoundedCornerShape(14.dp),
                color = colors.subtleSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("savings_past_records_box_${goal.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (historySummary.isCompleted) Icons.Rounded.History else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (historySummary.isCompleted) colors.income else colors.savings,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = recordsBoxTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = tr(language, "Kwa Mwezi →", "By Month →"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.savings,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    recentLogs.forEach { log ->
                        val logAmtText = remember(log.amount, log.isDeposit, currency) {
                            (if (log.isDeposit) "+" else "-") + FormatUtils.formatMoney(log.amount, currency)
                        }
                        val logSourceTag = if (SavingsRecordEngine.isExternalSavingsLogId(log.id)) {
                            tr(language, "Akiba", "Standalone")
                        } else {
                            tr(language, "Wallet", "Wallet")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${log.date} · $logSourceTag · ${
                                    log.note.ifBlank {
                                        if (log.isDeposit) tr(language, "Weka akiba", "Deposit")
                                        else tr(language, "Toa akiba", "Withdraw")
                                    }
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = logAmtText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (log.isDeposit) colors.income else colors.expense
                            )
                        }
                    }

                    if (periodFilteredLogs.size > recentLogs.size) {
                        Text(
                            text = tr(
                                language,
                                "Angalia rekodi zote ${periodFilteredLogs.size} zilizopangwa kwa mwezi →",
                                "View all ${periodFilteredLogs.size} records grouped by month →"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        } else if (periodMode != "all" && historySummary.recordCount > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (periodMode == "this_month") {
                    tr(language, "Hakuna muamala wa akiba mwezi huu bado.", "No savings entries recorded this month yet.")
                } else {
                    tr(language, "Hakuna muamala kwenye kipindi hiki cha nyuma.", "No savings entries in this past month.")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onDeposit,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(tr(language, "Weka", "Deposit"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onWithdraw,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(tr(language, "Toa", "Withdraw"), maxLines = 1)
                }
            }
            Row {
                IconButton(
                    onClick = onHistory,
                    modifier = Modifier.size(48.dp).testTag("savings_history_btn_${goal.id}")
                ) {
                    Icon(Icons.Rounded.History, contentDescription = tr(language, "Historia", "History"), modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp).testTag("savings_edit_btn_${goal.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = tr(language, "Hariri", "Edit"), modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp).testTag("savings_delete_btn_${goal.id}")
                ) {
                    Icon(
                        imageVector = if (historySummary.canDelete) Icons.Rounded.Delete else Icons.Rounded.Lock,
                        contentDescription = tr(language, "Futa", "Delete"),
                        tint = if (historySummary.canDelete) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavingsGoalEditorSheet(
    initial: SavingsGoalEntity?,
    existingGoals: List<SavingsGoalEntity> = emptyList(),
    knownParties: List<PartySummary>,
    currency: String = "TZS",
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (goal: SavingsGoalEntity, syncWithWallet: Boolean, walletMethod: String, initialDateIso: String) -> Unit
) {
    val colors = LocalMengiColors.current
    val keyId = initial?.id ?: "new_savings_goal"
    val todayIso = remember { FormatUtils.todayIso() }
    val pastMonthIso = remember { lastMonthEndIso() }
    var title by rememberSaveable(keyId) { mutableStateOf(initial?.title ?: "") }
    var targetText by rememberSaveable(keyId, currency) { mutableStateOf(if ((initial?.targetAmount ?: 0.0) > 0) FormatUtils.formatEditableAmount(initial!!.targetAmount, currency) else "") }
    var currentText by rememberSaveable(keyId, currency) { mutableStateOf(if ((initial?.currentAmount ?: 0.0) > 0) FormatUtils.formatEditableAmount(initial!!.currentAmount, currency) else "0") }
    var targetDate by rememberSaveable(keyId) { mutableStateOf(initial?.targetDate ?: FormatUtils.addMonthsIso(todayIso, 6)) }
    var notes by rememberSaveable(keyId) { mutableStateOf(initial?.notes ?: "") }
    var syncWithWallet by rememberSaveable(keyId) { mutableStateOf(false) }
    var walletMethod by rememberSaveable(keyId) { mutableStateOf("M-Pesa") }
    var initialDateIso by rememberSaveable(keyId) { mutableStateOf(todayIso) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val hasUnsavedInput = title.isNotBlank() || targetText.isNotBlank() || notes.isNotBlank()
    val enteredInitialAmount = currentText.toDoubleOrNull() ?: 0.0
    val showWalletAndDateOptions = initial == null && enteredInitialAmount > 0.005

    val cleanCandidateTitle = remember(title) {
        val parsed = AutoAccountingEngine.parseSlashTag(title)
        (parsed.suggestedSavingsGoalTitle ?: AutoAccountingEngine.stripSlashTag(title).ifBlank { title.trim() })
            .trim().removePrefix("@").trim()
    }

    Dialog(
        onDismissRequest = {
            if (!hasUnsavedInput) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !hasUnsavedInput,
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
                .heightIn(max = 580.dp)
                .testTag("savings_goal_editor_small_dialog")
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
                    Text(
                        text = if (initial == null) tr(language, "Lengo Jipya la Akiba", "New Savings Goal")
                        else tr(language, "Hariri Lengo la Akiba", "Edit Savings Goal"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_savings_goal_editor_btn")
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
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; errorText = null },
                        label = { Text(tr(language, "Jina la Lengo la Akiba *", "Savings Goal Title *")) },
                        placeholder = { Text(tr(language, "Mfano: Jina/rentsaving au Akiba ya Kodi", "e.g. Name/rentsaving or Rent Savings")) },
                        singleLine = true,
                        isError = false,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("savings_goal_title_input")
                    )
                    if (knownParties.isNotEmpty()) {
                        RecognizedNameSuggestionsBar(
                            query = title,
                            knownParties = knownParties,
                            language = language,
                            onSelectParty = { selected ->
                                title = selected.name
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { targetText = it.filter { c -> c.isDigit() || c == '.' }; errorText = null },
                            label = { Text(tr(language, "Lengo ($currency) *", "Target ($currency) *")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        val lockExistingBalance = initial != null && !SavingsRecordEngine.isGoalCompleted(initial)
                        OutlinedTextField(
                            value = currentText,
                            onValueChange = { if (!lockExistingBalance) currentText = it.filter { c -> c.isDigit() || c == '.' } },
                            readOnly = lockExistingBalance,
                            label = {
                                Text(
                                    if (lockExistingBalance) {
                                        tr(language, "Imelindwa", "Locked")
                                    } else {
                                        tr(language, "Kiasi cha awali", "Starting Amt")
                                    }
                                )
                            },
                            trailingIcon = if (lockExistingBalance) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = tr(language, "Salio limelindwa", "Balance protected"),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = OneUiFieldShape,
                            colors = oneUiTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (showWalletAndDateOptions) {
                        SavingsWalletSyncCard(
                            isDeposit = true,
                            syncWithWallet = syncWithWallet,
                            onSyncChanged = { syncWithWallet = it },
                            selectedChannel = walletMethod,
                            onChannelSelected = { walletMethod = it },
                            language = language
                        )
                        SavingsMonthQuickPicker(
                            dateIso = initialDateIso,
                            todayIso = todayIso,
                            pastMonthIso = pastMonthIso,
                            onDateChange = { initialDateIso = it },
                            label = tr(language, "Mwezi wa kiasi cha awali", "Starting balance month"),
                            language = language
                        )
                    }

                    if (initial != null && !SavingsRecordEngine.isGoalCompleted(initial)) {
                        Text(
                            text = tr(
                                language,
                                "Tumia Weka/Toa kubadili salio; rekodi za akiba hubaki hadi lengo litimie.",
                                "Use Deposit/Withdraw to update balance; savings records stay locked until completion."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.savings
                        )
                    }
                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { targetDate = it },
                        label = { Text(tr(language, "Tarehe ya lengo", "Target Date")) },
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(tr(language, "Maelezo", "Notes")) },
                        minLines = 1,
                        maxLines = 2,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = {
                            val target = targetText.toDoubleOrNull() ?: 0.0
                            val current = (currentText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            if (title.isBlank() || target <= 0.0) {
                                errorText = tr(language, "Jaza jina na kiasi cha lengo.", "Enter goal title and valid target amount.")
                                return@Button
                            }
                            val parsed = AutoAccountingEngine.parseSlashTag(title)
                            val resolvedTitle = (parsed.suggestedSavingsGoalTitle
                                ?: AutoAccountingEngine.stripSlashTag(title).ifBlank { title.trim() })
                                .trim().removePrefix("@").trim()
                            val finalTitle = resolvedTitle
                            val resolvedNotes = if (
                                parsed.hasSlashTag &&
                                parsed.cleanName.isNotBlank() &&
                                parsed.suggestedSavingsGoalTitle != null &&
                                !notes.contains(parsed.cleanName, ignoreCase = true)
                            ) {
                                listOf(parsed.cleanName, notes.trim()).filter { it.isNotBlank() }.joinToString(" · ")
                            } else {
                                notes.trim()
                            }
                            onSave(
                                (initial ?: SavingsGoalEntity(id = "", title = finalTitle)).copy(
                                    title = finalTitle,
                                    targetAmount = target,
                                    currentAmount = current,
                                    targetDate = targetDate.trim(),
                                    notes = resolvedNotes
                                ),
                                if (showWalletAndDateOptions) syncWithWallet else false,
                                walletMethod,
                                if (showWalletAndDateOptions) initialDateIso else todayIso
                            )
                        },
                        enabled = cleanCandidateTitle.length >= 2,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("save_savings_goal_btn")
                    ) {
                        Text(
                            tr(language, "Hifadhi Lengo", "Save Goal"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsTransactionDialog(
    goal: SavingsGoalEntity,
    type: String,
    knownParties: List<PartySummary>,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSubmit: (
        amount: Double,
        note: String,
        partyName: String,
        syncWithWallet: Boolean,
        walletMethod: String,
        dateIso: String
    ) -> Unit
) {
    val colors = LocalMengiColors.current
    val todayIso = remember { FormatUtils.todayIso() }
    val pastMonthIso = remember { lastMonthEndIso() }
    var amountText by rememberSaveable(goal.id, type) { mutableStateOf("") }
    var partyName by rememberSaveable(goal.id, type) { mutableStateOf("") }
    var note by rememberSaveable(goal.id, type) { mutableStateOf("") }
    var syncWithWallet by rememberSaveable(goal.id, type) { mutableStateOf(false) }
    var walletMethod by rememberSaveable(goal.id, type) { mutableStateOf("M-Pesa") }
    var dateIso by rememberSaveable(goal.id, type) { mutableStateOf(todayIso) }
    val hasUnsavedInput = amountText.isNotBlank() || partyName.isNotBlank() || note.isNotBlank()
    val isDeposit = type != "withdraw"

    Dialog(
        onDismissRequest = {
            if (!hasUnsavedInput) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !hasUnsavedInput,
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
                .heightIn(max = 580.dp)
                .testTag("savings_txn_small_dialog")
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
                            text = if (isDeposit) tr(language, "Weka Akiba", "Deposit to Savings")
                            else tr(language, "Toa Akiba", "Withdraw from Savings"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${goal.title} (${FormatUtils.formatMoney(goal.currentAmount, currency)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text(tr(language, "Kiasi ($currency)", "Amount ($currency)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("savings_txn_amount_input")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(10_000L to "+10K", 25_000L to "+25K", 50_000L to "+50K", 100_000L to "+100K").forEach { (preset, chipLabel) ->
                            Surface(
                                onClick = {
                                    val current = amountText.toDoubleOrNull()?.toLong() ?: 0L
                                    amountText = (current + preset).toString()
                                },
                                shape = ReUiButtonShape,
                                color = colors.savingsSoft,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.savings,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Explicit Wallet linking control (OFF by default — NEVER auto-deducts from Wallet!)
                    SavingsWalletSyncCard(
                        isDeposit = isDeposit,
                        syncWithWallet = syncWithWallet,
                        onSyncChanged = { syncWithWallet = it },
                        selectedChannel = walletMethod,
                        onChannelSelected = { walletMethod = it },
                        language = language
                    )

                    // Explicit Month / Date selector so previous month entries never pollute This Month
                    SavingsMonthQuickPicker(
                        dateIso = dateIso,
                        todayIso = todayIso,
                        pastMonthIso = pastMonthIso,
                        onDateChange = { dateIso = it },
                        label = tr(language, "Tarehe / Mwezi wa Akiba", "Savings Date / Month"),
                        language = language
                    )

                    OutlinedTextField(
                        value = partyName,
                        onValueChange = { partyName = it },
                        label = { Text(tr(language, "Jina Lolote la Mchangiaji (Hiari)", "Any Contributor Name (Optional)")) },
                        placeholder = { Text(tr(language, "Jina lolote au Jina/saving", "Any name or Name/saving")) },
                        singleLine = true,
                        shape = OneUiFieldShape,
                        colors = oneUiTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("savings_txn_party_input")
                    )
                    RecognizedNameSuggestionsBar(
                        query = partyName,
                        knownParties = knownParties,
                        language = language,
                        onSelectParty = { selected -> partyName = selected.name }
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
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            val cleanParty = AutoAccountingEngine.stripSlashTag(partyName)
                            if (amt > 0.0) {
                                onSubmit(
                                    amt,
                                    note.trim(),
                                    cleanParty,
                                    syncWithWallet,
                                    walletMethod,
                                    dateIso.trim().ifBlank { todayIso }
                                )
                            }
                        },
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("savings_txn_confirm_btn")
                    ) {
                        Text(
                            tr(language, "Thibitisha", "Confirm"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsWalletSyncCard(
    isDeposit: Boolean,
    syncWithWallet: Boolean,
    onSyncChanged: (Boolean) -> Unit,
    selectedChannel: String,
    onChannelSelected: (String) -> Unit,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val channelDisplay = savingsWalletChannelLabel(selectedChannel, language)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.subtleSurface,
        border = BorderStroke(
            1.dp,
            if (syncWithWallet) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else colors.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = if (syncWithWallet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (isDeposit) {
                                tr(language, "Kata kutoka Wallet?", "Deduct from Wallet?")
                            } else {
                                tr(language, "Ingiza kwenye Wallet?", "Add to Wallet?")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (syncWithWallet) {
                                if (isDeposit) {
                                    tr(language, "Itakata kutoka $channelDisplay kwenye Wallet", "Will deduct from $channelDisplay in Wallet")
                                } else {
                                    tr(language, "Itaingiza kwenye $channelDisplay kwenye Wallet", "Will credit $channelDisplay in Wallet")
                                }
                            } else {
                                tr(language, "Akiba pekee — haibadili salio la Wallet", "Standalone savings — Wallet stays untouched")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = syncWithWallet,
                    onCheckedChange = onSyncChanged,
                    modifier = Modifier.testTag("savings_sync_wallet_switch")
                )
            }

            if (syncWithWallet) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SAVINGS_WALLET_CHANNELS.forEach { channel ->
                        val selected = selectedChannel == channel
                        Surface(
                            onClick = { onChannelSelected(channel) },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("savings_wallet_channel_$channel")
                        ) {
                            Text(
                                text = savingsWalletChannelLabel(channel, language),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsMonthQuickPicker(
    dateIso: String,
    todayIso: String,
    pastMonthIso: String,
    onDateChange: (String) -> Unit,
    label: String,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val currentMonthKey = remember(todayIso) { FormatUtils.monthKey(todayIso) }
    val prevMonthKey = remember(pastMonthIso) { FormatUtils.monthKey(pastMonthIso) }
    val selectedMonthKey = FormatUtils.monthKey(dateIso.ifBlank { todayIso })
    val isThisMonth = selectedMonthKey == currentMonthKey
    val isLastMonth = selectedMonthKey == prevMonthKey

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = { onDateChange(todayIso) },
                shape = CircleShape,
                color = if (isThisMonth) colors.savingsSoft else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isThisMonth) colors.savings else colors.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("savings_date_this_month")
            ) {
                Text(
                    text = tr(language, "Mwezi Huu (${FormatUtils.monthYearLabel(currentMonthKey, language)})", "This Month (${FormatUtils.monthYearLabel(currentMonthKey, language)})"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isThisMonth) FontWeight.Bold else FontWeight.Medium,
                    color = if (isThisMonth) colors.savings else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
            Surface(
                onClick = { onDateChange(pastMonthIso) },
                shape = CircleShape,
                color = if (isLastMonth) colors.savingsSoft else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isLastMonth) colors.savings else colors.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("savings_date_last_month")
            ) {
                Text(
                    text = tr(language, "Mwezi Uliopita (${FormatUtils.monthYearLabel(prevMonthKey, language)})", "Last Month (${FormatUtils.monthYearLabel(prevMonthKey, language)})"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isLastMonth) FontWeight.Bold else FontWeight.Medium,
                    color = if (isLastMonth) colors.savings else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
        OutlinedTextField(
            value = dateIso,
            onValueChange = { onDateChange(it) },
            label = { Text(label) },
            placeholder = { Text("YYYY-MM-DD") },
            singleLine = true,
            shape = OneUiFieldShape,
            colors = oneUiTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("savings_txn_date_input")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavingsHistorySheet(
    goal: SavingsGoalEntity,
    historySummary: SavingsGoalHistorySummary,
    currentMonthKey: String,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalMengiColors.current
    val monthlyGroups = historySummary.monthlyGroups
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = OneUiSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = { ReUiSheetDragHandle() }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("savings_history_sheet"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "history_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.title, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                tr(
                                    language,
                                    "Historia kwa Mwezi (${historySummary.recordCount} rekodi)",
                                    "Monthly History (${historySummary.recordCount} records)"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = if (historySummary.isCompleted) {
                                tr(language, "Imekamilika", "Completed")
                            } else {
                                tr(language, "Inaendelea", "In Progress")
                            },
                            containerColor = if (historySummary.isCompleted) colors.incomeSoft else colors.savingsSoft,
                            contentColor = if (historySummary.isCompleted) colors.income else colors.savings
                        )
                    }

                    // Strict This Month vs Previous Months strip inside history sheet
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.subtleSurface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    tr(language, "Mwezi Huu", "This Month"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    FormatUtils.formatMoney(historySummary.thisMonthNet, currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (historySummary.thisMonthNet >= 0.0) colors.income else colors.expense
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.subtleSurface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    tr(language, "Miezi Iliyopita", "Previous Months"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    FormatUtils.formatMoney(historySummary.previousMonthsNet, currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tr(language, "Zilizowekwa", "Deposited"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "+${FormatUtils.formatMoney(historySummary.totalDeposited, currency)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.income
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tr(language, "Zilizotolewa", "Withdrawn"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "-${FormatUtils.formatMoney(historySummary.totalWithdrawn, currency)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.expense
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    tr(language, "Baki kufikia lengo", "Left to target"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    FormatUtils.formatMoney(historySummary.remainingAmount, currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (historySummary.isCompleted) colors.income else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)
                }
            }

            if (monthlyGroups.isEmpty()) {
                item(key = "history_empty") {
                    Text(
                        tr(language, "Hakuna miamala ya akiba bado.", "No savings activity recorded yet."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                monthlyGroups.forEach { group ->
                    val monthHeaderLabel = buildString {
                        append(FormatUtils.monthYearLabel(group.monthKey, language))
                        if (group.monthKey == currentMonthKey) {
                            append(" · ")
                            append(tr(language, "Mwezi Huu", "This Month"))
                        }
                    }
                    item(key = "month_hdr_${group.monthKey}") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (group.monthKey == currentMonthKey) colors.savingsSoft else colors.subtleSurface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$monthHeaderLabel (${group.recordCount})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (group.monthKey == currentMonthKey) colors.savings else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = (if (group.netSaved >= 0.0) "+" else "") + FormatUtils.formatMoney(group.netSaved, currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (group.netSaved >= 0.0) colors.income else colors.expense
                                )
                            }
                        }
                    }
                    itemsIndexed(
                        items = group.logs,
                        key = { _, log -> log.id },
                        contentType = { _, _ -> "savings_log_row" }
                    ) { idx, log ->
                        val formattedLogAmount = remember(log.amount, log.isDeposit, currency) {
                            (if (log.isDeposit) "+" else "-") + FormatUtils.formatMoney(log.amount, currency)
                        }
                        val isStandalone = SavingsRecordEngine.isExternalSavingsLogId(log.id)
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = log.note.ifBlank {
                                            if (log.isDeposit) tr(language, "Kuweka akiba", "Deposit")
                                            else tr(language, "Kutoa akiba", "Withdrawal")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${log.date} · ${
                                            if (isStandalone) tr(language, "Akiba Pekee (Bila Wallet)", "Standalone (No Wallet)")
                                            else tr(language, "Imeunganishwa na Wallet", "Linked to Wallet")
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formattedLogAmount,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (log.isDeposit) colors.income else colors.expense
                                )
                            }
                            if (idx < group.logs.lastIndex) {
                                HorizontalDivider(color = colors.cardBorder)
                            }
                        }
                    }
                }
            }

            item(key = "history_footer") {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
