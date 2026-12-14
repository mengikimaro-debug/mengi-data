package tz.mengidata.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.R
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.prefs.PinSecurityHelper
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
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
    val icon: ImageVector,
    val route: Any
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    transactions: List<TransactionEntity>,
    invoices: List<InvoiceWithItems>,
    bills: List<BillEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    currency: String,
    language: AppLanguage,
    onNavigate: (Any) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("all") }

    val results = remember(query, scope, transactions, invoices, bills, savingsGoals, colors) {
        val q = query.trim().lowercase(Locale.ROOT)
        val out = mutableListOf<SearchResultRow>()

        if (scope == "all" || scope == "txns") {
            transactions.filter { t ->
                val localizedCat = FormatUtils.localizedCategory(t.category, language)
                val localizedMethod = FormatUtils.localizedMethod(t.method, language)
                q.isEmpty() ||
                    t.description.lowercase(Locale.ROOT).contains(q) ||
                    t.party.lowercase(Locale.ROOT).contains(q) ||
                    t.category.lowercase(Locale.ROOT).contains(q) ||
                    localizedCat.lowercase(Locale.ROOT).contains(q) ||
                    t.method.lowercase(Locale.ROOT).contains(q) ||
                    localizedMethod.lowercase(Locale.ROOT).contains(q) ||
                    t.reference.lowercase(Locale.ROOT).contains(q)
            }.take(if (q.isEmpty()) 4 else 25).forEach { t ->
                val localizedCat = FormatUtils.localizedCategory(t.category, language)
                out += SearchResultRow(
                    id = "txn_${t.id}",
                    scope = "txns",
                    title = t.description.ifBlank { localizedCat },
                    subtitle = listOf(t.party, localizedCat, t.date).filter { it.isNotBlank() }.joinToString(" · "),
                    amountText = (if (t.isIncome) "+" else "-") + FormatUtils.formatCompactMoney(t.amount, currency),
                    amountColor = if (t.isIncome) colors.income else colors.expense,
                    icon = Icons.Rounded.AccountBalanceWallet,
                    route = TransactionsRoute
                )
            }
        }

        if (scope == "all" || scope == "invoices") {
            invoices.filter { inv ->
                q.isEmpty() ||
                    inv.invoice.number.lowercase(Locale.ROOT).contains(q) ||
                    inv.invoice.customerName.lowercase(Locale.ROOT).contains(q) ||
                    inv.items.any { it.description.lowercase(Locale.ROOT).contains(q) }
            }.take(if (q.isEmpty()) 3 else 20).forEach { inv ->
                out += SearchResultRow(
                    id = "inv_${inv.invoice.id}",
                    scope = "invoices",
                    title = "${inv.invoice.number} · ${inv.invoice.customerName}",
                    subtitle = "${inv.invoice.issueDate} → ${inv.invoice.dueDate}",
                    amountText = FormatUtils.formatCompactMoney(inv.total, currency),
                    amountColor = if (inv.isPaid) colors.income else colors.warning,
                    icon = Icons.Rounded.Description,
                    route = InvoicesRoute
                )
            }
        }

        if (scope == "all" || scope == "bills") {
            bills.filter { b ->
                val localizedCat = FormatUtils.localizedCategory(b.category, language)
                q.isEmpty() ||
                    b.name.lowercase(Locale.ROOT).contains(q) ||
                    b.payee.lowercase(Locale.ROOT).contains(q) ||
                    b.category.lowercase(Locale.ROOT).contains(q) ||
                    localizedCat.lowercase(Locale.ROOT).contains(q)
            }.take(if (q.isEmpty()) 3 else 20).forEach { b ->
                out += SearchResultRow(
                    id = "bill_${b.id}",
                    scope = "bills",
                    title = b.name,
                    subtitle = listOf(b.payee, FormatUtils.localizedCategory(b.category, language), b.dueDate).filter { it.isNotBlank() }.joinToString(" · "),
                    amountText = FormatUtils.formatCompactMoney(b.amount, currency),
                    amountColor = if (b.paid) colors.income else colors.expense,
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    route = BillsRoute
                )
            }
        }

        if (scope == "all" || scope == "savings") {
            savingsGoals.filter { g ->
                q.isEmpty() ||
                    g.title.lowercase(Locale.ROOT).contains(q) ||
                    g.notes.lowercase(Locale.ROOT).contains(q)
            }.take(if (q.isEmpty()) 2 else 15).forEach { g ->
                out += SearchResultRow(
                    id = "svg_${g.id}",
                    scope = "savings",
                    title = g.title,
                    subtitle = "${g.progressPercent}% · ${FormatUtils.formatCompactMoney(g.targetAmount, currency)}",
                    amountText = FormatUtils.formatCompactMoney(g.currentAmount, currency),
                    amountColor = colors.savings,
                    icon = Icons.Rounded.Savings,
                    route = HubRoute
                )
            }
        }
        out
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
                .fillMaxHeight(0.86f)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedCherryPulseDot(size = 8.dp, isDark = colors.isDark)
                Text(
                    text = tr(language, "Utafutaji & Amri za Haraka", "Search & Quick Commands"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr(language, "Tafuta miamala, M-Pesa, ankara, bili, akiba...", "Search ledger, M-Pesa, invoices, bills, savings...")) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = tr(language, "Futa", "Clear"))
                        }
                    }
                } else null,
                singleLine = true,
                shape = OneUiFieldShape,
                colors = oneUiTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )

            // 1-Tap Quick Command Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(WalletRoute, Icons.Rounded.AccountBalanceWallet, tr(language, "Wallet", "Wallet")),
                    Triple(TransactionsRoute, Icons.Rounded.SwapHoriz, tr(language, "Miamala", "Ledger")),
                    Triple(InvoicesRoute, Icons.Rounded.Description, tr(language, "Ankara", "Invoices")),
                    Triple(BillsRoute, Icons.AutoMirrored.Rounded.ReceiptLong, tr(language, "Bili", "Bills")),
                    Triple(HubRoute, Icons.Rounded.Savings, tr(language, "Akiba", "Savings")),
                    Triple(NetworkFeesRoute, Icons.Rounded.Percent, tr(language, "Makato", "Fees")),
                    Triple(SettingsRoute, Icons.Rounded.Settings, tr(language, "Mipangilio", "Settings"))
                ).forEach { (route, icon, label) ->
                    Surface(
                        onClick = {
                            onDismiss()
                            onNavigate(route)
                        },
                        shape = ReUiButtonShape,
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "all" to tr(language, "Yote", "All"),
                    "txns" to tr(language, "Miamala", "Ledger"),
                    "invoices" to tr(language, "Ankara", "Invoices"),
                    "bills" to tr(language, "Bili", "Bills"),
                    "savings" to tr(language, "Akiba", "Savings")
                ).forEach { (key, label) ->
                    val selected = scope == key
                    Surface(
                        onClick = { scope = key },
                        shape = ReUiButtonShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            colors.subtleSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else colors.cardBorder
                        )
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (results.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Search,
                    title = tr(language, "Hakuna matokeo", "No matching records")
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results, key = { it.id }) { row ->
                        MengiCard(
                            onClick = {
                                onDismiss()
                                onNavigate(row.route)
                            },
                            contentPadding = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(colors.subtleSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(row.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = row.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = row.amountText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = row.amountColor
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
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.heroStart, colors.heroMid, colors.heroEnd)
                )
            )
            .testTag("pin_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        HeroArchitecturalBackdrop(modifier = Modifier.matchParentSize())
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF14151A),
                border = BorderStroke(1.dp, Color(0xFF2E323D)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(78.dp)
                    .cherryRedPartialNeonEdge(
                        cornerRadius = 24.dp,
                        isDark = true,
                        startFraction = 0.1f,
                        endFraction = 0.42f
                    )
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
                    color = Color(0xFFF3F4F6)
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
                    color = if (isError || !biometricErrorMessage.isNullOrBlank()) Color(0xFFC88484) else Color(0xFFA8ADB8),
                    textAlign = TextAlign.Center
                )
            }

            if (pinLockEnabled) {
                // 4 Security Code Dots (Matte ReUI Neutral)
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isError -> Color(0xFFC88484)
                                        filled -> Color(0xFFD0D4DE)
                                        else -> Color(0xFF2B2E38)
                                    }
                                )
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Jet Black & Smoke Grey Numeric Keypad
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
                                            color = Color(0xFF3E434F),
                                            border = BorderStroke(1.2.dp, Color(0xFF686F80)),
                                            modifier = Modifier
                                                .size(68.dp)
                                                .testTag("biometric_unlock_icon_btn")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Fingerprint,
                                                    contentDescription = tr(language, "Fungua kwa Biometric", "Unlock with Biometrics"),
                                                    tint = Color(0xFFFFFFFF),
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                    }
                                    "DEL" -> {
                                        Surface(
                                            onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                                            shape = CircleShape,
                                            color = Color(0xFF14151A),
                                            border = BorderStroke(1.dp, Color(0xFF2B2E38)),
                                            modifier = Modifier
                                                .size(68.dp)
                                                .testTag("pin_key_del")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.Backspace,
                                                    contentDescription = tr(language, "Futa", "Delete"),
                                                    tint = Color(0xFFF3F4F6),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            onClick = { appendDigit(key) },
                                            shape = CircleShape,
                                            color = Color(0xFF1C1E26),
                                            border = BorderStroke(1.dp, Color(0xFF2F333E)),
                                            modifier = Modifier
                                                .size(68.dp)
                                                .testTag("pin_key_$key")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = Color(0xFFF3F4F6)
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
                    color = Color(0xFF121317),
                    border = BorderStroke(1.dp, Color(0xFF2B2E38)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF23262F),
                            border = BorderStroke(1.5.dp, Color(0xFF5D6373)),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = tr(language, "Ulinzi wa Biometric", "Biometric Security"),
                                    tint = Color(0xFFF2F3F5),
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
                                tint = Color(0xFFA7ACB8),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tr(language, "Ulinzi wa Faragha ya Fedha", "Financial Privacy Shield"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD6DAE2)
                            )
                        }

                        Button(
                            onClick = onRequestBiometricUnlock,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF3E434F),
                                contentColor = Color(0xFFFFFFFF)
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
                                border = BorderStroke(1.dp, Color(0xFF3A3F4B)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("biometric_enroll_fallback_btn")
                            ) {
                                Text(
                                    text = tr(language, "Sajili Alama ya Kidole / Kifuli", "Enroll Biometrics in Settings"),
                                    color = Color(0xFFD6DAE2)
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
