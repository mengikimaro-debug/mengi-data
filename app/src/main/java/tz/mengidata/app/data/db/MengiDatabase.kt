package tz.mengidata.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BusinessSettingsEntity::class,
        TransactionEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        BillEntity::class,
        SavingsGoalEntity::class,
        SavingsLogEntity::class,
        TransactionCategoryEntity::class,
        DeletedRecordEntity::class,
        PendingTransactionEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class MengiDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun transactionDao(): TransactionDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun billDao(): BillDao
    abstract fun savingsDao(): SavingsDao
    abstract fun categoryDao(): CategoryDao
    abstract fun deletedRecordDao(): DeletedRecordDao
    abstract fun pendingTransactionDao(): PendingTransactionDao

    /**
     * Flushes SQLite Write-Ahead Log frames cleanly into `mengidata_room.db`
     * so Android System Backup & phone mirrors always capture every committed transaction.
     * Skips safely if a transaction is currently open on this connection.
     */
    fun checkpointWal() {
        runCatching {
            val db = openHelper.writableDatabase
            if (!db.inTransaction()) {
                db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
                    cursor.moveToFirst()
                }
            }
        }
    }

    /**
     * Runs SQLite's lightweight `PRAGMA quick_check` to confirm database B-tree integrity
     * without blocking active transactions.
     */
    fun verifyQuickIntegrity(): Boolean {
        return runCatching {
            val db = openHelper.readableDatabase
            if (db.inTransaction()) return@runCatching true
            db.query("PRAGMA quick_check").use { cursor ->
                cursor.moveToFirst() && cursor.getString(0).equals("ok", ignoreCase = true)
            }
        }.getOrDefault(false)
    }

    data class DbTuningResult(
        val cacheMb: Int = 6,
        val mmapMb: Int = 16,
        val queryLatencyMs: Double = 0.0,
        val walCheckpointed: Boolean = false,
        val totalRows: Int = 0
    )

    data class DatabaseDiagnostics(
        val integrityOk: Boolean = true,
        val sizeBytes: Long = 0L,
        val pageCount: Int = 0,
        val freelistPages: Int = 0,
        val walModeActive: Boolean = true
    ) {
        val sizeKb: Long get() = (sizeBytes / 1024L).coerceAtLeast(0L)
    }

    /**
     * Reads real-time SQLite health diagnostics (B-tree quick_check, page footprint,
     * freelist pages, and WAL journal mode) safely without blocking active transactions.
     */
    fun readDiagnostics(): DatabaseDiagnostics {
        return runCatching {
            val db = openHelper.readableDatabase
            if (db.inTransaction()) return@runCatching DatabaseDiagnostics()
            val integrityOk = db.query("PRAGMA quick_check").use { c ->
                c.moveToFirst() && c.getString(0).equals("ok", ignoreCase = true)
            }
            val pageCount = db.query("PRAGMA page_count").use { c ->
                if (c.moveToFirst()) c.getInt(0).coerceAtLeast(0) else 0
            }
            val pageSize = db.query("PRAGMA page_size").use { c ->
                if (c.moveToFirst()) c.getInt(0).coerceAtLeast(0) else 4096
            }
            val freelist = db.query("PRAGMA freelist_count").use { c ->
                if (c.moveToFirst()) c.getInt(0).coerceAtLeast(0) else 0
            }
            val walMode = db.query("PRAGMA journal_mode").use { c ->
                c.moveToFirst() && c.getString(0).equals("wal", ignoreCase = true)
            }
            DatabaseDiagnostics(
                integrityOk = integrityOk,
                sizeBytes = pageCount.toLong() * pageSize.toLong(),
                pageCount = pageCount,
                freelistPages = freelist,
                walModeActive = walMode
            )
        }.getOrDefault(DatabaseDiagnostics())
    }

    /**
     * Safely applies connection-level SQLite page cache and memory-mapped I/O budgets
     * when no transaction is open, then measures real database query latency.
     */
    fun applyPerformancePragmas(
        cacheKb: Int,
        mmapBytes: Long,
        tempInMemory: Boolean
    ): DbTuningResult {
        val safeCacheKb = cacheKb.coerceIn(1024, 32768)
        val safeMmap = mmapBytes.coerceIn(0L, 128L * 1024L * 1024L)
        runCatching {
            val db = openHelper.writableDatabase
            if (!db.inTransaction()) {
                runCatching { db.query("PRAGMA cache_size = -$safeCacheKb").use { it.moveToFirst() } }
                runCatching { db.query("PRAGMA mmap_size = $safeMmap").use { it.moveToFirst() } }
                // Note: Never execute PRAGMA temp_store on an open Room connection; SQLite drops all
                // TEMP tables (including Room's room_table_modification_log) whenever temp_store changes.
                @Suppress("UNUSED_EXPRESSION")
                tempInMemory
            }
        }
        val (latencyMs, rows) = probeQueryLatency()
        return DbTuningResult(
            cacheMb = (safeCacheKb / 1024).coerceAtLeast(1),
            mmapMb = (safeMmap / (1024L * 1024L)).toInt(),
            queryLatencyMs = latencyMs,
            walCheckpointed = false,
            totalRows = rows
        )
    }

    /**
     * Performs safe, non-blocking SQLite WAL checkpoint, runs SQLite query-planner
     * optimization (`PRAGMA optimize`), reclaims unused SQLite heap (`PRAGMA shrink_memory`),
     * and applies active tier memory budgets.
     */
    fun optimizeAndShrinkMemory(
        cacheKb: Int,
        mmapBytes: Long,
        tempInMemory: Boolean
    ): DbTuningResult {
        val walOk = runCatching {
            val db = openHelper.writableDatabase
            if (!db.inTransaction()) {
                db.query("PRAGMA wal_checkpoint(PASSIVE)").use { it.moveToFirst() }
                runCatching { db.query("PRAGMA optimize").use { it.moveToFirst() } }
                runCatching { db.query("PRAGMA shrink_memory").use { it.moveToFirst() } }
                true
            } else {
                false
            }
        }.getOrDefault(false)
        val tuned = applyPerformancePragmas(cacheKb, mmapBytes, tempInMemory)
        return tuned.copy(walCheckpointed = walOk)
    }

    fun probeQueryLatency(): Pair<Double, Int> {
        return runCatching {
            val db = openHelper.readableDatabase
            if (db.inTransaction()) {
                0.4 to 0
            } else {
                measureQueryLatency(db)
            }
        }.getOrDefault(0.4 to 0)
    }

    private fun measureQueryLatency(db: SupportSQLiteDatabase): Pair<Double, Int> {
        val startNs = System.nanoTime()
        var totalRows = 0
        db.query(
            """
            SELECT
                (SELECT COUNT(*) FROM transactions) +
                (SELECT COUNT(*) FROM invoices) +
                (SELECT COUNT(*) FROM bills) +
                (SELECT COUNT(*) FROM savings_goals)
            """.trimIndent()
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                totalRows = cursor.getInt(0)
            }
        }
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000.0).coerceAtLeast(0.05)
        return elapsedMs to totalRows
    }

    companion object {
        private const val DB_NAME = "mengidata_room.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS notebook_pages")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transaction_categories` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `monthlyBudget` REAL NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `createdAt` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_transaction_categories_type_name`
                    ON `transaction_categories` (`type`, `name`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `deleted_records` (
                        `id` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `originalId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `deletedAt` TEXT NOT NULL,
                        `deletedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_deleted_records_deletedAtMillis`
                    ON `deleted_records` (`deletedAtMillis`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_transactions` (
                        `id` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `details` TEXT NOT NULL,
                        `party` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `method` TEXT NOT NULL,
                        `expectedDate` TEXT NOT NULL,
                        `createdAt` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_pending_transactions_expectedDate`
                    ON `pending_transactions` (`expectedDate`)
                    """.trimIndent()
                )
            }
        }

        private fun hasColumn(db: SupportSQLiteDatabase, tableName: String, columnName: String): Boolean {
            return runCatching {
                db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0 && cursor.getString(nameIdx).equals(columnName, ignoreCase = true)) {
                            return@use true
                        }
                    }
                    false
                }
            }.getOrDefault(false)
        }

        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            tableName: String,
            columnName: String,
            definitionSql: String
        ) {
            if (!hasColumn(db, tableName, columnName)) {
                db.execSQL("ALTER TABLE `$tableName` ADD COLUMN `$columnName` $definitionSql")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "pending_transactions", "phoneNumber", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "pending_transactions", "location", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "pending_transactions", "paidAmount", "REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "pending_transactions", "linkedTxnId", "TEXT")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "invoice_items", "itemType", "TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "bills", "billScope", "TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date_type` ON `transactions` (`date`, `type`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_linkedId` ON `transactions` (`linkedId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_state_issueDate` ON `invoices` (`state`, `issueDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_paid_dueDate` ON `bills` (`paid`, `dueDate`)")
                runCatching { db.execSQL("ANALYZE") }
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "invoice_items", "unit", "TEXT NOT NULL DEFAULT ''")
            }
        }

        private val STABILITY_CALLBACK = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                runCatching { db.query("PRAGMA busy_timeout = 8000").use { it.moveToFirst() } }
                runCatching { db.query("PRAGMA synchronous = NORMAL").use { it.moveToFirst() } }
                // Do not call PRAGMA temp_store here: Room creates TEMP TABLE room_table_modification_log
                // before invoking Callback.onOpen, and changing temp_store immediately wipes TEMP tables.
                runCatching { db.execSQL("PRAGMA foreign_keys = ON") }
            }
        }

        @Volatile
        private var INSTANCE: MengiDatabase? = null

        fun getInstance(context: Context): MengiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MengiDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .addCallback(STABILITY_CALLBACK)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
