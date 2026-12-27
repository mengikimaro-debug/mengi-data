package tz.mengidata.app.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import tz.mengidata.app.data.accounting.FinancialMathEngine
import tz.mengidata.app.i18n.FormatUtils

@Entity(tableName = "business_settings")
data class BusinessSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String = "VaultLedger",
    val ownerName: String = "",
    val tagline: String = "Dashibodi ya biashara na fedha",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val tin: String = "",
    val website: String = "",
    val invoicePrefix: String = "MD",
    val vatRate: Double = 0.0,
    val paymentDetails: String = "",
    val invoiceNote: String = "Asante kwa kufanya biashara nasi.",
    val currency: String = "TZS",
    val demo: Boolean = true
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["date"]),
        Index(value = ["date", "type"]),
        Index(value = ["linkedId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String, // "income" | "expense"
    val date: String, // YYYY-MM-DD
    val description: String,
    val party: String = "",
    val category: String = "Mauzo ya bidhaa",
    val amount: Double = 0.0,
    val method: String = "Cash",
    val reference: String = "",
    val notes: String = "",
    val source: String = "manual", // "manual" | "invoice" | "bill"
    val linkedId: String? = null,
    val createdAt: String = FormatUtils.nowIsoTimestamp()
) {
    val isIncome: Boolean get() = type.trim().equals("income", ignoreCase = true)
}

@Entity(
    tableName = "invoices",
    indices = [
        Index(value = ["issueDate"]),
        Index(value = ["state", "issueDate"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val number: String,
    val customerName: String,
    val customerPhone: String = "",
    val customerEmail: String = "",
    val customerAddress: String = "",
    val issueDate: String = FormatUtils.todayIso(),
    val dueDate: String = "",
    val discount: Double = 0.0,
    val vatRate: Double = 0.0,
    val amountPaid: Double = 0.0,
    val state: String = "draft", // "draft" | "issued"
    val paidDate: String = "",
    val notes: String = "",
    val linkedTxnId: String? = null,
    val createdAt: String = FormatUtils.nowIsoTimestamp(),
    val updatedAt: String = FormatUtils.nowIsoTimestamp()
)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"])]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: String,
    val description: String,
    val qty: Double = 1.0,
    val price: Double = 0.0,
    val position: Int = 0,
    val itemType: String = "", // "" = auto-detect, "material" = Vifaa/Material, "labour" = Labour Charge/Ufundi
    val unit: String = "" // "" = count/pcs, "Meter", "cm", "kg", "L", "roll", "box", etc.
) {
    val lineTotal: Double
        get() = FinancialMathEngine.multiplyMoney(qty, price)

    val formattedQtyWithUnit: String
        get() = tz.mengidata.app.i18n.FormatUtils.formatQtyWithUnit(qty, unit)

    val resolvedItemType: String
        get() = tz.mengidata.app.data.accounting.InvoiceLabourEngine.resolveEffectiveType(this)

    val isLabourCharge: Boolean
        get() = resolvedItemType == tz.mengidata.app.data.accounting.InvoiceLabourEngine.TYPE_LABOUR

    val isMaterialItem: Boolean
        get() = !isLabourCharge
}

data class InvoiceWithItems(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItemEntity>
) {
    val orderedItems: List<InvoiceItemEntity>
        get() = items.sortedBy { it.position }

    private val mathBreakdown
        get() = FinancialMathEngine.computeInvoiceBreakdown(
            lineItems = items.map { it.qty to it.price },
            discount = invoice.discount,
            vatRate = invoice.vatRate,
            amountPaid = invoice.amountPaid
        )

    val subtotal: Double
        get() = mathBreakdown.subtotal

    val effectiveDiscount: Double
        get() = mathBreakdown.effectiveDiscount

    val vatAmount: Double
        get() = mathBreakdown.vatAmount

    val total: Double
        get() = mathBreakdown.total

    val balance: Double
        get() = mathBreakdown.balance

    val labourSplit: tz.mengidata.app.data.accounting.InvoiceLabourSplit
        get() = tz.mengidata.app.data.accounting.InvoiceLabourEngine.computeSplit(this)

    val effectiveLedgerIncomePaid: Double
        get() = labourSplit.recognizedIncomeAmountPaid

    val isDraft: Boolean
        get() = invoice.state == "draft"

    val isPaid: Boolean
        get() = !isDraft && total > 0.0 && balance <= 0.005

    val isPartial: Boolean
        get() = !isDraft && FinancialMathEngine.safeMoney(invoice.amountPaid) > 0.005 && balance > 0.005

    val isOverdue: Boolean
        get() = !isDraft && balance > 0.005 && FormatUtils.isOverdue(invoice.dueDate)
}

@Entity(
    tableName = "bills",
    indices = [
        Index(value = ["dueDate"]),
        Index(value = ["paid", "dueDate"])
    ]
)
data class BillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String = "Kodi ya pango",
    val payee: String = "",
    val amount: Double = 0.0,
    val dueDate: String = FormatUtils.todayIso(),
    val paid: Boolean = false,
    val paidDate: String = "",
    val method: String = "Benki",
    val recurring: Boolean = false,
    val notes: String = "",
    val linkedTxnId: String? = null,
    val createdAt: String = FormatUtils.nowIsoTimestamp(),
    val billScope: String = "" // "" = auto-detect legacy, "household" = Bili ya Nyumbani, "personal" = Bili Binafsi
) {
    val isOverdue: Boolean get() = !paid && FormatUtils.isOverdue(dueDate)
}

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val targetDate: String = "",
    val notes: String = "",
    val createdAt: String = FormatUtils.nowIsoTimestamp(),
    val updatedAt: String = FormatUtils.nowIsoTimestamp()
) {
    val progressRatio: Float
        get() {
            val safeTarget = FinancialMathEngine.safeMoney(targetAmount)
            val safeCurrent = FinancialMathEngine.safeMoney(currentAmount)
            return if (safeTarget <= 0.0) {
                if (safeCurrent > 0.0) 1f else 0f
            } else {
                FinancialMathEngine.ratioOf(safeCurrent, safeTarget)
            }
        }

    val progressPercent: Int
        get() = (progressRatio * 100f).toInt().coerceIn(0, 100)

    val remaining: Double
        get() = FinancialMathEngine.subtractNonNegative(targetAmount, currentAmount)
}

@Entity(
    tableName = "savings_logs",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["savingsId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["savingsId"]), Index(value = ["date"])]
)
data class SavingsLogEntity(
    @PrimaryKey val id: String,
    val savingsId: String,
    val type: String = "deposit", // "deposit" | "withdraw"
    val amount: Double = 0.0,
    val date: String = FormatUtils.todayIso(),
    val note: String = "",
    val createdAt: String = FormatUtils.nowIsoTimestamp()
) {
    val isDeposit: Boolean get() = type == "deposit"
}

@Entity(
    tableName = "transaction_categories",
    indices = [Index(value = ["type", "name"], unique = true)]
)
data class TransactionCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // "income" | "expense"
    val iconKey: String = "tag",
    val colorHex: String = "#2563EB",
    val monthlyBudget: Double = 0.0,
    val isDefault: Boolean = false,
    val createdAt: String = FormatUtils.nowIsoTimestamp()
) {
    val isIncome: Boolean get() = type.trim().equals("income", ignoreCase = true)
}

@Entity(
    tableName = "deleted_records",
    indices = [Index(value = ["deletedAtMillis"])]
)
data class DeletedRecordEntity(
    @PrimaryKey val id: String,
    val entityType: String, // "transaction" | "bill" | "invoice" | "savings_goal"
    val originalId: String,
    val title: String,
    val subtitle: String = "",
    val amount: Double = 0.0,
    val payloadJson: String,
    val deletedAt: String = FormatUtils.todayIso(),
    val deletedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pending_transactions",
    indices = [Index(value = ["expectedDate"])]
)
data class PendingTransactionEntity(
    @PrimaryKey val id: String,
    val type: String = "expense", // "income" | "expense"
    val description: String,
    val details: String = "",
    val party: String = "",
    val phoneNumber: String = "",
    val location: String = "",
    val category: String = "Mengineyo",
    val amount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val method: String = "M-Pesa",
    val expectedDate: String = FormatUtils.todayIso(),
    val linkedTxnId: String? = null,
    val createdAt: String = FormatUtils.nowIsoTimestamp()
) {
    val isIncome: Boolean get() = type.trim().equals("income", ignoreCase = true)
    val isOverdue: Boolean get() = !isFullyPaid && FormatUtils.isOverdue(expectedDate)

    val safeTotalAmount: Double
        get() = FinancialMathEngine.safeMoney(amount)

    val effectivePaidAmount: Double
        get() = FinancialMathEngine.safeMoney(paidAmount).coerceIn(0.0, safeTotalAmount)

    val remainingAmount: Double
        get() = FinancialMathEngine.subtractNonNegative(safeTotalAmount, effectivePaidAmount)

    val isFullyPaid: Boolean
        get() = safeTotalAmount > 0.0 && remainingAmount <= 0.005

    val isPartiallyPaid: Boolean
        get() = effectivePaidAmount > 0.005 && remainingAmount > 0.005

    val isUnpaid: Boolean
        get() = effectivePaidAmount <= 0.005

    val paymentProgressRatio: Float
        get() = FinancialMathEngine.ratioOf(effectivePaidAmount, safeTotalAmount)
}


