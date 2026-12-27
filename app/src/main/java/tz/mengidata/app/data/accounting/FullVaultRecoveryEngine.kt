package tz.mengidata.app.data.accounting

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.BusinessSettingsEntity
import tz.mengidata.app.data.db.InvoiceEntity
import tz.mengidata.app.data.db.InvoiceItemEntity
import tz.mengidata.app.data.db.InvoiceWithItems
import tz.mengidata.app.data.db.PendingTransactionEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.SavingsLogEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.data.db.TransactionEntity
import tz.mengidata.app.system.SystemStabilityEngine

data class ParsedVaultSnapshot(
    val settings: BusinessSettingsEntity? = null,
    val transactions: List<TransactionEntity> = emptyList(),
    val bills: List<BillEntity> = emptyList(),
    val invoices: List<Pair<InvoiceEntity, List<InvoiceItemEntity>>> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val savingsLogs: List<SavingsLogEntity> = emptyList(),
    val pendingTransactions: List<PendingTransactionEntity> = emptyList(),
    val categories: List<TransactionCategoryEntity> = emptyList()
) {
    val realRecordCount: Int
        get() = transactions.size +
            bills.size +
            invoices.size +
            savingsGoals.size +
            savingsLogs.size +
            pendingTransactions.size
}

data class FullVaultRecoveryResult(
    val recoveredSettings: BusinessSettingsEntity? = null,
    val recoveredTransactions: List<TransactionEntity> = emptyList(),
    val recoveredBills: List<BillEntity> = emptyList(),
    val recoveredInvoices: List<Pair<InvoiceEntity, List<InvoiceItemEntity>>> = emptyList(),
    val repairedInvoiceItems: Map<String, List<InvoiceItemEntity>> = emptyMap(),
    val recoveredSavingsGoals: List<SavingsGoalEntity> = emptyList(),
    val recoveredSavingsLogs: List<SavingsLogEntity> = emptyList(),
    val recoveredPendingTransactions: List<PendingTransactionEntity> = emptyList(),
    val recoveredCategories: List<TransactionCategoryEntity> = emptyList()
) {
    val totalRecoveredCount: Int
        get() = recoveredTransactions.size +
            recoveredBills.size +
            recoveredInvoices.size +
            repairedInvoiceItems.size +
            recoveredSavingsGoals.size +
            recoveredSavingsLogs.size +
            recoveredPendingTransactions.size +
            recoveredCategories.size +
            if (recoveredSettings != null) 1 else 0
}

/**
 * Pure, deterministic zero-loss recovery engine across ALL financial tables.
 *
 * Guarantees:
 * 1. Empty snapshots (0 real records, even if `settings.demo == false`) are NEVER treated as
 *    real user backups and can never overwrite or outrank a richer backup.
 * 2. Scans historical backup snapshots (newest-first) and restores every missing real record
 *    across transactions, bills, invoices (+ items), savings goals, savings logs, pending
 *    transactions, custom categories, and business profile settings.
 * 3. Strictly honors `deletedOriginalIds` from Trash (`deleted_records`) so records the user
 *    intentionally deleted NEVER resurrect.
 * 4. Strictly non-destructive union merge: existing live records are NEVER overwritten by
 *    older snapshot copies.
 */
object FullVaultRecoveryEngine {

    private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }

    fun hasCustomBusinessProfile(settings: BusinessSettingsEntity?): Boolean {
        if (settings == null) return false
        val owner = settings.ownerName.trim()
        val biz = settings.businessName.trim()
        val phone = settings.phone.trim()
        val email = settings.email.trim()
        val tin = settings.tin.trim()
        if (owner.isNotEmpty()) return true
        if (phone.isNotEmpty() && phone != "+255 754 000 000") return true
        if (email.isNotEmpty() && !email.equals("hello@mengidata.co.tz", ignoreCase = true)) return true
        if (tin.isNotEmpty() && tin != "123-456-789") return true
        return biz.isNotEmpty() &&
            !biz.equals("VaultLedger", ignoreCase = true) &&
            !biz.equals("Mengidata", ignoreCase = true)
    }

    /**
     * Counts ONLY real non-`demo_` financial records inside a raw backup JSON string.
     */
    fun countRealRecordsInJson(rawJson: String?): Int {
        if (rawJson.isNullOrBlank()) return 0
        val parsed = parseSnapshot(rawJson) ?: return 0
        return parsed.realRecordCount
    }

    /**
     * Returns true if the backup JSON is invalid, completely empty (0 real records and no
     * custom business profile, EVEN when `settings.demo == false`), or strictly demo-only.
     */
    fun isEmptyOrDemoOnlySnapshot(rawJson: String?): Boolean {
        if (rawJson.isNullOrBlank()) return true
        val parsed = parseSnapshot(rawJson) ?: return true
        if (parsed.realRecordCount > 0) return false
        return !hasCustomBusinessProfile(parsed.settings)
    }

    /**
     * Guard preventing a sudden destructive drop from clobbering a healthy backup on phone storage.
     * Returns true when overwriting `existingRealCount` records with `newRealCount` records
     * looks like an accidental wipe/partial reset and must be blocked on primary mirrors.
     */
    fun shouldBlockDestructiveOverwrite(existingRealCount: Int, newRealCount: Int): Boolean {
        if (existingRealCount <= 0) return false
        if (newRealCount <= 0) return true
        if (existingRealCount >= 5 && newRealCount < (existingRealCount * 0.65).toInt()) {
            return true
        }
        return false
    }

    /**
     * Returns true when the existing backup contains strictly more real records than the new
     * payload so it should be archived into a permanent timestamped safety file before any write.
     */
    fun shouldArchiveBeforeShrink(existingRealCount: Int, newRealCount: Int): Boolean {
        return existingRealCount >= 2 && newRealCount < existingRealCount
    }

    fun parseSnapshot(rawJson: String): ParsedVaultSnapshot? {
        if (rawJson.isBlank()) return null
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
            ?: return null

        val settingsObj = root["settings"] as? JsonObject
        val defaultSettings = BusinessSettingsEntity()
        val parsedSettings = settingsObj?.let { s ->
            BusinessSettingsEntity(
                id = 1,
                businessName = s.str("businessName").ifBlank { defaultSettings.businessName },
                ownerName = s.str("ownerName"),
                tagline = s.str("tagline").ifBlank { defaultSettings.tagline },
                address = s.str("address"),
                phone = s.str("phone"),
                email = s.str("email"),
                tin = s.str("tin"),
                website = s.str("website"),
                invoicePrefix = s.str("invoicePrefix").ifBlank { "MD" },
                vatRate = FinancialMathEngine.safePercent(s.num("vatRate")),
                paymentDetails = s.str("paymentDetails"),
                invoiceNote = s.str("invoiceNote").ifBlank { defaultSettings.invoiceNote },
                currency = s.str("currency").ifBlank { "TZS" },
                demo = s.bool("demo", false)
            )
        }

        val parsedTxns = mutableListOf<TransactionEntity>()
        (root["transactions"] as? JsonArray)?.forEach { elem ->
            val o = elem as? JsonObject ?: return@forEach
            val id = o.str("id")
            if (id.isBlank() || id.startsWith("demo_")) return@forEach
            val linked = o.strOrNull("linkedId")
            if (linked?.startsWith("demo_") == true) return@forEach
            val date = SystemStabilityEngine.sanitizeIsoDate(o.str("date"))
            parsedTxns += TransactionEntity(
                id = id,
                type = if (o.str("type") == "expense") "expense" else "income",
                date = date,
                description = o.str("description"),
                party = o.str("party"),
                category = o.str("category").ifBlank { "Mauzo ya bidhaa" },
                amount = FinancialMathEngine.safeMoney(o.num("amount")),
                method = o.str("method").ifBlank { "Cash" },
                reference = o.str("reference"),
                notes = o.str("notes"),
                source = o.str("source").ifBlank { "manual" },
                linkedId = linked,
                createdAt = o.str("createdAt").ifBlank { date }
            )
        }

        val parsedBills = mutableListOf<BillEntity>()
        (root["bills"] as? JsonArray)?.forEach { elem ->
            val o = elem as? JsonObject ?: return@forEach
            val id = o.str("id")
            if (id.isBlank() || id.startsWith("demo_")) return@forEach
            val dueDate = SystemStabilityEngine.sanitizeIsoDate(o.str("dueDate"))
            parsedBills += BillEntity(
                id = id,
                name = o.str("name"),
                category = o.str("category").ifBlank { "Kodi ya pango" },
                payee = o.str("payee"),
                amount = FinancialMathEngine.safeMoney(o.num("amount")),
                dueDate = dueDate,
                paid = o.bool("paid", false),
                paidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.str("paidDate")),
                method = o.str("method").ifBlank { "Benki" },
                recurring = o.bool("recurring", false),
                notes = o.str("notes"),
                linkedTxnId = o.strOrNull("linkedTxnId"),
                createdAt = o.str("createdAt").ifBlank { dueDate },
                billScope = AutoAccountingEngine.normalizeBillScope(o.str("billScope"))
            )
        }

        val parsedInvoices = mutableListOf<Pair<InvoiceEntity, List<InvoiceItemEntity>>>()
        (root["invoices"] as? JsonArray)?.forEach { elem ->
            val o = elem as? JsonObject ?: return@forEach
            val invId = o.str("id")
            if (invId.isBlank() || invId.startsWith("demo_")) return@forEach
            val issueDate = SystemStabilityEngine.sanitizeIsoDate(o.str("issueDate"))
            val invEntity = InvoiceEntity(
                id = invId,
                number = o.str("number"),
                customerName = o.str("customerName"),
                customerPhone = o.str("customerPhone"),
                customerEmail = o.str("customerEmail"),
                customerAddress = o.str("customerAddress"),
                issueDate = issueDate,
                dueDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.str("dueDate")),
                discount = FinancialMathEngine.safeMoney(o.num("discount")),
                vatRate = FinancialMathEngine.safePercent(o.num("vatRate")),
                amountPaid = FinancialMathEngine.safeMoney(o.num("amountPaid")),
                state = o.str("state").ifBlank { "draft" },
                paidDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.str("paidDate")),
                notes = o.str("notes"),
                linkedTxnId = o.strOrNull("linkedTxnId"),
                createdAt = o.str("createdAt").ifBlank { issueDate },
                updatedAt = o.str("updatedAt").ifBlank { issueDate }
            )
            val items = mutableListOf<InvoiceItemEntity>()
            (o["items"] as? JsonArray)?.forEachIndexed { idx, itemElem ->
                val io = itemElem as? JsonObject ?: return@forEachIndexed
                items += InvoiceItemEntity(
                    invoiceId = invId,
                    description = io.str("description"),
                    qty = FinancialMathEngine.safeQuantity(io.num("qty")),
                    price = FinancialMathEngine.safeMoney(io.num("price")),
                    position = idx,
                    itemType = InvoiceLabourEngine.normalizeStoredType(io.str("itemType")),
                    unit = io.str("unit").trim()
                )
            }
            parsedInvoices += invEntity to items
        }

        val parsedGoals = mutableListOf<SavingsGoalEntity>()
        val goalIds = HashSet<String>()
        (root["savings"] as? JsonArray)?.forEach { elem ->
            val o = elem as? JsonObject ?: return@forEach
            val id = o.str("id")
            if (id.isBlank() || id.startsWith("demo_")) return@forEach
            goalIds += id
            parsedGoals += SavingsGoalEntity(
                id = id,
                title = o.str("title").ifBlank { SavingsRecordEngine.FALLBACK_MAIN_GOAL_TITLE },
                targetAmount = FinancialMathEngine.safeMoney(o.num("targetAmount")),
                currentAmount = FinancialMathEngine.safeMoney(o.num("currentAmount")),
                targetDate = SystemStabilityEngine.sanitizeOptionalIsoDate(o.str("targetDate")),
                notes = o.str("notes"),
                createdAt = o.str("createdAt"),
                updatedAt = o.str("updatedAt")
            )
        }

        val parsedLogs = mutableListOf<SavingsLogEntity>()
        (root["savingsLogs"] as? JsonArray)?.forEach { elem ->
            val o = elem as? JsonObject ?: return@forEach
            val id = o.str("id")
            val savingsId = o.str("savingsId")
            val amount = FinancialMathEngine.safeMoney(o.num("amount"))
            if (id.isBlank() || id.startsWith("demo_") || savingsId.isBlank() || savingsId.startsWith("demo_") || amount <= 0.005) {
                return@forEach
            }
            val cleanDate = SystemStabilityEngine.sanitizeIsoDate(o.str("date"))
            parsedLogs += SavingsLogEntity(
                id = id,
                savingsId = savingsId,
                type = if (o.str("type") == "withdraw") "withdraw" else "deposit",
                amount = amount,
                date = cleanDate,
                note = o.str("note"),
                createdAt = o.str("createdAt").ifBlank { cleanDate }
            )
        }

        val parsedPending = mutableListOf<PendingTransactionEntity>()
        (root["pendingTransactions"] as? JsonArray)?.forEach { elem ->
            val o = elem as? JsonObject ?: return@forEach
            val id = o.str("id")
            val desc = o.str("description").trim()
            if (id.isBlank() || id.startsWith("demo_") || desc.isEmpty()) return@forEach
            val safeAmt = FinancialMathEngine.safeMoney(o.num("amount"))
            val safePaid = FinancialMathEngine.safeMoney(o.num("paidAmount")).coerceIn(0.0, safeAmt)
            val expected = SystemStabilityEngine.sanitizeIsoDate(o.str("expectedDate"))
            parsedPending += PendingTransactionEntity(
                id = id,
                type = if (o.str("type") == "income") "income" else "expense",
                description = desc,
                details = o.str("details"),
                party = o.str("party"),
                phoneNumber = o.str("phoneNumber"),
                location = o.str("location"),
                category = o.str("category").ifBlank { "Mengineyo" },
                amount = safeAmt,
                paidAmount = safePaid,
                method = o.str("method").ifBlank { "M-Pesa" },
                expectedDate = expected,
                linkedTxnId = o.strOrNull("linkedTxnId"),
                createdAt = o.str("createdAt").ifBlank { expected }
            )
        }

        val parsedCategories = mutableListOf<TransactionCategoryEntity>()
        (root["categories"] as? JsonArray)?.forEach { elem ->
            val o = elem as? JsonObject ?: return@forEach
            val id = o.str("id")
            val name = o.str("name").trim()
            if (id.isBlank() || name.isEmpty()) return@forEach
            parsedCategories += TransactionCategoryEntity(
                id = id,
                name = name,
                type = if (o.str("type") == "expense") "expense" else "income",
                iconKey = o.str("iconKey").ifBlank { "tag" },
                colorHex = o.str("colorHex").ifBlank { "#2C4C70" },
                monthlyBudget = FinancialMathEngine.safeMoney(o.num("monthlyBudget")),
                isDefault = o.bool("isDefault", false),
                createdAt = o.str("createdAt")
            )
        }

        return ParsedVaultSnapshot(
            settings = parsedSettings,
            transactions = parsedTxns,
            bills = parsedBills,
            invoices = parsedInvoices,
            savingsGoals = parsedGoals,
            savingsLogs = parsedLogs,
            pendingTransactions = parsedPending,
            categories = parsedCategories
        )
    }

    /**
     * Scans ALL historical backup JSON snapshots (ordered newest-first) and computes a strictly
     * non-destructive recovery delta of every missing real record across ALL tables.
     */
    fun recoverMissingRecordsFromSnapshots(
        currentSettings: BusinessSettingsEntity?,
        currentTransactions: List<TransactionEntity>,
        currentBills: List<BillEntity>,
        currentInvoices: List<InvoiceWithItems>,
        currentSavingsGoals: List<SavingsGoalEntity>,
        currentSavingsLogs: List<SavingsLogEntity>,
        currentPendingTransactions: List<PendingTransactionEntity>,
        currentCategories: List<TransactionCategoryEntity>,
        deletedOriginalIds: Set<String>,
        rawBackupJsons: List<String>
    ): FullVaultRecoveryResult {
        if (rawBackupJsons.isEmpty()) return FullVaultRecoveryResult()

        val liveTxnIds = currentTransactions.filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
        val liveBillIds = currentBills.filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
        val liveInvoicesById = currentInvoices
            .filter { !it.invoice.id.startsWith("demo_") }
            .associateByTo(HashMap()) { it.invoice.id }
        val liveGoalIds = currentSavingsGoals.filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
        val liveLogIds = currentSavingsLogs.filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
        val livePendingIds = currentPendingTransactions.filter { !it.id.startsWith("demo_") }.mapTo(HashSet()) { it.id }
        val liveCategoryKeys = currentCategories.mapTo(HashSet()) { "${it.type}:${it.name.trim().lowercase()}" }
        val liveCategoryIds = currentCategories.mapTo(HashSet()) { it.id }

        // Track linked transaction IDs that already belong to live/recovered parents so we don't duplicate
        val recoveredTxns = LinkedHashMap<String, TransactionEntity>()
        val recoveredBills = LinkedHashMap<String, BillEntity>()
        val recoveredInvoices = LinkedHashMap<String, Pair<InvoiceEntity, List<InvoiceItemEntity>>>()
        val repairedInvoiceItems = LinkedHashMap<String, List<InvoiceItemEntity>>()
        val recoveredGoals = LinkedHashMap<String, SavingsGoalEntity>()
        val recoveredLogs = LinkedHashMap<String, SavingsLogEntity>()
        val recoveredPending = LinkedHashMap<String, PendingTransactionEntity>()
        val recoveredCategories = LinkedHashMap<String, TransactionCategoryEntity>()
        var recoveredSettings: BusinessSettingsEntity? = null
        val needsSettingsRecovery = !hasCustomBusinessProfile(currentSettings)

        rawBackupJsons.forEach { rawJson ->
            val snap = parseSnapshot(rawJson) ?: return@forEach

            if (needsSettingsRecovery && recoveredSettings == null && hasCustomBusinessProfile(snap.settings)) {
                recoveredSettings = snap.settings?.copy(id = 1, demo = false)
            }

            snap.bills.forEach { bill ->
                if (bill.id in deletedOriginalIds) return@forEach
                if (bill.id !in liveBillIds && !recoveredBills.containsKey(bill.id)) {
                    recoveredBills[bill.id] = bill
                }
            }

            snap.invoices.forEach { (inv, items) ->
                if (inv.id in deletedOriginalIds) return@forEach
                val existingLive = liveInvoicesById[inv.id]
                if (existingLive == null && !recoveredInvoices.containsKey(inv.id)) {
                    recoveredInvoices[inv.id] = inv to items
                } else if (existingLive != null && existingLive.items.isEmpty() && items.isNotEmpty() && !repairedInvoiceItems.containsKey(inv.id)) {
                    repairedInvoiceItems[inv.id] = items
                }
            }

            snap.savingsGoals.forEach { goal ->
                if (goal.id in deletedOriginalIds) return@forEach
                if (goal.id !in liveGoalIds && !recoveredGoals.containsKey(goal.id)) {
                    recoveredGoals[goal.id] = goal
                }
            }

            val knownGoalIds = HashSet<String>(liveGoalIds.size + recoveredGoals.size).apply {
                addAll(liveGoalIds)
                addAll(recoveredGoals.keys)
            }
            snap.savingsLogs.forEach { log ->
                if (log.id in deletedOriginalIds ||
                    "txn_${log.id}" in deletedOriginalIds ||
                    log.savingsId in deletedOriginalIds
                ) {
                    return@forEach
                }
                if (log.savingsId in knownGoalIds && log.id !in liveLogIds && !recoveredLogs.containsKey(log.id)) {
                    recoveredLogs[log.id] = log
                }
            }

            snap.pendingTransactions.forEach { pending ->
                if (pending.id in deletedOriginalIds) return@forEach
                // Never resurrect a pending record that was already completed into a live ledger transaction
                val completedMirrorId = pending.linkedTxnId?.takeIf { it.isNotBlank() }
                val deterministicMirrorId = "txn_ptx_${pending.id.removePrefix("ptx_")}"
                if ((completedMirrorId != null && completedMirrorId in liveTxnIds) ||
                    deterministicMirrorId in liveTxnIds
                ) {
                    return@forEach
                }
                val alreadySettledInLiveLedger = currentTransactions.any { t ->
                    !t.id.startsWith("demo_") &&
                        t.type == pending.type &&
                        kotlin.math.abs(t.amount - pending.amount) <= 0.01 &&
                        t.description.trim().equals(pending.description.trim(), ignoreCase = true)
                }
                if (alreadySettledInLiveLedger) return@forEach
                if (pending.id !in livePendingIds && !recoveredPending.containsKey(pending.id)) {
                    recoveredPending[pending.id] = pending
                }
            }

            snap.transactions.forEach { txn ->
                val link = txn.linkedId?.takeIf { it.isNotBlank() }
                if (txn.id in deletedOriginalIds || (link != null && link in deletedOriginalIds)) {
                    return@forEach
                }
                if (txn.id !in liveTxnIds && !recoveredTxns.containsKey(txn.id)) {
                    recoveredTxns[txn.id] = txn
                }
            }

            snap.categories.forEach { cat ->
                val key = "${cat.type}:${cat.name.trim().lowercase()}"
                if (!cat.isDefault &&
                    cat.id !in liveCategoryIds &&
                    key !in liveCategoryKeys &&
                    !recoveredCategories.containsKey(key)
                ) {
                    recoveredCategories[key] = cat
                }
            }
        }

        return FullVaultRecoveryResult(
            recoveredSettings = recoveredSettings,
            recoveredTransactions = recoveredTxns.values.toList(),
            recoveredBills = recoveredBills.values.toList(),
            recoveredInvoices = recoveredInvoices.values.toList(),
            repairedInvoiceItems = repairedInvoiceItems,
            recoveredSavingsGoals = recoveredGoals.values.toList(),
            recoveredSavingsLogs = recoveredLogs.values.toList(),
            recoveredPendingTransactions = recoveredPending.values.toList(),
            recoveredCategories = recoveredCategories.values.toList()
        )
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeUnless { it == "null" } ?: ""

    private fun JsonObject.strOrNull(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }

    private fun JsonObject.num(key: String): Double {
        val elem: JsonElement = this[key] ?: return 0.0
        val prim = elem as? JsonPrimitive ?: return 0.0
        return prim.doubleOrNull ?: prim.contentOrNull?.toDoubleOrNull() ?: 0.0
    }

    private fun JsonObject.bool(key: String, default: Boolean): Boolean {
        val prim = this[key] as? JsonPrimitive ?: return default
        return prim.booleanOrNull ?: prim.contentOrNull?.toBooleanStrictOrNull() ?: default
    }
}
