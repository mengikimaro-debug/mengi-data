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
import androidx.compose.material.icons.rounded.Add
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
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.components.AnimatedCherryPulseDot
import tz.mengidata.app.ui.components.AnimatedMetricProgressBar
import tz.mengidata.app.ui.components.AnimatedMoneyText
import tz.mengidata.app.ui.components.ConfirmActionDialog
import tz.mengidata.app.ui.components.EmptyStateCard
import tz.mengidata.app.ui.components.HeroArchitecturalBackdrop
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
import tz.mengidata.app.ui.components.cherryRedPartialNeonEdge
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors

@Composable
fun HubScreen(
    savingsGoals: List<SavingsGoalEntity>,
    savingsLogs: List<SavingsLogEntity>,
    knownParties: List<PartySummary> = emptyList(),
    currency: String,
    language: AppLanguage,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onRecordSavingsTxn: (goalId: String, type: String, amount: Double, note: String, partyName: String) -> Unit,
    onExportSavingsCsv: () -> Unit
) {
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var showGoalEditor by remember { mutableStateOf(false) }
    var txnTarget by remember { mutableStateOf<Pair<SavingsGoalEntity, String>?>(null) }
    var logsGoalId by remember { mutableStateOf<String?>(null) }
    var deleteGoalId by remember { mutableStateOf<String?>(null) }
    var blockedDeleteGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var goalFilter by remember { mutableStateOf("all") }

    val colors = LocalMengiColors.current
    val summaryByGoalId = remember(savingsGoals, savingsLogs) {
        savingsGoals.associate { goal ->
            goal.id to SavingsRecordEngine.summarizeGoalHistory(goal, savingsLogs)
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

            item(key = "savings_summary") {
                PremiumReveal(delayMillis = 0) {
                    OneUiSavingsVaultSummaryCard(
                        goals = savingsGoals,
                        totalRecordsCount = savingsLogs.size,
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
                                color = when {
                                    selected && colors.isDark -> Color(0xFF3A3F4B)
                                    selected -> MaterialTheme.colorScheme.primary
                                    colors.isDark -> Color(0xFF16171C)
                                    else -> Color(0xFFFFFFFF)
                                },
                                border = when {
                                    selected && colors.isDark -> BorderStroke(1.dp, Color(0xFF626878))
                                    colors.isDark -> BorderStroke(1.dp, Color(0xFF2C2F3A))
                                    selected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                    else -> BorderStroke(1.dp, colors.cardBorder)
                                },
                                tonalElevation = 0.dp,
                                shadowElevation = if (selected || colors.isDark) 0.dp else 1.5.dp,
                                modifier = Modifier.testTag("savings_filter_$key")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = when {
                                        selected -> Color(0xFFFFFFFF)
                                        colors.isDark -> Color(0xFFD2D6DF)
                                        else -> Color(0xFF0A0B0E)
                                    },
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
                        ?: SavingsRecordEngine.summarizeGoalHistory(goal, emptyList())
                    val listAnimOn = LocalDevicePerformance.current.animationScale > 0.01f
                    OneUiSavingsGoalCard(
                        goal = goal,
                        historySummary = goalSummary,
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
            onSave = { goal ->
                onSaveGoal(goal)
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
            onSubmit = { amount, note, partyName ->
                onRecordSavingsTxn(goal.id, type, amount, note, partyName)
                txnTarget = null
            }
        )
    }

    logsGoalId?.let { goalId ->
        val liveGoal = savingsGoals.firstOrNull { it.id == goalId }
        if (liveGoal != null) {
            val historySummary = summaryByGoalId[liveGoal.id]
                ?: SavingsRecordEngine.summarizeGoalHistory(liveGoal, savingsLogs)
            SavingsHistorySheet(
                goal = liveGoal,
                historySummary = historySummary,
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
    totalRecordsCount: Int,
    activeGoalsCount: Int,
    completedGoalsCount: Int,
    currency: String,
    language: AppLanguage
) {
    val colors = LocalMengiColors.current
    val totalSaved = remember(goals) { goals.sumOf { it.currentAmount } }
    val totalTarget = remember(goals) { goals.sumOf { it.targetAmount } }
    val ratio = remember(totalSaved, totalTarget) {
        if (totalTarget > 0.0) (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f) else 0f
    }
    val pct = (ratio * 100f).toInt()
    val formattedTarget = remember(totalTarget, currency) {
        FormatUtils.formatCompactMoney(totalTarget, currency)
    }
    val formattedRemaining = remember(totalTarget, totalSaved, currency) {
        val remaining = (totalTarget - totalSaved).coerceAtLeast(0.0)
        FormatUtils.formatCompactMoney(remaining, currency)
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.heroStart,
        border = BorderStroke(1.dp, if (colors.isDark) Color(0xFF2B2E38) else Color(0xFF2D303A)),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .cherryRedPartialNeonEdge(
                cornerRadius = 34.dp,
                isDark = colors.isDark,
                startFraction = 0.08f,
                endFraction = 0.40f
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(colors.heroStart, colors.heroMid, colors.heroEnd)
                    )
                )
        ) {
            HeroArchitecturalBackdrop(modifier = Modifier.matchParentSize())
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedCherryPulseDot(size = 7.5.dp, isDark = true)
                        Text(
                            text = tr(language, "JUMLA YA AKIBA", "TOTAL VAULT SAVINGS"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (colors.isDark) Color(0xFFB4BAC6) else Color(0xFFD0D4DE)
                        )
                    }
                    StatusPill(
                        text = "$pct% · ${goals.size} ${tr(language, "malengo", "goals")}",
                        containerColor = if (colors.isDark) Color(0xFF242730) else Color(0xFFFFFFFF),
                        contentColor = if (colors.isDark) Color(0xFFF2F3F5) else Color(0xFF101216)
                    )
                }

                AnimatedMoneyText(
                    amount = totalSaved,
                    currency = currency,
                    style = MaterialTheme.typography.displayLarge,
                    color = if (colors.isDark) Color(0xFFECEFF4) else Color(0xFFFFFFFF)
                )

                AnimatedMetricProgressBar(
                    targetFraction = ratio,
                    trackColor = if (colors.isDark) Color(0xFF0A0B0E) else Color(0xFF0E1014),
                    fillColor = if (colors.isDark) Color(0xFF9EA6B8) else Color(0xFFD6DAE2),
                    height = 10.dp,
                    shimmerHighlight = ratio > 0.05f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${tr(language, "Lengo", "Target")}: $formattedTarget",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (colors.isDark) Color(0xFFB6C3D2) else Color(0xFFCFD9E6)
                    )
                    Text(
                        text = "${tr(language, "Baki", "Remaining")}: $formattedRemaining",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (colors.isDark) Color(0xFFB6C3D2) else Color(0xFFCFD9E6)
                    )
                }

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
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (colors.isDark) Color(0xFF9EA6B8) else Color(0xFFD0D4DE),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr(
                                language,
                                "Rekodi $totalRecordsCount za miezi yote · Hubadilika lengo likitimia",
                                "$totalRecordsCount records across all months · Changes only at completion"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (colors.isDark) Color(0xFF9EA6B8) else Color(0xFFD0D4DE),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (goals.isNotEmpty()) {
                        Text(
                            text = "$activeGoalsCount/$completedGoalsCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (colors.isDark) Color(0xFFB6C3D2) else Color(0xFFCFD9E6),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiSavingsGoalCard(
    goal: SavingsGoalEntity,
    historySummary: SavingsGoalHistorySummary,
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
    val recentLogs = remember(historySummary.orderedLogs) {
        historySummary.orderedLogs.take(3)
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
                text = formattedCurrent,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = formattedTarget,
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
                                text = tr(
                                    language,
                                    "Rekodi za Nyuma (${historySummary.recordCount})",
                                    "Past Records (${historySummary.recordCount})"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (historySummary.isCompleted) {
                                tr(language, "Lengo limetimia", "Goal completed")
                            } else {
                                tr(language, "Zinahifadhiwa hadi ikamilike", "Kept until completed")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (historySummary.isCompleted) colors.income else colors.savings,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    recentLogs.forEach { log ->
                        val logAmtText = remember(log.amount, log.isDeposit, currency) {
                            (if (log.isDeposit) "+" else "-") + FormatUtils.formatMoney(log.amount, currency)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${log.date} · ${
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

                    if (historySummary.recordCount > recentLogs.size) {
                        Text(
                            text = tr(
                                language,
                                "Angalia rekodi zote ${historySummary.recordCount} za akiba →",
                                "View all ${historySummary.recordCount} savings records →"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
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
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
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
    onSave: (SavingsGoalEntity) -> Unit
) {
    val colors = LocalMengiColors.current
    val keyId = initial?.id ?: "new_savings_goal"
    var title by rememberSaveable(keyId) { mutableStateOf(initial?.title ?: "") }
    var targetText by rememberSaveable(keyId, currency) { mutableStateOf(if ((initial?.targetAmount ?: 0.0) > 0) FormatUtils.formatEditableAmount(initial!!.targetAmount, currency) else "") }
    var currentText by rememberSaveable(keyId, currency) { mutableStateOf(if ((initial?.currentAmount ?: 0.0) > 0) FormatUtils.formatEditableAmount(initial!!.currentAmount, currency) else "0") }
    var targetDate by rememberSaveable(keyId) { mutableStateOf(initial?.targetDate ?: FormatUtils.addMonthsIso(FormatUtils.todayIso(), 6)) }
    var notes by rememberSaveable(keyId) { mutableStateOf(initial?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val hasUnsavedInput = title.isNotBlank() || targetText.isNotBlank() || notes.isNotBlank()

    val cleanCandidateTitle = remember(title) {
        val parsed = AutoAccountingEngine.parseSlashTag(title)
        (parsed.suggestedSavingsGoalTitle ?: AutoAccountingEngine.stripSlashTag(title).ifBlank { title.trim() })
            .trim().removePrefix("@").trim()
    }
    val goalUniqueCheck = remember(cleanCandidateTitle, existingGoals, initial?.id) {
        UniqueIdentityGuard.checkSavingsGoalTitleAvailability(
            candidateTitle = cleanCandidateTitle,
            existingGoals = existingGoals,
            editingGoalId = initial?.id
        )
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
                .widthIn(max = 345.dp)
                .heightIn(max = 460.dp)
                .testTag("savings_goal_editor_small_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("close_savings_goal_editor_btn")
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
                    verticalArrangement = Arrangement.spacedBy(7.dp)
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
                                        tr(language, "Kiasi cha sasa", "Current")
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
                            .height(40.dp)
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
                                )
                            )
                        },
                        enabled = cleanCandidateTitle.length >= 2,
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(40.dp)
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
    onSubmit: (Double, String, String) -> Unit
) {
    val colors = LocalMengiColors.current
    var amountText by rememberSaveable(goal.id, type) { mutableStateOf("") }
    var partyName by rememberSaveable(goal.id, type) { mutableStateOf("") }
    var note by rememberSaveable(goal.id, type) { mutableStateOf("") }
    val hasUnsavedInput = amountText.isNotBlank() || partyName.isNotBlank() || note.isNotBlank()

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
                .widthIn(max = 335.dp)
                .heightIn(max = 420.dp)
                .testTag("savings_txn_small_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (type == "deposit") tr(language, "Weka Akiba", "Deposit to Savings")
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
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(30.dp)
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
                    verticalArrangement = Arrangement.spacedBy(7.dp)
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
                                color = colors.savingsSoft
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.savings,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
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
                            .height(40.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            val cleanParty = AutoAccountingEngine.stripSlashTag(partyName)
                            if (amt > 0.0) onSubmit(amt, note.trim(), cleanParty)
                        },
                        shape = ReUiButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(40.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavingsHistorySheet(
    goal: SavingsGoalEntity,
    historySummary: SavingsGoalHistorySummary,
    currency: String,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalMengiColors.current
    val logs = historySummary.orderedLogs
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
                                    "Historia ya Akiba (${historySummary.recordCount} rekodi)",
                                    "Savings History (${historySummary.recordCount} records)"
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

                    if (!historySummary.isCompleted) {
                        Text(
                            text = tr(
                                language,
                                "Rekodi zote za nyuma zinahifadhiwa moja kwa moja hadi lengo litakapokamilika.",
                                "All past records stay preserved automatically until this goal is completed."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.savings
                        )
                    }

                    HorizontalDivider(color = colors.cardBorder)
                }
            }

            if (logs.isEmpty()) {
                item(key = "history_empty") {
                    Text(
                        tr(language, "Hakuna miamala ya akiba bado.", "No savings activity recorded yet."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = logs,
                    key = { _, log -> log.id },
                    contentType = { _, _ -> "savings_log_row" }
                ) { idx, log ->
                    val formattedLogAmount = remember(log.amount, log.isDeposit, currency) {
                        (if (log.isDeposit) "+" else "-") + FormatUtils.formatMoney(log.amount, currency)
                    }
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.note.ifBlank {
                                        if (log.isDeposit) tr(language, "Kuweka akiba", "Deposit")
                                        else tr(language, "Kutoa akiba", "Withdrawal")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    log.date,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formattedLogAmount,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (log.isDeposit) colors.income else colors.expense
                            )
                        }
                        if (idx < logs.lastIndex) {
                            HorizontalDivider(color = colors.cardBorder)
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
