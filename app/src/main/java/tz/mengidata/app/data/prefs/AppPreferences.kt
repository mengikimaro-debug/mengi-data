package tz.mengidata.app.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tz.mengidata.app.data.currency.CurrencyExchangeService
import tz.mengidata.app.data.currency.ExchangeRateSnapshot
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.ThemeMode
import tz.mengidata.app.system.PerformanceModePreference

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private inline fun safeEdit(block: android.content.SharedPreferences.Editor.() -> Unit) {
        runCatching {
            prefs.edit().apply(block).apply()
        }
    }

    private fun safeGetString(key: String, default: String): String =
        runCatching { prefs.getString(key, default) ?: default }.getOrDefault(default)

    private fun safeGetStringOrNull(key: String): String? =
        runCatching { prefs.getString(key, null) }.getOrNull()

    private fun safeGetBoolean(key: String, default: Boolean): Boolean =
        runCatching { prefs.getBoolean(key, default) }.getOrDefault(default)

    private fun safeGetLong(key: String, default: Long): Long =
        runCatching { prefs.getLong(key, default) }.getOrDefault(default)

    private fun safeGetLargeBillThreshold(): Double {
        if (prefs.contains(KEY_LARGE_BILL_THRESHOLD_BITS)) {
            val restored = runCatching {
                Double.fromBits(prefs.getLong(KEY_LARGE_BILL_THRESHOLD_BITS, DEFAULT_LARGE_BILL_THRESHOLD.toBits()))
            }.getOrNull()
            if (restored != null && restored.isFinite() && restored >= 1.0) {
                return restored
            }
        }
        val legacy = runCatching {
            prefs.getFloat(KEY_LARGE_BILL_THRESHOLD, DEFAULT_LARGE_BILL_THRESHOLD.toFloat()).toDouble()
        }.getOrDefault(DEFAULT_LARGE_BILL_THRESHOLD)
        return if (legacy.isFinite() && legacy >= 1.0) legacy else DEFAULT_LARGE_BILL_THRESHOLD
    }

    private val _themeMode = MutableStateFlow(ThemeMode.fromKey(safeGetString(KEY_THEME, ThemeMode.DARK.key)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(safeGetBoolean(KEY_DYNAMIC_COLOR, false))
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    private val _highContrastEnabled = MutableStateFlow(safeGetBoolean(KEY_HIGH_CONTRAST, false))
    val highContrastEnabled: StateFlow<Boolean> = _highContrastEnabled.asStateFlow()

    private val _performanceMode = MutableStateFlow(
        PerformanceModePreference.fromKey(safeGetString(KEY_PERFORMANCE_MODE, PerformanceModePreference.AUTO.key))
    )
    val performanceMode: StateFlow<PerformanceModePreference> = _performanceMode.asStateFlow()

    private val _language = MutableStateFlow(
        if (safeGetString(KEY_LANGUAGE, AppLanguage.SW.code) == AppLanguage.EN.code) {
            AppLanguage.EN
        } else {
            AppLanguage.SW
        }
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _autoUpdateEnabled = MutableStateFlow(safeGetBoolean(KEY_AUTO_UPDATE, true))
    val autoUpdateEnabled: StateFlow<Boolean> = _autoUpdateEnabled.asStateFlow()

    private val _lastUpdateCheckMs = MutableStateFlow(safeGetLong(KEY_LAST_UPDATE_CHECK, 0L))
    val lastUpdateCheckMs: StateFlow<Long> = _lastUpdateCheckMs.asStateFlow()

    private val _autoPhoneBackupEnabled = MutableStateFlow(safeGetBoolean(KEY_AUTO_PHONE_BACKUP, true))
    val autoPhoneBackupEnabled: StateFlow<Boolean> = _autoPhoneBackupEnabled.asStateFlow()

    private val _customBackupFolderUri = MutableStateFlow(safeGetString(KEY_CUSTOM_BACKUP_FOLDER_URI, ""))
    val customBackupFolderUri: StateFlow<String> = _customBackupFolderUri.asStateFlow()

    private val _privacyMaskEnabled = MutableStateFlow(safeGetBoolean(KEY_PRIVACY_MASK, false))
    val privacyMaskEnabled: StateFlow<Boolean> = _privacyMaskEnabled.asStateFlow()

    private val _antiScreenCopyEnabled = MutableStateFlow(safeGetBoolean(KEY_ANTI_SCREEN_COPY, false))
    val antiScreenCopyEnabled: StateFlow<Boolean> = _antiScreenCopyEnabled.asStateFlow()

    private val _pinLockEnabled = MutableStateFlow(
        !safeGetStringOrNull(KEY_PIN_HASH).isNullOrBlank() &&
            !safeGetStringOrNull(KEY_PIN_SALT).isNullOrBlank()
    )
    val pinLockEnabled: StateFlow<Boolean> = _pinLockEnabled.asStateFlow()

    private val _biometricLockEnabled = MutableStateFlow(safeGetBoolean(KEY_BIOMETRIC_LOCK, false))
    val biometricLockEnabled: StateFlow<Boolean> = _biometricLockEnabled.asStateFlow()

    private val _uninstallProtectionPreferred = MutableStateFlow(
        safeGetBoolean(KEY_UNINSTALL_PROTECTION_PREFERRED, false)
    )
    val uninstallProtectionPreferred: StateFlow<Boolean> = _uninstallProtectionPreferred.asStateFlow()

    private val _pendingReinstallRestore = MutableStateFlow(
        safeGetBoolean(KEY_PENDING_REINSTALL_RESTORE, false)
    )
    val pendingReinstallRestore: StateFlow<Boolean> = _pendingReinstallRestore.asStateFlow()

    private val _restorePromptDismissed = MutableStateFlow(
        safeGetBoolean(KEY_RESTORE_PROMPT_DISMISSED, false)
    )
    val restorePromptDismissed: StateFlow<Boolean> = _restorePromptDismissed.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(safeGetBoolean(KEY_NOTIFICATIONS_ENABLED, true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _billAlertsEnabled = MutableStateFlow(safeGetBoolean(KEY_BILL_ALERTS_ENABLED, true))
    val billAlertsEnabled: StateFlow<Boolean> = _billAlertsEnabled.asStateFlow()

    private val _transactionAlertsEnabled = MutableStateFlow(safeGetBoolean(KEY_TXN_ALERTS_ENABLED, true))
    val transactionAlertsEnabled: StateFlow<Boolean> = _transactionAlertsEnabled.asStateFlow()

    private val _savingsAlertsEnabled = MutableStateFlow(safeGetBoolean(KEY_SAVINGS_ALERTS_ENABLED, true))
    val savingsAlertsEnabled: StateFlow<Boolean> = _savingsAlertsEnabled.asStateFlow()

    private val _systemAlertsEnabled = MutableStateFlow(safeGetBoolean(KEY_SYSTEM_ALERTS_ENABLED, true))
    val systemAlertsEnabled: StateFlow<Boolean> = _systemAlertsEnabled.asStateFlow()

    private val _largeBillThreshold = MutableStateFlow(safeGetLargeBillThreshold())
    val largeBillThreshold: StateFlow<Double> = _largeBillThreshold.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.key).apply()
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _dynamicColorEnabled.value = enabled
    }

    fun setHighContrastEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply()
        _highContrastEnabled.value = enabled
    }

    fun setPerformanceMode(mode: PerformanceModePreference) {
        safeEdit { putString(KEY_PERFORMANCE_MODE, mode.key) }
        _performanceMode.value = mode
    }

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.SW) AppLanguage.EN else AppLanguage.SW
        setLanguage(next)
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_UPDATE, enabled).apply()
        _autoUpdateEnabled.value = enabled
    }

    fun setAutoPhoneBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PHONE_BACKUP, enabled).apply()
        _autoPhoneBackupEnabled.value = enabled
    }

    fun setCustomBackupFolderUri(uriString: String) {
        prefs.edit().putString(KEY_CUSTOM_BACKUP_FOLDER_URI, uriString).apply()
        _customBackupFolderUri.value = uriString
    }

    fun setPrivacyMaskEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVACY_MASK, enabled).apply()
        _privacyMaskEnabled.value = enabled
    }

    fun togglePrivacyMask() {
        setPrivacyMaskEnabled(!_privacyMaskEnabled.value)
    }

    fun setAntiScreenCopyEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ANTI_SCREEN_COPY, enabled).apply()
        _antiScreenCopyEnabled.value = enabled
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
        _biometricLockEnabled.value = enabled
    }

    fun setUninstallProtectionPreferred(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_UNINSTALL_PROTECTION_PREFERRED, enabled).apply()
        _uninstallProtectionPreferred.value = enabled
    }

    fun setPendingReinstallRestore(pending: Boolean) {
        prefs.edit().putBoolean(KEY_PENDING_REINSTALL_RESTORE, pending).apply()
        _pendingReinstallRestore.value = pending
    }

    fun setRestorePromptDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean(KEY_RESTORE_PROMPT_DISMISSED, dismissed).apply()
        _restorePromptDismissed.value = dismissed
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
        _notificationsEnabled.value = enabled
    }

    fun setBillAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BILL_ALERTS_ENABLED, enabled).apply()
        _billAlertsEnabled.value = enabled
    }

    fun setTransactionAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TXN_ALERTS_ENABLED, enabled).apply()
        _transactionAlertsEnabled.value = enabled
    }

    fun setSavingsAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SAVINGS_ALERTS_ENABLED, enabled).apply()
        _savingsAlertsEnabled.value = enabled
    }

    fun setSystemAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SYSTEM_ALERTS_ENABLED, enabled).apply()
        _systemAlertsEnabled.value = enabled
    }

    fun setLargeBillThreshold(amount: Double) {
        val safe = if (amount.isFinite() && amount >= 1.0) amount else 1.0
        prefs.edit()
            .putLong(KEY_LARGE_BILL_THRESHOLD_BITS, safe.toBits())
            .putFloat(KEY_LARGE_BILL_THRESHOLD, safe.toFloat())
            .apply()
        _largeBillThreshold.value = safe
    }

    fun getCachedExchangeRates(): ExchangeRateSnapshot {
        val raw = safeGetStringOrNull(KEY_EXCHANGE_RATES_JSON)
        val updatedAt = safeGetLong(KEY_EXCHANGE_RATES_UPDATED_MS, 0L)
        val parsed = raw?.let { CurrencyExchangeService.parseRatesJson(it) }
        return if (parsed != null) {
            ExchangeRateSnapshot(
                ratesPerUsd = parsed,
                updatedAtMillis = updatedAt,
                isLive = updatedAt > 0L
            )
        } else {
            ExchangeRateSnapshot(
                ratesPerUsd = CurrencyExchangeService.DEFAULT_RATES_PER_USD,
                updatedAtMillis = 0L,
                isLive = false
            )
        }
    }

    fun saveCachedExchangeRates(snapshot: ExchangeRateSnapshot) {
        val json = CurrencyExchangeService.serializeRatesJson(snapshot.ratesPerUsd)
        prefs.edit()
            .putString(KEY_EXCHANGE_RATES_JSON, json)
            .putLong(KEY_EXCHANGE_RATES_UPDATED_MS, snapshot.updatedAtMillis)
            .apply()
    }

    fun isExchangeRatesStale(maxAgeMs: Long = EXCHANGE_RATES_TTL_MS): Boolean {
        val updatedAt = safeGetLong(KEY_EXCHANGE_RATES_UPDATED_MS, 0L)
        if (updatedAt <= 0L) return true
        return System.currentTimeMillis() - updatedAt >= maxAgeMs
    }

    fun saveAppPin(pin: String): Boolean {
        if (!PinSecurityHelper.isValidPin(pin)) return false
        val salt = PinSecurityHelper.generateSalt()
        val hash = PinSecurityHelper.hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .apply()
        _pinLockEnabled.value = true
        return true
    }

    fun verifyAppPin(pin: String): Boolean {
        val salt = safeGetString(KEY_PIN_SALT, "")
        val hash = safeGetString(KEY_PIN_HASH, "")
        return PinSecurityHelper.verifyPin(pin, salt, hash)
    }

    fun clearAppPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .apply()
        _pinLockEnabled.value = false
    }

    fun recordUpdateCheckTime(timestampMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, timestampMs).apply()
        _lastUpdateCheckMs.value = timestampMs
    }

    fun shouldAutoCheckUpdates(): Boolean {
        if (!_autoUpdateEnabled.value) return false
        val now = System.currentTimeMillis()
        val last = safeGetLong(KEY_LAST_UPDATE_CHECK, 0L)
        if (now - last < AUTO_UPDATE_CHECK_INTERVAL_MS) return false
        recordUpdateCheckTime(now)
        return true
    }

    fun shouldRunDailyDueReminder(todayIso: String): Boolean {
        val last = safeGetStringOrNull(KEY_LAST_DUE_REMINDER_DATE)
        if (last == todayIso) return false
        prefs.edit().putString(KEY_LAST_DUE_REMINDER_DATE, todayIso).apply()
        return true
    }

    fun isSeeded(): Boolean = safeGetBoolean(KEY_INITIAL_SEEDED, false)

    fun markSeeded() {
        prefs.edit().putBoolean(KEY_INITIAL_SEEDED, true).apply()
    }

    companion object {
        const val DEFAULT_LARGE_BILL_THRESHOLD = 100_000.0
        private const val PREFS_NAME = "mengidata_preferences"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color_enabled"
        private const val KEY_HIGH_CONTRAST = "high_contrast_enabled"
        private const val KEY_PERFORMANCE_MODE = "device_performance_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_AUTO_UPDATE = "auto_update_enabled"
        private const val KEY_AUTO_PHONE_BACKUP = "auto_phone_backup_enabled"
        private const val KEY_CUSTOM_BACKUP_FOLDER_URI = "custom_backup_folder_uri"
        private const val KEY_PRIVACY_MASK = "privacy_mask_enabled"
        private const val KEY_ANTI_SCREEN_COPY = "anti_screen_copy_enabled"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_BILL_ALERTS_ENABLED = "bill_alerts_enabled"
        private const val KEY_TXN_ALERTS_ENABLED = "txn_alerts_enabled"
        private const val KEY_SAVINGS_ALERTS_ENABLED = "savings_alerts_enabled"
        private const val KEY_SYSTEM_ALERTS_ENABLED = "system_alerts_enabled"
        private const val KEY_LARGE_BILL_THRESHOLD = "large_bill_threshold_tzs"
        private const val KEY_LARGE_BILL_THRESHOLD_BITS = "large_bill_threshold_tzs_bits"
        private const val KEY_PIN_SALT = "app_pin_salt"
        private const val KEY_PIN_HASH = "app_pin_hash"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock_enabled"
        private const val KEY_UNINSTALL_PROTECTION_PREFERRED = "uninstall_protection_preferred"
        private const val KEY_PENDING_REINSTALL_RESTORE = "pending_reinstall_restore"
        private const val KEY_RESTORE_PROMPT_DISMISSED = "restore_prompt_dismissed"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check_ms"
        private const val KEY_LAST_DUE_REMINDER_DATE = "last_due_reminder_date"
        private const val KEY_INITIAL_SEEDED = "initial_db_seeded"
        private const val KEY_EXCHANGE_RATES_JSON = "exchange_rates_per_usd_json"
        private const val KEY_EXCHANGE_RATES_UPDATED_MS = "exchange_rates_updated_ms"
        private const val AUTO_UPDATE_CHECK_INTERVAL_MS = 60L * 60L * 1000L
        private const val EXCHANGE_RATES_TTL_MS = 30L * 60L * 1000L
    }
}
