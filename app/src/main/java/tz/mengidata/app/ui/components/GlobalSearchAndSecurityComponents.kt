package tz.mengidata.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.R
import tz.mengidata.app.data.accounting.DetectedAccountBalance
import tz.mengidata.app.data.accounting.DetectedAccountKind
import tz.mengidata.app.data.accounting.SavingsRecordEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.prefs.PinSecurityHelper
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.security.AppBiometricStatus
import tz.mengidata.app.ui.navigation.BillsRoute
import tz.mengidata.app.ui.navigation.HubRoute
import tz.mengidata.app.ui.navigation.InvoicesRoute
import tz.mengidata.app.ui.navigation.NetworkFeesRoute
import tz.mengidata.app.ui.navigation.SettingsRoute
import tz.mengidata.app.ui.navigation.TransactionsRoute
import tz.mengidata.app.ui.navigation.WalletRoute
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.util.Locale

private data class SearchResultRow(
    val id: String,
    val scope: String,
    val title: String,
    val subtitle: String,
    val amountText: String,
    val amountColor: Color,
    val accentColor: Color,
    val icon: ImageVector,
    val route: Any
)

private data class QuickJumpShortcut(
    val route: Any,
    val icon: ImageVector,
    val label: String,
    val accent: Color
)

@Composable
fun GlobalSearchSheet(
    transactions: List<TransactionEntity>,
    invoices: List<InvoiceWithItems>,
    bills: List<BillEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    savingsLogs: List<SavingsLogEntity> = emptyList(),
    detectedAccounts: List<DetectedAccountBalance> = emptyList(),
    selectedPeriod: PeriodFilter = PeriodFilter.MONTH,
    selectedPastMonthKey: String = FormatUtils.previousMonthKey(),
    currency: String,
    language: AppLanguage,
    onNavigate: (Any) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("all") }
    var popVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        popVisible = true
        runCatching { focusRequester.requestFocus() }
    }

    val txnAccent = colors.income
    val invoiceAccent = colors.savings
    val billAccent = colors.expense
    val savingsAccent = colors.warning

    val results = remember(
        query,
        scope,
        transactions,
        invoices,
        bills,
        savingsGoals,
        savingsLogs,
        detectedAccounts,
        selectedPeriod,
        selectedPastMonthKey,
        colors,
        language
    ) {
        val q = query.trim().lowercase(Locale.ROOT)
        val out = mutableListOf<SearchResultRow>()
        val resolvedPastKey = FormatUtils.resolvePastMonthKey(selectedPastMonthKey)
        val isPastMonth = selectedPeriod == PeriodFilter.LAST_MONTHS
        val activeMonthKey = if (isPastMonth) resolvedPastKey else FormatUtils.currentMonthKey()

        // Live Bank & Mobile Money accounts (shown for current periods only)
        if (!isPastMonth && (scope == "all" || scope == "accounts")) {
            detectedAccounts.filter { acc ->
                q.isEmpty() ||
                    acc.displayName.lowercase(Locale.ROOT).contains(q) ||
                    acc.walletChannel.lowercase(Locale.ROOT).contains(q) ||
                    acc.providerKey.lowercase(Locale.ROOT).contains(q) ||
                    acc.accountHint.lowercase(Locale.ROOT).contains(q) ||
                    acc.kind.label(language).lowercase(Locale.ROOT).contains(q)
            }.take(if (q.isEmpty()) 2 else 12).forEach { acc ->
                out += SearchResultRow(
                    id = "acc_${acc.id}",
                    scope = "accounts",
                    title = acc.displayName,
                    subtitle = listOf(acc.kind.label(language), acc.accountHint).filter { it.isNotBlank() }.joinToString(" · "),
                    amountText = FormatUtils.formatCompactMoney(acc.balance, currency),
                    amountColor = colors.income,
                    accentColor = colors.income,
                    icon = if (acc.kind == DetectedAccountKind.BANK) Icons.Rounded.AccountBalance else Icons.Rounded.AccountBalanceWallet,
                    route = WalletRoute
                )
            }
        }

        if (scope == "all" || scope == "txns") {
            transactions.filter { t ->
                FormatUtils.isDateInPeriod(t.date, selectedPeriod, resolvedPastKey) && (
                    q.isEmpty() ||
                        t.description.lowercase(Locale.ROOT).contains(q) ||
                        t.notes.lowercase(Locale.ROOT).contains(q) ||
                        t.party.lowercase(Locale.ROOT).contains(q) ||
                        t.category.lowercase(Locale.ROOT).contains(q) ||
                        FormatUtils.localizedCategory(t.category, language).lowercase(Locale.ROOT).contains(q) ||
                        t.method.lowercase(Locale.ROOT).contains(q) ||
                        FormatUtils.localizedMethod(t.method, language).lowercase(Locale.ROOT).contains(q) ||
                        t.reference.lowercase(Locale.ROOT).contains(q) ||
                        t.date.contains(q)
                    )
            }.take(if (q.isEmpty()) 2 else 20).forEach { t ->
                val localizedCat = FormatUtils.localizedCategory(t.category, language)
                out += SearchResultRow(
                    id = "txn_${t.id}",
                    scope = "txns",
                    title = t.description.ifBlank { localizedCat },
                    subtitle = listOf(t.party, localizedCat, t.date).filter { it.isNotBlank() }.joinToString(" · "),
                    amountText = (if (t.isIncome) "+" else "-") + FormatUtils.formatCompactMoney(t.amount, currency),
                    amountColor = if (t.isIncome) colors.income else colors.expense,
                    accentColor = txnAccent,
                    icon = Icons.Rounded.SwapHoriz,
                    route = TransactionsRoute
                )
            }
        }

        if (scope == "all" || scope == "invoices") {
            invoices.filter { inv ->
                val invDate = inv.invoice.issueDate.ifBlank { inv.invoice.dueDate }
                FormatUtils.isDateInPeriod(invDate, selectedPeriod, resolvedPastKey) && (
                    q.isEmpty() ||
                        inv.invoice.number.lowercase(Locale.ROOT).contains(q) ||
                        inv.invoice.customerName.lowercase(Locale.ROOT).contains(q) ||
                        inv.invoice.issueDate.contains(q) ||
                        inv.items.any { it.description.lowercase(Locale.ROOT).contains(q) }
                    )
            }.take(if (q.isEmpty()) 1 else 15).forEach { inv ->
                out += SearchResultRow(
                    id = "inv_${inv.invoice.id}",
                    scope = "invoices",
                    title = "${inv.invoice.number} · ${inv.invoice.customerName}",
                    subtitle = "${inv.invoice.issueDate} → ${inv.invoice.dueDate}",
                    amountText = FormatUtils.formatCompactMoney(inv.total, currency),
                    amountColor = if (inv.isPaid) colors.income else colors.warning,
                    accentColor = invoiceAccent,
                    icon = Icons.Rounded.Description,
                    route = InvoicesRoute
                )
            }
        }

        if (scope == "all" || scope == "bills") {
            bills.filter { b ->
                val billDate = if (b.paid && b.paidDate.isNotBlank()) b.paidDate else b.dueDate
                FormatUtils.isDateInPeriod(billDate, selectedPeriod, resolvedPastKey) && (
                    q.isEmpty() ||
                        b.name.lowercase(Locale.ROOT).contains(q) ||
                        b.notes.lowercase(Locale.ROOT).contains(q) ||
                        b.payee.lowercase(Locale.ROOT).contains(q) ||
                        b.category.lowercase(Locale.ROOT).contains(q) ||
                        FormatUtils.localizedCategory(b.category, language).lowercase(Locale.ROOT).contains(q) ||
                        b.dueDate.contains(q)
                    )
            }.take(if (q.isEmpty()) 1 else 15).forEach { b ->
                val subtitleParts = listOf(
                    b.notes.trim().take(28),
                    b.payee,
                    FormatUtils.localizedCategory(b.category, language),
                    b.dueDate
                ).filter { it.isNotBlank() }
                out += SearchResultRow(
                    id = "bill_${b.id}",
                    scope = "bills",
                    title = b.name,
                    subtitle = subtitleParts.joinToString(" · "),
                    amountText = FormatUtils.formatCompactMoney(b.amount, currency),
                    amountColor = if (b.paid) colors.income else colors.expense,
                    accentColor = billAccent,
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    route = BillsRoute
                )
            }
        }

        if (scope == "all" || scope == "savings") {
            val monthNetByGoal = savingsLogs
                .filter { FormatUtils.monthKey(it.date) == activeMonthKey }
                .groupBy { it.savingsId }
                .mapValues { (_, goalLogs) ->
                    goalLogs.sumOf { if (it.isDeposit) it.amount else -it.amount }.coerceAtLeast(0.0)
                }
            savingsGoals.filter { g ->
                q.isEmpty() ||
                    g.title.lowercase(Locale.ROOT).contains(q) ||
                    g.notes.lowercase(Locale.ROOT).contains(q)
            }.take(if (q.isEmpty()) 1 else 12).forEach { g ->
                val monthSaved = monthNetByGoal[g.id] ?: 0.0
                out += SearchResultRow(
                    id = "svg_${g.id}",
                    scope = "savings",
                    title = g.title,
                    subtitle = "${FormatUtils.shortMonthLabel(activeMonthKey, language)} · ${FormatUtils.formatCompactMoney(g.targetAmount, currency)}",
                    amountText = FormatUtils.formatCompactMoney(monthSaved, currency),
                    amountColor = colors.savings,
                    accentColor = savingsAccent,
                    icon = Icons.Rounded.Savings,
                    route = HubRoute
                )
            }
        }
        out
    }

    val quickShortcuts = remember(language, colors) {
        listOf(
            QuickJumpShortcut(WalletRoute, Icons.Rounded.AccountBalanceWallet, tr(language, "Wallet", "Wallet"), Color(0xFF0EA5E9)),
            QuickJumpShortcut(TransactionsRoute, Icons.Rounded.SwapHoriz, tr(language, "Miamala", "Ledger"), Color(0xFF10B981)),
            QuickJumpShortcut(BillsRoute, Icons.AutoMirrored.Rounded.ReceiptLong, tr(language, "Bili", "Bills"), Color(0xFFF43F5E)),
            QuickJumpShortcut(InvoicesRoute, Icons.Rounded.Description, tr(language, "Ankara", "Invoices"), Color(0xFF6366F1)),
            QuickJumpShortcut(HubRoute, Icons.Rounded.Savings, tr(language, "Akiba", "Savings"), Color(0xFFF59E0B)),
            QuickJumpShortcut(NetworkFeesRoute, Icons.Rounded.Percent, tr(language, "Makato", "Fees"), Color(0xFF8B5CF6)),
            QuickJumpShortcut(SettingsRoute, Icons.Rounded.Settings, tr(language, "Mipangilio", "Settings"), Color(0xFF64748B))
        )
    }

    val scopeTabs = remember(language, colors) {
        listOf(
            Triple("all", tr(language, "Yote", "All"), Color(0xFF3B82F6)),
            Triple("txns", tr(language, "Miamala", "Ledger"), colors.income),
            Triple("bills", tr(language, "Bili", "Bills"), colors.expense),
            Triple("invoices", tr(language, "Ankara", "Invoices"), colors.savings),
            Triple("savings", tr(language, "Akiba", "Savings"), colors.warning)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        // Translucent scrim backdrop — tap outside floating pop-view to dismiss
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.62f else 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedVisibility(
                visible = popVisible,
                enter = fadeIn(tween(150)) + scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(tween(110)) + scaleOut(
                    targetScale = 0.94f,
                    transformOrigin = TransformOrigin(0.5f, 0f)
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (colors.isDark) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            colors.cardBorder.copy(alpha = 0.95f)
                        }
                    ),
                    shadowElevation = if (colors.isDark) 18.dp else 22.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // Consume taps inside the floating pop card
                        )
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                        .testTag("global_search_pop_view")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        // Top Floating Spotlight Search Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = if (colors.isDark) {
                                                listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                                    colors.savings.copy(alpha = 0.22f)
                                                )
                                            } else {
                                                listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                                                    colors.savings.copy(alpha = 0.14f)
                                                )
                                            }
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = tr(
                                            language,
                                            "Tafuta miamala, M-Pesa, bili, ankara...",
                                            "Search ledger, M-Pesa, bills, invoices..."
                                        ),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { focusManager.clearFocus() }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .testTag("global_search_input")
                                )
                            }

                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.testTag("global_search_clear_btn")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = tr(language, "Futa", "Clear"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("global_search_close_btn")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = tr(language, "Funga utafutaji", "Close search"),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = colors.cardBorder.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        // Compact Scope Filter Pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            scopeTabs.forEach { (key, label, dotAccent) ->
                                val selected = scope == key
                                Surface(
                                    onClick = { scope = key },
                                    shape = CircleShape,
                                    color = if (selected) {
                                        dotAccent.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.2.dp else 0.8.dp,
                                        color = if (selected) dotAccent.copy(alpha = 0.65f) else colors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("global_search_scope_$key")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) dotAccent else dotAccent.copy(alpha = 0.55f))
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (selected) {
                                                if (colors.isDark) MaterialTheme.colorScheme.onSurface else dotAccent
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Quick Jump Strip when query is empty
                        if (query.isBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = tr(language, "Njia za Haraka", "Quick Jump"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickShortcuts.forEach { shortcut ->
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            onNavigate(shortcut.route)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = shortcut.accent.copy(alpha = if (colors.isDark) 0.14f else 0.09f),
                                        border = BorderStroke(1.dp, shortcut.accent.copy(alpha = 0.28f)),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = shortcut.icon,
                                                contentDescription = null,
                                                tint = shortcut.accent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = shortcut.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Section header inside the floating pop-view
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (query.isBlank()) {
                                    tr(language, "Hivi Karibuni", "Recent")
                                } else {
                                    tr(language, "Matokeo (${results.size})", "Results (${results.size})")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (query.isNotBlank() && results.isNotEmpty()) {
                                Text(
                                    text = tr(language, "Gusa kufungua", "Tap to open"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        if (results.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = tr(language, "Hakuna matokeo yanayolingana.", "No matching records found."),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = if (query.isBlank()) 224.dp else 348.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(results, key = { it.id }) { row ->
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            onNavigate(row.route)
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(
                                            alpha = if (colors.isDark) 0.72f else 0.70f
                                        ),
                                        border = BorderStroke(0.8.dp, colors.cardBorder.copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 11.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(row.accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = row.icon,
                                                    contentDescription = null,
                                                    tint = row.accentColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = row.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (row.subtitle.isNotBlank()) {
                                                    Text(
                                                        text = row.subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Text(
                                                text = row.amountText,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = row.amountColor
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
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
    }
}

@Composable
fun PinLockScreen(
    businessName: String,
    language: AppLanguage,
    pinLockEnabled: Boolean = true,
    biometricLockEnabled: Boolean = false,
    biometricStatus: AppBiometricStatus = AppBiometricStatus.READY,
    biometricErrorMessage: String? = null,
    onRequestBiometricUnlock: () -> Unit = {},
    onOpenBiometricSettings: () -> Unit = {},
    onVerifyPin: (String) -> Boolean
) {
    val colors = LocalMengiColors.current
    var entered by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(biometricLockEnabled) {
        if (biometricLockEnabled) {
            onRequestBiometricUnlock()
        }
    }

    fun appendDigit(d: String) {
        if (entered.length >= 4) return
        val next = entered + d
        entered = next
        isError = false
        if (next.length == 4) {
            val ok = onVerifyPin(next)
            if (!ok) {
                isError = true
                entered = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("pin_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.cardBorder),
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                modifier = Modifier
                    .size(78.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.mengidata_oneui_icon_1795525888393),
                    contentDescription = businessName.ifBlank { "VaultLedger" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = businessName.ifBlank { "VaultLedger" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = when {
                        isError -> tr(language, "Namba ya siri si sahihi. Jaribu tena.", "Incorrect PIN. Try again.")
                        !biometricErrorMessage.isNullOrBlank() -> biometricErrorMessage
                        biometricLockEnabled && !pinLockEnabled -> tr(
                            language,
                            "Taarifa za fedha zimefungwa. Thibitisha kwa Biometric kufungua.",
                            "Financial data is locked. Verify Biometrics to continue."
                        )
                        biometricLockEnabled && pinLockEnabled -> tr(
                            language,
                            "Fungua kwa Alama ya Kidole / Uso au ingiza PIN ya tarakimu 4",
                            "Unlock with Biometrics or enter your 4-digit PIN"
                        )
                        else -> tr(language, "Ingiza namba ya siri ya tarakimu 4 kufungua", "Enter 4-digit PIN to unlock")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError || !biometricErrorMessage.isNullOrBlank()) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (pinLockEnabled) {
                // 4 Security Code Dots (Theme-Adaptive Neutral)
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isError -> colors.expense
                                        filled -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Theme-Adaptive Numeric Keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf(if (biometricLockEnabled) "BIO" else "", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "" -> Spacer(Modifier.size(68.dp))
                                    "BIO" -> {
                                        Surface(
                                            onClick = onRequestBiometricUnlock,
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(1.dp, colors.cardBorder),
                                            modifier = Modifier
                                                .size(68.dp)
                                                .testTag("biometric_unlock_icon_btn")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Fingerprint,
                                                    contentDescription = tr(language, "Fungua kwa Biometric", "Unlock with Biometrics"),
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                    }
                                    "DEL" -> {
                                        Surface(
                                            onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, colors.cardBorder),
                                            modifier = Modifier
                                                .size(68.dp)
                                                .testTag("pin_key_del")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.Backspace,
                                                    contentDescription = tr(language, "Futa", "Delete"),
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            onClick = { appendDigit(key) },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, colors.cardBorder),
                                            modifier = Modifier
                                                .size(68.dp)
                                                .testTag("pin_key_$key")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.headlineMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Dedicated Biometric Vault Gate when Biometric Lock is active without a 4-digit PIN
                Surface(
                    shape = OneUiDialogShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.5.dp, colors.cardBorder),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = tr(language, "Ulinzi wa Biometric", "Biometric Security"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tr(language, "Ulinzi wa Faragha ya Fedha", "Financial Privacy Shield"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Button(
                            onClick = onRequestBiometricUnlock,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("biometric_unlock_button")
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = tr(language, "Fungua kwa Biometric", "Unlock with Biometrics"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (biometricStatus == AppBiometricStatus.NONE_ENROLLED) {
                            OutlinedButton(
                                onClick = onOpenBiometricSettings,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("biometric_enroll_fallback_btn")
                            ) {
                                Text(
                                    text = tr(language, "Sajili Alama ya Kidole / Kifuli", "Enroll Biometrics in Settings"),
                                    color = MaterialTheme.colorScheme.onSurface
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
fun PinSetupDialog(
    language: AppLanguage,
    isChangingExisting: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit
) {
    val colors = LocalMengiColors.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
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
                    text = if (isChangingExisting) tr(language, "Badili Namba ya Siri", "Change Security PIN")
                    else tr(language, "Weka Namba ya Siri (Tarakimu 4)", "Set 4-Digit Security PIN"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "Namba ya siri huhifadhiwa kwa usimbaji wa SHA-256 kulinda taarifa zako za biashara.",
                        "Your PIN is stored with salted SHA-256 hashing to protect your business records."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(4); error = null },
                    label = { Text(tr(language, "Namba ya Siri Mpya (tarakimu 4)", "New 4-Digit PIN")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = OneUiFieldShape,
                    colors = oneUiTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("pin_setup_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(4); error = null },
                    label = { Text(tr(language, "Thibitisha Namba ya Siri", "Confirm PIN")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = OneUiFieldShape,
                    colors = oneUiTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("pin_setup_confirm_input")
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
                HorizontalDivider(color = colors.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            if (!PinSecurityHelper.isValidPin(pin)) {
                                error = tr(language, "Weka tarakimu 4 kamili.", "Enter exactly 4 digits.")
                                return@Button
                            }
                            if (pin != confirmPin) {
                                error = tr(language, "Namba za siri hazilingani.", "PINs do not match.")
                                return@Button
                            }
                            onSavePin(pin)
                        },
                        shape = ReUiButtonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pin_setup_save_btn")
                    ) {
                        Text(tr(language, "Hifadhi Namba ya Siri", "Save PIN"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
