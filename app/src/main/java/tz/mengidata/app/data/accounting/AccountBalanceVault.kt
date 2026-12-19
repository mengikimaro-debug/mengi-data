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
 * [tz.mengidata.app.viewmodel.MengiViewModel] so live notifications update the UI immediately.
 */
object AccountBalanceVault {
    private const val PREFS_NAME = "mengidata_detected_accounts"
    private const val KEY_ACCOUNTS_JSON = "detected_accounts_v1"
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
            _accounts.value = loaded
            _autoSyncToWallet.value = runCatching {
                prefs.getBoolean(KEY_AUTO_SYNC_WALLET, false)
            }.getOrDefault(false)
            initialized = true
        }
    }

    fun upsertFromAlert(
        context: Context,
        parsed: ParsedAccountAlert,
        sourceLabel: String = "auto_notification",
        nowMillis: Long = System.currentTimeMillis()
    ): DetectedAccountBalance {
        ensureInitialized(context)
        val id = AccountAlertParser.accountIdFor(parsed.provider.providerKey, parsed.accountHint)
        val record = DetectedAccountBalance(
            id = id,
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
            updatedDateIso = FormatUtils.todayIso()
        )
        upsertRecord(context, record, emitAlert = true)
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

    fun setAutoSyncToWallet(context: Context, enabled: Boolean) {
        ensureInitialized(context)
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            runCatching { prefs.edit().putBoolean(KEY_AUTO_SYNC_WALLET, enabled).apply() }
            _autoSyncToWallet.value = enabled
        }
    }

    private const val DUPLICATE_ALERT_WINDOW_MS = 60_000L

    internal fun isDuplicateAlert(
        existing: DetectedAccountBalance?,
        incoming: DetectedAccountBalance,
        windowMs: Long = DUPLICATE_ALERT_WINDOW_MS
    ): Boolean {
        if (existing == null || incoming.sourceLabel != "auto_notification") return false
        val sameBalance = kotlin.math.abs(existing.balance - incoming.balance) <= 0.005
        val sameRef = existing.lastReference.equals(incoming.lastReference, ignoreCase = true)
        val sameTxnAmt = existing.lastTxnAmount == incoming.lastTxnAmount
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
}
