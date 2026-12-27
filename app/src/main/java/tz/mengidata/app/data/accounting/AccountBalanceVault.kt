package tz.mengidata.app.data.accounting

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import tz.mengidata.app.i18n.FormatUtils

/**
 * Process-wide persistent vault for live detected Bank & Mobile Money account balances.
 * Shared safely between [tz.mengidata.app.system.BankMobileMoneyNotificationService] and
 * [tz.mengidata.app.viewmodel.MengiViewModel].
 *
 * SECURITY & TRUTH GUARANTEE:
 * Incoming automatic alerts are strictly queued in [pendingAlerts] and NEVER silently added
 * to the Ledger or Wallet without sending a system notification and receiving explicit user approval.
 */
object AccountBalanceVault {
    private const val PREFS_NAME = "mengidata_detected_accounts"
    private const val KEY_ACCOUNTS_JSON = "detected_accounts_v1"
    private const val KEY_PENDING_ALERTS_JSON = "pending_incoming_alerts_v1"
    private const val KEY_AUTO_SYNC_WALLET = "auto_sync_detected_to_wallet"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val lock = Any()
    @Volatile
    private var initialized = false

    private val _accounts = MutableStateFlow<List<DetectedAccountBalance>>(emptyList())
    val accounts: StateFlow<List<DetectedAccountBalance>> = _accounts.asStateFlow()

    private val _pendingAlerts = MutableStateFlow<List<DetectedAccountBalance>>(emptyList())
    val pendingAlerts: StateFlow<List<DetectedAccountBalance>> = _pendingAlerts.asStateFlow()

    // Always false: automatic silent Wallet/Ledger reconciliation is strictly disabled.
    private val _autoSyncToWallet = MutableStateFlow(false)
    val autoSyncToWallet: StateFlow<Boolean> = _autoSyncToWallet.asStateFlow()

    private val _lastDetectedAlert = MutableStateFlow<DetectedAccountBalance?>(null)
    val lastDetectedAlert: StateFlow<DetectedAccountBalance?> = _lastDetectedAlert.asStateFlow()

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = runCatching { prefs.getString(KEY_ACCOUNTS_JSON, null) }.getOrNull()
            val loaded = if (!raw.isNullOrBlank()) {
                runCatching { json.decodeFromString<List<DetectedAccountBalance>>(raw) }
                    .getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val rawPending = runCatching { prefs.getString(KEY_PENDING_ALERTS_JSON, null) }.getOrNull()
            val loadedPending = if (!rawPending.isNullOrBlank()) {
                runCatching { json.decodeFromString<List<DetectedAccountBalance>>(rawPending) }
                    .getOrDefault(emptyList())
            } else {
                emptyList()
            }
            _accounts.value = loaded
            _pendingAlerts.value = loadedPending
            // Enforce zero silent auto-add across upgrades too
            _autoSyncToWallet.value = false
            runCatching { prefs.edit().putBoolean(KEY_AUTO_SYNC_WALLET, false).apply() }
            initialized = true
        }
    }

    /**
     * Queues a newly detected Bank / Mobile Money alert for notification & explicit user review.
     * Returns the queued record if it is genuinely new (not a duplicate within 60s), or null if suppressed.
     */
    fun queueIncomingAlertForApproval(
        context: Context,
        parsed: ParsedAccountAlert,
        sourceLabel: String = "auto_notification",
        nowMillis: Long = System.currentTimeMillis()
    ): DetectedAccountBalance? {
        ensureInitialized(context)
        val baseId = AccountAlertParser.accountIdFor(parsed.provider.providerKey, parsed.accountHint)
        val incoming = DetectedAccountBalance(
            id = "${baseId}_$nowMillis",
            providerKey = parsed.provider.providerKey,
            displayName = parsed.provider.displayName,
            kind = parsed.provider.kind,
            walletChannel = parsed.provider.walletChannel,
            balance = FinancialMathEngine.safeMoney(parsed.balance),
            currency = parsed.currency,
            accountHint = parsed.accountHint,
            lastTxnAmount = parsed.txnAmount,
            lastTxnIsCredit = parsed.txnIsCredit,
            lastReference = parsed.reference,
            lastAlertSnippet = parsed.rawSnippet,
            sourceLabel = sourceLabel,
            updatedAtMillis = nowMillis,
            updatedDateIso = FormatUtils.todayIso(),
            hasExplicitBalance = parsed.hasExplicitBalance,
            lastInflowAmount = parsed.inflowAmount,
            lastOutflowAmount = parsed.outflowAmount,
            lastFeeAmount = parsed.feeAmount,
            lastCounterparty = parsed.counterparty
        )
        synchronized(lock) {
            val latestSameAccount = _pendingAlerts.value.firstOrNull {
                it.providerKey == incoming.providerKey && it.accountHint == incoming.accountHint
            } ?: _accounts.value.firstOrNull { it.id == baseId }

            if (isDuplicateAlert(latestSameAccount, incoming)) {
                return null
            }

            val updatedPending = (_pendingAlerts.value.filterNot { it.id == incoming.id } + incoming)
                .sortedByDescending { it.updatedAtMillis }
                .take(25)
            persistPendingLocked(context, updatedPending)
            _pendingAlerts.value = updatedPending
            _lastDetectedAlert.value = incoming
            return incoming
        }
    }

    /**
     * Approves a queued incoming alert after user review, moving its balance into [accounts]
     * and removing it from [pendingAlerts].
     */
    fun approvePendingAlert(context: Context, alertId: String): DetectedAccountBalance? {
        ensureInitialized(context)
        synchronized(lock) {
            val target = _pendingAlerts.value.firstOrNull { it.id == alertId } ?: return null
            val canonicalId = AccountAlertParser.accountIdFor(target.providerKey, target.accountHint)
            val list = _accounts.value.toMutableList()
            val idx = list.indexOfFirst { it.id == canonicalId }
            val existing = if (idx >= 0) list[idx] else null
            val resolvedBalance = if (target.hasExplicitBalance) target.balance else (existing?.balance ?: target.balance)
            val resolvedHasExplicit = target.hasExplicitBalance || (existing?.hasExplicitBalance == true)
            val approvedRecord = target.copy(
                id = canonicalId,
                balance = resolvedBalance,
                hasExplicitBalance = resolvedHasExplicit
            )

            if (idx >= 0) {
                list[idx] = approvedRecord
            } else {
                list.add(approvedRecord)
            }
            val remainingPending = _pendingAlerts.value.filterNot { it.id == alertId }
            persistLocked(context, list)
            persistPendingLocked(context, remainingPending)
            _accounts.value = list
            _pendingAlerts.value = remainingPending
            return approvedRecord
        }
    }

    fun dismissPendingAlert(context: Context, alertId: String): Boolean {
        ensureInitialized(context)
        synchronized(lock) {
            val before = _pendingAlerts.value.size
            val remaining = _pendingAlerts.value.filterNot { it.id == alertId }
            if (remaining.size == before) return false
            persistPendingLocked(context, remaining)
            _pendingAlerts.value = remaining
            return true
        }
    }

    fun upsertFromAlert(
        context: Context,
        parsed: ParsedAccountAlert,
        sourceLabel: String = "sms_scan",
        nowMillis: Long = System.currentTimeMillis()
    ): DetectedAccountBalance {
        ensureInitialized(context)
        val id = AccountAlertParser.accountIdFor(parsed.provider.providerKey, parsed.accountHint)
        val existing = synchronized(lock) { _accounts.value.firstOrNull { it.id == id } }
        val resolvedBalance = if (parsed.hasExplicitBalance) {
            FinancialMathEngine.safeMoney(parsed.balance)
        } else {
            existing?.balance ?: 0.0
        }
        val resolvedHasExplicit = parsed.hasExplicitBalance || (existing?.hasExplicitBalance == true)
        val record = DetectedAccountBalance(
            id = id,
            providerKey = parsed.provider.providerKey,
            displayName = parsed.provider.displayName,
            kind = parsed.provider.kind,
            walletChannel = parsed.provider.walletChannel,
            balance = resolvedBalance,
            currency = parsed.currency,
            accountHint = parsed.accountHint,
            lastTxnAmount = parsed.txnAmount,
            lastTxnIsCredit = parsed.txnIsCredit,
            lastReference = parsed.reference,
            lastAlertSnippet = parsed.rawSnippet,
            sourceLabel = sourceLabel,
            updatedAtMillis = nowMillis,
            updatedDateIso = FormatUtils.todayIso(),
            hasExplicitBalance = resolvedHasExplicit,
            lastInflowAmount = parsed.inflowAmount,
            lastOutflowAmount = parsed.outflowAmount,
            lastFeeAmount = parsed.feeAmount,
            lastCounterparty = parsed.counterparty
        )
        upsertRecord(context, record, emitAlert = false)
        return record
    }

    fun upsertManual(
        context: Context,
        providerKey: String,
        displayName: String,
        kind: DetectedAccountKind,
        walletChannel: String,
        balance: Double,
        currency: String = "TZS",
        accountHint: String = ""
    ): DetectedAccountBalance {
        ensureInitialized(context)
        val id = AccountAlertParser.accountIdFor(providerKey, accountHint)
        val record = DetectedAccountBalance(
            id = id,
            providerKey = providerKey,
            displayName = displayName.trim().ifBlank { providerKey },
            kind = kind,
            walletChannel = walletChannel.trim().ifBlank { if (kind == DetectedAccountKind.BANK) "Bank" else "M-Pesa" },
            balance = FinancialMathEngine.safeMoney(balance),
            currency = currency.ifBlank { "TZS" },
            accountHint = accountHint.trim(),
            sourceLabel = "manual",
            updatedAtMillis = System.currentTimeMillis(),
            updatedDateIso = FormatUtils.todayIso()
        )
        upsertRecord(context, record, emitAlert = false)
        return record
    }

    fun deleteAccount(context: Context, accountId: String) {
        ensureInitialized(context)
        synchronized(lock) {
            val updated = _accounts.value.filterNot { it.id == accountId }
            persistLocked(context, updated)
            _accounts.value = updated
        }
    }

    fun setAutoSyncToWallet(context: Context, @Suppress("UNUSED_PARAMETER") enabled: Boolean) {
        ensureInitialized(context)
        synchronized(lock) {
            // Strictly prohibit silent auto-add without user notification & approval.
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            runCatching { prefs.edit().putBoolean(KEY_AUTO_SYNC_WALLET, false).apply() }
            _autoSyncToWallet.value = false
        }
    }

    private const val DUPLICATE_ALERT_WINDOW_MS = 60_000L

    internal fun isDuplicateAlert(
        existing: DetectedAccountBalance?,
        incoming: DetectedAccountBalance,
        windowMs: Long = DUPLICATE_ALERT_WINDOW_MS
    ): Boolean {
        if (existing == null || incoming.sourceLabel != "auto_notification") return false
        val sameBalance = kotlin.math.abs(existing.balance - incoming.balance) <= 0.005 &&
            existing.hasExplicitBalance == incoming.hasExplicitBalance
        val sameRef = existing.lastReference.equals(incoming.lastReference, ignoreCase = true)
        val sameTxnAmt = existing.lastTxnAmount == incoming.lastTxnAmount &&
            kotlin.math.abs(existing.lastInflowAmount - incoming.lastInflowAmount) <= 0.005 &&
            kotlin.math.abs(existing.lastOutflowAmount - incoming.lastOutflowAmount) <= 0.005 &&
            kotlin.math.abs(existing.lastFeeAmount - incoming.lastFeeAmount) <= 0.005
        val deltaMs = kotlin.math.abs(incoming.updatedAtMillis - existing.updatedAtMillis)
        return sameBalance && sameRef && sameTxnAmt && deltaMs <= windowMs
    }

    private fun upsertRecord(context: Context, record: DetectedAccountBalance, emitAlert: Boolean) {
        synchronized(lock) {
            val list = _accounts.value.toMutableList()
            val idx = list.indexOfFirst { it.id == record.id }
            val existing = if (idx >= 0) list[idx] else null
            if (emitAlert && isDuplicateAlert(existing, record)) {
                return
            }
            if (idx >= 0) {
                list[idx] = record
            } else {
                list.add(record)
            }
            persistLocked(context, list)
            _accounts.value = list
            if (emitAlert) {
                _lastDetectedAlert.value = record
            }
        }
    }

    private fun persistLocked(context: Context, list: List<DetectedAccountBalance>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        runCatching {
            val encoded = json.encodeToString(list)
            prefs.edit().putString(KEY_ACCOUNTS_JSON, encoded).apply()
        }
    }

    private fun persistPendingLocked(context: Context, list: List<DetectedAccountBalance>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        runCatching {
            val encoded = json.encodeToString(list)
            prefs.edit().putString(KEY_PENDING_ALERTS_JSON, encoded).apply()
        }
    }
}
