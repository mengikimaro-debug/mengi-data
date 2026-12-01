package tz.mengidata.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import tz.mengidata.app.MengiApplication
import tz.mengidata.app.backup.AndroidSystemBackupScheduler
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.MengiDatabase
import tz.mengidata.app.data.prefs.AppPreferences

/**
 * Fires every evening at 19:00 (and on device reboot) to:
 * 1. Keep the daily evening schedule and Android System Auto-Backup JobScheduler armed.
 * 2. Remind the user about any pending ledger transactions (with their details/maelezo).
 * 3. Remind the user about all unpaid bills (bili ambazo hazijalipwa).
 */
class EveningReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            runCatching { EveningReminderScheduler.scheduleDailyEveningReminder(appCtx) }
            runCatching { AndroidSystemBackupScheduler.ensurePeriodicBackupScheduled(appCtx) }
            return
        }

        if (action != EveningReminderScheduler.ACTION_DAILY_EVENING_REMINDER) return

        // Always arm tomorrow evening's reminder & trigger a daily Android System backup check
        runCatching { EveningReminderScheduler.scheduleDailyEveningReminder(appCtx) }
        runCatching { AndroidSystemBackupScheduler.ensurePeriodicBackupScheduled(appCtx) }
        runCatching { AndroidSystemBackupScheduler.scheduleImmediateBackup(appCtx, delayMs = 2_000L) }

        val pendingResult = goAsync()
        val handler = CoroutineExceptionHandler { _, _ -> /* Guarded against background receiver crash */ }
        CoroutineScope(SupervisorJob() + Dispatchers.IO + handler).launch {
            try {
                // Hard 8-second cap so BroadcastReceiver can never hit Android's 10s ANR timeout
                withTimeoutOrNull(8_000L) {
                    val app = MengiApplication.fromOrNull(appCtx)
                    val prefs = app?.prefs ?: AppPreferences(appCtx)
                    if (!prefs.notificationsEnabled.value) return@withTimeoutOrNull

                    val db = app?.database ?: MengiDatabase.getInstance(appCtx)
                    val notifier = app?.notificationManager ?: MengiNotificationManager(appCtx)
                    runCatching { notifier.ensureNotificationChannels() }

                    val settings = runCatching { db.settingsDao().getSettings() }.getOrNull()
                        ?: BusinessSettingsEntity()
                    val currency = settings.currency.ifBlank { "TZS" }
                    val language = prefs.language.value

                    if (prefs.transactionAlertsEnabled.value) {
                        val pendingTxns = runCatching { db.pendingTransactionDao().getAll() }
                            .getOrDefault(emptyList())
                        if (pendingTxns.isNotEmpty()) {
                            runCatching {
                                notifier.notifyPendingTransactionsReminder(
                                    pendingItems = pendingTxns,
                                    currency = currency,
                                    language = language
                                )
                            }
                        }
                    }

                    if (prefs.billAlertsEnabled.value) {
                        val bills = runCatching { db.billDao().getAll() }
                            .getOrDefault(emptyList())
                        if (bills.any { !it.paid }) {
                            runCatching {
                                notifier.notifyUnpaidBillsEveningReminder(
                                    bills = bills,
                                    currency = currency,
                                    language = language
                                )
                            }
                        }
                    }
                }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}
