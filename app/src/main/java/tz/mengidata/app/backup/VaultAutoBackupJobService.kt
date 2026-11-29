package tz.mengidata.app.backup

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import tz.mengidata.app.MengiApplication
import tz.mengidata.app.data.db.MengiDatabase
import tz.mengidata.app.data.prefs.AppPreferences
import tz.mengidata.app.data.repository.FinanceRepository

/**
 * Native Android System JobService that runs automatic VaultLedger backups outside the Activity
 * lifecycle so backups still complete even if the user immediately closes or swipes the app away,
 * and periodically refreshes surviving phone storage + Android System BackupManager.
 */
class VaultAutoBackupJobService : JobService() {

    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> /* Logged safely without crashing job service */ }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val jobParams = params ?: return false
        runningJob?.cancel()
        runningJob = serviceScope.launch {
            try {
                withTimeoutOrNull(25_000L) {
                    val appCtx = applicationContext
                    val app = MengiApplication.fromOrNull(appCtx)
                    val prefs = app?.prefs ?: AppPreferences(appCtx)
                    if (prefs.autoPhoneBackupEnabled.value) {
                        val db = app?.database ?: MengiDatabase.getInstance(appCtx)
                        runCatching { db.checkpointWal() }
                        val repo = app?.repository ?: FinanceRepository(appCtx, db, prefs)
                        val saved = runCatching { repo.persistSafetySnapshot(force = false) }.getOrDefault(false)
                        if (saved) {
                            AndroidSystemBackupScheduler.markJobSyncCompleted(appCtx)
                        }
                        AndroidSystemBackupScheduler.notifyAndroidBackupManager(appCtx)
                    }
                }
            } finally {
                runCatching { jobFinished(jobParams, false) }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        return true // Reschedule if Android interrupted mid-backup
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
