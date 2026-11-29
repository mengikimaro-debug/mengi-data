package tz.mengidata.app

import android.app.Application
import android.content.Context
import tz.mengidata.app.data.db.MengiDatabase
import tz.mengidata.app.data.prefs.AppPreferences
import tz.mengidata.app.data.repository.FinanceRepository
import tz.mengidata.app.notifications.MengiNotificationManager
import tz.mengidata.app.system.SystemStabilityEngine
import tz.mengidata.app.updater.AppUpdateManager

/**
 * Process-level Application container for VaultLedger.
 *
 * Centralizes thread-safe singletons (`AppPreferences`, `MengiDatabase`, `FinanceRepository`,
 * `MengiNotificationManager`, `AppUpdateManager`) across MainActivity, MengiViewModel,
 * VaultAutoBackupJobService, VaultAndroidBackupAgent, and EveningReminderReceiver so background
 * jobs never leak duplicate repositories or race on SharedPreferences / auto-backup scopes.
 */
class MengiApplication : Application() {

    val prefs: AppPreferences by lazy {
        AppPreferences(this)
    }

    val database: MengiDatabase by lazy {
        MengiDatabase.getInstance(this)
    }

    val repository: FinanceRepository by lazy {
        FinanceRepository(this, database, prefs)
    }

    val notificationManager: MengiNotificationManager by lazy {
        MengiNotificationManager(this)
    }

    val updateManager: AppUpdateManager by lazy {
        AppUpdateManager(this)
    }

    override fun onCreate() {
        super.onCreate()
        SystemStabilityEngine.installCrashGuard(
            context = this,
            dbProvider = { database }
        )
    }

    companion object {
        fun fromOrNull(context: Context): MengiApplication? {
            return context.applicationContext as? MengiApplication
        }
    }
}
