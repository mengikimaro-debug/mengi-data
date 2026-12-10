package tz.mengidata.app.data.db

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import tz.mengidata.app.backup.AndroidSystemBackupScheduler
import tz.mengidata.app.data.accounting.FullVaultRecoveryEngine
import tz.mengidata.app.i18n.FormatUtils
import java.io.File
import java.io.FileOutputStream

data class SavedPublicPdf(
    val displayName: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val absolutePath: String? = null,
    val contentUri: Uri? = null,
    val locationLabel: String = "Documents/Mengidata/Ankara"
)

data class PhoneStorageStatus(
    val hasInternalBackup: Boolean = false,
    val hasPhoneStorageBackup: Boolean = false,
    val hasPublicDocumentsBackup: Boolean = false,
    val hasDownloadMirrorBackup: Boolean = false,
    val hasCustomFolderBackup: Boolean = false,
    val hasPreClearBackup: Boolean = false,
    val lastSyncedMillis: Long = 0L,
    val lastPublicSyncedMillis: Long = 0L,
    val backupSizeBytes: Long = 0L,
    val dailySnapshotCount: Int = 0,
    val phoneBackupPathLabel: String = "Documents/Mengidata/Mengidata_Database_Backup.json",
    val customFolderLabel: String = "",
    val androidSystemBackupArmed: Boolean = false,
    val lastAndroidBackupSignalMillis: Long = 0L,
    val storageAccessGranted: Boolean = false,
    val isSyncingNow: Boolean = false
) {
    val hasAnyBackup: Boolean
        get() = hasInternalBackup || hasPhoneStorageBackup || hasPublicDocumentsBackup || hasDownloadMirrorBackup || hasCustomFolderBackup || hasPreClearBackup
}

private data class BackupCandidate(
    val json: String,
    val isRealUserData: Boolean,
    val timestampMillis: Long,
    val recordCount: Int,
    val sourceLabel: String
)

/**
 * Bulletproof multi-layer durable phone storage vault for VaultLedger (Android 13–16).
 *
 * Mirrors real user data automatically to:
 * 1. Atomic rolling internal snapshots (`latest` + `previous` + `pre-clear`)
 * 2. App-specific external phone storage (`Android/data/.../Documents/MengidataDatabase/` + 7-day history)
 * 3. Public `Documents/Mengidata/Mengidata_Database_Backup.json` + 14-day `History/` (survives uninstall!)
 * 4. Redundant Public `Download/VaultLedger/VaultLedger_AutoBackup.json` (survives uninstall!)
 * 5. Optional user-chosen SAF folder (`OpenDocumentTree` persistent URI permission)
 *
 * Safety guarantees:
 * - Unmodified Demo Data NEVER overwrites public phone backups.
 * - Atomic FUSE-safe writes never delete an existing backup unless the replacement is verified.
 * - Auto-restore scans ALL public/history/MediaStore/Downloads files and always prioritizes real user data over demo data.
 */
class PhoneStorageVault(private val context: Context) {

    @Volatile
    private var customFolderTreeUri: Uri? = null

    private val _statusFlow = MutableStateFlow(PhoneStorageStatus())
    val statusFlow: StateFlow<PhoneStorageStatus> = _statusFlow.asStateFlow()

    fun setCustomFolderUri(uriString: String) {
        customFolderTreeUri = uriString.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }

    fun getStatus(): PhoneStorageStatus {
        val fresh = computeStatus(isSyncing = _statusFlow.value.isSyncingNow)
        _statusFlow.value = fresh
        return fresh
    }

    fun refreshStatus() {
        _statusFlow.value = computeStatus(isSyncing = _statusFlow.value.isSyncingNow)
    }

    private fun internalLatestFile(): File = File(context.filesDir, INTERNAL_LATEST_FILE)
    private fun internalPrevFile(): File = File(context.filesDir, INTERNAL_PREV_FILE)
    private fun preClearFile(): File = File(context.filesDir, PRE_CLEAR_FILE)
    private fun internalArchiveDir(): File = File(context.filesDir, INTERNAL_ARCHIVE_DIR).apply { if (!exists()) mkdirs() }

    private fun externalFolder(): File? {
        val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: return null
        return File(docsDir, EXTERNAL_SUBDIR).apply { if (!exists()) mkdirs() }
    }

    private fun externalBackupFile(): File? = externalFolder()?.let { File(it, EXTERNAL_BACKUP_FILE) }

    private fun externalHistoryDir(): File? = externalFolder()?.let {
        File(it, "history").apply { if (!exists()) mkdirs() }
    }

    private fun externalArchiveDir(): File? = externalFolder()?.let {
        File(it, "archive").apply { if (!exists()) mkdirs() }
    }

    fun hasAllFilesAccess(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()
    }

    private fun publicMengidataRootDir(): File {
        val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        return File(docs, PUBLIC_FOLDER)
    }

    private fun publicVaultLedgerDocsDir(): File {
        val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        return File(docs, PUBLIC_SECONDARY_FOLDER)
    }

    private fun publicVaultLedgerDownloadsDir(): File {
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(downloads, PUBLIC_SECONDARY_FOLDER)
    }

    private fun publicBackupFileDirect(): File = File(publicMengidataRootDir(), PUBLIC_BACKUP_FILE)

    private fun publicSecondaryBackupFileDirect(): File =
        File(publicVaultLedgerDownloadsDir(), PUBLIC_SECONDARY_BACKUP_FILE)

    private fun publicHistoryDirDirect(): File = File(publicMengidataRootDir(), PUBLIC_HISTORY_SUBFOLDER)

    private fun publicInvoicesDirDirect(): File = File(publicMengidataRootDir(), PUBLIC_INVOICES_SUBFOLDER)

    private fun publicReportsDirDirect(): File = File(publicMengidataRootDir(), PUBLIC_REPORTS_SUBFOLDER)

    private fun publicDownloadsMengidataDirDirect(): File {
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(downloads, PUBLIC_FOLDER)
    }

    private fun externalPdfsDir(): File? {
        val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: return null
        return File(docsDir, "MengidataPdfs").apply { if (!exists()) mkdirs() }
    }

    private fun externalReportsDir(): File? {
        val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: return null
        return File(docsDir, "MengidataReports").apply { if (!exists()) mkdirs() }
    }

    private fun internalSavedPdfsDir(): File =
        File(context.filesDir, "saved_pdfs").apply { if (!exists()) mkdirs() }

    private fun uriCachePrefs() =
        context.applicationContext.getSharedPreferences(URI_CACHE_PREFS, Context.MODE_PRIVATE)

    private fun getCachedMediaUri(key: String): Uri? {
        val raw = uriCachePrefs().getString(key, null) ?: return null
        return runCatching { Uri.parse(raw) }.getOrNull()
    }

    private fun saveCachedMediaUri(key: String, uri: Uri) {
        uriCachePrefs().edit().putString(key, uri.toString()).apply()
    }

    private fun computeStatus(isSyncing: Boolean): PhoneStorageStatus {
        val internal = internalLatestFile()
        val external = externalBackupFile()
        val preClear = preClearFile()
        val historyDir = externalHistoryDir()
        val allFilesGranted = hasAllFilesAccess()

        val hasInternal = internal.exists() && internal.length() > 10L
        val hasExternal = external != null && external.exists() && external.length() > 10L
        val hasPreClear = preClear.exists() && preClear.length() > 10L

        val directPrimary = if (allFilesGranted) {
            publicBackupFileDirect().takeIf { it.exists() && it.length() > 10L }
        } else {
            null
        }
        val directDownload = if (allFilesGranted) {
            publicSecondaryBackupFileDirect().takeIf { it.exists() && it.length() > 10L }
        } else {
            null
        }
        val mediaDocsInfo = if (directPrimary == null) queryPublicDocsMediaStoreInfo() else null
        val mediaDownloadsInfo = if (directDownload == null) queryPublicDownloadsMediaStoreInfo() else null

        val hasPublicDocs = directPrimary != null || mediaDocsInfo != null
        val hasDownloadMirror = directDownload != null || mediaDownloadsInfo != null

        val customUri = customFolderTreeUri
        val hasCustom = customUri != null && hasPersistedTreePermission(customUri)
        val customLabel = if (hasCustom && customUri != null) formatTreeLabel(customUri) else ""

        val latestPublicMod = listOfNotNull(
            directPrimary?.lastModified(),
            directDownload?.lastModified(),
            mediaDocsInfo?.second?.takeIf { it > 0L },
            mediaDownloadsInfo?.second?.takeIf { it > 0L }
        ).maxOrNull() ?: 0L

        val latestMod = listOfNotNull(
            internal.takeIf { hasInternal }?.lastModified(),
            external?.takeIf { hasExternal }?.lastModified(),
            latestPublicMod.takeIf { it > 0L },
            preClear.takeIf { hasPreClear }?.lastModified()
        ).maxOrNull() ?: 0L

        val sizeBytes = listOfNotNull(
            directPrimary?.length(),
            directDownload?.length(),
            internal.takeIf { hasInternal }?.length(),
            external?.takeIf { hasExternal }?.length()
        ).maxOrNull() ?: 0L

        val publicDailyCount = if (allFilesGranted) {
            publicHistoryDirDirect().listFiles { f -> f.isFile && (f.name.endsWith(".json") || f.name.endsWith(".txt")) }?.size ?: 0
        } else {
            0
        }
        val externalDailyCount = historyDir?.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size ?: 0
        val dailyCount = maxOf(publicDailyCount, externalDailyCount)

        val systemBackupArmed = AndroidSystemBackupScheduler.isPeriodicJobScheduled(context)
        val lastSignalMs = maxOf(
            AndroidSystemBackupScheduler.getLastBackupManagerSignalMillis(context),
            AndroidSystemBackupScheduler.getLastJobSyncMillis(context)
        )

        val pathLabel = "Documents/$PUBLIC_FOLDER/$PUBLIC_BACKUP_FILE"

        return PhoneStorageStatus(
            hasInternalBackup = hasInternal,
            hasPhoneStorageBackup = hasExternal || hasPublicDocs || hasDownloadMirror || hasCustom,
            hasPublicDocumentsBackup = hasPublicDocs,
            hasDownloadMirrorBackup = hasDownloadMirror,
            hasCustomFolderBackup = hasCustom,
            hasPreClearBackup = hasPreClear,
            lastSyncedMillis = latestMod,
            lastPublicSyncedMillis = latestPublicMod,
            backupSizeBytes = sizeBytes,
            dailySnapshotCount = dailyCount,
            phoneBackupPathLabel = pathLabel,
            customFolderLabel = customLabel,
            androidSystemBackupArmed = systemBackupArmed,
            lastAndroidBackupSignalMillis = lastSignalMs,
            storageAccessGranted = allFilesGranted,
            isSyncingNow = isSyncing
        )
    }

    /**
     * FUSE-safe atomic write that NEVER destroys an existing valid target file if renameTo fails
     * on Android's `/storage/emulated/0/` FUSE layer.
     */
    private fun writeFileAtomicallySafe(target: File, bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        val parent = target.parentFile ?: return false
        if (!parent.exists()) parent.mkdirs()

        val tmp = File(parent, "${target.name}.tmp")
        val tmpWritten = runCatching {
            FileOutputStream(tmp, false).use { fos ->
                fos.write(bytes)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            tmp.exists() && tmp.length() == bytes.size.toLong()
        }.getOrDefault(false)

        if (tmpWritten) {
            if (tmp.renameTo(target) && target.exists() && target.length() == bytes.size.toLong()) {
                return true
            }
            // Fallback for Android FUSE filesystems where renameTo over an existing file returns false
            val directOk = runCatching {
                FileOutputStream(target, false).use { fos ->
                    fos.write(bytes)
                    fos.flush()
                    runCatching { fos.fd.sync() }
                }
                target.exists() && target.length() == bytes.size.toLong()
            }.getOrDefault(false)
            runCatching { tmp.delete() }
            if (directOk) return true
        }

        runCatching { tmp.delete() }
        return runCatching {
            FileOutputStream(target, false).use { fos ->
                fos.write(bytes)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            target.exists() && target.length() == bytes.size.toLong()
        }.getOrDefault(false)
    }

    fun hasReadableRealPublicBackup(): Boolean {
        return readBestAvailableSnapshot(requireRealUserData = true, includeInternalAppFiles = false) != null
    }

    /**
     * Anti-shrink vault guard: inspects an existing backup file before overwriting it.
     * If the existing file contains strictly more real records than the incoming payload:
     * 1. Archives the richer existing file permanently into protected archive folders so it can
     *    never be lost or overwritten.
     * 2. Returns `true` when the drop is severe enough that overwriting the primary target file
     *    must be BLOCKED to protect user data.
     */
    private fun guardAndArchiveBeforeOverwrite(
        existingTarget: File?,
        newRealCount: Int,
        sourceTag: String
    ): Boolean {
        if (existingTarget == null || !existingTarget.exists() || existingTarget.length() <= 10L) {
            return false
        }
        val existingText = runCatching { existingTarget.readText(Charsets.UTF_8) }.getOrNull() ?: return false
        val existingObj = runCatching { JSONObject(existingText) }.getOrNull() ?: return false
        if (isDemoOnlyJsonObject(existingObj)) return false
        val existingRealCount = countRealRecordsInBackup(existingObj)

        if (FullVaultRecoveryEngine.shouldArchiveBeforeShrink(existingRealCount, newRealCount)) {
            val archiveBytes = existingText.toByteArray(Charsets.UTF_8)
            val stamp = "${FormatUtils.todayIso()}_${System.currentTimeMillis() % 1_000_000L}"
            val archiveName = "Mengidata_Protected_${existingRealCount}recs_${sourceTag}_$stamp.json"
            runCatching {
                val intDir = internalArchiveDir()
                writeFileAtomicallySafe(File(intDir, archiveName), archiveBytes)
                trimArchiveDir(intDir, MAX_PROTECTED_ARCHIVES)
            }
            runCatching {
                externalArchiveDir()?.let { extDir ->
                    writeFileAtomicallySafe(File(extDir, archiveName), archiveBytes)
                    trimArchiveDir(extDir, MAX_PROTECTED_ARCHIVES)
                }
            }
            if (hasAllFilesAccess()) {
                runCatching {
                    val pubHist = publicHistoryDirDirect().apply { if (!exists()) mkdirs() }
                    writeFileAtomicallySafe(File(pubHist, archiveName), archiveBytes)
                }
            }
        }
        return FullVaultRecoveryEngine.shouldBlockDestructiveOverwrite(existingRealCount, newRealCount)
    }

    private fun trimArchiveDir(dir: File, maxKeep: Int) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        if (files.size > maxKeep) {
            files.drop(maxKeep).forEach { runCatching { it.delete() } }
        }
    }

    fun saveAutoSnapshot(
        json: String,
        allowPublicOverwrite: Boolean = true,
        forcePublicWriteIfNoRealBackup: Boolean = false
    ): Boolean {
        _statusFlow.value = _statusFlow.value.copy(isSyncingNow = true)
        var anySaved = false
        var anyPublicSaved = false
        val today = FormatUtils.todayIso()
        val payloadBytes = json.toByteArray(Charsets.UTF_8)
        val parsedPayload = runCatching { JSONObject(json) }.getOrNull()
        val newRealCount = if (parsedPayload != null) countRealRecordsInBackup(parsedPayload) else 0
        val demoOnlyPayload = parsedPayload == null || isDemoOnlyJsonObject(parsedPayload)
        val shouldWritePublic = if (demoOnlyPayload) {
            forcePublicWriteIfNoRealBackup && !hasReadableRealPublicBackup()
        } else {
            allowPublicOverwrite
        }

        try {
            // 1. Atomic rolling internal snapshot (backed up by Android System BackupAgent!)
            runCatching {
                val latest = internalLatestFile()
                val prev = internalPrevFile()
                val blockInternalOverwrite = guardAndArchiveBeforeOverwrite(latest, newRealCount, "int")
                if (!blockInternalOverwrite) {
                    if (latest.exists() && latest.length() > 10L) {
                        val prevBytes = latest.readBytes()
                        val prevObj = runCatching { JSONObject(String(prevBytes, Charsets.UTF_8)) }.getOrNull()
                        if (prevObj != null && !isDemoOnlyJsonObject(prevObj)) {
                            writeFileAtomicallySafe(prev, prevBytes)
                        }
                    }
                    if (!demoOnlyPayload || !latest.exists()) {
                        if (writeFileAtomicallySafe(latest, payloadBytes)) {
                            anySaved = true
                        }
                    }
                }
            }

            // 2. App external phone storage mirror + 7-day rolling daily history
            runCatching {
                val extFile = externalBackupFile()
                val blockExtOverwrite = guardAndArchiveBeforeOverwrite(extFile, newRealCount, "ext")
                if (extFile != null && !blockExtOverwrite && (!demoOnlyPayload || !extFile.exists())) {
                    if (writeFileAtomicallySafe(extFile, payloadBytes)) {
                        anySaved = true
                    }
                }
                val histDir = externalHistoryDir()
                if (histDir != null && !demoOnlyPayload) {
                    val dailyFile = File(histDir, "Mengidata_Backup_$today.json")
                    val blockDaily = guardAndArchiveBeforeOverwrite(dailyFile, newRealCount, "edaily")
                    if (!blockDaily) {
                        writeFileAtomicallySafe(dailyFile, payloadBytes)
                    }

                    val allDaily = histDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                        ?.sortedByDescending { it.name }
                        .orEmpty()
                    if (allDaily.size > MAX_DAILY_HISTORY) {
                        allDaily.drop(MAX_DAILY_HISTORY).forEach { it.delete() }
                    }
                }
            }

            // 3. Public Phone Storage mirrors (survive uninstall locally on device!)
            if (shouldWritePublic) {
                if (hasAllFilesAccess()) {
                    // Primary public mirror: Documents/Mengidata/Mengidata_Database_Backup.json + 14-day History
                    val primarySaved = runCatching {
                        val rootDir = publicMengidataRootDir().apply { if (!exists()) mkdirs() }
                        val target = File(rootDir, PUBLIC_BACKUP_FILE)
                        val blockPrimary = guardAndArchiveBeforeOverwrite(target, newRealCount, "docs")
                        val ok = if (blockPrimary) {
                            // Never clobber a much richer public backup; preserve it intact
                            false
                        } else {
                            writeFileAtomicallySafe(target, payloadBytes).also { written ->
                                if (written) {
                                    MediaScannerConnection.scanFile(
                                        context,
                                        arrayOf(target.absolutePath),
                                        arrayOf("application/json"),
                                        null
                                    )
                                }
                            }
                        }

                        if (!demoOnlyPayload) {
                            val histDir = publicHistoryDirDirect().apply { if (!exists()) mkdirs() }
                            val dailyTarget = File(histDir, "Mengidata_Backup_$today.json")
                            val blockDaily = guardAndArchiveBeforeOverwrite(dailyTarget, newRealCount, "pdaily")
                            if (!blockDaily) {
                                writeFileAtomicallySafe(dailyTarget, payloadBytes)
                            }
                            val allPublicDaily = histDir.listFiles { f ->
                                f.isFile && f.name.startsWith("Mengidata_Backup_") && f.name.endsWith(".json")
                            }?.sortedByDescending { it.name }.orEmpty()
                            if (allPublicDaily.size > MAX_PUBLIC_DAILY_HISTORY) {
                                allPublicDaily.drop(MAX_PUBLIC_DAILY_HISTORY).forEach { it.delete() }
                            }
                        }
                        ok
                    }.getOrDefault(false)
                    if (primarySaved) {
                        anySaved = true
                        anyPublicSaved = true
                    }

                    // Secondary redundant public mirror: Download/VaultLedger/VaultLedger_AutoBackup.json
                    val secondarySaved = runCatching {
                        val dlDir = publicVaultLedgerDownloadsDir().apply { if (!exists()) mkdirs() }
                        val target = File(dlDir, PUBLIC_SECONDARY_BACKUP_FILE)
                        val blockSecondary = guardAndArchiveBeforeOverwrite(target, newRealCount, "dl")
                        if (blockSecondary) {
                            false
                        } else {
                            writeFileAtomicallySafe(target, payloadBytes).also { written ->
                                if (written) {
                                    MediaScannerConnection.scanFile(
                                        context,
                                        arrayOf(target.absolutePath),
                                        arrayOf("application/json"),
                                        null
                                    )
                                }
                            }
                        }
                    }.getOrDefault(false)
                    if (secondarySaved) {
                        anySaved = true
                        anyPublicSaved = true
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // Check existing MediaStore real record count before overwriting to prevent shrink loss
                    val existingMediaRealMax = runCatching {
                        readAllPublicMediaStoreBackups().maxOfOrNull { (txt, _, _) ->
                            val o = runCatching { JSONObject(txt) }.getOrNull()
                            if (o != null && !isDemoOnlyJsonObject(o)) countRealRecordsInBackup(o) else 0
                        } ?: 0
                    }.getOrDefault(0)
                    val blockMediaOverwrite = FullVaultRecoveryEngine.shouldBlockDestructiveOverwrite(
                        existingRealCount = existingMediaRealMax,
                        newRealCount = newRealCount
                    )
                    if (!blockMediaOverwrite) {
                        // Scoped-storage MediaStore writes with cached URI reuse + OEM MIME fallback
                        val docsUri = runCatching {
                            writePublicDocumentsFileCached(
                                cacheKey = KEY_DOCS_LATEST_URI,
                                relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_FOLDER",
                                fileName = PUBLIC_BACKUP_FILE,
                                fallbackName = PUBLIC_BACKUP_FILE_FALLBACK,
                                bytes = payloadBytes
                            )
                        }.getOrNull()
                        if (docsUri != null) {
                            anySaved = true
                            anyPublicSaved = true
                        }

                        if (!demoOnlyPayload) {
                            runCatching {
                                writePublicDocumentsFile(
                                    relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_FOLDER/$PUBLIC_HISTORY_SUBFOLDER",
                                    fileName = "Mengidata_Backup_$today.json",
                                    fallbackName = "Mengidata_Backup_${today}_auto.json",
                                    mimeType = "application/json",
                                    bytes = payloadBytes
                                )
                            }
                        }

                        val downloadsUri = runCatching {
                            writePublicDownloadsFileCached(
                                cacheKey = KEY_DOWNLOADS_LATEST_URI,
                                relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_SECONDARY_FOLDER",
                                fileName = PUBLIC_SECONDARY_BACKUP_FILE,
                                fallbackName = PUBLIC_SECONDARY_BACKUP_FALLBACK,
                                bytes = payloadBytes
                            )
                        }.getOrNull()
                        if (downloadsUri != null) {
                            anySaved = true
                            anyPublicSaved = true
                        }
                    }
                }
            }

            // 4. Optional user-picked SAF folder mirror (e.g., SD card or custom Downloads folder)
            val customUri = customFolderTreeUri
            if (shouldWritePublic && customUri != null && hasPersistedTreePermission(customUri)) {
                runCatching {
                    val existingSafCount = runCatching {
                        val txt = readFromCustomSafFolder(customUri, PUBLIC_BACKUP_FILE)
                        val obj = txt?.let { JSONObject(it) }
                        if (obj != null && !isDemoOnlyJsonObject(obj)) countRealRecordsInBackup(obj) else 0
                    }.getOrDefault(0)
                    if (!FullVaultRecoveryEngine.shouldBlockDestructiveOverwrite(existingSafCount, newRealCount)) {
                        if (writeToCustomSafFolder(customUri, PUBLIC_BACKUP_FILE, "application/json", payloadBytes)) {
                            anySaved = true
                            anyPublicSaved = true
                        }
                    }
                }
            }

            // 5. Notify native Android System BackupManager whenever real/forced data is saved!
            if (anySaved && (!demoOnlyPayload || forcePublicWriteIfNoRealBackup)) {
                AndroidSystemBackupScheduler.notifyAndroidBackupManager(context)
            }
        } finally {
            _statusFlow.value = computeStatus(isSyncing = false)
        }
        return if (shouldWritePublic) (anyPublicSaved || anySaved) else anySaved
    }

    fun savePreClearSnapshot(json: String) {
        if (isDemoOnlyBackupJson(json)) return
        val bytes = json.toByteArray(Charsets.UTF_8)
        runCatching { writeFileAtomicallySafe(preClearFile(), bytes) }
        runCatching {
            externalFolder()?.let { writeFileAtomicallySafe(File(it, PRE_CLEAR_FILE), bytes) }
        }
        if (hasAllFilesAccess()) {
            runCatching {
                val histDir = publicHistoryDirDirect().apply { if (!exists()) mkdirs() }
                writeFileAtomicallySafe(File(histDir, "Mengidata_PreClear_${FormatUtils.todayIso()}.json"), bytes)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                writePublicDocumentsFile(
                    relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_FOLDER/$PUBLIC_HISTORY_SUBFOLDER",
                    fileName = "Mengidata_PreClear_${FormatUtils.todayIso()}.json",
                    fallbackName = "Mengidata_PreClear_Latest.json",
                    mimeType = "application/json",
                    bytes = bytes
                )
            }
        }
        refreshStatus()
    }

    fun savePdfToPublicDocuments(filename: String, pdfBytes: ByteArray): Uri? {
        if (pdfBytes.isEmpty()) return null
        val safeName = filename
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "Mengidata_Document.pdf" }
            .let { if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf" }

        // 1. Always save a guaranteed durable copy in app-specific external & internal storage
        val externalFileUri = runCatching {
            val dir = externalPdfsDir()
            if (dir != null) {
                val target = File(dir, safeName)
                if (writeFileAtomicallySafe(target, pdfBytes)) {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                } else {
                    null
                }
            } else {
                null
            }
        }.getOrNull()

        val internalFileUri = runCatching {
            val target = File(internalSavedPdfsDir(), safeName)
            if (writeFileAtomicallySafe(target, pdfBytes)) {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
            } else {
                null
            }
        }.getOrNull()

        // 2. If user connected a custom SAF folder, mirror the PDF there as well
        customFolderTreeUri?.takeIf { hasPersistedTreePermission(it) }?.let { tree ->
            runCatching {
                writeToCustomSafFolder(tree, safeName, "application/pdf", pdfBytes)
            }
        }

        // 3. Save directly to public Documents/Mengidata/Ankara & Download/Mengidata when All Files Access is granted
        var directPublicUri: Uri? = null
        if (hasAllFilesAccess()) {
            directPublicUri = runCatching {
                val dir = publicInvoicesDirDirect().apply { if (!exists()) mkdirs() }
                val target = File(dir, safeName)
                if (writeFileAtomicallySafe(target, pdfBytes)) {
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(target.absolutePath),
                        arrayOf("application/pdf"),
                        null
                    )
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                } else {
                    null
                }
            }.getOrNull()

            runCatching {
                val dlDir = publicDownloadsMengidataDirDirect().apply { if (!exists()) mkdirs() }
                val dlTarget = File(dlDir, safeName)
                if (writeFileAtomicallySafe(dlTarget, pdfBytes)) {
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(dlTarget.absolutePath),
                        arrayOf("application/pdf"),
                        null
                    )
                    if (directPublicUri == null) {
                        directPublicUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            dlTarget
                        )
                    }
                }
            }
            if (directPublicUri != null) return directPublicUri
        }

        // 4. Save via MediaStore to both Documents/Mengidata/Ankara and Download/Mengidata (Android 10+)
        var mediaDocsUri: Uri? = null
        var mediaDownloadsUri: Uri? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val docsRelPath = "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_FOLDER/$PUBLIC_INVOICES_SUBFOLDER"
            mediaDocsUri = runCatching {
                writePublicDocumentsFileReturningUri(
                    relativePath = docsRelPath,
                    fileName = safeName,
                    mimeType = "application/pdf",
                    bytes = pdfBytes
                )
            }.getOrNull()

            val downloadsRelPath = "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_FOLDER"
            mediaDownloadsUri = runCatching {
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                writeMediaStoreCollectionFile(
                    collection = collection,
                    relativePath = downloadsRelPath,
                    fileName = safeName,
                    mimeType = "application/pdf",
                    bytes = pdfBytes
                )
            }.getOrNull()
        }

        return mediaDocsUri ?: mediaDownloadsUri ?: directPublicUri ?: externalFileUri ?: internalFileUri
    }

    fun saveReportToPublicDocuments(filename: String, mimeType: String, bytes: ByteArray): Uri? {
        if (bytes.isEmpty()) return null
        val safeName = filename
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "VaultLedger_Report.xlsx" }

        val externalReportUri = runCatching {
            val dir = externalReportsDir()
            if (dir != null) {
                val target = File(dir, safeName)
                if (writeFileAtomicallySafe(target, bytes)) {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                } else {
                    null
                }
            } else {
                null
            }
        }.getOrNull()

        customFolderTreeUri?.takeIf { hasPersistedTreePermission(it) }?.let { tree ->
            runCatching {
                writeToCustomSafFolder(tree, safeName, mimeType, bytes)
            }
        }

        var directUri: Uri? = null
        if (hasAllFilesAccess()) {
            directUri = runCatching {
                val dir = publicReportsDirDirect().apply { if (!exists()) mkdirs() }
                val target = File(dir, safeName)
                if (writeFileAtomicallySafe(target, bytes)) {
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(target.absolutePath),
                        arrayOf(mimeType),
                        null
                    )
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                } else {
                    null
                }
            }.getOrNull()
            if (directUri != null) return directUri
        }

        var mediaDocsUri: Uri? = null
        var mediaDownloadsUri: Uri? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relPath = "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_FOLDER/$PUBLIC_REPORTS_SUBFOLDER"
            mediaDocsUri = runCatching {
                writePublicDocumentsFileReturningUri(
                    relativePath = relPath,
                    fileName = safeName,
                    mimeType = mimeType,
                    bytes = bytes
                )
            }.getOrNull()

            val downloadsRelPath = "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_FOLDER"
            mediaDownloadsUri = runCatching {
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                writeMediaStoreCollectionFile(
                    collection = collection,
                    relativePath = downloadsRelPath,
                    fileName = safeName,
                    mimeType = mimeType,
                    bytes = bytes
                )
            }.getOrNull()
        }

        return mediaDocsUri ?: mediaDownloadsUri ?: directUri ?: externalReportUri
    }

    fun listSavedPublicInvoicePdfs(): List<SavedPublicPdf> {
        val byName = LinkedHashMap<String, SavedPublicPdf>()

        if (hasAllFilesAccess()) {
            runCatching {
                val dir = publicInvoicesDirDirect()
                if (dir.exists() && dir.isDirectory) {
                    dir.listFiles { f -> f.isFile && f.name.endsWith(".pdf", ignoreCase = true) && f.length() > 0L }
                        ?.sortedByDescending { it.lastModified() }
                        ?.forEach { file ->
                            val uri = runCatching {
                                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            }.getOrNull()
                            byName[file.name] = SavedPublicPdf(
                                displayName = file.name,
                                sizeBytes = file.length(),
                                lastModifiedMillis = file.lastModified(),
                                absolutePath = file.absolutePath,
                                contentUri = uri,
                                locationLabel = "Documents/$PUBLIC_FOLDER/$PUBLIC_INVOICES_SUBFOLDER"
                            )
                        }
                }
            }
            runCatching {
                val dlDir = publicDownloadsMengidataDirDirect()
                if (dlDir.exists() && dlDir.isDirectory) {
                    dlDir.listFiles { f -> f.isFile && f.name.endsWith(".pdf", ignoreCase = true) && f.length() > 0L }
                        ?.sortedByDescending { it.lastModified() }
                        ?.forEach { file ->
                            if (!byName.containsKey(file.name)) {
                                val uri = runCatching {
                                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                }.getOrNull()
                                byName[file.name] = SavedPublicPdf(
                                    displayName = file.name,
                                    sizeBytes = file.length(),
                                    lastModifiedMillis = file.lastModified(),
                                    absolutePath = file.absolutePath,
                                    contentUri = uri,
                                    locationLabel = "Download/$PUBLIC_FOLDER"
                                )
                            }
                        }
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val queries = listOf(
                Triple(
                    MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_FOLDER/$PUBLIC_INVOICES_SUBFOLDER",
                    "Documents/$PUBLIC_FOLDER/$PUBLIC_INVOICES_SUBFOLDER"
                ),
                Triple(
                    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_FOLDER",
                    "Download/$PUBLIC_FOLDER"
                )
            )
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED
            )
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND (${MediaStore.MediaColumns.MIME_TYPE} = ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?)"
            val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

            for ((collection, relPath, label) in queries) {
                runCatching {
                    val selectionArgs = arrayOf("$relPath%", "application/pdf", "%.pdf")
                    context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                        val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                        val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                        val modIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                        while (cursor.moveToNext()) {
                            val name = cursor.getString(nameIdx) ?: continue
                            if (!byName.containsKey(name)) {
                                val id = cursor.getLong(idIdx)
                                val size = cursor.getLong(sizeIdx)
                                val modMillis = cursor.getLong(modIdx) * 1000L
                                val uri = ContentUris.withAppendedId(collection, id)
                                byName[name] = SavedPublicPdf(
                                    displayName = name,
                                    sizeBytes = size,
                                    lastModifiedMillis = modMillis,
                                    absolutePath = null,
                                    contentUri = uri,
                                    locationLabel = label
                                )
                            }
                        }
                    }
                }
            }
        }

        // Also include app-specific external & internal saved PDFs so every saved PDF is always listed
        listOfNotNull(
            externalPdfsDir()?.to("Documents/$PUBLIC_FOLDER/$PUBLIC_INVOICES_SUBFOLDER"),
            internalSavedPdfsDir() to "Documents/$PUBLIC_FOLDER/$PUBLIC_INVOICES_SUBFOLDER"
        ).forEach { (dir, label) ->
            runCatching {
                if (dir.exists() && dir.isDirectory) {
                    dir.listFiles { f -> f.isFile && f.name.endsWith(".pdf", ignoreCase = true) && f.length() > 0L }
                        ?.sortedByDescending { it.lastModified() }
                        ?.forEach { file ->
                            val existing = byName[file.name]
                            if (existing == null) {
                                val uri = runCatching {
                                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                }.getOrNull()
                                byName[file.name] = SavedPublicPdf(
                                    displayName = file.name,
                                    sizeBytes = file.length(),
                                    lastModifiedMillis = file.lastModified(),
                                    absolutePath = file.absolutePath,
                                    contentUri = uri,
                                    locationLabel = label
                                )
                            } else if (existing.sizeBytes <= 0L) {
                                byName[file.name] = existing.copy(sizeBytes = file.length())
                            }
                        }
                }
            }
        }

        return byName.values.sortedByDescending { it.lastModifiedMillis }
    }

    fun deleteSavedPublicPdf(pdf: SavedPublicPdf): Boolean {
        var deleted = false
        val name = pdf.displayName
        if (!pdf.absolutePath.isNullOrBlank()) {
            deleted = runCatching { File(pdf.absolutePath).delete() }.getOrDefault(false) || deleted
        }
        if (pdf.contentUri != null && pdf.contentUri.scheme == "content") {
            deleted = runCatching {
                context.contentResolver.delete(pdf.contentUri, null, null) > 0
            }.getOrDefault(false) || deleted
        }
        if (name.isNotBlank()) {
            runCatching {
                externalPdfsDir()?.let { dir ->
                    val f = File(dir, name)
                    if (f.exists() && f.delete()) deleted = true
                }
            }
            runCatching {
                val f = File(internalSavedPdfsDir(), name)
                if (f.exists() && f.delete()) deleted = true
            }
            if (hasAllFilesAccess()) {
                runCatching {
                    val f1 = File(publicInvoicesDirDirect(), name)
                    if (f1.exists() && f1.delete()) deleted = true
                    val f2 = File(publicDownloadsMengidataDirDirect(), name)
                    if (f2.exists() && f2.delete()) deleted = true
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val docsUri = queryMediaStoreSingle(
                    MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_FOLDER/$PUBLIC_INVOICES_SUBFOLDER",
                    name
                )?.first
                if (docsUri != null) {
                    deleted = runCatching { context.contentResolver.delete(docsUri, null, null) > 0 }.getOrDefault(false) || deleted
                }
                val dlUri = queryMediaStoreSingle(
                    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_FOLDER",
                    name
                )?.first
                if (dlUri != null) {
                    deleted = runCatching { context.contentResolver.delete(dlUri, null, null) > 0 }.getOrDefault(false) || deleted
                }
            }
        }
        return deleted
    }

    /**
     * Scans EVERY available backup location on the phone (Documents/Mengidata, History,
     * Download/VaultLedger, MediaStore, SAF folder, internal & external snapshots) and returns
     * the newest REAL user backup, strictly prioritizing real user data over unmodified demo snapshots.
     */
    fun readBestAvailableSnapshot(
        requireRealUserData: Boolean = false,
        includeInternalAppFiles: Boolean = true
    ): String? {
        val candidates = mutableListOf<BackupCandidate>()

        fun considerPayload(text: String?, fileModMillis: Long, sourceLabel: String) {
            if (!isValidBackupPayload(text) || text == null) return
            val parsed = runCatching { JSONObject(text) }.getOrNull() ?: return
            val isReal = !isDemoOnlyJsonObject(parsed)
            val jsonTs = parsed.optLong("exportedAtMillis", 0L)
            val effectiveTs = maxOf(jsonTs, fileModMillis)
            val recordCount = countRealRecordsInBackup(parsed)
            candidates += BackupCandidate(
                json = text,
                isRealUserData = isReal,
                timestampMillis = effectiveTs,
                recordCount = recordCount,
                sourceLabel = sourceLabel
            )
        }

        // 1. Direct filesystem scan across ALL public surviving directories (when All Files Access is granted)
        if (hasAllFilesAccess()) {
            val publicDirs = listOf(
                publicMengidataRootDir(),
                publicHistoryDirDirect(),
                publicVaultLedgerDownloadsDir(),
                publicVaultLedgerDocsDir()
            )
            publicDirs.forEach { dir ->
                runCatching {
                    if (dir.exists() && dir.isDirectory) {
                        dir.listFiles { f ->
                            f.isFile && (f.name.endsWith(".json", ignoreCase = true) || f.name.endsWith(".txt", ignoreCase = true)) && f.length() > 10L
                        }?.sortedByDescending { it.lastModified() }
                            ?.take(24)
                            ?.forEach { file ->
                                val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
                                considerPayload(text, file.lastModified(), file.absolutePath)
                            }
                    }
                }
            }
        }

        // 2. Local & app-external snapshots (includes snapshots restored by Android System BackupAgent & protected archives!)
        if (includeInternalAppFiles) {
            val appFiles = buildList {
                add(internalLatestFile())
                externalBackupFile()?.let { add(it) }
                add(preClearFile())
                add(internalPrevFile())
                internalArchiveDir().listFiles { f -> f.isFile && f.name.endsWith(".json") }
                    ?.sortedByDescending { it.lastModified() }
                    ?.take(12)
                    ?.let { addAll(it) }
                externalArchiveDir()?.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                    ?.sortedByDescending { it.lastModified() }
                    ?.take(12)
                    ?.let { addAll(it) }
                externalHistoryDir()?.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                    ?.sortedByDescending { it.lastModified() }
                    ?.take(10)
                    ?.let { addAll(it) }
            }.filter { it.exists() && it.length() > 10L }

            appFiles.forEach { file ->
                val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
                considerPayload(text, file.lastModified(), file.name)
            }
        }

        // 3. Cached MediaStore URIs + Public MediaStore Files & Downloads scan
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            listOfNotNull(
                getCachedMediaUri(KEY_DOCS_LATEST_URI),
                getCachedMediaUri(KEY_DOWNLOADS_LATEST_URI)
            ).forEach { uri ->
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                considerPayload(text, System.currentTimeMillis() - 500L, "CachedMediaStore:$uri")
            }
            readAllPublicMediaStoreBackups().forEach { (text, modMillis, name) ->
                considerPayload(text, modMillis, "MediaStore:$name")
            }
        }

        // 4. Optional user-picked Custom SAF folder
        val customUri = customFolderTreeUri
        if (customUri != null && hasPersistedTreePermission(customUri)) {
            val customText = runCatching { readFromCustomSafFolder(customUri, PUBLIC_BACKUP_FILE) }.getOrNull()
            considerPayload(customText, System.currentTimeMillis() - 1_000L, "SAF:$PUBLIC_BACKUP_FILE")
        }

        val filtered = if (requireRealUserData) {
            val realOnly = candidates.filter { it.isRealUserData }
            val withRecords = realOnly.filter { it.recordCount > 0 }
            if (withRecords.isNotEmpty()) withRecords else realOnly
        } else {
            candidates
        }
        if (filtered.isEmpty()) return null

        // Prevent a tiny/wiped newer snapshot from beating a vastly richer complete backup
        val maxRealRecords = filtered.filter { it.isRealUserData }.maxOfOrNull { it.recordCount } ?: 0
        val richFloor = if (maxRealRecords >= 5) (maxRealRecords * 0.65).toInt().coerceAtLeast(1) else 0

        val best = filtered.sortedWith(
            compareByDescending<BackupCandidate> { it.isRealUserData }
                .thenByDescending { it.recordCount >= richFloor }
                .thenByDescending { it.timestampMillis }
                .thenByDescending { it.recordCount }
        ).firstOrNull()

        return best?.json
    }

    /**
     * Collects ALL available real-user backup JSON snapshots across every storage tier
     * (public Documents/Mengidata + History/, Download/VaultLedger, internal latest/prev/pre-clear/archive,
     * external history/archive, MediaStore, and custom SAF folder), ordered newest-first and deduplicated.
     * Used strictly read-only to auto-recover ALL missing records (transactions, bills, invoices,
     * savings, pending transactions, categories, and profile) across every backup layer.
     */
    fun readHistoricalBackupJsons(maxSnapshots: Int = 32): List<String> {
        val candidates = mutableListOf<BackupCandidate>()
        val seenFingerprints = HashSet<String>()

        fun considerPayload(text: String?, fileModMillis: Long, sourceLabel: String) {
            if (!isValidBackupPayload(text) || text == null) return
            val fingerprint = "${text.length}:${text.hashCode()}"
            if (!seenFingerprints.add(fingerprint)) return
            val parsed = runCatching { JSONObject(text) }.getOrNull() ?: return
            if (isDemoOnlyJsonObject(parsed)) return
            val jsonTs = parsed.optLong("exportedAtMillis", 0L)
            val effectiveTs = maxOf(jsonTs, fileModMillis)
            val recordCount = countRealRecordsInBackup(parsed)
            candidates += BackupCandidate(
                json = text,
                isRealUserData = true,
                timestampMillis = effectiveTs,
                recordCount = recordCount,
                sourceLabel = sourceLabel
            )
        }

        if (hasAllFilesAccess()) {
            val publicDirs = listOf(
                publicMengidataRootDir(),
                publicHistoryDirDirect(),
                publicVaultLedgerDownloadsDir(),
                publicVaultLedgerDocsDir()
            )
            publicDirs.forEach { dir ->
                runCatching {
                    if (dir.exists() && dir.isDirectory) {
                        dir.listFiles { f ->
                            f.isFile && (f.name.endsWith(".json", ignoreCase = true) || f.name.endsWith(".txt", ignoreCase = true)) && f.length() > 10L
                        }?.sortedByDescending { it.lastModified() }
                            ?.take(28)
                            ?.forEach { file ->
                                val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
                                considerPayload(text, file.lastModified(), file.absolutePath)
                            }
                    }
                }
            }
        }

        val appFiles = buildList {
            add(internalLatestFile())
            externalBackupFile()?.let { add(it) }
            add(preClearFile())
            add(internalPrevFile())
            internalArchiveDir().listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() }
                ?.take(16)
                ?.let { addAll(it) }
            externalArchiveDir()?.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() }
                ?.take(16)
                ?.let { addAll(it) }
            externalHistoryDir()?.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() }
                ?.take(14)
                ?.let { addAll(it) }
        }.filter { it.exists() && it.length() > 10L }

        appFiles.forEach { file ->
            val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
            considerPayload(text, file.lastModified(), file.name)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            listOfNotNull(
                getCachedMediaUri(KEY_DOCS_LATEST_URI),
                getCachedMediaUri(KEY_DOWNLOADS_LATEST_URI)
            ).forEach { uri ->
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                considerPayload(text, System.currentTimeMillis() - 500L, "CachedMediaStore:$uri")
            }
            readAllPublicMediaStoreBackups().forEach { (text, modMillis, name) ->
                considerPayload(text, modMillis, "MediaStore:$name")
            }
        }

        val customUri = customFolderTreeUri
        if (customUri != null && hasPersistedTreePermission(customUri)) {
            val customText = runCatching { readFromCustomSafFolder(customUri, PUBLIC_BACKUP_FILE) }.getOrNull()
            considerPayload(customText, System.currentTimeMillis() - 1_000L, "SAF:$PUBLIC_BACKUP_FILE")
        }

        return candidates
            .sortedWith(
                compareByDescending<BackupCandidate> { it.timestampMillis }
                    .thenByDescending { it.recordCount }
            )
            .take(maxSnapshots)
            .map { it.json }
    }

    private fun countNonDemoItems(array: JSONArray?): Int {
        if (array == null) return 0
        var count = 0
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id", "")
            if (id.isNotBlank() && !id.startsWith("demo_")) {
                count++
            }
        }
        return count
    }

    private fun countRealRecordsInBackup(root: JSONObject): Int {
        return countNonDemoItems(root.optJSONArray("transactions")) +
            countNonDemoItems(root.optJSONArray("invoices")) +
            countNonDemoItems(root.optJSONArray("bills")) +
            countNonDemoItems(root.optJSONArray("savings")) +
            countNonDemoItems(root.optJSONArray("savingsLogs")) +
            countNonDemoItems(root.optJSONArray("pendingTransactions"))
    }

    private fun isValidBackupPayload(text: String?): Boolean {
        return !text.isNullOrBlank() &&
            text.trimStart().startsWith("{") &&
            text.contains("\"transactions\"")
    }

    private fun isDemoOnlyJsonObject(root: JSONObject): Boolean {
        // CRITICAL: Any backup with real non-demo records is ALWAYS real user data
        if (countRealRecordsInBackup(root) > 0) return false

        // CRITICAL FIX: A 0-record empty snapshot (even with settings.demo == false!)
        // is NOT real user data unless the user customized their business profile.
        val settings = root.optJSONObject("settings")
        val owner = settings?.optString("ownerName", "")?.trim().orEmpty()
        val biz = settings?.optString("businessName", "")?.trim().orEmpty()
        val phone = settings?.optString("phone", "")?.trim().orEmpty()
        val email = settings?.optString("email", "")?.trim().orEmpty()
        val tin = settings?.optString("tin", "")?.trim().orEmpty()
        if (owner.isNotEmpty()) return false
        if (phone.isNotEmpty() && phone != "+255 754 000 000") return false
        if (email.isNotEmpty() && !email.equals("hello@mengidata.co.tz", ignoreCase = true)) return false
        if (tin.isNotEmpty() && tin != "123-456-789") return false
        if (biz.isNotEmpty() && !biz.equals("VaultLedger", ignoreCase = true) && !biz.equals("Mengidata", ignoreCase = true)) {
            return false
        }
        return true
    }

    fun isDemoOnlyBackupJson(text: String?): Boolean {
        if (!isValidBackupPayload(text) || text == null) return true
        val parsed = runCatching { JSONObject(text) }.getOrNull() ?: return true
        return isDemoOnlyJsonObject(parsed)
    }

    private fun queryPublicDocsMediaStoreInfo(): Pair<Uri, Long>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val relPath = "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_FOLDER"
        return findPublicFileUriWithModified(relPath, PUBLIC_BACKUP_FILE)
            ?: findPublicFileUriWithModified(relPath, PUBLIC_BACKUP_FILE_FALLBACK)
            ?: queryCachedMediaUriInfo(KEY_DOCS_LATEST_URI)
    }

    private fun queryPublicDownloadsMediaStoreInfo(): Pair<Uri, Long>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val relPath = "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_SECONDARY_FOLDER"
        return findPublicDownloadUriWithModified(relPath, PUBLIC_SECONDARY_BACKUP_FILE)
            ?: findPublicDownloadUriWithModified(relPath, PUBLIC_SECONDARY_BACKUP_FALLBACK)
            ?: queryCachedMediaUriInfo(KEY_DOWNLOADS_LATEST_URI)
    }

    private fun queryCachedMediaUriInfo(cacheKey: String): Pair<Uri, Long>? {
        val uri = getCachedMediaUri(cacheKey) ?: return null
        return runCatching {
            val projection = arrayOf(
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val size = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE))
                    val modSec = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED))
                    if (size > 10L) uri to (modSec * 1000L) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun readAllPublicMediaStoreBackups(): List<Triple<String, Long, String>> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
        val results = mutableListOf<Triple<String, Long, String>>()
        val collections = listOf(
            MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        )
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_MODIFIED
        )
        val selection = "(${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?) AND (${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?)"
        val selectionArgs = arrayOf("Mengidata%", "VaultLedger%", "%.json%", "%.txt")
        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

        for (collection in collections) {
            runCatching {
                context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val modIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                    var count = 0
                    while (cursor.moveToNext() && count < 12) {
                        val id = cursor.getLong(idIdx)
                        val name = cursor.getString(nameIdx) ?: continue
                        val modMillis = cursor.getLong(modIdx) * 1000L
                        val uri = ContentUris.withAppendedId(collection, id)
                        val text = runCatching {
                            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        }.getOrNull()
                        if (!text.isNullOrBlank()) {
                            results += Triple(text, modMillis, name)
                            count++
                        }
                    }
                }
            }
        }
        return results
    }

    private fun findPublicFileUriWithModified(relativePath: String, fileName: String): Pair<Uri, Long>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return queryMediaStoreSingle(
            MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            relativePath,
            fileName
        )
    }

    private fun findPublicDownloadUriWithModified(relativePath: String, fileName: String): Pair<Uri, Long>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return queryMediaStoreSingle(
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            relativePath,
            fileName
        )
    }

    private fun queryMediaStoreSingle(collection: Uri, relativePath: String, fileName: String): Pair<Uri, Long>? {
        return runCatching {
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DATE_MODIFIED
            )
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            val selectionArgs = arrayOf(fileName, "$relativePath%")
            val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                    val modSec = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED))
                    ContentUris.withAppendedId(collection, id) to (modSec * 1000L)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun overwriteExistingMediaUri(uri: Uri, bytes: ByteArray): Boolean {
        val resolver = context.contentResolver
        return runCatching {
            val out = resolver.openOutputStream(uri, "rwt")
                ?: resolver.openOutputStream(uri, "wt")
                ?: resolver.openOutputStream(uri)
                ?: return@runCatching false
            out.use {
                it.write(bytes)
                it.flush()
            }
            true
        }.getOrDefault(false)
    }

    private fun writePublicDocumentsFileCached(
        cacheKey: String,
        relativePath: String,
        fileName: String,
        fallbackName: String,
        bytes: ByteArray
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val cached = getCachedMediaUri(cacheKey)
        if (cached != null && overwriteExistingMediaUri(cached, bytes)) {
            return cached
        }
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val written = writeMediaStoreCollectionFile(collection, relativePath, fileName, "application/json", bytes)
            ?: writeMediaStoreCollectionFile(collection, relativePath, fallbackName, "text/plain", bytes)
        if (written != null) saveCachedMediaUri(cacheKey, written)
        return written
    }

    private fun writePublicDownloadsFileCached(
        cacheKey: String,
        relativePath: String,
        fileName: String,
        fallbackName: String,
        bytes: ByteArray
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val cached = getCachedMediaUri(cacheKey)
        if (cached != null && overwriteExistingMediaUri(cached, bytes)) {
            return cached
        }
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val written = writeMediaStoreCollectionFile(collection, relativePath, fileName, "application/json", bytes)
            ?: writeMediaStoreCollectionFile(collection, relativePath, fallbackName, "text/plain", bytes)
        if (written != null) saveCachedMediaUri(cacheKey, written)
        return written
    }

    private fun writePublicDocumentsFile(
        relativePath: String,
        fileName: String,
        fallbackName: String,
        mimeType: String,
        bytes: ByteArray
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val primary = writePublicDocumentsFileReturningUri(relativePath, fileName, mimeType, bytes)
        if (primary != null) return true
        val fallback = writePublicDocumentsFileReturningUri(relativePath, fallbackName, "text/plain", bytes)
        return fallback != null
    }

    private fun writePublicDocumentsFileReturningUri(
        relativePath: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        return writeMediaStoreCollectionFile(collection, relativePath, fileName, mimeType, bytes)
    }

    private fun writeMediaStoreCollectionFile(
        collection: Uri,
        relativePath: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Uri? {
        val resolver = context.contentResolver
        val existingUri = queryMediaStoreSingle(collection, relativePath, fileName)?.first

        if (existingUri != null) {
            if (overwriteExistingMediaUri(existingUri, bytes)) {
                return existingUri
            }
            // Remove stale/unwritable row before inserting fresh row with the same display name
            runCatching { resolver.delete(existingUri, null, null) }
        }

        // Try preferred MIME type first, then OEM-safe fallbacks (some Android 14–16 OEMs reject application/json in MediaStore.Files)
        val candidateMimes = if (mimeType == "application/pdf") {
            listOf("application/pdf", "application/octet-stream")
        } else {
            listOf(mimeType, "text/plain", "application/octet-stream").distinct()
        }

        for (candidateMime in candidateMimes) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, candidateMime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val insertedUri = runCatching { resolver.insert(collection, values) }.getOrNull() ?: continue

            val ok = try {
                val out = resolver.openOutputStream(insertedUri, "wt")
                    ?: resolver.openOutputStream(insertedUri)
                    ?: throw IllegalStateException("Cannot open MediaStore stream")
                out.use {
                    it.write(bytes)
                    it.flush()
                }
                val done = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(insertedUri, done, null, null)
                true
            } catch (_: Throwable) {
                runCatching { resolver.delete(insertedUri, null, null) }
                false
            }
            if (ok) return insertedUri
        }
        return null
    }

    private fun hasPersistedTreePermission(treeUri: Uri): Boolean {
        return context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == treeUri && perm.isWritePermission && perm.isReadPermission
        }
    }

    private fun writeToCustomSafFolder(
        treeUri: Uri,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Boolean {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val existingDocUri = findChildDocumentUri(treeUri, treeDocId, fileName)

        val targetUri = existingDocUri ?: DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            mimeType,
            fileName
        ) ?: return false

        val out = resolver.openOutputStream(targetUri, "wt")
            ?: resolver.openOutputStream(targetUri)
            ?: return false
        out.use {
            it.write(bytes)
            it.flush()
        }
        return true
    }

    private fun readFromCustomSafFolder(treeUri: Uri, fileName: String): String? {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childUri = findChildDocumentUri(treeUri, treeDocId, fileName) ?: return null
        return context.contentResolver.openInputStream(childUri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }

    private fun findChildDocumentUri(treeUri: Uri, parentDocId: String, fileName: String): Uri? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        return runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    if (idIdx >= 0 && nameIdx >= 0 && cursor.getString(nameIdx) == fileName) {
                        val docId = cursor.getString(idIdx)
                        return@use DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun formatTreeLabel(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrDefault("")
        if (docId.isBlank()) return treeUri.lastPathSegment ?: "Phone Folder"
        return docId.replace("primary:", "Internal Storage/").replace(":", "/")
    }

    /**
     * Measures bytes occupied by the app's own internal storage vault (Room database + WAL +
     * internal snapshots & protected archives) and external phone backup vault.
     */
    fun computeAppStorageBytes(): Pair<Long, Long> {
        fun fileOrDirBytes(file: File?): Long {
            if (file == null || !file.exists()) return 0L
            if (file.isFile) return file.length()
            return file.listFiles()?.sumOf { child -> fileOrDirBytes(child) } ?: 0L
        }

        val dbFile = context.getDatabasePath("mengidata_ledger.db")
        val dbWal = File("${dbFile.path}-wal")
        val dbShm = File("${dbFile.path}-shm")
        val internalBytes = fileOrDirBytes(dbFile) +
            fileOrDirBytes(dbWal) +
            fileOrDirBytes(dbShm) +
            fileOrDirBytes(internalLatestFile()) +
            fileOrDirBytes(internalPrevFile()) +
            fileOrDirBytes(preClearFile()) +
            fileOrDirBytes(internalArchiveDir())

        var externalBytes = fileOrDirBytes(externalFolder())
        if (hasAllFilesAccess()) {
            externalBytes += fileOrDirBytes(publicBackupFileDirect()) +
                fileOrDirBytes(publicSecondaryBackupFileDirect()) +
                fileOrDirBytes(publicHistoryDirDirect())
        } else {
            externalBytes += _statusFlow.value.backupSizeBytes
        }
        return internalBytes to externalBytes
    }

    /**
     * Explicitly wipes vault backup files when the user chooses "Delete App AND All Data"
     * during uninstall so deleted data never unexpectedly resurrects on a future fresh install.
     */
    fun wipeAllVaultFiles(deletePublicBackups: Boolean): Boolean {
        return runCatching {
            runCatching { internalLatestFile().delete() }
            runCatching { internalPrevFile().delete() }
            runCatching { preClearFile().delete() }
            runCatching { internalArchiveDir().deleteRecursively() }
            runCatching { externalFolder()?.deleteRecursively() }

            if (deletePublicBackups) {
                if (hasAllFilesAccess()) {
                    val directDirsAndFiles = listOf(
                        publicBackupFileDirect(),
                        File(publicMengidataRootDir(), PUBLIC_BACKUP_FILE_FALLBACK),
                        publicSecondaryBackupFileDirect(),
                        File(publicVaultLedgerDownloadsDir(), PUBLIC_SECONDARY_BACKUP_FALLBACK),
                        File(publicVaultLedgerDocsDir(), PUBLIC_SECONDARY_BACKUP_FILE),
                        File(publicVaultLedgerDocsDir(), PUBLIC_BACKUP_FILE),
                        File(publicDownloadsMengidataDirDirect(), PUBLIC_BACKUP_FILE)
                    )
                    directDirsAndFiles.forEach { f ->
                        runCatching { if (f.exists()) f.delete() }
                    }
                    runCatching {
                        publicHistoryDirDirect().listFiles()?.forEach { f ->
                            if (f.isFile && (f.name.endsWith(".json") || f.name.endsWith(".txt"))) {
                                f.delete()
                            }
                        }
                    }
                    runCatching {
                        publicMengidataRootDir().listFiles()?.forEach { f ->
                            if (f.isFile && f.name.endsWith(".json")) f.delete()
                        }
                    }
                }

                // Remove MediaStore-owned backup mirrors
                listOf(KEY_DOCS_LATEST_URI, KEY_DOWNLOADS_LATEST_URI).forEach { key ->
                    val cached = getCachedMediaUri(key)
                    if (cached != null) {
                        runCatching { context.contentResolver.delete(cached, null, null) }
                    }
                }
                runCatching { uriCachePrefs().edit().clear().apply() }

                // Remove custom SAF folder backup mirror if authorized
                val customUri = customFolderTreeUri
                if (customUri != null && hasPersistedTreePermission(customUri)) {
                    runCatching {
                        val treeDocId = DocumentsContract.getTreeDocumentId(customUri)
                        findChildDocumentUri(customUri, treeDocId, PUBLIC_BACKUP_FILE)?.let { childUri ->
                            DocumentsContract.deleteDocument(context.contentResolver, childUri)
                        }
                    }
                }
            }

            refreshStatus()
            true
        }.getOrDefault(false)
    }

    companion object {
        private const val URI_CACHE_PREFS = "vault_mediastore_uri_cache"
        private const val KEY_DOCS_LATEST_URI = "mediastore_docs_latest_uri"
        private const val KEY_DOWNLOADS_LATEST_URI = "mediastore_downloads_latest_uri"
        private const val INTERNAL_LATEST_FILE = "mengidata_auto_snapshot.json"
        private const val INTERNAL_PREV_FILE = "mengidata_auto_snapshot_prev.json"
        private const val PRE_CLEAR_FILE = "mengidata_pre_clear_snapshot.json"
        private const val INTERNAL_ARCHIVE_DIR = "vault_protected_archive"
        private const val EXTERNAL_SUBDIR = "MengidataDatabase"
        private const val EXTERNAL_BACKUP_FILE = "mengidata_phone_backup.json"
        private const val PUBLIC_FOLDER = "Mengidata"
        private const val PUBLIC_SECONDARY_FOLDER = "VaultLedger"
        private const val PUBLIC_HISTORY_SUBFOLDER = "History"
        private const val PUBLIC_INVOICES_SUBFOLDER = "Ankara"
        private const val PUBLIC_REPORTS_SUBFOLDER = "Ripoti"
        private const val PUBLIC_BACKUP_FILE = "Mengidata_Database_Backup.json"
        private const val PUBLIC_BACKUP_FILE_FALLBACK = "Mengidata_Database_AutoBackup.json"
        private const val PUBLIC_SECONDARY_BACKUP_FILE = "VaultLedger_AutoBackup.json"
        private const val PUBLIC_SECONDARY_BACKUP_FALLBACK = "VaultLedger_AutoBackup_Mirror.json"
        private const val MAX_DAILY_HISTORY = 7
        private const val MAX_PUBLIC_DAILY_HISTORY = 14
        private const val MAX_PROTECTED_ARCHIVES = 16
    }
}
