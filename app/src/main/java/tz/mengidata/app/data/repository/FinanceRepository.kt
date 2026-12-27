package tz.mengidata.app.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import tz.mengidata.app.backup.AndroidSystemBackupScheduler
import tz.mengidata.app.system.SystemStabilityEngine
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.AutoBucket
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.FeeOperationType
import tz.mengidata.app.data.accounting.FinancialMathEngine
import tz.mengidata.app.data.accounting.FullVaultRecoveryEngine
import tz.mengidata.app.data.accounting.NetworkFeeEngine
import tz.mengidata.app.data.accounting.SavingsRecordEngine
import tz.mengidata.app.data.accounting.TanzaniaTariffSchedule
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.accounting.WalletEngine
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.DeletedRecordEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.MengiDatabase
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.PhoneStorageStatus
import tz.mengidata.app.data.db.PhoneStorageVault
import tz.mengidata.app.data.db.SavedPublicPdf
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.data.export.ColorExcelReportBundle
import tz.mengidata.app.data.export.ColorReportExporter
import tz.mengidata.app.data.prefs.AppPreferences
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.PeriodFilter
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max

class FinanceRepository(
    private val appContext: Context,
    private val db: MengiDatabase,
    private val prefs: AppPreferences
) {
    private val settingsDao = db.settingsDao()
    private val txnDao = db.transactionDao()
    private val invoiceDao = db.invoiceDao()
    private val billDao = db.billDao()
    private val savingsDao = db.savingsDao()
    private val categoryDao = db.categoryDao()
    private val deletedRecordDao = db.deletedRecordDao()
    private val pendingTxnDao = db.pendingTransactionDao()
    private val storageVault = PhoneStorageVault(appContext).apply {
        setCustomFolderUri(prefs.customBackupFolderUri.value)
    }
    private val initMutex = Mutex()
    private val backupMutex = Mutex()
    private val autoBackupExceptionHandler = CoroutineExceptionHandler { _, _ -> /* Background backup failure guarded safely */ }
    private val autoBackupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + autoBackupExceptionHandler)
    @Volatile
    private var scheduledBackupJob: Job? = null

    val phoneStorageStatusFlow: StateFlow<PhoneStorageStatus> = storageVault.statusFlow

    val settingsFlow: Flow<BusinessSettingsEntity> =
        settingsDao.observeSettings().map { it ?: BusinessSettingsEntity() }

    val transactionsFlow: Flow<List<TransactionEntity>> = txnDao.observeAll()
    val invoicesFlow: Flow<List<InvoiceWithItems>> = invoiceDao.observeAllWithItems()
    val billsFlow: Flow<List<BillEntity>> = billDao.observeAll()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = savingsDao.observeGoals()
    val savingsLogsFlow: Flow<List<SavingsLogEntity>> = savingsDao.observeAllLogs()
    val categoriesFlow: Flow<List<TransactionCategoryEntity>> =
        categoryDao.observeAll().map { UniqueIdentityGuard.deduplicateCategories(it) }
    val deletedRecordsFlow: Flow<List<DeletedRecordEntity>> = deletedRecordDao.observeAll()
    val pendingTransactionsFlow: Flow<List<PendingTransactionEntity>> = pendingTxnDao.observeAll()

    fun getPhoneStorageStatus(): PhoneStorageStatus = storageVault.getStatus()

    fun setCustomBackupFolderUri(uriString: String) {
        prefs.setCustomBackupFolderUri(uriString)
        storageVault.setCustomFolderUri(uriString)
    }

    private suspend fun currentCurrencyLocked(): String =
        settingsDao.getSettings()?.currency?.ifBlank { "TZS" } ?: "TZS"

    fun savePdfToPublicDocuments(filename: String, pdfBytes: ByteArray): Uri? {
        return storageVault.savePdfToPublicDocuments(filename, pdfBytes)
    }

    fun saveReportToPublicDocuments(filename: String, mimeType: String, bytes: ByteArray): Uri? {
        return storageVault.saveReportToPublicDocuments(filename, mimeType, bytes)
    }

    suspend fun listSavedPublicInvoicePdfs(): List<SavedPublicPdf> = withContext(Dispatchers.IO) {
        storageVault.listSavedPublicInvoicePdfs()
    }

    suspend fun deleteSavedPublicPdf(pdf: SavedPublicPdf): Boolean = withContext(Dispatchers.IO) {
        storageVault.deleteSavedPublicPdf(pdf)
    }

    suspend fun ensureInitialized(): Boolean = withContext(Dispatchers.IO) {
        initMutex.withLock {
            ensureDefaultCategoriesSeeded()
            AndroidSystemBackupScheduler.ensurePeriodicBackupScheduled(appContext)
            var autoRestored = false

            val existing = settingsDao.getSettings()
            val isRoomEmpty = existing == null &&
                txnDao.getAll().isEmpty() &&
                invoiceDao.getAllWithItems().isEmpty() &&
                billDao.getAll().isEmpty() &&
                savingsDao.getGoals().isEmpty() &&
                pendingTxnDao.getAll().isEmpty()

            // CRITICAL: Always inspect the ACTUAL Room database (never trust prefs.isSeeded() blindly,
            // because Android Cloud Backup may restore SharedPreferences before or without Room DB).
            val isDemoOrEmpty = isRoomEmpty || isDatabaseOnlyDemoOrEmpty()
            if (isDemoOrEmpty) {
                // Try immediate automatic recovery of REAL user data from ANY readable source
                // (including Android System BackupAgent snapshot, Documents/Mengidata, History, Download/VaultLedger, MediaStore, SAF)
                val recovered = runCatching {
                    val savedJson = storageVault.readBestAvailableSnapshot(requireRealUserData = true)
                    if (!savedJson.isNullOrBlank()) {
                        importBackupJson(savedJson)
                        true
                    } else {
                        false
                    }
                }.getOrDefault(false)

                if (recovered) {
                    autoRestored = true
                    prefs.markSeeded()
                    prefs.setPendingReinstallRestore(false)
                    prefs.setRestorePromptDismissed(true)
                } else if (isRoomEmpty) {
                    // Fresh empty install/reinstall: if Android revoked All Files Access, flag pending restore
                    // and reset prompt dismissal so the 1-tap Allow & Restore prompt appears immediately.
                    if (!storageVault.hasAllFilesAccess()) {
                        prefs.setPendingReinstallRestore(true)
                        prefs.setRestorePromptDismissed(false)
                    }
                    // Start strictly clean with 0 TZS real ledger (never inject phantom demo numbers automatically)
                    settingsDao.upsert(BusinessSettingsEntity(id = 1, demo = false))
                    prefs.markSeeded()
                } else {
                    // Currently showing unmodified demo data; keep pending restore armed until storage granted or real data added
                    if (!storageVault.hasAllFilesAccess()) {
                        prefs.setPendingReinstallRestore(true)
                    }
                    if (!prefs.isSeeded()) {
                        prefs.markSeeded()
                    }
                }
            } else {
                if (!prefs.isSeeded()) {
                    prefs.markSeeded()
                }
                if (prefs.pendingReinstallRestore.value) {
                    prefs.setPendingReinstallRestore(false)
                }
            }

            val beforeReconcileRealCount = countRealRecordsInRoom()
            reconcileLedgerIntegrity(skipCategorySeed = true)
            val afterReconcileRealCount = countRealRecordsInRoom()
            if (afterReconcileRealCount > beforeReconcileRealCount) {
                autoRestored = true
                prefs.markSeeded()
                prefs.setPendingReinstallRestore(false)
                prefs.setRestorePromptDismissed(true)
            }
            storageVault.refreshStatus()
            // Only schedule public auto-backup if database actually contains real user data (not untouched demo!)
            if (!isDatabaseOnlyDemoOrEmpty()) {
                scheduleAutoBackup(delayMs = 300L)
            }
            autoRestored
        }
    }

    private suspend fun countRealRecordsInRoom(): Int {
        val txns = txnDao.getAll().count { !it.id.startsWith("demo_") }
        val invs = invoiceDao.getAllWithItems().count { !it.invoice.id.startsWith("demo_") }
        val bills = billDao.getAll().count { !it.id.startsWith("demo_") }
        val goals = savingsDao.getGoals().count { !it.id.startsWith("demo_") }
        val logs = savingsDao.getAllLogs().count { !it.id.startsWith("demo_") }
        val pending = pendingTxnDao.getAll().count { !it.id.startsWith("demo_") }
        return txns + invs + bills + goals + logs + pending
    }

    /**
     * Returns true if the local Room DB is empty or still contains strictly unmodified demo records.
     */
    suspend fun isDatabaseOnlyDemoOrEmpty(): Boolean = withContext(Dispatchers.IO) {
        val s = settingsDao.getSettings()
        val txns = txnDao.getAll()
        val invs = invoiceDao.getAllWithItems()
        val bills = billDao.getAll()
        val goals = savingsDao.getGoals()
        val pending = pendingTxnDao.getAll()

        if (txns.isEmpty() && invs.isEmpty() && bills.isEmpty() && goals.isEmpty() && pending.isEmpty()) {
            return@withContext !FullVaultRecoveryEngine.hasCustomBusinessProfile(s)
        }

        val hasRealTxn = txns.any { !it.id.startsWith("demo_") }
        val hasRealInv = invs.any { !it.invoice.id.startsWith("demo_") }
        val hasRealBill = bills.any { !it.id.startsWith("demo_") }
        val hasRealGoal = goals.any { !it.id.startsWith("demo_") }
        val hasRealPending = pending.any { !it.id.startsWith("demo_") }
        if (hasRealTxn || hasRealInv || hasRealBill || hasRealGoal || hasRealPending) {
            return@withContext false
        }

        if (FullVaultRecoveryEngine.hasCustomBusinessProfile(s)) return@withContext false
        s?.demo != false
    }

    /**
     * Called automatically the instant the user grants "All Files Access" (Storage Manager)
     * after reinstalling or upgrading the app. Scans Documents/Mengidata, History/,
     * Download/VaultLedger, and protected archives to restore ALL missing real user data
     * WITHOUT ever clobbering new records the user already entered.
     */
    suspend fun tryAutoRestoreAfterStorageAccessGranted(): Boolean = withContext(Dispatchers.IO) {
        if (!storageVault.hasAllFilesAccess()) return@withContext false
        val dbIsDemoOrEmpty = isDatabaseOnlyDemoOrEmpty()
        if (dbIsDemoOrEmpty) {
            val savedJson = storageVault.readBestAvailableSnapshot(requireRealUserData = true)
            if (!savedJson.isNullOrBlank()) {
                val imported = runCatching {
                    importBackupJson(savedJson, mergeWithExisting = false)
                    true
                }.getOrDefault(false)
                if (imported) {
                    prefs.setPendingReinstallRestore(false)
                    prefs.setRestorePromptDismissed(true)
                    persistSafetySnapshot(force = false)
                    storageVault.refreshStatus()
                    return@withContext true
                }
            }
        }
        // Even if the user already entered some new records before granting Storage Access,
        // perform a strictly non-destructive union merge from ALL historical phone backups!
        val beforeCount = countRealRecordsInRoom()
        val bestPublic = storageVault.readBestAvailableSnapshot(requireRealUserData = true)
        if (!bestPublic.isNullOrBlank() && !dbIsDemoOrEmpty) {
            runCatching { importBackupJson(bestPublic, mergeWithExisting = true) }
        } else {
            runCatching { reconcileLedgerIntegrity() }
        }
        val afterCount = countRealRecordsInRoom()
        prefs.setPendingReinstallRestore(false)
        if (afterCount > beforeCount) {
            prefs.setRestorePromptDismissed(true)
            persistSafetySnapshot(force = false)
            storageVault.refreshStatus()
            return@withContext true
        }
        storageVault.refreshStatus()
        false
    }

    suspend fun ensureDefaultCategoriesSeeded(): Int {
        val rawExisting = categoryDao.getAll()
        // 1. Auto-remove any duplicate or numbered-clone categories (e.g. "Transaction 1..8", "Transport 2..8")
        val deduplicated = UniqueIdentityGuard.deduplicateCategories(rawExisting)
        val deduplicatedIndex = UniqueIdentityGuard.buildCanonicalCategoryIndex(deduplicated)
        val keptById = deduplicated.associateBy { it.id }
        val renamedSurviving = mutableListOf<TransactionCategoryEntity>()
        rawExisting.forEach { cat ->
            val kept = keptById[cat.id]
            if (kept == null) {
                val canonical = deduplicatedIndex.find(cat.name, preferredType = cat.type)
                if (canonical != null && !canonical.name.equals(cat.name, ignoreCase = false)) {
                    txnDao.renameCategory(cat.name, canonical.name, cat.type)
                }
                categoryDao.deleteById(cat.id)
            } else if (kept.name != cat.name) {
                txnDao.renameCategory(cat.name, kept.name, kept.type)
                renamedSurviving += kept
            }
        }

        val defaults = CategoryAnalyticsEngine.defaultCategories()
        val defaultsById = defaults.associateBy { it.id }
        val defaultsByNameKey = defaults.associateBy { "${it.type}:${it.name.trim().lowercase()}" }
        val existingIds = deduplicated.map { it.id }.toSet()
        val missingDefaults = defaults.filter { def ->
            def.id !in existingIds && deduplicatedIndex.find(def.name) == null
        }

        // Ensure EVERY category (both default & custom) has a unique, non-repeating color
        // and upgrade old repeating/muted/legacy-green category colors cleanly.
        val usedColors = HashSet<String>((deduplicated.size + missingDefaults.size) * 2)
        missingDefaults.forEach { usedColors += it.colorHex.trim().uppercase() }

        val migratedUniqueColors = mutableListOf<TransactionCategoryEntity>()
        deduplicated.forEach { cat ->
            val currentHex = cat.colorHex.trim().uppercase()
            val defMatch = defaultsById[cat.id]
                ?: defaultsByNameKey["${cat.type}:${cat.name.trim().lowercase()}"]
            val needsColorUpgrade = currentHex.isBlank() ||
                currentHex in CategoryAnalyticsEngine.legacyGreenHexCodes ||
                (cat.isDefault && currentHex in CategoryAnalyticsEngine.legacyRepeatingDefaultHexCodes && defMatch != null && !currentHex.equals(defMatch.colorHex, ignoreCase = true)) ||
                currentHex in usedColors

            val nextIconKey = if (cat.isDefault && defMatch != null && cat.iconKey in setOf("tag", "home", "truck", "receipt", "charity", "agriculture") && defMatch.iconKey != cat.iconKey) {
                defMatch.iconKey
            } else {
                cat.iconKey
            }

            if (needsColorUpgrade || nextIconKey != cat.iconKey) {
                val candidatePreferred = defMatch?.colorHex?.trim()?.uppercase()
                val iconUnique = CategoryAnalyticsEngine.uniqueColorHexForIcon(nextIconKey).uppercase()
                val chosenHex = when {
                    !needsColorUpgrade && currentHex.isNotBlank() -> currentHex
                    candidatePreferred != null && candidatePreferred !in usedColors -> candidatePreferred
                    iconUnique !in usedColors -> iconUnique
                    else -> CategoryAnalyticsEngine.paletteHexOptions
                        .map { it.uppercase() }
                        .firstOrNull { it !in usedColors && it !in CategoryAnalyticsEngine.legacyGreenHexCodes }
                        ?: CategoryAnalyticsEngine.uniqueColorHexForIcon("${nextIconKey}_${cat.id}").uppercase()
                }
                usedColors += chosenHex
                if (!chosenHex.equals(currentHex, ignoreCase = true) || nextIconKey != cat.iconKey) {
                    migratedUniqueColors += cat.copy(iconKey = nextIconKey, colorHex = chosenHex)
                }
            } else {
                usedColors += currentHex
            }
        }

        val toUpsert = (renamedSurviving + missingDefaults + migratedUniqueColors)
            .associateBy { it.id }
            .values
            .toList()
        if (toUpsert.isNotEmpty()) {
            categoryDao.upsertAll(toUpsert)
        }

        // 2. Automatically heal existing transactions, bills, and pending transactions whose
        //    category or title previously got numbered ("Transaction 1..8", "Transport 2..8")
        val canonicalPool = if (toUpsert.isEmpty() && rawExisting.size == deduplicated.size) {
            deduplicated
        } else {
            UniqueIdentityGuard.deduplicateCategories(categoryDao.getAll())
        }
        healNumberedRecordsLocked(canonicalPool)

        return missingDefaults.size
    }

    /**
     * Automatically collapses any legacy numbered category or cloned record names
     * (e.g. "Transaction 1..8", "Transport 2..8") across transactions, bills, and pending records
     * back to their single clean canonical name when upgrading to a new version.
     */
    private suspend fun healNumberedRecordsLocked(canonicalCategories: List<TransactionCategoryEntity>): Int {
        var healed = 0
        val canonicalIndex = UniqueIdentityGuard.buildCanonicalCategoryIndex(canonicalCategories)

        val healedTxns = mutableListOf<TransactionEntity>()
        txnDao.getAll().forEach { txn ->
            val rawCat = txn.category.trim()
            val resolvedCat = if (rawCat.isNotBlank()) {
                canonicalIndex.find(rawCat, preferredType = txn.type)?.name
                    ?: UniqueIdentityGuard.stripTrailingCloneNumber(rawCat).ifBlank { rawCat }
            } else {
                rawCat
            }
            val healedDesc = UniqueIdentityGuard.healLegacyNumberedLabel(txn.description)
            if (resolvedCat != txn.category || healedDesc != txn.description) {
                healedTxns += txn.copy(category = resolvedCat, description = healedDesc)
            }
        }
        if (healedTxns.isNotEmpty()) {
            txnDao.upsertAll(healedTxns)
            healed += healedTxns.size
        }

        val healedBills = mutableListOf<BillEntity>()
        billDao.getAll().forEach { bill ->
            val rawCat = bill.category.trim()
            val resolvedCat = if (rawCat.isNotBlank()) {
                canonicalIndex.find(rawCat, preferredType = "expense")?.name
                    ?: UniqueIdentityGuard.stripTrailingCloneNumber(rawCat).ifBlank { rawCat }
            } else {
                rawCat
            }
            val healedName = UniqueIdentityGuard.healLegacyNumberedLabel(bill.name)
            if (resolvedCat != bill.category || healedName != bill.name) {
                healedBills += bill.copy(category = resolvedCat, name = healedName)
            }
        }
        if (healedBills.isNotEmpty()) {
            billDao.upsertAll(healedBills)
            healed += healedBills.size
        }

        val healedPending = mutableListOf<PendingTransactionEntity>()
        pendingTxnDao.getAll().forEach { pending ->
            val rawCat = pending.category.trim()
            val resolvedCat = if (rawCat.isNotBlank()) {
                canonicalIndex.find(rawCat, preferredType = pending.type)?.name
                    ?: UniqueIdentityGuard.stripTrailingCloneNumber(rawCat).ifBlank { rawCat }
            } else {
                rawCat
            }
            val healedDesc = UniqueIdentityGuard.healLegacyNumberedLabel(pending.description)
            if (resolvedCat != pending.category || healedDesc != pending.description) {
                healedPending += pending.copy(category = resolvedCat, description = healedDesc)
            }
        }
        if (healedPending.isNotEmpty()) {
            pendingTxnDao.upsertAll(healedPending)
            healed += healedPending.size
        }

        return healed
    }

    suspend fun restoreDefaultCategories(): Int {
        val restoredCount = db.withTransaction {
            ensureDefaultCategoriesSeeded()
        }
        if (restoredCount > 0) {
            scheduleAutoBackup()
        }
        return restoredCount
    }

    // --- Transaction Categories (Custom & Default Business Grouping) ---

    suspend fun saveCategory(
        category: TransactionCategoryEntity,
        previousName: String? = null
    ): TransactionCategoryEntity {
        val saved = db.withTransaction {
            val rawClean = category.name.trim().removePrefix("@").trim()
            val cleanName = UniqueIdentityGuard.stripTrailingCloneNumber(rawClean).ifBlank { rawClean }
            val cleanType = if (category.type == "expense") "expense" else "income"
            val allCategories = categoryDao.getAll()
            val duplicateMatch = allCategories.firstOrNull { existing ->
                existing.id != category.id &&
                    UniqueIdentityGuard.isSameCategoryIdentity(existing.name, cleanName)
            }
            // Every category stands alone as ONE — never spawn numbered clones ("Transport 2, 3, 4, 5")
            val resolvedId = when {
                category.id.isNotBlank() && duplicateMatch == null -> category.id
                duplicateMatch != null -> duplicateMatch.id
                else -> "cat_${UUID.randomUUID()}"
            }
            val entity = category.copy(
                id = resolvedId,
                name = duplicateMatch?.name ?: cleanName,
                type = duplicateMatch?.type ?: cleanType,
                iconKey = category.iconKey.ifBlank { duplicateMatch?.iconKey ?: "tag" },
                colorHex = category.colorHex.ifBlank { duplicateMatch?.colorHex ?: "#2C4C70" },
                monthlyBudget = SystemStabilityEngine.safeMoney(category.monthlyBudget),
                createdAt = SystemStabilityEngine.sanitizeIsoDate(
                    duplicateMatch?.createdAt?.ifBlank { category.createdAt } ?: category.createdAt
                )
            )
            categoryDao.upsert(entity)
            if (!previousName.isNullOrBlank() && previousName != entity.name) {
                txnDao.renameCategory(previousName, entity.name, entity.type)
            }
            entity
        }
        scheduleAutoBackup()
        return saved
    }

    suspend fun deleteCategory(categoryId: String, reassignToCategory: String? = null) {
        db.withTransaction {
            val existing = categoryDao.getById(categoryId) ?: return@withTransaction
            val fallback = reassignToCategory?.takeIf { it.isNotBlank() }
                ?: if (existing.isIncome) "Mapato mengine" else "Matumizi mengine"
            if (existing.name != fallback) {
                txnDao.renameCategory(existing.name, fallback, existing.type)
            }
            categoryDao.deleteById(categoryId)
        }
        scheduleAutoBackup()
    }

    /**
     * Zero-loss ledger guard: verifies every paid bill and every paid invoice has its
     * matching transaction entry so no shilling entering or leaving is ever lost.
     */
    suspend fun reconcileLedgerIntegrity(skipCategorySeed: Boolean = false): Int {
        val historicalBackupJsons = withContext(Dispatchers.IO) {
            runCatching { storageVault.readHistoricalBackupJsons(maxSnapshots = 32) }.getOrDefault(emptyList())
        }
        return db.withTransaction {
        var repaired = 0
        // Auto-heal any numbered categories or cloned record names during reconciliation (skip if just ran on launch)
        if (!skipCategorySeed) {
            ensureDefaultCategoriesSeeded()
        }
        // 0. Automatically purge leftover phantom demo_* records whenever real user records exist
        val initialTxns = txnDao.getAll()
        val initialBills = billDao.getAll()
        val initialInvs = invoiceDao.getAllWithItems()
        val initialGoals = savingsDao.getGoals()
        val initialLogs = savingsDao.getAllLogs()
        val initialPending = pendingTxnDao.getAll()
        val currentSettings = settingsDao.getSettings()
        val hasAnyRealRecord = initialTxns.any { !it.id.startsWith("demo_") } ||
            initialBills.any { !it.id.startsWith("demo_") } ||
            initialInvs.any { !it.invoice.id.startsWith("demo_") } ||
            initialGoals.any { !it.id.startsWith("demo_") } ||
            initialPending.any { !it.id.startsWith("demo_") }
        val hasAnyDemoRecord = initialTxns.any { it.id.startsWith("demo_") || it.linkedId?.startsWith("demo_") == true } ||
            initialBills.any { it.id.startsWith("demo_") } ||
            initialInvs.any { it.invoice.id.startsWith("demo_") } ||
            initialGoals.any { it.id.startsWith("demo_") } ||
            initialLogs.any { it.id.startsWith("demo_") || it.savingsId.startsWith("demo_") } ||
            initialPending.any { it.id.startsWith("demo_") }

        if (hasAnyRealRecord && hasAnyDemoRecord) {
            initialTxns.filter { it.id.startsWith("demo_") || it.linkedId?.startsWith("demo_") == true }
                .forEach { txnDao.deleteById(it.id); repaired++ }
            initialBills.filter { it.id.startsWith("demo_") }
                .forEach { billDao.deleteById(it.id); repaired++ }
            initialInvs.filter { it.invoice.id.startsWith("demo_") }
                .forEach {
                    invoiceDao.deleteItemsForInvoice(it.invoice.id)
                    invoiceDao.deleteInvoiceById(it.invoice.id)
                    repaired++
                }
            initialLogs.filter { it.id.startsWith("demo_") || it.savingsId.startsWith("demo_") }
                .forEach { savingsDao.deleteLogById(it.id); repaired++ }
            initialGoals.filter { it.id.startsWith("demo_") }
                .forEach { savingsDao.deleteGoalById(it.id); repaired++ }
            initialPending.filter { it.id.startsWith("demo_") }
                .forEach { pendingTxnDao.deleteById(it.id); repaired++ }
            if (currentSettings?.demo == true) {
                settingsDao.upsert(currentSettings.copy(demo = false))
            }
        }

        val deletedOriginalIds = deletedRecordDao.getAll().mapTo(HashSet()) { it.originalId }

        // 0b. Full-vault zero-loss historical recovery across ALL tables (transactions, bills,
        //     invoices + line items, savings goals & logs, pending transactions, custom categories,
        //     and business profile), strictly honoring Trash (deleted_records) and never clobbering
        //     live records. Skipped only while intentionally browsing pure Demo Mode.
        val inPureDemoMode = currentSettings?.demo == true && !hasAnyRealRecord && hasAnyDemoRecord
        if (!inPureDemoMode && historicalBackupJsons.isNotEmpty()) {
            val fullRecovery = FullVaultRecoveryEngine.recoverMissingRecordsFromSnapshots(
                currentSettings = settingsDao.getSettings(),
                currentTransactions = txnDao.getAll(),
                currentBills = billDao.getAll(),
                currentInvoices = invoiceDao.getAllWithItems(),
                currentSavingsGoals = savingsDao.getGoals(),
                currentSavingsLogs = savingsDao.getAllLogs(),
                currentPendingTransactions = pendingTxnDao.getAll(),
                currentCategories = categoryDao.getAll(),
                deletedOriginalIds = deletedOriginalIds,
                rawBackupJsons = historicalBackupJsons
            )
            if (fullRecovery.totalRecoveredCount > 0) {
                fullRecovery.recoveredSettings?.let { recoveredProfile ->
                    settingsDao.upsert(recoveredProfile.copy(id = 1, demo = false))
                }
                if (fullRecovery.recoveredCategories.isNotEmpty()) {
                    fullRecovery.recoveredCategories.forEach { cat ->
                        runCatching { categoryDao.upsert(cat) }
                    }
                }
                if (fullRecovery.recoveredBills.isNotEmpty()) {
                    billDao.upsertAll(fullRecovery.recoveredBills)
                }
                fullRecovery.recoveredInvoices.forEach { (inv, items) ->
                    invoiceDao.upsertInvoice(inv)
                    if (items.isNotEmpty()) invoiceDao.insertItems(items)
                }
                fullRecovery.repairedInvoiceItems.forEach { (invId, items) ->
                    if (items.isNotEmpty()) {
                        invoiceDao.deleteItemsForInvoice(invId)
                        invoiceDao.insertItems(items)
                    }
                }
                if (fullRecovery.recoveredSavingsGoals.isNotEmpty()) {
                    savingsDao.upsertGoals(fullRecovery.recoveredSavingsGoals)
                }
                if (fullRecovery.recoveredSavingsLogs.isNotEmpty()) {
                    savingsDao.upsertLogs(fullRecovery.recoveredSavingsLogs)
                }
                if (fullRecovery.recoveredPendingTransactions.isNotEmpty()) {
                    pendingTxnDao.upsertAll(fullRecovery.recoveredPendingTransactions)
                }
                if (fullRecovery.recoveredTransactions.isNotEmpty()) {
                    txnDao.upsertAll(fullRecovery.recoveredTransactions)
                }
                val postRecoverySettings = settingsDao.getSettings()
                if (postRecoverySettings?.demo == true) {
                    settingsDao.upsert(postRecoverySettings.copy(demo = false))
                }
                repaired += fullRecovery.totalRecoveredCount
            }
        }

        val allTxns = txnDao.getAll()
        allTxns.forEach { t ->
            val sanitizedAmt = FinancialMathEngine.safeMoney(t.amount)
            val sanitizedDate = SystemStabilityEngine.sanitizeIsoDate(t.date)
            val normalizedType = if (t.type.trim().equals("income", ignoreCase = true)) "income" else "expense"
            if (!t.amount.isFinite() || t.amount < 0.0 || abs(sanitizedAmt - t.amount) > 1e-6 || sanitizedDate != t.date || normalizedType != t.type) {
                txnDao.upsert(t.copy(amount = sanitizedAmt, date = sanitizedDate, type = normalizedType))
                repaired++
            }
        }
        val existingTxnsById = txnDao.getAll().associateBy { it.id }.toMutableMap()

        val activeBillsById = HashMap<String, BillEntity>()
        billDao.getAll().forEach { bill ->
            val cleanAmount = FinancialMathEngine.safeMoney(bill.amount)
            val cleanDue = SystemStabilityEngine.sanitizeIsoDate(bill.dueDate)
            val cleanPaidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(bill.paidDate)
            var cleanBill = if (!bill.amount.isFinite() || bill.amount < 0.0 || cleanDue != bill.dueDate || cleanPaidDate != bill.paidDate) {
                repaired++
                bill.copy(amount = cleanAmount, dueDate = cleanDue, paidDate = cleanPaidDate).also { billDao.upsert(it) }
            } else {
                bill
            }
            val linkedTxn = cleanBill.linkedTxnId?.let { existingTxnsById[it] }
            if (cleanBill.paid) {
                val needsSync = linkedTxn == null ||
                    abs(FinancialMathEngine.safeMoney(linkedTxn.amount) - cleanBill.amount) > 0.005 ||
                    linkedTxn.type != "expense"
                if (needsSync) {
                    val newTxnId = syncBillTransactionLocked(cleanBill)
                    cleanBill = cleanBill.copy(linkedTxnId = newTxnId)
                    billDao.upsert(cleanBill)
                    if (newTxnId != null) {
                        txnDao.getById(newTxnId)?.let { existingTxnsById[newTxnId] = it }
                    }
                    repaired++
                }
            } else if (!cleanBill.linkedTxnId.isNullOrBlank()) {
                syncBillTransactionLocked(cleanBill)
                existingTxnsById.remove(cleanBill.linkedTxnId)
                cleanBill = cleanBill.copy(linkedTxnId = null)
                billDao.upsert(cleanBill)
                repaired++
            }
            activeBillsById[cleanBill.id] = cleanBill
        }

        val activeInvoicesById = HashMap<String, InvoiceWithItems>()
        invoiceDao.getAllWithItems().forEach { invWithItems ->
            val inv = invWithItems.invoice
            val orderedItems = invWithItems.orderedItems
            val cleanDiscount = FinancialMathEngine.safeMoney(inv.discount)
            val cleanVat = FinancialMathEngine.safePercent(inv.vatRate)
            val cleanIssue = SystemStabilityEngine.sanitizeIsoDate(inv.issueDate)
            val cleanDue = SystemStabilityEngine.sanitizeOptionalIsoDate(inv.dueDate)
            val cleanPaidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(inv.paidDate)
            val rawPaid = FinancialMathEngine.safeMoney(inv.amountPaid)
            val clampedPaid = if (orderedItems.isNotEmpty()) {
                val breakdown = FinancialMathEngine.computeInvoiceBreakdown(
                    lineItems = orderedItems.map { it.qty to it.price },
                    discount = cleanDiscount,
                    vatRate = cleanVat,
                    amountPaid = rawPaid
                )
                rawPaid.coerceAtMost(breakdown.total)
            } else {
                rawPaid
            }
            var cleanInv = if (!inv.amountPaid.isFinite() || inv.amountPaid < 0.0 ||
                abs(clampedPaid - inv.amountPaid) > 0.005 ||
                abs(cleanDiscount - inv.discount) > 0.005 ||
                abs(cleanVat - inv.vatRate) > 0.005 ||
                cleanIssue != inv.issueDate ||
                cleanDue != inv.dueDate ||
                cleanPaidDate != inv.paidDate
            ) {
                repaired++
                inv.copy(
                    issueDate = cleanIssue,
                    dueDate = cleanDue,
                    discount = cleanDiscount,
                    vatRate = cleanVat,
                    amountPaid = clampedPaid,
                    paidDate = cleanPaidDate
                ).also { invoiceDao.upsertInvoice(it) }
            } else {
                inv
            }
            val cleanWithItems = InvoiceWithItems(invoice = cleanInv, items = orderedItems)
            val expectedIncomePaid = FinancialMathEngine.safeMoney(cleanWithItems.effectiveLedgerIncomePaid)
            val linkedTxn = cleanInv.linkedTxnId?.let { existingTxnsById[it] }
            if (cleanInv.state == "issued" && expectedIncomePaid > 0.005) {
                val needsSync = linkedTxn == null ||
                    abs(FinancialMathEngine.safeMoney(linkedTxn.amount) - expectedIncomePaid) > 0.005 ||
                    linkedTxn.type != "income"
                if (needsSync) {
                    val newTxnId = syncInvoiceTransactionLocked(cleanInv, items = orderedItems)
                    cleanInv = cleanInv.copy(linkedTxnId = newTxnId)
                    invoiceDao.upsertInvoice(cleanInv)
                    if (newTxnId != null) {
                        txnDao.getById(newTxnId)?.let { existingTxnsById[newTxnId] = it }
                    }
                    repaired++
                }
            } else if (!cleanInv.linkedTxnId.isNullOrBlank()) {
                syncInvoiceTransactionLocked(cleanInv, items = orderedItems)
                existingTxnsById.remove(cleanInv.linkedTxnId)
                cleanInv = cleanInv.copy(linkedTxnId = null)
                invoiceDao.upsertInvoice(cleanInv)
                repaired++
            }
            activeInvoicesById[cleanInv.id] = InvoiceWithItems(invoice = cleanInv, items = orderedItems)
        }

        val goalsById = HashMap<String, SavingsGoalEntity>()
        savingsDao.getGoals().forEach { goal ->
            val cleanTarget = FinancialMathEngine.safeMoney(goal.targetAmount)
            val cleanCurrent = FinancialMathEngine.safeMoney(goal.currentAmount)
            val cleanTargetDate = SystemStabilityEngine.sanitizeOptionalIsoDate(goal.targetDate)
            val cleanGoal = if (!goal.targetAmount.isFinite() || goal.targetAmount < 0.0 ||
                !goal.currentAmount.isFinite() || goal.currentAmount < 0.0 ||
                cleanTargetDate != goal.targetDate
            ) {
                repaired++
                goal.copy(
                    targetAmount = cleanTarget,
                    currentAmount = cleanCurrent,
                    targetDate = cleanTargetDate
                ).also { savingsDao.upsertGoal(it) }
            } else {
                goal
            }
            goalsById[cleanGoal.id] = cleanGoal
        }

        // 1. Recover any lost savings goals or past savings logs from historical phone backups
        //    (e.g., previous month records wiped by legacy updates), strictly skipping user-deleted IDs.
        if (historicalBackupJsons.isNotEmpty()) {
            val historicalRecovery = SavingsRecordEngine.recoverFromHistoricalSnapshots(
                currentGoals = goalsById.values.toList(),
                currentLogs = savingsDao.getAllLogs(),
                deletedOriginalIds = deletedOriginalIds,
                rawBackupJsons = historicalBackupJsons
            )
            if (historicalRecovery.recoveredGoals.isNotEmpty()) {
                savingsDao.upsertGoals(historicalRecovery.recoveredGoals)
                historicalRecovery.recoveredGoals.forEach { goal ->
                    goalsById[goal.id] = goal
                    repaired++
                }
            }
            if (historicalRecovery.recoveredLogs.isNotEmpty()) {
                savingsDao.upsertLogs(historicalRecovery.recoveredLogs)
                repaired += historicalRecovery.recoveredLogs.size
            }
        }

        val activeLogsById = HashMap<String, SavingsLogEntity>()
        val logsByGoalId = HashMap<String, MutableList<SavingsLogEntity>>()
        savingsDao.getAllLogs().forEach { log ->
            val cleanAmt = FinancialMathEngine.safeMoney(log.amount)
            val cleanDate = SystemStabilityEngine.sanitizeIsoDate(log.date)
            val cleanLog = if (!log.amount.isFinite() || log.amount < 0.0 || cleanDate != log.date) {
                repaired++
                log.copy(amount = cleanAmt, date = cleanDate).also { savingsDao.upsertLog(it) }
            } else {
                log
            }
            // Remove orphan savings logs only if their parent goal no longer exists
            if (!goalsById.containsKey(cleanLog.savingsId)) {
                savingsDao.deleteLogById(cleanLog.id)
                txnDao.deleteById("txn_${cleanLog.id}")
                existingTxnsById.remove("txn_${cleanLog.id}")
                repaired++
                return@forEach
            }
            activeLogsById[cleanLog.id] = cleanLog
            logsByGoalId.getOrPut(cleanLog.savingsId) { mutableListOf() }.add(cleanLog)
        }

        // 2. Recover any missing historical savings logs from surviving ledger savings transactions
        //    (including manual "Akiba" transactions), synthesizing a goal if none exists yet.
        val mirrorRecovery = SavingsRecordEngine.recoverSavingsFromMirrorTransactions(
            goals = goalsById.values.toList(),
            existingLogs = activeLogsById.values.toList(),
            transactions = existingTxnsById.values.toList(),
            deletedOriginalIds = deletedOriginalIds
        )
        if (mirrorRecovery.synthesizedGoals.isNotEmpty()) {
            savingsDao.upsertGoals(mirrorRecovery.synthesizedGoals)
            mirrorRecovery.synthesizedGoals.forEach { goal ->
                goalsById[goal.id] = goal
                repaired++
            }
        }
        if (mirrorRecovery.recoveredLogs.isNotEmpty()) {
            savingsDao.upsertLogs(mirrorRecovery.recoveredLogs)
            mirrorRecovery.recoveredLogs.forEach { rec ->
                activeLogsById[rec.id] = rec
                logsByGoalId.getOrPut(rec.savingsId) { mutableListOf() }.add(rec)
                repaired++
            }
        }
        if (mirrorRecovery.linkedTxnUpdates.isNotEmpty()) {
            mirrorRecovery.linkedTxnUpdates.forEach { (txnId, logId) ->
                existingTxnsById[txnId]?.let { orig ->
                    val linked = orig.copy(
                        source = "savings",
                        category = "Akiba",
                        linkedId = logId
                    )
                    txnDao.upsert(linked)
                    existingTxnsById[txnId] = linked
                    repaired++
                }
            }
        }

        // 3. Keep existing Wallet-linked Savings mirror transactions consistent WITHOUT EVER
        //    auto-fabricating new Wallet deductions for standalone/historical Savings logs.
        val existingTxnByLinkedLogId = HashMap<String, TransactionEntity>()
        existingTxnsById.values.forEach { t ->
            if (t.source == "savings" && !t.linkedId.isNullOrBlank()) {
                existingTxnByLinkedLogId[t.linkedId] = t
            }
        }
        activeLogsById.values.forEach { cleanLog ->
            if (!cleanLog.id.startsWith("demo_") &&
                !SavingsRecordEngine.isExternalSavingsLogId(cleanLog.id) &&
                cleanLog.amount > 0.005
            ) {
                val mirrorId = "txn_${cleanLog.id}"
                val expectedType = if (cleanLog.type == "withdraw") "income" else "expense"
                val existingMirror = existingTxnsById[mirrorId] ?: existingTxnByLinkedLogId[cleanLog.id]
                if (existingMirror != null &&
                    (abs(FinancialMathEngine.safeMoney(existingMirror.amount) - cleanLog.amount) > 0.005 ||
                        existingMirror.type != expectedType)
                ) {
                    val updatedMirror = existingMirror.copy(
                        type = expectedType,
                        amount = cleanLog.amount,
                        date = cleanLog.date,
                        source = "savings",
                        linkedId = cleanLog.id
                    )
                    txnDao.upsert(updatedMirror)
                    existingTxnsById[updatedMirror.id] = updatedMirror
                    existingTxnByLinkedLogId[cleanLog.id] = updatedMirror
                    repaired++
                }
            }
        }

        // 4. Reconcile every real SavingsGoal WITHOUT ever shrinking currentAmount when older logs were lost
        goalsById.values.toList().forEach { goal ->
            if (!goal.id.startsWith("demo_")) {
                val goalLogs = logsByGoalId[goal.id].orEmpty()
                val reconciliation = SavingsRecordEngine.reconcileGoalBalanceWithoutLoss(
                    goal = goal,
                    goalLogs = goalLogs
                )
                reconciliation.carryOverLog?.let { carryLog ->
                    savingsDao.upsertLog(carryLog)
                    activeLogsById[carryLog.id] = carryLog
                    val bucket = logsByGoalId.getOrPut(goal.id) { mutableListOf() }
                    bucket.removeAll { it.id == carryLog.id }
                    bucket.add(carryLog)
                    repaired++
                }
                reconciliation.updatedGoal?.let { syncedGoal ->
                    savingsDao.upsertGoal(syncedGoal)
                    goalsById[goal.id] = syncedGoal
                    repaired++
                }
            }
        }

        val activePendingById = HashMap<String, PendingTransactionEntity>()
        pendingTxnDao.getAll().forEach { pending ->
            val cleanTotal = FinancialMathEngine.safeMoney(pending.amount)
            val cleanPaid = FinancialMathEngine.safeMoney(pending.paidAmount).coerceIn(0.0, cleanTotal)
            val cleanExpected = SystemStabilityEngine.sanitizeIsoDate(pending.expectedDate)
            var cleanPending = if (!pending.amount.isFinite() || pending.amount < 0.0 ||
                !pending.paidAmount.isFinite() || pending.paidAmount < 0.0 ||
                abs(cleanPaid - pending.paidAmount) > 0.005 ||
                cleanExpected != pending.expectedDate
            ) {
                repaired++
                pending.copy(
                    amount = cleanTotal,
                    paidAmount = cleanPaid,
                    expectedDate = cleanExpected
                ).also { pendingTxnDao.upsert(it) }
            } else {
                pending
            }
            val paidAmt = cleanPending.effectivePaidAmount
            val linkedTxn = cleanPending.linkedTxnId?.let { existingTxnsById[it] }
            if (paidAmt > 0.005) {
                if (linkedTxn == null ||
                    abs(FinancialMathEngine.safeMoney(linkedTxn.amount) - paidAmt) > 0.005 ||
                    linkedTxn.type != cleanPending.type
                ) {
                    val newTxnId = syncPendingTransactionLocked(cleanPending)
                    cleanPending = cleanPending.copy(linkedTxnId = newTxnId)
                    pendingTxnDao.upsert(cleanPending)
                    if (newTxnId != null) {
                        txnDao.getById(newTxnId)?.let { existingTxnsById[newTxnId] = it }
                    }
                    repaired++
                }
            } else if (!cleanPending.linkedTxnId.isNullOrBlank()) {
                syncPendingTransactionLocked(cleanPending)
                existingTxnsById.remove(cleanPending.linkedTxnId)
                cleanPending = cleanPending.copy(linkedTxnId = null)
                pendingTxnDao.upsert(cleanPending)
                repaired++
            }
            activePendingById[cleanPending.id] = cleanPending
        }

        // Safe orphan & duplicate reconciliation:
        // NEVER silently delete a real user transaction whose parent record disappeared in a legacy
        // version unless the parent/transaction was explicitly deleted into Trash. Only delete proven
        // duplicates or explicitly deleted mirrors; detach & preserve surviving real transactions!
        val currentTxnsAfterSync = txnDao.getAll()
        val currentTxnIds = currentTxnsAfterSync.map { it.id }.toMutableSet()
        val orphanIds = mutableListOf<String>()
        val detachedTxns = mutableListOf<TransactionEntity>()
        currentTxnsAfterSync.forEach { txn ->
            val link = txn.linkedId?.takeIf { it.isNotBlank() } ?: return@forEach
            val explicitlyDeleted = link in deletedOriginalIds || txn.id in deletedOriginalIds
            val isDemoTxn = txn.id.startsWith("demo_") || link.startsWith("demo_")
            when (txn.source) {
                "invoice" -> {
                    val parent = activeInvoicesById[link]
                    if (parent != null) {
                        val isDuplicateOrUnpaid = parent.invoice.state != "issued" ||
                            FinancialMathEngine.safeMoney(parent.effectiveLedgerIncomePaid) <= 0.005 ||
                            (!parent.invoice.linkedTxnId.isNullOrBlank() &&
                                parent.invoice.linkedTxnId != txn.id &&
                                parent.invoice.linkedTxnId in currentTxnIds)
                        if (isDuplicateOrUnpaid) orphanIds += txn.id
                    } else if (explicitlyDeleted || isDemoTxn) {
                        orphanIds += txn.id
                    } else {
                        detachedTxns += txn.copy(source = "manual", linkedId = null)
                    }
                }
                "bill", AutoAccountingEngine.HOUSEHOLD_SOURCE -> {
                    val parent = activeBillsById[link]
                    if (parent != null) {
                        val isDuplicateOrUnpaid = !parent.paid ||
                            (!parent.linkedTxnId.isNullOrBlank() &&
                                parent.linkedTxnId != txn.id &&
                                parent.linkedTxnId in currentTxnIds)
                        if (isDuplicateOrUnpaid) orphanIds += txn.id
                    } else if (explicitlyDeleted || isDemoTxn) {
                        orphanIds += txn.id
                    } else {
                        val preservedSource = if (txn.source == AutoAccountingEngine.HOUSEHOLD_SOURCE) {
                            AutoAccountingEngine.HOUSEHOLD_SOURCE
                        } else {
                            "manual"
                        }
                        detachedTxns += txn.copy(source = preservedSource, linkedId = null)
                    }
                }
                "pending" -> {
                    val parent = activePendingById[link]
                    if (parent != null) {
                        val isDuplicateOrUnpaid = parent.effectivePaidAmount <= 0.005 ||
                            (!parent.linkedTxnId.isNullOrBlank() &&
                                parent.linkedTxnId != txn.id &&
                                parent.linkedTxnId in currentTxnIds)
                        if (isDuplicateOrUnpaid) orphanIds += txn.id
                    } else if (explicitlyDeleted || isDemoTxn) {
                        orphanIds += txn.id
                    } else {
                        detachedTxns += txn.copy(source = "manual", linkedId = null)
                    }
                }
                "savings" -> {
                    // Never auto-purge a surviving real savings transaction unless it was explicitly deleted
                    if (!isDemoTxn &&
                        !activeLogsById.containsKey(link) &&
                        explicitlyDeleted
                    ) {
                        orphanIds += txn.id
                    }
                }
                AutoAccountingEngine.WALLET_TRANSFER_SOURCE -> {
                    if (link !in currentTxnIds) {
                        if (explicitlyDeleted || isDemoTxn) {
                            orphanIds += txn.id
                        } else {
                            // Try to relink to a surviving sibling with matching reference & opposite direction
                            val sibling = if (txn.reference.isNotBlank()) {
                                currentTxnsAfterSync.firstOrNull { candidate ->
                                    candidate.id != txn.id &&
                                        candidate.source == AutoAccountingEngine.WALLET_TRANSFER_SOURCE &&
                                        candidate.reference == txn.reference &&
                                        candidate.isIncome != txn.isIncome &&
                                        abs(FinancialMathEngine.safeMoney(candidate.amount) - FinancialMathEngine.safeMoney(txn.amount)) <= 0.005
                                }
                            } else {
                                null
                            }
                            if (sibling != null) {
                                detachedTxns += txn.copy(linkedId = sibling.id)
                            } else if (!AutoAccountingEngine.isDependsMethod(txn.method)) {
                                // Unpaired single-sided transfer on a liquid channel: convert to real Wallet movement
                                // so Wallet balance and Dashboard Income/Out agree 100% with zero phantom delta.
                                detachedTxns += txn.copy(
                                    source = AutoAccountingEngine.WALLET_SOURCE,
                                    linkedId = null
                                )
                            }
                        }
                    } else if (!txn.isIncome && link in currentTxnIds) {
                        val paired = txnDao.getById(link)
                        if (paired != null &&
                            paired.source == AutoAccountingEngine.WALLET_TRANSFER_SOURCE &&
                            paired.isIncome &&
                            abs(FinancialMathEngine.safeMoney(paired.amount) - FinancialMathEngine.safeMoney(txn.amount)) > 0.005
                        ) {
                            txnDao.upsert(paired.copy(amount = FinancialMathEngine.safeMoney(txn.amount)))
                            repaired++
                        }
                    }
                }
                else -> Unit
            }
        }
        detachedTxns.forEach { preserved ->
            txnDao.upsert(preserved)
            repaired++
        }
        orphanIds.forEach { orphanId ->
            txnDao.deleteById(orphanId)
            currentTxnIds.remove(orphanId)
            repaired++
        }
        // Second pass: remove automatic network fee ONLY if its parent was explicitly deleted or is demo;
        // otherwise detach and preserve real fee records so no expense shilling is silently lost.
        txnDao.getAll().forEach { txn ->
            val link = txn.linkedId?.takeIf { it.isNotBlank() } ?: return@forEach
            if (txn.source == AutoAccountingEngine.NETWORK_FEE_SOURCE && link !in currentTxnIds) {
                if (link in deletedOriginalIds || txn.id in deletedOriginalIds || txn.id.startsWith("demo_")) {
                    txnDao.deleteById(txn.id)
                } else {
                    txnDao.upsert(txn.copy(linkedId = null))
                }
                repaired++
            }
        }

        repaired
        }
    }

    suspend fun saveSettings(settings: BusinessSettingsEntity) {
        settingsDao.upsert(settings.copy(id = 1))
        scheduleAutoBackup()
    }

    suspend fun convertAllMoneyToCurrency(targetCurrencyCode: String, factor: Double) {
        val target = FormatUtils.normalizeCurrencyCode(targetCurrencyCode)
        val safeFactor = if (factor.isFinite() && factor > 0.0) factor else 1.0
        db.withTransaction {
            val current = settingsDao.getSettings() ?: BusinessSettingsEntity()
            if (safeFactor != 1.0) {
                txnDao.scaleAllAmounts(safeFactor)
                invoiceDao.scaleAllInvoiceAmounts(safeFactor)
                invoiceDao.scaleAllItemPrices(safeFactor)
                billDao.scaleAllAmounts(safeFactor)
                savingsDao.scaleAllGoalAmounts(safeFactor)
                savingsDao.scaleAllLogAmounts(safeFactor)
                categoryDao.scaleAllBudgets(safeFactor)
                deletedRecordDao.scaleAllAmounts(safeFactor)
                pendingTxnDao.scaleAllAmounts(safeFactor)
            }
            settingsDao.upsert(current.copy(id = 1, currency = target))
        }
        if (safeFactor != 1.0) {
            prefs.setLargeBillThreshold(prefs.largeBillThreshold.value * safeFactor)
        }
        scheduleAutoBackup()
    }

    // --- Smart Auto-Entry (auto-classifies Akiba, Bili, Matumizi, Pesa Kuingia) ---

    suspend fun saveSmartAutoEntry(
        description: String,
        amount: Double,
        party: String,
        method: String,
        date: String,
        overrideBucket: AutoBucket? = null,
        markBillPaid: Boolean = true,
        isPending: Boolean = false,
        partialPaidAmount: Double = 0.0,
        expectedDate: String = ""
    ): AutoBucket {
        val rawDesc = description.trim()
        val rawParty = party.trim()
        val cleanDate = date.ifBlank { FormatUtils.todayIso() }
        val learnedHouseholdNames = buildSet {
            txnDao.getAll()
                .filter { AutoAccountingEngine.isHouseholdTransaction(it) && it.party.isNotBlank() }
                .forEach { add(it.party.trim()) }
            billDao.getAll()
                .filter { AutoAccountingEngine.isHouseholdBill(it) && it.payee.isNotBlank() }
                .forEach { add(it.payee.trim()) }
        }
        val classification = AutoAccountingEngine.classifyText(
            description = rawDesc,
            party = rawParty,
            learnedHouseholdNames = learnedHouseholdNames
        )
        val bucket = overrideBucket ?: classification.bucket

        // Clean any slash-tag suffix (e.g. "Juma/household", "Asha/rentsaving", "Neema my/mybilll")
        val parsedParty = AutoAccountingEngine.parseSlashTag(rawParty)
        val parsedDesc = AutoAccountingEngine.parseSlashTag(rawDesc)
        val cleanParty = when {
            parsedParty.hasSlashTag -> parsedParty.cleanName
            rawParty.isNotBlank() -> rawParty
            parsedDesc.hasSlashTag && parsedDesc.cleanName.isNotBlank() -> parsedDesc.cleanName
            else -> ""
        }
        val cleanDesc = when {
            parsedDesc.hasSlashTag -> parsedDesc.cleanName
            else -> rawDesc
        }

        if (isPending || (overrideBucket == null && classification.isPending)) {
            val isIncoming = bucket == AutoBucket.MONEY_IN
            val cleanTotal = if (amount.isFinite()) max(amount, 0.0) else 0.0
            val cleanPaid = (if (partialPaidAmount.isFinite()) partialPaidAmount else 0.0).coerceIn(0.0, cleanTotal)
            val resolvedCategory = when {
                bucket == AutoBucket.HOUSEHOLD_BILL -> AutoAccountingEngine.HOUSEHOLD_CATEGORY
                bucket == AutoBucket.SAVINGS -> "Akiba"
                else -> classification.suggestedCategory
            }
            savePendingTransaction(
                PendingTransactionEntity(
                    id = "",
                    type = if (isIncoming) "income" else "expense",
                    description = cleanDesc.ifBlank {
                        if (isIncoming) "Pesa Inayosubiri Kuingia" else "Malipo Yanayosubiri"
                    },
                    details = if (isIncoming) {
                        "Imetambuliwa kiotomatiki kama muamala unaosubiri kuingia."
                    } else {
                        "Imetambuliwa kiotomatiki kama muamala unaosubiri kulipa."
                    },
                    party = cleanParty,
                    category = resolvedCategory,
                    amount = cleanTotal,
                    paidAmount = cleanPaid,
                    method = method.ifBlank { "M-Pesa" },
                    expectedDate = expectedDate.ifBlank { cleanDate }
                )
            )
            scheduleAutoBackup()
            return bucket
        }

        when (bucket) {
            AutoBucket.SAVINGS -> {
                db.withTransaction {
                    val goals = savingsDao.getGoals()
                    val requestedGoalTitle = classification.suggestedSavingsGoalTitle
                    val targetGoal = when {
                        !requestedGoalTitle.isNullOrBlank() -> {
                            goals.firstOrNull { g ->
                                AutoAccountingEngine.matchesSavingsGoal(g.title, requestedGoalTitle)
                            } ?: SavingsGoalEntity(
                                id = "svg_${UUID.randomUUID()}",
                                title = requestedGoalTitle,
                                targetAmount = max(amount * 5, 1_000_000.0),
                                currentAmount = 0.0,
                                targetDate = FormatUtils.addMonthsIso(cleanDate, 6),
                                notes = "Imeundwa kiotomatiki kupitia /${classification.slashTag.rawTag}.",
                                createdAt = FormatUtils.nowIsoTimestamp(),
                                updatedAt = FormatUtils.nowIsoTimestamp()
                            ).also { savingsDao.upsertGoal(it) }
                        }
                        else -> {
                            goals.firstOrNull { g ->
                                cleanDesc.isNotBlank() && cleanDesc.lowercase().contains(g.title.lowercase().take(6))
                            } ?: goals.firstOrNull() ?: SavingsGoalEntity(
                                id = "svg_${UUID.randomUUID()}",
                                title = "Akiba Kuu",
                                targetAmount = max(amount * 5, 1_000_000.0),
                                currentAmount = 0.0,
                                targetDate = FormatUtils.addMonthsIso(cleanDate, 6),
                                notes = "Imeundwa kiotomatiki kwa Akiba.",
                                createdAt = FormatUtils.nowIsoTimestamp(),
                                updatedAt = FormatUtils.nowIsoTimestamp()
                            ).also { savingsDao.upsertGoal(it) }
                        }
                    }

                    recordSavingsTransactionLocked(
                        goal = targetGoal,
                        type = "deposit",
                        amount = amount,
                        note = cleanDesc.ifBlank { requestedGoalTitle ?: "Akiba" },
                        date = cleanDate,
                        method = method,
                        partyName = cleanParty,
                        syncWithWallet = true
                    )
                }
            }

            AutoBucket.HOUSEHOLD_BILL -> {
                saveTransaction(
                    TransactionEntity(
                        id = "",
                        type = "expense",
                        date = cleanDate,
                        description = cleanDesc.ifBlank { "Bili ya Nyumbani" },
                        party = cleanParty,
                        category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                        amount = amount,
                        method = method.ifBlank { "Cash" },
                        reference = "",
                        notes = "Bili ya Nyumbani — imetambuliwa na kuhifadhiwa kwenye mfumo.",
                        source = AutoAccountingEngine.HOUSEHOLD_SOURCE,
                        createdAt = FormatUtils.nowIsoTimestamp()
                    )
                )
            }

            AutoBucket.BILL, AutoBucket.HIGH_BILL_TODAY -> {
                saveBill(
                    BillEntity(
                        id = "",
                        name = cleanDesc.ifBlank { if (cleanParty.isNotBlank()) "Bili: $cleanParty" else "Bili" },
                        category = classification.suggestedCategory,
                        payee = cleanParty,
                        amount = amount,
                        dueDate = cleanDate,
                        paid = markBillPaid,
                        paidDate = if (markBillPaid) cleanDate else "",
                        method = method.ifBlank { "M-Pesa" },
                        recurring = false,
                        notes = "Imetambuliwa kiotomatiki kama Bili Zangu.",
                        billScope = AutoAccountingEngine.BILL_SCOPE_PERSONAL,
                        createdAt = FormatUtils.nowIsoTimestamp()
                    )
                )
            }

            AutoBucket.MONEY_IN -> {
                if (classification.isInvoiceTagged && overrideBucket == null) {
                    val invCustomer = cleanParty.ifBlank { cleanDesc.ifBlank { "Mteja" } }
                    val itemDesc = cleanDesc.ifBlank { "Huduma / Malipo ya Ankara" }
                    saveInvoice(
                        invoice = InvoiceEntity(
                            id = "",
                            number = "",
                            customerName = invCustomer,
                            issueDate = cleanDate,
                            dueDate = "",
                            amountPaid = amount,
                            state = "issued",
                            paidDate = cleanDate,
                            notes = "Imeundwa kiotomatiki kupitia /${classification.slashTag.rawTag}."
                        ),
                        items = listOf(
                            InvoiceItemEntity(
                                invoiceId = "",
                                description = itemDesc,
                                qty = 1.0,
                                price = amount,
                                position = 0
                            )
                        )
                    )
                } else {
                    saveTransaction(
                        TransactionEntity(
                            id = "",
                            type = "income",
                            date = cleanDate,
                            description = cleanDesc.ifBlank { "Mapato" },
                            party = cleanParty,
                            category = classification.suggestedCategory,
                            amount = amount,
                            method = method.ifBlank { "M-Pesa" },
                            reference = "",
                            notes = "Imetambuliwa kiotomatiki: Pesa Kuingia.",
                            source = "manual",
                            createdAt = FormatUtils.nowIsoTimestamp()
                        )
                    )
                }
            }

            AutoBucket.EXPENSE -> {
                saveTransaction(
                    TransactionEntity(
                        id = "",
                        type = "expense",
                        date = cleanDate,
                        description = cleanDesc.ifBlank { "Matumizi binafsi" },
                        party = cleanParty,
                        category = classification.suggestedCategory,
                        amount = amount,
                        method = method.ifBlank { "Cash" },
                        reference = "",
                        notes = "Imetambuliwa kiotomatiki: Matumizi Yangu.",
                        source = "manual",
                        createdAt = FormatUtils.nowIsoTimestamp()
                    )
                )
            }
        }
        scheduleAutoBackup()
        return bucket
    }

    // --- Transactions ---

    suspend fun saveTransaction(txn: TransactionEntity, feeAmount: Double? = null): Double {
        val isNew = txn.id.isBlank()
        val sanitizedAmount = SystemStabilityEngine.safeMoney(txn.amount)
        val sanitizedDate = SystemStabilityEngine.sanitizeIsoDate(txn.date)
        val normalizedType = if (txn.type.trim().equals("expense", ignoreCase = true)) "expense" else "income"
        val withId = txn.copy(
            id = txn.id.ifBlank { "txn_${UUID.randomUUID()}" },
            type = normalizedType,
            date = sanitizedDate,
            amount = sanitizedAmount,
            description = txn.description.trim(),
            party = txn.party.trim(),
            method = FormatUtils.normalizePaymentMethod(txn.method.ifBlank { "Taslimu" }),
            createdAt = if (isNew) FormatUtils.nowIsoTimestamp() else txn.createdAt.ifBlank { FormatUtils.nowIsoTimestamp() }
        )
        var appliedFee = 0.0
        db.withTransaction {
            val allTxns = txnDao.getAll()
            val allCategories = UniqueIdentityGuard.deduplicateCategories(categoryDao.getAll())

            // Keep the user's exact clean description (never auto-append 2, 3, 4, 5)
            val skipAutoCatSources = setOf(
                AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                AutoAccountingEngine.NETWORK_FEE_SOURCE,
                "bill",
                "invoice",
                "pending",
                "savings"
            )
            val resolvedDesc = withId.description

            // Auto-match category if blank or generic fallback, and always resolve to the single canonical category
            val isGenericCategory = withId.category.isBlank() ||
                withId.category.equals("Matumizi mengine", ignoreCase = true) ||
                withId.category.equals("Mapato mengine", ignoreCase = true) ||
                withId.category.equals("Mengineyo", ignoreCase = true)
            val autoMatchedCat = if (isGenericCategory && withId.source !in skipAutoCatSources) {
                CategoryAnalyticsEngine.autoMatchCategoryForText(
                    inputText = "$resolvedDesc ${withId.party}".trim(),
                    categories = allCategories,
                    preferredType = withId.type
                )?.category?.name
            } else {
                null
            }
            val rawChosenCat = autoMatchedCat ?: withId.category
            val canonicalCat = UniqueIdentityGuard.findCanonicalCategoryFor(
                rawCategoryName = rawChosenCat,
                canonicalCategories = allCategories,
                preferredType = withId.type
            )?.name ?: UniqueIdentityGuard.stripTrailingCloneNumber(rawChosenCat).ifBlank { rawChosenCat }
            val prepared = withId.copy(
                description = resolvedDesc,
                category = canonicalCat
            )
            val clean = when {
                !prepared.isIncome && prepared.source == AutoAccountingEngine.PERSONAL_EXPENSE_SOURCE -> {
                    val safePersonalCat = if (
                        prepared.category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                        prepared.category.equals("Bili ya Nyumbani", ignoreCase = true)
                    ) {
                        "Matumizi mengine"
                    } else {
                        prepared.category.ifBlank { "Matumizi mengine" }
                    }
                    prepared.copy(
                        source = AutoAccountingEngine.PERSONAL_EXPENSE_SOURCE,
                        category = safePersonalCat,
                        party = prepared.party.trim()
                    )
                }
                !prepared.isIncome && AutoAccountingEngine.isHouseholdTransaction(prepared) -> {
                    prepared.copy(
                        source = AutoAccountingEngine.HOUSEHOLD_SOURCE,
                        category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                        party = prepared.party.trim()
                    )
                }
                !prepared.isIncome && AutoAccountingEngine.isSavingsTransaction(prepared) -> {
                    prepared.copy(
                        source = "savings",
                        category = "Akiba"
                    )
                }
                prepared.isIncome && prepared.source == AutoAccountingEngine.HOUSEHOLD_SOURCE -> {
                    prepared.copy(source = "manual")
                }
                else -> prepared
            }

            val isPersonalCandidate = isNew &&
                sanitizedAmount > 0.005 &&
                AutoAccountingEngine.isPersonalExpenseCandidate(clean)

            var walletOutflowAmount = if (!clean.isIncome && !AutoAccountingEngine.isDependsMethod(clean.method)) {
                sanitizedAmount
            } else {
                0.0
            }
            var walletFeeLinkedTxnId = clean.id

            if (isPersonalCandidate) {
                val explicitDepends = AutoAccountingEngine.isDependsMethod(clean.method) ||
                    clean.source == AutoAccountingEngine.DEPENDS_SOURCE
                val txnMonthKey = FormatUtils.monthKey(clean.date)
                val monthTxns = allTxns.filter { FormatUtils.monthKey(it.date) == txnMonthKey }
                val liveDependsBalance = WalletEngine.computeDependsBalance(monthTxns)

                when {
                    explicitDepends -> {
                        walletOutflowAmount = 0.0
                        txnDao.upsert(
                            clean.copy(
                                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                                source = AutoAccountingEngine.DEPENDS_SOURCE,
                                notes = clean.notes.ifBlank {
                                    "Matumizi binafsi — yamekatwa kwenye Depends (siyo Wallet)."
                                }
                            )
                        )
                    }
                    liveDependsBalance >= sanitizedAmount - 0.005 -> {
                        walletOutflowAmount = 0.0
                        txnDao.upsert(
                            clean.copy(
                                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                                source = AutoAccountingEngine.DEPENDS_SOURCE,
                                notes = clean.notes.ifBlank {
                                    "Imekatwa kiotomatiki kwenye Depends (Inasubiri Matumizi Binafsi)."
                                }
                            )
                        )
                    }
                    liveDependsBalance > 0.005 -> {
                        val fromDepends = FinancialMathEngine.safeMoney(liveDependsBalance)
                        val fromWallet = FinancialMathEngine.subtractMoney(sanitizedAmount, fromDepends)
                        val baseDesc = clean.description.ifBlank { "Matumizi binafsi" }
                        txnDao.upsert(
                            clean.copy(
                                amount = fromDepends,
                                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                                source = AutoAccountingEngine.DEPENDS_SOURCE,
                                description = "$baseDesc (Depends)",
                                notes = clean.notes.ifBlank {
                                    "Sehemu imekatwa kwenye Depends; salio limekatwa kwenye Wallet (${clean.method})."
                                }
                            )
                        )
                        if (fromWallet > 0.005) {
                            val splitWalletTxnId = "txn_${UUID.randomUUID()}"
                            walletOutflowAmount = fromWallet
                            walletFeeLinkedTxnId = splitWalletTxnId
                            txnDao.upsert(
                                clean.copy(
                                    id = splitWalletTxnId,
                                    amount = fromWallet,
                                    description = "$baseDesc (${clean.method})",
                                    notes = clean.notes.ifBlank {
                                        "Salio la ziada baada ya Depends kuisha — limekatwa kwenye Wallet (${clean.method})."
                                    },
                                    createdAt = FormatUtils.nowIsoTimestamp()
                                )
                            )
                        } else {
                            walletOutflowAmount = 0.0
                        }
                    }
                    else -> {
                        txnDao.upsert(clean)
                    }
                }
            } else if (isNew &&
                !clean.isIncome &&
                clean.source == "savings" &&
                clean.linkedId.isNullOrBlank() &&
                sanitizedAmount > 0.005
            ) {
                // Keep manual "Akiba" ledger entries 100% synced with Savings Goals & Savings Logs
                val nowTs = FormatUtils.nowIsoTimestamp()
                val existingRealGoals = savingsDao.getGoals().filter { !it.id.startsWith("demo_") }
                val targetGoal = SavingsRecordEngine.matchGoalForNewManualSavingsTransaction(clean, existingRealGoals)
                    ?: SavingsGoalEntity(
                        id = SavingsRecordEngine.FALLBACK_MAIN_GOAL_ID,
                        title = SavingsRecordEngine.FALLBACK_MAIN_GOAL_TITLE,
                        targetAmount = maxOf(sanitizedAmount * 2.0, 100_000.0),
                        currentAmount = 0.0,
                        targetDate = "",
                        notes = "Lengo la Akiba lililoundwa kiotomatiki.",
                        createdAt = nowTs,
                        updatedAt = nowTs
                    ).also { savingsDao.upsertGoal(it) }
                val logId = "slog_${UUID.randomUUID()}"
                val updatedGoalAmount = FinancialMathEngine.addMoney(targetGoal.currentAmount, sanitizedAmount)
                savingsDao.upsertGoal(targetGoal.copy(currentAmount = updatedGoalAmount, updatedAt = nowTs))
                val combinedNote = listOf(
                    clean.party.trim().takeIf { it.isNotBlank() && !it.equals(targetGoal.title.trim(), ignoreCase = true) },
                    clean.notes.trim().takeIf { it.isNotBlank() && !it.equals("Muamala wa Akiba.", ignoreCase = true) },
                    clean.description.trim()
                        .removePrefix("Akiba:")
                        .trim()
                        .takeIf { it.isNotBlank() && !it.equals(targetGoal.title.trim(), ignoreCase = true) && !it.equals("Akiba", ignoreCase = true) }
                ).filterNotNull().distinct().joinToString(" · ")
                savingsDao.upsertLog(
                    SavingsLogEntity(
                        id = logId,
                        savingsId = targetGoal.id,
                        type = "deposit",
                        amount = sanitizedAmount,
                        date = clean.date,
                        note = combinedNote,
                        createdAt = nowTs
                    )
                )
                txnDao.upsert(
                    clean.copy(
                        source = "savings",
                        category = "Akiba",
                        linkedId = logId,
                        party = clean.party.ifBlank { targetGoal.title }
                    )
                )
            } else {
                txnDao.upsert(clean)
            }

            // Record a network/bank fee ONLY when explicitly entered by the user (never silently invent extra deductions)
            val explicitFee = feeAmount?.let { SystemStabilityEngine.safeMoney(it) } ?: 0.0
            val eligibleForExplicitFee = isNew &&
                !clean.isIncome &&
                walletOutflowAmount > 0.005 &&
                explicitFee > 0.005 &&
                clean.source != AutoAccountingEngine.NETWORK_FEE_SOURCE &&
                clean.source != AutoAccountingEngine.WALLET_TRANSFER_SOURCE &&
                !AutoAccountingEngine.isDependsMethod(clean.method)
            if (eligibleForExplicitFee) {
                appliedFee = explicitFee
                insertNetworkFeeLocked(
                    feeAmount = explicitFee,
                    channel = clean.method,
                    contextLabel = clean.description.ifBlank { clean.category },
                    date = clean.date,
                    linkedTxnId = walletFeeLinkedTxnId
                )
            }

            val linkedId = clean.linkedId?.takeIf { it.isNotBlank() }
            if (linkedId != null) {
                when (clean.source) {
                    "pending" -> {
                        pendingTxnDao.getById(linkedId)?.let { linkedPending ->
                            val clampedPaid = clean.amount.coerceIn(0.0, max(linkedPending.amount, clean.amount))
                            pendingTxnDao.upsert(
                                linkedPending.copy(
                                    type = clean.type,
                                    paidAmount = clampedPaid,
                                    linkedTxnId = clean.id
                                )
                            )
                        }
                    }
                    AutoAccountingEngine.WALLET_TRANSFER_SOURCE -> {
                        if (!isNew) {
                            txnDao.getById(linkedId)?.let { pairedLeg ->
                                if (pairedLeg.source == AutoAccountingEngine.WALLET_TRANSFER_SOURCE) {
                                    txnDao.upsert(
                                        pairedLeg.copy(
                                            amount = clean.amount,
                                            date = clean.date
                                        )
                                    )
                                }
                            }
                        }
                    }
                    "bill", AutoAccountingEngine.HOUSEHOLD_SOURCE -> {
                        if (!isNew) {
                            billDao.getById(linkedId)?.let { linkedBill ->
                                if (linkedBill.linkedTxnId == clean.id) {
                                    billDao.upsert(
                                        linkedBill.copy(
                                            amount = clean.amount,
                                            paidDate = clean.date,
                                            method = clean.method
                                        )
                                    )
                                }
                            }
                        }
                    }
                    "savings" -> {
                        if (!isNew) {
                            savingsDao.getLogById(linkedId)?.let { existingLog ->
                                val updatedLogType = if (clean.isIncome) "withdraw" else "deposit"
                                savingsDao.upsertLog(
                                    existingLog.copy(
                                        amount = clean.amount,
                                        date = clean.date,
                                        type = updatedLogType
                                    )
                                )
                                savingsDao.getGoalById(existingLog.savingsId)?.let { goal ->
                                    val allGoalLogs = savingsDao.getLogsForGoal(goal.id)
                                    var netDec = java.math.BigDecimal.ZERO
                                    for (gLog in allGoalLogs) {
                                        val amt = FinancialMathEngine.toSafeDecimal(gLog.amount)
                                        if (gLog.type.equals("withdraw", ignoreCase = true)) {
                                            netDec = netDec.subtract(amt)
                                        } else {
                                            netDec = netDec.add(amt)
                                        }
                                    }
                                    savingsDao.upsertGoal(
                                        goal.copy(
                                            currentAmount = FinancialMathEngine.roundNonNegativeMoney(netDec),
                                            updatedAt = FormatUtils.nowIsoTimestamp()
                                        )
                                    )
                                }
                            }
                        }
                    }
                    "invoice" -> {
                        if (!isNew) {
                            invoiceDao.getByIdWithItems(linkedId)?.let { invWithItems ->
                                val linkedInv = invWithItems.invoice
                                if (linkedInv.linkedTxnId == clean.id &&
                                    !invWithItems.labourSplit.hasBothMaterialAndLabour &&
                                    invWithItems.labourSplit.hasLabourItems
                                ) {
                                    val clampedPaid = clean.amount.coerceIn(0.0, max(invWithItems.total, clean.amount))
                                    invoiceDao.upsertInvoice(
                                        linkedInv.copy(
                                            amountPaid = clampedPaid,
                                            paidDate = clean.date,
                                            updatedAt = FormatUtils.nowIsoTimestamp()
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        scheduleAutoBackup()
        return appliedFee
    }

    suspend fun deleteTransaction(id: String): TransactionEntity? {
        return deleteTransactionBundle(id).firstOrNull()
    }

    /**
     * Deletes a transaction along with any paired internal wallet transfer / cash-out leg and any
     * automatic network fee linked to either leg so that reversing a Cash Withdrawal ("Toa Cash")
     * or transfer returns 100% of the funds cleanly back to the original Wallet channel.
     * Returns all deleted transactions (primary first) so Undo can restore the entire bundle atomically.
     */
    suspend fun deleteTransactionBundle(id: String): List<TransactionEntity> {
        val deletedList = db.withTransaction {
            val found = txnDao.getById(id) ?: return@withTransaction emptyList()
            val allTxns = txnDao.getAll()
            val toDelete = linkedMapOf<String, TransactionEntity>()
            toDelete[found.id] = found

            val linkedId = found.linkedId?.takeIf { it.isNotBlank() }

            // Collect all paired legs for WALLET_TRANSFER_SOURCE (Cash-Out, Wallet Transfer, Depends Transfer)
            // or system-wallet shortfall cover transfers created alongside a WDR- wallet withdrawal
            if (found.source == AutoAccountingEngine.WALLET_TRANSFER_SOURCE) {
                if (linkedId != null) {
                    txnDao.getById(linkedId)?.let { pairedLeg ->
                        if (pairedLeg.source == AutoAccountingEngine.WALLET_TRANSFER_SOURCE) {
                            toDelete[pairedLeg.id] = pairedLeg
                        }
                    }
                }
                allTxns.filter { candidate ->
                    candidate.id != found.id &&
                        candidate.source == AutoAccountingEngine.WALLET_TRANSFER_SOURCE &&
                        (
                            candidate.linkedId == found.id ||
                                (found.reference.isNotBlank() && candidate.reference == found.reference)
                            )
                }.forEach { sibling ->
                    toDelete[sibling.id] = sibling
                }
            } else if (found.source == AutoAccountingEngine.WALLET_SOURCE && found.reference.startsWith("WDR-")) {
                allTxns.filter { candidate ->
                    candidate.id != found.id &&
                        candidate.source == AutoAccountingEngine.WALLET_TRANSFER_SOURCE &&
                        candidate.reference == found.reference
                }.forEach { coverLeg ->
                    toDelete[coverLeg.id] = coverLeg
                }
            }

            // Collect any automatic network fee attached to ANY leg being deleted
            val targetIds = toDelete.keys.toSet()
            allTxns.filter { feeCandidate ->
                feeCandidate.id !in targetIds &&
                    feeCandidate.source == AutoAccountingEngine.NETWORK_FEE_SOURCE &&
                    (
                        (feeCandidate.linkedId != null && feeCandidate.linkedId in targetIds) ||
                            (
                                found.source == AutoAccountingEngine.WALLET_TRANSFER_SOURCE &&
                                    found.reference.isNotBlank() &&
                                    feeCandidate.notes.contains(found.reference)
                                )
                        )
            }.forEach { linkedFee ->
                toDelete[linkedFee.id] = linkedFee
            }

            // Archive and delete every transaction in the bundle atomically
            toDelete.values.forEach { entry ->
                archiveTransactionLocked(entry)
                txnDao.deleteById(entry.id)
            }

            if (linkedId != null) {
                when (found.source) {
                    "pending" -> {
                        pendingTxnDao.getById(linkedId)?.let { linkedPending ->
                            pendingTxnDao.upsert(
                                linkedPending.copy(
                                    paidAmount = 0.0,
                                    linkedTxnId = null
                                )
                            )
                        }
                    }
                    "bill", AutoAccountingEngine.HOUSEHOLD_SOURCE -> {
                        billDao.getById(linkedId)?.let { linkedBill ->
                            if (linkedBill.linkedTxnId == found.id) {
                                billDao.upsert(
                                    linkedBill.copy(
                                        paid = false,
                                        paidDate = "",
                                        linkedTxnId = null
                                    )
                                )
                            }
                        }
                    }
                    "invoice" -> {
                        invoiceDao.getByIdWithItems(linkedId)?.invoice?.let { linkedInv ->
                            if (linkedInv.linkedTxnId == found.id) {
                                invoiceDao.upsertInvoice(
                                    linkedInv.copy(
                                        amountPaid = 0.0,
                                        paidDate = "",
                                        linkedTxnId = null,
                                        updatedAt = FormatUtils.nowIsoTimestamp()
                                    )
                                )
                            }
                        }
                    }
                    "savings" -> {
                        savingsDao.getLogById(linkedId)?.let { log ->
                            savingsDao.deleteLogById(log.id)
                            savingsDao.getGoalById(log.savingsId)?.let { goal ->
                                val adjusted = if (log.type == "withdraw") {
                                    FinancialMathEngine.addMoney(goal.currentAmount, log.amount)
                                } else {
                                    FinancialMathEngine.subtractNonNegative(goal.currentAmount, log.amount)
                                }
                                savingsDao.upsertGoal(
                                    goal.copy(
                                        currentAmount = adjusted,
                                        updatedAt = FormatUtils.nowIsoTimestamp()
                                    )
                                )
                            }
                        }
                    }
                }
            }
            toDelete.values.toList()
        }
        if (deletedList.isNotEmpty()) {
            scheduleAutoBackup()
        }
        return deletedList
    }

    suspend fun restoreTransactionsBundle(items: List<TransactionEntity>) {
        if (items.isEmpty()) return
        db.withTransaction {
            items.forEach { txnDao.upsert(it) }
        }
        scheduleAutoBackup()
    }

    // --- Unified System Wallet Actions (Deposit, Withdraw, Internal Transfer) ---

    suspend fun depositToWallet(
        amount: Double,
        channel: String,
        description: String,
        party: String = "",
        date: String = FormatUtils.todayIso()
    ): TransactionEntity? {
        val safeAmount = SystemStabilityEngine.safeMoney(amount)
        if (safeAmount <= 0.005) return null
        val normalizedChannel = FormatUtils.normalizePaymentMethod(channel)
        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val txn = TransactionEntity(
            id = "txn_${UUID.randomUUID()}",
            type = "income",
            date = cleanDate,
            description = description.trim().ifBlank { "Kuweka Pesa ($normalizedChannel)" },
            party = party.trim(),
            category = "Mapato mengine",
            amount = safeAmount,
            method = normalizedChannel,
            reference = "WAL-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}",
            notes = "Pesa imeingia moja kwa moja kwenye Wallet ($normalizedChannel).",
            source = AutoAccountingEngine.WALLET_SOURCE,
            createdAt = FormatUtils.nowIsoTimestamp()
        )
        db.withTransaction {
            txnDao.upsert(txn)
        }
        scheduleAutoBackup()
        return txn
    }

    private suspend fun insertNetworkFeeLocked(
        feeAmount: Double,
        channel: String,
        contextLabel: String,
        date: String,
        linkedTxnId: String? = null,
        deterministicId: String? = null,
        noteOverride: String? = null,
        referenceOverride: String? = null
    ): TransactionEntity? {
        val safeFee = SystemStabilityEngine.safeMoney(feeAmount)
        val normalizedChannel = FormatUtils.normalizePaymentMethod(channel)
        if (safeFee <= 0.005 || AutoAccountingEngine.isDependsMethod(normalizedChannel)) {
            if (!deterministicId.isNullOrBlank()) {
                txnDao.deleteById(deterministicId)
            }
            return null
        }
        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val cleanLabel = contextLabel.trim()
        val resolvedRef = referenceOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: "FEE-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        val feeTxn = TransactionEntity(
            id = deterministicId?.takeIf { it.isNotBlank() } ?: "txn_fee_${UUID.randomUUID()}",
            type = "expense",
            date = cleanDate,
            description = if (cleanLabel.isNotBlank()) "Makato ($normalizedChannel): $cleanLabel" else "Makato ya $normalizedChannel",
            party = normalizedChannel,
            category = AutoAccountingEngine.NETWORK_FEE_CATEGORY,
            amount = safeFee,
            method = normalizedChannel,
            reference = resolvedRef,
            notes = noteOverride?.takeIf { it.isNotBlank() }
                ?: "Makato ya mtandao/benki ($normalizedChannel) yamehesabiwa na kukatwa kiotomatiki kwenye Wallet.",
            source = AutoAccountingEngine.NETWORK_FEE_SOURCE,
            linkedId = linkedTxnId,
            createdAt = FormatUtils.nowIsoTimestamp()
        )
        txnDao.upsert(feeTxn)
        return feeTxn
    }

    private fun tz.mengidata.app.data.accounting.TariffQuote.buildAutoFeeNote(): String {
        val chunkInfo = if (chunksCount > 1) " · Miamala $chunksCount" else ""
        val opLabel = tz.mengidata.app.data.accounting.TanzaniaTariffSchedule.operationLabel(
            operationType,
            tz.mengidata.app.i18n.AppLanguage.SW
        )
        return "Makato otomatiki TZ ($channelKey, $opLabel): " +
            "Mtandao ${FormatUtils.formatMoney(operatorFee, "TZS")} + Tozo ${FormatUtils.formatMoney(governmentLevy, "TZS")} = " +
            "${FormatUtils.formatMoney(totalFee, "TZS")}$chunkInfo"
    }

    suspend fun recordNetworkFee(
        amount: Double,
        channel: String,
        description: String = "",
        date: String = FormatUtils.todayIso()
    ): TransactionEntity? {
        val saved = db.withTransaction {
            insertNetworkFeeLocked(
                feeAmount = amount,
                channel = channel,
                contextLabel = description,
                date = date,
                linkedTxnId = null
            )
        } ?: return null
        scheduleAutoBackup()
        return saved
    }

    data class WalletWithdrawalResult(
        val expenseTxn: TransactionEntity,
        val appliedFee: Double,
        val coveredFromSystemAmount: Double = 0.0,
        val coveredFromChannels: List<String> = emptyList()
    )

    /**
     * When a user withdraws from a specific channel whose balance is below [neededTotal],
     * pulls the shortfall from other positive liquid channels in the System Wallet via
     * paired WALLET_TRANSFER_SOURCE legs (zero inflation of real Money In / Money Out).
     */
    private suspend fun coverChannelShortfallLocked(
        targetChannel: String,
        neededTotal: Double,
        cleanDate: String,
        sharedRef: String,
        nowTs: String
    ): Pair<Double, List<String>> {
        val allTxns = txnDao.getAll()
        val targetMonthKey = FormatUtils.monthKey(cleanDate)
        val monthTxns = allTxns.filter { FormatUtils.monthKey(it.date) == targetMonthKey }
        val snapshot = tz.mengidata.app.data.accounting.WalletEngine.computeSnapshot(monthTxns, emptyList())
        val currentChannelBal = snapshot.channels
            .firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, targetChannel) }
            ?.balance ?: 0.0
        var remaining = FinancialMathEngine.subtractMoney(neededTotal, currentChannelBal.coerceAtLeast(0.0))
        if (remaining <= 0.005) return 0.0 to emptyList()

        // Cash (Taslimu) and Digital Accounts (Mobile/Bank) are physically separate:
        // never silently pull physical Cash into M-Pesa/Bank or pull M-Pesa/Bank into Cash.
        if (tz.mengidata.app.data.accounting.WalletEngine.isCashChannel(targetChannel)) {
            return 0.0 to emptyList()
        }

        val donors = snapshot.channels
            .filter {
                !FormatUtils.samePaymentMethod(it.channelKey, targetChannel) &&
                    tz.mengidata.app.data.accounting.WalletEngine.isMobileOrBankChannel(it.channelKey) &&
                    it.balance > 0.005
            }
            .sortedByDescending { it.balance }

        var totalCovered = 0.0
        val coveredChannels = mutableListOf<String>()
        for (donor in donors) {
            if (remaining <= 0.005) break
            val pull = FinancialMathEngine.safeMoney(minOf(remaining, donor.balance))
            if (pull <= 0.005) continue
            val outId = "txn_cov_out_${UUID.randomUUID()}"
            val inId = "txn_cov_in_${UUID.randomUUID()}"
            val desc = "Jaliza kutoka Wallet ya Mfumo (${donor.channelKey} → $targetChannel)"
            txnDao.upsert(
                TransactionEntity(
                    id = outId,
                    type = "expense",
                    date = cleanDate,
                    description = desc,
                    party = targetChannel,
                    category = "Uhamisho wa Wallet",
                    amount = pull,
                    method = donor.channelKey,
                    reference = sharedRef,
                    notes = "Ujumuishaji wa salio la Wallet ya Mfumo kukamilisha utoaji kwenye $targetChannel.",
                    source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                    linkedId = inId,
                    createdAt = nowTs
                )
            )
            txnDao.upsert(
                TransactionEntity(
                    id = inId,
                    type = "income",
                    date = cleanDate,
                    description = desc,
                    party = donor.channelKey,
                    category = "Uhamisho wa Wallet",
                    amount = pull,
                    method = targetChannel,
                    reference = sharedRef,
                    notes = "Salio limejumuishwa kutoka ${donor.channelKey} (Wallet ya Mfumo).",
                    source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                    linkedId = outId,
                    createdAt = nowTs
                )
            )
            totalCovered = FinancialMathEngine.addMoney(totalCovered, pull)
            coveredChannels += donor.channelKey
            remaining = FinancialMathEngine.subtractMoney(remaining, pull)
        }
        return totalCovered to coveredChannels
    }

    /**
     * Direct Real Money-Out Withdrawal from Wallet ("Toa Pesa Wallet"):
     * Deducts real money from ANY chosen Wallet channel (including Taslimu, M-Pesa, Tigo Pesa,
     * Airtel Money, Halopesa, Benki) AND reduces the System Wallet total, counting accurately in
     * Real Money Out ("Kilichotoka Halisi") across Wallet, Dashboard, Ledger, Analytics, and Bills.
     *
     * When [coverFromSystemWallet] is true and the chosen channel does not hold enough balance on
     * its own, automatically draws the remaining shortfall from other positive liquid accounts in
     * the System Wallet via paired internal transfers (without inflating real Money In or Out).
     */
    suspend fun withdrawOutOfWallet(
        amount: Double,
        channel: String,
        description: String,
        party: String = "",
        category: String = "Matumizi mengine",
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null,
        coverFromSystemWallet: Boolean = true
    ): WalletWithdrawalResult? {
        val safeAmount = SystemStabilityEngine.safeMoney(amount)
        if (safeAmount <= 0.005) return null
        val normalizedChannel = FormatUtils.normalizePaymentMethod(channel)
        if (AutoAccountingEngine.isDependsMethod(normalizedChannel)) return null

        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val explicitFee = feeAmount?.let { SystemStabilityEngine.safeMoney(it) } ?: 0.0
        val totalNeeded = FinancialMathEngine.addMoney(safeAmount, explicitFee)
        val ref = "WDR-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        val nowTs = FormatUtils.nowIsoTimestamp()
        var result: WalletWithdrawalResult? = null

        db.withTransaction {
            val (coveredAmt, coveredChannels) = if (coverFromSystemWallet) {
                coverChannelShortfallLocked(
                    targetChannel = normalizedChannel,
                    neededTotal = totalNeeded,
                    cleanDate = cleanDate,
                    sharedRef = ref,
                    nowTs = nowTs
                )
            } else {
                0.0 to emptyList()
            }

            val allCategories = UniqueIdentityGuard.deduplicateCategories(categoryDao.getAll())
            val rawDesc = description.trim().ifBlank { "Kutoa Pesa ($normalizedChannel)" }
            val rawCat = category.trim()
            val matchedOrRawCat = if (rawCat.isBlank() || rawCat.equals("Matumizi mengine", ignoreCase = true)) {
                CategoryAnalyticsEngine.autoMatchCategoryForText(
                    inputText = "$rawDesc ${party.trim()}".trim(),
                    categories = allCategories,
                    preferredType = "expense"
                )?.category?.name ?: "Matumizi mengine"
            } else {
                rawCat
            }
            val finalCat = UniqueIdentityGuard.findCanonicalCategoryFor(
                rawCategoryName = matchedOrRawCat,
                canonicalCategories = allCategories,
                preferredType = "expense"
            )?.name ?: UniqueIdentityGuard.stripTrailingCloneNumber(matchedOrRawCat).ifBlank { "Matumizi mengine" }

            val coverNote = if (coveredAmt > 0.005 && coveredChannels.isNotEmpty()) {
                " · Imejumuisha ${FormatUtils.formatMoney(coveredAmt, "TZS")} kutoka Wallet ya Mfumo (${coveredChannels.joinToString(", ")})"
            } else {
                ""
            }
            val expenseTxn = TransactionEntity(
                id = "txn_${UUID.randomUUID()}",
                type = "expense",
                date = cleanDate,
                description = rawDesc,
                party = party.trim(),
                category = finalCat,
                amount = safeAmount,
                method = normalizedChannel,
                reference = ref,
                notes = "Pesa imetolewa moja kwa moja kwenye Wallet ($normalizedChannel).$coverNote",
                source = AutoAccountingEngine.WALLET_SOURCE,
                linkedId = null,
                createdAt = nowTs
            )
            txnDao.upsert(expenseTxn)

            var appliedFee = 0.0
            if (explicitFee > 0.005) {
                appliedFee = explicitFee
                insertNetworkFeeLocked(
                    feeAmount = explicitFee,
                    channel = normalizedChannel,
                    contextLabel = expenseTxn.description,
                    date = cleanDate,
                    linkedTxnId = expenseTxn.id
                )
            }

            result = WalletWithdrawalResult(
                expenseTxn = expenseTxn,
                appliedFee = appliedFee,
                coveredFromSystemAmount = coveredAmt,
                coveredFromChannels = coveredChannels
            )
        }
        val saved = result ?: return null
        scheduleAutoBackup()
        return saved
    }

    /**
     * Direct Cash-Out ("Toa Pesa Direct / Cash"): converts digital/bank wallet funds
     * (e.g., M-Pesa, Tigo Pesa, Airtel Money, Halopesa, Benki) into physical Cash ("Taslimu").
     * Recorded as a paired WALLET_TRANSFER_SOURCE movement so the withdrawn principal is NOT
     * counted as an expense or purchase; only the automatic Wakala/ATM cash-out fee (if any)
     * is logged as a network/bank fee expense on the source channel.
     */
    suspend fun withdrawFromWallet(
        amount: Double,
        channel: String,
        description: String,
        party: String = "",
        category: String = "Kutoa Pesa Taslimu",
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null
    ): Pair<TransactionEntity, Double>? {
        val safeAmount = SystemStabilityEngine.safeMoney(amount)
        if (safeAmount <= 0.005) return null
        val normalizedChannel = FormatUtils.normalizePaymentMethod(channel)
        // Physical Cash ("Taslimu") is already Cash; cannot cash out Taslimu into Taslimu.
        if (FormatUtils.samePaymentMethod(normalizedChannel, "Taslimu")) return null

        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val outId = "txn_${UUID.randomUUID()}"
        val inId = "txn_${UUID.randomUUID()}"
        val ref = "CSH-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        val nowTs = FormatUtils.nowIsoTimestamp()
        var resolvedOutTxn: TransactionEntity? = null
        var appliedFee = 0.0

        db.withTransaction {
            val cleanNote = description.trim()
            val rawDesc = if (cleanNote.isNotBlank()) {
                "Kutoa Cash ($normalizedChannel → Taslimu) · $cleanNote"
            } else {
                "Kutoa Pesa Cash ($normalizedChannel → Taslimu)"
            }
            val finalDesc = rawDesc
            val cashCategory = "Kutoa Pesa Taslimu"
            val partyNote = party.trim().takeIf { it.isNotBlank() }?.let { " · Wakala/ATM: $it" }.orEmpty()

            val outTxn = TransactionEntity(
                id = outId,
                type = "expense",
                date = cleanDate,
                description = finalDesc,
                party = "Taslimu",
                category = cashCategory,
                amount = safeAmount,
                method = normalizedChannel,
                reference = ref,
                notes = "Kutoa pesa Cash (Taslimu) kutoka $normalizedChannel — si matumizi wala manunuzi.$partyNote",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = inId,
                createdAt = nowTs
            )
            val inTxn = TransactionEntity(
                id = inId,
                type = "income",
                date = cleanDate,
                description = finalDesc,
                party = normalizedChannel,
                category = cashCategory,
                amount = safeAmount,
                method = "Taslimu",
                reference = ref,
                notes = "Pesa Cash (Taslimu) imepokelewa baada ya kutoa kutoka $normalizedChannel.$partyNote",
                source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                linkedId = outId,
                createdAt = nowTs
            )
            txnDao.upsert(outTxn)
            txnDao.upsert(inTxn)
            resolvedOutTxn = outTxn

            val explicitFee = feeAmount?.let { SystemStabilityEngine.safeMoney(it) } ?: 0.0
            if (explicitFee > 0.005) {
                appliedFee = explicitFee
                insertNetworkFeeLocked(
                    feeAmount = explicitFee,
                    channel = normalizedChannel,
                    contextLabel = outTxn.description,
                    date = cleanDate,
                    linkedTxnId = outTxn.id
                )
            }
        }
        val saved = resolvedOutTxn ?: return null
        scheduleAutoBackup()
        return saved to appliedFee
    }

    suspend fun transferBetweenWallets(
        fromChannel: String,
        toChannel: String,
        amount: Double,
        note: String = "",
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null
    ): Pair<Boolean, Double> {
        val safeAmount = SystemStabilityEngine.safeMoney(amount)
        val cleanFrom = FormatUtils.normalizePaymentMethod(fromChannel)
        val cleanTo = FormatUtils.normalizePaymentMethod(toChannel)
        if (safeAmount <= 0.005 || cleanFrom.equals(cleanTo, ignoreCase = true)) return false to 0.0

        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val outId = "txn_${UUID.randomUUID()}"
        val inId = "txn_${UUID.randomUUID()}"
        val ref = "TRF-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        val nowTs = FormatUtils.nowIsoTimestamp()
        val cleanNote = note.trim()
        val desc = if (cleanNote.isNotBlank()) "$cleanFrom → $cleanTo · $cleanNote" else "Hamisha: $cleanFrom → $cleanTo"
        var appliedFee = 0.0

        db.withTransaction {
            txnDao.upsert(
                TransactionEntity(
                    id = outId,
                    type = "expense",
                    date = cleanDate,
                    description = desc,
                    party = cleanTo,
                    category = "Uhamisho wa Wallet",
                    amount = safeAmount,
                    method = cleanFrom,
                    reference = ref,
                    notes = cleanNote.ifBlank { "Uhamisho wa ndani kutoka $cleanFrom kwenda $cleanTo." },
                    source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                    linkedId = inId,
                    createdAt = nowTs
                )
            )
            txnDao.upsert(
                TransactionEntity(
                    id = inId,
                    type = "income",
                    date = cleanDate,
                    description = desc,
                    party = cleanFrom,
                    category = "Uhamisho wa Wallet",
                    amount = safeAmount,
                    method = cleanTo,
                    reference = ref,
                    notes = cleanNote.ifBlank { "Uhamisho wa ndani kutoka $cleanFrom kwenda $cleanTo." },
                    source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                    linkedId = outId,
                    createdAt = nowTs
                )
            )
            val explicitFee = feeAmount?.let { SystemStabilityEngine.safeMoney(it) } ?: 0.0
            if (explicitFee > 0.005) {
                appliedFee = explicitFee
                insertNetworkFeeLocked(
                    feeAmount = explicitFee,
                    channel = cleanFrom,
                    contextLabel = desc,
                    date = cleanDate,
                    linkedTxnId = outId
                )
            }
        }
        scheduleAutoBackup()
        return true to appliedFee
    }

    /**
     * Withdraws money out of a Wallet channel into the "Depends (Inasubiri Matumizi Binafsi)" reserve.
     * The chosen Wallet channel decreases immediately; personal expenses later deduct from Depends
     * instead of touching the Wallet again.
     */
    suspend fun withdrawFromWalletToDepends(
        amount: Double,
        fromChannel: String,
        note: String = "",
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null
    ): Pair<Boolean, Double> {
        val safeAmount = SystemStabilityEngine.safeMoney(amount)
        val cleanFrom = FormatUtils.normalizePaymentMethod(fromChannel)
        if (safeAmount <= 0.005 || AutoAccountingEngine.isDependsMethod(cleanFrom)) return false to 0.0

        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val outId = "txn_${UUID.randomUUID()}"
        val inId = "txn_${UUID.randomUUID()}"
        val ref = "DEP-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        val nowTs = FormatUtils.nowIsoTimestamp()
        val cleanNote = note.trim()
        val descOut = if (cleanNote.isNotBlank()) "Depends: $cleanNote ($cleanFrom)" else "Wallet → Depends ($cleanFrom)"
        val descIn = if (cleanNote.isNotBlank()) "Depends: $cleanNote" else "Depends · Inasubiri Matumizi Binafsi"
        var appliedFee = 0.0

        db.withTransaction {
            txnDao.upsert(
                TransactionEntity(
                    id = outId,
                    type = "expense",
                    date = cleanDate,
                    description = descOut,
                    party = AutoAccountingEngine.DEPENDS_CHANNEL,
                    category = "Depends (Matumizi Binafsi)",
                    amount = safeAmount,
                    method = cleanFrom,
                    reference = ref,
                    notes = cleanNote.ifBlank { "Imetolewa kwenye Wallet ($cleanFrom) kuwekwa Depends kwa matumizi binafsi." },
                    source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                    linkedId = inId,
                    createdAt = nowTs
                )
            )
            txnDao.upsert(
                TransactionEntity(
                    id = inId,
                    type = "income",
                    date = cleanDate,
                    description = descIn,
                    party = cleanFrom,
                    category = "Depends (Matumizi Binafsi)",
                    amount = safeAmount,
                    method = AutoAccountingEngine.DEPENDS_CHANNEL,
                    reference = ref,
                    notes = cleanNote.ifBlank { "Pesa inasubiri matumizi binafsi kutoka Wallet ($cleanFrom)." },
                    source = AutoAccountingEngine.WALLET_TRANSFER_SOURCE,
                    linkedId = outId,
                    createdAt = nowTs
                )
            )
            val explicitFee = feeAmount?.let { SystemStabilityEngine.safeMoney(it) } ?: 0.0
            if (explicitFee > 0.005) {
                appliedFee = explicitFee
                insertNetworkFeeLocked(
                    feeAmount = explicitFee,
                    channel = cleanFrom,
                    contextLabel = descOut,
                    date = cleanDate,
                    linkedTxnId = outId
                )
            }
        }
        scheduleAutoBackup()
        return true to appliedFee
    }

    /**
     * Records a personal expense directly from the Depends reserve without touching Wallet channels.
     */
    suspend fun spendFromDepends(
        amount: Double,
        description: String,
        category: String = "Matumizi mengine",
        party: String = "",
        date: String = FormatUtils.todayIso()
    ): TransactionEntity? {
        val safeAmount = SystemStabilityEngine.safeMoney(amount)
        if (safeAmount <= 0.005) return null
        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        var savedTxn: TransactionEntity? = null
        db.withTransaction {
            val rawDesc = description.trim().ifBlank { "Matumizi Binafsi (Depends)" }
            val finalDesc = rawDesc
            val allCategories = UniqueIdentityGuard.deduplicateCategories(categoryDao.getAll())
            val rawCat = category.trim()
            val matchedOrRawCat = if (rawCat.isBlank() || rawCat.equals("Matumizi mengine", ignoreCase = true)) {
                CategoryAnalyticsEngine.autoMatchCategoryForText(
                    inputText = "$finalDesc ${party.trim()}".trim(),
                    categories = allCategories,
                    preferredType = "expense"
                )?.category?.name ?: "Matumizi mengine"
            } else {
                rawCat
            }
            val finalCat = UniqueIdentityGuard.findCanonicalCategoryFor(
                rawCategoryName = matchedOrRawCat,
                canonicalCategories = allCategories,
                preferredType = "expense"
            )?.name ?: UniqueIdentityGuard.stripTrailingCloneNumber(matchedOrRawCat).ifBlank { matchedOrRawCat }
            val txn = TransactionEntity(
                id = "txn_${UUID.randomUUID()}",
                type = "expense",
                date = cleanDate,
                description = finalDesc,
                party = party.trim(),
                category = finalCat,
                amount = safeAmount,
                method = AutoAccountingEngine.DEPENDS_CHANNEL,
                reference = "DEP-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}",
                notes = "Matumizi binafsi — yamekatwa kwenye Depends (siyo Wallet).",
                source = AutoAccountingEngine.DEPENDS_SOURCE,
                createdAt = FormatUtils.nowIsoTimestamp()
            )
            txnDao.upsert(txn)
            savedTxn = txn
        }
        scheduleAutoBackup()
        return savedTxn
    }

    /**
     * Returns unused cash from Depends back into a chosen Wallet channel.
     */
    suspend fun returnDependsToWallet(
        amount: Double,
        toChannel: String,
        note: String = "",
        date: String = FormatUtils.todayIso()
    ): Boolean {
        val cleanTo = FormatUtils.normalizePaymentMethod(toChannel)
        if (AutoAccountingEngine.isDependsMethod(cleanTo)) return false
        return transferBetweenWallets(
            fromChannel = AutoAccountingEngine.DEPENDS_CHANNEL,
            toChannel = cleanTo,
            amount = amount,
            note = note.trim().ifBlank { "Rudisha Depends → $cleanTo" },
            date = date,
            feeAmount = 0.0
        ).first
    }

    /**
     * Withdraws money from a Wallet channel specifically for a Household Bill (Bili ya Nyumbani),
     * automatically syncing both the Household Bills module and the Wallet/Ledger transaction
     * along with its automatic Tanzania network/bank fee.
     */
    suspend fun withdrawFromWalletForHouseholdBill(
        amount: Double,
        channel: String,
        description: String,
        payee: String = "",
        existingBillId: String? = null,
        date: String = FormatUtils.todayIso(),
        feeAmount: Double? = null
    ): Pair<BillEntity, Double>? {
        val safeAmount = SystemStabilityEngine.safeMoney(amount)
        val normalizedChannel = FormatUtils.normalizePaymentMethod(channel)
        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        var appliedFee = 0.0
        val savedBill = db.withTransaction {
            val resultBill = if (!existingBillId.isNullOrBlank()) {
                val existing = billDao.getById(existingBillId)
                if (existing != null) {
                    val effectiveAmount = if (safeAmount > 0.005) safeAmount else SystemStabilityEngine.safeMoney(existing.amount)
                    val updated = existing.copy(
                        name = description.trim().ifBlank { existing.name },
                        payee = payee.trim().ifBlank { existing.payee },
                        category = existing.category.ifBlank { AutoAccountingEngine.HOUSEHOLD_CATEGORY },
                        billScope = AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD,
                        amount = effectiveAmount,
                        paid = true,
                        paidDate = cleanDate,
                        method = normalizedChannel
                    )
                    saveBillLocked(updated, explicitFeeOverride = feeAmount)
                } else null
            } else {
                if (safeAmount <= 0.005) {
                    null
                } else {
                    saveBillLocked(
                        BillEntity(
                            id = "",
                            name = description.trim().ifBlank { "Bili ya Nyumbani" },
                            category = AutoAccountingEngine.HOUSEHOLD_CATEGORY,
                            payee = payee.trim(),
                            amount = safeAmount,
                            dueDate = cleanDate,
                            paid = true,
                            paidDate = cleanDate,
                            method = normalizedChannel,
                            recurring = false,
                            notes = "Imelipwa moja kwa moja kutoka Wallet ($normalizedChannel).",
                            billScope = AutoAccountingEngine.BILL_SCOPE_HOUSEHOLD,
                            createdAt = FormatUtils.nowIsoTimestamp()
                        ),
                        explicitFeeOverride = feeAmount
                    )
                }
            }
            if (resultBill != null) {
                appliedFee = txnDao.getById("txn_fee_bill_${resultBill.id}")?.amount ?: 0.0
            }
            resultBill
        } ?: return null
        scheduleAutoBackup()
        return savedBill to appliedFee
    }

    data class WalletBalanceReconciliationResult(
        val channel: String,
        val previousBalance: Double,
        val actualBalance: Double,
        val delta: Double,
        val adjustmentTxn: TransactionEntity?
    )

    /**
     * Calibrates a specific Wallet account (e.g., M-Pesa, Tigo Pesa, Airtel Money, Benki, Taslimu)
     * to the exact real balance currently held in that account while preserving all historical
     * pass-through inflows and outflows.
     */
    suspend fun reconcileWalletChannelBalance(
        channel: String,
        actualBalance: Double,
        note: String = "",
        date: String = FormatUtils.todayIso()
    ): WalletBalanceReconciliationResult {
        val normalizedChannel = FormatUtils.normalizePaymentMethod(channel)
        val safeActual = FinancialMathEngine.safeMoney(actualBalance)
        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val cleanNote = note.trim()

        val result = db.withTransaction {
            val allTxns = txnDao.getAll()
            val targetMonthKey = FormatUtils.monthKey(cleanDate)
            val monthTxns = allTxns.filter { FormatUtils.monthKey(it.date) == targetMonthKey }
            val snapshot = tz.mengidata.app.data.accounting.WalletEngine.computeSnapshot(monthTxns, emptyList())
            val currentBal = snapshot.channels
                .firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, normalizedChannel) }
                ?.balance ?: 0.0

            val deltaDec = java.math.BigDecimal.valueOf(safeActual)
                .subtract(java.math.BigDecimal.valueOf(currentBal))
            val delta = FinancialMathEngine.roundMoney(deltaDec)

            if (kotlin.math.abs(delta) <= 0.005) {
                return@withTransaction WalletBalanceReconciliationResult(
                    channel = normalizedChannel,
                    previousBalance = currentBal,
                    actualBalance = safeActual,
                    delta = 0.0,
                    adjustmentTxn = null
                )
            }

            val isDecrease = delta < 0.0
            val adjustAmount = FinancialMathEngine.safeMoney(kotlin.math.abs(delta))
            val defaultDesc = if (isDecrease) {
                "Salio Halisi ($normalizedChannel) · Pesa zilizotolewa awali"
            } else {
                "Salio Halisi ($normalizedChannel) · Salio lililopo"
            }
            val adjustmentTxn = TransactionEntity(
                id = "txn_bal_${UUID.randomUUID()}",
                type = if (isDecrease) "expense" else "income",
                date = cleanDate,
                description = cleanNote.ifBlank { defaultDesc },
                party = normalizedChannel,
                category = "Marekebisho ya Salio",
                amount = adjustAmount,
                method = normalizedChannel,
                reference = "BAL-SYNC",
                notes = "Salio halisi la $normalizedChannel limewekwa kuwa ${FormatUtils.formatMoney(safeActual, "TZS")} (awali ${FormatUtils.formatMoney(currentBal, "TZS")}). Historia ya pesa zilizopita imehifadhiwa.",
                source = AutoAccountingEngine.WALLET_SOURCE,
                linkedId = null,
                createdAt = FormatUtils.nowIsoTimestamp()
            )
            txnDao.upsert(adjustmentTxn)

            WalletBalanceReconciliationResult(
                channel = normalizedChannel,
                previousBalance = currentBal,
                actualBalance = safeActual,
                delta = delta,
                adjustmentTxn = adjustmentTxn
            )
        }
        if (result.adjustmentTxn != null) {
            scheduleAutoBackup()
        }
        return result
    }

    data class SmsAlertSyncResult(
        val channel: String,
        val recordedInflow: Double = 0.0,
        val recordedOutflow: Double = 0.0,
        val recordedFee: Double = 0.0,
        val balanceDeltaAdjustment: Double = 0.0,
        val resultingBalance: Double = 0.0,
        val deduplicated: Boolean = false
    )

    /**
     * Records recognized SMS transaction components (inflow, outflow, and fee) cleanly into their
     * proper Ledger & Wallet buckets, then reconciles ONLY any remaining balance gap when an
     * explicit balance was provided in the SMS. Uses deterministic reference deduplication so
     * re-scanning the same SMS never double-records transactions.
     */
    suspend fun applyDetectedSmsAlertToWallet(
        channel: String,
        displayName: String,
        balance: Double,
        hasExplicitBalance: Boolean,
        inflowAmount: Double,
        outflowAmount: Double,
        feeAmount: Double,
        counterparty: String,
        reference: String,
        snippet: String,
        date: String = FormatUtils.todayIso(),
        reconcileExactBalance: Boolean = true,
        targetChannelTotalBalance: Double? = null
    ): SmsAlertSyncResult {
        val normalizedChannel = FormatUtils.normalizePaymentMethod(channel)
        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val safeIn = FinancialMathEngine.safeMoney(inflowAmount)
        val safeOut = FinancialMathEngine.safeMoney(outflowAmount)
        val safeFee = FinancialMathEngine.safeMoney(feeAmount)
        val rawRef = reference.trim().uppercase(Locale.ROOT)
        val dedupRef = if (rawRef.isNotBlank()) {
            "SMS-$rawRef"
        } else {
            val digestInput = "$normalizedChannel|$displayName|$balance|$safeIn|$safeOut|$safeFee|$snippet"
            val hashBytes = MessageDigest.getInstance("SHA-256").digest(digestInput.toByteArray(Charsets.UTF_8))
            val hex = hashBytes.take(5).joinToString("") { "%02X".format(it) }
            "SMS-$hex"
        }

        val syncResult = db.withTransaction {
            val existingTxns = txnDao.getAll()
            val feeRef = if (safeIn <= 0.005 && safeOut <= 0.005) {
                dedupRef
            } else {
                "FEE-${dedupRef.removePrefix("SMS-")}"
            }
            val mainAlreadyImported = existingTxns.any { t ->
                val refUpper = t.reference.trim().uppercase(Locale.ROOT)
                !AutoAccountingEngine.isNetworkFeeTransaction(t) &&
                    (refUpper == dedupRef || (rawRef.isNotBlank() && refUpper == rawRef) || refUpper == "OUT-${dedupRef.removePrefix("SMS-")}")
            }
            val feeAlreadyImported = existingTxns.any { t ->
                val refUpper = t.reference.trim().uppercase(Locale.ROOT)
                refUpper == feeRef || (AutoAccountingEngine.isNetworkFeeTransaction(t) && (refUpper == dedupRef || (rawRef.isNotBlank() && refUpper == rawRef)))
            }

            var recordedIn = 0.0
            var recordedOut = 0.0
            var recordedFeeVal = 0.0

            val shouldRecordMovement = (!mainAlreadyImported && (safeIn > 0.005 || safeOut > 0.005)) ||
                (!feeAlreadyImported && safeFee > 0.005)

            if (shouldRecordMovement) {
                val allCategories = UniqueIdentityGuard.deduplicateCategories(categoryDao.getAll())
                val cleanParty = counterparty.trim().ifBlank { displayName.trim() }
                val nowTs = FormatUtils.nowIsoTimestamp()
                var mainTxnId: String? = existingTxns.firstOrNull { t ->
                    val refUpper = t.reference.trim().uppercase(Locale.ROOT)
                    !AutoAccountingEngine.isNetworkFeeTransaction(t) &&
                        (refUpper == dedupRef || (rawRef.isNotBlank() && refUpper == rawRef))
                }?.id

                if (!mainAlreadyImported && safeIn > 0.005) {
                    val matchedInCat = CategoryAnalyticsEngine.autoMatchCategoryForText(
                        inputText = "$snippet $cleanParty".trim(),
                        categories = allCategories,
                        preferredType = "income"
                    )?.category?.name ?: "Mapato mengine"
                    val inTxn = TransactionEntity(
                        id = "txn_${UUID.randomUUID()}",
                        type = "income",
                        date = cleanDate,
                        description = if (counterparty.isNotBlank()) {
                            "SMS ($displayName) · $counterparty"
                        } else {
                            "SMS ($displayName) · Pesa imeingia"
                        },
                        party = cleanParty,
                        category = matchedInCat,
                        amount = safeIn,
                        method = normalizedChannel,
                        reference = dedupRef,
                        notes = snippet.ifBlank { "Imeingia via SMS ($displayName)." },
                        source = AutoAccountingEngine.WALLET_SOURCE,
                        createdAt = nowTs
                    )
                    txnDao.upsert(inTxn)
                    mainTxnId = inTxn.id
                    recordedIn = safeIn
                }

                if (!mainAlreadyImported && safeOut > 0.005) {
                    val matchedOutCat = CategoryAnalyticsEngine.autoMatchCategoryForText(
                        inputText = "$snippet $cleanParty".trim(),
                        categories = allCategories,
                        preferredType = "expense"
                    )?.category?.name ?: "Matumizi mengine"
                    val outRef = if (safeIn > 0.005) "OUT-${dedupRef.removePrefix("SMS-")}" else dedupRef
                    val outTxn = TransactionEntity(
                        id = "txn_${UUID.randomUUID()}",
                        type = "expense",
                        date = cleanDate,
                        description = if (counterparty.isNotBlank()) {
                            "SMS ($displayName) · $counterparty"
                        } else {
                            "SMS ($displayName) · Matumizi"
                        },
                        party = cleanParty,
                        category = matchedOutCat,
                        amount = safeOut,
                        method = normalizedChannel,
                        reference = outRef,
                        notes = snippet.ifBlank { "Imetumiwa via SMS ($displayName)." },
                        source = AutoAccountingEngine.WALLET_SOURCE,
                        createdAt = nowTs
                    )
                    txnDao.upsert(outTxn)
                    if (mainTxnId == null) mainTxnId = outTxn.id
                    recordedOut = safeOut
                }

                if (!feeAlreadyImported && safeFee > 0.005) {
                    val feeSaved = insertNetworkFeeLocked(
                        feeAmount = safeFee,
                        channel = normalizedChannel,
                        contextLabel = if (counterparty.isNotBlank()) "SMS ($displayName) · $counterparty" else "SMS ($displayName)",
                        date = cleanDate,
                        linkedTxnId = mainTxnId,
                        noteOverride = "Makato ya SMS ($displayName): $snippet",
                        referenceOverride = feeRef
                    )
                    if (feeSaved != null) {
                        recordedFeeVal = safeFee
                    }
                }
            }

            var balDelta = 0.0
            var finalChannelBal = 0.0
            if (reconcileExactBalance && hasExplicitBalance) {
                val updatedAll = txnDao.getAll()
                val targetMonthKey = FormatUtils.monthKey(cleanDate)
                val monthTxns = updatedAll.filter { FormatUtils.monthKey(it.date) == targetMonthKey }
                val snapshot = WalletEngine.computeSnapshot(monthTxns, emptyList())
                val currentBal = snapshot.channels
                    .firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, normalizedChannel) }
                    ?.balance ?: 0.0
                val targetBal = FinancialMathEngine.safeMoney(targetChannelTotalBalance ?: balance)
                val deltaDec = java.math.BigDecimal.valueOf(targetBal)
                    .subtract(java.math.BigDecimal.valueOf(currentBal))
                balDelta = FinancialMathEngine.roundMoney(deltaDec)
                if (kotlin.math.abs(balDelta) > 0.005) {
                    val isDecrease = balDelta < 0.0
                    val adjustAmount = FinancialMathEngine.safeMoney(kotlin.math.abs(balDelta))
                    val adjustDesc = if (isDecrease) {
                        "Salio Halisi ($normalizedChannel) · Pesa zilizotolewa awali"
                    } else {
                        "Salio Halisi ($normalizedChannel) · Salio la awali"
                    }
                    txnDao.upsert(
                        TransactionEntity(
                            id = "txn_bal_${UUID.randomUUID()}",
                            type = if (isDecrease) "expense" else "income",
                            date = cleanDate,
                            description = adjustDesc,
                            party = normalizedChannel,
                            category = "Marekebisho ya Salio",
                            amount = adjustAmount,
                            method = normalizedChannel,
                            reference = "BAL-SYNC",
                            notes = "Salio halisi la $normalizedChannel limewekwa kuwa ${FormatUtils.formatMoney(targetBal, "TZS")} (awali ${FormatUtils.formatMoney(currentBal, "TZS")}).",
                            source = AutoAccountingEngine.WALLET_SOURCE,
                            linkedId = null,
                            createdAt = FormatUtils.nowIsoTimestamp()
                        )
                    )
                }
                finalChannelBal = targetBal
            } else {
                val updatedAll = txnDao.getAll()
                val targetMonthKey = FormatUtils.monthKey(cleanDate)
                val monthTxns = updatedAll.filter { FormatUtils.monthKey(it.date) == targetMonthKey }
                finalChannelBal = WalletEngine.computeSnapshot(monthTxns, emptyList())
                    .channels.firstOrNull { FormatUtils.samePaymentMethod(it.channelKey, normalizedChannel) }
                    ?.balance ?: 0.0
            }

            val allImportedAlready = ((safeIn > 0.005 || safeOut > 0.005) || safeFee > 0.005) &&
                ((safeIn <= 0.005 && safeOut <= 0.005) || mainAlreadyImported) &&
                (safeFee <= 0.005 || feeAlreadyImported)

            SmsAlertSyncResult(
                channel = normalizedChannel,
                recordedInflow = recordedIn,
                recordedOutflow = recordedOut,
                recordedFee = recordedFeeVal,
                balanceDeltaAdjustment = balDelta,
                resultingBalance = finalChannelBal,
                deduplicated = allImportedAlready
            )
        }

        if (syncResult.recordedInflow > 0.005 ||
            syncResult.recordedOutflow > 0.005 ||
            syncResult.recordedFee > 0.005 ||
            kotlin.math.abs(syncResult.balanceDeltaAdjustment) > 0.005
        ) {
            scheduleAutoBackup()
        }
        return syncResult
    }

    // --- Invoices (with atomic linked-transaction sync) ---

    suspend fun nextInvoiceNumber(): String {
        val settings = settingsDao.getSettings() ?: BusinessSettingsEntity()
        val rawPrefix = settings.invoicePrefix.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
        val prefix = rawPrefix.ifEmpty { "MD" }
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val start = "$prefix-$year-"
        val existing = invoiceDao.getNumbersWithPrefix("$start%")
        val maxNum = existing.mapNotNull { number ->
            number.removePrefix(start).toIntOrNull()
        }.maxOrNull() ?: 0
        return "$start${String.format(Locale.US, "%03d", maxNum + 1)}"
    }

    suspend fun saveInvoice(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>
    ): InvoiceEntity {
        val result = db.withTransaction {
            saveInvoiceLocked(invoice, items)
        }
        scheduleAutoBackup()
        return result
    }

    private suspend fun saveInvoiceLocked(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>
    ): InvoiceEntity {
        val id = invoice.id.ifBlank { "inv_${UUID.randomUUID()}" }
        val rawNumber = invoice.number.trim().ifBlank { nextInvoiceNumber() }
        val invNumCheck = UniqueIdentityGuard.checkInvoiceNumberAvailability(
            candidateNumber = rawNumber,
            existingInvoices = invoiceDao.getAllWithItems(),
            editingInvoiceId = invoice.id.takeIf { it.isNotBlank() }
        )
        val number = if (invNumCheck.isAvailable) rawNumber else invNumCheck.autoResolvedName
        val nowTs = FormatUtils.nowIsoTimestamp()
        val safeIssueDate = SystemStabilityEngine.sanitizeIsoDate(invoice.issueDate)
        val safeDueDate = SystemStabilityEngine.sanitizeOptionalIsoDate(invoice.dueDate)
        val cleanDiscount = FinancialMathEngine.safeMoney(invoice.discount)
        val cleanVat = FinancialMathEngine.safePercent(invoice.vatRate)
        val rawAmountPaid = FinancialMathEngine.safeMoney(invoice.amountPaid)

        val normalizedItems = items.mapIndexed { index, item ->
            item.copy(
                id = 0,
                invoiceId = id,
                description = item.description.trim(),
                qty = FinancialMathEngine.safeQuantity(item.qty),
                price = FinancialMathEngine.safeMoney(item.price),
                position = index,
                itemType = tz.mengidata.app.data.accounting.InvoiceLabourEngine.normalizeStoredType(item.itemType)
            )
        }
        val clampedAmountPaid = if (normalizedItems.isNotEmpty()) {
            val breakdown = FinancialMathEngine.computeInvoiceBreakdown(
                lineItems = normalizedItems.map { it.qty to it.price },
                discount = cleanDiscount,
                vatRate = cleanVat,
                amountPaid = rawAmountPaid
            )
            rawAmountPaid.coerceAtMost(breakdown.total)
        } else {
            rawAmountPaid
        }

        val base = invoice.copy(
            id = id,
            number = number,
            customerName = invoice.customerName.trim(),
            customerPhone = invoice.customerPhone.trim(),
            customerEmail = invoice.customerEmail.trim(),
            customerAddress = invoice.customerAddress.trim(),
            issueDate = safeIssueDate,
            dueDate = safeDueDate,
            discount = cleanDiscount,
            vatRate = cleanVat,
            amountPaid = clampedAmountPaid,
            paidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(invoice.paidDate),
            createdAt = if (invoice.id.isBlank()) nowTs else invoice.createdAt.ifBlank { nowTs },
            updatedAt = nowTs
        )

        val linkedTxnId = syncInvoiceTransactionLocked(base, normalizedItems)
        val finalInvoice = base.copy(linkedTxnId = linkedTxnId)

        invoiceDao.upsertInvoice(finalInvoice)
        invoiceDao.deleteItemsForInvoice(id)
        if (normalizedItems.isNotEmpty()) {
            invoiceDao.insertItems(normalizedItems)
        }
        return finalInvoice
    }

    suspend fun markInvoicePaid(
        invoiceId: String,
        walletChannel: String? = null
    ): InvoiceWithItems? {
        val result = db.withTransaction {
            val current = invoiceDao.getByIdWithItems(invoiceId) ?: return@withTransaction null
            val updated = current.invoice.copy(
                state = "issued",
                amountPaid = current.total,
                paidDate = FormatUtils.todayIso(),
                updatedAt = FormatUtils.nowIsoTimestamp()
            )
            val linkedId = syncInvoiceTransactionLocked(
                invoice = updated,
                items = current.orderedItems,
                walletChannelOverride = walletChannel
            )
            invoiceDao.upsertInvoice(updated.copy(linkedTxnId = linkedId))
            current
        }
        scheduleAutoBackup()
        return result
    }

    suspend fun markInvoiceUnpaid(invoiceId: String) {
        db.withTransaction {
            val current = invoiceDao.getByIdWithItems(invoiceId) ?: return@withTransaction
            val updated = current.invoice.copy(
                state = "issued",
                amountPaid = 0.0,
                paidDate = "",
                updatedAt = FormatUtils.todayIso()
            )
            val linkedId = syncInvoiceTransactionLocked(updated, current.orderedItems)
            invoiceDao.upsertInvoice(updated.copy(linkedTxnId = linkedId))
        }
        scheduleAutoBackup()
    }

    suspend fun recordInvoicePayment(
        invoiceId: String,
        addedAmount: Double,
        walletChannel: String? = null
    ): InvoiceWithItems? {
        val safeAdded = FinancialMathEngine.safeMoney(addedAmount)
        if (safeAdded <= 0.0) return null
        val result = db.withTransaction {
            val current = invoiceDao.getByIdWithItems(invoiceId) ?: return@withTransaction null
            val newPaid = FinancialMathEngine.addMoney(current.invoice.amountPaid, safeAdded)
                .coerceAtMost(FinancialMathEngine.safeMoney(current.total))
            val updated = current.invoice.copy(
                state = "issued",
                amountPaid = newPaid,
                paidDate = FormatUtils.todayIso(),
                updatedAt = FormatUtils.todayIso()
            )
            val linkedId = syncInvoiceTransactionLocked(
                invoice = updated,
                items = current.orderedItems,
                walletChannelOverride = walletChannel
            )
            invoiceDao.upsertInvoice(updated.copy(linkedTxnId = linkedId))
            current
        }
        scheduleAutoBackup()
        return result
    }

    suspend fun duplicateInvoice(invoiceId: String): InvoiceEntity? {
        val result = db.withTransaction {
            val current = invoiceDao.getByIdWithItems(invoiceId) ?: return@withTransaction null
            val today = FormatUtils.todayIso()
            val newId = "inv_${UUID.randomUUID()}"
            val nextNum = nextInvoiceNumber()
            val copyInvoice = current.invoice.copy(
                id = newId,
                number = nextNum,
                issueDate = today,
                dueDate = if (current.invoice.dueDate.isBlank()) "" else today,
                amountPaid = 0.0,
                state = "draft",
                paidDate = "",
                linkedTxnId = null,
                createdAt = FormatUtils.nowIsoTimestamp(),
                updatedAt = FormatUtils.nowIsoTimestamp()
            )
            invoiceDao.upsertInvoice(copyInvoice)
            val copiedItems = current.orderedItems.mapIndexed { idx, item ->
                item.copy(id = 0, invoiceId = newId, position = idx)
            }
            if (copiedItems.isNotEmpty()) {
                invoiceDao.insertItems(copiedItems)
            }
            copyInvoice
        }
        scheduleAutoBackup()
        return result
    }

    suspend fun deleteInvoice(invoiceId: String) {
        db.withTransaction {
            val current = invoiceDao.getByIdWithItems(invoiceId) ?: return@withTransaction
            archiveInvoiceLocked(current)
            current.invoice.linkedTxnId?.let { txnDao.deleteById(it) }
            invoiceDao.deleteItemsForInvoice(invoiceId)
            invoiceDao.deleteInvoiceById(invoiceId)
        }
        scheduleAutoBackup()
    }

    private suspend fun syncInvoiceTransactionLocked(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity> = emptyList(),
        walletChannelOverride: String? = null
    ): String? {
        val split = InvoiceWithItems(invoice = invoice, items = items).labourSplit
        val ledgerIncomeAmount = if (items.isNotEmpty()) {
            split.recognizedIncomeAmountPaid
        } else {
            FinancialMathEngine.safeMoney(invoice.amountPaid)
        }
        val shouldRecord = invoice.state == "issued" && ledgerIncomeAmount > 0.005
        if (!shouldRecord) {
            invoice.linkedTxnId?.let { txnDao.deleteById(it) }
            return null
        }
        val txnId = invoice.linkedTxnId?.takeIf { it.isNotBlank() } ?: "txn_${UUID.randomUUID()}"
        val existingMethod = invoice.linkedTxnId
            ?.takeIf { it.isNotBlank() }
            ?.let { txnDao.getById(it)?.method?.takeIf { m -> m.isNotBlank() } }
        val targetWalletChannel = FormatUtils.normalizePaymentMethod(
            walletChannelOverride?.takeIf { it.isNotBlank() }
                ?: existingMethod
                ?: "M-Pesa"
        )
        val txnDate = invoice.paidDate.ifBlank { invoice.issueDate.ifBlank { FormatUtils.todayIso() } }
        val hasLabour = split.hasLabourItems
        val isMixed = split.hasBothMaterialAndLabour
        val txnDesc = if (hasLabour) {
            "Labour Charge · Ankara ${invoice.number}"
        } else {
            "Malipo ya ankara ${invoice.number}"
        }
        val txnNotes = when {
            isMixed -> {
                val labourList = split.labourItemNames.take(3).joinToString(", ")
                "Labour Charge → Wallet ($targetWalletChannel): ${FormatUtils.formatMoney(ledgerIncomeAmount, "TZS")} ($labourList) · Vifaa vya mteja (Havijaingizwa Wallet): ${FormatUtils.formatMoney(split.materialPortionOfPaid, "TZS")} · Jumla iliyolipwa: ${FormatUtils.formatMoney(invoice.amountPaid, "TZS")}"
            }
            hasLabour -> {
                val labourList = split.labourItemNames.take(3).joinToString(", ")
                "Labour Charge → Wallet ($targetWalletChannel): ${FormatUtils.formatMoney(ledgerIncomeAmount, "TZS")} ($labourList) · Ankara imehifadhiwa kama nyaraka ya kumbukumbu."
            }
            else -> {
                "Malipo ya ankara → Wallet ($targetWalletChannel). Ankara imehifadhiwa kama nyaraka ya kumbukumbu."
            }
        }
        txnDao.upsert(
            TransactionEntity(
                id = txnId,
                type = "income",
                date = txnDate,
                description = txnDesc,
                party = invoice.customerName,
                category = "Malipo ya ankara",
                amount = ledgerIncomeAmount,
                method = targetWalletChannel,
                reference = invoice.number,
                notes = txnNotes,
                source = "invoice",
                linkedId = invoice.id,
                createdAt = FormatUtils.nowIsoTimestamp()
            )
        )
        return txnId
    }

    // --- Bills (with atomic linked-transaction sync) ---

    suspend fun saveBill(bill: BillEntity, explicitFeeOverride: Double? = null): BillEntity {
        val result = db.withTransaction {
            saveBillLocked(bill, explicitFeeOverride = explicitFeeOverride)
        }
        scheduleAutoBackup()
        return result
    }

    private suspend fun saveBillLocked(
        bill: BillEntity,
        explicitFeeOverride: Double? = null
    ): BillEntity {
        val cleanRawName = bill.name.trim().removePrefix("@").trim()
        val allCategories = UniqueIdentityGuard.deduplicateCategories(categoryDao.getAll())
        // Keep the user's exact clean bill name (never auto-append 2, 3, 4, 5)
        val uniqueBillName = cleanRawName
        val normalizedScope = AutoAccountingEngine.normalizeBillScope(bill.billScope)
        val isExplicitPersonal = normalizedScope == AutoAccountingEngine.BILL_SCOPE_PERSONAL
        val matchableCategories = if (isExplicitPersonal) {
            allCategories.filterNot {
                it.name.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                    it.name.equals("Bili ya Nyumbani", ignoreCase = true)
            }
        } else {
            allCategories
        }
        val rawAutoCat = if (bill.category.isBlank() || bill.category.equals("Mengineyo", ignoreCase = true) || bill.category.equals("Matumizi mengine", ignoreCase = true)) {
            CategoryAnalyticsEngine.autoMatchCategoryForText(
                inputText = "$uniqueBillName ${bill.payee}".trim(),
                categories = matchableCategories,
                preferredType = "expense"
            )?.category?.name ?: bill.category.ifBlank { "Matumizi mengine" }
        } else {
            bill.category
        }
        val resolvedCanonicalCat = UniqueIdentityGuard.findCanonicalCategoryFor(
            rawCategoryName = rawAutoCat,
            canonicalCategories = matchableCategories,
            preferredType = "expense"
        )?.name ?: UniqueIdentityGuard.stripTrailingCloneNumber(rawAutoCat).ifBlank { rawAutoCat }
        val autoCategory = if (
            isExplicitPersonal && (
                resolvedCanonicalCat.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                    resolvedCanonicalCat.equals("Bili ya Nyumbani", ignoreCase = true)
                )
        ) {
            FormatUtils.personalBillCategories.first()
        } else {
            resolvedCanonicalCat
        }
        val isNew = bill.id.isBlank()
        val id = if (isNew) "bill_${UUID.randomUUID()}" else bill.id
        val base = bill.copy(
            id = id,
            name = uniqueBillName,
            category = autoCategory,
            payee = bill.payee.trim(),
            amount = SystemStabilityEngine.safeMoney(bill.amount),
            dueDate = SystemStabilityEngine.sanitizeIsoDate(bill.dueDate),
            paidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(bill.paidDate),
            method = FormatUtils.normalizePaymentMethod(bill.method.ifBlank { "Benki" }),
            createdAt = if (isNew) FormatUtils.nowIsoTimestamp() else bill.createdAt.ifBlank { FormatUtils.nowIsoTimestamp() },
            billScope = normalizedScope
        )
        val linkedId = syncBillTransactionLocked(base, explicitFeeOverride = explicitFeeOverride)
        val finalBill = base.copy(linkedTxnId = linkedId)
        billDao.upsert(finalBill)
        return finalBill
    }

    /**
     * Atomically and idempotently marks a batch of unpaid bills as paid inside a single
     * SQLite transaction (never accidentally toggles an already-paid bill back to unpaid).
     */
    suspend fun payBillsBatch(billIds: List<String>): Int {
        if (billIds.isEmpty()) return 0
        val paidCount = db.withTransaction {
            var count = 0
            val today = FormatUtils.todayIso()
            billIds.distinct().forEach { billId ->
                val existing = billDao.getById(billId) ?: return@forEach
                if (!existing.paid) {
                    val updated = existing.copy(
                        paid = true,
                        paidDate = today,
                        amount = SystemStabilityEngine.safeMoney(existing.amount)
                    )
                    val linkedId = syncBillTransactionLocked(updated)
                    billDao.upsert(updated.copy(linkedTxnId = linkedId))
                    count++
                }
            }
            count
        }
        if (paidCount > 0) {
            scheduleAutoBackup()
        }
        return paidCount
    }

    suspend fun toggleBillPaid(billId: String): BillEntity? {
        val result = db.withTransaction {
            val existing = billDao.getById(billId) ?: return@withTransaction null
            val newPaid = !existing.paid
            val updated = existing.copy(
                paid = newPaid,
                paidDate = if (newPaid) FormatUtils.todayIso() else "",
                amount = SystemStabilityEngine.safeMoney(existing.amount)
            )
            val linkedId = syncBillTransactionLocked(updated)
            billDao.upsert(updated.copy(linkedTxnId = linkedId))
            existing
        }
        scheduleAutoBackup()
        return result
    }

    suspend fun scheduleNextRecurringBill(billId: String): BillEntity? {
        val result = db.withTransaction {
            val existing = billDao.getById(billId) ?: return@withTransaction null
            val nextDue = FormatUtils.addMonthsIso(existing.dueDate.ifBlank { FormatUtils.todayIso() }, 1)
            val baseRootName = existing.name.replace(Regex("\\s*\\(\\d{4}-\\d{2}(-\\d{2})?\\)$"), "").trim()
            val uniqueNextName = "$baseRootName (${nextDue.take(7)})"
            val nextBill = existing.copy(
                id = "bill_${UUID.randomUUID()}",
                name = uniqueNextName,
                dueDate = nextDue,
                paid = false,
                paidDate = "",
                recurring = true,
                linkedTxnId = null,
                createdAt = FormatUtils.nowIsoTimestamp()
            )
            billDao.upsert(nextBill)
            nextBill
        }
        scheduleAutoBackup()
        return result
    }

    suspend fun deleteBill(billId: String) {
        db.withTransaction {
            val existing = billDao.getById(billId) ?: return@withTransaction
            archiveBillLocked(existing)
            existing.linkedTxnId?.let { txnDao.deleteById(it) }
            txnDao.deleteById("txn_fee_bill_$billId")
            billDao.deleteById(billId)
        }
        scheduleAutoBackup()
    }

    private suspend fun syncBillTransactionLocked(
        bill: BillEntity,
        explicitFeeOverride: Double? = null
    ): String? {
        val feeTxnId = "txn_fee_bill_${bill.id}"
        if (!bill.paid) {
            bill.linkedTxnId?.let { txnDao.deleteById(it) }
            txnDao.deleteById(feeTxnId)
            return null
        }
        val txnId = bill.linkedTxnId?.takeIf { it.isNotBlank() } ?: "txn_${UUID.randomUUID()}"
        val txnDate = bill.paidDate.ifBlank { bill.dueDate.ifBlank { FormatUtils.todayIso() } }
        val isHousehold = AutoAccountingEngine.isHouseholdBill(bill)
        val normalizedMethod = FormatUtils.normalizePaymentMethod(bill.method.ifBlank { "Benki" })
        val resolvedTxnCategory = when {
            bill.category.isBlank() -> if (isHousehold) AutoAccountingEngine.HOUSEHOLD_CATEGORY else "Bili Zangu"
            !isHousehold && (
                bill.category.equals(AutoAccountingEngine.HOUSEHOLD_CATEGORY, ignoreCase = true) ||
                    bill.category.equals("Bili ya Nyumbani", ignoreCase = true)
                ) -> "Bili Zangu"
            else -> bill.category
        }
        txnDao.upsert(
            TransactionEntity(
                id = txnId,
                type = "expense",
                date = txnDate,
                description = if (isHousehold) bill.name else "Malipo: ${bill.name}",
                party = bill.payee.trim(),
                category = resolvedTxnCategory,
                amount = bill.amount,
                method = normalizedMethod,
                reference = "",
                notes = if (isHousehold) {
                    "Bili ya Nyumbani — imetenganishwa na matumizi binafsi."
                } else {
                    "Imeundwa kiotomatiki kutoka bili."
                },
                source = if (isHousehold) AutoAccountingEngine.HOUSEHOLD_SOURCE else "bill",
                linkedId = bill.id,
                createdAt = FormatUtils.nowIsoTimestamp()
            )
        )
        // Record a bill network/bank fee ONLY when explicitly entered by the user
        val explicitFee = explicitFeeOverride?.let { SystemStabilityEngine.safeMoney(it) } ?: 0.0
        if (explicitFee > 0.005) {
            insertNetworkFeeLocked(
                feeAmount = explicitFee,
                channel = normalizedMethod,
                contextLabel = bill.name,
                date = txnDate,
                linkedTxnId = txnId,
                deterministicId = feeTxnId
            )
        } else {
            txnDao.deleteById(feeTxnId)
        }
        return txnId
    }

    // --- Savings Goals (Akiba) ---

    suspend fun saveSavingsGoal(
        goal: SavingsGoalEntity,
        syncWithWallet: Boolean = false,
        walletMethod: String = "M-Pesa",
        initialDateIso: String = FormatUtils.todayIso()
    ) {
        val cleanInitialDate = SystemStabilityEngine.sanitizeIsoDate(initialDateIso)
        val normalizedMethod = FormatUtils.normalizePaymentMethod(walletMethod.ifBlank { "M-Pesa" })
        val nowTs = FormatUtils.nowIsoTimestamp()
        val isNewGoal = goal.id.isBlank()
        val safeTarget = SystemStabilityEngine.safeMoney(goal.targetAmount)
        val safeCurrent = SystemStabilityEngine.safeMoney(goal.currentAmount)
        db.withTransaction {
            val uniqueTitle = goal.title.trim().removePrefix("@").trim()
            val existing = if (!isNewGoal) savingsDao.getGoalById(goal.id) else null
            val previousCurrent = if (existing != null) FinancialMathEngine.safeMoney(existing.currentAmount) else 0.0
            val baseCurrent = if (existing != null) previousCurrent else 0.0
            val clean = goal.copy(
                id = goal.id.ifBlank { "svg_${UUID.randomUUID()}" },
                title = uniqueTitle,
                targetAmount = safeTarget,
                currentAmount = baseCurrent,
                targetDate = SystemStabilityEngine.sanitizeOptionalIsoDate(goal.targetDate),
                createdAt = existing?.createdAt?.ifBlank { nowTs } ?: if (isNewGoal) nowTs else goal.createdAt.ifBlank { nowTs },
                updatedAt = nowTs
            )
            savingsDao.upsertGoal(clean)
            val delta = FinancialMathEngine.subtractMoney(safeCurrent, baseCurrent)
            val existingLockedForDownwardEdit = existing != null && !SavingsRecordEngine.isGoalCompleted(existing)
            if (delta > 0.005) {
                recordSavingsTransactionLocked(
                    goal = clean,
                    type = "deposit",
                    amount = delta,
                    note = when {
                        isNewGoal && syncWithWallet -> "Akiba ya awali ($normalizedMethod)"
                        isNewGoal -> "Akiba ya awali (Nje ya Wallet)"
                        else -> "Marekebisho ya kuongeza akiba"
                    },
                    date = cleanInitialDate,
                    method = normalizedMethod,
                    partyName = clean.title,
                    syncWithWallet = syncWithWallet
                )
            } else if (delta < -0.005 && !existingLockedForDownwardEdit) {
                recordSavingsTransactionLocked(
                    goal = clean,
                    type = "withdraw",
                    amount = abs(delta),
                    note = "Marekebisho ya kutoa akiba",
                    date = cleanInitialDate,
                    method = normalizedMethod,
                    partyName = clean.title,
                    syncWithWallet = syncWithWallet
                )
            }
        }
        scheduleAutoBackup()
    }

    suspend fun deleteSavingsGoal(id: String): Boolean {
        val deleted = db.withTransaction {
            val goal = savingsDao.getGoalById(id) ?: return@withTransaction false
            val logs = savingsDao.getLogsForGoal(id)
            if (!SavingsRecordEngine.canDeleteGoal(goal, logs)) {
                return@withTransaction false
            }
            archiveSavingsGoalLocked(goal, logs)
            // Atomically remove mirrored ledger transactions so deleted savings goals never leave orphan cashflow entries
            logs.forEach { log ->
                txnDao.deleteById("txn_${log.id}")
            }
            savingsDao.deleteGoalById(id)
            true
        }
        if (deleted) {
            scheduleAutoBackup()
        }
        return deleted
    }

    suspend fun recordSavingsTransaction(
        goalId: String,
        type: String,
        amount: Double,
        note: String,
        partyName: String = "",
        method: String = "M-Pesa",
        syncWithWallet: Boolean = false,
        dateIso: String = FormatUtils.todayIso()
    ) {
        val safeAmount = SystemStabilityEngine.safeMoney(amount)
        if (safeAmount <= 0.0) return
        val normalizedMethod = FormatUtils.normalizePaymentMethod(method.ifBlank { "M-Pesa" })
        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(dateIso)
        db.withTransaction {
            val goal = savingsDao.getGoalById(goalId) ?: return@withTransaction
            recordSavingsTransactionLocked(
                goal = goal,
                type = if (type == "withdraw") "withdraw" else "deposit",
                amount = safeAmount,
                note = note.trim(),
                date = cleanDate,
                method = normalizedMethod,
                partyName = partyName.trim(),
                syncWithWallet = syncWithWallet
            )
        }
        scheduleAutoBackup()
    }

    private suspend fun recordSavingsTransactionLocked(
        goal: SavingsGoalEntity,
        type: String,
        amount: Double,
        note: String,
        date: String,
        method: String,
        partyName: String = "",
        syncWithWallet: Boolean = false
    ) {
        val safeRequested = FinancialMathEngine.safeMoney(amount)
        if (safeRequested <= 0.005) return
        val currentGoalAmt = FinancialMathEngine.safeMoney(goal.currentAmount)
        // Guard against over-withdrawal money fabrication: never withdraw more than exists in the vault
        val effectiveAmount = if (type == "withdraw") {
            minOf(safeRequested, currentGoalAmt)
        } else {
            safeRequested
        }
        if (effectiveAmount <= 0.005) return

        val updatedAmount = if (type == "deposit") {
            FinancialMathEngine.addMoney(currentGoalAmt, effectiveAmount)
        } else {
            FinancialMathEngine.subtractNonNegative(currentGoalAmt, effectiveAmount)
        }
        val cleanDate = SystemStabilityEngine.sanitizeIsoDate(date)
        val cleanParty = partyName.trim()
        val combinedNote = when {
            cleanParty.isNotBlank() && note.isNotBlank() -> "$cleanParty · $note"
            cleanParty.isNotBlank() -> cleanParty
            else -> note
        }
        val logId = if (syncWithWallet) {
            "slog_${UUID.randomUUID()}"
        } else {
            "${SavingsRecordEngine.EXTERNAL_LOG_PREFIX}${UUID.randomUUID()}"
        }
        val nowTs = FormatUtils.nowIsoTimestamp()
        savingsDao.upsertGoal(goal.copy(currentAmount = updatedAmount, updatedAt = nowTs))
        savingsDao.upsertLog(
            SavingsLogEntity(
                id = logId,
                savingsId = goal.id,
                type = if (type == "withdraw") "withdraw" else "deposit",
                amount = effectiveAmount,
                date = cleanDate,
                note = combinedNote,
                createdAt = nowTs
            )
        )
        // Only deduct from / credit to Wallet when the user explicitly opted to link with Wallet.
        if (syncWithWallet) {
            val normalizedMethod = FormatUtils.normalizePaymentMethod(method.ifBlank { "M-Pesa" })
            txnDao.upsert(
                TransactionEntity(
                    id = "txn_$logId",
                    type = if (type == "deposit") "expense" else "income",
                    date = cleanDate,
                    description = if (type == "deposit") "Akiba: ${goal.title}" else "Kutoa Akiba: ${goal.title}",
                    party = cleanParty.ifBlank { goal.title },
                    category = "Akiba",
                    amount = effectiveAmount,
                    method = normalizedMethod,
                    reference = logId.takeLast(6).uppercase(Locale.US),
                    notes = combinedNote.ifBlank { "Muamala wa Akiba." },
                    source = "savings",
                    linkedId = logId,
                    createdAt = nowTs
                )
            )
        }
    }

    // --- Recovery Vault (Soft-Delete Protection & 1-Tap Restore) ---

    private suspend fun archiveTransactionLocked(t: TransactionEntity) {
        val payload = JSONObject().apply {
            put("id", t.id)
            put("type", t.type)
            put("date", t.date)
            put("description", t.description)
            put("party", t.party)
            put("category", t.category)
            put("amount", t.amount)
            put("method", t.method)
            put("reference", t.reference)
            put("notes", t.notes)
            put("source", t.source)
            put("linkedId", t.linkedId)
            put("createdAt", t.createdAt)
        }.toString()
        deletedRecordDao.upsert(
            DeletedRecordEntity(
                id = "trash_${UUID.randomUUID()}",
                entityType = "transaction",
                originalId = t.id,
                title = t.description.ifBlank { t.category },
                subtitle = listOf(t.party, t.date).filter { it.isNotBlank() }.joinToString(" · "),
                amount = t.amount,
                payloadJson = payload
            )
        )
    }

    private suspend fun archiveBillLocked(b: BillEntity) {
        val payload = JSONObject().apply {
            put("id", b.id)
            put("name", b.name)
            put("category", b.category)
            put("payee", b.payee)
            put("amount", b.amount)
            put("dueDate", b.dueDate)
            put("paid", b.paid)
            put("paidDate", b.paidDate)
            put("method", b.method)
            put("recurring", b.recurring)
            put("notes", b.notes)
            put("linkedTxnId", b.linkedTxnId)
            put("createdAt", b.createdAt)
            put("billScope", b.billScope)
        }.toString()
        deletedRecordDao.upsert(
            DeletedRecordEntity(
                id = "trash_${UUID.randomUUID()}",
                entityType = "bill",
                originalId = b.id,
                title = b.name.ifBlank { b.category },
                subtitle = listOf(b.payee, b.dueDate).filter { it.isNotBlank() }.joinToString(" · "),
                amount = b.amount,
                payloadJson = payload
            )
        )
    }

    private suspend fun archiveInvoiceLocked(invWithItems: InvoiceWithItems) {
        val inv = invWithItems.invoice
        val itemsJson = JSONArray()
        invWithItems.orderedItems.forEach { item ->
            itemsJson.put(JSONObject().apply {
                put("description", item.description)
                put("qty", item.qty)
                put("price", item.price)
                put("itemType", item.itemType)
            })
        }
        val payload = JSONObject().apply {
            put("id", inv.id)
            put("number", inv.number)
            put("customerName", inv.customerName)
            put("customerPhone", inv.customerPhone)
            put("customerEmail", inv.customerEmail)
            put("customerAddress", inv.customerAddress)
            put("issueDate", inv.issueDate)
            put("dueDate", inv.dueDate)
            put("discount", inv.discount)
            put("vatRate", inv.vatRate)
            put("amountPaid", inv.amountPaid)
            put("state", inv.state)
            put("paidDate", inv.paidDate)
            put("notes", inv.notes)
            put("linkedTxnId", inv.linkedTxnId)
            put("createdAt", inv.createdAt)
            put("updatedAt", inv.updatedAt)
            put("items", itemsJson)
        }.toString()
        deletedRecordDao.upsert(
            DeletedRecordEntity(
                id = "trash_${UUID.randomUUID()}",
                entityType = "invoice",
                originalId = inv.id,
                title = "${inv.number} · ${inv.customerName}",
                subtitle = inv.issueDate,
                amount = invWithItems.total,
                payloadJson = payload
            )
        )
    }

    private suspend fun archiveSavingsGoalLocked(goal: SavingsGoalEntity, logs: List<SavingsLogEntity>) {
        val logsJson = JSONArray()
        logs.forEach { l ->
            logsJson.put(JSONObject().apply {
                put("id", l.id)
                put("savingsId", l.savingsId)
                put("type", l.type)
                put("amount", l.amount)
                put("date", l.date)
                put("note", l.note)
                put("createdAt", l.createdAt)
            })
        }
        val payload = JSONObject().apply {
            put("id", goal.id)
            put("title", goal.title)
            put("targetAmount", goal.targetAmount)
            put("currentAmount", goal.currentAmount)
            put("targetDate", goal.targetDate)
            put("notes", goal.notes)
            put("createdAt", goal.createdAt)
            put("updatedAt", goal.updatedAt)
            put("logs", logsJson)
        }.toString()
        deletedRecordDao.upsert(
            DeletedRecordEntity(
                id = "trash_${UUID.randomUUID()}",
                entityType = "savings_goal",
                originalId = goal.id,
                title = goal.title,
                subtitle = goal.targetDate,
                amount = goal.currentAmount,
                payloadJson = payload
            )
        )
    }

    private suspend fun archivePendingTransactionLocked(p: PendingTransactionEntity) {
        val payload = JSONObject().apply {
            put("id", p.id)
            put("type", p.type)
            put("description", p.description)
            put("details", p.details)
            put("party", p.party)
            put("phoneNumber", p.phoneNumber)
            put("location", p.location)
            put("category", p.category)
            put("amount", p.amount)
            put("paidAmount", p.paidAmount)
            put("method", p.method)
            put("expectedDate", p.expectedDate)
            put("linkedTxnId", p.linkedTxnId)
            put("createdAt", p.createdAt)
        }.toString()
        deletedRecordDao.upsert(
            DeletedRecordEntity(
                id = "trash_${UUID.randomUUID()}",
                entityType = "pending_transaction",
                originalId = p.id,
                title = p.description.ifBlank { p.category },
                subtitle = listOf(p.party, p.expectedDate).filter { it.isNotBlank() }.joinToString(" · "),
                amount = p.safeTotalAmount,
                payloadJson = payload
            )
        )
    }

    suspend fun restoreDeletedRecord(trashId: String): Boolean {
        val restored = db.withTransaction {
            val record = deletedRecordDao.getById(trashId) ?: return@withTransaction false
            val o = JSONObject(record.payloadJson)
            when (record.entityType) {
                "transaction" -> {
                    txnDao.upsert(
                        TransactionEntity(
                            id = o.optString("id").ifBlank { "txn_${UUID.randomUUID()}" },
                            type = if (o.optString("type") == "expense") "expense" else "income",
                            date = SystemStabilityEngine.sanitizeIsoDate(o.optString("date")),
                            description = o.optString("description", ""),
                            party = o.optString("party", ""),
                            category = o.optString("category", "Mauzo ya bidhaa"),
                            amount = SystemStabilityEngine.safeJsonMoney(o, "amount"),
                            method = o.optString("method", "Cash"),
                            reference = o.optString("reference", ""),
                            notes = o.optString("notes", ""),
                            source = o.optString("source", "manual"),
                            linkedId = o.optString("linkedId").takeIf { it.isNotBlank() && it != "null" },
                            createdAt = o.optString("createdAt", FormatUtils.todayIso())
                        )
                    )
                }
                "bill" -> {
                    val bill = BillEntity(
                        id = o.optString("id").ifBlank { "bill_${UUID.randomUUID()}" },
                        name = o.optString("name", ""),
                        category = o.optString("category", "Kodi ya pango"),
                        payee = o.optString("payee", ""),
                        amount = SystemStabilityEngine.safeJsonMoney(o, "amount"),
                        dueDate = SystemStabilityEngine.sanitizeIsoDate(o.optString("dueDate")),
                        paid = o.optBoolean("paid", false),
                        paidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.optString("paidDate")),
                        method = o.optString("method", "Benki"),
                        recurring = o.optBoolean("recurring", false),
                        notes = o.optString("notes", ""),
                        linkedTxnId = null,
                        createdAt = o.optString("createdAt", FormatUtils.todayIso()),
                        billScope = AutoAccountingEngine.normalizeBillScope(o.optString("billScope", ""))
                    )
                    val linkedId = syncBillTransactionLocked(bill)
                    billDao.upsert(bill.copy(linkedTxnId = linkedId))
                }
                "invoice" -> {
                    val invId = o.optString("id").ifBlank { "inv_${UUID.randomUUID()}" }
                    val inv = InvoiceEntity(
                        id = invId,
                        number = o.optString("number", ""),
                        customerName = o.optString("customerName", ""),
                        customerPhone = o.optString("customerPhone", ""),
                        customerEmail = o.optString("customerEmail", ""),
                        customerAddress = o.optString("customerAddress", ""),
                        issueDate = SystemStabilityEngine.sanitizeIsoDate(o.optString("issueDate")),
                        dueDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.optString("dueDate")),
                        discount = SystemStabilityEngine.safeJsonMoney(o, "discount"),
                        vatRate = SystemStabilityEngine.safeJsonPercent(o, "vatRate"),
                        amountPaid = SystemStabilityEngine.safeJsonMoney(o, "amountPaid"),
                        state = o.optString("state", "draft"),
                        paidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.optString("paidDate")),
                        notes = o.optString("notes", ""),
                        linkedTxnId = null,
                        createdAt = o.optString("createdAt", FormatUtils.todayIso()),
                        updatedAt = FormatUtils.todayIso()
                    )
                    val items = mutableListOf<InvoiceItemEntity>()
                    val itemsJson = o.optJSONArray("items")
                    if (itemsJson != null) {
                        for (j in 0 until itemsJson.length()) {
                            val io = itemsJson.optJSONObject(j) ?: continue
                            items += InvoiceItemEntity(
                                invoiceId = invId,
                                description = io.optString("description", ""),
                                qty = SystemStabilityEngine.safeJsonQuantity(io, "qty"),
                                price = SystemStabilityEngine.safeJsonMoney(io, "price"),
                                position = j,
                                itemType = tz.mengidata.app.data.accounting.InvoiceLabourEngine.normalizeStoredType(
                                    io.optString("itemType", "")
                                ),
                                unit = io.optString("unit", "").trim()
                            )
                        }
                    }
                    val linkedId = syncInvoiceTransactionLocked(inv, items)
                    invoiceDao.upsertInvoice(inv.copy(linkedTxnId = linkedId))
                    invoiceDao.deleteItemsForInvoice(invId)
                    if (items.isNotEmpty()) invoiceDao.insertItems(items)
                }
                "savings_goal" -> {
                    val gId = o.optString("id").ifBlank { "svg_${UUID.randomUUID()}" }
                    val goalTitle = o.optString("title", "Akiba").ifBlank { "Akiba" }
                    savingsDao.upsertGoal(
                        SavingsGoalEntity(
                            id = gId,
                            title = goalTitle,
                            targetAmount = SystemStabilityEngine.safeJsonMoney(o, "targetAmount"),
                            currentAmount = SystemStabilityEngine.safeJsonMoney(o, "currentAmount"),
                            targetDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.optString("targetDate")),
                            notes = o.optString("notes", ""),
                            createdAt = o.optString("createdAt", FormatUtils.todayIso()),
                            updatedAt = FormatUtils.todayIso()
                        )
                    )
                    val logsJson = o.optJSONArray("logs")
                    if (logsJson != null) {
                        val logs = mutableListOf<SavingsLogEntity>()
                        for (j in 0 until logsJson.length()) {
                            val lo = logsJson.optJSONObject(j) ?: continue
                            logs += SavingsLogEntity(
                                id = lo.optString("id").ifBlank { "slog_${UUID.randomUUID()}" },
                                savingsId = gId,
                                type = if (lo.optString("type") == "withdraw") "withdraw" else "deposit",
                                amount = SystemStabilityEngine.safeJsonMoney(lo, "amount"),
                                date = SystemStabilityEngine.sanitizeIsoDate(lo.optString("date")),
                                note = lo.optString("note", ""),
                                createdAt = lo.optString("createdAt", FormatUtils.todayIso())
                            )
                        }
                        if (logs.isNotEmpty()) {
                            savingsDao.upsertLogs(logs)
                            // Re-mirror non-demo logs into transactions so restored savings stay in sync with cashflow
                            logs.filter { !it.id.startsWith("demo_") && it.amount > 0.005 }.forEach { log ->
                                txnDao.upsert(
                                    TransactionEntity(
                                        id = "txn_${log.id}",
                                        type = if (log.type == "withdraw") "income" else "expense",
                                        date = log.date,
                                        description = if (log.type == "withdraw") "Kutoa Akiba: $goalTitle" else "Akiba: $goalTitle",
                                        party = goalTitle,
                                        category = "Akiba",
                                        amount = log.amount,
                                        method = "M-Pesa",
                                        reference = log.id.takeLast(6).uppercase(Locale.US),
                                        notes = log.note.ifBlank { "Muamala wa Akiba." },
                                        source = "savings",
                                        linkedId = log.id,
                                        createdAt = log.createdAt.ifBlank { FormatUtils.nowIsoTimestamp() }
                                    )
                                )
                            }
                        }
                    }
                }
                "pending_transaction" -> {
                    val safeAmt = SystemStabilityEngine.safeJsonMoney(o, "amount")
                    val safePaid = SystemStabilityEngine.safeJsonMoney(o, "paidAmount").coerceIn(0.0, safeAmt)
                    val pending = PendingTransactionEntity(
                        id = o.optString("id").ifBlank { "ptx_${UUID.randomUUID().toString().take(12)}" },
                        type = if (o.optString("type") == "income") "income" else "expense",
                        description = o.optString("description", "").ifBlank { "Muamala Unaosubiri" },
                        details = o.optString("details", ""),
                        party = o.optString("party", ""),
                        phoneNumber = o.optString("phoneNumber", ""),
                        location = o.optString("location", ""),
                        category = o.optString("category", "Mengineyo"),
                        amount = safeAmt,
                        paidAmount = safePaid,
                        method = o.optString("method", "M-Pesa"),
                        expectedDate = SystemStabilityEngine.sanitizeIsoDate(o.optString("expectedDate")),
                        linkedTxnId = null,
                        createdAt = o.optString("createdAt", FormatUtils.nowIsoTimestamp())
                    )
                    val linkedId = syncPendingTransactionLocked(pending)
                    pendingTxnDao.upsert(pending.copy(linkedTxnId = linkedId))
                }
                else -> return@withTransaction false
            }
            deletedRecordDao.deleteById(trashId)
            true
        }
        if (restored) {
            scheduleAutoBackup()
        }
        return restored
    }

    suspend fun permanentlyDeleteTrashRecord(trashId: String) {
        deletedRecordDao.deleteById(trashId)
    }

    suspend fun emptyTrash() {
        deletedRecordDao.deleteAll()
    }

    // --- Data Management, Demo Seed & Backup ---

    suspend fun clearFinancialData() {
        // Always write an emergency pre-clear backup to phone storage before wiping live tables
        runCatching { storageVault.savePreClearSnapshot(exportBackupJson()) }
        db.withTransaction {
            txnDao.deleteAll()
            pendingTxnDao.deleteAll()
            invoiceDao.deleteAll()
            billDao.deleteAll()
            savingsDao.deleteAllLogs()
            savingsDao.deleteAllGoals()
            val currentSettings = settingsDao.getSettings() ?: BusinessSettingsEntity()
            settingsDao.upsert(currentSettings.copy(demo = false))
        }
    }

    suspend fun loadDemoData() {
        // Always safeguard real user data into a permanent pre-clear snapshot before loading demo mode
        if (!isDatabaseOnlyDemoOrEmpty()) {
            runCatching { storageVault.savePreClearSnapshot(exportBackupJson()) }
        }
        db.withTransaction {
        txnDao.deleteAll()
        pendingTxnDao.deleteAll()
        invoiceDao.deleteAll()
        billDao.deleteAll()
        savingsDao.deleteAllLogs()
        savingsDao.deleteAllGoals()

        val today = FormatUtils.todayIso()
        val m1 = FormatUtils.addMonthsIso(today, -1)
        val m2 = FormatUtils.addMonthsIso(today, -2)
        val m3 = FormatUtils.addMonthsIso(today, -3)
        val year = Calendar.getInstance().get(Calendar.YEAR)

        settingsDao.upsert(
            BusinessSettingsEntity(
                id = 1,
                businessName = "VaultLedger",
                ownerName = "",
                tagline = "Ushauri, mauzo & huduma za kidijitali",
                address = "Kimara Mwisho, Ubungo, Dar es Salaam",
                phone = "+255 754 000 000",
                email = "hello@mengidata.co.tz",
                tin = "123-456-789",
                website = "mengidata.co.tz",
                invoicePrefix = "MD",
                vatRate = 0.0,
                paymentDetails = "M-Pesa Lipa Namba: 5521400 (Mengidata)\nBenki: CRDB Bank — A/C 0150 2200 4400",
                invoiceNote = "Asante kwa kufanya biashara nasi. Malipo yafanyike kabla ya tarehe ya mwisho.",
                currency = "TZS",
                demo = true
            )
        )

        val seedTxns = listOf(
            TransactionEntity("demo_t1", "income", today, "Mauzo ya vifaa vya ofisi & kompyuta", "Tumaini Stores", "Mauzo ya bidhaa", 1_850_000.0, "M-Pesa", "MP-884210", "Malipo ya taslimu", "manual", null, today),
            TransactionEntity("demo_t2", "income", FormatUtils.addDaysIso(today, -3), "Huduma ya ufungaji wa mtandao", "Green Valley Hotel", "Huduma", 950_000.0, "Benki", "CRDB-221045", "Awamu ya pili", "manual", null, today),
            TransactionEntity("demo_t3", "expense", FormatUtils.addDaysIso(today, -4), "Manunuzi ya stock — vifaa vya ofisi", "Kariakoo Electronics", "Manunuzi / stock", 620_000.0, "Cash", "RCP-9941", "", "manual", null, today),
            TransactionEntity("demo_t4", "expense", FormatUtils.addDaysIso(today, -6), "Mafuta na usafiri wa kikazi", "Puma Energy", "Usafiri", 180_000.0, "Cash", "", "", "manual", null, today),
            TransactionEntity("demo_t5", "income", FormatUtils.addDaysIso(m1, -8), "Ushauri wa mfumo wa mauzo na TEHAMA", "Sahara Agro Ltd", "Ushauri", 2_100_000.0, "Benki", "NMB-77812", "", "manual", null, m1),
            TransactionEntity("demo_t6", "expense", FormatUtils.addDaysIso(m1, -5), "Usafiri wa kikazi — Mwanza", "Air Tanzania", "Usafiri", 350_000.0, "M-Pesa", "ATCL-114", "", "manual", null, m1),
            TransactionEntity("demo_t7", "income", FormatUtils.addDaysIso(m2, -10), "Mauzo ya printer na toner za ofisi", "Mlimani Fabrics", "Mauzo ya bidhaa", 1_450_000.0, "Benki", "", "", "manual", null, m2),
            TransactionEntity("demo_t8", "expense", FormatUtils.addDaysIso(m2, -7), "Matengenezo ya gari la kazi", "Garage ya Mjini", "Matengenezo", 280_000.0, "Cash", "", "", "manual", null, m2),
            TransactionEntity("demo_t9", "income", FormatUtils.addDaysIso(m3, -12), "Mradi wa mfumo wa stoo na data", "Bahari Logistics", "Huduma", 3_200_000.0, "Benki", "CRDB-8812", "", "manual", null, m3),
            TransactionEntity("demo_t10", "expense", FormatUtils.addDaysIso(m3, -9), "Umeme na maji ya ofisi", "TANESCO & DAWASA", "Umeme & maji", 190_000.0, "M-Pesa", "", "", "manual", null, m3)
        )
        txnDao.upsertAll(seedTxns)

        saveInvoiceLocked(
            InvoiceEntity(
                id = "demo_inv_1",
                number = "MD-$year-003",
                customerName = "Bahari Logistics Ltd",
                customerPhone = "+255 713 220 110",
                customerEmail = "accounts@bahari.co.tz",
                customerAddress = "Kurasini Bandari, Dar es Salaam",
                issueDate = FormatUtils.addDaysIso(today, -2),
                dueDate = FormatUtils.addDaysIso(today, 12),
                state = "draft",
                notes = "Rasimu inayosubiri saini ya mteja."
            ),
            listOf(
                InvoiceItemEntity(invoiceId = "demo_inv_1", description = "Mfumo wa kufuatilia mizigo na maghala", qty = 1.0, price = 2_400_000.0, position = 0),
                InvoiceItemEntity(invoiceId = "demo_inv_1", description = "Mafunzo ya timu ya stoo na ripoti", qty = 1.0, price = 600_000.0, position = 1)
            )
        )

        saveInvoiceLocked(
            InvoiceEntity(
                id = "demo_inv_2",
                number = "MD-$year-002",
                customerName = "Kilimanjaro Coffee Co.",
                customerPhone = "+255 754 889 200",
                customerEmail = "orders@kilimanjarocoffee.co.tz",
                customerAddress = "Moshi Mjini, Kilimanjaro",
                issueDate = FormatUtils.addDaysIso(today, -7),
                dueDate = FormatUtils.addDaysIso(today, 7),
                state = "issued",
                amountPaid = 600_000.0,
                paidDate = FormatUtils.addDaysIso(today, -3),
                notes = "Awamu ya kwanza imepokelewa."
            ),
            listOf(
                InvoiceItemEntity(invoiceId = "demo_inv_2", description = "Ubunifu na uchapishaji wa vifungashio", qty = 1.0, price = 1_250_000.0, position = 0),
                InvoiceItemEntity(invoiceId = "demo_inv_2", description = "Ushauri wa chapa na masoko", qty = 1.0, price = 700_000.0, position = 1)
            )
        )

        saveInvoiceLocked(
            InvoiceEntity(
                id = "demo_inv_3",
                number = "MD-$year-001",
                customerName = "Tumaini Stores",
                customerPhone = "+255 765 330 440",
                customerAddress = "Kariakoo Msimbazi, Dar es Salaam",
                issueDate = FormatUtils.addDaysIso(today, -16),
                dueDate = FormatUtils.addDaysIso(today, -2),
                state = "issued",
                amountPaid = 2_300_000.0,
                paidDate = FormatUtils.addDaysIso(today, -2),
                notes = "Imelipwa yote kupitia M-Pesa."
            ),
            listOf(
                InvoiceItemEntity(invoiceId = "demo_inv_3", description = "Kuweka mfumo wa mauzo (POS)", qty = 1.0, price = 1_800_000.0, position = 0),
                InvoiceItemEntity(invoiceId = "demo_inv_3", description = "Mafunzo ya wafanyakazi wa kaunta", qty = 1.0, price = 500_000.0, position = 1)
            )
        )

        saveBillLocked(BillEntity("demo_bill_1", "Kodi ya pango ya ofisi", "Kodi ya pango", "Ubungo Plaza Ltd", 700_000.0, FormatUtils.addDaysIso(today, -5), true, FormatUtils.addDaysIso(today, -6), "Benki", true, "Pango la ofisi ya Ubungo"), explicitFeeOverride = 0.0)
        saveBillLocked(BillEntity("demo_bill_2", "Mishahara ya timu", "Mishahara", "Timu ya Ofisi", 1_200_000.0, FormatUtils.addDaysIso(today, 6), false, "", "Benki", true, "Malipo ya mwisho wa mwezi"), explicitFeeOverride = 0.0)
        saveBillLocked(BillEntity("demo_bill_3", "Bili ya Umeme — LUKU", "Umeme & maji", "TANESCO", 85_000.0, FormatUtils.addDaysIso(today, 3), false, "", "M-Pesa", true, ""), explicitFeeOverride = 0.0)
        saveBillLocked(BillEntity("demo_bill_4", "Internet ya kasi (Fiber 50Mbps)", "Internet & simu", "Vodacom Business", 120_000.0, FormatUtils.addDaysIso(today, -1), false, "", "M-Pesa", true, "Muda umepita — lipa leo"), explicitFeeOverride = 0.0)
        saveBillLocked(BillEntity("demo_bill_5", "Kodi ya Mapato (TRA)", "Kodi & vibali", "TRA", 450_000.0, FormatUtils.addDaysIso(today, 10), false, "", "Benki", false, "Makadirio ya robo mwaka"), explicitFeeOverride = 0.0)

        val g1 = SavingsGoalEntity("demo_svg_1", "Mfuko wa Dharura ya Biashara", 5_000_000.0, 2_800_000.0, FormatUtils.addDaysIso(today, 180), "Akiba ya kulinda biashara.", today, today)
        val g2 = SavingsGoalEntity("demo_svg_2", "Kodi ya Pango ya Mwaka Ujao", 3_500_000.0, 1_400_000.0, FormatUtils.addDaysIso(today, 120), "Akiba ya kodi ya pango.", today, today)
        val g3 = SavingsGoalEntity("demo_svg_3", "Kupanua Akiba ya Vifaa", 2_000_000.0, 650_000.0, FormatUtils.addDaysIso(today, 90), "Kununua vifaa vipya vya kazi.", today, today)
        savingsDao.upsertGoals(listOf(g1, g2, g3))
        savingsDao.upsertLogs(
            listOf(
                SavingsLogEntity("demo_slog_1", g1.id, "deposit", 2_800_000.0, FormatUtils.addDaysIso(today, -20), "Akiba ya kuanzia", today),
                SavingsLogEntity("demo_slog_2", g2.id, "deposit", 1_400_000.0, FormatUtils.addDaysIso(today, -12), "Mchango wa robo mwaka", today)
            )
        )
        }
    }

    // --- Backward-compatible JSON Backup Export & Import ---

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val s = settingsDao.getSettings() ?: BusinessSettingsEntity()
        val allTxns = txnDao.getAll()
        val allInvoices = invoiceDao.getAllWithItems()
        val allBills = billDao.getAll()
        val allGoals = savingsDao.getGoals()
        val allLogs = savingsDao.getAllLogs()
        val allCategories = categoryDao.getAll()
        val allPending = pendingTxnDao.getAll()
        val allDeletedRecords = deletedRecordDao.getAll()

        val audit = FinancialMathEngine.auditLedger(
            transactions = allTxns,
            bills = allBills,
            invoices = allInvoices,
            savingsGoals = allGoals,
            savingsLogs = allLogs,
            pendingTransactions = allPending
        )

        val root = JSONObject()
        root.put("version", 4)
        root.put("exportedAt", FormatUtils.todayIso())
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("integrity", JSONObject().apply {
            put("totalMoneyIn", audit.totalMoneyIn)
            put("totalMoneyOut", audit.totalMoneyOut)
            put("verifiedCashBalance", audit.verifiedCashBalance)
            put("totalSavingsVault", audit.totalSavingsVault)
            put("totalNetWorth", audit.totalNetWorth)
            put("totalRecordsCount", audit.totalRecordsCount)
            put("driftCount", audit.driftCount)
            put("fingerprint", audit.integrityFingerprint)
        })

        root.put("settings", JSONObject().apply {
            put("businessName", s.businessName)
            put("ownerName", s.ownerName)
            put("tagline", s.tagline)
            put("address", s.address)
            put("phone", s.phone)
            put("email", s.email)
            put("tin", s.tin)
            put("website", s.website)
            put("invoicePrefix", s.invoicePrefix)
            put("vatRate", s.vatRate)
            put("paymentDetails", s.paymentDetails)
            put("invoiceNote", s.invoiceNote)
            put("currency", s.currency)
            put("demo", s.demo)
        })

        val txnsArray = JSONArray()
        allTxns.forEach { t ->
            txnsArray.put(JSONObject().apply {
                put("id", t.id)
                put("type", t.type)
                put("date", t.date)
                put("description", t.description)
                put("party", t.party)
                put("category", t.category)
                put("amount", FinancialMathEngine.safeMoney(t.amount))
                put("method", t.method)
                put("reference", t.reference)
                put("notes", t.notes)
                put("source", t.source)
                put("linkedId", t.linkedId)
                put("createdAt", t.createdAt)
            })
        }
        root.put("transactions", txnsArray)

        val invArray = JSONArray()
        allInvoices.forEach { invWithItems ->
            val inv = invWithItems.invoice
            val itemsJson = JSONArray()
            invWithItems.orderedItems.forEach { item ->
                itemsJson.put(JSONObject().apply {
                    put("description", item.description)
                    put("qty", FinancialMathEngine.safeQuantity(item.qty))
                    put("price", FinancialMathEngine.safeMoney(item.price))
                    put("itemType", item.itemType)
                    put("unit", item.unit)
                })
            }
            invArray.put(JSONObject().apply {
                put("id", inv.id)
                put("number", inv.number)
                put("customerName", inv.customerName)
                put("customerPhone", inv.customerPhone)
                put("customerEmail", inv.customerEmail)
                put("customerAddress", inv.customerAddress)
                put("issueDate", inv.issueDate)
                put("dueDate", inv.dueDate)
                put("discount", FinancialMathEngine.safeMoney(inv.discount))
                put("vatRate", FinancialMathEngine.safePercent(inv.vatRate))
                put("amountPaid", FinancialMathEngine.safeMoney(inv.amountPaid))
                put("state", inv.state)
                put("paidDate", inv.paidDate)
                put("notes", inv.notes)
                put("linkedTxnId", inv.linkedTxnId)
                put("createdAt", inv.createdAt)
                put("updatedAt", inv.updatedAt)
                put("items", itemsJson)
            })
        }
        root.put("invoices", invArray)

        val billsArray = JSONArray()
        allBills.forEach { b ->
            billsArray.put(JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("category", b.category)
                put("payee", b.payee)
                put("amount", FinancialMathEngine.safeMoney(b.amount))
                put("dueDate", b.dueDate)
                put("paid", b.paid)
                put("paidDate", b.paidDate)
                put("method", b.method)
                put("recurring", b.recurring)
                put("notes", b.notes)
                put("linkedTxnId", b.linkedTxnId)
                put("createdAt", b.createdAt)
                put("billScope", b.billScope)
            })
        }
        root.put("bills", billsArray)

        val savingsArray = JSONArray()
        allGoals.forEach { g ->
            savingsArray.put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("targetAmount", FinancialMathEngine.safeMoney(g.targetAmount))
                put("currentAmount", FinancialMathEngine.safeMoney(g.currentAmount))
                put("targetDate", g.targetDate)
                put("notes", g.notes)
                put("createdAt", g.createdAt)
                put("updatedAt", g.updatedAt)
            })
        }
        root.put("savings", savingsArray)

        val logsArray = JSONArray()
        allLogs.forEach { l ->
            logsArray.put(JSONObject().apply {
                put("id", l.id)
                put("savingsId", l.savingsId)
                put("type", l.type)
                put("amount", FinancialMathEngine.safeMoney(l.amount))
                put("date", l.date)
                put("note", l.note)
                put("createdAt", l.createdAt)
            })
        }
        root.put("savingsLogs", logsArray)

        val categoriesArray = JSONArray()
        allCategories.forEach { c ->
            categoriesArray.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("type", c.type)
                put("iconKey", c.iconKey)
                put("colorHex", c.colorHex)
                put("monthlyBudget", FinancialMathEngine.safeMoney(c.monthlyBudget))
                put("isDefault", c.isDefault)
                put("createdAt", c.createdAt)
            })
        }
        root.put("categories", categoriesArray)

        val pendingArray = JSONArray()
        allPending.forEach { p ->
            pendingArray.put(JSONObject().apply {
                put("id", p.id)
                put("type", p.type)
                put("description", p.description)
                put("details", p.details)
                put("party", p.party)
                put("phoneNumber", p.phoneNumber)
                put("location", p.location)
                put("category", p.category)
                put("amount", FinancialMathEngine.safeMoney(p.amount))
                put("paidAmount", p.effectivePaidAmount)
                put("method", p.method)
                put("expectedDate", p.expectedDate)
                put("linkedTxnId", p.linkedTxnId)
                put("createdAt", p.createdAt)
            })
        }
        root.put("pendingTransactions", pendingArray)

        val deletedArray = JSONArray()
        allDeletedRecords.forEach { d ->
            deletedArray.put(JSONObject().apply {
                put("id", d.id)
                put("entityType", d.entityType)
                put("originalId", d.originalId)
                put("title", d.title)
                put("subtitle", d.subtitle)
                put("amount", FinancialMathEngine.safeMoney(d.amount))
                put("payloadJson", d.payloadJson)
                put("deletedAt", d.deletedAt)
                put("deletedAtMillis", d.deletedAtMillis)
            })
        }
        root.put("deletedRecords", deletedArray)

        root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String, mergeWithExisting: Boolean = false) = withContext(Dispatchers.IO) {
        // Parse & validate ALL tables strictly in memory BEFORE modifying a single row in SQLite
        val root = JSONObject(jsonText)
        val txnsJson = root.optJSONArray("transactions")
            ?: throw IllegalArgumentException("Backup missing transactions array")
        val invoicesJson = root.optJSONArray("invoices")
            ?: throw IllegalArgumentException("Backup missing invoices array")

        val parsedSettings = root.optJSONObject("settings")?.let { js ->
            val defaultSettings = BusinessSettingsEntity()
            BusinessSettingsEntity(
                id = 1,
                businessName = js.optString("businessName", defaultSettings.businessName),
                ownerName = js.optString("ownerName", ""),
                tagline = js.optString("tagline", defaultSettings.tagline),
                address = js.optString("address", ""),
                phone = js.optString("phone", ""),
                email = js.optString("email", ""),
                tin = js.optString("tin", ""),
                website = js.optString("website", ""),
                invoicePrefix = js.optString("invoicePrefix", "MD"),
                vatRate = SystemStabilityEngine.safeJsonPercent(js, "vatRate"),
                paymentDetails = js.optString("paymentDetails", ""),
                invoiceNote = js.optString("invoiceNote", defaultSettings.invoiceNote),
                currency = js.optString("currency", "TZS").ifBlank { "TZS" },
                demo = js.optBoolean("demo", false)
            )
        }

        val parsedTxns = mutableListOf<TransactionEntity>()
        for (i in 0 until txnsJson.length()) {
            val o = txnsJson.optJSONObject(i) ?: continue
            parsedTxns += TransactionEntity(
                id = o.optString("id").ifBlank { "txn_${UUID.randomUUID()}" },
                type = if (o.optString("type") == "expense") "expense" else "income",
                date = SystemStabilityEngine.sanitizeIsoDate(o.optString("date")),
                description = o.optString("description", ""),
                party = o.optString("party", ""),
                category = o.optString("category", "Mauzo ya bidhaa"),
                amount = SystemStabilityEngine.safeJsonMoney(o, "amount"),
                method = o.optString("method", "Cash"),
                reference = o.optString("reference", ""),
                notes = o.optString("notes", ""),
                source = o.optString("source", "manual"),
                linkedId = o.optString("linkedId").takeIf { it.isNotBlank() && it != "null" },
                createdAt = o.optString("createdAt", FormatUtils.todayIso())
            )
        }

        val parsedInvoices = mutableListOf<Pair<InvoiceEntity, List<InvoiceItemEntity>>>()
        for (i in 0 until invoicesJson.length()) {
            val o = invoicesJson.optJSONObject(i) ?: continue
            val invId = o.optString("id").ifBlank { "inv_${UUID.randomUUID()}" }
            val invEntity = InvoiceEntity(
                id = invId,
                number = o.optString("number", ""),
                customerName = o.optString("customerName", ""),
                customerPhone = o.optString("customerPhone", ""),
                customerEmail = o.optString("customerEmail", ""),
                customerAddress = o.optString("customerAddress", ""),
                issueDate = SystemStabilityEngine.sanitizeIsoDate(o.optString("issueDate")),
                dueDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.optString("dueDate")),
                discount = SystemStabilityEngine.safeJsonMoney(o, "discount"),
                vatRate = SystemStabilityEngine.safeJsonPercent(o, "vatRate"),
                amountPaid = SystemStabilityEngine.safeJsonMoney(o, "amountPaid"),
                state = o.optString("state", "draft"),
                paidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.optString("paidDate")),
                notes = o.optString("notes", ""),
                linkedTxnId = o.optString("linkedTxnId").takeIf { it.isNotBlank() && it != "null" },
                createdAt = o.optString("createdAt", FormatUtils.todayIso()),
                updatedAt = o.optString("updatedAt", FormatUtils.todayIso())
            )
            val items = mutableListOf<InvoiceItemEntity>()
            val itemsJson = o.optJSONArray("items")
            if (itemsJson != null) {
                for (j in 0 until itemsJson.length()) {
                    val io = itemsJson.optJSONObject(j) ?: continue
                    items += InvoiceItemEntity(
                        invoiceId = invId,
                        description = io.optString("description", ""),
                        qty = SystemStabilityEngine.safeJsonQuantity(io, "qty"),
                        price = SystemStabilityEngine.safeJsonMoney(io, "price"),
                        position = j,
                        itemType = tz.mengidata.app.data.accounting.InvoiceLabourEngine.normalizeStoredType(
                            io.optString("itemType", "")
                        ),
                        unit = io.optString("unit", "").trim()
                    )
                }
            }
            parsedInvoices += invEntity to items
        }

        val parsedBills = mutableListOf<BillEntity>()
        root.optJSONArray("bills")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                parsedBills += BillEntity(
                    id = o.optString("id").ifBlank { "bill_${UUID.randomUUID()}" },
                    name = o.optString("name", ""),
                    category = o.optString("category", "Kodi ya pango"),
                    payee = o.optString("payee", ""),
                    amount = SystemStabilityEngine.safeJsonMoney(o, "amount"),
                    dueDate = SystemStabilityEngine.sanitizeIsoDate(o.optString("dueDate")),
                    paid = o.optBoolean("paid", false),
                    paidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.optString("paidDate")),
                    method = o.optString("method", "Benki"),
                    recurring = o.optBoolean("recurring", false),
                    notes = o.optString("notes", ""),
                    linkedTxnId = o.optString("linkedTxnId").takeIf { it.isNotBlank() && it != "null" },
                    createdAt = o.optString("createdAt", FormatUtils.todayIso()),
                    billScope = AutoAccountingEngine.normalizeBillScope(o.optString("billScope", ""))
                )
            }
        }

        val importedGoalIds = mutableSetOf<String>()
        val parsedGoals = mutableListOf<SavingsGoalEntity>()
        root.optJSONArray("savings")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val gId = o.optString("id").ifBlank { "svg_${UUID.randomUUID()}" }
                importedGoalIds += gId
                parsedGoals += SavingsGoalEntity(
                    id = gId,
                    title = o.optString("title", ""),
                    targetAmount = SystemStabilityEngine.safeJsonMoney(o, "targetAmount"),
                    currentAmount = SystemStabilityEngine.safeJsonMoney(o, "currentAmount"),
                    targetDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.optString("targetDate")),
                    notes = o.optString("notes", ""),
                    createdAt = o.optString("createdAt", FormatUtils.todayIso()),
                    updatedAt = o.optString("updatedAt", FormatUtils.todayIso())
                )
            }
        }

        val parsedLogs = mutableListOf<SavingsLogEntity>()
        root.optJSONArray("savingsLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sId = o.optString("savingsId", "")
                if (sId in importedGoalIds) {
                    parsedLogs += SavingsLogEntity(
                        id = o.optString("id").ifBlank { "slog_${UUID.randomUUID()}" },
                        savingsId = sId,
                        type = if (o.optString("type") == "withdraw") "withdraw" else "deposit",
                        amount = SystemStabilityEngine.safeJsonMoney(o, "amount"),
                        date = SystemStabilityEngine.sanitizeIsoDate(o.optString("date")),
                        note = o.optString("note", ""),
                        createdAt = o.optString("createdAt", FormatUtils.todayIso())
                    )
                }
            }
        }

        val parsedCats = mutableListOf<TransactionCategoryEntity>()
        root.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val cName = o.optString("name", "").trim()
                if (cName.isNotEmpty()) {
                    parsedCats += TransactionCategoryEntity(
                        id = o.optString("id").ifBlank { "cat_${UUID.randomUUID()}" },
                        name = cName,
                        type = if (o.optString("type") == "expense") "expense" else "income",
                        iconKey = o.optString("iconKey", "tag"),
                        colorHex = o.optString("colorHex", "#2563EB"),
                        monthlyBudget = SystemStabilityEngine.safeJsonMoney(o, "monthlyBudget"),
                        isDefault = o.optBoolean("isDefault", false),
                        createdAt = o.optString("createdAt", FormatUtils.todayIso())
                    )
                }
            }
        }

        val parsedPending = mutableListOf<PendingTransactionEntity>()
        root.optJSONArray("pendingTransactions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val desc = o.optString("description", "").trim()
                if (desc.isNotEmpty()) {
                    val safeAmt = SystemStabilityEngine.safeJsonMoney(o, "amount")
                    val safePaid = SystemStabilityEngine.safeJsonMoney(o, "paidAmount").coerceIn(0.0, safeAmt)
                    parsedPending += PendingTransactionEntity(
                        id = o.optString("id").ifBlank { "ptx_${UUID.randomUUID().toString().take(12)}" },
                        type = if (o.optString("type") == "income") "income" else "expense",
                        description = desc,
                        details = o.optString("details", ""),
                        party = o.optString("party", ""),
                        phoneNumber = o.optString("phoneNumber", ""),
                        location = o.optString("location", ""),
                        category = o.optString("category", "Mengineyo"),
                        amount = safeAmt,
                        paidAmount = safePaid,
                        method = o.optString("method", "M-Pesa"),
                        expectedDate = SystemStabilityEngine.sanitizeIsoDate(o.optString("expectedDate")),
                        linkedTxnId = o.optString("linkedTxnId").takeIf { it.isNotBlank() && it != "null" },
                        createdAt = o.optString("createdAt", FormatUtils.nowIsoTimestamp())
                    )
                }
            }
        }

        val parsedDeleted = mutableListOf<DeletedRecordEntity>()
        root.optJSONArray("deletedRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val origId = o.optString("originalId", "").trim()
                val payload = o.optString("payloadJson", "")
                if (origId.isNotEmpty() && payload.isNotBlank()) {
                    parsedDeleted += DeletedRecordEntity(
                        id = o.optString("id").ifBlank { "del_${UUID.randomUUID().toString().take(12)}" },
                        entityType = o.optString("entityType", "transaction"),
                        originalId = origId,
                        title = o.optString("title", ""),
                        subtitle = o.optString("subtitle", ""),
                        amount = SystemStabilityEngine.safeJsonMoney(o, "amount"),
                        payloadJson = payload,
                        deletedAt = SystemStabilityEngine.sanitizeIsoDate(o.optString("deletedAt")),
                        deletedAtMillis = o.optLong("deletedAtMillis", System.currentTimeMillis())
                    )
                }
            }
        }

        // Always preserve current real user data into a safety archive before importing/merging
        if (!isDatabaseOnlyDemoOrEmpty()) {
            runCatching { storageVault.savePreClearSnapshot(exportBackupJson()) }
        }

        // Atomic all-or-nothing database swap or non-destructive union merge after full pre-validation
        db.withTransaction {
            if (!mergeWithExisting) {
                txnDao.deleteAll()
                pendingTxnDao.deleteAll()
                invoiceDao.deleteAll()
                billDao.deleteAll()
                savingsDao.deleteAllLogs()
                savingsDao.deleteAllGoals()

                parsedSettings?.let { settingsDao.upsert(it) }
                if (parsedTxns.isNotEmpty()) txnDao.upsertAll(parsedTxns)
                parsedInvoices.forEach { (inv, items) ->
                    invoiceDao.upsertInvoice(inv)
                    if (items.isNotEmpty()) invoiceDao.insertItems(items)
                }
                if (parsedBills.isNotEmpty()) billDao.upsertAll(parsedBills)
                if (parsedGoals.isNotEmpty()) savingsDao.upsertGoals(parsedGoals)
                if (parsedLogs.isNotEmpty()) savingsDao.upsertLogs(parsedLogs)
                if (parsedCats.isNotEmpty()) {
                    categoryDao.deleteAll()
                    categoryDao.upsertAll(parsedCats)
                }
                if (parsedPending.isNotEmpty()) pendingTxnDao.upsertAll(parsedPending)
                if (parsedDeleted.isNotEmpty()) deletedRecordDao.upsertAll(parsedDeleted)
            } else {
                val existingDeletedIds = deletedRecordDao.getAll().mapTo(HashSet()) { it.originalId }
                val liveTxnIds = txnDao.getAll().filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
                val liveBillIds = billDao.getAll().filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
                val liveInvoicesById = invoiceDao.getAllWithItems()
                    .filter { !it.invoice.id.startsWith("demo_") }
                    .associateBy { it.invoice.id }
                val liveGoalIds = savingsDao.getGoals().filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
                val liveLogIds = savingsDao.getAllLogs().filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
                val livePendingIds = pendingTxnDao.getAll().filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
                val liveCategoryKeys = categoryDao.getAll().mapTo(HashSet()) { "${it.type}:${it.name.trim().lowercase()}" }
                val liveCategoryIds = categoryDao.getAll().mapTo(HashSet()) { it.id }

                val currentSettings = settingsDao.getSettings()
                if (!FullVaultRecoveryEngine.hasCustomBusinessProfile(currentSettings) &&
                    FullVaultRecoveryEngine.hasCustomBusinessProfile(parsedSettings)
                ) {
                    parsedSettings?.let { settingsDao.upsert(it.copy(id = 1, demo = false)) }
                }
                val newBills = parsedBills.filter { !it.id.startsWith("demo_") && it.id !in liveBillIds && it.id !in existingDeletedIds }
                if (newBills.isNotEmpty()) billDao.upsertAll(newBills)

                parsedInvoices.forEach { (inv, items) ->
                    if (inv.id.startsWith("demo_") || inv.id in existingDeletedIds) return@forEach
                    val existingInv = liveInvoicesById[inv.id]
                    if (existingInv == null) {
                        invoiceDao.upsertInvoice(inv)
                        if (items.isNotEmpty()) invoiceDao.insertItems(items)
                    } else if (existingInv.items.isEmpty() && items.isNotEmpty()) {
                        invoiceDao.insertItems(items)
                    }
                }

                val newGoals = parsedGoals.filter { !it.id.startsWith("demo_") && it.id !in liveGoalIds && it.id !in existingDeletedIds }
                if (newGoals.isNotEmpty()) savingsDao.upsertGoals(newGoals)
                val knownGoals = liveGoalIds + newGoals.map { it.id }
                val newLogs = parsedLogs.filter {
                    !it.id.startsWith("demo_") &&
                        it.id !in liveLogIds &&
                        it.id !in existingDeletedIds &&
                        it.savingsId in knownGoals &&
                        it.savingsId !in existingDeletedIds
                }
                if (newLogs.isNotEmpty()) savingsDao.upsertLogs(newLogs)

                val newPending = parsedPending.filter { p ->
                    val mirrorId = p.linkedTxnId?.takeIf { it.isNotBlank() }
                    val deterministicMirror = "txn_ptx_${p.id.removePrefix("ptx_")}"
                    !p.id.startsWith("demo_") &&
                        p.id !in livePendingIds &&
                        p.id !in existingDeletedIds &&
                        (mirrorId == null || mirrorId !in liveTxnIds) &&
                        deterministicMirror !in liveTxnIds
                }
                if (newPending.isNotEmpty()) pendingTxnDao.upsertAll(newPending)

                val newTxns = parsedTxns.filter { t ->
                    val link = t.linkedId?.takeIf { it.isNotBlank() }
                    !t.id.startsWith("demo_") &&
                        t.id !in liveTxnIds &&
                        t.id !in existingDeletedIds &&
                        (link == null || link !in existingDeletedIds)
                }
                if (newTxns.isNotEmpty()) txnDao.upsertAll(newTxns)

                parsedCats.forEach { cat ->
                    val key = "${cat.type}:${cat.name.trim().lowercase()}"
                    if (!cat.isDefault && cat.id !in liveCategoryIds && key !in liveCategoryKeys) {
                        runCatching { categoryDao.upsert(cat) }
                    }
                }
                val liveDeletedRecordIds = deletedRecordDao.getAll().mapTo(HashSet()) { it.id }
                val newDeleted = parsedDeleted.filter { it.id !in liveDeletedRecordIds }
                if (newDeleted.isNotEmpty()) deletedRecordDao.upsertAll(newDeleted)
            }
            ensureDefaultCategoriesSeeded()
        }
        reconcileLedgerIntegrity()
    }

    // --- Automatic Local & Phone Storage Safety Vault (Zero-Loss Recovery) ---

    fun hasSafetySnapshot(): Boolean = storageVault.statusFlow.value.hasAnyBackup

    suspend fun refreshStorageStatusAsync(): PhoneStorageStatus = withContext(Dispatchers.IO) {
        storageVault.getStatus()
    }

    /**
     * Non-blocking debounced background auto-backup to phone storage.
     * Lets every UI save/edit/delete return in milliseconds while safely mirroring to
     * Documents/Mengidata, daily history, and custom SAF folder off the main thread.
     */
    fun scheduleAutoBackup(delayMs: Long = 250L) {
        if (!prefs.autoPhoneBackupEnabled.value) return
        // Immediately arm native Android System JobScheduler so backup completes even if app is swiped closed!
        AndroidSystemBackupScheduler.scheduleImmediateBackup(appContext, delayMs = 1_200L)
        scheduledBackupJob?.cancel()
        scheduledBackupJob = autoBackupScope.launch {
            if (delayMs > 0L) delay(delayMs)
            persistSafetySnapshot(force = false)
        }
    }

    suspend fun hasExistingRealPublicBackup(): Boolean = withContext(Dispatchers.IO) {
        storageVault.hasReadableRealPublicBackup()
    }

    suspend fun persistSafetySnapshot(force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        if (!force && !prefs.autoPhoneBackupEnabled.value) {
            return@withContext false
        }
        scheduledBackupJob?.cancel()
        backupMutex.withLock {
            runCatching {
                // Flush SQLite WAL so Android System BackupAgent always captures a consistent DB
                db.checkpointWal()
                val demoOnly = isDatabaseOnlyDemoOrEmpty()
                if (!demoOnly) {
                    // Clear legacy demo flag so real data is permanently recognized as owner data
                    val currentSettings = settingsDao.getSettings()
                    if (currentSettings != null && currentSettings.demo) {
                        settingsDao.upsert(currentSettings.copy(demo = false))
                    }
                    if (prefs.pendingReinstallRestore.value) {
                        prefs.setPendingReinstallRestore(false)
                    }
                }
                val json = exportBackupJson()
                // CRITICAL: Never let untouched demo data overwrite a real user backup in Documents/Mengidata!
                val saved = storageVault.saveAutoSnapshot(
                    json = json,
                    allowPublicOverwrite = !demoOnly,
                    forcePublicWriteIfNoRealBackup = force
                )
                if (saved && (!demoOnly || force)) {
                    AndroidSystemBackupScheduler.notifyAndroidBackupManager(appContext)
                }
                saved
            }.getOrDefault(false)
        }
    }

    suspend fun syncToPhoneStorageNow(): Boolean = persistSafetySnapshot(force = true)

    /**
     * Launches a process-scoped (Application-lifetime) WAL checkpoint + atomic safety snapshot
     * on `autoBackupScope` so swiping away MainActivity never cancels a background save mid-flight.
     */
    fun persistSafetySnapshotNonCancellable(force: Boolean = false) {
        if (!force && !prefs.autoPhoneBackupEnabled.value) return
        autoBackupScope.launch {
            runCatching { persistSafetySnapshot(force = force) }
        }
    }

    suspend fun restoreLatestSafetySnapshot(): Boolean = withContext(Dispatchers.IO) {
        val liveHasRealData = !isDatabaseOnlyDemoOrEmpty()
        val beforeCount = countRealRecordsInRoom()
        val json = storageVault.readBestAvailableSnapshot(requireRealUserData = true)
            ?: storageVault.readBestAvailableSnapshot(requireRealUserData = false)
        runCatching {
            if (!json.isNullOrBlank()) {
                // Non-destructive merge when live DB already has user records so NOTHING is lost!
                importBackupJson(json, mergeWithExisting = liveHasRealData)
            } else {
                reconcileLedgerIntegrity()
            }
            val afterCount = countRealRecordsInRoom()
            val restoredAnything = !json.isNullOrBlank() || afterCount > beforeCount
            if (restoredAnything) {
                prefs.setPendingReinstallRestore(false)
                prefs.setRestorePromptDismissed(true)
                persistSafetySnapshot(force = false)
                storageVault.refreshStatus()
            }
            restoredAnything
        }.getOrDefault(false)
    }

    data class UninstallVaultSummary(
        val realRecordCount: Int = 0,
        val internalBytes: Long = 0L,
        val externalBytes: Long = 0L,
        val hasPublicBackup: Boolean = false
    ) {
        val totalBytes: Long get() = internalBytes + externalBytes
    }

    suspend fun getUninstallVaultSummary(): UninstallVaultSummary = withContext(Dispatchers.IO) {
        val realCount = runCatching { countRealRecordsInRoom() }.getOrDefault(0)
        val (internalBytes, externalBytes) = runCatching { storageVault.computeAppStorageBytes() }.getOrDefault(0L to 0L)
        val status = runCatching { storageVault.getStatus() }.getOrDefault(PhoneStorageStatus())
        UninstallVaultSummary(
            realRecordCount = realCount,
            internalBytes = internalBytes,
            externalBytes = externalBytes,
            hasPublicBackup = status.hasPublicDocumentsBackup || status.hasDownloadMirrorBackup || status.hasCustomFolderBackup
        )
    }

    /**
     * Invoked when the user chooses "Uninstall App Only (Keep All Data)".
     * Flushes SQLite WAL into the main DB file (for Android's native `hasFragileUserData`
     * preservation) and writes a guaranteed fresh snapshot to the app vault & phone storage.
     */
    suspend fun prepareKeepDataBeforeUninstall(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            db.checkpointWal()
            persistSafetySnapshot(force = true)
            storageVault.refreshStatus()
            true
        }.getOrDefault(false)
    }

    /**
     * Invoked ONLY after explicit confirmation when the user chooses "Delete App & All Data".
     * Wipes internal SQLite tables, internal vault snapshots, and external phone backups cleanly.
     */
    suspend fun wipeAllDataBeforeUninstall(): Boolean = withContext(Dispatchers.IO) {
        scheduledBackupJob?.cancel()
        backupMutex.withLock {
            runCatching {
                db.withTransaction {
                    txnDao.deleteAll()
                    pendingTxnDao.deleteAll()
                    invoiceDao.deleteAll()
                    billDao.deleteAll()
                    savingsDao.deleteAllLogs()
                    savingsDao.deleteAllGoals()
                    deletedRecordDao.deleteAll()
                    categoryDao.deleteAll()
                    settingsDao.upsert(BusinessSettingsEntity(id = 1, demo = false))
                }
                db.checkpointWal()
                storageVault.wipeAllVaultFiles(deletePublicBackups = true)
                prefs.setPendingReinstallRestore(false)
                prefs.setRestorePromptDismissed(true)
                true
            }.getOrDefault(false)
        }
    }

    // --- Color-Coded & Separated Reports (Genuine Excel .xlsx + Separated CSVs) ---

    suspend fun exportColorExcelBundle(language: AppLanguage): ColorExcelReportBundle = withContext(Dispatchers.IO) {
        ColorReportExporter.buildColorExcelReportBundle(
            settings = settingsDao.getSettings() ?: BusinessSettingsEntity(),
            transactions = txnDao.getAll(),
            bills = billDao.getAll(),
            invoices = invoiceDao.getAllWithItems(),
            savingsGoals = savingsDao.getGoals(),
            savingsLogs = savingsDao.getAllLogs(),
            pendingTransactions = pendingTxnDao.getAll(),
            language = language
        )
    }

    suspend fun exportColorExcelReport(language: AppLanguage): String = withContext(Dispatchers.IO) {
        ColorReportExporter.buildColorExcelXml(
            settings = settingsDao.getSettings() ?: BusinessSettingsEntity(),
            transactions = txnDao.getAll(),
            bills = billDao.getAll(),
            invoices = invoiceDao.getAllWithItems(),
            savingsGoals = savingsDao.getGoals(),
            savingsLogs = savingsDao.getAllLogs(),
            pendingTransactions = pendingTxnDao.getAll(),
            language = language
        )
    }

    suspend fun exportTransactionsCsv(language: AppLanguage = AppLanguage.SW): String = withContext(Dispatchers.IO) {
        ColorReportExporter.buildTransactionsOnlyCsv(
            transactions = txnDao.getAll(),
            language = language
        )
    }

    suspend fun exportBillsCsv(language: AppLanguage = AppLanguage.SW): String = withContext(Dispatchers.IO) {
        val settings = settingsDao.getSettings() ?: BusinessSettingsEntity()
        ColorReportExporter.buildBillsOnlyCsv(
            bills = billDao.getAll(),
            transactions = txnDao.getAll(),
            invoices = invoiceDao.getAllWithItems(),
            savingsGoals = savingsDao.getGoals(),
            savingsLogs = savingsDao.getAllLogs(),
            currency = settings.currency.ifBlank { "TZS" },
            language = language
        )
    }

    suspend fun exportSavingsCsv(language: AppLanguage = AppLanguage.SW): String = withContext(Dispatchers.IO) {
        ColorReportExporter.buildSavingsOnlyCsv(
            savingsGoals = savingsDao.getGoals(),
            savingsLogs = savingsDao.getAllLogs(),
            language = language
        )
    }

    suspend fun exportMasterSeparatedCsv(language: AppLanguage = AppLanguage.SW): String = withContext(Dispatchers.IO) {
        ColorReportExporter.buildMasterSeparatedCsv(
            settings = settingsDao.getSettings() ?: BusinessSettingsEntity(),
            transactions = txnDao.getAll(),
            bills = billDao.getAll(),
            invoices = invoiceDao.getAllWithItems(),
            savingsGoals = savingsDao.getGoals(),
            savingsLogs = savingsDao.getAllLogs(),
            pendingTransactions = pendingTxnDao.getAll(),
            language = language
        )
    }

    suspend fun exportCategoryAnalyticsCsv(
        period: PeriodFilter,
        language: AppLanguage = AppLanguage.SW,
        selectedPastMonthKey: String? = null
    ): String = withContext(Dispatchers.IO) {
        val settings = settingsDao.getSettings() ?: BusinessSettingsEntity()
        ColorReportExporter.buildCategoryAnalyticsCsv(
            transactions = txnDao.getAll(),
            categories = categoryDao.getAll(),
            period = period,
            currency = settings.currency.ifBlank { "TZS" },
            language = language,
            selectedPastMonthKey = selectedPastMonthKey
        )
    }

    suspend fun savePendingTransaction(item: PendingTransactionEntity): PendingTransactionEntity =
        withContext(Dispatchers.IO) {
            val saved = db.withTransaction {
                val cleanAmount = FinancialMathEngine.safeMoney(item.amount)
                val cleanPaid = FinancialMathEngine.safeMoney(item.paidAmount).coerceIn(0.0, cleanAmount)
                val cleanType = if (item.type == "income") "income" else "expense"
                val uniqueDesc = item.description.trim()
                val allCategories = UniqueIdentityGuard.deduplicateCategories(categoryDao.getAll())
                val rawCat = item.category.trim()
                val matchedOrRaw = if (rawCat.isBlank() ||
                    rawCat.equals("Mengineyo", ignoreCase = true) ||
                    rawCat.equals("Matumizi mengine", ignoreCase = true) ||
                    rawCat.equals("Mapato mengine", ignoreCase = true)
                ) {
                    CategoryAnalyticsEngine.autoMatchCategoryForText(
                        inputText = "$uniqueDesc ${item.party}".trim(),
                        categories = allCategories,
                        preferredType = cleanType
                    )?.category?.name ?: rawCat.ifBlank { "Mengineyo" }
                } else {
                    rawCat
                }
                val resolvedCategory = UniqueIdentityGuard.findCanonicalCategoryFor(
                    rawCategoryName = matchedOrRaw,
                    canonicalCategories = allCategories,
                    preferredType = cleanType
                )?.name ?: UniqueIdentityGuard.stripTrailingCloneNumber(matchedOrRaw).ifBlank { matchedOrRaw }
                val base = item.copy(
                    id = item.id.ifBlank { "ptx_${UUID.randomUUID().toString().take(12)}" },
                    type = cleanType,
                    description = uniqueDesc,
                    category = resolvedCategory,
                    party = item.party.trim(),
                    phoneNumber = item.phoneNumber.trim(),
                    location = item.location.trim(),
                    details = item.details.trim(),
                    amount = cleanAmount,
                    paidAmount = cleanPaid,
                    method = FormatUtils.normalizePaymentMethod(item.method.ifBlank { "M-Pesa" }),
                    expectedDate = SystemStabilityEngine.sanitizeIsoDate(item.expectedDate),
                    createdAt = item.createdAt.ifBlank { FormatUtils.nowIsoTimestamp() }
                )
                val linkedTxnId = syncPendingTransactionLocked(base)
                val resolved = base.copy(linkedTxnId = linkedTxnId)
                pendingTxnDao.upsert(resolved)
                resolved
            }
            scheduleAutoBackup()
            saved
        }

    suspend fun recordPendingPayment(
        id: String,
        addedAmount: Double,
        markFull: Boolean = false
    ): PendingTransactionEntity? = withContext(Dispatchers.IO) {
        val safeAdded = FinancialMathEngine.safeMoney(addedAmount)
        if (!markFull && safeAdded <= 0.0) return@withContext null
        val updated = db.withTransaction {
            val existing = pendingTxnDao.getById(id) ?: return@withTransaction null
            val cleanTotal = FinancialMathEngine.safeMoney(existing.amount)
            val nextPaid = if (markFull) {
                cleanTotal
            } else {
                FinancialMathEngine.addMoney(existing.effectivePaidAmount, safeAdded).coerceIn(0.0, cleanTotal)
            }
            val nextBase = existing.copy(paidAmount = nextPaid)
            val linkedTxnId = syncPendingTransactionLocked(nextBase)
            val finalPending = nextBase.copy(linkedTxnId = linkedTxnId)
            pendingTxnDao.upsert(finalPending)
            finalPending
        }
        if (updated != null) {
            scheduleAutoBackup()
        }
        updated
    }

    private suspend fun syncPendingTransactionLocked(pending: PendingTransactionEntity): String? {
        val paidAmt = pending.effectivePaidAmount
        val feeTxnId = "txn_fee_ptx_${pending.id.removePrefix("ptx_")}"
        if (paidAmt <= 0.005) {
            pending.linkedTxnId?.takeIf { it.isNotBlank() }?.let { txnDao.deleteById(it) }
            txnDao.deleteById(feeTxnId)
            return null
        }
        val txnId = pending.linkedTxnId?.takeIf { it.isNotBlank() }
            ?: "txn_ptx_${pending.id.removePrefix("ptx_")}"
        val existingTxn = txnDao.getById(txnId)
        val amountChanged = existingTxn == null || abs(existingTxn.amount - paidAmt) > 0.005
        val txnDate = if (amountChanged) {
            FormatUtils.todayIso()
        } else {
            existingTxn?.date?.ifBlank { FormatUtils.todayIso() } ?: FormatUtils.todayIso()
        }
        val currency = currentCurrencyLocked()
        val mirrored = AutoAccountingEngine.buildPendingSyncTransaction(
            pending = pending,
            txnId = txnId,
            txnDate = txnDate,
            currency = currency,
            completedToLedger = false,
            existingCreatedAt = existingTxn?.createdAt ?: ""
        )
        txnDao.upsert(mirrored)
        // Never silently inject unentered network fees on pending payments
        txnDao.deleteById(feeTxnId)
        return txnId
    }

    suspend fun completePendingTransaction(id: String): TransactionEntity? = withContext(Dispatchers.IO) {
        val posted = db.withTransaction {
            val pending = pendingTxnDao.getById(id) ?: return@withTransaction null
            val txnId = pending.linkedTxnId?.takeIf { it.isNotBlank() }
                ?: "txn_ptx_${pending.id.removePrefix("ptx_")}"
            val existingTxn = txnDao.getById(txnId)
            val currency = currentCurrencyLocked()
            val today = FormatUtils.todayIso()
            val ledgerTxn = AutoAccountingEngine.buildPendingSyncTransaction(
                pending = pending,
                txnId = txnId,
                txnDate = today,
                currency = currency,
                completedToLedger = true,
                existingCreatedAt = existingTxn?.createdAt ?: ""
            )
            txnDao.upsert(ledgerTxn)
            val feeTxnId = "txn_fee_ptx_${pending.id.removePrefix("ptx_")}"
            txnDao.deleteById(feeTxnId)
            pendingTxnDao.deleteById(id)
            ledgerTxn
        }
        if (posted != null) {
            scheduleAutoBackup()
        }
        posted
    }

    suspend fun deletePendingTransaction(id: String): Boolean = withContext(Dispatchers.IO) {
        val deleted = db.withTransaction {
            val existing = pendingTxnDao.getById(id) ?: return@withTransaction false
            archivePendingTransactionLocked(existing)
            existing.linkedTxnId?.takeIf { it.isNotBlank() }?.let { txnId ->
                txnDao.deleteById(txnId)
            }
            txnDao.deleteById("txn_fee_ptx_${existing.id.removePrefix("ptx_")}")
            pendingTxnDao.deleteById(existing.id)
            true
        }
        if (deleted) {
            scheduleAutoBackup()
        }
        deleted
    }

    companion object {
        private const val AUTO_SNAPSHOT_FILE = "mengidata_auto_snapshot.json"
    }
}
